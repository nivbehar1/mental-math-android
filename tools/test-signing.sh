#!/usr/bin/env bash
# Host-side checks for the release signing path. Uses throwaway keys only.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
UNSIGNED="${1:-}"
WORKDIR="$(mktemp -d "${TMPDIR:-/tmp}/mental-math-sign-test.XXXXXX")"
trap 'rm -rf "$WORKDIR"' EXIT

fail() { echo "FAIL: $*" >&2; exit 1; }
pass() { echo "PASS: $*"; }

if [[ -z "$UNSIGNED" ]]; then
  echo "Usage: $0 path/to/unsigned.apk" >&2
  exit 1
fi
[[ -f "$UNSIGNED" ]] || fail "missing unsigned APK $UNSIGNED"

# Production mode must fail closed when the secret is absent.
if RELEASE_SIGNING_KEY= "$ROOT/tools/sign-release.sh" --mode production --in "$UNSIGNED" --out "$WORKDIR/missing.apk" \
  >"$WORKDIR/missing.log" 2>&1; then
  fail "production signing succeeded without RELEASE_SIGNING_KEY"
fi
grep -q "RELEASE_SIGNING_KEY is missing" "$WORKDIR/missing.log" \
  || fail "missing-secret failure was not loud"
pass "production signing fails when the secret is missing"

# Production mode must fail while the pin is unset, even with a key.
THROWAWAY="$WORKDIR/throwaway.p12"
keytool -genkeypair -keystore "$THROWAWAY" -storetype PKCS12 -alias release \
  -keyalg RSA -keysize 2048 -validity 2 -storepass mental-math-release -keypass mental-math-release \
  -dname "CN=Pin Test" >/dev/null
SECRET="$(base64 -w0 "$THROWAWAY")"
if RELEASE_SIGNING_KEY="$SECRET" "$ROOT/tools/sign-release.sh" --mode production --in "$UNSIGNED" --out "$WORKDIR/unset-pin.apk" \
  >"$WORKDIR/unset-pin.log" 2>&1; then
  fail "production signing succeeded with an unset pin"
fi
grep -q "unset" "$WORKDIR/unset-pin.log" || fail "unset pin failure was not loud"
pass "production signing fails when the certificate pin is unset"

# Production mode must fail when the secret does not match the pin.
echo "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa" > "$WORKDIR/wrong.sha256"
if RELEASE_SIGNING_KEY="$SECRET" "$ROOT/tools/sign-release.sh" --mode production --in "$UNSIGNED" \
  --out "$WORKDIR/wrong-pin.apk" --pin-file "$WORKDIR/wrong.sha256" \
  >"$WORKDIR/wrong-pin.log" 2>&1; then
  fail "production signing succeeded with the wrong pin"
fi
grep -q "does not match pin" "$WORKDIR/wrong-pin.log" || fail "wrong-pin failure was not loud"
pass "production signing fails when the secret does not match the pin"

# Production mode succeeds with a matching throwaway secret and pin.
PIN="$(keytool -list -v -keystore "$THROWAWAY" -storepass mental-math-release -alias release \
  | awk -F'SHA256: ' '/SHA256:/{gsub(":", "", $2); print tolower($2); exit}')"
echo "$PIN" > "$WORKDIR/good.sha256"
RELEASE_SIGNING_KEY="$SECRET" "$ROOT/tools/sign-release.sh" --mode production --in "$UNSIGNED" \
  --out "$WORKDIR/prod.apk" --pin-file "$WORKDIR/good.sha256" \
  >"$WORKDIR/prod.log"
grep -q "Signer SHA-256: $PIN" "$WORKDIR/prod.log" || fail "production signer fingerprint was not reported"
if grep -q "$SECRET" "$WORKDIR/prod.log"; then
  fail "production signing log contained the secret"
fi
pass "production signing succeeds when the secret matches the pin"

# Throwaway mode ignores a present production secret and uses a different key.
RELEASE_SIGNING_KEY="$SECRET" "$ROOT/tools/sign-release.sh" --mode throwaway --in "$UNSIGNED" \
  --out "$WORKDIR/ci.apk" >"$WORKDIR/ci.log"
CI_PIN="$(awk '/Signer SHA-256:/{print $3; exit}' "$WORKDIR/ci.log")"
[[ "$CI_PIN" =~ ^[0-9a-f]{64}$ ]] || fail "throwaway signing did not print a fingerprint"
[[ "$CI_PIN" != "$PIN" ]] || fail "throwaway mode reused the production secret"
pass "throwaway signing ignores RELEASE_SIGNING_KEY"

# A second throwaway signature with a newly generated key is a different signer.
"$ROOT/tools/sign-release.sh" --mode throwaway --in "$UNSIGNED" --out "$WORKDIR/ci2.apk" >"$WORKDIR/ci2.log"
CI2_PIN="$(awk '/Signer SHA-256:/{print $3; exit}' "$WORKDIR/ci2.log")"
[[ "$CI2_PIN" != "$CI_PIN" ]] || fail "two throwaway runs produced the same certificate"
pass "each throwaway run creates a fresh key"

echo "All signing checks passed."
