#!/usr/bin/env bash
# Signs a sideload APK with key rotation (APK Signature Scheme v3): Android 8.x checks the old
# shared key (app/debug.keystore), Android 9+ checks the secret sideload key, and the committed
# lineage (app/signing/sideload-lineage.bin) proves the old key handed over to it. The old key
# keeps only the "installed data" and "permission" capabilities (see docs/release.md): no rollback.
#
#   tools/sign_sideload.sh <in.apk> <out.apk>
#
# Needs: SIDELOAD_KS (path to the secret keystore), SIDELOAD_KS_PASS, SIDELOAD_KEY_ALIAS,
# SIDELOAD_KEY_PASS (defaults to SIDELOAD_KS_PASS). APKSIGNER overrides the apksigner path.
# See docs/release.md, "Sideload signing key".
set -euo pipefail

in=${1:?usage: sign_sideload.sh <in.apk> <out.apk>}
out=${2:?usage: sign_sideload.sh <in.apk> <out.apk>}
root=$(cd "$(dirname "$0")/.." && pwd)
lineage="$root/app/signing/sideload-lineage.bin"
old_ks="$root/app/debug.keystore"

: "${SIDELOAD_KS:?SIDELOAD_KS is not set (path to the sideload keystore)}"
: "${SIDELOAD_KS_PASS:?SIDELOAD_KS_PASS is not set}"
: "${SIDELOAD_KEY_ALIAS:?SIDELOAD_KEY_ALIAS is not set}"
export SIDELOAD_KS_PASS
export SIDELOAD_KEY_PASS="${SIDELOAD_KEY_PASS:-$SIDELOAD_KS_PASS}"
[[ -f "$lineage" ]] || { echo "Missing $lineage" >&2; exit 1; }

apksigner=${APKSIGNER:-}
if [[ -z "$apksigner" ]]; then
  sdk=${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Library/Android/sdk}}
  apksigner=$(ls -d "$sdk"/build-tools/*/apksigner 2>/dev/null | sort -V | tail -1)
fi
[[ -x "$apksigner" ]] || { echo "apksigner not found; set APKSIGNER or ANDROID_HOME" >&2; exit 1; }

tmp=$(mktemp "${TMPDIR:-/tmp}/sideload.XXXXXX.apk")
trap 'rm -f "$tmp"' EXIT
"$apksigner" sign \
  --ks "$old_ks" --ks-pass pass:android --ks-key-alias androiddebugkey --key-pass pass:android \
  --next-signer --ks "$SIDELOAD_KS" --ks-pass env:SIDELOAD_KS_PASS \
  --ks-key-alias "$SIDELOAD_KEY_ALIAS" --key-pass env:SIDELOAD_KEY_PASS \
  --lineage "$lineage" --rotation-min-sdk-version 28 \
  --out "$tmp" "$in"

# Refuse to hand out an APK that Android 9+ would see as signed by the public key.
new_dn=$("$apksigner" verify --min-sdk-version 28 --print-certs "$tmp" | sed -n 's/.*Signer.*certificate DN: //p' | head -1)
if [[ -z "$new_dn" || "$new_dn" == *"Android Debug"* ]]; then
  echo "Signing check failed: Android 9+ signer is '$new_dn'" >&2; exit 1
fi
"$apksigner" verify --min-sdk-version 26 "$tmp"
mv "$tmp" "$out"
trap - EXIT
echo "Signed $out (Android 9+ signer: $new_dn)"
