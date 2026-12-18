package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.GeniusSplashOverlay
import com.example.ui.screens.ModelManagerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShellHomeScreen
import com.example.ui.theme.GeniusSoulationsTheme
import com.example.ui.viewmodel.AmberViewModel

private const val ROUTE_SHELL_HOME = "shell_home"
private const val ROUTE_MODEL_MANAGER = "model_manager"
private const val ROUTE_SETTINGS = "settings"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GeniusSoulationsApp()
        }
    }
}

@Composable
fun GeniusSoulationsApp(viewModel: AmberViewModel = viewModel()) {
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val users by viewModel.users.collectAsStateWithLifecycle()
    val activeUser by viewModel.activeUser.collectAsStateWithLifecycle()
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val activeSessionId by viewModel.activeSessionId.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val downloadState by viewModel.downloadState.collectAsStateWithLifecycle()
    val engineStatus by viewModel.engineStatus.collectAsStateWithLifecycle()
    val audioState by viewModel.audioState.collectAsStateWithLifecycle()
    val isTtsSpeaking by viewModel.isTtsSpeaking.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val pendingImagePath by viewModel.pendingImagePath.collectAsStateWithLifecycle()
    val isPreparingMedia by viewModel.isPreparingMedia.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isGenerating.collectAsStateWithLifecycle()
    val sendPulseCounter by viewModel.sendPulseCounter.collectAsStateWithLifecycle()
    val showSplash by viewModel.showSplash.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    val navController = rememberNavController()

    GeniusSoulationsTheme(accentColorArgb = preferences.accentColorArgb) {
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = ROUTE_SHELL_HOME,
                enterTransition = { fadeIn() },
                exitTransition = { fadeOut() }
            ) {
                composable(ROUTE_SHELL_HOME) {
                    ShellHomeScreen(
                        users = users,
                        activeUser = activeUser,
                        sessions = sessions,
                        activeSessionId = activeSessionId,
                        messages = messages,
                        downloadState = downloadState,
                        engineStatus = engineStatus,
                        audioState = audioState,
                        isTtsSpeaking = isTtsSpeaking,
                        preferences = preferences,
                        telemetry = telemetry,
                        searchQuery = searchQuery,
                        pendingImagePath = pendingImagePath,
                        isPreparingMedia = isPreparingMedia,
                        isGenerating = isGenerating,
                        sendPulseCounter = sendPulseCounter,
                        statusBanner = statusBanner,
                        onClearStatusBanner = viewModel::clearStatusBanner,
                        onSearchQueryChange = viewModel::updateSearchQuery,
                        onSelectSession = viewModel::selectSession,
                        onNewChat = viewModel::startNewChat,
                        onTogglePinSession = viewModel::togglePinSession,
                        onDeleteSession = viewModel::deleteSession,
                        onSwitchUser = viewModel::switchUser,
                        onCreateUser = viewModel::createUserProfile,
                        onSendMessage = viewModel::sendMessage,
                        onStopGeneration = viewModel::stopGeneration,
                        onAttachImageUri = viewModel::attachImageUri,
                        onAttachCameraBitmap = viewModel::attachCameraBitmap,
                        onClearPendingImage = viewModel::clearPendingImage,
                        onStartAudioRecording = viewModel::startAudioRecording,
                        onStopAudioRecording = viewModel::stopAudioRecording,
                        onStopTts = viewModel::stopTts,
                        onSpeakMessage = viewModel::speakResponseWithTts,
                        onStartModelDownload = viewModel::startModelDownload,
                        onCancelModelDownload = viewModel::cancelModelDownload,
                        onInitializeModel = viewModel::initializeReadyModelIfNeeded,
                        onOpenModelManager = { navController.navigate(ROUTE_MODEL_MANAGER) },
                        onOpenSettings = { navController.navigate(ROUTE_SETTINGS) }
                    )
                }

                composable(ROUTE_MODEL_MANAGER) {
                    ModelManagerScreen(
                        downloadState = downloadState,
                        engineStatus = engineStatus,
                        telemetry = telemetry,
                        liquidIntensity = preferences.liquidIntensity,
                        onStartDownload = viewModel::startModelDownload,
                        onCancelDownload = viewModel::cancelModelDownload,
                        onImportLocalModel = viewModel::importLocalGemmaFile,
                        onDeleteModel = viewModel::deleteDownloadedModel,
                        onInitializeModel = viewModel::initializeReadyModelIfNeeded,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(ROUTE_SETTINGS) {
                    SettingsScreen(
                        preferences = preferences,
                        users = users,
                        activeUser = activeUser,
                        onSetAccentColorArgb = viewModel::setAccentColorArgb,
                        onSetLiquidIntensity = viewModel::setLiquidIntensity,
                        onSetVoiceAutoSpeak = viewModel::setVoiceAutoSpeak,
                        onSetUseGpuBackend = viewModel::setUseGpuBackend,
                        onSetEcoPhoneMode = viewModel::setEcoPhoneMode,
                        onSetShowTelemetryChips = viewModel::setShowTelemetryChips,
                        onSwitchUser = viewModel::switchUser,
                        onCreateUser = viewModel::createUserProfile,
                        onDeleteUser = viewModel::deleteUser,
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            AnimatedVisibility(
                visible = showSplash,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                GeniusSplashOverlay(
                    statusLabel = "Gemma 4 E2B • Single-Model Offline Agent",
                    intensity = preferences.liquidIntensity
                )
            }
        }
    }
}
