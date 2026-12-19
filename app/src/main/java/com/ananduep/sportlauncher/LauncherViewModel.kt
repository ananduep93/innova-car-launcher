package com.ananduep.sportlauncher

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
import com.ananduep.sportlauncher.data.AppRepository
import com.ananduep.sportlauncher.data.DefaultTiles
import com.ananduep.sportlauncher.data.TileConfig
import com.ananduep.sportlauncher.data.startSafely
import com.ananduep.sportlauncher.update.UpdateManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

enum class Screen { Home, AllApps, Settings }

data class AppsState(
    val apps: List<AppEntry> = emptyList(),
    val loaded: Boolean = false,
)

class LauncherViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = AppRepository(app)
    private val iconCache: MutableMap<String, ImageBitmap> = ConcurrentHashMap()
    private val iconSizePx = (64 * app.resources.displayMetrics.density).toInt().coerceAtLeast(48)
    private var loadJob: Job? = null

    val updates = UpdateManager(app, viewModelScope)

    private val _screen = MutableStateFlow(Screen.Home)
    val screen: StateFlow<Screen> = _screen.asStateFlow()

    private val _apps = MutableStateFlow(AppsState())
    val apps: StateFlow<AppsState> = _apps.asStateFlow()

    private val _debugPackages = MutableStateFlow(false)
    val debugPackages: StateFlow<Boolean> = _debugPackages.asStateFlow()

    private val _tiles = MutableStateFlow(DefaultTiles.all)
    val tiles: StateFlow<List<TileConfig>> = _tiles.asStateFlow()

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
        // Debug builds are signed with a different key than releases, so they cannot update to one.
        if (!BuildConfig.DEBUG) updates.autoCheck()
    }

    fun refreshApps() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val list = withContext(Dispatchers.IO) { repo.loadApps(iconCache, iconSizePx) }
            _apps.value = AppsState(apps = list, loaded = true)
        }
    }

    fun show(screen: Screen) {
        _screen.value = screen
    }

    fun goHome() = show(Screen.Home)

    fun setDebugPackages(on: Boolean) = _debugPackages.update { on }

    fun openTile(context: Context, tile: TileConfig) {
        val intent = try {
            repo.resolveTile(tile, _apps.value.apps)
        } catch (_: Throwable) {
            null
        }
        context.startSafely(intent, failMessage = "App not found, set it in Edit shortcuts")
    }

    fun openApp(context: Context, app: AppEntry) {
        context.startSafely(
            AppRepository.launchIntentFor(app.packageName, app.activityName),
            failMessage = "Could not open ${app.label}",
        )
    }

    override fun onCleared() {
        try {
            getApplication<Application>().unregisterReceiver(packageReceiver)
        } catch (_: Throwable) {
        }
        super.onCleared()
    }
}
