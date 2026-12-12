package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.Button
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
import com.example.database.SessionTelemetryPointEntity
import com.example.settings.UserPreferences
import com.example.ui.components.AxCard
import com.example.ui.components.ChartPoint
import com.example.ui.components.KeyValueRow
import com.example.ui.components.RealtimeLineChart
import com.example.ui.theme.CoolBlue
import com.example.ui.theme.LocalAxThemeTokens
import com.example.utils.Formatters
import java.util.Locale

@Composable
fun SessionDetailScreen(
    session: ChargingSessionEntity?,
    points: List<SessionTelemetryPointEntity>,
    prefs: UserPreferences,
    onBack: () -> Unit,
    onDeleteSession: (Long) -> Unit,
    onExportSessionPdf: (Long, android.net.Uri) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val tokens = LocalAxThemeTokens.current

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null && session != null) {
            onExportSessionPdf(session.id, uri)
        }
    }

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
                        .testTag("session_detail_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Kembali",
                        tint = tokens.headerContent
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "DETAIL SESI PENGISIAN",
                        style = MaterialTheme.typography.titleLarge,
                        color = tokens.headerContent
                    )
                    Text(
                        text = session?.let { Formatters.formatDateTime(it.startTimeMillis) } ?: "Memuat...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.headerSubcontent
                    )
                }
                if (session != null && !session.isActive) {
                    IconButton(
                        onClick = {
                            onDeleteSession(session.id)
                            onBack()
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Hapus sesi",
                            tint = tokens.danger
                        )
                    }
                }
            }
        }

        if (session == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Sesi tidak ditemukan.", style = MaterialTheme.typography.titleMedium)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    AxCard(darkInDualTone = true) {
                        KeyValueRow("Tanggal", Formatters.formatDate(session.startTimeMillis), monospaceValue = false)
                        KeyValueRow("Waktu Mulai", Formatters.formatTime(session.startTimeMillis))
                        KeyValueRow(
                            "Waktu Selesai",
                            session.endTimeMillis?.let { Formatters.formatTime(it) } ?: "Sedang berlangsung"
                        )
                        KeyValueRow("Persentase Awal", "${session.startLevelPercent}%")
                        KeyValueRow("Persentase Akhir", "${session.endLevelPercent}%")
                        KeyValueRow("Durasi Pengisian", Formatters.formatDuration(session.durationMillis))
                        KeyValueRow("Sumber Pengisian", session.chargingSource, monospaceValue = false)
                    }
                }

                item {
                    AxCard {
                        Text("Metrik Listrik & Termal", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        KeyValueRow(
                            "Tegangan Rata-rata",
                            Formatters.formatVoltage(session.avgVoltageV, prefs.voltageUnit)
                        )
                        KeyValueRow(
                            "Arus Rata-rata",
                            Formatters.formatCurrent(session.avgCurrentMa, prefs.currentUnit)
                        )
                        KeyValueRow("Daya Rata-rata (Sisi Baterai)", Formatters.formatPowerW(session.avgPowerWatts))
                        KeyValueRow("Daya Maksimum Terukur", Formatters.formatPowerW(session.maxPowerWatts))
                        KeyValueRow("Temperatur Rata-rata", Formatters.formatTempC(session.avgTemperatureC))
                        KeyValueRow("Temperatur Maksimum", Formatters.formatTempC(session.maxTemperatureC))
                    }
                }

                item {
                    val powerPoints = remember(points) {
                        points.mapNotNull { p -> p.powerWatts?.let { ChartPoint(p.timestampMillis, it) } }
                    }
                    RealtimeLineChart(
                        title = "Grafik Daya Sesi",
                        unit = "W",
                        points = powerPoints,
                        lineColor = tokens.accent,
                        valueFormatter = { v -> String.format(Locale.US, "%.2f", v) },
                        emptyMessage = "Sampel grafik direkam setiap ~5 detik saat sesi berjalan."
                    )
                }

                item {
                    val tempPoints = remember(points) {
                        points.mapNotNull { p -> p.temperatureC?.let { ChartPoint(p.timestampMillis, it) } }
                    }
                    RealtimeLineChart(
                        title = "Grafik Temperatur Sesi",
                        unit = "°C",
                        points = tempPoints,
                        lineColor = CoolBlue,
                        valueFormatter = { v -> String.format(Locale.US, "%.1f", v) },
                        emptyMessage = "Belum ada sampel temperatur pada sesi ini."
                    )
                }

                item {
                    Button(
                        onClick = { pdfLauncher.launch("ax_charge_sesi_${session.id}.pdf") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("export_single_session_pdf")
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Export Laporan Sesi (PDF)")
                    }
                }
            }
        }
    }
}
