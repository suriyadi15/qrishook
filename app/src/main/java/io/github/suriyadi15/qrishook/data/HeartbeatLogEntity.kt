package io.github.suriyadi15.qrishook.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import io.github.suriyadi15.qrishook.webhook.DeviceStatus
import io.github.suriyadi15.qrishook.webhook.WebhookResult
import kotlinx.coroutines.flow.Flow

/** One row per heartbeat send, per webhook. Kept for [HeartbeatLogEntity.RETENTION_MS]. */
@Entity(
    tableName = "heartbeat_logs",
    indices = [Index("webhookId", "sentAtMillis"), Index("sentAtMillis")],
)
data class HeartbeatLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val webhookId: String,
    val webhookName: String,
    val url: String,
    val success: Boolean,
    val responseCode: Int?,
    val error: String,
    val listener: Boolean,
    val battery: Boolean,
    val overlay: Boolean,
    val screen: Boolean,
    val batt: Int,
    val sentAtMillis: Long,
) {
    companion object {
        const val RETENTION_MS = 7L * 24 * 60 * 60 * 1000

        fun from(webhookId: String, status: DeviceStatus, result: WebhookResult, now: Long) = HeartbeatLogEntity(
            webhookId = webhookId,
            webhookName = when (result) {
                is WebhookResult.Success -> result.webhookName
                is WebhookResult.Failure -> result.webhookName
            },
            url = when (result) {
                is WebhookResult.Success -> result.webhookUrl
                is WebhookResult.Failure -> result.webhookUrl
            },
            success = result is WebhookResult.Success,
            responseCode = when (result) {
                is WebhookResult.Success -> result.code
                is WebhookResult.Failure -> result.code
            },
            error = (result as? WebhookResult.Failure)?.reason?.take(500).orEmpty(),
            listener = status.listener,
            battery = status.battery,
            overlay = status.overlay,
            screen = status.screen,
            batt = status.batt,
            sentAtMillis = now,
        )
    }
}

@Dao
interface HeartbeatLogDao {
    @Insert
    suspend fun insert(log: HeartbeatLogEntity)

    @Query("DELETE FROM heartbeat_logs WHERE sentAtMillis < :before")
    suspend fun deleteOlderThan(before: Long)

    @Query("SELECT * FROM heartbeat_logs WHERE webhookId = :webhookId ORDER BY sentAtMillis DESC, id DESC LIMIT :limit")
    fun observe(webhookId: String, limit: Int): Flow<List<HeartbeatLogEntity>>

    @Query("SELECT * FROM heartbeat_logs WHERE id IN (SELECT MAX(id) FROM heartbeat_logs GROUP BY webhookId)")
    fun observeLatest(): Flow<List<HeartbeatLogEntity>>
}
