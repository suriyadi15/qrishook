# Active and Debug Mode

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
