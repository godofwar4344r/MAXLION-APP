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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shreemadhav.maxxlion.ui.MaxxlionViewModel
import com.shreemadhav.maxxlion.ui.screens.BatteryScreen
import com.shreemadhav.maxxlion.ui.screens.CloudSyncScreen
import com.shreemadhav.maxxlion.ui.screens.InverterScreen
import com.shreemadhav.maxxlion.ui.screens.RawInspectorScreen
import com.shreemadhav.maxxlion.ui.theme.MAXXLIONSmartPowerTheme

enum class MaxxlionTab(val label: String, val icon: ImageVector) {
    INVERTER("Inverter", Icons.Default.ElectricBolt),
    INSPECTOR("Raw JSON", Icons.Default.Code),
    BATTERY("Batteries", Icons.Default.BatteryChargingFull),
    CLOUD("Cloud Sync", Icons.Default.CloudSync)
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

    val inverterState by vm.inverterState.collectAsStateWithLifecycle()
    val wifiState by vm.wifiRouteState.collectAsStateWithLifecycle()
    val bleState by vm.bleConnectionState.collectAsStateWithLifecycle()
    val bleStatus by vm.bleStatusMessage.collectAsStateWithLifecycle()
    val discoveredBatteries by vm.discoveredBatteries.collectAsStateWithLifecycle()
    val batteryTelemetry by vm.batteryTelemetry.collectAsStateWithLifecycle()
    val cloudState by vm.cloudState.collectAsStateWithLifecycle()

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

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                title = {
                    Column {
                        Text(
                            text = "MAXXLION™ Smart Power",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Shree Madhav Power Solution Pvt. Ltd.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    if (!hasPermissions) {
                        TextButton(onClick = { permissionLauncher.launch(requiredPermissions) }) {
                            Text("Grant Perms")
                        }
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                MaxxlionTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                MaxxlionTab.INVERTER -> InverterScreen(
                    state = inverterState,
                    wifiState = wifiState,
                    onToggleSimulator = vm::toggleSimulatorMode,
                    onConnectSoftAp = vm::connectToSoftAp,
                    onOpenWifiSettings = vm::openWifiSettings,
                    onRefreshWifi = vm::refreshWifiBinding,
                    onReadVersion = vm::readFirmwareVersion,
                    onSetLowSoc = vm::setLowSocShutdown,
                    onRestoreDefaults = vm::restoreFactoryDefaults,
                    onUpdateGatewayUrl = vm::updateGatewayUrl,
                    onOpenRawInspector = { selectedTab = MaxxlionTab.INSPECTOR },
                    onDismissBanner = vm::dismissActionBanner
                )
                MaxxlionTab.INSPECTOR -> RawInspectorScreen(
                    state = inverterState,
                    wifiState = wifiState,
                    onTogglePolling = vm::togglePolling,
                    onPollNow = vm::pollImmediately,
                    onToggleSimFault = vm::toggleSimulatorFault,
                    onReadVersion = vm::readFirmwareVersion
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
            }
        }
    }
}
