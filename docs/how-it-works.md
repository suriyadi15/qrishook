# How It Works

```mermaid
flowchart LR
    A[Merchant app<br/>notification] --> B[QRISMON<br/>NotificationListenerService]
    B --> C{Merchant parser<br/>matches?}
    C -- no --> X[Ignored]
    C -- yes --> D[(Room queue)]
    D --> E[POST JSON]
    E --> F[Your webhook]
```
