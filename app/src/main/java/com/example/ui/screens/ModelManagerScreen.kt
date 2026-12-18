package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.ai.EngineStatus
import com.example.data.ai.GemmaModelSpec
import com.example.data.ai.ModelDownloadManager
import com.example.data.ai.ModelDownloadState
import com.example.data.ai.PhoneOptimizationProfile
import com.example.ui.components.LiquidGlassBackdrop
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.theme.LocalGlassPalette

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ModelManagerScreen(
    downloadState: ModelDownloadState,
    engineStatus: EngineStatus,
    telemetry: PhoneOptimizationProfile,
    liquidIntensity: Float,
    onStartDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onImportLocalModel: (Uri) -> Unit,
    onDeleteModel: () -> Unit,
    onInitializeModel: () -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val context = LocalContext.current

    val importPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportLocalModel(uri)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    val triggerBackgroundDownload = {
        onStartDownload()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val openBrowserDownload = {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(GemmaModelSpec.DIRECT_DOWNLOAD_URL))
        runCatching { context.startActivity(intent) }
    }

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
                            text = "Single-Model Offline Manager",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.accent
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("model_manager_back_button")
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
            LiquidGlassBackdrop(intensity = liquidIntensity)

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    ModelManagerCard(
                        downloadState = downloadState,
                        engineStatus = engineStatus,
                        onStartDownload = triggerBackgroundDownload,
                        onCancelDownload = onCancelDownload,
                        onOpenBrowserLink = { openBrowserDownload() },
                        onImportFromStorage = { importPicker.launch(arrayOf("*/*")) },
                        onDeleteModel = onDeleteModel,
                        onInitializeModel = onInitializeModel
                    )
                }

                // Device Storage & Phone Hardware Check Card
                item {
                    val freeBytes = when (downloadState) {
                        is ModelDownloadState.Idle -> downloadState.freeBytes
                        is ModelDownloadState.Error -> downloadState.freeBytes
                        else -> 0L
                    }
                    val hasEnoughSpace = when (downloadState) {
                        is ModelDownloadState.Idle -> downloadState.hasEnoughSpace
                        is ModelDownloadState.Error -> downloadState.hasEnoughSpace
                        else -> true
                    }

                    LiquidGlassSurface(
                        glowStrength = 0.25f,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Storage,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Device Storage & Phone Specs",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.onBackground
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))

                            if (freeBytes > 0L && !hasEnoughSpace) {
                                Surface(
                                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Warning,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Warning: Ensure at least 3.5 GB of free space before downloading (${ModelDownloadManager.formatBytes(freeBytes)} free).",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.onBackground
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                GlassSpecBadge("Required Free Space: 3.5 GB+")
                                if (freeBytes > 0L) {
                                    GlassSpecBadge("Available: ${ModelDownloadManager.formatBytes(freeBytes)}")
                                }
                                GlassSpecBadge("${telemetry.availableRamMb} MB Free RAM")
                                GlassSpecBadge("${telemetry.cpuCores} Cores · ${telemetry.batteryPercent}% Battery")
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ModelManagerCard(
    downloadState: ModelDownloadState,
    engineStatus: EngineStatus,
    onStartDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onOpenBrowserLink: () -> Unit,
    onImportFromStorage: () -> Unit,
    onDeleteModel: () -> Unit,
    onInitializeModel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current

    LiquidGlassSurface(
        glowStrength = 0.50f,
        isHighlighted = downloadState is ModelDownloadState.Downloading || downloadState is ModelDownloadState.Ready,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = GemmaModelSpec.DISPLAY_NAME,
                style = MaterialTheme.typography.titleLarge,
                color = palette.onBackground
            )
            Spacer(modifier = Modifier.height(6.dp))

            // Required one-line badge
            Surface(
                color = palette.accent.copy(alpha = 0.16f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.48f))
            ) {
                Text(
                    text = GemmaModelSpec.BADGE_TEXT,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GlassSpecBadge("File: ${GemmaModelSpec.FILE_NAME}")
                GlassSpecBadge("Size: ${GemmaModelSpec.APPROX_SIZE_LABEL}")
                GlassSpecBadge("Repo: ${GemmaModelSpec.HUGGING_FACE_REPO}")
            }

            Spacer(modifier = Modifier.height(16.dp))

            when (downloadState) {
                is ModelDownloadState.Idle -> {
                    if (!downloadState.hasEnoughSpace) {
                        Text(
                            text = "Ensure at least 3.5 GB of free storage before starting download (${ModelDownloadManager.formatBytes(downloadState.freeBytes)} available).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    LiquidGlassSurface(
                        shape = RoundedCornerShape(16.dp),
                        cornerRadius = 16.dp,
                        glowStrength = 0.72f,
                        isHighlighted = true,
                        onClick = onStartDownload,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("download_local_ai_model_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Download Local AI Model (${GemmaModelSpec.APPROX_SIZE_LABEL})",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenBrowserLink,
                            border = BorderStroke(1.dp, palette.borderLight),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("open_hf_browser_button")
                        ) {
                            Icon(Icons.Outlined.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp), tint = palette.accent)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Direct Link", color = palette.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = onImportFromStorage,
                            border = BorderStroke(1.dp, palette.borderLight),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("import_litertlm_button")
                        ) {
                            Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp), tint = palette.accent)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Load File", color = palette.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                is ModelDownloadState.Downloading -> {
                    val pctInt = (downloadState.progress * 100).toInt()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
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
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { downloadState.progress },
                        color = palette.accent,
                        trackColor = palette.glassElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${ModelDownloadManager.formatBytes(downloadState.downloadedBytes)} / ${ModelDownloadManager.formatBytes(downloadState.totalBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onCancelDownload,
                        border = BorderStroke(1.dp, palette.borderAccent),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("cancel_download_button")
                    ) {
                        Icon(Icons.Outlined.Cancel, contentDescription = null, tint = palette.accent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Cancel Download", color = palette.onBackground)
                    }
                }

                is ModelDownloadState.Verifying -> {
                    Text(
                        text = "Verifying gemma-4-E2B-it.litertlm integrity…",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.accent
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        color = palette.accent,
                        trackColor = palette.glassElevated,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                is ModelDownloadState.Ready -> {
                    Surface(
                        color = palette.accent.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, palette.accent)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = palette.accent
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "Ready Offline",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.onBackground
                                    )
                                    Text(
                                        text = when {
                                            engineStatus.isInitialized -> "${engineStatus.activeBackend} · ${ModelDownloadManager.formatBytes(downloadState.fileSizeBytes)}"
                                            engineStatus.isInitializing -> "Initializing LiteRT-LM runtime…"
                                            else -> engineStatus.error ?: "Tap Initialize to load weights"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.onSurfaceMuted
                                    )
                                }
                            }

                            if (!engineStatus.isInitialized && !engineStatus.isInitializing) {
                                Button(
                                    onClick = onInitializeModel,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.accent,
                                        contentColor = palette.onAccent
                                    ),
                                    modifier = Modifier.testTag("model_manager_load_button")
                                ) {
                                    Text("Load")
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onDeleteModel()
                                onStartDownload()
                            },
                            border = BorderStroke(1.dp, palette.borderLight),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("redownload_model_button")
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp), tint = palette.accent)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Re-download", color = palette.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = onDeleteModel,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("delete_model_button")
                        ) {
                            Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Delete Model", color = MaterialTheme.colorScheme.error, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                is ModelDownloadState.Error -> {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                    ) {
                        Text(
                            text = downloadState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onBackground,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onStartDownload,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("retry_download_button")
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Retry", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = onOpenBrowserLink,
                            border = BorderStroke(1.dp, palette.borderLight),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Outlined.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp), tint = palette.accent)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Browser Link", color = palette.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassSpecBadge(text: String) {
    val palette = LocalGlassPalette.current
    Surface(
        color = palette.glassElevated,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, palette.borderLight)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = palette.onSurface,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
        )
    }
}
