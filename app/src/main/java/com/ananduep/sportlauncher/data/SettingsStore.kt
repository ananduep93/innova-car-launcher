package com.ananduep.sportlauncher.data

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import java.io.IOException

private val Context.launcherStore: DataStore<Preferences> by preferencesDataStore(name = "launcher")

/**
 * Saved launcher choices (DataStore, in the app's private storage). Survives reboots and app updates;
 * removed only if the app is uninstalled or its data is cleared.
 */
class SettingsStore(context: Context) {
    private val store = context.applicationContext.launcherStore

    private val prefs: Flow<Preferences> = store.data.catch { e ->
        if (e is IOException) {
            Log.w(TAG, "DataStore read failed, using defaults", e)
            emit(emptyPreferences())
        } else throw e
    }

    /** Tile id -> the user's changes. */
    val tileOverrides: Flow<Map<String, TileOverride>> = prefs.map { p ->
        DefaultTiles.all.mapNotNull { tile ->
            p[tileKey(tile.id)]?.let { json -> parseOverride(json)?.let { tile.id to it } }
        }.toMap()
    }

    /** Lower-case label -> app found for it last time discovery ran. */
    val discovered: Flow<Map<String, AppRef>> = prefs.map { p ->
        p[DISCOVERED]?.let(::parseDiscovered) ?: emptyMap()
    }

    val speedUnit: Flow<SpeedUnit> = prefs.map { SpeedUnit.fromKey(it[SPEED_UNIT]) }

    /** Gauge maximum in the chosen unit: 120, 200 or 240 (200 as in the design; an old 180 becomes 200). */
    val gaugeMax: Flow<Int> = prefs.map { p -> p[GAUGE_MAX]?.takeIf { it in GAUGE_MAX_CHOICES } ?: 200 }

    /** True once the location prompt was answered (Allow or Not now), so it never shows again by itself. */
    val locationPromptDone: Flow<Boolean> = prefs.map { it[LOCATION_PROMPT_DONE] ?: false }

    /** Key of the chosen theme (see AppTheme.key); null = default (Sport red). */
    val themeKey: Flow<String?> = prefs.map { it[THEME] }

    /** Night dimming of the launcher's own screens. */
    val nightDim: Flow<NightDim> = prefs.map { NightDim.fromKey(it[NIGHT_DIM]) }

    /** Ask Android to hide the status and navigation bars on the launcher's screens (off by default). */
    val hideSystemBars: Flow<Boolean> = prefs.map { it[HIDE_SYSTEM_BARS] ?: false }

    /** Speed warning in km/h (0 = off): the gauge turns amber above it. */
    val speedWarnKmh: Flow<Int> = prefs.map { p -> p[SPEED_WARN]?.takeIf { it in SPEED_WARN_CHOICES } ?: 0 }

    suspend fun setSpeedWarnKmh(kmh: Int) = store.edit { if (kmh in SPEED_WARN_CHOICES) it[SPEED_WARN] = kmh }

    suspend fun setThemeKey(key: String) = store.edit { it[THEME] = key }

    suspend fun setNightDim(dim: NightDim) = store.edit { it[NIGHT_DIM] = dim.key }

    suspend fun setHideSystemBars(on: Boolean) = store.edit { it[HIDE_SYSTEM_BARS] = on }

    suspend fun setSpeedUnit(unit: SpeedUnit) = store.edit { it[SPEED_UNIT] = unit.key }

    suspend fun setGaugeMax(max: Int) = store.edit { if (max in GAUGE_MAX_CHOICES) it[GAUGE_MAX] = max }

    suspend fun setLocationPromptDone() = store.edit { it[LOCATION_PROMPT_DONE] = true }

    suspend fun saveTileOverride(tileId: String, override: TileOverride) {
        store.edit { p ->
            if (override.isEmpty) p.remove(tileKey(tileId)) else p[tileKey(tileId)] = toJson(override)
        }
    }

    suspend fun resetTile(tileId: String) = store.edit { it.remove(tileKey(tileId)) }

    suspend fun resetAllTiles() = store.edit { p -> DefaultTiles.all.forEach { p.remove(tileKey(it.id)) } }

    suspend fun saveDiscovered(map: Map<String, AppRef>) {
        val json = JSONObject()
        map.forEach { (label, ref) ->
            json.put(label, JSONObject().put("pkg", ref.packageName).put("act", ref.activityName).put("label", ref.label))
        }
        store.edit { it[DISCOVERED] = json.toString() }
    }

    private companion object {
        const val TAG = "SettingsStore"
        val DISCOVERED = stringPreferencesKey("discovered_apps")
        val SPEED_UNIT = stringPreferencesKey("speed_unit")
        val GAUGE_MAX = intPreferencesKey("gauge_max")
        val LOCATION_PROMPT_DONE = booleanPreferencesKey("location_prompt_done")
        val THEME = stringPreferencesKey("theme")
        val NIGHT_DIM = stringPreferencesKey("night_dim")
        val HIDE_SYSTEM_BARS = booleanPreferencesKey("hide_system_bars")
        val SPEED_WARN = intPreferencesKey("speed_warn_kmh")
        fun tileKey(id: String) = stringPreferencesKey("tile_$id")

        fun toJson(o: TileOverride): String = JSONObject().apply {
            o.label?.let { put("label", it) }
            o.iconKey?.let { put("icon", it) }
            o.packageName?.let { put("pkg", it) }
            o.activityName?.let { put("act", it) }
        }.toString()

        fun parseOverride(json: String): TileOverride? = try {
            val j = JSONObject(json)
            TileOverride(
                label = j.optString("label").ifBlank { null },
                iconKey = j.optString("icon").ifBlank { null },
                packageName = j.optString("pkg").ifBlank { null },
                activityName = j.optString("act").ifBlank { null },
            )
        } catch (t: Throwable) {
            null
        }

        fun parseDiscovered(json: String): Map<String, AppRef> = try {
            val j = JSONObject(json)
            j.keys().asSequence().mapNotNull { key ->
                val o = j.optJSONObject(key) ?: return@mapNotNull null
                val pkg = o.optString("pkg").ifBlank { return@mapNotNull null }
                key to AppRef(pkg, o.optString("act"), o.optString("label"))
            }.toMap()
        } catch (t: Throwable) {
            emptyMap()
        }
    }
}

val GAUGE_MAX_CHOICES = listOf(120, 200, 240)

/** Speed warning choices in km/h; 0 = off. */
val SPEED_WARN_CHOICES = listOf(0, 80, 100, 120)

/**
 * How much the launcher darkens its own screens at night. [alpha] is the black overlay's opacity.
 * [AUTO] dims like [LOW], but only from 7 PM to 6 AM by the unit's clock.
 */
enum class NightDim(val key: String, val label: String, val alpha: Float) {
    OFF("off", "Off", 0f),
    LOW("low", "Low", 0.25f),
    HIGH("high", "High", 0.45f),
    AUTO("auto", "Night only", 0.25f);

    /** The overlay's opacity at [hour] (0..23, the unit's local time). */
    fun alphaAt(hour: Int): Float = when (this) {
        AUTO -> if (hour >= NIGHT_STARTS || hour < NIGHT_ENDS) alpha else 0f
        else -> alpha
    }

    companion object {
        const val NIGHT_STARTS = 19
        const val NIGHT_ENDS = 6

        fun fromKey(key: String?): NightDim = entries.firstOrNull { it.key == key } ?: OFF
    }
}

enum class SpeedUnit(val key: String, val label: String, val perKmh: Double) {
    KMH("kmh", "KM/H", 1.0),
    MPH("mph", "MPH", 0.621371);

    fun fromKmh(kmh: Int): Int = Math.round(kmh * perKmh).toInt()

    companion object {
        fun fromKey(key: String?): SpeedUnit = entries.firstOrNull { it.key == key } ?: KMH
    }
}
