package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AudioCaptureState
import com.example.data.ai.AudioInputRecorder
import com.example.data.ai.DeviceTelemetry
import com.example.data.ai.EngineStatus
import com.example.data.ai.GemmaLiteRtEngine
import com.example.data.ai.GemmaModelSpec
import com.example.data.ai.ModelDownloadManager
import com.example.data.ai.ModelDownloadService
import com.example.data.ai.ModelDownloadState
import com.example.data.ai.PhoneOptimizationProfile
import com.example.data.ai.TtsSpeaker
import com.example.data.local.AmberDatabase
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ChatSessionEntity
import com.example.data.local.PreferencesStore
import com.example.data.local.ShellPreferences
import com.example.data.local.UserProfileEntity
import com.example.data.repository.AmberRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class AmberViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AmberDatabase.getInstance(application)
    private val repository = AmberRepository(db.amberDao())
    private val prefsStore = PreferencesStore(application)
    private val downloadManager = ModelDownloadManager.getInstance(application)
    private val gemmaEngine = GemmaLiteRtEngine(application)
    private val audioRecorder = AudioInputRecorder(application)
    private val ttsSpeaker = TtsSpeaker(application)

    val preferences: StateFlow<ShellPreferences> = prefsStore.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ShellPreferences())

    val users: StateFlow<List<UserProfileEntity>> = repository.users
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeUser: StateFlow<UserProfileEntity?> = repository.activeUser
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val downloadState: StateFlow<ModelDownloadState> = downloadManager.state
    val engineStatus: StateFlow<EngineStatus> = gemmaEngine.status
    val audioState: StateFlow<AudioCaptureState> = audioRecorder.state
    val isTtsSpeaking: StateFlow<Boolean> = ttsSpeaker.isSpeaking

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val sessions: StateFlow<List<ChatSessionEntity>> = combine(activeUser, _searchQuery) { user, query ->
        user?.id to query
    }.flatMapLatest { (userId, query) ->
        if (userId == null) flowOf(emptyList())
        else repository.observeSessions(userId, query)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeSessionId = MutableStateFlow<Long?>(null)
    val activeSessionId: StateFlow<Long?> = _activeSessionId.asStateFlow()

    val messages: StateFlow<List<ChatMessageEntity>> = _activeSessionId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else repository.observeMessages(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _telemetry = MutableStateFlow(DeviceTelemetry.inspect(application, ecoMode = true))
    val telemetry: StateFlow<PhoneOptimizationProfile> = _telemetry.asStateFlow()

    private val _pendingImagePath = MutableStateFlow<String?>(null)
    val pendingImagePath: StateFlow<String?> = _pendingImagePath.asStateFlow()

    private val _isPreparingMedia = MutableStateFlow(false)
    val isPreparingMedia: StateFlow<Boolean> = _isPreparingMedia.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _sendPulseCounter = MutableStateFlow(0)
    val sendPulseCounter: StateFlow<Int> = _sendPulseCounter.asStateFlow()

    private val _showSplash = MutableStateFlow(true)
    val showSplash: StateFlow<Boolean> = _showSplash.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private var generationJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureDefaultUser()
            refreshTelemetry()
            val currentDl = downloadManager.state.value
            if (currentDl is ModelDownloadState.Ready) {
                val prefs = prefsStore.preferences.first()
                gemmaEngine.ensureLoaded(
                    modelPath = currentDl.modelPath,
                    preferGpu = prefs.useGpuBackend,
                    threads = _telemetry.value.recommendedThreads,
                    maxTokens = _telemetry.value.recommendedContext
                )
            }
            delay(900)
            _showSplash.value = false
        }

        // Auto-initialize Gemma 4 E2B whenever background ModelDownloadService finishes
        viewModelScope.launch {
            var wasDownloading = false
            downloadManager.state.collect { dl ->
                if (dl is ModelDownloadState.Downloading || dl is ModelDownloadState.Verifying) {
                    wasDownloading = true
                } else if (dl is ModelDownloadState.Ready && wasDownloading) {
                    wasDownloading = false
                    _statusBanner.value = "Gemma 4 E2B downloaded! Initializing offline engine…"
                    gemmaEngine.ensureLoaded(
                        modelPath = dl.modelPath,
                        preferGpu = preferences.value.useGpuBackend,
                        threads = _telemetry.value.recommendedThreads,
                        maxTokens = _telemetry.value.recommendedContext
                    )
                }
            }
        }
    }

    fun isModelReadyForInference(): Boolean {
        return downloadState.value is ModelDownloadState.Ready && engineStatus.value.isInitialized
    }

    fun refreshTelemetry() {
        _telemetry.value = DeviceTelemetry.inspect(getApplication(), preferences.value.ecoPhoneMode)
        downloadManager.refreshState()
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectSession(sessionId: Long) {
        viewModelScope.launch {
            _activeSessionId.value = sessionId
            if (engineStatus.value.isInitialized) {
                gemmaEngine.resetConversation()
            }
        }
    }

    fun startNewChat() {
        generationJob?.cancel()
        gemmaEngine.cancelGeneration()
        _isGenerating.value = false
        _activeSessionId.value = null
        _pendingImagePath.value = null
        audioRecorder.clearRecordedAudio()
        viewModelScope.launch {
            if (engineStatus.value.isInitialized) {
                gemmaEngine.resetConversation()
            }
        }
    }

    fun togglePinSession(session: ChatSessionEntity) {
        viewModelScope.launch { repository.togglePinSession(session) }
    }

    fun deleteSession(sessionId: Long) {
        viewModelScope.launch {
            if (_activeSessionId.value == sessionId) {
                _activeSessionId.value = null
            }
            repository.deleteSession(sessionId)
        }
    }

    // Download & Manage single Gemma 4 E2B model via Foreground Service (continues in background)
    fun startModelDownload() {
        if (downloadManager.isDownloadActive()) return
        val serviceStarted = ModelDownloadService.start(getApplication())
        if (!serviceStarted) {
            viewModelScope.launch {
                downloadManager.downloadModel()
            }
        }
    }

    fun cancelModelDownload() {
        ModelDownloadService.cancel(getApplication())
    }

    fun importLocalGemmaFile(uri: Uri) {
        viewModelScope.launch {
            val result = downloadManager.importLocalModelFile(uri)
            result.onSuccess { path ->
                _statusBanner.value = "Imported Gemma 4 E2B locally. Initializing…"
                gemmaEngine.ensureLoaded(
                    modelPath = path,
                    preferGpu = preferences.value.useGpuBackend,
                    threads = _telemetry.value.recommendedThreads,
                    maxTokens = _telemetry.value.recommendedContext
                )
            }.onFailure {
                _statusBanner.value = it.message ?: "Import failed"
            }
        }
    }

    fun deleteDownloadedModel() {
        generationJob?.cancel()
        gemmaEngine.cancelGeneration()
        _isGenerating.value = false
        viewModelScope.launch {
            gemmaEngine.release()
            downloadManager.deleteModel()
            _statusBanner.value = "Removed gemma-4-E2B-it.litertlm from device storage"
        }
    }

    fun initializeReadyModelIfNeeded() {
        val dl = downloadState.value
        if (dl is ModelDownloadState.Ready && !engineStatus.value.isInitialized && !engineStatus.value.isInitializing) {
            viewModelScope.launch {
                refreshTelemetry()
                gemmaEngine.ensureLoaded(
                    modelPath = dl.modelPath,
                    preferGpu = preferences.value.useGpuBackend,
                    threads = _telemetry.value.recommendedThreads,
                    maxTokens = _telemetry.value.recommendedContext
                )
            }
        }
    }

    // Media attachments routed strictly to Gemma 4 E2B
    fun attachImageUri(uri: Uri) {
        if (!isModelReadyForInference()) {
            _statusBanner.value = "Download Gemma 4 E2B first to use offline image recognition."
            return
        }
        viewModelScope.launch {
            _isPreparingMedia.value = true
            runCatching { gemmaEngine.persistImageForVision(uri) }
                .onSuccess { path -> _pendingImagePath.value = path }
                .onFailure { _statusBanner.value = "Failed to load image: ${it.message}" }
            _isPreparingMedia.value = false
        }
    }

    fun attachCameraBitmap(bitmap: Bitmap) {
        if (!isModelReadyForInference()) {
            _statusBanner.value = "Download Gemma 4 E2B first to use camera vision."
            return
        }
        viewModelScope.launch {
            _isPreparingMedia.value = true
            runCatching { gemmaEngine.persistCameraBitmapForVision(bitmap) }
                .onSuccess { path -> _pendingImagePath.value = path }
                .onFailure { _statusBanner.value = "Failed to save camera frame: ${it.message}" }
            _isPreparingMedia.value = false
        }
    }

    fun clearPendingImage() {
        _pendingImagePath.value = null
    }

    fun sendMessage(rawPrompt: String, audioFilePath: String? = null) {
        if (!isModelReadyForInference()) {
            _statusBanner.value = "Please download Gemma 4 E2B first before chatting."
            return
        }
        if (_isGenerating.value) return

        val trimmed = rawPrompt.trim()
        val imgPath = _pendingImagePath.value
        val validAudio = audioFilePath?.takeIf { File(it).exists() }
        if (trimmed.isEmpty() && imgPath == null && validAudio == null) return

        val displayPrompt = when {
            trimmed.isNotEmpty() -> trimmed
            imgPath != null -> "Analyze this image."
            else -> "Listen to this voice message."
        }

        // Trigger full-chat glow wave pulse!
        _sendPulseCounter.value += 1

        generationJob = viewModelScope.launch {
            val user = activeUser.value ?: run {
                repository.ensureDefaultUser()
                repository.activeUser.first()
            } ?: return@launch

            val sessionId = _activeSessionId.value ?: run {
                val title = deriveTitle(displayPrompt, imgPath != null, validAudio != null)
                val newId = repository.createChatSession(user.id, title)
                _activeSessionId.value = newId
                newId
            }

            repository.insertMessage(
                ChatMessageEntity(
                    sessionId = sessionId,
                    role = "USER",
                    content = displayPrompt,
                    imagePath = imgPath,
                    audioPath = validAudio,
                    modelName = GemmaModelSpec.SHORT_NAME
                )
            )
            _pendingImagePath.value = null
            audioRecorder.clearRecordedAudio()

            val assistantMsgId = repository.insertMessage(
                ChatMessageEntity(
                    sessionId = sessionId,
                    role = "ASSISTANT",
                    content = "",
                    modelName = GemmaModelSpec.SHORT_NAME
                )
            )

            _isGenerating.value = true
            var finalOutput = ""

            try {
                gemmaEngine.sendMultimodalPrompt(
                    textPrompt = trimmed,
                    imagePath = imgPath,
                    audioPath = validAudio
                ).collect { delta ->
                    finalOutput = delta.accumulatedText
                    repository.updateMessageContent(
                        messageId = assistantMsgId,
                        content = delta.accumulatedText,
                        tokensPerSec = delta.tokensPerSec
                    )
                }
            } catch (_: CancellationException) {
                if (finalOutput.isBlank()) {
                    repository.updateMessageContent(assistantMsgId, "Stopped.", 0f)
                }
            } catch (err: Throwable) {
                val errorText = "Gemma 4 E2B execution note: ${err.message ?: "inference interrupted"}"
                finalOutput = errorText
                repository.updateMessageContent(assistantMsgId, errorText, 0f)
            } finally {
                _isGenerating.value = false
            }

            if (preferences.value.voiceAutoSpeak && finalOutput.isNotBlank()) {
                ttsSpeaker.speak(finalOutput)
            }
        }
    }

    fun stopGeneration() {
        gemmaEngine.cancelGeneration()
        generationJob?.cancel()
        generationJob = null
        _isGenerating.value = false
    }

    // Audio Input & System TTS
    fun startAudioRecording() {
        if (!isModelReadyForInference()) {
            _statusBanner.value = "Download Gemma 4 E2B first to use voice input."
            return
        }
        ttsSpeaker.stop()
        audioRecorder.startRecording()
    }

    fun stopAudioRecording() {
        audioRecorder.stopRecording()
    }

    fun clearRecordedAudio() {
        audioRecorder.clearRecordedAudio()
    }

    fun speakResponseWithTts(text: String) {
        ttsSpeaker.speak(text)
    }

    fun stopTts() {
        ttsSpeaker.stop()
    }

    // User Profiles
    fun createUserProfile(name: String, avatarColorHex: String, bio: String) {
        viewModelScope.launch {
            _activeSessionId.value = null
            _pendingImagePath.value = null
            repository.createUserProfile(name, avatarColorHex, bio)
            if (engineStatus.value.isInitialized) gemmaEngine.resetConversation()
        }
    }

    fun switchUser(userId: Long) {
        viewModelScope.launch {
            stopGeneration()
            _activeSessionId.value = null
            _pendingImagePath.value = null
            repository.switchUser(userId)
            if (engineStatus.value.isInitialized) gemmaEngine.resetConversation()
        }
    }

    fun deleteUser(userId: Long) {
        viewModelScope.launch {
            _activeSessionId.value = null
            repository.deleteUser(userId)
        }
    }

    // Settings
    fun setAccentColorArgb(argb: Long) {
        viewModelScope.launch { prefsStore.setAccentColorArgb(argb) }
    }

    fun setLiquidIntensity(intensity: Float) {
        viewModelScope.launch { prefsStore.setLiquidIntensity(intensity) }
    }

    fun setVoiceAutoSpeak(enabled: Boolean) {
        viewModelScope.launch { prefsStore.setVoiceAutoSpeak(enabled) }
    }

    fun setUseGpuBackend(enabled: Boolean) {
        viewModelScope.launch {
            val effective = enabled && DeviceTelemetry.isGpuDelegateSupported()
            if (enabled && !effective) {
                _statusBanner.value = "GPU OpenCL acceleration unavailable on this device; using safe CPU mode."
            }
            prefsStore.setUseGpuBackend(effective)
            val dl = downloadState.value
            if (dl is ModelDownloadState.Ready) {
                gemmaEngine.release()
                gemmaEngine.ensureLoaded(
                    modelPath = dl.modelPath,
                    preferGpu = effective,
                    threads = _telemetry.value.recommendedThreads,
                    maxTokens = _telemetry.value.recommendedContext
                )
            }
        }
    }

    fun setEcoPhoneMode(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setEcoPhoneMode(enabled)
            refreshTelemetry()
        }
    }

    fun setShowTelemetryChips(enabled: Boolean) {
        viewModelScope.launch { prefsStore.setShowTelemetryChips(enabled) }
    }

    private fun deriveTitle(prompt: String, hasImage: Boolean, hasAudio: Boolean): String {
        if (hasImage && prompt == "Analyze this image.") return "Image Analysis"
        if (hasAudio && prompt == "Listen to this voice message.") return "Voice Input"
        val clean = prompt.replace('\n', ' ').trim()
        return if (clean.length <= 36) clean else clean.take(34).trimEnd() + "…"
    }

    override fun onCleared() {
        super.onCleared()
        audioRecorder.release()
        ttsSpeaker.release()
        gemmaEngine.shutdownOnCleared()
    }
}
