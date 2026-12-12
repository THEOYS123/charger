package com.example.utils

import com.example.domain.CurrentUnit
import com.example.domain.VoltageUnit
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object Formatters {

    private val idLocale = Locale("id", "ID")
    private val timeFormat = SimpleDateFormat("HH:mm:ss", idLocale)
    private val shortTimeFormat = SimpleDateFormat("HH:mm", idLocale)
    private val dateFormat = SimpleDateFormat("dd MMM yyyy", idLocale)
    private val dateTimeFormat = SimpleDateFormat("dd MMM yyyy, HH:mm", idLocale)

    fun formatCurrent(valueMa: Double?, unit: CurrentUnit): String {
        if (valueMa == null) return "Tidak tersedia"
        return when (unit) {
            CurrentUnit.MA -> formatCurrentMa(valueMa)
            CurrentUnit.A -> String.format(idLocale, "%.3f A", valueMa / 1000.0)
        }
    }

    fun formatCurrentMa(valueMa: Double): String {
        val nf = NumberFormat.getIntegerInstance(Locale.US)
        val rounded = kotlin.math.round(valueMa).toLong()
        val prefix = if (rounded > 0) "+" else ""
        return "$prefix${nf.format(rounded)} mA"
    }

    fun formatCurrentAbs(valueMa: Double?, unit: CurrentUnit): String {
        if (valueMa == null) return "Tidak tersedia"
        return when (unit) {
            CurrentUnit.MA -> {
                val nf = NumberFormat.getIntegerInstance(Locale.US)
                "${nf.format(kotlin.math.round(abs(valueMa)).toLong())} mA"
            }
            CurrentUnit.A -> String.format(idLocale, "%.3f A", abs(valueMa) / 1000.0)
        }
    }

    fun formatVoltage(voltageV: Double?, unit: VoltageUnit): String {
        if (voltageV == null) return "Tidak tersedia"
        return when (unit) {
            VoltageUnit.V -> formatVoltageV(voltageV)
            VoltageUnit.MV -> "${kotlin.math.round(voltageV * 1000.0).toInt()} mV"
        }
    }

    fun formatVoltageV(voltageV: Double): String {
        return String.format(Locale.US, "%.3f V", voltageV)
    }

    fun formatPowerW(watts: Double?): String {
        if (watts == null) return "Tidak tersedia"
        return String.format(Locale.US, "%.2f W", watts)
    }

    fun formatTempC(tempC: Double?): String {
        if (tempC == null) return "Tidak tersedia"
        return String.format(Locale.US, "%.1f°C", tempC)
    }

    fun formatDuration(durationMs: Long?): String {
        if (durationMs == null || durationMs < 0L) return "Belum tersedia"
        val totalSeconds = durationMs / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return when {
            hours > 0 -> "${hours}j ${minutes}m"
            minutes > 0 -> "${minutes}m ${seconds}d"
            else -> "${seconds}d"
        }
    }

    fun formatEtaHoursMinutes(etaMs: Long?): String {
        if (etaMs == null || etaMs < 0L) return "Belum tersedia"
        if (etaMs == 0L) return "Tercapai"
        val totalMinutes = (etaMs / 60_000L).coerceAtLeast(1L)
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return if (hours > 0) "${hours} jam ${minutes} menit" else "${minutes} menit"
    }

    fun formatTime(timestampMs: Long): String = timeFormat.format(Date(timestampMs))

    fun formatShortTime(timestampMs: Long): String = shortTimeFormat.format(Date(timestampMs))

    fun formatDate(timestampMs: Long): String = dateFormat.format(Date(timestampMs))

    fun formatDateTime(timestampMs: Long): String = dateTimeFormat.format(Date(timestampMs))

    fun formatCapacityMah(mah: Double?): String {
        if (mah == null || mah <= 0.0) return "Tidak didukung perangkat"
        return String.format(Locale.US, "%.0f mAh", mah)
    }

    fun formatEnergyMwh(mwh: Double?): String {
        if (mwh == null || mwh <= 0.0) return "Tidak didukung perangkat"
        return String.format(Locale.US, "%.0f mWh", mwh)
    }
}
