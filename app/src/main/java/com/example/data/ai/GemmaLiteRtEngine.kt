package com.example.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Content
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.LogSeverity
import com.google.ai.edge.litertlm.SamplerConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.Executors
import kotlin.math.max

data class EngineStatus(
    val isInitialized: Boolean = false,
    val isInitializing: Boolean = false,
    val activeBackend: String = "Idle",
    val error: String? = null
)

data class InferenceDelta(
    val accumulatedText: String,
    val tokensPerSec: Float
)

/**
 * Single-Model Local Inference Engine powered EXCLUSIVELY by Gemma 4 E2B (.litertlm)
 * via LiteRT-LM Kotlin API. Zero cloud APIs and zero fallback/secondary models.
 */
class GemmaLiteRtEngine(private val context: Context) {

    private val executor = Executors.newSingleThreadExecutor()
    private val engineDispatcher = executor.asCoroutineDispatcher()
    private val scope = CoroutineScope(SupervisorJob() + engineDispatcher)
    private val mutex = Mutex()
    private val runtimeGuardPrefs = context.applicationContext
        .getSharedPreferences(PREF_RUNTIME_GUARD, Context.MODE_PRIVATE)

    private var engine: Engine? = null
    private var conversation: Conversation? = null
    private var loadedModelPath: String? = null

    private val _status = MutableStateFlow(EngineStatus())
    val status: StateFlow<EngineStatus> = _status.asStateFlow()

    @Volatile
    private var isStreaming = false

    suspend fun ensureLoaded(
        modelPath: String,
        preferGpu: Boolean,
        threads: Int,
        maxTokens: Int = 2048
    ) {
        withContext(engineDispatcher) {
            mutex.withLock {
                val file = File(modelPath)
                if (!file.exists() ||
                    file.length() < GemmaModelSpec.MIN_VALID_FILE_BYTES ||
                    !hasValidMagicHeader(file)
                ) {
                    releaseInternal()
                    _status.value = EngineStatus(
                        isInitialized = false,
                        error = "Model file is missing, incomplete, or invalid. Re-download gemma-4-E2B-it.litertlm."
                    )
                    return@withLock
                }

                if (engine != null && conversation != null && loadedModelPath == modelPath) {
                    return@withLock
                }

                releaseInternal()
                _status.value = EngineStatus(
                    isInitializing = true,
                    activeBackend = "Loading Gemma 4 E2B…"
                )

                if (!ensureNativeLibrariesLoaded()) {
                    _status.value = EngineStatus(
                        isInitialized = false,
                        isInitializing = false,
                        error = "LiteRT-LM native runtime is unavailable on this device architecture (requires 64-bit arm64-v8a or x86_64)."
                    )
                    return@withLock
                }

                val safeThreads = threads.coerceIn(2, 6)
                val safeMaxTokens = maxTokens.coerceIn(1024, 4096)
                val cachePath = prepareEngineCacheDir()

                val canTryGpu = preferGpu &&
                    DeviceTelemetry.isGpuDelegateSupported() &&
                    !wasGpuCrashedPreviously()

                var initResult: Triple<Engine, Conversation, String>? = null
                var gpuFailureNote: String? = null

                if (canTryGpu) {
                    markGpuInitAttemptStarted()
                    initResult = tryInitializeAndCreateConversation(
                        modelPath = modelPath,
                        backend = Backend.GPU(),
                        visionBackend = Backend.CPU(threadCount = safeThreads),
                        threads = safeThreads,
                        maxTokens = safeMaxTokens,
                        cachePath = cachePath,
                        label = "GPU + CPU Vision · LiteRT-LM"
                    ).onFailure { gpuFailureNote = it.message }.getOrNull()
                    markGpuInitAttemptFinished(succeeded = initResult != null)
                }

                if (initResult == null) {
                    val cpuAttempt = tryInitializeAndCreateConversation(
                        modelPath = modelPath,
                        backend = Backend.CPU(threadCount = safeThreads),
                        visionBackend = Backend.CPU(threadCount = safeThreads),
                        threads = safeThreads,
                        maxTokens = safeMaxTokens,
                        cachePath = cachePath,
                        label = if (preferGpu && !canTryGpu) {
                            "CPU (${safeThreads}T) · Safe Mode"
                        } else if (gpuFailureNote != null) {
                            "CPU (${safeThreads}T) · Fallback"
                        } else {
                            "CPU (${safeThreads}T) · LiteRT-LM"
                        }
                    )

                    cpuAttempt.onSuccess { res ->
                        initResult = res
                    }.onFailure { err ->
                        _status.value = EngineStatus(
                            isInitialized = false,
                            isInitializing = false,
                            error = "Failed to initialize Gemma 4 E2B: ${err.message ?: "runtime error"}"
                        )
                    }
                }

                val loaded = initResult ?: return@withLock
                engine = loaded.first
                conversation = loaded.second
                loadedModelPath = modelPath
                _status.value = EngineStatus(
                    isInitialized = true,
                    isInitializing = false,
                    activeBackend = loaded.third,
                    error = null
                )
            }
        }
    }

    private fun tryInitializeAndCreateConversation(
        modelPath: String,
        backend: Backend,
        visionBackend: Backend,
        threads: Int,
        maxTokens: Int,
        cachePath: String,
        label: String
    ): Result<Triple<Engine, Conversation, String>> {
        var initializedEngine: Engine? = null
        return try {
            val config = EngineConfig(
                modelPath = modelPath,
                backend = backend,
                visionBackend = visionBackend,
                audioBackend = Backend.CPU(threadCount = threads),
                maxNumTokens = maxTokens,
                maxNumImages = 1,
                cacheDir = cachePath
            )
            val created = Engine(config)
            created.initialize()
            initializedEngine = created
            val conv = created.createConversation(defaultConversationConfig())
            Result.success(Triple(created, conv, label))
        } catch (t: Throwable) {
            // Never call close() on an Engine whose initialize() threw
            if (initializedEngine != null) {
                runCatching { initializedEngine.close() }
            }
            Result.failure(t)
        }
    }

    private fun defaultConversationConfig(): ConversationConfig {
        return ConversationConfig(
            systemInstruction = Contents.of(
                "You are genius soulations, a concise, helpful, 100% offline assistant running on Gemma 4 E2B."
            ),
            samplerConfig = SamplerConfig(
                topK = 40,
                topP = 0.95,
                temperature = 0.7
            )
        )
    }

    suspend fun resetConversation() {
        withContext(engineDispatcher) {
            mutex.withLock {
                val activeEngine = engine ?: return@withLock
                while (isStreaming) {
                    runCatching { conversation?.cancelProcess() }
                    delay(80)
                }
                runCatching { conversation?.close() }
                conversation = runCatching {
                    activeEngine.createConversation(defaultConversationConfig())
                }.getOrNull()
            }
        }
    }

    fun sendMultimodalPrompt(
        textPrompt: String,
        imagePath: String? = null,
        audioPath: String? = null
    ): Flow<InferenceDelta> = flow {
        val conv = conversation
            ?: throw IllegalStateException("Gemma 4 E2B is not initialized yet. Download and load the model first.")

        val parts = mutableListOf<Content>()
        if (!imagePath.isNullOrBlank() && File(imagePath).exists()) {
            parts.add(Content.ImageFile(imagePath))
        }
        if (!audioPath.isNullOrBlank() && File(audioPath).exists()) {
            parts.add(Content.AudioFile(audioPath))
        }
        val effectiveText = when {
            textPrompt.isNotBlank() -> textPrompt
            !imagePath.isNullOrBlank() -> "Describe and analyze what you see in this image in detail."
            !audioPath.isNullOrBlank() -> "Listen to this audio clip, transcribe what was said, and respond helpfully."
            else -> ""
        }
        if (effectiveText.isNotBlank()) {
            parts.add(Content.Text(effectiveText))
        }

        val contents = Contents.of(parts)
        val startNs = System.nanoTime()
        val acc = StringBuilder()
        var chunkCount = 0

        isStreaming = true
        try {
            conv.sendMessageAsync(contents).collect { chunkMessage ->
                val tokenText = chunkMessage.toString()
                if (tokenText.isNotEmpty()) {
                    acc.append(tokenText)
                    chunkCount++
                    val elapsedSec = max(0.05f, (System.nanoTime() - startNs) / 1_000_000_000f)
                    val tps = chunkCount / elapsedSec
                    emit(InferenceDelta(acc.toString(), tps))
                }
            }
        } catch (ce: CancellationException) {
            runCatching { conv.cancelProcess() }
            throw ce
        } finally {
            isStreaming = false
        }
    }.flowOn(engineDispatcher)

    fun cancelGeneration() {
        scope.launch {
            runCatching { conversation?.cancelProcess() }
        }
    }

    suspend fun persistImageForVision(uri: Uri): String = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "vision_cache").apply { mkdirs() }
        val outFile = File(dir, "img_${System.currentTimeMillis()}.jpg")
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, boundsOpts)
        }
        val maxDim = 896
        var sample = 1
        while (boundsOpts.outWidth / sample > maxDim || boundsOpts.outHeight / sample > maxDim) {
            sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: throw IllegalStateException("Could not decode image")

        try {
            outFile.outputStream().use { out ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
        } finally {
            bmp.recycle()
        }
        outFile.absolutePath
    }

    suspend fun persistCameraBitmapForVision(bitmap: Bitmap): String = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "vision_cache").apply { mkdirs() }
        val outFile = File(dir, "cam_${System.currentTimeMillis()}.jpg")
        outFile.outputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
        }
        outFile.absolutePath
    }

    suspend fun release() {
        withContext(engineDispatcher) {
            mutex.withLock {
                releaseInternal()
            }
        }
    }

    private suspend fun releaseInternal() {
        while (isStreaming) {
            runCatching { conversation?.cancelProcess() }
            delay(80)
        }
        runCatching { conversation?.close() }
        conversation = null
        runCatching { engine?.close() }
        engine = null
        loadedModelPath = null
        _status.value = EngineStatus(isInitialized = false)
    }

    fun shutdownOnCleared() {
        scope.launch {
            mutex.withLock { releaseInternal() }
            executor.shutdown()
        }.invokeOnCompletion { scope.cancel() }
    }

    private fun prepareEngineCacheDir(): String {
        val cacheSubdir = File(context.cacheDir, "litertlm_cache_v21")
        if (!cacheSubdir.exists()) {
            // Clear stale kernel cache entries from older SDK versions cleanly
            context.cacheDir.listFiles()?.forEach { entry ->
                if (entry.isFile && (entry.name.endsWith(".cache") || entry.name.endsWith(".xnnpack"))) {
                    runCatching { entry.delete() }
                }
            }
            cacheSubdir.mkdirs()
        }
        return cacheSubdir.absolutePath
    }

    private fun hasValidMagicHeader(file: File): Boolean {
        return runCatching {
            val expected = GemmaModelSpec.MAGIC_HEADER.toByteArray(Charsets.US_ASCII)
            if (file.length() < expected.size) return@runCatching false
            val buf = ByteArray(expected.size)
            file.inputStream().use { input ->
                val read = input.read(buf)
                read == expected.size && buf.contentEquals(expected)
            }
        }.getOrDefault(false)
    }

    private fun wasGpuCrashedPreviously(): Boolean {
        return runtimeGuardPrefs.getBoolean(KEY_GPU_BLOCKED, false) ||
            runtimeGuardPrefs.getBoolean(KEY_GPU_INIT_IN_PROGRESS, false)
    }

    private fun markGpuInitAttemptStarted() {
        runtimeGuardPrefs.edit()
            .putBoolean(KEY_GPU_INIT_IN_PROGRESS, true)
            .commit()
    }

    private fun markGpuInitAttemptFinished(succeeded: Boolean) {
        runtimeGuardPrefs.edit()
            .putBoolean(KEY_GPU_INIT_IN_PROGRESS, false)
            .apply {
                if (!succeeded) putBoolean(KEY_GPU_BLOCKED, true)
            }
            .commit()
    }

    private fun ensureNativeLibrariesLoaded(): Boolean {
        if (nativePreloaded) return true
        synchronized(nativeLock) {
            if (nativePreloaded) return true
            // Preload liblitertlm_jni.so BEFORE touching LiteRtLmJni so NativeLibraryLoader.isLoaded()
            // succeeds immediately without logging No implementation found for nativeCheckLoaded()
            val jniLoaded = runCatching {
                System.loadLibrary("litertlm_jni")
                true
            }.getOrDefault(false)

            if (jniLoaded) {
                runCatching { Engine.setNativeMinLogSeverity(LogSeverity.ERROR) }
                nativePreloaded = true
                return true
            }

            // Fallback: let Engine's static JNI initializer attempt loading if running outside standard jniLibs
            val fallbackLoaded = runCatching {
                Engine.setNativeMinLogSeverity(LogSeverity.ERROR)
                true
            }.getOrDefault(false)
            nativePreloaded = fallbackLoaded
            return fallbackLoaded
        }
    }

    companion object {
        private const val PREF_RUNTIME_GUARD = "litertlm_runtime_guard"
        private const val KEY_GPU_INIT_IN_PROGRESS = "gpu_init_in_progress"
        private const val KEY_GPU_BLOCKED = "gpu_blocked"

        private val nativeLock = Any()
        @Volatile
        private var nativePreloaded = false
    }
}
