package com.ananduep.sportlauncher

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.asImageBitmap
import com.ananduep.sportlauncher.data.LocalTopBarLogo
import com.ananduep.sportlauncher.audio.EqBand
import com.ananduep.sportlauncher.audio.EqState
import com.ananduep.sportlauncher.audio.VolumeState
import com.ananduep.sportlauncher.data.AppEntry
import com.ananduep.sportlauncher.data.DefaultTiles
import com.ananduep.sportlauncher.data.Song
import com.ananduep.sportlauncher.gps.GpsStatus
import com.ananduep.sportlauncher.map.MapTiles
import com.ananduep.sportlauncher.media.NowPlaying
import com.ananduep.sportlauncher.media.QueueEntry
import com.ananduep.sportlauncher.ui.apps.AllAppsScreen
import com.ananduep.sportlauncher.ui.home.HomeScreen
import com.ananduep.sportlauncher.ui.media.NowPlayingScreen
import com.ananduep.sportlauncher.ui.screens.CarSettingsScreen
import com.ananduep.sportlauncher.ui.screens.LibraryScreen
import com.ananduep.sportlauncher.ui.screens.NavigationScreen
import com.ananduep.sportlauncher.ui.screens.PhoneScreen
import com.ananduep.sportlauncher.ui.screens.SettingsRowItem
import com.ananduep.sportlauncher.ui.screens.SettingsSection
import com.ananduep.sportlauncher.ui.screens.SoundScreen
import com.ananduep.sportlauncher.ui.theme.SportLauncherTheme
import com.ananduep.sportlauncher.weather.WeatherState
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Pictures of every screen at the sizes the launcher runs at, so the design can be checked against
 * the design pictures without a car. Run with `./gradlew :app:recordRoborazziDebug`; the PNGs land
 * in app/build/screenshots/<size>/.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class ScreenshotTest {

    /** Car unit 1280×720 at two possible screen densities, and a phone in landscape. */
    private val sizes = listOf(
        "car-1280x720-mdpi" to "w1280dp-h720dp-land-mdpi",
        "car-1280x720-hdpi" to "w853dp-h480dp-land-hdpi",
        "car-1024x600-mdpi" to "w1024dp-h600dp-land-mdpi",
        "phone-2400x1080" to "w800dp-h360dp-land-xxhdpi",
    )

    /**
     * Stand-in for a logo the user picks (a plain magenta oval, so it is easy to find in the picture).
     * The app ships no logo of its own.
     */
    private val testLogo by lazy {
        val bmp = android.graphics.Bitmap.createBitmap(160, 100, android.graphics.Bitmap.Config.ARGB_8888)
        val paint = android.graphics.Paint().apply { isAntiAlias = true; color = android.graphics.Color.MAGENTA }
        android.graphics.Canvas(bmp).drawOval(4f, 4f, 156f, 96f, paint)
        bmp.asImageBitmap()
    }

    private fun shoot(name: String, content: @Composable () -> Unit) {
        for ((dir, qualifiers) in sizes) {
            RuntimeEnvironment.setQualifiers(qualifiers)
            captureRoboImage("build/screenshots/$dir/$name.png") {
                SportLauncherTheme {
                    CompositionLocalProvider(LocalTopBarLogo provides testLogo) { content() }
                }
            }
        }
    }

    @Test
    fun home() = shoot("1-home") {
        HomeScreen(
            tiles = DefaultTiles.all,
            speed = 0,
            gaugeMax = 200,
            speedUnitLabel = "km/h",
            gpsStatus = GpsStatus.Fix,
            gaugeHint = null,
            onGaugeClick = null,
            onTileClick = {},
            onTileLongPress = {},
            onPrevious = {},
            onPlayPause = {},
            onNext = {},
            nowPlaying = NowPlaying(hasAccess = true),
            onNowPlayingClick = {},
            onAllApps = {},
            onOpenSettings = {},
            onStockHome = {},
            weather = WeatherState(tempC = 28, code = 2),
            volume = VolumeState(level = 6, max = 15),
        )
    }

    @Test
    fun homeDriving() = shoot("2-home-driving") {
        HomeScreen(
            tiles = DefaultTiles.all,
            speed = 86,
            gaugeMax = 200,
            speedUnitLabel = "km/h",
            gpsStatus = GpsStatus.Fix,
            gaugeHint = null,
            onGaugeClick = null,
            onTileClick = {},
            onTileLongPress = {},
            onPrevious = {},
            onPlayPause = {},
            onNext = {},
            nowPlaying = NowPlaying(hasAccess = true, packageName = "x", title = "Christmas song", artist = "Artist", playing = true),
            onNowPlayingClick = {},
            onAllApps = {},
            onOpenSettings = {},
            onStockHome = {},
            weather = WeatherState(tempC = 31, code = 0),
            volume = VolumeState(level = 11, max = 15),
        )
    }

    @Test
    fun nowPlaying() = shoot("3-now-playing") {
        NowPlayingScreen(
            nowPlaying = NowPlaying(
                hasAccess = true, packageName = "x", title = "Christmas song", artist = "Artist", playing = true,
                durationMs = 215_000, positionMs = 72_000, canSeek = true, canLike = true,
                queue = listOf(QueueEntry(1, "Christmas song", "Artist"), QueueEntry(2, "Next song", "Someone")),
                activeQueueId = 1,
            ),
            volume = VolumeState(level = 6, max = 15),
            onVolume = {}, onPrevious = {}, onPlayPause = {}, onNext = {}, onSeek = {}, onLike = {},
            onPlayQueueItem = {}, onOpenPlayer = {}, onNoAccess = {}, showQueue = false, onShowQueue = {}, onDock = {},
        )
    }

    @Test
    fun apps() = shoot("4-apps") {
        AllAppsScreen(
            apps = listOf("Maps", "Music", "Radio", "Phone", "Settings", "Bluetooth", "Video", "Camera", "Files", "Chrome", "YouTube", "Spotify")
                .map { AppEntry(it, "pkg.$it", "pkg.$it.Main", null) },
            loaded = true,
            debugPackages = false,
            onDebugChange = {},
            onAppClick = {},
            onBack = {},
        )
    }

    @Test
    fun phone() = shoot("5-phone") {
        PhoneScreen(typingAllowed = true, onCall = {}, onOpenPhoneApp = {}, onDock = {})
    }

    @Test
    fun sound() = shoot("6-sound") {
        SoundScreen(
            eq = EqState(
                available = true,
                bands = listOf(EqBand(60, 400), EqBand(230, 200), EqBand(910, 0), EqBand(3600, 300), EqBand(14000, 500)),
                preset = "Bass",
            ),
            onOpen = {}, onBand = { _, _ -> }, onPreset = {}, onOpenCarSound = {}, onDock = {},
        )
    }

    @Test
    fun settings() = shoot("7-settings") {
        val row = { title: String, sub: String, on: Boolean? -> SettingsRowItem(title, sub, R.drawable.ic_tile_settings, on) {} }
        CarSettingsScreen(
            sections = listOf(
                SettingsSection(
                    "General", R.drawable.ic_tile_settings,
                    listOf(row("Wi-Fi", "On", true), row("Bluetooth", "Off", false), row("Display", "Brightness and screen", null), row("Look", "Blue glow", null)),
                ),
                SettingsSection("Audio", R.drawable.ic_tile_sound, listOf(row("Equalizer", "Bass, treble and presets", null))),
                SettingsSection("Navigation", R.drawable.ic_tile_navigation, listOf(row("Location", "On", true))),
                SettingsSection("Apps", R.drawable.ic_apps, listOf(row("All apps", "Every app on the unit", null))),
                SettingsSection("About", R.drawable.ic_launcher_foreground, listOf(row("Launcher settings", "Updates", null))),
            ),
            onDock = {},
        )
    }

    @Test
    fun library() = shoot("8-library") {
        LibraryScreen(
            songs = (1..12).map { Song(it.toLong(), "Song number $it", "Artist $it", "Album", it.toLong(), 200_000L + it * 1000) },
            hasPermission = true,
            onAllow = {}, onPlay = {}, onOpenPlayer = {}, onDock = {},
        )
    }

    @Test
    fun navigation() = shoot("9-navigation") {
        NavigationScreen(position = null, tiles = MapTiles(CoroutineScope(Dispatchers.Unconfined)), onOpenMaps = {}, onDock = {})
    }
}
