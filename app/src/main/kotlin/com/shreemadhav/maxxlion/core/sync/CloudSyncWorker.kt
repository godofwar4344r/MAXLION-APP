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

    const val DEFAULT_INVERTER_URL = "http://192.168.4.1:8080"
    const val DEFAULT_CLOUD_URL = "https://api.maxxlion.in"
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
}
