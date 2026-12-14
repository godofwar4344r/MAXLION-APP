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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shreemadhav.maxxlion.core.model.DcStateFlags
import com.shreemadhav.maxxlion.core.model.InverterFault
import com.shreemadhav.maxxlion.core.model.InverterTelemetry
import com.shreemadhav.maxxlion.core.network.WifiRouteState
import com.shreemadhav.maxxlion.ui.InverterUiState
import com.shreemadhav.maxxlion.ui.theme.MaxxlionAmber
import com.shreemadhav.maxxlion.ui.theme.MaxxlionCyan
import com.shreemadhav.maxxlion.ui.theme.MaxxlionEmerald
import com.shreemadhav.maxxlion.ui.theme.MaxxlionRed
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InverterScreen(
    state: InverterUiState,
    wifiState: WifiRouteState,
    onToggleSimulator: (Boolean) -> Unit,
    onConnectSoftAp: (String) -> Unit,
    onOpenWifiSettings: () -> Unit,
    onRefreshWifi: () -> Unit,
    onReadVersion: () -> Unit,
    onSetLowSoc: (Int) -> Unit,
    onRestoreDefaults: () -> Unit,
    onUpdateGatewayUrl: (String) -> Unit,
    onOpenRawInspector: () -> Unit,
    onDismissBanner: () -> Unit
) {
    var showRestoreDialog by remember { mutableStateOf(false) }
    var showGatewayDialog by remember { mutableStateOf(false) }
    var lowSocSlider by remember { mutableFloatStateOf(20f) }

    val telemetry = state.telemetry

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(Modifier.height(4.dp)) }

        // Action confirmation / feedback banner
        state.actionBannerMessage?.let { msg ->
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onDismissBanner) {
                            Text("OK")
                        }
                    }
                }
            }
        }

        // Fault alert banner whenever Error, Err2dc, or Err3pv is non-zero
        if (telemetry != null && telemetry.hasFault) {
            item {
                FaultAlertCard(faults = telemetry.faults)
            }
        }

        // Connection & Android 10+ SoftAP Routing Card
        item {
            ConnectionStatusCard(
                state = state,
                wifiState = wifiState,
                onToggleSimulator = onToggleSimulator,
                onConnectSoftAp = onConnectSoftAp,
                onOpenWifiSettings = onOpenWifiSettings,
                onRefreshWifi = onRefreshWifi,
                onEditGateway = { showGatewayDialog = true },
                onOpenRawInspector = onOpenRawInspector
            )
        }

        if (telemetry != null) {
            // Operating Mode (DCState Bitmap)
            item {
                OperatingModeCard(dcState = telemetry.dcState, isSimulated = telemetry.isSimulated)
            }

            // Battery Hero Card
            item {
                BatteryHeroCard(telemetry = telemetry)
            }

            // AC Output & Load Card
            item {
                AcOutputCard(telemetry = telemetry)
            }

            // Solar PV & Grid Input Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricTileCard(
                        title = "Solar PV",
                        primaryValue = "%.0f W".format(telemetry.ppvWatts),
                        secondaryValue = "%.1f Vdc".format(telemetry.vpvVolts),
                        icon = Icons.Default.WbSunny,
                        accentColor = MaxxlionAmber,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTileCard(
                        title = "Grid Input",
                        primaryValue = "%.1f V".format(telemetry.gridVacVolts),
                        secondaryValue = if (telemetry.gridVacVolts > 50) "AC Present" else "Off-Grid",
                        icon = Icons.Default.Bolt,
                        accentColor = MaxxlionCyan,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Thermal Monitoring Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricTileCard(
                        title = "Battery Temp",
                        primaryValue = "${telemetry.tempBatteryC} °C",
                        secondaryValue = "Signed NTC",
                        icon = Icons.Default.Thermostat,
                        accentColor = if (telemetry.tempBatteryC > 45) MaxxlionRed else MaxxlionEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTileCard(
                        title = "IGBT Temp",
                        primaryValue = "${telemetry.tempIgbtC} °C",
                        secondaryValue = "Inverter Stage",
                        icon = Icons.Default.DeveloperBoard,
                        accentColor = if (telemetry.tempIgbtC > 65) MaxxlionRed else MaxxlionEmerald,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Controls Card: Low-SOC threshold, Firmware Version, Restore Defaults
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Inverter Configuration & Commands",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    // Low-SOC threshold setter (POST /soc_set)
                    val targetSoc = lowSocSlider.roundToInt()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Low-SOC Shutdown Threshold", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "$targetSoc%",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = lowSocSlider,
                        onValueChange = { lowSocSlider = it },
                        valueRange = 5f..50f,
                        steps = 8
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onSetLowSoc(targetSoc) },
                            enabled = !state.isActionBusy,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Apply SOC ($targetSoc%)")
                        }
                        OutlinedButton(
                            onClick = onReadVersion,
                            enabled = !state.isActionBusy,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Read Firmware")
                        }
                    }

                    state.versionInfo?.let { ver ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "Firmware Version (${ver.byteLength} bytes)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Front [0..10]: ${ver.frontVersion.ifEmpty { "-" }}  |  Rear [10..20]: ${ver.rearVersion.ifEmpty { "-" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = "Checksums [20..40]: ${ver.checksums.ifEmpty { "-" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { showRestoreDialog = true },
                        enabled = !state.isActionBusy,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaxxlionRed),
                        border = BorderStroke(1.dp, MaxxlionRed.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Restore Rear-Stage Factory Defaults")
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showRestoreDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreDialog = false },
            icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = MaxxlionRed) },
            title = { Text("Restore Factory Defaults?") },
            text = {
                Text("This sends POST /restore_defaults to ${state.gatewayUrl} and resets rear-stage inverter settings to factory defaults.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRestoreDialog = false
                        onRestoreDefaults()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaxxlionRed)
                ) {
                    Text("Restore Defaults")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showGatewayDialog) {
        var draftUrl by remember(state.gatewayUrl) { mutableStateOf(state.gatewayUrl) }
        AlertDialog(
            onDismissRequest = { showGatewayDialog = false },
            title = { Text("Inverter Gateway URL") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Default ESP32 SoftAP gateway is http://192.168.4.1:8080")
                    OutlinedTextField(
                        value = draftUrl,
                        onValueChange = { draftUrl = it },
                        singleLine = true,
                        label = { Text("Gateway Base URL") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (draftUrl.isNotBlank()) onUpdateGatewayUrl(draftUrl)
                    showGatewayDialog = false
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showGatewayDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun FaultAlertCard(faults: List<InverterFault>) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        border = BorderStroke(1.5.dp, MaxxlionRed)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = MaxxlionRed)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "INVERTER FAULT DETECTED (${faults.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
            faults.forEach { fault ->
                Text(
                    text = "${fault.registerName}: ${fault.title} — ${fault.detail}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConnectionStatusCard(
    state: InverterUiState,
    wifiState: WifiRouteState,
    onToggleSimulator: (Boolean) -> Unit,
    onConnectSoftAp: (String) -> Unit,
    onOpenWifiSettings: () -> Unit,
    onRefreshWifi: () -> Unit,
    onEditGateway: () -> Unit,
    onOpenRawInspector: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (state.isConnected) MaxxlionEmerald.copy(alpha = 0.6f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
        )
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
                    Icon(
                        imageVector = if (state.isConnected) Icons.Default.Wifi else Icons.Default.WifiOff,
                        contentDescription = null,
                        tint = if (state.isConnected) MaxxlionEmerald else MaxxlionAmber
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = when {
                                state.isSimulatorMode -> "Simulator Active (PAB500W3V2M)"
                                state.isConnected -> "Connected: ${wifiState.ssid ?: "ESP32 SoftAP"}"
                                else -> "Waiting for Inverter SoftAP"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${state.gatewayUrl} • ${
                                if (state.boundViaWifiNetwork) "Wi-Fi Socket Bound"
                                else if (wifiState.isWifiConnected) "Wi-Fi Detected"
                                else "No Wi-Fi Bound"
                            }" + (state.lastLatencyMs?.let { " • ${it}ms" } ?: ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Edit Gateway",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(22.dp)
                        .padding(1.dp)
                )
            }

            if (!state.isSimulatorMode && state.lastError != null) {
                Text(
                    text = state.lastError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            wifiState.specifierStatus?.let { spec ->
                Text(
                    text = spec,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = { onConnectSoftAp("PAB500W3V2M_") },
                    contentPadding = ButtonDefaults.ContentPadding
                ) {
                    Text("Join PAB500W3V2M_*")
                }
                OutlinedButton(onClick = { onConnectSoftAp("MAXXLION_") }) {
                    Text("Join MAXXLION_*")
                }
                OutlinedButton(onClick = onOpenWifiSettings) {
                    Text("Wi-Fi Settings")
                }
                OutlinedButton(onClick = onEditGateway) {
                    Text("Gateway IP")
                }
                OutlinedButton(onClick = onRefreshWifi) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Rebind")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Demo Simulator", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.width(8.dp))
                    Switch(
                        checked = state.isSimulatorMode,
                        onCheckedChange = onToggleSimulator
                    )
                }
                TextButton(onClick = onOpenRawInspector) {
                    Text("Verify Raw JSON →")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OperatingModeCard(dcState: DcStateFlags, isSimulated: Boolean) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Operating Mode (DCState ${dcState.hexString})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                if (isSimulated) {
                    AssistChip(
                        onClick = {},
                        label = { Text("SIMULATED") },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaxxlionAmber.copy(alpha = 0.2f)
                        )
                    )
                }
            }
            val modes = listOf(
                "Inverter" to dcState.isInverter,
                "Bypass" to dcState.isBypass,
                "Grid Chg" to dcState.isGridCharging,
                "PV Chg" to dcState.isPvCharging,
                "AUTO" to dcState.isAutoMode,
                "UPS" to dcState.isUpsMode
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                modes.forEach { (label, active) ->
                    FilterChip(
                        selected = active,
                        onClick = {},
                        label = { Text(label) },
                        leadingIcon = if (active) {
                            { Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null
                    )
                }
            }
        }
    }
}

@Composable
private fun BatteryHeroCard(telemetry: InverterTelemetry) {
    val socFraction = (telemetry.socBatPercent / 100.0).toFloat().coerceIn(0f, 1f)
    val flowLabel = when {
        telemetry.iBatAmps > 0.2 -> "Charging (+%.2f A)".format(telemetry.iBatAmps)
        telemetry.iBatAmps < -0.2 -> "Discharging (%.2f A)".format(telemetry.iBatAmps)
        else -> "Idle (%.2f A)".format(telemetry.iBatAmps)
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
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
                    Icon(
                        Icons.Default.BatteryChargingFull,
                        contentDescription = null,
                        tint = MaxxlionEmerald,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("Battery Bank", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(flowLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Text(
                    text = "%.1f%%".format(telemetry.socBatPercent),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (telemetry.socBatPercent < 20) MaxxlionRed else MaxxlionEmerald
                )
            }
            LinearProgressIndicator(
                progress = { socFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp),
                color = if (telemetry.socBatPercent < 20) MaxxlionRed else MaxxlionEmerald,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Voltage: %.2f V".format(telemetry.vBatVolts), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text("Current: %.2f A".format(telemetry.iBatAmps), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun AcOutputCard(telemetry: InverterTelemetry) {
    val loadFraction = (telemetry.loadPercent / 100.0).toFloat().coerceIn(0f, 1f)
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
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
                Text("AC Load Output", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = "%.0f W (%.1f%%)".format(telemetry.powerWatts, telemetry.loadPercent),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            LinearProgressIndicator(
                progress = { loadFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
                color = if (telemetry.loadPercent > 85) MaxxlionRed else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("V_ac: %.1f V".format(telemetry.vAcVolts), style = MaterialTheme.typography.bodyMedium)
                Text("I_ac: %.2f A".format(telemetry.iAcAmps), style = MaterialTheme.typography.bodyMedium)
                Text("Freq: %.2f Hz".format(telemetry.fOutHz), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun MetricTileCard(
    title: String,
    primaryValue: String,
    secondaryValue: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(primaryValue, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(secondaryValue, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
