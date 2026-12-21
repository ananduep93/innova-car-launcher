package com.ananduep.sportlauncher.ui.home

import com.ananduep.sportlauncher.data.LocalTopBarLogo

import androidx.compose.ui.graphics.FilterQuality

import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.text.format.DateFormat
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import com.ananduep.sportlauncher.R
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
 * Top bar: wordmark on the left, "Home" in the centre with a red underline, then Bluetooth and Wi-Fi
 * status and the clock on the right. [onClockLongPress] is null on screens where it should not open
 * Settings. [centerLabel] null hides the centre label (sub-screens show their own title).
 */
@Composable
fun TopBar(
    height: Dp,
    modifier: Modifier = Modifier,
    onClockLongPress: (() -> Unit)? = null,
    centerLabel: String? = "Home",
    updateBadge: Boolean = false,
    onStockHome: (() -> Unit)? = null,
    /** False on the home screen, which shows its own big clock in the middle. */
    showClock: Boolean = true,
    /**
     * False on the home screen (design picture): a small mark, a divider and the small Car home button
     * instead of the big wordmark.
     */
    showWordmark: Boolean = true,
) {
    val theme = LocalAppTheme.current
    val status = rememberConnectivity()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
    ) {
        TopBarAccents(Modifier.matchParentSize())
        // Keep the mark and the clock clear of the glowing frame line, which bends up at both ends
        // and is raised on the right.
        Row(
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 20.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showWordmark) {
                Text(
                    text = theme.wordmark,
                    color = theme.accent,
                    fontSize = (height.value * 0.46f).coerceIn(24f, 40f).sp,
                    fontWeight = FontWeight.Black,
                    fontStyle = if (theme.wordmarkItalic) FontStyle.Italic else FontStyle.Normal,
                    letterSpacing = 3.sp,
                )
                if (theme.showAccentLines) {
                    SlashMarks(Modifier.padding(start = 10.dp).height(height * 0.42f).width(height * 0.55f))
                }
            }
            // The Toyota emblem, or another picture the owner picked in Settings.
            val logo = if (showWordmark) null else (LocalTopBarLogo.current ?: ImageBitmap.imageResource(R.drawable.toyota_logo))
            if (logo != null) {
                val logoHeight = (height * 0.62f).coerceIn(28.dp, 56.dp)
                Image(
                    logo,
                    contentDescription = "Logo",
                    filterQuality = FilterQuality.High,
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .height(logoHeight)
                        .width(logoHeight * (logo.width.toFloat() / logo.height.coerceAtLeast(1))),
                )
            }
            if (onStockHome != null) {
                if (showWordmark || logo != null) {
                    Spacer(Modifier.width(14.dp))
                    Box(
                        Modifier
                            .width(1.dp)
                            .height(height * 0.45f)
                            .background(theme.textSecondary.copy(alpha = 0.5f)),
                    )
                    Spacer(Modifier.width(14.dp))
                }
                StockHomeButton(height = height, onClick = onStockHome)
            }
        }
        if (centerLabel != null) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(height * 0.12f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painterResource(R.drawable.ic_tile_home),
                        contentDescription = null,
                        tint = theme.textPrimary,
                        modifier = Modifier.size((height.value * 0.4f).coerceIn(22f, 34f).dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        centerLabel,
                        color = theme.textPrimary,
                        fontSize = (height.value * 0.3f).coerceIn(18f, 26f).sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
                Spacer(Modifier.height(height * 0.1f))
                Box(
                    Modifier
                        .width(height * 1.2f)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(theme.accent),
                )
            }
        }
        Row(
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 36.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val iconSize = (height.value * 0.36f).coerceIn(20f, 30f).dp
            if (!showClock && (status.bluetooth || status.wifi)) {
                Box(
                    Modifier
                        .width(1.dp)
                        .height(height * 0.45f)
                        .background(theme.textSecondary.copy(alpha = 0.5f)),
                )
                Spacer(Modifier.width(18.dp))
            }
            if (status.bluetooth) {
                Icon(
                    painterResource(R.drawable.ic_tile_bluetooth),
                    contentDescription = "Bluetooth on",
                    tint = theme.textPrimary,
                    modifier = Modifier.size(iconSize),
                )
                Spacer(Modifier.width(14.dp))
            }
            if (status.wifi) {
                Icon(
                    painterResource(R.drawable.ic_wifi),
                    contentDescription = "Wi-Fi connected",
                    tint = theme.textPrimary,
                    modifier = Modifier.size(iconSize),
                )
                Spacer(Modifier.width(14.dp))
            }
            if (showClock && (status.bluetooth || status.wifi)) {
                Box(
                    Modifier
                        .width(1.dp)
                        .height(height * 0.45f)
                        .background(theme.textSecondary.copy(alpha = 0.5f)),
                )
                Spacer(Modifier.width(14.dp))
            }
            if (showClock) Clock(height = height, onLongPress = onClockLongPress, updateBadge = updateBadge)
        }
    }
}

/** Small "Home" pill: opens the car's original home screen (see HomeRole.openStockHome). */
@Composable
private fun StockHomeButton(height: Dp, onClick: () -> Unit) {
    val theme = LocalAppTheme.current
    PressableSurface(
        shape = RoundedCornerShape(50),
        onClick = onClick,
        label = "Open the car's original home screen",
        modifier = Modifier.height(48.dp),
        borderColor = Color.Transparent,
    ) {
        Row(
            Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painterResource(R.drawable.ic_tile_home),
                contentDescription = null,
                tint = theme.accent,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                "Home",
                color = theme.textPrimary,
                fontSize = 15.sp,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.sp,
            )
        }
    }
}

/** Three short angled red slashes after the wordmark. Static. */
@Composable
private fun SlashMarks(modifier: Modifier) {
    val theme = LocalAppTheme.current
    Canvas(modifier) {
        val stroke = 3.dp.toPx()
        val step = size.width / 3.2f
        repeat(3) { i ->
            val x = i * step
            drawLine(
                color = theme.accent.copy(alpha = 1f - i * 0.28f),
                start = Offset(x + size.height * 0.45f, 0f),
                end = Offset(x, size.height),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        }
    }
}

/** Thin red line along the bottom of the bar that rises in a diagonal near the right. Static. */
@Composable
private fun TopBarAccents(modifier: Modifier) {
    val theme = LocalAppTheme.current
    if (!theme.showAccentLines) {
        FrameLine(modifier)
        return
    }
    Canvas(modifier) {
        val y = size.height - 1.dp.toPx()
        drawLine(
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, theme.accent.copy(alpha = 0.35f), Color.Transparent),
            ),
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 1.dp.toPx(),
        )
        val x0 = size.width * 0.70f
        val path = Path().apply {
            moveTo(x0, size.height)
            lineTo(x0 + size.height * 0.9f, 0f)
        }
        drawPath(
            path,
            brush = Brush.verticalGradient(listOf(theme.accent.copy(alpha = 0.05f), theme.accent.copy(alpha = 0.7f))),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
        )
    }
}

/**
 * Blue glow and Classic: a glowing frame line along the bottom of the bar that bends up at both ends,
 * as in the design picture. Drawn once.
 */
@Composable
private fun FrameLine(modifier: Modifier) {
    val theme = LocalAppTheme.current
    Canvas(modifier) {
        val w = size.width
        val y = size.height - 2.dp.toPx()
        val bend = 28.dp.toPx()
        val path = Path().apply {
            moveTo(0f, size.height * 0.35f)
            quadraticTo(bend * 0.3f, y, bend * 1.6f, y)
            lineTo(w * 0.68f, y)
            lineTo(w * 0.7f + bend * 0.4f, y - 8.dp.toPx())
            lineTo(w - bend * 1.6f, y - 8.dp.toPx())
            quadraticTo(w - bend * 0.3f, y - 8.dp.toPx(), w, size.height * 0.3f)
        }
        val brush = Brush.horizontalGradient(
            listOf(theme.accent.copy(alpha = 0.35f), theme.accent, theme.accent, theme.accent.copy(alpha = 0.35f)),
        )
        if (theme.glowAlpha > 0f) {
            drawPath(
                path, brush, alpha = 0.22f * theme.glowAlpha,
                style = androidx.compose.ui.graphics.drawscope.Stroke(10.dp.toPx(), cap = StrokeCap.Round),
            )
        }
        drawPath(path, brush, style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx(), cap = StrokeCap.Round))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Clock(height: Dp, onLongPress: (() -> Unit)?, updateBadge: Boolean = false) {
    val theme = LocalAppTheme.current
    val context = LocalContext.current
    val (now, refreshKey) = rememberMinuteClock()
    val is24h = remember(refreshKey) { DateFormat.is24HourFormat(context) }
    val locale = Locale.getDefault()
    val timeFormat = remember(is24h, locale) { SimpleDateFormat(if (is24h) "HH:mm" else "h:mm", locale) }
    val amPmFormat = remember(locale) { SimpleDateFormat("a", locale) }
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

    Row(modifier = clickModifier.padding(start = 4.dp), verticalAlignment = Alignment.Bottom) {
        Text(
            text = timeFormat.format(date),
            color = theme.textPrimary,
            fontSize = (height.value * 0.46f).coerceIn(22f, 40f).sp,
            fontWeight = FontWeight.Bold,
            lineHeight = (height.value * 0.52f).coerceIn(28f, 46f).sp,
        )
        if (!is24h) {
            Text(
                text = amPmFormat.format(date).uppercase(locale),
                color = theme.textPrimary,
                fontSize = (height.value * 0.24f).coerceIn(14f, 20f).sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 6.dp, bottom = 4.dp),
            )
        }
        if (updateBadge) {
            // Small static dot: an update is available. Long-press the clock, then Updates in Settings.
            Box(
                Modifier
                    .align(Alignment.Top)
                    .padding(start = 6.dp, top = 6.dp)
                    .size(10.dp)
                    .background(theme.accent, CircleShape)
                    .semantics { contentDescription = "Update available" },
            )
        }
    }
}

data class Connectivity(val wifi: Boolean = false, val bluetooth: Boolean = false)

/**
 * Wi-Fi from ConnectivityManager (callback, no polling) and Bluetooth on/off from the adapter,
 * re-read on resume. Both use install-time permissions only; anything refused just hides the icon.
 */
@Composable
private fun rememberConnectivity(): Connectivity {
    val context = LocalContext.current
    var wifi by remember { mutableStateOf(false) }
    var bt by remember { mutableStateOf(false) }

    fun readBluetooth() {
        bt = try {
            context.getSystemService(BluetoothManager::class.java)?.adapter?.isEnabled == true
        } catch (_: Throwable) {
            false
        }
    }

    LifecycleResumeEffect(Unit) {
        readBluetooth()
        onPauseOrDispose { }
    }

    DisposableEffect(context) {
        val cm = context.getSystemService(ConnectivityManager::class.java)
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                wifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
            }

            override fun onLost(network: Network) {
                wifi = false
            }
        }
        val registered = try {
            cm?.registerDefaultNetworkCallback(callback)
            cm != null
        } catch (_: Throwable) {
            false
        }
        val btReceiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) = readBluetooth()
        }
        try {
            ContextCompat.registerReceiver(
                context,
                btReceiver,
                IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED),
                ContextCompat.RECEIVER_EXPORTED,
            )
        } catch (_: Throwable) {
        }
        onDispose {
            if (registered) {
                try {
                    cm?.unregisterNetworkCallback(callback)
                } catch (_: Throwable) {
                }
            }
            try {
                context.unregisterReceiver(btReceiver)
            } catch (_: Throwable) {
            }
        }
    }
    return Connectivity(wifi = wifi, bluetooth = bt)
}

/**
 * Current time, refreshed exactly on each minute boundary (one wake-up per minute, not per second).
 * Also refreshes on resume (the main-thread delay does not run while the unit sleeps) and when the
 * user or network changes the time or time zone. Returns (time, refreshKey).
 */
@Composable
internal fun rememberMinuteClock(): Pair<Long, Int> {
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

