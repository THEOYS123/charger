package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.BatteryTelemetry
import com.example.domain.ChargingEstimate
import com.example.domain.CurrentUnit
import com.example.domain.LiveMonitoringStats
import com.example.domain.TelemetrySample
import com.example.domain.VoltageUnit
import com.example.settings.UserPreferences
import com.example.ui.components.AxCard
import com.example.ui.components.ChartPoint
import com.example.ui.components.KeyValueRow
import com.example.ui.components.LivePulseBadge
import com.example.ui.components.RealtimeLineChart
import com.example.ui.theme.CoolBlue
import com.example.ui.theme.LocalAxThemeTokens
import com.example.utils.Formatters
import java.util.Locale

private enum class LiveMetricTab(val title: String) {
    ALL("Semua"),
    CURRENT("Arus"),
    VOLTAGE("Tegangan"),
    POWER("Daya"),
    TEMPERATURE("Suhu"),
    LEVEL("Level")
}

@Composable
fun LiveMonitorScreen(
    telemetry: BatteryTelemetry,
    samples: List<TelemetrySample>,
    stats: LiveMonitoringStats,
    estimate: ChargingEstimate,
    prefs: UserPreferences,
    isMonitoringActive: Boolean,
    onResetBuffer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAxThemeTokens.current
    var selectedTab by remember { mutableStateOf(LiveMetricTab.ALL) }

    Column(modifier = modifier.fillMaxSize()) {
        Surface(
            color = tokens.headerBackground,
            contentColor = tokens.headerContent,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "LIVE MONITOR",
                        style = MaterialTheme.typography.titleLarge,
                        color = tokens.headerContent
                    )
                    val lastUpdateStr = if (stats.lastUpdatedMillis > 0L) {
                        "Pembaruan: ${Formatters.formatTime(stats.lastUpdatedMillis)} • Interval ${prefs.pollingIntervalMs / 1000}d"
                    } else {
                        "Menunggu pembacaan sensor..."
                    }
                    Text(
                        text = lastUpdateStr,
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.headerSubcontent
                    )
                }
                LivePulseBadge(
                    isActive = isMonitoringActive,
                    label = "LIVE DATA",
                    animationsEnabled = prefs.animationsEnabled
                )
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(
                    onClick = onResetBuffer,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("live_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Reset data grafik live",
                        tint = tokens.headerContent
                    )
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(LiveMetricTab.entries) { tab ->
                FilterChip(
                    selected = selectedTab == tab,
                    onClick = { selectedTab = tab },
                    label = { Text(tab.title) },
                    modifier = Modifier.testTag("live_tab_${tab.name.lowercase()}")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // A. Current Monitoring
            if (selectedTab == LiveMetricTab.ALL || selectedTab == LiveMetricTab.CURRENT) {
                item {
                    val directionText = when (telemetry.isIncomingCurrent) {
                        true -> "Arus Masuk (Charging)"
                        false -> "Arus Keluar (Discharging)"
                        null -> "Tidak tersedia"
                    }
                    AxCard {
                        Text(
                            text = "A. Pemantauan Arus (Current)",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        KeyValueRow(
                            label = "Current Now",
                            value = Formatters.formatCurrent(telemetry.currentNowMa, prefs.currentUnit),
                            valueColor = if (telemetry.isIncomingCurrent == true) tokens.positive else tokens.warning
                        )
                        KeyValueRow(
                            label = "Current Average (Sistem)",
                            value = Formatters.formatCurrent(telemetry.currentAvgMa, prefs.currentUnit)
                        )
                        KeyValueRow(
                            label = "Arus Minimum (Sesi)",
                            value = Formatters.formatCurrent(stats.currentStats.min, prefs.currentUnit)
                        )
                        KeyValueRow(
                            label = "Arus Maksimum (Sesi)",
                            value = Formatters.formatCurrent(stats.currentStats.max, prefs.currentUnit)
                        )
                        KeyValueRow(
                            label = "Rata-rata Arus (Sesi)",
                            value = Formatters.formatCurrent(stats.currentStats.avg, prefs.currentUnit)
                        )
                        KeyValueRow(
                            label = "Arah Arus",
                            value = directionText,
                            monospaceValue = false
                        )
                    }
                }

                item {
                    val currentPts = remember(samples, prefs.currentUnit) {
                        samples.mapNotNull { s ->
                            s.currentMa?.let { ma ->
                                val v = if (prefs.currentUnit == CurrentUnit.A) ma / 1000.0 else ma
                                ChartPoint(s.timestampMillis, v)
                            }
                        }
                    }
                    RealtimeLineChart(
                        title = "Grafik Arus Listrik",
                        unit = prefs.currentUnit.symbol,
                        points = currentPts,
                        lineColor = if (telemetry.isIncomingCurrent == true) tokens.positive else tokens.warning,
                        valueFormatter = { v ->
                            if (prefs.currentUnit == CurrentUnit.A) {
                                String.format(Locale.US, "%.3f", v)
                            } else {
                                String.format(Locale.US, "%.0f", v)
                            }
                        }
                    )
                }
            }

            // B. Voltage Monitoring
            if (selectedTab == LiveMetricTab.ALL || selectedTab == LiveMetricTab.VOLTAGE) {
                item {
                    AxCard {
                        Text(
                            text = "B. Pemantauan Tegangan (Voltage)",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        KeyValueRow(
                            label = "Tegangan Baterai (V)",
                            value = Formatters.formatVoltage(telemetry.voltageV, VoltageUnit.V)
                        )
                        KeyValueRow(
                            label = "Tegangan Baterai (mV)",
                            value = Formatters.formatVoltage(telemetry.voltageV, VoltageUnit.MV)
                        )
                        KeyValueRow(
                            label = "Tegangan Minimum",
                            value = Formatters.formatVoltage(stats.voltageStats.min, prefs.voltageUnit)
                        )
                        KeyValueRow(
                            label = "Tegangan Maksimum",
                            value = Formatters.formatVoltage(stats.voltageStats.max, prefs.voltageUnit)
                        )
                        KeyValueRow(
                            label = "Tegangan Rata-rata",
                            value = Formatters.formatVoltage(stats.voltageStats.avg, prefs.voltageUnit)
                        )
                    }
                }

                item {
                    val voltagePts = remember(samples, prefs.voltageUnit) {
                        samples.mapNotNull { s ->
                            s.voltageV?.let { v ->
                                val value = if (prefs.voltageUnit == VoltageUnit.MV) v * 1000.0 else v
                                ChartPoint(s.timestampMillis, value)
                            }
                        }
                    }
                    RealtimeLineChart(
                        title = "Grafik Tegangan Baterai",
                        unit = prefs.voltageUnit.symbol,
                        points = voltagePts,
                        lineColor = tokens.accent,
                        valueFormatter = { v ->
                            if (prefs.voltageUnit == VoltageUnit.MV) {
                                String.format(Locale.US, "%.0f", v)
                            } else {
                                String.format(Locale.US, "%.3f", v)
                            }
                        }
                    )
                }
            }

            // C. Power Monitoring
            if (selectedTab == LiveMetricTab.ALL || selectedTab == LiveMetricTab.POWER) {
                item {
                    AxCard {
                        Text(
                            text = "C. Pemantauan Daya Sisi Baterai (Power)",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "P(W) = V(V) × I(mA) / 1000 • Bukan daya output adaptor",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        KeyValueRow(
                            label = "Estimasi Daya Saat Ini",
                            value = Formatters.formatPowerW(telemetry.batterySidePowerWatts),
                            valueColor = tokens.accent
                        )
                        KeyValueRow(
                            label = "Estimasi Daya Minimum",
                            value = Formatters.formatPowerW(stats.powerStats.min)
                        )
                        KeyValueRow(
                            label = "Estimasi Daya Maksimum",
                            value = Formatters.formatPowerW(stats.powerStats.max)
                        )
                        KeyValueRow(
                            label = "Estimasi Daya Rata-rata",
                            value = Formatters.formatPowerW(stats.powerStats.avg)
                        )
                    }
                }

                item {
                    val powerPts = remember(samples) {
                        samples.mapNotNull { s ->
                            s.powerWatts?.let { ChartPoint(s.timestampMillis, it) }
                        }
                    }
                    RealtimeLineChart(
                        title = "Grafik Daya Sisi Baterai",
                        unit = "W",
                        points = powerPts,
                        lineColor = tokens.accent,
                        valueFormatter = { v -> String.format(Locale.US, "%.2f", v) }
                    )
                }
            }

            // D. Temperature Monitoring
            if (selectedTab == LiveMetricTab.ALL || selectedTab == LiveMetricTab.TEMPERATURE) {
                item {
                    AxCard {
                        Text(
                            text = "D. Pemantauan Temperatur",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        KeyValueRow(
                            label = "Suhu Baterai Saat Ini",
                            value = Formatters.formatTempC(telemetry.temperatureC),
                            valueColor = if ((telemetry.temperatureC ?: 0.0) >= prefs.alertSettings.highTempThresholdC) {
                                tokens.danger
                            } else CoolBlue
                        )
                        KeyValueRow(
                            label = "Suhu Minimum",
                            value = Formatters.formatTempC(stats.temperatureStats.min)
                        )
                        KeyValueRow(
                            label = "Suhu Maksimum",
                            value = Formatters.formatTempC(stats.temperatureStats.max)
                        )
                        KeyValueRow(
                            label = "Suhu Rata-rata",
                            value = Formatters.formatTempC(stats.temperatureStats.avg)
                        )
                    }
                }

                item {
                    val tempPts = remember(samples) {
                        samples.mapNotNull { s ->
                            s.temperatureC?.let { ChartPoint(s.timestampMillis, it) }
                        }
                    }
                    RealtimeLineChart(
                        title = "Grafik Temperatur Baterai",
                        unit = "°C",
                        points = tempPts,
                        lineColor = CoolBlue,
                        valueFormatter = { v -> String.format(Locale.US, "%.1f", v) }
                    )
                }
            }

            // E. Battery Level Monitoring
            if (selectedTab == LiveMetricTab.ALL || selectedTab == LiveMetricTab.LEVEL) {
                item {
                    AxCard {
                        Text(
                            text = "E. Pemantauan Level Baterai",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        KeyValueRow(
                            label = "Persentase Saat Ini",
                            value = "${telemetry.levelPercent}%"
                        )
                        KeyValueRow(
                            label = "Perubahan Selama Monitoring",
                            value = "${if (stats.levelDeltaPercent >= 0) "+" else ""}${stats.levelDeltaPercent}%"
                        )
                        KeyValueRow(
                            label = "Kecepatan Kenaikan",
                            value = estimate.ratePercentPerMinute?.let {
                                String.format(Locale.US, "%.2f %%/mnt", it)
                            } ?: "Belum cukup data"
                        )
                        KeyValueRow(
                            label = "Estimasi Waktu Penuh",
                            value = if (estimate.hasEnoughData) {
                                Formatters.formatEtaHoursMinutes(estimate.etaTo100Ms)
                            } else {
                                "Belum tersedia"
                            }
                        )
                    }
                }

                item {
                    val levelPts = remember(samples) {
                        samples.map { ChartPoint(it.timestampMillis, it.levelPercent.toDouble()) }
                    }
                    RealtimeLineChart(
                        title = "Grafik Level Baterai",
                        unit = "%",
                        points = levelPts,
                        lineColor = tokens.positive,
                        valueFormatter = { v -> String.format(Locale.US, "%.0f", v) }
                    )
                }
            }
        }
    }
}
