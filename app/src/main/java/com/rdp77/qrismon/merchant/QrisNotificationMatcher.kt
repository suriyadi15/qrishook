package com.rdp77.qrismon.merchant

import com.rdp77.qrismon.domain.ObservedNotification
import com.rdp77.qrismon.domain.QrisPaymentEvent

class QrisNotificationMatcher {
    fun match(
        notification: ObservedNotification,
        merchants: List<MerchantParser>,
    ): List<QrisPaymentEvent> {
        return merchants
            .filter { merchant -> merchant.canHandle(notification) }
            .mapNotNull { merchant -> merchant.parse(notification) }
    }
}
