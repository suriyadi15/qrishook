package io.github.suriyadi15.qrishook.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import io.github.suriyadi15.qrishook.webhook.WebhookResult

/** One row per webhook send attempt, so retries and endpoint changes stay visible. */
@Entity(
    tableName = "webhook_attempts",
    foreignKeys = [
        ForeignKey(
            entity = EventEntity::class,
            parentColumns = ["eventId"],
            childColumns = ["eventId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("eventId", "attemptedAtMillis")],
)
data class WebhookAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val eventId: String,
    val webhookName: String,
    val webhookUrl: String,
    val success: Boolean,
    val responseCode: Int?,
    val responseMessage: String,
    val responseBody: String,
    val error: String,
    val attemptedAtMillis: Long,
) {
    companion object {
        const val MAX_BODY_LENGTH = 2_000

        fun fromResult(
            eventId: String,
            result: WebhookResult,
            now: Long = System.currentTimeMillis(),
        ): WebhookAttemptEntity = when (result) {
            is WebhookResult.Success -> WebhookAttemptEntity(
                eventId = eventId,
                webhookName = result.webhookName,
                webhookUrl = result.webhookUrl,
                success = true,
                responseCode = result.code,
                responseMessage = result.message,
                responseBody = result.body.take(MAX_BODY_LENGTH),
                error = "",
                attemptedAtMillis = now,
            )
            is WebhookResult.Failure -> WebhookAttemptEntity(
                eventId = eventId,
                webhookName = result.webhookName,
                webhookUrl = result.webhookUrl,
                success = false,
                responseCode = result.code,
                responseMessage = result.message,
                responseBody = result.body.take(MAX_BODY_LENGTH),
                error = result.reason.take(500),
                attemptedAtMillis = now,
            )
        }
    }
}
