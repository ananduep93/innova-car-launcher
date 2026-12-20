package com.ananduep.sportlauncher.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ananduep.sportlauncher.R
import com.ananduep.sportlauncher.ui.home.GlowPanel
import com.ananduep.sportlauncher.ui.media.DockPlace
import com.ananduep.sportlauncher.ui.media.MediaShell
import com.ananduep.sportlauncher.ui.media.ScreenTitle
import com.ananduep.sportlauncher.ui.theme.LocalAppTheme

private val CallGreen = Color(0xFF22B85A)

/**
 * Phone (design picture): a dial pad. The green button hands the number to the car's own phone app
 * (Bluetooth phone), which places the call; Android doesn't let a launcher read the car's call list,
 * so the left panel opens the car's phone app for recent calls and contacts. Typing a number is
 * parked only ([typingAllowed] false shows "Available when parked").
 */
@Composable
fun PhoneScreen(
    typingAllowed: Boolean,
    onCall: (String) -> Unit,
    onOpenPhoneApp: () -> Unit,
    onDock: (DockPlace) -> Unit,
) {
    val theme = LocalAppTheme.current
    var number by rememberSaveable { mutableStateOf("") }
    MediaShell(selected = DockPlace.Home, onDock = onDock) { shell ->
        val compact = shell.compact
        ScreenTitle(R.drawable.ic_tile_phone, "PHONE", compact = compact)
        Spacer(Modifier.height(if (compact) 6.dp else 12.dp))
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(if (compact) 12.dp else 28.dp)) {
            GlowPanel(Modifier.weight(0.9f).fillMaxHeight(), corner = 20.dp) {
                Column(Modifier.fillMaxSize().padding(if (compact) 12.dp else 24.dp), verticalArrangement = Arrangement.SpaceEvenly) {
                    Text("Recent calls and contacts", color = theme.textPrimary, fontSize = if (compact) 16.sp else 24.sp, fontWeight = FontWeight.Medium)
                    Text(
                        "They are kept in the car's phone app. Open it to call someone from the list.",
                        color = theme.textSecondary,
                        fontSize = if (compact) 13.sp else 18.sp,
                    )
                    PadKey(
                        label = "Open the phone app",
                        onClick = onOpenPhoneApp,
                        modifier = Modifier.fillMaxWidth().height(if (compact) 52.dp else 76.dp),
                        fontSize = if (compact) 16.sp else 22.sp,
                    )
                }
            }
            Column(Modifier.weight(1.1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        when {
                            !typingAllowed -> "Available when parked"
                            number.isEmpty() -> "Enter a number"
                            else -> number
                        },
                        color = if (number.isEmpty() || !typingAllowed) theme.textSecondary else theme.textPrimary,
                        fontSize = if (compact) 20.sp else 34.sp,
                        maxLines = 1,
                        overflow = TextOverflow.StartEllipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
                val keys = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("*", "0", "#"))
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 12.dp)) {
                    Column(Modifier.weight(3f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 12.dp)) {
                        keys.forEach { row ->
                            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 12.dp)) {
                                row.forEach { k ->
                                    PadKey(
                                        label = k,
                                        enabled = typingAllowed,
                                        onClick = { if (number.length < 20) number += k },
                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                        fontSize = if (compact) 22.sp else 34.sp,
                                    )
                                }
                            }
                        }
                    }
                    Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 12.dp)) {
                        PadKey(
                            label = "⌫",
                            enabled = typingAllowed && number.isNotEmpty(),
                            onClick = { number = number.dropLast(1) },
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            fontSize = if (compact) 20.sp else 30.sp,
                        )
                        CallKey(
                            enabled = number.isNotEmpty() && typingAllowed,
                            onClick = { onCall(number) },
                            modifier = Modifier.weight(3f).fillMaxWidth(),
                            size = if (compact) 30.dp else 52.dp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PadKey(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier,
    fontSize: androidx.compose.ui.unit.TextUnit,
    enabled: Boolean = true,
) {
    val theme = LocalAppTheme.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier
            .clip(shape)
            .background(if (pressed) theme.cardPressed else theme.card)
            .border(1.5.dp, if (pressed) theme.accent else theme.accent.copy(alpha = 0.45f), shape)
            .clickable(enabled = enabled, interactionSource = interaction, indication = null, role = Role.Button, onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (enabled) theme.textPrimary else theme.textSecondary.copy(alpha = 0.5f), fontSize = fontSize, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun CallKey(enabled: Boolean, onClick: () -> Unit, modifier: Modifier, size: Dp) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier
            .clip(shape)
            .background(if (enabled) (if (pressed) CallGreen.copy(alpha = 0.7f) else CallGreen) else CallGreen.copy(alpha = 0.25f))
            .clickable(enabled = enabled, interactionSource = interaction, indication = null, role = Role.Button, onClickLabel = "Call", onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(R.drawable.ic_tile_phone), contentDescription = "Call", tint = Color.White, modifier = Modifier.size(size))
    }
}
