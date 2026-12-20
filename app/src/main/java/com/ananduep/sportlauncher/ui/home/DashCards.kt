package com.ananduep.sportlauncher.ui.home

import android.os.SystemClock
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ananduep.sportlauncher.R
import com.ananduep.sportlauncher.data.TileConfig
import com.ananduep.sportlauncher.media.NowPlaying
import com.ananduep.sportlauncher.ui.theme.LocalAppTheme
import kotlinx.coroutines.delay

private val CardShape = RoundedCornerShape(18.dp)

/**
 * Dark card with a red glint on the top-right corner (and optionally along the bottom-left edge).
 * Everything is drawn once and cached; pressing only swaps the fill colour.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DashCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    clickLabel: String? = null,
    bottomGlow: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val theme = LocalAppTheme.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier = modifier
            .clip(CardShape)
            .drawWithCache {
                val fill = Brush.verticalGradient(listOf(theme.card, theme.background))
                val pressedFill = Brush.verticalGradient(listOf(theme.cardPressed, theme.card))
                val glint = Brush.linearGradient(
                    listOf(theme.accent.copy(alpha = 0f), theme.accent),
                    start = Offset(size.width * 0.7f, 0f),
                    end = Offset(size.width, size.height * 0.1f),
                )
                val topLine = Brush.horizontalGradient(
                    listOf(Color.Transparent, theme.accent.copy(alpha = 0.55f), Color.Transparent),
                    startX = size.width * 0.45f,
                    endX = size.width * 0.95f,
                )
                val bottomLine = Brush.horizontalGradient(
                    listOf(theme.accent, theme.accent.copy(alpha = 0f)),
                    startX = size.width * 0.05f,
                    endX = size.width * 0.75f,
                )
                val stroke = 3.dp.toPx()
                onDrawBehind {
                    drawRect(if (pressed) pressedFill else fill)
                    drawLine(topLine, Offset(size.width * 0.45f, 1.dp.toPx()), Offset(size.width * 0.95f, 1.dp.toPx()), 1.5.dp.toPx())
                    drawLine(
                        glint,
                        Offset(size.width * 0.84f, 0f),
                        Offset(size.width, size.height * 0.09f),
                        stroke,
                        cap = StrokeCap.Round,
                    )
                    if (bottomGlow) {
                        val y = size.height - 1.5.dp.toPx()
                        drawLine(bottomLine, Offset(size.width * 0.05f, y), Offset(size.width * 0.75f, y), stroke)
                    }
                }
            }
            .border(1.dp, theme.cardBorder, CardShape)
            .then(
                if (onClick != null || onLongClick != null) {
                    Modifier.combinedClickable(
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Button,
                        onClickLabel = clickLabel,
                        onLongClick = onLongClick,
                        onLongClickLabel = "Change this shortcut",
                        onClick = onClick ?: {},
                    )
                } else Modifier,
            ),
        content = content,
    )
}

@Composable
private fun CardHeader(@DrawableRes icon: Int, label: String, compact: Boolean) {
    val theme = LocalAppTheme.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            painterResource(icon),
            contentDescription = null,
            tint = theme.textPrimary,
            modifier = Modifier.size(if (compact) 24.dp else 36.dp),
        )
        Spacer(Modifier.width(if (compact) 10.dp else 16.dp))
        Text(
            label,
            color = theme.textPrimary,
            fontSize = if (compact) 18.sp else 26.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// ---------------------------------------------------------------- Navigation

/** Navigation card: a drawn map with a red route and a "Tap to Navigate" button. Opens [tile]. */
@Composable
fun NavigationCard(
    tile: TileConfig,
    onOpen: () -> Unit,
    onLongPress: () -> Unit,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val theme = LocalAppTheme.current
    DashCard(modifier, onClick = onOpen, onLongClick = onLongPress, clickLabel = "Open ${tile.label}") {
        MapArt(Modifier.fillMaxSize())
        Box(
            Modifier
                .fillMaxSize()
                .padding(if (compact) 12.dp else 22.dp),
        ) {
            Box(Modifier.align(Alignment.TopStart)) { CardHeader(tile.iconRes, tile.label, compact) }
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .height(if (compact) 44.dp else 60.dp)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(Brush.verticalGradient(listOf(theme.accent, theme.accentDim.copy(alpha = 1f))))
                    .border(1.dp, theme.accent.copy(alpha = 0.8f), RoundedCornerShape(percent = 50))
                    .clickable(onClickLabel = "Open ${tile.label}", role = Role.Button, onClick = onOpen)
                    .padding(horizontal = if (compact) 16.dp else 26.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painterResource(R.drawable.ic_nav_arrow),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(if (compact) 20.dp else 28.dp),
                )
                Spacer(Modifier.width(if (compact) 10.dp else 16.dp))
                Text(
                    "Tap to Navigate",
                    color = Color.White,
                    fontSize = if (compact) 16.sp else 22.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                )
                Spacer(Modifier.width(if (compact) 8.dp else 14.dp))
                Icon(
                    painterResource(R.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(if (compact) 18.dp else 24.dp),
                )
            }
        }
    }
}

/** Original stylised street map, drawn once: roads, a river, blocks and a glowing red route. */
@Composable
private fun MapArt(modifier: Modifier) {
    val theme = LocalAppTheme.current
    Canvas(
        modifier.drawWithCache {
            val w = size.width
            val h = size.height
            fun p(x: Float, y: Float) = Offset(x * w, y * h)
            val roads = listOf(
                0.00f to 0.42f to (1.00f to 0.30f), 0.00f to 0.62f to (1.00f to 0.52f),
                0.00f to 0.86f to (1.00f to 0.74f), 0.05f to 0.25f to (0.95f to 0.12f),
                0.18f to 1.00f to (0.32f to 0.15f), 0.40f to 1.00f to (0.45f to 0.10f),
                0.66f to 1.00f to (0.60f to 0.10f), 0.86f to 1.00f to (0.76f to 0.12f),
                0.00f to 0.30f to (0.30f to 0.05f), 0.70f to 0.70f to (1.00f to 0.95f),
            )
            val river = Path().apply {
                moveTo(w * 1.02f, h * 0.38f)
                cubicTo(w * 0.86f, h * 0.42f, w * 0.95f, h * 0.55f, w * 0.80f, h * 0.60f)
                cubicTo(w * 0.70f, h * 0.64f, w * 0.78f, h * 0.78f, w * 0.88f, h * 0.84f)
            }
            val route = Path().apply {
                moveTo(w * 0.50f, h * 1.02f)
                cubicTo(w * 0.50f, h * 0.70f, w * 0.52f, h * 0.55f, w * 0.62f, h * 0.42f)
                cubicTo(w * 0.72f, h * 0.30f, w * 0.80f, h * 0.22f, w * 0.78f, h * 0.06f)
            }
            val marker = Path().apply {
                moveTo(w * 0.50f, h * 0.60f)
                lineTo(w * 0.50f + h * 0.065f, h * 0.73f)
                lineTo(w * 0.50f, h * 0.70f)
                lineTo(w * 0.50f - h * 0.065f, h * 0.73f)
                close()
            }
            val shade = Brush.verticalGradient(
                listOf(theme.background.copy(alpha = 0.85f), Color.Transparent, theme.background.copy(alpha = 0.55f)),
            )
            onDrawBehind {
                drawRect(Color(0xFF15161A))
                for ((a, b) in roads) {
                    drawLine(Color(0xFF34363D), p(a.first, a.second), p(b.first, b.second), 2.dp.toPx(), cap = StrokeCap.Round)
                }
                drawPath(river, Color(0xFF1C2A33), style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round))
                drawPath(route, theme.accent.copy(alpha = 0.22f), style = Stroke(width = 22.dp.toPx(), cap = StrokeCap.Round))
                drawPath(route, theme.accent, style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round))
                drawPath(marker, theme.accent)
                drawPath(marker, Color.White, style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round))
                drawRect(shade)
            }
        },
    ) {}
}

// ---------------------------------------------------------------- Music

/**
 * Music card: album art, title, artist, progress and the three controls. The art and text open the
 * app that owns the media session (or the Music tile's app). Without Notification access or a
 * session it shows a hint instead of a title.
 */
@Composable
fun MusicCard(
    tile: TileConfig,
    nowPlaying: NowPlaying,
    onOpen: () -> Unit,
    onLongPress: () -> Unit,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val theme = LocalAppTheme.current
    val hint = when {
        !nowPlaying.hasAccess -> "Tap to show now playing"
        !nowPlaying.hasSession || nowPlaying.title == null -> "Tap Music to start"
        else -> null
    }
    DashCard(modifier, onClick = onOpen, onLongClick = onLongPress, clickLabel = hint ?: "Open the music app") {
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = if (compact) 12.dp else 22.dp, vertical = if (compact) 10.dp else 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.fillMaxWidth()) { CardHeader(tile.iconRes, tile.label, compact) }
            Spacer(Modifier.height(if (compact) 6.dp else 12.dp))
            Box(
                Modifier
                    .weight(1f)
                    .aspectRatio(1f, matchHeightConstraintsFirst = true)
                    .clip(RoundedCornerShape(12.dp)),
            ) {
                val art = if (hint == null) nowPlaying.art else null
                if (art != null) {
                    Image(art, contentDescription = "Album art", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    WaveArt(Modifier.fillMaxSize())
                }
            }
            Spacer(Modifier.height(if (compact) 4.dp else 10.dp))
            Text(
                hint ?: nowPlaying.title.orEmpty(),
                color = if (hint != null) theme.textSecondary else theme.textPrimary,
                fontSize = if (compact) 15.sp else if (hint != null) 19.sp else 22.sp,
                fontWeight = if (hint != null) FontWeight.Medium else FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            val artist = nowPlaying.artist
            if (hint == null && artist != null) {
                Text(
                    artist,
                    color = theme.textSecondary,
                    fontSize = if (compact) 13.sp else 17.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            ProgressLine(nowPlaying, show = hint == null, compact = compact)
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val big = if (compact) 48.dp else 68.dp
                val small = if (compact) 44.dp else 60.dp
                ControlButton(R.drawable.ic_media_prev, "Previous track", small, onPrevious)
                val (icon, label) = when (nowPlaying.playing) {
                    true -> R.drawable.ic_media_pause to "Pause"
                    false -> R.drawable.ic_media_play to "Play"
                    null -> R.drawable.ic_media_playpause to "Play or pause"
                }
                ControlButton(icon, label, big, onPlayPause, ring = true)
                ControlButton(R.drawable.ic_media_next, "Next track", small, onNext)
            }
        }
    }
}

/** Progress of the current track; recomputed once a second while playing, never otherwise. */
@Composable
private fun ProgressLine(nowPlaying: NowPlaying, show: Boolean, compact: Boolean) {
    val theme = LocalAppTheme.current
    val height = if (compact) 12.dp else 22.dp
    if (!show || nowPlaying.durationMs <= 0) {
        Spacer(Modifier.height(height))
        return
    }
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(nowPlaying.playing, nowPlaying.positionAt, nowPlaying.positionMs) {
        now = SystemClock.elapsedRealtime()
        while (nowPlaying.playing == true) {
            delay(1000)
            now = SystemClock.elapsedRealtime()
        }
    }
    val fraction = (nowPlaying.positionNow(now).toFloat() / nowPlaying.durationMs).coerceIn(0f, 1f)
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(height),
    ) {
        val y = size.height / 2f
        val knob = (if (compact) 4.dp else 7.dp).toPx()
        val x = knob + (size.width - knob * 2) * fraction
        drawLine(theme.gaugeTrack, Offset(knob, y), Offset(size.width - knob, y), 3.dp.toPx(), cap = StrokeCap.Round)
        drawLine(theme.accent, Offset(knob, y), Offset(x, y), 3.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(Color.White, radius = knob, center = Offset(x, y))
    }
}

@Composable
private fun ControlButton(@DrawableRes icon: Int, label: String, size: Dp, onClick: () -> Unit, ring: Boolean = false) {
    val theme = LocalAppTheme.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(if (pressed) theme.cardPressed else Color.Transparent)
            .then(if (ring) Modifier.border(2.5.dp, theme.accent, CircleShape) else Modifier)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(icon),
            contentDescription = label,
            tint = if (pressed) theme.accent else theme.textPrimary,
            modifier = Modifier.size(size * if (ring) 0.45f else 0.55f),
        )
    }
}

/** Placeholder cover when the app gives no album art: original red waves, drawn once. */
@Composable
private fun WaveArt(modifier: Modifier) {
    val theme = LocalAppTheme.current
    Canvas(
        modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val bg = Brush.linearGradient(listOf(theme.artBackdrop, Color(0xFF0E0E11)), Offset.Zero, Offset(w, h))
            val waves = (0 until 9).map { i ->
                val off = i * 0.035f
                Path().apply {
                    moveTo(-0.05f * w, h * (0.78f - off))
                    cubicTo(w * 0.25f, h * (0.30f - off), w * 0.55f, h * (1.05f - off), w * 1.05f, h * (0.30f - off))
                } to (0.25f + i * 0.08f)
            }
            onDrawBehind {
                drawRect(bg)
                for ((path, alpha) in waves) {
                    drawPath(path, theme.accent.copy(alpha = alpha.coerceAtMost(1f)), style = Stroke(width = 1.6.dp.toPx()))
                }
            }
        },
    ) {}
}

// ---------------------------------------------------------------- Shortcut row

data class Shortcut(
    val label: String,
    @param:DrawableRes val icon: Int,
    val onClick: () -> Unit,
    val onLongClick: (() -> Unit)? = null,
)

/** Bottom row: icon + label per shortcut, separated by thin lines, no card behind them. */
@Composable
fun ShortcutRow(items: List<Shortcut>, compact: Boolean, modifier: Modifier = Modifier) {
    val theme = LocalAppTheme.current
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        items.forEachIndexed { i, item ->
            if (i > 0) {
                Box(
                    Modifier
                        .width(1.dp)
                        .fillMaxHeight(0.5f)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, theme.textSecondary.copy(alpha = 0.35f), Color.Transparent),
                            ),
                        ),
                )
            }
            ShortcutItem(item, compact, Modifier.weight(1f).fillMaxHeight())
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ShortcutItem(item: Shortcut, compact: Boolean, modifier: Modifier) {
    val theme = LocalAppTheme.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Column(
        modifier = modifier
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (pressed) theme.cardPressed else Color.Transparent)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = "Open ${item.label}",
                onLongClick = item.onLongClick,
                onLongClickLabel = if (item.onLongClick != null) "Change this shortcut" else null,
                onClick = item.onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            painterResource(item.icon),
            contentDescription = null,
            tint = if (pressed) theme.accent else theme.textPrimary,
            modifier = Modifier.size(if (compact) 32.dp else 54.dp),
        )
        Spacer(Modifier.height(if (compact) 4.dp else 10.dp))
        Text(
            item.label,
            color = theme.textPrimary,
            fontSize = if (compact) 15.sp else 22.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
