package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ai.AudioCaptureState
import com.example.ui.theme.LocalGlassPalette

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VoiceAudioSheet(
    audioState: AudioCaptureState,
    isTtsSpeaking: Boolean,
    liquidIntensity: Float,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onStopTts: () -> Unit,
    onSendAudioToGemma: (prompt: String, audioPath: String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var optionalInstruction by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = {
            onStopRecording()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = palette.glassElevated,
        contentColor = palette.onSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LiquidGlassSurface(
                    shape = RoundedCornerShape(20.dp),
                    cornerRadius = 20.dp,
                    glowStrength = 0.4f,
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.GraphicEq,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Audio Input → Gemma 4 E2B",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(onClick = {
                    onStopRecording()
                    onDismiss()
                }) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = palette.onSurfaceMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            LiquidCoreOrb(
                size = 156.dp,
                isActive = audioState.isRecording || isTtsSpeaking,
                audioLevel = audioState.rmsLevel,
                intensity = liquidIntensity
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = when {
                    audioState.isRecording -> "Recording (${audioState.durationSec}s)…"
                    audioState.recordedFilePath != null -> "Audio Clip Ready (${audioState.durationSec}s)"
                    isTtsSpeaking -> "Speaking Gemma 4 E2B Reply…"
                    else -> "Voice Input for Gemma 4 E2B"
                },
                style = MaterialTheme.typography.headlineSmall,
                color = palette.onBackground
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = audioState.error
                    ?: "Audio is sent directly to Gemma 4 E2B offline. Responses are spoken via Android System TTS.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.onSurfaceMuted,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = optionalInstruction,
                onValueChange = { optionalInstruction = it },
                placeholder = {
                    Text(
                        text = "Optional instruction (e.g., \"Transcribe and summarize\")",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.borderLight,
                    focusedTextColor = palette.onBackground,
                    unfocusedTextColor = palette.onBackground
                ),
                shape = RoundedCornerShape(16.dp),
                maxLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("voice_instruction_input")
            )

            Spacer(modifier = Modifier.height(18.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
            ) {
                if (isTtsSpeaking) {
                    Button(
                        onClick = onStopTts,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.glassSurface,
                            contentColor = palette.onBackground
                        ),
                        shape = CircleShape,
                        modifier = Modifier
                            .heightIn(min = 52.dp)
                            .testTag("voice_stop_tts_button")
                    ) {
                        Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Mute TTS", maxLines = 1)
                    }
                }

                LiquidGlassSurface(
                    shape = CircleShape,
                    cornerRadius = 34.dp,
                    glowStrength = if (audioState.isRecording) 0.90f else 0.55f,
                    isHighlighted = audioState.isRecording,
                    onClick = {
                        if (audioState.isRecording) onStopRecording() else onStartRecording()
                    },
                    modifier = Modifier
                        .size(68.dp)
                        .testTag("voice_mic_toggle_button")
                ) {
                    Box(
                        modifier = Modifier.size(68.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (audioState.isRecording) Icons.Filled.Stop else Icons.Filled.Mic,
                            contentDescription = stringResource(R.string.cd_voice_assistant),
                            tint = palette.accent,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                val recordedPath = audioState.recordedFilePath
                Button(
                    onClick = {
                        if (!recordedPath.isNullOrBlank()) {
                            onSendAudioToGemma(optionalInstruction, recordedPath)
                            onDismiss()
                        }
                    },
                    enabled = !audioState.isRecording && !recordedPath.isNullOrBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent
                    ),
                    shape = CircleShape,
                    modifier = Modifier
                        .heightIn(min = 52.dp)
                        .testTag("voice_send_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Send Audio", maxLines = 1)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
