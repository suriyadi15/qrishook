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

    fun pagedEvents(query: String, filter: HistoryFilter): Flow<PagingData<EventEntity>> {
        return Pager(
            config = PagingConfig(pageSize = 30, initialLoadSize = 30),
            pagingSourceFactory = { eventDao.pagingSource(query.trim(), filter.name) },
        ).flow
    }

    suspend fun enqueue(event: QrisPaymentEvent): EventEntity {
        val entity = EventEntity.fromEvent(event)
        eventDao.insert(entity)
        return entity
    }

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

/** History list filter; names are matched in [EventDao.pagingSource]. */
enum class HistoryFilter { All, Failed, Test }

interface EventDeliveryStore {
    suspend fun markSending(eventId: String)
    suspend fun markSent(eventId: String, result: WebhookResult.Success)
    suspend fun markFailed(eventId: String, result: WebhookResult.Failure)
}
