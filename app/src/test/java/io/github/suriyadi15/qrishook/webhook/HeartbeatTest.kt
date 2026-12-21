package io.github.suriyadi15.qrishook.webhook

import io.github.suriyadi15.qrishook.data.WebhookEndpoint
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

class HeartbeatTest {
    private fun endpoint(url: String, heartbeatUrl: String = "") =
        WebhookEndpoint(id = "a", name = "A", url = url, heartbeatEnabled = true, heartbeatUrl = heartbeatUrl)

    @Test
    fun derivesFromLastApiSegmentLikePayListen() {
        assertEquals(
            "https://example.com/api/pay/heartbeat",
            HeartbeatUrl.resolve(endpoint("https://example.com/api/webhook")),
        )
        assertEquals(
            "https://example.com/v1/api/x/api/pay/heartbeat",
            HeartbeatUrl.resolve(endpoint("https://example.com/v1/api/x/api/hook?k=1")),
        )
    }

    @Test
    fun fallsBackToOriginWithoutApiSegment() {
        assertEquals(
            "http://10.0.2.2:8080/api/pay/heartbeat",
            HeartbeatUrl.resolve(endpoint("http://10.0.2.2:8080/qris-webhook")),
        )
    }

    @Test
    fun explicitUrlWins() {
        assertEquals(
            "https://hb.test/ping",
            HeartbeatUrl.resolve(endpoint("https://example.com/api/webhook", " https://hb.test/ping ")),
        )
    }

    @Test
    fun unparseableUrlResolvesToBlank() {
        assertEquals("", HeartbeatUrl.resolve(endpoint("not a url")))
    }

    @Test
    fun payloadHasPayListenFields() {
        val json = JSONObject(
            HeartbeatPayload.build(DeviceStatus(listener = true, battery = false, overlay = false, screen = true, batt = 87), 1234L),
        )
        assertEquals(true, json.getBoolean("listener"))
        assertEquals(false, json.getBoolean("battery"))
        assertEquals(false, json.getBoolean("overlay"))
        assertEquals(true, json.getBoolean("screen"))
        assertEquals(87, json.getInt("batt"))
        assertEquals(1234L, json.getLong("sent_at"))
    }
}

class HeartbeatLogEntityTest {
    private val status = DeviceStatus(listener = false, battery = true, overlay = false, screen = true, batt = 42)

    @Test
    fun successKeepsCodeAndDeviceStatus() {
        val log = io.github.suriyadi15.qrishook.data.HeartbeatLogEntity.from(
            "a", status, WebhookResult.Success(200, "OK", "", "https://x/api/pay/heartbeat", "A"), 99L,
        )
        assertEquals(true, log.success)
        assertEquals(200, log.responseCode)
        assertEquals("", log.error)
        assertEquals("A", log.webhookName)
        assertEquals(false, log.listener)
        assertEquals(42, log.batt)
        assertEquals(99L, log.sentAtMillis)
    }

    @Test
    fun failureKeepsReason() {
        val log = io.github.suriyadi15.qrishook.data.HeartbeatLogEntity.from(
            "a", status, WebhookResult.Failure("timeout", null, "", "", "https://x"), 1L,
        )
        assertEquals(false, log.success)
        assertEquals(null, log.responseCode)
        assertEquals("timeout", log.error)
    }
}
