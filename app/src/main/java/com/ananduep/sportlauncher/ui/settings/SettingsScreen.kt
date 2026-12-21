package com.ananduep.sportlauncher.ui.settings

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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ananduep.sportlauncher.data.NightDim
import com.ananduep.sportlauncher.ui.theme.AllThemes
import com.ananduep.sportlauncher.ui.theme.AppTheme
import com.ananduep.sportlauncher.update.UpdateManager
import com.ananduep.sportlauncher.update.UpdateState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ananduep.sportlauncher.BuildConfig
import com.ananduep.sportlauncher.data.GAUGE_MAX_CHOICES
import com.ananduep.sportlauncher.data.SPEED_WARN_CHOICES
import com.ananduep.sportlauncher.data.HomeRole
import com.ananduep.sportlauncher.data.SpeedUnit
import com.ananduep.sportlauncher.ui.common.SubScreen
import com.ananduep.sportlauncher.ui.common.CarbonBackground
import com.ananduep.sportlauncher.ui.home.MinTouch
import com.ananduep.sportlauncher.ui.home.PressableSurface
import com.ananduep.sportlauncher.ui.home.TopBar
import com.ananduep.sportlauncher.ui.home.homeMetrics
import com.ananduep.sportlauncher.ui.theme.LocalAppTheme

@Composable
fun SettingsScreen(
    updates: UpdateManager,
    homeDiagnostics: String,
    onSetAsHome: () -> Unit,
    onEditShortcuts: () -> Unit,
    location: StatusRow,
    mediaAccess: StatusRow,
    speedUnit: SpeedUnit,
    onSpeedUnit: (SpeedUnit) -> Unit,
    gaugeMax: Int,
    onGaugeMax: (Int) -> Unit,
    speedWarnKmh: Int,
    onSpeedWarnKmh: (Int) -> Unit,
    selectedTheme: AppTheme,
    onTheme: (AppTheme) -> Unit,
    nightDim: NightDim,
    onNightDim: (NightDim) -> Unit,
    hideSystemBars: Boolean,
    onHideSystemBars: (Boolean) -> Unit,
    onBack: () -> Unit,
    /** Shows each app's package name in the Apps list (to find the right app for a shortcut). */
    showPackageNames: Boolean = false,
    onShowPackageNames: (Boolean) -> Unit = {},
    hasTopBarLogo: Boolean = false,
    onPickTopBarLogo: () -> Unit = {},
    onClearTopBarLogo: () -> Unit = {},
) {
    val theme = LocalAppTheme.current
    val context = LocalContext.current
    SubScreen(title = "Launcher settings", backLabel = "Home", onBack = onBack) { size ->
        Row(
            Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(size.metrics.gap * 2),
        ) {
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                SectionTitle("Home screen")
                Note("Change which app each card and shortcut opens. Tip: long-press a card or shortcut on the home screen.")
                SettingsButton("Edit shortcuts", onEditShortcuts)
                Note("Make Sport Launcher the Home screen. Android asks you to confirm.")
                SettingsButton("Set as Home", onSetAsHome)
                Note("Open the car's original home screen now. Sport Launcher stays the Home app: press HOME to come back. Same as \"Home\" at the top of the home screen.")
                SettingsButton("Open the car's original home", { HomeRole.openStockHome(context) })
                Note("Switch back to the original home for good: open the Home app setting and pick the stock Launcher.")
                SettingsButton("Choose the Home app", { HomeRole.openHomeSettings(context) })
                Note("Show each app's package name under its icon in Apps (helps pick the right app for a shortcut).")
                ChoiceRow(
                    options = listOf(false to "Off", true to "On"),
                    selected = showPackageNames,
                    onSelect = onShowPackageNames,
                )
                if (homeDiagnostics.isNotBlank()) {
                    Text(homeDiagnostics, color = theme.textSecondary, fontSize = 13.sp)
                }

                SectionTitle("Look")
                Note("Theme: Blue glow (the new design), Sport red (carbon and red) or Classic black (clean black and silver).")
                ChoiceRow(
                    options = AllThemes.map { it to it.name },
                    selected = selectedTheme,
                    onSelect = onTheme,
                )
                Note(
                    "Logo at the top left: the Toyota emblem is shown by itself. You can show another picture " +
                        "instead (a PNG with a see-through background looks best). " +
                        if (hasTopBarLogo) "Your own picture is shown now." else "The Toyota emblem is shown now.",
                )
                SettingsButton(if (hasTopBarLogo) "Change the picture" else "Use another picture", onPickTopBarLogo)
                if (hasTopBarLogo) SettingsButton("Back to the Toyota emblem", onClearTopBarLogo)
                Note("Night dimming darkens the launcher's own screens. Other apps keep their brightness. " +
                    "\"Night only\" dims from 7 PM to 6 AM by the unit's clock.")
                ChoiceRow(
                    options = NightDim.entries.map { it to it.label },
                    selected = nightDim,
                    onSelect = onNightDim,
                )
                Note("Hide system bars on the launcher's screens. Many units ignore this; swipe from the edge to show them.")
                ChoiceRow(
                    options = listOf(false to "Off", true to "On"),
                    selected = hideSystemBars,
                    onSelect = onHideSystemBars,
                )

                SectionTitle("Speed gauge")
                Note("Location: ${location.status}")
                SettingsButton(location.buttonLabel, location.onClick)
                Note("Speed unit")
                ChoiceRow(
                    options = SpeedUnit.entries.map { it to if (it == SpeedUnit.KMH) "km/h" else "mph" },
                    selected = speedUnit,
                    onSelect = onSpeedUnit,
                )
                Note("Gauge maximum (${if (speedUnit == SpeedUnit.KMH) "km/h" else "mph"})")
                ChoiceRow(
                    options = GAUGE_MAX_CHOICES.map { it to it.toString() },
                    selected = gaugeMax,
                    onSelect = onGaugeMax,
                )
                Note("Speed warning (${if (speedUnit == SpeedUnit.KMH) "km/h" else "mph"}): the gauge turns amber above this GPS speed. No sound.")
                ChoiceRow(
                    options = SPEED_WARN_CHOICES.map { kmh ->
                        kmh to if (kmh == 0) "Off" else "${speedUnit.fromKmh(kmh)}"
                    },
                    selected = speedWarnKmh,
                    onSelect = onSpeedWarnKmh,
                )

                SectionTitle("Now playing")
                Note("Notification access: ${mediaAccess.status}")
                SettingsButton(mediaAccess.buttonLabel, mediaAccess.onClick)
                mediaAccess.help?.let { Note(it) }

                SectionTitle("About")
                Text(
                    "Sport Launcher ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
                    color = theme.textSecondary,
                    fontSize = 15.sp,
                )
                Text(
                    "GPS speed is approximate. Always use the car's speedometer.",
                    color = theme.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(12.dp))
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

/** A permission row in Settings (Location, Notification access): its status and what its button does. */
data class StatusRow(
    val status: String,
    val buttonLabel: String,
    val onClick: () -> Unit,
    val help: String? = null,
)

@Composable
private fun SectionTitle(text: String) {
    val theme = LocalAppTheme.current
    Text(text, color = theme.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
}

@Composable
private fun Note(text: String) {
    val theme = LocalAppTheme.current
    Text(text, color = theme.textSecondary, fontSize = 16.sp)
}

@Composable
private fun <T> ChoiceRow(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    val theme = LocalAppTheme.current
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        options.forEach { (value, label) ->
            val on = value == selected
            PressableSurface(
                shape = RoundedCornerShape(16.dp),
                onClick = { onSelect(value) },
                label = label,
                modifier = Modifier.height(MinTouch).widthIn(min = 110.dp),
                borderColor = if (on) theme.accent else theme.cardBorder,
            ) {
                Text(
                    if (on) "$label ✓" else label,
                    color = if (on) theme.accent else theme.textPrimary,
                    fontSize = 19.sp,
                    fontWeight = if (on) FontWeight.Bold else FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 18.dp),
                )
            }
        }
    }
}

@Composable
private fun UpdatesSection(updates: UpdateManager, modifier: Modifier = Modifier) {
    val theme = LocalAppTheme.current
    val context = LocalContext.current
    val state by updates.state.collectAsStateWithLifecycle()


    Column(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Updates", color = theme.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(
            "Installed: ${updates.currentVersion}. The launcher checks the app's GitHub releases when it opens " +
                "(at most every 3 hours) and shows a red dot by the clock when a new version is out. Nothing is " +
                "downloaded or installed until you tap the button below, and never while the car is moving. " +
                "Allow \"Install unknown apps\" once. Android shows one Update button to tap. The download is " +
                "checked against the release's checksum before it is installed.",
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
            is UpdateState.Installing -> {
                StatusText("Confirm the update on the Android screen…")
                Text(
                    "Closed it by mistake? Tap below to show it again.",
                    color = theme.textSecondary,
                    fontSize = 15.sp,
                )
                SettingsButton("Show the update screen again", { updates.installAgain(context) })
                SettingsButton("Cancel the update", { updates.cancelInstall() })
            }
            is UpdateState.ReadyToInstall -> {
                StatusText(s.message, highlight = true)
                SettingsButton("Install update (${s.release.tag})", { updates.installAgain(context) })
                SettingsButton("Cancel the update", { updates.cancelInstall() })
            }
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
