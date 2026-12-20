package com.ananduep.sportlauncher.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.layout.layout
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ananduep.sportlauncher.R
import com.ananduep.sportlauncher.audio.VolumeState
import com.ananduep.sportlauncher.gps.GpsStatus
import com.ananduep.sportlauncher.ui.theme.AppTheme
import com.ananduep.sportlauncher.ui.theme.LocalAppTheme
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Amber for the speed warning: reads as a caution on every theme. */
internal val WarnAmber = Color(0xFFFFB020)

/**
 * Dark panel with a soft glowing edge in the theme's accent colour (no glow on themes whose
 * glowAlpha is 0). Drawn once and cached.
 */
@Composable
fun GlowPanel(
    modifier: Modifier = Modifier,
    corner: Dp = 26.dp,
    pressed: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val theme = LocalAppTheme.current
    Box(
        modifier.drawWithCache {
            val r = CornerRadius(corner.toPx())
            val fill = Brush.verticalGradient(
                listOf(if (pressed) theme.cardPressed else theme.card, theme.background),
            )
            val edge = theme.accent.copy(alpha = (0.35f + theme.glowAlpha * 0.6f).coerceAtMost(1f))
            val halo = (1..3).map { i -> (i * 5).dp.toPx() to theme.accent.copy(alpha = theme.glowAlpha * 0.09f) }
            onDrawBehind {
                if (theme.glowAlpha > 0f) {
                    for ((w, c) in halo) drawRoundRect(c, cornerRadius = r, style = Stroke(w))
                }
                drawRoundRect(fill, cornerRadius = r)
                drawRoundRect(
                    if (theme.glowAlpha > 0f) edge else theme.cardBorder,
                    cornerRadius = r,
                    style = Stroke(1.5.dp.toPx()),
                )
            }
        },
        content = content,
    )
}

/** Point on an ellipse centred at ([cx], [cy]); [degrees] 0 = 3 o'clock, clockwise. */
private fun pointOn(cx: Float, cy: Float, rx: Float, ry: Float, degrees: Float): Offset {
    val rad = Math.toRadians(degrees.toDouble())
    return Offset(cx + rx * cos(rad).toFloat(), cy + ry * sin(rad).toFloat())
}

/**
 * Shape of a dial, measured from the design picture (1600×900): the dial fills the whole height
 * between the top bar and the Navigation/Music bars, its arc runs up along the screen edge, and an
 * outer glowing bezel follows the screen edge with a slanted top corner. [s] is the usable width
 * (the dial never gets wider than the picture's proportions); everything is mirrored on the right.
 */
private class DialShape(val w: Float, val h: Float, val left: Boolean) {
    val s = min(w, h * 1.4f)
    fun x(f: Float) = if (left) s * f else w - s * f
    fun a(deg: Float) = if (left) deg else 180f - deg

    // Inner arc (the bright line with the ticks).
    val cx = x(0.80f)
    val cy = h * 0.55f
    val rx = s * 0.70f
    val ry = h * 0.53f
    /** Arc from the bottom (value 0) at 130° to the top (full) at 254°, left-dial angles. */
    val bottom = 130f
    val sweep = 124f
    fun angleAt(t: Float) = a(bottom + sweep * t)

    // Outer bezel.
    val ocy = h * 0.52f
    val orx = s * 0.80f
    val ory = h * 0.60f
}

/** Draws the glowing bezel band, the bright arc, its lit part and the ticks. */
private fun DrawScope.dialBody(
    theme: AppTheme,
    d: DialShape,
    fraction: Float,
    litColor: Color,
    ticks: Int,
    majorEvery: Int,
    majorLen: Float,
) {
    val h = size.height
    // Bezel: from the bottom edge, round the outside along the screen edge, along the top, then a
    // slanted corner back in. The band between it and the arc is filled with a soft glow.
    val outerRect = Rect(d.cx - d.orx, d.ocy - d.ory, d.cx + d.orx, d.ocy + d.ory)
    val botDeg = 128.5f
    val topDeg = 238.2f
    val frame = Path().apply {
        moveTo(d.x(0.86f), h * 0.99f)
        val b = pointOn(d.cx, d.ocy, d.orx, d.ory, d.a(botDeg))
        lineTo(b.x, h * 0.99f)
        arcTo(outerRect, d.a(botDeg), if (d.left) topDeg - botDeg else -(topDeg - botDeg), false)
        lineTo(d.x(0.985f), h * 0.01f)
        lineTo(d.x(0.87f), h * 0.19f)
    }
    val band = Path().apply {
        val closed = Path().apply { addPath(frame); close() }
        val inner = Path().apply { addOval(Rect(d.cx - d.rx, d.cy - d.ry, d.cx + d.rx, d.cy + d.ry)) }
        op(closed, inner, PathOperation.Difference)
    }
    val edge = d.x(0f)
    val mid = d.x(0.55f)
    drawPath(
        band,
        Brush.horizontalGradient(
            listOf(theme.accent.copy(alpha = 0.05f + 0.20f * theme.glowAlpha), theme.accent.copy(alpha = 0.02f)),
            startX = edge, endX = mid,
        ),
    )
    val fade = Brush.horizontalGradient(
        listOf(theme.accent, theme.accent, theme.accent.copy(alpha = 0.1f)),
        startX = edge, endX = d.x(0.95f),
    )
    if (theme.glowAlpha > 0f) {
        drawPath(frame, fade, alpha = 0.12f * theme.glowAlpha, style = Stroke(18.dp.toPx(), cap = StrokeCap.Round))
        drawPath(frame, fade, alpha = 0.30f * theme.glowAlpha, style = Stroke(7.dp.toPx(), cap = StrokeCap.Round))
    }
    drawPath(frame, fade, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))

    // The bright arc itself, with a glow.
    val topLeft = Offset(d.cx - d.rx, d.cy - d.ry)
    val arcSize = Size(d.rx * 2, d.ry * 2)
    val start = if (d.left) d.bottom else d.a(d.bottom + d.sweep)
    val ring = 3.dp.toPx()
    if (theme.glowAlpha > 0f) {
        drawArc(theme.accent.copy(alpha = 0.22f * theme.glowAlpha), start, d.sweep, false, topLeft, arcSize, style = Stroke(ring * 4f, cap = StrokeCap.Round))
    }
    drawArc(theme.accent, start, d.sweep, false, topLeft, arcSize, style = Stroke(ring, cap = StrokeCap.Round))

    // Lit part from the bottom: thicker and brighter.
    val lit = d.sweep * fraction.coerceIn(0f, 1f)
    if (lit > 0.5f) {
        val litStart = if (d.left) d.bottom else d.a(d.bottom) - lit
        val thick = min(ring * 4f, d.s * 0.032f).coerceAtLeast(ring * 2f)
        if (theme.glowAlpha > 0f) {
            drawArc(litColor.copy(alpha = 0.35f), litStart, lit, false, topLeft, arcSize, style = Stroke(thick * 2.2f, cap = StrokeCap.Round))
        }
        drawArc(litColor, litStart, lit, false, topLeft, arcSize, style = Stroke(thick, cap = StrokeCap.Round))
    }

    // Ticks start at the arc and point inwards; major ticks are long.
    val gap = 4.dp.toPx()
    for (i in 0..ticks) {
        val ang = d.angleAt(i.toFloat() / ticks)
        val major = i % majorEvery == 0
        val len = if (major) majorLen else majorLen * 0.38f
        drawLine(
            if (major) theme.textPrimary else theme.gaugeTick,
            pointOn(d.cx, d.cy, d.rx - gap, d.ry - gap, ang),
            pointOn(d.cx, d.cy, d.rx - gap - len, d.ry - gap - len, ang),
            strokeWidth = (if (major) 2.5.dp else 1.5.dp).toPx(),
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.labelAt(measurer: TextMeasurer, text: String, center: Offset, style: TextStyle) {
    val layout = measurer.measure(text, style)
    drawText(layout, topLeft = Offset(center.x - layout.size.width / 2f, center.y - layout.size.height / 2f))
}

/** Places the child with its centre at ([x], [y]) inside a full-size box. */
private fun Modifier.centerAt(x: Dp, y: Dp): Modifier = layout { measurable, constraints ->
    val p = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
    val w = constraints.maxWidth
    val h = constraints.maxHeight
    layout(w, h) { p.place(x.roundToPx() - p.width / 2, y.roundToPx() - p.height / 2) }
}

/** Gap between speed labels: 20 up to 120, then 40 (0, 40, 80 … 200 as in the design). */
private fun labelStep(max: Int): Int = if (max <= 120) 20 else 40

/**
 * Speed dial (left), drawn like the design picture: it fills the full height, the bright arc runs up
 * the screen edge with long ticks and the numbers 0..[maxValue] beside them, and the speed sits in
 * big italic digits with km/h under it. With no GPS speed it shows a dimmed 0 and one short status
 * line. Above the speed warning ([warning]) the lit arc and digits turn amber. [onClick] makes it
 * tappable (location).
 */
@Composable
fun SpeedDial(
    speed: Int?,
    maxValue: Int,
    unitLabel: String,
    status: GpsStatus,
    hint: String?,
    onClick: (() -> Unit)?,
    warning: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val theme = LocalAppTheme.current
    val measurer = rememberTextMeasurer()
    val target = ((speed ?: 0).coerceIn(0, maxValue)).toFloat() / maxValue
    val fraction by animateFloatAsState(target, tween(300), label = "speed")
    val color = if (warning) WarnAmber else theme.accent
    Box(
        modifier
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClickLabel = hint ?: "Open",
                        onClick = onClick,
                    )
                } else Modifier,
            )
            .semantics {
                contentDescription = if (speed == null) "GPS speed unavailable" else "GPS speed $speed $unitLabel"
            },
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val mw = maxWidth
            val mh = maxHeight
            val s = min(mw.value, mh.value * 1.4f)
            val labelSp = (mh.value * 0.068f).coerceIn(12f, 30f)
            Canvas(Modifier.fillMaxSize()) {
                val d = DialShape(size.width, size.height, left = true)
                val step = labelStep(maxValue)
                val majors = (maxValue / step).coerceAtLeast(1)
                val majorLen = d.s * 0.085f
                dialBody(theme, d, fraction, color, ticks = majors * 5, majorEvery = 5, majorLen = majorLen)
                val style = TextStyle(color = theme.textPrimary, fontSize = labelSp.sp, fontWeight = FontWeight.Medium)
                val inset = 4.dp.toPx() + majorLen + 8.dp.toPx()
                for (i in 0..majors) {
                    val value = i * step
                    val ang = d.angleAt(value.toFloat() / maxValue)
                    val text = value.toString()
                    val layout = measurer.measure(text, style)
                    val p = pointOn(d.cx, d.cy, d.rx - inset, d.ry - inset, ang)
                    // The label starts just after the end of its tick (on the inner side).
                    drawText(layout, topLeft = Offset(p.x, p.y - layout.size.height / 2f))
                }
            }
            val cx = (s * 0.70f).dp
            Text(
                (speed ?: 0).toString(),
                color = when {
                    warning -> WarnAmber
                    speed == null -> theme.textSecondary.copy(alpha = 0.6f)
                    else -> theme.textPrimary
                },
                fontSize = (mh.value * 0.30f).coerceIn(40f, 160f).sp,
                fontWeight = FontWeight.Bold,
                fontStyle = FontStyle.Italic,
                maxLines = 1,
                modifier = Modifier.fillMaxSize().centerAt(cx, mh * 0.47f),
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .centerAt(cx, mh * 0.65f)
                    .width((s * 0.42f).dp)
                    .height(2.dp)
                    .background(Brush.horizontalGradient(listOf(Color.Transparent, color, Color.Transparent))),
            )
            Text(
                unitLabel,
                color = theme.textPrimary,
                fontSize = (mh.value * 0.068f).coerceIn(14f, 30f).sp,
                fontStyle = FontStyle.Italic,
                maxLines = 1,
                modifier = Modifier.fillMaxSize().centerAt(cx, mh * 0.73f),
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
                    fontSize = (mh.value * 0.045f).coerceIn(11f, 18f).sp,
                    fontWeight = if (warning) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.fillMaxSize().centerAt(cx, mh * 0.83f).width((s * 0.5f).dp),
                )
            }
        }
    }
}

/**
 * Volume dial (right), the mirror of the speed dial as in the design picture: the arc runs up the
 * right screen edge and fills from the bottom with a thick bright section for the level, with
 * "Volume", the percentage and − and + buttons inside. When the unit doesn't let apps change the
 * volume, the buttons are replaced by a hint to use the car's own knob.
 */
@Composable
fun VolumeDial(
    volume: VolumeState,
    onStep: (up: Boolean) -> Unit,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val theme = LocalAppTheme.current
    val fraction by animateFloatAsState(volume.percent / 100f, tween(200), label = "volume")
    Box(modifier.semantics { contentDescription = "Volume ${volume.percent} percent" }) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val mw = maxWidth
            val mh = maxHeight
            val s = min(mw.value, mh.value * 1.4f)
            Canvas(Modifier.fillMaxSize()) {
                val d = DialShape(size.width, size.height, left = false)
                dialBody(theme, d, fraction, theme.accent, ticks = 10, majorEvery = 5, majorLen = d.s * 0.07f)
            }
            // Positions measured from the right edge.
            fun fromRight(f: Float) = mw - (s * f).dp
            val cx = fromRight(0.58f)
            Text(
                "Volume",
                color = theme.textPrimary,
                fontSize = (mh.value * 0.07f).coerceIn(14f, 30f).sp,
                maxLines = 1,
                modifier = Modifier.fillMaxSize().centerAt(cx, mh * 0.27f),
            )
            Row(
                Modifier.fillMaxSize().centerAt(cx, mh * 0.45f),
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    if (volume.available) volume.percent.toString() else "--",
                    color = theme.textPrimary,
                    fontSize = (mh.value * 0.23f).coerceIn(32f, 120f).sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                )
                Text(
                    "%",
                    color = theme.textPrimary,
                    fontSize = (mh.value * 0.10f).coerceIn(16f, 44f).sp,
                    maxLines = 1,
                    modifier = Modifier.padding(start = 4.dp, bottom = (mh.value * 0.03f).dp),
                )
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .centerAt(cx, mh * 0.62f)
                    .width((s * 0.55f).dp)
                    .height(2.dp)
                    .background(Brush.horizontalGradient(listOf(Color.Transparent, theme.accent, Color.Transparent))),
            )
            if (volume.available && !volume.fixed) {
                val button = (mh.value * 0.15f).coerceIn(44f, 84f).dp
                val spread = maxOf((s * 0.13f).dp, button * 0.7f)
                // A little left of the text centre, so + stays clear of the arc's bottom tick.
                val bx = cx - (s * 0.03f).dp
                Box(Modifier.fillMaxSize().centerAt(bx - spread, mh * 0.76f)) {
                    RoundButton(R.drawable.ic_volume_down, "Volume down", button) { onStep(false) }
                }
                Box(Modifier.fillMaxSize().centerAt(bx + spread, mh * 0.76f)) {
                    RoundButton(R.drawable.ic_volume_up, "Volume up", button) { onStep(true) }
                }
            } else {
                Text(
                    "Use the car's volume knob",
                    color = theme.textSecondary,
                    fontSize = (mh.value * 0.045f).coerceIn(11f, 18f).sp,
                    maxLines = 1,
                    modifier = Modifier.fillMaxSize().centerAt(cx, mh * 0.77f),
                )
            }
        }
    }
}

/** Round outlined button (volume − and +, play/pause). Darkens while pressed. */
@Composable
internal fun RoundButton(icon: Int, label: String, size: Dp, ring: Boolean = true, onClick: () -> Unit) {
    val theme = LocalAppTheme.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(if (pressed) theme.cardPressed else Color.Transparent)
            .then(if (ring) Modifier.border(2.dp, theme.accent, CircleShape) else Modifier)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(icon),
            contentDescription = label,
            tint = if (pressed) theme.accent else theme.textPrimary,
            modifier = Modifier.size(size * 0.5f),
        )
    }
}

internal val BarShape = RoundedCornerShape(22.dp)
