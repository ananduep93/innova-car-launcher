package com.ananduep.sportlauncher.ui.home

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.text.format.DateFormat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.ananduep.sportlauncher.ui.theme.LocalAppTheme
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Top bar: wordmark + angled accent lines on the left, clock and date on the right.
 * [onClockLongPress] is null on screens where the clock should not open Settings.
 */
@Composable
fun TopBar(
    height: Dp,
    modifier: Modifier = Modifier,
    onClockLongPress: (() -> Unit)? = null,
) {
    val theme = LocalAppTheme.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = theme.wordmark,
            color = theme.textPrimary,
            fontSize = (height.value * 0.42f).coerceIn(28f, 46f).sp,
            fontWeight = FontWeight.Black,
            fontStyle = if (theme.wordmarkItalic) FontStyle.Italic else FontStyle.Normal,
            letterSpacing = 4.sp,
        )
        AccentLines(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(horizontal = 16.dp),
        )
        Clock(height = height, onLongPress = onClockLongPress)
    }
}

/** Thin red angled lines: three short slashes, then a long line that kinks upward. Static. */
@Composable
private fun AccentLines(modifier: Modifier) {
    val theme = LocalAppTheme.current
    Canvas(modifier) {
        val stroke = 2.dp.toPx()
        val midY = size.height * 0.55f
        val slash = size.height * 0.28f
        var x = 0f
        repeat(3) { i ->
            drawLine(
                color = theme.accent.copy(alpha = 1f - i * 0.25f),
                start = Offset(x + slash * 0.6f, midY - slash),
                end = Offset(x, midY + slash * 0.2f),
                strokeWidth = stroke * 1.6f,
                cap = StrokeCap.Round,
            )
            x += slash * 0.7f
        }
        val startX = x + 8.dp.toPx()
        val kinkX = size.width * 0.78f
        val path = Path().apply {
            moveTo(startX, midY)
            lineTo(kinkX, midY)
            lineTo(kinkX + size.height * 0.25f, midY - size.height * 0.25f)
            lineTo(size.width, midY - size.height * 0.25f)
        }
        drawPath(
            path = path,
            color = theme.accent,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke, cap = StrokeCap.Round),
        )
        drawLine(
            color = theme.accent.copy(alpha = 0.35f),
            start = Offset(startX, midY + 5.dp.toPx()),
            end = Offset(kinkX - 6.dp.toPx(), midY + 5.dp.toPx()),
            strokeWidth = 1.dp.toPx(),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Clock(height: Dp, onLongPress: (() -> Unit)?) {
    val theme = LocalAppTheme.current
    val context = LocalContext.current
    val (now, refreshKey) = rememberMinuteClock()
    val is24h = remember(refreshKey) { DateFormat.is24HourFormat(context) }
    val locale = Locale.getDefault()
    val timeFormat = remember(is24h, locale) { SimpleDateFormat(if (is24h) "HH:mm" else "h:mm", locale) }
    val amPmFormat = remember(locale) { SimpleDateFormat("a", locale) }
    val dateFormat = remember(locale) { SimpleDateFormat("EEE, MMM d, yyyy", locale) }
    val date = Date(now)

    val clickModifier = if (onLongPress != null) {
        Modifier.combinedClickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {},
            onLongClick = onLongPress,
            onLongClickLabel = "Open launcher settings",
        )
    } else Modifier

    Column(
        modifier = clickModifier.padding(start = 8.dp),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.Center,
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = timeFormat.format(date),
                color = theme.textPrimary,
                fontSize = (height.value * 0.5f).coerceIn(32f, 56f).sp,
                fontWeight = FontWeight.Bold,
                lineHeight = (height.value * 0.52f).coerceIn(34f, 58f).sp,
            )
            if (!is24h) {
                Text(
                    text = amPmFormat.format(date),
                    color = theme.textSecondary,
                    fontSize = 16.sp,
                    modifier = Modifier.padding(start = 6.dp, bottom = 8.dp),
                )
            }
        }
        Text(
            text = dateFormat.format(date),
            color = theme.textSecondary,
            fontSize = 16.sp,
        )
    }
}

/**
 * Current time, refreshed exactly on each minute boundary (one wake-up per minute, not per second).
 * Also refreshes on resume (the main-thread delay does not run while the unit sleeps) and when the
 * user or network changes the time or time zone. Returns (time, refreshKey).
 */
@Composable
private fun rememberMinuteClock(): Pair<Long, Int> {
    val context = LocalContext.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var refreshKey by remember { mutableIntStateOf(0) }

    LifecycleResumeEffect(Unit) {
        refreshKey++
        onPauseOrDispose { }
    }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) {
                refreshKey++
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_LOCALE_CHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Throwable) {
            }
        }
    }

    LaunchedEffect(refreshKey) {
        while (true) {
            now = System.currentTimeMillis()
            val untilNextMinute = 60_000L - (now % 60_000L)
            delay(untilNextMinute + 20L)
        }
    }
    return now to refreshKey
}

