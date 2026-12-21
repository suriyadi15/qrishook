# QRISMON

QRISMON is a native Android Kotlin app that watches QRIS payment notifications from merchant apps and sends matching payment events to a webhook URL that you control.

[![Latest Release](https://img.shields.io/github/v/release/rdp77/qrismon?color=blue&label=Release&logo=github)](https://github.com/rdp77/qrismon/releases/latest)
[![Download APK](https://img.shields.io/github/downloads/rdp77/qrismon/latest/total?label=Download%20APK&color=green&logo=android)](https://github.com/rdp77/qrismon/releases/latest)
[![Total Downloads](https://img.shields.io/github/downloads/rdp77/qrismon/total?label=Total%20Downloads&color=brightgreen&logo=github)](https://github.com/rdp77/qrismon/releases)
[![Release Date](https://img.shields.io/github/release-date/rdp77/qrismon?label=Released)](https://github.com/rdp77/qrismon/releases/latest)
[![GitHub Sponsors](https://img.shields.io/github/sponsors/suriyadi15?label=Sponsor&logo=githubsponsors&color=EA4AAA)](https://github.com/sponsors/suriyadi15)
[![Trakteer](https://img.shields.io/badge/Trakteer-Traktir-BE1E2D)](https://trakteer.id/suriyadi15/tip)

[![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Min SDK](https://img.shields.io/badge/Min%20SDK-26-3DDC84)](app/build.gradle.kts)
[![Target SDK](https://img.shields.io/badge/Target%20SDK-36-3DDC84)](app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![License](https://img.shields.io/github/license/rdp77/qrismon?color=blue)](LICENSE)
[![Stars](https://img.shields.io/github/stars/rdp77/qrismon?style=flat&logo=github)](https://github.com/rdp77/qrismon/stargazers)
[![Issues](https://img.shields.io/github/issues/rdp77/qrismon)](https://github.com/rdp77/qrismon/issues)
[![Last Commit](https://img.shields.io/github/last-commit/rdp77/qrismon)](https://github.com/rdp77/qrismon/commits/main)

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

## Setup

1. **Download the APK** from [GitHub Releases](https://github.com/rdp77/qrismon/releases/latest) and install it (allow installs from this source).
2. **Enable notification access.** Android settings → *Notification access* → turn on **QRISMON**.
3. **Add a webhook.** In the **Webhook** tab, tap **Add webhook**, enter a name, URL, and optional secret (sent as `X-Webhook-Secret`). Tap **Send test** to check that your server replies with 2xx.
4. **Select merchants.** Tick the merchant apps to monitor. In the webhook editor, choose which merchants go to that webhook. Merchants without a choice use the **default** webhook.
5. **Turn on `QRISMON Active`** in **Home**. Without it, no notification is processed.\n6. Optional: **Simulate All** in the Webhook tab to check the full path.

> [!TIP]
> Use HTTPS in production. Debug builds allow HTTP for local testing; release builds do not.

## Documentation

| Topic | Doc |
| --- | --- |
| Notification → webhook flow | [docs/how-it-works.md](docs/how-it-works.md) |
| Active and Debug Mode | [docs/modes.md](docs/modes.md) |
| Webhook payload, multiple webhooks, retry, example receiver | [docs/webhook.md](docs/webhook.md) |
| Heartbeat | [docs/heartbeat.md](docs/heartbeat.md) |
| History | [docs/history.md](docs/history.md) |
| Test event and payment simulation | [docs/testing.md](docs/testing.md) |
| Supported merchants, requests, adding a parser | [docs/merchants.md](docs/merchants.md) |
| Build and automated releases | [docs/build-and-release.md](docs/build-and-release.md) |
| Privacy policy | [docs/privacy.md](docs/privacy.md) |
| Responsible use and disclaimer | [docs/disclaimer.md](docs/disclaimer.md) |

## Quick Build

```bash
scripts/build-apk.sh release   # tests + release APK -> dist/
```

Details: [docs/build-and-release.md](docs/build-and-release.md).

## Support

QRISMON is free and open source. If it saves you time, you can support development via [GitHub Sponsors](https://github.com/sponsors/suriyadi15) or [Trakteer](https://trakteer.id/suriyadi15/tip).

## License

QRISMON is released under the [MIT License](LICENSE).
