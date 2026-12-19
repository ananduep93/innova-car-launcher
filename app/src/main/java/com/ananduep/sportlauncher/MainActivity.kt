package com.ananduep.sportlauncher

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ananduep.sportlauncher.data.HomeRole
import com.ananduep.sportlauncher.data.toast
import com.ananduep.sportlauncher.media.MediaKeys
import com.ananduep.sportlauncher.ui.apps.AllAppsScreen
import com.ananduep.sportlauncher.ui.edit.EditShortcutsScreen
import com.ananduep.sportlauncher.ui.home.HomeScreen
import com.ananduep.sportlauncher.ui.home.SetAsHomePrompt
import com.ananduep.sportlauncher.ui.settings.SettingsScreen
import com.ananduep.sportlauncher.ui.theme.SportLauncherTheme

class MainActivity : ComponentActivity() {

    private val vm: LauncherViewModel by viewModels()

    /** Android's own "Set Sport Launcher as default Home app?" dialog (RoleManager.ROLE_HOME). */
    private val homeRoleRequest = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        // Refused, or the firmware closed the dialog at once (it does after two refusals): open the
        // Home settings screen so the user can still pick us there.
        if (!HomeRole.isDefaultHome(this)) HomeRole.openHomeSettings(this)
        vm.checkDefaultHome(this)
    }

    fun requestHomeRole() {
        if (HomeRole.isDefaultHome(this)) {
            toast("Sport Launcher is already the Home app")
            vm.checkDefaultHome(this)
            return
        }
        val intent = HomeRole.requestRoleIntent(this)
        if (intent == null) {
            HomeRole.openHomeSettings(this)
            return
        }
        try {
            homeRoleRequest.launch(intent)
        } catch (_: Throwable) {
            HomeRole.openHomeSettings(this)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent {
            SportLauncherTheme {
                LauncherApp(vm, onSetAsHome = ::requestHomeRole)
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
        vm.checkDefaultHome(this)
    }

    /** HOME pressed while we are already in front: close All apps, Settings or Edit and show home. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME) || intent.action == Intent.ACTION_MAIN) {
            vm.goHome()
        }
    }
}

@Composable
private fun LauncherApp(vm: LauncherViewModel, onSetAsHome: () -> Unit) {
    val context = LocalContext.current
    val screen by vm.screen.collectAsStateWithLifecycle()
    val apps by vm.apps.collectAsStateWithLifecycle()
    val tiles by vm.tiles.collectAsStateWithLifecycle()
    val debug by vm.debugPackages.collectAsStateWithLifecycle()
    val showHomePrompt by vm.showHomePrompt.collectAsStateWithLifecycle()

    // BACK on the home screen does nothing; on other screens it returns home (from a tile being
    // edited, back to the list of tiles first).
    BackHandler(enabled = true) {
        when {
            screen == Screen.EditShortcuts && vm.editingTile.value != null -> vm.editTile(null)
            screen != Screen.Home -> vm.goHome()
        }
    }

    Box(Modifier.fillMaxSize()) {
        when (screen) {
            Screen.Home -> HomeScreen(
                tiles = tiles,
                speedKmh = 0, // Phase 3 feeds real GPS speed here.
                onTileClick = { vm.openTile(context, it) },
                onPrevious = { MediaKeys.previous(context) },
                onPlayPause = { MediaKeys.playPause(context) },
                onNext = { MediaKeys.next(context) },
                onEditShortcuts = { vm.show(Screen.EditShortcuts) },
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

            Screen.Settings -> {
                val diag by vm.homeDiagnostics.collectAsStateWithLifecycle()
                SettingsScreen(
                    updates = vm.updates,
                    homeDiagnostics = diag,
                    onSetAsHome = onSetAsHome,
                    onBack = vm::goHome,
                )
            }

            Screen.EditShortcuts -> {
                val editing by vm.editingTile.collectAsStateWithLifecycle()
                val overrides by vm.overrides.collectAsStateWithLifecycle()
                val targets by vm.tileTargets.collectAsStateWithLifecycle()
                EditShortcutsScreen(
                    tiles = tiles,
                    overrides = overrides,
                    targets = targets,
                    editingId = editing,
                    apps = apps.apps,
                    appsLoaded = apps.loaded,
                    onEdit = vm::editTile,
                    onPickApp = { id, app ->
                        vm.setTileApp(id, app)
                        context.toast("${app.label} saved")
                    },
                    onPickIcon = { id, icon -> vm.setTileIcon(id, icon.key) },
                    onRename = vm::setTileLabel,
                    onReset = vm::resetTile,
                    onBack = vm::goHome,
                )
            }
        }

        if (showHomePrompt && screen == Screen.Home) {
            SetAsHomePrompt(onSetAsHome = onSetAsHome, onLater = vm::dismissHomePrompt)
        }
    }
}
