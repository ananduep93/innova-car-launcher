package com.ananduep.sportlauncher.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ananduep.sportlauncher.R
import com.ananduep.sportlauncher.audio.VolumeState
import com.ananduep.sportlauncher.data.TileConfig
import com.ananduep.sportlauncher.gps.GpsStatus
import com.ananduep.sportlauncher.media.NowPlaying
import com.ananduep.sportlauncher.ui.common.CarbonBackground
import com.ananduep.sportlauncher.ui.common.CompactHeight
import com.ananduep.sportlauncher.ui.theme.LocalAppTheme
import com.ananduep.sportlauncher.weather.WeatherState

private const val NAV_ID = "navigation"
private const val MUSIC_ID = "music"
private val ROW_ORDER = listOf("carplay", "radio", "phone", "sound")

/**
 * Home (0.7.0 design): top bar with Car home, then the speed dial (left), big clock, date and
 * weather (middle) and the volume dial (right); a Navigation bar and a Music bar; and the dock of
 * shortcuts (Apps, Audio, the other tiles, Settings). Long-press a bar or shortcut to change it.
 */
@Composable
fun HomeScreen(
    tiles: List<TileConfig>,
    speed: Int?,
    gaugeMax: Int,
    speedUnitLabel: String,
    gpsStatus: GpsStatus,
    gaugeHint: String?,
    onGaugeClick: (() -> Unit)?,
    onTileClick: (TileConfig) -> Unit,
    onTileLongPress: (TileConfig) -> Unit,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    nowPlaying: NowPlaying,
    onNowPlayingClick: () -> Unit,
    onAllApps: () -> Unit,
    onOpenSettings: () -> Unit,
    updateAvailable: Boolean = false,
    onAudio: () -> Unit = {},
    speedWarning: Boolean = false,
    onStockHome: (() -> Unit)? = null,
    weather: WeatherState = WeatherState(),
    onWeatherClick: () -> Unit = {},
    volume: VolumeState = VolumeState(),
    onVolumeStep: (up: Boolean) -> Unit = {},
    /** The dock's Settings shortcut (the clock's long-press always opens the launcher settings). */
    onSettingsShortcut: () -> Unit = onOpenSettings,
) {
    val nav = tiles.firstOrNull { it.id == NAV_ID }
    val music = tiles.firstOrNull { it.id == MUSIC_ID }
    val rowTiles = tiles.filter { it.id != NAV_ID && it.id != MUSIC_ID }
        .sortedBy { ROW_ORDER.indexOf(it.id).let { i -> if (i < 0) Int.MAX_VALUE else i } }
    val shortcuts = buildList {
        add(Shortcut("Apps", R.drawable.ic_apps, onAllApps))
        add(Shortcut("Audio", R.drawable.ic_tile_music, onAudio))
        rowTiles.forEach { t -> add(Shortcut(t.label, t.iconRes, { onTileClick(t) }, { onTileLongPress(t) })) }
        add(Shortcut("Settings", R.drawable.ic_tile_settings, onSettingsShortcut))
    }

    CarbonBackground(Modifier.fillMaxSize()) {
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            val compact = maxHeight < CompactHeight
            val topBar = if (compact) 46.dp else (maxHeight * 0.095f).coerceIn(54.dp, 80.dp)
            val bars = if (compact) 56.dp else (maxHeight * 0.13f).coerceIn(70.dp, 104.dp)
            val dock = if (compact) 74.dp else (maxHeight * 0.18f).coerceIn(96.dp, 150.dp)
            val pad = (maxWidth * 0.016f).coerceIn(8.dp, 24.dp)
            val gap = if (compact) 6.dp else (maxHeight * 0.02f).coerceIn(8.dp, 16.dp)
            val barInset = maxWidth * 0.1f
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = pad, vertical = gap * 0.5f),
                verticalArrangement = Arrangement.spacedBy(gap),
            ) {
                TopBar(
                    height = topBar,
                    centerLabel = null,
                    showClock = false,
                    showWordmark = false,
                    onStockHome = onStockHome,
                )
                Row(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    SpeedDial(
                        speed = speed,
                        maxValue = gaugeMax,
                        unitLabel = speedUnitLabel.lowercase(),
                        status = gpsStatus,
                        hint = gaugeHint,
                        onClick = onGaugeClick,
                        warning = speedWarning,
                        compact = compact,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                    HomeCenter(
                        weather = weather,
                        onWeatherClick = onWeatherClick,
                        onClockLongPress = onOpenSettings,
                        updateBadge = updateAvailable,
                        compact = compact,
                        modifier = Modifier
                            .weight(1.05f)
                            .fillMaxHeight(),
                    )
                    VolumeDial(
                        volume = volume,
                        onStep = onVolumeStep,
                        compact = compact,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
                Row(
                    Modifier
                        .height(bars)
                        .fillMaxWidth()
                        .padding(horizontal = barInset),
                    horizontalArrangement = Arrangement.spacedBy(gap * 2),
                ) {
                    if (nav != null) {
                        NavigationBar(
                            tile = nav,
                            onOpen = { onTileClick(nav) },
                            onLongPress = { onTileLongPress(nav) },
                            compact = compact,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                    if (music != null) {
                        MusicBar(
                            tile = music,
                            nowPlaying = nowPlaying,
                            onOpen = onNowPlayingClick,
                            onLongPress = { onTileLongPress(music) },
                            onPrevious = onPrevious,
                            onPlayPause = onPlayPause,
                            onNext = onNext,
                            compact = compact,
                            modifier = Modifier.weight(1.25f).fillMaxHeight(),
                        )
                    }
                }
                Box(Modifier.height(dock).fillMaxWidth()) {
                    DockGlow(Modifier.fillMaxSize())
                    ShortcutRow(shortcuts, compact, Modifier.fillMaxSize().padding(top = 6.dp))
                }
            }
        }
    }
}

/** Glowing line over the dock that curves down at both ends, as in the design. Drawn once. */
@Composable
internal fun DockGlow(modifier: Modifier) {
    val theme = LocalAppTheme.current
    Canvas(modifier) {
        val w = size.width
        val bend = 24.dp.toPx()
        val path = Path().apply {
            moveTo(0f, size.height * 0.45f)
            quadraticTo(bend * 0.4f, 2.dp.toPx(), bend * 2f, 2.dp.toPx())
            lineTo(w - bend * 2f, 2.dp.toPx())
            quadraticTo(w - bend * 0.4f, 2.dp.toPx(), w, size.height * 0.45f)
        }
        val brush = Brush.horizontalGradient(listOf(theme.accent.copy(alpha = 0.2f), theme.accent, theme.accent.copy(alpha = 0.2f)))
        if (theme.glowAlpha > 0f) {
            drawPath(path, brush, alpha = 0.25f * theme.glowAlpha, style = Stroke(10.dp.toPx(), cap = StrokeCap.Round))
        }
        drawPath(path, brush, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
        drawLine(
            Brush.verticalGradient(listOf(theme.accent.copy(alpha = 0.10f * (theme.glowAlpha + 0.3f)), Color.Transparent)),
            Offset(w / 2f, 0f),
            Offset(w / 2f, size.height),
            strokeWidth = w,
        )
    }
}

/** Sizes derived from the area Android actually gives us (after system bars), not from 1280x720. */
data class HomeMetrics(val topBar: Dp, val bottomBar: Dp, val padding: Dp, val gap: Dp)

fun homeMetrics(width: Dp, height: Dp): HomeMetrics = HomeMetrics(
    topBar = (height * 0.15f).coerceIn(64.dp, 104.dp),
    bottomBar = (height * 0.13f).coerceIn(MinTouch, 92.dp),
    padding = (width * 0.018f).coerceIn(12.dp, 28.dp),
    gap = (height * 0.022f).coerceIn(10.dp, 18.dp),
)
