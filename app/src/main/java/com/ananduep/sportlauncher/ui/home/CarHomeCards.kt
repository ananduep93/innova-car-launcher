package com.ananduep.sportlauncher.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ananduep.sportlauncher.R
import com.ananduep.sportlauncher.gps.GpsStatus
import com.ananduep.sportlauncher.media.NowPlaying
import com.ananduep.sportlauncher.ui.theme.AppTheme
import com.ananduep.sportlauncher.ui.theme.LocalAppTheme
import com.ananduep.sportlauncher.weather.WeatherState
import com.ananduep.sportlauncher.weather.weatherKind
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * The home screen of the CAR HOME design picture: a slanted Navigation card on the left, one big
 * round speedometer in the middle and a slanted Music card on the right.
 */

/** Outline of a slanted card. [leanRight]: the top edge sits further right than the bottom one. */
private fun slantPath(w: Float, h: Float, skew: Float, leanRight: Boolean, r: Float): Path {
    val pts = if (leanRight) {
        listOf(Offset(skew, 0f), Offset(w, 0f), Offset(w - skew, h), Offset(0f, h))
    } else {
        listOf(Offset(0f, 0f), Offset(w - skew, 0f), Offset(w, h), Offset(skew, h))
    }
    // Polygon with rounded corners: cut each corner by r and bend through it.
    return Path().apply {
        for (i in pts.indices) {
            val p = pts[i]
            val prev = pts[(i + pts.size - 1) % pts.size]
            val next = pts[(i + 1) % pts.size]
            val a = towards(p, prev, r)
            val b = towards(p, next, r)
            if (i == 0) moveTo(a.x, a.y) else lineTo(a.x, a.y)
            quadraticTo(p.x, p.y, b.x, b.y)
        }
        close()
    }
}

private fun towards(from: Offset, to: Offset, dist: Float): Offset {
    val d = (to - from).getDistance()
    if (d == 0f) return from
    return from + (to - from) * (dist / d)
}

/** Slanted glowing card (Navigation and Music). Tap and long-press act on the whole card. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SlantCard(
    leanRight: Boolean,
    label: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.(skew: Dp, height: Dp) -> Unit,
) {
    val theme = LocalAppTheme.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    BoxWithConstraints(
        modifier
            .drawBehind { slantCardBackground(theme, leanRight, pressed) }
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = label,
                onLongClick = onLongClick,
                onLongClickLabel = if (onLongClick != null) "Change this card" else null,
                onClick = onClick,
            ),
    ) {
        content(maxWidth * 0.10f, maxHeight)
    }
}

private fun DrawScope.slantCardBackground(theme: AppTheme, leanRight: Boolean, pressed: Boolean) {
    val path = slantPath(size.width, size.height, size.width * 0.10f, leanRight, 16.dp.toPx())
    if (theme.glowAlpha > 0f) {
        drawPath(path, theme.accent.copy(alpha = 0.10f * theme.glowAlpha), style = Stroke(16.dp.toPx(), join = StrokeJoin.Round))
        drawPath(path, theme.accent.copy(alpha = 0.20f * theme.glowAlpha), style = Stroke(7.dp.toPx(), join = StrokeJoin.Round))
    }
    drawPath(
        path,
        Brush.verticalGradient(
            listOf(
                if (pressed) theme.cardPressed else theme.card,
                theme.background,
                theme.accent.copy(alpha = 0.10f + 0.10f * theme.glowAlpha),
            ),
        ),
    )
    drawPath(
        path,
        Brush.verticalGradient(listOf(theme.accent, theme.accent.copy(alpha = 0.55f), theme.accent)),
        style = Stroke(1.5.dp.toPx(), join = StrokeJoin.Round),
    )
}

/** Short glowing line under a card's header. */
@Composable
private fun GlowLine(modifier: Modifier = Modifier) {
    val theme = LocalAppTheme.current
    Box(
        modifier
            .height(2.dp)
            .background(Brush.horizontalGradient(listOf(Color.Transparent, theme.accent, Color.Transparent))),
    )
}

/**
 * Navigation card: the date (and the weather, when there is some) at the top, a big glowing arrow
 * and "Navigation". Tap opens the navigation app; long-press changes which app it opens.
 */
@Composable
fun NavigationCard(
    label: String,
    weather: WeatherState,
    onOpen: () -> Unit,
    onLongPress: () -> Unit,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val theme = LocalAppTheme.current
    val (now, _) = rememberMinuteClock()
    val locale = Locale.getDefault()
    val dateFormat = remember(locale) { SimpleDateFormat("EEE, MMM d", locale) }
    SlantCard(leanRight = true, label = "Open $label", onClick = onOpen, onLongClick = onLongPress, modifier = modifier) { skew, h ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(start = skew * 0.9f + 10.dp, end = 14.dp, top = h * 0.07f, bottom = h * 0.07f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    dateFormat.format(Date(now)),
                    color = theme.textPrimary,
                    fontSize = (h.value * 0.075f).coerceIn(12f, 26f).sp,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.weight(1f),
                )
                if (weather.hasData) {
                    WeatherIcon(
                        weatherKind(weather.code ?: 0),
                        weather.isDay,
                        Modifier.size((h.value * 0.09f).coerceIn(14f, 28f).dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "${weather.tempC}°",
                        color = theme.textPrimary,
                        fontSize = (h.value * 0.07f).coerceIn(11f, 24f).sp,
                        maxLines = 1,
                    )
                }
            }
            Spacer(Modifier.height(h * 0.03f))
            GlowLine(Modifier.fillMaxWidth(0.85f))
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                NavArrow(Modifier.fillMaxSize(0.82f))
            }
            Text(
                label,
                color = theme.textPrimary,
                fontSize = (h.value * 0.10f).coerceIn(15f, 34f).sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** The big navigation arrow standing on a glowing ring, drawn (no picture file). */
@Composable
private fun NavArrow(modifier: Modifier) {
    val theme = LocalAppTheme.current
    Canvas(modifier) {
        val s = min(size.width, size.height)
        val c = Offset(size.width / 2f, size.height / 2f)
        // Ring on the "ground".
        val ringW = s * 0.9f
        val ringH = s * 0.22f
        val ringTop = Offset(c.x - ringW / 2, c.y + s * 0.22f)
        if (theme.glowAlpha > 0f) {
            drawOval(theme.accent.copy(alpha = 0.25f * theme.glowAlpha), ringTop, Size(ringW, ringH), style = Stroke(8.dp.toPx()))
        }
        drawOval(theme.accent, ringTop, Size(ringW, ringH), style = Stroke(2.dp.toPx()))
        drawOval(theme.accent.copy(alpha = 0.15f), Offset(c.x - ringW * 0.35f, c.y + s * 0.26f), Size(ringW * 0.7f, ringH * 0.6f))
        // Arrow: two faces, light and dark, leaning forward.
        val tip = Offset(c.x + s * 0.08f, c.y - s * 0.45f)
        val left = Offset(c.x - s * 0.30f, c.y + s * 0.30f)
        val right = Offset(c.x + s * 0.32f, c.y + s * 0.22f)
        val notch = Offset(c.x + s * 0.02f, c.y + s * 0.10f)
        val light = Path().apply { moveTo(tip.x, tip.y); lineTo(left.x, left.y); lineTo(notch.x, notch.y); close() }
        val dark = Path().apply { moveTo(tip.x, tip.y); lineTo(notch.x, notch.y); lineTo(right.x, right.y); close() }
        if (theme.glowAlpha > 0f) {
            val gc = Offset(c.x, c.y - s * 0.02f)
            drawCircle(
                Brush.radialGradient(listOf(theme.accent.copy(alpha = 0.30f * theme.glowAlpha), Color.Transparent), center = gc, radius = s * 0.5f),
                s * 0.5f,
                gc,
            )
        }
        drawPath(light, Brush.linearGradient(listOf(Color.White, theme.accent), start = tip, end = left))
        drawPath(dark, Brush.linearGradient(listOf(theme.accent, theme.accent.copy(alpha = 0.55f)), start = tip, end = right))
    }
}

/**
 * Music card: "Music" (or the song's title), the album art and previous / play-pause / next. Tap
 * opens the Now Playing screen; long-press changes the music app.
 */
@Composable
fun MusicCard(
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
    SlantCard(leanRight = false, label = "Show now playing", onClick = onOpen, onLongClick = onLongPress, modifier = modifier) { skew, h ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(start = 14.dp, end = skew * 0.9f + 10.dp, top = h * 0.07f, bottom = h * 0.05f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painterResource(R.drawable.ic_tile_music),
                    contentDescription = null,
                    tint = theme.textPrimary,
                    modifier = Modifier.size((h.value * 0.10f).coerceIn(16f, 32f).dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    nowPlaying.title ?: "Music",
                    color = theme.textPrimary,
                    fontSize = (h.value * 0.085f).coerceIn(13f, 28f).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(h * 0.03f))
            GlowLine(Modifier.fillMaxWidth(0.85f))
            Spacer(Modifier.height(h * 0.05f))
            Box(
                Modifier
                    .weight(1f)
                    .aspectRatio(1f, matchHeightConstraintsFirst = true)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.verticalGradient(listOf(theme.accent.copy(alpha = 0.55f), theme.card, theme.background))),
                contentAlignment = Alignment.Center,
            ) {
                val art = nowPlaying.art
                if (art != null) {
                    Image(
                        art,
                        contentDescription = "Album art",
                        contentScale = ContentScale.Crop,
                        filterQuality = FilterQuality.Medium,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        painterResource(R.drawable.ic_tile_music),
                        contentDescription = null,
                        tint = theme.textPrimary.copy(alpha = 0.8f),
                        modifier = Modifier.fillMaxSize(0.45f),
                    )
                }
            }
            Spacer(Modifier.height(h * 0.04f))
            val button = (h.value * 0.17f).coerceIn(40f, 66f).dp
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(button * 0.35f),
            ) {
                RoundButton(R.drawable.ic_media_prev, "Previous track", button * 0.85f, ring = false, onClick = onPrevious)
                val (icon, label) = when (nowPlaying.playing) {
                    true -> R.drawable.ic_media_pause to "Pause"
                    false -> R.drawable.ic_media_play to "Play"
                    null -> R.drawable.ic_media_playpause to "Play or pause"
                }
                RoundButton(icon, label, button, onClick = onPlayPause)
                RoundButton(R.drawable.ic_media_next, "Next track", button * 0.85f, ring = false, onClick = onNext)
            }
        }
    }
}

/** Point on a circle around [c]; [deg] 0 = 3 o'clock, clockwise. */
private fun onCircle(c: Offset, r: Float, deg: Float): Offset {
    val rad = Math.toRadians(deg.toDouble())
    return Offset(c.x + r * cos(rad).toFloat(), c.y + r * sin(rad).toFloat())
}

/** Gap between speedometer numbers: 20 up to 120, then 40 (0, 40, 80 … 200 as in the design). */
private fun speedStep(max: Int): Int = if (max <= 120) 20 else 40

/**
 * The round speedometer in the middle, as in the design picture: a metallic glowing ring, numbers
 * 0..[maxValue] around it, and GPS, the speed and the unit in the centre. With no GPS speed it shows a
 * dimmed 0 and one short status line; above the speed warning it turns amber.
 */
@Composable
fun RoundSpeedometer(
    speed: Int?,
    maxValue: Int,
    unitLabel: String,
    status: GpsStatus,
    hint: String?,
    onClick: (() -> Unit)?,
    warning: Boolean,
    modifier: Modifier = Modifier,
) {
    val theme = LocalAppTheme.current
    val measurer = rememberTextMeasurer()
    val fraction by animateFloatAsState(
        ((speed ?: 0).coerceIn(0, maxValue)).toFloat() / maxValue,
        tween(300),
        label = "speed",
    )
    val lit = if (warning) WarnAmber else theme.accent
    BoxWithConstraints(
        modifier
            .then(
                if (onClick != null) {
                    Modifier.combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClickLabel = hint ?: "Open",
                        onClick = onClick,
                    )
                } else Modifier,
            )
            .semantics { contentDescription = if (speed == null) "GPS speed unavailable" else "GPS speed $speed $unitLabel" },
        contentAlignment = Alignment.Center,
    ) {
        val d = minOf(maxWidth, maxHeight * 1.04f)
        val r = d.value / 2f
        Canvas(Modifier.size(d)) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val outer = size.minDimension / 2f - 6.dp.toPx()
            // Outer glow and metallic bezel.
            if (theme.glowAlpha > 0f) {
                drawCircle(theme.accent.copy(alpha = 0.12f * theme.glowAlpha), outer, c, style = Stroke(16.dp.toPx()))
            }
            drawCircle(
                Brush.sweepGradient(
                    listOf(theme.accent.copy(alpha = 0.35f), Color.White.copy(alpha = 0.85f), theme.accent, theme.accent.copy(alpha = 0.3f), theme.accent, Color.White.copy(alpha = 0.7f), theme.accent.copy(alpha = 0.35f)),
                    center = c,
                ),
                outer - 4.dp.toPx(),
                c,
                style = Stroke(7.dp.toPx()),
            )
            // Dark face.
            drawCircle(
                Brush.radialGradient(listOf(theme.card, theme.background), center = c, radius = outer),
                outer - 8.dp.toPx(),
                c,
            )
            // Ticks: 270 degrees from bottom-left (0) to bottom-right (max).
            val start = 135f
            val sweep = 270f
            val step = speedStep(maxValue)
            val majors = (maxValue / step).coerceAtLeast(1)
            val ticks = majors * 5
            val tickR = outer - outer * 0.07f - 6.dp.toPx()
            for (i in 0..ticks) {
                val a = start + sweep * i / ticks
                val major = i % 5 == 0
                val len = (if (major) outer * 0.085f else outer * 0.04f)
                drawLine(
                    if (major) theme.textPrimary else theme.gaugeTick,
                    onCircle(c, tickR, a),
                    onCircle(c, tickR - len, a),
                    strokeWidth = (if (major) 3.dp else 1.5.dp).toPx(),
                    cap = StrokeCap.Round,
                )
            }
            // Lit part of the speed, just inside the bezel.
            val arcR = outer - 10.dp.toPx()
            val arcTopLeft = Offset(c.x - arcR, c.y - arcR)
            val arcSize = Size(arcR * 2, arcR * 2)
            if (fraction > 0.002f) {
                if (theme.glowAlpha > 0f) {
                    drawArc(lit.copy(alpha = 0.35f), start, sweep * fraction, false, arcTopLeft, arcSize, style = Stroke(10.dp.toPx(), cap = StrokeCap.Round))
                }
                drawArc(lit, start, sweep * fraction, false, arcTopLeft, arcSize, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
            }
            // Numbers.
            val style = TextStyle(
                color = theme.textPrimary,
                fontSize = (r * 0.12f).coerceIn(10f, 34f).sp,
                fontWeight = FontWeight.Bold,
                fontStyle = FontStyle.Italic,
            )
            val labelR = tickR - outer * 0.085f - outer * 0.14f
            for (i in 0..majors) {
                val v = i * step
                val a = start + sweep * v / maxValue
                val layout = measurer.measure(v.toString(), style)
                val p = onCircle(c, labelR, a)
                drawText(layout, topLeft = Offset(p.x - layout.size.width / 2f, p.y - layout.size.height / 2f))
            }
            // Inner ring.
            val innerR = outer * 0.40f
            drawCircle(theme.background.copy(alpha = 0.8f), innerR, c)
            drawCircle(theme.accent.copy(alpha = 0.45f), innerR, c, style = Stroke(1.5.dp.toPx()))
            // Notch at the bottom of the bezel, like the picture.
            val nw = outer * 0.34f
            val notch = Path().apply {
                moveTo(c.x - nw, c.y + outer + 6.dp.toPx())
                lineTo(c.x - nw * 0.7f, c.y + outer - 10.dp.toPx())
                lineTo(c.x + nw * 0.7f, c.y + outer - 10.dp.toPx())
                lineTo(c.x + nw, c.y + outer + 6.dp.toPx())
                close()
            }
            drawPath(notch, theme.background)
            drawPath(notch, theme.accent, style = Stroke(2.dp.toPx(), join = StrokeJoin.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                painterResource(R.drawable.ic_satellite),
                contentDescription = null,
                tint = if (status == GpsStatus.Fix) theme.textPrimary else theme.textSecondary,
                modifier = Modifier.size((r * 0.10f).coerceIn(11f, 28f).dp),
            )
            Text(
                "GPS",
                color = if (status == GpsStatus.Fix) theme.textPrimary else theme.textSecondary,
                fontSize = (r * 0.06f).coerceIn(8f, 18f).sp,
                fontWeight = FontWeight.Medium,
            )
            GlowLine(Modifier.width((r * 0.55f).dp).padding(vertical = 2.dp))
            Text(
                (speed ?: 0).toString(),
                color = when {
                    warning -> WarnAmber
                    speed == null -> theme.textSecondary.copy(alpha = 0.6f)
                    else -> theme.textPrimary
                },
                fontSize = (r * 0.30f).coerceIn(24f, 100f).sp,
                fontWeight = FontWeight.Bold,
                fontStyle = FontStyle.Italic,
                maxLines = 1,
                lineHeight = (r * 0.32f).coerceIn(26f, 104f).sp,
            )
            Text(
                unitLabel,
                color = theme.textPrimary,
                fontSize = (r * 0.08f).coerceIn(10f, 26f).sp,
                maxLines = 1,
            )
            val line = hint ?: when (status) {
                GpsStatus.Fix -> null
                GpsStatus.Searching -> "Searching GPS"
                GpsStatus.NoPermission -> "Location off"
                GpsStatus.NoGps -> "No GPS"
            }
            if (line != null) {
                Text(
                    line,
                    color = if (warning) WarnAmber else theme.textSecondary,
                    fontSize = (r * 0.055f).coerceIn(9f, 15f).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width((r * 0.8f).dp),
                )
            }
        }
    }
}
