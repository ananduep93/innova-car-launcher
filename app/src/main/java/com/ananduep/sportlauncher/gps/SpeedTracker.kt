package com.ananduep.sportlauncher.gps

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * GPS dot: green = fix, grey = searching (or location switched off), red = permission off,
 * grey = [NoGps] when the unit has no GPS receiver at all.
 */
enum class GpsStatus { Fix, Searching, NoPermission, NoGps }

/**
 * What the gauge shows. [kmh] is null when there is no usable fix ("--").
 * [locationOff] is true when the phone's or unit's Location switch is off.
 */
data class SpeedState(
    val kmh: Int? = null,
    val status: GpsStatus = GpsStatus.Searching,
    val locationOff: Boolean = false,
)

/**
 * GPS speed from LocationManager's GPS provider, 1-second updates (PLAN.md 5 and 8).
 *
 * - speed (m/s) x 3.6 = km/h; if a fix has no speed, it is worked out from the distance to the last fix
 * - light smoothing (half of each change) so the needle doesn't jump
 * - under 3 km/h shows 0; no fix, or the last fix older than 5 s, shows "--"
 * - [state] changes at most once a second, so the gauge recomposes at most once a second
 * - [start] in onStart, [stop] in onStop: no GPS while the launcher is in the background
 */
class SpeedTracker(context: Context, private val scope: CoroutineScope) {

    private val app = context.applicationContext
    private val lm: LocationManager? = app.getSystemService(LocationManager::class.java)

    private val _state = MutableStateFlow(SpeedState(status = initialStatus()))
    val state: StateFlow<SpeedState> = _state.asStateFlow()

    private var wanted = false
    private var listening = false
    private var ticker: Job? = null

    // Written on the main looper (listener) and read by the ticker on the main dispatcher.
    private var lastFix: Location? = null
    private var lastFixAt = 0L // elapsedRealtime ms when it arrived
    private var smoothedKmh: Double? = null

    private val listener = object : LocationListener {
        override fun onLocationChanged(location: Location) = onFix(location)
        override fun onProviderEnabled(provider: String) = Unit
        override fun onProviderDisabled(provider: String) {
            smoothedKmh = null
        }
        @Deprecated("Needed on Android 9 and older only")
        override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) = Unit
    }

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(app, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    private fun initialStatus() = if (hasPermission()) GpsStatus.Searching else GpsStatus.NoPermission

    /** Call from onStart. */
    fun start() {
        wanted = true
        listen()
        if (ticker?.isActive != true) {
            ticker = scope.launch {
                while (isActive) {
                    publish()
                    delay(TICK_MS)
                }
            }
        }
    }

    /** Call from onStop: stops GPS so it costs no battery in the background. */
    fun stop() {
        wanted = false
        ticker?.cancel()
        ticker = null
        unlisten()
    }

    /** The latest GPS fix while the home screen is visible (for the weather), or null. */
    fun lastLocation(): Location? = lastFix

    /** Call after the permission may have changed (permission result, back from Settings). */
    fun onPermissionChanged() {
        if (wanted) listen()
        publish()
    }

    @SuppressLint("MissingPermission") // checked in hasPermission()
    private fun listen() {
        if (listening || lm == null || !hasPermission()) return
        try {
            if (lm.allProviders.contains(LocationManager.GPS_PROVIDER)) {
                lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, UPDATE_MS, 0f, listener, Looper.getMainLooper())
                listening = true
            }
        } catch (t: Throwable) {
            Log.w(TAG, "requestLocationUpdates failed", t)
        }
    }

    private fun unlisten() {
        if (!listening) return
        try {
            lm?.removeUpdates(listener)
        } catch (_: Throwable) {
        }
        listening = false
        lastFix = null
        smoothedKmh = null
    }

    private fun onFix(loc: Location) {
        val now = SystemClock.elapsedRealtime()
        val prev = lastFix
        val rawKmh: Double? = when {
            loc.hasSpeed() -> loc.speed * 3.6
            prev != null -> {
                val dt = (loc.elapsedRealtimeNanos - prev.elapsedRealtimeNanos) / 1e9
                if (dt in 0.2..10.0) prev.distanceTo(loc) / dt * 3.6 else null
            }
            else -> null
        }
        lastFix = loc
        lastFixAt = now
        if (rawKmh != null && rawKmh.isFinite() && rawKmh >= 0) {
            val s = smoothedKmh
            smoothedKmh = if (s == null) rawKmh else s + (rawKmh - s) * SMOOTHING
        }
    }

    /** False when this unit has no GPS receiver (no GPS provider), so the gauge never says "Searching". */
    private fun hasGpsProvider(): Boolean = try {
        lm?.allProviders?.contains(LocationManager.GPS_PROVIDER) == true
    } catch (_: Throwable) {
        false
    }

    private fun publish() {
        val permission = hasPermission()
        val providerOn = try {
            lm?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true
        } catch (_: Throwable) {
            false
        }
        val fresh = lastFix != null && SystemClock.elapsedRealtime() - lastFixAt <= STALE_MS
        val speed = smoothedKmh
        _state.value = when {
            !permission -> SpeedState(null, GpsStatus.NoPermission)
            !hasGpsProvider() -> SpeedState(null, GpsStatus.NoGps)
            fresh && speed != null -> SpeedState(if (speed < MIN_KMH) 0 else speed.roundToInt(), GpsStatus.Fix)
            else -> SpeedState(null, GpsStatus.Searching, locationOff = !providerOn)
        }
    }

    companion object {
        private const val TAG = "SpeedTracker"
        private const val UPDATE_MS = 1000L
        private const val TICK_MS = 1000L
        private const val STALE_MS = 5000L
        private const val MIN_KMH = 3.0
        private const val SMOOTHING = 0.5
    }
}
