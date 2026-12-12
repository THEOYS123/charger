package com.example.domain

import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt

object BatteryCalculator {

    /**
     * Konversi mikroampere (µA) ke miliampere (mA).
     */
    fun microAmpsToMilliAmps(microAmps: Int): Double = microAmps / 1000.0

    /**
     * Konversi milivolt (mV) ke volt (V).
     */
    fun milliVoltsToVolts(milliVolts: Int): Double = milliVolts / 1000.0

    /**
     * Konversi persepuluh derajat Celsius ke derajat Celsius (°C).
     */
    fun tenthsCelsiusToCelsius(tenths: Int): Double = tenths / 10.0

    /**
     * Hitung estimasi daya sisi baterai dalam Watt:
     * P(W) = V(V) * I(mA) / 1000.0
     */
    fun calculateBatteryPowerWatts(voltageVolts: Double, currentMilliAmps: Double): Double {
        if (voltageVolts <= 0.0) return 0.0
        return (voltageVolts * abs(currentMilliAmps)) / 1000.0
    }

    fun computeStats(values: List<Double>, latest: Double?): MetricStats {
        if (values.isEmpty()) {
            return MetricStats(current = latest, min = latest, max = latest, avg = latest)
        }
        val min = values.minOrNull()
        val max = values.maxOrNull()
        val avg = values.average()
        return MetricStats(
            current = latest ?: values.lastOrNull(),
            min = min,
            max = max,
            avg = avg
        )
    }

    fun evaluateStability(values: List<Double>): StabilityLevel {
        if (values.size < 6) return StabilityLevel.INSUFFICIENT
        val mean = values.average()
        if (abs(mean) < 1e-6) return StabilityLevel.STABLE
        val variance = values.map { (it - mean).pow(2) }.average()
        val stdDev = sqrt(variance)
        val cv = (stdDev / abs(mean)) * 100.0 // Coefficient of Variation in %
        return when {
            cv < 8.0 -> StabilityLevel.STABLE
            cv < 22.0 -> StabilityLevel.MODERATE
            else -> StabilityLevel.FLUCTUATING
        }
    }
}

object ChargingEstimator {

    /**
     * Menghitung estimasi waktu pengisian berdasarkan tren kenaikan persentase aktual
     * selama sesi pengisian berlangsung, atau fallback ke API sistem jika valid.
     */
    fun estimate(
        isCharging: Boolean,
        currentLevelPercent: Int,
        sessionStartTimeMs: Long?,
        sessionStartLevel: Int?,
        samples: List<TelemetrySample>,
        systemRemainingMs: Long?
    ): ChargingEstimate {
        if (!isCharging) {
            return ChargingEstimate(
                hasEnoughData = false,
                statusNote = "Perangkat tidak sedang mengisi daya"
            )
        }
        if (currentLevelPercent >= 100) {
            return ChargingEstimate(
                hasEnoughData = true,
                ratePercentPerMinute = 0.0,
                etaTo80Ms = 0L,
                etaTo90Ms = 0L,
                etaTo100Ms = 0L,
                statusNote = "Baterai sudah penuh 100%"
            )
        }

        // Hitung laju aktual dari sampel charging atau dari awal sesi
        var ratePerMin: Double? = null
        val chargingSamples = samples.filter { it.timestampMillis > 0 }
        if (chargingSamples.size >= 2) {
            val first = chargingSamples.first()
            val last = chargingSamples.last()
            val dtMin = (last.timestampMillis - first.timestampMillis) / 60_000.0
            val dLevel = (last.levelPercent - first.levelPercent).toDouble()
            if (dtMin >= 0.5 && dLevel >= 1.0) {
                ratePerMin = dLevel / dtMin
            }
        }

        if (ratePerMin == null && sessionStartTimeMs != null && sessionStartLevel != null) {
            val dtMin = (System.currentTimeMillis() - sessionStartTimeMs) / 60_000.0
            val dLevel = (currentLevelPercent - sessionStartLevel).toDouble()
            if (dtMin >= 0.5 && dLevel >= 1.0) {
                ratePerMin = dLevel / dtMin
            }
        }

        // Jika laju aktual belum cukup, cek apakah sistem Android menyediakan computeChargeTimeRemaining()
        if (ratePerMin == null || ratePerMin <= 0.01) {
            if (systemRemainingMs != null && systemRemainingMs > 0L) {
                val remainingPct = (100 - currentLevelPercent).coerceAtLeast(1)
                val derivedRate = remainingPct / (systemRemainingMs / 60_000.0)
                return ChargingEstimate(
                    hasEnoughData = true,
                    ratePercentPerMinute = derivedRate,
                    etaTo80Ms = if (currentLevelPercent < 80) {
                        ((80 - currentLevelPercent).toDouble() / remainingPct * systemRemainingMs).toLong()
                    } else 0L,
                    etaTo90Ms = if (currentLevelPercent < 90) {
                        ((90 - currentLevelPercent).toDouble() / remainingPct * systemRemainingMs).toLong()
                    } else 0L,
                    etaTo100Ms = systemRemainingMs,
                    statusNote = "Berdasarkan estimasi sistem Android & kondisi sesi saat ini"
                )
            }
            return ChargingEstimate(
                hasEnoughData = false,
                statusNote = "Data belum mencukupi. Menunggu perubahan persentase baterai aktual..."
            )
        }

        // Perhitungkan perlambatan trickle-charge di atas 80% secara realistis jika target melewati 80%
        fun etaTo(target: Int): Long {
            if (currentLevelPercent >= target) return 0L
            val delta = target - currentLevelPercent
            // Di atas 80%, kecepatan pengisian Li-ion biasanya melambat (CC -> CV)
            val effectiveMinutes = if (target > 80 && currentLevelPercent < 80) {
                val below80 = (80 - currentLevelPercent) / ratePerMin
                val above80 = (target - 80) / (ratePerMin * 0.65)
                below80 + above80
            } else if (currentLevelPercent >= 80) {
                delta / ratePerMin
            } else {
                delta / ratePerMin
            }
            return (effectiveMinutes * 60_000.0).toLong().coerceAtLeast(60_000L)
        }

        return ChargingEstimate(
            hasEnoughData = true,
            ratePercentPerMinute = ratePerMin,
            etaTo80Ms = etaTo(80),
            etaTo90Ms = etaTo(90),
            etaTo100Ms = etaTo(100),
            statusNote = "Dihitung dari kecepatan pengisian aktual sesi ini"
        )
    }
}
