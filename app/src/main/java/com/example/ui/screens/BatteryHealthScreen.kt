package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.database.ChargingSessionEntity
import com.example.domain.BatteryTelemetry
import com.example.domain.ChargingEstimate
import com.example.domain.LiveMonitoringStats
import com.example.domain.StabilityLevel
import com.example.domain.TelemetrySample
import com.example.settings.UserPreferences
import com.example.ui.components.AxCard
import com.example.ui.components.ChartPoint
import com.example.ui.components.KeyValueRow
import com.example.ui.components.RealtimeLineChart
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CoolBlue
import com.example.ui.theme.LocalAxThemeTokens
import com.example.utils.Formatters
import java.util.Locale

@Composable
fun BatteryHealthScreen(
    telemetry: BatteryTelemetry,
    samples: List<TelemetrySample>,
    stats: LiveMonitoringStats,
    estimate: ChargingEstimate,
    sessions: List<ChargingSessionEntity>,
    prefs: UserPreferences,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val tokens = LocalAxThemeTokens.current
    val isHighTemp = (telemetry.temperatureC ?: 0.0) >= prefs.alertSettings.highTempThresholdC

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
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("health_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Kembali",
                        tint = tokens.headerContent
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "BATTERY HEALTH & DIAGNOSTICS",
                        style = MaterialTheme.typography.titleLarge,
                        color = tokens.headerContent
                    )
                    Text(
                        text = "Diagnostik kondisi sistem baterai yang diverifikasi Android",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.headerSubcontent
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Health Card (No fake health percentage!)
            item {
                AxCard(darkInDualTone = true) {
                    val contentColor = if (tokens.isDualTone) tokens.heroCardContent else MaterialTheme.colorScheme.onSurface
                    val subColor = if (tokens.isDualTone) tokens.heroCardSubcontent else MaterialTheme.colorScheme.onSurfaceVariant
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.HealthAndSafety,
                            contentDescription = "Status Kesehatan",
                            tint = if (telemetry.health.isWarning) tokens.danger else tokens.positive,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Status Kesehatan: ${telemetry.health.label}",
                                style = MaterialTheme.typography.titleLarge,
                                color = contentColor
                            )
                            Text(
                                text = "Dilaporkan langsung oleh subsistem Android BatteryManager (tanpa estimasi persentase kesehatan palsu).",
                                style = MaterialTheme.typography.bodyMedium,
                                color = subColor
                            )
                        }
                    }
                }
            }

            // D. Battery Information
            item {
                SectionHeader(title = "D. Informasi Baterai Sistem")
                Spacer(modifier = Modifier.height(6.dp))
                AxCard {
                    KeyValueRow("Status Kesehatan (Android)", telemetry.health.label, monospaceValue = false)
                    KeyValueRow("Teknologi Baterai", telemetry.technology ?: "Tidak tersedia", monospaceValue = false)
                    KeyValueRow("Temperatur Saat Ini", Formatters.formatTempC(telemetry.temperatureC))
                    KeyValueRow("Tegangan Baterai", Formatters.formatVoltage(telemetry.voltageV, prefs.voltageUnit))
                    KeyValueRow("Current Now", Formatters.formatCurrent(telemetry.currentNowMa, prefs.currentUnit))
                    KeyValueRow("Current Average", Formatters.formatCurrent(telemetry.currentAvgMa, prefs.currentUnit))
                    KeyValueRow("Charge Counter", Formatters.formatCapacityMah(telemetry.chargeCounterMah))
                    KeyValueRow("Energy Counter", Formatters.formatEnergyMwh(telemetry.energyCounterMwh))
                    KeyValueRow(
                        label = "Kapasitas Desain",
                        value = "Tidak didukung perangkat (API publik)",
                        monospaceValue = false
                    )
                    KeyValueRow(
                        label = "Kapasitas Terukur Penuh",
                        value = if (telemetry.levelPercent >= 99 && telemetry.chargeCounterMah != null) {
                            Formatters.formatCapacityMah(telemetry.chargeCounterMah)
                        } else {
                            "Tidak didukung perangkat"
                        },
                        monospaceValue = false
                    )
                }
            }

            // A. Temperature Analysis
            item {
                SectionHeader(title = "A. Temperature Analysis")
                Spacer(modifier = Modifier.height(6.dp))
                if (isHighTemp) {
                    AxCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = "Peringatan Suhu Tinggi",
                                tint = tokens.danger
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Peringatan: Suhu baterai (${Formatters.formatTempC(telemetry.temperatureC)}) melewati batas aman ${prefs.alertSettings.highTempThresholdC}°C.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.danger
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
                val tempPts = remember(samples) {
                    samples.mapNotNull { s -> s.temperatureC?.let { ChartPoint(s.timestampMillis, it) } }
                }
                RealtimeLineChart(
                    title = "Riwayat & Analisis Suhu",
                    unit = "°C",
                    points = tempPts,
                    lineColor = if (isHighTemp) tokens.danger else CoolBlue,
                    valueFormatter = { v -> String.format(Locale.US, "%.1f", v) }
                )
            }

            // B. Charging Stability
            item {
                SectionHeader(title = "B. Charging Stability")
                Spacer(modifier = Modifier.height(6.dp))
                AxCard {
                    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
                    fun stabilityColor(level: StabilityLevel) = when (level) {
                        StabilityLevel.STABLE -> tokens.positive
                        StabilityLevel.MODERATE -> tokens.warning
                        StabilityLevel.FLUCTUATING -> tokens.danger
                        StabilityLevel.INSUFFICIENT -> mutedColor
                    }
                    KeyValueRow(
                        label = "Stabilitas Arus",
                        value = stats.currentStability.label,
                        valueColor = stabilityColor(stats.currentStability),
                        monospaceValue = false
                    )
                    KeyValueRow(
                        label = "Stabilitas Tegangan",
                        value = stats.voltageStability.label,
                        valueColor = stabilityColor(stats.voltageStability),
                        monospaceValue = false
                    )
                    KeyValueRow(
                        label = "Stabilitas Daya",
                        value = stats.powerStability.label,
                        valueColor = stabilityColor(stats.powerStability),
                        monospaceValue = false
                    )
                }
            }

            // C. Charging Behavior & Session Comparison
            item {
                SectionHeader(title = "C. Charging Behavior & Perbandingan Sesi")
                Spacer(modifier = Modifier.height(6.dp))
                AxCard {
                    KeyValueRow(
                        label = "Kecepatan Pengisian Saat Ini",
                        value = estimate.ratePercentPerMinute?.let {
                            String.format(Locale.US, "%.2f %% / menit", it)
                        } ?: "Belum tersedia"
                    )
                    val recent = sessions.filter { !it.isActive }.take(3)
                    if (recent.isEmpty()) {
                        Text(
                            text = "Belum ada sesi selesai untuk dibandingkan.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Perbandingan ${recent.size} Sesi Terakhir:",
                            style = MaterialTheme.typography.labelLarge
                        )
                        recent.forEach { s ->
                            KeyValueRow(
                                label = "${Formatters.formatDate(s.startTimeMillis)} (${s.startLevelPercent}%→${s.endLevelPercent}%)",
                                value = "${Formatters.formatPowerW(s.avgPowerWatts)} • ${Formatters.formatDuration(s.durationMillis)}"
                            )
                        }
                    }
                }
            }
        }
    }
}
