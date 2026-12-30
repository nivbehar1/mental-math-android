#!/usr/bin/env bash
# Sign a release APK with APK Signature Scheme v3 key rotation.
# Modes:
#   production  requires RELEASE_SIGNING_KEY and a pinned certificate fingerprint
#   throwaway   generates a temporary key; never uses the production secret
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
MODE=""
UNSIGNED=""
OUT=""
PIN_FILE="$ROOT/signing/release-cert.sha256"
OLD_KEYSTORE="$ROOT/app/debug.keystore"
OLD_ALIAS="androiddebugkey"
OLD_CERT_SHA256="03973242630da68bbddbb2573eb1c184c0bc4264c31e4d3b862166d32a75edb3"
NEW_ALIAS="release"
NEW_PASS="mental-math-release"
MIN_SDK=33

usage() {
  echo "Usage: $0 --mode production|throwaway --in unsigned.apk --out signed.apk [--pin-file path]" >&2
  exit 1
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --mode) MODE="${2:-}"; shift 2 ;;
    --in) UNSIGNED="${2:-}"; shift 2 ;;
    --out) OUT="${2:-}"; shift 2 ;;
    --pin-file) PIN_FILE="${2:-}"; shift 2 ;;
    *) usage ;;
  esac
done

[[ "$MODE" == "production" || "$MODE" == "throwaway" ]] || usage
[[ -n "$UNSIGNED" && -f "$UNSIGNED" ]] || { echo "Missing unsigned APK: $UNSIGNED" >&2; exit 1; }
[[ -n "$OUT" ]] || usage

find_build_tool() {
  local name="$1"
  if command -v "$name" >/dev/null 2>&1; then
    command -v "$name"
    return
  fi
  local sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
  if [[ -z "$sdk" && -f "$ROOT/local.properties" ]]; then
    sdk="$(awk -F= '/^sdk.dir=/{print $2; exit}' "$ROOT/local.properties")"
  fi
  if [[ -n "$sdk" ]]; then
    local candidate
    candidate="$(ls -1d "$sdk"/build-tools/*/"$name" 2>/dev/null | sort -V | tail -n1 || true)"
    if [[ -n "$candidate" ]]; then
      echo "$candidate"
      return
    fi
  fi
  echo "Could not find $name. Set ANDROID_HOME to an SDK with build-tools." >&2
  exit 1
}

APKSIGNER="$(find_build_tool apksigner)"
ZIPALIGN="$(find_build_tool zipalign)"

WORKDIR="$(mktemp -d "${TMPDIR:-/tmp}/mental-math-sign.XXXXXX")"
cleanup() {
  rm -rf "$WORKDIR"
}
trap cleanup EXIT

NEW_KEYSTORE="$WORKDIR/release.p12"
LINEAGE="$WORKDIR/lineage.bin"
ALIGNED="$WORKDIR/aligned.apk"

normalize_fingerprint() {
  tr '[:upper:]' '[:lower:]' | tr -d ': \n\r'
}

cert_sha256_from_keystore() {
  local ks="$1" pass="$2" alias="$3"
  keytool -list -v -keystore "$ks" -storepass "$pass" -alias "$alias" \
    | awk -F'SHA256: ' '/SHA256:/{gsub(":", "", $2); print tolower($2); exit}'
}

if [[ "$MODE" == "production" ]]; then
  if [[ -z "${RELEASE_SIGNING_KEY:-}" ]]; then
    echo "RELEASE_SIGNING_KEY is missing. Refusing to sign a release." >&2
    exit 1
  fi
  if [[ ! -f "$PIN_FILE" ]]; then
    echo "Missing certificate pin file: $PIN_FILE" >&2
    exit 1
  fi
  PIN="$(normalize_fingerprint < "$PIN_FILE")"
  if [[ "$PIN" == "unset" || -z "$PIN" ]]; then
    echo "signing/release-cert.sha256 is unset. Pin the release certificate before publishing." >&2
    exit 1
  fi
  if [[ ! "$PIN" =~ ^[0-9a-f]{64}$ ]]; then
    echo "signing/release-cert.sha256 must be 64 lowercase hex characters." >&2
    exit 1
  fi
  if ! printf '%s' "$RELEASE_SIGNING_KEY" | tr -d ' \n\r' | base64 -d > "$NEW_KEYSTORE" 2>/dev/null; then
    echo "RELEASE_SIGNING_KEY is not valid Base64." >&2
    exit 1
  fi
  if ! keytool -list -keystore "$NEW_KEYSTORE" -storepass "$NEW_PASS" -alias "$NEW_ALIAS" >/dev/null 2>&1; then
    echo "RELEASE_SIGNING_KEY did not open as the expected PKCS#12 release keystore." >&2
    exit 1
  fi
else
  unset RELEASE_SIGNING_KEY || true
  PIN=""
  keytool -genkeypair \
    -keystore "$NEW_KEYSTORE" \
    -storetype PKCS12 \
    -alias "$NEW_ALIAS" \
    -keyalg RSA \
    -keysize 2048 \
    -validity 2 \
    -storepass "$NEW_PASS" \
    -keypass "$NEW_PASS" \
    -dname "CN=Mental Math CI Throwaway, O=Mental Math, C=US" \
    >/dev/null
fi

NEW_CERT_SHA256="$(cert_sha256_from_keystore "$NEW_KEYSTORE" "$NEW_PASS" "$NEW_ALIAS")"
if [[ ! "$NEW_CERT_SHA256" =~ ^[0-9a-f]{64}$ ]]; then
  echo "Failed to read the new signing certificate fingerprint." >&2
  exit 1
fi
if [[ "$MODE" == "production" && "$NEW_CERT_SHA256" != "$PIN" ]]; then
  echo "Release certificate $NEW_CERT_SHA256 does not match pin $PIN." >&2
  exit 1
fi
if [[ "$NEW_CERT_SHA256" == "$OLD_CERT_SHA256" ]]; then
  echo "Refusing to sign with the old public debug certificate." >&2
  exit 1
fi

if [[ ! -f "$OLD_KEYSTORE" ]]; then
  echo "Missing old keystore needed to build the rotation lineage: $OLD_KEYSTORE" >&2
  exit 1
fi

export OLD_KS_PASS="android"
export NEW_KS_PASS="$NEW_PASS"

"$APKSIGNER" rotate --out "$LINEAGE" \
  --old-signer --ks "$OLD_KEYSTORE" --ks-pass env:OLD_KS_PASS --ks-key-alias "$OLD_ALIAS" \
  --set-installed-data true \
  --set-shared-uid false \
  --set-permission true \
  --set-rollback false \
  --set-auth false \
  --new-signer --ks "$NEW_KEYSTORE" --ks-pass env:NEW_KS_PASS --ks-key-alias "$NEW_ALIAS"

LINEAGE_DUMP="$("$APKSIGNER" lineage --in "$LINEAGE" --print-certs)"
echo "$LINEAGE_DUMP" | grep -q "Signer #1 in lineage certificate SHA-256 digest: $OLD_CERT_SHA256" \
  || { echo "Lineage does not start with the published v1.3.2 certificate." >&2; exit 1; }
echo "$LINEAGE_DUMP" | grep -q "Signer #2 in lineage certificate SHA-256 digest: $NEW_CERT_SHA256" \
  || { echo "Lineage does not end with the new release certificate." >&2; exit 1; }
if echo "$LINEAGE_DUMP" | grep -q "Has rollback capability      : true"; then
  echo "Lineage still allows rollback to an older certificate." >&2
  exit 1
fi
echo "$LINEAGE_DUMP" | grep -q "Has rollback capability      : false" \
  || { echo "Lineage rollback capability could not be confirmed as disabled." >&2; exit 1; }
echo "$LINEAGE_DUMP" | grep -q "Has installed data capability: true" \
  || { echo "Lineage does not keep installed app data across rotation." >&2; exit 1; }
# The app declares a signature permission. Android refuses the in-place update
# unless the old certificate keeps the permission capability.
echo "$LINEAGE_DUMP" | grep -q "Has permission capability    : true" \
  || { echo "Lineage does not keep the permission capability needed to update in place." >&2; exit 1; }

"$ZIPALIGN" -p -f 4 "$UNSIGNED" "$ALIGNED"
cp "$ALIGNED" "$OUT"

"$APKSIGNER" sign \
  --ks "$NEW_KEYSTORE" \
  --ks-pass env:NEW_KS_PASS \
  --ks-key-alias "$NEW_ALIAS" \
  --lineage "$LINEAGE" \
  --min-sdk-version "$MIN_SDK" \
  --v1-signing-enabled false \
  --v2-signing-enabled false \
  --v3-signing-enabled true \
  --v4-signing-enabled false \
  "$OUT"

VERIFY_DUMP="$("$APKSIGNER" verify --verbose --print-certs --min-sdk-version "$MIN_SDK" "$OUT")"
echo "$VERIFY_DUMP" | grep -q "Verified using v3 scheme (APK Signature Scheme v3): true" \
  || { echo "Signed APK is missing a v3 signature." >&2; echo "$VERIFY_DUMP" >&2; exit 1; }
# apksigner 35 prints "Signer #1 certificate SHA-256 digest:";
# apksigner 37 prints "V3.0 Signer: certificate SHA-256 digest:".
SIGNER_SHA256="$(echo "$VERIFY_DUMP" | awk '
  /certificate SHA-256 digest:/ && $0 !~ /in lineage/ {
    print $NF
    exit
  }
')"
if [[ "$SIGNER_SHA256" != "$NEW_CERT_SHA256" ]]; then
  echo "Signed APK certificate does not match the release key." >&2
  echo "$VERIFY_DUMP" >&2
  exit 1
fi
if [[ "$SIGNER_SHA256" == "$OLD_CERT_SHA256" ]]; then
  echo "Signed APK is still signed by the old public certificate." >&2
  exit 1
fi

echo "Signed $OUT"
echo "Signer SHA-256: $NEW_CERT_SHA256"
echo "Mode: $MODE"
