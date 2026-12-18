package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.AudioCaptureState
import com.example.data.ai.DeviceTelemetry
import com.example.data.ai.EngineStatus
import com.example.data.ai.GemmaLiteRtEngine
import com.example.data.ai.GemmaModelSpec
import com.example.data.ai.ModelDownloadManager
import com.example.data.ai.ModelDownloadState
import com.example.data.local.ShellPreferences
import com.example.ui.screens.ShellHomeScreen
import com.example.ui.theme.GeniusSoulationsTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EngineLoadSafetyTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @After
    fun tearDown() {
        ModelDownloadManager.getInstance(context).deleteModel()
    }

    @Test
    fun `default preferences use safe cpu backend instead of crashing gpu default`() {
        val prefs = ShellPreferences()
        assertFalse("GPU backend must default to false for device/emulator safety", prefs.useGpuBackend)
    }

    @Test
    fun `loading missing or corrupt model file reports clear error without crashing`() = runBlocking {
        val engine = GemmaLiteRtEngine(context)
        try {
            val badFile = File(context.filesDir, "corrupt.litertlm")
            badFile.writeText("<html>not a model</html>")

            engine.ensureLoaded(
                modelPath = badFile.absolutePath,
                preferGpu = true,
                threads = 4,
                maxTokens = 2048
            )

            val status = engine.status.value
            assertFalse(status.isInitialized)
            assertFalse(status.isInitializing)
            assertNotNull("Expected helpful error message on invalid model", status.error)
        } finally {
            engine.release()
        }
    }

    @Test
    fun `download manager rejects files lacking LITERTLM magic header`() {
        val manager = ModelDownloadManager.getInstance(context)
        val fakeFile = File(context.filesDir, "fake_bad.litertlm")
        fakeFile.writeText("<!DOCTYPE html>404 Not Found")
        assertFalse(manager.hasValidLiteRtLmHeader(fakeFile))

        val validHeaderFile = File(context.filesDir, "valid_header.litertlm")
        validHeaderFile.writeBytes((GemmaModelSpec.MAGIC_HEADER + "\u0001\u0000\u0000\u0000").toByteArray(Charsets.US_ASCII))
        assertTrue(manager.hasValidLiteRtLmHeader(validHeaderFile))
    }

    @Test
    fun `clicking load offline model button invokes initialize and displays engine error`() {
        var loadClicks = 0
        composeTestRule.setContent {
            GeniusSoulationsTheme(accentColorArgb = 0xFFF5B700L) {
                ShellHomeScreen(
                    users = emptyList(),
                    activeUser = null,
                    sessions = emptyList(),
                    activeSessionId = null,
                    messages = emptyList(),
                    downloadState = ModelDownloadState.Ready(
                        modelPath = "/tmp/gemma-4-E2B-it.litertlm",
                        fileSizeBytes = GemmaModelSpec.APPROX_SIZE_BYTES
                    ),
                    engineStatus = EngineStatus(
                        isInitialized = false,
                        isInitializing = false,
                        error = "Model file is incomplete."
                    ),
                    audioState = AudioCaptureState(),
                    isTtsSpeaking = false,
                    preferences = ShellPreferences(),
                    telemetry = DeviceTelemetry.inspect(context, ecoMode = true),
                    searchQuery = "",
                    pendingImagePath = null,
                    isPreparingMedia = false,
                    isGenerating = false,
                    sendPulseCounter = 0,
                    statusBanner = null,
                    onClearStatusBanner = {},
                    onSearchQueryChange = {},
                    onSelectSession = {},
                    onNewChat = {},
                    onTogglePinSession = {},
                    onDeleteSession = {},
                    onSwitchUser = {},
                    onCreateUser = { _, _, _ -> },
                    onSendMessage = { _, _ -> },
                    onStopGeneration = {},
                    onAttachImageUri = {},
                    onAttachCameraBitmap = {},
                    onClearPendingImage = {},
                    onStartAudioRecording = {},
                    onStopAudioRecording = {},
                    onStopTts = {},
                    onSpeakMessage = {},
                    onStartModelDownload = {},
                    onCancelModelDownload = {},
                    onInitializeModel = { loadClicks += 1 },
                    onOpenModelManager = {},
                    onOpenSettings = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Model file is incomplete.").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("load_offline_model_button").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        assertEquals(1, loadClicks)
    }
}
