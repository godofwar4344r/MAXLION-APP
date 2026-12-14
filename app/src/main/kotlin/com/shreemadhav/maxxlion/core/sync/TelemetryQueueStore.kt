package com.shreemadhav.maxxlion.core.sync

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.shreemadhav.maxxlion.core.model.QueuedTelemetryRecord
import com.shreemadhav.maxxlion.core.model.SyncQueueSummary
import com.shreemadhav.maxxlion.core.model.SyncRecordStatus
import java.time.Instant

class TelemetryQueueStore(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    DB_NAME,
    null,
    DB_VERSION
) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_QUEUE (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                device_serial TEXT NOT NULL,
                model_type TEXT NOT NULL,
                gps_city TEXT,
                timestamp_iso TEXT NOT NULL,
                raw_payload_json TEXT NOT NULL,
                is_fault INTEGER NOT NULL DEFAULT 0,
                status TEXT NOT NULL DEFAULT 'PENDING',
                retry_count INTEGER NOT NULL DEFAULT 0,
                last_error TEXT,
                created_at_ms INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_queue_status ON $TABLE_QUEUE(status, created_at_ms)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_QUEUE")
        onCreate(db)
    }

    fun enqueue(
        deviceSerial: String,
        modelType: String,
        gpsCity: String?,
        rawPayloadJson: String,
        isFault: Boolean
    ): Long {
        val now = System.currentTimeMillis()
        val values = ContentValues().apply {
            put("device_serial", deviceSerial)
            put("model_type", modelType)
            put("gps_city", gpsCity?.takeIf { it.isNotBlank() })
            put("timestamp_iso", Instant.ofEpochMilli(now).toString())
            put("raw_payload_json", rawPayloadJson)
            put("is_fault", if (isFault) 1 else 0)
            put("status", SyncRecordStatus.PENDING.name)
            put("retry_count", 0)
            putNull("last_error")
            put("created_at_ms", now)
        }
        return writableDatabase.insert(TABLE_QUEUE, null, values)
    }

    fun getPendingBatch(limit: Int = 25): List<QueuedTelemetryRecord> {
        val rows = mutableListOf<QueuedTelemetryRecord>()
        readableDatabase.rawQuery(
            """
            SELECT id, device_serial, model_type, gps_city, timestamp_iso, raw_payload_json,
                   is_fault, status, retry_count, last_error, created_at_ms
            FROM $TABLE_QUEUE
            WHERE status IN ('PENDING', 'FAILED')
            ORDER BY is_fault DESC, created_at_ms ASC
            LIMIT ?
            """.trimIndent(),
            arrayOf(limit.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                rows.add(cursor.toRecord())
            }
        }
        return rows
    }

    fun getRecentRecords(limit: Int = 30): List<QueuedTelemetryRecord> {
        val rows = mutableListOf<QueuedTelemetryRecord>()
        readableDatabase.rawQuery(
            """
            SELECT id, device_serial, model_type, gps_city, timestamp_iso, raw_payload_json,
                   is_fault, status, retry_count, last_error, created_at_ms
            FROM $TABLE_QUEUE
            ORDER BY created_at_ms DESC
            LIMIT ?
            """.trimIndent(),
            arrayOf(limit.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                rows.add(cursor.toRecord())
            }
        }
        return rows
    }

    fun getSummary(): SyncQueueSummary {
        var pending = 0
        var synced = 0
        var failed = 0
        var faultPending = 0
        readableDatabase.rawQuery(
            "SELECT status, is_fault, COUNT(*) FROM $TABLE_QUEUE GROUP BY status, is_fault",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val status = cursor.getString(0)
                val isFault = cursor.getInt(1) == 1
                val count = cursor.getInt(2)
                when (status) {
                    SyncRecordStatus.PENDING.name -> {
                        pending += count
                        if (isFault) faultPending += count
                    }
                    SyncRecordStatus.SYNCED.name -> synced += count
                    SyncRecordStatus.FAILED.name -> {
                        failed += count
                        if (isFault) faultPending += count
                    }
                }
            }
        }
        return SyncQueueSummary(pending, synced, failed, faultPending)
    }

    fun markSynced(id: Long) {
        val cv = ContentValues().apply {
            put("status", SyncRecordStatus.SYNCED.name)
            putNull("last_error")
        }
        writableDatabase.update(TABLE_QUEUE, cv, "id = ?", arrayOf(id.toString()))
    }

    fun markFailed(id: Long, error: String) {
        writableDatabase.execSQL(
            """
            UPDATE $TABLE_QUEUE
            SET status = ?, retry_count = retry_count + 1, last_error = ?
            WHERE id = ?
            """.trimIndent(),
            arrayOf<Any>(SyncRecordStatus.FAILED.name, error.take(240), id)
        )
    }

    fun clearSynced() {
        writableDatabase.delete(TABLE_QUEUE, "status = ?", arrayOf(SyncRecordStatus.SYNCED.name))
    }

    private fun android.database.Cursor.toRecord(): QueuedTelemetryRecord = QueuedTelemetryRecord(
        id = getLong(0),
        deviceSerial = getString(1),
        modelType = getString(2),
        gpsCity = if (isNull(3)) null else getString(3),
        timestampIso = getString(4),
        rawPayloadJson = getString(5),
        isFault = getInt(6) == 1,
        status = runCatching { SyncRecordStatus.valueOf(getString(7)) }.getOrDefault(SyncRecordStatus.PENDING),
        retryCount = getInt(8),
        lastError = if (isNull(9)) null else getString(9),
        createdAtEpochMs = getLong(10)
    )

    companion object {
        private const val DB_NAME = "maxxlion_sync.db"
        private const val DB_VERSION = 1
        private const val TABLE_QUEUE = "telemetry_queue"
    }
}
