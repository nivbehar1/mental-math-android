# Mental Math

Native Android practice app based on *Secrets of Mental Math* (Benjamin & Shermer). Drill mental arithmetic, Imperial ↔ Metric conversions, and a Wild Card mix with survival streaks, unlockable tiers, and a Weakness Coach.

## Install on a Pixel

Download the latest APK from [Releases](https://github.com/nivbehar1/mental-math-android/releases/latest).

1. Open that Releases page on your Pixel and tap `mental-math-latest.apk` (or `mental-math-v1.2.apk`).
2. Allow installs from the browser if prompted, then open the downloaded APK and tap **Install**.

## Build and test

Requires JDK 17+ and Android SDK 35.

```bash
./gradlew test
./gradlew assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.
