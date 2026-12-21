package io.github.suriyadi15.qrishook.merchant

import io.github.suriyadi15.qrishook.domain.ObservedNotification
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Every JSON in test/resources/fixtures/notifications is a captured payload (debug-mode
 * export format) plus an "expected" block. Drop a new file in to lock a new format.
 * Use "expected": null for notifications that must not become payments.
 */
class NotificationFixturesTest {
    @Test
    fun allFixturesParseAsExpected() {
        val dir = File(javaClass.classLoader!!.getResource("fixtures/notifications")!!.toURI())
        val fixtures = dir.listFiles { f -> f.extension == "json" }.orEmpty().sortedBy { it.name }
        assertTrue("no fixtures found", fixtures.isNotEmpty())

        fixtures.forEach { file ->
            val json = JSONObject(file.readText())
            val text = json.getJSONObject("text")
            val notification = ObservedNotification(
                sourcePackage = json.getString("source_package"),
                sourceApp = json.optString("source_app"),
                title = text.str("title"),
                text = text.str("text"),
                bigText = text.str("big_text"),
                postedAtMillis = 0,
            )
            val events = QrisNotificationMatcher().match(notification, MerchantRegistry.builtInParsers)
            val expected = json.optJSONObject("expected")

            if (expected == null) {
                assertTrue("${file.name}: expected no payment, got $events", events.isEmpty())
                return@forEach
            }
            assertEquals("${file.name}: event count", 1, events.size)
            val event = events.single()
            assertEquals("${file.name}: merchant", expected.getString("merchant_id"), event.merchantId)
            assertEquals("${file.name}: amount", expected.getLong("amount"), event.payment.amount)
            if (expected.has("sender_name")) {
                assertEquals("${file.name}: sender", expected.getString("sender_name"), event.payment.senderName)
            }
            if (expected.has("merchant_name")) {
                assertEquals("${file.name}: merchant name", expected.getString("merchant_name"), event.payment.merchantName)
            }
            if (expected.has("payment_source")) {
                assertEquals("${file.name}: source", expected.getString("payment_source"), event.payment.paymentSource)
            }
        }
    }

    private fun JSONObject.str(name: String): String = if (isNull(name)) "" else getString(name)
}
