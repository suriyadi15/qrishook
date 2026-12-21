package io.github.suriyadi15.qrishook.notification

import io.github.suriyadi15.qrishook.domain.ObservedNotification
import io.github.suriyadi15.qrishook.domain.QrisPaymentEvent
import io.github.suriyadi15.qrishook.merchant.MerchantParser

/**
 * Builds fake merchant notifications and runs them through the real parsers, so the full
 * parse -> store -> webhook path can be tested without a real QRIS transaction.
 * Events get [QrisPaymentEvent.SIMULATED_TYPE] so receivers never mistake them for real money.
 */
object PaymentSimulator {
    private const val AMOUNT = "1"

    private val samples: Map<String, Pair<String, String>> = mapOf(
        "dana_bisnis" to ("Pembayaran Masuk" to "Rp$AMOUNT diterima di SIMULASI QRIS Hook."),
        "gopay_merchant" to ("Pembayaran QRIS statis diterima" to "Rp $AMOUNT di SIMULASI QRIS Hook."),
        "bri_merchant" to (
            "BRI Merchant" to
                "Halo Sobat BRI Merchant SIMULASI. Jenis Transaksi PURCHASE sebesar Rp $AMOUNT SUKSES."
            ),
        "interactive_qris" to (
            "Transaksi InterActive QRIS" to
                "Pembayaran QRIS sebesar Rp $AMOUNT SIMULASI - QRIS Hook telah diterima"
            ),
    )

    fun simulate(parsers: List<MerchantParser>, nowMillis: Long = System.currentTimeMillis()): List<QrisPaymentEvent> {
        return parsers.mapNotNull { parser ->
            val (title, text) = samples[parser.merchantId] ?: return@mapNotNull null
            val notification = ObservedNotification(
                sourcePackage = parser.merchantPackages.first(),
                sourceApp = parser.displayName,
                title = title,
                text = text,
                bigText = text,
                postedAtMillis = nowMillis,
            )
            parser.parse(notification)?.copy(type = QrisPaymentEvent.SIMULATED_TYPE)
        }
    }
}
