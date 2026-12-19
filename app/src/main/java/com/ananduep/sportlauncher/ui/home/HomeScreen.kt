package com.ananduep.sportlauncher.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ananduep.sportlauncher.data.TileConfig
import com.ananduep.sportlauncher.gps.GpsStatus
import com.ananduep.sportlauncher.ui.common.CarbonBackground

/** Sizes derived from the area Android actually gives us (after system bars), not from 1280x720. */
data class HomeMetrics(val topBar: Dp, val bottomBar: Dp, val padding: Dp, val gap: Dp)

fun homeMetrics(width: Dp, height: Dp): HomeMetrics = HomeMetrics(
    topBar = (height * 0.15f).coerceIn(64.dp, 104.dp),
    bottomBar = (height * 0.13f).coerceIn(MinTouch, 92.dp),
    padding = (width * 0.018f).coerceIn(12.dp, 28.dp),
    gap = (height * 0.022f).coerceIn(10.dp, 18.dp),
)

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
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onEditShortcuts: () -> Unit,
    onAllApps: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    CarbonBackground(Modifier.fillMaxSize()) {
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            val m = homeMetrics(maxWidth, maxHeight)
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = m.padding, vertical = m.gap),
                verticalArrangement = Arrangement.spacedBy(m.gap),
            ) {
                TopBar(height = m.topBar, onClockLongPress = onOpenSettings)

                Row(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(m.gap * 1.5f),
                ) {
                    SpeedGauge(
                        speed = speed,
                        maxKmh = gaugeMax,
                        unitLabel = speedUnitLabel,
                        status = gpsStatus,
                        hint = gaugeHint,
                        onClick = onGaugeClick,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                    TileGrid(
                        tiles = tiles,
                        onTileClick = onTileClick,
                        spacing = m.gap,
                        modifier = Modifier
                            .weight(2f)
                            .fillMaxHeight(),
                    )
                }

                MediaBar(
                    height = m.bottomBar,
                    onPrevious = onPrevious,
                    onPlayPause = onPlayPause,
                    onNext = onNext,
                    onEditShortcuts = onEditShortcuts,
                    onAllApps = onAllApps,
                )
            }
        }
    }
}
