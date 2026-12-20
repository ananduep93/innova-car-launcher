package com.ananduep.sportlauncher.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ananduep.sportlauncher.R
import com.ananduep.sportlauncher.data.MusicLibrary
import com.ananduep.sportlauncher.data.Song
import com.ananduep.sportlauncher.ui.home.GlowPanel
import com.ananduep.sportlauncher.ui.media.DockPlace
import com.ananduep.sportlauncher.ui.media.MediaShell
import com.ananduep.sportlauncher.ui.media.ScreenTitle
import com.ananduep.sportlauncher.ui.theme.LocalAppTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Music Library (design picture): the songs saved on the unit or a USB stick, with covers and
 * lengths. Tap one to play it in the car's music app. Needs the music permission once.
 */
@Composable
fun LibraryScreen(
    songs: List<Song>?,
    hasPermission: Boolean,
    onAllow: () -> Unit,
    onPlay: (Song) -> Unit,
    onOpenPlayer: () -> Unit,
    onDock: (DockPlace) -> Unit,
) {
    val theme = LocalAppTheme.current
    MediaShell(selected = DockPlace.Library, onDock = onDock) { shell ->
        val compact = shell.compact
        ScreenTitle(R.drawable.ic_library, "MUSIC LIBRARY", compact = compact)
        Spacer(Modifier.height(if (compact) 6.dp else 12.dp))
        GlowPanel(Modifier.weight(1f).fillMaxWidth(), corner = 18.dp) {
            when {
                !hasPermission -> Message(
                    "Allow Sport Launcher to see the music saved on this unit and USB sticks.",
                    "Allow music",
                    onAllow,
                    compact,
                )
                songs == null -> Message("Looking for songs…", null, {}, compact)
                songs.isEmpty() -> Message(
                    "No songs found on the unit or a USB stick. Streaming apps keep their own libraries.",
                    "Open the music app",
                    onOpenPlayer,
                    compact,
                )
                else -> LazyColumn(Modifier.fillMaxSize().padding(8.dp)) {
                    items(songs, key = { it.id }) { song -> SongRow(song, { onPlay(song) }, compact) }
                }
            }
        }
    }
}

@Composable
private fun Message(text: String, button: String?, onClick: () -> Unit, compact: Boolean) {
    val theme = LocalAppTheme.current
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text, color = theme.textPrimary, fontSize = if (compact) 16.sp else 22.sp)
        if (button != null) {
            Spacer(Modifier.height(20.dp))
            Box(Modifier.width(if (compact) 240.dp else 360.dp)) { ChoiceButton(button, selected = false, onClick = onClick, compact = compact) }
        }
    }
}

@Composable
private fun SongRow(song: Song, onClick: () -> Unit, compact: Boolean) {
    val theme = LocalAppTheme.current
    val cover = if (compact) 44.dp else 64.dp
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClickLabel = "Play ${song.title}", onClick = onClick)
            .padding(horizontal = 12.dp, vertical = if (compact) 6.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Cover(song, cover)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(song.title, color = theme.textPrimary, fontSize = if (compact) 16.sp else 22.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            song.artist?.let { Text(it, color = theme.textSecondary, fontSize = if (compact) 12.sp else 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
        if (song.durationMs > 0) {
            val s = song.durationMs / 1000
            Text("%d:%02d".format(s / 60, s % 60), color = theme.textPrimary, fontSize = if (compact) 14.sp else 20.sp)
            Spacer(Modifier.width(16.dp))
        }
        Icon(painterResource(R.drawable.ic_media_play), contentDescription = null, tint = theme.textPrimary, modifier = Modifier.size(if (compact) 24.dp else 34.dp))
    }
}

/** Album cover, loaded off the main thread when the row first shows. */
@Composable
private fun Cover(song: Song, size: Dp) {
    val theme = LocalAppTheme.current
    val context = LocalContext.current
    val px = with(LocalDensity.current) { size.roundToPx() }
    val image by produceState<ImageBitmap?>(null, song.id) {
        value = withContext(Dispatchers.IO) { MusicLibrary.cover(context, song, px)?.asImageBitmap() }
    }
    Box(
        Modifier.size(size).clip(RoundedCornerShape(8.dp)).background(theme.artBackdrop),
        contentAlignment = Alignment.Center,
    ) {
        val img = image
        if (img != null) {
            Image(img, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Icon(painterResource(R.drawable.ic_tile_music), contentDescription = null, tint = theme.accent, modifier = Modifier.size(size * 0.5f))
        }
    }
}
