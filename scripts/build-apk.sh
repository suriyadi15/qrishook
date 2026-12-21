#!/usr/bin/env bash
# Build an APK and copy it to dist/.
# Usage: scripts/build-apk.sh [debug|release]   (default: debug)
# Release signing reads ANDROID_KEYSTORE_PATH, ANDROID_KEYSTORE_PASSWORD,
# ANDROID_KEY_ALIAS, ANDROID_KEY_PASSWORD from the environment.
set -euo pipefail
cd "$(dirname "$0")/.."

TYPE=${1:-debug}
case "$TYPE" in
  debug) TASK=assembleDebug ;;
  release) TASK=assembleRelease ;;
  *) echo "Usage: $0 [debug|release]" >&2; exit 1 ;;
esac

./gradlew testDebugUnitTest "$TASK"

mkdir -p dist
for apk in app/build/outputs/apk/"$TYPE"/*.apk; do
  cp "$apk" dist/
  echo "APK: dist/$(basename "$apk")"
done
