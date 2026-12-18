package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.ShellPreferences
import com.example.data.local.UserProfileEntity
import com.example.ui.components.LiquidCoreOrb
import com.example.ui.components.LiquidGlassBackdrop
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.theme.AccentGlowPresets
import com.example.ui.theme.LocalGlassPalette
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    preferences: ShellPreferences,
    users: List<UserProfileEntity>,
    activeUser: UserProfileEntity?,
    onSetAccentColorArgb: (Long) -> Unit,
    onSetLiquidIntensity: (Float) -> Unit,
    onSetVoiceAutoSpeak: (Boolean) -> Unit,
    onSetUseGpuBackend: (Boolean) -> Unit,
    onSetEcoPhoneMode: (Boolean) -> Unit,
    onSetShowTelemetryChips: (Boolean) -> Unit,
    onSwitchUser: (Long) -> Unit,
    onCreateUser: (name: String, colorHex: String, bio: String) -> Unit,
    onDeleteUser: (Long) -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalGlassPalette.current
    var showNewUserDialog by remember { mutableStateOf(false) }

    // Custom HSV color state synchronized with persisted accentColorArgb
    val initialHsv = remember(preferences.accentColorArgb) {
        FloatArray(3).also {
            android.graphics.Color.colorToHSV(preferences.accentColorArgb.toInt(), it)
        }
    }
    var customHue by remember(preferences.accentColorArgb) { mutableFloatStateOf(initialHsv[0]) }
    var customSat by remember(preferences.accentColorArgb) { mutableFloatStateOf(initialHsv[1]) }
    var customVal by remember(preferences.accentColorArgb) { mutableFloatStateOf(initialHsv[2].coerceAtLeast(0.45f)) }

    Scaffold(
        containerColor = palette.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "genius soulations",
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.onBackground
                        )
                        Text(
                            text = "Liquid Glass Glow & Offline Settings",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.accent
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = palette.onBackground
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LiquidGlassBackdrop(intensity = preferences.liquidIntensity)

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Section 1: Accent / Glow Color Picker (Presets + Custom)
                item {
                    SectionHeader(
                        icon = Icons.Outlined.Palette,
                        title = "Accent & Glow Color Picker"
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    LiquidGlassSurface(
                        glowStrength = 0.45f,
                        isHighlighted = true,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = "Curated Liquid Glow Presets",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.onSurface
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AccentGlowPresets.all.forEach { preset ->
                                    val presetColor = Color(preset.argb)
                                    val isSelected = preferences.accentColorArgb == preset.argb
                                    Surface(
                                        onClick = { onSetAccentColorArgb(preset.argb) },
                                        color = palette.glassElevated,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) presetColor else palette.borderLight
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("glow_preset_${preset.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(presetColor),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (isSelected) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Check,
                                                        contentDescription = null,
                                                        tint = Color.Black,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = preset.name,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = palette.onBackground
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            // Custom Color Picker sliders
                            val customColorInt = android.graphics.Color.HSVToColor(
                                floatArrayOf(customHue, customSat, customVal)
                            )
                            val customHex = String.format("#%06X", 0xFFFFFF and customColorInt)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Custom Glow Color",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.onBackground,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(Color(customColorInt))
                                            .border(1.5.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = customHex,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.accent
                                    )
                                }
                            }

                            // Hue Bar Preview + Slider
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                Color.Red,
                                                Color.Yellow,
                                                Color.Green,
                                                Color.Cyan,
                                                Color.Blue,
                                                Color.Magenta,
                                                Color.Red
                                            )
                                        )
                                    )
                            )
                            Slider(
                                value = customHue,
                                onValueChange = { h ->
                                    customHue = h
                                    val argb = (android.graphics.Color.HSVToColor(
                                        floatArrayOf(h, customSat, customVal)
                                    ).toLong() and 0xFFFFFFFFL)
                                    onSetAccentColorArgb(argb)
                                },
                                valueRange = 0f..360f,
                                colors = SliderDefaults.colors(
                                    thumbColor = Color(customColorInt),
                                    activeTrackColor = Color(customColorInt)
                                ),
                                modifier = Modifier.testTag("custom_hue_slider")
                            )

                            Text(
                                text = "Saturation (${(customSat * 100).toInt()}%) · Brightness (${(customVal * 100).toInt()}%)",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.onSurfaceMuted
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Slider(
                                    value = customSat,
                                    onValueChange = { s ->
                                        customSat = s
                                        val argb = (android.graphics.Color.HSVToColor(
                                            floatArrayOf(customHue, s, customVal)
                                        ).toLong() and 0xFFFFFFFFL)
                                        onSetAccentColorArgb(argb)
                                    },
                                    valueRange = 0.2f..1f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = palette.accent,
                                        activeTrackColor = palette.accent
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                                Slider(
                                    value = customVal,
                                    onValueChange = { v ->
                                        customVal = v
                                        val argb = (android.graphics.Color.HSVToColor(
                                            floatArrayOf(customHue, customSat, v)
                                        ).toLong() and 0xFFFFFFFFL)
                                        onSetAccentColorArgb(argb)
                                    },
                                    valueRange = 0.45f..1f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = palette.accent,
                                        activeTrackColor = palette.accent
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // Section 2: Liquid Glass & Gemma 4 E2B Engine Tuning
                item {
                    SectionHeader(
                        icon = Icons.Outlined.Tune,
                        title = "Liquid Glass & Gemma 4 E2B Runtime"
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    LiquidGlassSurface(
                        glowStrength = 0.30f,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                LiquidCoreOrb(
                                    size = 56.dp,
                                    isActive = true,
                                    intensity = preferences.liquidIntensity
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Liquid Animation Intensity (${String.format(Locale.US, "%.1fx", preferences.liquidIntensity)})",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.onBackground
                                    )
                                    Slider(
                                        value = preferences.liquidIntensity,
                                        onValueChange = onSetLiquidIntensity,
                                        valueRange = 0.3f..1.5f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = palette.accent,
                                            activeTrackColor = palette.accent
                                        ),
                                        modifier = Modifier.testTag("liquid_intensity_slider")
                                    )
                                }
                            }

                            SettingSwitchRow(
                                title = "Experimental GPU Acceleration",
                                subtitle = "CPU is default & fastest to start; enable GPU only on supported OpenCL devices",
                                checked = preferences.useGpuBackend,
                                onCheckedChange = onSetUseGpuBackend,
                                testTag = "gpu_backend_switch"
                            )

                            SettingSwitchRow(
                                title = "Auto-Speak Gemma Replies (System TTS)",
                                subtitle = "Use Android TTS to speak text generated by Gemma 4 E2B",
                                checked = preferences.voiceAutoSpeak,
                                onCheckedChange = onSetVoiceAutoSpeak,
                                testTag = "voice_autospeak_switch"
                            )

                            SettingSwitchRow(
                                title = "Phone Eco-RAM Optimization",
                                subtitle = "Cap CPU threads to balance battery and thermals",
                                checked = preferences.ecoPhoneMode,
                                onCheckedChange = onSetEcoPhoneMode,
                                testTag = "eco_mode_switch"
                            )

                            SettingSwitchRow(
                                title = "Show Speed Telemetry Badges",
                                subtitle = "Display offline tokens/sec on Gemma 4 E2B replies",
                                checked = preferences.showTelemetryChips,
                                onCheckedChange = onSetShowTelemetryChips,
                                testTag = "telemetry_chips_switch"
                            )
                        }
                    }
                }

                // Section 3: Local Offline User Profiles
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeader(
                            icon = Icons.Outlined.Person,
                            title = "Offline User Profiles (${users.size})",
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        )
                        TextButton(
                            onClick = { showNewUserDialog = true },
                            modifier = Modifier.testTag("settings_add_user_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp), tint = palette.accent)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("New User", color = palette.accent)
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    LiquidGlassSurface(
                        glowStrength = 0.22f,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            users.forEach { user ->
                                val isCurrent = user.id == activeUser?.id
                                Surface(
                                    onClick = { onSwitchUser(user.id) },
                                    color = if (isCurrent) palette.accent.copy(alpha = 0.16f) else palette.glassElevated,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isCurrent) palette.accent else palette.borderLight
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val avatarColor = parseHexColor(user.avatarColorHex, palette.accent)
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(avatarColor),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = user.name.take(1).uppercase(),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = Color.Black
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = user.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = palette.onBackground
                                            )
                                            Text(
                                                text = if (isCurrent) "Active workspace · private saved chats" else user.bio,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.onSurfaceMuted
                                            )
                                        }
                                        if (users.size > 1) {
                                            IconButton(onClick = { onDeleteUser(user.id) }) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Delete,
                                                    contentDescription = "Delete user profile",
                                                    tint = palette.onSurfaceMuted,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }

    if (showNewUserDialog) {
        CreateUserProfileDialog(
            onDismiss = { showNewUserDialog = false },
            onCreate = { name, colorHex, bio ->
                onCreateUser(name, colorHex, bio)
                showNewUserDialog = false
            }
        )
    }
}

@Composable
private fun SectionHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = palette.onBackground
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val palette = LocalGlassPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = palette.onBackground)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.onSurfaceMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
fun CreateUserProfileDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, colorHex: String, bio: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("Offline Workspace") }
    val avatarColors = listOf("#F5B700", "#00E5FF", "#A855F7", "#10B981", "#F43F5E", "#3B82F6")
    var selectedHex by remember { mutableStateOf(avatarColors.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Offline User Profile") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("User Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("Workspace Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Avatar Badge Color", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    avatarColors.forEach { hex ->
                        val c = parseHexColor(hex, Color(0xFFF5B700))
                        Surface(
                            onClick = { selectedHex = hex },
                            shape = CircleShape,
                            color = c,
                            border = if (selectedHex == hex) BorderStroke(2.5.dp, Color.White) else null,
                            modifier = Modifier.size(34.dp)
                        ) {}
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name, selectedHex, bio) },
                enabled = name.isNotBlank()
            ) {
                Text("Create Profile")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

fun parseHexColor(hex: String, fallback: Color): Color {
    return runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrDefault(fallback)
}
