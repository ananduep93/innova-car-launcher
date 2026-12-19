package com.ananduep.sportlauncher.data

import androidx.annotation.DrawableRes
import com.ananduep.sportlauncher.R

/** Built-in tile icons. Saved by [key] (never by resource id, which can change between builds). */
enum class TileIcon(val key: String, @param:DrawableRes val res: Int, val title: String) {
    NAVIGATION("navigation", R.drawable.ic_tile_navigation, "Navigation"),
    MUSIC("music", R.drawable.ic_tile_music, "Music"),
    RADIO("radio", R.drawable.ic_tile_radio, "Radio"),
    CARPLAY("carplay", R.drawable.ic_tile_carplay, "Phone link"),
    PHONE("phone", R.drawable.ic_tile_phone, "Phone"),
    SOUND("sound", R.drawable.ic_tile_sound, "Sound"),
    CAMERA("camera", R.drawable.ic_tile_camera, "Camera"),
    BLUETOOTH("bluetooth", R.drawable.ic_tile_bluetooth, "Bluetooth"),
    AUX("aux", R.drawable.ic_tile_aux, "AUX"),
    VIDEO("video", R.drawable.ic_tile_video, "Video"),
    SETTINGS("settings", R.drawable.ic_tile_settings, "Settings"),
    APPS("apps", R.drawable.ic_apps, "Apps"),
    HOME("home", R.drawable.ic_tile_home, "Home"),
    STAR("star", R.drawable.ic_tile_star, "Favourite");

    companion object {
        fun fromKey(key: String?): TileIcon? = entries.firstOrNull { it.key == key }
    }
}

data class TileConfig(
    val id: String,
    val label: String,
    val icon: TileIcon,
    /** Preferred app. Used first if it is installed. */
    val packageName: String?,
    /** Exact activity of [packageName] chosen in Edit shortcuts (null = its default launch activity). */
    val activityName: String? = null,
    /** Exact app labels (case-insensitive) to try when [packageName] is missing or not installed. */
    val fallbackLabelMatches: List<String>,
    /** True when the user picked the app in Edit shortcuts (not the built-in default). */
    val appChosenByUser: Boolean = false,
) {
    @get:DrawableRes
    val iconRes: Int get() = icon.res
}

/** What the user changed on one tile. Null fields keep the default. */
data class TileOverride(
    val label: String? = null,
    val iconKey: String? = null,
    val packageName: String? = null,
    val activityName: String? = null,
) {
    val isEmpty: Boolean get() = label == null && iconKey == null && packageName == null
}

object DefaultTiles {
    /** Only Google Maps has a fixed package; every stock app is found by its label (PLAN.md section 5). */
    val all: List<TileConfig> = listOf(
        TileConfig("navigation", "Navigation", TileIcon.NAVIGATION, "com.google.android.apps.maps", fallbackLabelMatches = listOf("Maps", "Google Maps")),
        TileConfig("music", "Music", TileIcon.MUSIC, null, fallbackLabelMatches = listOf("Music", "BT Music")),
        TileConfig("radio", "Radio", TileIcon.RADIO, null, fallbackLabelMatches = listOf("Radio")),
        TileConfig("carplay", "CarPlay", TileIcon.CARPLAY, null, fallbackLabelMatches = listOf("CarPlay")),
        TileConfig("phone", "Phone", TileIcon.PHONE, null, fallbackLabelMatches = listOf("BT Phone", "Phone")),
        TileConfig("sound", "Sound", TileIcon.SOUND, null, fallbackLabelMatches = listOf("DSP", "Equalizer", "Sound")),
    )

    fun byId(id: String): TileConfig? = all.firstOrNull { it.id == id }

    /** Default tile with the user's changes applied. */
    fun merge(default: TileConfig, o: TileOverride?): TileConfig {
        if (o == null || o.isEmpty) return default
        return default.copy(
            label = o.label?.takeIf { it.isNotBlank() } ?: default.label,
            icon = TileIcon.fromKey(o.iconKey) ?: default.icon,
            packageName = o.packageName ?: default.packageName,
            activityName = if (o.packageName != null) o.activityName else default.activityName,
            appChosenByUser = o.packageName != null,
        )
    }
}

/** Stock head-unit apps we look for by label (PLAN.md section 5, phase 2). */
object Discovery {
    val stockLabels: List<String> = listOf(
        "Radio", "BT Phone", "BT Music", "DSP", "CarPlay", "360 Panorama Pro", "Music", "AUX", "Settings",
    )

    /** Every label worth remembering: the stock list plus each tile's fallbacks. */
    val allLabels: List<String> = (stockLabels + DefaultTiles.all.flatMap { it.fallbackLabelMatches })
        .distinctBy { it.lowercase() }
}

/** A launchable app found on the unit. */
data class AppRef(val packageName: String, val activityName: String, val label: String)
