package com.ananduep.sportlauncher.data

/**
 * Sources on the Audio screen (PLAN.md 4.3, phase 6). Each one opens the stock or installed app,
 * found the same way as a home tile: by package for streaming apps, by label for stock apps.
 */
object AudioSources {
    val all: List<TileConfig> = listOf(
        TileConfig("audio_fm", "FM Radio", TileIcon.RADIO, null, fallbackLabelMatches = listOf("Radio", "FM Radio", "FM")),
        TileConfig("audio_usb", "USB Music", TileIcon.MUSIC, null, fallbackLabelMatches = listOf("Music")),
        TileConfig("audio_bt", "Bluetooth Audio", TileIcon.BLUETOOTH, null, fallbackLabelMatches = listOf("BT Music", "Bluetooth Music")),
        TileConfig("audio_aux", "AUX", TileIcon.AUX, null, fallbackLabelMatches = listOf("AUX")),
        TileConfig("audio_spotify", "Spotify", TileIcon.MUSIC, "com.spotify.music", fallbackLabelMatches = emptyList()),
        TileConfig("audio_ytmusic", "YouTube Music", TileIcon.MUSIC, "com.google.android.apps.youtube.music", fallbackLabelMatches = emptyList()),
    )
}
