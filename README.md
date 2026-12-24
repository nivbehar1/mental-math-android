# Mental Math

Native Android practice app based on *Secrets of Mental Math* (Benjamin & Shermer). Drill mental arithmetic, Imperial ↔ Metric conversions, and a Wild Card mix with survival streaks, unlockable tiers, and a Weakness Coach.

## Install on a Pixel

Download the latest APK from [Releases](https://github.com/nivbehar1/mental-math-android/releases/latest).

1. Open that Releases page on your Pixel and tap `mental-math-latest.apk` (or `mental-math-v1.3.2.apk`).
2. Allow installs from the browser if prompted, then open the downloaded APK and tap **Install**.
3. Later releases use the same debug signing certificate, so you can install an update over the existing app and keep scores and unlocks.

## Build and test

Requires JDK 17+ and Android SDK 35.

```bash
./gradlew test
./gradlew assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

Debug builds are signed with the checked-in `app/debug.keystore` (`storepass`/`keypass` `android`, alias `androiddebugkey`) so local and GitHub Actions APKs share one certificate and can update in place.
