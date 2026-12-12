package com.example.domain

enum class ChargingStatus(val labelId: String) {
    CHARGING("Mengisi Daya"),
    DISCHARGING("Menggunakan Baterai"),
    FULL("Penuh"),
    NOT_CHARGING("Tidak Mengisi"),
    UNKNOWN("Tidak Diketahui")
}

enum class ChargingSource(val label: String) {
    AC("AC"),
    USB("USB"),
    WIRELESS("Wireless"),
    DOCK("Dock"),
    UNPLUGGED("Baterai / Tidak Terhubung"),
    UNKNOWN("Tidak Diketahui")
}

enum class BatteryHealthStatus(val label: String, val isWarning: Boolean = false) {
    GOOD("Baik", false),
    OVERHEAT("Terlalu Panas (Overheat)", true),
    DEAD("Rusak / Tidak Aktif", true),
    OVER_VOLTAGE("Tegangan Berlebih", true),
    UNSPECIFIED_FAILURE("Kegagalan Sensor / Baterai", true),
    COLD("Terlalu Dingin", true),
    UNKNOWN("Tidak Diketahui", false)
}

enum class AppThemeMode(val title: String, val subtitle: String) {
    WHITE("White Theme", "Terang, bersih, aksen cyan-teal"),
    BLACK("Black Theme", "Gelap pekat, nyaman di malam hari"),
    BLACK_AND_WHITE("Black & White", "Dual-tone hitam & putih seimbang")
}

enum class CurrentUnit(val symbol: String) {
    MA("mA"),
    A("A")
}

enum class VoltageUnit(val symbol: String) {
    V("V"),
    MV("mV")
}

data class BatteryTelemetry(
    val timestampMillis: Long = System.currentTimeMillis(),
    val levelPercent: Int = 0,
    val levelExactPercent: Float = 0f,
    val status: ChargingStatus = ChargingStatus.UNKNOWN,
    val source: ChargingSource = ChargingSource.UNKNOWN,
    val isPlugged: Boolean = false,
    val voltageMv: Int? = null,
    val currentNowMa: Double? = null,
    val currentAvgMa: Double? = null,
    val chargeCounterMah: Double? = null,
    val energyCounterMwh: Double? = null,
    val temperatureC: Double? = null,
    val health: BatteryHealthStatus = BatteryHealthStatus.UNKNOWN,
    val technology: String? = null,
    val systemChargeTimeRemainingMs: Long? = null,
    val isPresent: Boolean = true
) {
    val voltageV: Double?
        get() = voltageMv?.let { it / 1000.0 }

    /**
     * Estimasi daya pada sisi baterai: P(W) = V(V) * |I(mA)| / 1000.
     * Bukan daya output adaptor.
     */
    val batterySidePowerWatts: Double?
        get() {
            val v = voltageV ?: return null
            val iMa = currentNowMa ?: return null
            return BatteryCalculator.calculateBatteryPowerWatts(v, kotlin.math.abs(iMa))
        }

    val isIncomingCurrent: Boolean?
        get() = when {
            status == ChargingStatus.CHARGING -> true
            status == ChargingStatus.DISCHARGING -> false
            currentNowMa != null -> currentNowMa > 0
            else -> null
        }
}

data class TelemetrySample(
    val timestampMillis: Long,
    val levelPercent: Float,
    val currentMa: Double?,
    val voltageV: Double?,
    val powerWatts: Double?,
    val temperatureC: Double?
)

data class MetricStats(
    val current: Double?,
    val min: Double?,
    val max: Double?,
    val avg: Double?
)

enum class StabilityLevel(val label: String) {
    STABLE("Relatif Stabil"),
    MODERATE("Cukup Bervariasi"),
    FLUCTUATING("Berubah-ubah / Fluktuatif"),
    INSUFFICIENT("Data Belum Cukup")
}

data class LiveMonitoringStats(
    val currentStats: MetricStats = MetricStats(null, null, null, null),
    val voltageStats: MetricStats = MetricStats(null, null, null, null),
    val powerStats: MetricStats = MetricStats(null, null, null, null),
    val temperatureStats: MetricStats = MetricStats(null, null, null, null),
    val levelDeltaPercent: Int = 0,
    val currentStability: StabilityLevel = StabilityLevel.INSUFFICIENT,
    val voltageStability: StabilityLevel = StabilityLevel.INSUFFICIENT,
    val powerStability: StabilityLevel = StabilityLevel.INSUFFICIENT,
    val activeSessionDurationMs: Long = 0L,
    val lastUpdatedMillis: Long = 0L
)

data class ChargingEstimate(
    val hasEnoughData: Boolean = false,
    val ratePercentPerMinute: Double? = null,
    val etaTo80Ms: Long? = null,
    val etaTo90Ms: Long? = null,
    val etaTo100Ms: Long? = null,
    val statusNote: String = "Mengumpulkan data tren pengisian..."
)

data class ManualChargerSpec(
    val brand: String = "",
    val outputVoltageV: String = "",
    val outputCurrentA: String = "",
    val ratedWattageW: String = "",
    val cableType: String = ""
)

data class AlertSettings(
    val notifyOnPlugged: Boolean = true,
    val notifyOnUnplugged: Boolean = false,
    val notifyAt80: Boolean = true,
    val notifyAt90: Boolean = false,
    val notifyAt100: Boolean = true,
    val notifyOnChargeComplete: Boolean = true,
    val notifyOnHighTemp: Boolean = true,
    val highTempThresholdC: Float = 42.0f
)

data class DeviceInfoModel(
    val deviceName: String,
    val manufacturer: String,
    val model: String,
    val brand: String,
    val androidVersion: String,
    val apiLevel: Int,
    val buildId: String,
    val hardware: String,
    val board: String,
    val processorArch: String,
    val cpuCores: Int,
    val batteryTechnology: String,
    val chargeCounterMah: Double?,
    val energyCounterMwh: Double?,
    val screenResolution: String,
    val screenDensityDpi: Int,
    val totalRamMb: Long?,
    val securityPatch: String
)
