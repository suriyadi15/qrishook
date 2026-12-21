# QRISMON

QRISMON is a native Android Kotlin app that watches QRIS payment notifications from merchant apps and sends matching payment events to a webhook URL that you control.

[![Latest Release](https://img.shields.io/github/v/release/suriyadi15/qrishook?color=blue&label=Release&logo=github)](https://github.com/suriyadi15/qrishook/releases/latest)
[![Download APK](https://img.shields.io/github/downloads/suriyadi15/qrishook/latest/total?label=Download%20APK&color=green&logo=android)](https://github.com/suriyadi15/qrishook/releases/latest)
[![Total Downloads](https://img.shields.io/github/downloads/suriyadi15/qrishook/total?label=Total%20Downloads&color=brightgreen&logo=github)](https://github.com/suriyadi15/qrishook/releases)
[![Release Date](https://img.shields.io/github/release-date/suriyadi15/qrishook?label=Released)](https://github.com/suriyadi15/qrishook/releases/latest)
[![GitHub Sponsors](https://img.shields.io/github/sponsors/suriyadi15?label=Sponsor&logo=githubsponsors&color=EA4AAA)](https://github.com/sponsors/suriyadi15)
[![Trakteer](https://img.shields.io/badge/Trakteer-Traktir-BE1E2D)](https://trakteer.id/suriyadi15/tip)

[![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Min SDK](https://img.shields.io/badge/Min%20SDK-26-3DDC84)](app/build.gradle.kts)
[![Target SDK](https://img.shields.io/badge/Target%20SDK-36-3DDC84)](app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![License](https://img.shields.io/github/license/suriyadi15/qrishook?color=blue)](LICENSE)
[![Stars](https://img.shields.io/github/stars/suriyadi15/qrishook?style=flat&logo=github)](https://github.com/suriyadi15/qrishook/stargazers)
[![Issues](https://img.shields.io/github/issues/suriyadi15/qrishook)](https://github.com/suriyadi15/qrishook/issues)
[![Last Commit](https://img.shields.io/github/last-commit/suriyadi15/qrishook)](https://github.com/suriyadi15/qrishook/commits/main)

## Contents

- [Screenshots](#screenshots)
- [Features](#features)
- [Supported Merchants](#supported-merchants)
- [Setup](#setup)
- [How It Works](#how-it-works)
- [Active and Debug Mode](#active-and-debug-mode)
- [Webhook Delivery and Retry](#webhook-delivery-and-retry)
- [Webhook Payload](#webhook-payload)
- [Requesting a New Merchant](#requesting-a-new-merchant)
- [Adding a Merchant Parser](#adding-a-merchant-parser)
- [Build](#build)
- [Automated Releases](#automated-releases)
- [Privacy Policy](#privacy-policy)
- [Responsible Use and Disclaimer](#responsible-use-and-disclaimer)
- [Support](#support)
- [License](#license)

## Screenshots

<p>
  <img src=".github/images/1.jpg" alt="QRISMON screenshot 1" width="180">
  <img src=".github/images/2.jpg" alt="QRISMON screenshot 2" width="180">
  <img src=".github/images/3.jpg" alt="QRISMON screenshot 3" width="180">
  <img src=".github/images/4.jpg" alt="QRISMON screenshot 4" width="180">
  <img src=".github/images/5.jpg" alt="QRISMON screenshot 5" width="180">
  <img src=".github/images/6.jpg" alt="QRISMON screenshot 6" width="180">
  <img src=".github/images/7.jpg" alt="QRISMON screenshot 7" width="180">
</p>

## Features

- Notification monitoring with `NotificationListenerService`.
- Backend-agnostic webhook delivery using JSON `POST` requests.
- Multiple webhooks: route each merchant to its own webhook URL (several merchants can share one), each with its own optional `X-Webhook-Secret` header.
- Per-webhook heartbeat: each webhook can get a device status ping every 10 minutes (PayListen-compatible).
- Built-in English and Indonesian UI, selectable in the app or following the system language.
- Merchant-specific parsers for package matching and QRIS payment extraction.
- Duplicate notifications are ignored, and group summary or ongoing notifications are skipped.
- Local Room queue with background retry using WorkManager; every send attempt is logged.
- One History timeline for incoming payments, outgoing webhook sends, and heartbeats, with filters (All, Incoming, Outgoing, Heartbeat, Failed), search, and Clear History.
- Payment simulation (In, Out, All) to test the pipeline without a real transaction.
- Debug mode for capturing raw notification payloads from selected apps.
- Five tabs: Home (status and permissions), Webhook (webhooks, merchants, simulation), History, Debug, Settings (language, about, update check).

## Supported Merchants

| Merchant | Package name |
| --- | --- |
| BRI Merchant | `id.co.bri.merchant` |
| GoPay Merchant | `com.gojek.gopaymerchant` |
| DANA Bisnis | `id.dana` |
| InterActive QRIS | `com.interactive.qrisid` |

If multiple selected parsers can handle the same notification, every valid event is added to the webhook queue. Your app is not listed? See [Requesting a New Merchant](#requesting-a-new-merchant).

## Setup

1. **Download the APK** from [GitHub Releases](https://github.com/suriyadi15/qrishook/releases/latest) and install it (allow installs from this source).
2. **Enable notification access.** Android settings → *Notification access* → turn on **QRISMON**.
3. **Add a webhook.** Tap **Add webhook**, enter a name, URL, and optional secret (sent as `X-Webhook-Secret`). Tap **Send test** to check that your server replies with 2xx.
4. **Select merchants.** Tick the merchant apps to monitor. In the webhook editor, choose which merchants go to that webhook. Merchants without a choice use the **default** webhook.
5. **Turn on `QRISMON Active`.** Without it, no notification is processed.

> [!TIP]
> Use HTTPS in production. Debug builds allow HTTP for local testing; release builds do not.

## How It Works

```mermaid
flowchart LR
    A[Merchant app<br/>notification] --> B[QRISMON<br/>NotificationListenerService]
    B --> C{Merchant parser<br/>matches?}
    C -- no --> X[Ignored]
    C -- yes --> D[(Room queue)]
    D --> E[POST JSON]
    E --> F[Your webhook]
```

## Active and Debug Mode

`QRISMON Active` is the master switch. When it is off, no notification is processed, even if `Debug Mode` is on. Merchant selections and debug settings stay saved.

When `Debug Mode` is on (and Active is on), debug capture takes priority: notifications from selected debug packages are saved as raw payloads and webhook delivery is skipped.

```mermaid
flowchart TD
    N[Notification arrives] --> A{QRISMON Active?}
    A -- off --> I[Ignored]
    A -- on --> D{Debug Mode?}
    D -- on --> L[Save raw payload<br/>to Debug Logs]
    D -- off --> P[Parse and queue<br/>for webhook]
```

| QRISMON Active | Debug Mode | Behavior |
| --- | --- | --- |
| Off | Off | Incoming notifications are ignored. |
| Off | On | Still ignored; no debug logs are captured. |
| On | Off | Matching QRIS notifications are parsed and queued for webhook delivery. |
| On | On | Raw notifications from selected debug packages are saved; webhook delivery is skipped. |

## Webhook Delivery and Retry

QRISMON does not send webhook requests from the notification listener callback. Matching notifications are saved to the local Room database first, then QRISMON immediately attempts delivery from a background coroutine. `WebhookDeliveryWorker` is the retry and fallback path.

```mermaid
sequenceDiagram
    participant N as NotificationProcessor
    participant DB as Room queue
    participant W as Your webhook
    participant WM as WebhookDeliveryWorker
    N->>DB: insert event (Pending)
    N->>DB: mark Sending
    N->>W: POST JSON
    alt 2xx
        W-->>N: OK
        N->>DB: mark Sent
    else error / non-2xx
        W-->>N: failure
        N->>DB: mark Failed
        N->>WM: enqueue retry
        WM->>W: retry with backoff (from 30 s)
    end
```

### Status

```mermaid
stateDiagram-v2
    [*] --> Pending
    Pending --> Sending
    Sending --> Sent: 2xx
    Sending --> Failed: error / non-2xx
    Failed --> Sending: retry
    Sent --> [*]
```

| Status | Meaning |
| --- | --- |
| `Pending` | Saved and waiting to enter delivery. |
| `Sending` | Delivery is being attempted. |
| `Sent` | Webhook returned a 2xx response. |
| `Failed` | Last attempt failed; the event remains eligible for retry. |
| `Skipped` | Intentionally not sent (for example a **Simulate In** event). Never retried. |

### Retry rules

- The worker processes events with status `Pending`, `Sending`, or `Failed` (not `Sent`, `Skipped`, or test events), oldest first, in batches of up to 10.
- Non-2xx responses, network errors, invalid URLs, timeouts, and Android network security errors count as failures. They update `lastError`, `lastResponseCode`, `lastResponseMessage`, `lastResponseBody`, `lastWebhookAttemptAtMillis`, and `attempts`.
- WorkManager retries with exponential backoff starting at 30 seconds and needs a connected network.
- New retry enqueues replace the existing unique retry work.
- There is no maximum retry count; failed events stay queued until sent, History is cleared, or app data is cleared.
- Each attempt (time, HTTP code or error, URL) is stored and shown as **Delivery history** in the event detail. History groups retries of one event into a single row.

> [!NOTE]
> If a new event stays `Pending` for more than a moment, immediate delivery did not start. Make sure the merchant has a webhook (its own or the default), then tap **Retry pending** in the app.

## Webhook Payload

Each payment is sent as `POST` with `Content-Type: application/json`.

```json
{
  "event_id": "uuid",
  "type": "qris.payment.success",
  "merchant_id": "demo_merchant",
  "source_package": "com.example.merchant",
  "source_app": "Demo Merchant",
  "received_at": "2030-05-21T12:00:00+07:00",
  "notification": {
    "source_package": "com.example.merchant",
    "source_app": "Demo Merchant",
    "title": "string",
    "text": "string",
    "big_text": "string",
    "received_at": "2030-05-21T12:00:00Z"
  },
  "payment": {
    "amount": 10000,
    "currency": "IDR",
    "sender_name": "John Doe",
    "payment_source": "Demo",
    "merchant_name": null
  },
  "raw": {
    "source_package": "com.example.merchant",
    "source_app": "Demo Merchant",
    "title": "string",
    "text": "string",
    "big_text": "string",
    "received_at": "2026-05-21T12:00:00Z"
  }
}
```

If the webhook has a secret, the request includes:

```http
X-Webhook-Secret: your-secret
```

### Multiple webhooks

You can add several webhooks and route each merchant to one of them. One webhook may receive several merchants (for example BRI and GoPay to the same server), and merchants without a choice use the **default** webhook. A merchant with neither is not sent, and the Home screen shows a warning. The event detail shows the URL that was last used.

### Heartbeat

Turn on **Heartbeat** in a webhook's editor and, every 10 minutes while QRISMON is active, the app sends a `POST` to that webhook's heartbeat URL. Each webhook has its own switch and URL, so one phone can report to several servers. Leave the URL empty to derive it PayListen-style: everything before the last `/api/` of the webhook URL plus `/api/pay/heartbeat` (`https://example.com/api/webhook` → `https://example.com/api/pay/heartbeat`), or the origin plus `/api/pay/heartbeat` when the URL has no `/api/`. The same `X-Webhook-Secret` header is sent.

```json
{ "listener": true, "battery": true, "overlay": false, "screen": true, "batt": 87, "sent_at": 1766299200000 }
```

`listener` = QRISMON active and notification access granted, `battery` = battery optimization exempt, `overlay` = draw-over-apps permission, `screen` = screen on, `batt` = battery percent. Heartbeats stop when QRISMON is turned off, so the server can alert when none arrives for, say, 25 minutes. Failed heartbeats are not retried and never affect payment delivery. Every send (success or failure) is stored locally for 7 days: the **History** tab lists each one (filter **Heartbeat**) with HTTP code or error, listener state, and battery level. Doze can delay a heartbeat on an idle phone, so allow some slack.

### Test event

**Send test** posts a sample event to the URL you typed. It has the same shape as a payment, but `type` is `qris.webhook.test` and `merchant_id` is `test`, so receivers that filter on `type` will not record it as a real payment. The result appears in History with a **Test** badge and is never retried.

### Payment simulation

The **Webhook** tab can fake a Rp1 payment for each selected merchant. QRISMON must be active and Debug Mode off.

| Button | Path | Sent to webhook? |
| --- | --- | --- |
| **Simulate In** | fake notification → parser → History (status `Skipped`) | No |
| **Simulate Out** | ready event → webhook | Yes |
| **Simulate All** | fake notification → parser → History → webhook | Yes |

Simulated webhook events use `type: qris.payment.simulated` and show a **Simulation** badge in History.

### Example receiver

Reply with **2xx** so the event is marked `Sent`. Use `event_id` for idempotency, because retries can deliver an event more than once.

```ts
// server.ts (Hono)
import { Hono } from "hono";

const app = new Hono();

app.post("/qris", async (c) => {
  if (c.req.header("X-Webhook-Secret") !== process.env.WEBHOOK_SECRET) {
    return c.json({ error: "unauthorized" }, 401);
  }
  const event = await c.req.json();
  // store event.event_id, skip if it already exists
  console.log(event.payment.amount, event.payment.sender_name);
  return c.json({ ok: true });
});

export default app;
```

## Requesting a New Merchant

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
8. Tick the confirmation and tap `Open GitHub issue`. The app opens the [Merchant parser request](https://github.com/suriyadi15/qrishook/issues/new?template=merchant_parser_request.yml) form prefilled with the app name, package name, payload, QRISMON version, and Android version. Submit it with your GitHub account.

If the payload is too long for a link, the app copies it to the clipboard; paste it into the `Debug payload` field.

> [!WARNING]
> GitHub issues are public. Automatic masking cannot detect customer names. Check the payload before submitting, and prefer a test notification.

## Adding a Merchant Parser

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

Code lives in `app/src/main/java/io/github/suriyadi15/qrishook/merchant/`. Use existing parsers (for example `GoPayMerchantParser.kt`) and their tests in `app/src/test/.../merchant/` as reference. Run `./gradlew testDebugUnitTest` before opening a pull request.

## Build

Requirements: Android Studio or a configured Android SDK, and JDK 17 or newer.

```bash
./gradlew assembleDebug        # app/build/outputs/apk/debug/app-debug.apk (version 0.1.0)
./gradlew testDebugUnitTest    # unit tests
```

Shortcuts:

```bash
scripts/run-debug.sh            # build, install, launch on device, follow logcat
scripts/run-debug.sh -s SERIAL  # pick a device when several are connected
scripts/build-apk.sh            # version from latest tag; tests + debug APK → dist/
scripts/build-apk.sh release    # tests + release APK → dist/ (keystore env vars optional; without them it is signed with the debug key, like Flutter)
```

## Automated Releases

The release workflow runs only when a version tag (`vX.Y.Z` or `X.Y.Z`) is pushed. It uses the tag as the app version (versionCode = MAJOR*10000 + MINOR*100 + PATCH), builds a release APK (signed with the `ANDROID_KEYSTORE_*` secrets, or the debug key if they are missing), creates a GitHub Release with generated notes, and uploads the APK. Branch pushes do not trigger a release.

```mermaid
flowchart LR
    T[git push tag vX.Y.Z or X.Y.Z] --> B[GitHub Actions<br/>release.yml]
    B --> S[Test + build APK]
    S --> R[GitHub Release<br/>+ APK asset]
```

```bash
git tag v1.3.0
git push origin v1.3.0
```

Optional repository secrets: `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`. Without them the APK is signed with the debug key and the run shows a warning. A debug-signed APK cannot update an install signed with the release key (uninstall first, which deletes app data), so set the secrets for public releases.

On a fork, enable workflows once in the repository **Actions** tab, otherwise tag pushes do nothing.

> [!NOTE]
> Builds without a version (plain `./gradlew` or Android Studio Run) get `0.1.0` / versionCode `1` and cannot install over a release. Use the `scripts/` shortcuts, which read the latest tag.

```bash
base64 -w 0 release-keystore.jks   # value for ANDROID_KEYSTORE_BASE64
```

## Privacy Policy

QRISMON has no accounts, analytics, or tracking.

**Stays on your device:** notifications, event history, webhook send and heartbeat logs, debug logs, webhook URLs, and secrets. Payment events are sent only to the webhook URLs **you** configure. The maintainer never receives this data.

**Network requests made by the app:**

- `POST` to your own webhook and heartbeat URLs.
- GitHub API, to check for the latest release. This request carries no notification data.

**Merchant support requests:** tapping `Open GitHub issue` only opens your browser with a prefilled form. Nothing is sent until you submit the issue yourself on GitHub, under your GitHub account and [GitHub's privacy statement](https://docs.github.com/site-policy/privacy-policies/github-general-privacy-statement). The issue is public. It contains the merchant app name and package name, the payload as you edited it, the expected payment details if you filled them in, and the QRISMON and Android versions and device model. You can edit or delete your issue on GitHub at any time.

This policy may change as the app changes. The latest version is always in this README.

## Responsible Use and Disclaimer

QRISMON is provided for lawful notification monitoring and webhook automation where the user has the right and permission to access the relevant device, notifications, merchant account, and webhook endpoint.

You are solely responsible for how you configure, deploy, and use this application, including compliance with applicable laws, regulations, merchant terms, privacy obligations, and third-party service policies.

Any misuse of this application, including unauthorized access, privacy violations, data manipulation, fraudulent activity, or other unlawful use, is outside the control and responsibility of the author and contributors.

This software is provided "as is", without warranty of any kind. To the maximum extent permitted by law, the author and contributors are not liable for any claim, damage, loss, service interruption, data loss, or other liability arising from the use, misuse, inability to use, or distribution of this software.

### Trademarks

QRISMON is an independent project and is not affiliated with, endorsed by, or sponsored by Bank Indonesia, ASPI, PT Bank Rakyat Indonesia (Persero) Tbk, GoTo/GoPay, PT Espay Debit Indonesia Koe (DANA), or the InterActive QRIS provider. QRIS and all merchant app names are trademarks of their respective owners and are mentioned only to describe compatibility.

## Support

QRISMON is free and open source. If it saves you time, you can support development via [GitHub Sponsors](https://github.com/sponsors/suriyadi15) or [Trakteer](https://trakteer.id/suriyadi15/tip).

## License

QRISMON is released under the [MIT License](LICENSE).
