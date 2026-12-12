# Arc Fuel

**Intermittent fasting timer and calorie/macro tracker for Android, wrapped in an Avengers-inspired HUD.**

[![Android build](https://github.com/Myselfshubham/intermittent-fasting-android/actions/workflows/android-build.yml/badge.svg)](https://github.com/Myselfshubham/intermittent-fasting-android/actions/workflows/android-build.yml)
[![Latest release](https://img.shields.io/github/v/release/Myselfshubham/intermittent-fasting-android?label=latest%20build&color=29E3FF)](https://github.com/Myselfshubham/intermittent-fasting-android/releases/latest)

## Download

<p align="center">
  <a href="https://github.com/Myselfshubham/intermittent-fasting-android/releases/latest/download/ArcFuel-debug.apk">
    <img src="https://img.shields.io/badge/Download%20APK-Arc%20Fuel-29E3FF?style=for-the-badge&logo=android&logoColor=white&labelColor=0F1729" alt="Download Arc Fuel APK" />
  </a>
</p>

This link always points to the newest build from `main`, rebuilt automatically on every commit. Older builds are listed on the [releases page](https://github.com/Myselfshubham/intermittent-fasting-android/releases).

**To install on your phone:**

1. Open the download link above on your Android phone (Android 8.0 or newer).
2. When prompted, allow installs from this source (your browser or file manager).
3. Open `ArcFuel-debug.apk` and tap **Install**.

Arc Fuel has no internet permission. All of your data stays on the device.

## Features

- **Fast**: start an intermittent-fasting timer with presets (10:14, 12:12, 16:8, 18:6, 20:4) or a custom duration from 1 to 72 hours. The arc-reactor dial shows progress, a stage timeline shows the approximate fasting phase, and reaching your goal triggers a burst animation. Fast history and stats are kept on the device.
- **Foods**: save a food once with its calories, protein, carbs and fat per 100 g. If calories are left blank, they are estimated from the macros using 4/4/9 kcal per gram.
- **Diary**: log a day by picking a saved food and entering grams. Calories and macros are calculated automatically from the saved per-100 g values. Daily goals are editable.

Each diary entry stores a snapshot of the food's per-100 g values, so editing or deleting a saved food does not change past logs.

## Requirements

- JDK 17
- Android SDK with platform `android-35` and build-tools `35.0.0`
- `local.properties` in the project root with your SDK path (not committed):

  ```properties
  sdk.dir=C:\\path\\to\\android-sdk
  ```

## Build and test locally

```powershell
.\gradlew.bat testDebugUnitTest   # unit tests (domain logic)
.\gradlew.bat assembleDebug       # debug APK: app\build\outputs\apk\debug\app-debug.apk
```

Unit tests live in `app/src/test/java/com/arcfuel/fasting/domain/` and cover nutrition scaling, Atwater estimates, input parsing, fasting stage boundaries, custom-hour limits, progress clamping and fast stats.

## CI/CD

The workflow in [android-build.yml](.github/workflows/android-build.yml) runs on every push and on demand:

| Trigger | What happens |
| --- | --- |
| Push to any branch | Runs unit tests, builds the debug APK and uploads it as a workflow artifact (kept 14 days) |
| Push to `main` | Also replaces the [`latest` release](https://github.com/Myselfshubham/intermittent-fasting-android/releases/latest) with the new APK, which the download button above uses |

The release is recreated on every `main` build, so the download link never changes and always serves the newest APK.

## Tech stack

- Kotlin 2.0, Jetpack Compose with Material 3
- Room 2.6 for foods and diary entries, DataStore for goals and settings
- Lifecycle ViewModels, Kotlin coroutines and Flow
- Gradle 8.9, Android Gradle Plugin 8.7, KSP, min SDK 26 (Android 8.0), target SDK 35

## Project layout

- `domain/`: pure Kotlin logic (fasting calculations, nutrition math, input parsing)
- `data/`: Room database for foods and diary entries, DataStore for settings and goals
- `ui/`: Jetpack Compose screens, view models, reusable HUD components and theme

## Fasting stage disclaimer

Fasting stage timings (fed, post-absorptive, fat burning, ketosis, autophagy) are approximate and vary between people. They are shown for information only and are not medical advice. Consult a healthcare professional before starting a fasting regimen, especially if you are pregnant, diabetic, or have other medical conditions.
