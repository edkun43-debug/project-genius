package com.example.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

val LocalGlassPalette = staticCompositionLocalOf {
    AccentGlowPresets.buildPalette(0xFFF5B700L)
}

private val GlassShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun GeniusSoulationsTheme(
    accentColorArgb: Long,
    content: @Composable () -> Unit
) {
    val rawPalette = AccentGlowPresets.buildPalette(accentColorArgb)
    val animatedAccent by animateColorAsState(rawPalette.accent, tween(300), label = "accent")
    val animatedSecondary by animateColorAsState(rawPalette.accentSecondary, tween(300), label = "sec")

    val palette = rawPalette.copy(
        accent = animatedAccent,
        accentSecondary = animatedSecondary,
        borderAccent = animatedAccent.copy(alpha = 0.45f)
    )

    val colorScheme = darkColorScheme(
        primary = palette.accent,
        onPrimary = palette.onAccent,
        primaryContainer = palette.accent.copy(alpha = 0.20f),
        onPrimaryContainer = palette.onBackground,
        secondary = palette.accentSecondary,
        onSecondary = palette.onAccent,
        background = palette.background,
        onBackground = palette.onBackground,
        surface = palette.glassSurface,
        onSurface = palette.onSurface,
        surfaceVariant = palette.glassElevated,
        onSurfaceVariant = palette.onSurfaceMuted,
        outline = palette.borderLight
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = false
                controller.isAppearanceLightNavigationBars = false
            }
        }
    }

    CompositionLocalProvider(LocalGlassPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AmberTypography,
            shapes = GlassShapes,
            content = content
        )
    }
}
