#!/usr/bin/env bash
# Build, install, and launch the debug APK on a connected device, then follow app logs.
# Usage: scripts/run-debug.sh [-s SERIAL] [--no-log]
set -euo pipefail
cd "$(dirname "$0")/.."

PKG=io.github.suriyadi15.qrishook
LOG=1
ADB=(adb)
while [[ $# -gt 0 ]]; do
  case "$1" in
    -s) ADB+=(-s "$2"); shift 2 ;;
    --no-log) LOG=0; shift ;;
    *) echo "Unknown option: $1" >&2; exit 1 ;;
  esac
done

./gradlew installDebug
"${ADB[@]}" shell am force-stop "$PKG"
"${ADB[@]}" shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
echo "Launched $PKG"

if [[ $LOG == 1 ]]; then
  sleep 1
  PID=$("${ADB[@]}" shell pidof "$PKG" | tr -d '\r')
  echo "Logcat (pid $PID), Ctrl+C to stop"
  "${ADB[@]}" logcat --pid="$PID"
fi
