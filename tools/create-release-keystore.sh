#!/usr/bin/env bash
# Create the permanent release PKCS#12 on a trusted machine.
# Do not run this in CI. Do not commit the keystore it writes.
set -euo pipefail

if [[ "${CI:-}" == "true" || "${GITHUB_ACTIONS:-}" == "true" ]]; then
  echo "Refusing to create the permanent release key in CI." >&2
  exit 1
fi

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
OUT="${1:-$ROOT/signing/release.p12}"
PASS="mental-math-release"
ALIAS="release"

if [[ -e "$OUT" ]]; then
  echo "Refusing to overwrite existing keystore: $OUT" >&2
  exit 1
fi

mkdir -p "$(dirname "$OUT")"
keytool -genkeypair \
  -keystore "$OUT" \
  -storetype PKCS12 \
  -alias "$ALIAS" \
  -keyalg RSA \
  -keysize 4096 \
  -validity 10000 \
  -storepass "$PASS" \
  -keypass "$PASS" \
  -dname "CN=Mental Math Release, O=Mental Math, C=US" \
  >/dev/null

FINGERPRINT="$(keytool -list -v -keystore "$OUT" -storepass "$PASS" -alias "$ALIAS" \
  | awk -F'SHA256: ' '/SHA256:/{gsub(":", "", $2); print tolower($2); exit}')"

if [[ ! "$FINGERPRINT" =~ ^[0-9a-f]{64}$ ]]; then
  echo "Failed to read certificate SHA-256 from $OUT" >&2
  exit 1
fi

echo "Wrote $OUT"
echo "Certificate SHA-256: $FINGERPRINT"
echo
echo "Put that fingerprint in signing/release-cert.sha256"
echo "Set GitHub Actions secret RELEASE_SIGNING_KEY to:"
echo "  base64 -w0 $OUT"
echo "Keep $OUT private. It is the backup of the release key."
