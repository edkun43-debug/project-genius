package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.geniusPreferences: DataStore<Preferences> by preferencesDataStore(
    name = "genius_soulations_settings"
)

data class ShellPreferences(
    val accentColorArgb: Long = 0xFFF5B700L, // Default: Luminous Dark Yellow / Amber
    val voiceAutoSpeak: Boolean = false,
    val liquidIntensity: Float = 1.0f,
    val useGpuBackend: Boolean = false,
    val ecoPhoneMode: Boolean = true,
    val showTelemetryChips: Boolean = true
)

class PreferencesStore(private val context: Context) {

    private object Keys {
        val ACCENT_COLOR_ARGB = longPreferencesKey("accent_color_argb")
        val VOICE_AUTO_SPEAK = booleanPreferencesKey("voice_auto_speak")
        val LIQUID_INTENSITY = floatPreferencesKey("liquid_intensity")
        val USE_GPU_BACKEND = booleanPreferencesKey("use_gpu_backend_v2")
        val ECO_PHONE_MODE = booleanPreferencesKey("eco_phone_mode")
        val SHOW_TELEMETRY_CHIPS = booleanPreferencesKey("show_telemetry_chips")
    }

    val preferences: Flow<ShellPreferences> = context.geniusPreferences.data.map { prefs ->
        ShellPreferences(
            accentColorArgb = prefs[Keys.ACCENT_COLOR_ARGB] ?: 0xFFF5B700L,
            voiceAutoSpeak = prefs[Keys.VOICE_AUTO_SPEAK] ?: false,
            liquidIntensity = prefs[Keys.LIQUID_INTENSITY] ?: 1.0f,
            useGpuBackend = prefs[Keys.USE_GPU_BACKEND] ?: false,
            ecoPhoneMode = prefs[Keys.ECO_PHONE_MODE] ?: true,
            showTelemetryChips = prefs[Keys.SHOW_TELEMETRY_CHIPS] ?: true
        )
    }

    suspend fun setAccentColorArgb(argb: Long) {
        context.geniusPreferences.edit { it[Keys.ACCENT_COLOR_ARGB] = argb }
    }

    suspend fun setVoiceAutoSpeak(enabled: Boolean) {
        context.geniusPreferences.edit { it[Keys.VOICE_AUTO_SPEAK] = enabled }
    }

    suspend fun setLiquidIntensity(intensity: Float) {
        context.geniusPreferences.edit { it[Keys.LIQUID_INTENSITY] = intensity.coerceIn(0.3f, 1.5f) }
    }

    suspend fun setUseGpuBackend(enabled: Boolean) {
        context.geniusPreferences.edit { it[Keys.USE_GPU_BACKEND] = enabled }
    }

    suspend fun setEcoPhoneMode(enabled: Boolean) {
        context.geniusPreferences.edit { it[Keys.ECO_PHONE_MODE] = enabled }
    }

    suspend fun setShowTelemetryChips(enabled: Boolean) {
        context.geniusPreferences.edit { it[Keys.SHOW_TELEMETRY_CHIPS] = enabled }
    }
}
