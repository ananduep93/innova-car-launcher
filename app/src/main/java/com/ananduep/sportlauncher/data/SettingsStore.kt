package com.ananduep.sportlauncher.data

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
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
