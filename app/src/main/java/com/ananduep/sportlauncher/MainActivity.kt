package com.ananduep.sportlauncher

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ananduep.sportlauncher.data.toast
import com.ananduep.sportlauncher.media.MediaKeys
import com.ananduep.sportlauncher.ui.apps.AllAppsScreen
import com.ananduep.sportlauncher.ui.home.HomeScreen
import com.ananduep.sportlauncher.ui.settings.SettingsScreen
import com.ananduep.sportlauncher.ui.theme.SportLauncherTheme

class MainActivity : ComponentActivity() {

    private val vm: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent {
            SportLauncherTheme {
                LauncherApp(vm)
            }
        }
    }

    /**
     * Back from Android's "Install unknown apps" screen (by BACK or HOME): if an update was waiting
     * for that permission, continue installing it, whichever screen we land on.
     */
    override fun onResume() {
        super.onResume()
        vm.updates.continueAfterPermission(this)
    }

    /** HOME pressed while we are already in front: always return to the home screen. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME) || intent.action == Intent.ACTION_MAIN) {
            vm.goHome()
        }
    }
}

@Composable
private fun LauncherApp(vm: LauncherViewModel) {
    val context = LocalContext.current
    val screen by vm.screen.collectAsStateWithLifecycle()
    val apps by vm.apps.collectAsStateWithLifecycle()
    val tiles by vm.tiles.collectAsStateWithLifecycle()
    val debug by vm.debugPackages.collectAsStateWithLifecycle()

    // BACK on the home screen does nothing; on other screens it returns home.
    BackHandler(enabled = true) {
        if (screen != Screen.Home) vm.goHome()
    }

    when (screen) {
        Screen.Home -> HomeScreen(
            tiles = tiles,
            speedKmh = 0, // Phase 3 feeds real GPS speed here.
            onTileClick = { vm.openTile(context, it) },
            onPrevious = { MediaKeys.previous(context) },
            onPlayPause = { MediaKeys.playPause(context) },
            onNext = { MediaKeys.next(context) },
            onEditShortcuts = { context.toast("Coming in phase 2") },
            onAllApps = { vm.show(Screen.AllApps) },
            onOpenSettings = { vm.show(Screen.Settings) },
        )

        Screen.AllApps -> AllAppsScreen(
            apps = apps.apps,
            loaded = apps.loaded,
            debugPackages = debug,
            onDebugChange = vm::setDebugPackages,
            onAppClick = { vm.openApp(context, it) },
            onBack = vm::goHome,
        )

        Screen.Settings -> SettingsScreen(updates = vm.updates, onBack = vm::goHome)
    }
}
