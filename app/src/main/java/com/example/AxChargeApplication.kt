package com.example

import android.app.Application
import com.example.database.AxChargeDatabase
import com.example.monitoring.AlertNotificationManager
import com.example.monitoring.AndroidBatteryReader
import com.example.monitoring.BatteryMonitorEngine
import com.example.repository.ChargingSessionRepository
import com.example.repository.DeviceInfoRepository
import com.example.settings.SettingsRepository

class AxChargeApplication : Application() {

    lateinit var database: AxChargeDatabase
        private set
    lateinit var settingsRepository: SettingsRepository
        private set
    lateinit var sessionRepository: ChargingSessionRepository
        private set
    lateinit var deviceInfoRepository: DeviceInfoRepository
        private set
    lateinit var notificationManager: AlertNotificationManager
        private set
    lateinit var monitorEngine: BatteryMonitorEngine
        private set

    override fun onCreate() {
        super.onCreate()
        database = AxChargeDatabase.getInstance(this)
        settingsRepository = SettingsRepository(this)
        sessionRepository = ChargingSessionRepository(database.chargingSessionDao())
        deviceInfoRepository = DeviceInfoRepository(this)
        notificationManager = AlertNotificationManager(this)
        monitorEngine = BatteryMonitorEngine(
            context = this,
            batteryReader = AndroidBatteryReader(this),
            sessionRepository = sessionRepository,
            settingsRepository = settingsRepository,
            notificationManager = notificationManager
        )
    }
}
