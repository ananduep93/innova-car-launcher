package com.ananduep.sportlauncher.ui.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ananduep.sportlauncher.R
import com.ananduep.sportlauncher.data.TileConfig
import com.ananduep.sportlauncher.media.NowPlaying
import com.ananduep.sportlauncher.ui.theme.LocalAppTheme

/** Tap and long-press area inside a bar; darkens while pressed. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RowScope.BarTapArea(
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    label: String,
    content: @Composable RowScope.() -> Unit,
) {
    val theme = LocalAppTheme.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Row(
        Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(BarShape)
            .background(if (pressed) theme.cardPressed else androidx.compose.ui.graphics.Color.Transparent)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = label,
                onLongClick = onLongClick,
                onLongClickLabel = "Change this shortcut",
                onClick = onClick,
            )
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
private fun BarDivider() {
    val theme = LocalAppTheme.current
    Box(
        Modifier
            .width(1.dp)
            .fillMaxHeight(0.5f)
            .background(theme.textSecondary.copy(alpha = 0.35f)),
    )
}

/** "Navigation" bar: opens the Navigation tile's app. Long-press to change it. */
@Composable
fun NavigationBar(tile: TileConfig, onOpen: () -> Unit, onLongPress: () -> Unit, compact: Boolean, modifier: Modifier = Modifier) {
    val theme = LocalAppTheme.current
    GlowPanel(modifier, corner = 22.dp) {
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            BarTapArea(onOpen, onLongPress, "Open ${tile.label}") {
                Icon(
                    painterResource(R.drawable.ic_nav_arrow),
                    contentDescription = null,
                    tint = theme.accent,
                    modifier = Modifier.size(if (compact) 26.dp else 40.dp),
                )
                Spacer(Modifier.width(18.dp))
                BarDivider()
                Spacer(Modifier.width(18.dp))
                Text(
                    tile.label,
                    color = theme.textPrimary,
                    fontSize = if (compact) 18.sp else 28.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/**
 * "Music" bar: the song that's playing (or the tile's name, or a hint), then previous, play/pause and
 * next. Tap the name for the music app (or the Notification access screen); long-press to change it.
 */
@Composable
fun MusicBar(
    tile: TileConfig,
    nowPlaying: NowPlaying,
    onOpen: () -> Unit,
    onLongPress: () -> Unit,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val theme = LocalAppTheme.current
    val title = nowPlaying.title?.takeIf { nowPlaying.hasAccess && nowPlaying.hasSession }
    GlowPanel(modifier, corner = 22.dp) {
        Row(
            Modifier
                .fillMaxSize()
                .padding(end = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BarTapArea(onOpen, onLongPress, if (nowPlaying.hasAccess) "Open the music app" else "Tap to show now playing") {
                Icon(
                    painterResource(tile.iconRes),
                    contentDescription = null,
                    tint = theme.accent,
                    modifier = Modifier.size(if (compact) 26.dp else 40.dp),
                )
                Spacer(Modifier.width(16.dp))
                androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
                    Text(
                        title ?: tile.label,
                        color = theme.textPrimary,
                        fontSize = if (compact) 17.sp else if (title != null) 22.sp else 28.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val artist = nowPlaying.artist
                    if (title != null && artist != null && !compact) {
                        Text(artist, color = theme.textSecondary, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            BarDivider()
            Row(
                Modifier.padding(start = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val small = if (compact) 44.dp else 58.dp
                val big = if (compact) 48.dp else 66.dp
                RoundButton(R.drawable.ic_media_prev, "Previous track", small, ring = false, onClick = onPrevious)
                val (icon, label) = when (nowPlaying.playing) {
                    true -> R.drawable.ic_media_pause to "Pause"
                    false -> R.drawable.ic_media_play to "Play"
                    null -> R.drawable.ic_media_playpause to "Play or pause"
                }
                RoundButton(icon, label, big, ring = true, onClick = onPlayPause)
                RoundButton(R.drawable.ic_media_next, "Next track", small, ring = false, onClick = onNext)
            }
        }
    }
}
