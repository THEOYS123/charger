package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.AxChargeApplication
import com.example.database.ChargingSessionEntity
import com.example.database.SessionTelemetryPointEntity
import com.example.domain.AlertSettings
import com.example.domain.AppThemeMode
import com.example.domain.BatteryTelemetry
import com.example.domain.ChargingEstimate
import com.example.domain.CurrentUnit
import com.example.domain.DeviceInfoModel
import com.example.domain.LiveMonitoringStats
import com.example.domain.ManualChargerSpec
import com.example.domain.TelemetrySample
import com.example.domain.VoltageUnit
import com.example.monitoring.BatteryMonitorService
import com.example.settings.UserPreferences
import com.example.utils.ExportUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AxChargeViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as AxChargeApplication
    private val engine = app.monitorEngine
    private val settingsRepo = app.settingsRepository
    private val sessionRepo = app.sessionRepository
    private val deviceInfoRepo = app.deviceInfoRepository

    val telemetry: StateFlow<BatteryTelemetry> = engine.telemetry
    val samples: StateFlow<List<TelemetrySample>> = engine.samples
    val liveStats: StateFlow<LiveMonitoringStats> = engine.liveStats
    val chargingEstimate: StateFlow<ChargingEstimate> = engine.chargingEstimate
    val isMonitoringActive: StateFlow<Boolean> = engine.isMonitoringActive

    val preferences: StateFlow<UserPreferences> = settingsRepo.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserPreferences()
    )

    val sessions: StateFlow<List<ChargingSessionEntity>> = sessionRepo.allSessions.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val sessionCount: StateFlow<Int> = sessionRepo.sessionCount.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    val pointCount: StateFlow<Int> = sessionRepo.pointCount.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    val deviceInfo: StateFlow<DeviceInfoModel> = telemetry
        .map { deviceInfoRepo.loadDeviceInfo(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = deviceInfoRepo.loadDeviceInfo(telemetry.value)
        )

    private val _uiMessages = MutableSharedFlow<String>()
    val uiMessages = _uiMessages.asSharedFlow()

    fun observeSession(sessionId: Long): Flow<ChargingSessionEntity?> =
        sessionRepo.observeSession(sessionId)

    fun observeSessionPoints(sessionId: Long): Flow<List<SessionTelemetryPointEntity>> =
        sessionRepo.observeSessionPoints(sessionId)

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { settingsRepo.setThemeMode(mode) }
    }

    fun setAnimationsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setAnimationsEnabled(enabled) }
    }

    fun setMonitoringEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.setMonitoringEnabled(enabled)
            if (!enabled) {
                stopBackgroundService()
                settingsRepo.setBackgroundNotificationEnabled(false)
            }
        }
    }

    fun setBackgroundNotificationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.setBackgroundNotificationEnabled(enabled)
            if (enabled) {
                startBackgroundService()
            } else {
                stopBackgroundService()
            }
        }
    }

    private fun startBackgroundService() {
        val intent = Intent(app, BatteryMonitorService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ContextCompat.startForegroundService(app, intent)
        } else {
            app.startService(intent)
        }
    }

    private fun stopBackgroundService() {
        app.stopService(Intent(app, BatteryMonitorService::class.java))
    }

    fun setPollingIntervalMs(intervalMs: Int) {
        viewModelScope.launch { settingsRepo.setPollingIntervalMs(intervalMs) }
    }

    fun setCurrentUnit(unit: CurrentUnit) {
        viewModelScope.launch { settingsRepo.setCurrentUnit(unit) }
    }

    fun setVoltageUnit(unit: VoltageUnit) {
        viewModelScope.launch { settingsRepo.setVoltageUnit(unit) }
    }

    fun updateAlertSettings(alertSettings: AlertSettings) {
        viewModelScope.launch { settingsRepo.updateAlertSettings(alertSettings) }
    }

    fun updateManualChargerSpec(spec: ManualChargerSpec) {
        viewModelScope.launch {
            settingsRepo.updateManualChargerSpec(spec)
            _uiMessages.emit("Spesifikasi charger manual disimpan")
        }
    }

    fun clearLiveBuffer() {
        engine.clearLiveBuffer()
        viewModelScope.launch { _uiMessages.emit("Buffer grafik live direset") }
    }

    fun deleteSession(sessionId: Long) {
        viewModelScope.launch {
            sessionRepo.deleteSession(sessionId)
            _uiMessages.emit("Sesi pengisian dihapus")
        }
    }

    fun deleteAllSessions() {
        viewModelScope.launch {
            sessionRepo.deleteAllSessions()
            _uiMessages.emit("Seluruh riwayat pengisian telah dihapus")
        }
    }

    fun exportCsvToUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                val list = sessionRepo.getAllSessionsOnce()
                ExportUtils.exportSessionsToCsv(app, uri, list)
            }
            result.onSuccess { count ->
                _uiMessages.emit("Berhasil mengekspor $count sesi ke CSV")
            }.onFailure { err ->
                _uiMessages.emit("Gagal ekspor CSV: ${err.message ?: "Error tidak diketahui"}")
            }
        }
    }

    fun exportPdfToUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                val list = sessionRepo.getAllSessionsOnce()
                ExportUtils.exportSessionsToPdf(app, uri, list)
            }
            result.onSuccess { count ->
                _uiMessages.emit("Berhasil mengekspor $count sesi ke PDF")
            }.onFailure { err ->
                _uiMessages.emit("Gagal ekspor PDF: ${err.message ?: "Error tidak diketahui"}")
            }
        }
    }

    fun exportSingleSessionPdfToUri(sessionId: Long, uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                val session = sessionRepo.getSessionById(sessionId)
                val points = sessionRepo.getPointsOnce(sessionId)
                val list = listOfNotNull(session)
                ExportUtils.exportSessionsToPdf(app, uri, list, points)
            }
            result.onSuccess {
                _uiMessages.emit("Laporan PDF sesi berhasil disimpan")
            }.onFailure { err ->
                _uiMessages.emit("Gagal ekspor PDF sesi: ${err.message ?: "Error tidak diketahui"}")
            }
        }
    }
}
