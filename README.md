# Mental Math

Native Android practice app for *Secrets of Mental Math* (Benjamin & Shermer), plus Imperial ↔ Metric conversions and a Wild Card mix.

## Play

Survival streak: answer until a miss or timeout. Explicit **Submit** on the in-app numpad. Tap an unlocked tier to start. The live `y / x` meter tracks progress toward the next unlock. Hitting the threshold unlocks the next tier and continues the same run on that new tier. Each unlock steps up either problem complexity or time-per-problem. Recurring mistakes surface on the home-screen Weakness Coach.

## Build

Requires JDK 17+ and Android SDK 35.

```bash
./gradlew test
./gradlew assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

Sideload onto a Pixel with:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Sound

Keypad tones live in `app/src/main/res/raw/`:

- `digit_tap.wav`
- `backspace.wav`
- `submit.wav`
- `correct.wav`
- `miss.wav`

Replace those files with recorded clips of the same names to swap in real numpad audio. Playback stays on `SoundPool`.

## Architecture

- `domain/` — problem generators, difficulty ladders, tolerance grading, trick walkthroughs, Wild Card mixer, unlock rules, mistake-pattern analyzer
- `data/` — DataStore persistence for high scores, unlocked tiers, frontier streaks, mistake log, sound, and haptics
- `ui/` — Jetpack Compose screens
