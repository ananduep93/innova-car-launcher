package com.ananduep.sportlauncher.ui.home

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ananduep.sportlauncher.R
import com.ananduep.sportlauncher.ui.theme.LocalAppTheme

/** Minimum size for anything a driver taps. */
val MinTouch = 76.dp

@Composable
fun MediaBar(
    height: Dp,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onEditShortcuts: () -> Unit,
    onAllApps: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val buttonSize = if (height < MinTouch) MinTouch else height
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(buttonSize),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RoundButton(R.drawable.ic_media_prev, "Previous track", buttonSize, onPrevious)
        RoundButton(R.drawable.ic_media_playpause, "Play or pause", buttonSize, onPlayPause, emphasised = true)
        RoundButton(R.drawable.ic_media_next, "Next track", buttonSize, onNext)
        Spacer(Modifier.weight(1f))
        PillButton(R.drawable.ic_edit, "Edit shortcuts", buttonSize, onEditShortcuts)
        PillButton(R.drawable.ic_apps, "All apps", buttonSize, onAllApps)
    }
}

@Composable
private fun RoundButton(
    @DrawableRes icon: Int,
    description: String,
    size: Dp,
    onClick: () -> Unit,
    emphasised: Boolean = false,
) {
    val theme = LocalAppTheme.current
    PressableSurface(
        shape = CircleShape,
        onClick = onClick,
        label = description,
        modifier = Modifier.size(size),
        borderColor = if (emphasised) theme.accent else theme.cardBorder,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = description,
            tint = if (emphasised) theme.accent else theme.textPrimary,
            modifier = Modifier.size(size * 0.42f),
        )
    }
}

@Composable
private fun PillButton(@DrawableRes icon: Int, label: String, height: Dp, onClick: () -> Unit) {
    val theme = LocalAppTheme.current
    PressableSurface(
        shape = RoundedCornerShape(percent = 50),
        onClick = onClick,
        label = label,
        modifier = Modifier
            .height(height)
            .widthIn(min = 170.dp),
        borderColor = theme.cardBorder,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 24.dp),
        ) {
            Icon(painterResource(icon), contentDescription = null, tint = theme.accent, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(12.dp))
            Text(label, color = theme.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

/** Dark surface that brightens while pressed. Shared by bar buttons and other screens. */
@Composable
fun PressableSurface(
    shape: Shape,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    borderColor: androidx.compose.ui.graphics.Color = LocalAppTheme.current.cardBorder,
    content: @Composable () -> Unit,
) {
    val theme = LocalAppTheme.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (pressed) theme.cardPressed else theme.card)
            .border(if (pressed) 2.dp else 1.dp, if (pressed) theme.accent else borderColor, shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = label,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

