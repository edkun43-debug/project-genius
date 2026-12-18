package com.example.data.ai

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build

data class PhoneOptimizationProfile(
    val totalRamMb: Int,
    val availableRamMb: Int,
    val cpuCores: Int,
    val batteryPercent: Int,
    val isCharging: Boolean,
    val isLowRamDevice: Boolean,
    val recommendedThreads: Int,
    val recommendedContext: Int,
    val recommendedMaxModelMb: Int,
    val deviceLabel: String
)

object DeviceTelemetry {

    fun inspect(context: Context, ecoMode: Boolean): PhoneOptimizationProfile {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memInfo)

        val totalMb = (memInfo.totalMem / (1024L * 1024L)).toInt().coerceAtLeast(1024)
        val availMb = (memInfo.availMem / (1024L * 1024L)).toInt().coerceAtLeast(256)
        val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(2)

        val batteryStatus = context.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )
        val level = batteryStatus?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: 85
        val scale = batteryStatus?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 85
        val status = batteryStatus?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val recThreads = if (ecoMode) {
            (cores / 2).coerceIn(3, 4).coerceAtMost(cores)
        } else {
            (cores - 1).coerceIn(4, 6).coerceAtMost(cores)
        }

        val recContext = when {
            availMb >= 5000 && !ecoMode -> 4096
            availMb >= 2400 -> 2048
            else -> 1024
        }

        val recMaxModelMb = (availMb * 0.55f).toInt().coerceAtLeast(512)

        return PhoneOptimizationProfile(
            totalRamMb = totalMb,
            availableRamMb = availMb,
            cpuCores = cores,
            batteryPercent = batteryPct,
            isCharging = isCharging,
            isLowRamDevice = activityManager.isLowRamDevice || totalMb < 3500,
            recommendedThreads = recThreads,
            recommendedContext = recContext,
            recommendedMaxModelMb = recMaxModelMb,
            deviceLabel = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}"
        )
    }

    fun isEmulator(): Boolean {
        val fingerprint = Build.FINGERPRINT.lowercase()
        val model = Build.MODEL.lowercase()
        val product = Build.PRODUCT.lowercase()
        val hardware = Build.HARDWARE.lowercase()
        val brand = Build.BRAND.lowercase()
        val device = Build.DEVICE.lowercase()
        return fingerprint.contains("generic") ||
            fingerprint.contains("emulator") ||
            model.contains("sdk") ||
            model.contains("emulator") ||
            model.contains("android sdk built for") ||
            product.contains("sdk") ||
            product.contains("emulator") ||
            hardware.contains("goldfish") ||
            hardware.contains("ranchu") ||
            (brand.startsWith("generic") && device.startsWith("generic"))
    }

    fun isGpuDelegateSupported(): Boolean {
        if (isEmulator()) return false
        val openClCandidates = listOf(
            "/vendor/lib64/libOpenCL.so",
            "/system/vendor/lib64/libOpenCL.so",
            "/vendor/lib64/egl/libGLES_mali.so",
            "/vendor/lib64/libOpenCL_pixel.so"
        )
        return openClCandidates.any { path ->
            runCatching { java.io.File(path).exists() }.getOrDefault(false)
        }
    }
}
