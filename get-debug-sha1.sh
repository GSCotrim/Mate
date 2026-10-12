#!/usr/bin/env bash
set -euo pipefail

KEYSTORE="$HOME/.android/debug.keystore"

if [ ! -f "$KEYSTORE" ]; then
  echo "Debug keystore not found at $KEYSTORE — creating the standard Android debug keystore..."
  mkdir -p "$HOME/.android"
  keytool -genkeypair -v \
    -keystore "$KEYSTORE" \
    -alias androiddebugkey \
    -storepass android -keypass android \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Android Debug,O=Android,C=US"
  echo
fi

echo "=== Debug signing certificate fingerprints ==="
keytool -list -v \
  -keystore "$KEYSTORE" \
  -alias androiddebugkey \
  -storepass android -keypass android | grep -E "SHA1:|SHA256:"
