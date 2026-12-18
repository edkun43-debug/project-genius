package com.example.data.ai

import android.content.Context
import android.net.Uri
import android.os.StatFs
import androidx.annotation.VisibleForTesting
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

sealed interface ModelDownloadState {
    data class Idle(
        val freeBytes: Long,
        val hasEnoughSpace: Boolean
    ) : ModelDownloadState

    data class Downloading(
        val progress: Float,
        val downloadedBytes: Long,
        val totalBytes: Long,
        val speedMbPerSec: Float
    ) : ModelDownloadState

    data object Verifying : ModelDownloadState

    data class Ready(
        val modelPath: String,
        val fileSizeBytes: Long
    ) : ModelDownloadState

    data class Error(
        val message: String,
        val freeBytes: Long,
        val hasEnoughSpace: Boolean
    ) : ModelDownloadState
}

class ModelDownloadManager private constructor(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val _state = MutableStateFlow<ModelDownloadState>(computeInitialState())
    val state: StateFlow<ModelDownloadState> = _state.asStateFlow()

    private val downloadMutex = Mutex()
    private val cancelRequested = AtomicBoolean(false)

    @Volatile
    private var activeCall: okhttp3.Call? = null

    fun refreshState() {
        val current = _state.value
        if (current is ModelDownloadState.Downloading || current is ModelDownloadState.Verifying) return
        _state.value = computeInitialState()
    }

    fun isDownloadActive(): Boolean {
        val current = _state.value
        return current is ModelDownloadState.Downloading || current is ModelDownloadState.Verifying
    }

    fun getAvailableStorageBytes(): Long {
        return runCatching {
            val stat = StatFs(context.filesDir.absolutePath)
            stat.availableBytes
        }.getOrDefault(0L)
    }

    private fun computeInitialState(): ModelDownloadState {
        val file = GemmaModelSpec.modelFile(context)
        if (file.exists() && file.length() >= GemmaModelSpec.MIN_VALID_FILE_BYTES && hasValidLiteRtLmHeader(file)) {
            return ModelDownloadState.Ready(
                modelPath = file.absolutePath,
                fileSizeBytes = file.length()
            )
        }
        val free = getAvailableStorageBytes()
        return ModelDownloadState.Idle(
            freeBytes = free,
            hasEnoughSpace = free >= GemmaModelSpec.MIN_REQUIRED_FREE_BYTES
        )
    }

    internal fun hasValidLiteRtLmHeader(file: java.io.File): Boolean {
        return runCatching {
            val expected = GemmaModelSpec.MAGIC_HEADER.toByteArray(Charsets.US_ASCII)
            if (!file.exists() || file.length() < expected.size) return@runCatching false
            val header = ByteArray(expected.size)
            file.inputStream().use { input ->
                val read = input.read(header)
                read == expected.size && header.contentEquals(expected)
            }
        }.getOrDefault(false)
    }

    suspend fun downloadModel(): Result<String> = downloadModelFromUrl()

    @VisibleForTesting
    internal suspend fun downloadModelFromUrl(
        url: String = GemmaModelSpec.DIRECT_DOWNLOAD_URL,
        minValidFileBytes: Long = GemmaModelSpec.MIN_VALID_FILE_BYTES,
        minHardFreeBytes: Long = 2_550_000_000L
    ): Result<String> = withContext(Dispatchers.IO) {
        downloadMutex.withLock {
            val targetFile = GemmaModelSpec.modelFile(context)
            val enforceMagicHeader = minValidFileBytes >= 1_000_000L
            if (targetFile.exists() &&
                targetFile.length() >= minValidFileBytes &&
                (!enforceMagicHeader || hasValidLiteRtLmHeader(targetFile))
            ) {
                _state.value = ModelDownloadState.Ready(
                    modelPath = targetFile.absolutePath,
                    fileSizeBytes = targetFile.length()
                )
                return@withLock Result.success(targetFile.absolutePath)
            }
            if (targetFile.exists() && enforceMagicHeader && !hasValidLiteRtLmHeader(targetFile)) {
                runCatching { targetFile.delete() }
            }

            val partFile = GemmaModelSpec.partFile(context)
            val existingPartBytes = if (partFile.exists() && partFile.length() > 0L) partFile.length() else 0L
            val free = getAvailableStorageBytes()
            val remainingNeeded = (minHardFreeBytes - existingPartBytes).coerceAtLeast(150_000_000L)
            if (free > 0L && free < remainingNeeded) {
                val freeGb = free / (1024f * 1024f * 1024f)
                val msg = String.format(
                    Locale.US,
                    "Not enough free storage to fit Gemma 4 E2B (~2.5 GB needed, %.2f GB available).",
                    freeGb
                )
                _state.value = ModelDownloadState.Error(msg, free, false)
                return@withLock Result.failure(IllegalStateException(msg))
            }

            cancelRequested.set(false)
            _state.value = ModelDownloadState.Downloading(
                progress = (existingPartBytes.toFloat() / GemmaModelSpec.APPROX_SIZE_BYTES.toFloat()).coerceIn(0f, 0.99f),
                downloadedBytes = existingPartBytes,
                totalBytes = GemmaModelSpec.APPROX_SIZE_BYTES,
                speedMbPerSec = 0f
            )

            try {
                var resumeOffset = existingPartBytes
                var response = executeRequest(url, resumeOffset)

                // Handle 416 Range Not Satisfiable by restarting cleanly from 0
                if (response.code == 416 && resumeOffset > 0L) {
                    response.close()
                    runCatching { partFile.delete() }
                    resumeOffset = 0L
                    response = executeRequest(url, 0L)
                }

                response.use { resp ->
                    if (!resp.isSuccessful) {
                        val errMsg = "Download failed (HTTP ${resp.code}). You can retry or open the direct Hugging Face link in your browser."
                        val freeNow = getAvailableStorageBytes()
                        _state.value = ModelDownloadState.Error(
                            message = errMsg,
                            freeBytes = freeNow,
                            hasEnoughSpace = freeNow >= GemmaModelSpec.MIN_REQUIRED_FREE_BYTES
                        )
                        return@withLock Result.failure(IllegalStateException(errMsg))
                    }

                    val body = resp.body ?: throw IllegalStateException("Empty response body")
                    val isResumed = resp.code == 206 && resumeOffset > 0L
                    val baseBytes = if (isResumed) resumeOffset else 0L
                    if (!isResumed && resumeOffset > 0L) {
                        runCatching { partFile.delete() }
                    }

                    val remainingLength = body.contentLength()
                    val expectedTotal = if (remainingLength > 0L) {
                        baseBytes + remainingLength
                    } else {
                        GemmaModelSpec.APPROX_SIZE_BYTES
                    }

                    _state.value = ModelDownloadState.Downloading(
                        progress = (baseBytes.toFloat() / expectedTotal.toFloat()).coerceIn(0f, 0.99f),
                        downloadedBytes = baseBytes,
                        totalBytes = expectedTotal,
                        speedMbPerSec = 0f
                    )

                    val buffer = ByteArray(64 * 1024)
                    var downloaded = baseBytes
                    var sessionBytes = 0L
                    var emittedFirstChunk = false
                    val startNs = System.nanoTime()
                    var lastUiUpdateNs = startNs

                    body.byteStream().use { input ->
                        FileOutputStream(partFile, isResumed).use { output ->
                            while (isActive && !cancelRequested.get()) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloaded += read
                                sessionBytes += read

                                val nowNs = System.nanoTime()
                                if (!emittedFirstChunk || nowNs - lastUiUpdateNs >= 200_000_000L) {
                                    emittedFirstChunk = true
                                    val elapsedSec = ((nowNs - startNs) / 1_000_000_000f).coerceAtLeast(0.05f)
                                    val mbPerSec = (sessionBytes / (1024f * 1024f)) / elapsedSec
                                    val pct = (downloaded.toFloat() / expectedTotal.toFloat()).coerceIn(0f, 0.99f)
                                    _state.value = ModelDownloadState.Downloading(
                                        progress = pct,
                                        downloadedBytes = downloaded,
                                        totalBytes = expectedTotal,
                                        speedMbPerSec = mbPerSec
                                    )
                                    lastUiUpdateNs = nowNs
                                }
                            }
                            output.flush()
                        }
                    }

                    if (!isActive || cancelRequested.get()) {
                        runCatching { partFile.delete() }
                        _state.value = computeInitialState()
                        return@withLock Result.failure(CancellationException("Download cancelled"))
                    }

                    _state.value = ModelDownloadState.Verifying

                    if (downloaded < minValidFileBytes || (enforceMagicHeader && !hasValidLiteRtLmHeader(partFile))) {
                        runCatching { partFile.delete() }
                        val freeNow = getAvailableStorageBytes()
                        val msg = if (downloaded < minValidFileBytes) {
                            "Downloaded file was too small (${formatBytes(downloaded)}). Check connection or use the direct browser link."
                        } else {
                            "Downloaded file is not a valid Gemma 4 E2B .litertlm bundle. Please retry download."
                        }
                        _state.value = ModelDownloadState.Error(
                            message = msg,
                            freeBytes = freeNow,
                            hasEnoughSpace = freeNow >= GemmaModelSpec.MIN_REQUIRED_FREE_BYTES
                        )
                        return@withLock Result.failure(IllegalStateException(msg))
                    }

                    if (targetFile.exists()) targetFile.delete()
                    if (!partFile.renameTo(targetFile)) {
                        partFile.copyTo(targetFile, overwrite = true)
                        partFile.delete()
                    }

                    _state.value = ModelDownloadState.Ready(
                        modelPath = targetFile.absolutePath,
                        fileSizeBytes = targetFile.length()
                    )
                    Result.success(targetFile.absolutePath)
                }
            } catch (ce: CancellationException) {
                runCatching { partFile.delete() }
                _state.value = computeInitialState()
                Result.failure(ce)
            } catch (t: Throwable) {
                if (cancelRequested.get()) {
                    runCatching { partFile.delete() }
                    _state.value = computeInitialState()
                    return@withLock Result.failure(CancellationException("Download cancelled"))
                }
                // Keep .part file on transient network drop so Retry resumes cleanly!
                val freeNow = getAvailableStorageBytes()
                val msg = t.message ?: "Network error while downloading Gemma 4 E2B."
                _state.value = ModelDownloadState.Error(
                    message = "Download paused: $msg",
                    freeBytes = freeNow,
                    hasEnoughSpace = freeNow >= GemmaModelSpec.MIN_REQUIRED_FREE_BYTES
                )
                Result.failure(t)
            } finally {
                activeCall = null
            }
        }
    }

    private fun executeRequest(url: String, offsetBytes: Long): okhttp3.Response {
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", "GeniusSoulations-Android/1.0")
        if (offsetBytes > 0L) {
            builder.header("Range", "bytes=$offsetBytes-")
        }
        val call = client.newCall(builder.build())
        activeCall = call
        return call.execute()
    }

    suspend fun importLocalModelFile(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        _state.value = ModelDownloadState.Verifying
        val targetFile = GemmaModelSpec.modelFile(context)
        val partFile = GemmaModelSpec.partFile(context)
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(partFile).use { out ->
                    input.copyTo(out, 64 * 1024)
                }
            } ?: throw IllegalStateException("Cannot open selected file")

            if (partFile.length() < GemmaModelSpec.MIN_VALID_FILE_BYTES || !hasValidLiteRtLmHeader(partFile)) {
                partFile.delete()
                throw IllegalStateException("Selected file does not match Gemma 4 E2B (~2.58 GB .litertlm).")
            }
            if (targetFile.exists()) targetFile.delete()
            if (!partFile.renameTo(targetFile)) {
                partFile.copyTo(targetFile, overwrite = true)
                partFile.delete()
            }
            _state.value = ModelDownloadState.Ready(targetFile.absolutePath, targetFile.length())
            Result.success(targetFile.absolutePath)
        } catch (t: Throwable) {
            runCatching { partFile.delete() }
            val freeNow = getAvailableStorageBytes()
            _state.value = ModelDownloadState.Error(
                message = t.message ?: "Failed to import local .litertlm file",
                freeBytes = freeNow,
                hasEnoughSpace = freeNow >= GemmaModelSpec.MIN_REQUIRED_FREE_BYTES
            )
            Result.failure(t)
        }
    }

    fun cancelDownload(job: Job? = null) {
        cancelRequested.set(true)
        runCatching { activeCall?.cancel() }
        job?.cancel()
        runCatching { GemmaModelSpec.partFile(context).delete() }
        _state.value = computeInitialState()
    }

    fun deleteModel() {
        cancelRequested.set(true)
        runCatching { activeCall?.cancel() }
        runCatching { GemmaModelSpec.partFile(context).delete() }
        runCatching { GemmaModelSpec.modelFile(context).delete() }
        _state.value = computeInitialState()
    }

    companion object {
        @Volatile
        private var instance: ModelDownloadManager? = null

        fun getInstance(context: Context): ModelDownloadManager {
            val appCtx = context.applicationContext ?: context
            val existing = instance
            if (existing != null && existing.context.filesDir == appCtx.filesDir) {
                return existing
            }
            return synchronized(this) {
                val cur = instance
                if (cur != null && cur.context.filesDir == appCtx.filesDir) {
                    cur
                } else {
                    ModelDownloadManager(appCtx).also { instance = it }
                }
            }
        }

        fun formatBytes(bytes: Long): String {
            if (bytes <= 0L) return "0 MB"
            val gb = bytes / (1024.0 * 1024.0 * 1024.0)
            val mb = bytes / (1024.0 * 1024.0)
            return if (gb >= 1.0) String.format(Locale.US, "%.2f GB", gb) else String.format(Locale.US, "%.1f MB", mb)
        }
    }
}
