package io.github.suriyadi15.qrishook.data

import io.github.suriyadi15.qrishook.webhook.WebhookResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WebhookAttemptEntityTest {
    @Test
    fun successKeepsEndpointAndResponse() {
        val attempt = WebhookAttemptEntity.fromResult(
            eventId = "e1",
            result = WebhookResult.Success(200, "OK", "ok", "https://a.test", "Main"),
            now = 42L,
        )

        assertTrue(attempt.success)
        assertEquals("Main", attempt.webhookName)
        assertEquals("https://a.test", attempt.webhookUrl)
        assertEquals(200, attempt.responseCode)
        assertEquals("", attempt.error)
        assertEquals(42L, attempt.attemptedAtMillis)
    }

    @Test
    fun failureKeepsReasonAndTruncatesBody() {
        val attempt = WebhookAttemptEntity.fromResult(
            eventId = "e1",
            result = WebhookResult.Failure("HTTP 500", 500, "Server Error", "x".repeat(5_000), "https://b.test", "Backup"),
        )

        assertFalse(attempt.success)
        assertEquals("HTTP 500", attempt.error)
        assertEquals("Backup", attempt.webhookName)
        assertEquals(WebhookAttemptEntity.MAX_BODY_LENGTH, attempt.responseBody.length)
    }
}
