package com.ananduep.sportlauncher.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
import com.ananduep.sportlauncher.gps.GpsStatus
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ananduep.sportlauncher.ui.theme.LocalAppTheme
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private const val START_ANGLE = 135f
private const val SWEEP = 270f

/**
 * Round speed gauge. [speed] is in the unit shown by [unitLabel]; null shows "--" (no GPS fix).
 * The arc animates for 300 ms when the value changes (at most once a second); nothing animates while
 * it is steady. [status] colours the GPS dot; [hint] is a small line under the caption, and [onClick]
 * (when not null) makes the whole gauge tappable, e.g. "Tap to allow location".
 */
@Composable
fun SpeedGauge(
    speed: Int?,
    modifier: Modifier = Modifier,
    maxKmh: Int = 180,
    unitLabel: String = "KM/H",
    caption: String = "GPS SPEED",
    status: GpsStatus = GpsStatus.Searching,
    hint: String? = null,
    onClick: (() -> Unit)? = null,
) {
    val theme = LocalAppTheme.current
    val speedKmh = speed
    val target = ((speedKmh ?: 0).coerceIn(0, maxKmh)).toFloat() / maxKmh
    val fraction by animateFloatAsState(targetValue = target, animationSpec = tween(300), label = "gauge")

    BoxWithConstraints(
        modifier = modifier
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
                contentDescription = if (speedKmh == null) "GPS speed unavailable" else "GPS speed $speedKmh $unitLabel"
            },
        contentAlignment = Alignment.Center,
    ) {
        val diameter = min(maxWidth.value, maxHeight.value).dp
        Box(Modifier.size(diameter).aspectRatio(1f), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val ringWidth = size.minDimension * 0.07f
                val inset = ringWidth / 2f + size.minDimension * 0.04f
                val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                val topLeft = Offset(inset, inset)
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = arcSize.width / 2f

                // Outer dark ring and face.
                drawCircle(theme.gaugeRing, radius = size.minDimension / 2f)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(theme.card, theme.background),
                        center = center,
                        radius = radius,
                    ),
                    radius = radius - ringWidth / 2f,
                )

                // Track.
                drawArc(
                    color = theme.gaugeTrack,
                    startAngle = START_ANGLE,
                    sweepAngle = SWEEP,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = ringWidth, cap = StrokeCap.Round),
                )
                // Value arc.
                if (fraction > 0.001f) {
                    drawArc(
                        color = theme.accent,
                        startAngle = START_ANGLE,
                        sweepAngle = SWEEP * fraction,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = ringWidth, cap = StrokeCap.Round),
                    )
                }

                // Tick marks every 10 km/h, longer every 30.
                val tickOuter = radius - ringWidth * 0.9f
                val steps = maxKmh / 10
                for (i in 0..steps) {
                    val major = (i * 10) % 30 == 0
                    val angle = Math.toRadians((START_ANGLE + SWEEP * i / steps).toDouble())
                    val len = if (major) ringWidth * 1.1f else ringWidth * 0.55f
                    val dir = Offset(cos(angle).toFloat(), sin(angle).toFloat())
                    val lit = i.toFloat() / steps <= fraction && fraction > 0.001f
                    drawLine(
                        color = if (lit) theme.accent else theme.gaugeTick,
                        start = center + dir * tickOuter,
                        end = center + dir * (tickOuter - len),
                        strokeWidth = if (major) 3.dp.toPx() else 1.5.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = speedKmh?.toString() ?: "--",
                    color = theme.textPrimary,
                    fontSize = (diameter.value * 0.24f).sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = (diameter.value * 0.26f).sp,
                )
                Text(
                    text = unitLabel,
                    color = theme.textSecondary,
                    fontSize = (diameter.value * 0.065f).coerceAtLeast(12f).sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 2.sp,
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = -(diameter * 0.07f)),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = caption,
                        color = theme.accent,
                        fontSize = (diameter.value * 0.05f).coerceAtLeast(11f).sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 2.sp,
                    )
                    Spacer(Modifier.width(8.dp))
                    val dot = when (status) {
                        GpsStatus.Fix -> GpsGreen
                        GpsStatus.Searching -> GpsGrey
                        GpsStatus.NoPermission -> theme.accent
                    }
                    Box(
                        Modifier
                            .size((diameter.value * 0.035f).coerceIn(8f, 14f).dp)
                            .clip(CircleShape)
                            .background(dot)
                            .semantics {
                                contentDescription = when (status) {
                                    GpsStatus.Fix -> "GPS fix"
                                    GpsStatus.Searching -> "Searching for GPS"
                                    GpsStatus.NoPermission -> "Location permission off"
                                }
                            },
                    )
                }
                if (hint != null) {
                    Text(
                        text = hint,
                        color = theme.textSecondary,
                        fontSize = (diameter.value * 0.04f).coerceAtLeast(11f).sp,
                    )
                }
            }
        }
    }
}

private val GpsGreen = androidx.compose.ui.graphics.Color(0xFF2ECC71)
private val GpsGrey = androidx.compose.ui.graphics.Color(0xFF7A7F87)
