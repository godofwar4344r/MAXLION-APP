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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shreemadhav.maxxlion.ui.AccountUiState
import com.shreemadhav.maxxlion.ui.AppUpdateUiState
import com.shreemadhav.maxxlion.ui.CloudSyncUiState
import com.shreemadhav.maxxlion.ui.InverterUiState
import com.shreemadhav.maxxlion.ui.components.MaxxlionCurtainSheet
import com.shreemadhav.maxxlion.ui.theme.MaxxlionEmerald
import com.shreemadhav.maxxlion.ui.theme.MaxxlionEmeraldSoft
import com.shreemadhav.maxxlion.ui.theme.MaxxlionFlame
import com.shreemadhav.maxxlion.ui.theme.MaxxlionIcons
import com.shreemadhav.maxxlion.ui.theme.MaxxlionLightBorder
import com.shreemadhav.maxxlion.ui.theme.MaxxlionLightCard
import com.shreemadhav.maxxlion.ui.theme.MaxxlionLightMuted
import com.shreemadhav.maxxlion.ui.theme.MaxxlionLightRule
import com.shreemadhav.maxxlion.ui.theme.MaxxlionLightSub
import com.shreemadhav.maxxlion.ui.theme.MaxxlionObsidian
import com.shreemadhav.maxxlion.ui.theme.MaxxlionRedSoft
import com.shreemadhav.maxxlion.ui.theme.PlusJakartaSansFontFamily
import com.shreemadhav.maxxlion.ui.theme.SpaceGroteskFontFamily

@Composable
fun AccountScreen(
    accountState: AccountUiState,
    inverterState: InverterUiState,
    cloudState: CloudSyncUiState,
    updateState: AppUpdateUiState,
    onSaveProfile: (name: String, phone: String, city: String) -> Unit,
    onOpenVerifyEmail: () -> Unit,
    onCheckUpdates: () -> Unit,
    onToggleTechnicianMode: (Boolean) -> Unit,
    onRegisterSerial: (String) -> Unit,
    onSyncNow: () -> Unit,
    onEnqueueSnapshot: () -> Unit,
    onOpenRawInspector: () -> Unit,
    onSignOut: () -> Unit,
    onDismissBanner: () -> Unit
) {
    var draftName by remember(accountState.ownerName) { mutableStateOf(accountState.ownerName) }
    var draftPhone by remember(accountState.ownerPhone) { mutableStateOf(accountState.ownerPhone) }
    var draftCity by remember(accountState.city) { mutableStateOf(accountState.city) }
    var draftSerial by rememberSaveable { mutableStateOf("") }
    var showPrivacyDialog by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaxxlionObsidian)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Dark Obsidian Header Summary
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaxxlionFlame,
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        val initials = accountState.ownerName
                            .takeIf { it.isNotBlank() }
                            ?.take(1)?.uppercase() ?: "M"
                        Text(
                            text = initials,
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = Color.White
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = accountState.ownerName.ifBlank { "MAXXLION Owner" },
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = Color(0xFFFCFDFF)
                    )
                    Text(
                        text = listOfNotNull(
                            accountState.ownerPhone.takeIf { it.isNotBlank() },
                            accountState.ownerEmail.takeIf { it.isNotBlank() }
                        ).joinToString(" · ").ifEmpty { accountState.city },
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 12.5.sp,
                        color = Color.White.copy(alpha = 0.62f)
                    )
                }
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
                accountState.statusBanner?.let { banner ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaxxlionLightCard,
                        border = BorderStroke(1.dp, MaxxlionLightRule),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = banner,
                                fontSize = 12.5.sp,
                                color = MaxxlionObsidian,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onDismissBanner) {
                                Text("OK", color = MaxxlionFlame, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // Profile Card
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
                        Text(
                            text = "Profile Details",
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaxxlionObsidian
                        )
                        OutlinedTextField(
                            value = draftName,
                            onValueChange = { draftName = it },
                            label = { Text("Owner / Site Name", fontSize = 12.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = lightFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = draftPhone,
                            onValueChange = { draftPhone = it },
                            label = { Text("Mobile Number", fontSize = 12.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = lightFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = draftCity,
                            onValueChange = { draftCity = it },
                            label = { Text("City / Region", fontSize = 12.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = lightFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (accountState.ownerEmail.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, MaxxlionLightRule),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Email Address",
                                            fontSize = 10.5.sp,
                                            color = MaxxlionLightMuted
                                        )
                                        Text(
                                            text = accountState.ownerEmail,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaxxlionObsidian,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (accountState.emailVerified) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaxxlionEmeraldSoft
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = MaxxlionIcons.CheckCircle,
                                                    contentDescription = null,
                                                    tint = Color(0xFF15803D),
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = "Verified",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF15803D)
                                                )
                                            }
                                        }
                                    } else {
                                        Button(
                                            onClick = onOpenVerifyEmail,
                                            shape = CircleShape,
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaxxlionFlame,
                                                contentColor = Color.White
                                            ),
                                            modifier = Modifier.heightIn(min = 34.dp)
                                        ) {
                                            Text(
                                                text = "Verify Email",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Button(
                            onClick = { onSaveProfile(draftName, draftPhone, draftCity) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = MaxxlionFlame, contentColor = Color.White),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Text("Save Profile", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // Paired Units & Cloud Sync Summary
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
                                text = "Linked Units & Cloud Sync",
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = MaxxlionObsidian
                            )
                            Text(
                                text = "${cloudState.summary.pendingCount} queued",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaxxlionLightMuted
                            )
                        }

                        accountState.registeredDevices.forEach { serial ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, MaxxlionLightRule),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = serial,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        color = MaxxlionObsidian
                                    )
                                    Text(
                                        text = "PAIRED",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF15803D)
                                    )
                                }
                            }
                        }

                        if (accountState.registeredDevices.isEmpty()) {
                            Text(
                                text = "No units linked yet. Pair via QR or add a serial ID below.",
                                fontSize = 12.sp,
                                color = MaxxlionLightMuted
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = draftSerial,
                                onValueChange = { draftSerial = it },
                                label = { Text("Add Serial ID", fontSize = 12.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = lightFieldColors(),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    if (draftSerial.isNotBlank()) {
                                        onRegisterSerial(draftSerial)
                                        draftSerial = ""
                                    }
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = MaxxlionObsidian, contentColor = Color.White),
                                modifier = Modifier.heightIn(min = 50.dp)
                            ) {
                                Text("Add")
                            }
                        }

                        HorizontalDivider(color = MaxxlionLightRule)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onEnqueueSnapshot,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, MaxxlionLightBorder),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaxxlionObsidian),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Snapshot", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                            OutlinedButton(
                                onClick = onSyncNow,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, MaxxlionLightBorder),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaxxlionObsidian),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Sync Cloud", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        cloudState.lastSyncMessage?.let { msg ->
                            Text(msg, fontSize = 11.5.sp, color = MaxxlionLightSub)
                        }
                    }
                }

                // Technician Mode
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Technician Diagnostics",
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = MaxxlionObsidian
                                )
                                Text(
                                    text = "Raw JSON inspector & channel tools",
                                    fontSize = 12.sp,
                                    color = MaxxlionLightMuted
                                )
                            }
                            Switch(
                                checked = accountState.technicianMode,
                                onCheckedChange = onToggleTechnicianMode
                            )
                        }
                        if (accountState.technicianMode) {
                            OutlinedButton(
                                onClick = onOpenRawInspector,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, MaxxlionLightBorder),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaxxlionObsidian),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 46.dp)
                            ) {
                                Icon(MaxxlionIcons.Code, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Open Raw JSON Inspector", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // App Updates Card (Cloudflare In-App Updater)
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "App Updates",
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = MaxxlionObsidian
                                )
                                Text(
                                    text = "Version ${updateState.installedVersion.versionName} (build ${updateState.installedVersion.versionCode})",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    color = MaxxlionLightMuted
                                )
                            }
                            if (updateState.availableRelease != null) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaxxlionRedSoft
                                ) {
                                    Text(
                                        text = "v${updateState.availableRelease.versionName} ready",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaxxlionFlame,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        updateState.statusMessage?.takeIf { it.isNotBlank() }?.let { msg ->
                            Text(
                                text = msg,
                                fontSize = 11.5.sp,
                                color = MaxxlionLightSub
                            )
                        }
                        updateState.error?.takeIf { it.isNotBlank() }?.let { err ->
                            Text(
                                text = err,
                                fontSize = 11.5.sp,
                                color = MaxxlionFlame
                            )
                        }
                        OutlinedButton(
                            onClick = onCheckUpdates,
                            enabled = !updateState.isChecking && !updateState.isDownloading,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, MaxxlionLightBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaxxlionObsidian),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 46.dp)
                        ) {
                            Icon(MaxxlionIcons.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (updateState.isChecking) "Checking…" else "Check for Updates",
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Sign Out + Legal Footer
                OutlinedButton(
                    onClick = onSignOut,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, MaxxlionFlame.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaxxlionFlame),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text("Sign Out", fontWeight = FontWeight.SemiBold)
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "SHREE MADHAV POWER SOLUTION PVT. LTD.",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaxxlionObsidian
                    )
                    Text(
                        text = "Haldwani, Uttarakhand · v${updateState.installedVersion.versionName}",
                        fontSize = 11.sp,
                        color = MaxxlionLightSub
                    )
                    TextButton(onClick = { showPrivacyDialog = true }) {
                        Text("Privacy Policy & Permissions", fontSize = 12.sp, color = MaxxlionLightMuted)
                    }
                }
            }
        }
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            containerColor = Color.White,
            titleContentColor = MaxxlionObsidian,
            textContentColor = MaxxlionLightMuted,
            title = { Text("Privacy & Data Disclosure", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "MAXXLION™ Smart Power connects locally to your inverter Wi-Fi hotspot (192.168.4.1) and Bluetooth Smart LiFePO4 battery BMS.\n\n" +
                        "• Wi-Fi & Location permissions are used solely to discover/bind the local inverter SoftAP and optional city tags.\n" +
                        "• Bluetooth permissions are used solely to scan and read local JBD/Daly battery telemetry.\n" +
                        "• Credentials and snapshots stay on your device until cloud backend sync is configured."
                )
            },
            confirmButton = {
                Button(
                    onClick = { showPrivacyDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = MaxxlionFlame, contentColor = Color.White)
                ) { Text("Close") }
            }
        )
    }
}
