package com.ananduep.sportlauncher.ui.media

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ananduep.sportlauncher.R
import com.ananduep.sportlauncher.ui.common.CarbonBackground
import com.ananduep.sportlauncher.ui.common.CompactHeight
import com.ananduep.sportlauncher.ui.home.DockGlow
import com.ananduep.sportlauncher.ui.home.TopBar
import com.ananduep.sportlauncher.ui.theme.LocalAppTheme

/** The six places in the media dock, as in the design pictures. */
enum class DockPlace(val label: String, @param:DrawableRes val icon: Int) {
    Home("Home", R.drawable.ic_tile_home),
    Library("Library", R.drawable.ic_library),
    Music("Music", R.drawable.ic_tile_music),
    Queue("Queue", R.drawable.ic_queue),
    Sound("Sound", R.drawable.ic_tile_sound),
    Settings("Settings", R.drawable.ic_tile_settings),
}

/** Sizes shared by the media screens. */
data class ShellSize(val compact: Boolean, val maxHeight: Dp, val maxWidth: Dp)

/**
 * Frame for the media screens (Now Playing and the ones after it): slim glowing top bar with the
 * clock, the screen's content, and the glowing dock at the bottom with [selected] lit up.
 */
@Composable
fun MediaShell(
    selected: DockPlace,
    onDock: (DockPlace) -> Unit,
    content: @Composable ColumnScope.(ShellSize) -> Unit,
) {
    CarbonBackground(Modifier.fillMaxSize()) {
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            val compact = maxHeight < CompactHeight
            val size = ShellSize(compact, maxHeight, maxWidth)
            val topBar = if (compact) 44.dp else (maxHeight * 0.09f).coerceIn(52.dp, 76.dp)
            val dock = if (compact) 64.dp else (maxHeight * 0.16f).coerceIn(84.dp, 124.dp)
            val pad = (maxWidth * 0.02f).coerceIn(8.dp, 28.dp)
            Column(Modifier.fillMaxSize().padding(horizontal = pad)) {
                TopBar(height = topBar, centerLabel = null, showWordmark = false)
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = if (compact) 6.dp else 14.dp),
                ) { content(size) }
                Box(Modifier.height(dock).fillMaxWidth()) {
                    DockGlow(Modifier.fillMaxSize())
                    Row(Modifier.fillMaxSize().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        DockPlace.entries.forEachIndexed { i, place ->
                            if (i > 0) {
                                Box(
                                    Modifier
                                        .width(1.dp)
                                        .fillMaxHeight(0.45f)
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color.Transparent, LocalAppTheme.current.accent.copy(alpha = 0.4f), Color.Transparent),
                                            ),
                                        ),
                                )
                            }
                            DockItem(place, place == selected, compact, { onDock(place) }, Modifier.weight(1f).fillMaxHeight())
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DockItem(place: DockPlace, selected: Boolean, compact: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val theme = LocalAppTheme.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val tint = if (selected || pressed) theme.accent else theme.textPrimary
    Column(
        modifier
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (pressed) theme.cardPressed else Color.Transparent)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClickLabel = "Open ${place.label}", onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(painterResource(place.icon), contentDescription = null, tint = tint, modifier = Modifier.size(if (compact) 26.dp else 40.dp))
        Spacer(Modifier.height(if (compact) 2.dp else 6.dp))
        Text(
            place.label,
            color = tint,
            fontSize = if (compact) 13.sp else 19.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Screen heading as in the designs: icon and capitals between two glowing lines. */
@Composable
fun ScreenTitle(@DrawableRes icon: Int, title: String, modifier: Modifier = Modifier, compact: Boolean = false) {
    val theme = LocalAppTheme.current
    Row(modifier.height(if (compact) 40.dp else 56.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .weight(1f)
                .height(2.dp)
                .background(Brush.horizontalGradient(listOf(Color.Transparent, theme.accent))),
        )
        Spacer(Modifier.width(18.dp))
        Icon(painterResource(icon), contentDescription = null, tint = theme.accent, modifier = Modifier.size(if (compact) 24.dp else 34.dp))
        Spacer(Modifier.width(12.dp))
        Text(title, color = theme.textPrimary, fontSize = if (compact) 18.sp else 28.sp, fontWeight = FontWeight.Medium, letterSpacing = 2.sp)
        Spacer(Modifier.width(18.dp))
        Box(
            Modifier
                .weight(1f)
                .height(2.dp)
                .background(Brush.horizontalGradient(listOf(theme.accent, Color.Transparent))),
        )
    }
}
