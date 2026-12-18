package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

data class AccentGlowPreset(
    val id: String,
    val name: String,
    val argb: Long
)

data class LiquidGlassPalette(
    val accent: Color,
    val accentSecondary: Color,
    val onAccent: Color,
    val background: Color,
    val glassSurface: Color,
    val glassElevated: Color,
    val glassInput: Color,
    val userBubble: Color,
    val codeBackground: Color,
    val onBackground: Color,
    val onSurface: Color,
    val onSurfaceMuted: Color,
    val borderLight: Color,
    val borderAccent: Color
)

object AccentGlowPresets {
    val all = listOf(
        AccentGlowPreset("amber_gold", "Amber Gold", 0xFFF5B700L),
        AccentGlowPreset("electric_cyan", "Electric Cyan", 0xFF00E5FFL),
        AccentGlowPreset("neon_violet", "Neon Violet", 0xFFA855F7L),
        AccentGlowPreset("emerald_mint", "Emerald Mint", 0xFF10B981L),
        AccentGlowPreset("rose_magenta", "Rose Magenta", 0xFFF43F5EL),
        AccentGlowPreset("cobalt_blue", "Cobalt Blue", 0xFF3B82F6L),
        AccentGlowPreset("sunset_coral", "Sunset Coral", 0xFFFB7185L),
        AccentGlowPreset("molten_copper", "Molten Copper", 0xFFE07A5FL)
    )

    fun buildPalette(accentArgb: Long): LiquidGlassPalette {
        val accent = Color(accentArgb)
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(accentArgb.toInt(), hsv)
        hsv[0] = (hsv[0] + 24f) % 360f
        hsv[1] = (hsv[1] * 0.85f).coerceIn(0.25f, 1f)
        hsv[2] = (hsv[2] * 0.72f).coerceIn(0.35f, 0.9f)
        val secondary = Color(android.graphics.Color.HSVToColor(hsv))
        val onAccent = if (accent.luminance() > 0.45f) Color(0xFF0B0D12) else Color(0xFFF9FAFB)

        return LiquidGlassPalette(
            accent = accent,
            accentSecondary = secondary,
            onAccent = onAccent,
            background = Color(0xFF090B10),
            glassSurface = Color(0xFF141822).copy(alpha = 0.72f),
            glassElevated = Color(0xFF1B202E).copy(alpha = 0.82f),
            glassInput = Color(0xFF161B26).copy(alpha = 0.85f),
            userBubble = Color(0xFF1E2433).copy(alpha = 0.78f),
            codeBackground = Color(0xFF0D1017),
            onBackground = Color(0xFFF4F6FA),
            onSurface = Color(0xFFE5E9F2),
            onSurfaceMuted = Color(0xFF9AA3B5),
            borderLight = Color.White.copy(alpha = 0.14f),
            borderAccent = accent.copy(alpha = 0.42f)
        )
    }
}
