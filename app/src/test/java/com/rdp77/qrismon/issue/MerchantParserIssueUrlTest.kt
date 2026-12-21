package io.github.suriyadi15.qrishook.issue

import org.junit.Assert.assertEquals
import org.junit.Test

class MerchantParserIssueUrlTest {
    private val info = MerchantParserRequestInfo(
        appVersion = "1.2.3",
        androidVersion = "Android 14, Google Pixel 7",
        merchantAppName = "InterActive QRIS",
        packageName = "com.interactive.qrisid",
        debugPayload = "{\"a\":1}",
        expectedDetails = "  Amount: Rp10.000  ",
    )

    @Test
    fun `maps info to issue template fields`() {
        val fields = MerchantParserIssueUrl.fields(info).toMap()

        assertEquals("merchant_parser_request.yml", fields["template"])
        assertEquals("InterActive QRIS", fields["merchant_app_name"])
        assertEquals("com.interactive.qrisid", fields["package_name"])
        assertEquals("Amount: Rp10.000", fields["expected_payment_details"])
        assertEquals("{\"a\":1}", fields["debug_payload"])
        assertEquals("1.2.3", fields["qris_hook_version"])
        assertEquals("Android 14, Google Pixel 7", fields["android_version"])
    }

    @Test
    fun `omits payload that is too long for a URL`() {
        val long = "x".repeat(MerchantParserIssueUrl.MAX_PAYLOAD_IN_URL + 1)
        val fields = MerchantParserIssueUrl.fields(info.copy(debugPayload = long)).toMap()

        assertEquals("", fields["debug_payload"])
    }
}
