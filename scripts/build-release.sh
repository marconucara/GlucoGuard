#!/bin/bash
# Builds a signed release APK and uploads its ProGuard mapping to Sentry.
#
# Needs, all outside git:
#   ~/keys/glucoguard-release.jks             release keystore
#   Keychain item "glucoguard-release-keystore" its password
#   ~/.config/glucoguard/sentry_dsn           Sentry DSN (read by app/build.gradle.kts)
#   the Sentry CLI, logged in (`sentry auth login`), for the mapping upload
#
# Output: ~/keys/glucoguard-<version>-release.apk
set -euo pipefail

cd "$(dirname "$0")/.."

export JAVA_HOME="${JAVA_HOME:-/Applications/Android Studio.app/Contents/jbr/Contents/Home}"
export PATH="$JAVA_HOME/bin:$HOME/.local/bin:$PATH"
BUILD_TOOLS="$(ls -d "$HOME/Library/Android/sdk/build-tools/"* | sort -V | tail -1)"
SENTRY_PROJECT="evolve-productive/glucoguard"

./gradlew clean --console=plain -q

# A fresh UUID per build, embedded in the APK and used for the mapping upload
UUID="$(uuidgen | tr '[:upper:]' '[:lower:]')"
mkdir -p app/build/generated/sentry/assets
echo "io.sentry.ProguardUuids=$UUID" > app/build/generated/sentry/assets/sentry-debug-meta.properties

./gradlew assembleRelease --console=plain -q

VERSION="$(sed -n 's/.*versionName = "\(.*\)"/\1/p' app/build.gradle.kts)"
OUT="$HOME/keys/glucoguard-$VERSION-release.apk"
KS_PASS="$(security find-generic-password -s glucoguard-release-keystore -w)" \
  "$BUILD_TOOLS/apksigner" sign \
    --ks "$HOME/keys/glucoguard-release.jks" --ks-key-alias glucoguard \
    --ks-pass env:KS_PASS --key-pass env:KS_PASS \
    --out "$OUT" app/build/outputs/apk/release/app-release-unsigned.apk
echo "Signed APK: $OUT"

if command -v sentry >/dev/null && sentry auth status >/dev/null 2>&1; then
  sentry proguard upload "$SENTRY_PROJECT" app/build/outputs/mapping/release/mapping.txt --uuid "$UUID"
  echo "ProGuard mapping uploaded (UUID $UUID)"
else
  echo "WARNING: Sentry CLI not logged in, mapping not uploaded: crash stack traces of this build stay obfuscated." >&2
  echo "Run 'sentry auth login', then: sentry proguard upload $SENTRY_PROJECT app/build/outputs/mapping/release/mapping.txt --uuid $UUID" >&2
fi
