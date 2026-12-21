package io.github.suriyadi15.qrishook.data

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import io.github.suriyadi15.qrishook.domain.DeliveryStatus
import io.github.suriyadi15.qrishook.domain.QrisPaymentEvent
import io.github.suriyadi15.qrishook.webhook.WebhookResult
import kotlinx.coroutines.flow.Flow

class EventRepository(
    private val eventDao: EventDao,
) : EventDeliveryStore {
    fun recentEvents(): Flow<List<EventEntity>> = eventDao.observeRecent()

    fun pagedHistory(query: String, filter: HistoryFilter): Flow<PagingData<HistoryItem>> {
        return Pager(
            config = PagingConfig(pageSize = 30, initialLoadSize = 30),
            pagingSourceFactory = { eventDao.historySource(query.trim(), filter.name) },
        ).flow
    }

    fun event(eventId: String): Flow<EventEntity?> = eventDao.observeEvent(eventId)

    suspend fun enqueue(event: QrisPaymentEvent, status: DeliveryStatus = DeliveryStatus.Pending): EventEntity {
        val entity = EventEntity.fromEvent(event).copy(status = status)
        eventDao.insert(entity)
        return entity
    }

    suspend fun clearHistory() = eventDao.clearHistory()

    suspend fun pendingBatch(): List<EventEntity> = eventDao.pending()

    override suspend fun markSending(eventId: String) {
        eventDao.updateStatus(
            eventId = eventId,
            status = DeliveryStatus.Sending,
            lastError = "",
        )
    }

    override suspend fun markSent(eventId: String, result: WebhookResult.Success) {
        eventDao.recordDeliveryResult(
            eventId = eventId,
            status = DeliveryStatus.Sent,
            lastError = "",
            attempt = WebhookAttemptEntity.fromResult(eventId, result),
        )
    }

    override suspend fun markFailed(eventId: String, result: WebhookResult.Failure) {
        val attempt = WebhookAttemptEntity.fromResult(eventId, result)
        eventDao.recordDeliveryResult(
            eventId = eventId,
            status = DeliveryStatus.Failed,
            lastError = attempt.error,
            attempt = attempt,
        )
    }

    fun attempts(eventId: String): Flow<List<WebhookAttemptEntity>> = eventDao.observeAttempts(eventId)

    /** Stores a manual "Send test" so it shows in History with its attempt; never retried. */
    suspend fun recordTest(event: EventEntity, result: WebhookResult) {
        eventDao.insert(event)
        when (result) {
            is WebhookResult.Success -> markSent(event.eventId, result)
            is WebhookResult.Failure -> markFailed(event.eventId, result)
        }
    }
}

/** History list filter; names are matched in [EventDao.historySource]. */
enum class HistoryFilter { All, In, Out, Heartbeat, Failed }

enum class HistoryKind { IN, OUT, HEARTBEAT }

/** One History row. Which fields are set depends on [kind], see [EventDao.historySource]. */
data class HistoryItem(
    val kind: HistoryKind,
    val itemKey: String,
    /** Set for IN and OUT; opens the event detail. */
    val eventId: String?,
    val atMillis: Long,
    /** IN: source app. OUT and HEARTBEAT: webhook name. */
    val title: String,
    /** IN: notification title or text. OUT and HEARTBEAT: target URL. */
    val subtitle: String,
    val amount: Long?,
    val sender: String?,
    val success: Boolean,
    val responseCode: Int?,
    val error: String,
    val isTest: Boolean,
    val isSimulated: Boolean,
    /** Simulation mode IN / OUT / ALL, null for real events. */
    val simMode: String?,
    /** IN only. */
    val deliveryStatus: DeliveryStatus?,
    /** IN: delivery attempts. OUT: attempts to this webhook. */
    val attempts: Int?,
    /** HEARTBEAT only. */
    val listener: Boolean?,
    /** HEARTBEAT only. */
    val batt: Int?,
)

interface EventDeliveryStore {
    suspend fun markSending(eventId: String)
    suspend fun markSent(eventId: String, result: WebhookResult.Success)
    suspend fun markFailed(eventId: String, result: WebhookResult.Failure)
}
