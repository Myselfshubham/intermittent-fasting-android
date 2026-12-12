# Fasting

**Intermittent fasting timer and calorie/macro tracker for Android, with a frosted-glass look.**

Fasting is an unofficial, independent app. It is not affiliated with or endorsed by any company. All code, icons and layouts in this project are original.

[![Android build](https://github.com/Myselfshubham/intermittent-fasting-android/actions/workflows/android-build.yml/badge.svg)](https://github.com/Myselfshubham/intermittent-fasting-android/actions/workflows/android-build.yml)
[![Latest release](https://img.shields.io/github/v/release/Myselfshubham/intermittent-fasting-android?label=latest%20build&color=7EF0C4)](https://github.com/Myselfshubham/intermittent-fasting-android/releases/latest)

## Download

<p align="center">
  <a href="https://github.com/Myselfshubham/intermittent-fasting-android/releases/latest/download/Fasting-debug.apk">
    <img src="https://img.shields.io/badge/Download%20APK-Fasting-7EF0C4?style=for-the-badge&logo=android&logoColor=white&labelColor=101A30" alt="Download Fasting APK" />
  </a>
</p>

This link always points to the newest build from `main`, rebuilt automatically on every commit. Older builds are listed on the [releases page](https://github.com/Myselfshubham/intermittent-fasting-android/releases).

**To install on your phone (Android 8.0 or newer):**

1. Open the download link above on your phone. The APK downloads through your browser.
2. Open the downloaded `Fasting-debug.apk` and tap **Install**. Android asks for permission only if your browser or file manager needs it for APK installs.
3. Open Fasting and allow **notifications** when asked. They power the fasting reminders.

**Upgrading from an older build:** Android only installs an update over an app signed with the same key. Builds from before the stable signing key was added cannot be upgraded in place. Export a backup from Settings, uninstall the old app once (it may be listed as Arc Fuel), install the new APK, then import the backup. Every build after that installs over the previous one.

**Google Play Protect warning:** Play Protect shows a warning for any APK installed from outside the Play Store, because the developer is not a verified Play publisher. The app does not ask for install-from-unknown-sources permission and requests only internet access and notifications. If the warning appears, tap **More details**, then **Install anyway**. You can review the source code in this repository and build the APK yourself with the steps below.

Fasting only uses the internet for one thing: checking whether a newer build exists when you tap **Check for updates** in Settings. Your food, diary and fasting data never leave the device unless you export a backup file yourself.

## Features

- **Fast**: start an intermittent-fasting timer with presets (10, 12, 16, 18 and 20 hours) or a custom duration from 1 to 72 hours. A circular 24-hour ring shows the fasting stages as coloured bands, with a tick for each hour and labels every 3 hours. Progress sweeps around the ring, and reaching your goal triggers a burst animation. Fast history and stats are kept on the device.
- **Fast times**: you can log a fast you forgot to start. Tap **SET TIME** before starting to pick an earlier start, such as 10 pm last night. Use the arrows to move one day at a time, or tap the date to pick one. Tap **Started** on a running fast to correct its start. When you end a fast, the END dialog defaults to now, so you can pick the actual end time if you were late. Tap any finished fast in the log to edit its start and end. Times cannot be in the future, and the end must come after the start.
- **Reminders**: when a fast starts, Fasting schedules a notification every 2 hours that shows the time left (for example "6h 0m left on your 16h fast"). When the goal is reached, a final notification tells you to stop fasting and eat. Reminders that have already passed when you start or correct a fast are skipped. Ending or cancelling the fast cancels the remaining reminders. Android may delay reminders slightly to save battery, so they are approximate.
- **Streak**: a calendar ticks each day that had a finished fast longer than 10 hours. The day is counted by the local date the fast ended. The current streak can start from today or yesterday, and the best streak is shown beside it. The active fast is not counted until it ends.
- **Progress**: a bar chart of the last 7 days. Switch between fasting hours and calories. A dashed line marks your goal, and a tick marks each day that met it. Tap a bar to see its details.
- **Foods**: save a food once with its calories, protein, carbs and fat per 100 g. If calories are left blank, they are estimated from the macros using 4/4/9 kcal per gram.
- **Diary**: log a day by picking a saved food and entering grams. Calories and macros are calculated automatically from the saved per-100 g values. Use the arrows above the log to go to earlier days, or tap the date to pick one. Future days cannot be selected. Daily goals are editable.
- **Settings** (gear icon, top right):
  - **Backup & restore**: export all foods, diary entries, fasts and goals to a JSON file, or import a file from a previous export. Duplicates are skipped, so importing the same file twice is safe.
  - **Updates**: check for a newer build and open its download in your browser. Android then installs it as usual.

Each diary entry stores a snapshot of the food's per-100 g values, so editing or deleting a saved food does not change past logs.

## Look and feel

- Frosted-glass cards on a deep space gradient, with soft drifting glows in mint, cyan and violet.
- Typography: [Manrope](https://fonts.google.com/specimen/Manrope) (SIL Open Font License), a clean geometric sans-serif used throughout the app.
- Launcher icon: a progress ring with an hourglass at its centre on a navy glow. It is drawn in code and uses no third-party artwork.
- Opening animation: the mark fades and grows in, the name follows, and the app opens. It takes about 1.5 seconds.
- Animations use springy presses, sweeping rings, spring-in streak ticks, a slow background drift, and slide, fade and scale transitions between tabs.

## Fasting stages

The 24-hour ring is divided into five stages. Each stage starts at the hour shown. Stages you have not reached yet are dimmed.

| Stage | Hours | What is happening (approximate) |
| --- | --- | --- |
| Fed | 0–4 h | Digesting. Insulin is high and blood sugar is rising. |
| Post-absorptive | 4–12 h | Insulin falls. The liver releases stored glycogen. |
| Fat burning | 12–16 h | Glycogen runs low. Fat burning rises. |
| Ketosis | 16–24 h | The liver makes ketones, which become a main fuel. |
| Autophagy | 24 h+ | Cell recycling is thought to rise. Timing is an estimate. |

These bands follow a commonly cited timeline. Individual timings vary.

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

Unit tests live in `app/src/test/java/`. They cover nutrition scaling, Atwater estimates, input parsing, fasting stage boundaries, custom-hour limits, progress clamping, fast stats, reminder schedules, backup encoding and decoding, and update manifest parsing.

## CI/CD

The workflow in [android-build.yml](.github/workflows/android-build.yml) runs on every push and on demand:

| Trigger | What happens |
| --- | --- |
| Push to any branch | Runs unit tests, builds the debug APK and uploads it as a workflow artifact (kept 14 days) |
| Push to `main` | Also replaces the [`latest` release](https://github.com/Myselfshubham/intermittent-fasting-android/releases/latest) with the new `Fasting-debug.apk` and a `version.json` manifest, which the download button and the in-app updater use |

Each build gets `versionCode` = the GitHub run number, so every new build is newer than the last one. The release is recreated on every `main` build, so the download link never changes and always serves the newest APK.

### Signing key for in-place updates

Android only installs an update over an app signed with the same key. Without a stored key, every CI runner creates a new throwaway key, so updates fail with "app not installed" or "signatures conflict". Set up a release key once:

1. Create a keystore on your own machine (keep it private, never commit it). Keep it outside the repository:

   ```powershell
   keytool -genkeypair -v -keystore arcfuel-release.keystore -alias arcfuel -keyalg RSA -keysize 2048 -validity 20000
   ```

2. Encode it as base64 for a secret:

   ```powershell
   [Convert]::ToBase64String([IO.File]::ReadAllBytes("arcfuel-release.keystore")) | Set-Clipboard
   ```

3. In the repository, go to **Settings > Secrets and variables > Actions** and add:

   | Secret | Value |
   | --- | --- |
   | `ARCFUEL_KEYSTORE_B64` | the base64 text from step 2 |
   | `ARCFUEL_KEYSTORE_PASSWORD` | the keystore password you chose |
   | `ARCFUEL_KEY_ALIAS` | `arcfuel` (or the alias you used) |
   | `ARCFUEL_KEY_PASSWORD` | the key password you chose |

4. Run the workflow again. Builds from then on are signed with the same key.

Builds made before this key existed were signed by a different key. Export a backup from Settings, uninstall the old app once, install the new APK, and import the backup.

## Updates in the app

1. Tap the gear icon at the top right to open **Settings**.
2. Under **Updates**, tap **Check for updates**.
3. If a newer build is available, tap **Download update**. Your browser downloads the APK. Open it and tap **Install**.

## Tech stack

- Kotlin 2.0, Jetpack Compose with Material 3
- Room 2.6 for foods and diary entries, DataStore for goals and settings
- Lifecycle ViewModels, Kotlin coroutines and Flow
- WorkManager for fasting reminders
- Gradle 8.9, Android Gradle Plugin 8.7, KSP, min SDK 26 (Android 8.0), target SDK 35

## Project layout

- `domain/`: pure Kotlin logic (fasting calculations, nutrition math, input parsing)
- `data/`: Room database for foods and diary entries, DataStore for settings and goals, and the JSON backup codec
- `notifications/`: WorkManager jobs and the notification channel for fasting reminders
- `update/`: update manifest parsing and the browser download link (no in-app installer)
- `ui/`: Jetpack Compose screens, view models, reusable glass components and theme

## Fasting stage disclaimer

Fasting stage timings (fed, post-absorptive, fat burning, ketosis, autophagy) are approximate and vary between people. They are shown for information only and are not medical advice. Consult a healthcare professional before starting a fasting regimen, especially if you are pregnant, diabetic, or have other medical conditions.
