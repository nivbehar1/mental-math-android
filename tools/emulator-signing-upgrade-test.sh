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

echo "Building rotation update 1.3.3"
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
VERSION="$("$ADB" shell dumpsys package com.mentalmath.app | awk -F= '/versionName=/{print $2; exit}' | tr -d '\r')"
[[ "$VERSION" == "1.3.3" ]] || fail "expected versionName 1.3.3 after update, got '$VERSION'"
pass "app data survived the rotation update"

echo "Building a second update with the same new key"
# Bump versionCode, rebuild, then restore.
python3 - <<'PY'
from pathlib import Path
p = Path("app/build.gradle.kts")
text = p.read_text()
text = text.replace("versionCode = 7", "versionCode = 8", 1)
text = text.replace('versionName = "1.3.3"', 'versionName = "1.3.4"', 1)
p.write_text(text)
PY
./gradlew :app:assembleRelease --quiet
cp "$GRADLE_BAK" app/build.gradle.kts
RELEASE_SIGNING_KEY="$SECRET" tools/sign-release.sh --mode production --in "$UNSIGNED" \
  --out "$WORKDIR/update2.apk" --pin-file "$WORKDIR/pin.sha256"
"$ADB" install -r "$WORKDIR/update2.apk"
VERSION="$("$ADB" shell dumpsys package com.mentalmath.app | awk -F= '/versionName=/{print $2; exit}' | tr -d '\r')"
[[ "$VERSION" == "1.3.4" ]] || fail "second update did not install, versionName='$VERSION'"
"$ADB" shell am start -W -n com.mentalmath.app/.MainActivity >/dev/null
wait_for_text "MUTED"
pass "second update with the same new key installed and kept app data"

echo "Attempting an old-key update"
# Sign the current unsigned APK with only the public debug key, higher version.
OLD_ONLY="$WORKDIR/old-key.apk"
cp "$UNSIGNED" "$OLD_ONLY"
# The restored tree is 1.3.3 / versionCode 7; bump the installed app check by using a rebuilt higher code.
python3 - <<'PY'
from pathlib import Path
p = Path("app/build.gradle.kts")
text = p.read_text()
text = text.replace("versionCode = 7", "versionCode = 9", 1)
text = text.replace('versionName = "1.3.3"', 'versionName = "1.3.9"', 1)
p.write_text(text)
PY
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
VERSION="$("$ADB" shell dumpsys package com.mentalmath.app | awk -F= '/versionName=/{print $2; exit}' | tr -d '\r')"
[[ "$VERSION" == "1.3.4" ]] || fail "old-key install attempt changed the installed version to '$VERSION'"
pass "old-key APK was rejected"

echo "Attempting rotation from the old key to a different key"
OTHER="$WORKDIR/other.p12"
keytool -genkeypair -keystore "$OTHER" -storetype PKCS12 -alias release \
  -keyalg RSA -keysize 2048 -validity 2 -storepass other-pass -keypass other-pass \
  -dname "CN=Other Key" >/dev/null
python3 - <<'PY'
from pathlib import Path
p = Path("app/build.gradle.kts")
text = p.read_text()
text = text.replace("versionCode = 7", "versionCode = 10", 1)
text = text.replace('versionName = "1.3.3"', 'versionName = "1.3.10"', 1)
p.write_text(text)
PY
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
VERSION="$("$ADB" shell dumpsys package com.mentalmath.app | awk -F= '/versionName=/{print $2; exit}' | tr -d '\r')"
[[ "$VERSION" == "1.3.4" ]] || fail "foreign rotation changed the installed version to '$VERSION'"
pass "APK rotated from the old key to a different key was rejected"

echo "All emulator signing upgrade checks passed."
