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
import com.shreemadhav.maxxlion.ui.components.MaxxlionBrandLockup
import com.shreemadhav.maxxlion.ui.components.MaxxlionStatusPill
import com.shreemadhav.maxxlion.ui.screens.AccountScreen
import com.shreemadhav.maxxlion.ui.screens.BatteryScreen
import com.shreemadhav.maxxlion.ui.screens.InverterScreen
import com.shreemadhav.maxxlion.ui.screens.LoginScreen
import com.shreemadhav.maxxlion.ui.screens.QrAccountSetupScreen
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

private enum class AuthRoute {
    LOGIN,
    QR_SCAN,
    QR_SETUP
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

@Composable
fun MaxxlionRoot(vm: MaxxlionViewModel = viewModel()) {
    val accountState by vm.accountState.collectAsStateWithLifecycle()
    var authRoute by rememberSaveable { mutableStateOf(AuthRoute.LOGIN) }
    var scannedUnitId by rememberSaveable { mutableStateOf("ML-260519") }

    if (!accountState.isSignedIn) {
        when (authRoute) {
            AuthRoute.LOGIN -> LoginScreen(
                errorMessage = accountState.authError,
                onSignIn = { id, pwd -> vm.signIn(id, pwd) },
                onScanAndConnect = {
                    vm.clearAuthError()
                    authRoute = AuthRoute.QR_SCAN
                },
                onClearError = vm::clearAuthError
            )
            AuthRoute.QR_SCAN -> QrScanScreen(
                onQrVerified = { unitId ->
                    scannedUnitId = unitId
                    authRoute = AuthRoute.QR_SETUP
                },
                onBack = { authRoute = AuthRoute.LOGIN }
            )
            AuthRoute.QR_SETUP -> QrAccountSetupScreen(
                deviceId = scannedUnitId,
                onSaveAndContinue = { mobile, email, password ->
                    vm.completeQrAccountSetup(scannedUnitId, mobile, email, password)
                },
                onBack = { authRoute = AuthRoute.QR_SCAN }
            )
        }
    } else {
        MaxxlionAppShell(
            vm = vm,
            onSignedOut = {
                authRoute = AuthRoute.LOGIN
                vm.signOut()
            }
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

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MaxxlionStatusPill(
                                label = pillLabel,
                                dotColor = pillColor,
                                onClick = { showSettingsSheet = true }
                            )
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
                        onSaveProfile = vm::saveAccountProfile,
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
