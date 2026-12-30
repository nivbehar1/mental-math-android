#!/usr/bin/env bash
# Prove v1.3.2 -> rotated update keeps app data, a second new-key update works,
# and an old-key APK is rejected. Uses a throwaway release key only.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

fail() { echo "FAIL: $*" >&2; exit 1; }
pass() { echo "PASS: $*"; }

ADB="${ADB:-adb}"
WORKDIR="$(mktemp -d "${TMPDIR:-/tmp}/mental-math-upgrade.XXXXXX")"
GRADLE_BAK="$ROOT/app/build.gradle.kts.upgrade-test.bak"
cp "$ROOT/app/build.gradle.kts" "$GRADLE_BAK"
restore_tree() {
  if [[ -f "$GRADLE_BAK" ]]; then
    cp "$GRADLE_BAK" "$ROOT/app/build.gradle.kts"
    rm -f "$GRADLE_BAK"
  fi
  rm -rf "$WORKDIR"
}
trap restore_tree EXIT

read_gradle_version() {
  python3 - "$ROOT/app/build.gradle.kts" <<'PY'
import re, sys
text = open(sys.argv[1], encoding="utf-8").read()
code = re.search(r"versionCode\s*=\s*(\d+)", text)
name = re.search(r'versionName\s*=\s*"([^"]+)"', text)
if not code or not name:
    raise SystemExit("Could not read versionCode and versionName from app/build.gradle.kts")
print(code.group(1))
print(name.group(1))
PY
}

derive_version_name() {
  local base="$1"
  local delta="$2"
  python3 - "$base" "$delta" <<'PY'
import re, sys
base, delta = sys.argv[1], int(sys.argv[2])
match = re.search(r"^(.*?)(\d+)$", base)
if match:
    print(f"{match.group(1)}{int(match.group(2)) + delta}")
else:
    print(f"{base}.{delta}")
PY
}

set_gradle_version() {
  local code="$1"
  local name="$2"
  python3 - "$ROOT/app/build.gradle.kts" "$code" "$name" <<'PY'
import re, sys
path, code, name = sys.argv[1], sys.argv[2], sys.argv[3]
text = open(path, encoding="utf-8").read()
text, n_code = re.subn(r"versionCode\s*=\s*\d+", f"versionCode = {code}", text, count=1)
text, n_name = re.subn(r'versionName\s*=\s*"[^"]+"', f'versionName = "{name}"', text, count=1)
if n_code != 1 or n_name != 1:
    raise SystemExit("Could not rewrite versionCode and versionName in app/build.gradle.kts")
open(path, "w", encoding="utf-8").write(text)
PY
}

installed_version_name() {
  "$ADB" shell dumpsys package com.mentalmath.app | awk -F= '/versionName=/{print $2; exit}' | tr -d '\r'
}

dump_ui() {
  local i
  for i in $(seq 1 20); do
    "$ADB" shell rm -f /data/local/tmp/ui.xml >/dev/null 2>&1 || true
    if "$ADB" shell uiautomator dump /data/local/tmp/ui.xml >/dev/null 2>&1 \
      && "$ADB" pull /data/local/tmp/ui.xml "$WORKDIR/ui.xml" >/dev/null 2>&1 \
      && [[ -s "$WORKDIR/ui.xml" ]]; then
      return 0
    fi
    sleep 1
  done
  fail "uiautomator dump did not produce a UI hierarchy"
}

ui_has() {
  grep -q "$1" "$WORKDIR/ui.xml"
}

tap_text() {
  local text="$1"
  dump_ui
  local bounds
  bounds="$(python3 - "$WORKDIR/ui.xml" "$text" <<'PY'
import sys, xml.etree.ElementTree as ET
path, target = sys.argv[1], sys.argv[2]
root = ET.parse(path).getroot()
for node in root.iter("node"):
    if node.attrib.get("text") == target or node.attrib.get("content-desc") == target:
        print(node.attrib.get("bounds", ""))
        break
PY
)"
  [[ -n "$bounds" ]] || fail "could not find UI text '$text'"
  local x y
  read -r x y < <(python3 - "$bounds" <<'PY'
import sys, re
m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", sys.argv[1])
x1,y1,x2,y2 = map(int, m.groups())
print((x1+x2)//2, (y1+y2)//2)
PY
)
  "$ADB" shell input tap "$x" "$y"
}

wait_for_text() {
  local text="$1"
  local i
  for i in $(seq 1 30); do
    dump_ui
    if ui_has "$text"; then
      return 0
    fi
    sleep 1
  done
  fail "timed out waiting for UI text '$text'"
}

echo "Waiting for emulator"
"$ADB" wait-for-device
"$ADB" shell getprop sys.boot_completed | grep -q 1 || {
  for i in $(seq 1 60); do
    "$ADB" shell getprop sys.boot_completed 2>/dev/null | grep -q 1 && break
    sleep 2
  done
}
SDK="$("$ADB" shell getprop ro.build.version.sdk | tr -d '\r')"
[[ "$SDK" -ge 33 ]] || fail "emulator API $SDK is below 33"
pass "emulator API $SDK"

echo "Downloading published v1.3.2"
OLD_APK="$WORKDIR/mental-math-v1.3.2.apk"
curl -fsSL -o "$OLD_APK" \
  "https://github.com/nivbehar1/mental-math-android/releases/download/v1.3.2/mental-math-v1.3.2.apk"
[[ -s "$OLD_APK" ]] || fail "could not download v1.3.2"

"$ADB" uninstall com.mentalmath.app >/dev/null 2>&1 || true
"$ADB" install "$OLD_APK"
pass "installed published v1.3.2"

"$ADB" shell am start -W -n com.mentalmath.app/.MainActivity >/dev/null
wait_for_text "MENTAL MATH"
tap_text "SOUND"
sleep 1
tap_text "HAPTICS"
sleep 1
dump_ui
ui_has "MUTED" || fail "sound toggle did not persist on screen"
ui_has "STILL" || fail "haptics toggle did not persist on screen"
pass "created app data on v1.3.2 (sound muted, haptics still)"

mapfile -t GRADLE_VERSION < <(read_gradle_version)
BASE_VERSION_CODE="${GRADLE_VERSION[0]}"
BASE_VERSION_NAME="${GRADLE_VERSION[1]}"
[[ "$BASE_VERSION_CODE" =~ ^[0-9]+$ ]] || fail "invalid versionCode '$BASE_VERSION_CODE'"
[[ -n "$BASE_VERSION_NAME" ]] || fail "missing versionName"
SECOND_VERSION_CODE=$((BASE_VERSION_CODE + 1))
SECOND_VERSION_NAME="$(derive_version_name "$BASE_VERSION_NAME" 1)"
OLD_KEY_VERSION_CODE=$((BASE_VERSION_CODE + 2))
OLD_KEY_VERSION_NAME="$(derive_version_name "$BASE_VERSION_NAME" 2)"
OTHER_KEY_VERSION_CODE=$((BASE_VERSION_CODE + 3))
OTHER_KEY_VERSION_NAME="$(derive_version_name "$BASE_VERSION_NAME" 3)"

echo "Building rotation update ${BASE_VERSION_NAME} (${BASE_VERSION_CODE})"
./gradlew :app:assembleRelease --quiet
UNSIGNED="app/build/outputs/apk/release/app-release-unsigned.apk"
[[ -f "$UNSIGNED" ]] || fail "missing $UNSIGNED"

# Keep one throwaway keystore for both updates.
NEW_KEYSTORE="$WORKDIR/throwaway.p12"
keytool -genkeypair -keystore "$NEW_KEYSTORE" -storetype PKCS12 -alias release \
  -keyalg RSA -keysize 2048 -validity 2 -storepass mental-math-release -keypass mental-math-release \
  -dname "CN=Mental Math Emulator Throwaway" >/dev/null
SECRET="$(base64 -w0 "$NEW_KEYSTORE")"
PIN="$(keytool -list -v -keystore "$NEW_KEYSTORE" -storepass mental-math-release -alias release \
  | awk -F'SHA256: ' '/SHA256:/{gsub(":", "", $2); print tolower($2); exit}')"
echo "$PIN" > "$WORKDIR/pin.sha256"

RELEASE_SIGNING_KEY="$SECRET" tools/sign-release.sh --mode production --in "$UNSIGNED" \
  --out "$WORKDIR/update1.apk" --pin-file "$WORKDIR/pin.sha256"

"$ADB" install -r "$WORKDIR/update1.apk"
pass "updated in place from v1.3.2 to the rotated build"

"$ADB" shell am start -W -n com.mentalmath.app/.MainActivity >/dev/null
wait_for_text "MENTAL MATH"
dump_ui
ui_has "MUTED" || fail "sound setting was lost after the rotation update"
ui_has "STILL" || fail "haptics setting was lost after the rotation update"
VERSION="$(installed_version_name)"
[[ "$VERSION" == "$BASE_VERSION_NAME" ]] || fail "expected versionName $BASE_VERSION_NAME after update, got '$VERSION'"
pass "app data survived the rotation update"

echo "Building a second update with the same new key"
set_gradle_version "$SECOND_VERSION_CODE" "$SECOND_VERSION_NAME"
./gradlew :app:assembleRelease --quiet
cp "$GRADLE_BAK" app/build.gradle.kts
RELEASE_SIGNING_KEY="$SECRET" tools/sign-release.sh --mode production --in "$UNSIGNED" \
  --out "$WORKDIR/update2.apk" --pin-file "$WORKDIR/pin.sha256"
"$ADB" install -r "$WORKDIR/update2.apk"
VERSION="$(installed_version_name)"
[[ "$VERSION" == "$SECOND_VERSION_NAME" ]] || fail "second update did not install, versionName='$VERSION'"
"$ADB" shell am start -W -n com.mentalmath.app/.MainActivity >/dev/null
wait_for_text "MUTED"
pass "second update with the same new key installed and kept app data"

echo "Attempting an old-key update"
# Sign the current unsigned APK with only the public debug key, higher version.
OLD_ONLY="$WORKDIR/old-key.apk"
cp "$UNSIGNED" "$OLD_ONLY"
set_gradle_version "$OLD_KEY_VERSION_CODE" "$OLD_KEY_VERSION_NAME"
./gradlew :app:assembleRelease --quiet
cp "$GRADLE_BAK" app/build.gradle.kts
APKSIGNER="$(ls -1d "${ANDROID_HOME:-$HOME/android-sdk}"/build-tools/*/apksigner | sort | tail -n1)"
ZIPALIGN="$(ls -1d "${ANDROID_HOME:-$HOME/android-sdk}"/build-tools/*/zipalign | sort | tail -n1)"
"$ZIPALIGN" -p -f 4 "$UNSIGNED" "$WORKDIR/old-aligned.apk"
"$APKSIGNER" sign --ks app/debug.keystore --ks-pass pass:android --ks-key-alias androiddebugkey \
  --min-sdk-version 33 --v1-signing-enabled false "$WORKDIR/old-aligned.apk"
if "$ADB" install -r "$WORKDIR/old-aligned.apk" >"$WORKDIR/old-install.log" 2>&1; then
  fail "old-key APK installed over the rotated app"
fi
grep -qiE "INSTALL_FAILED_UPDATE_INCOMPATIBLE|signatures do not match|INSTALL_PARSE_FAILED" "$WORKDIR/old-install.log" \
  || { cat "$WORKDIR/old-install.log" >&2; fail "old-key install failed for an unexpected reason"; }
VERSION="$(installed_version_name)"
[[ "$VERSION" == "$SECOND_VERSION_NAME" ]] || fail "old-key install attempt changed the installed version to '$VERSION'"
pass "old-key APK was rejected"

echo "Attempting rotation from the old key to a different key"
OTHER="$WORKDIR/other.p12"
keytool -genkeypair -keystore "$OTHER" -storetype PKCS12 -alias release \
  -keyalg RSA -keysize 2048 -validity 2 -storepass other-pass -keypass other-pass \
  -dname "CN=Other Key" >/dev/null
set_gradle_version "$OTHER_KEY_VERSION_CODE" "$OTHER_KEY_VERSION_NAME"
./gradlew :app:assembleRelease --quiet
cp "$GRADLE_BAK" app/build.gradle.kts
"$APKSIGNER" rotate --out "$WORKDIR/other.lineage" \
  --old-signer --ks app/debug.keystore --ks-pass pass:android --ks-key-alias androiddebugkey \
  --set-installed-data true --set-shared-uid false --set-permission false --set-rollback false --set-auth false \
  --new-signer --ks "$OTHER" --ks-pass pass:other-pass --ks-key-alias release
"$ZIPALIGN" -p -f 4 "$UNSIGNED" "$WORKDIR/other-aligned.apk"
"$APKSIGNER" sign --ks "$OTHER" --ks-pass pass:other-pass --ks-key-alias release \
  --lineage "$WORKDIR/other.lineage" --min-sdk-version 33 \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  "$WORKDIR/other-aligned.apk"
if "$ADB" install -r "$WORKDIR/other-aligned.apk" >"$WORKDIR/other-install.log" 2>&1; then
  fail "APK rotated from the old key to a different key installed"
fi
VERSION="$(installed_version_name)"
[[ "$VERSION" == "$SECOND_VERSION_NAME" ]] || fail "foreign rotation changed the installed version to '$VERSION'"
pass "APK rotated from the old key to a different key was rejected"

echo "All emulator signing upgrade checks passed."
