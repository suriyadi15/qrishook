package io.github.suriyadi15.qrishook.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.paging.PagingSource
import io.github.suriyadi15.qrishook.domain.DeliveryStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface EventDao {
    @Query("DELETE FROM webhook_attempts")
    suspend fun deleteAllAttempts()

    @Query("DELETE FROM qris_events")
    suspend fun deleteAllEvents()

    /** Clear History: events and their send attempts. Pending retries are dropped too. */
    @Transaction
    suspend fun clearHistory() {
        deleteAllAttempts()
        deleteAllEvents()
    }

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(event: EventEntity)

    @Query("SELECT * FROM qris_events ORDER BY createdAtMillis DESC LIMIT :limit")
    fun observeRecent(limit: Int = 50): Flow<List<EventEntity>>

    /**
     * History timeline: incoming notifications, every webhook send, and every heartbeat in one
     * list. Manual test events show under In and Out with isTest set.
     * [filter] is a [HistoryFilter] name.
     */
    @Query(
        """
        SELECT kind, itemKey, eventId, atMillis, title, subtitle, amount, sender, success,
            responseCode, error, isTest, isSimulated, simMode, deliveryStatus, attempts, listener, batt
        FROM (
            SELECT 'IN' AS kind, 'in:' || eventId AS itemKey, eventId, createdAtMillis AS atMillis,
                sourceApp AS title, CASE WHEN title = '' THEN text ELSE title END AS subtitle,
                amount, CASE WHEN type = 'qris.payment.simulated' THEN '' ELSE TRIM(COALESCE(senderName, '') || ' ' || COALESCE(paymentSource, '')) END AS sender,
                CASE WHEN status = 'Failed' THEN 0 ELSE 1 END AS success, lastResponseCode AS responseCode,
                lastError AS error, type = 'qris.webhook.test' AS isTest, type = 'qris.payment.simulated' AS isSimulated,
                CASE WHEN type != 'qris.payment.simulated' THEN NULL WHEN status = 'Skipped' THEN 'IN'
                    WHEN paymentSource = 'simulation:out' THEN 'OUT' ELSE 'ALL' END AS simMode,
                status AS deliveryStatus, attempts,
                NULL AS listener, NULL AS batt,
                sourceApp || ' ' || sourcePackage || ' ' || merchantId || ' ' || title || ' ' || text || ' '
                    || bigText || ' ' || COALESCE(senderName, '') || ' ' || COALESCE(paymentSource, '') || ' '
                    || status || ' ' || CAST(amount AS TEXT) AS haystack
            FROM qris_events
            UNION ALL
            SELECT 'OUT', 'out:' || a.eventId || ':' || a.webhookUrl, a.eventId, a.attemptedAtMillis,
                a.webhookName, a.webhookUrl,
                e.amount, CASE WHEN e.type = 'qris.payment.simulated' THEN ''
                    ELSE TRIM(COALESCE(e.senderName, '') || ' ' || COALESCE(e.paymentSource, '')) END,
                a.success, a.responseCode, a.error, e.type = 'qris.webhook.test', e.type = 'qris.payment.simulated',
                CASE WHEN e.type != 'qris.payment.simulated' THEN NULL
                    WHEN e.paymentSource = 'simulation:out' THEN 'OUT' ELSE 'ALL' END,
                NULL, g.cnt,
                NULL, NULL,
                a.webhookName || ' ' || a.webhookUrl || ' ' || a.error || ' ' || e.sourceApp || ' '
                    || COALESCE(e.senderName, '') || ' ' || CAST(e.amount AS TEXT)
            -- One row per event x webhook: latest attempt plus attempt count (retries collapse).
            FROM webhook_attempts a
            JOIN (SELECT MAX(id) AS lastId, COUNT(*) AS cnt FROM webhook_attempts GROUP BY eventId, webhookUrl) g
                ON a.id = g.lastId
            JOIN qris_events e ON e.eventId = a.eventId
            UNION ALL
            SELECT 'HEARTBEAT', 'hb:' || id, NULL, sentAtMillis,
                webhookName, url, NULL, NULL, success, responseCode, error, 0, 0, NULL, NULL, NULL,
                listener, batt,
                'heartbeat ' || webhookName || ' ' || url || ' ' || error
            FROM heartbeat_logs
        )
        WHERE (
            :filter = 'All'
            OR (:filter = 'In' AND kind = 'IN')
            OR (:filter = 'Out' AND kind = 'OUT')
            OR (:filter = 'Heartbeat' AND kind = 'HEARTBEAT')
            OR (:filter = 'Failed' AND kind != 'IN' AND success = 0)
        )
        AND (:query = '' OR haystack LIKE '%' || :query || '%')
        ORDER BY atMillis DESC, itemKey DESC
        """,
    )
    fun historySource(query: String, filter: String): PagingSource<Int, HistoryItem>

    @Query("SELECT * FROM qris_events WHERE eventId = :eventId")
    fun observeEvent(eventId: String): Flow<EventEntity?>

    // Manual webhook tests are history-only; the worker must never retry them.
    @Query("SELECT * FROM qris_events WHERE status NOT IN ('Sent', 'Skipped') AND type != 'qris.webhook.test' ORDER BY createdAtMillis ASC LIMIT :limit")
    suspend fun pending(limit: Int = 10): List<EventEntity>

    @Query(
        """
        UPDATE qris_events
        SET status = :status,
            lastError = :lastError,
            updatedAtMillis = :updatedAtMillis
        WHERE eventId = :eventId
        """,
    )
    suspend fun updateStatus(
        eventId: String,
        status: DeliveryStatus,
        lastError: String,
        updatedAtMillis: Long = System.currentTimeMillis(),
    )

    @Query(
        """
        UPDATE qris_events
        SET status = :status,
            attempts = attempts + 1,
            lastError = :lastError,
            lastResponseCode = :lastResponseCode,
            lastResponseMessage = :lastResponseMessage,
            lastResponseBody = :lastResponseBody,
            lastWebhookAttemptAtMillis = :lastWebhookAttemptAtMillis,
            lastWebhookUrl = :lastWebhookUrl,
            updatedAtMillis = :updatedAtMillis
        WHERE eventId = :eventId
        """,
    )
    suspend fun updateDeliveryResult(
        eventId: String,
        status: DeliveryStatus,
        lastError: String,
        lastResponseCode: Int?,
        lastResponseMessage: String,
        lastResponseBody: String,
        lastWebhookUrl: String,
        lastWebhookAttemptAtMillis: Long = System.currentTimeMillis(),
        updatedAtMillis: Long = System.currentTimeMillis(),
    )

    @Insert
    suspend fun insertAttempt(attempt: WebhookAttemptEntity)

    @Query("SELECT * FROM webhook_attempts WHERE eventId = :eventId ORDER BY attemptedAtMillis DESC, id DESC")
    fun observeAttempts(eventId: String): Flow<List<WebhookAttemptEntity>>

    @Transaction
    suspend fun recordDeliveryResult(
        eventId: String,
        status: DeliveryStatus,
        lastError: String,
        attempt: WebhookAttemptEntity,
    ) {
        updateDeliveryResult(
            eventId = eventId,
            status = status,
            lastError = lastError,
            lastResponseCode = attempt.responseCode,
            lastResponseMessage = attempt.responseMessage,
            lastResponseBody = attempt.responseBody,
            lastWebhookUrl = attempt.webhookUrl,
            lastWebhookAttemptAtMillis = attempt.attemptedAtMillis,
            updatedAtMillis = attempt.attemptedAtMillis,
        )
        insertAttempt(attempt)
    }
}
