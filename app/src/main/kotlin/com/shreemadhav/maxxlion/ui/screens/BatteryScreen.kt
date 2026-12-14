package com.shreemadhav.maxxlion.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shreemadhav.maxxlion.core.ble.BleConnectionState
import com.shreemadhav.maxxlion.core.model.BatteryTelemetry
import com.shreemadhav.maxxlion.core.model.BmsProtocolType
import com.shreemadhav.maxxlion.core.model.DiscoveredBmsDevice
import com.shreemadhav.maxxlion.ui.components.BatterySocRingGauge
import com.shreemadhav.maxxlion.ui.components.BentoMetricCard
import com.shreemadhav.maxxlion.ui.theme.MaxxlionAmber
import com.shreemadhav.maxxlion.ui.theme.MaxxlionCyan
import com.shreemadhav.maxxlion.ui.theme.MaxxlionEmerald
import com.shreemadhav.maxxlion.ui.theme.MaxxlionIcons
import com.shreemadhav.maxxlion.ui.theme.MaxxlionRed
import com.shreemadhav.maxxlion.ui.theme.MaxxlionSlate950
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
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)
    ) {
        // BLE Battery Hero Card
        item {
            BatteryConnectionHeroCard(
                connectionState = connectionState,
                statusMessage = statusMessage,
                onStartScan = onStartScan,
                onStopScan = onStopScan,
                onDisconnect = onDisconnect,
                onStartSimulator = onStartSimulator
            )
        }

        // Friendly Onboarding Card when no devices or telemetry yet
        if (telemetry == null && discoveredDevices.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Connect a Smart LiFePO4 Battery",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tap Scan Batteries near your MAXXLION, JBD, or Daly BLE pack — or preview cell balancing instantly using a Demo Battery above.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Discovered Devices
        if (discoveredDevices.isNotEmpty()) {
            item {
                Text(
                    text = "Nearby Batteries (${discoveredDevices.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            items(discoveredDevices, key = { it.address }) { dev ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaxxlionCyan.copy(alpha = 0.14f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = MaxxlionIcons.Battery,
                                    contentDescription = null,
                                    tint = MaxxlionCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = dev.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${dev.protocolHint.displayName} • ${dev.rssi} dBm",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = { onConnectDevice(dev) },
                            shape = CircleShape,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Connect", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Live Battery Telemetry
        if (telemetry != null) {
            item {
                BatteryPackOverviewSection(telemetry = telemetry)
            }

            if (telemetry.protectionDescriptions.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.dp, MaxxlionRed),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(MaxxlionIcons.Warning, contentDescription = null, tint = MaxxlionRed)
                            Text(
                                text = "BMS Protection Active: ${telemetry.protectionDescriptions.joinToString(", ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (telemetry.cellVoltagesMv.isNotEmpty()) {
                item {
                    CellBalanceSpreadCard(telemetry = telemetry)
                }
            }

            if (telemetry.rawFramesHex.isNotEmpty()) {
                item {
                    RawBleFramesCard(rawFramesHex = telemetry.rawFramesHex)
                }
            }
        }
    }
}

@Composable
private fun BatteryConnectionHeroCard(
    connectionState: BleConnectionState,
    statusMessage: String,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onDisconnect: () -> Unit,
    onStartSimulator: (BmsProtocolType) -> Unit
) {
    val isScanning = connectionState == BleConnectionState.SCANNING
    val isConnected = connectionState == BleConnectionState.CONNECTED
    val accent = when (connectionState) {
        BleConnectionState.CONNECTED -> MaxxlionEmerald
        BleConnectionState.SCANNING -> MaxxlionCyan
        BleConnectionState.ERROR -> MaxxlionRed
        BleConnectionState.IDLE, BleConnectionState.CONNECTING -> MaxxlionAmber
    }
    val statusBadge = when (connectionState) {
        BleConnectionState.CONNECTED -> "CONNECTED"
        BleConnectionState.SCANNING -> "SCANNING"
        BleConnectionState.CONNECTING -> "CONNECTING"
        BleConnectionState.ERROR -> "ERROR"
        BleConnectionState.IDLE -> "STANDBY"
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = accent.copy(alpha = 0.16f),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = MaxxlionIcons.Bluetooth,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Smart LiFePO4 Battery",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = accent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = statusBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = if (isScanning) onStopScan else onStartScan,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaxxlionCyan,
                        contentColor = MaxxlionSlate950
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Icon(
                        imageVector = if (isScanning) MaxxlionIcons.Pause else MaxxlionIcons.Bluetooth,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isScanning) "Stop Scan" else "Scan Batteries",
                        fontWeight = FontWeight.Bold
                    )
                }

                if (isConnected) {
                    OutlinedButton(
                        onClick = onDisconnect,
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Disconnect", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Try Demo Battery",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onStartSimulator(BmsProtocolType.JBD) },
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MaxxlionAmber.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaxxlionAmber),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(MaxxlionIcons.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Demo 12.8V JBD", fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = { onStartSimulator(BmsProtocolType.DALY) },
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MaxxlionEmerald.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaxxlionEmerald),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(MaxxlionIcons.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Demo 25.6V Daly", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun BatteryPackOverviewSection(telemetry: BatteryTelemetry) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Pack header banner
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaxxlionEmerald.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaxxlionEmerald.copy(alpha = 0.16f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = MaxxlionIcons.Battery,
                                contentDescription = null,
                                tint = MaxxlionEmerald,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = telemetry.deviceName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = telemetry.protocol.displayName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (telemetry.isSimulated) {
                    Surface(
                        shape = CircleShape,
                        color = MaxxlionAmber.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "DEMO",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaxxlionAmber,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        // Animated 270-degree SOC Ring Gauge
        BatterySocRingGauge(
            socPercent = telemetry.socPercent.toDouble(),
            voltageV = telemetry.packVoltageV,
            currentA = telemetry.currentA,
            modifier = Modifier.fillMaxWidth()
        )

        // 2-up Pack Power & Thermal Bento cards
        val packPowerW = abs(telemetry.packVoltageV * telemetry.currentA)
        val tempPrimary = if (telemetry.temperaturesC.isNotEmpty()) {
            "%.1f °C".format(telemetry.temperaturesC.max())
        } else {
            "—"
        }
        val tempSub = if (telemetry.temperaturesC.size > 1) {
            telemetry.temperaturesC.joinToString(" • ") { "%.1f°".format(it) }
        } else {
            "${telemetry.cycles} charge cycles"
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BentoMetricCard(
                title = "Pack Power",
                primaryValue = "%.0f W".format(packPowerW),
                subtitle = "${telemetry.cycles} cycles • %.2f V".format(telemetry.packVoltageV),
                icon = MaxxlionIcons.Bolt,
                accentColor = MaxxlionEmerald,
                modifier = Modifier.weight(1f)
            )
            BentoMetricCard(
                title = "Cell Temp",
                primaryValue = tempPrimary,
                subtitle = tempSub,
                icon = MaxxlionIcons.Thermostat,
                accentColor = if ((telemetry.temperaturesC.maxOrNull() ?: 0.0) > 45.0) MaxxlionRed else MaxxlionCyan,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CellBalanceSpreadCard(telemetry: BatteryTelemetry) {
    val cells = telemetry.cellVoltagesMv
    val minV = telemetry.minCellMv ?: 0
    val maxV = telemetry.maxCellMv ?: 0
    val delta = telemetry.deltaMv ?: 0
    val avgV = if (cells.isNotEmpty()) cells.sum() / cells.size else 0

    val balanceColor = when {
        delta <= 25 -> MaxxlionEmerald
        delta <= 50 -> MaxxlionAmber
        else -> MaxxlionRed
    }
    val balanceLabel = when {
        delta <= 25 -> "Balanced"
        delta <= 50 -> "Mild Drift"
        else -> "High Spread"
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Cell Balance (${cells.size}S Pack)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = balanceLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = balanceColor,
                        fontWeight = FontWeight.Medium
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = balanceColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, balanceColor.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = "Δ ${delta} mV",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = balanceColor,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            // Min / Avg / Max mV summary row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SpreadStatTile("Min", "${minV} mV", MaxxlionCyan, Modifier.weight(1f))
                SpreadStatTile("Avg", "${avgV} mV", MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                SpreadStatTile("Max", "${maxV} mV", MaxxlionAmber, Modifier.weight(1f))
            }

            // Visual Cell Balance Spread Bar (2.80V - 3.65V window with min..max band & cell ticks)
            CellBalanceSpreadBar(
                cellsMv = cells,
                minMv = minV,
                maxMv = maxV,
                accentColor = balanceColor
            )

            // Cell Voltage Tiles
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                cells.forEachIndexed { idx, mv ->
                    val isMax = mv == maxV && delta > 20
                    val isMin = mv == minV && delta > 20
                    val tileAccent = when {
                        isMax -> MaxxlionAmber
                        isMin -> MaxxlionCyan
                        else -> MaxxlionEmerald
                    }
                    val fillFraction = ((mv - 2800f) / 850f).coerceIn(0.08f, 1f)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        border = BorderStroke(
                            1.dp,
                            if (isMax || isMin) tileAccent.copy(alpha = 0.7f)
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier.widthIn(min = 76.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "C${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(tileAccent)
                                )
                            }
                            Text(
                                text = "$mv mV",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodySmall
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fillFraction)
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(tileAccent)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpreadStatTile(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
    }
}

@Composable
private fun CellBalanceSpreadBar(
    cellsMv: List<Int>,
    minMv: Int,
    maxMv: Int,
    accentColor: Color
) {
    val scaleMin = minOf(2800, minMv - 50).toFloat()
    val scaleMax = maxOf(3650, maxMv + 50).toFloat()
    val span = (scaleMax - scaleMin).coerceAtLeast(1f)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val tickColor = MaterialTheme.colorScheme.onSurface

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
        ) {
            val barHeight = 10.dp.toPx()
            val barTop = (size.height - barHeight) / 2f
            val corner = CornerRadius(barHeight / 2f, barHeight / 2f)

            // Background full LiFePO4 voltage window
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(0f, barTop),
                size = Size(size.width, barHeight),
                cornerRadius = corner
            )

            // Active Min..Max spread band
            val minFrac = ((minMv - scaleMin) / span).coerceIn(0f, 1f)
            val maxFrac = ((maxMv - scaleMin) / span).coerceIn(0f, 1f)
            val leftX = minFrac * size.width
            val bandWidth = ((maxFrac - minFrac) * size.width).coerceAtLeast(8.dp.toPx())

            drawRoundRect(
                color = accentColor.copy(alpha = 0.85f),
                topLeft = Offset(leftX, barTop),
                size = Size(bandWidth, barHeight),
                cornerRadius = corner
            )

            // Individual cell markers
            cellsMv.forEach { mv ->
                val x = ((mv - scaleMin) / span).coerceIn(0f, 1f) * size.width
                drawLine(
                    color = tickColor.copy(alpha = 0.7f),
                    start = Offset(x, barTop - 3.dp.toPx()),
                    end = Offset(x, barTop + barHeight + 3.dp.toPx()),
                    strokeWidth = 1.8.dp.toPx()
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "%.2f V".format(scaleMin / 1000f),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Spread: ${maxMv - minMv} mV",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = accentColor
            )
            Text(
                text = "%.2f V".format(scaleMax / 1000f),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RawBleFramesCard(rawFramesHex: List<String>) {
    var expanded by rememberSaveable { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { expanded = !expanded }
                    .heightIn(min = 48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = MaxxlionIcons.Code,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "BLE Frame Diagnostics (${rawFramesHex.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = if (expanded) "Hide ▲" else "Show ▼",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaxxlionCyan
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    modifier = Modifier.padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    rawFramesHex.forEach { hex ->
                        Text(
                            text = hex,
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
