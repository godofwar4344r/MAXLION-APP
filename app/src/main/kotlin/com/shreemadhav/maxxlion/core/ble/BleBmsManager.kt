package com.shreemadhav.maxxlion.core.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.Build
import com.shreemadhav.maxxlion.core.model.BatteryTelemetry
import com.shreemadhav.maxxlion.core.model.BleBmsUuids
import com.shreemadhav.maxxlion.core.model.BmsProtocolType
import com.shreemadhav.maxxlion.core.model.DalyBmsParser
import com.shreemadhav.maxxlion.core.model.DiscoveredBmsDevice
import com.shreemadhav.maxxlion.core.model.JbdBmsParser
import com.shreemadhav.maxxlion.core.model.toHexString
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.util.concurrent.ConcurrentHashMap

enum class BleConnectionState {
    IDLE,
    SCANNING,
    CONNECTING,
    CONNECTED,
    ERROR
}

class BleBmsManager(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val bluetoothManager =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter?
        get() = bluetoothManager?.adapter

    private val _connectionState = MutableStateFlow(BleConnectionState.IDLE)
    val connectionState: StateFlow<BleConnectionState> = _connectionState.asStateFlow()

    private val _statusMessage = MutableStateFlow("Ready to scan MAXXLION / JBD / Daly batteries")
    val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

    private val _discoveredDevices = MutableStateFlow<List<DiscoveredBmsDevice>>(emptyList())
    val discoveredDevices: StateFlow<List<DiscoveredBmsDevice>> = _discoveredDevices.asStateFlow()

    private val _telemetry = MutableStateFlow<BatteryTelemetry?>(null)
    val telemetry: StateFlow<BatteryTelemetry?> = _telemetry.asStateFlow()

    private val deviceMap = ConcurrentHashMap<String, DiscoveredBmsDevice>()
    private var activeGatt: BluetoothGatt? = null
    private var activeProtocol: BmsProtocolType = BmsProtocolType.UNKNOWN
    private var writeChar: BluetoothGattCharacteristic? = null
    private var pollJob: Job? = null
    private var scanTimeoutJob: Job? = null
    private var simJob: Job? = null

    // JBD reassembly buffer
    private val jbdBuffer = ByteArrayOutputStream()
    private var lastJbdBasic: JbdBmsParser.BasicInfo? = null
    private var lastJbdCells: List<Int> = emptyList()

    // Daly partial state
    private var lastDaly0x90: DalyBmsParser.PackSummary0x90? = null
    private var lastDaly0x91: DalyBmsParser.MinMaxCell0x91? = null
    private val dalyCellFrames = mutableMapOf<Int, List<Int>>()
    private val recentFramesHex = ArrayDeque<String>()

    fun isBluetoothEnabled(): Boolean = bluetoothAdapter?.isEnabled == true

    @SuppressLint("MissingPermission")
    fun startScan() {
        val adapter = bluetoothAdapter
        if (adapter == null || !adapter.isEnabled) {
            _connectionState.value = BleConnectionState.ERROR
            _statusMessage.value = "Bluetooth is disabled. Enable Bluetooth or use Simulator."
            return
        }
        val scanner = adapter.bluetoothLeScanner
        if (scanner == null) {
            _connectionState.value = BleConnectionState.ERROR
            _statusMessage.value = "BLE Scanner unavailable on this device."
            return
        }

        stopScanInternal()
        deviceMap.clear()
        _discoveredDevices.value = emptyList()
        _connectionState.value = BleConnectionState.SCANNING
        _statusMessage.value = "Scanning for MAXXLION_, xiaoxiang, JBD, DL- devices..."

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        runCatching {
            scanner.startScan(null, settings, scanCallback)
        }.onFailure { err ->
            _connectionState.value = BleConnectionState.ERROR
            _statusMessage.value = "BLE scan failed: ${err.message}"
            return
        }

        scanTimeoutJob = scope.launch {
            delay(15_000)
            stopScanInternal()
            if (_connectionState.value == BleConnectionState.SCANNING) {
                _connectionState.value = BleConnectionState.IDLE
                _statusMessage.value = if (_discoveredDevices.value.isEmpty()) {
                    "No MAXXLION / JBD / Daly batteries found nearby"
                } else {
                    "Found ${_discoveredDevices.value.size} battery BMS device(s)"
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun stopScan() {
        stopScanInternal()
        if (_connectionState.value == BleConnectionState.SCANNING) {
            _connectionState.value = BleConnectionState.IDLE
            _statusMessage.value = "Scan stopped"
        }
    }

    @SuppressLint("MissingPermission")
    private fun stopScanInternal() {
        scanTimeoutJob?.cancel()
        scanTimeoutJob = null
        runCatching {
            bluetoothAdapter?.bluetoothLeScanner?.stopScan(scanCallback)
        }
    }

    private val scanCallback = object : ScanCallback() {
        @SuppressLint("MissingPermission")
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val deviceName = result.device?.name ?: result.scanRecord?.deviceName ?: return
            if (!BleBmsUuids.matchesAllowedPrefix(deviceName)) return
            val address = result.device?.address ?: return
            val item = DiscoveredBmsDevice(
                name = deviceName,
                address = address,
                rssi = result.rssi,
                protocolHint = BleBmsUuids.inferProtocolFromName(deviceName)
            )
            deviceMap[address] = item
            _discoveredDevices.value = deviceMap.values.sortedByDescending { it.rssi }
        }

        override fun onScanFailed(errorCode: Int) {
            _connectionState.value = BleConnectionState.ERROR
            _statusMessage.value = "BLE scan error code $errorCode"
        }
    }

    @SuppressLint("MissingPermission")
    fun connect(device: DiscoveredBmsDevice) {
        if (device.isSimulated) {
            startSimulatedBattery(device.protocolHint)
            return
        }
        stopSimulation()
        stopScanInternal()
        disconnectInternal()

        val adapter = bluetoothAdapter
        if (adapter == null || !adapter.isEnabled) {
            _connectionState.value = BleConnectionState.ERROR
            _statusMessage.value = "Enable Bluetooth to connect"
            return
        }

        val remote = runCatching { adapter.getRemoteDevice(device.address) }.getOrNull()
        if (remote == null) {
            _connectionState.value = BleConnectionState.ERROR
            _statusMessage.value = "Invalid BLE MAC ${device.address}"
            return
        }

        _connectionState.value = BleConnectionState.CONNECTING
        _statusMessage.value = "Connecting to ${device.name}..."
        activeGatt = remote.connectGatt(context, false, gattCallback)
    }

    fun disconnect() {
        stopSimulation()
        disconnectInternal()
        _connectionState.value = BleConnectionState.IDLE
        _statusMessage.value = "Disconnected"
    }

    @SuppressLint("MissingPermission")
    private fun disconnectInternal() {
        pollJob?.cancel()
        pollJob = null
        writeChar = null
        activeProtocol = BmsProtocolType.UNKNOWN
        jbdBuffer.reset()
        lastJbdBasic = null
        lastJbdCells = emptyList()
        lastDaly0x90 = null
        lastDaly0x91 = null
        dalyCellFrames.clear()
        recentFramesHex.clear()
        runCatching {
            activeGatt?.disconnect()
            activeGatt?.close()
        }
        activeGatt = null
    }

    private val gattCallback = object : BluetoothGattCallback() {
        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_CONNECTED && status == BluetoothGatt.GATT_SUCCESS) {
                _statusMessage.value = "Discovering BMS GATT services..."
                gatt.discoverServices()
            } else {
                pollJob?.cancel()
                _connectionState.value = if (status == BluetoothGatt.GATT_SUCCESS) BleConnectionState.IDLE else BleConnectionState.ERROR
                _statusMessage.value = if (status == BluetoothGatt.GATT_SUCCESS) {
                    "Disconnected from BMS"
                } else {
                    "BLE disconnected (status $status)"
                }
            }
        }

        @SuppressLint("MissingPermission")
        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                _connectionState.value = BleConnectionState.ERROR
                _statusMessage.value = "GATT service discovery failed ($status)"
                return
            }

            val jbdSvc = gatt.getService(BleBmsUuids.JBD_SERVICE)
            val dalySvc = gatt.getService(BleBmsUuids.DALY_SERVICE)

            when {
                jbdSvc != null -> {
                    activeProtocol = BmsProtocolType.JBD
                    val rx = jbdSvc.getCharacteristic(BleBmsUuids.JBD_NOTIFY_RX)
                    val tx = jbdSvc.getCharacteristic(BleBmsUuids.JBD_WRITE_TX)
                    setupNotificationsAndStartPolling(gatt, rx, tx)
                }
                dalySvc != null -> {
                    activeProtocol = BmsProtocolType.DALY
                    val rx = dalySvc.getCharacteristic(BleBmsUuids.DALY_NOTIFY_RX)
                    val tx = dalySvc.getCharacteristic(BleBmsUuids.DALY_WRITE_TX)
                    setupNotificationsAndStartPolling(gatt, rx, tx)
                }
                else -> {
                    _connectionState.value = BleConnectionState.ERROR
                    _statusMessage.value = "No JBD (0xFF00) or Daly (0xFFF0) GATT service found"
                }
            }
        }

        @Deprecated("Deprecated in API 33")
        override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
            @Suppress("DEPRECATION")
            val bytes = characteristic.value ?: return
            handleIncomingBytes(gatt, bytes)
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            handleIncomingBytes(gatt, value)
        }
    }

    @SuppressLint("MissingPermission")
    private fun setupNotificationsAndStartPolling(
        gatt: BluetoothGatt,
        rx: BluetoothGattCharacteristic?,
        tx: BluetoothGattCharacteristic?
    ) {
        if (rx == null || tx == null) {
            _connectionState.value = BleConnectionState.ERROR
            _statusMessage.value = "Missing RX/TX characteristic for ${activeProtocol.displayName}"
            return
        }
        writeChar = tx
        gatt.setCharacteristicNotification(rx, true)
        val cccd = rx.getDescriptor(BleBmsUuids.CCCD)
        if (cccd != null) {
            writeDescriptorCompat(gatt, cccd, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
        }

        _connectionState.value = BleConnectionState.CONNECTED
        _statusMessage.value = "Connected (${activeProtocol.displayName})"

        pollJob?.cancel()
        pollJob = scope.launch {
            delay(400)
            while (isActive) {
                when (activeProtocol) {
                    BmsProtocolType.JBD -> {
                        writeBytesCompat(gatt, tx, BleBmsUuids.JBD_CMD_BASIC_INFO)
                        delay(350)
                        writeBytesCompat(gatt, tx, BleBmsUuids.JBD_CMD_CELL_VOLTAGES)
                    }
                    BmsProtocolType.DALY -> {
                        writeBytesCompat(gatt, tx, DalyBmsParser.buildRequestFrame(0x90))
                        delay(250)
                        writeBytesCompat(gatt, tx, DalyBmsParser.buildRequestFrame(0x91))
                        delay(250)
                        writeBytesCompat(gatt, tx, DalyBmsParser.buildRequestFrame(0x95))
                    }
                    BmsProtocolType.UNKNOWN -> Unit
                }
                delay(2000)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun handleIncomingBytes(gatt: BluetoothGatt, bytes: ByteArray) {
        if (bytes.isEmpty()) return
        recordFrameHex(bytes.toHexString())
        val name = gatt.device?.name ?: activeProtocol.displayName
        val address = gatt.device?.address ?: "00:00:00:00:00:00"

        when (activeProtocol) {
            BmsProtocolType.JBD -> processJbdChunk(name, address, bytes)
            BmsProtocolType.DALY -> processDalyChunk(name, address, bytes)
            BmsProtocolType.UNKNOWN -> Unit
        }
    }

    private fun processJbdChunk(name: String, address: String, chunk: ByteArray) {
        if (chunk[0] == 0xDD.toByte()) {
            jbdBuffer.reset()
        }
        jbdBuffer.write(chunk)
        val accumulated = jbdBuffer.toByteArray()
        if (accumulated.size >= 7 && accumulated[0] == 0xDD.toByte()) {
            val expectedLen = (accumulated[3].toInt() and 0xFF) + 7
            if (accumulated.size >= expectedLen && accumulated[expectedLen - 1] == 0x77.toByte()) {
                val frame = accumulated.copyOfRange(0, expectedLen)
                jbdBuffer.reset()
                JbdBmsParser.parseBasicInfo(frame)?.let { lastJbdBasic = it }
                JbdBmsParser.parseCellVoltages(frame)?.let { lastJbdCells = it }
                val basic = lastJbdBasic ?: return
                _telemetry.value = BatteryTelemetry(
                    deviceName = name,
                    address = address,
                    protocol = BmsProtocolType.JBD,
                    packVoltageV = basic.packVoltageV,
                    currentA = basic.currentA,
                    socPercent = basic.socPercent,
                    cycles = basic.cycles,
                    temperaturesC = basic.temperaturesC,
                    cellVoltagesMv = lastJbdCells,
                    protectionFlagsRaw = basic.protectionBits,
                    protectionDescriptions = basic.protectionDescriptions,
                    rawFramesHex = recentFramesHex.toList(),
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            }
        }
    }

    private fun processDalyChunk(name: String, address: String, chunk: ByteArray) {
        // Daly frames are 13 bytes fixed
        var offset = 0
        while (offset + 13 <= chunk.size) {
            val frame = chunk.copyOfRange(offset, offset + 13)
            offset += 13
            DalyBmsParser.parse0x90(frame)?.let { lastDaly0x90 = it }
            DalyBmsParser.parse0x91(frame)?.let { lastDaly0x91 = it }
            DalyBmsParser.parse0x95(frame)?.let { cellFrame ->
                dalyCellFrames[cellFrame.frameNumber] = cellFrame.cellVoltagesMv
            }
        }
        val summary = lastDaly0x90 ?: return
        val cells = dalyCellFrames.toSortedMap().values.flatten()
        _telemetry.value = BatteryTelemetry(
            deviceName = name,
            address = address,
            protocol = BmsProtocolType.DALY,
            packVoltageV = summary.packVoltageV,
            currentA = summary.currentA,
            socPercent = summary.socPercent.toInt().coerceIn(0, 100),
            cycles = 0,
            temperaturesC = emptyList(),
            cellVoltagesMv = cells,
            protectionFlagsRaw = 0,
            protectionDescriptions = emptyList(),
            rawFramesHex = recentFramesHex.toList(),
            updatedAtEpochMs = System.currentTimeMillis()
        )
    }

    private fun recordFrameHex(hex: String) {
        recentFramesHex.addFirst(hex)
        while (recentFramesHex.size > 6) {
            recentFramesHex.removeLast()
        }
    }

    @SuppressLint("MissingPermission")
    private fun writeBytesCompat(
        gatt: BluetoothGatt,
        characteristic: BluetoothGattCharacteristic,
        payload: ByteArray
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeCharacteristic(characteristic, payload, BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE)
        } else {
            @Suppress("DEPRECATION")
            characteristic.value = payload
            @Suppress("DEPRECATION")
            gatt.writeCharacteristic(characteristic)
        }
    }

    @SuppressLint("MissingPermission")
    private fun writeDescriptorCompat(
        gatt: BluetoothGatt,
        descriptor: BluetoothGattDescriptor,
        value: ByteArray
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeDescriptor(descriptor, value)
        } else {
            @Suppress("DEPRECATION")
            descriptor.value = value
            @Suppress("DEPRECATION")
            gatt.writeDescriptor(descriptor)
        }
    }

    fun startSimulatedBattery(protocol: BmsProtocolType = BmsProtocolType.JBD) {
        disconnectInternal()
        stopSimulation()
        val chosen = if (protocol == BmsProtocolType.UNKNOWN) BmsProtocolType.JBD else protocol
        _connectionState.value = BleConnectionState.CONNECTED
        _statusMessage.value = "Simulator active (${chosen.displayName})"
        simJob = scope.launch {
            var tick = 0
            while (isActive) {
                tick++
                val cells = if (chosen == BmsProtocolType.DALY) {
                    listOf(3318, 3321, 3319, 3322, 3320, 3317, 3323, 3320)
                } else {
                    listOf(3324 + (tick % 3), 3326, 3323, 3325)
                }
                val packV = cells.sum() / 1000.0
                _telemetry.value = BatteryTelemetry(
                    deviceName = if (chosen == BmsProtocolType.DALY) "DL-MAXXLION-24V100" else "MAXXLION_12V100Ah",
                    address = "SIM:EC:4B:12:88:01",
                    protocol = chosen,
                    packVoltageV = packV,
                    currentA = if (tick % 2 == 0) 14.6 else 14.2,
                    socPercent = 88,
                    cycles = 42,
                    temperaturesC = listOf(29.4, 30.1),
                    cellVoltagesMv = cells,
                    protectionFlagsRaw = 0,
                    protectionDescriptions = emptyList(),
                    rawFramesHex = listOf(
                        if (chosen == BmsProtocolType.JBD) "DD 03 00 1B ... 77" else "A5 01 90 08 ... CRC"
                    ),
                    updatedAtEpochMs = System.currentTimeMillis(),
                    isSimulated = true
                )
                delay(2000)
            }
        }
    }

    fun stopSimulation() {
        simJob?.cancel()
        simJob = null
    }

    fun cleanup() {
        stopSimulation()
        stopScanInternal()
        disconnectInternal()
    }
}
