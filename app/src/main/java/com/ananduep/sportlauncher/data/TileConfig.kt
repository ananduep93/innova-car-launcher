package com.ananduep.sportlauncher.data

import androidx.annotation.DrawableRes
import com.ananduep.sportlauncher.R

data class TileConfig(
    val id: String,
    val label: String,
    @param:DrawableRes val iconRes: Int,
    /** Preferred app. Used first if it is installed. */
    val packageName: String?,
    /** Exact app labels (case-insensitive) to try when [packageName] is missing or not installed. */
    val fallbackLabelMatches: List<String>,
)

object DefaultTiles {
    val all: List<TileConfig> = listOf(
        TileConfig("navigation", "Navigation", R.drawable.ic_tile_navigation, "com.google.android.apps.maps", listOf("Maps", "Google Maps")),
        TileConfig("music", "Music", R.drawable.ic_tile_music, null, listOf("Music")),
        TileConfig("radio", "Radio", R.drawable.ic_tile_radio, null, listOf("Radio")),
        TileConfig("carplay", "CarPlay", R.drawable.ic_tile_carplay, null, listOf("CarPlay")),
        TileConfig("phone", "Phone", R.drawable.ic_tile_phone, null, listOf("BT Phone", "Phone")),
        TileConfig("sound", "Sound", R.drawable.ic_tile_sound, null, listOf("DSP", "Equalizer", "Sound")),
    )
}
