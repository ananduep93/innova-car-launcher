package com.ananduep.sportlauncher.ui.home

import android.text.format.DateFormat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ananduep.sportlauncher.ui.theme.LocalAppTheme
import com.ananduep.sportlauncher.weather.WeatherKind
import com.ananduep.sportlauncher.weather.WeatherProblem
import com.ananduep.sportlauncher.weather.WeatherState
import com.ananduep.sportlauncher.weather.weatherKind
import com.ananduep.sportlauncher.weather.weatherLabel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Middle of the home screen: big clock with AM/PM, the date, a glowing line, then the weather.
 * Long-press the clock for Settings; a small dot by it means an update is available.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeCenter(
    weather: WeatherState,
    onWeatherClick: () -> Unit,
    onClockLongPress: () -> Unit,
    updateBadge: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val theme = LocalAppTheme.current
    val context = LocalContext.current
    val (now, refreshKey) = rememberMinuteClock()
    val is24h = remember(refreshKey) { DateFormat.is24HourFormat(context) }
    val locale = Locale.getDefault()
    val timeFormat = remember(is24h, locale) { SimpleDateFormat(if (is24h) "HH:mm" else "h:mm", locale) }
    val amPmFormat = remember(locale) { SimpleDateFormat("a", locale) }
    val dateFormat = remember(locale) { SimpleDateFormat("EEEE, d MMMM", locale) }
    val date = Date(now)

    BoxWithConstraints(modifier) {
        // Fits the height and the width, so the time never wraps onto two lines on narrow screens.
        val clockSize = minOf(maxHeight.value * 0.33f, maxWidth.value * 0.29f).coerceIn(32f, 140f)
        val mw = maxWidth
        val mh = maxHeight
        Column(
            Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.combinedClickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                    onLongClick = onClockLongPress,
                    onLongClickLabel = "Open launcher settings",
                ),
            ) {
                Text(
                    timeFormat.format(date),
                    color = theme.textPrimary,
                    fontSize = clockSize.sp,
                    fontWeight = FontWeight.Normal,
                    lineHeight = (clockSize * 1.05f).sp,
                    maxLines = 1,
                    softWrap = false,
                )
                if (!is24h) {
                    Text(
                        amPmFormat.format(date).uppercase(locale),
                        color = theme.textPrimary,
                        fontSize = (clockSize * 0.22f).sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(start = 8.dp, bottom = (clockSize * 0.16f).dp),
                    )
                }
                if (updateBadge) {
                    Box(
                        Modifier
                            .align(Alignment.Top)
                            .padding(start = 6.dp, top = 10.dp)
                            .size(12.dp)
                            .background(theme.accent, CircleShape)
                            .semantics { contentDescription = "Update available. Long-press the clock" },
                    )
                }
            }
            Text(
                dateFormat.format(date),
                color = theme.textPrimary,
                fontSize = if (compact) 15.sp else 24.sp,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(if (compact) 8.dp else 16.dp))
            Box(
                Modifier
                    .width(mw * 0.85f)
                    .height(2.dp)
                    .background(Brush.horizontalGradient(listOf(Color.Transparent, theme.accent, Color.Transparent))),
            )
            Spacer(Modifier.height(if (compact) 8.dp else 18.dp))
            WeatherRow(weather, onWeatherClick, iconSize = if (compact) 48.dp else (mh * 0.24f).coerceIn(64.dp, 120.dp), compact = compact)
        }
    }
}

@Composable
private fun WeatherRow(weather: WeatherState, onClick: () -> Unit, iconSize: Dp, compact: Boolean) {
    val theme = LocalAppTheme.current
    val code = weather.code
    Row(
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClickLabel = "Refresh the weather",
            onClick = onClick,
        ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (weather.hasData && code != null) {
            WeatherIcon(weatherKind(code), weather.isDay, Modifier.size(iconSize))
            Spacer(Modifier.width(16.dp))
            Column {
                Text(
                    "${weather.tempC}°C",
                    color = theme.textPrimary,
                    fontSize = if (compact) 26.sp else 46.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = if (compact) 28.sp else 48.sp,
                )
                Text(
                    weatherLabel(code),
                    color = theme.textPrimary,
                    fontSize = if (compact) 14.sp else 22.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            WeatherIcon(WeatherKind.PartlyCloudy, true, Modifier.size(iconSize * 0.8f), dim = true)
            Spacer(Modifier.width(12.dp))
            Text(
                when {
                    weather.loading -> "Getting the weather…"
                    weather.problem == WeatherProblem.NoPermission -> "Allow location for weather"
                    weather.problem == WeatherProblem.NoLocation -> "Weather: waiting for GPS"
                    weather.problem == WeatherProblem.Offline -> "Weather: no internet. Tap to retry"
                    else -> "Weather"
                },
                color = theme.textSecondary,
                fontSize = if (compact) 13.sp else 18.sp,
            )
        }
    }
}

/** Original weather pictures, drawn with shapes: sun or moon, clouds, rain, snow, lightning, fog. */
@Composable
fun WeatherIcon(kind: WeatherKind, isDay: Boolean, modifier: Modifier = Modifier, dim: Boolean = false) {
    val alpha = if (dim) 0.45f else 1f
    Canvas(modifier) {
        val s = size.minDimension
        when (kind) {
            WeatherKind.Clear -> sunOrMoon(isDay, Offset(s * 0.5f, s * 0.5f), s * 0.24f, alpha)
            WeatherKind.PartlyCloudy -> {
                sunOrMoon(isDay, Offset(s * 0.38f, s * 0.36f), s * 0.2f, alpha)
                cloud(Offset(s * 0.56f, s * 0.62f), s * 0.8f, alpha)
            }
            WeatherKind.Cloudy -> {
                cloud(Offset(s * 0.42f, s * 0.48f), s * 0.62f, alpha * 0.7f)
                cloud(Offset(s * 0.56f, s * 0.6f), s * 0.8f, alpha)
            }
            WeatherKind.Fog -> {
                cloud(Offset(s * 0.5f, s * 0.42f), s * 0.75f, alpha)
                for (i in 0..2) {
                    val y = s * (0.72f + i * 0.09f)
                    drawLine(FogGrey.copy(alpha = alpha), Offset(s * 0.18f, y), Offset(s * 0.82f, y), s * 0.04f, cap = StrokeCap.Round)
                }
            }
            WeatherKind.Rain -> {
                cloud(Offset(s * 0.5f, s * 0.4f), s * 0.8f, alpha)
                for (i in 0..2) {
                    val x = s * (0.34f + i * 0.16f)
                    drawLine(RainBlue.copy(alpha = alpha), Offset(x, s * 0.68f), Offset(x - s * 0.05f, s * 0.86f), s * 0.045f, cap = StrokeCap.Round)
                }
            }
            WeatherKind.Snow -> {
                cloud(Offset(s * 0.5f, s * 0.4f), s * 0.8f, alpha)
                for (i in 0..2) drawCircle(Color.White.copy(alpha = alpha), s * 0.04f, Offset(s * (0.34f + i * 0.16f), s * (0.76f + (i % 2) * 0.08f)))
            }
            WeatherKind.Thunder -> {
                cloud(Offset(s * 0.5f, s * 0.38f), s * 0.8f, alpha)
                val bolt = androidx.compose.ui.graphics.Path().apply {
                    moveTo(s * 0.52f, s * 0.58f)
                    lineTo(s * 0.4f, s * 0.78f)
                    lineTo(s * 0.5f, s * 0.78f)
                    lineTo(s * 0.44f, s * 0.95f)
                    lineTo(s * 0.62f, s * 0.7f)
                    lineTo(s * 0.52f, s * 0.7f)
                    close()
                }
                drawPath(bolt, SunYellow.copy(alpha = alpha))
            }
        }
    }
}

private fun DrawScope.sunOrMoon(isDay: Boolean, c: Offset, r: Float, alpha: Float) {
    if (isDay) {
        drawCircle(SunYellow.copy(alpha = 0.25f * alpha), r * 1.45f, c)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE680), SunYellow), c, r), r, c, alpha = alpha)
    } else {
        drawCircle(MoonGrey.copy(alpha = alpha), r, c)
        drawCircle(Color.Black, r * 0.85f, Offset(c.x + r * 0.45f, c.y - r * 0.25f))
    }
}

/** A cloud of four circles on a flat base, [width] wide, centred at [c]. */
private fun DrawScope.cloud(c: Offset, width: Float, alpha: Float) {
    val r = width * 0.2f
    val shade = Color(0xFFCFD8E6).copy(alpha = alpha)
    val white = Color.White.copy(alpha = alpha)
    drawCircle(shade, r * 1.05f, Offset(c.x - width * 0.22f, c.y + r * 0.2f))
    drawCircle(white, r * 1.35f, Offset(c.x - width * 0.02f, c.y - r * 0.3f))
    drawCircle(white, r * 1.1f, Offset(c.x + width * 0.22f, c.y + r * 0.1f))
    drawRoundRect(
        white,
        topLeft = Offset(c.x - width * 0.4f, c.y),
        size = Size(width * 0.8f, r * 1.2f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(r * 0.6f),
    )
}

private val SunYellow = Color(0xFFFFC233)
private val MoonGrey = Color(0xFFE6E9F0)
private val RainBlue = Color(0xFF5AB0FF)
private val FogGrey = Color(0xFFAAB3C2)
