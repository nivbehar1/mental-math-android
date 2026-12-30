# Mental Math

Native Android practice app based on *Secrets of Mental Math* (Benjamin & Shermer). Drill mental arithmetic, Imperial ↔ Metric conversions, and a Wild Card mix with survival streaks, unlockable tiers, and a Weakness Coach.

## Install on a Pixel

Requires Android 13 or newer.

Download the latest APK from [Releases](https://github.com/nivbehar1/mental-math-android/releases/latest).

1. Open that Releases page on your Pixel and tap `mental-math-latest.apk` (or the versioned APK).
2. Allow installs from the browser if prompted, then open the downloaded APK and tap **Install**.
3. Install the update over the existing app. Scores and unlocks stay in place.

Version 1.3.3 moves updates onto a private signing key. After that update, an APK signed with the old public key will not install.

Do not install CI artifacts from pull requests. Those APKs are signed with a throwaway key and will not update the installed app.

## Build and test

Requires JDK 17+ and Android SDK 35.

```bash
./gradlew test
./gradlew assembleRelease
```

The unsigned release APK is written to `app/build/outputs/apk/release/app-release-unsigned.apk`.

GitHub Release signing is documented in [signing/README.md](signing/README.md). Local debug builds still use `app/debug.keystore`.
