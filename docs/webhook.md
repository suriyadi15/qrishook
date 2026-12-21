# Webhook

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

## Multiple webhooks

You can add several webhooks and route each merchant to one of them. One webhook may receive several merchants (for example BRI and GoPay to the same server), and merchants without a choice use the **default** webhook. A merchant with neither is not sent, and the Home screen shows a warning. The event detail shows the URL that was last used.

## Example receiver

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

## Delivery and retry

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
