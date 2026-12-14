package com.shreemadhav.maxxlion.core.network

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.net.wifi.WifiNetworkSpecifier
import android.os.Build
import android.os.PatternMatcher
import android.provider.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.Dns
import okhttp3.OkHttpClient
import java.net.InetAddress
import java.util.concurrent.TimeUnit

data class WifiRouteState(
    val isWifiConnected: Boolean = false,
    val isBoundToWifiNetwork: Boolean = false,
    val isOfflineSoftApLikely: Boolean = false,
    val ssid: String? = null,
    val hasInternetOnWifi: Boolean = false,
    val specifierStatus: String? = null,
    val networkHandleId: Long? = null
)

class SoftApNetworkBinder(private val context: Context) {

    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val wifiManager =
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager

    private val _wifiRouteState = MutableStateFlow(WifiRouteState())
    val wifiRouteState: StateFlow<WifiRouteState> = _wifiRouteState.asStateFlow()

    @Volatile
    private var activeWifiNetwork: Network? = null

    @Volatile
    private var specifierNetwork: Network? = null

    private var specifierCallback: ConnectivityManager.NetworkCallback? = null

    private val passiveWifiCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            if (specifierNetwork == null) {
                activeWifiNetwork = network
                updateRouteState(network, connectivityManager.getNetworkCapabilities(network))
            }
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            if (specifierNetwork == null || specifierNetwork == network) {
                activeWifiNetwork = network
                updateRouteState(network, networkCapabilities)
            }
        }

        override fun onLost(network: Network) {
            if (activeWifiNetwork == network && specifierNetwork == null) {
                activeWifiNetwork = null
                _wifiRouteState.value = WifiRouteState(
                    specifierStatus = _wifiRouteState.value.specifierStatus
                )
            }
        }
    }

    init {
        registerPassiveWifiMonitor()
    }

    private fun registerPassiveWifiMonitor() {
        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .build()
        runCatching {
            connectivityManager.registerNetworkCallback(request, passiveWifiCallback)
        }
        refreshCurrentWifiSnapshot()
    }

    fun refreshCurrentWifiSnapshot() {
        val networks = connectivityManager.allNetworks
        val target = specifierNetwork ?: networks.firstOrNull { net ->
            connectivityManager.getNetworkCapabilities(net)
                ?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        }
        if (target != null) {
            activeWifiNetwork = target
            updateRouteState(target, connectivityManager.getNetworkCapabilities(target))
        }
    }

    private fun updateRouteState(network: Network, caps: NetworkCapabilities?) {
        val hasInternet = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        val ssidFromTransport = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            (caps?.transportInfo as? WifiInfo)?.ssid?.cleanSsid()
        } else {
            null
        }
        @Suppress("DEPRECATION")
        val fallbackSsid = runCatching { wifiManager.connectionInfo?.ssid?.cleanSsid() }.getOrNull()
        val resolvedSsid = ssidFromTransport ?: fallbackSsid

        _wifiRouteState.value = _wifiRouteState.value.copy(
            isWifiConnected = true,
            isBoundToWifiNetwork = true,
            isOfflineSoftApLikely = !hasInternet,
            ssid = resolvedSsid,
            hasInternetOnWifi = hasInternet,
            networkHandleId = network.networkHandle
        )
    }

    /**
     * Requests an Android 10+ local-only Wi-Fi SoftAP connection matching [ssidPrefix]
     * (e.g., "PAB500W3V2M_" or "MAXXLION_") without dropping cellular data for cloud sync.
     */
    fun requestSoftApConnection(ssidPrefix: String, passphrase: String = "12345678") {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            openSystemWifiSettings()
            _wifiRouteState.value = _wifiRouteState.value.copy(
                specifierStatus = "Opened Wi-Fi settings (Android 8/9: connect to $ssidPrefix* manually)"
            )
            return
        }

        releaseSpecifierConnection()
        _wifiRouteState.value = _wifiRouteState.value.copy(
            specifierStatus = "Requesting SoftAP '$ssidPrefix*'..."
        )

        val specifier = WifiNetworkSpecifier.Builder()
            .setSsidPattern(PatternMatcher(ssidPrefix, PatternMatcher.PATTERN_PREFIX))
            .setWpa2Passphrase(passphrase)
            .build()

        val request = NetworkRequest.Builder()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .removeCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .setNetworkSpecifier(specifier)
            .build()

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                specifierNetwork = network
                activeWifiNetwork = network
                _wifiRouteState.value = _wifiRouteState.value.copy(
                    isWifiConnected = true,
                    isBoundToWifiNetwork = true,
                    isOfflineSoftApLikely = true,
                    specifierStatus = "Bound to SoftAP ($ssidPrefix*)",
                    networkHandleId = network.networkHandle
                )
                updateRouteState(network, connectivityManager.getNetworkCapabilities(network))
            }

            override fun onUnavailable() {
                specifierNetwork = null
                _wifiRouteState.value = _wifiRouteState.value.copy(
                    specifierStatus = "SoftAP prompt cancelled or '$ssidPrefix*' not in range"
                )
            }

            override fun onLost(network: Network) {
                if (specifierNetwork == network) {
                    specifierNetwork = null
                    activeWifiNetwork = null
                    _wifiRouteState.value = _wifiRouteState.value.copy(
                        isWifiConnected = false,
                        isBoundToWifiNetwork = false,
                        specifierStatus = "SoftAP disconnected"
                    )
                }
            }
        }
        specifierCallback = callback
        runCatching {
            connectivityManager.requestNetwork(request, callback, 20_000)
        }.onFailure { err ->
            _wifiRouteState.value = _wifiRouteState.value.copy(
                specifierStatus = "SoftAP request error: ${err.message}"
            )
        }
    }

    fun releaseSpecifierConnection() {
        specifierCallback?.let { cb ->
            runCatching { connectivityManager.unregisterNetworkCallback(cb) }
        }
        specifierCallback = null
        specifierNetwork = null
        refreshCurrentWifiSnapshot()
    }

    fun openSystemWifiSettings() {
        val intent = Intent(Settings.ACTION_WIFI_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    /**
     * Builds an OkHttpClient whose sockets are explicitly pinned to the Wi-Fi Network when present,
     * preventing Android 10+ from routing http://192.168.4.1:8080 over mobile cellular data.
     */
    fun buildInverterHttpClient(): Pair<OkHttpClient, Boolean> {
        val boundNet = specifierNetwork ?: activeWifiNetwork
        val builder = OkHttpClient.Builder()
            .connectTimeout(1800, TimeUnit.MILLISECONDS)
            .readTimeout(1800, TimeUnit.MILLISECONDS)
            .writeTimeout(1800, TimeUnit.MILLISECONDS)
            .retryOnConnectionFailure(false)

        if (boundNet != null) {
            builder.socketFactory(boundNet.socketFactory)
            builder.dns(object : Dns {
                override fun lookup(hostname: String): List<InetAddress> {
                    return boundNet.getAllByName(hostname).toList()
                }
            })
            return builder.build() to true
        }
        return builder.build() to false
    }

    fun currentWifiNetworkHandle(): Long? = (specifierNetwork ?: activeWifiNetwork)?.networkHandle

    fun cleanup() {
        runCatching { connectivityManager.unregisterNetworkCallback(passiveWifiCallback) }
        releaseSpecifierConnection()
    }

    private fun String.cleanSsid(): String? {
        val trimmed = trim().removePrefix("\"").removeSuffix("\"")
        return if (trimmed.isBlank() || trimmed.equals("<unknown ssid>", ignoreCase = true)) null else trimmed
    }
}
