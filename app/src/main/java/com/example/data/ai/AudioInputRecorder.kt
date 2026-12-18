package com.example.data.ai

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

data class AudioCaptureState(
    val isRecording: Boolean = false,
    val rmsLevel: Float = 0f,
    val durationSec: Int = 0,
    val recordedFilePath: String? = null,
    val error: String? = null
)

/**
 * Pure raw PCM->WAV audio recorder for routing voice/audio input directly
 * into Gemma 4 E2B (.litertlm) with zero secondary cloud/speech APIs.
 */
class AudioInputRecorder(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var recordingJob: Job? = null
    private var audioRecord: AudioRecord? = null

    private val _state = MutableStateFlow(AudioCaptureState())
    val state: StateFlow<AudioCaptureState> = _state.asStateFlow()

    @SuppressLint("MissingPermission")
    fun startRecording() {
        if (_state.value.isRecording) return

        val sampleRate = 16_000
        val channelConfig = AudioFormat.CHANNEL_IN_MONO
        val audioFormat = AudioFormat.ENCODING_PCM_16BIT
        val minBuffer = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat)
            .coerceAtLeast(4096)

        val recorder = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                channelConfig,
                audioFormat,
                minBuffer * 2
            )
        }.getOrNull()

        if (recorder == null || recorder.state != AudioRecord.STATE_INITIALIZED) {
            _state.value = AudioCaptureState(
                isRecording = false,
                error = "Microphone hardware unavailable on this device."
            )
            runCatching { recorder?.release() }
            return
        }

        audioRecord = recorder
        _state.value = AudioCaptureState(isRecording = true, rmsLevel = 0f, durationSec = 0)

        recordingJob = scope.launch {
            val pcmOut = ByteArrayOutputStream()
            val shortBuffer = ShortArray(minBuffer / 2)
            val byteBuffer = ByteArray(shortBuffer.size * 2)
            val startMs = System.currentTimeMillis()

            try {
                recorder.startRecording()
                while (isActive && _state.value.isRecording) {
                    val read = recorder.read(shortBuffer, 0, shortBuffer.size)
                    if (read > 0) {
                        var sumSq = 0.0
                        for (i in 0 until read) {
                            val s = shortBuffer[i]
                            sumSq += s.toDouble() * s.toDouble()
                            byteBuffer[i * 2] = (s.toInt() and 0xFF).toByte()
                            byteBuffer[i * 2 + 1] = ((s.toInt() shr 8) and 0xFF).toByte()
                        }
                        pcmOut.write(byteBuffer, 0, read * 2)
                        val rms = sqrt(sumSq / read).toFloat()
                        val normalized = (rms / 6500f).coerceIn(0f, 1f)
                        val elapsed = ((System.currentTimeMillis() - startMs) / 1000L).toInt()
                        _state.value = _state.value.copy(
                            rmsLevel = normalized,
                            durationSec = elapsed
                        )
                    }
                }
            } catch (t: Throwable) {
                _state.value = _state.value.copy(
                    isRecording = false,
                    error = t.message ?: "Audio capture error"
                )
            } finally {
                runCatching { recorder.stop() }
                runCatching { recorder.release() }
                audioRecord = null

                val pcmBytes = pcmOut.toByteArray()
                if (pcmBytes.isNotEmpty()) {
                    val dir = File(context.filesDir, "audio_cache").apply { mkdirs() }
                    val wavFile = File(dir, "voice_${System.currentTimeMillis()}.wav")
                    writeWavFile(wavFile, pcmBytes, sampleRate, channels = 1, bitsPerSample = 16)
                    _state.value = _state.value.copy(
                        isRecording = false,
                        rmsLevel = 0f,
                        recordedFilePath = wavFile.absolutePath
                    )
                } else {
                    _state.value = _state.value.copy(isRecording = false, rmsLevel = 0f)
                }
            }
        }
    }

    fun stopRecording() {
        _state.value = _state.value.copy(isRecording = false)
    }

    fun clearRecordedAudio() {
        _state.value = AudioCaptureState()
    }

    fun release() {
        _state.value = AudioCaptureState()
        recordingJob?.cancel()
        runCatching { audioRecord?.stop() }
        runCatching { audioRecord?.release() }
    }

    private fun writeWavFile(
        file: File,
        pcmData: ByteArray,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int
    ) {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + pcmData.size)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM subchunk size
            putShort(1) // PCM audio format
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort((channels * bitsPerSample / 8).toShort())
            putShort(bitsPerSample.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(pcmData.size)
        }.array()

        FileOutputStream(file).use { out ->
            out.write(header)
            out.write(pcmData)
        }
    }
}
