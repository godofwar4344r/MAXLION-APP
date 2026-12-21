package com.shreemadhav.maxxlion.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shreemadhav.maxxlion.MaxxlionApp
import com.shreemadhav.maxxlion.core.ble.BleConnectionState
import com.shreemadhav.maxxlion.core.model.BatteryTelemetry
import com.shreemadhav.maxxlion.core.model.BmsProtocolType
import com.shreemadhav.maxxlion.core.model.DiscoveredBmsDevice
import com.shreemadhav.maxxlion.core.model.InverterParser
import com.shreemadhav.maxxlion.core.model.InverterTelemetry
import com.shreemadhav.maxxlion.core.model.InverterVersionInfo
import com.shreemadhav.maxxlion.core.model.QueuedTelemetryRecord
import com.shreemadhav.maxxlion.core.model.SyncQueueSummary
import com.shreemadhav.maxxlion.core.network.InverterSimulator
import com.shreemadhav.maxxlion.core.network.WifiRouteState
import com.shreemadhav.maxxlion.core.sync.AppSettingsStore
import com.shreemadhav.maxxlion.core.sync.CloudSyncWorker
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

data class InverterUiState(
    val gatewayUrl: String = AppSettingsStore.DEFAULT_INVERTER_URL,
    val ssidPrefix: String = AppSettingsStore.DEFAULT_SSID_PREFIX,
    val isPollingEnabled: Boolean = true,
    val isSimulatorMode: Boolean = false,
    val simulatorFaultInjected: Boolean = false,
    val isConnected: Boolean = false,
    val lastHttpStatus: Int? = null,
    val lastLatencyMs: Long? = null,
    val boundViaWifiNetwork: Boolean = false,
    val pollSuccessCount: Int = 0,
    val pollErrorCount: Int = 0,
    val lastError: String? = null,
    val telemetry: InverterTelemetry? = null,
    val versionInfo: InverterVersionInfo? = null,
    val actionBannerMessage: String? = null,
    val isActionBusy: Boolean = false
)

data class CloudSyncUiState(
    val cloudBaseUrl: String = AppSettingsStore.DEFAULT_CLOUD_URL,
    val gpsCity: String = AppSettingsStore.DEFAULT_CITY,
    val hasValidatedInternet: Boolean = false,
    val summary: SyncQueueSummary = SyncQueueSummary(),
    val recentRecords: List<QueuedTelemetryRecord> = emptyList(),
    val isSyncingNow: Boolean = false,
    val lastSyncMessage: String? = null
)

data class AccountUiState(
    val ownerName: String = "",
    val ownerPhone: String = "",
    val ownerEmail: String = "",
    val city: String = AppSettingsStore.DEFAULT_CITY,
    val technicianMode: Boolean = true,
    val registeredDevices: List<String> = emptyList(),
    val pairedUnitId: String = "",
    val isSignedIn: Boolean = false,
    val isDeviceStepDone: Boolean = false,
    val isAuthBusy: Boolean = false,
    val authError: String? = null,
    val statusBanner: String? = null
)

class MaxxlionViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as MaxxlionApp
    private val networkBinder = app.networkBinder
    private val apiClient = app.inverterApiClient
    private val bleManager = app.bleBmsManager
    private val queueStore = app.queueStore
    private val cloudClient = app.cloudSyncClient

    val wifiRouteState: StateFlow<WifiRouteState> = networkBinder.wifiRouteState
    val bleConnectionState: StateFlow<BleConnectionState> = bleManager.connectionState
    val bleStatusMessage: StateFlow<String> = bleManager.statusMessage
    val discoveredBatteries: StateFlow<List<DiscoveredBmsDevice>> = bleManager.discoveredDevices
    val batteryTelemetry: StateFlow<BatteryTelemetry?> = bleManager.telemetry

    private val _inverterState = MutableStateFlow(
        InverterUiState(
            gatewayUrl = AppSettingsStore.getInverterUrl(app),
            ssidPrefix = AppSettingsStore.getSsidPrefix(app)
        )
    )
    val inverterState: StateFlow<InverterUiState> = _inverterState.asStateFlow()

    private val _cloudState = MutableStateFlow(
        CloudSyncUiState(
            cloudBaseUrl = AppSettingsStore.getCloudBaseUrl(app),
            gpsCity = AppSettingsStore.getCity(app),
            hasValidatedInternet = cloudClient.hasValidatedInternet()
        )
    )
    val cloudState: StateFlow<CloudSyncUiState> = _cloudState.asStateFlow()

    private val _accountState = MutableStateFlow(
        AccountUiState(
            ownerName = AppSettingsStore.getOwnerName(app),
            ownerPhone = AppSettingsStore.getOwnerPhone(app),
            ownerEmail = AppSettingsStore.getOwnerEmail(app),
            city = AppSettingsStore.getCity(app),
            technicianMode = AppSettingsStore.isTechnicianMode(app),
            registeredDevices = AppSettingsStore.getRegisteredDevices(app),
            pairedUnitId = AppSettingsStore.getPairedUnitId(app),
            isSignedIn = AppSettingsStore.isSignedIn(app),
            isDeviceStepDone = AppSettingsStore.isDeviceStepDone(app)
        )
    )
    val accountState: StateFlow<AccountUiState> = _accountState.asStateFlow()

    private var pollingJob: Job? = null
    private var lastLoggedFaultSignature: String? = null
    private var lastAutoSnapshotMs: Long = 0L

    init {
        startInverterPollingLoop()
        refreshCloudQueueState()
    }

    private fun startInverterPollingLoop() {
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            while (isActive) {
                val state = _inverterState.value
                if (state.isPollingEnabled) {
                    try {
                        pollOnce(state)
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (t: Throwable) {
                        _inverterState.update {
                            if (it.isSimulatorMode != state.isSimulatorMode) it
                            else it.copy(
                                isConnected = false,
                                pollErrorCount = it.pollErrorCount + 1,
                                lastError = friendlyConnectionMessage(t, state.gatewayUrl)
                            )
                        }
                    }
                }
                delay(2000L)
            }
        }
    }

    private suspend fun pollOnce(state: InverterUiState) {
        if (state.isSimulatorMode) {
            val start = System.currentTimeMillis()
            val raw = InverterSimulator.nextParamsJson(state.simulatorFaultInjected)
            val parsed = InverterParser.parseCurrentParams(
                rawJson = raw,
                fetchedAtEpochMs = start,
                latencyMs = 4L,
                isSimulated = true
            )
            val ver = state.versionInfo ?: InverterParser.parseVersion(InverterSimulator.readSimulatedVersion())
            _inverterState.update {
                if (!it.isSimulatorMode) it
                else it.copy(
                    isConnected = true,
                    lastHttpStatus = 200,
                    lastLatencyMs = 4L,
                    boundViaWifiNetwork = false,
                    pollSuccessCount = it.pollSuccessCount + 1,
                    lastError = null,
                    telemetry = parsed,
                    versionInfo = ver
                )
            }
            maybeEnqueueFaultOrSnapshot(parsed, isSimulated = true)
            return
        }

        val res = apiClient.getCurrentParams(state.gatewayUrl)
        if (_inverterState.value.isSimulatorMode) return

        res.onSuccess { resp ->
            val parsedResult = runCatching {
                InverterParser.parseCurrentParams(
                    rawJson = resp.body,
                    fetchedAtEpochMs = System.currentTimeMillis(),
                    latencyMs = resp.latencyMs,
                    isSimulated = false
                )
            }
            parsedResult.onSuccess { parsed ->
                _inverterState.update {
                    if (it.isSimulatorMode) it
                    else it.copy(
                        isConnected = true,
                        lastHttpStatus = resp.statusCode,
                        lastLatencyMs = resp.latencyMs,
                        boundViaWifiNetwork = resp.boundViaWifiNetwork,
                        pollSuccessCount = it.pollSuccessCount + 1,
                        lastError = null,
                        telemetry = parsed
                    )
                }
                parsed.espName?.takeIf { it.isNotBlank() }?.let { serial ->
                    val updated = AppSettingsStore.addRegisteredDevice(app, serial)
                    _accountState.update { it.copy(registeredDevices = updated) }
                }
                if (_inverterState.value.versionInfo == null && !_inverterState.value.isSimulatorMode) {
                    fetchVersionInternal(state.gatewayUrl, silent = true)
                }
                maybeEnqueueFaultOrSnapshot(parsed, isSimulated = false)
            }.onFailure { parseErr ->
                _inverterState.update {
                    if (it.isSimulatorMode) it
                    else it.copy(
                        isConnected = false,
                        lastHttpStatus = resp.statusCode,
                        lastLatencyMs = resp.latencyMs,
                        boundViaWifiNetwork = resp.boundViaWifiNetwork,
                        pollErrorCount = it.pollErrorCount + 1,
                        lastError = "Unexpected inverter response (${parseErr.message?.take(80) ?: "parse error"})"
                    )
                }
            }
        }.onFailure { err ->
            _inverterState.update {
                if (it.isSimulatorMode) it
                else it.copy(
                    isConnected = false,
                    pollErrorCount = it.pollErrorCount + 1,
                    lastError = friendlyConnectionMessage(err, state.gatewayUrl)
                )
            }
        }
    }

    private fun friendlyConnectionMessage(err: Throwable, gatewayUrl: String): String {
        val msg = err.message.orEmpty().lowercase()
        val isConnectivityMiss = err is ConnectException ||
            err is SocketTimeoutException ||
            err is UnknownHostException ||
            err is NoRouteToHostException ||
            msg.contains("connect") ||
            msg.contains("timeout") ||
            msg.contains("unreachable") ||
            msg.contains("network") ||
            msg.contains("refused")
        return if (isConnectivityMiss) {
            "Waiting for MAXXLION Wi-Fi ($gatewayUrl). Connect to inverter Wi-Fi or tap Try Live Demo."
        } else {
            err.message?.take(140) ?: "Unable to reach $gatewayUrl"
        }
    }

    private suspend fun maybeEnqueueFaultOrSnapshot(telemetry: InverterTelemetry, isSimulated: Boolean) {
        if (isSimulated) return
        val faultSig = "${telemetry.errorCode}:${telemetry.err2dcCode}:${telemetry.err3pvCode}"
        val now = System.currentTimeMillis()
        val isNewFault = telemetry.hasFault && faultSig != lastLoggedFaultSignature
        val periodicDue = now - lastAutoSnapshotMs >= 60_000L

        if (isNewFault || periodicDue) {
            if (isNewFault) lastLoggedFaultSignature = faultSig
            if (!telemetry.hasFault) lastLoggedFaultSignature = null
            lastAutoSnapshotMs = now

            val serial = telemetry.espName
                ?.takeIf { it.isNotBlank() }
                ?: wifiRouteState.value.ssid
                ?: "PAB500W3V2M_LOCAL"
            val city = _cloudState.value.gpsCity
            withContext(Dispatchers.IO) {
                queueStore.enqueue(
                    deviceSerial = serial,
                    modelType = "Inverter",
                    gpsCity = city,
                    rawPayloadJson = telemetry.rawJson,
                    isFault = telemetry.hasFault
                )
            }
            CloudSyncWorker.scheduleWhenOnline(app, _cloudState.value.cloudBaseUrl)
            refreshCloudQueueState()
        }
    }

    fun togglePolling(enabled: Boolean) {
        _inverterState.update { it.copy(isPollingEnabled = enabled) }
    }

    fun toggleSimulatorMode(enabled: Boolean) {
        if (enabled) {
            val now = System.currentTimeMillis()
            val fault = _inverterState.value.simulatorFaultInjected
            val initialTelemetry = runCatching {
                InverterParser.parseCurrentParams(
                    rawJson = InverterSimulator.nextParamsJson(fault),
                    fetchedAtEpochMs = now,
                    latencyMs = 4L,
                    isSimulated = true
                )
            }.getOrNull()
            val simVersion = InverterParser.parseVersion(InverterSimulator.readSimulatedVersion())
            _inverterState.update {
                it.copy(
                    isSimulatorMode = true,
                    isPollingEnabled = true,
                    isConnected = initialTelemetry != null,
                    lastHttpStatus = if (initialTelemetry != null) 200 else null,
                    lastLatencyMs = if (initialTelemetry != null) 4L else null,
                    boundViaWifiNetwork = false,
                    pollSuccessCount = if (initialTelemetry != null) it.pollSuccessCount + 1 else it.pollSuccessCount,
                    lastError = null,
                    telemetry = initialTelemetry ?: it.telemetry,
                    versionInfo = simVersion,
                    actionBannerMessage = "Live Demo Mode active — previewing simulated MAXXLION telemetry"
                )
            }
            if (initialTelemetry == null) {
                viewModelScope.launch { pollOnce(_inverterState.value) }
            }
        } else {
            _inverterState.update {
                it.copy(
                    isSimulatorMode = false,
                    isConnected = false,
                    lastError = null,
                    telemetry = if (it.telemetry?.isSimulated == true) null else it.telemetry,
                    versionInfo = null,
                    actionBannerMessage = "Live Hardware mode active (${it.gatewayUrl})"
                )
            }
            viewModelScope.launch { pollOnce(_inverterState.value) }
        }
    }

    fun toggleSimulatorFault(injectFault: Boolean) {
        _inverterState.update { it.copy(simulatorFaultInjected = injectFault) }
        if (_inverterState.value.isSimulatorMode) {
            viewModelScope.launch { pollOnce(_inverterState.value) }
        }
    }

    fun updateGatewayUrl(newUrl: String) {
        AppSettingsStore.setInverterUrl(app, newUrl)
        _inverterState.update { it.copy(gatewayUrl = newUrl.trim(), versionInfo = null) }
    }

    fun updateSsidPrefix(prefix: String) {
        AppSettingsStore.setSsidPrefix(app, prefix)
        _inverterState.update { it.copy(ssidPrefix = prefix.trim()) }
    }

    fun connectToSoftAp(prefixOverride: String? = null) {
        val prefix = prefixOverride ?: _inverterState.value.ssidPrefix
        networkBinder.requestSoftApConnection(prefix, "12345678")
    }

    fun openWifiSettings() {
        networkBinder.openSystemWifiSettings()
    }

    fun refreshWifiBinding() {
        networkBinder.refreshCurrentWifiSnapshot()
    }

    fun pollImmediately() {
        viewModelScope.launch { pollOnce(_inverterState.value) }
    }

    fun readFirmwareVersion() {
        viewModelScope.launch {
            _inverterState.update { it.copy(isActionBusy = true, actionBannerMessage = null) }
            if (_inverterState.value.isSimulatorMode) {
                val info = InverterParser.parseVersion(InverterSimulator.readSimulatedVersion())
                _inverterState.update {
                    it.copy(
                        isActionBusy = false,
                        versionInfo = info,
                        actionBannerMessage = "Read simulated 40-byte version"
                    )
                }
                return@launch
            }
            fetchVersionInternal(_inverterState.value.gatewayUrl, silent = false)
            _inverterState.update { it.copy(isActionBusy = false) }
        }
    }

    private suspend fun fetchVersionInternal(baseUrl: String, silent: Boolean) {
        apiClient.readVersion(baseUrl).onSuccess { resp ->
            if (_inverterState.value.isSimulatorMode) return
            val parsed = InverterParser.parseVersion(resp.body)
            _inverterState.update {
                it.copy(
                    versionInfo = parsed,
                    actionBannerMessage = if (silent) it.actionBannerMessage
                    else "Firmware read (${parsed.byteLength} bytes)"
                )
            }
        }.onFailure { err ->
            if (_inverterState.value.isSimulatorMode || silent) return
            _inverterState.update {
                it.copy(actionBannerMessage = "Version read failed: ${err.message}")
            }
        }
    }

    fun setLowSocShutdown(socPercent: Int) {
        viewModelScope.launch {
            _inverterState.update { it.copy(isActionBusy = true, actionBannerMessage = null) }
            if (_inverterState.value.isSimulatorMode) {
                InverterSimulator.setSimulatedLowSoc(socPercent)
                _inverterState.update {
                    it.copy(
                        isActionBusy = false,
                        actionBannerMessage = "Simulator Low-SOC threshold set to $socPercent%"
                    )
                }
                pollOnce(_inverterState.value)
                return@launch
            }
            apiClient.setLowSocThreshold(_inverterState.value.gatewayUrl, socPercent).onSuccess { resp ->
                _inverterState.update {
                    it.copy(
                        isActionBusy = false,
                        actionBannerMessage = "Low-SOC shutdown updated to ${"%02d".format(socPercent)}% (HTTP ${resp.statusCode})"
                    )
                }
            }.onFailure { err ->
                _inverterState.update {
                    it.copy(
                        isActionBusy = false,
                        actionBannerMessage = "POST /soc_set failed: ${err.message}"
                    )
                }
            }
        }
    }

    fun setControllerChannel(channelHex: Char) {
        viewModelScope.launch {
            val cleanHex = channelHex.uppercaseChar()
            _inverterState.update { it.copy(isActionBusy = true, actionBannerMessage = null) }
            if (_inverterState.value.isSimulatorMode) {
                _inverterState.update {
                    it.copy(
                        isActionBusy = false,
                        actionBannerMessage = "Simulator controller channel set to $cleanHex"
                    )
                }
                return@launch
            }
            apiClient.setControllerChannel(_inverterState.value.gatewayUrl, cleanHex).onSuccess { resp ->
                _inverterState.update {
                    it.copy(
                        isActionBusy = false,
                        actionBannerMessage = "Controller channel '$cleanHex' sent (HTTP ${resp.statusCode})"
                    )
                }
            }.onFailure { err ->
                _inverterState.update {
                    it.copy(
                        isActionBusy = false,
                        actionBannerMessage = "POST /channel_set failed: ${err.message}"
                    )
                }
            }
        }
    }

    fun restoreFactoryDefaults() {
        viewModelScope.launch {
            _inverterState.update { it.copy(isActionBusy = true, actionBannerMessage = null) }
            if (_inverterState.value.isSimulatorMode) {
                InverterSimulator.restoreSimulatedDefaults()
                _inverterState.update {
                    it.copy(
                        isActionBusy = false,
                        actionBannerMessage = "Simulator rear-stage defaults restored"
                    )
                }
                pollOnce(_inverterState.value)
                return@launch
            }
            apiClient.restoreDefaults(_inverterState.value.gatewayUrl).onSuccess { resp ->
                val msg = if (resp.statusCode == 202) {
                    "Factory reset sent to controller (HTTP 202 unconfirmed)"
                } else {
                    "Factory defaults restored (HTTP ${resp.statusCode})"
                }
                _inverterState.update {
                    it.copy(isActionBusy = false, actionBannerMessage = msg)
                }
            }.onFailure { err ->
                _inverterState.update {
                    it.copy(
                        isActionBusy = false,
                        actionBannerMessage = "Restore defaults failed: ${err.message}"
                    )
                }
            }
        }
    }

    fun dismissActionBanner() {
        _inverterState.update { it.copy(actionBannerMessage = null) }
    }

    // BLE Battery Controls
    fun startBleScan() = bleManager.startScan()
    fun stopBleScan() = bleManager.stopScan()
    fun connectBleDevice(device: DiscoveredBmsDevice) {
        if (!device.isSimulated) {
            val updated = AppSettingsStore.addRegisteredDevice(app, device.name)
            _accountState.update { it.copy(registeredDevices = updated) }
        }
        bleManager.connect(device)
    }
    fun disconnectBle() = bleManager.disconnect()
    fun startBleSimulator(protocol: BmsProtocolType) = bleManager.startSimulatedBattery(protocol)

    // Cloudflare Worker Auth Controls (OTP deferred as requested)
    fun signIn(identifier: String, password: String) {
        val cleanId = identifier.trim()
        if (cleanId.isEmpty() || password.isEmpty()) {
            _accountState.update { it.copy(authError = "Enter your phone/email and password.") }
            return
        }
        viewModelScope.launch {
            _accountState.update { it.copy(isAuthBusy = true, authError = null) }
            val cloudUrl = _cloudState.value.cloudBaseUrl
            val res = cloudClient.login(cloudUrl, cleanId, password)
            res.onSuccess { auth ->
                applyAuthResponse(auth)
            }.onFailure { err ->
                _accountState.update {
                    it.copy(
                        isAuthBusy = false,
                        authError = err.message ?: "Sign in failed. Check internet and credentials."
                    )
                }
            }
        }
    }

    fun signUp(phone: String, email: String, password: String) {
        viewModelScope.launch {
            _accountState.update { it.copy(isAuthBusy = true, authError = null) }
            val cloudUrl = _cloudState.value.cloudBaseUrl
            val city = _cloudState.value.gpsCity
            val res = cloudClient.signup(
                baseUrl = cloudUrl,
                phone = phone.trim(),
                email = email.trim(),
                password = password,
                city = city
            )
            res.onSuccess { auth ->
                applyAuthResponse(auth)
            }.onFailure { err ->
                _accountState.update {
                    it.copy(
                        isAuthBusy = false,
                        authError = err.message ?: "Sign up failed. Check internet connection."
                    )
                }
            }
        }
    }

    private fun applyAuthResponse(auth: com.shreemadhav.maxxlion.core.sync.AuthResponseDto) {
        AppSettingsStore.setAuthToken(app, auth.token)
        AppSettingsStore.setOwnerName(app, auth.user.ownerName)
        AppSettingsStore.setOwnerPhone(app, auth.user.phone)
        AppSettingsStore.setOwnerEmail(app, auth.user.email)
        AppSettingsStore.setCity(app, auth.user.city)
        AppSettingsStore.setSignedIn(app, true)
        val devices = AppSettingsStore.replaceRegisteredDevices(app, auth.deviceSerials)
        val hasDevice = devices.isNotEmpty()
        AppSettingsStore.setDeviceStepDone(app, hasDevice)
        if (hasDevice) {
            AppSettingsStore.setPairedUnitId(app, devices.first())
        }
        _accountState.update {
            it.copy(
                ownerName = auth.user.ownerName,
                ownerPhone = auth.user.phone,
                ownerEmail = auth.user.email,
                city = auth.user.city,
                registeredDevices = devices,
                pairedUnitId = devices.firstOrNull().orEmpty(),
                isSignedIn = true,
                isDeviceStepDone = hasDevice,
                isAuthBusy = false,
                authError = null
            )
        }
        _cloudState.update { it.copy(gpsCity = auth.user.city) }
        if (hasDevice && !_inverterState.value.isConnected && !_inverterState.value.isSimulatorMode) {
            toggleSimulatorMode(true)
        }
    }

    fun pairDeviceFromScanOrManual(unitId: String) {
        val cleanUnit = unitId.trim()
        if (cleanUnit.length < 4) {
            _accountState.update { it.copy(authError = "Enter a valid unit ID.") }
            return
        }
        viewModelScope.launch {
            _accountState.update { it.copy(isAuthBusy = true, authError = null) }
            val token = AppSettingsStore.getAuthToken(app)
            val cloudUrl = _cloudState.value.cloudBaseUrl
            val updatedDevices = if (token.isNotBlank()) {
                cloudClient.pairDevice(cloudUrl, token, cleanUnit).getOrElse { err ->
                    _accountState.update { it.copy(authError = err.message) }
                    AppSettingsStore.addRegisteredDevice(app, cleanUnit)
                }
            } else {
                AppSettingsStore.addRegisteredDevice(app, cleanUnit)
            }
            AppSettingsStore.replaceRegisteredDevices(app, updatedDevices)
            AppSettingsStore.setPairedUnitId(app, cleanUnit)
            AppSettingsStore.setDeviceStepDone(app, true)
            _accountState.update {
                it.copy(
                    pairedUnitId = cleanUnit,
                    registeredDevices = updatedDevices,
                    isDeviceStepDone = true,
                    isAuthBusy = false,
                    statusBanner = "Linked unit $cleanUnit"
                )
            }
            if (!_inverterState.value.isConnected && !_inverterState.value.isSimulatorMode) {
                toggleSimulatorMode(true)
            }
        }
    }

    fun completeWifiConnectStep() {
        connectToSoftAp("PAB500W3V2M_")
        AppSettingsStore.setDeviceStepDone(app, true)
        _accountState.update { it.copy(isDeviceStepDone = true, isAuthBusy = false, authError = null) }
    }

    fun completeQrAccountSetup(unitId: String, mobile: String, email: String, password: String) {
        signUp(mobile, email, password)
        pairDeviceFromScanOrManual(unitId)
    }

    fun signOut() {
        AppSettingsStore.setSignedIn(app, false)
        AppSettingsStore.setAuthToken(app, "")
        AppSettingsStore.setDeviceStepDone(app, false)
        _accountState.update {
            it.copy(
                isSignedIn = false,
                isDeviceStepDone = false,
                isAuthBusy = false,
                authError = null
            )
        }
    }

    fun clearAuthError() {
        _accountState.update { it.copy(authError = null) }
    }

    fun saveAccountProfile(name: String, phone: String, city: String) {
        AppSettingsStore.setOwnerName(app, name)
        AppSettingsStore.setOwnerPhone(app, phone)
        AppSettingsStore.setCity(app, city)
        _accountState.update {
            it.copy(
                ownerName = name.trim(),
                ownerPhone = phone.trim(),
                city = city.trim(),
                statusBanner = "Profile saved"
            )
        }
        _cloudState.update { it.copy(gpsCity = city.trim()) }
        val token = AppSettingsStore.getAuthToken(app)
        if (token.isNotBlank()) {
            viewModelScope.launch {
                cloudClient.updateProfile(_cloudState.value.cloudBaseUrl, token, name.trim(), city.trim())
            }
        }
    }

    fun toggleTechnicianMode(enabled: Boolean) {
        AppSettingsStore.setTechnicianMode(app, enabled)
        _accountState.update {
            it.copy(
                technicianMode = enabled,
                statusBanner = if (enabled) "Technician Diagnostics enabled" else "Customer Mode enabled"
            )
        }
    }

    fun registerSerialManually(serial: String) {
        val updated = AppSettingsStore.addRegisteredDevice(app, serial)
        _accountState.update {
            it.copy(
                registeredDevices = updated,
                statusBanner = if (serial.isNotBlank()) "Registered ${serial.trim()}" else null
            )
        }
    }

    fun dismissAccountBanner() {
        _accountState.update { it.copy(statusBanner = null) }
    }

    // Cloud Sync Controls
    fun updateCloudConfig(baseUrl: String, city: String) {
        AppSettingsStore.setCloudBaseUrl(app, baseUrl)
        AppSettingsStore.setCity(app, city)
        _cloudState.update {
            it.copy(
                cloudBaseUrl = baseUrl.trim(),
                gpsCity = city.trim(),
                hasValidatedInternet = cloudClient.hasValidatedInternet()
            )
        }
        _accountState.update { it.copy(city = city.trim()) }
    }

    fun enqueueManualSnapshot() {
        viewModelScope.launch {
            val inv = _inverterState.value.telemetry
            val bat = batteryTelemetry.value
            val city = _cloudState.value.gpsCity

            withContext(Dispatchers.IO) {
                if (inv != null) {
                    val serial = inv.espName
                        ?.takeIf { it.isNotBlank() }
                        ?: wifiRouteState.value.ssid
                        ?: "PAB500W3V2M_LOCAL"
                    queueStore.enqueue(
                        deviceSerial = serial,
                        modelType = "Inverter",
                        gpsCity = city,
                        rawPayloadJson = inv.rawJson,
                        isFault = inv.hasFault
                    )
                }
                if (bat != null) {
                    val batJson = JSONObject().apply {
                        put("device_name", bat.deviceName)
                        put("protocol", bat.protocol.name)
                        put("pack_voltage_v", bat.packVoltageV)
                        put("current_a", bat.currentA)
                        put("soc_percent", bat.socPercent)
                        put("cycles", bat.cycles)
                        put("cells_mv", JSONArray(bat.cellVoltagesMv))
                        put("protection_bits", bat.protectionFlagsRaw)
                    }.toString()
                    queueStore.enqueue(
                        deviceSerial = bat.deviceName,
                        modelType = "Battery",
                        gpsCity = city,
                        rawPayloadJson = batJson,
                        isFault = bat.protectionFlagsRaw != 0
                    )
                }
            }

            if (inv == null && bat == null) {
                _cloudState.update { it.copy(lastSyncMessage = "No live Inverter or Battery data yet to snapshot") }
                return@launch
            }
            CloudSyncWorker.scheduleWhenOnline(app, _cloudState.value.cloudBaseUrl)
            refreshCloudQueueState("Snapshot queued for cloud sync")
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            val hasNet = cloudClient.hasValidatedInternet()
            _cloudState.update { it.copy(isSyncingNow = true, hasValidatedInternet = hasNet) }
            val batch = withContext(Dispatchers.IO) { queueStore.getPendingBatch(25) }
            if (batch.isEmpty()) {
                _cloudState.update {
                    it.copy(isSyncingNow = false, lastSyncMessage = "Queue is empty — nothing to sync")
                }
                return@launch
            }
            var synced = 0
            var failed = 0
            var lastErr: String? = null
            val baseUrl = _cloudState.value.cloudBaseUrl
            for (rec in batch) {
                val res = cloudClient.pushTelemetry(baseUrl, rec)
                withContext(Dispatchers.IO) {
                    if (res.isSuccess) {
                        queueStore.markSynced(rec.id)
                        synced++
                    } else {
                        val msg = res.exceptionOrNull()?.message ?: "Request failed"
                        lastErr = msg
                        queueStore.markFailed(rec.id, msg)
                        failed++
                    }
                }
            }
            _cloudState.update { it.copy(isSyncingNow = false) }
            refreshCloudQueueState("Synced $synced, failed $failed" + (lastErr?.let { " ($it)" } ?: ""))
        }
    }

    fun clearSyncedRecords() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { queueStore.clearSynced() }
            refreshCloudQueueState("Cleared synced records")
        }
    }

    fun refreshCloudQueueState(message: String? = null) {
        viewModelScope.launch {
            val (summary, recent) = withContext(Dispatchers.IO) {
                queueStore.getSummary() to queueStore.getRecentRecords(30)
            }
            _cloudState.update {
                it.copy(
                    hasValidatedInternet = cloudClient.hasValidatedInternet(),
                    summary = summary,
                    recentRecords = recent,
                    lastSyncMessage = message ?: it.lastSyncMessage
                )
            }
        }
    }
}
