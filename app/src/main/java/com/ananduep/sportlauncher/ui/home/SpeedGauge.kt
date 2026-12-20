package com.ananduep.sportlauncher.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ananduep.sportlauncher.R
import com.ananduep.sportlauncher.gps.GpsStatus
import com.ananduep.sportlauncher.ui.theme.LocalAppTheme
import kotlin.math.min

private const val START_ANGLE = 150f
private const val SWEEP = 240f
private const val SEGMENTS = 26

/**
 * Segmented speed gauge with a GPS status line under it. [speed] is in the unit shown by
 * [unitLabel]; null shows "--" (no fix, or the last fix is older than 5 s). The lit segments animate
 * for 300 ms when the value changes (at most once a second); nothing animates while it is steady.
 * [status] colours the GPS pin (green fix, grey searching, red permission off); [hint] replaces the
 * status text, and [onClick] (when not null) makes the whole gauge tappable. [warning] (above the
 * speed warning set in Settings) turns the number, the lit segments and the status line amber.
 */
@Composable
fun SpeedGauge(
    speed: Int?,
    modifier: Modifier = Modifier,
    maxKmh: Int = 180,
    unitLabel: String = "km/h",
    status: GpsStatus = GpsStatus.Searching,
    hint: String? = null,
    onClick: (() -> Unit)? = null,
    compact: Boolean = false,
    warning: Boolean = false,
) {
    val theme = LocalAppTheme.current
    val target = ((speed ?: 0).coerceIn(0, maxKmh)).toFloat() / maxKmh
    val fraction by animateFloatAsState(targetValue = target, animationSpec = tween(300), label = "gauge")

    Column(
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
                contentDescription = if (speed == null) "GPS speed unavailable" else "GPS speed $speed $unitLabel"
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BoxWithConstraints(
            Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            // The arc is open at the bottom, so the dial may be a little taller than the space.
            val diameter = min(maxWidth.value * 0.98f, maxHeight.value * 1.22f).dp
            Box(
                Modifier
                    .size(diameter)
                    .offset(y = diameter * 0.07f),
                contentAlignment = Alignment.Center,
            ) {
                val lowColor = lerp(theme.accentDim, theme.accent, 0.55f)
                Canvas(Modifier.fillMaxSize()) {
                    val ring = size.minDimension * 0.11f
                    val inset = ring / 2f + 2.dp.toPx()
                    val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                    val topLeft = Offset(inset, inset)
                    val seg = SWEEP / SEGMENTS
                    val gap = 2.2f
                    val lit = fraction * SEGMENTS
                    for (i in 0 until SEGMENTS) {
                        val t = i / (SEGMENTS - 1f)
                        val on = if (warning) WarnAmber else lerp(lowColor, theme.accent, t)
                        val amount = (lit - i).coerceIn(0f, 1f)
                        drawArc(
                            color = if (amount <= 0f) theme.gaugeTrack else lerp(theme.gaugeTrack, on, amount),
                            startAngle = START_ANGLE + i * seg + gap / 2f,
                            sweepAngle = seg - gap,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = ring, cap = StrokeCap.Butt),
                        )
                    }
                    // Thin inner line for depth.
                    val innerInset = inset + ring * 0.85f
                    drawArc(
                        color = theme.gaugeTrack,
                        startAngle = START_ANGLE,
                        sweepAngle = SWEEP,
                        useCenter = false,
                        topLeft = Offset(innerInset, innerInset),
                        size = Size(size.width - innerInset * 2, size.height - innerInset * 2),
                        style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = speed?.toString() ?: "--",
                        color = if (warning) WarnAmber else theme.textPrimary,
                        fontSize = (diameter.value * 0.3f).sp,
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                        lineHeight = (diameter.value * 0.32f).sp,
                    )
                    Text(
                        text = unitLabel,
                        color = theme.textPrimary,
                        fontSize = (diameter.value * 0.085f).coerceAtLeast(13f).sp,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
        GpsStatusLine(
            status = status,
            hint = hint,
            iconSize = if (compact) 20.dp else 26.dp,
            compact = compact,
            warning = warning,
        )
    }
}

@Composable
private fun GpsStatusLine(status: GpsStatus, hint: String?, iconSize: Dp, compact: Boolean, warning: Boolean) {
    val theme = LocalAppTheme.current
    val pin = when (status) {
        GpsStatus.Fix -> GpsGreen
        GpsStatus.Searching -> GpsGrey
        GpsStatus.NoPermission -> theme.accent
        GpsStatus.NoGps -> GpsGrey
    }
    val text = hint ?: when (status) {
        GpsStatus.Fix -> "GPS Ready"
        GpsStatus.Searching -> "Searching GPS"
        GpsStatus.NoPermission -> "Location off"
        GpsStatus.NoGps -> "No GPS on this unit"
    }
    Row(
        Modifier.padding(top = if (compact) 2.dp else 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            painterResource(R.drawable.ic_satellite),
            contentDescription = null,
            tint = theme.textPrimary,
            modifier = Modifier.size(iconSize),
        )
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier
                .width(1.dp)
                .height(iconSize)
                .background(theme.textSecondary.copy(alpha = 0.5f)),
        )
        Spacer(Modifier.width(10.dp))
        Icon(
            painterResource(R.drawable.ic_pin),
            contentDescription = when (status) {
                GpsStatus.Fix -> "GPS fix"
                GpsStatus.Searching -> "Searching for GPS"
                GpsStatus.NoPermission -> "Location permission off"
                GpsStatus.NoGps -> "No GPS on this unit"
            },
            tint = pin,
            modifier = Modifier.size(iconSize * 0.85f),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text,
            color = if (warning) WarnAmber else theme.textPrimary,
            fontSize = if (compact) 14.sp else 17.sp,
            fontWeight = if (warning) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private val GpsGreen = Color(0xFF2ECC71)
private val GpsGrey = Color(0xFF7A7F87)

/** Speed warning colour: amber, so it reads as a caution on both the red and the black theme. */
private val WarnAmber = Color(0xFFFFB020)
