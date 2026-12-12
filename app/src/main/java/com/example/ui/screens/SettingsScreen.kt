package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.domain.AlertSettings
import com.example.domain.AppThemeMode
import com.example.domain.CurrentUnit
import com.example.domain.VoltageUnit
import com.example.settings.UserPreferences
import com.example.ui.components.AxCard
import com.example.ui.components.AxLogoMark
import com.example.ui.components.KeyValueRow
import com.example.ui.components.SectionHeader
import com.example.ui.theme.LocalAxThemeTokens

@Composable
fun SettingsScreen(
    prefs: UserPreferences,
    sessionCount: Int,
    pointCount: Int,
    onSetTheme: (AppThemeMode) -> Unit,
    onSetAnimations: (Boolean) -> Unit,
    onSetMonitoring: (Boolean) -> Unit,
    onSetBackgroundNotification: (Boolean) -> Unit,
    onSetIntervalMs: (Int) -> Unit,
    onSetCurrentUnit: (CurrentUnit) -> Unit,
    onSetVoltageUnit: (VoltageUnit) -> Unit,
    onUpdateAlerts: (AlertSettings) -> Unit,
    onExportCsv: (Uri) -> Unit,
    onExportPdf: (Uri) -> Unit,
    onDeleteAllHistory: () -> Unit,
    onOpenHealth: () -> Unit,
    onOpenDeviceInfo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tokens = LocalAxThemeTokens.current
    var showClearDialog by remember { mutableStateOf(false) }
    var pendingBgNotificationEnable by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && pendingBgNotificationEnable) {
            onSetBackgroundNotification(true)
        }
        pendingBgNotificationEnable = false
    }

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> uri?.let(onExportCsv) }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri -> uri?.let(onExportPdf) }

    fun requestNotificationThen(action: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                action()
            } else {
                pendingBgNotificationEnable = true
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            action()
        }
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
                    text = "PENGATURAN",
                    style = MaterialTheme.typography.titleLarge,
                    color = tokens.headerContent
                )
                Text(
                    text = "Tema, satuan, monitoring, peringatan pintar & info pengembang",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.headerSubcontent
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Quick Links to Sub-Pages (Battery Health & Device Info)
            item {
                SectionHeader(title = "Diagnostik & Info Sistem")
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenHealth,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_health_button")
                    ) {
                        Icon(Icons.Rounded.HealthAndSafety, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Battery Health")
                    }
                    OutlinedButton(
                        onClick = onOpenDeviceInfo,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_device_info_button")
                    ) {
                        Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Device Info")
                    }
                }
            }

            // Appearance & Theme Selector + Preview
            item {
                SectionHeader(
                    title = "Tampilan (Appearance)",
                    subtitle = "Tema diterapkan langsung tanpa restart aplikasi"
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AppThemeMode.entries.forEach { mode ->
                        ThemePreviewCard(
                            mode = mode,
                            selected = prefs.themeMode == mode,
                            onClick = { onSetTheme(mode) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("theme_option_${mode.name.lowercase()}")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                AxCard {
                    ToggleRow(
                        title = "Animasi Antarmuka Halus",
                        subtitle = "Transisi tema, gauge, dan indikator live",
                        checked = prefs.animationsEnabled,
                        onCheckedChange = onSetAnimations,
                        testTag = "toggle_animations"
                    )
                }
            }

            // General Units & Language
            item {
                SectionHeader(title = "Umum (General)")
                Spacer(modifier = Modifier.height(6.dp))
                AxCard {
                    KeyValueRow("Bahasa Antarmuka", "Bahasa Indonesia", monospaceValue = false)
                    KeyValueRow("Satuan Suhu", "Celsius (°C)", monospaceValue = false)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Satuan Arus Listrik", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CurrentUnit.entries.forEach { u ->
                            FilterChip(
                                selected = prefs.currentUnit == u,
                                onClick = { onSetCurrentUnit(u) },
                                label = { Text(u.symbol) },
                                modifier = Modifier.testTag("unit_current_${u.name.lowercase()}")
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Satuan Tegangan", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VoltageUnit.entries.forEach { u ->
                            FilterChip(
                                selected = prefs.voltageUnit == u,
                                onClick = { onSetVoltageUnit(u) },
                                label = { Text(u.symbol) },
                                modifier = Modifier.testTag("unit_voltage_${u.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            // Monitoring
            item {
                SectionHeader(title = "Monitoring & Pembaruan Data")
                Spacer(modifier = Modifier.height(6.dp))
                AxCard {
                    ToggleRow(
                        title = "Aktifkan Monitoring Real-Time",
                        subtitle = "Membaca sensor BatteryManager secara berkala saat aktif",
                        checked = prefs.monitoringEnabled,
                        onCheckedChange = onSetMonitoring,
                        testTag = "toggle_monitoring"
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    ToggleRow(
                        title = "Monitoring Latar Belakang (Notifikasi)",
                        subtitle = "Menjalankan Foreground Service agar monitoring tetap aktif di luar aplikasi",
                        checked = prefs.backgroundNotificationEnabled,
                        onCheckedChange = { enable ->
                            if (enable) {
                                requestNotificationThen { onSetBackgroundNotification(true) }
                            } else {
                                onSetBackgroundNotification(false)
                            }
                        },
                        testTag = "toggle_background_service"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Interval Pembaruan Data", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1000 to "1 dtk", 2000 to "2 dtk", 5000 to "5 dtk").forEach { (ms, label) ->
                            FilterChip(
                                selected = prefs.pollingIntervalMs == ms,
                                onClick = { onSetIntervalMs(ms) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("interval_$ms")
                            )
                        }
                    }
                }
            }

            // Smart Alerts & Notifications
            item {
                SectionHeader(
                    title = "Notifikasi Pintar",
                    subtitle = "Atur peringatan pengisian dan batas suhu"
                )
                Spacer(modifier = Modifier.height(6.dp))
                AxCard {
                    val alerts = prefs.alertSettings
                    fun updateWithPermission(updated: AlertSettings) {
                        requestNotificationThen { onUpdateAlerts(updated) }
                    }
                    ToggleRow(
                        title = "Mulai Mengisi Daya",
                        subtitle = "Notifikasi saat charger terhubung",
                        checked = alerts.notifyOnPlugged,
                        onCheckedChange = { updateWithPermission(alerts.copy(notifyOnPlugged = it)) },
                        testTag = "alert_plugged"
                    )
                    ToggleRow(
                        title = "Charger Dilepas",
                        subtitle = "Notifikasi saat charger terputus",
                        checked = alerts.notifyOnUnplugged,
                        onCheckedChange = { updateWithPermission(alerts.copy(notifyOnUnplugged = it)) },
                        testTag = "alert_unplugged"
                    )
                    ToggleRow(
                        title = "Baterai Mencapai 80%",
                        subtitle = "Batas pengisian optimal harian",
                        checked = alerts.notifyAt80,
                        onCheckedChange = { updateWithPermission(alerts.copy(notifyAt80 = it)) },
                        testTag = "alert_80"
                    )
                    ToggleRow(
                        title = "Baterai Mencapai 90%",
                        subtitle = "Pengingat mendekati penuh",
                        checked = alerts.notifyAt90,
                        onCheckedChange = { updateWithPermission(alerts.copy(notifyAt90 = it)) },
                        testTag = "alert_90"
                    )
                    ToggleRow(
                        title = "Baterai Mencapai 100%",
                        subtitle = "Notifikasi level penuh 100%",
                        checked = alerts.notifyAt100,
                        onCheckedChange = { updateWithPermission(alerts.copy(notifyAt100 = it)) },
                        testTag = "alert_100"
                    )
                    ToggleRow(
                        title = "Pengisian Selesai (Full)",
                        subtitle = "Saat status sistem melaporkan baterai penuh",
                        checked = alerts.notifyOnChargeComplete,
                        onCheckedChange = { updateWithPermission(alerts.copy(notifyOnChargeComplete = it)) },
                        testTag = "alert_complete"
                    )
                    ToggleRow(
                        title = "Peringatan Suhu Tinggi",
                        subtitle = "Batas saat ini: ${alerts.highTempThresholdC.toInt()}°C",
                        checked = alerts.notifyOnHighTemp,
                        onCheckedChange = { updateWithPermission(alerts.copy(notifyOnHighTemp = it)) },
                        testTag = "alert_high_temp"
                    )
                    Slider(
                        value = alerts.highTempThresholdC,
                        onValueChange = {
                            onUpdateAlerts(alerts.copy(highTempThresholdC = kotlin.math.round(it)))
                        },
                        valueRange = 36f..50f,
                        steps = 13
                    )
                }
            }

            // Data & Export
            item {
                SectionHeader(title = "Data & Penyimpanan Lokal")
                Spacer(modifier = Modifier.height(6.dp))
                AxCard {
                    KeyValueRow("Total Sesi Tersimpan", "$sessionCount sesi")
                    KeyValueRow("Total Titik Telemetri", "$pointCount sampel")
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { csvLauncher.launch("ax_charge_riwayat.csv") },
                            enabled = sessionCount > 0,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("CSV")
                        }
                        OutlinedButton(
                            onClick = { pdfLauncher.launch("ax_charge_laporan.pdf") },
                            enabled = sessionCount > 0,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("PDF")
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { showClearDialog = true },
                        enabled = sessionCount > 0,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = tokens.danger),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_clear_history")
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Hapus Seluruh Riwayat")
                    }
                }
            }

            // About & Developer Contact
            item {
                SectionHeader(title = "Tentang Aplikasi (About)")
                Spacer(modifier = Modifier.height(6.dp))
                AxCard(darkInDualTone = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AxLogoMark(size = 48.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "AX CHARGE",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "Advanced Battery & Charging Monitor",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    KeyValueRow("Versi Aplikasi", "1.0")
                    KeyValueRow("Developer", "By ~ Ax", monospaceValue = false)
                    KeyValueRow("Kontak Telegram", "https://t.me/flood12333", monospaceValue = false)
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/flood12333"))
                            runCatching { context.startActivity(intent) }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("contact_developer_button")
                    ) {
                        Icon(Icons.Rounded.Send, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Contact Developer (Telegram)")
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Hapus Seluruh Riwayat?") },
            text = { Text("Tindakan ini akan menghapus $sessionCount sesi pengisian dari database lokal.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onDeleteAllHistory()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = tokens.danger)
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun ThemePreviewCard(
    mode: AppThemeMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalAxThemeTokens.current
    val (topBg, bodyBg, accentBar) = when (mode) {
        AppThemeMode.WHITE -> Triple(Color(0xFFFFFFFF), Color(0xFFF1F5F9), Color(0xFF00838F))
        AppThemeMode.BLACK -> Triple(Color(0xFF000000), Color(0xFF101418), Color(0xFF00E5FF))
        AppThemeMode.BLACK_AND_WHITE -> Triple(Color(0xFF080A0D), Color(0xFFFFFFFF), Color(0xFF00B8D4))
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) tokens.accent else tokens.cardBorder
        ),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            // Mini dual/theme preview box
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(8.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .background(topBg)
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(accentBar)
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .background(bodyBg)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = mode.title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Aktif",
                        tint = tokens.accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = mode.subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
        }
    }
}
