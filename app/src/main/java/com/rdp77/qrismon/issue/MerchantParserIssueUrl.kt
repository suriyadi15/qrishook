package io.github.suriyadi15.qrishook.issue

import android.net.Uri

data class MerchantParserRequestInfo(
    val appVersion: String,
    val androidVersion: String,
    val merchantAppName: String,
    val packageName: String,
    val debugPayload: String,
    val expectedDetails: String = "",
)

/** Builds a prefilled GitHub issue URL for `.github/ISSUE_TEMPLATE/merchant_parser_request.yml`. */
object MerchantParserIssueUrl {
    private const val NEW_ISSUE_URL = "https://github.com/suriyadi15/qrishook/issues/new"

    /** Payloads longer than this are left out of the URL (browsers/GitHub reject very long URLs). */
    const val MAX_PAYLOAD_IN_URL = 4_000

    fun fields(info: MerchantParserRequestInfo): List<Pair<String, String>> = listOf(
        "template" to "merchant_parser_request.yml",
        "title" to "[Merchant Parser] ${info.merchantAppName}",
        "merchant_app_name" to info.merchantAppName,
        "package_name" to info.packageName,
        "expected_payment_details" to info.expectedDetails.trim(),
        "debug_payload" to if (payloadFitsUrl(info.debugPayload)) info.debugPayload else "",
        "qris_hook_version" to info.appVersion,
        "android_version" to info.androidVersion,
    )

    fun payloadFitsUrl(payload: String) = payload.length <= MAX_PAYLOAD_IN_URL

    fun build(info: MerchantParserRequestInfo): String =
        Uri.parse(NEW_ISSUE_URL).buildUpon().apply {
            fields(info).forEach { (key, value) -> appendQueryParameter(key, value) }
        }.build().toString()
}
