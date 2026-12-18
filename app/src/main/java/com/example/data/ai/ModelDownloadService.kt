package com.example.data.ai

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.Locale

class ModelDownloadService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var downloadJob: Job? = null
    private var stateObserverJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var lastNotifyMs = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CANCEL_DOWNLOAD -> {
                val manager = ModelDownloadManager.getInstance(applicationContext)
                manager.cancelDownload(downloadJob)
                downloadJob = null
                releaseWakeLock()
                stopForegroundAndSelf()
                return START_NOT_STICKY
            }

            else -> {
                promoteToForeground(
                    buildNotification(
                        title = "genius soulations",
                        text = "Preparing Gemma 4 E2B download…",
                        progress = 0,
                        indeterminate = true,
                        ongoing = true,
                        showCancelAction = true
                    )
                )
                startDownloadIfNeeded()
                return START_NOT_STICKY
            }
        }
    }

    private fun startDownloadIfNeeded() {
        val manager = ModelDownloadManager.getInstance(applicationContext)

        if (downloadJob?.isActive != true) {
            acquireWakeLock()
            downloadJob = serviceScope.launch {
                try {
                    val result = manager.downloadModel()
                    result.onSuccess {
                        postCompletionNotification(
                            title = "genius soulations Ready Offline",
                            text = "Gemma 4 E2B download finished."
                        )
                    }.onFailure { err ->
                        if (err !is CancellationException) {
                            val msg = (manager.state.value as? ModelDownloadState.Error)?.message
                                ?: (err.message ?: "Download paused")
                            postCompletionNotification(
                                title = "Model Download Paused",
                                text = msg
                            )
                        }
                    }
                } finally {
                    releaseWakeLock()
                    stopForegroundAndSelf()
                }
            }
        }

        if (stateObserverJob?.isActive != true) {
            stateObserverJob = serviceScope.launch {
                manager.state.collect { state ->
                    when (state) {
                        is ModelDownloadState.Downloading -> {
                            val now = System.currentTimeMillis()
                            if (now - lastNotifyMs >= 450L) {
                                lastNotifyMs = now
                                val pct = (state.progress * 100f).toInt().coerceIn(0, 99)
                                val downloaded = ModelDownloadManager.formatBytes(state.downloadedBytes)
                                val total = ModelDownloadManager.formatBytes(state.totalBytes)
                                val speed = String.format(Locale.US, "%.1f MB/s", state.speedMbPerSec)
                                updateNotification(
                                    buildNotification(
                                        title = "Downloading Gemma 4 E2B ($pct%)",
                                        text = "$downloaded / $total · $speed",
                                        progress = pct,
                                        indeterminate = false,
                                        ongoing = true,
                                        showCancelAction = true
                                    )
                                )
                            }
                        }

                        is ModelDownloadState.Verifying -> {
                            updateNotification(
                                buildNotification(
                                    title = "Preparing Gemma 4 E2B",
                                    text = "Verifying offline model file…",
                                    progress = 100,
                                    indeterminate = true,
                                    ongoing = true,
                                    showCancelAction = false
                                )
                            )
                        }

                        else -> Unit
                    }
                }
            }
        }
    }

    private fun promoteToForeground(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification(notification: Notification) {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        runCatching { nm.notify(NOTIFICATION_ID, notification) }
    }

    private fun postCompletionNotification(title: String, text: String) {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        val notif = buildNotification(
            title = title,
            text = text,
            progress = 0,
            indeterminate = false,
            ongoing = false,
            showCancelAction = false
        )
        runCatching { nm.notify(COMPLETION_NOTIFICATION_ID, notif) }
    }

    private fun stopForegroundAndSelf() {
        runCatching { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) }
        stopSelf()
    }

    private fun buildNotification(
        title: String,
        text: String,
        progress: Int,
        indeterminate: Boolean,
        ongoing: Boolean,
        showCancelAction: Boolean
    ): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            100,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val smallIconRes = if (ongoing) {
            android.R.drawable.stat_sys_download
        } else {
            android.R.drawable.stat_sys_download_done
        }

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(smallIconRes)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openPending)
            .setOnlyAlertOnce(true)
            .setOngoing(ongoing)
            .setAutoCancel(!ongoing)
            .setPriority(NotificationCompat.PRIORITY_LOW)

        if (ongoing) {
            builder.setProgress(100, progress, indeterminate)
        }

        if (showCancelAction) {
            val cancelIntent = Intent(this, ModelDownloadService::class.java).apply {
                action = ACTION_CANCEL_DOWNLOAD
            }
            val cancelPending = PendingIntent.getService(
                this,
                101,
                cancelIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, "Cancel", cancelPending)
        }

        return builder.build()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java) ?: return
            val existing = nm.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Model Downloads",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Keeps offline AI model downloads running in the background."
                    setShowBadge(false)
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(PowerManager::class.java) ?: return
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "GeniusSoulations::ModelDownload").apply {
            setReferenceCounted(false)
            acquire(60 * 60 * 1000L)
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        wakeLock = null
    }

    override fun onDestroy() {
        releaseWakeLock()
        stateObserverJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START_DOWNLOAD = "com.example.action.START_MODEL_DOWNLOAD"
        const val ACTION_CANCEL_DOWNLOAD = "com.example.action.CANCEL_MODEL_DOWNLOAD"
        private const val CHANNEL_ID = "model_download_channel"
        private const val NOTIFICATION_ID = 4201
        private const val COMPLETION_NOTIFICATION_ID = 4202

        fun start(context: Context): Boolean {
            val appContext = context.applicationContext
            val intent = Intent(appContext, ModelDownloadService::class.java).apply {
                action = ACTION_START_DOWNLOAD
            }
            return runCatching {
                ContextCompat.startForegroundService(appContext, intent)
                true
            }.getOrDefault(false)
        }

        fun cancel(context: Context) {
            val appContext = context.applicationContext
            val manager = ModelDownloadManager.getInstance(appContext)
            manager.cancelDownload()
            val intent = Intent(appContext, ModelDownloadService::class.java).apply {
                action = ACTION_CANCEL_DOWNLOAD
            }
            runCatching { appContext.startService(intent) }
        }
    }
}
