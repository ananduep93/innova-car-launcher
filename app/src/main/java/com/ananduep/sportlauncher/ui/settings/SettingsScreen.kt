package com.ananduep.sportlauncher.ui.settings

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ananduep.sportlauncher.BuildConfig
import com.ananduep.sportlauncher.data.toast
import com.ananduep.sportlauncher.ui.common.CarbonBackground
import com.ananduep.sportlauncher.ui.home.MinTouch
import com.ananduep.sportlauncher.ui.home.PressableSurface
import com.ananduep.sportlauncher.ui.home.TopBar
import com.ananduep.sportlauncher.ui.home.homeMetrics
import com.ananduep.sportlauncher.ui.theme.LocalAppTheme

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val theme = LocalAppTheme.current
    val context = LocalContext.current
    CarbonBackground(Modifier.fillMaxSize()) {
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            val m = homeMetrics(maxWidth, maxHeight)
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = m.padding, vertical = m.gap),
                verticalArrangement = Arrangement.spacedBy(m.gap),
            ) {
                TopBar(height = m.topBar)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SettingsButton("‹  Home", onBack, Modifier.width(150.dp))
                    Spacer(Modifier.width(20.dp))
                    Text("Launcher settings", color = theme.textPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                }
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        "Switch back to the stock launcher: open the Home app setting and pick the stock Launcher.",
                        color = theme.textSecondary,
                        fontSize = 16.sp,
                    )
                    SettingsButton("Open the stock home screen", { openHomeSettings(context) })
                    Text(
                        "Make Sport Launcher the default: open the Home app setting and pick Sport Launcher.",
                        color = theme.textSecondary,
                        fontSize = 16.sp,
                    )
                    SettingsButton("Default home app settings", { openHomeSettings(context) })
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Sport Launcher ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
                        color = theme.textSecondary,
                        fontSize = 15.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val theme = LocalAppTheme.current
    PressableSurface(
        shape = RoundedCornerShape(16.dp),
        onClick = onClick,
        label = label,
        modifier = modifier
            .height(MinTouch)
            .widthIn(min = 360.dp),
        borderColor = theme.accent.copy(alpha = 0.6f),
    ) {
        Text(
            label,
            color = theme.textPrimary,
            fontSize = 19.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
    }
}

/**
 * Opens Android's Home app chooser. Some head-unit firmwares remove that screen, so fall back to
 * Default apps, then to the main Settings page.
 */
private fun openHomeSettings(context: Context) {
    val candidates = listOf(
        Intent(Settings.ACTION_HOME_SETTINGS),
        Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS),
        Intent(Settings.ACTION_SETTINGS),
    )
    for (intent in candidates) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
            return
        } catch (_: Throwable) {
            // Try the next one.
        }
    }
    context.toast("Settings could not be opened on this unit")
}
