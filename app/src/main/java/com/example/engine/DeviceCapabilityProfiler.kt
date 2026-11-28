package com.example.engine

import android.app.ActivityManager
import android.content.Context
import android.media.MediaCodecList
import android.media.MediaFormat
import android.os.Build
import android.os.PowerManager
import java.io.File

data class DeviceHardwareProfile(
    val totalRamGb: Float,
    val availableRamGb: Float,
    val isLowRamDevice: Boolean,
    val cpuCores: Int,
    val supportsH264Hw: Boolean,
    val supportsH265Hw: Boolean,
    val supports4kExport: Boolean,
    val recommendedMaxLayers: Int,
    val recommendedPreviewRes: String,
    val thermalStatusLabel: String,
    val cacheSizeMb: Float
)

object DeviceCapabilityProfiler {

    fun inspect(context: Context): DeviceHardwareProfile {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)

        val totalRamGb = (memInfo.totalMem / (1024f * 1024f * 1024f)).coerceAtLeast(1f)
        val availRamGb = (memInfo.availMem / (1024f * 1024f * 1024f)).coerceAtLeast(0.2f)
        val isLowRam = (am?.isLowRamDevice == true) || totalRamGb < 3.5f
        val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(2)

        var hasH264 = false
        var hasH265 = false
        var supports4k = false

        runCatching {
            val codecList = MediaCodecList(MediaCodecList.REGULAR_CODECS)
            for (info in codecList.codecInfos) {
                if (!info.isEncoder) continue
                for (type in info.supportedTypes) {
                    if (type.equals(MediaFormat.MIMETYPE_VIDEO_AVC, ignoreCase = true)) {
                        hasH264 = true
                        val caps = info.getCapabilitiesForType(type).videoCapabilities
                        if (caps != null && caps.isSizeSupported(3840, 2160)) {
                            supports4k = true
                        }
                    }
                    if (type.equals(MediaFormat.MIMETYPE_VIDEO_HEVC, ignoreCase = true)) {
                        hasH265 = true
                        val caps = info.getCapabilitiesForType(type).videoCapabilities
                        if (caps != null && caps.isSizeSupported(3840, 2160)) {
                            supports4k = true
                        }
                    }
                }
            }
        }

        val thermalLabel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            when (pm?.currentThermalStatus) {
                PowerManager.THERMAL_STATUS_NONE -> "Nominal (Cool)"
                PowerManager.THERMAL_STATUS_LIGHT -> "Light Load"
                PowerManager.THERMAL_STATUS_MODERATE -> "Warm • Proxy Advised"
                PowerManager.THERMAL_STATUS_SEVERE,
                PowerManager.THERMAL_STATUS_CRITICAL -> "Hot • Throttled"
                else -> "Nominal"
            }
        } else {
            "Nominal"
        }

        val maxLayers = when {
            isLowRam -> 4
            totalRamGb >= 7.5f -> 16
            else -> 8
        }
        val previewRes = when {
            isLowRam -> "480p Proxy"
            totalRamGb >= 7.5f -> "1080p Smooth"
            else -> "720p Balanced"
        }

        return DeviceHardwareProfile(
            totalRamGb = totalRamGb,
            availableRamGb = availRamGb,
            isLowRamDevice = isLowRam,
            cpuCores = cores,
            supportsH264Hw = hasH264,
            supportsH265Hw = hasH265,
            supports4kExport = supports4k && !isLowRam,
            recommendedMaxLayers = maxLayers,
            recommendedPreviewRes = previewRes,
            thermalStatusLabel = thermalLabel,
            cacheSizeMb = computeCacheSizeMb(context)
        )
    }

    fun computeCacheSizeMb(context: Context): Float {
        val bytes = folderSize(context.cacheDir)
        return bytes / (1024f * 1024f)
    }

    fun clearStudioCache(context: Context): Long {
        val before = folderSize(context.cacheDir)
        context.cacheDir.listFiles()?.forEach { file ->
            runCatching { file.deleteRecursively() }
        }
        val after = folderSize(context.cacheDir)
        return (before - after).coerceAtLeast(0L)
    }

    private fun folderSize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        var sum = 0L
        dir.listFiles()?.forEach { child ->
            sum += if (child.isDirectory) folderSize(child) else child.length()
        }
        return sum
    }
}
