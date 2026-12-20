package com.ananduep.sportlauncher.ui.media

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ananduep.sportlauncher.R
import com.ananduep.sportlauncher.audio.VolumeState
import com.ananduep.sportlauncher.media.NowPlaying
import com.ananduep.sportlauncher.ui.home.GlowPanel
import com.ananduep.sportlauncher.ui.home.RoundButton
import com.ananduep.sportlauncher.ui.theme.LocalAppTheme
import kotlinx.coroutines.delay

/**
 * Now Playing (opened from the Music bar on home): big album art, the song, a seek bar with times,
 * previous / play-pause / next, a heart when the player supports likes, the car's volume as a slider,
 * and the media dock. Only what the playing app allows works: no seek bar drag or heart otherwise.
 * Shuffle and repeat are not shown: Android doesn't let other apps switch them.
 */
@Composable
fun NowPlayingScreen(
    nowPlaying: NowPlaying,
    volume: VolumeState,
    onVolume: (Int) -> Unit,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onLike: (Boolean) -> Unit,
    onPlayQueueItem: (Long) -> Unit,
    onOpenPlayer: () -> Unit,
    onNoAccess: () -> Unit,
    showQueue: Boolean,
    onShowQueue: (Boolean) -> Unit,
    onDock: (DockPlace) -> Unit,
) {
    val theme = LocalAppTheme.current
    MediaShell(selected = if (showQueue) DockPlace.Queue else DockPlace.Music, onDock = onDock) { size ->
        val compact = size.compact
        Row(
            Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(if (compact) 14.dp else 36.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AlbumArt(nowPlaying, onOpenPlayer, Modifier.fillMaxHeight().aspectRatio(1f, matchHeightConstraintsFirst = true))
            Box(Modifier.weight(1f).fillMaxHeight()) {
                if (showQueue) {
                    QueuePanel(nowPlaying, onPlayQueueItem, { onShowQueue(false) }, compact)
                } else {
                    TrackPanel(nowPlaying, onPrevious, onPlayPause, onNext, onSeek, onLike, onNoAccess, compact)
                }
            }
        }
        Spacer(Modifier.height(if (compact) 8.dp else 18.dp))
        VolumeBar(volume, onVolume, compact, Modifier.fillMaxWidth().padding(horizontal = size.maxWidth * 0.08f).height(if (compact) 48.dp else 66.dp))
    }
}

@Composable
private fun AlbumArt(nowPlaying: NowPlaying, onClick: () -> Unit, modifier: Modifier) {
    val theme = LocalAppTheme.current
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier
            .border(2.dp, theme.accent.copy(alpha = 0.55f + theme.glowAlpha * 0.4f), shape)
            .clip(shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClickLabel = "Open the music app",
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        val art = nowPlaying.art
        if (art != null) {
            Image(art, contentDescription = "Album art", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(theme.artBackdrop, theme.background))),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(R.drawable.ic_tile_music),
                    contentDescription = null,
                    tint = theme.accent.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxSize(0.35f),
                )
            }
        }
    }
}

@Composable
private fun TrackPanel(
    nowPlaying: NowPlaying,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onLike: (Boolean) -> Unit,
    onNoAccess: () -> Unit,
    compact: Boolean,
) {
    val theme = LocalAppTheme.current
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceEvenly) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_tile_music), contentDescription = null, tint = theme.accent, modifier = Modifier.size(if (compact) 22.dp else 34.dp))
            Spacer(Modifier.width(14.dp))
            Box(Modifier.width(1.dp).height(24.dp).background(theme.textSecondary.copy(alpha = 0.5f)))
            Spacer(Modifier.width(14.dp))
            Text("NOW PLAYING", color = theme.textSecondary, fontSize = if (compact) 13.sp else 18.sp, letterSpacing = 3.sp)
            Spacer(Modifier.width(20.dp))
            Box(
                Modifier
                    .weight(1f)
                    .height(2.dp)
                    .background(Brush.horizontalGradient(listOf(Color.Transparent, theme.accent, Color.Transparent))),
            )
        }
        val hint = when {
            !nowPlaying.hasAccess -> "Tap here to show the song that's playing"
            !nowPlaying.hasSession || nowPlaying.title == null -> "Nothing is playing. Start music in your music app"
            else -> null
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                Modifier
                    .weight(1f)
                    .then(
                        if (!nowPlaying.hasAccess) {
                            Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onNoAccess,
                            )
                        } else Modifier,
                    ),
            ) {
                Text(
                    hint ?: nowPlaying.title.orEmpty(),
                    color = if (hint != null) theme.textSecondary else theme.textPrimary,
                    fontSize = if (hint != null) (if (compact) 16.sp else 24.sp) else (if (compact) 26.sp else 46.sp),
                    fontWeight = if (hint != null) FontWeight.Medium else FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = if (compact) 28.sp else 50.sp,
                )
                val artist = nowPlaying.artist
                if (hint == null && artist != null) {
                    Text(artist, color = theme.textPrimary, fontSize = if (compact) 16.sp else 28.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (hint == null && nowPlaying.canLike) {
                RoundButton(
                    if (nowPlaying.liked) R.drawable.ic_heart_filled else R.drawable.ic_heart,
                    if (nowPlaying.liked) "Remove like" else "Like",
                    if (compact) 44.dp else 60.dp,
                    ring = false,
                ) { onLike(!nowPlaying.liked) }
            }
        }
        SeekBar(nowPlaying, onSeek, compact)
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val small = if (compact) 52.dp else 76.dp
            RoundButton(R.drawable.ic_media_prev, "Previous track", small, ring = false, onClick = onPrevious)
            val (icon, label) = when (nowPlaying.playing) {
                true -> R.drawable.ic_media_pause to "Pause"
                false -> R.drawable.ic_media_play to "Play"
                null -> R.drawable.ic_media_playpause to "Play or pause"
            }
            Box(contentAlignment = Alignment.Center) {
                val big = if (compact) 64.dp else 104.dp
                if (theme.glowAlpha > 0f) {
                    Canvas(Modifier.size(big + 24.dp)) {
                        drawCircle(
                            Brush.radialGradient(listOf(theme.accent.copy(alpha = 0.35f * theme.glowAlpha), Color.Transparent)),
                        )
                    }
                }
                RoundButton(icon, label, big, ring = true, onClick = onPlayPause)
            }
            RoundButton(R.drawable.ic_media_next, "Next track", small, ring = false, onClick = onNext)
        }
    }
}

/** Track position with times. Drag to seek when the player allows it; otherwise it only shows. */
@Composable
private fun SeekBar(nowPlaying: NowPlaying, onSeek: (Long) -> Unit, compact: Boolean) {
    val theme = LocalAppTheme.current
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(nowPlaying.playing, nowPlaying.positionAt, nowPlaying.positionMs) {
        now = SystemClock.elapsedRealtime()
        while (nowPlaying.playing == true) {
            delay(1000)
            now = SystemClock.elapsedRealtime()
        }
    }
    val duration = nowPlaying.durationMs
    if (duration <= 0) {
        Spacer(Modifier.height(if (compact) 24.dp else 40.dp))
        return
    }
    var dragging by remember { mutableStateOf<Float?>(null) }
    val position = nowPlaying.positionNow(now)
    val fraction = dragging ?: (position.toFloat() / duration).coerceIn(0f, 1f)
    Column {
        Slider(
            value = fraction,
            onValueChange = { if (nowPlaying.canSeek) dragging = it },
            onValueChangeFinished = {
                dragging?.let { onSeek((it * duration).toLong()) }
                dragging = null
            },
            enabled = nowPlaying.canSeek,
            colors = glowSliderColors(),
            modifier = Modifier.fillMaxWidth().height(if (compact) 28.dp else 40.dp),
        )
        Row(Modifier.fillMaxWidth()) {
            Text(formatTime((fraction * duration).toLong()), color = theme.textPrimary, fontSize = if (compact) 13.sp else 18.sp)
            Spacer(Modifier.weight(1f))
            Text(formatTime(duration), color = theme.textPrimary, fontSize = if (compact) 13.sp else 18.sp)
        }
    }
}

@Composable
private fun glowSliderColors() = LocalAppTheme.current.let { theme ->
    SliderDefaults.colors(
        thumbColor = Color.White,
        activeTrackColor = theme.accent,
        inactiveTrackColor = theme.textSecondary.copy(alpha = 0.35f),
        disabledThumbColor = Color.White,
        disabledActiveTrackColor = theme.accent,
        disabledInactiveTrackColor = theme.textSecondary.copy(alpha = 0.35f),
        activeTickColor = Color.Transparent,
        inactiveTickColor = Color.Transparent,
    )
}

private fun formatTime(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, (s / 60) % 60, s % 60) else "%d:%02d".format(s / 60, s % 60)
}

/** The car's volume as a slider with its percentage, in a glowing bar. */
@Composable
private fun VolumeBar(volume: VolumeState, onVolume: (Int) -> Unit, compact: Boolean, modifier: Modifier) {
    val theme = LocalAppTheme.current
    GlowPanel(modifier, corner = 18.dp) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(R.drawable.ic_tile_sound), contentDescription = null, tint = theme.textPrimary, modifier = Modifier.size(if (compact) 24.dp else 34.dp))
            Spacer(Modifier.width(18.dp))
            if (volume.available && !volume.fixed) {
                var dragging by remember { mutableStateOf<Float?>(null) }
                Slider(
                    value = dragging ?: (volume.percent / 100f),
                    onValueChange = {
                        dragging = it
                        onVolume((it * 100).toInt())
                    },
                    onValueChangeFinished = { dragging = null },
                    colors = glowSliderColors(),
                    modifier = Modifier.weight(1f),
                )
            } else {
                Text("Use the car's volume knob", color = theme.textSecondary, fontSize = 15.sp, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.width(18.dp))
            Text(
                if (volume.available) "${volume.percent}%" else "--",
                color = theme.textPrimary,
                fontSize = if (compact) 16.sp else 22.sp,
                modifier = Modifier.width(if (compact) 48.dp else 70.dp),
            )
        }
    }
}

/** The player's up-next list. Tap an item to play it. */
@Composable
private fun QueuePanel(nowPlaying: NowPlaying, onPlay: (Long) -> Unit, onClose: () -> Unit, compact: Boolean) {
    val theme = LocalAppTheme.current
    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("UP NEXT", color = theme.textSecondary, fontSize = if (compact) 13.sp else 18.sp, letterSpacing = 3.sp, modifier = Modifier.weight(1f))
            Text(
                "Back to song",
                color = theme.accent,
                fontSize = if (compact) 14.sp else 18.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onClose)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
            )
        }
        if (nowPlaying.queue.isEmpty()) {
            Text(
                "This music app doesn't share its queue.",
                color = theme.textSecondary,
                fontSize = if (compact) 15.sp else 20.sp,
                modifier = Modifier.padding(top = 16.dp),
            )
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                items(nowPlaying.queue, key = { it.id }) { item ->
                    val current = item.id == nowPlaying.activeQueueId
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (current) theme.cardPressed else Color.Transparent)
                            .clickable { onPlay(item.id) }
                            .padding(horizontal = 14.dp, vertical = if (compact) 8.dp else 12.dp),
                    ) {
                        Text(
                            item.title,
                            color = if (current) theme.accent else theme.textPrimary,
                            fontSize = if (compact) 15.sp else 20.sp,
                            fontWeight = if (current) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        item.subtitle?.let {
                            Text(it, color = theme.textSecondary, fontSize = if (compact) 12.sp else 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}
