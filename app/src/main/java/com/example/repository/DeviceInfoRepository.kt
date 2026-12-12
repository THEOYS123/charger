package com.example.repository

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.WindowManager
import com.example.domain.BatteryTelemetry
import com.example.domain.DeviceInfoModel

class DeviceInfoRepository(private val context: Context) {

    fun loadDeviceInfo(telemetry: BatteryTelemetry): DeviceInfoModel {
        val deviceName = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
                Settings.Global.getString(context.contentResolver, Settings.Global.DEVICE_NAME)
            } else null
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: "${Build.MANUFACTURER} ${Build.MODEL}"

        val arch = Build.SUPPORTED_ABIS.firstOrNull()
            ?: System.getProperty("os.arch")
            ?: "Tidak tersedia"

        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        windowManager?.defaultDisplay?.getRealMetrics(metrics)
        val resolution = if (metrics.widthPixels > 0 && metrics.heightPixels > 0) {
            "${metrics.widthPixels} × ${metrics.heightPixels} px"
        } else {
            "Tidak tersedia"
        }

        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        val totalRamMb = if (activityManager != null) {
            activityManager.getMemoryInfo(memInfo)
            if (memInfo.totalMem > 0L) memInfo.totalMem / (1024L * 1024L) else null
        } else null

        val securityPatch = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Build.VERSION.SECURITY_PATCH.takeIf { it.isNotBlank() } ?: "Tidak tersedia"
        } else {
            "Tidak tersedia"
        }

        return DeviceInfoModel(
            deviceName = deviceName,
            manufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase() },
            model = Build.MODEL,
            brand = Build.BRAND.replaceFirstChar { it.uppercase() },
            androidVersion = Build.VERSION.RELEASE ?: "Tidak tersedia",
            apiLevel = Build.VERSION.SDK_INT,
            buildId = Build.DISPLAY ?: Build.ID,
            hardware = Build.HARDWARE,
            board = Build.BOARD,
            processorArch = arch,
            cpuCores = Runtime.getRuntime().availableProcessors(),
            batteryTechnology = telemetry.technology ?: "Tidak tersedia",
            chargeCounterMah = telemetry.chargeCounterMah,
            energyCounterMwh = telemetry.energyCounterMwh,
            screenResolution = resolution,
            screenDensityDpi = metrics.densityDpi,
            totalRamMb = totalRamMb,
            securityPatch = securityPatch
        )
    }
}
