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

- **In-app updates** (from 0.1.1): Settings checks this repository's latest GitHub release, downloads
  its APK and hands it to Android's installer. It also checks quietly on start, at most every 12 hours.

No analytics, no accounts, no Toyota logos or trademarked artwork. The internet permission is used only
to read this repository's public releases.

## Updating

1. Long-press the clock, then tap **Check for updates** (or wait for the "Update available" message).
2. Tap **Download and install**.
3. The first time, Android opens **Install unknown apps**: switch on **Allow from this source** for
   Sport Launcher and go back. The install continues by itself.
4. Android shows its own **Update** screen. Tap **Update**.

Android only accepts an update signed with the same key as the installed app, so updates work only
from one release APK to the next (not from a GitHub Actions debug build). Version 0.1.0 has no updater:
install 0.1.1 by hand once, and later versions can then update themselves.

## Publishing a release

The **Release APK** workflow builds the signed APK and attaches it to the GitHub release
automatically. Nobody uploads APKs by hand.

1. Raise `versionCode` and `versionName` in `app/build.gradle.kts` (for example `0.1.3`) and push.
2. Push a tag that matches the version exactly: `git tag v0.1.3 && git push origin v0.1.3`.
   (Or create the release with that tag on the GitHub Releases page.)
3. The workflow creates the release if needed and attaches `sport-launcher-<version>.apk`.
   If the tag and `versionName` differ, it stops with an error, because the updater relies on them matching.

To add an APK to an existing release that has none: **Actions > Release APK > Run workflow**, then
enter the tag.

**One-time setup (repository owner):** under **Settings > Secrets and variables > Actions**, add these
repository secrets from the release key kept outside this repo:

| Secret | Value |
|---|---|
| `SIGNING_KEYSTORE_BASE64` | the keystore file, base64-encoded |
| `SIGNING_STORE_PASSWORD` | `storePassword` from the signing properties file |
| `SIGNING_KEY_ALIAS` | `keyAlias` from the signing properties file |
| `SIGNING_KEY_PASSWORD` | `keyPassword` from the signing properties file |

## Get the APK

- **Releases (recommended):** download `sport-launcher-<version>.apk` from the repository's
  **Releases** page. It is an optimised, signed release build. Later releases use the same key,
  so they install over the top as updates.
- **GitHub Actions (test builds):** every push builds a debug APK. Open the repository's **Actions** tab, open the latest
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

A debug APK and a release APK are signed with different keys. To switch from one to the other,
uninstall the old one first (your stock launcher is not affected).

## Build notes

- Release signing is never stored in this repository. `app/build.gradle.kts` reads a properties file
  (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`) whose path is given by the Gradle property
  `sportLauncherSigning` (for example in `~/.gradle/gradle.properties`) or the `SPORT_LAUNCHER_SIGNING`
  environment variable. Without it, `assembleRelease` produces an unsigned APK.

- Kotlin, Jetpack Compose (Material 3), single module, minSdk 30, targetSdk 34, landscape only.
- All colours are in `ui/theme/AppTheme.kt`. A second theme only needs a new `AppTheme` value.
- The layout sizes itself from the space Android gives it after the side rail and bottom bar
  (WindowInsets), so it works at 1280 × 720 and in smaller areas such as 1180 × 660.
