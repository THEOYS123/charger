package com.example.monitoring

import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import com.example.AxChargeApplication
import com.example.utils.Formatters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class BatteryMonitorService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var collectorJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = application as AxChargeApplication
        val notificationManager = app.notificationManager
        notificationManager.ensureChannels()

        val initialTelemetry = app.monitorEngine.telemetry.value
        val notification = notificationManager.buildLiveNotification(
            title = "AX CHARGE • ${initialTelemetry.levelPercent}% (${initialTelemetry.status.labelId})",
            content = buildTelemetryLine(initialTelemetry)
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                AlertNotificationManager.LIVE_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(AlertNotificationManager.LIVE_NOTIFICATION_ID, notification)
        }

        app.monitorEngine.setBackgroundServiceActive(true)

        collectorJob?.cancel()
        collectorJob = serviceScope.launch {
            val sysNotificationManager =
                getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            app.monitorEngine.telemetry.collectLatest { telemetry ->
                val updated = notificationManager.buildLiveNotification(
                    title = "AX CHARGE • ${telemetry.levelPercent}% (${telemetry.status.labelId})",
                    content = buildTelemetryLine(telemetry)
                )
                sysNotificationManager.notify(AlertNotificationManager.LIVE_NOTIFICATION_ID, updated)
            }
        }

        return START_STICKY
    }

    private fun buildTelemetryLine(t: com.example.domain.BatteryTelemetry): String {
        val current = t.currentNowMa?.let { Formatters.formatCurrentMa(it) } ?: "N/A"
        val voltage = t.voltageV?.let { Formatters.formatVoltageV(it) } ?: "N/A"
        val power = t.batterySidePowerWatts?.let { Formatters.formatPowerW(it) } ?: "N/A"
        val temp = t.temperatureC?.let { Formatters.formatTempC(it) } ?: "N/A"
        return "$current • $voltage • $power • $temp"
    }

    override fun onDestroy() {
        val app = application as? AxChargeApplication
        app?.monitorEngine?.setBackgroundServiceActive(false)
        collectorJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }
}
