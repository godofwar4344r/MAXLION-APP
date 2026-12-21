package com.shreemadhav.maxxlion

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shreemadhav.maxxlion.ui.MaxxlionViewModel
import com.shreemadhav.maxxlion.ui.components.EmailOtpDialog
import com.shreemadhav.maxxlion.ui.components.InAppUpdateDialog
import com.shreemadhav.maxxlion.ui.components.MaxxlionBrandLockup
import com.shreemadhav.maxxlion.ui.components.MaxxlionStatusPill
import com.shreemadhav.maxxlion.ui.screens.AccountScreen
import com.shreemadhav.maxxlion.ui.screens.BatteryScreen
import com.shreemadhav.maxxlion.ui.screens.InverterScreen
import com.shreemadhav.maxxlion.ui.screens.LoginScreen
import com.shreemadhav.maxxlion.ui.screens.QrScanScreen
import com.shreemadhav.maxxlion.ui.screens.RawInspectorScreen
import com.shreemadhav.maxxlion.ui.theme.MAXXLIONSmartPowerTheme
import com.shreemadhav.maxxlion.ui.theme.MaxxlionCurtainWhite
import com.shreemadhav.maxxlion.ui.theme.MaxxlionEmerald
import com.shreemadhav.maxxlion.ui.theme.MaxxlionFlame
import com.shreemadhav.maxxlion.ui.theme.MaxxlionIcons
import com.shreemadhav.maxxlion.ui.theme.MaxxlionLightRule
import com.shreemadhav.maxxlion.ui.theme.MaxxlionLightSub
import com.shreemadhav.maxxlion.ui.theme.MaxxlionObsidian
import com.shreemadhav.maxxlion.ui.theme.MaxxlionObsidianCard
import com.shreemadhav.maxxlion.ui.theme.MaxxlionObsidianRule
import com.shreemadhav.maxxlion.ui.theme.PlusJakartaSansFontFamily

enum class MaxxlionTab(val label: String, val icon: ImageVector) {
    HOME("Home", MaxxlionIcons.Home),
    BATTERY("Battery", MaxxlionIcons.BatterySide),
    ACCOUNT("Account", MaxxlionIcons.Person)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        setContent {
            MAXXLIONSmartPowerTheme {
                MaxxlionRoot()
            }
        }
    }
}

/**
 * Exact 5-page flow requested:
 *   1. Login / Sign Up (Cloudflare Worker + D1)
 *   2. Connect (Real CameraX QR Scan OR Wi-Fi)
 *   3. Home (Animated Liquid Energy Orb + 4 cards)
 *   4. Battery (JBD / Daly BLE)
 *   5. Account (Profile + Linked D1 Units + Cloud Sync)
 */
@Composable
fun MaxxlionRoot(vm: MaxxlionViewModel = viewModel()) {
    val accountState by vm.accountState.collectAsStateWithLifecycle()
    val updateState by vm.updateState.collectAsStateWithLifecycle()

    when {
        !accountState.isSignedIn -> LoginScreen(
            isBusy = accountState.isAuthBusy,
            errorMessage = accountState.authError,
            onSignIn = vm::signIn,
            onSignUp = vm::signUp,
            onClearError = vm::clearAuthError
        )
        !accountState.isDeviceStepDone -> QrScanScreen(
            isBusy = accountState.isAuthBusy,
            errorMessage = accountState.authError,
            onUnitPaired = vm::pairDeviceFromScanOrManual,
            onConnectWifi = vm::completeWifiConnectStep,
            onOpenWifiSettings = vm::openWifiSettings,
            onSignOut = vm::signOut
        )
        else -> MaxxlionAppShell(
            vm = vm,
            onSignedOut = vm::signOut
        )
    }

    val release = updateState.availableRelease
    if (updateState.showDialog && release != null) {
        InAppUpdateDialog(
            release = release,
            installed = updateState.installedVersion,
            isDownloading = updateState.isDownloading,
            progress = updateState.downloadProgress,
            error = updateState.error,
            onUpdateNow = vm::downloadAndInstallUpdate,
            onDismiss = vm::dismissUpdateDialog
        )
    }

    if (accountState.showOtpDialog) {
        EmailOtpDialog(
            email = accountState.ownerEmail,
            isBusy = accountState.isOtpBusy,
            otpSent = accountState.otpSent,
            deliveryMode = accountState.otpDeliveryMode,
            testOtp = accountState.otpTestCode,
            error = accountState.otpError,
            onSendOtp = vm::sendEmailVerificationOtp,
            onVerifyOtp = vm::verifyEmailOtpCode,
            onDismiss = vm::dismissOtpDialog
        )
    }
}

@Composable
fun MaxxlionAppShell(
    vm: MaxxlionViewModel,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by rememberSaveable { mutableStateOf(MaxxlionTab.HOME) }
    var showRawInspector by rememberSaveable { mutableStateOf(false) }
    var showSettingsSheet by rememberSaveable { mutableStateOf(false) }

    val inverterState by vm.inverterState.collectAsStateWithLifecycle()
    val wifiState by vm.wifiRouteState.collectAsStateWithLifecycle()
    val bleState by vm.bleConnectionState.collectAsStateWithLifecycle()
    val bleStatus by vm.bleStatusMessage.collectAsStateWithLifecycle()
    val discoveredBatteries by vm.discoveredBatteries.collectAsStateWithLifecycle()
    val batteryTelemetry by vm.batteryTelemetry.collectAsStateWithLifecycle()
    val cloudState by vm.cloudState.collectAsStateWithLifecycle()
    val accountState by vm.accountState.collectAsStateWithLifecycle()
    val updateState by vm.updateState.collectAsStateWithLifecycle()

    val requiredPermissions = buildList {
        add(Manifest.permission.ACCESS_FINE_LOCATION)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            add(Manifest.permission.BLUETOOTH_SCAN)
            add(Manifest.permission.BLUETOOTH_CONNECT)
        }
    }.toTypedArray()

    var hasPermissions by rememberSaveable {
        mutableStateOf(
            requiredPermissions.all {
                ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasPermissions = results.values.all { it }
        vm.refreshWifiBinding()
    }

    LaunchedEffect(Unit) {
        if (!hasPermissions) {
            permissionLauncher.launch(requiredPermissions)
        }
    }

    val (pillLabel, pillColor) = when {
        inverterState.isSimulatorMode -> "DEMO · Live" to MaxxlionEmerald
        inverterState.isConnected -> "ONLINE · Wi-Fi" to MaxxlionEmerald
        else -> "OFFLINE" to Color(0xFF94A3B8)
    }

    Scaffold(
        containerColor = MaxxlionObsidian,
        topBar = {
            if (!showRawInspector) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaxxlionObsidian)
                        .statusBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MaxxlionBrandLockup(large = false)

                        Surface(
                            onClick = { showSettingsSheet = true },
                            shape = CircleShape,
                            color = MaxxlionObsidianCard,
                            border = BorderStroke(1.dp, MaxxlionObsidianRule),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = MaxxlionIcons.Settings,
                                    contentDescription = "Unit Settings",
                                    tint = Color(0xFFD7DDE4),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = MaxxlionObsidianRule.copy(alpha = 0.6f))
                }
            }
        },
        bottomBar = {
            if (!showRawInspector) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaxxlionCurtainWhite)
                        .navigationBarsPadding()
                ) {
                    HorizontalDivider(color = MaxxlionLightRule)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MaxxlionTab.entries.forEach { tab ->
                            val isSelected = selectedTab == tab
                            val tint = if (isSelected) MaxxlionFlame else MaxxlionLightSub
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        showRawInspector = false
                                        selectedTab = tab
                                    }
                                    .padding(vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    tint = tint,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = tab.label,
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp,
                                    color = tint,
                                    maxLines = 1
                                )
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .size(4.dp)
                                            .clip(CircleShape)
                                            .background(MaxxlionFlame)
                                    )
                                } else {
                                    Spacer(Modifier.height(4.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (showRawInspector) {
                RawInspectorScreen(
                    state = inverterState,
                    wifiState = wifiState,
                    onTogglePolling = vm::togglePolling,
                    onPollNow = vm::pollImmediately,
                    onToggleSimFault = vm::toggleSimulatorFault,
                    onReadVersion = vm::readFirmwareVersion,
                    onBack = { showRawInspector = false }
                )
            } else {
                when (selectedTab) {
                    MaxxlionTab.HOME -> InverterScreen(
                        state = inverterState,
                        wifiState = wifiState,
                        cityLabel = accountState.city,
                        technicianMode = accountState.technicianMode,
                        showSettingsSheet = showSettingsSheet,
                        onDismissSettingsSheet = { showSettingsSheet = false },
                        onToggleSimulator = vm::toggleSimulatorMode,
                        onConnectSoftAp = vm::connectToSoftAp,
                        onOpenWifiSettings = vm::openWifiSettings,
                        onRefreshWifi = vm::refreshWifiBinding,
                        onUpdateGatewayUrl = vm::updateGatewayUrl,
                        onSetLowSoc = vm::setLowSocShutdown,
                        onSetControllerChannel = vm::setControllerChannel,
                        onRestoreDefaults = vm::restoreFactoryDefaults,
                        onReadVersion = vm::readFirmwareVersion,
                        onOpenRawInspector = { showRawInspector = true },
                        onDismissBanner = vm::dismissActionBanner
                    )
                    MaxxlionTab.BATTERY -> BatteryScreen(
                        connectionState = bleState,
                        statusMessage = bleStatus,
                        discoveredDevices = discoveredBatteries,
                        telemetry = batteryTelemetry,
                        onStartScan = vm::startBleScan,
                        onStopScan = vm::stopBleScan,
                        onConnectDevice = vm::connectBleDevice,
                        onDisconnect = vm::disconnectBle,
                        onStartSimulator = vm::startBleSimulator
                    )
                    MaxxlionTab.ACCOUNT -> AccountScreen(
                        accountState = accountState,
                        inverterState = inverterState,
                        cloudState = cloudState,
                        updateState = updateState,
                        onSaveProfile = vm::saveAccountProfile,
                        onOpenVerifyEmail = vm::openEmailOtpDialog,
                        onCheckUpdates = { vm.checkForUpdates(silent = false) },
                        onToggleTechnicianMode = vm::toggleTechnicianMode,
                        onRegisterSerial = vm::registerSerialManually,
                        onSyncNow = vm::syncNow,
                        onEnqueueSnapshot = vm::enqueueManualSnapshot,
                        onOpenRawInspector = { showRawInspector = true },
                        onSignOut = onSignedOut,
                        onDismissBanner = vm::dismissAccountBanner
                    )
                }
            }
        }
    }
}
