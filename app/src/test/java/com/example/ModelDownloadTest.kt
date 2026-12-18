package com.example

import android.content.Context
import android.content.Intent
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
import com.example.data.ai.GemmaModelSpec
import com.example.data.ai.ModelDownloadManager
import com.example.data.ai.ModelDownloadService
import com.example.data.ai.ModelDownloadState
import com.example.data.local.ShellPreferences
import com.example.ui.screens.ModelManagerScreen
import com.example.ui.screens.ShellHomeScreen
import com.example.ui.theme.GeniusSoulationsTheme
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.net.InetSocketAddress

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ModelDownloadTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @After
    fun tearDown() {
        ModelDownloadManager.getInstance(context).deleteModel()
    }

    @Test
    fun `clicking download button on home gate screen invokes start download`() {
        var downloadTriggered = 0
        composeTestRule.setContent {
            GeniusSoulationsTheme(accentColorArgb = 0xFFF5B700L) {
                ShellHomeScreen(
                    users = emptyList(),
                    activeUser = null,
                    sessions = emptyList(),
                    activeSessionId = null,
                    messages = emptyList(),
                    downloadState = ModelDownloadState.Idle(
                        freeBytes = 10_000_000_000L,
                        hasEnoughSpace = true
                    ),
                    engineStatus = EngineStatus(),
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
                    onStartModelDownload = { downloadTriggered += 1 },
                    onCancelModelDownload = {},
                    onInitializeModel = {},
                    onOpenModelManager = {},
                    onOpenSettings = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("download_local_ai_model_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("download_local_ai_model_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals(1, downloadTriggered)
    }

    @Test
    fun `clicking download button on model manager screen invokes start download`() {
        var downloadTriggered = 0
        composeTestRule.setContent {
            GeniusSoulationsTheme(accentColorArgb = 0xFFF5B700L) {
                ModelManagerScreen(
                    downloadState = ModelDownloadState.Idle(
                        freeBytes = 10_000_000_000L,
                        hasEnoughSpace = true
                    ),
                    engineStatus = EngineStatus(),
                    telemetry = DeviceTelemetry.inspect(context, ecoMode = true),
                    liquidIntensity = 1.0f,
                    onStartDownload = { downloadTriggered += 1 },
                    onCancelDownload = {},
                    onImportLocalModel = {},
                    onDeleteModel = {},
                    onInitializeModel = {},
                    onBack = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("download_local_ai_model_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("download_local_ai_model_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals(1, downloadTriggered)
    }

    @Test
    fun `home gate shows live downloading progress and cancel button`() {
        var cancelled = 0
        composeTestRule.setContent {
            GeniusSoulationsTheme(accentColorArgb = 0xFFF5B700L) {
                ShellHomeScreen(
                    users = emptyList(),
                    activeUser = null,
                    sessions = emptyList(),
                    activeSessionId = null,
                    messages = emptyList(),
                    downloadState = ModelDownloadState.Downloading(
                        progress = 0.42f,
                        downloadedBytes = 1_000_000_000L,
                        totalBytes = 2_481_831_936L,
                        speedMbPerSec = 18.5f
                    ),
                    engineStatus = EngineStatus(),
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
                    onCancelModelDownload = { cancelled += 1 },
                    onInitializeModel = {},
                    onOpenModelManager = {},
                    onOpenSettings = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Downloading… 42%").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("cancel_download_button").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, cancelled)
    }

    @Test
    fun `download manager follows redirect downloads model file and supports range resume`() = runBlocking {
        val manager = ModelDownloadManager.getInstance(context)
        manager.deleteModel()

        val payload = ByteArray(128 * 1024) { index -> (index % 251).toByte() }
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/resolve/main/gemma-4-E2B-it.litertlm") { exchange ->
            exchange.responseHeaders.add("Location", "/cdn/model.litertlm")
            exchange.sendResponseHeaders(302, -1)
            exchange.close()
        }
        server.createContext("/cdn/model.litertlm") { exchange ->
            val range = exchange.requestHeaders.getFirst("Range")
            if (range != null && range.startsWith("bytes=")) {
                val start = range.removePrefix("bytes=").substringBefore("-").toInt()
                val slice = payload.copyOfRange(start, payload.size)
                exchange.responseHeaders.add("Content-Range", "bytes $start-${payload.lastIndex}/${payload.size}")
                exchange.sendResponseHeaders(206, slice.size.toLong())
                exchange.responseBody.use { it.write(slice) }
            } else {
                exchange.sendResponseHeaders(200, payload.size.toLong())
                exchange.responseBody.use { it.write(payload) }
            }
        }
        server.start()

        try {
            val baseUrl = "http://127.0.0.1:${server.address.port}/resolve/main/gemma-4-E2B-it.litertlm"

            // 1. Fresh download via 302 redirect
            val fullResult = manager.downloadModelFromUrl(
                url = baseUrl,
                minValidFileBytes = payload.size.toLong(),
                minHardFreeBytes = 1024L
            )
            assertTrue("Expected full download success, got $fullResult", fullResult.isSuccess)
            val savedFile = GemmaModelSpec.modelFile(context)
            assertTrue(savedFile.exists())
            assertArrayEquals(payload, savedFile.readBytes())
            assertTrue(manager.state.value is ModelDownloadState.Ready)

            // 2. Resumed HTTP 206 download from existing .part file
            manager.deleteModel()
            val partFile = GemmaModelSpec.partFile(context)
            val splitOffset = 40_000
            partFile.writeBytes(payload.copyOfRange(0, splitOffset))

            val resumeResult = manager.downloadModelFromUrl(
                url = baseUrl,
                minValidFileBytes = payload.size.toLong(),
                minHardFreeBytes = 1024L
            )
            assertTrue("Expected resumed download success, got $resumeResult", resumeResult.isSuccess)
            assertArrayEquals(payload, GemmaModelSpec.modelFile(context).readBytes())
            assertFalse("Temporary .part file should be cleaned up", partFile.exists())
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun `foreground download service stays running when started from idle state`() {
        val manager = ModelDownloadManager.getInstance(context)
        manager.deleteModel()

        val controller = Robolectric.buildService(
            ModelDownloadService::class.java,
            Intent(context, ModelDownloadService::class.java).apply {
                action = ModelDownloadService.ACTION_START_DOWNLOAD
            }
        )
        val service = controller.create().startCommand(0, 1).get()

        // Ensure the premature stopSelf-on-Idle race no longer kills the service on startCommand!
        val shadowService = shadowOf(service)
        assertFalse("Service must not immediately stop itself on startup", shadowService.isStoppedBySelf)

        // Cancel cleanly to avoid leaving background sockets running in the test JVM
        ModelDownloadService.cancel(context)
        controller.destroy()
    }
}
