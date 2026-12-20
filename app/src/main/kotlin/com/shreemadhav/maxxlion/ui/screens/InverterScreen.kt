package com.shreemadhav.maxxlion.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shreemadhav.maxxlion.core.model.DcStateFlags
import com.shreemadhav.maxxlion.core.model.InverterFault
import com.shreemadhav.maxxlion.core.network.WifiRouteState
import com.shreemadhav.maxxlion.ui.InverterUiState
import com.shreemadhav.maxxlion.ui.components.BatterySocRingGauge
import com.shreemadhav.maxxlion.ui.components.BentoMetricCard
import com.shreemadhav.maxxlion.ui.components.EnergyFlowCard
import com.shreemadhav.maxxlion.ui.theme.MaxxlionAmber
import com.shreemadhav.maxxlion.ui.theme.MaxxlionCyan
import com.shreemadhav.maxxlion.ui.theme.MaxxlionEmerald
import com.shreemadhav.maxxlion.ui.theme.MaxxlionIcons
import com.shreemadhav.maxxlion.ui.theme.MaxxlionRed
import com.shreemadhav.maxxlion.ui.theme.MaxxlionSlate950
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun InverterScreen(
    state: InverterUiState,
    wifiState: WifiRouteState,
    technicianMode: Boolean = true,
    onToggleSimulator: (Boolean) -> Unit,
    onConnectSoftAp: (String) -> Unit,
    onOpenWifiSettings: () -> Unit,
    onRefreshWifi: () -> Unit,
    onReadVersion: () -> Unit,
    onSetLowSoc: (Int) -> Unit,
    onSetChannel: (Char) -> Unit = {},
    onRestoreDefaults: () -> Unit,
    onUpdateGatewayUrl: (String) -> Unit,
    onOpenRawInspector: () -> Unit,
    onDismissBanner: () -> Unit
) {
    var showConnectSheet by rememberSaveable { mutableStateOf(false) }
    var showRestoreDialog by rememberSaveable { mutableStateOf(false) }
    var showTechTools by rememberSaveable { mutableStateOf(false) }
    var lowSocSlider by remember { mutableFloatStateOf(20f) }

    val telemetry = state.telemetry

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)
    ) {
        // Action confirmation banner
        state.actionBannerMessage?.let { msg ->
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, MaxxlionCyan.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = MaxxlionIcons.Info,
                            contentDescription = null,
                            tint = MaxxlionCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = onDismissBanner,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("OK")
                        }
                    }
                }
            }
        }

            // Top clean Connection Hero Pill
        item {
            ConnectionHeroCard(
                state = state,
                wifiState = wifiState,
                technicianMode = technicianMode,
                onOpenConnectSheet = { showConnectSheet = true },
                onToggleDemo = { onToggleSimulator(!state.isSimulatorMode) }
            )
        }

        // Friendly Onboarding Preview Card when disconnected & not in Demo Mode
        if (telemetry == null && !state.isSimulatorMode) {
            item {
                OnboardingPreviewCard(
                    onPreviewLiveDemo = { onToggleSimulator(true) },
                    onConnectDevice = { showConnectSheet = true }
                )
            }
        }

        if (telemetry != null) {
            // Fault alert banner whenever Error, Err2dc, or Err3pv is non-zero
            if (telemetry.hasFault) {
                item {
                    FaultAlertCard(faults = telemetry.faults)
                }
            }

            // EcoFlow / Tesla style animated Energy Flow diagram
            item {
                EnergyFlowCard(
                    telemetry = telemetry,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 270-degree animated Battery SOC Ring Gauge
            item {
                BatterySocRingGauge(
                    socPercent = telemetry.socBatPercent,
                    voltageV = telemetry.vBatVolts,
                    currentA = telemetry.iBatAmps,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 2x2 BentoMetricCard grid: Solar PV, AC Load, Grid Input, Thermal Health
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BentoMetricCard(
                            title = "Solar PV",
                            primaryValue = "%.0f W".format(telemetry.ppvWatts),
                            subtitle = "%.1f V array".format(telemetry.vpvVolts),
                            icon = MaxxlionIcons.Solar,
                            accentColor = MaxxlionAmber,
                            modifier = Modifier.weight(1f)
                        )
                        BentoMetricCard(
                            title = "AC Load",
                            primaryValue = "%.0f W".format(telemetry.powerWatts),
                            subtitle = "%.1f V • %.0f%% cap".format(telemetry.vAcVolts, telemetry.loadPercent),
                            icon = MaxxlionIcons.Bolt,
                            accentColor = MaxxlionCyan,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val gridActive = telemetry.gridVacVolts > 50.0
                        BentoMetricCard(
                            title = if (gridActive) "Grid Input" else "DC Bus",
                            primaryValue = if (gridActive) "%.0f V".format(telemetry.gridVacVolts) else "%.1f V".format(telemetry.vDcVolts),
                            subtitle = if (gridActive) "%.2f Hz • Bus %.0fV".format(telemetry.gridFreqHz.takeIf { it > 1 } ?: telemetry.fOutHz, telemetry.vDcVolts) else "Off-Grid • Solar & Bat",
                            icon = MaxxlionIcons.Wifi,
                            accentColor = if (gridActive) MaxxlionCyan else MaxxlionEmerald,
                            modifier = Modifier.weight(1f)
                        )
                        val secondaryTemp = telemetry.secondaryTempC
                        val thermalHot = secondaryTemp > 55 || telemetry.tempIgbtC > 65
                        BentoMetricCard(
                            title = "Thermal Health",
                            primaryValue = "${secondaryTemp}°C / ${telemetry.tempIgbtC}°C",
                            subtitle = if (thermalHot) "Check ventilation" else "${telemetry.secondaryTempLabel} • IGBT OK",
                            icon = MaxxlionIcons.Thermostat,
                            accentColor = if (thermalHot) MaxxlionRed else MaxxlionEmerald,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Operating Mode chips
            item {
                OperatingModeCard(
                    dcState = telemetry.dcState,
                    isSimulated = telemetry.isSimulated
                )
            }

            // Battery Reserve & Settings + Expandable Technician / Firmware Tools
            item {
                BatteryReserveSettingsCard(
                    state = state,
                    lowSocSlider = lowSocSlider,
                    onSliderChange = { lowSocSlider = it },
                    onSetLowSoc = onSetLowSoc,
                    onSetChannel = onSetChannel,
                    technicianMode = technicianMode,
                    showTechTools = showTechTools,
                    onToggleTechTools = { showTechTools = !showTechTools },
                    onReadVersion = onReadVersion,
                    onOpenRawInspector = onOpenRawInspector,
                    onRequestRestoreDefaults = { showRestoreDialog = true }
                )
            }
        }
    }

    if (showConnectSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var draftUrl by remember(state.gatewayUrl) { mutableStateOf(state.gatewayUrl) }

        ModalBottomSheet(
            onDismissRequest = { showConnectSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Connect Inverter",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = wifiState.ssid?.let { "Current Wi-Fi: $it" }
                                ?: "Join the inverter's local SoftAP hotspot",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = (if (state.isConnected) MaxxlionEmerald else MaxxlionAmber).copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = if (state.isConnected) "ONLINE" else "OFFLINE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (state.isConnected) MaxxlionEmerald else MaxxlionAmber,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                wifiState.specifierStatus?.let { spec ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = spec,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaxxlionCyan,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                if (!state.isSimulatorMode && state.lastError != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = state.lastError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Button(
                    onClick = { onConnectSoftAp("PAB500W3V2M_") },
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                ) {
                    Icon(MaxxlionIcons.Wifi, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Join PAB500W3V2M_*", fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = { onConnectSoftAp("MAXXLION_") },
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Icon(MaxxlionIcons.Wifi, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Join MAXXLION_*")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenWifiSettings,
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(MaxxlionIcons.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Wi-Fi Settings")
                    }
                    OutlinedButton(
                        onClick = onRefreshWifi,
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(MaxxlionIcons.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Rebind")
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                Text(
                    text = "Gateway IP / Base URL",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = draftUrl,
                        onValueChange = { draftUrl = it },
                        singleLine = true,
                        label = { Text("http://192.168.4.1:8080") },
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (draftUrl.isNotBlank()) {
                                onUpdateGatewayUrl(draftUrl)
                                onRefreshWifi()
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.heightIn(min = 52.dp)
                    ) {
                        Text("Save")
                    }
                }

                TextButton(
                    onClick = {
                        showConnectSheet = false
                        onOpenRawInspector()
                    },
                    modifier = Modifier
                        .align(Alignment.End)
                        .heightIn(min = 48.dp)
                ) {
                    Text("Open Raw JSON Inspector →")
                }
            }
        }
    }

    if (showRestoreDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreDialog = false },
            icon = { Icon(MaxxlionIcons.Warning, contentDescription = null, tint = MaxxlionRed) },
            title = { Text("Restore Factory Defaults?") },
            text = {
                Text("This resets rear-stage inverter settings on ${state.gatewayUrl} back to factory defaults.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRestoreDialog = false
                        onRestoreDefaults()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaxxlionRed),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Restore Defaults")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showRestoreDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ConnectionHeroCard(
    state: InverterUiState,
    wifiState: WifiRouteState,
    technicianMode: Boolean,
    onOpenConnectSheet: () -> Unit,
    onToggleDemo: () -> Unit
) {
    val accent = when {
        state.isSimulatorMode -> MaxxlionAmber
        state.isConnected -> MaxxlionEmerald
        else -> MaxxlionCyan
    }
    val deviceLabel = state.telemetry?.espName?.takeIf { it.isNotBlank() } ?: wifiState.ssid ?: "MAXXLION Inverter"
    val statusTitle = when {
        state.isSimulatorMode -> "Demo Mode Active"
        state.isConnected -> deviceLabel
        else -> "Ready to Connect"
    }
    val statusSubtitle = when {
        state.isSimulatorMode -> "Live simulated solar, battery & AC telemetry"
        state.isConnected -> {
            val fw = state.telemetry?.espVersion?.let { " • $it" } ?: ""
            "Connected live$fw"
        }
        else -> "Connect to inverter Wi-Fi near your MAXXLION unit"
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
                            imageVector = when {
                                state.isSimulatorMode -> MaxxlionIcons.PlayArrow
                                state.isConnected -> MaxxlionIcons.Wifi
                                else -> MaxxlionIcons.WifiOff
                            },
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(accent)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = statusTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = statusSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onOpenConnectSheet,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Icon(MaxxlionIcons.Wifi, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Connect Device", fontWeight = FontWeight.SemiBold)
                }

                if (technicianMode || state.isSimulatorMode) {
                    Button(
                        onClick = onToggleDemo,
                        shape = CircleShape,
                        colors = if (state.isSimulatorMode) {
                            ButtonDefaults.buttonColors(
                                containerColor = MaxxlionAmber.copy(alpha = 0.18f),
                                contentColor = MaxxlionAmber
                            )
                        } else {
                            ButtonDefaults.buttonColors(
                                containerColor = MaxxlionAmber,
                                contentColor = MaxxlionSlate950
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = if (state.isSimulatorMode) MaxxlionIcons.Pause else MaxxlionIcons.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (state.isSimulatorMode) "Exit Demo" else "Try Live Demo",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingPreviewCard(
    onPreviewLiveDemo: () -> Unit,
    onConnectDevice: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Welcome to MAXXLION Energy",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Monitor real-time solar harvest, battery reserve, and home backup power in two quick steps.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OnboardingStepRow(
                stepNumber = "1",
                title = "Join Inverter Wi-Fi Hotspot",
                detail = "Tap Connect Device and select PAB500W3V2M_* or MAXXLION_* near your inverter."
            )
            OnboardingStepRow(
                stepNumber = "2",
                title = "Track Live Power Flow",
                detail = "Solar PV, battery state-of-charge, and AC load appear automatically in real time."
            )

            Button(
                onClick = onPreviewLiveDemo,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaxxlionAmber,
                    contentColor = MaxxlionSlate950
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
            ) {
                Icon(MaxxlionIcons.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Preview Live Demo",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            OutlinedButton(
                onClick = onConnectDevice,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Icon(MaxxlionIcons.Wifi, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Connect to Hardware Wi-Fi")
            }
        }
    }
}

@Composable
private fun OnboardingStepRow(
    stepNumber: String,
    title: String,
    detail: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaxxlionAmber.copy(alpha = 0.2f),
                modifier = Modifier.size(28.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = stepNumber,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaxxlionAmber
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun FaultAlertCard(faults: List<InverterFault>) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        border = BorderStroke(1.dp, MaxxlionRed),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(MaxxlionIcons.Warning, contentDescription = null, tint = MaxxlionRed)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "System Attention Needed (${faults.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
            faults.forEach { fault ->
                Text(
                    text = "${fault.title} — ${fault.detail}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OperatingModeCard(
    dcState: DcStateFlags,
    isSimulated: Boolean
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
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
                    text = "Operating Mode",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = if (isSimulated) "SIM • ${dcState.hexString}" else dcState.hexString,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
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
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                modes.forEach { (label, active) ->
                    FilterChip(
                        selected = active,
                        onClick = {},
                        label = { Text(label, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal) },
                        leadingIcon = if (active) {
                            {
                                Icon(
                                    imageVector = MaxxlionIcons.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaxxlionEmerald.copy(alpha = 0.16f),
                            selectedLabelColor = MaxxlionEmerald,
                            selectedLeadingIconColor = MaxxlionEmerald
                        ),
                        shape = CircleShape
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BatteryReserveSettingsCard(
    state: InverterUiState,
    lowSocSlider: Float,
    onSliderChange: (Float) -> Unit,
    onSetLowSoc: (Int) -> Unit,
    onSetChannel: (Char) -> Unit,
    technicianMode: Boolean,
    showTechTools: Boolean,
    onToggleTechTools: () -> Unit,
    onReadVersion: () -> Unit,
    onOpenRawInspector: () -> Unit,
    onRequestRestoreDefaults: () -> Unit
) {
    val targetSoc = lowSocSlider.roundToInt()

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Battery Reserve & Settings",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Shutdown protection reserve threshold",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = MaxxlionAmber.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "$targetSoc%",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaxxlionAmber,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            // Quick 15% / 20% / 30% Low-SOC chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(15, 20, 30).forEach { preset ->
                    val selected = targetSoc == preset
                    FilterChip(
                        selected = selected,
                        onClick = { onSliderChange(preset.toFloat()) },
                        label = {
                            Text(
                                text = "$preset% Reserve",
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        shape = CircleShape,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaxxlionAmber.copy(alpha = 0.18f),
                            selectedLabelColor = MaxxlionAmber
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    )
                }
            }

            Slider(
                value = lowSocSlider,
                onValueChange = onSliderChange,
                valueRange = 5f..50f,
                steps = 8,
                colors = SliderDefaults.colors(
                    thumbColor = MaxxlionAmber,
                    activeTrackColor = MaxxlionAmber
                )
            )

            Button(
                onClick = { onSetLowSoc(targetSoc) },
                enabled = !state.isActionBusy,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaxxlionAmber,
                    contentColor = MaxxlionSlate950
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text("Save Battery Reserve ($targetSoc%)", fontWeight = FontWeight.Bold)
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

            // Expandable Technician / Firmware Tools row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onToggleTechTools)
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = MaxxlionIcons.Settings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Technician / Firmware Tools",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = if (showTechTools) "Hide ▲" else "Expand ▼",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaxxlionCyan,
                    fontWeight = FontWeight.SemiBold
                )
            }

            AnimatedVisibility(
                visible = showTechTools,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onReadVersion,
                            enabled = !state.isActionBusy,
                            shape = CircleShape,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text("Read Firmware")
                        }
                        OutlinedButton(
                            onClick = onOpenRawInspector,
                            shape = CircleShape,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text("Raw Inspector")
                        }
                    }

                    state.versionInfo?.let { ver ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Firmware Version (${ver.byteLength} bytes)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Front [0..10): ${ver.frontVersion.ifEmpty { "-" }}  |  Rear [10..20): ${ver.rearVersion.ifEmpty { "-" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = "Checksums: ${ver.checksums.ifEmpty { "None (20-byte response)" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }

                    if (technicianMode) {
                        Text(
                            text = "Controller Channel (POST /channel_set)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf('0', '1', '2', '3').forEach { ch ->
                                OutlinedButton(
                                    onClick = { onSetChannel(ch) },
                                    enabled = !state.isActionBusy,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 44.dp)
                                ) {
                                    Text("Ch $ch")
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onRequestRestoreDefaults,
                        enabled = !state.isActionBusy,
                        shape = CircleShape,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaxxlionRed),
                        border = BorderStroke(1.dp, MaxxlionRed.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(MaxxlionIcons.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Restore Factory Defaults")
                    }
                }
            }
        }
    }
}
