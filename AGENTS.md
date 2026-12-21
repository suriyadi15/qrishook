# AGENTS.md — QRISMON

Rules for any AI agent (or human) changing this repo. Write code the way a senior Android engineer would: small, explicit, tested, and easy to review.

## Project context

- Android app, Kotlin + Jetpack Compose, Room, WorkManager. Package `com.rdp77.qrismon`.
- Layers under `app/src/main/java/com/rdp77/qrismon/`: `domain` (pure logic), `data` (Room, settings), `notification` / `merchant` (parsing incoming notifications), `webhook` / `worker` (delivery, retry, heartbeat), `ui` (Compose), `AppGraph.kt` (manual DI).
- Display name is **QRISMON**; keep class/package names as-is unless asked.

## Core principles

Every change must be:

- **Readable:** code reads top-down like plain prose. A new contributor understands a function without jumping across files. Clear names beat clever tricks.
- **Maintainable:** easy to change safely. Low coupling, one responsibility per class or function, no duplicated logic, and tests that catch regressions.
- **Simple (not over-engineered):** pick the simplest solution that works today (KISS, YAGNI). No speculative abstractions, generic frameworks, or deep inheritance. Add an interface only when there is a second implementation or a test needs it. Keep nesting shallow by using early returns.
- **Robust:** handle edge cases and failures explicitly (null, empty, malformed input, network down, process death). Fail safely and visibly, never silently. Validate inputs at boundaries and keep invariants in one place.

When these conflict, prefer simple and readable code over a clever optimization unless a measured problem says otherwise.

## Workflow

1. **Understand before editing.** Read the code you're changing and its callers. Don't guess an API; check it.
2. **Keep changes small and focused.** One concern per change. No drive-by refactors, renames, or reformatting of unrelated code.
3. **Verify before claiming done:** `./gradlew testDebugUnitTest` (and `assembleDebug` for build-affecting changes). Report real results, including failures. Say plainly when something was not tested on a device.
4. **Don't commit, tag, or push** unless the user asks. Never commit secrets (keystores, `ANDROID_KEY*` values, `.env`, `local.properties`).
5. After changing code, run `graphify update .`.

## Architecture

- **Dependencies point inward:** `ui` → `domain`/`data`; `domain` has no Android imports and stays unit-testable.
- **Single source of truth.** Real notifications and simulations go through the same pipeline (`NotificationProcessor.handle`). Don't fork logic for "test" paths.
- **UI is state-driven.** Composables take state + callbacks; no business logic, DB, or network calls inside composables. ViewModel exposes `StateFlow`, the UI collects it with lifecycle awareness.
- **Use the existing DI (`AppGraph`).** No new global singletons or `object` holding mutable state.
- Put a new feature where similar code already lives; follow the package's existing patterns before inventing new ones.

## Kotlin style

- Prefer `val`, immutable data classes, and `sealed` types for state/results over flags and nullable soup.
- No `!!`. Handle null explicitly (`?:`, early return, `requireNotNull` with a message where it's truly a bug).
- Model errors: return `Result`/sealed outcomes for expected failures; throw only for programmer errors. Never swallow exceptions silently — log with context or surface to the user.
- Never catch `CancellationException` without rethrowing.
- Functions do one thing; keep them short. Extract when a block needs a comment to explain *what* it does.
- Names describe intent (`pendingDeliveries`, not `list2`). No abbreviations except well-known ones (`url`, `id`).
- No magic numbers/strings: use named constants; user-facing text goes in `strings.xml` (**both EN and ID**).
- Comments explain *why*, not *what*. Delete dead code instead of commenting it out.
- Follow the official Kotlin coding conventions; keep formatting consistent with surrounding code.

## Coroutines & concurrency

- Use structured concurrency: `viewModelScope`, `lifecycleScope`, or a scope injected via `AppGraph`. No `GlobalScope`.
- IO/DB work on `Dispatchers.IO` (inject dispatchers where testability matters). Never block the main thread.
- Background work that must survive process death goes through WorkManager, not ad-hoc threads.

## Data & persistence

- Every Room schema change: bump the DB version **and** add an explicit `Migration` (`MIGRATION_X_Y`) plus a test. Never use destructive migration.
- Avoid N+1 queries; fetch with joins or batched queries.
- Keep retention/cleanup bounded (logs, attempts, heartbeats) so the DB can't grow forever.

## Networking & webhooks

- Always set timeouts. Retries use backoff and are idempotent (dedupe keys), never infinite.
- Validate URLs and user input at the boundary; show a clear error instead of crashing.
- Never log secrets, tokens, or full payment payloads at release log levels.

## Notification parsing

- Merchant parsers must be strict: match the known format, reject everything else. A false positive (fake payment) is worse than a miss.
- Every new or changed parser needs unit tests with real-looking sample notifications, including negative cases.
- Amounts go through `AmountParser.normalize()`; don't hand-roll number parsing.

## Compose UI

- Stateless composables with `Modifier` as the first optional parameter; hoist state.
- Use `MaterialTheme` tokens (colors, typography, spacing) instead of hardcoded values.
- Provide `contentDescription` for meaningful icons; keep touch targets ≥ 48dp.
- Use stable keys in `LazyColumn` items.

## Testing

- New logic ships with unit tests; bug fixes start with a failing test that reproduces the bug.
- Test behavior, not implementation details. Use fakes over mocks where easy.
- Tests must be deterministic: no real network, no real clock (inject time), no sleeps.

## Security & privacy

- Least privilege: don't add permissions unless required, and explain why in the change.
- No user contact data in issue URLs, logs, or webhook payloads beyond what the feature needs.
- Release builds must stay signable with the CI keystore; don't change `applicationId` or signing config without being asked.

## Build & dependencies

- Don't add a dependency for something a few lines of code can do. Justify new deps.
- Keep versions in the Gradle version catalog; don't hardcode versions in module scripts.
- Versioning comes from tags (`versionCode = MAJOR*10000 + MINOR*100 + PATCH`); don't hand-edit it.

## Communication

- Explain trade-offs briefly when there's more than one reasonable approach.
- Point out risks (migrations, breaking changes, untested device paths) up front.
