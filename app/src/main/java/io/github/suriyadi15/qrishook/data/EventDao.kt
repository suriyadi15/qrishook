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
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(event: EventEntity)

    @Query("SELECT * FROM qris_events ORDER BY createdAtMillis DESC LIMIT :limit")
    fun observeRecent(limit: Int = 50): Flow<List<EventEntity>>

    @Query(
        """
        SELECT * FROM qris_events
        WHERE (
            :filter = 'All'
            OR (:filter = 'Failed' AND status = 'Failed')
            OR (:filter = 'Test' AND type = 'qris.webhook.test')
        )
        AND (
            :query = ''
            OR sourceApp LIKE '%' || :query || '%' COLLATE NOCASE
            OR sourcePackage LIKE '%' || :query || '%' COLLATE NOCASE
            OR merchantId LIKE '%' || :query || '%' COLLATE NOCASE
            OR title LIKE '%' || :query || '%' COLLATE NOCASE
            OR text LIKE '%' || :query || '%' COLLATE NOCASE
            OR bigText LIKE '%' || :query || '%' COLLATE NOCASE
            OR senderName LIKE '%' || :query || '%' COLLATE NOCASE
            OR paymentSource LIKE '%' || :query || '%' COLLATE NOCASE
            OR status LIKE '%' || :query || '%' COLLATE NOCASE
            OR lastWebhookUrl LIKE '%' || :query || '%' COLLATE NOCASE
            OR CAST(amount AS TEXT) LIKE '%' || :query || '%'
        )
        ORDER BY createdAtMillis DESC
        """,
    )
    fun pagingSource(query: String, filter: String): PagingSource<Int, EventEntity>

    // Manual webhook tests are history-only; the worker must never retry them.
    @Query("SELECT * FROM qris_events WHERE status != 'Sent' AND type != 'qris.webhook.test' ORDER BY createdAtMillis ASC LIMIT :limit")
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
