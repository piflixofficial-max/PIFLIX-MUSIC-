package com.example

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

enum class PerformanceTier {
    LOW,
    STANDARD
}

@Immutable
data class DeviceCapabilities(
    val tier: PerformanceTier,
    val isLowRamDevice: Boolean,
    val maxHeapMb: Int,
    val cpuCores: Int,
    val isPowerSaveMode: Boolean
) {
    val isLowSpec: Boolean get() = tier == PerformanceTier.LOW
}

object DevicePerformance {
    fun inspect(context: Context): DeviceCapabilities {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val isLowRam = am?.isLowRamDevice == true
        val maxHeapMb = (Runtime.getRuntime().maxMemory() / (1024L * 1024L)).toInt()
        val cpuCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val isPowerSave = pm?.isPowerSaveMode == true

        val isLowSpec = isLowRam ||
            isPowerSave ||
            maxHeapMb <= 256 ||
            (cpuCores <= 4 && maxHeapMb <= 384) ||
            Build.VERSION.SDK_INT < Build.VERSION_CODES.P

        return DeviceCapabilities(
            tier = if (isLowSpec) PerformanceTier.LOW else PerformanceTier.STANDARD,
            isLowRamDevice = isLowRam,
            maxHeapMb = maxHeapMb,
            cpuCores = cpuCores,
            isPowerSaveMode = isPowerSave
        )
    }
}

val LocalPerformanceTier = staticCompositionLocalOf { PerformanceTier.STANDARD }
