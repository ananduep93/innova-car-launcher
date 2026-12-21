package com.ananduep.sportlauncher

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.os.Bundle
import com.ananduep.sportlauncher.data.LocalTopBarLogo
import androidx.compose.runtime.CompositionLocalProvider
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import com.ananduep.sportlauncher.data.NightDim
import kotlinx.coroutines.delay
import androidx.compose.ui.graphics.Color
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ananduep.sportlauncher.data.HomeRole
import com.ananduep.sportlauncher.data.toast
import com.ananduep.sportlauncher.media.MediaListenerService
import com.ananduep.sportlauncher.ui.apps.AllAppsScreen
import com.ananduep.sportlauncher.ui.audio.AudioScreen
import com.ananduep.sportlauncher.ui.media.DockPlace
import com.ananduep.sportlauncher.ui.media.NowPlayingScreen
import com.ananduep.sportlauncher.data.MusicLibrary
import com.ananduep.sportlauncher.data.startSafely
import com.ananduep.sportlauncher.ui.screens.CarSettingsScreen
import com.ananduep.sportlauncher.ui.screens.LibraryScreen
import com.ananduep.sportlauncher.ui.screens.MapPosition
import com.ananduep.sportlauncher.ui.screens.NavigationScreen
import com.ananduep.sportlauncher.ui.screens.PhoneScreen
import com.ananduep.sportlauncher.ui.screens.SoundScreen
import com.ananduep.sportlauncher.ui.screens.carSettingsSections
import com.ananduep.sportlauncher.ui.edit.EditShortcutsScreen
import com.ananduep.sportlauncher.ui.home.HomeScreen
import com.ananduep.sportlauncher.ui.home.LocationPrompt
import com.ananduep.sportlauncher.ui.home.MediaAccessPrompt
import com.ananduep.sportlauncher.ui.home.SetAsHomePrompt
import com.ananduep.sportlauncher.gps.GpsStatus
import com.ananduep.sportlauncher.ui.settings.StatusRow
import com.ananduep.sportlauncher.ui.settings.SettingsScreen
import com.ananduep.sportlauncher.ui.theme.SportLauncherTheme
import com.ananduep.sportlauncher.update.UpdateState

class MainActivity : ComponentActivity() {

    private val vm: LauncherViewModel by viewModels()

    /** Android's own "Set Sport Launcher as default Home app?" dialog (RoleManager.ROLE_HOME). */
    private val homeRoleRequest = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        // Refused, or the firmware closed the dialog at once (it does after two refusals): open the
        // Home settings screen so the user can still pick us there.
        if (!HomeRole.isDefaultHome(this)) HomeRole.openHomeSettings(this)
        vm.checkDefaultHome(this)
    }

    /** True when the request came from tapping the gauge: then a permanent "deny" opens the permission page. */
    private var locationAskedFromGauge = false

    /** Music library permission (Library screen). */
    private val musicPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted && !shouldShowRequestPermissionRationale(MusicLibrary.permission)) {
            toast("Allow Music and audio (or Files) for Sport Launcher on this page")
            openAppPermissionPage()
        }
        vm.musicPermissionChanged()
    }

    /** Picks a picture for the top bar's logo (any image app or the Files app, a USB stick too). */
    private val logoPicker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) vm.setTopBarLogo(uri)
    }

    fun pickTopBarLogo() {
        try {
            logoPicker.launch("image/*")
        } catch (_: Throwable) {
            toast("No app on this unit can pick a picture")
        }
    }

    fun requestMusicPermission() {
        try {
            musicPermission.launch(MusicLibrary.permission)
        } catch (_: Throwable) {
            openAppPermissionPage()
        }
    }

    private val locationRequest = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true
        vm.speed.onPermissionChanged()
        if (!granted && locationAskedFromGauge &&
            !shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION)
        ) {
            // Android won't ask again ("Don't allow" twice): the only way left is the permission page.
            toast("Allow Location for Sport Launcher on this page")
            openAppPermissionPage()
        }
    }

    fun requestLocation(fromGauge: Boolean) {
        vm.markLocationPromptDone()
        locationAskedFromGauge = fromGauge
        try {
            locationRequest.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
            )
        } catch (_: Throwable) {
            openAppPermissionPage()
        }
    }

    fun openAppPermissionPage() {
        try {
            startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        } catch (_: Throwable) {
            toast("Open Android Settings > Apps > Sport Launcher > Permissions")
        }
    }

    /** Android's Notification access page: our app's own switch if the firmware has it, else the list. */
    fun openNotificationAccess() {
        vm.setMediaPrompt(false)
        val detail = Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
            .putExtra(
                Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                MediaListenerService.component(this).flattenToString(),
            )
        val list = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        for (intent in listOf(detail, list)) {
            try {
                startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            } catch (_: Throwable) {
            }
        }
        toast("Open Android Settings > Apps > Special app access > Notification access")
    }

    fun openLocationSettings() {
        try {
            startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Throwable) {
            openAppPermissionPage()
        }
    }

    fun requestHomeRole() {
        if (HomeRole.isDefaultHome(this)) {
            toast("Sport Launcher is already the Home app")
            vm.checkDefaultHome(this)
            return
        }
        val intent = HomeRole.requestRoleIntent(this)
        if (intent == null) {
            HomeRole.openHomeSettings(this)
            return
        }
        try {
            homeRoleRequest.launch(intent)
        } catch (_: Throwable) {
            HomeRole.openHomeSettings(this)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent {
            val theme by vm.theme.collectAsStateWithLifecycle()
            val hideBars by vm.hideSystemBars.collectAsStateWithLifecycle()
            LaunchedEffect(hideBars) { applySystemBars(hideBars) }
            val topBarLogo by vm.topBarLogo.collectAsStateWithLifecycle()
            SportLauncherTheme(theme = theme) {
                CompositionLocalProvider(LocalTopBarLogo provides topBarLogo) {
                LauncherApp(
                    vm,
                    onSetAsHome = ::requestHomeRole,
                    onRequestLocation = ::requestLocation,
                    onOpenPermissionPage = ::openAppPermissionPage,
                    onOpenLocationSettings = ::openLocationSettings,
                    onOpenNotificationAccess = ::openNotificationAccess,
                    onRequestMusicPermission = ::requestMusicPermission,
                    onPickTopBarLogo = ::pickTopBarLogo,
                )
                }
            }
        }
    }

    /**
     * "Hide system bars" setting (PLAN.md 4.6): asks Android to hide the status and navigation bars
     * on the launcher's screens; a swipe from the edge shows them for a moment. Many head-unit firmwares
     * draw their side rail themselves and ignore this, which is harmless.
     */
    private fun applySystemBars(hide: Boolean) {
        try {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            if (hide) {
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        } catch (_: Throwable) {
            // Firmware refused: the bars simply stay.
        }
    }

    /**
     * Back from Android's "Install unknown apps" screen (by BACK or HOME): if an update was waiting
     * for that permission, continue installing it, whichever screen we land on.
     */
    override fun onResume() {
        super.onResume()
        vm.updates.continueAfterPermission(this)
        vm.updates.onLauncherResumed() // Android's Update screen closed without an answer
        vm.checkDefaultHome(this)
        vm.speed.onPermissionChanged() // may have been changed in Android Settings meanwhile
        vm.nowPlaying.refresh() // Notification access may have just been switched on
        vm.musicPermissionChanged() // the Library permission may have been allowed in Settings
        vm.volume.refresh() // the volume may have been changed in another app
        // Debug builds are signed with a different key than releases, so they cannot update to one.
        if (!BuildConfig.DEBUG) vm.updates.autoCheck()
    }

    /** GPS only while the launcher is visible (PLAN.md 8). */
    override fun onStart() {
        super.onStart()
        vm.speed.start()
        vm.nowPlaying.start()
        vm.weather.start()
        vm.volume.start()
    }

    override fun onStop() {
        vm.speed.stop()
        vm.nowPlaying.stop()
        vm.weather.stop()
        vm.volume.stop()
        super.onStop()
    }

    /** HOME pressed while we are already in front: close All apps, Settings or Edit and show home. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME) || intent.action == Intent.ACTION_MAIN) {
            vm.goHome()
        }
    }
}

@Composable
private fun LauncherApp(
    vm: LauncherViewModel,
    onSetAsHome: () -> Unit,
    onRequestLocation: (fromGauge: Boolean) -> Unit,
    onOpenPermissionPage: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onRequestMusicPermission: () -> Unit,
    onPickTopBarLogo: () -> Unit = {},
) {
    val context = LocalContext.current
    val screen by vm.screen.collectAsStateWithLifecycle()
    val apps by vm.apps.collectAsStateWithLifecycle()
    val tiles by vm.tiles.collectAsStateWithLifecycle()
    val debug by vm.debugPackages.collectAsStateWithLifecycle()
    val showHomePrompt by vm.showHomePrompt.collectAsStateWithLifecycle()
    val speedState by vm.speed.state.collectAsStateWithLifecycle()
    val unit by vm.speedUnit.collectAsStateWithLifecycle()
    val gaugeMax by vm.gaugeMax.collectAsStateWithLifecycle()
    val locationPromptDone by vm.locationPromptDone.collectAsStateWithLifecycle()
    val nowPlaying by vm.nowPlaying.state.collectAsStateWithLifecycle()
    val showMediaPrompt by vm.showMediaPrompt.collectAsStateWithLifecycle()
    val updateState by vm.updates.state.collectAsStateWithLifecycle()
    val theme by vm.theme.collectAsStateWithLifecycle()
    val nightDim by vm.nightDim.collectAsStateWithLifecycle()
    val hideBars by vm.hideSystemBars.collectAsStateWithLifecycle()
    val speedWarn by vm.speedWarnKmh.collectAsStateWithLifecycle()
    val weatherState by vm.weather.state.collectAsStateWithLifecycle()
    val topBarLogo by vm.topBarLogo.collectAsStateWithLifecycle()

    /** Opens the car's own app behind a tile (phone, sound, navigation...). */
    fun tileOpen(id: String): Boolean {
        val tile = tiles.firstOrNull { it.id == id } ?: return false
        vm.openTile(context, tile)
        return true
    }

    /** The media dock on the new screens. */
    val onDock: (DockPlace) -> Unit = { place ->
        when (place) {
            DockPlace.Home -> vm.goHome()
            DockPlace.Library -> vm.show(Screen.Library)
            DockPlace.Music -> vm.openNowPlayingScreen()
            DockPlace.Queue -> {
                vm.openNowPlayingScreen()
                vm.setShowQueue(true)
            }
            DockPlace.Sound -> vm.show(Screen.Sound)
            DockPlace.Settings -> vm.show(Screen.CarSettings)
        }
    }
    val volumeState by vm.volume.state.collectAsStateWithLifecycle()
    val overSpeed = speedWarn > 0 && (speedState.kmh ?: 0) > speedWarn

    // The hour of the day, for "Night only" dimming. Updated once a minute while it is in use.
    val hour by produceState(currentHour(), nightDim) {
        while (nightDim == NightDim.AUTO) {
            value = currentHour()
            delay(60_000L - System.currentTimeMillis() % 60_000L)
        }
    }

    // BACK on the home screen does nothing; on other screens it returns home (from a tile being
    // edited, back to the list of tiles first).
    BackHandler(enabled = true) {
        when {
            screen == Screen.EditShortcuts && vm.editingTile.value != null -> vm.editTile(null)
            screen != Screen.Home -> vm.goHome()
            showMediaPrompt -> vm.setMediaPrompt(false)
        }
    }

    Box(Modifier.fillMaxSize()) {
        when (screen) {
            Screen.Home -> HomeScreen(
                tiles = tiles,
                speed = speedState.kmh?.let(unit::fromKmh),
                gaugeMax = gaugeMax,
                speedUnitLabel = unit.label,
                gpsStatus = speedState.status,
                gaugeHint = when {
                    overSpeed -> "Over ${unit.fromKmh(speedWarn)} ${unit.label.lowercase()}"
                    speedState.status == GpsStatus.NoPermission -> "Tap to allow location"
                    speedState.status == GpsStatus.NoGps -> "No GPS"
                    speedState.locationOff -> "Location off, tap"
                    else -> null
                },
                onGaugeClick = when {
                    speedState.status == GpsStatus.NoPermission -> ({ onRequestLocation(true) })
                    speedState.locationOff -> onOpenLocationSettings
                    else -> null
                },
                onTileClick = { tile ->
                    when (tile.id) {
                        "phone" -> vm.show(Screen.Phone)
                        "sound" -> vm.show(Screen.Sound)
                        "navigation" -> vm.show(Screen.Navigation)
                        else -> vm.openTile(context, tile)
                    }
                },
                onTileLongPress = { vm.editTile(it.id) },
                onPrevious = vm.nowPlaying::previous,
                onPlayPause = vm.nowPlaying::playPause,
                onNext = vm.nowPlaying::next,
                nowPlaying = nowPlaying,
                onNowPlayingClick = vm::openNowPlayingScreen,
                onAllApps = { vm.show(Screen.AllApps) },
                onOpenSettings = { vm.show(Screen.Settings) },
                onSettingsShortcut = { vm.show(Screen.CarSettings) },
                updateAvailable = updateState is UpdateState.Available || updateState is UpdateState.NeedsPermission,
                onAudio = { vm.show(Screen.Audio) },
                speedWarning = overSpeed,
                onStockHome = { HomeRole.openStockHome(context) },
                weather = weatherState,
                onWeatherClick = {
                    if (speedState.status == GpsStatus.NoPermission) onRequestLocation(true) else vm.weather.refresh()
                },
                volume = volumeState,
                onVolumeStep = vm.volume::step,
            )

            Screen.NowPlaying -> {
                val showQueue by vm.showQueue.collectAsStateWithLifecycle()
                NowPlayingScreen(
                    nowPlaying = nowPlaying,
                    volume = volumeState,
                    onVolume = vm.volume::setPercent,
                    onPrevious = vm.nowPlaying::previous,
                    onPlayPause = vm.nowPlaying::playPause,
                    onNext = vm.nowPlaying::next,
                    onSeek = vm.nowPlaying::seekTo,
                    onLike = vm.nowPlaying::setLiked,
                    onPlayQueueItem = vm.nowPlaying::playQueueItem,
                    onOpenPlayer = { vm.openNowPlaying(context) },
                    onNoAccess = onOpenNotificationAccess,
                    showQueue = showQueue,
                    onShowQueue = vm::setShowQueue,
                    onDock = { place ->
                        when (place) {
                            DockPlace.Music -> vm.setShowQueue(false)
                            DockPlace.Queue -> vm.setShowQueue(true)
                            else -> onDock(place)
                        }
                    },
                )
            }

            Screen.Phone -> PhoneScreen(
                typingAllowed = !vm.isMoving(),
                onCall = { number ->
                    if (vm.isMoving()) {
                        context.toast("Available when parked")
                    } else {
                        context.startSafely(
                            Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null)),
                            failMessage = "The car's phone app can't take a number. Opening it",
                        ) || tileOpen("phone")
                    }
                },
                onOpenPhoneApp = { tileOpen("phone") },
                onDock = onDock,
            )

            Screen.Sound -> {
                val eq by vm.equalizer.state.collectAsStateWithLifecycle()
                SoundScreen(
                    eq = eq,
                    onOpen = vm.equalizer::open,
                    onBand = vm.equalizer::setBand,
                    onPreset = vm.equalizer::applyPreset,
                    onOpenCarSound = { tileOpen("sound") },
                    onDock = onDock,
                )
            }

            Screen.Library -> {
                val songs by vm.songs.collectAsStateWithLifecycle()
                val permission by vm.musicPermission.collectAsStateWithLifecycle()
                LibraryScreen(
                    songs = songs,
                    hasPermission = permission,
                    onAllow = onRequestMusicPermission,
                    onPlay = { song -> context.startSafely(MusicLibrary.playIntent(song), failMessage = "No music app can play this song") },
                    onOpenPlayer = { vm.openNowPlaying(context) },
                    onDock = onDock,
                )
            }

            Screen.Navigation -> {
                // The map follows the GPS fix the speed dial already uses (read once a second).
                val position = vm.speed.lastLocation()?.takeIf { speedState.status == GpsStatus.Fix }
                    ?.let { MapPosition(it.latitude, it.longitude, if (it.hasBearing()) it.bearing else null) }
                NavigationScreen(
                    position = position,
                    tiles = vm.mapTiles,
                    onOpenMaps = { tileOpen("navigation") },
                    onDock = onDock,
                )
            }

            Screen.CarSettings -> CarSettingsScreen(
                sections = carSettingsSections(
                    context = context,
                    vm = vm,
                    theme = theme,
                    locationOn = speedState.status != GpsStatus.NoPermission && !speedState.locationOff,
                    openTile = ::tileOpen,
                    onPickTopBarLogo = onPickTopBarLogo,
                ),
                onDock = onDock,
            )

            Screen.Audio -> {
                val sources by vm.audioSources.collectAsStateWithLifecycle()
                AudioScreen(
                    sources = sources,
                    onOpen = { vm.openAudioSource(context, it) },
                    onBack = vm::goHome,
                )
            }

            Screen.AllApps -> AllAppsScreen(
                apps = apps.apps,
                loaded = apps.loaded,
                debugPackages = debug,
                onDebugChange = vm::setDebugPackages,
                onAppClick = { vm.openApp(context, it) },
                onBack = vm::goHome,
                tiles = tiles,
                onPutOnTile = { tileId, app -> vm.putAppOnTile(context, tileId, app) },
                onAppInfo = { vm.openAppInfo(context, it) },
                onDock = onDock,
            )

            Screen.Settings -> {
                val diag by vm.homeDiagnostics.collectAsStateWithLifecycle()
                SettingsScreen(
                    updates = vm.updates,
                    homeDiagnostics = diag,
                    onSetAsHome = onSetAsHome,
                    onEditShortcuts = { vm.show(Screen.EditShortcuts) },
                    location = StatusRow(
                        status = when {
                            speedState.status == GpsStatus.NoPermission -> "not allowed. The gauge shows --"
                            speedState.status == GpsStatus.NoGps -> "allowed, but this unit has no GPS receiver. The gauge shows --"
                            speedState.locationOff -> "allowed, but Android's Location switch is off"
                            speedState.status == GpsStatus.Fix -> "allowed, GPS fix"
                            else -> "allowed, searching for GPS (can take a minute; needs open sky)"
                        },
                        buttonLabel = "App permission page",
                        onClick = onOpenPermissionPage,
                    ),
                    mediaAccess = StatusRow(
                        status = if (nowPlaying.hasAccess) {
                            "on. The Music card shows the song that's playing"
                        } else {
                            "off. The Music card shows \"Tap to show now playing\""
                        },
                        buttonLabel = "Notification access page",
                        onClick = onOpenNotificationAccess,
                        help = if (nowPlaying.hasAccess) null else
                            "If the switch is greyed out (Android 13 and newer): Android Settings > Apps > " +
                                "Sport Launcher > ⋮ menu > Allow restricted settings, then try again.",
                    ),
                    speedUnit = unit,
                    onSpeedUnit = vm::setSpeedUnit,
                    gaugeMax = gaugeMax,
                    onGaugeMax = vm::setGaugeMax,
                    speedWarnKmh = speedWarn,
                    onSpeedWarnKmh = vm::setSpeedWarnKmh,
                    selectedTheme = theme,
                    onTheme = vm::setTheme,
                    nightDim = nightDim,
                    onNightDim = vm::setNightDim,
                    hideSystemBars = hideBars,
                    onHideSystemBars = vm::setHideSystemBars,
                    showPackageNames = debug,
                    hasTopBarLogo = topBarLogo != null,
                    onPickTopBarLogo = onPickTopBarLogo,
                    onClearTopBarLogo = vm::clearTopBarLogo,
                    onShowPackageNames = vm::setDebugPackages,
                    onBack = vm::goHome,
                )
            }

            Screen.EditShortcuts -> {
                val editing by vm.editingTile.collectAsStateWithLifecycle()
                val overrides by vm.overrides.collectAsStateWithLifecycle()
                val targets by vm.tileTargets.collectAsStateWithLifecycle()
                EditShortcutsScreen(
                    tiles = tiles,
                    overrides = overrides,
                    targets = targets,
                    editingId = editing,
                    apps = apps.apps,
                    appsLoaded = apps.loaded,
                    onEdit = vm::editTile,
                    onPickApp = { id, app ->
                        vm.setTileApp(id, app)
                        context.toast("${app.label} saved")
                    },
                    onPickIcon = { id, icon -> vm.setTileIcon(id, icon.key) },
                    onRename = vm::setTileLabel,
                    onReset = vm::resetTile,
                    onBack = vm::goHome,
                )
            }
        }

        if (showMediaPrompt && screen == Screen.Home) {
            // Only after the user taps "Tap to show now playing": never shown on start.
            MediaAccessPrompt(onOpen = onOpenNotificationAccess, onNotNow = { vm.setMediaPrompt(false) })
        } else if (showHomePrompt && screen == Screen.Home) {
            SetAsHomePrompt(onSetAsHome = onSetAsHome, onLater = vm::dismissHomePrompt)
        } else if (screen == Screen.Home && locationPromptDone == false &&
            speedState.status == GpsStatus.NoPermission
        ) {
            // Asked once only. After "Not now" the gauge's "Tap to allow location" is the way back.
            LocationPrompt(onAllow = { onRequestLocation(false) }, onNotNow = vm::markLocationPromptDone)
        }

        // Night dimming (PLAN.md 4.6): a plain black layer over the launcher's own screens. It draws only,
        // so taps go through to the screen underneath.
        val dimAlpha = nightDim.alphaAt(hour)
        if (dimAlpha > 0f) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = dimAlpha)))
        }
    }
}

private fun currentHour(): Int = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
