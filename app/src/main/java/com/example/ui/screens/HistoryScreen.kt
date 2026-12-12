package com.example.ui.screens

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.database.ChargingSessionEntity
import com.example.settings.UserPreferences
import com.example.ui.components.AxCard
import com.example.ui.components.ChartPoint
import com.example.ui.components.KeyValueRow
import com.example.ui.components.RealtimeLineChart
import com.example.ui.components.SectionHeader
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalAxThemeTokens
import com.example.utils.Formatters
import java.util.Locale

private enum class DateFilter(val label: String, val days: Int?) {
    ALL("Semua", null),
    TODAY("Hari Ini", 1),
    WEEK("7 Hari", 7),
    MONTH("30 Hari", 30)
}

@Composable
fun HistoryScreen(
    sessions: List<ChargingSessionEntity>,
    prefs: UserPreferences,
    onOpenSession: (Long) -> Unit,
    onDeleteSession: (Long) -> Unit,
    onDeleteAllSessions: () -> Unit,
    onExportCsv: (android.net.Uri) -> Unit,
    onExportPdf: (android.net.Uri) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAxThemeTokens.current
    var selectedFilter by remember { mutableStateOf(DateFilter.ALL) }
    var compareMode by remember { mutableStateOf(false) }
    var compareIds by remember { mutableStateOf<List<Long>>(emptyList()) }
    var showDeleteAllDialog by remember { mutableStateOf(false) }
    var pendingDeleteId by remember { mutableStateOf<Long?>(null) }

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        uri?.let(onExportCsv)
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        uri?.let(onExportPdf)
    }

    val filteredSessions = remember(sessions, selectedFilter) {
        val days = selectedFilter.days ?: return@remember sessions
        val cutoff = System.currentTimeMillis() - days * 24L * 3600L * 1000L
        sessions.filter { it.startTimeMillis >= cutoff }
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
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "RIWAYAT PENGISIAN",
                        style = MaterialTheme.typography.titleLarge,
                        color = tokens.headerContent
                    )
                    Text(
                        text = "${filteredSessions.size} sesi tersimpan lokal di perangkat",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.headerSubcontent
                    )
                }
                IconButton(
                    onClick = {
                        compareMode = !compareMode
                        if (!compareMode) compareIds = emptyList()
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("history_compare_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CompareArrows,
                        contentDescription = "Bandingkan sesi",
                        tint = if (compareMode) tokens.accent else tokens.headerContent
                    )
                }
                if (sessions.isNotEmpty()) {
                    IconButton(
                        onClick = { showDeleteAllDialog = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("history_delete_all_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = "Hapus seluruh riwayat",
                            tint = tokens.danger
                        )
                    }
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(DateFilter.entries) { filter ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { selectedFilter = filter },
                    label = { Text(filter.label) },
                    modifier = Modifier.testTag("history_filter_${filter.name.lowercase()}")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Export Actions Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { csvLauncher.launch("ax_charge_riwayat.csv") },
                        enabled = sessions.isNotEmpty(),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("export_csv_button")
                    ) {
                        Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export CSV")
                    }
                    OutlinedButton(
                        onClick = { pdfLauncher.launch("ax_charge_laporan.pdf") },
                        enabled = sessions.isNotEmpty(),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("export_pdf_button")
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export PDF")
                    }
                }
            }

            // Comparison Panel
            if (compareMode) {
                item {
                    val selectedPair = sessions.filter { it.id in compareIds }.take(2)
                    AxCard(darkInDualTone = true) {
                        Text(
                            text = "Perbandingan Antar Sesi",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        if (selectedPair.size < 2) {
                            Text(
                                text = "Pilih 2 sesi dari daftar di bawah (${selectedPair.size}/2 dipilih).",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            val a = selectedPair[0]
                            val b = selectedPair[1]
                            KeyValueRow(
                                label = "Tanggal",
                                value = "${Formatters.formatDate(a.startTimeMillis)} vs ${Formatters.formatDate(b.startTimeMillis)}",
                                monospaceValue = false
                            )
                            KeyValueRow(
                                label = "Gain Level",
                                value = "+${a.endLevelPercent - a.startLevelPercent}% vs +${b.endLevelPercent - b.startLevelPercent}%"
                            )
                            KeyValueRow(
                                label = "Durasi",
                                value = "${Formatters.formatDuration(a.durationMillis)} vs ${Formatters.formatDuration(b.durationMillis)}"
                            )
                            KeyValueRow(
                                label = "Daya Rata-rata",
                                value = "${Formatters.formatPowerW(a.avgPowerWatts)} vs ${Formatters.formatPowerW(b.avgPowerWatts)}"
                            )
                            KeyValueRow(
                                label = "Daya Maksimum",
                                value = "${Formatters.formatPowerW(a.maxPowerWatts)} vs ${Formatters.formatPowerW(b.maxPowerWatts)}"
                            )
                            KeyValueRow(
                                label = "Suhu Maksimum",
                                value = "${Formatters.formatTempC(a.maxTemperatureC)} vs ${Formatters.formatTempC(b.maxTemperatureC)}"
                            )
                        }
                    }
                }
            }

            // History Power Trend Chart
            if (filteredSessions.size >= 2) {
                item {
                    val chartPoints = remember(filteredSessions) {
                        filteredSessions.reversed().mapNotNull { s ->
                            s.avgPowerWatts?.let { ChartPoint(s.startTimeMillis, it) }
                        }
                    }
                    if (chartPoints.size >= 2) {
                        RealtimeLineChart(
                            title = "Grafik Riwayat Daya Rata-rata Sesi",
                            unit = "W",
                            points = chartPoints,
                            lineColor = tokens.accent,
                            valueFormatter = { v -> String.format(Locale.US, "%.2f", v) }
                        )
                    }
                }
            }

            if (filteredSessions.isEmpty()) {
                item {
                    AxCard {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = tokens.accent,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Belum Ada Riwayat Sesi",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Sesi baru akan otomatis tercatat setiap kali charger terhubung ke perangkat.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                item {
                    SectionHeader(title = "Daftar Sesi Pengisian")
                }

                items(filteredSessions, key = { it.id }) { session ->
                    val isSelectedForCompare = session.id in compareIds
                    AxCard(
                        onClick = {
                            if (compareMode) {
                                compareIds = if (isSelectedForCompare) {
                                    compareIds - session.id
                                } else {
                                    (compareIds + session.id).takeLast(2)
                                }
                            } else {
                                onOpenSession(session.id)
                            }
                        },
                        modifier = Modifier.testTag("history_session_${session.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (compareMode) {
                                Checkbox(
                                    checked = isSelectedForCompare,
                                    onCheckedChange = { checked ->
                                        compareIds = if (checked) {
                                            (compareIds + session.id).takeLast(2)
                                        } else {
                                            compareIds - session.id
                                        }
                                    }
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = Formatters.formatDateTime(session.startTimeMillis),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${session.chargingSource} • ${session.startLevelPercent}% → ${session.endLevelPercent}% (${if (session.isActive) "Aktif" else Formatters.formatDuration(session.durationMillis)})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (session.isActive) tokens.positive else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (!compareMode && !session.isActive) {
                                IconButton(
                                    onClick = { pendingDeleteId = session.id },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = "Hapus sesi",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Daya Avg: ${Formatters.formatPowerW(session.avgPowerWatts)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = tokens.accent
                            )
                            Text(
                                text = "Arus Avg: ${Formatters.formatCurrent(session.avgCurrentMa, prefs.currentUnit)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Suhu Max: ${Formatters.formatTempC(session.maxTemperatureC)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDeleteAllDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAllDialog = false },
            title = { Text("Hapus Seluruh Riwayat?") },
            text = { Text("Semua sesi pengisian daya dan titik grafik yang tersimpan akan dihapus secara permanen.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteAllDialog = false
                        onDeleteAllSessions()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = tokens.danger)
                ) {
                    Text("Hapus Semua")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAllDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    pendingDeleteId?.let { targetId ->
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            title = { Text("Hapus Sesi Ini?") },
            text = { Text("Sesi pengisian terpilih akan dihapus dari riwayat lokal.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteId = null
                        onDeleteSession(targetId)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = tokens.danger)
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteId = null }) {
                    Text("Batal")
                }
            }
        )
    }
}
