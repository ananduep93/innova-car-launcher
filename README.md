# Sport Launcher (phase 1)

A custom home screen (launcher) for the aftermarket Android head unit in a Toyota Innova Crysta 2016
(model 8257_Public, AC8257, Android 11, 1280 × 720).

It installs as a normal app. It does **not** change the firmware, needs no root and no system
permissions, and the stock home screen stays installed, so you can switch back at any time.

See [PLAN.md](PLAN.md) for the full plan and the later phases.

## What phase 1 does

- **Home screen** (Sport red theme): carbon background, italic "SPORT" wordmark, clock and date,
  speed gauge (shows 0 until GPS arrives in phase 3), six big tiles (Navigation, Music, Radio, CarPlay,
  Phone, Sound), and a bottom bar with previous / play-pause / next, Edit shortcuts and All apps.
- **Tiles** open Google Maps by package name. The others look for a stock app by its label
  ("Music", "Radio", "CarPlay", "BT Phone"/"Phone", "DSP"/"Equalizer"/"Sound"). If nothing matches,
  you get the message "App not found, set it in Edit shortcuts" (Edit shortcuts comes in phase 2).
- **All apps**: every installed app in a 6-column grid. Turn on **Debug: list apps** to see each app's
  package name. Write the names down for phase 2.
- **Settings**: long-press the clock. It has buttons to open the Home app setting, so you can go
  back to the stock launcher or make this one the default, plus the app version.
- **BACK** on the home screen does nothing, like a normal home screen.

No internet permission, no analytics, no Toyota logos or trademarked artwork.

## Get the APK

- **GitHub:** every push builds a debug APK. Open the repository's **Actions** tab, open the latest
  "Build debug APK" run and download the `sport-launcher-debug-apk` artifact (a zip containing `app-debug.apk`).
- **On a PC:** `./gradlew assembleDebug` (Windows: `gradlew.bat assembleDebug`). The APK is written to
  `app/build/outputs/apk/debug/app-debug.apk`.

## Install from a USB stick

1. Copy `app-debug.apk` to a USB stick and plug it into the head unit.
2. On the head unit, open **File Manager**, go to the USB stick and tap `app-debug.apk`.
3. If Android blocks it, tap **Settings** in the message and allow **Install unknown apps** for
   File Manager, then go back and tap **Install**.
4. When the install finishes, tap **Done** (not Open).

To update later, install the new APK the same way. It replaces the old version and keeps your choices.

## Set it as the home screen

- Press **HOME** on the side rail. Android asks which app to use: pick **Sport Launcher** and tap **Always**.
- If Android does not ask: **Settings > Apps > Default apps > Home app** and pick **Sport Launcher**.
  (On some units this is under the gear icon in Apps.)
- Or: long-press the clock in Sport Launcher, then tap **Default home app settings**.

Check that it is still the home screen after the car has been off (sleep) and after a full reboot.
Some firmwares take a moment to show a non-stock launcher after waking up. A short delay is normal.

## Roll back to the stock launcher

Use any one of these:

- **Settings > Apps > Default apps > Home app** and pick the stock **Launcher**.
- In Sport Launcher, long-press the clock, tap **Open the stock home screen**, then pick the stock launcher.
- Uninstall Sport Launcher (**Settings > Apps > Sport Launcher > Uninstall**). Android then goes back to
  the stock launcher.

**Never uninstall or disable the stock launcher.** It is your way back.

## Build notes

- Kotlin, Jetpack Compose (Material 3), single module, minSdk 30, targetSdk 34, landscape only.
- All colours are in `ui/theme/AppTheme.kt`. A second theme only needs a new `AppTheme` value.
- The layout sizes itself from the space Android gives it after the side rail and bottom bar
  (WindowInsets), so it works at 1280 × 720 and in smaller areas such as 1180 × 660.
