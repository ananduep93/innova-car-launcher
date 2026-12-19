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
import androidx.compose.runtime.getValue
import androidx.compose.material3.LinearProgressIndicator
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ananduep.sportlauncher.update.UpdateManager
import com.ananduep.sportlauncher.update.UpdateState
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
fun SettingsScreen(updates: UpdateManager, onBack: () -> Unit) {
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
                Row(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(m.gap * 2),
                ) {
                Column(
                    Modifier
                        .weight(1f)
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
                UpdatesSection(
                    updates = updates,
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                )
                }
            }
        }
    }
}

@Composable
private fun UpdatesSection(updates: UpdateManager, modifier: Modifier = Modifier) {
    val theme = LocalAppTheme.current
    val context = LocalContext.current
    val state by updates.state.collectAsStateWithLifecycle()

    // Back from Android's "Install unknown apps" screen: carry on with the install.
    LifecycleResumeEffect(state) {
        updates.continueAfterPermission(context)
        onPauseOrDispose { }
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Updates", color = theme.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(
            "Installed: ${updates.currentVersion}. Updates come from the app's GitHub releases page. " +
                "Android asks you to confirm every update.",
            color = theme.textSecondary,
            fontSize = 16.sp,
        )
        when (val s = state) {
            UpdateState.Idle -> SettingsButton("Check for updates", { updates.check() })
            UpdateState.Checking -> StatusText("Checking GitHub…")
            is UpdateState.UpToDate -> {
                StatusText("You have the latest version" + (s.latestTag?.let { " ($it)" } ?: "") + ".")
                SettingsButton("Check again", { updates.check() })
            }
            is UpdateState.Available -> {
                StatusText("New version: ${s.release.title}", highlight = true)
                if (s.release.notes.isNotBlank()) {
                    Text(
                        s.release.notes.take(400),
                        color = theme.textSecondary,
                        fontSize = 14.sp,
                        maxLines = 8,
                    )
                }
                SettingsButton(
                    "Download and install (${formatSize(s.release.apkSize)})",
                    { updates.downloadAndInstall(context) },
                )
            }
            is UpdateState.Downloading -> {
                StatusText("Downloading ${s.release.tag}… ${(s.progress * 100).toInt()}%")
                LinearProgressIndicator(
                    progress = { s.progress },
                    color = theme.accent,
                    trackColor = theme.card,
                    modifier = Modifier.fillMaxWidth().height(8.dp),
                )
            }
            is UpdateState.NeedsPermission -> {
                StatusText(
                    "Allow \"Install unknown apps\" for Sport Launcher, then come back here. " +
                        "The update installs straight after.",
                    highlight = true,
                )
                SettingsButton("Open permission setting", { updates.openPermissionSettings(context) })
            }
            is UpdateState.Installing -> StatusText("Confirm the update on the Android screen…")
            is UpdateState.Failed -> {
                StatusText(s.message, highlight = true)
                SettingsButton("Try again", { updates.check() })
            }
        }
    }
}

@Composable
private fun StatusText(text: String, highlight: Boolean = false) {
    val theme = LocalAppTheme.current
    Text(
        text,
        color = if (highlight) theme.textPrimary else theme.textSecondary,
        fontSize = 17.sp,
        fontWeight = if (highlight) FontWeight.SemiBold else FontWeight.Normal,
    )
}

private fun formatSize(bytes: Long): String =
    if (bytes <= 0) "size unknown" else String.format(java.util.Locale.US, "%.1f MB", bytes / 1_048_576.0)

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
