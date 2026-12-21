package io.github.suriyadi15.qrishook.merchant

import io.github.suriyadi15.qrishook.domain.ObservedNotification
import io.github.suriyadi15.qrishook.domain.QrisPaymentInfo

object DanaMerchantParser : MerchantParser() {
    override val merchantId = "dana_bisnis"
    override val displayName = "DANA Bisnis"
    override val merchantPackages = listOf("id.dana")

    private val paymentPattern = Regex(
        """(?im)^\s*Rp\.?\s*([0-9][0-9.,]*)\s+diterima\s+(?:DANA\s+Bisnis\b|di\s+([^\n]*?\S))\.?\s*$""",
    )
    private val paymentTitle = Regex("""(?i)^\s*Pembayaran\s+Masuk\s*$""")

    override fun parsePaymentInfo(notification: ObservedNotification): QrisPaymentInfo? {
        if (!paymentTitle.matches(notification.title)) return null
        val match = paymentPattern.find(notification.bodyText) ?: return null
        val amount = AmountParser.normalize(match.groupValues[1])
            ?: return null

        val merchantName = match.groupValues[2].trim().ifBlank { null }

        return QrisPaymentInfo(amount = amount, merchantName = merchantName)
    }
}
