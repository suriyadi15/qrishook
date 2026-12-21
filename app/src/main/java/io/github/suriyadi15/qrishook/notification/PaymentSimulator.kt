package io.github.suriyadi15.qrishook.notification

import io.github.suriyadi15.qrishook.domain.ObservedNotification
import io.github.suriyadi15.qrishook.domain.QrisPaymentEvent
import io.github.suriyadi15.qrishook.domain.QrisPaymentInfo
import io.github.suriyadi15.qrishook.domain.QrisPaymentNotification
import java.time.Instant
import io.github.suriyadi15.qrishook.merchant.MerchantParser

/**
 * Builds fake merchant notifications so the full in -> out path (gates, matcher, dedupe,
 * store, webhook) can be tested without a real QRIS transaction.
 * Events get [QrisPaymentEvent.SIMULATED_TYPE] so receivers never mistake them for real money.
 */
object PaymentSimulator {
    private const val AMOUNT = "1"

    /** Marks "Out" mode events so History can tell them apart from In/All. */
    const val OUT_SOURCE = "simulation:out"

    private val samples: Map<String, Pair<String, String>> = mapOf(
        "dana_bisnis" to ("Pembayaran Masuk" to "Rp$AMOUNT diterima di SIMULASI QRISMON."),
        "gopay_merchant" to ("Pembayaran QRIS statis diterima" to "Rp $AMOUNT di SIMULASI QRISMON."),
        "bri_merchant" to (
            "BRI Merchant" to
                "Halo Sobat BRI Merchant SIMULASI. Jenis Transaksi PURCHASE sebesar Rp $AMOUNT SUKSES."
            ),
        "interactive_qris" to (
            "Transaksi InterActive QRIS" to
                "Pembayaran QRIS sebesar Rp $AMOUNT SIMULASI - QRISMON telah diterima"
            ),
    )

    /** Fake notifications as the listener would observe them; feed to [NotificationProcessor.handle]. */
    fun notifications(parsers: List<MerchantParser>, nowMillis: Long = System.currentTimeMillis()): List<ObservedNotification> {
        return parsers.mapNotNull { parser ->
            val (title, text) = samples[parser.merchantId] ?: return@mapNotNull null
            ObservedNotification(
                sourcePackage = parser.merchantPackages.first(),
                sourceApp = parser.displayName,
                title = title,
                text = text,
                bigText = text,
                postedAtMillis = nowMillis,
            )
        }
    }

    /** Ready-made simulated events for "Out" mode: skips the parser, tests only the webhook side. */
    fun events(parsers: List<MerchantParser>, nowMillis: Long = System.currentTimeMillis()): List<QrisPaymentEvent> {
        return notifications(parsers, nowMillis).zip(parsers.filter { it.merchantId in samples }) { n, parser ->
            QrisPaymentEvent(
                type = QrisPaymentEvent.SIMULATED_TYPE,
                merchantId = parser.merchantId,
                notification = QrisPaymentNotification(n.sourcePackage, n.sourceApp, n.title, n.text, n.bigText),
                payment = QrisPaymentInfo(amount = AMOUNT.toLong(), paymentSource = OUT_SOURCE, merchantName = "SIMULASI QRISMON"),
                receivedAt = Instant.ofEpochMilli(nowMillis),
            )
        }
    }
}
