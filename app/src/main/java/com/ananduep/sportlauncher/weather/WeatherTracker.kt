package com.ananduep.sportlauncher.weather

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.roundToInt

/** Why there is no weather to show (null = there is). */
enum class WeatherProblem { NoPermission, NoLocation, Offline }

/** What the home screen shows under the clock. [code] is the WMO weather code Open-Meteo returns. */
data class WeatherState(
    val tempC: Int? = null,
    val code: Int? = null,
    val isDay: Boolean = true,
    val problem: WeatherProblem? = null,
    val loading: Boolean = false,
) {
    val hasData: Boolean get() = tempC != null && code != null
}

/**
 * Current weather from Open-Meteo (free, no account or key). Only a rounded position (1 decimal,
 * about 11 km) is sent. Fetched when the home screen is visible: at once if there is nothing yet,
 * then every [REFRESH_MS]; a failed fetch is tried again after [RETRY_MS]. The last result is saved,
 * so it shows straight away after the unit wakes up.
 */
class WeatherTracker(
    context: Context,
    private val scope: CoroutineScope,
    /** Latest GPS fix from the speed gauge, if any. */
    private val lastFix: () -> Location?,
) {
    private val app = context.applicationContext
    private val prefs = app.getSharedPreferences("weather", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(loadSaved())
    val state: StateFlow<WeatherState> = _state.asStateFlow()

    private var job: Job? = null
    private var lastSuccess = prefs.getLong(KEY_TIME, 0L)
    private var lastAttempt = 0L

    /** Call from onStart. */
    fun start() {
        if (job?.isActive == true) return
        job = scope.launch {
            while (isActive) {
                val now = System.currentTimeMillis()
                val due = !_state.value.hasData || now - lastSuccess > REFRESH_MS
                if (due && now - lastAttempt > RETRY_MS) fetch()
                delay(CHECK_MS)
            }
        }
    }

    /** Call from onStop: no network use in the background. */
    fun stop() {
        job?.cancel()
        job = null
    }

    /** Tap on the weather: try again now. */
    fun refresh() {
        lastAttempt = 0L
        scope.launch { fetch() }
    }

    private suspend fun fetch() {
        lastAttempt = System.currentTimeMillis()
        if (!hasPermission()) {
            _state.value = _state.value.copy(problem = WeatherProblem.NoPermission.takeUnless { _state.value.hasData }, loading = false)
            return
        }
        val loc = lastFix() ?: lastKnown()
        if (loc == null) {
            _state.value = _state.value.copy(problem = WeatherProblem.NoLocation.takeUnless { _state.value.hasData }, loading = false)
            return
        }
        _state.value = _state.value.copy(loading = true)
        try {
            val result = withContext(Dispatchers.IO) { download(loc.latitude, loc.longitude) }
            lastSuccess = System.currentTimeMillis()
            _state.value = result
            prefs.edit()
                .putInt(KEY_TEMP, result.tempC ?: 0)
                .putInt(KEY_CODE, result.code ?: 0)
                .putBoolean(KEY_DAY, result.isDay)
                .putLong(KEY_TIME, lastSuccess)
                .apply()
        } catch (t: Throwable) {
            Log.w(TAG, "Weather fetch failed", t)
            _state.value = _state.value.copy(problem = WeatherProblem.Offline.takeUnless { _state.value.hasData }, loading = false)
        }
    }

    private fun download(lat: Double, lon: Double): WeatherState {
        val url = String.format(
            Locale.US,
            "https://api.open-meteo.com/v1/forecast?latitude=%.1f&longitude=%.1f&current=temperature_2m,weather_code,is_day",
            lat,
            lon,
        )
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("User-Agent", "SportLauncher-Weather")
        }
        try {
            if (conn.responseCode != HttpURLConnection.HTTP_OK) throw IOException("Weather answered ${conn.responseCode}")
            val text = conn.inputStream.bufferedReader().use { r ->
                val buf = CharArray(16 * 1024)
                val n = r.read(buf)
                if (n <= 0) "" else String(buf, 0, n)
            }
            val current = JSONObject(text).getJSONObject("current")
            return WeatherState(
                tempC = current.getDouble("temperature_2m").roundToInt(),
                code = current.getInt("weather_code"),
                isDay = current.optInt("is_day", 1) == 1,
            )
        } finally {
            conn.disconnect()
        }
    }

    private fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(app, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(app, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission") // checked in hasPermission()
    private fun lastKnown(): Location? {
        val lm = app.getSystemService(LocationManager::class.java) ?: return null
        return listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
            .mapNotNull { p ->
                try {
                    lm.getLastKnownLocation(p)
                } catch (_: Throwable) {
                    null
                }
            }
            .maxByOrNull { it.time }
    }

    private fun loadSaved(): WeatherState {
        val time = prefs.getLong(KEY_TIME, 0L)
        if (time <= 0 || System.currentTimeMillis() - time > SAVED_VALID_MS) return WeatherState(loading = true)
        return WeatherState(
            tempC = prefs.getInt(KEY_TEMP, 0),
            code = prefs.getInt(KEY_CODE, 0),
            isDay = prefs.getBoolean(KEY_DAY, true),
        )
    }

    private companion object {
        const val TAG = "WeatherTracker"
        const val REFRESH_MS = 30L * 60 * 1000
        const val RETRY_MS = 5L * 60 * 1000
        const val CHECK_MS = 30_000L
        const val SAVED_VALID_MS = 6L * 60 * 60 * 1000
        const val KEY_TEMP = "temp"
        const val KEY_CODE = "code"
        const val KEY_DAY = "day"
        const val KEY_TIME = "time"
    }
}

/** Short English name for a WMO weather code (as used by Open-Meteo). */
fun weatherLabel(code: Int): String = when (code) {
    0 -> "Clear"
    1 -> "Mainly clear"
    2 -> "Partly cloudy"
    3 -> "Cloudy"
    45, 48 -> "Fog"
    51, 53, 55, 56, 57 -> "Drizzle"
    61, 63, 66 -> "Rain"
    65, 67 -> "Heavy rain"
    71, 73, 75, 77 -> "Snow"
    80, 81 -> "Showers"
    82 -> "Heavy showers"
    85, 86 -> "Snow showers"
    95 -> "Thunderstorm"
    96, 99 -> "Thunderstorm, hail"
    else -> "Weather"
}

/** Which picture to draw for a WMO weather code. */
enum class WeatherKind { Clear, PartlyCloudy, Cloudy, Fog, Rain, Snow, Thunder }

fun weatherKind(code: Int): WeatherKind = when (code) {
    0, 1 -> WeatherKind.Clear
    2 -> WeatherKind.PartlyCloudy
    3 -> WeatherKind.Cloudy
    45, 48 -> WeatherKind.Fog
    in 51..67, in 80..82 -> WeatherKind.Rain
    in 71..77, 85, 86 -> WeatherKind.Snow
    in 95..99 -> WeatherKind.Thunder
    else -> WeatherKind.Cloudy
}
