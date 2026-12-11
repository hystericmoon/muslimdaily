#!/usr/bin/env bash
# One time only, on the owner's Mac: makes the secret sideload signing key and the lineage that
# hands the app over to it from the public app/debug.keystore. See docs/release.md,
# "Sideload signing key".
#
#   tools/make_sideload_key.sh ~/adwam-keys
#
# Writes <dir>/adwam-sideload.jks (SECRET: back it up twice, never commit it; if it is lost, the
# app can never be updated again) and app/signing/sideload-lineage.bin (not secret; commit it).
set -euo pipefail

dir=${1:?usage: make_sideload_key.sh <folder outside the repo>}
root=$(cd "$(dirname "$0")/.." && pwd)
ks="$dir/adwam-sideload.jks"
lineage="$root/app/signing/sideload-lineage.bin"
case "$(cd "$dir" 2>/dev/null && pwd || echo "$dir")" in "$root"*) echo "Keep the key outside the repo" >&2; exit 1;; esac
[[ -e "$ks" ]] && { echo "$ks already exists; not overwriting it" >&2; exit 1; }
[[ -e "$lineage" ]] && { echo "$lineage already exists; not overwriting it" >&2; exit 1; }

sdk=${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Library/Android/sdk}}
apksigner=${APKSIGNER:-$(ls -d "$sdk"/build-tools/*/apksigner 2>/dev/null | sort -V | tail -1)}
[[ -x "$apksigner" ]] || { echo "apksigner not found; set APKSIGNER or ANDROID_HOME" >&2; exit 1; }

mkdir -p "$dir" "$(dirname "$lineage")"
read -r -s -p "New key password (at least 12 characters; save it in your password manager): " pass; echo
[[ ${#pass} -ge 12 ]] || { echo "Too short" >&2; exit 1; }
read -r -s -p "Again: " pass2; echo
[[ "$pass" == "$pass2" ]] || { echo "Passwords differ" >&2; exit 1; }
export SIDELOAD_KS_PASS="$pass"

keytool -genkeypair -keystore "$ks" -storetype PKCS12 -alias adwam -keyalg RSA -keysize 4096 \
  -validity 36500 -dname "CN=Adwam" -storepass:env SIDELOAD_KS_PASS -keypass:env SIDELOAD_KS_PASS

"$apksigner" rotate --out "$lineage" \
  --old-signer --ks "$root/app/debug.keystore" --ks-pass pass:android --ks-key-alias androiddebugkey \
    --set-installed-data true --set-shared-uid false --set-permission false --set-rollback false --set-auth false \
  --new-signer --ks "$ks" --ks-pass env:SIDELOAD_KS_PASS --ks-key-alias adwam

echo
echo "Done."
echo "  Secret key: $ks  (copy it to two safe places now)"
echo "  Lineage:    $lineage  (commit it, or paste the line below to Claude)"
echo
echo "Lineage, base64 (not secret):"
base64 < "$lineage" | tr -d '\n'; echo
echo
echo "Keystore for the GitHub secret SIDELOAD_KEYSTORE (secret, paste only into GitHub):"
echo "  base64 < \"$ks\" | pbcopy"
