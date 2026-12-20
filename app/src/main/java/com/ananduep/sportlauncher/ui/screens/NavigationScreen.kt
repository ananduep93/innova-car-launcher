package com.ananduep.sportlauncher.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ananduep.sportlauncher.R
import com.ananduep.sportlauncher.map.MapTiles
import com.ananduep.sportlauncher.ui.home.RoundButton
import com.ananduep.sportlauncher.ui.media.DockPlace
import com.ananduep.sportlauncher.ui.media.MediaShell
import com.ananduep.sportlauncher.ui.media.ScreenTitle
import com.ananduep.sportlauncher.ui.theme.LocalAppTheme
import kotlin.math.floor

/** Where the car is, for the map: null = no GPS fix yet. */
data class MapPosition(val lat: Double, val lon: Double, val bearing: Float?)

/**
 * Navigation (design picture): a dark map around the car, from OpenStreetMap, with zoom buttons and a
 * big button that opens the car's navigation app (Google Maps). Turn arrows and arrival time can't
 * come from Google Maps into another app, so routes are followed in Maps itself.
 */
@Composable
fun NavigationScreen(
    position: MapPosition?,
    tiles: MapTiles,
    onOpenMaps: () -> Unit,
    onDock: (DockPlace) -> Unit,
) {
    val theme = LocalAppTheme.current
    var zoom by rememberSaveable { mutableIntStateOf(15) }
    val loaded by tiles.tiles.collectAsStateWithLifecycle()
    MediaShell(selected = DockPlace.Home, onDock = onDock) { shell ->
        val compact = shell.compact
        ScreenTitle(R.drawable.ic_nav_arrow, "NAVIGATION", compact = compact)
        Spacer(Modifier.height(if (compact) 6.dp else 12.dp))
        val shape = RoundedCornerShape(18.dp)
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(shape)
                .background(theme.card)
                .border(1.5.dp, theme.accent.copy(alpha = 0.6f), shape),
        ) {
            if (position == null) {
                Text(
                    "Waiting for GPS to show the map…",
                    color = theme.textSecondary,
                    fontSize = if (compact) 15.sp else 22.sp,
                    modifier = Modifier.align(Alignment.Center),
                )
            } else {
                val darken = remember(theme.accent) { darkMapFilter() }
                val accent = theme.accent
                Canvas(Modifier.fillMaxSize()) {
                    val (cx, cy) = MapTiles.worldPx(position.lat, position.lon, zoom)
                    val tile = 256.dp.toPx() * 0.8f
                    val scale = tile / 256f
                    // World pixel at the top-left of the view, in 256-px units.
                    val left = cx - size.width / 2 / scale
                    val top = cy - size.height / 2 / scale
                    val x0 = floor(left / 256).toInt()
                    val y0 = floor(top / 256).toInt()
                    val x1 = floor((left + size.width / scale) / 256).toInt()
                    val y1 = floor((top + size.height / scale) / 256).toInt()
                    for (tx in x0..x1) for (ty in y0..y1) {
                        val n = 1 shl zoom
                        val wx = ((tx % n) + n) % n
                        val img = loaded[MapTiles.key(zoom, wx, ty)] ?: continue
                        val dx = ((tx * 256 - left) * scale).toFloat()
                        val dy = ((ty * 256 - top) * scale).toFloat()
                        drawImage(
                            img,
                            dstOffset = IntOffset(dx.toInt(), dy.toInt()),
                            dstSize = IntSize(tile.toInt() + 1, tile.toInt() + 1),
                            colorFilter = darken,
                        )
                    }
                    // The car: a glowing arrow in the middle, pointing where it drives.
                    val c = Offset(size.width / 2, size.height / 2)
                    val r = 22.dp.toPx()
                    drawCircle(accent.copy(alpha = 0.25f), r * 1.8f, c)
                    rotateArrow(position.bearing ?: 0f, c) {
                        val p = Path().apply {
                            moveTo(c.x, c.y - r)
                            lineTo(c.x + r * 0.75f, c.y + r * 0.8f)
                            lineTo(c.x, c.y + r * 0.35f)
                            lineTo(c.x - r * 0.75f, c.y + r * 0.8f)
                            close()
                        }
                        drawPath(p, accent)
                    }
                }
                LaunchedEffect(position.lat, position.lon, zoom) {
                    val (cx, cy) = MapTiles.worldPx(position.lat, position.lon, zoom)
                    val tx = floor(cx / 256).toInt()
                    val ty = floor(cy / 256).toInt()
                    for (dx in -3..3) for (dy in -2..2) tiles.request(zoom, tx + dx, ty + dy)
                }
                Text(
                    "© OpenStreetMap contributors",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 11.sp,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp),
                )
            }
            Column(
                Modifier.align(Alignment.CenterEnd).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                val b = if (compact) 44.dp else 60.dp
                RoundButton(R.drawable.ic_volume_up, "Zoom in", b) { zoom = (zoom + 1).coerceAtMost(18) }
                RoundButton(R.drawable.ic_volume_down, "Zoom out", b) { zoom = (zoom - 1).coerceAtLeast(10) }
            }
            Box(Modifier.align(Alignment.BottomStart).padding(16.dp).width(if (compact) 220.dp else 340.dp)) {
                ChoiceButton("Open Google Maps", selected = true, onClick = onOpenMaps, compact = compact)
            }
        }
    }
}

private inline fun androidx.compose.ui.graphics.drawscope.DrawScope.rotateArrow(
    degrees: Float,
    pivot: Offset,
    crossinline block: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit,
) = rotate(degrees, pivot) { block() }

/** Turns OpenStreetMap's light map into a dark blue one that fits the theme. */
private fun darkMapFilter(): ColorFilter {
    // Inverted brightness, tinted blue: roads and labels light, land dark.
    val r = 0.22f
    val g = 0.32f
    val b = 0.55f
    return ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                -0.30f * r, -0.59f * r, -0.11f * r, 0f, 255f * r,
                -0.30f * g, -0.59f * g, -0.11f * g, 0f, 255f * g,
                -0.30f * b, -0.59f * b, -0.11f * b, 0f, 255f * b,
                0f, 0f, 0f, 1f, 0f,
            ),
        ),
    )
}
