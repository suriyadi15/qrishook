# Backup and restore settings

Export your settings to a JSON file and import it on another phone (or after a reinstall), so you don't have to re-enter every webhook.

> [!WARNING]
> The backup file contains your webhook **secrets** in plain text. Keep it private. Don't post it in issues or chats.

## What is included

| Included | Not included |
| --- | --- |
| Webhooks (name, URL, secret, heartbeat switch and URL) | History (payments, webhook sends, heartbeats) |
| Default webhook | Debug logs |
| Merchant → webhook routing | Language (Android stores it per app) |
| Selected merchants | Notification access and battery permissions |
| `QRISMON Active` and Debug Mode, plus watched debug apps | |

## Export

1. Open the **Settings** tab.
2. In **Backup settings**, tap **Export**.
3. Choose where to save `qrismon-settings.json` (Downloads, Drive, and so on).

## Import

1. Copy the file to the target phone.
2. Open **Settings** → **Backup settings** → **Import**.
3. Confirm **Replace current settings?**, then pick the file.

Import **replaces** all current webhooks, routing, and modes. History is not changed. Notification access must still be granted on the new phone (see [Setup](../README.md#setup)).

## Validation

Import is all-or-nothing. The file is rejected and nothing changes when:

- it is not JSON, or not a QRISMON settings file (`"format": "qrismon-settings"`);
- its `version` is newer than this app supports;
- a required field is missing;
- a webhook or heartbeat URL is invalid, or two webhooks share an id.

Merchant routes or a default webhook that point at a webhook missing from the file are dropped, so those merchants fall back to the default webhook.

## File format

```json
{
  "format": "qrismon-settings",
  "version": 1,
  "webhooks": [
    {
      "id": "a1b2",
      "name": "Main server",
      "url": "https://example.com/qris/webhook",
      "secret": "your-secret",
      "heartbeatEnabled": true,
      "heartbeatUrl": ""
    }
  ],
  "defaultWebhookId": "a1b2",
  "merchantWebhookIds": { "dana": "a1b2" },
  "selectedMerchantIds": ["dana"],
  "qrisHookActive": true,
  "debugModeEnabled": false,
  "debugWatchedPackages": []
}
```
