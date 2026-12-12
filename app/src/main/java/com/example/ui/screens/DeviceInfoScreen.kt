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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.DeviceInfoModel
import com.example.ui.components.AxCard
import com.example.ui.components.KeyValueRow
import com.example.ui.components.SectionHeader
import com.example.ui.theme.LocalAxThemeTokens
import com.example.utils.Formatters

@Composable
fun DeviceInfoScreen(
    deviceInfo: DeviceInfoModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val tokens = LocalAxThemeTokens.current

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
                        .testTag("device_info_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Kembali",
                        tint = tokens.headerContent
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "DEVICE INFORMATION",
                        style = MaterialTheme.typography.titleLarge,
                        color = tokens.headerContent
                    )
                    Text(
                        text = "Spesifikasi sistem & perangkat keras resmi (tanpa akses root)",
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
            item {
                SectionHeader(title = "Identitas Perangkat")
                Spacer(modifier = Modifier.height(6.dp))
                AxCard(darkInDualTone = true) {
                    KeyValueRow("Nama Perangkat", deviceInfo.deviceName, monospaceValue = false)
                    KeyValueRow("Manufacturer", deviceInfo.manufacturer, monospaceValue = false)
                    KeyValueRow("Brand", deviceInfo.brand, monospaceValue = false)
                    KeyValueRow("Model", deviceInfo.model, monospaceValue = false)
                    KeyValueRow("Board / Hardware", "${deviceInfo.board} / ${deviceInfo.hardware}", monospaceValue = false)
                }
            }

            item {
                SectionHeader(title = "Sistem Operasi")
                Spacer(modifier = Modifier.height(6.dp))
                AxCard {
                    KeyValueRow("Versi Android", "Android ${deviceInfo.androidVersion}")
                    KeyValueRow("API Level", "API ${deviceInfo.apiLevel}")
                    KeyValueRow("Build ID", deviceInfo.buildId)
                    KeyValueRow("Security Patch", deviceInfo.securityPatch)
                }
            }

            item {
                SectionHeader(title = "Prosesor, Memori & Layar")
                Spacer(modifier = Modifier.height(6.dp))
                AxCard {
                    KeyValueRow("Arsitektur Prosesor", deviceInfo.processorArch)
                    KeyValueRow("Jumlah Core CPU", "${deviceInfo.cpuCores} Core")
                    KeyValueRow(
                        "Total RAM Sistem",
                        deviceInfo.totalRamMb?.let { "$it MB" } ?: "Tidak tersedia"
                    )
                    KeyValueRow("Resolusi Layar", deviceInfo.screenResolution)
                    KeyValueRow("Kepadatan Layar", "${deviceInfo.screenDensityDpi} dpi")
                }
            }

            item {
                SectionHeader(title = "Subsistem Baterai")
                Spacer(modifier = Modifier.height(6.dp))
                AxCard {
                    KeyValueRow("Teknologi Baterai", deviceInfo.batteryTechnology, monospaceValue = false)
                    KeyValueRow("Charge Counter", Formatters.formatCapacityMah(deviceInfo.chargeCounterMah))
                    KeyValueRow("Energy Counter", Formatters.formatEnergyMwh(deviceInfo.energyCounterMwh))
                }
            }
        }
    }
}
