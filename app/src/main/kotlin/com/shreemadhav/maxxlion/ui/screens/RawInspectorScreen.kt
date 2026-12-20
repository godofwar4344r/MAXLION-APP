package com.shreemadhav.maxxlion.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shreemadhav.maxxlion.core.network.WifiRouteState
import com.shreemadhav.maxxlion.ui.InverterUiState
import com.shreemadhav.maxxlion.ui.theme.MaxxlionAmber
import com.shreemadhav.maxxlion.ui.theme.MaxxlionCyan
import com.shreemadhav.maxxlion.ui.theme.MaxxlionEmerald
import com.shreemadhav.maxxlion.ui.theme.MaxxlionIcons
import com.shreemadhav.maxxlion.ui.theme.MaxxlionRed
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RawInspectorScreen(
    state: InverterUiState,
    wifiState: WifiRouteState,
    onTogglePolling: (Boolean) -> Unit,
    onPollNow: () -> Unit,
    onToggleSimFault: (Boolean) -> Unit,
    onReadVersion: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var copiedBanner by remember { mutableStateOf(false) }
    val telemetry = state.telemetry
    val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(Modifier.height(4.dp)) }

        // Poll & Network Route Diagnostics Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "On-Site Field Verification & Raw Inspector",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        if (onBack != null) {
                            OutlinedButton(onClick = onBack) { Text("Done") }
                        }
                    }
                    Text(
                        text = "Endpoint: ${state.gatewayUrl}/get_current_params",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "Route: ${
                            if (state.boundViaWifiNetwork) "Pinned to Wi-Fi Network (${wifiState.networkHandleId ?: "-"})"
                            else "Default OS Route"
                        } | SSID: ${wifiState.ssid ?: telemetry?.espName ?: "Unknown"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "HTTP: ${state.lastHttpStatus ?: "-"} | Latency: ${state.lastLatencyMs ?: "-"} ms | OK: ${state.pollSuccessCount} | Err: ${state.pollErrorCount}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = if (state.isConnected) MaxxlionEmerald else MaxxlionAmber
                    )
                    if (telemetry != null) {
                        Text(
                            text = "Last Frame: ${timeFormat.format(Date(telemetry.fetchedAtEpochMs))} (${if (telemetry.isSimulated) "SIMULATOR" else "LIVE HARDWARE"})",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "Identity: ${telemetry.espName ?: "-"} | FW: ${telemetry.espVersion ?: "-"} | Valid: inv=${telemetry.inverterValid ?: "-"}, dc=${telemetry.dcValid ?: "-"}, pv=${telemetry.pvValid ?: "-"}",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = if (telemetry.allFramesValid) MaxxlionCyan else MaxxlionAmber
                        )
                    }
                    state.lastError?.let { err ->
                        Text(
                            text = "Last Error: $err",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaxxlionRed
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onTogglePolling(!state.isPollingEnabled) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                if (state.isPollingEnabled) MaxxlionIcons.Pause else MaxxlionIcons.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (state.isPollingEnabled) "Pause Poll" else "Resume Poll")
                        }
                        OutlinedButton(
                            onClick = onPollNow,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(MaxxlionIcons.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Poll Now")
                        }
                    }

                    if (state.isSimulatorMode) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Simulator: Inject Non-Zero Fault", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = state.simulatorFaultInjected,
                                onCheckedChange = onToggleSimFault
                            )
                        }
                    }
                }
            }
        }

        if (telemetry == null) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No /get_current_params payload received yet. Connect to PAB500W3V2M_XXXXXX / MAXXLION_XXXXXX Wi-Fi (pass 12345678) or enable Demo Simulator on the Home tab.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            item {
                Text(
                    text = "Scaling Verification (Compare vs 2.4\" LCD)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            items(telemetry.verificationRows) { row ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (row.isMissing) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
                    else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1.2f)) {
                            Text(row.key, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                            Text(row.description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(modifier = Modifier.weight(0.9f)) {
                            Text("Raw: ${row.rawValue}", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                            Text(row.formula, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            text = row.scaledValue,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(0.9f)
                        )
                    }
                }
            }

            // DCState Bitmap Breakdown
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("DCState U16 Bitmap Breakdown", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Dec: ${telemetry.dcState.rawValue} | Hex: ${telemetry.dcState.hexString} | Bin: ${telemetry.dcState.binaryString}",
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "Active Bits: ${telemetry.dcState.activeBitIndices.joinToString(", ").ifEmpty { "None" }}",
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaxxlionCyan
                        )
                        Text(
                            text = "Decoded: 0=Inverter(${telemetry.dcState.isInverter}), 1=Bypass(${telemetry.dcState.isBypass}), 2=GridChg(${telemetry.dcState.isGridCharging}), 3=PVChg(${telemetry.dcState.isPvCharging}), 13=AUTO(${telemetry.dcState.isAutoMode}), 14=UPS(${telemetry.dcState.isUpsMode})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (telemetry.legacyKeys.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Legacy Unupdated Firmware Fields (Informational)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Per PAB500W3V2M_Iset spec, 0x55/0x56 decoders do not update these fields.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            telemetry.legacyKeys.forEach { (k, v) ->
                                Text("$k = $v", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            if (telemetry.extraKeys.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Additional Firmware JSON Keys", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            telemetry.extraKeys.forEach { (k, v) ->
                                Text("$k = $v", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            // Verbatim Raw JSON Card
            item {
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
                            Text("Raw /get_current_params JSON", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            OutlinedButton(onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("MAXXLION Telemetry", telemetry.prettyJson))
                                copiedBanner = true
                            }) {
                                Icon(MaxxlionIcons.Copy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (copiedBanner) "Copied" else "Copy")
                            }
                        }
                        HorizontalDivider()
                        Text(
                            text = telemetry.prettyJson,
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        )
                    }
                }
            }

            // Raw /read_version 40-byte viewer
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Raw /read_version (40-Byte)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            OutlinedButton(onClick = onReadVersion) {
                                Text("Fetch")
                            }
                        }
                        val ver = state.versionInfo
                        if (ver != null) {
                            Text("Bytes       : ${ver.byteLength}", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                            Text("Front [0..10)  : \"${ver.frontVersion}\"", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                            Text("Rear [10..20)  : \"${ver.rearVersion}\"", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                            Text("FrntC [20..30) : \"${ver.frontChecksum}\"", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                            Text("RearC [30..40) : \"${ver.rearChecksum}\"", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                            Text("Raw            : \"${ver.rawText}\"", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                        } else {
                            Text("Tap Fetch to query GET /read_version", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
