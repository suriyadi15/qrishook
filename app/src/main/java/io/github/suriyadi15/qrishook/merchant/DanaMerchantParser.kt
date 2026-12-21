package io.github.suriyadi15.qrishook.merchant

import io.github.suriyadi15.qrishook.domain.ObservedNotification
import io.github.suriyadi15.qrishook.domain.QrisPaymentInfo

object DanaMerchantParser : MerchantParser() {
    override val merchantId = "dana_bisnis"
    override val displayName = "DANA Bisnis"
    override val merchantPackages = listOf("id.dana")

    private val paymentPattern = Regex(
        """(?im)^\s*Rp\.?\s*([0-9][0-9.,]*)\s+diterima\s+(?:DANA\s+Bisnis\b|di\s+\S)""",
    )
    private val paymentTitle = Regex("""(?i)^\s*Pembayaran\s+Masuk\s*$""")

    override fun parsePaymentInfo(notification: ObservedNotification): QrisPaymentInfo? {
        if (!paymentTitle.matches(notification.title)) return null
        val body = listOf(notification.text, notification.bigText).joinToString("\n")
        val match = paymentPattern.find(body) ?: return null
        val amount = AmountParser.normalize(match.groupValues[1])
            ?: return null

        return QrisPaymentInfo(amount = amount)
    }
}
