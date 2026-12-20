package com.shreemadhav.maxxlion.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shreemadhav.maxxlion.core.ble.BleConnectionState
import com.shreemadhav.maxxlion.core.model.BatteryTelemetry
import com.shreemadhav.maxxlion.core.model.BmsProtocolType
import com.shreemadhav.maxxlion.core.model.DiscoveredBmsDevice
import com.shreemadhav.maxxlion.ui.components.MaxxlionCurtainSheet
import com.shreemadhav.maxxlion.ui.components.MaxxlionPrecisionBatteryGauge
import com.shreemadhav.maxxlion.ui.theme.MaxxlionEmerald
import com.shreemadhav.maxxlion.ui.theme.MaxxlionFlame
import com.shreemadhav.maxxlion.ui.theme.MaxxlionIcons
import com.shreemadhav.maxxlion.ui.theme.MaxxlionLightBorder
import com.shreemadhav.maxxlion.ui.theme.MaxxlionLightCard
import com.shreemadhav.maxxlion.ui.theme.MaxxlionLightMuted
import com.shreemadhav.maxxlion.ui.theme.MaxxlionLightRule
import com.shreemadhav.maxxlion.ui.theme.MaxxlionLightSub
import com.shreemadhav.maxxlion.ui.theme.MaxxlionObsidian
import com.shreemadhav.maxxlion.ui.theme.PlusJakartaSansFontFamily
import com.shreemadhav.maxxlion.ui.theme.SpaceGroteskFontFamily
import kotlin.math.abs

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
    val isScanning = connectionState == BleConnectionState.SCANNING
    val isConnected = connectionState == BleConnectionState.CONNECTED

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaxxlionObsidian)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Dark Obsidian Hero
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (telemetry != null) {
                MaxxlionPrecisionBatteryGauge(
                    socPercent = telemetry.socPercent.toDouble(),
                    currentAmps = telemetry.currentA,
                    isConnected = true,
                    size = 210.dp
                )
                Text(
                    text = "${telemetry.deviceName} · ${telemetry.protocol.displayName}",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.65f)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(MaxxlionFlame.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = MaxxlionIcons.Bluetooth,
                        contentDescription = null,
                        tint = MaxxlionFlame,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Text(
                    text = "Smart LiFePO4 Battery",
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = Color(0xFFFCFDFF)
                )
                Text(
                    text = statusMessage,
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 12.5.sp,
                    color = Color.White.copy(alpha = 0.62f)
                )
            }
        }

        // Pure White Rising Curtain Sheet
        MaxxlionCurtainSheet {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 24.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Scan & Demo Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = if (isScanning) onStopScan else onStartScan,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaxxlionFlame,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = if (isScanning) MaxxlionIcons.Pause else MaxxlionIcons.Bluetooth,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = if (isScanning) "Stop Scan" else "Scan Batteries",
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                    if (isConnected) {
                        OutlinedButton(
                            onClick = onDisconnect,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, MaxxlionLightBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaxxlionObsidian),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Disconnect", fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    }
                }

                // Demo Battery Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onStartSimulator(BmsProtocolType.JBD) },
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MaxxlionLightBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MaxxlionLightCard,
                            contentColor = MaxxlionObsidian
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 46.dp)
                    ) {
                        Icon(MaxxlionIcons.PlayArrow, contentDescription = null, tint = MaxxlionFlame, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("12.8V JBD Demo", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { onStartSimulator(BmsProtocolType.DALY) },
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MaxxlionLightBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MaxxlionLightCard,
                            contentColor = MaxxlionObsidian
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 46.dp)
                    ) {
                        Icon(MaxxlionIcons.PlayArrow, contentDescription = null, tint = MaxxlionEmerald, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("25.6V Daly Demo", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1)
                    }
                }

                // Nearby Devices
                if (discoveredDevices.isNotEmpty()) {
                    Text(
                        text = "Nearby Packs (${discoveredDevices.size})",
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaxxlionObsidian
                    )
                    discoveredDevices.forEach { dev ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaxxlionLightCard,
                            border = BorderStroke(1.dp, MaxxlionLightRule),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(dev.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaxxlionObsidian)
                                    Text(
                                        "${dev.protocolHint.displayName} · ${dev.rssi} dBm",
                                        fontSize = 12.sp,
                                        color = MaxxlionLightMuted
                                    )
                                }
                                Button(
                                    onClick = { onConnectDevice(dev) },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = MaxxlionObsidian, contentColor = Color.White)
                                ) {
                                    Text("Connect", fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }

                // Pack Metrics + Cell Voltages
                if (telemetry != null) {
                    val packPowerW = abs(telemetry.packVoltageV * telemetry.currentA)
                    val maxTemp = telemetry.temperaturesC.maxOrNull()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BatteryQuickTile(
                            label = "Pack Power",
                            value = "%.0f W".format(packPowerW),
                            sub = "%.2f V · %d cycles".format(telemetry.packVoltageV, telemetry.cycles),
                            modifier = Modifier.weight(1f)
                        )
                        BatteryQuickTile(
                            label = "Pack Temp",
                            value = maxTemp?.let { "%.1f °C".format(it) } ?: "—",
                            sub = if (telemetry.protectionDescriptions.isEmpty()) "All clear" else "Protection active",
                            valueColor = if (telemetry.protectionDescriptions.isNotEmpty()) MaxxlionFlame else MaxxlionObsidian,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (telemetry.protectionDescriptions.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFFFE5E5),
                            border = BorderStroke(1.dp, MaxxlionFlame.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Protection: ${telemetry.protectionDescriptions.joinToString(", ")}",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaxxlionFlame,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    if (telemetry.cellVoltagesMv.isNotEmpty()) {
                        val delta = telemetry.deltaMv ?: 0
                        val minMv = telemetry.minCellMv ?: 0
                        val maxMv = telemetry.maxCellMv ?: 0
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaxxlionLightCard,
                            border = BorderStroke(1.dp, MaxxlionLightRule),
                            modifier = Modifier.fillMaxWidth()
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
                                    Text(
                                        text = "Cell Balance (${telemetry.cellVoltagesMv.size}S)",
                                        fontFamily = SpaceGroteskFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = MaxxlionObsidian
                                    )
                                    Text(
                                        text = "Δ ${delta} mV",
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp,
                                        color = if (delta <= 25) Color(0xFF15803D) else MaxxlionFlame
                                    )
                                }
                                HorizontalDivider(color = MaxxlionLightRule)
                                telemetry.cellVoltagesMv.forEachIndexed { idx, mv ->
                                    val frac = ((mv - 2800f) / 850f).coerceIn(0.08f, 1f)
                                    val isExtreme = mv == minMv || mv == maxMv
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "C${idx + 1}",
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaxxlionLightMuted,
                                            modifier = Modifier.width(26.dp)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(8.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFFE2E6EC))
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(frac)
                                                    .height(8.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isExtreme && delta > 25) MaxxlionFlame else MaxxlionObsidian)
                                            )
                                        }
                                        Text(
                                            text = "${"%.3f".format(mv / 1000.0)} V",
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                            color = MaxxlionObsidian
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaxxlionLightCard,
                        border = BorderStroke(1.dp, MaxxlionLightRule),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Pair a Smart LiFePO4 Pack",
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = MaxxlionObsidian
                            )
                            Text(
                                text = "Scan nearby MAXXLION, JBD, or Daly Bluetooth packs — or preview live cell balancing with the demo buttons above.",
                                fontSize = 12.5.sp,
                                color = MaxxlionLightMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BatteryQuickTile(
    label: String,
    value: String,
    sub: String,
    valueColor: Color = MaxxlionObsidian,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaxxlionLightCard,
        border = BorderStroke(1.dp, MaxxlionLightRule),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaxxlionLightMuted)
            Text(
                value,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 23.sp,
                color = valueColor
            )
            Text(sub, fontSize = 11.2.sp, color = MaxxlionLightSub, maxLines = 1)
        }
    }
}
