package io.github.suriyadi15.qrishook.merchant

import io.github.suriyadi15.qrishook.domain.ObservedNotification
import io.github.suriyadi15.qrishook.domain.QrisPaymentInfo

object GoPayMerchantParser : MerchantParser() {
    override val merchantId = "gopay_merchant"
    override val displayName = "GoPay Merchant"
    override val merchantPackages = listOf("com.gojek.gopaymerchant")

    private val paymentPattern = Regex(
        """(?im)^\s*Rp\.?\s*([0-9][0-9.,]*)\s+di\s+([^\n]*?\S)\.?\s*$""",
    )
    private val paymentTitle = Regex("""(?i)^\s*Pembayaran\s+QRIS\b.*\bditerima\s*$""")

    override fun parsePaymentInfo(notification: ObservedNotification): QrisPaymentInfo? {
        if (!paymentTitle.matches(notification.title)) return null
        val match = paymentPattern.find(notification.bodyText) ?: return null
        val amount = AmountParser.normalize(match.groupValues[1])
            ?: return null

        val merchantName = match.groupValues[2].trim().ifBlank { null }

        return QrisPaymentInfo(amount = amount, merchantName = merchantName)
    }
}
