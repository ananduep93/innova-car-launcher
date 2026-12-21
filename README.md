# Sport Launcher

A custom home screen (launcher) for the aftermarket Android head unit in a Toyota Innova Crysta 2016
(model 8257_Public, AC8257, Android 11, 1280 × 720).

It installs as a normal app. It does **not** change the firmware, needs no root and no system
permissions, and the stock home screen stays installed, so you can switch back at any time.

See [PLAN.md](PLAN.md) for the full plan. All six phases are built.

## What it does (0.8.0)

- **New screens** (0.8.0), all in the same blue glow style with a dock (Home, Library, Music, Queue,
  Sound, Settings):
  - **Now Playing**: cover, title, seek bar, like, queue and a volume bar (needs Notification access).
  - **Phone**: a dial pad that hands the number to the car's phone app. Recent calls and contacts stay
    in the car's own phone app (a launcher can't read them without asking for call-log access).
  - **Sound**: a 5-band equalizer with Bass, Flat and Rock presets, using Android's system equalizer.
    Many head units send the sound through their own processor, so the sliders may change nothing:
    the "Car's sound settings" button opens the car's own Sound app.
  - **Settings**: Wi-Fi, Bluetooth, Display, Look, Equalizer, Location, apps and About. Since Android 10
    a launcher can't switch Wi-Fi or Bluetooth itself, so each row shows the state and opens the
    car's own page.
  - **Music library**: songs stored on the unit (asks for Music and audio / Files the first time), each
    played by the car's music app.
  - **Navigation**: a dark map of where the car is, from OpenStreetMap, with zoom and "Open Google
    Maps". No turn-by-turn directions; those stay in the maps app.
  - **Apps**: the app grid in the new style. **CarPlay** and **FM Radio** open the car's own apps.
- **Bigger dials** (0.8.0): the speed and volume dials fill the full height along the screen edges,
  like the design picture.

- **New home screen** (0.7.0): speed dial on the left, big clock, date and weather in the middle,
  the car's volume on the right, a Navigation bar and a Music bar, and a dock of shortcuts.
- **Weather** (0.7.0): temperature and sky under the clock, from Open-Meteo (free, no account). Only
  a position rounded to about 11 km is sent, at most every 30 minutes and only while the home screen
  is visible. Tap it to refresh. It needs Location and internet; without them it says why.
- **Volume** (0.7.0): shows the media volume (what the car's speakers play at) as a percentage, with
  − and + buttons, and follows the steering-wheel and side-rail buttons. Some head units keep the
  volume in the car's own processor (MCU) instead of Android: there the dial may not move with the
  knob, or the buttons may not change the speakers, and units that lock the volume show
  "Use the car's volume knob" instead of the buttons.
- **Three themes**: **Blue glow** (black with blue glowing edges, the new design and the default), **Sport red** (carbon background, red accents, italic "SPORT") and
  **Classic black** (plain black, white and silver, no glow, inspired by the new Fortuner's factory
  screen). Switch in Settings > Look. The top left shows the Toyota emblem of the owner's car.
- **Home screen**: top bar with Bluetooth and Wi-Fi status and the **Car home** button; the dock has
  Apps, Audio, CarPlay, Radio, Phone, Sound and Settings.
- **Audio sources** (phase 6): one screen with big buttons for FM Radio, USB Music, Bluetooth Audio,
  AUX, Spotify and YouTube Music, showing only the ones found on the unit. Each opens that app.
- **GPS speed gauge** (phase 3): live speed from the unit's GPS, lightly smoothed, in km/h or mph.
  Shows "--" with no fix, "Tap to allow location" without permission, and "No GPS on this unit" if the
  unit has no GPS receiver. GPS runs only while the home screen is visible. GPS speed is approximate:
  always use the car's speedometer.
- **Now playing** (phase 4): the Music card shows the song, artist, album art and progress, with
  previous / play-pause / next. It needs **Notification access** once (it only reads media sessions,
  never notifications). Without it, the buttons still send standard media keys.
- **Tiles and shortcuts** (phase 2): stock apps are found by their label ("Radio", "BT Phone", "DSP",
  "CarPlay" and so on). Long-press any card or shortcut to pick another app, icon or name
  (**Edit shortcuts**).
- **All apps** (phase 5): **Car**, **Media** and **All** tabs. Long-press an app to put it on a home
  tile (parked only) or open its App info page. **Debug: list apps** shows each app's package name.
- **Settings**: long-press the clock or tap the Settings shortcut. Home app buttons (set as Home, back
  to the stock launcher), Look (theme, night dimming, hide system bars), Location and Notification
  access status, speed unit, gauge maximum, updates.
- **Night dimming**: Off, Low, High or **Night only** (Low from 7 PM to 6 AM by the unit's clock)
  darkens the launcher's own screens. Other apps keep their brightness.
- **Speed warning** (0.6.0): Off, 80, 100 or 120 km/h in Settings > Speed gauge. Above it the gauge
  number and segments turn amber and the line under it says "Over 80 km/h". Visual only, no sound.
- **Checked updates** (0.6.0): the in-app updater compares the download with the release's `.sha256`
  file and refuses a damaged or cut-short download.
- **Parked only**: Settings and Edit shortcuts open only when the gauge shows 5 km/h or less (or there
  is no GPS fix). While moving you get "Available when parked".
- **Car home** (0.6.0): a small button next to the wordmark opens the car's original home screen.
  Sport Launcher stays the Home app, so HOME brings it back. Settings also has **Choose the Home app**
  to switch back to the original home for good.
- **BACK** on the home screen does nothing, like a normal home screen. **HOME** closes any open screen.

No analytics and no accounts. The Toyota emblem at the top left is included for the owner's own car; it belongs to Toyota, and this app is not made or endorsed by Toyota. Settings > Look > "Use another picture" shows a different picture instead; it is copied into the app's private folder on the unit and never uploaded. The internet permission is used only
to read this repository's public releases, to get the weather from Open-Meteo, and for the map
pictures on the Navigation screen: those come from OpenStreetMap's tile servers, which therefore see
roughly where the car is while that screen is open.

## Updating

The launcher checks this repository's latest GitHub release when it opens, at most every 3 hours.
It **never downloads or installs on its own**: a new version only shows a small red dot by the clock.
Nothing is downloaded or installed while the car is moving ("Park the car to update").

1. Park the car. Long-press the clock (or tap Settings), then tap **Check for updates** if needed.
2. Tap **Download and install**.
3. The first time, Android opens **Install unknown apps**: switch on **Allow from this source** for
   Sport Launcher and go back. The install continues by itself.
4. Android shows its own **Update** screen. Tap **Update**.
5. Check that Sport Launcher is still the Home app afterwards (press HOME).

Android only accepts an update signed with the same key as the installed app, so updates work only
from one release APK to the next (not from a GitHub Actions debug build). Version 0.1.0 has no updater:
install 0.1.1 or later by hand once, and later versions can then update themselves.

## Publishing a release

The **Release APK** workflow builds the signed APK and attaches it to the GitHub release
automatically. Nobody uploads APKs by hand.

1. Raise `versionCode` and `versionName` in `app/build.gradle.kts` (for example `0.4.2`) and push.
2. Push a tag that matches the version exactly: `git tag v0.4.2 && git push origin v0.4.2`.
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

1. Copy the APK (`sport-launcher-<version>.apk` from Releases, or `app-debug.apk`) to a USB stick and plug it into the head unit.
2. On the head unit, open **File Manager**, go to the USB stick and tap the APK.
3. If Android blocks it, tap **Settings** in the message and allow **Install unknown apps** for
   File Manager, then go back and tap **Install**.
4. When the install finishes, tap **Done** (not Open).

**"There was a problem parsing the package"** (0.5.0 and older on this unit): those APKs asked for
Android 11 (API 30) exactly and carried only the v2 signature. Many head units show "Android 11" in
Settings but run an older Android underneath, and some installers and file managers only accept APKs
that also carry the old v1 signature. From 0.6.0 the APK runs on Android 8.0 (API 26) and newer, is
signed with both v1 and v2, and has ARM code only. Every build checks this, and fails if it is not so.
If a release APK still shows the message, check the file size against the Releases page (a copy cut
short on the USB stick gives the same message).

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

- Kotlin, Jetpack Compose (Material 3), single module, minSdk 26 (Android 8.0), targetSdk 34,
  landscape only. APKs are signed with v1 + v2, native libraries are ARM only (armeabi-v7a,
  arm64-v8a) and stored compressed, so every head-unit installer can read them. The Gradle plugin
  leaves out v1 at this minSdk, so the GitHub workflows sign the APK again with `apksigner`
  (same key). An APK built on a PC has v2 only; use the Releases APK for the car.
- All colours are in `ui/theme/AppTheme.kt`. A second theme only needs a new `AppTheme` value.
- The layout sizes itself from the space Android gives it after the side rail and bottom bar
  (WindowInsets), so it works at 1280 × 720 and in smaller areas such as 1180 × 660.
