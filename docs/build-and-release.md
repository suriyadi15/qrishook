# Build and Release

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

## Automated releases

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
