# Privacy Policy

QRISMON has no accounts, analytics, or tracking.

**Stays on your device:** notifications, event history, webhook send and heartbeat logs, debug logs, webhook URLs, and secrets. Payment events are sent only to the webhook URLs **you** configure. The maintainer never receives this data. A settings backup file you export (see [backup.md](backup.md)) contains your webhook URLs and secrets and goes only where you save it.

**Network requests made by the app:**

- `POST` to your own webhook and heartbeat URLs.
- GitHub API, to check for the latest release. This request carries no notification data.

**Merchant support requests:** tapping `Open GitHub issue` only opens your browser with a prefilled form. Nothing is sent until you submit the issue yourself on GitHub, under your GitHub account and [GitHub's privacy statement](https://docs.github.com/site-policy/privacy-policies/github-general-privacy-statement). The issue is public. It contains the merchant app name and package name, the payload as you edited it, the expected payment details if you filled them in, and the QRISMON and Android versions and device model. You can edit or delete your issue on GitHub at any time.

This policy may change as the app changes. The latest version is always in this file.
