package com.ananduep.sportlauncher.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
 * Round speed gauge. [speedKmh] null shows "--" (no GPS fix). Phase 1 passes 0.
 * The arc animates briefly when the value changes; nothing animates while it is steady.
 */
@Composable
fun SpeedGauge(
    speedKmh: Int?,
    modifier: Modifier = Modifier,
    maxKmh: Int = 180,
    unitLabel: String = "KM/H",
    caption: String = "GPS SPEED",
) {
    val theme = LocalAppTheme.current
    val target = ((speedKmh ?: 0).coerceIn(0, maxKmh)).toFloat() / maxKmh
    val fraction by animateFloatAsState(targetValue = target, animationSpec = tween(600), label = "gauge")

    BoxWithConstraints(
        modifier = modifier.semantics {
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
            Text(
                text = caption,
                color = theme.accent,
                fontSize = (diameter.value * 0.05f).coerceAtLeast(11f).sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 2.sp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = -(diameter * 0.1f)),
            )
        }
    }
}
