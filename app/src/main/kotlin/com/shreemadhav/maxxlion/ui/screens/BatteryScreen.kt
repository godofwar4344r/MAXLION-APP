package com.shreemadhav.maxxlion.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothSearching
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shreemadhav.maxxlion.core.ble.BleConnectionState
import com.shreemadhav.maxxlion.core.model.BatteryTelemetry
import com.shreemadhav.maxxlion.core.model.BmsProtocolType
import com.shreemadhav.maxxlion.core.model.DiscoveredBmsDevice
import com.shreemadhav.maxxlion.ui.theme.MaxxlionAmber
import com.shreemadhav.maxxlion.ui.theme.MaxxlionCyan
import com.shreemadhav.maxxlion.ui.theme.MaxxlionEmerald
import com.shreemadhav.maxxlion.ui.theme.MaxxlionRed

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BatteryScreen(
    connectionState: BleConnectionState,
    statusMessage: String,
    discoveredDevices: List<DiscoveredBmsDevice>,
    telemetry: BatteryTelemetry?,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onConnectDevice: (DiscoveredBmsDevice) -> Unit,
    onDisconnect: () -> Unit,
    onStartSimulator: (BmsProtocolType) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(Modifier.height(4.dp)) }

        // BLE Scanner Header Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (connectionState == BleConnectionState.SCANNING) {
                                Icons.Default.BluetoothSearching
                            } else {
                                Icons.Default.Bluetooth
                            },
                            contentDescription = null,
                            tint = MaxxlionCyan
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Smart LiFePO4 Battery BMS (BLE 4.0+)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = statusMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = "Filter prefixes: MAXXLION_, xiaoxiang, JBD (0xFF00), DL- (0xFFF0)",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (connectionState == BleConnectionState.SCANNING) {
                            Button(onClick = onStopScan) { Text("Stop Scan") }
                        } else {
                            Button(onClick = onStartScan) { Text("Scan BLE Batteries") }
                        }

                        if (connectionState == BleConnectionState.CONNECTED) {
                            OutlinedButton(onClick = onDisconnect) { Text("Disconnect") }
                        }

                        OutlinedButton(onClick = { onStartSimulator(BmsProtocolType.JBD) }) {
                            Text("Sim JBD 12.8V")
                        }
                        OutlinedButton(onClick = { onStartSimulator(BmsProtocolType.DALY) }) {
                            Text("Sim Daly 25.6V")
                        }
                    }
                }
            }
        }

        // Discovered Devices
        if (discoveredDevices.isNotEmpty()) {
            item {
                Text(
                    text = "Nearby MAXXLION / JBD / Daly BMS (${discoveredDevices.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            items(discoveredDevices, key = { it.address }) { dev ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(dev.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${dev.address} • RSSI ${dev.rssi} dBm • ${dev.protocolHint.displayName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(onClick = { onConnectDevice(dev) }) {
                            Text("Connect")
                        }
                    }
                }
            }
        }

        // Live Battery Telemetry
        if (telemetry != null) {
            item {
                BatteryTelemetryCard(telemetry = telemetry)
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BatteryTelemetryCard(telemetry: BatteryTelemetry) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaxxlionEmerald.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.BatteryStd, contentDescription = null, tint = MaxxlionEmerald)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(telemetry.deviceName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${telemetry.protocol.displayName}${if (telemetry.isSimulated) " • SIMULATOR" else ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = "${telemetry.socPercent}%",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaxxlionEmerald
                )
            }

            LinearProgressIndicator(
                progress = { (telemetry.socPercent / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
                color = MaxxlionEmerald
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Pack: %.2f V".format(telemetry.packVoltageV), fontWeight = FontWeight.SemiBold)
                Text("Current: %.2f A".format(telemetry.currentA), fontWeight = FontWeight.SemiBold)
                Text("Cycles: ${telemetry.cycles}", fontWeight = FontWeight.SemiBold)
            }

            if (telemetry.temperaturesC.isNotEmpty()) {
                Text(
                    text = "NTC Temps: " + telemetry.temperaturesC.joinToString(" | ") { "%.1f °C".format(it) },
                    style = MaterialTheme.typography.bodySmall
                )
            }

            if (telemetry.protectionDescriptions.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Protection Active: ${telemetry.protectionDescriptions.joinToString(", ")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaxxlionRed,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (telemetry.cellVoltagesMv.isNotEmpty()) {
                val minV = telemetry.minCellMv ?: 0
                val maxV = telemetry.maxCellMv ?: 0
                val delta = telemetry.deltaMv ?: 0
                Text(
                    text = "Cells (${telemetry.cellVoltagesMv.size}S) — Min: ${minV}mV | Max: ${maxV}mV | Δ: ${delta}mV",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    telemetry.cellVoltagesMv.forEachIndexed { idx, mv ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (mv == maxV && delta > 30) MaxxlionAmber else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                            )
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                Text("C${idx + 1}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${mv} mV", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            if (telemetry.rawFramesHex.isNotEmpty()) {
                Text("Recent BLE Frames", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                telemetry.rawFramesHex.forEach { hex ->
                    Text(hex, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
