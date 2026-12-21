#!/usr/bin/env bash
# Build an APK and copy it to dist/.
# Usage: scripts/build-apk.sh [debug|release]   (default: debug)
# Release signing reads ANDROID_KEYSTORE_PATH, ANDROID_KEYSTORE_PASSWORD,
# ANDROID_KEY_ALIAS, ANDROID_KEY_PASSWORD from the environment. Without them,
# release is signed with the debug key (Flutter default): runs, but cannot
# update an installed CI-signed APK.
set -euo pipefail
cd "$(dirname "$0")/.."

TYPE=${1:-debug}
case "$TYPE" in
  debug) TASK=assembleDebug ;;
  release) TASK=assembleRelease ;;
  *) echo "Usage: $0 [debug|release]" >&2; exit 1 ;;
esac

# Version from the latest vX.Y.Z or X.Y.Z tag (override with ANDROID_VERSION_NAME).
TAG=$(git describe --tags --abbrev=0 --match 'v[0-9]*.*.*' --match '[0-9]*.*.*' 2>/dev/null || true)
export ANDROID_VERSION_NAME=${ANDROID_VERSION_NAME:-${TAG#v}}
[ -n "$ANDROID_VERSION_NAME" ] && echo "Version: $ANDROID_VERSION_NAME"

./gradlew testDebugUnitTest "$TASK"

mkdir -p dist
for apk in app/build/outputs/apk/"$TYPE"/*.apk; do
  cp "$apk" dist/
  echo "APK: dist/$(basename "$apk")"
done
