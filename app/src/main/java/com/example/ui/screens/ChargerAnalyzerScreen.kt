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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cable
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Power
import androidx.compose.material.icons.rounded.PowerOff
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.BatteryTelemetry
import com.example.domain.ChargingSource
import com.example.domain.LiveMonitoringStats
import com.example.domain.ManualChargerSpec
import com.example.domain.StabilityLevel
import com.example.domain.TelemetrySample
import com.example.settings.UserPreferences
import com.example.ui.components.AxCard
import com.example.ui.components.ChartPoint
import com.example.ui.components.KeyValueRow
import com.example.ui.components.RealtimeLineChart
import com.example.ui.components.SectionHeader
import com.example.ui.theme.LocalAxThemeTokens
import com.example.utils.Formatters
import java.util.Locale

@Composable
fun ChargerAnalyzerScreen(
    telemetry: BatteryTelemetry,
    samples: List<TelemetrySample>,
    stats: LiveMonitoringStats,
    prefs: UserPreferences,
    onSaveManualSpec: (ManualChargerSpec) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAxThemeTokens.current

    var brand by remember(prefs.manualChargerSpec) { mutableStateOf(prefs.manualChargerSpec.brand) }
    var outVoltage by remember(prefs.manualChargerSpec) { mutableStateOf(prefs.manualChargerSpec.outputVoltageV) }
    var outCurrent by remember(prefs.manualChargerSpec) { mutableStateOf(prefs.manualChargerSpec.outputCurrentA) }
    var ratedWatt by remember(prefs.manualChargerSpec) { mutableStateOf(prefs.manualChargerSpec.ratedWattageW) }
    var cableType by remember(prefs.manualChargerSpec) { mutableStateOf(prefs.manualChargerSpec.cableType) }

    LaunchedEffect(prefs.manualChargerSpec) {
        brand = prefs.manualChargerSpec.brand
        outVoltage = prefs.manualChargerSpec.outputVoltageV
        outCurrent = prefs.manualChargerSpec.outputCurrentA
        ratedWatt = prefs.manualChargerSpec.ratedWattageW
        cableType = prefs.manualChargerSpec.cableType
    }

    Column(modifier = modifier.fillMaxSize()) {
        Surface(
            color = tokens.headerBackground,
            contentColor = tokens.headerContent,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Text(
                    text = "CHARGER & POWER ANALYZER",
                    style = MaterialTheme.typography.titleLarge,
                    color = tokens.headerContent
                )
                Text(
                    text = "Analisis sumber pengisian, stabilitas daya sisi baterai & spesifikasi manual",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.headerSubcontent
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Connection Status Banner
            item {
                AxCard(darkInDualTone = true) {
                    val contentColor = if (tokens.isDualTone) tokens.heroCardContent else MaterialTheme.colorScheme.onSurface
                    val subColor = if (tokens.isDualTone) tokens.heroCardSubcontent else MaterialTheme.colorScheme.onSurfaceVariant
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (telemetry.isPlugged) Icons.Rounded.Power else Icons.Rounded.PowerOff,
                            contentDescription = "Status Charger",
                            tint = if (telemetry.isPlugged) tokens.positive else tokens.warning,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (telemetry.isPlugged) "Charger Terhubung" else "Charger Terputus",
                                style = MaterialTheme.typography.titleLarge,
                                color = contentColor
                            )
                            Text(
                                text = "Sumber: ${telemetry.source.label} • Status: ${telemetry.status.labelId}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = subColor
                            )
                        }
                    }
                }
            }

            // Battery-side Power & Stability Analysis
            item {
                SectionHeader(
                    title = "Analisis Daya Sisi Baterai",
                    subtitle = "Tegangan baterai tidak sama dengan tegangan output adaptor"
                )
                Spacer(modifier = Modifier.height(6.dp))
                AxCard {
                    KeyValueRow(
                        label = "Sumber Pengisian",
                        value = telemetry.source.label,
                        monospaceValue = false
                    )
                    KeyValueRow(
                        label = "Tegangan Baterai",
                        value = Formatters.formatVoltage(telemetry.voltageV, prefs.voltageUnit)
                    )
                    KeyValueRow(
                        label = "Arus Baterai",
                        value = Formatters.formatCurrent(telemetry.currentNowMa, prefs.currentUnit)
                    )
                    KeyValueRow(
                        label = "Estimasi Daya Sisi Baterai",
                        value = Formatters.formatPowerW(telemetry.batterySidePowerWatts),
                        valueColor = tokens.accent
                    )
                    KeyValueRow(
                        label = "Daya Rata-rata Sesi",
                        value = Formatters.formatPowerW(stats.powerStats.avg)
                    )
                    KeyValueRow(
                        label = "Daya Tertinggi Sesi",
                        value = Formatters.formatPowerW(stats.powerStats.max)
                    )
                    KeyValueRow(
                        label = "Durasi Pengisian Sesi",
                        value = if (telemetry.isPlugged && stats.activeSessionDurationMs > 0L) {
                            Formatters.formatDuration(stats.activeSessionDurationMs)
                        } else "Tidak aktif"
                    )
                    val stabilityColor = when (stats.currentStability) {
                        StabilityLevel.STABLE -> tokens.positive
                        StabilityLevel.MODERATE -> tokens.warning
                        StabilityLevel.FLUCTUATING -> tokens.danger
                        StabilityLevel.INSUFFICIENT -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    KeyValueRow(
                        label = "Stabilitas Pembacaan Arus",
                        value = stats.currentStability.label,
                        valueColor = stabilityColor,
                        monospaceValue = false
                    )
                }
            }

            // Voltage & Power History Graphs
            item {
                val powerPts = remember(samples) {
                    samples.mapNotNull { s -> s.powerWatts?.let { ChartPoint(s.timestampMillis, it) } }
                }
                RealtimeLineChart(
                    title = "Riwayat Daya Sisi Baterai",
                    unit = "W",
                    points = powerPts,
                    lineColor = tokens.accent,
                    valueFormatter = { v -> String.format(Locale.US, "%.2f", v) }
                )
            }

            item {
                val voltagePts = remember(samples) {
                    samples.mapNotNull { s -> s.voltageV?.let { ChartPoint(s.timestampMillis, it) } }
                }
                RealtimeLineChart(
                    title = "Riwayat Perubahan Tegangan",
                    unit = "V",
                    points = voltagePts,
                    lineColor = tokens.positive,
                    valueFormatter = { v -> String.format(Locale.US, "%.3f", v) }
                )
            }

            // Honest System Charger Info
            item {
                SectionHeader(
                    title = "Informasi Charger (Deteksi Sistem)",
                    subtitle = "Hanya menampilkan data yang benar-benar disediakan Android"
                )
                Spacer(modifier = Modifier.height(6.dp))
                AxCard {
                    KeyValueRow(
                        label = "Jenis Koneksi Terdeteksi",
                        value = telemetry.source.label,
                        monospaceValue = false
                    )
                    KeyValueRow(
                        label = "Info USB / Wireless",
                        value = when (telemetry.source) {
                            ChargingSource.USB -> "Terhubung via port USB"
                            ChargingSource.WIRELESS -> "Pengisian nirkabel (Wireless)"
                            ChargingSource.AC -> "Terhubung via adaptor AC"
                            ChargingSource.DOCK -> "Terhubung via Dock"
                            else -> "Tidak terhubung"
                        },
                        monospaceValue = false
                    )
                    KeyValueRow(
                        label = "Merek / Nama Charger",
                        value = "Tidak didukung perangkat",
                        monospaceValue = false
                    )
                    KeyValueRow(
                        label = "Protokol Pengisian (PD/QC/PPS)",
                        value = "Tidak tersedia (API Android)",
                        monospaceValue = false
                    )
                    KeyValueRow(
                        label = "Kemampuan Fast Charging",
                        value = "Tidak dapat diverifikasi langsung",
                        monospaceValue = false
                    )
                    KeyValueRow(
                        label = "Informasi Kabel",
                        value = "Tidak didukung perangkat",
                        monospaceValue = false
                    )
                    KeyValueRow(
                        label = "Daya Maksimum (Input Manual)",
                        value = if (prefs.manualChargerSpec.ratedWattageW.isNotBlank()) {
                            "${prefs.manualChargerSpec.ratedWattageW} W (manual)"
                        } else {
                            "Belum diisi pengguna"
                        },
                        monospaceValue = false
                    )
                }
            }

            // Manual Charger Spec Input
            item {
                SectionHeader(
                    title = "Spesifikasi Charger Manual",
                    subtitle = "Input manual pengguna — bukan hasil deteksi otomatis sistem"
                )
                Spacer(modifier = Modifier.height(6.dp))
                AxCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.EditNote,
                            contentDescription = "Input Manual",
                            tint = tokens.accent
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Label: Data di bawah diisi manual oleh pengguna untuk referensi perbandingan.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = brand,
                        onValueChange = { brand = it },
                        label = { Text("Merek / Model Charger") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manual_charger_brand")
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = outVoltage,
                            onValueChange = { outVoltage = it },
                            label = { Text("Output Voltage (V)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("manual_charger_voltage")
                        )
                        OutlinedTextField(
                            value = outCurrent,
                            onValueChange = { outCurrent = it },
                            label = { Text("Output Current (A)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("manual_charger_current")
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = ratedWatt,
                            onValueChange = { ratedWatt = it },
                            label = { Text("Rated Wattage (W)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("manual_charger_watt")
                        )
                        OutlinedTextField(
                            value = cableType,
                            onValueChange = { cableType = it },
                            label = { Text("Jenis Kabel") },
                            placeholder = { Text("USB-C to C") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Cable, contentDescription = null)
                            },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("manual_charger_cable")
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = {
                            onSaveManualSpec(
                                ManualChargerSpec(
                                    brand = brand.trim(),
                                    outputVoltageV = outVoltage.trim(),
                                    outputCurrentA = outCurrent.trim(),
                                    ratedWattageW = ratedWatt.trim(),
                                    cableType = cableType.trim()
                                )
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_manual_charger_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Simpan Spesifikasi Manual")
                    }
                }
            }
        }
    }
}
