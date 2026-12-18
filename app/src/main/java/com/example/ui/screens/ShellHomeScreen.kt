package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ai.AudioCaptureState
import com.example.data.ai.EngineStatus
import com.example.data.ai.ModelDownloadState
import com.example.data.ai.PhoneOptimizationProfile
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ChatSessionEntity
import com.example.data.local.ShellPreferences
import com.example.data.local.UserProfileEntity
import com.example.ui.components.ChatMessageItem
import com.example.ui.components.FullChatSendPulseOverlay
import com.example.ui.components.LiquidCoreOrb
import com.example.ui.components.LiquidGlassBackdrop
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.VoiceAudioSheet
import com.example.ui.theme.LocalGlassPalette
import kotlinx.coroutines.launch
import java.io.File
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShellHomeScreen(
    users: List<UserProfileEntity>,
    activeUser: UserProfileEntity?,
    sessions: List<ChatSessionEntity>,
    activeSessionId: Long?,
    messages: List<ChatMessageEntity>,
    downloadState: ModelDownloadState,
    engineStatus: EngineStatus,
    audioState: AudioCaptureState,
    isTtsSpeaking: Boolean,
    preferences: ShellPreferences,
    telemetry: PhoneOptimizationProfile,
    searchQuery: String,
    pendingImagePath: String?,
    isPreparingMedia: Boolean,
    isGenerating: Boolean,
    sendPulseCounter: Int,
    statusBanner: String?,
    onClearStatusBanner: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectSession: (Long) -> Unit,
    onNewChat: () -> Unit,
    onTogglePinSession: (ChatSessionEntity) -> Unit,
    onDeleteSession: (Long) -> Unit,
    onSwitchUser: (Long) -> Unit,
    onCreateUser: (name: String, colorHex: String, bio: String) -> Unit,
    onSendMessage: (String, String?) -> Unit,
    onStopGeneration: () -> Unit,
    onAttachImageUri: (Uri) -> Unit,
    onAttachCameraBitmap: (Bitmap) -> Unit,
    onClearPendingImage: () -> Unit,
    onStartAudioRecording: () -> Unit,
    onStopAudioRecording: () -> Unit,
    onStopTts: () -> Unit,
    onSpeakMessage: (String) -> Unit,
    onStartModelDownload: () -> Unit,
    onCancelModelDownload: () -> Unit,
    onInitializeModel: () -> Unit,
    onOpenModelManager: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val context = LocalContext.current
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()

    val isModelUnlocked = downloadState is ModelDownloadState.Ready && engineStatus.isInitialized

    var composerText by remember { mutableStateOf("") }
    var isComposerFocused by remember { mutableStateOf(false) }
    var showAttachMenu by remember { mutableStateOf(false) }
    var showVoiceSheet by remember { mutableStateOf(false) }
    var showUserSwitcherMenu by remember { mutableStateOf(false) }
    var showNewUserDialog by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) onAttachImageUri(uri)
    }

    val cameraPreviewLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        if (bitmap != null) onAttachCameraBitmap(bitmap)
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            showVoiceSheet = true
            onStartAudioRecording()
        } else {
            showVoiceSheet = true
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    val triggerBackgroundModelDownload = {
        onStartModelDownload()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(statusBanner) {
        if (!statusBanner.isNullOrBlank()) {
            snackbarHostState.showSnackbar(statusBanner)
            onClearStatusBanner()
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val openVoiceSheet = {
        if (!isModelUnlocked) {
            onOpenModelManager()
        } else {
            val hasPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPerm) {
                showVoiceSheet = true
            } else {
                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = Color(0xFF10131B),
                drawerContentColor = palette.onSurface,
                modifier = Modifier.widthIn(max = 310.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LiquidCoreOrb(
                                size = 30.dp,
                                isActive = isGenerating,
                                intensity = preferences.liquidIntensity
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "genius soulations",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Gemma 4 E2B · Offline",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.accent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                onNewChat()
                                scope.launch { drawerState.close() }
                            },
                            modifier = Modifier.testTag("drawer_new_chat_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.RateReview,
                                contentDescription = stringResource(R.string.cd_new_chat),
                                tint = palette.accent
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = {
                            Text(
                                text = "Search ${activeUser?.name ?: "user"}'s chats",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.onSurfaceMuted
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                tint = palette.onSurfaceMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.borderLight,
                            focusedTextColor = palette.onBackground,
                            unfocusedTextColor = palette.onBackground
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("drawer_search_input")
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "${activeUser?.name ?: "Explorer"}'s Saved Chats (${sessions.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.onSurfaceMuted,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                    )

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (sessions.isEmpty()) {
                            item {
                                Text(
                                    text = "No saved chats yet. Your conversations with Gemma 4 E2B are stored locally.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.onSurfaceMuted,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        } else {
                            items(sessions, key = { it.id }) { session ->
                                val isSelected = session.id == activeSessionId
                                Surface(
                                    onClick = {
                                        onSelectSession(session.id)
                                        scope.launch { drawerState.close() }
                                    },
                                    color = if (isSelected) palette.accent.copy(alpha = 0.16f) else Color.Transparent,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("saved_chat_${session.id}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (session.isPinned) {
                                            Icon(
                                                imageVector = Icons.Outlined.PushPin,
                                                contentDescription = null,
                                                tint = palette.accent,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }
                                        Text(
                                            text = session.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (isSelected) palette.onBackground else palette.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(onClick = { onTogglePinSession(session) }) {
                                            Icon(
                                                imageVector = Icons.Outlined.PushPin,
                                                contentDescription = "Pin chat",
                                                tint = if (session.isPinned) palette.accent else palette.onSurfaceMuted.copy(alpha = 0.6f),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        IconButton(onClick = { onDeleteSession(session.id) }) {
                                            Icon(
                                                imageVector = Icons.Outlined.Delete,
                                                contentDescription = "Delete chat",
                                                tint = palette.onSurfaceMuted.copy(alpha = 0.7f),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = palette.borderLight)
                    Spacer(modifier = Modifier.height(10.dp))

                    // Model Manager & Glow Settings Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(14.dp),
                            cornerRadius = 14.dp,
                            glowStrength = 0.35f,
                            onClick = {
                                scope.launch { drawerState.close() }
                                onOpenModelManager()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("drawer_model_manager_button")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Outlined.Memory, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Model",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        LiquidGlassSurface(
                            shape = RoundedCornerShape(14.dp),
                            cornerRadius = 14.dp,
                            glowStrength = 0.35f,
                            onClick = {
                                scope.launch { drawerState.close() }
                                onOpenSettings()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("drawer_settings_button")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Outlined.Palette, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Glow",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Active User Switcher
                    Box {
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(14.dp),
                            cornerRadius = 14.dp,
                            glowStrength = 0.22f,
                            onClick = { showUserSwitcherMenu = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("user_switcher_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val badgeColor = parseHexColor(activeUser?.avatarColorHex ?: "#F5B700", palette.accent)
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(badgeColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = (activeUser?.name ?: "E").take(1).uppercase(),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.Black
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = activeUser?.name ?: "Explorer",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.onBackground
                                    )
                                    Text(
                                        text = "Switch offline profile",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.onSurfaceMuted
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Filled.KeyboardArrowDown,
                                    contentDescription = stringResource(R.string.cd_switch_user),
                                    tint = palette.onSurfaceMuted
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showUserSwitcherMenu,
                            onDismissRequest = { showUserSwitcherMenu = false }
                        ) {
                            users.forEach { user ->
                                DropdownMenuItem(
                                    text = {
                                        Text(if (user.id == activeUser?.id) "● ${user.name}" else user.name)
                                    },
                                    onClick = {
                                        showUserSwitcherMenu = false
                                        onSwitchUser(user.id)
                                    }
                                )
                            }
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("+ Create New User Profile") },
                                leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null) },
                                onClick = {
                                    showUserSwitcherMenu = false
                                    showNewUserDialog = true
                                }
                            )
                        }
                    }
                }
            }
        }
    ) {
        Scaffold(
            containerColor = palette.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { _ ->
            Box(modifier = Modifier.fillMaxSize()) {
                LiquidGlassBackdrop(intensity = preferences.liquidIntensity)

                // Full-Chat Send Pulse Glow Wave on text/image send
                FullChatSendPulseOverlay(pulseTrigger = sendPulseCounter)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .imePadding(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Prominent "genius soulations" Liquid Glass Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { scope.launch { drawerState.open() } },
                            modifier = Modifier.testTag("open_drawer_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Menu,
                                contentDescription = stringResource(R.string.cd_open_drawer),
                                tint = palette.onBackground
                            )
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "genius soulations",
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            LiquidGlassSurface(
                                shape = RoundedCornerShape(20.dp),
                                cornerRadius = 20.dp,
                                glowStrength = if (isModelUnlocked) 0.42f else 0.58f,
                                isHighlighted = !isModelUnlocked,
                                onClick = onOpenModelManager,
                                modifier = Modifier.testTag("header_model_status_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(palette.accent)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = when {
                                            isModelUnlocked -> "Gemma 4 E2B · Offline"
                                            downloadState is ModelDownloadState.Downloading ->
                                                "Downloading ${(downloadState.progress * 100).toInt()}%"
                                            downloadState is ModelDownloadState.Ready && engineStatus.isInitializing ->
                                                "Loading Gemma 4 E2B…"
                                            else -> "Model Manager"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.accent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Row {
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier.testTag("top_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Palette,
                                    contentDescription = stringResource(R.string.cd_settings),
                                    tint = palette.accent
                                )
                            }
                        }
                    }

                    // Main Body: Gated until Gemma 4 E2B is downloaded and ready!
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                    ) {
                        if (!isModelUnlocked) {
                            ModelGateCanvas(
                                downloadState = downloadState,
                                engineStatus = engineStatus,
                                liquidIntensity = preferences.liquidIntensity,
                                onStartDownload = triggerBackgroundModelDownload,
                                onCancelDownload = onCancelModelDownload,
                                onInitializeModel = onInitializeModel
                            )
                        } else if (messages.isEmpty()) {
                            UnlockedWelcomeCanvas(
                                userName = activeUser?.name ?: "Explorer",
                                engineStatus = engineStatus,
                                liquidIntensity = preferences.liquidIntensity,
                                onQuickPrompt = { prompt -> onSendMessage(prompt, null) },
                                onPickImage = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onOpenVoice = openVoiceSheet
                            )
                        } else {
                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                val lastUserIdx = messages.indexOfLast { it.role == "USER" }
                                items(messages, key = { it.id }) { msg ->
                                    val idx = messages.indexOf(msg)
                                    val streamingThis = isGenerating && idx == messages.lastIndex && msg.role == "ASSISTANT"
                                    ChatMessageItem(
                                        message = msg,
                                        isStreaming = streamingThis,
                                        isNewestUserMessage = idx == lastUserIdx && sendPulseCounter > 0,
                                        showTelemetryChip = preferences.showTelemetryChips,
                                        onSpeakAloud = onSpeakMessage
                                    )
                                }
                            }
                        }
                    }

                    // Pending Image Preview Card
                    AnimatedVisibility(visible = isModelUnlocked && (isPreparingMedia || pendingImagePath != null)) {
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(18.dp),
                            cornerRadius = 18.dp,
                            glowStrength = 0.55f,
                            isHighlighted = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            if (isPreparingMedia) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = "Preparing image for Gemma 4 E2B…",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.accent
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    LinearProgressIndicator(
                                        color = palette.accent,
                                        trackColor = palette.glassElevated,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            } else if (pendingImagePath != null) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AsyncImage(
                                        model = File(pendingImagePath),
                                        contentDescription = "Selected image preview",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Image Ready → Gemma 4 E2B Vision",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = palette.accent
                                        )
                                        Text(
                                            text = "Ask a question or tap Send for visual analysis",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.onSurfaceMuted
                                        )
                                    }
                                    IconButton(onClick = onClearPendingImage) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = "Remove image",
                                            tint = palette.onSurfaceMuted
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Glowing Liquid Glass Bottom Composer (Gated if model not ready)
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(28.dp),
                        cornerRadius = 28.dp,
                        glowStrength = when {
                            !isModelUnlocked -> 0.16f
                            isComposerFocused || composerText.isNotBlank() || pendingImagePath != null -> 0.72f
                            else -> 0.44f
                        },
                        isHighlighted = isModelUnlocked && (isComposerFocused || composerText.isNotBlank()),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .alpha(if (isModelUnlocked) 1f else 0.52f)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                            BasicTextField(
                                value = composerText,
                                onValueChange = { if (isModelUnlocked) composerText = it },
                                enabled = isModelUnlocked,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = palette.onBackground
                                ),
                                cursorBrush = SolidColor(palette.accent),
                                maxLines = 5,
                                decorationBox = { innerTextField ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        if (composerText.isEmpty()) {
                                            Text(
                                                text = if (isModelUnlocked) {
                                                    "Message Gemma 4 E2B or attach an image…"
                                                } else {
                                                    "Download local AI model to start chatting…"
                                                },
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = palette.onSurfaceMuted,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        innerTextField()
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { isComposerFocused = it.isFocused }
                                    .testTag("prompt_input")
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    // Glowing Attach Image Button
                                    Box {
                                        LiquidGlassSurface(
                                            shape = CircleShape,
                                            cornerRadius = 24.dp,
                                            glowStrength = if (isModelUnlocked) 0.40f else 0.10f,
                                            onClick = {
                                                if (isModelUnlocked) showAttachMenu = true
                                                else onOpenModelManager()
                                            },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("attach_menu_button")
                                        ) {
                                            Box(
                                                modifier = Modifier.size(48.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Image,
                                                    contentDescription = stringResource(R.string.cd_attach_image),
                                                    tint = palette.accent,
                                                    modifier = Modifier.size(21.dp)
                                                )
                                            }
                                        }

                                        DropdownMenu(
                                            expanded = showAttachMenu,
                                            onDismissRequest = { showAttachMenu = false }
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("Pick Photo from Gallery") },
                                                leadingIcon = { Icon(Icons.Outlined.Image, contentDescription = null) },
                                                onClick = {
                                                    showAttachMenu = false
                                                    photoPickerLauncher.launch(
                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                    )
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Capture Camera Frame") },
                                                leadingIcon = { Icon(Icons.Outlined.CameraAlt, contentDescription = null) },
                                                onClick = {
                                                    showAttachMenu = false
                                                    cameraPreviewLauncher.launch(null)
                                                }
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    if (!isModelUnlocked) {
                                        Icon(
                                            imageVector = Icons.Outlined.Lock,
                                            contentDescription = "Locked until model ready",
                                            tint = palette.accent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    // Glowing Voice Mic Button (routes audio to Gemma 4 E2B)
                                    LiquidGlassSurface(
                                        shape = CircleShape,
                                        cornerRadius = 24.dp,
                                        glowStrength = if (isModelUnlocked) 0.56f else 0.12f,
                                        isHighlighted = audioState.isRecording,
                                        onClick = openVoiceSheet,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("voice_assistant_button")
                                    ) {
                                        Box(
                                            modifier = Modifier.size(48.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Mic,
                                                contentDescription = stringResource(R.string.cd_voice_assistant),
                                                tint = palette.accent,
                                                modifier = Modifier.size(21.dp)
                                            )
                                        }
                                    }

                                    // Glowing Send / Stop Button
                                    val canSend = isModelUnlocked && (composerText.isNotBlank() || pendingImagePath != null)
                                    LiquidGlassSurface(
                                        shape = CircleShape,
                                        cornerRadius = 24.dp,
                                        glowStrength = when {
                                            isGenerating -> 0.85f
                                            canSend -> 0.78f
                                            else -> 0.18f
                                        },
                                        isHighlighted = canSend || isGenerating,
                                        onClick = {
                                            if (!isModelUnlocked) {
                                                onOpenModelManager()
                                            } else if (isGenerating) {
                                                onStopGeneration()
                                            } else if (canSend) {
                                                val toSend = composerText
                                                composerText = ""
                                                onSendMessage(toSend, null)
                                            }
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("send_stop_button")
                                    ) {
                                        Box(
                                            modifier = Modifier.size(48.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (isGenerating) Icons.Filled.Stop else Icons.AutoMirrored.Filled.Send,
                                                contentDescription = stringResource(
                                                    if (isGenerating) R.string.cd_stop_generation else R.string.cd_send_message
                                                ),
                                                tint = if (canSend || isGenerating) palette.accent else palette.onSurfaceMuted,
                                                modifier = Modifier.size(20.dp)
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
    }

    if (showVoiceSheet) {
        VoiceAudioSheet(
            audioState = audioState,
            isTtsSpeaking = isTtsSpeaking,
            liquidIntensity = preferences.liquidIntensity,
            onStartRecording = onStartAudioRecording,
            onStopRecording = onStopAudioRecording,
            onStopTts = onStopTts,
            onSendAudioToGemma = { prompt, audioPath ->
                onSendMessage(prompt, audioPath)
            },
            onDismiss = { showVoiceSheet = false }
        )
    }

    if (showNewUserDialog) {
        CreateUserProfileDialog(
            onDismiss = { showNewUserDialog = false },
            onCreate = { name, hex, bio ->
                onCreateUser(name, hex, bio)
                showNewUserDialog = false
            }
        )
    }
}

@Composable
private fun ModelGateCanvas(
    downloadState: ModelDownloadState,
    engineStatus: EngineStatus,
    liquidIntensity: Float,
    onStartDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onInitializeModel: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val isCompact = downloadState is ModelDownloadState.Downloading
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = if (isCompact) 16.dp else 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (isCompact) 14.dp else 22.dp, Alignment.CenterVertically)
    ) {
        LiquidCoreOrb(
            size = if (isCompact) 72.dp else 96.dp,
            isActive = downloadState is ModelDownloadState.Downloading || engineStatus.isInitializing,
            intensity = liquidIntensity
        )

        Text(
            text = "genius soulations",
            style = MaterialTheme.typography.displaySmall,
            color = palette.onBackground,
            textAlign = TextAlign.Center
        )

        when (downloadState) {
            is ModelDownloadState.Idle -> {
                LiquidGlassSurface(
                    shape = RoundedCornerShape(18.dp),
                    cornerRadius = 18.dp,
                    glowStrength = 0.72f,
                    isHighlighted = true,
                    onClick = onStartDownload,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 360.dp)
                        .heightIn(min = 56.dp)
                        .testTag("download_local_ai_model_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Download Local AI Model",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (!downloadState.hasEnoughSpace) {
                    Text(
                        text = "At least 3.5 GB free storage recommended.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                }
            }

            is ModelDownloadState.Downloading -> {
                val pctInt = (downloadState.progress * 100).toInt()
                LiquidGlassSurface(
                    shape = RoundedCornerShape(20.dp),
                    cornerRadius = 20.dp,
                    glowStrength = 0.55f,
                    isHighlighted = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 380.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Downloading… $pctInt%",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.accent
                            )
                            Text(
                                text = String.format("%.1f MB/s", downloadState.speedMbPerSec),
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.onSurface
                            )
                        }
                        LinearProgressIndicator(
                            progress = { downloadState.progress },
                            color = palette.accent,
                            trackColor = palette.glassElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                        )
                        OutlinedButton(
                            onClick = onCancelDownload,
                            border = BorderStroke(1.dp, palette.borderAccent),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("cancel_download_button")
                        ) {
                            Text("Cancel Download", color = palette.onBackground)
                        }
                    }
                }
            }

            is ModelDownloadState.Verifying -> {
                LiquidGlassSurface(
                    shape = RoundedCornerShape(18.dp),
                    cornerRadius = 18.dp,
                    glowStrength = 0.45f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 360.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Preparing Offline Model…",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.accent
                        )
                        LinearProgressIndicator(
                            color = palette.accent,
                            trackColor = palette.glassElevated,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            is ModelDownloadState.Ready -> {
                if (engineStatus.isInitializing) {
                    LiquidGlassSurface(
                        shape = RoundedCornerShape(18.dp),
                        cornerRadius = 18.dp,
                        glowStrength = 0.50f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 340.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Starting Offline AI…",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.accent
                            )
                            LinearProgressIndicator(
                                color = palette.accent,
                                trackColor = palette.glassElevated,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 340.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (!engineStatus.error.isNullOrBlank()) {
                            Text(
                                text = engineStatus.error,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center
                            )
                        }
                        LiquidGlassSurface(
                            shape = RoundedCornerShape(18.dp),
                            cornerRadius = 18.dp,
                            glowStrength = 0.65f,
                            isHighlighted = true,
                            onClick = onInitializeModel,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .testTag("load_offline_model_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (engineStatus.error.isNullOrBlank()) "Load Offline Model" else "Retry Load Model",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.accent
                                )
                            }
                        }
                    }
                }
            }

            is ModelDownloadState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 360.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = downloadState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onStartDownload,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("retry_download_button")
                    ) {
                        Text("Retry Download", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UnlockedWelcomeCanvas(
    userName: String,
    engineStatus: EngineStatus,
    liquidIntensity: Float,
    onQuickPrompt: (String) -> Unit,
    onPickImage: () -> Unit,
    onOpenVoice: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val greeting = when {
        hour < 12 -> "Good morning"
        hour < 17 -> "Good afternoon"
        else -> "Good evening"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
    ) {
        LiquidCoreOrb(
            size = 96.dp,
            isActive = false,
            intensity = liquidIntensity
        )

        Text(
            text = "$greeting, $userName",
            style = MaterialTheme.typography.displaySmall,
            color = palette.onBackground,
            textAlign = TextAlign.Center
        )

        LiquidGlassSurface(
            shape = RoundedCornerShape(20.dp),
            cornerRadius = 20.dp,
            glowStrength = 0.36f
        ) {
            Text(
                text = "Gemma 4 E2B · ${engineStatus.activeBackend} · 100% Offline",
                style = MaterialTheme.typography.labelMedium,
                color = palette.accent,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            GlassQuickChip(
                icon = Icons.Outlined.Image,
                label = "Analyze a photo",
                onClick = onPickImage
            )
            GlassQuickChip(
                icon = Icons.Outlined.GraphicEq,
                label = "Speak to Gemma 4 E2B",
                onClick = onOpenVoice
            )
            GlassQuickChip(
                icon = Icons.Outlined.AutoAwesome,
                label = "Explain a topic offline",
                onClick = { onQuickPrompt("Give me 3 concise tips for staying productive offline today.") }
            )
        }
    }
}

@Composable
private fun GlassQuickChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val palette = LocalGlassPalette.current
    LiquidGlassSurface(
        shape = RoundedCornerShape(16.dp),
        cornerRadius = 16.dp,
        glowStrength = 0.36f,
        onClick = onClick,
        modifier = Modifier.heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = palette.onBackground
            )
        }
    }
}
