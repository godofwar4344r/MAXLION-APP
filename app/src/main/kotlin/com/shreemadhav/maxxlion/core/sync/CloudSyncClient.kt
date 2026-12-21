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
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

data class AuthUserDto(
    val id: String,
    val phone: String,
    val email: String,
    val ownerName: String,
    val city: String,
    val emailVerified: Boolean = false
)

data class OtpSendResultDto(
    val email: String,
    val delivery: String,
    val testOtp: String?,
    val message: String?
)

data class OtpVerifyResultDto(
    val verified: Boolean,
    val user: AuthUserDto?
)

data class AuthResponseDto(
    val token: String,
    val user: AuthUserDto,
    val deviceSerials: List<String>
)

class CloudSyncClient(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    fun hasValidatedInternet(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        return cm.allNetworks.any { net ->
            val caps = cm.getNetworkCapabilities(net) ?: return@any false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        }
    }

    suspend fun signup(
        baseUrl: String,
        phone: String,
        email: String,
        password: String,
        ownerName: String = "",
        city: String = AppSettingsStore.DEFAULT_CITY,
        deviceSerial: String? = null
    ): Result<AuthResponseDto> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply {
                put("phone", phone)
                put("email", email)
                put("password", password)
                put("owner_name", ownerName)
                put("city", city)
                if (!deviceSerial.isNullOrBlank()) put("device_serial", deviceSerial)
            }
            val req = Request.Builder()
                .url("${baseUrl.trimEnd('/')}/api/v1/auth/signup")
                .post(payload.toString().toRequestBody(jsonMedia))
                .build()
            executeAuthRequest(req)
        }
    }

    suspend fun login(
        baseUrl: String,
        identifier: String,
        password: String
    ): Result<AuthResponseDto> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply {
                put("identifier", identifier)
                put("password", password)
            }
            val req = Request.Builder()
                .url("${baseUrl.trimEnd('/')}/api/v1/auth/login")
                .post(payload.toString().toRequestBody(jsonMedia))
                .build()
            executeAuthRequest(req)
        }
    }

    suspend fun pairDevice(
        baseUrl: String,
        token: String,
        deviceSerial: String,
        modelType: String = "Inverter"
    ): Result<List<String>> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply {
                put("device_serial", deviceSerial)
                put("model_type", modelType)
            }
            val req = Request.Builder()
                .url("${baseUrl.trimEnd('/')}/api/v1/devices/pair")
                .header("Authorization", "Bearer $token")
                .post(payload.toString().toRequestBody(jsonMedia))
                .build()
            client.newCall(req).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                val obj = runCatching { JSONObject(text) }.getOrElse { JSONObject() }
                if (!resp.isSuccessful) {
                    throw IOException(obj.optString("error").ifBlank { "HTTP ${resp.code}" })
                }
                parseDeviceSerials(obj.optJSONArray("devices"))
            }
        }
    }

    suspend fun sendEmailOtp(
        baseUrl: String,
        email: String,
        token: String
    ): Result<OtpSendResultDto> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().put("email", email)
            val reqBuilder = Request.Builder()
                .url("${baseUrl.trimEnd('/')}/api/v1/auth/otp/send")
                .post(payload.toString().toRequestBody(jsonMedia))
            if (token.isNotBlank()) reqBuilder.header("Authorization", "Bearer $token")
            client.newCall(reqBuilder.build()).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                val obj = runCatching { JSONObject(text) }.getOrElse { JSONObject() }
                if (!resp.isSuccessful) {
                    throw IOException(obj.optString("error").ifBlank { "HTTP ${resp.code}" })
                }
                OtpSendResultDto(
                    email = obj.optString("email", email),
                    delivery = obj.optString("delivery", "test_mode"),
                    testOtp = obj.optString("test_otp").takeIf { it.isNotBlank() },
                    message = obj.optString("message").takeIf { it.isNotBlank() }
                )
            }
        }
    }

    suspend fun verifyEmailOtp(
        baseUrl: String,
        email: String,
        code: String,
        token: String
    ): Result<OtpVerifyResultDto> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply {
                put("email", email)
                put("code", code)
            }
            val reqBuilder = Request.Builder()
                .url("${baseUrl.trimEnd('/')}/api/v1/auth/otp/verify")
                .post(payload.toString().toRequestBody(jsonMedia))
            if (token.isNotBlank()) reqBuilder.header("Authorization", "Bearer $token")
            client.newCall(reqBuilder.build()).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                val obj = runCatching { JSONObject(text) }.getOrElse { JSONObject() }
                if (!resp.isSuccessful) {
                    throw IOException(obj.optString("error").ifBlank { "HTTP ${resp.code}" })
                }
                val uObj = obj.optJSONObject("user")
                val userDto = uObj?.let {
                    AuthUserDto(
                        id = it.optString("id"),
                        phone = it.optString("phone"),
                        email = it.optString("email"),
                        ownerName = it.optString("owner_name"),
                        city = it.optString("city", AppSettingsStore.DEFAULT_CITY),
                        emailVerified = it.optBoolean("email_verified", true)
                    )
                }
                OtpVerifyResultDto(
                    verified = obj.optBoolean("verified", false),
                    user = userDto
                )
            }
        }
    }

    suspend fun updateProfile(
        baseUrl: String,
        token: String,
        ownerName: String,
        city: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply {
                put("owner_name", ownerName)
                put("city", city)
            }
            val req = Request.Builder()
                .url("${baseUrl.trimEnd('/')}/api/v1/auth/profile")
                .header("Authorization", "Bearer $token")
                .put(payload.toString().toRequestBody(jsonMedia))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val msg = runCatching { JSONObject(resp.body?.string().orEmpty()).optString("error") }.getOrNull()
                    throw IOException(msg?.takeIf { it.isNotBlank() } ?: "HTTP ${resp.code}")
                }
            }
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
                val body = envelope.toString().toRequestBody(jsonMedia)
                val token = AppSettingsStore.getAuthToken(context)

                val reqBuilder = Request.Builder()
                    .url(url)
                    .post(body)
                if (token.isNotBlank()) {
                    reqBuilder.header("Authorization", "Bearer $token")
                }

                client.newCall(reqBuilder.build()).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IOException("HTTP ${response.code}")
                    }
                    response.code
                }
            }
        }

    private fun executeAuthRequest(req: Request): AuthResponseDto {
        client.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            val obj = runCatching { JSONObject(text) }.getOrElse { JSONObject() }
            if (!resp.isSuccessful) {
                throw IOException(obj.optString("error").ifBlank { "Request failed (HTTP ${resp.code})" })
            }
            val token = obj.optString("token")
            val userObj = obj.getJSONObject("user")
            return AuthResponseDto(
                token = token,
                user = AuthUserDto(
                    id = userObj.optString("id"),
                    phone = userObj.optString("phone"),
                    email = userObj.optString("email"),
                    ownerName = userObj.optString("owner_name"),
                    city = userObj.optString("city", AppSettingsStore.DEFAULT_CITY),
                    emailVerified = userObj.optBoolean("email_verified", false)
                ),
                deviceSerials = parseDeviceSerials(obj.optJSONArray("devices"))
            )
        }
    }

    private fun parseDeviceSerials(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val serial = arr.optJSONObject(i)?.optString("device_serial").orEmpty()
                if (serial.isNotBlank()) add(serial)
            }
        }
    }
}
