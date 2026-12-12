package com.example.monitoring

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import com.example.domain.BatteryCalculator
import com.example.domain.BatteryHealthStatus
import com.example.domain.BatteryTelemetry
import com.example.domain.ChargingSource
import com.example.domain.ChargingStatus

class AndroidBatteryReader(private val context: Context) {

    private val batteryManager: BatteryManager? =
        context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager

    fun readSnapshot(intent: Intent? = null): BatteryTelemetry {
        val batteryIntent = intent ?: context.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )

        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val exactPercent = if (level >= 0 && scale > 0) {
            (level * 100f) / scale.toFloat()
        } else {
            val propCap = batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            if (propCap != null && propCap in 0..100) propCap.toFloat() else 0f
        }
        val levelPercent = exactPercent.toInt().coerceIn(0, 100)

        val rawStatus = batteryIntent?.getIntExtra(
            BatteryManager.EXTRA_STATUS,
            BatteryManager.BATTERY_STATUS_UNKNOWN
        ) ?: batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_STATUS)
        ?: BatteryManager.BATTERY_STATUS_UNKNOWN

        val status = mapStatus(rawStatus)

        val rawPlugged = batteryIntent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val source = mapSource(rawPlugged, status)
        val isPlugged = rawPlugged != 0

        val rawVoltageMv = batteryIntent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1) ?: -1
        val voltageMv = if (rawVoltageMv in 1000..25000) rawVoltageMv else null

        val rawTempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
            ?: Int.MIN_VALUE
        val temperatureC = if (rawTempTenths != Int.MIN_VALUE && rawTempTenths in -500..1200) {
            BatteryCalculator.tenthsCelsiusToCelsius(rawTempTenths)
        } else null

        val rawHealth = batteryIntent?.getIntExtra(
            BatteryManager.EXTRA_HEALTH,
            BatteryManager.BATTERY_HEALTH_UNKNOWN
        ) ?: BatteryManager.BATTERY_HEALTH_UNKNOWN
        val health = mapHealth(rawHealth)

        val tech = batteryIntent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY)
            ?.takeIf { it.isNotBlank() }

        val isPresent = batteryIntent?.getBooleanExtra(BatteryManager.EXTRA_PRESENT, true) ?: true

        val currentNowRaw = batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
            ?: Int.MIN_VALUE
        val currentNowMa = if (currentNowRaw != Int.MIN_VALUE) {
            BatteryCalculator.microAmpsToMilliAmps(currentNowRaw)
        } else null

        val currentAvgRaw = batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_AVERAGE)
            ?: Int.MIN_VALUE
        val currentAvgMa = if (currentAvgRaw != Int.MIN_VALUE) {
            BatteryCalculator.microAmpsToMilliAmps(currentAvgRaw)
        } else null

        val chargeCounterRaw = batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
            ?: Int.MIN_VALUE
        val chargeCounterMah = if (chargeCounterRaw != Int.MIN_VALUE && chargeCounterRaw > 0) {
            chargeCounterRaw / 1000.0
        } else null

        val energyCounterRaw = batteryManager?.getLongProperty(BatteryManager.BATTERY_PROPERTY_ENERGY_COUNTER)
            ?: Long.MIN_VALUE
        val energyCounterMwh = if (energyCounterRaw != Long.MIN_VALUE && energyCounterRaw > 0L) {
            energyCounterRaw / 1_000_000.0
        } else null

        val systemRemainingMs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            status == ChargingStatus.CHARGING
        ) {
            val remaining = batteryManager?.computeChargeTimeRemaining() ?: -1L
            if (remaining > 0L) remaining else null
        } else {
            null
        }

        return BatteryTelemetry(
            timestampMillis = System.currentTimeMillis(),
            levelPercent = levelPercent,
            levelExactPercent = exactPercent,
            status = status,
            source = source,
            isPlugged = isPlugged,
            voltageMv = voltageMv,
            currentNowMa = currentNowMa,
            currentAvgMa = currentAvgMa,
            chargeCounterMah = chargeCounterMah,
            energyCounterMwh = energyCounterMwh,
            temperatureC = temperatureC,
            health = health,
            technology = tech,
            systemChargeTimeRemainingMs = systemRemainingMs,
            isPresent = isPresent
        )
    }

    private fun mapStatus(raw: Int): ChargingStatus = when (raw) {
        BatteryManager.BATTERY_STATUS_CHARGING -> ChargingStatus.CHARGING
        BatteryManager.BATTERY_STATUS_DISCHARGING -> ChargingStatus.DISCHARGING
        BatteryManager.BATTERY_STATUS_FULL -> ChargingStatus.FULL
        BatteryManager.BATTERY_STATUS_NOT_CHARGING -> ChargingStatus.NOT_CHARGING
        else -> ChargingStatus.UNKNOWN
    }

    private fun mapSource(rawPlugged: Int, status: ChargingStatus): ChargingSource {
        if (rawPlugged == 0) {
            return if (status == ChargingStatus.CHARGING) ChargingSource.UNKNOWN else ChargingSource.UNPLUGGED
        }
        return when {
            (rawPlugged and BatteryManager.BATTERY_PLUGGED_AC) != 0 -> ChargingSource.AC
            (rawPlugged and BatteryManager.BATTERY_PLUGGED_USB) != 0 -> ChargingSource.USB
            (rawPlugged and BatteryManager.BATTERY_PLUGGED_WIRELESS) != 0 -> ChargingSource.WIRELESS
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                (rawPlugged and BatteryManager.BATTERY_PLUGGED_DOCK) != 0 -> ChargingSource.DOCK
            else -> ChargingSource.UNKNOWN
        }
    }

    private fun mapHealth(raw: Int): BatteryHealthStatus = when (raw) {
        BatteryManager.BATTERY_HEALTH_GOOD -> BatteryHealthStatus.GOOD
        BatteryManager.BATTERY_HEALTH_OVERHEAT -> BatteryHealthStatus.OVERHEAT
        BatteryManager.BATTERY_HEALTH_DEAD -> BatteryHealthStatus.DEAD
        BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> BatteryHealthStatus.OVER_VOLTAGE
        BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> BatteryHealthStatus.UNSPECIFIED_FAILURE
        BatteryManager.BATTERY_HEALTH_COLD -> BatteryHealthStatus.COLD
        else -> BatteryHealthStatus.UNKNOWN
    }
}
