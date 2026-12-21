package com.rdp77.qrismon.data

import com.rdp77.qrismon.webhook.WebhookUrlValidation
import com.rdp77.qrismon.webhook.WebhookUrlValidator
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

sealed interface SettingsImportResult {
    data class Success(val settings: AppSettings) : SettingsImportResult

    /** [reason] is for logs; the user sees a generic "not a valid backup" message. */
    data class Invalid(val reason: String) : SettingsImportResult
}

/**
 * Backup file format for [AppSettings]. The file holds webhook secrets, so the UI warns before
 * export. Import is strict: anything malformed rejects the whole file instead of half-restoring.
 */
object SettingsBackupCodec {
    const val FORMAT = "qrismon-settings"
    const val VERSION = 1
    const val MIME_TYPE = "application/json"
    const val FILE_NAME = "qrismon-settings.json"

    fun encode(settings: AppSettings): String {
        return JSONObject()
            .put("format", FORMAT)
            .put("version", VERSION)
            .put("webhooks", JSONArray(WebhookSettingsCodec.encodeWebhooks(settings.webhooks)))
            .put("defaultWebhookId", settings.defaultWebhookId ?: JSONObject.NULL)
            .put("merchantWebhookIds", JSONObject(settings.merchantWebhookIds))
            .put("selectedMerchantIds", JSONArray(settings.selectedMerchantIds.sorted()))
            .put("qrisHookActive", settings.qrisHookActive)
            .put("debugModeEnabled", settings.debugModeEnabled)
            .put("debugWatchedPackages", JSONArray(settings.debugWatchedPackages.sorted()))
            .toString(2)
    }

    fun decode(json: String): SettingsImportResult {
        return try {
            SettingsImportResult.Success(parse(JSONObject(json)))
        } catch (e: JSONException) {
            SettingsImportResult.Invalid("Malformed JSON: ${e.message}")
        } catch (e: IllegalArgumentException) {
            SettingsImportResult.Invalid(e.message.orEmpty())
        }
    }

    private fun parse(root: JSONObject): AppSettings {
        require(root.optString("format") == FORMAT) { "Not a QRISMON settings file" }
        val version = root.getInt("version")
        require(version in 1..VERSION) { "Unsupported version $version" }

        val webhooksArray = root.getJSONArray("webhooks")
        val webhooks = WebhookSettingsCodec.decodeWebhooks(webhooksArray.toString())
        require(webhooks.size == webhooksArray.length()) { "Webhook entry without id" }
        require(webhooks.distinctBy { it.id }.size == webhooks.size) { "Duplicate webhook id" }
        webhooks.forEach { endpoint ->
            requireUsableUrl(endpoint.url, "webhook ${endpoint.id}")
            if (endpoint.heartbeatUrl.isNotBlank()) requireUsableUrl(endpoint.heartbeatUrl, "heartbeat ${endpoint.id}")
        }

        val webhookIds = webhooks.mapTo(hashSetOf()) { it.id }
        // Drop references to webhooks that are not in the file rather than routing to nothing.
        val mapping = WebhookSettingsCodec.decodeMerchantWebhookIds(root.getJSONObject("merchantWebhookIds").toString())
            .filterValues { it in webhookIds }
        val defaultWebhookId = if (root.isNull("defaultWebhookId")) null else root.getString("defaultWebhookId").takeIf { it in webhookIds }

        return AppSettings(
            webhooks = webhooks,
            defaultWebhookId = defaultWebhookId,
            merchantWebhookIds = mapping,
            selectedMerchantIds = root.getJSONArray("selectedMerchantIds").toStringSet(),
            qrisHookActive = root.getBoolean("qrisHookActive"),
            debugModeEnabled = root.getBoolean("debugModeEnabled"),
            debugWatchedPackages = root.getJSONArray("debugWatchedPackages").toStringSet(),
        )
    }

    private fun requireUsableUrl(url: String, label: String) {
        val validation = WebhookUrlValidator.validate(url)
        require(validation == WebhookUrlValidation.Valid || validation == WebhookUrlValidation.Insecure) {
            "Invalid URL for $label"
        }
    }

    private fun JSONArray.toStringSet(): Set<String> {
        return (0 until length()).mapTo(linkedSetOf()) { getString(it) }
    }
}
