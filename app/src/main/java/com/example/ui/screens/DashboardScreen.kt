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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeviceThermostat
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Power
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.BatteryTelemetry
import com.example.domain.ChargingEstimate
import com.example.domain.ChargingStatus
import com.example.domain.LiveMonitoringStats
import com.example.settings.UserPreferences
import com.example.ui.components.AxCard
import com.example.ui.components.AxTopHeader
import com.example.ui.components.BatteryRingGauge
import com.example.ui.components.KeyValueRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.TelemetryMetricCard
import com.example.ui.theme.CoolBlue
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalAxThemeTokens
import com.example.utils.Formatters

@Composable
fun DashboardScreen(
    telemetry: BatteryTelemetry,
    liveStats: LiveMonitoringStats,
    estimate: ChargingEstimate,
    prefs: UserPreferences,
    isMonitoringActive: Boolean,
    onOpenSettings: () -> Unit,
    onOpenLive: () -> Unit,
    onOpenHealth: () -> Unit,
    onOpenDeviceInfo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAxThemeTokens.current

    Column(modifier = modifier.fillMaxSize()) {
        AxTopHeader(
            statusText = "${telemetry.status.labelId} • ${telemetry.source.label}",
            isLive = isMonitoringActive,
            animationsEnabled = prefs.animationsEnabled,
            onSettingsClick = onOpenSettings
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Battery Gauge & Power Summary Card
            item {
                AxCard(darkInDualTone = true) {
                    val heroContentColor = if (tokens.isDualTone) tokens.heroCardContent else MaterialTheme.colorScheme.onSurface
                    val heroSubColor = if (tokens.isDualTone) tokens.heroCardSubcontent else MaterialTheme.colorScheme.onSurfaceVariant
                    val heroAccent = if (tokens.isDualTone) tokens.navBarSelected else tokens.accent

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BatteryRingGauge(
                            levelPercent = telemetry.levelPercent,
                            status = telemetry.status,
                            animationsEnabled = prefs.animationsEnabled,
                            contentColor = heroContentColor,
                            subcontentColor = heroSubColor,
                            accentColor = heroAccent
                        )

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = heroAccent.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Power,
                                        contentDescription = "Sumber Daya",
                                        tint = heroAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = telemetry.source.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = heroAccent,
                                        maxLines = 1
                                    )
                                }
                            }

                            Column {
                                Text(
                                    text = "Daya Sisi Baterai",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = heroSubColor
                                )
                                Text(
                                    text = Formatters.formatPowerW(telemetry.batterySidePowerWatts),
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = JetBrainsMonoFamily
                                    ),
                                    color = heroContentColor
                                )
                                Text(
                                    text = "Estimasi V × I sisi baterai",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = heroSubColor
                                )
                            }

                            if (telemetry.status == ChargingStatus.CHARGING &&
                                estimate.hasEnoughData &&
                                estimate.etaTo100Ms != null
                            ) {
                                Column {
                                    Text(
                                        text = "Perkiraan Penuh (100%)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = heroSubColor
                                    )
                                    Text(
                                        text = Formatters.formatEtaHoursMinutes(estimate.etaTo100Ms),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = JetBrainsMonoFamily
                                        ),
                                        color = tokens.positive
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2x2 Primary Real-time Electrical Metrics
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val directionLabel = when (telemetry.isIncomingCurrent) {
                        true -> "Arus masuk ke baterai"
                        false -> "Arus keluar (beban)"
                        null -> "Arah arus tidak tersedia"
                    }
                    TelemetryMetricCard(
                        title = "Arus Listrik",
                        value = Formatters.formatCurrent(telemetry.currentNowMa, prefs.currentUnit),
                        subtitle = directionLabel,
                        icon = Icons.Rounded.ElectricBolt,
                        accentColor = if (telemetry.isIncomingCurrent == true) tokens.positive else tokens.warning,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("card_current"),
                        onClick = onOpenLive
                    )

                    TelemetryMetricCard(
                        title = "Tegangan",
                        value = Formatters.formatVoltage(telemetry.voltageV, prefs.voltageUnit),
                        subtitle = telemetry.voltageMv?.let { "$it mV" } ?: "Tidak tersedia",
                        icon = Icons.Rounded.Bolt,
                        accentColor = tokens.accent,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("card_voltage"),
                        onClick = onOpenLive
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TelemetryMetricCard(
                        title = "Daya Pengisian",
                        value = Formatters.formatPowerW(telemetry.batterySidePowerWatts),
                        subtitle = "Estimasi sisi baterai",
                        icon = Icons.Rounded.BatteryChargingFull,
                        accentColor = tokens.accent,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("card_power"),
                        onClick = onOpenLive
                    )

                    val tempColor = when {
                        (telemetry.temperatureC ?: 0.0) >= prefs.alertSettings.highTempThresholdC -> tokens.danger
                        (telemetry.temperatureC ?: 0.0) >= 38.0 -> tokens.warning
                        else -> CoolBlue
                    }
                    TelemetryMetricCard(
                        title = "Temperatur",
                        value = Formatters.formatTempC(telemetry.temperatureC),
                        subtitle = if ((telemetry.temperatureC ?: 0.0) >= prefs.alertSettings.highTempThresholdC) {
                            "Suhu tinggi"
                        } else {
                            "Normal"
                        },
                        icon = Icons.Rounded.DeviceThermostat,
                        accentColor = tempColor,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("card_temperature"),
                        onClick = onOpenLive
                    )
                }
            }

            // Charging Estimator Section
            if (telemetry.status == ChargingStatus.CHARGING) {
                item {
                    SectionHeader(
                        title = "Charging Estimator",
                        subtitle = estimate.statusNote
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    AxCard {
                        if (!estimate.hasEnoughData) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = "Estimasi",
                                    tint = tokens.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Estimasi waktu belum tersedia. Membutuhkan data tren kenaikan persentase baterai aktual.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            KeyValueRow(
                                label = "Kecepatan Pengisian Aktual",
                                value = estimate.ratePercentPerMinute?.let {
                                    String.format(java.util.Locale.US, "%.2f %% / menit", it)
                                } ?: "Belum tersedia",
                                valueColor = tokens.positive
                            )
                            KeyValueRow(
                                label = "Estimasi ke 80%",
                                value = Formatters.formatEtaHoursMinutes(estimate.etaTo80Ms)
                            )
                            KeyValueRow(
                                label = "Estimasi ke 90%",
                                value = Formatters.formatEtaHoursMinutes(estimate.etaTo90Ms)
                            )
                            KeyValueRow(
                                label = "Estimasi ke 100%",
                                value = Formatters.formatEtaHoursMinutes(estimate.etaTo100Ms)
                            )
                        }
                    }
                }
            }

            // Summary Card
            item {
                SectionHeader(
                    title = "Ringkasan Sistem Baterai",
                    subtitle = "Pembacaan real-time dari BatteryManager Android"
                )
                Spacer(modifier = Modifier.height(6.dp))
                AxCard {
                    KeyValueRow(
                        label = "Kapasitas Tersisa (Charge Counter)",
                        value = Formatters.formatCapacityMah(telemetry.chargeCounterMah)
                    )
                    KeyValueRow(
                        label = "Tegangan Baterai",
                        value = Formatters.formatVoltage(telemetry.voltageV, prefs.voltageUnit)
                    )
                    KeyValueRow(
                        label = "Arus Saat Ini",
                        value = Formatters.formatCurrent(telemetry.currentNowMa, prefs.currentUnit)
                    )
                    KeyValueRow(
                        label = "Estimasi Daya Sisi Baterai",
                        value = Formatters.formatPowerW(telemetry.batterySidePowerWatts)
                    )
                    KeyValueRow(
                        label = "Temperatur",
                        value = Formatters.formatTempC(telemetry.temperatureC)
                    )
                    KeyValueRow(
                        label = "Status Kesehatan (Android)",
                        value = telemetry.health.label,
                        valueColor = if (telemetry.health.isWarning) tokens.danger else tokens.positive
                    )
                    KeyValueRow(
                        label = "Durasi Sesi Pengisian",
                        value = if (telemetry.isPlugged && liveStats.activeSessionDurationMs > 0L) {
                            Formatters.formatDuration(liveStats.activeSessionDurationMs)
                        } else {
                            "Tidak sedang mengisi"
                        }
                    )
                }
            }

            // Quick Access to Health & Device Info
            item {
                SectionHeader(title = "Diagnostik & Perangkat")
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AxCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_health_card"),
                        onClick = onOpenHealth
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.HealthAndSafety,
                            contentDescription = "Kesehatan Baterai",
                            tint = tokens.accent,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Battery Health",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Suhu, stabilitas & diagnosa",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    AxCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_device_card"),
                        onClick = onOpenDeviceInfo
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhoneAndroid,
                            contentDescription = "Informasi Perangkat",
                            tint = tokens.accent,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Device Info",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Model, OS, CPU & layar",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
