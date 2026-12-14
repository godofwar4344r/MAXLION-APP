package com.shreemadhav.maxxlion.core.model

enum class SyncRecordStatus {
    PENDING,
    SYNCED,
    FAILED
}

data class QueuedTelemetryRecord(
    val id: Long,
    val deviceSerial: String,
    val modelType: String, // "Inverter" or "Battery"
    val gpsCity: String?,
    val timestampIso: String,
    val rawPayloadJson: String,
    val isFault: Boolean,
    val status: SyncRecordStatus,
    val retryCount: Int,
    val lastError: String?,
    val createdAtEpochMs: Long
)

data class SyncQueueSummary(
    val pendingCount: Int = 0,
    val syncedCount: Int = 0,
    val failedCount: Int = 0,
    val faultPendingCount: Int = 0
)
