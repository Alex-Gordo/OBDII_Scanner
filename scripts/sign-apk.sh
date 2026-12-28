#!/usr/bin/env bash
# Signs an APK with the shared debug key, so that it installs over earlier shared builds.
# The key comes from OBD_DEBUG_KEYSTORE_BASE64 and is deleted at the end. Needs ANDROID_HOME.
# Usage: scripts/sign-apk.sh input.apk output.apk
set -euo pipefail

input=$1
output=$2
# Fingerprint of the shared certificate. Every signed APK shows it, so it is not a secret.
expected=9b3bcfcc4e07dca0ab8763a995663a30d7024020c157d0ab77ab7d2ab26fc485

apksigner=$(find "$ANDROID_HOME/build-tools" -name apksigner | sort -V | tail -n 1)
[ -n "$apksigner" ] || { echo "No apksigner under $ANDROID_HOME/build-tools."; exit 1; }

work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
base64 --decode --ignore-garbage <<<"$OBD_DEBUG_KEYSTORE_BASE64" >"$work/key" ||
    { echo "OBD_DEBUG_KEYSTORE_BASE64 is not valid base64."; exit 1; }

# These are the standard Android debug passwords, the same as in app/build.gradle.kts.
"$apksigner" sign --ks "$work/key" --ks-key-alias androiddebugkey \
    --ks-pass pass:android --key-pass pass:android --out "$work/signed.apk" "$input"

certificates=$("$apksigner" verify --print-certs "$work/signed.apk")
if ! grep -q "certificate SHA-256 digest: $expected" <<<"$certificates"; then
    echo "The APK was signed with another key. It would not install over earlier builds:"
    echo "$certificates"
    exit 1
fi
mv "$work/signed.apk" "$output"
echo "Signed $output with the shared key."
