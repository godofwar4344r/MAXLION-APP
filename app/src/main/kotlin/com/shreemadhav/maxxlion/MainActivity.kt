package com.shreemadhav.maxxlion

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shreemadhav.maxxlion.ui.MaxxlionViewModel
import com.shreemadhav.maxxlion.ui.screens.AccountScreen
import com.shreemadhav.maxxlion.ui.screens.BatteryScreen
import com.shreemadhav.maxxlion.ui.screens.CloudSyncScreen
import com.shreemadhav.maxxlion.ui.screens.InverterScreen
import com.shreemadhav.maxxlion.ui.screens.RawInspectorScreen
import com.shreemadhav.maxxlion.ui.theme.MAXXLIONSmartPowerTheme
import com.shreemadhav.maxxlion.ui.theme.MaxxlionAmber
import com.shreemadhav.maxxlion.ui.theme.MaxxlionCyan
import com.shreemadhav.maxxlion.ui.theme.MaxxlionEmerald
import com.shreemadhav.maxxlion.ui.theme.MaxxlionIcons

enum class MaxxlionTab(val label: String, val icon: ImageVector) {
    INVERTER("Home", MaxxlionIcons.Bolt),
    BATTERY("Batteries", MaxxlionIcons.Battery),
    CLOUD("Cloud", MaxxlionIcons.Cloud),
    ACCOUNT("Account", MaxxlionIcons.Person)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MAXXLIONSmartPowerTheme {
                MaxxlionAppShell()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaxxlionAppShell(vm: MaxxlionViewModel = viewModel()) {
    val context = LocalContext.current
    var selectedTab by rememberSaveable { mutableStateOf(MaxxlionTab.INVERTER) }
    var showRawInspector by rememberSaveable { mutableStateOf(false) }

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
        inverterState.isSimulatorMode -> "DEMO" to MaxxlionAmber
        inverterState.isConnected -> "LIVE" to MaxxlionEmerald
        else -> "STANDBY" to MaterialTheme.colorScheme.onSurfaceVariant
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    ),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaxxlionAmber.copy(alpha = 0.16f),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = MaxxlionIcons.Bolt,
                                        contentDescription = null,
                                        tint = MaxxlionAmber,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "MAXXLION™",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.6.sp
                                )
                                Text(
                                    text = "Smart Power",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    actions = {
                        if (!hasPermissions) {
                            TextButton(
                                onClick = { permissionLauncher.launch(requiredPermissions) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Grant Perms")
                            }
                        }
                        if (accountState.technicianMode) {
                            IconButton(
                                onClick = { showRawInspector = !showRawInspector }
                            ) {
                                Icon(
                                    imageVector = MaxxlionIcons.Code,
                                    contentDescription = "Raw Field Inspector",
                                    tint = if (showRawInspector) MaxxlionCyan else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            onClick = {
                                showRawInspector = false
                                selectedTab = MaxxlionTab.INVERTER
                            },
                            shape = CircleShape,
                            color = pillColor.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, pillColor.copy(alpha = 0.45f)),
                            modifier = Modifier.padding(end = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(pillColor)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = pillLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    color = pillColor
                                )
                            }
                        }
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            }
        },
        bottomBar = {
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    MaxxlionTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = !showRawInspector && selectedTab == tab,
                            onClick = {
                                showRawInspector = false
                                selectedTab = tab
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = {
                                Text(
                                    text = tab.label,
                                    fontWeight = if (!showRawInspector && selectedTab == tab) FontWeight.SemiBold else FontWeight.Normal
                                )
                            },
                            alwaysShowLabel = true,
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaxxlionAmber,
                                selectedTextColor = MaxxlionAmber,
                                indicatorColor = MaxxlionAmber.copy(alpha = 0.16f),
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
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
                    MaxxlionTab.INVERTER -> InverterScreen(
                        state = inverterState,
                        wifiState = wifiState,
                        technicianMode = accountState.technicianMode,
                        onToggleSimulator = vm::toggleSimulatorMode,
                        onConnectSoftAp = vm::connectToSoftAp,
                        onOpenWifiSettings = vm::openWifiSettings,
                        onRefreshWifi = vm::refreshWifiBinding,
                        onReadVersion = vm::readFirmwareVersion,
                        onSetLowSoc = vm::setLowSocShutdown,
                        onSetChannel = vm::setControllerChannel,
                        onRestoreDefaults = vm::restoreFactoryDefaults,
                        onUpdateGatewayUrl = vm::updateGatewayUrl,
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
                    MaxxlionTab.CLOUD -> CloudSyncScreen(
                        state = cloudState,
                        onUpdateConfig = vm::updateCloudConfig,
                        onEnqueueSnapshot = vm::enqueueManualSnapshot,
                        onSyncNow = vm::syncNow,
                        onClearSynced = vm::clearSyncedRecords
                    )
                    MaxxlionTab.ACCOUNT -> AccountScreen(
                        accountState = accountState,
                        inverterState = inverterState,
                        onSaveProfile = vm::saveAccountProfile,
                        onToggleTechnicianMode = vm::toggleTechnicianMode,
                        onRegisterSerial = vm::registerSerialManually,
                        onOpenRawInspector = { showRawInspector = true },
                        onDismissBanner = vm::dismissAccountBanner
                    )
                }
            }
        }
    }
}
