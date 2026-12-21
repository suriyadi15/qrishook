package io.github.suriyadi15.qrishook.notification

import android.app.Notification
import android.content.Context
import android.content.pm.PackageManager
import android.service.notification.StatusBarNotification
import android.util.Log
import io.github.suriyadi15.qrishook.AppGraph
import io.github.suriyadi15.qrishook.data.AppSettings
import io.github.suriyadi15.qrishook.domain.DeliveryStatus
import io.github.suriyadi15.qrishook.domain.ObservedNotification
import io.github.suriyadi15.qrishook.domain.QrisPaymentEvent
import io.github.suriyadi15.qrishook.merchant.MerchantRegistry
import io.github.suriyadi15.qrishook.webhook.WebhookDeliveryResult
import io.github.suriyadi15.qrishook.worker.WebhookDeliveryWorker
import kotlinx.coroutines.flow.first

class NotificationProcessor(
    private val context: Context,
    private val packageManager: PackageManager,
) {
    suspend fun process(sbn: StatusBarNotification) {
        runCatching {
            val graph = AppGraph.get(context)
            val settings = graph.settingsRepository.settings.first()

            if (settings.qrisHookActive && settings.debugModeEnabled && sbn.packageName in settings.debugWatchedPackages) {
                graph.debugNotificationRepository.insert(
                    DebugNotificationPayloadBuilder.build(sbn, packageManager),
                )
            }

            // Group summaries and ongoing notifications never carry a single transaction.
            if (sbn.isOngoing || sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return

            handle(sbn.toObservedNotification(), sbn.key, settings)
        }.onFailure { error ->
            Log.e(TAG, "Failed to process notification from ${sbn.packageName}", error)
        }
    }

    /**
     * Same path for real and simulated notifications: active/debug gates, matcher,
     * dedupe, store, webhook. [simulated] only changes the event type.
     */
    suspend fun handle(
        observed: ObservedNotification,
        key: String,
        settings: AppSettings,
        simulated: Boolean = false,
        deliver: Boolean = true,
    ): Outcome {
        if (!settings.qrisHookActive) return Outcome.Inactive
        if (settings.debugModeEnabled) return Outcome.DebugMode

        val graph = AppGraph.get(context)
        val parsers = MerchantRegistry.selectedParsers(settings.selectedMerchantIds)
        val events = graph.matcher.match(observed, parsers)
            .filter { deduplicator.markNew(key, observed.postedAtMillis, it.payment.amount) }
            .map { if (simulated) it.copy(type = QrisPaymentEvent.SIMULATED_TYPE) else it }

        if (deliver) {
            deliverEvents(events, settings)
        } else {
            events.forEach { graph.eventRepository.enqueue(it, DeliveryStatus.Skipped) }
        }
        return Outcome.Recorded(events.size)
    }

    /** Store + send to webhooks; failures go to the retry worker. */
    suspend fun deliverEvents(events: List<QrisPaymentEvent>, settings: AppSettings) {
        val graph = AppGraph.get(context)
        var hasDeliveryFailure = false
        events.forEach { event ->
            val queuedEvent = graph.eventRepository.enqueue(event)
            runCatching {
                graph.webhookDeliveryRunner.deliver(queuedEvent, settings)
            }.onSuccess { deliveryResult ->
                if (deliveryResult is WebhookDeliveryResult.Failure) {
                    hasDeliveryFailure = true
                }
            }.onFailure { error ->
                hasDeliveryFailure = true
                Log.e(TAG, "Failed to deliver queued event ${queuedEvent.eventId}", error)
            }
        }

        if (hasDeliveryFailure) {
            WebhookDeliveryWorker.enqueue(context)
        }
    }

    enum class SimulationMode { IN, OUT, ALL }

    sealed interface Outcome {
        data object Inactive : Outcome
        data object DebugMode : Outcome
        data class Recorded(val count: Int) : Outcome
    }

    private fun StatusBarNotification.toObservedNotification(): ObservedNotification {
        val extras = notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
        val appName = runCatching {
            val info = packageManager.getApplicationInfo(packageName, 0)
            packageManager.getApplicationLabel(info).toString()
        }.getOrDefault(packageName)

        return ObservedNotification(
            sourcePackage = packageName,
            sourceApp = appName,
            title = title,
            text = text,
            bigText = bigText,
            postedAtMillis = postTime,
        )
    }

    private companion object {
        const val TAG = "QrisNotification"

        // Shared across processor instances so a listener rebind keeps the history.
        val deduplicator = RecentPaymentDeduplicator()
    }
}
