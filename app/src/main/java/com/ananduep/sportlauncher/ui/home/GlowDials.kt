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

private fun DrawScope.pointOn(cx: Float, cy: Float, radius: Float, degrees: Float): Offset {
    val rad = Math.toRadians(degrees.toDouble())
    return Offset(cx + radius * cos(rad).toFloat(), cy + radius * sin(rad).toFloat())
}

/** Arc track, its lit part with a glow, and tick marks. Angles in degrees, 0 = 3 o'clock, clockwise. */
private fun DrawScope.glowArc(
    theme: AppTheme,
    cx: Float,
    cy: Float,
    radius: Float,
    start: Float,
    sweep: Float,
    litStart: Float,
    litSweep: Float,
    litColor: Color,
    ticks: Int,
    majorEvery: Int,
) {
    val topLeft = Offset(cx - radius, cy - radius)
    val size = Size(radius * 2, radius * 2)
    val ring = 5.dp.toPx()
    drawArc(theme.gaugeTrack, start, sweep, false, topLeft, size, style = Stroke(ring, cap = StrokeCap.Round))
    if (litSweep > 0.5f) {
        if (theme.glowAlpha > 0f) {
            drawArc(
                litColor.copy(alpha = 0.22f * theme.glowAlpha + 0.05f),
                litStart, litSweep, false, topLeft, size,
                style = Stroke(ring * 4f, cap = StrokeCap.Round),
            )
        }
        drawArc(litColor, litStart, litSweep, false, topLeft, size, style = Stroke(ring, cap = StrokeCap.Round))
    }
    for (i in 0..ticks) {
        val a = start + sweep * i / ticks
        val major = i % majorEvery == 0
        val inner = radius - (if (major) 22.dp else 12.dp).toPx()
        val outer = radius - 7.dp.toPx()
        drawLine(
            if (major) theme.textPrimary else theme.gaugeTick,
            pointOn(cx, cy, inner, a),
            pointOn(cx, cy, outer, a),
            strokeWidth = (if (major) 2.5.dp else 1.5.dp).toPx(),
            cap = StrokeCap.Round,
        )
    }
}

/**
 * The open curved frame around a dial, as in the design picture: a glowing half-circle on the outer
 * side, a top edge that runs in and slopes down at its end, and a straight bottom edge.
 * [leftSide] true for the speed dial (curve on the left), false for the volume dial (mirrored).
 */
private fun DrawScope.dialFrame(theme: AppTheme, cx: Float, cy: Float, radius: Float, leftSide: Boolean) {
    val w = size.width
    val top = cy - radius
    val bottom = cy + radius
    val slope = radius * 0.32f
    val path = androidx.compose.ui.graphics.Path().apply {
        if (leftSide) {
            moveTo(w * 0.97f, bottom)
            lineTo(cx, bottom)
            arcTo(androidx.compose.ui.geometry.Rect(cx - radius, top, cx + radius, bottom), 90f, 180f, false)
            lineTo(w * 0.80f, top)
            lineTo(w * 0.80f + slope * 0.55f, top + slope * 0.55f)
        } else {
            moveTo(w * 0.03f, bottom)
            lineTo(cx, bottom)
            arcTo(androidx.compose.ui.geometry.Rect(cx - radius, top, cx + radius, bottom), 90f, -180f, false)
            lineTo(w * 0.20f, top)
            lineTo(w * 0.20f - slope * 0.55f, top + slope * 0.55f)
        }
    }
    val brush = Brush.horizontalGradient(
        if (leftSide) listOf(theme.accent, theme.accent, theme.accent.copy(alpha = 0.25f))
        else listOf(theme.accent.copy(alpha = 0.25f), theme.accent, theme.accent),
    )
    if (theme.glowAlpha > 0f) {
        drawPath(path, brush, alpha = 0.12f * theme.glowAlpha, style = Stroke(22.dp.toPx(), cap = StrokeCap.Round))
        drawPath(path, brush, alpha = 0.25f * theme.glowAlpha, style = Stroke(9.dp.toPx(), cap = StrokeCap.Round))
    }
    drawPath(path, brush, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
}

private fun DrawScope.labelAt(measurer: TextMeasurer, text: String, center: Offset, style: TextStyle) {
    val layout = measurer.measure(text, style)
    drawText(layout, topLeft = Offset(center.x - layout.size.width / 2f, center.y - layout.size.height / 2f))
}

/**
 * Speed panel (left): an arc up the left side with ticks and numbers 0..[maxValue], the speed in
 * big digits. [speed] null shows "--". Above the speed warning ([warning]) the arc and digits turn
 * amber. [hint] replaces the GPS line; [onClick] makes the panel tappable (location prompts).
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
            val w = constraints.maxWidth.toFloat()
            val h = constraints.maxHeight.toFloat()
            val mw = maxWidth
            val mh = maxHeight
            val labelSize = if (compact) 13.sp else 18.sp
            Canvas(Modifier.fillMaxSize()) {
                val frame = min(h * 0.47f, w * 0.6f)
                val r = frame - 20.dp.toPx()
                val cx = frame + 12.dp.toPx()
                val cy = h * 0.5f
                dialFrame(theme, cx, cy, frame, leftSide = true)
                val start = 105f
                val sweep = 165f
                glowArc(theme, cx, cy, r, start, sweep, start, sweep * fraction, color, ticks = 40, majorEvery = 8)
                val style = TextStyle(color = theme.textPrimary, fontSize = labelSize, fontWeight = FontWeight.Medium)
                for (i in 0..5) {
                    val a = start + sweep * i / 5f
                    labelAt(measurer, (maxValue * i / 5).toString(), pointOn(cx, cy, r - 44.dp.toPx(), a), style)
                }
            }
            Column(
                Modifier
                    .align(Alignment.Center)
                    .offset(x = mw * 0.12f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    speed?.toString() ?: "--",
                    color = if (warning) WarnAmber else theme.textPrimary,
                    fontSize = (mh.value * 0.26f).coerceIn(34f, 96f).sp,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                    lineHeight = (mh.value * 0.28f).coerceIn(36f, 100f).sp,
                )
                Box(
                    Modifier
                        .width(mw * 0.3f)
                        .height(2.dp)
                        .background(Brush.horizontalGradient(listOf(Color.Transparent, color, Color.Transparent))),
                )
                Text(
                    unitLabel,
                    color = theme.textPrimary,
                    fontSize = if (compact) 14.sp else 20.sp,
                    fontStyle = FontStyle.Italic,
                    modifier = Modifier.padding(top = 4.dp),
                )
                val line = hint ?: when (status) {
                    GpsStatus.Fix -> null
                    GpsStatus.Searching -> "Searching GPS"
                    GpsStatus.NoPermission -> "Location off"
                    GpsStatus.NoGps -> "No GPS on this unit"
                }
                if (line != null) {
                    Text(
                        line,
                        color = if (warning) WarnAmber else theme.textSecondary,
                        fontSize = if (compact) 12.sp else 15.sp,
                        fontWeight = if (warning) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp).width(mw * 0.42f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            }
        }
    }
}

/**
 * Volume panel (right): the car's media volume as a percentage and an arc up the right side that
 * fills from the bottom, with − and + buttons. When the unit doesn't let apps change the volume,
 * the buttons are replaced by a hint to use the car's own knob.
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
            val w = constraints.maxWidth.toFloat()
            val h = constraints.maxHeight.toFloat()
            val mw = maxWidth
            val mh = maxHeight
            Canvas(Modifier.fillMaxSize()) {
                val frame = min(h * 0.47f, w * 0.6f)
                val r = frame - 20.dp.toPx()
                val cx = w - frame - 12.dp.toPx()
                val cy = h * 0.5f
                dialFrame(theme, cx, cy, frame, leftSide = false)
                val start = 270f
                val sweep = 165f
                val lit = sweep * fraction
                glowArc(theme, cx, cy, r, start, sweep, start + sweep - lit, lit, theme.accent, ticks = 10, majorEvery = 5)
            }
            Column(
                Modifier
                    .align(Alignment.Center)
                    .offset(x = -mw * 0.12f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Volume", color = theme.textPrimary, fontSize = if (compact) 15.sp else 22.sp)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        if (volume.available) volume.percent.toString() else "--",
                        color = theme.textPrimary,
                        fontSize = (mh.value * 0.2f).coerceIn(30f, 76f).sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = (mh.value * 0.22f).coerceIn(32f, 80f).sp,
                    )
                    Text(
                        "%",
                        color = theme.textPrimary,
                        fontSize = if (compact) 16.sp else 26.sp,
                        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
                    )
                }
                Box(
                    Modifier
                        .width(mw * 0.34f)
                        .height(2.dp)
                        .background(Brush.horizontalGradient(listOf(Color.Transparent, theme.accent, Color.Transparent))),
                )
                Spacer(Modifier.height(if (compact) 6.dp else 14.dp))
                if (volume.available && !volume.fixed) {
                    val button = if (compact) 48.dp else 64.dp
                    Row(horizontalArrangement = Arrangement.spacedBy(if (compact) 18.dp else 30.dp)) {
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
