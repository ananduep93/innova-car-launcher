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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
 * Where a dial sits inside its area. The arc is part of a wide ellipse whose centre lies towards the
 * middle of the screen, so it runs up the screen edge like the design picture.
 */
private class DialGeometry(val w: Float, val h: Float, leftSide: Boolean) {
    val cx = if (leftSide) w * 0.82f else w * 0.18f
    val cy = h * 0.5f
    val rx = w * 0.70f
    val ry = h * 0.45f
    /** Arc ends: bottom-inner to top-inner, passing the outer edge (the right one is the mirror image). */
    val start = if (leftSide) 120f else -68f
    val sweep = 128f
}

/** Track, lit part (with glow) and ticks along an elliptical arc. */
private fun DrawScope.glowArc(
    theme: AppTheme,
    g: DialGeometry,
    inset: Float,
    litStart: Float,
    litSweep: Float,
    litColor: Color,
    ticks: Int,
    majorEvery: Int,
    thickLit: Boolean,
) {
    val rx = g.rx - inset
    val ry = g.ry - inset
    val topLeft = Offset(g.cx - rx, g.cy - ry)
    val size = Size(rx * 2, ry * 2)
    val ring = 4.dp.toPx()
    drawArc(theme.gaugeTrack, g.start, g.sweep, false, topLeft, size, style = Stroke(ring, cap = StrokeCap.Round))
    if (litSweep > 0.5f) {
        val litWidth = if (thickLit) ring * 3f else ring
        if (theme.glowAlpha > 0f) {
            drawArc(
                litColor.copy(alpha = 0.25f * theme.glowAlpha + 0.05f),
                litStart, litSweep, false, topLeft, size,
                style = Stroke(litWidth * 3f, cap = StrokeCap.Round),
            )
        }
        drawArc(litColor, litStart, litSweep, false, topLeft, size, style = Stroke(litWidth, cap = StrokeCap.Round))
    }
    for (i in 0..ticks) {
        val a = g.start + g.sweep * i / ticks
        val major = i % majorEvery == 0
        val len = (if (major) 20.dp else 10.dp).toPx()
        val gap = 8.dp.toPx()
        drawLine(
            if (major) theme.textPrimary else theme.gaugeTick,
            pointOn(g.cx, g.cy, rx - gap, ry - gap, a),
            pointOn(g.cx, g.cy, rx - gap - len, ry - gap - len, a),
            strokeWidth = (if (major) 2.5.dp else 1.5.dp).toPx(),
            cap = StrokeCap.Round,
        )
    }
}

/**
 * The open glowing frame around a dial, as in the design picture: a curve along the screen edge, a top
 * edge that runs inwards and ends in a slanted corner, and a bottom edge that fades out.
 */
private fun DrawScope.dialFrame(theme: AppTheme, g: DialGeometry, leftSide: Boolean) {
    val w = size.width
    val pad = 4.dp.toPx()
    val rx = g.rx + 14.dp.toPx()
    val ry = g.ry + 10.dp.toPx()
    val top = pointOn(g.cx, g.cy, rx, ry, if (leftSide) 255f else -75f)
    val bottom = pointOn(g.cx, g.cy, rx, ry, if (leftSide) 112f else 68f)
    val rect = androidx.compose.ui.geometry.Rect(g.cx - rx, g.cy - ry, g.cx + rx, g.cy + ry)
    val slant = size.height * 0.16f
    val path = androidx.compose.ui.graphics.Path().apply {
        if (leftSide) {
            moveTo(w * 0.82f, bottom.y)
            lineTo(bottom.x, bottom.y)
            arcTo(rect, 112f, 143f, false)
            lineTo(w - pad, top.y)
            lineTo(w - pad - slant * 0.7f, top.y + slant)
        } else {
            moveTo(w * 0.18f, bottom.y)
            lineTo(bottom.x, bottom.y)
            arcTo(rect, 68f, -143f, false)
            lineTo(pad, top.y)
            lineTo(pad + slant * 0.7f, top.y + slant)
        }
    }
    val brush = Brush.horizontalGradient(
        if (leftSide) listOf(theme.accent, theme.accent, theme.accent.copy(alpha = 0.15f))
        else listOf(theme.accent.copy(alpha = 0.15f), theme.accent, theme.accent),
    )
    if (theme.glowAlpha > 0f) {
        drawPath(path, brush, alpha = 0.10f * theme.glowAlpha, style = Stroke(26.dp.toPx(), cap = StrokeCap.Round))
        drawPath(path, brush, alpha = 0.22f * theme.glowAlpha, style = Stroke(10.dp.toPx(), cap = StrokeCap.Round))
    }
    drawPath(path, brush, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
}

private fun DrawScope.labelAt(measurer: TextMeasurer, text: String, center: Offset, style: TextStyle) {
    val layout = measurer.measure(text, style)
    drawText(layout, topLeft = Offset(center.x - layout.size.width / 2f, center.y - layout.size.height / 2f))
}

/** Gap between speed labels: 20 up to 120, then 40 (0, 40, 80 … 200 as in the design). */
private fun labelStep(max: Int): Int = if (max <= 120) 20 else 40

/**
 * Speed dial (left): a glowing arc up the left edge with ticks and numbers 0..[maxValue], and the speed
 * in big italic digits. With no GPS speed it shows a dimmed 0 and one short status line. Above the
 * speed warning ([warning]) the arc and digits turn amber. [onClick] makes it tappable (location).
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
            val labelSize = if (compact) 13.sp else 20.sp
            Canvas(Modifier.fillMaxSize()) {
                val g = DialGeometry(size.width, size.height, leftSide = true)
                dialFrame(theme, g, leftSide = true)
                val step = labelStep(maxValue)
                val majors = (maxValue / step).coerceAtLeast(1)
                glowArc(theme, g, 0f, g.start, g.sweep * fraction, color, ticks = majors * 5, majorEvery = 5, thickLit = false)
                val style = TextStyle(color = theme.textPrimary, fontSize = labelSize, fontWeight = FontWeight.Medium)
                val inset = 50.dp.toPx()
                for (i in 0..majors) {
                    val a = g.start + g.sweep * (i * step).toFloat() / maxValue
                    labelAt(measurer, (i * step).toString(), pointOn(g.cx, g.cy, g.rx - inset, g.ry - inset * 0.8f, a), style)
                }
            }
            Column(
                Modifier
                    .align(Alignment.Center)
                    .offset(x = mw * 0.16f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    (speed ?: 0).toString(),
                    color = when {
                        warning -> WarnAmber
                        speed == null -> theme.textSecondary.copy(alpha = 0.6f)
                        else -> theme.textPrimary
                    },
                    fontSize = (mh.value * 0.3f).coerceIn(34f, 110f).sp,
                    fontWeight = FontWeight.Bold,
                    fontStyle = FontStyle.Italic,
                    lineHeight = (mh.value * 0.32f).coerceIn(36f, 114f).sp,
                )
                Box(
                    Modifier
                        .width(mw * 0.32f)
                        .height(2.dp)
                        .background(Brush.horizontalGradient(listOf(Color.Transparent, color, Color.Transparent))),
                )
                Text(
                    unitLabel,
                    color = theme.textPrimary,
                    fontSize = if (compact) 14.sp else 22.sp,
                    fontStyle = FontStyle.Italic,
                    modifier = Modifier.padding(top = 4.dp),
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
                        fontSize = if (compact) 11.sp else 14.sp,
                        fontWeight = if (warning) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp).width(mw * 0.4f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            }
        }
    }
}

/**
 * Volume dial (right): a glowing arc up the right edge that fills from the bottom with a bright, thick
 * section for the level, the percentage, and − and + buttons. When the unit doesn't let apps change
 * the volume, the buttons are replaced by a hint to use the car's own knob.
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
            Canvas(Modifier.fillMaxSize()) {
                val g = DialGeometry(size.width, size.height, leftSide = false)
                dialFrame(theme, g, leftSide = false)
                val lit = g.sweep * fraction
                glowArc(theme, g, 0f, g.start + g.sweep - lit, lit, theme.accent, ticks = 10, majorEvery = 10, thickLit = true)
            }
            Column(
                Modifier
                    .align(Alignment.Center)
                    .offset(x = -mw * 0.12f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Volume", color = theme.textPrimary, fontSize = if (compact) 15.sp else 24.sp)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        if (volume.available) volume.percent.toString() else "--",
                        color = theme.textPrimary,
                        fontSize = (mh.value * 0.22f).coerceIn(30f, 84f).sp,
                        fontWeight = FontWeight.Medium,
                        lineHeight = (mh.value * 0.24f).coerceIn(32f, 88f).sp,
                    )
                    Text(
                        "%",
                        color = theme.textPrimary,
                        fontSize = if (compact) 16.sp else 30.sp,
                        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
                    )
                }
                Box(
                    Modifier
                        .width(mw * 0.4f)
                        .height(2.dp)
                        .background(Brush.horizontalGradient(listOf(Color.Transparent, theme.accent, Color.Transparent))),
                )
                Spacer(Modifier.height(if (compact) 6.dp else 16.dp))
                if (volume.available && !volume.fixed) {
                    val button = if (compact) 46.dp else 60.dp
                    Row(horizontalArrangement = Arrangement.spacedBy(if (compact) 18.dp else 34.dp)) {
                        RoundButton(R.drawable.ic_volume_down, "Volume down", button) { onStep(false) }
                        RoundButton(R.drawable.ic_volume_up, "Volume up", button) { onStep(true) }
                    }
                } else {
                    Text(
                        "Use the car's volume knob",
                        color = theme.textSecondary,
                        fontSize = if (compact) 12.sp else 15.sp,
                    )
                }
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
