package com.shreemadhav.maxxlion.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shreemadhav.maxxlion.core.network.WifiRouteState
import com.shreemadhav.maxxlion.ui.InverterUiState
import com.shreemadhav.maxxlion.ui.components.MaxxlionCurtainSheet
import com.shreemadhav.maxxlion.ui.components.MaxxlionPrecisionBatteryGauge
import com.shreemadhav.maxxlion.ui.theme.MaxxlionCurtainWhite
import com.shreemadhav.maxxlion.ui.theme.MaxxlionEmerald
import com.shreemadhav.maxxlion.ui.theme.MaxxlionFlame
import com.shreemadhav.maxxlion.ui.theme.MaxxlionIcons
import com.shreemadhav.maxxlion.ui.theme.MaxxlionLightBorder
import com.shreemadhav.maxxlion.ui.theme.MaxxlionLightCard
import com.shreemadhav.maxxlion.ui.theme.MaxxlionLightMuted
import com.shreemadhav.maxxlion.ui.theme.MaxxlionLightRule
import com.shreemadhav.maxxlion.ui.theme.MaxxlionLightSub
import com.shreemadhav.maxxlion.ui.theme.MaxxlionObsidian
import com.shreemadhav.maxxlion.ui.theme.MaxxlionObsidianCard
import com.shreemadhav.maxxlion.ui.theme.MaxxlionObsidianRule
import com.shreemadhav.maxxlion.ui.theme.PlusJakartaSansFontFamily
import com.shreemadhav.maxxlion.ui.theme.SpaceGroteskFontFamily
import kotlin.math.roundToInt

/**
 * V3 Simplified Combined Home Screen:
 * - Obsidian dark hero with ONLY the precision 270° Battery Charge gauge & backup estimate pill.
 * - Pure white rising Curtain Sheet with ONLY "Power at a glance · <city>" and the 4 clean boxes.
 * - Zero product photo, zero model name, zero Add Unit, zero Operating Mode bar, zero extra buttons.
 * - Gear icon / top status pill opens the clean Connection & Unit Settings modal sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InverterScreen(
    state: InverterUiState,
    wifiState: WifiRouteState,
    cityLabel: String,
    technicianMode: Boolean,
    showSettingsSheet: Boolean,
    onDismissSettingsSheet: () -> Unit,
    onToggleSimulator: (Boolean) -> Unit,
    onConnectSoftAp: (String) -> Unit,
    onOpenWifiSettings: () -> Unit,
    onRefreshWifi: () -> Unit,
    onUpdateGatewayUrl: (String) -> Unit,
    onSetLowSoc: (Int) -> Unit,
    onSetControllerChannel: (Char) -> Unit,
    onRestoreDefaults: () -> Unit,
    onReadVersion: () -> Unit,
    onOpenRawInspector: () -> Unit,
    onDismissBanner: () -> Unit
) {
    val telemetry = state.telemetry
    val isLive = state.isConnected && telemetry != null
    val socVal = telemetry?.socBatPercent
    val loadWatts = telemetry?.powerWatts ?: 0.0
    val backupLabel = remember(socVal, loadWatts, isLive) {
        if (!isLive || socVal == null) null
        else {
            // 1.2 kWh nominal pack estimate scaled dynamically by active load
            val remainingWh = (socVal / 100.0) * 1200.0
            val drawW = loadWatts.coerceAtLeast(120.0)
            val totalMins = ((remainingWh / drawW) * 60.0).toInt().coerceIn(10, 1440)
            val hrs = totalMins / 60
            val mins = totalMins % 60
            if (hrs > 0) "${hrs}h ${mins}m" else "${mins}m"
        }
    }

    val displayTemp = telemetry?.let { it.tempBatteryC ?: it.tempPcbC ?: it.tempDcC ?: it.tempIgbtC }
    val shortCity = cityLabel.substringBefore(",").trim().ifEmpty { "Home" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaxxlionObsidian)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Obsidian Dark Hero: ONLY Battery Percent Gauge + Backup Estimate Pill
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = true)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            MaxxlionPrecisionBatteryGauge(
                socPercent = socVal,
                currentAmps = telemetry?.iBatAmps,
                isConnected = isLive,
                size = 250.dp
            )

            Spacer(Modifier.height(10.dp))

            Surface(
                shape = CircleShape,
                color = MaxxlionObsidianCard,
                border = BorderStroke(1.dp, MaxxlionObsidianRule)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.5.dp)
                            .clip(CircleShape)
                            .background(if (isLive) MaxxlionEmerald else Color(0xFF6B7280))
                    )
                    Text(
                        text = buildAnnotatedString {
                            if (backupLabel != null) {
                                withStyle(
                                    SpanStyle(
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFFFCFDFF)
                                    )
                                ) { append("Est. $backupLabel") }
                                withStyle(SpanStyle(color = Color.White.copy(alpha = 0.72f))) {
                                    append(" backup remaining")
                                }
                            } else {
                                withStyle(SpanStyle(color = Color.White.copy(alpha = 0.7f))) {
                                    append("Waiting for inverter Wi-Fi")
                                }
                            }
                        },
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 12.5.sp
                    )
                }
            }
        }

        // Pure White Rising Curtain Sheet: ONLY "Power at a glance" + the 4 boxes
        MaxxlionCurtainSheet {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 26.dp, bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Power at a glance",
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        letterSpacing = (-0.4).sp,
                        color = MaxxlionObsidian
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = MaxxlionIcons.Pin,
                            contentDescription = null,
                            tint = MaxxlionLightMuted,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "$shortCity · Home",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = MaxxlionLightMuted
                        )
                    }
                }

                // 2x2 Grid — Strictly the 4 boxes
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        V3PowerStatCard(
                            icon = MaxxlionIcons.Solar,
                            title = "Solar Input",
                            value = if (isLive) "%.0f W".format(telemetry!!.ppvWatts) else "—",
                            subtitle = if (isLive) {
                                val pvState = if (telemetry!!.ppvWatts > 5.0) "MPPT Active" else "Standby"
                                "$pvState · %.1f V".format(telemetry.vpvVolts)
                            } else "Not connected",
                            modifier = Modifier.weight(1f)
                        )
                        V3PowerStatCard(
                            icon = MaxxlionIcons.HomeBolt,
                            title = "Home Load",
                            value = if (isLive) "%.0f W".format(telemetry!!.powerWatts) else "—",
                            subtitle = if (isLive) {
                                "%.0f%% capacity · Pure Sine".format(telemetry.loadPercent.coerceIn(0.0, 100.0))
                            } else "Not connected",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        V3PowerStatCard(
                            icon = MaxxlionIcons.Plug,
                            title = "Grid Supply",
                            value = if (isLive) "%.0f V".format(telemetry!!.gridVacVolts) else "—",
                            subtitle = if (isLive) {
                                val gState = if (telemetry.dcState.isBypass) "Active" else "Standby"
                                "$gState · %.1f Hz".format(telemetry.fOutHz)
                            } else "Not connected",
                            modifier = Modifier.weight(1f)
                        )
                        V3PowerStatCard(
                            icon = MaxxlionIcons.BatterySide,
                            title = "Battery Health",
                            value = when {
                                !isLive -> "—"
                                telemetry!!.hasFault -> "Check"
                                else -> "Optimal"
                            },
                            valueColor = if (isLive && telemetry!!.hasFault) MaxxlionFlame else MaxxlionObsidian,
                            subtitle = if (isLive) {
                                val tempStr = displayTemp?.let { "$it °C" } ?: "Normal"
                                "LiFePO4 · $tempStr"
                            } else "Not connected",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    if (showSettingsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var draftGateway by remember(state.gatewayUrl) { mutableStateOf(state.gatewayUrl) }
        var draftSoc by remember { mutableFloatStateOf(20f) }

        ModalBottomSheet(
            onDismissRequest = onDismissSettingsSheet,
            sheetState = sheetState,
            containerColor = MaxxlionCurtainWhite,
            contentColor = MaxxlionObsidian
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Unit Connection",
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            color = MaxxlionObsidian
                        )
                        Text(
                            text = "Wi-Fi: ${wifiState.ssid ?: "Not on inverter hotspot"}",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 12.5.sp,
                            color = MaxxlionLightMuted
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (isLive) MaxxlionEmerald.copy(alpha = 0.14f) else MaxxlionLightCard
                    ) {
                        Text(
                            text = when {
                                state.isSimulatorMode -> "DEMO"
                                state.isConnected -> "LIVE"
                                else -> "OFFLINE"
                            },
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = if (isLive) Color(0xFF15803D) else MaxxlionLightMuted,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                state.actionBannerMessage?.let { msg ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaxxlionLightCard,
                        border = BorderStroke(1.dp, MaxxlionLightRule),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(msg, fontSize = 12.sp, color = MaxxlionObsidian, modifier = Modifier.weight(1f))
                            TextButton(onClick = onDismissBanner) { Text("OK", color = MaxxlionFlame) }
                        }
                    }
                }

                // Live Demo Mode toggle
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaxxlionLightCard,
                    border = BorderStroke(1.dp, MaxxlionLightRule),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Preview Live Demo Mode",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = MaxxlionObsidian
                            )
                            Text(
                                text = "Simulate solar, battery & load readings",
                                fontSize = 12.sp,
                                color = MaxxlionLightMuted
                            )
                        }
                        Switch(
                            checked = state.isSimulatorMode,
                            onCheckedChange = onToggleSimulator
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onConnectSoftAp("PAB500W3V2M_") },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = MaxxlionFlame, contentColor = Color.White),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Join Hotspot", fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onOpenWifiSettings,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MaxxlionLightBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaxxlionObsidian),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Wi-Fi Settings", fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }

                // Gateway URL
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = draftGateway,
                        onValueChange = { draftGateway = it },
                        label = { Text("Gateway URL", fontSize = 11.5.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = lightFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            onUpdateGatewayUrl(draftGateway)
                            onRefreshWifi()
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = MaxxlionObsidian, contentColor = Color.White),
                        modifier = Modifier.heightIn(min = 50.dp)
                    ) {
                        Text("Save", fontWeight = FontWeight.SemiBold)
                    }
                }

                HorizontalDivider(color = MaxxlionLightRule)

                // Low-SOC Shutdown Setting (moved cleanly out of Home into Gear Sheet!)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Low-SOC Cutoff Threshold",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp,
                            color = MaxxlionObsidian
                        )
                        Text(
                            text = "${draftSoc.roundToInt()}%",
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaxxlionFlame
                        )
                    }
                    Slider(
                        value = draftSoc,
                        onValueChange = { draftSoc = it },
                        valueRange = 5f..80f,
                        colors = SliderDefaults.colors(
                            thumbColor = MaxxlionFlame,
                            activeTrackColor = MaxxlionFlame,
                            inactiveTrackColor = MaxxlionLightBorder
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onSetLowSoc(draftSoc.roundToInt()) },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, MaxxlionLightBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaxxlionObsidian),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Apply Cutoff", fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = onRestoreDefaults,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, MaxxlionLightBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaxxlionFlame),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Factory Reset", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                if (technicianMode) {
                    HorizontalDivider(color = MaxxlionLightRule)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onReadVersion) {
                            Text("Read Firmware", color = MaxxlionObsidian, fontWeight = FontWeight.SemiBold)
                        }
                        TextButton(
                            onClick = {
                                onDismissSettingsSheet()
                                onOpenRawInspector()
                            }
                        ) {
                            Icon(
                                MaxxlionIcons.Code,
                                contentDescription = null,
                                tint = MaxxlionFlame,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Raw JSON Inspector", color = MaxxlionFlame, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf('0', '1', '2', 'A').forEach { ch ->
                            OutlinedButton(
                                onClick = { onSetControllerChannel(ch) },
                                shape = CircleShape,
                                border = BorderStroke(1.dp, MaxxlionLightBorder),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaxxlionObsidian),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Ch $ch", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun V3PowerStatCard(
    icon: ImageVector,
    title: String,
    value: String,
    subtitle: String,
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
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaxxlionFlame,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = title,
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = Color(0xFF4B5563),
                    maxLines = 1
                )
            }
            Text(
                text = value,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 25.sp,
                letterSpacing = (-0.8).sp,
                color = valueColor,
                maxLines = 1
            )
            Text(
                text = subtitle,
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 11.2.sp,
                color = MaxxlionLightSub,
                maxLines = 1
            )
        }
    }
}
