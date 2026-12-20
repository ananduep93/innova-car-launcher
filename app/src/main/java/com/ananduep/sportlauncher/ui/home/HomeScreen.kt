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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ananduep.sportlauncher.R
import com.ananduep.sportlauncher.data.TileConfig
import com.ananduep.sportlauncher.gps.GpsStatus
import com.ananduep.sportlauncher.media.NowPlaying
import com.ananduep.sportlauncher.ui.common.CarbonBackground
import com.ananduep.sportlauncher.ui.common.CompactHeight
import com.ananduep.sportlauncher.ui.theme.LocalAppTheme

/** Sizes derived from the area Android actually gives us (after system bars), not from 1280x720. */
data class HomeMetrics(val topBar: Dp, val bottomBar: Dp, val padding: Dp, val gap: Dp)

fun homeMetrics(width: Dp, height: Dp): HomeMetrics = HomeMetrics(
    topBar = (height * 0.15f).coerceIn(64.dp, 104.dp),
    bottomBar = (height * 0.13f).coerceIn(MinTouch, 92.dp),
    padding = (width * 0.018f).coerceIn(12.dp, 28.dp),
    gap = (height * 0.022f).coerceIn(10.dp, 18.dp),
)

/** Tiles shown as big cards; the rest go in the bottom row in this order. */
private const val NAV_ID = "navigation"
private const val MUSIC_ID = "music"
private val ROW_ORDER = listOf("carplay", "radio", "phone", "sound")

/**
 * Home: top bar, then three cards (speed gauge, Navigation, Music), then a row of shortcuts
 * (Apps, the other tiles, Settings). Long-press a card or shortcut to change that tile.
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
) {
    val nav = tiles.firstOrNull { it.id == NAV_ID }
    val music = tiles.firstOrNull { it.id == MUSIC_ID }
    val rowTiles = tiles.filter { it.id != NAV_ID && it.id != MUSIC_ID }
        .sortedBy { ROW_ORDER.indexOf(it.id).let { i -> if (i < 0) Int.MAX_VALUE else i } }
    val shortcuts = buildList {
        add(Shortcut("Apps", R.drawable.ic_apps, onAllApps))
        add(Shortcut("Audio", R.drawable.ic_tile_music, onAudio))
        rowTiles.forEach { t -> add(Shortcut(t.label, t.iconRes, { onTileClick(t) }, { onTileLongPress(t) })) }
        add(Shortcut("Settings", R.drawable.ic_tile_settings, onOpenSettings))
    }

    CarbonBackground(Modifier.fillMaxSize()) {
        if (LocalAppTheme.current.showAccentLines) RedStreaks(Modifier.fillMaxSize())
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            val compact = maxHeight < CompactHeight
            val topBar = if (compact) 48.dp else (maxHeight * 0.1f).coerceIn(56.dp, 84.dp)
            val bottomRow = if (compact) 78.dp else (maxHeight * 0.21f).coerceIn(110.dp, 170.dp)
            val pad = (maxWidth * 0.018f).coerceIn(10.dp, 26.dp)
            val gap = if (compact) 8.dp else (maxHeight * 0.022f).coerceIn(10.dp, 18.dp)
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = pad, vertical = gap * 0.6f),
                verticalArrangement = Arrangement.spacedBy(gap),
            ) {
                TopBar(
                    height = topBar,
                    onClockLongPress = onOpenSettings,
                    updateBadge = updateAvailable,
                    onStockHome = onStockHome,
                )
                Row(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    DashCard(
                        Modifier
                            .weight(0.85f)
                            .fillMaxHeight(),
                        bottomGlow = true,
                    ) {
                        SpeedGauge(
                            speed = speed,
                            maxKmh = gaugeMax,
                            unitLabel = speedUnitLabel.lowercase(),
                            status = gpsStatus,
                            hint = gaugeHint,
                            onClick = onGaugeClick,
                            compact = compact,
                            warning = speedWarning,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(if (compact) 8.dp else 18.dp),
                        )
                    }
                    if (nav != null) {
                        NavigationCard(
                            tile = nav,
                            onOpen = { onTileClick(nav) },
                            onLongPress = { onTileLongPress(nav) },
                            compact = compact,
                            modifier = Modifier
                                .weight(1.25f)
                                .fillMaxHeight(),
                        )
                    }
                    if (music != null) {
                        MusicCard(
                            tile = music,
                            nowPlaying = nowPlaying,
                            onOpen = onNowPlayingClick,
                            onLongPress = { onTileLongPress(music) },
                            onPrevious = onPrevious,
                            onPlayPause = onPlayPause,
                            onNext = onNext,
                            compact = compact,
                            modifier = Modifier
                                .weight(0.9f)
                                .fillMaxHeight(),
                        )
                    }
                }
                ShortcutRow(shortcuts, compact, Modifier.height(bottomRow))
            }
        }
    }
}

/** Static red light streaks in the bottom corners, as in the design. Drawn once. */
@Composable
private fun RedStreaks(modifier: Modifier) {
    val theme = LocalAppTheme.current
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val left = Brush.horizontalGradient(
            listOf(Color.Transparent, theme.accent.copy(alpha = 0.8f), Color.Transparent),
            startX = w * 0.06f,
            endX = w * 0.42f,
        )
        drawLine(left, Offset(w * 0.06f, h - 3.dp.toPx()), Offset(w * 0.42f, h - 18.dp.toPx()), 4.dp.toPx(), cap = StrokeCap.Round)
        val right = Brush.linearGradient(
            listOf(Color.Transparent, theme.accent),
            start = Offset(w * 0.9f, h),
            end = Offset(w, h * 0.9f),
        )
        drawLine(right, Offset(w * 0.9f, h), Offset(w, h * 0.88f), 5.dp.toPx(), cap = StrokeCap.Round)
    }
}
