package io.github.suriyadi15.qrishook.webhook

import android.content.Context
import android.os.BatteryManager
import android.os.PowerManager
import android.provider.Settings
import io.github.suriyadi15.qrishook.data.HeartbeatLogDao
import io.github.suriyadi15.qrishook.data.HeartbeatLogEntity
import io.github.suriyadi15.qrishook.data.SettingsRepository
import io.github.suriyadi15.qrishook.data.WebhookEndpoint
import io.github.suriyadi15.qrishook.notification.NotificationAccessHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import java.net.URI

const val HEARTBEAT_INTERVAL_MS = 10 * 60 * 1000L

object HeartbeatUrl {
    private const val PATH = "/api/pay/heartbeat"

    /**
     * Explicit heartbeat URL wins. Otherwise PayListen style: everything before the last
     * `/api/` of the webhook URL + `/api/pay/heartbeat`, or the origin when there is no `/api/`.
     */
    fun resolve(endpoint: WebhookEndpoint): String {
        endpoint.heartbeatUrl.trim().takeIf { it.isNotEmpty() }?.let { return it }
        val url = endpoint.url.trim()
        val apiIndex = url.lastIndexOf("/api/")
        if (apiIndex >= 0) return url.substring(0, apiIndex) + PATH
        val uri = runCatching { URI(url) }.getOrNull() ?: return ""
        if (uri.scheme == null || uri.rawAuthority == null) return ""
        return "${uri.scheme}://${uri.rawAuthority}$PATH"
    }
}

data class DeviceStatus(
    val listener: Boolean,
    val battery: Boolean,
    val overlay: Boolean,
    val screen: Boolean,
    val batt: Int,
)

object HeartbeatPayload {
    /** PayListen-compatible fields plus `sent_at` (epoch millis). */
    fun build(status: DeviceStatus, sentAtMillis: Long): String = JSONObject()
        .put("listener", status.listener)
        .put("battery", status.battery)
        .put("overlay", status.overlay)
        .put("screen", status.screen)
        .put("batt", status.batt)
        .put("sent_at", sentAtMillis)
        .toString()
}

class HeartbeatSender(
    private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val client: WebhookClient,
    private val logDao: HeartbeatLogDao,
) {
    /** Latest heartbeat per webhook id. */
    val latest: Flow<Map<String, HeartbeatLogEntity>> = logDao.observeLatest().map { logs -> logs.associateBy { it.webhookId } }

    fun history(webhookId: String, limit: Int = 50): Flow<List<HeartbeatLogEntity>> = logDao.observe(webhookId, limit)

    /** Sends one heartbeat to every webhook that has it enabled. Failures never throw. */
    suspend fun sendAll() {
        val settings = settingsRepository.settings.first()
        val targets = settings.webhooks.filter { it.heartbeatEnabled }
        if (targets.isEmpty()) return
        val now = System.currentTimeMillis()
        val status = deviceStatus(settings.qrisHookActive)
        val payload = HeartbeatPayload.build(status, now)
        targets.forEach { endpoint ->
            val result = client.sendHeartbeat(endpoint, payload)
            runCatching { logDao.insert(HeartbeatLogEntity.from(endpoint.id, status, result, now)) }
        }
        runCatching { logDao.deleteOlderThan(now - HeartbeatLogEntity.RETENTION_MS) }
    }

    private fun deviceStatus(qrisHookActive: Boolean): DeviceStatus {
        val power = context.getSystemService(PowerManager::class.java)
        val batteryManager = context.getSystemService(BatteryManager::class.java)
        return DeviceStatus(
            listener = qrisHookActive && NotificationAccessHelper.isGranted(context),
            battery = power?.isIgnoringBatteryOptimizations(context.packageName) == true,
            overlay = Settings.canDrawOverlays(context),
            screen = power?.isInteractive == true,
            batt = batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1,
        )
    }
}
