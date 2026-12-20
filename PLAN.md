# Innova Crysta Car Launcher — Project Plan

> **For Claude Code:** this file is the source of truth for the project. Read it fully before writing code.
> Build **one phase at a time** (section 11). Do not start a later phase until the current one is built,
> tested and the user says to continue. Follow the constraints in sections 2, 8 and 9 in every phase.

Plan date: 19 Dec 2026. Status: planning done, nothing built yet.

---

## 1. Goal

A custom Android home screen app (a "launcher") for an aftermarket Android head unit in a
**Toyota Innova Crysta 2016**. It replaces the current blue stock home screen and the 4-page app drawer
with a polished, driver-friendly design that has **two switchable themes**:

1. **Sport red** (default) — dark carbon background, red accents, GPS speed gauge, six big tiles.
2. **Fortuner classic** — clean black factory-style look inspired by the new Toyota Fortuner's touchscreen.

It is installed as a normal APK. It never touches the firmware, so the stock home screen is always one
tap away if anything goes wrong.

### The head unit

| Item | Value |
|---|---|
| Model | 8257_Public (AC8257 platform, MediaTek-based) |
| Android | 11 (API 30) |
| RAM / storage | 4 GB / 64 GB |
| Screen | 1280 × 720, landscape |
| UI / firmware | AICT UI, firmware V4.8.3 (13 April 2024), MCU 1.3.17.B, config CN74 |

### What the unit has today (from photos)

- **Home:** blue theme, cards for Google Map, a big clock (time + date), Music (play controls), Radio (FM frequency).
- **App drawer (4 pages):** Music, BT Music, BT Phone, Settings, Radio, 360 Panorama Pro, DSP, CarPlay,
  HUAWEI HiCar, Video, File Manager, Gallery, Theme, Car, AUX, USB Video, Chrome, Maps, Play Store,
  YouTube, AndroidAuto, CNLog, Gboard, OTA, SWC.
- **System UI drawn by firmware:** a left side rail (power, home, back, volume +, volume −) and a bottom bar
  (apps, back, phone, navigation on the left; Bluetooth, Wi-Fi, time on the right).

---

## 2. What is possible and what is not

**Possible (a launcher can do this):**
- Become the default home screen. Normal launchers (AGAMA, CarWebGuru, etc.) install as APKs on these
  units and are set as home the usual Android way.
- Draw the full design on the home screen: tiles, gauge, clock, date, background, glow.
- Replace the app drawer with our own themed "All apps" screen.
- Open any installed app from a tile: stock Radio, BT Music, BT Phone, DSP, CarPlay, 360 Panorama Pro,
  Google Maps, YouTube, etc.
- Show live GPS speed from the unit's GPS antenna.
- Show now-playing info and control play/pause/next/previous for apps that publish a media session
  (Spotify, YouTube Music, most music apps; maybe the stock Music app).
- Let the user choose which app each tile opens (Edit shortcuts).

**Not possible (or not without risky firmware changes):**
- **Restyling inside other apps.** Radio, BT Phone, BT Music, DSP, CarPlay open in their own design.
  A launcher cannot reskin another app. (The stock "Theme" app may have darker built-in skins — check it.)
- **The left side rail and bottom system bar** are system UI drawn by the firmware. We may *ask* Android to
  hide them on our home screen (immersive mode), but many head-unit firmwares block this. Design the layout
  to look good with them visible.
- **Boot animation and factory settings screens** stay as they are (the boot logo picture can sometimes be
  changed in factory settings — separate job, see section 3).
- **Steering wheel buttons** are handled by the MCU and the stock "SWC" app. The launcher must not take them over.
- **Instrument cluster** (the display between the dials) belongs to the car, not the head unit.

**Never do this:** do not install "UI17 / UI20 / XYAUTO"-style launcher zips via "Android upgrade".
They install like firmware, are tied to one resolution, and owners report blank screens and bricked units.

---

## 3. Reference: the new Toyota Fortuner look (Fortuner classic theme)

The owner sent two Hindi YouTube videos as references. Both show the factory touchscreen of the new Fortuner:
- "Toyota Fortuner 2026 4/2 Manual Diesel | All Infotainment Screen & Instrument Cluster Settings" (CG 04 Carz)
- "New Toyota Fortuner Music System Full Details Review" (Motors Guru, 6 min 47 s)

**Not yet checked against the videos:** they could not be played during planning. This section is based on
the titles plus published photos and reviews of the Fortuner's 8-inch Toyota screen. Before building the
Fortuner theme, add 4–5 screenshots from the videos (home, menu, audio, phone, settings) to
`docs/reference/` and match them.

**What the Fortuner system looks like:** 8-inch screen in a gloss-black frame, physical buttons down both
sides (HOME, MENU, AUDIO, PHONE, APPS, CH/TRACK, POWER-VOLUME and TUNE-SCROLL knobs), Toyota logo at start-up,
black background with simple large icons, CarPlay and Android Auto, 360° camera on top variants.
Reviewers call it simple and a little dated — the goal is the clean factory feel, not flashy effects.

| Fortuner feature | On the Innova unit | How |
|---|---|---|
| Toyota logo at start-up | Possible, outside our app | Many units allow changing the boot logo picture in factory settings. Change only the picture, note the original first, touch nothing else |
| Black, clean home with big icons | Yes | Fortuner classic theme: black background, white/silver icons, thin white highlight, same tile layout |
| Menu of Audio, Phone, Apps, Setup | Yes | Fortuner classic tile set: Audio, Phone, Navigation, Apps, Camera, Setup |
| Audio screen with sources (FM, USB, Bluetooth, AUX) | Partly | Our own Audio screen lists sources; each opens the stock app, which keeps its own look |
| Phone, CarPlay, Android Auto, 360 camera | Launch only | Tiles open the stock apps |
| Physical buttons beside the screen | No | Hardware; Innova unit has a touch side rail |
| Instrument cluster settings | No | The cluster is not connected to the head unit |
| Vehicle info (fuel economy, trip, doors) | Not planned | Only via the unit's CAN box; check stock "Car" app first; possible later extra |
| Android Settings screens | No | System screens keep their own look |

---

## 4. Screens

All screens target 1280 × 720 landscape, but the usable area may be smaller because of the side rail and
bottom bar. **Lay out against the space Android gives (WindowInsets), never hard-code 1280 × 720.**

### 4.1 Home — Sport red theme (the reference image)
- **Top bar:** original italic "SPORT" wordmark on the left (see section 13), thin red angled accent lines,
  large clock and "EEE, MMM d, yyyy" date on the right.
- **Left third:** round GPS speed gauge — dark ring, red arc that fills with speed (0–180 km/h), tick marks,
  big centre number, "KM/H", "GPS SPEED" label, small GPS status dot (green = fix, grey = searching).
- **Right two thirds:** 2 × 3 tiles — Navigation, Music, Radio, CarPlay, Phone, Sound. Each: dark rounded card,
  red line icon, label, red glow line on the bottom edge, press effect.
- **Bottom bar:** previous, play/pause, next, then song title/artist when playing, then "Edit shortcuts" and "All apps".
- Tiles at least 200 × 160 px; buttons at least 76 px high.

### 4.2 Home — Fortuner classic theme
- Same layout and code; black background (no carbon), white/silver icons, thin white/light-blue highlight,
  Toyota-style plain sans-serif text, no glow effects.
- Default tiles: Audio, Phone, Navigation, Apps, Camera (360), Setup.
- Gauge stays, drawn in white/silver.

### 4.3 Audio sources screen (phase 6)
- List of big buttons: FM Radio, USB Music, Bluetooth Audio, AUX, Spotify/YouTube Music if installed.
- Each opens the matching stock/installed app.

### 4.4 All apps (replaces the 4-page drawer)
- Same background and top bar as the active theme.
- One scrolling grid of all launchable apps (6 per row), large icons on dark rounded plates with a thin
  accent outline, labels below.
- Optional tabs: **Car** (Radio, BT Music, BT Phone, DSP, CarPlay, 360 Panorama, AUX, SWC, Settings),
  **Media** (Music, Video, YouTube, Gallery, USB Video), **All**.
- Long press: "Put on home tile", "App info".
- App icons are not recoloured (only their plates are themed).

### 4.5 Edit shortcuts
- Shows the 6 tiles. Tap a tile → pick any installed app → saved.
- Pick the tile's icon from our built-in icon set and rename the label.
- "Reset to default".

### 4.6 Settings (inside our app)
- Theme: Sport red (default) or Fortuner classic; accent colour.
- Speed unit (km/h / mph), gauge maximum, 12/24-hour clock.
- Background brightness for night driving.
- "Hide system bars" on/off (only works if firmware allows).
- Permission status with buttons: Location, Notification access.
- "Debug: list apps" (shows label + package name for each app).
- "Open the stock home screen" (rollback, section 9).
- App version and About (includes the GPS-speed disclaimer).

---

## 5. Features, tile by tile

| Tile / item | What it opens or does | How |
|---|---|---|
| Navigation | Google Maps | Launch package `com.google.android.apps.maps` |
| Music / Audio | Stock Music app (or Spotify/YouTube Music) | Launch by package discovered on the unit |
| Radio | Stock FM Radio | Launch by package discovered on the unit |
| CarPlay | Stock CarPlay / phone-link app | Launch by package discovered on the unit |
| Phone | Stock BT Phone | Launch by package discovered on the unit |
| Sound | Stock DSP app (equaliser) | Launch by package discovered on the unit |
| Camera | Stock 360 Panorama Pro | Launch by package discovered on the unit |
| Media buttons | Prev, play/pause, next | Active media session; fallback: media key events |
| Now playing | Title and artist | Active media session |
| GPS gauge | Live speed | LocationManager, GPS provider |
| Clock / date | Time, day, date | System clock, minute ticks |

**Finding the stock apps' package names.** Package names differ between firmwares and no reliable list
exists for this AICT 8257 firmware, so never guess:
1. List launchable apps with PackageManager (`ACTION_MAIN` + `CATEGORY_LAUNCHER`) and match by **label**
   ("Radio", "BT Phone", "BT Music", "DSP", "CarPlay", "360 Panorama Pro"), case-insensitive. Save the result.
2. "Debug: list apps" shows each label + package so the real names can be read off the unit once and set as defaults.
3. With adb: `adb shell pm list packages` and
   `adb shell cmd package query-activities -a android.intent.action.MAIN -c android.intent.category.LAUNCHER`.

**Now playing and controls.** `MediaSessionManager.getActiveSessions(componentName)` needs a small
`NotificationListenerService` and the user must enable Notification access once. Streaming apps publish
sessions; stock Music/BT Music/Radio may not. If no session: buttons still work via
`AudioManager.dispatchMediaKeyEvent`, and the bar shows "Tap Music to start" instead of a title.

**GPS speed.** `LocationManager` GPS provider, 1-second updates. Speed (m/s) × 3.6 = km/h. Light smoothing so
the needle doesn't jump. Show "--" with no fix. First fix can take a minute; needs the GPS antenna connected.

---

## 6. Tech stack

| Choice | Why |
|---|---|
| Kotlin | Standard for Android |
| Jetpack Compose (Material 3, custom styled) | Custom cards, gauge and animations are easy |
| minSdk 26, targetSdk 34 | Unit says Android 11, but head units often run an older Android than they show; 0.5.0 with minSdk 30 failed to install ("problem parsing the package") |
| Landscape only | Landscape screen |
| Single module, MVVM (ViewModel + StateFlow) | Simple to learn, clean to grow |
| DataStore (Preferences) | Tile choices and settings |
| All colours in one `AppTheme` data class | Second theme added without touching layouts |
| No internet, backend, accounts or analytics | Offline, private, free |
| Gauge drawn with Compose Canvas | No chart library |
| Original vector-drawable icons | Sharp, tiny |
| GitHub Actions builds the APK | Same flow as other projects |

Suggested package name: `com.ananduep.sportlauncher`.

---

## 7. Permissions

| Permission | Why | How |
|---|---|---|
| HOME category in manifest | Offered as a home screen | Manifest only |
| `ACCESS_FINE_LOCATION` | GPS speed | Runtime prompt |
| Notification access (`BIND_NOTIFICATION_LISTENER_SERVICE`) | Now playing | User enables in Settings; our Settings has a button that opens that page |
| `<queries>` for launcher apps (or `QUERY_ALL_PACKAGES`) | List installed apps | Manifest only; fine for a personal APK, not for Play Store |

No storage, contacts, phone, microphone or internet permission.

---

## 8. Performance on 4 GB RAM

- Carbon background = one pre-made WebP (~1280 × 720), not drawn per frame.
- Glow = static images or simple gradients; no live blur.
- Gauge updates at most once per second (short animation); clock once per minute.
- Load app icons once, off the main thread, cache in the ViewModel.
- Stop GPS updates in `onStop`, restart in `onStart`.
- Targets: home visible < 1 s after HOME, < 150 MB memory.
- Aftermarket launchers can take a moment to reappear after the car wakes from sleep. Test; a short delay is normal.

---

## 9. Safety, install and rollback

**Safety rules (always):**
- No firmware changes: no root, no system app, no flashing, no MCU update, no factory-settings changes.
- **Never uninstall or disable the stock launcher** — it is the rollback.
- Big, simple targets; high contrast; no keyboard or long lists on home.
- No video, animated wallpaper or flashing effects. Gauge animation subtle.
- GPS speed is information only; the car's speedometer is the one to trust (say so in About).
- Dark by default for night driving.
- Edit shortcuts / Settings meant for when parked (optional: disable above 5 km/h).
- Never crash if an app is missing — friendly toast instead.

**Install (USB stick):**
1. Build the APK (GitHub Actions or Android Studio), copy to a USB stick.
2. On the head unit open **File Manager**, tap the APK.
3. If blocked, allow "Install unknown apps" for File Manager, then install.
4. Press **HOME** on the side rail; pick our app and tap **Always**.
5. If not asked: **Settings > Apps > Default apps > Home app** → our app (on some units under the gear icon in Apps).
6. In our Settings, grant Location and Notification access.

**Rollback (any time):**
- **Settings > Apps > Default apps > Home app** → stock **Launcher**, or
- our Settings → "Open the stock home screen", or
- uninstall our app (Android returns to the stock launcher).

**Test checklist on the real unit:**
- [ ] HOME opens our screen, not the stock one.
- [ ] Still ours after car off/on (sleep) and after a full reboot.
- [ ] Each tile opens the right stock app; BACK returns home.
- [ ] All apps shows every app, including Settings.
- [ ] GPS shows "--" indoors and a correct speed on the road (compare with speedometer).
- [ ] Media controls work with BT Music, USB Music, and Spotify/YouTube Music.
- [ ] Steering wheel buttons still work.
- [ ] Reverse camera still appears when reversing.
- [ ] Looks right with side rail and bottom bar visible.
- [ ] Both themes look right.
- [ ] Rollback steps work.

**Before the car:** test on an emulator — 1280 × 720, landscape, API 30. Also test a smaller area (e.g. 1180 × 660).

---

## 10. Repository layout (suggested)

```
/app/src/main/java/com/ananduep/sportlauncher/
    MainActivity.kt
    ui/home/        HomeScreen.kt, SpeedGauge.kt, TileGrid.kt, MediaBar.kt, TopBar.kt
    ui/apps/        AllAppsScreen.kt
    ui/edit/        EditShortcutsScreen.kt
    ui/settings/    SettingsScreen.kt
    ui/theme/       AppTheme.kt (Sport red + Fortuner classic)
    data/           AppRepository.kt, TileConfig.kt, SettingsStore.kt
    media/          MediaListenerService.kt, MediaController.kt
    location/       SpeedProvider.kt
/app/src/main/res/drawable/   original vector icons, carbon background (WebP)
/docs/reference/              reference image + Fortuner screenshots
/.github/workflows/build.yml  debug APK artifact on every push
PLAN.md                       this file
README.md                     install + rollback steps
```

---

## 11. Build phases

| Phase | What you get | Done when |
|---|---|---|
| 1. Shell | Installable launcher, Sport red home layout, tiles open apps by package/label, live clock & date, All apps grid, debug app list, rollback button, CI build | Installs on the unit, becomes home, every tile opens something |
| 2. App discovery + Edit shortcuts | Label-based discovery for Radio, BT Phone, DSP, CarPlay etc.; tile editor saved with DataStore | Each tile opens the right stock app on the real unit |
| 3. GPS gauge | Live speed, GPS status dot, smoothing, permission flow | Speed matches speedometer within a few km/h |
| 4. Media | Now playing, prev/play-pause/next, notification-access flow | Works with BT Music and one streaming app |
| 5. Drawer polish | Car / Media / All tabs, long-press menu, themed icon plates | Drawer replaces the stock one for daily use |
| 6. Themes and polish | Settings screen, Fortuner classic theme, Audio sources screen, night brightness, optional immersive mode, About | Owner uses it for a week with no problems |

One phase at a time; test each on the real unit before the next.

---

## 12. Risks

| Risk | What happens | What we do |
|---|---|---|
| Firmware forces its own launcher on HOME or after sleep | Stock home comes back | Test in phase 1. Check the unit's "Car settings" for a launcher option. Never flash anything |
| Stock apps publish no media session | No title for Radio / BT Music | Media-key fallback + simple label |
| Package names change after a firmware update | A tile opens nothing | Re-run label discovery; Edit shortcuts fixes it |
| System bars can't be hidden | Smaller layout | Layout adapts to insets |
| No GPS fix / no antenna | Gauge shows "--" | Clear status dot, no false number |
| Slow resume after sleep | Short blank moment | Normal for aftermarket launchers; keep app light |
| Fortuner theme not matching the videos | Looks "close but not right" | Add screenshots to docs/reference before phase 6 |
| Trademarks | Problem only if published | Section 13 |

---

## 13. Branding

The Toyota emblem, wordmark and "GR / GR Sport" are Toyota trademarks. Fine on the owner's own car for
personal use. **Do not** publish (Play Store, public GitHub releases, social media) or sell the app with them.

- Ship an original "SPORT" style: red and black, carbon, angled red lines, italic text.
- **Do not put the real Toyota logo in the code or repo.** Add a setting to load the owner's own logo image
  from a file on the unit.

---

## 14. Open questions for the owner

- Which music source is used most: BT Music from a phone, USB, or Spotify/YouTube Music?
- CarPlay (iPhone) or Android Auto? The Sport tile says CarPlay; it can be switched.
- km/h default; preferred gauge maximum?
- 360 camera on a Sport tile instead of one of the six?
- Default theme: Sport red or Fortuner classic?
- Screenshots of the Fortuner screens he likes from the two videos.

---

## 15. Phase 1 prompt (for Claude Code)

```
You are building phase 1 of a custom Android home screen app (launcher) for a car head unit.
Read PLAN.md first; it is the source of truth. Build ONLY phase 1.

DEVICE
- Aftermarket Android head unit in a Toyota Innova Crysta 2016.
- Model 8257_Public (AC8257, MediaTek), Android 11 (API 30), 4 GB RAM, 1280x720 landscape screen, AICT UI firmware.
- The firmware draws a side rail (power/home/back/volume) and a bottom system bar. Our app cannot change these. The layout must adapt to the space Android gives it (use WindowInsets), not assume a full 1280x720.

GOAL OF PHASE 1
An installable launcher APK that looks like the reference design and can be set as the default home app. No firmware changes, no root, no system permissions.

TECH
- Kotlin, Jetpack Compose (Material 3, custom styled), single module.
- minSdk 26, targetSdk 34, landscape only (screenOrientation="sensorLandscape"). APK signed v1 + v2, ARM-only native code.
- MVVM: ViewModel + StateFlow. No internet permission. No analytics. No third-party libraries beyond AndroidX/Compose.
- Package name: com.ananduep.sportlauncher (change if needed).

MANIFEST
- MainActivity with intent-filter: MAIN + HOME + DEFAULT + LAUNCHER categories, launchMode singleTask, stateNotNeeded=true, clearTaskOnLaunch=true.
- <queries> for ACTION_MAIN / CATEGORY_LAUNCHER so we can list apps on Android 11.
- Pressing BACK on the home screen must do nothing (do not finish the activity).

HOME SCREEN LAYOUT (dark carbon background, red accents)
- Put every colour in one AppTheme data class so a second theme (Fortuner classic: black, white and silver) can be added later without touching the layouts.
- Sport red colours: background #0B0B0D with a subtle carbon-fibre texture (one WebP image or a cheap tiled pattern, NOT redrawn every frame); card #17171B; accent red #E10600; text white #FFFFFF; secondary text #B5B5BA.
- Top bar: original italic "SPORT" wordmark (text, no real Toyota logo in the code), thin red angled accent lines, and on the right a large clock (HH:mm, follows system 12/24h) with "EEE, MMM d, yyyy" under it. Clock updates on the minute (ticker aligned to the minute, not a 1-second loop).
- Left third: round speed gauge drawn with Compose Canvas (dark ring, red arc, tick marks, centre number, "KM/H" label, "GPS SPEED" label). In phase 1 it shows "0" statically; real GPS comes in phase 3, but build the composable to take a speed value parameter.
- Right two thirds: 2x3 grid of tiles: Navigation, Music, Radio, CarPlay, Phone, Sound. Each tile: dark rounded card, red line icon (original vector drawables you create), label, red glow line at the bottom edge, pressed state scales to 0.97 and brightens the glow. Minimum touch target ~200x160 at this density; never smaller than 76dp in any direction.
- Bottom bar: previous / play-pause / next buttons (in phase 1 they send media key events via AudioManager.dispatchMediaKeyEvent), then "Edit shortcuts" (shows a "Coming in phase 2" toast for now) and "All apps".
- Must look correct in a 1280x720 emulator AND in a smaller area (for example 1180x660) when system bars are visible.

TILE ACTIONS (phase 1)
- A TileConfig data class: id, label, iconRes, packageName (nullable), fallbackLabelMatches: List<String>.
- Defaults: Navigation -> com.google.android.apps.maps; Music -> label match ["Music"]; Radio -> ["Radio"]; CarPlay -> ["CarPlay"]; Phone -> ["BT Phone", "Phone"]; Sound -> ["DSP", "Equalizer", "Sound"].
- To open: if packageName is set and installed, launch it with packageManager.getLaunchIntentForPackage. Otherwise find the first launchable app whose label exactly matches one of fallbackLabelMatches (case-insensitive). If nothing is found, show a toast "App not found, set it in Edit shortcuts". Never crash.

ALL APPS SCREEN
- Same background and top bar. A LazyVerticalGrid of all launchable apps (exclude our own app), sorted by label, 6 columns, large icons on dark rounded plates with a thin red outline, label under each.
- Load icons once off the main thread (Dispatchers.IO) and cache them in the ViewModel. Refresh the list when apps are installed or removed (register for ACTION_PACKAGE_ADDED/REMOVED/CHANGED).
- Tap opens the app. BACK returns to home.
- Add a small "Debug: list apps" toggle that shows each app's package name under its label (we need this to read the stock apps' package names on the real unit).

SETTINGS (minimal in phase 1)
- Reached by long-pressing the clock.
- Button "Open the stock home screen": opens Settings.ACTION_HOME_SETTINGS so the user can switch back to the stock launcher.
- Button "Default home app settings": same intent, labelled for setting ours as default.
- App version text.

PERFORMANCE
- No live blur, no animated backgrounds, no infinite animations on the home screen.
- Target under 150 MB memory and the home screen drawn in under 1 second on a cold start.

QUALITY
- Handle every launch in try/catch with a friendly toast. No crashes if an app is missing.
- Add a GitHub Actions workflow that builds a debug APK on every push and uploads it as an artifact.
- Add a README with: what it is, how to install from a USB stick via File Manager, how to set it as Home (press HOME > Always, or Settings > Apps > Default apps > Home app), and how to roll back to the stock launcher.
- Do not add any real Toyota logo or trademarked artwork to the repo.

BEFORE YOU WRITE CODE
- Read this whole prompt and PLAN.md, then show me a short plan of the files you will create.
- After building, run ./gradlew assembleDebug and fix all errors. Tell me exactly what you tested and what you could not test (anything that needs the real head unit).
```
