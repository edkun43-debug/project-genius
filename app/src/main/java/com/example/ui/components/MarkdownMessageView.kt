package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.ChatMessageEntity
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalGlassPalette
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatMessageItem(
    message: ChatMessageEntity,
    isStreaming: Boolean,
    isNewestUserMessage: Boolean,
    showTelemetryChip: Boolean,
    onSpeakAloud: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val clipboard = LocalClipboardManager.current

    if (message.role == "USER") {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.End
        ) {
            LiquidGlassSurface(
                shape = RoundedCornerShape(22.dp, 22.dp, 6.dp, 22.dp),
                cornerRadius = 22.dp,
                glowStrength = if (isNewestUserMessage) 0.58f else 0.24f,
                isHighlighted = isNewestUserMessage,
                modifier = Modifier.widthIn(max = 320.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    if (!message.imagePath.isNullOrBlank()) {
                        AsyncImage(
                            model = File(message.imagePath),
                            contentDescription = "Attached image for Gemma 4 E2B",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 120.dp, max = 210.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    if (!message.audioPath.isNullOrBlank()) {
                        Surface(
                            color = palette.accent.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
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
                                    text = "Audio Clip → Gemma 4 E2B",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.onBackground
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    Text(
                        text = message.content,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.onBackground
                    )
                }
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(palette.accent)
                )
                Text(
                    text = "Gemma 4 E2B",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.onBackground
                )
                if (showTelemetryChip && message.tokensPerSec > 0.5f) {
                    Surface(
                        color = palette.glassElevated,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, palette.borderLight)
                    ) {
                        Text(
                            text = "${message.tokensPerSec.toInt()} tok/s · offline",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LiquidGlassSurface(
                shape = RoundedCornerShape(20.dp),
                cornerRadius = 20.dp,
                glowStrength = if (isStreaming) 0.42f else 0.16f,
                isHighlighted = isStreaming,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    if (isStreaming && message.content.isBlank()) {
                        LiquidThinkingWave(modifier = Modifier.padding(vertical = 6.dp))
                    } else {
                        StructuredMarkdownBlock(
                            markdown = message.content,
                            onCopyCode = { code -> clipboard.setText(AnnotatedString(code)) }
                        )
                        if (isStreaming) {
                            Spacer(modifier = Modifier.height(8.dp))
                            LiquidThinkingWave()
                        }
                    }

                    if (!isStreaming && message.content.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            IconButton(
                                onClick = { clipboard.setText(AnnotatedString(message.content)) }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = stringResource(R.string.cd_copy_code),
                                    tint = palette.onSurfaceMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { onSpeakAloud(message.content) }
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                                    contentDescription = stringResource(R.string.cd_read_aloud),
                                    tint = palette.accent,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private sealed interface MdSegment {
    data class Prose(val text: String) : MdSegment
    data class CodeBlock(val lang: String, val code: String) : MdSegment
}

@Composable
private fun StructuredMarkdownBlock(
    markdown: String,
    onCopyCode: (String) -> Unit
) {
    val palette = LocalGlassPalette.current
    val segments = parseMarkdownSegments(markdown)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        segments.forEach { segment ->
            when (segment) {
                is MdSegment.CodeBlock -> {
                    Surface(
                        color = palette.codeBackground,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, palette.borderAccent.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(palette.glassElevated)
                                    .padding(start = 12.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = segment.lang.ifBlank { "code" },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.accent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                )
                                IconButton(onClick = { onCopyCode(segment.code) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.ContentCopy,
                                        contentDescription = stringResource(R.string.cd_copy_code),
                                        tint = palette.onSurfaceMuted,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                            Text(
                                text = segment.code,
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono),
                                color = palette.onSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(14.dp)
                            )
                        }
                    }
                }
                is MdSegment.Prose -> {
                    val lines = segment.text.lines()
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        lines.forEach { line ->
                            val trimmed = line.trimStart()
                            when {
                                trimmed.startsWith("### ") -> {
                                    Text(
                                        text = formatInlineStyles(trimmed.removePrefix("### "), palette.accent, palette.codeBackground),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.onBackground,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                                trimmed.startsWith("## ") -> {
                                    Text(
                                        text = formatInlineStyles(trimmed.removePrefix("## "), palette.accent, palette.codeBackground),
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = palette.onBackground,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                                trimmed.startsWith("> ") -> {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(IntrinsicSize.Min)
                                            .padding(vertical = 2.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(3.dp)
                                                .fillMaxHeight()
                                                .background(palette.accent, RoundedCornerShape(2.dp))
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = formatInlineStyles(trimmed.removePrefix("> "), palette.accent, palette.codeBackground),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = palette.onSurfaceMuted
                                        )
                                    }
                                }
                                trimmed.isNotBlank() -> {
                                    Text(
                                        text = formatInlineStyles(line, palette.accent, palette.codeBackground),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = palette.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun parseMarkdownSegments(input: String): List<MdSegment> {
    val result = mutableListOf<MdSegment>()
    val regex = Regex("```([a-zA-Z0-9_-]*)\\n([\\s\\S]*?)```")
    var cursor = 0
    for (match in regex.findAll(input)) {
        if (match.range.first > cursor) {
            val prose = input.substring(cursor, match.range.first).trim()
            if (prose.isNotEmpty()) result.add(MdSegment.Prose(prose))
        }
        val lang = match.groupValues[1].trim()
        val code = match.groupValues[2].trimEnd()
        result.add(MdSegment.CodeBlock(lang, code))
        cursor = match.range.last + 1
    }
    if (cursor < input.length) {
        val tail = input.substring(cursor).trim()
        if (tail.isNotEmpty()) result.add(MdSegment.Prose(tail))
    }
    if (result.isEmpty() && input.isNotBlank()) {
        result.add(MdSegment.Prose(input))
    }
    return result
}

private fun formatInlineStyles(
    text: String,
    accent: androidx.compose.ui.graphics.Color,
    codeBg: androidx.compose.ui.graphics.Color
): AnnotatedString = buildAnnotatedString {
    val tokenRegex = Regex("(\\*\\*[^*]+\\*\\*|`[^`]+`|_[^_]+_)")
    var idx = 0
    for (m in tokenRegex.findAll(text)) {
        if (m.range.first > idx) append(text.substring(idx, m.range.first))
        val raw = m.value
        when {
            raw.startsWith("**") && raw.endsWith("**") -> {
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                    append(raw.substring(2, raw.length - 2))
                }
            }
            raw.startsWith("`") && raw.endsWith("`") -> {
                withStyle(SpanStyle(fontFamily = JetBrainsMono, color = accent, background = codeBg)) {
                    append(" ${raw.substring(1, raw.length - 1)} ")
                }
            }
            raw.startsWith("_") && raw.endsWith("_") -> {
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                    append(raw.substring(1, raw.length - 1))
                }
            }
            else -> append(raw)
        }
        idx = m.range.last + 1
    }
    if (idx < text.length) append(text.substring(idx))
}
