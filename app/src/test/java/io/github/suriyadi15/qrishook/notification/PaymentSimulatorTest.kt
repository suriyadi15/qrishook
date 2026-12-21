package io.github.suriyadi15.qrishook.notification

import io.github.suriyadi15.qrishook.domain.QrisPaymentEvent
import io.github.suriyadi15.qrishook.merchant.MerchantRegistry
import io.github.suriyadi15.qrishook.merchant.QrisNotificationMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PaymentSimulatorTest {
    @Test
    fun everyBuiltInMerchantSampleMatchesOnlyItsOwnParserAtRp1() {
        val parsers = MerchantRegistry.builtInParsers
        val notifications = PaymentSimulator.notifications(parsers)
        assertEquals(parsers.size, notifications.size)

        // Same matcher the listener uses, with every merchant selected: package check must route each sample to one parser.
        val matcher = QrisNotificationMatcher()
        notifications.zip(parsers).forEach { (notification, parser) ->
            val events = matcher.match(notification, parsers)
            assertEquals(listOf(parser.merchantId), events.map { it.merchantId })
            assertEquals(1L, events.single().payment.amount)
        }
    }

    @Test
    fun outModeEventsAreSimulatedRp1PerMerchant() {
        val parsers = MerchantRegistry.builtInParsers
        val events = PaymentSimulator.events(parsers)
        assertEquals(parsers.map { it.merchantId }, events.map { it.merchantId })
        events.forEach {
            assertEquals(QrisPaymentEvent.SIMULATED_TYPE, it.type)
            assertEquals(1L, it.payment.amount)
        }
        assertTrue(PaymentSimulator.events(emptyList()).isEmpty())
    }

    @Test
    fun noSelectedMerchantMeansNoNotification() {
        assertTrue(PaymentSimulator.notifications(emptyList()).isEmpty())
    }
}
