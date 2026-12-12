package com.example

import com.example.domain.BatteryCalculator
import com.example.domain.ChargingEstimator
import com.example.domain.StabilityLevel
import com.example.domain.TelemetrySample
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BatteryMonitorUnitTest {

    @Test
    fun `unit conversions are accurate`() {
        assertEquals(1500.0, BatteryCalculator.microAmpsToMilliAmps(1_500_000), 0.001)
        assertEquals(4.156, BatteryCalculator.milliVoltsToVolts(4156), 0.0001)
        assertEquals(37.4, BatteryCalculator.tenthsCelsiusToCelsius(374), 0.01)
    }

    @Test
    fun `battery side power calculation matches V times I over 1000`() {
        // 4.156 V * 1424 mA / 1000 = 5.918144 W
        val watts = BatteryCalculator.calculateBatteryPowerWatts(4.156, 1424.0)
        assertEquals(5.918144, watts, 0.0001)
    }

    @Test
    fun `stability classification detects stable and fluctuating signals`() {
        val stable = listOf(1500.0, 1510.0, 1495.0, 1505.0, 1498.0, 1502.0)
        assertEquals(StabilityLevel.STABLE, BatteryCalculator.evaluateStability(stable))

        val fluctuating = listOf(400.0, 1800.0, 300.0, 2100.0, 500.0, 1900.0)
        assertEquals(StabilityLevel.FLUCTUATING, BatteryCalculator.evaluateStability(fluctuating))
    }

    @Test
    fun `charging estimator returns insufficient data when not enough trend`() {
        val estimate = ChargingEstimator.estimate(
            isCharging = true,
            currentLevelPercent = 45,
            sessionStartTimeMs = System.currentTimeMillis(),
            sessionStartLevel = 45,
            samples = emptyList(),
            systemRemainingMs = null
        )
        assertFalse(estimate.hasEnoughData)
    }

    @Test
    fun `charging estimator computes positive rate from real level progress`() {
        val t0 = 1_000_000L
        val samples = listOf(
            TelemetrySample(t0, 50f, 1500.0, 4.0, 6.0, 34.0),
            TelemetrySample(t0 + 120_000L, 52f, 1500.0, 4.05, 6.075, 34.5)
        )
        val estimate = ChargingEstimator.estimate(
            isCharging = true,
            currentLevelPercent = 52,
            sessionStartTimeMs = t0,
            sessionStartLevel = 50,
            samples = samples,
            systemRemainingMs = null
        )
        assertTrue(estimate.hasEnoughData)
        assertEquals(1.0, estimate.ratePercentPerMinute!!, 0.01)
        assertTrue((estimate.etaTo80Ms ?: 0L) > 0L)
        assertTrue((estimate.etaTo100Ms ?: 0L) > (estimate.etaTo90Ms ?: 0L))
    }
}
