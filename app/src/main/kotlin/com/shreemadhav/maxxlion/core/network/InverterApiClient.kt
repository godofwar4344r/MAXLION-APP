package com.shreemadhav.maxxlion.core.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

data class HttpRawResponse(
    val statusCode: Int,
    val body: String,
    val latencyMs: Long,
    val boundViaWifiNetwork: Boolean,
    val networkHandleId: Long?
)

class InverterApiClient(
    private val networkBinder: SoftApNetworkBinder
) {
    @Volatile
    private var cachedHandleId: Long? = null

    @Volatile
    private var cachedClient: OkHttpClient? = null

    @Volatile
    private var cachedBoundFlag: Boolean = false

    private fun getClient(): Triple<OkHttpClient, Boolean, Long?> {
        val currentHandle = networkBinder.currentWifiNetworkHandle()
        val existing = cachedClient
        if (existing != null && cachedHandleId == currentHandle) {
            return Triple(existing, cachedBoundFlag, currentHandle)
        }
        val (client, isBound) = networkBinder.buildInverterHttpClient()
        cachedHandleId = currentHandle
        cachedClient = client
        cachedBoundFlag = isBound
        return Triple(client, isBound, currentHandle)
    }

    suspend fun getCurrentParams(baseUrl: String): Result<HttpRawResponse> = executeGet(
        url = "${baseUrl.trimEnd('/')}/get_current_params"
    )

    suspend fun readVersion(baseUrl: String): Result<HttpRawResponse> = executeGet(
        url = "${baseUrl.trimEnd('/')}/read_version"
    )

    /**
     * Sets Low-SOC shutdown threshold (%) via POST /soc_set.
     * Spec requires two ASCII decimal digits (e.g., "05" or "20") with form-urlencoded header.
     */
    suspend fun setLowSocThreshold(baseUrl: String, socPercent: Int): Result<HttpRawResponse> =
        withContext(Dispatchers.IO) {
            val clamped = socPercent.coerceIn(0, 100)
            val payload = if (clamped < 100) "%02d".format(clamped) else "100"
            val url = "${baseUrl.trimEnd('/')}/soc_set"
            val body = payload.toRequestBody("application/x-www-form-urlencoded".toMediaType())
            executePost(url, body)
        }

    /**
     * Sets controller channel via POST /channel_set using one ASCII hex character (0..F).
     */
    suspend fun setControllerChannel(baseUrl: String, channelHex: Char): Result<HttpRawResponse> =
        withContext(Dispatchers.IO) {
            val upper = channelHex.uppercaseChar()
            require(upper in '0'..'9' || upper in 'A'..'F') {
                "Channel must be a single hex character (0-9, A-F)"
            }
            val url = "${baseUrl.trimEnd('/')}/channel_set"
            val body = upper.toString()
                .toRequestBody("application/x-www-form-urlencoded".toMediaType())
            executePost(url, body)
        }

    suspend fun restoreDefaults(baseUrl: String): Result<HttpRawResponse> =
        withContext(Dispatchers.IO) {
            val url = "${baseUrl.trimEnd('/')}/restore_defaults"
            val body = ByteArray(0).toRequestBody(null)
            executePost(url, body)
        }

    private suspend fun executeGet(url: String): Result<HttpRawResponse> = withContext(Dispatchers.IO) {
        val (client, isBound, handle) = getClient()
        val request = Request.Builder().url(url).get().build()
        executeRequest(client, request, isBound, handle)
    }

    private fun executePost(
        url: String,
        body: okhttp3.RequestBody
    ): Result<HttpRawResponse> {
        val (client, isBound, handle) = getClient()
        val request = Request.Builder().url(url).post(body).build()
        return executeRequest(client, request, isBound, handle)
    }

    private fun executeRequest(
        client: OkHttpClient,
        request: Request,
        isBound: Boolean,
        handle: Long?
    ): Result<HttpRawResponse> = runCatching {
        val startNs = System.nanoTime()
        client.newCall(request).execute().use { response ->
            val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
            val text = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val hint = when (response.code) {
                    409 -> "Device busy (HTTP 409) — wait 2s and retry"
                    500 -> "Inverter controller timeout/failure (HTTP 500)"
                    else -> "HTTP ${response.code}: ${text.take(120)}"
                }
                throw IOException(hint)
            }
            HttpRawResponse(
                statusCode = response.code,
                body = text,
                latencyMs = elapsedMs,
                boundViaWifiNetwork = isBound,
                networkHandleId = handle
            )
        }
    }
}
