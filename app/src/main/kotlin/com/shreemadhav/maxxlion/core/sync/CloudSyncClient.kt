package com.shreemadhav.maxxlion.core.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.shreemadhav.maxxlion.core.model.QueuedTelemetryRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class CloudSyncClient(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .writeTimeout(8, TimeUnit.SECONDS)
        .build()

    fun hasValidatedInternet(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        return cm.allNetworks.any { net ->
            val caps = cm.getNetworkCapabilities(net) ?: return@any false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        }
    }

    suspend fun pushTelemetry(baseUrl: String, record: QueuedTelemetryRecord): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                val rawPayloadObj = runCatching { JSONObject(record.rawPayloadJson) }
                    .getOrElse { JSONObject().put("raw", record.rawPayloadJson) }

                val envelope = JSONObject().apply {
                    put("device_serial", record.deviceSerial)
                    put("model_type", record.modelType)
                    if (!record.gpsCity.isNullOrBlank()) {
                        put("gps_city", record.gpsCity)
                    }
                    put("timestamp", record.timestampIso)
                    put("raw_payload", rawPayloadObj)
                }

                val url = "${baseUrl.trimEnd('/')}/api/v1/telemetry/sync"
                val body = envelope.toString()
                    .toRequestBody("application/json; charset=utf-8".toMediaType())

                val request = Request.Builder()
                    .url(url)
                    .post(body)
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IOException("HTTP ${response.code}")
                    }
                    response.code
                }
            }
        }
}
