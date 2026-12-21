package com.ananduep.sportlauncher

import com.ananduep.sportlauncher.data.TopBarLogo

import android.net.Uri

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ananduep.sportlauncher.data.AppEntry
import com.ananduep.sportlauncher.data.AppRef
import com.ananduep.sportlauncher.data.AppRepository
import com.ananduep.sportlauncher.data.AudioSources
import com.ananduep.sportlauncher.data.NightDim
import com.ananduep.sportlauncher.data.DefaultTiles
import com.ananduep.sportlauncher.data.HomeRole
import com.ananduep.sportlauncher.data.SettingsStore
import com.ananduep.sportlauncher.data.SpeedUnit
import com.ananduep.sportlauncher.gps.SpeedTracker
import com.ananduep.sportlauncher.media.NowPlayingTracker
import com.ananduep.sportlauncher.data.TileConfig
import com.ananduep.sportlauncher.data.TileOverride
import com.ananduep.sportlauncher.data.startSafely
import com.ananduep.sportlauncher.data.toast
import com.ananduep.sportlauncher.ui.theme.AppTheme
import com.ananduep.sportlauncher.ui.theme.BlueGlowTheme
import com.ananduep.sportlauncher.ui.theme.themeByKey
import com.ananduep.sportlauncher.update.UpdateManager
import com.ananduep.sportlauncher.audio.VolumeTracker
import com.ananduep.sportlauncher.audio.CarEqualizer
import com.ananduep.sportlauncher.data.MusicLibrary
import com.ananduep.sportlauncher.data.Song
import com.ananduep.sportlauncher.map.MapTiles
import com.ananduep.sportlauncher.weather.WeatherTracker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

enum class Screen { Home, AllApps, Settings, EditShortcuts, Audio, NowPlaying, Phone, Sound, CarSettings, Library, Navigation }

data class AppsState(
    val apps: List<AppEntry> = emptyList(),
    val loaded: Boolean = false,
)

class LauncherViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = AppRepository(app)
    private val store = SettingsStore(app)
    private val iconCache: MutableMap<String, ImageBitmap> = ConcurrentHashMap()
    private val iconSizePx = (64 * app.resources.displayMetrics.density).toInt().coerceAtLeast(48)
    private var loadJob: Job? = null

    val updates = UpdateManager.get(app)

    /** GPS speed for the gauge; MainActivity starts it in onStart and stops it in onStop. */
    val speed = SpeedTracker(app, viewModelScope)

    /** Now playing from media sessions; MainActivity starts it in onStart and stops it in onStop. */
    val nowPlaying = NowPlayingTracker(app, viewModelScope)

    /** Weather under the clock; MainActivity starts it in onStart and stops it in onStop. */
    val weather = WeatherTracker(app, viewModelScope) { speed.lastLocation() }

    /** The car's media volume for the volume dial; started and stopped with the screen. */
    val volume = VolumeTracker(app)

    /**
     * True while the GPS gauge shows more than [PARKED_MAX_KMH]. No GPS fix counts as parked, so a
     * unit without GPS can still open Settings. Used to keep Settings, Edit shortcuts and updates
     * for when the car is parked.
     */
    fun isMoving(): Boolean = (speed.state.value.kmh ?: 0) > PARKED_MAX_KMH

    private val movingCheck: () -> Boolean = ::isMoving

    init {
        updates.isMoving = movingCheck
    }

    /** Picture at the left of the top bar, picked by the user (null = none). */
    private val _topBarLogo = MutableStateFlow<ImageBitmap?>(null)
    val topBarLogo: StateFlow<ImageBitmap?> = _topBarLogo.asStateFlow()

    init {
        viewModelScope.launch { _topBarLogo.value = withContext(Dispatchers.IO) { TopBarLogo.load(app) } }
    }

    fun setTopBarLogo(uri: Uri) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val ok = withContext(Dispatchers.IO) { TopBarLogo.save(app, uri) }
            if (ok) {
                _topBarLogo.value = withContext(Dispatchers.IO) { TopBarLogo.load(app) }
                app.toast("Logo set")
            } else {
                app.toast("That file is not a picture the unit can read")
            }
        }
    }

    fun clearTopBarLogo() {
        TopBarLogo.clear(getApplication())
        _topBarLogo.value = null
    }

    /** In-app screen explaining Notification access. Shown only when the user taps the bar's hint. */
    private val _showMediaPrompt = MutableStateFlow(false)
    val showMediaPrompt: StateFlow<Boolean> = _showMediaPrompt.asStateFlow()

    fun setMediaPrompt(show: Boolean) {
        _showMediaPrompt.value = show
    }

    /** Now Playing screen: the queue list instead of the song details. */
    private val _showQueue = MutableStateFlow(false)
    val showQueue: StateFlow<Boolean> = _showQueue.asStateFlow()

    fun setShowQueue(show: Boolean) {
        _showQueue.value = show
    }

    /** System equalizer for the Sound screen (opened the first time that screen shows). */
    val equalizer = CarEqualizer(app)

    /** Map pictures for the Navigation screen. */
    val mapTiles = MapTiles(viewModelScope)

    /** Songs on the unit for the Library screen; null while loading. */
    private val _songs = MutableStateFlow<List<Song>?>(null)
    val songs: StateFlow<List<Song>?> = _songs.asStateFlow()

    /** Whether the Library may read the songs on the unit (storage / music permission). */
    private val _musicPermission = MutableStateFlow(MusicLibrary.hasPermission(app))
    val musicPermission: StateFlow<Boolean> = _musicPermission.asStateFlow()

    /** Called after the permission prompt closes: reads the answer and loads the songs if allowed. */
    fun musicPermissionChanged() {
        val was = _musicPermission.value
        val now = MusicLibrary.hasPermission(getApplication())
        _musicPermission.value = now
        if (now && !was) loadSongs()
    }

    fun loadSongs() {
        viewModelScope.launch {
            _songs.value = null
            _songs.value = withContext(Dispatchers.IO) { MusicLibrary.load(getApplication()) }
        }
    }

    /** Music bar on home: the Now Playing screen (needs Notification access to show the song). */
    fun openNowPlayingScreen() {
        if (!nowPlaying.state.value.hasAccess) {
            show(Screen.Home)
            _showMediaPrompt.value = true
            return
        }
        _showQueue.value = false
        show(Screen.NowPlaying)
    }

    /** Tap on the album art (or Library): the app that owns the session, else the Music tile's app. */
    fun openNowPlaying(context: Context) {
        if (!nowPlaying.state.value.hasAccess) {
            _showMediaPrompt.value = true
            return
        }
        if (nowPlaying.openSessionApp()) return
        tiles.value.firstOrNull { it.id == "music" }?.let { openTile(context, it) }
    }

    val speedUnit: StateFlow<SpeedUnit> =
        store.speedUnit.stateIn(viewModelScope, SharingStarted.Eagerly, SpeedUnit.KMH)
    val gaugeMax: StateFlow<Int> = store.gaugeMax.stateIn(viewModelScope, SharingStarted.Eagerly, 200)

    /** null until DataStore is read, so the location prompt never flashes up by mistake. */
    val locationPromptDone: StateFlow<Boolean?> =
        store.locationPromptDone.map<Boolean, Boolean?> { it }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** The chosen look (Sport red or Classic black). */
    val theme: StateFlow<AppTheme> =
        store.themeKey.map { themeByKey(it) }.stateIn(viewModelScope, SharingStarted.Eagerly, BlueGlowTheme)

    val nightDim: StateFlow<NightDim> = store.nightDim.stateIn(viewModelScope, SharingStarted.Eagerly, NightDim.OFF)

    val hideSystemBars: StateFlow<Boolean> =
        store.hideSystemBars.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** Speed warning in km/h (0 = off). */
    val speedWarnKmh: StateFlow<Int> = store.speedWarnKmh.stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    fun setSpeedWarnKmh(kmh: Int) {
        viewModelScope.launch { store.setSpeedWarnKmh(kmh) }
    }

    fun setTheme(theme: AppTheme) {
        viewModelScope.launch { store.setThemeKey(theme.key) }
    }

    fun setNightDim(dim: NightDim) {
        viewModelScope.launch { store.setNightDim(dim) }
    }

    fun setHideSystemBars(on: Boolean) {
        viewModelScope.launch { store.setHideSystemBars(on) }
    }

    /** Audio sources found on this unit; null while they are being looked up. */
    private val _audioSources = MutableStateFlow<List<TileConfig>?>(null)
    val audioSources: StateFlow<List<TileConfig>?> = _audioSources.asStateFlow()

    private fun refreshAudioSources() {
        viewModelScope.launch {
            val disc = discovered.value
            _audioSources.value = withContext(Dispatchers.IO) {
                AudioSources.all.filter { source ->
                    try {
                        repo.resolveTile(source, disc) != null
                    } catch (_: Throwable) {
                        false
                    }
                }
            }
        }
    }

    fun setSpeedUnit(unit: SpeedUnit) {
        viewModelScope.launch { store.setSpeedUnit(unit) }
    }

    fun setGaugeMax(max: Int) {
        viewModelScope.launch { store.setGaugeMax(max) }
    }

    fun markLocationPromptDone() {
        viewModelScope.launch { store.setLocationPromptDone() }
    }

    private val _screen = MutableStateFlow(Screen.Home)
    val screen: StateFlow<Screen> = _screen.asStateFlow()

    /** Tile being edited in Edit shortcuts; null shows the list of 6 tiles. */
    private val _editingTile = MutableStateFlow<String?>(null)
    val editingTile: StateFlow<String?> = _editingTile.asStateFlow()

    private val _apps = MutableStateFlow(AppsState())
    val apps: StateFlow<AppsState> = _apps.asStateFlow()

    private val _debugPackages = MutableStateFlow(false)
    val debugPackages: StateFlow<Boolean> = _debugPackages.asStateFlow()

    /** The user's saved changes per tile id. */
    val overrides: StateFlow<Map<String, TileOverride>> =
        store.tileOverrides.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    /** The 6 tiles with the user's changes applied. */
    val tiles: StateFlow<List<TileConfig>> = store.tileOverrides
        .map { o -> DefaultTiles.all.map { DefaultTiles.merge(it, o[it.id]) } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, DefaultTiles.all)

    /** Stock apps found by label (saved in DataStore, refreshed when apps change). */
    val discovered: StateFlow<Map<String, AppRef>> =
        store.discovered.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    /** Tile id -> label of the app it opens now (null = nothing found). For Edit shortcuts. */
    private val _tileTargets = MutableStateFlow<Map<String, String?>>(emptyMap())
    val tileTargets: StateFlow<Map<String, String?>> = _tileTargets.asStateFlow()

    /** Full-screen "Set Sport Launcher as Home" prompt. */
    private val _showHomePrompt = MutableStateFlow(false)
    val showHomePrompt: StateFlow<Boolean> = _showHomePrompt.asStateFlow()
    private var homePromptDismissed = false

    private val _homeDiagnostics = MutableStateFlow("")
    val homeDiagnostics: StateFlow<String> = _homeDiagnostics.asStateFlow()

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val pkg = intent.data?.schemeSpecificPart
            if (pkg != null) iconCache.keys.removeAll { it.startsWith("$pkg/") }
            refreshApps()
        }
    }

    init {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(app, packageReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        refreshApps()
    }

    /** Reloads All apps, re-runs discovery and saves any change. */
    fun refreshApps() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val list = withContext(Dispatchers.IO) { repo.loadApps(iconCache, iconSizePx) }
            _apps.value = AppsState(apps = list, loaded = true)
            runDiscovery()
            if (_screen.value == Screen.EditShortcuts) refreshTileTargets()
        }
    }

    private suspend fun runDiscovery() {
        try {
            val found = withContext(Dispatchers.IO) { repo.discover() }
            if (found != store.discovered.first()) store.saveDiscovered(found)
        } catch (_: Throwable) {
            // Discovery is best effort; tiles still try a live label search.
        }
    }

    /** Called from MainActivity.onResume: shows the Home prompt while we are not the default home. */
    fun checkDefaultHome(context: Context) {
        val isDefault = HomeRole.isDefaultHome(context)
        _showHomePrompt.value = !isDefault && !homePromptDismissed
        _homeDiagnostics.value = HomeRole.diagnostics(context)
    }

    fun dismissHomePrompt() {
        homePromptDismissed = true
        _showHomePrompt.value = false
    }

    fun show(screen: Screen) {
        if ((screen == Screen.Settings || screen == Screen.EditShortcuts) &&
            _screen.value != screen && isMoving()
        ) {
            getApplication<Application>().toast("Available when parked")
            return
        }
        _screen.value = screen
        if (screen == Screen.EditShortcuts) refreshTileTargets()
        if (screen == Screen.Audio) refreshAudioSources()
        if (screen == Screen.Library) loadSongs()
        if (screen != Screen.EditShortcuts) _editingTile.value = null
    }

    /** HOME or BACK to the home screen: closes All apps, Settings and Edit shortcuts. */
    fun goHome() {
        _showMediaPrompt.value = false
        show(Screen.Home)
    }

    fun setDebugPackages(on: Boolean) = _debugPackages.update { on }

    fun openTile(context: Context, tile: TileConfig) {
        viewModelScope.launch {
            val disc = discovered.value
            val intent = withContext(Dispatchers.IO) {
                try {
                    repo.resolveTile(tile, disc)
                } catch (_: Throwable) {
                    null
                }
            }
            if (intent == null) {
                context.toast("No app found for ${tile.label}. Pick one.")
                editTile(tile.id)
            } else {
                context.startSafely(intent, failMessage = "Could not open ${tile.label}. Pick another app in Edit shortcuts")
            }
        }
    }

    /** Audio screen: opens a source's app. Never jumps to Edit shortcuts (sources are not tiles). */
    fun openAudioSource(context: Context, source: TileConfig) {
        viewModelScope.launch {
            val disc = discovered.value
            val intent = withContext(Dispatchers.IO) {
                try {
                    repo.resolveTile(source, disc)
                } catch (_: Throwable) {
                    null
                }
            }
            context.startSafely(intent, failMessage = "Could not open ${source.label}")
        }
    }

    /** All apps long-press: put [app] on a home tile. Parked only, like Edit shortcuts. */
    fun putAppOnTile(context: Context, tileId: String, app: AppEntry) {
        if (isMoving()) {
            context.toast("Available when parked")
            return
        }
        setTileApp(tileId, app)
        val tile = tiles.value.firstOrNull { it.id == tileId }?.label ?: "the tile"
        context.toast("${app.label} is now on $tile")
    }

    /** All apps long-press: Android's App info page for [app]. */
    fun openAppInfo(context: Context, app: AppEntry) {
        context.startSafely(
            Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                .setData(android.net.Uri.parse("package:${app.packageName}")),
            failMessage = "Could not open App info",
        )
    }

    fun openApp(context: Context, app: AppEntry) {
        context.startSafely(
            AppRepository.launchIntentFor(app.packageName, app.activityName),
            failMessage = "Could not open ${app.label}",
        )
    }

    // ---- Edit shortcuts ----

    fun editTile(id: String?) {
        if (_screen.value != Screen.EditShortcuts) {
            show(Screen.EditShortcuts)
            if (_screen.value != Screen.EditShortcuts) return // refused while moving
        }
        _editingTile.value = id
    }

    fun setTileApp(id: String, app: AppEntry) = updateOverride(id) {
        it.copy(packageName = app.packageName, activityName = app.activityName)
    }

    fun setTileIcon(id: String, iconKey: String) = updateOverride(id) { it.copy(iconKey = iconKey) }

    fun setTileLabel(id: String, label: String) = updateOverride(id) {
        val trimmed = label.trim().take(MAX_LABEL)
        val default = DefaultTiles.byId(id)?.label
        it.copy(label = trimmed.takeIf { t -> t.isNotEmpty() && t != default })
    }

    fun resetTile(id: String) {
        viewModelScope.launch {
            store.resetTile(id)
            refreshTileTargets()
        }
    }

    private fun updateOverride(id: String, change: (TileOverride) -> TileOverride) {
        viewModelScope.launch {
            val current = overrides.value[id] ?: TileOverride()
            store.saveTileOverride(id, change(current))
            refreshTileTargets()
        }
    }

    private fun refreshTileTargets() {
        viewModelScope.launch {
            // Wait for the saved change to reach [tiles] before describing it.
            val o = store.tileOverrides.first()
            val list = DefaultTiles.all.map { DefaultTiles.merge(it, o[it.id]) }
            val disc = store.discovered.first()
            _tileTargets.value = withContext(Dispatchers.IO) {
                list.associate { t ->
                    t.id to try {
                        repo.describeTarget(t, disc)
                    } catch (_: Throwable) {
                        null
                    }
                }
            }
        }
    }

    override fun onCleared() {
        // UpdateManager lives for the whole process; don't keep this ViewModel alive through it
        // (unless a newer ViewModel has already put in its own check).
        if (updates.isMoving === movingCheck) updates.isMoving = { false }
        speed.stop()
        nowPlaying.stop()
        weather.stop()
        volume.stop()
        equalizer.release()
        try {
            getApplication<Application>().unregisterReceiver(packageReceiver)
        } catch (_: Throwable) {
        }
        super.onCleared()
    }

    companion object {
        /** Above this GPS speed the car counts as moving (PLAN.md 9: parked-only screens). */
        const val PARKED_MAX_KMH = 5

        const val MAX_LABEL = 16
    }
}
