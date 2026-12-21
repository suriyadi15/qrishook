package com.rdp77.qrismon.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsBackupCodecTest {
    private val settings = AppSettings(
        webhooks = listOf(
            WebhookEndpoint("a", "Server A", "https://a.test/hook", "s3cret"),
            WebhookEndpoint("b", "B", "http://192.168.1.2/hook", heartbeatEnabled = true, heartbeatUrl = "https://b.test/hb"),
        ),
        defaultWebhookId = "a",
        merchantWebhookIds = mapOf("bri" to "b"),
        selectedMerchantIds = setOf("bri", "dana"),
        qrisHookActive = false,
        debugModeEnabled = true,
        debugWatchedPackages = setOf("com.example.wallet"),
    )

    @Test
    fun roundTripKeepsEverythingIncludingSecrets() {
        val result = SettingsBackupCodec.decode(SettingsBackupCodec.encode(settings))

        assertEquals(SettingsImportResult.Success(settings), result)
    }

    @Test
    fun emptySettingsRoundTrip() {
        val result = SettingsBackupCodec.decode(SettingsBackupCodec.encode(AppSettings()))

        assertEquals(SettingsImportResult.Success(AppSettings()), result)
    }

    @Test
    fun dropsMappingAndDefaultThatPointAtMissingWebhooks() {
        val json = JSONObject(SettingsBackupCodec.encode(settings))
            .put("defaultWebhookId", "gone")
            .put("merchantWebhookIds", JSONObject(mapOf("bri" to "gone", "dana" to "a")))

        val imported = (SettingsBackupCodec.decode(json.toString()) as SettingsImportResult.Success).settings

        assertNull(imported.defaultWebhookId)
        assertEquals(mapOf("dana" to "a"), imported.merchantWebhookIds)
    }

    @Test
    fun rejectsNonJson() {
        assertInvalid("not json")
    }

    @Test
    fun rejectsOtherJsonFiles() {
        assertInvalid("""{"webhooks": []}""")
    }

    @Test
    fun rejectsNewerVersion() {
        assertInvalid(JSONObject(SettingsBackupCodec.encode(settings)).put("version", 99).toString())
    }

    @Test
    fun rejectsInvalidWebhookUrl() {
        val json = SettingsBackupCodec.encode(settings).replace("https://a.test/hook", "not a url")

        assertInvalid(json)
    }

    @Test
    fun rejectsDuplicateWebhookIds() {
        val duplicated = settings.copy(webhooks = settings.webhooks + settings.webhooks.first())

        assertInvalid(SettingsBackupCodec.encode(duplicated))
    }

    @Test
    fun rejectsMissingField() {
        val json = JSONObject(SettingsBackupCodec.encode(settings)).apply { remove("qrisHookActive") }

        assertInvalid(json.toString())
    }

    private fun assertInvalid(json: String) {
        val result = SettingsBackupCodec.decode(json)
        assertTrue("expected Invalid, got $result", result is SettingsImportResult.Invalid)
    }
}
