#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
FRONTEND="$ROOT/frontend"
DEFINES_FILE="${DEFINES_FILE:-$ROOT/app-live.defines.json}"
MODE="${MODE:-run}"
HEALTH_URL="https://mate-backend-bgl7.onrender.com/health"

if [ ! -f "$DEFINES_FILE" ]; then
  echo "ERROR: live defines file not found: $DEFINES_FILE"
  echo "Create it from the template, then fill in the values:"
  echo "  cp \"$ROOT/app-live.defines.json.example\" \"$DEFINES_FILE\""
  echo "SENTRY_DSN is the mate-app project DSN (leave empty to run with Sentry off)."
  exit 1
fi

echo "==> Live config: $DEFINES_FILE"
echo "==> If the backend has been idle, warm it first (free tier cold start): $HEALTH_URL"

cd "$FRONTEND"
flutter pub get

case "$MODE" in
  run)
    if [ -n "${DEVICE:-}" ]; then
      flutter run -d "$DEVICE" --dart-define-from-file="$DEFINES_FILE"
    else
      flutter run --dart-define-from-file="$DEFINES_FILE"
    fi
    ;;
  build-apk)
    flutter build apk --release --dart-define-from-file="$DEFINES_FILE"
    echo "==> APK: $FRONTEND/build/app/outputs/flutter-apk/app-release.apk"
    echo "==> Distribute to testers via Firebase App Distribution (see docs/app-distribution.md)."
    ;;
  *)
    echo "ERROR: unknown MODE '$MODE' (use MODE=run or MODE=build-apk)"
    exit 1
    ;;
esac
