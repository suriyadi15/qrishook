# Test Event and Payment Simulation

## Test event

**Send test** posts a sample event to the URL you typed. It has the same shape as a payment, but `type` is `qris.webhook.test` and `merchant_id` is `test`, so receivers that filter on `type` will not record it as a real payment. The result appears in History with a **Test** badge and is never retried.

## Payment simulation

The **Webhook** tab can fake a Rp1 payment for each selected merchant. QRISMON must be active and Debug Mode off.

| Button | Path | Sent to webhook? |
| --- | --- | --- |
| **Simulate In** | fake notification → parser → History (status `Skipped`) | No |
| **Simulate Out** | ready event → webhook | Yes |
| **Simulate All** | fake notification → parser → History → webhook | Yes |

Simulated webhook events use `type: qris.payment.simulated` and show a **Simulation** badge in History.
