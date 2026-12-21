package io.github.suriyadi15.qrishook.notification

import io.github.suriyadi15.qrishook.domain.QrisPaymentEvent
import io.github.suriyadi15.qrishook.merchant.MerchantRegistry
import org.junit.Assert.assertEquals
import org.junit.Test

class PaymentSimulatorTest {
    @Test
    fun everyBuiltInMerchantProducesSimulatedRp1Event() {
        val parsers = MerchantRegistry.builtInParsers
        val events = PaymentSimulator.simulate(parsers)

        assertEquals(parsers.map { it.merchantId }, events.map { it.merchantId })
        events.forEach {
            assertEquals(QrisPaymentEvent.SIMULATED_TYPE, it.type)
            assertEquals(1L, it.payment.amount)
        }
    }

    @Test
    fun noSelectedMerchantMeansNoEvent() {
        assertEquals(emptyList<QrisPaymentEvent>(), PaymentSimulator.simulate(emptyList()))
    }
}
