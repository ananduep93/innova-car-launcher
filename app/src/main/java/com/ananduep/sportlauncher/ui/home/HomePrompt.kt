package com.ananduep.sportlauncher.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ananduep.sportlauncher.ui.theme.LocalAppTheme

/** Full-screen "Set Sport Launcher as Home" prompt, shown while we are not the default Home app. */
@Composable
fun SetAsHomePrompt(onSetAsHome: () -> Unit, onLater: () -> Unit) = FullScreenPrompt(
    title = "Set Sport Launcher as Home",
    body = "So the HOME button opens this screen. Android will ask you to confirm. " +
        "You can switch back any time in Settings > Open the stock home screen.",
    laterLabel = "Later",
    actionLabel = "Set as Home",
    onAction = onSetAsHome,
    onLater = onLater,
)

/** Asked once; after "Not now" only the gauge's "Tap to allow location" hint brings it back. */
@Composable
fun LocationPrompt(onAllow: () -> Unit, onNotNow: () -> Unit) = FullScreenPrompt(
    title = "Allow location so the speed gauge works",
    body = "Sport Launcher uses GPS only to show your speed on the gauge, and only while this screen is open. " +
        "Nothing is saved or sent anywhere.",
    laterLabel = "Not now",
    actionLabel = "Allow",
    onAction = onAllow,
    onLater = onNotNow,
)

@Composable
fun MediaAccessPrompt(onOpen: () -> Unit, onNotNow: () -> Unit) = FullScreenPrompt(
    title = "Show the song that's playing",
    body = "To show the song title and control the music app, Android needs \"Notification access\" for " +
        "Sport Launcher. It is used only to see which music app is playing. Your notifications are never " +
        "read, saved or shown. On the next screen, switch Sport Launcher on, then press Back.",
    laterLabel = "Not now",
    actionLabel = "Open Notification access",
    onAction = onOpen,
    onLater = onNotNow,
)

@Composable
private fun FullScreenPrompt(
    title: String,
    body: String,
    laterLabel: String,
    actionLabel: String,
    onAction: () -> Unit,
    onLater: () -> Unit,
) {
    val theme = LocalAppTheme.current
    Box(
        Modifier
            .fillMaxSize()
            .background(theme.background.copy(alpha = 0.94f))
            // Swallow touches so the home screen behind does not react.
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.widthIn(max = 760.dp).padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text(
                title,
                color = theme.textPrimary,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Text(
                body,
                color = theme.textSecondary,
                fontSize = 19.sp,
                textAlign = TextAlign.Center,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                PressableSurface(
                    shape = RoundedCornerShape(18.dp),
                    onClick = onLater,
                    label = laterLabel,
                    modifier = Modifier.height(MinTouch + 8.dp).widthIn(min = 220.dp),
                ) {
                    Text(laterLabel, color = theme.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                }
                PressableSurface(
                    shape = RoundedCornerShape(18.dp),
                    onClick = onAction,
                    label = actionLabel,
                    modifier = Modifier.height(MinTouch + 8.dp).widthIn(min = 300.dp),
                    borderColor = theme.accent,
                ) {
                    Text(actionLabel, color = theme.accent, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
