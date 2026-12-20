package com.ananduep.sportlauncher.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ananduep.sportlauncher.R
import com.ananduep.sportlauncher.ui.home.GlowPanel
import com.ananduep.sportlauncher.ui.media.DockPlace
import com.ananduep.sportlauncher.ui.media.MediaShell
import com.ananduep.sportlauncher.ui.media.ScreenTitle
import com.ananduep.sportlauncher.ui.theme.LocalAppTheme

/** One row of the car settings: [on] null = no switch shown. Tapping opens the page in [onClick]. */
data class SettingsRowItem(
    val title: String,
    val subtitle: String,
    @param:DrawableRes val icon: Int,
    val on: Boolean? = null,
    val onClick: () -> Unit,
)

/** A tab on the left of the car settings. */
data class SettingsSection(val name: String, @param:DrawableRes val icon: Int, val rows: List<SettingsRowItem>)

/**
 * Settings (design picture): sections on the left, rows on the right. Since Android 10 a launcher
 * can't switch Wi-Fi or Bluetooth itself, so each row shows the state and opens the car's own page.
 */
@Composable
fun CarSettingsScreen(sections: List<SettingsSection>, onDock: (DockPlace) -> Unit) {
    val theme = LocalAppTheme.current
    var selected by rememberSaveable { mutableStateOf(0) }
    MediaShell(selected = DockPlace.Settings, onDock = onDock) { shell ->
        val compact = shell.compact
        ScreenTitle(R.drawable.ic_tile_settings, "SETTINGS", compact = compact)
        Spacer(Modifier.height(if (compact) 6.dp else 12.dp))
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 24.dp)) {
            GlowPanel(Modifier.weight(0.32f).fillMaxHeight(), corner = 18.dp) {
                Column(Modifier.fillMaxSize().padding(8.dp).verticalScroll(rememberScrollState())) {
                    sections.forEachIndexed { i, s ->
                        val on = i == selected
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .height(if (compact) 46.dp else 64.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (on) theme.accent.copy(alpha = 0.18f) else Color.Transparent)
                                .clickable(role = Role.Tab) { selected = i }
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(painterResource(s.icon), contentDescription = null, tint = if (on) theme.accent else theme.textPrimary, modifier = Modifier.size(if (compact) 20.dp else 28.dp))
                            Spacer(Modifier.width(14.dp))
                            Text(s.name, color = if (on) theme.accent else theme.textPrimary, fontSize = if (compact) 15.sp else 22.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            GlowPanel(Modifier.weight(0.68f).fillMaxHeight(), corner = 18.dp) {
                Column(Modifier.fillMaxSize().padding(8.dp).verticalScroll(rememberScrollState())) {
                    sections.getOrNull(selected)?.rows?.forEach { row -> SettingsRowView(row, compact) }
                }
            }
        }
    }
}

@Composable
private fun SettingsRowView(row: SettingsRowItem, compact: Boolean) {
    val theme = LocalAppTheme.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Row(
        Modifier
            .fillMaxWidth()
            .height(if (compact) 56.dp else 84.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (pressed) theme.cardPressed else Color.Transparent)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClickLabel = "Open ${row.title}", onClick = row.onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(row.icon), contentDescription = null, tint = theme.textPrimary, modifier = Modifier.size(if (compact) 22.dp else 32.dp))
        Spacer(Modifier.width(18.dp))
        Column(Modifier.weight(1f)) {
            Text(row.title, color = theme.textPrimary, fontSize = if (compact) 16.sp else 23.sp, fontWeight = FontWeight.Medium, maxLines = 1)
            Text(row.subtitle, color = theme.textSecondary, fontSize = if (compact) 12.sp else 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        row.on?.let { StateSwitch(it, compact) }
        Spacer(Modifier.width(14.dp))
        Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, tint = theme.textSecondary, modifier = Modifier.size(if (compact) 18.dp else 26.dp))
    }
}

/** Shows on/off like a switch; the row's tap opens the car's page where it can be changed. */
@Composable
private fun StateSwitch(on: Boolean, compact: Boolean) {
    val theme = LocalAppTheme.current
    val w = if (compact) 40.dp else 56.dp
    val h = if (compact) 22.dp else 30.dp
    Box(
        Modifier
            .size(w, h)
            .clip(RoundedCornerShape(50))
            .background(if (on) theme.accent else theme.gaugeTrack),
        contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(Modifier.padding(3.dp).size(h - 6.dp).background(Color.White, CircleShape))
    }
}
