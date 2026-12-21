# Merchants

## Supported merchants

| Merchant | Package name |
| --- | --- |
| BRI Merchant | `id.co.bri.merchant` |
| GoPay Merchant | `com.gojek.gopaymerchant` |
| DANA Bisnis | `id.dana` |
| InterActive QRIS | `com.interactive.qrisid` |

If multiple selected parsers can handle the same notification, every valid event is added to the webhook queue. Your app is not listed? See [Requesting a new merchant](#requesting-a-new-merchant).

## Requesting a new merchant

Notification formats differ between apps and app versions. To get a new merchant supported, share a debug payload through a GitHub issue.

```mermaid
flowchart LR
    A[Enable Debug Mode] --> B[Select merchant app]
    B --> C[Trigger QRIS<br/>notification]
    C --> D[Debug Logs →<br/>Request support]
    D --> E[Review and redact<br/>payload]
    E --> F[Open prefilled<br/>GitHub issue]
    F --> G[Submit issue]
```

1. Enable notification access for QRISMON.
2. Open QRISMON and turn on `Debug Mode`.
3. Select the merchant app to capture.
4. Trigger a real or test QRIS notification from that app.
5. Open `Debug Logs`, open the captured log, and tap `Request support`.
6. Optionally add the expected payment details.
7. Review the `Debug payload` field. Long digit sequences and emails are masked automatically by `PayloadRedactor`; replace customer names with `[NAME]`.
8. Tick the confirmation and tap `Open GitHub issue`. The app opens the [Merchant parser request](https://github.com/rdp77/qrismon/issues/new?template=merchant_parser_request.yml) form prefilled with the app name, package name, payload, QRISMON version, and Android version. Submit it with your GitHub account.

If the payload is too long for a link, the app copies it to the clipboard; paste it into the `Debug payload` field.

> [!WARNING]
> GitHub issues are public. Automatic masking cannot detect customer names. Check the payload before submitting, and prefer a test notification.

## Adding a merchant parser

Create a class that extends `MerchantParser` and register it in `MerchantRegistry.builtInParsers`:

```kotlin
object ExampleMerchantParser : MerchantParser() {
    override val merchantId = "merchant_id"
    override val displayName = "Merchant Name"
    override val merchantPackages = listOf("package.name.merchant")

    private val successKeywords = listOf("qris", "success", "paid")
    private val ignoreKeywords = listOf("failed", "refund", "promo")

    override fun parse(notification: ObservedNotification): QrisPaymentEvent? {
        // Implement merchant-specific parsing here.
        return null
    }
}
```

Code lives in `app/src/main/java/io/github/rdp77/qrismon/merchant/`. Use existing parsers (for example `GoPayMerchantParser.kt`) and their tests in `app/src/test/.../merchant/` as reference. Run `./gradlew testDebugUnitTest` before opening a pull request.
