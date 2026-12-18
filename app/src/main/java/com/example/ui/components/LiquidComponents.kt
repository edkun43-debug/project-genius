package com.example.ui.components

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalGlassPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Frosted dark Liquid Glass container with inner specular reflection, crisp translucent border,
 * and soft dynamic accent glow that intensifies on focus or press.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    cornerRadius: Dp = 22.dp,
    glowStrength: Float = 0.34f,
    isHighlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalGlassPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val effectiveGlow by animateFloatAsState(
        targetValue = when {
            isPressed -> (glowStrength * 1.9f).coerceAtMost(0.95f)
            isHighlighted -> (glowStrength * 1.45f).coerceAtMost(0.85f)
            else -> glowStrength
        },
        animationSpec = tween(220),
        label = "glass_glow"
    )

    val borderBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.24f),
            palette.accent.copy(alpha = (0.35f + effectiveGlow * 0.45f).coerceAtMost(0.85f)),
            Color.White.copy(alpha = 0.08f)
        )
    )

    val glowModifier = modifier.drawBehind {
        if (effectiveGlow > 0.01f) {
            drawIntoCanvas { canvas ->
                val paint = Paint().apply {
                    asFrameworkPaint().apply {
                        isAntiAlias = true
                        color = android.graphics.Color.TRANSPARENT
                        setShadowLayer(
                            (18.dp.toPx() * (0.6f + effectiveGlow)),
                            0f,
                            0f,
                            palette.accent.copy(alpha = effectiveGlow * 0.72f).toArgb()
                        )
                    }
                }
                val r = cornerRadius.toPx()
                canvas.drawRoundRect(0f, 0f, size.width, size.height, r, r, paint)
            }
        }
    }

    val innerContent: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.08f),
                            Color.Transparent,
                            palette.accent.copy(alpha = 0.04f)
                        )
                    )
                ),
            content = content
        )
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            color = palette.glassSurface,
            shape = shape,
            border = BorderStroke(1.dp, borderBrush),
            modifier = glowModifier
        ) {
            innerContent()
        }
    } else {
        Surface(
            color = palette.glassSurface,
            shape = shape,
            border = BorderStroke(1.dp, borderBrush),
            modifier = glowModifier
        ) {
            innerContent()
        }
    }
}

/**
 * Full-screen liquid backdrop with blurred ambient orbs in the user's chosen accent color.
 */
@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    intensity: Float = 1.0f
) {
    val palette = LocalGlassPalette.current
    val transition = rememberInfiniteTransition(label = "liquid_backdrop")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(15000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "drift"
    )

    val blurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(56.dp)
    } else {
        Modifier
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .then(blurMod)
    ) {
        val w = size.width
        val h = size.height
        val alphaScale = (0.20f * intensity).coerceIn(0.06f, 0.30f)

        val orb1 = Offset(
            x = w * (0.22f + 0.14f * cos(drift.toDouble()).toFloat()),
            y = h * (0.20f + 0.08f * sin(drift.toDouble()).toFloat())
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.accent.copy(alpha = alphaScale), Color.Transparent),
                center = orb1,
                radius = w * 0.68f
            ),
            center = orb1,
            radius = w * 0.68f
        )

        val orb2 = Offset(
            x = w * (0.80f - 0.12f * sin(drift.toDouble()).toFloat()),
            y = h * (0.74f + 0.08f * cos(drift.toDouble()).toFloat())
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.accentSecondary.copy(alpha = alphaScale * 0.9f), Color.Transparent),
                center = orb2,
                radius = w * 0.62f
            ),
            center = orb2,
            radius = w * 0.62f
        )
    }
}

/**
 * Full-Chat Send Pulse Glow Wave:
 * Whenever pulseTrigger increments (user sends text or image), triggers an expanding
 * radial bloom & ambient edge wave across the entire chat screen in the chosen accent color.
 */
@Composable
fun FullChatSendPulseOverlay(
    pulseTrigger: Int,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val progress = remember { Animatable(1f) }

    LaunchedEffect(pulseTrigger) {
        if (pulseTrigger > 0) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 950, easing = FastOutSlowInEasing)
            )
        }
    }

    val p = progress.value
    if (pulseTrigger > 0 && p < 0.99f) {
        Canvas(modifier = modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val fade = (1f - p)

            // Sweeping upward bloom wave from the composer
            val waveCenterY = h * (0.92f - p * 0.85f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.accent.copy(alpha = 0.28f * fade),
                        palette.accentSecondary.copy(alpha = 0.14f * fade),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, waveCenterY),
                    radius = w * (0.45f + p * 0.95f)
                ),
                center = Offset(w * 0.5f, waveCenterY),
                radius = w * (0.45f + p * 0.95f)
            )

            // Glowing luminous screen perimeter rim that settles smoothly
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        palette.accent.copy(alpha = 0.24f * fade),
                        palette.accent.copy(alpha = 0.08f * fade),
                        palette.accent.copy(alpha = 0.36f * fade)
                    )
                ),
                cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                style = Stroke(width = (6.dp.toPx() * fade).coerceAtLeast(1f))
            )
        }
    }
}

/**
 * Multi-layered organic morphing liquid orb driven by harmonic radial waves.
 */
@Composable
fun LiquidCoreOrb(
    modifier: Modifier = Modifier,
    size: Dp = 84.dp,
    isActive: Boolean = false,
    audioLevel: Float = 0f,
    intensity: Float = 1.0f
) {
    val palette = LocalGlassPalette.current
    val transition = rememberInfiniteTransition(label = "liquid_orb")

    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isActive) 3200 else 6500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_phase"
    )

    val secondaryPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isActive) 2100 else 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_phase_2"
    )

    val smoothAudio by animateFloatAsState(
        targetValue = audioLevel.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = 380f),
        label = "audio_rms"
    )

    val activeBoost by animateFloatAsState(
        targetValue = if (isActive) 1.45f else 1f,
        animationSpec = tween(420),
        label = "active_boost"
    )

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val baseR = (this.size.minDimension / 2f) * (0.68f + smoothAudio * 0.14f)
            val wobble = baseR * (0.085f * intensity * activeBoost + smoothAudio * 0.14f)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.accent.copy(alpha = 0.34f + smoothAudio * 0.22f),
                        palette.accentSecondary.copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = this.size.minDimension * 0.60f
                ),
                center = Offset(cx, cy),
                radius = this.size.minDimension * 0.60f
            )

            val backPath = buildLiquidBlobPath(
                cx = cx,
                cy = cy,
                baseRadius = baseR * 1.03f,
                wobble = wobble * 1.1f,
                phaseA = -secondaryPhase,
                phaseB = phase,
                lobesA = 3,
                lobesB = 5
            )
            drawPath(
                path = backPath,
                brush = Brush.linearGradient(
                    colors = listOf(
                        palette.accentSecondary.copy(alpha = 0.60f),
                        palette.accent.copy(alpha = 0.38f)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(this.size.width, this.size.height)
                )
            )

            val frontPath = buildLiquidBlobPath(
                cx = cx,
                cy = cy,
                baseRadius = baseR,
                wobble = wobble,
                phaseA = phase,
                phaseB = secondaryPhase,
                lobesA = 4,
                lobesB = 3
            )
            drawPath(
                path = frontPath,
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.accent.copy(alpha = 0.96f),
                        palette.accentSecondary.copy(alpha = 0.88f)
                    ),
                    center = Offset(
                        cx + cos(phase.toDouble()).toFloat() * baseR * 0.22f,
                        cy + sin(phase.toDouble()).toFloat() * baseR * 0.22f
                    ),
                    radius = baseR * 1.35f
                )
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.34f),
                        Color.Transparent
                    ),
                    center = Offset(cx - baseR * 0.26f, cy - baseR * 0.28f),
                    radius = baseR * 0.56f
                ),
                center = Offset(cx - baseR * 0.26f, cy - baseR * 0.28f),
                radius = baseR * 0.56f
            )
        }
    }
}

@Composable
fun LiquidThinkingWave(modifier: Modifier = Modifier) {
    val palette = LocalGlassPalette.current
    val transition = rememberInfiniteTransition(label = "thinking_wave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1350, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(16.dp)
    ) {
        val w = size.width
        val midY = size.height / 2f
        val path = Path()
        val steps = 36
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val x = t * w
            val env = sin(t * PI).toFloat()
            val y = midY + sin((t * 4.5f * PI + phase).toDouble()).toFloat() * (size.height * 0.34f) * env
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    palette.accentSecondary.copy(alpha = 0.25f),
                    palette.accent,
                    palette.accentSecondary.copy(alpha = 0.25f)
                )
            ),
            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

@Composable
fun GeniusSplashOverlay(
    statusLabel: String,
    intensity: Float
) {
    val palette = LocalGlassPalette.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassBackdrop(intensity = intensity)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            LiquidCoreOrb(
                size = 118.dp,
                isActive = true,
                intensity = intensity
            )
            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = "genius soulations",
                style = MaterialTheme.typography.displaySmall,
                color = palette.onBackground
            )
            Spacer(modifier = Modifier.height(8.dp))
            LiquidGlassSurface(
                shape = RoundedCornerShape(20.dp),
                cornerRadius = 20.dp,
                glowStrength = 0.45f
            ) {
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.accent,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
        }
    }
}

private fun buildLiquidBlobPath(
    cx: Float,
    cy: Float,
    baseRadius: Float,
    wobble: Float,
    phaseA: Float,
    phaseB: Float,
    lobesA: Int,
    lobesB: Int
): Path {
    val points = 32
    val coords = Array(points) { i ->
        val angle = (i.toFloat() / points) * (2f * PI).toFloat()
        val offset =
            sin((angle * lobesA + phaseA).toDouble()).toFloat() * (wobble * 0.62f) +
                cos((angle * lobesB + phaseB).toDouble()).toFloat() * (wobble * 0.38f)
        val r = baseRadius + offset
        Offset(
            x = cx + cos(angle.toDouble()).toFloat() * r,
            y = cy + sin(angle.toDouble()).toFloat() * r
        )
    }

    val path = Path()
    val firstMid = Offset(
        (coords.last().x + coords[0].x) / 2f,
        (coords.last().y + coords[0].y) / 2f
    )
    path.moveTo(firstMid.x, firstMid.y)
    for (i in coords.indices) {
        val current = coords[i]
        val next = coords[(i + 1) % coords.size]
        val mid = Offset((current.x + next.x) / 2f, (current.y + next.y) / 2f)
        path.quadraticTo(current.x, current.y, mid.x, mid.y)
    }
    path.close()
    return path
}
