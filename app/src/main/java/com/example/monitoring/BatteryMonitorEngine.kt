package com.example.monitoring

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import com.example.database.ChargingSessionEntity
import com.example.database.SessionTelemetryPointEntity
import com.example.domain.AlertSettings
import com.example.domain.BatteryCalculator
import com.example.domain.BatteryTelemetry
import com.example.domain.ChargingEstimate
import com.example.domain.ChargingEstimator
import com.example.domain.ChargingStatus
import com.example.domain.LiveMonitoringStats
import com.example.domain.TelemetrySample
import com.example.repository.ChargingSessionRepository
import com.example.settings.SettingsRepository
import com.example.settings.UserPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

class BatteryMonitorEngine(
    private val context: Context,
    private val batteryReader: AndroidBatteryReader,
    private val sessionRepository: ChargingSessionRepository,
    private val settingsRepository: SettingsRepository,
    private val notificationManager: AlertNotificationManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _telemetry = MutableStateFlow(batteryReader.readSnapshot())
    val telemetry: StateFlow<BatteryTelemetry> = _telemetry.asStateFlow()

    private val _samples = MutableStateFlow<List<TelemetrySample>>(emptyList())
    val samples: StateFlow<List<TelemetrySample>> = _samples.asStateFlow()

    private val _liveStats = MutableStateFlow(LiveMonitoringStats())
    val liveStats: StateFlow<LiveMonitoringStats> = _liveStats.asStateFlow()

    private val _chargingEstimate = MutableStateFlow(ChargingEstimate())
    val chargingEstimate: StateFlow<ChargingEstimate> = _chargingEstimate.asStateFlow()

    private val _isMonitoringActive = MutableStateFlow(false)
    val isMonitoringActive: StateFlow<Boolean> = _isMonitoringActive.asStateFlow()

    private val maxBufferSamples = 360 // ~6 menit pada interval 1 detik

    private var isForegroundActive = false
    private var isBackgroundServiceActive = false
    private var latestPrefs = UserPreferences()

    private var pollingJob: Job? = null
    private var receiverRegistered = false

    // State pelacakan sesi pengisian aktif di Room
    private var activeSessionId: Long? = null
    private var activeSessionStartMs: Long = 0L
    private var activeSessionStartLevel: Int = 0
    private var lastPointSavedMs: Long = 0L

    private val sessionVoltages = mutableListOf<Double>()
    private val sessionCurrents = mutableListOf<Double>()
    private val sessionPowers = mutableListOf<Double>()
    private val sessionTemps = mutableListOf<Double>()

    // State untuk notifikasi pintar agar tidak spam
    private var wasPlugged: Boolean? = null
    private var wasFull: Boolean = false
    private var notified80 = false
    private var notified90 = false
    private var notified100 = false
    private var lastHighTempAlertMs = 0L

    private var sessionStartLevelForDelta: Int? = null

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_BATTERY_CHANGED) {
                scope.launch {
                    processSnapshot(batteryReader.readSnapshot(intent))
                }
            }
        }
    }

    init {
        scope.launch {
            restoreOrCloseStaleSession()
            settingsRepository.preferencesFlow.collectLatest { prefs ->
                latestPrefs = prefs
                evaluateMonitoringLifecycle()
            }
        }
    }

    fun setForegroundActive(active: Boolean) {
        isForegroundActive = active
        evaluateMonitoringLifecycle()
    }

    fun setBackgroundServiceActive(active: Boolean) {
        isBackgroundServiceActive = active
        evaluateMonitoringLifecycle()
    }

    fun clearLiveBuffer() {
        _samples.value = emptyList()
        sessionStartLevelForDelta = _telemetry.value.levelPercent
        recomputeLiveStats(_telemetry.value)
    }

    private fun evaluateMonitoringLifecycle() {
        val shouldRun = latestPrefs.monitoringEnabled && (isForegroundActive || isBackgroundServiceActive)
        if (shouldRun) {
            startMonitoringLoop()
        } else {
            stopMonitoringLoop()
        }
    }

    @Synchronized
    private fun startMonitoringLoop() {
        if (!receiverRegistered) {
            val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            ContextCompat.registerReceiver(
                context,
                batteryReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            receiverRegistered = true
        }
        if (pollingJob?.isActive == true) return
        _isMonitoringActive.value = true
        pollingJob = scope.launch {
            while (isActive) {
                val snapshot = batteryReader.readSnapshot()
                processSnapshot(snapshot)
                delay(latestPrefs.pollingIntervalMs.toLong().coerceIn(1000L, 10000L))
            }
        }
    }

    @Synchronized
    private fun stopMonitoringLoop() {
        pollingJob?.cancel()
        pollingJob = null
        if (receiverRegistered) {
            runCatching { context.unregisterReceiver(batteryReceiver) }
            receiverRegistered = false
        }
        _isMonitoringActive.value = false
    }

    private suspend fun restoreOrCloseStaleSession() {
        val existing = sessionRepository.getActiveSession() ?: return
        val current = batteryReader.readSnapshot()
        if (current.isPlugged) {
            activeSessionId = existing.id
            activeSessionStartMs = existing.startTimeMillis
            activeSessionStartLevel = existing.startLevelPercent
        } else {
            val endTime = System.currentTimeMillis()
            sessionRepository.updateSession(
                existing.copy(
                    endTimeMillis = endTime,
                    endLevelPercent = current.levelPercent,
                    durationMillis = (endTime - existing.startTimeMillis).coerceAtLeast(0L),
                    isActive = false
                )
            )
        }
    }

    private suspend fun processSnapshot(snapshot: BatteryTelemetry) {
        _telemetry.value = snapshot

        val sample = TelemetrySample(
            timestampMillis = snapshot.timestampMillis,
            levelPercent = snapshot.levelExactPercent,
            currentMa = snapshot.currentNowMa,
            voltageV = snapshot.voltageV,
            powerWatts = snapshot.batterySidePowerWatts,
            temperatureC = snapshot.temperatureC
        )

        val updatedSamples = (_samples.value + sample).let { list ->
            if (list.size > maxBufferSamples) list.takeLast(maxBufferSamples) else list
        }
        _samples.value = updatedSamples

        if (sessionStartLevelForDelta == null) {
            sessionStartLevelForDelta = snapshot.levelPercent
        }

        handleChargingSessionTracking(snapshot)
        recomputeLiveStats(snapshot)
        recomputeEstimator(snapshot, updatedSamples)
        evaluateSmartAlerts(snapshot, latestPrefs.alertSettings)
    }

    private suspend fun handleChargingSessionTracking(snapshot: BatteryTelemetry) {
        val plugged = snapshot.isPlugged
        if (plugged) {
            if (activeSessionId == null) {
                // Mulai sesi pengisian baru
                activeSessionStartMs = snapshot.timestampMillis
                activeSessionStartLevel = snapshot.levelPercent
                sessionVoltages.clear()
                sessionCurrents.clear()
                sessionPowers.clear()
                sessionTemps.clear()
                lastPointSavedMs = 0L
                notified80 = snapshot.levelPercent >= 80
                notified90 = snapshot.levelPercent >= 90
                notified100 = snapshot.levelPercent >= 100
                wasFull = snapshot.status == ChargingStatus.FULL

                val newSession = ChargingSessionEntity(
                    startTimeMillis = activeSessionStartMs,
                    endTimeMillis = null,
                    startLevelPercent = activeSessionStartLevel,
                    endLevelPercent = snapshot.levelPercent,
                    durationMillis = 0L,
                    avgVoltageV = snapshot.voltageV,
                    avgCurrentMa = snapshot.currentNowMa?.let { abs(it) },
                    avgPowerWatts = snapshot.batterySidePowerWatts,
                    maxPowerWatts = snapshot.batterySidePowerWatts,
                    avgTemperatureC = snapshot.temperatureC,
                    maxTemperatureC = snapshot.temperatureC,
                    chargingSource = snapshot.source.label,
                    isActive = true
                )
                activeSessionId = sessionRepository.startSession(newSession)
            }

            val sid = activeSessionId ?: return
            snapshot.voltageV?.let { sessionVoltages.add(it) }
            snapshot.currentNowMa?.let { sessionCurrents.add(abs(it)) }
            snapshot.batterySidePowerWatts?.let { sessionPowers.add(it) }
            snapshot.temperatureC?.let { sessionTemps.add(it) }

            // Simpan titik grafik ke Room setiap ~5 detik agar database tetap ringan dan rapi
            if (snapshot.timestampMillis - lastPointSavedMs >= 5_000L) {
                lastPointSavedMs = snapshot.timestampMillis
                sessionRepository.addPoint(
                    SessionTelemetryPointEntity(
                        sessionId = sid,
                        timestampMillis = snapshot.timestampMillis,
                        levelPercent = snapshot.levelPercent,
                        voltageV = snapshot.voltageV,
                        currentMa = snapshot.currentNowMa?.let { abs(it) },
                        powerWatts = snapshot.batterySidePowerWatts,
                        temperatureC = snapshot.temperatureC
                    )
                )

                val currentEntity = sessionRepository.getSessionById(sid)
                if (currentEntity != null) {
                    sessionRepository.updateSession(
                        currentEntity.copy(
                            endLevelPercent = snapshot.levelPercent,
                            durationMillis = (snapshot.timestampMillis - activeSessionStartMs).coerceAtLeast(0L),
                            avgVoltageV = sessionVoltages.takeIf { it.isNotEmpty() }?.average(),
                            avgCurrentMa = sessionCurrents.takeIf { it.isNotEmpty() }?.average(),
                            avgPowerWatts = sessionPowers.takeIf { it.isNotEmpty() }?.average(),
                            maxPowerWatts = sessionPowers.maxOrNull(),
                            avgTemperatureC = sessionTemps.takeIf { it.isNotEmpty() }?.average(),
                            maxTemperatureC = sessionTemps.maxOrNull(),
                            chargingSource = snapshot.source.label
                        )
                    )
                }
            }
        } else {
            val sid = activeSessionId
            if (sid != null) {
                val existing = sessionRepository.getSessionById(sid)
                if (existing != null) {
                    val endMs = snapshot.timestampMillis
                    sessionRepository.updateSession(
                        existing.copy(
                            endTimeMillis = endMs,
                            endLevelPercent = snapshot.levelPercent,
                            durationMillis = (endMs - activeSessionStartMs).coerceAtLeast(0L),
                            avgVoltageV = sessionVoltages.takeIf { it.isNotEmpty() }?.average()
                                ?: existing.avgVoltageV,
                            avgCurrentMa = sessionCurrents.takeIf { it.isNotEmpty() }?.average()
                                ?: existing.avgCurrentMa,
                            avgPowerWatts = sessionPowers.takeIf { it.isNotEmpty() }?.average()
                                ?: existing.avgPowerWatts,
                            maxPowerWatts = sessionPowers.maxOrNull() ?: existing.maxPowerWatts,
                            avgTemperatureC = sessionTemps.takeIf { it.isNotEmpty() }?.average()
                                ?: existing.avgTemperatureC,
                            maxTemperatureC = sessionTemps.maxOrNull() ?: existing.maxTemperatureC,
                            isActive = false
                        )
                    )
                }
                activeSessionId = null
                sessionVoltages.clear()
                sessionCurrents.clear()
                sessionPowers.clear()
                sessionTemps.clear()
            }
        }
    }

    private fun recomputeLiveStats(latest: BatteryTelemetry) {
        val currentSamples = _samples.value
        val currents = currentSamples.mapNotNull { it.currentMa }
        val voltages = currentSamples.mapNotNull { it.voltageV }
        val powers = currentSamples.mapNotNull { it.powerWatts }
        val temps = currentSamples.mapNotNull { it.temperatureC }

        val activeDuration = if (activeSessionId != null && activeSessionStartMs > 0L) {
            (latest.timestampMillis - activeSessionStartMs).coerceAtLeast(0L)
        } else 0L

        _liveStats.value = LiveMonitoringStats(
            currentStats = BatteryCalculator.computeStats(currents, latest.currentNowMa),
            voltageStats = BatteryCalculator.computeStats(voltages, latest.voltageV),
            powerStats = BatteryCalculator.computeStats(powers, latest.batterySidePowerWatts),
            temperatureStats = BatteryCalculator.computeStats(temps, latest.temperatureC),
            levelDeltaPercent = latest.levelPercent - (sessionStartLevelForDelta ?: latest.levelPercent),
            currentStability = BatteryCalculator.evaluateStability(currents.map { abs(it) }),
            voltageStability = BatteryCalculator.evaluateStability(voltages),
            powerStability = BatteryCalculator.evaluateStability(powers),
            activeSessionDurationMs = activeDuration,
            lastUpdatedMillis = latest.timestampMillis
        )
    }

    private fun recomputeEstimator(latest: BatteryTelemetry, currentSamples: List<TelemetrySample>) {
        val isCharging = latest.status == ChargingStatus.CHARGING
        val sessionSamples = if (activeSessionStartMs > 0L) {
            currentSamples.filter { it.timestampMillis >= activeSessionStartMs }
        } else {
            currentSamples
        }

        _chargingEstimate.value = ChargingEstimator.estimate(
            isCharging = isCharging,
            currentLevelPercent = latest.levelPercent,
            sessionStartTimeMs = if (activeSessionId != null) activeSessionStartMs else null,
            sessionStartLevel = if (activeSessionId != null) activeSessionStartLevel else null,
            samples = sessionSamples,
            systemRemainingMs = latest.systemChargeTimeRemainingMs
        )
    }

    private fun evaluateSmartAlerts(snapshot: BatteryTelemetry, alerts: AlertSettings) {
        val prevPlugged = wasPlugged
        wasPlugged = snapshot.isPlugged

        if (prevPlugged != null && prevPlugged != snapshot.isPlugged) {
            if (snapshot.isPlugged && alerts.notifyOnPlugged) {
                notificationManager.showAlert(
                    alertKey = 1,
                    title = "Pengisian Daya Dimulai",
                    message = "Sumber: ${snapshot.source.label} • Baterai ${snapshot.levelPercent}%"
                )
            } else if (!snapshot.isPlugged && alerts.notifyOnUnplugged) {
                notificationManager.showAlert(
                    alertKey = 2,
                    title = "Charger Dilepas",
                    message = "Baterai berada di ${snapshot.levelPercent}%"
                )
            }
        }

        if (snapshot.isPlugged) {
            if (alerts.notifyAt80 && !notified80 && snapshot.levelPercent >= 80) {
                notified80 = true
                notificationManager.showAlert(
                    alertKey = 3,
                    title = "Baterai Mencapai 80%",
                    message = "Target pengisian optimal 80% tercapai."
                )
            }
            if (alerts.notifyAt90 && !notified90 && snapshot.levelPercent >= 90) {
                notified90 = true
                notificationManager.showAlert(
                    alertKey = 4,
                    title = "Baterai Mencapai 90%",
                    message = "Baterai sudah terisi ${snapshot.levelPercent}%."
                )
            }
            if (alerts.notifyAt100 && !notified100 && snapshot.levelPercent >= 100) {
                notified100 = true
                notificationManager.showAlert(
                    alertKey = 5,
                    title = "Baterai Terisi 100%",
                    message = "Baterai telah penuh 100%."
                )
            }
            if (alerts.notifyOnChargeComplete && !wasFull && snapshot.status == ChargingStatus.FULL) {
                wasFull = true
                notificationManager.showAlert(
                    alertKey = 6,
                    title = "Pengisian Daya Selesai",
                    message = "Status sistem melaporkan baterai penuh. Anda dapat melepas charger."
                )
            }
        }

        val temp = snapshot.temperatureC
        if (alerts.notifyOnHighTemp && temp != null && temp >= alerts.highTempThresholdC) {
            val now = snapshot.timestampMillis
            if (now - lastHighTempAlertMs >= 5 * 60_000L) {
                lastHighTempAlertMs = now
                notificationManager.showAlert(
                    alertKey = 7,
                    title = "Peringatan Suhu Baterai Tinggi",
                    message = String.format("Suhu baterai mencapai %.1f°C (batas %.1f°C).", temp, alerts.highTempThresholdC)
                )
            }
        }
    }
}
