# Heartbeat

A heartbeat is a small `POST` that tells your server "this phone is alive and listening". If heartbeats stop arriving, the phone is off, offline, QRISMON was turned off, or Android killed the app, and payments may be missed. Your server can alert on that.

## Turn it on

1. Open the **Webhook** tab and edit a webhook.
2. Turn on **Heartbeat**.
3. Optional: fill **Heartbeat URL**. Leave it empty to use the derived URL (shown in the field).
4. Save. The first heartbeat is sent right away, then every 10 minutes.

Each webhook has its own switch and URL, so one phone can report to several servers.

## When it runs

```mermaid
flowchart LR
    A[QRISMON Active on] --> S[Foreground service starts]
    S --> H[Send heartbeat to every<br/>webhook with Heartbeat on]
    H --> W[Wait 10 minutes]
    W --> H
    O[QRISMON Active off] --> X[Service stops<br/>heartbeats stop]
```

Heartbeats run inside the foreground watcher service, so they only run while **QRISMON Active** is on. Doze can delay a send on an idle phone, so give your alert some slack (for example: alert when none arrives for 25 minutes).

## URL

| Heartbeat URL field | Webhook URL | Heartbeat sent to |
| --- | --- | --- |
| `https://example.com/ping` | anything | `https://example.com/ping` |
| empty | `https://example.com/api/webhook` | `https://example.com/api/pay/heartbeat` |
| empty | `https://example.com/hooks/qris` | `https://example.com/api/pay/heartbeat` |

When empty, the URL is derived PayListen-style: everything before the last `/api/` of the webhook URL plus `/api/pay/heartbeat`, or the origin plus `/api/pay/heartbeat` when the URL has no `/api/`. The webhook's `X-Webhook-Secret` header is sent too.

## Payload

```json
{ "listener": true, "battery": true, "overlay": false, "screen": true, "batt": 87, "sent_at": 1766299200000 }
```

| Field | Meaning |
| --- | --- |
| `listener` | QRISMON Active is on **and** notification access is granted. `false` means payments will not be detected. |
| `battery` | App is exempt from battery optimization. `false` raises the risk that Android kills the app. |
| `overlay` | Draw-over-other-apps permission is granted. |
| `screen` | Screen is on. |
| `batt` | Battery percent, `-1` if unknown. |
| `sent_at` | Send time, epoch milliseconds. |

Fields match PayListen, so a PayListen server accepts it as is.

## Failures and history

- A failed heartbeat is not retried; the next one comes 10 minutes later.
- Heartbeats never block or delay payment delivery.
- Every send, success or failure, is stored on the phone for 7 days. See it in **History** with the **Heartbeat** filter: time, HTTP code or error, listener state, battery level.

## Example receiver

```ts
// Hono: remember the last heartbeat per secret, alert from a cron job
app.post("/api/pay/heartbeat", async (c) => {
  if (c.req.header("X-Webhook-Secret") !== process.env.WEBHOOK_SECRET) return c.json({}, 401);
  const hb = await c.req.json();
  await db.saveHeartbeat({ at: Date.now(), listener: hb.listener, batt: hb.batt });
  return c.json({ ok: true });
});
```

Reply with any 2xx. The response body is ignored.
