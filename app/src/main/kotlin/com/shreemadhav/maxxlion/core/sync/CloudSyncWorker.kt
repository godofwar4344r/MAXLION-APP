package com.shreemadhav.maxxlion.core.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit

class CloudSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val baseUrl = inputData.getString(KEY_BASE_URL)
            ?.takeIf { it.isNotBlank() }
            ?: AppSettingsStore.getCloudBaseUrl(applicationContext)

        val queue = TelemetryQueueStore(applicationContext)
        val client = CloudSyncClient(applicationContext)
        val batch = queue.getPendingBatch(limit = 25)
        if (batch.isEmpty()) return Result.success()

        var anyFailure = false
        for (record in batch) {
            val res = client.pushTelemetry(baseUrl, record)
            if (res.isSuccess) {
                queue.markSynced(record.id)
            } else {
                anyFailure = true
                queue.markFailed(record.id, res.exceptionOrNull()?.message ?: "Sync failed")
            }
        }
        return if (anyFailure) Result.retry() else Result.success()
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "maxxlion_cloud_sync"
        private const val KEY_BASE_URL = "base_url"

        fun scheduleWhenOnline(context: Context, baseUrl: String) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = OneTimeWorkRequestBuilder<CloudSyncWorker>()
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
                .setInputData(workDataOf(KEY_BASE_URL to baseUrl))
                .build()

            WorkManager.getInstance(context.applicationContext)
                .enqueueUniqueWork(UNIQUE_WORK_NAME, ExistingWorkPolicy.REPLACE, request)
        }
    }
}

object AppSettingsStore {
    private const val PREFS = "maxxlion_prefs"
    private const val KEY_INVERTER_URL = "inverter_url"
    private const val KEY_CLOUD_URL = "cloud_url"
    private const val KEY_CITY = "gps_city"
    private const val KEY_SSID_PREFIX = "ssid_prefix"
    private const val KEY_OWNER_NAME = "owner_name"
    private const val KEY_OWNER_PHONE = "owner_phone"
    private const val KEY_OWNER_EMAIL = "owner_email"
    private const val KEY_EMAIL_VERIFIED = "email_verified"
    private const val KEY_PASSWORD_HASH = "account_password_hash"
    private const val KEY_AUTH_TOKEN = "auth_jwt_token"
    private const val KEY_IS_SIGNED_IN = "is_signed_in"
    private const val KEY_PAIRED_UNIT_ID = "paired_unit_id"
    private const val KEY_DEVICE_CONNECTED_STEP = "device_connect_done"
    private const val KEY_TECH_MODE = "technician_mode"
    private const val KEY_REGISTERED_DEVICES = "registered_devices"

    const val DEFAULT_INVERTER_URL = "http://192.168.4.1:8080"
    const val DEFAULT_CLOUD_URL = "https://maxxlion-api.maxxlion-power.workers.dev"
    const val DEFAULT_CITY = "Haldwani, Uttarakhand"
    const val DEFAULT_SSID_PREFIX = "PAB500W3V2M_"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun getInverterUrl(context: Context): String =
        prefs(context).getString(KEY_INVERTER_URL, DEFAULT_INVERTER_URL) ?: DEFAULT_INVERTER_URL

    fun setInverterUrl(context: Context, url: String) {
        prefs(context).edit().putString(KEY_INVERTER_URL, url.trim()).apply()
    }

    fun getCloudBaseUrl(context: Context): String =
        prefs(context).getString(KEY_CLOUD_URL, DEFAULT_CLOUD_URL) ?: DEFAULT_CLOUD_URL

    fun setCloudBaseUrl(context: Context, url: String) {
        prefs(context).edit().putString(KEY_CLOUD_URL, url.trim()).apply()
    }

    fun getCity(context: Context): String =
        prefs(context).getString(KEY_CITY, DEFAULT_CITY) ?: DEFAULT_CITY

    fun setCity(context: Context, city: String) {
        prefs(context).edit().putString(KEY_CITY, city.trim()).apply()
    }

    fun getSsidPrefix(context: Context): String =
        prefs(context).getString(KEY_SSID_PREFIX, DEFAULT_SSID_PREFIX) ?: DEFAULT_SSID_PREFIX

    fun setSsidPrefix(context: Context, prefix: String) {
        prefs(context).edit().putString(KEY_SSID_PREFIX, prefix.trim()).apply()
    }

    fun getOwnerName(context: Context): String =
        prefs(context).getString(KEY_OWNER_NAME, "") ?: ""

    fun setOwnerName(context: Context, name: String) {
        prefs(context).edit().putString(KEY_OWNER_NAME, name.trim()).apply()
    }

    fun getOwnerPhone(context: Context): String =
        prefs(context).getString(KEY_OWNER_PHONE, "") ?: ""

    fun setOwnerPhone(context: Context, phone: String) {
        prefs(context).edit().putString(KEY_OWNER_PHONE, phone.trim()).apply()
    }

    fun getOwnerEmail(context: Context): String =
        prefs(context).getString(KEY_OWNER_EMAIL, "") ?: ""

    fun setOwnerEmail(context: Context, email: String) {
        prefs(context).edit().putString(KEY_OWNER_EMAIL, email.trim()).apply()
    }

    fun isEmailVerified(context: Context): Boolean =
        prefs(context).getBoolean(KEY_EMAIL_VERIFIED, false)

    fun setEmailVerified(context: Context, verified: Boolean) {
        prefs(context).edit().putBoolean(KEY_EMAIL_VERIFIED, verified).apply()
    }

    fun getPasswordHash(context: Context): String =
        prefs(context).getString(KEY_PASSWORD_HASH, "") ?: ""

    fun setPasswordHash(context: Context, hash: String) {
        prefs(context).edit().putString(KEY_PASSWORD_HASH, hash).apply()
    }

    fun isSignedIn(context: Context): Boolean =
        prefs(context).getBoolean(KEY_IS_SIGNED_IN, false)

    fun setSignedIn(context: Context, signedIn: Boolean) {
        prefs(context).edit().putBoolean(KEY_IS_SIGNED_IN, signedIn).apply()
    }

    fun getAuthToken(context: Context): String =
        prefs(context).getString(KEY_AUTH_TOKEN, "") ?: ""

    fun setAuthToken(context: Context, token: String) {
        prefs(context).edit().putString(KEY_AUTH_TOKEN, token).apply()
    }

    fun isDeviceStepDone(context: Context): Boolean =
        prefs(context).getBoolean(KEY_DEVICE_CONNECTED_STEP, false)

    fun setDeviceStepDone(context: Context, done: Boolean) {
        prefs(context).edit().putBoolean(KEY_DEVICE_CONNECTED_STEP, done).apply()
    }

    fun replaceRegisteredDevices(context: Context, devices: List<String>): List<String> {
        val clean = devices.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        prefs(context).edit().putString(KEY_REGISTERED_DEVICES, clean.joinToString("|")).apply()
        return clean
    }

    fun getPairedUnitId(context: Context): String =
        prefs(context).getString(KEY_PAIRED_UNIT_ID, "") ?: ""

    fun setPairedUnitId(context: Context, unitId: String) {
        prefs(context).edit().putString(KEY_PAIRED_UNIT_ID, unitId.trim()).apply()
    }

    fun hashPassword(plain: String): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
            .digest(plain.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun isTechnicianMode(context: Context): Boolean =
        prefs(context).getBoolean(KEY_TECH_MODE, true)

    fun setTechnicianMode(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_TECH_MODE, enabled).apply()
    }

    fun getRegisteredDevices(context: Context): List<String> {
        val raw = prefs(context).getString(KEY_REGISTERED_DEVICES, "") ?: ""
        return raw.split('|').map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    }

    fun addRegisteredDevice(context: Context, serial: String): List<String> {
        val clean = serial.trim()
        if (clean.isEmpty()) return getRegisteredDevices(context)
        val updated = (getRegisteredDevices(context) + clean).distinct()
        prefs(context).edit().putString(KEY_REGISTERED_DEVICES, updated.joinToString("|")).apply()
        return updated
    }
}
