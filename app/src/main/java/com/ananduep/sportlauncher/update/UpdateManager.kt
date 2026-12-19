package com.ananduep.sportlauncher.update

import android.app.Application
import android.content.Context
import com.ananduep.sportlauncher.BuildConfig
import com.ananduep.sportlauncher.data.toast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data class UpToDate(val latestTag: String?) : UpdateState
    data class Available(val release: ReleaseInfo) : UpdateState
    data class Downloading(val release: ReleaseInfo, val progress: Float) : UpdateState
    /** Downloaded, waiting for the user to allow "Install unknown apps" for this app. */
    data class NeedsPermission(val release: ReleaseInfo, val apk: File) : UpdateState
    data class Installing(val release: ReleaseInfo) : UpdateState
    data class Failed(val message: String) : UpdateState
}

/**
 * Checks GitHub for a newer release, downloads its APK and passes it to Android's installer.
 * Checks automatically at most once every [AUTO_CHECK_INTERVAL_MS]; the user can always check by hand.
 *
 * One instance per process (see [get]): Android may recreate the launcher's activity (and its
 * ViewModel) while the user is in the "Install unknown apps" screen, and the pending update must survive that.
 */
class UpdateManager private constructor(private val app: Application, private val scope: CoroutineScope) {

    private val prefs = app.getSharedPreferences("updates", Context.MODE_PRIVATE)
    private val updatesDir = File(app.cacheDir, "updates")
    private var job: Job? = null

    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    val currentVersion: String = BuildConfig.VERSION_NAME

    /**
     * True while the car is moving (set by the ViewModel from the GPS gauge). Downloads and installs
     * are refused while it returns true: an install restarts the home screen and may show Android's
     * "Update" screen, which must never happen while driving.
     */
    @Volatile
    var isMoving: () -> Boolean = { false }

    init {
        // Leftover APK from a previous update: it is installed (or abandoned) by now.
        runCatching { updatesDir.listFiles()?.forEach { it.delete() } }
    }

    /**
     * Quiet background check, on start-up and whenever the launcher comes back to the front (at most
     * every [AUTO_CHECK_INTERVAL_MS]). It ONLY checks: a newer release sets [UpdateState.Available],
     * which shows a small badge by the clock. Nothing is downloaded or installed until the user taps
     * "Download and install" in Settings, and never while the car is moving.
     */
    fun autoCheck() {
        val last = prefs.getLong(KEY_LAST_CHECK, 0L)
        if (System.currentTimeMillis() - last < AUTO_CHECK_INTERVAL_MS) return
        check(manual = false)
    }

    fun check(manual: Boolean = true) {
        if (job?.isActive == true) return
        job = scope.launch {
            if (manual) _state.value = UpdateState.Checking
            val result = runCatching { UpdateChecker.fetchLatest() }
            prefs.edit().putLong(KEY_LAST_CHECK, System.currentTimeMillis()).apply()
            result.onSuccess { release ->
                if (release != null && UpdateChecker.isNewer(release.tag, currentVersion)) {
                    // A background check never replaces an install step the user already started.
                    val busy = _state.value is UpdateState.NeedsPermission || _state.value is UpdateState.Installing
                    if (manual || !busy) {
                        _state.value = UpdateState.Available(release)
                    }
                } else if (manual) {
                    _state.value = UpdateState.UpToDate(release?.tag)
                }
            }.onFailure {
                if (manual) _state.value = UpdateState.Failed("Could not reach GitHub. Check the internet connection.")
            }
        }
    }

    /** Downloads the available release and starts the install. Only ever called from the user's tap. */
    fun downloadAndInstall(context: Context) {
        if (refuseWhileMoving(context)) return
        val release = when (val s = _state.value) {
            is UpdateState.Available -> s.release
            is UpdateState.NeedsPermission -> return continueAfterPermission(context)
            else -> return
        }
        if (job?.isActive == true) return
        job = scope.launch {
            _state.value = UpdateState.Downloading(release, 0f)
            val apk = File(updatesDir.apply { mkdirs() }, "sport-launcher-update.apk")
            val result = runCatching {
                UpdateChecker.download(release, apk) { p -> _state.value = UpdateState.Downloading(release, p) }
            }
            if (result.isFailure) {
                apk.delete()
                _state.value = UpdateState.Failed("Download failed. Try again.")
                return@launch
            }
            if (!UpdateInstaller.canInstall(context)) {
                _state.value = UpdateState.NeedsPermission(release, apk)
                UpdateInstaller.openInstallPermissionSettings(context)
                return@launch
            }
            // The car started moving during the download: install nothing. The user taps again when parked.
            if (isMoving()) {
                apk.delete()
                _state.value = UpdateState.Available(release)
                context.toast(PARK_MESSAGE)
                return@launch
            }
            install(context, release, apk)
        }
    }

    /** Call when the Settings screen comes back to the front (e.g. after granting the permission). */
    fun continueAfterPermission(context: Context) {
        val s = _state.value as? UpdateState.NeedsPermission ?: return
        if (isMoving()) return // the Settings button says "Park the car to update"
        if (UpdateInstaller.canInstall(context) && s.apk.isFile) install(context, s.release, s.apk)
    }

    /** True (with a toast) when the car is moving, so nothing is downloaded or installed. */
    private fun refuseWhileMoving(context: Context): Boolean {
        if (!isMoving()) return false
        context.toast(PARK_MESSAGE)
        return true
    }

    fun openPermissionSettings(context: Context) = UpdateInstaller.openInstallPermissionSettings(context)

    private fun install(context: Context, release: ReleaseInfo, apk: File) {
        _state.value = UpdateState.Installing(release)
        if (!UpdateInstaller.install(context, apk)) {
            _state.value = UpdateState.Available(release)
        }
    }

    companion object {
        private const val KEY_LAST_CHECK = "last_check"
        private const val AUTO_CHECK_INTERVAL_MS = 3L * 60 * 60 * 1000
        const val PARK_MESSAGE = "Park the car to update"

        @Volatile
        private var instance: UpdateManager? = null

        fun get(app: Application): UpdateManager =
            instance ?: synchronized(this) {
                instance ?: UpdateManager(app, CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate))
                    .also { instance = it }
            }
    }
}
