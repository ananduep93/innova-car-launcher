package com.ananduep.sportlauncher.ui.apps

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ananduep.sportlauncher.R
import com.ananduep.sportlauncher.data.AppEntry
import com.ananduep.sportlauncher.data.AppGroups
import com.ananduep.sportlauncher.data.AppTab
import com.ananduep.sportlauncher.data.TileConfig
import com.ananduep.sportlauncher.ui.media.DockPlace
import com.ananduep.sportlauncher.ui.media.MediaShell
import com.ananduep.sportlauncher.ui.media.ScreenTitle
import com.ananduep.sportlauncher.ui.home.MinTouch
import com.ananduep.sportlauncher.ui.home.PressableSurface
import com.ananduep.sportlauncher.ui.home.TopBar
import com.ananduep.sportlauncher.ui.home.homeMetrics
import com.ananduep.sportlauncher.ui.theme.LocalAppTheme

private val PlateShape = RoundedCornerShape(18.dp)

@Composable
fun AllAppsScreen(
    apps: List<AppEntry>,
    loaded: Boolean,
    debugPackages: Boolean,
    onDebugChange: (Boolean) -> Unit,
    onAppClick: (AppEntry) -> Unit,
    onBack: () -> Unit,
    tiles: List<TileConfig> = emptyList(),
    onPutOnTile: (tileId: String, app: AppEntry) -> Unit = { _, _ -> },
    onAppInfo: (AppEntry) -> Unit = {},
    onDock: (DockPlace) -> Unit = {},
) {
    val theme = LocalAppTheme.current
    var tabName by rememberSaveable { mutableStateOf(AppTab.ALL.name) }
    val tab = AppTab.valueOf(tabName)
    val shown = remember(apps, tab) { AppGroups.filter(apps, tab) }
    var menuFor by remember { mutableStateOf<AppEntry?>(null) }
    MediaShell(selected = DockPlace.Home, onDock = onDock) { shell ->
        val compact = shell.compact
        // Big icons as in the design picture (about five across on the car's screen).
        val iconSize = if (compact) 56.dp else (shell.maxHeight * 0.17f).coerceIn(84.dp, 128.dp)
        // Design picture: a slim "APPS" title and a grid of big app icons. Car / Media / All are
        // small chips at the end of the title line so the grid keeps the room.
        Row(verticalAlignment = Alignment.CenterVertically) {
            ScreenTitle(R.drawable.ic_apps, "APPS", Modifier.weight(1f), compact = compact)
            if (loaded) {
                Spacer(Modifier.width(8.dp))
                AppChips(
                    selected = tab,
                    counts = AppTab.entries.associateWith { AppGroups.filter(apps, it).size },
                    compact = compact,
                    onSelect = { tabName = it.name },
                )
            }
        }
        Spacer(Modifier.height(if (compact) 4.dp else 10.dp))
        if (!loaded) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Loading apps…", color = theme.textSecondary, fontSize = 18.sp)
            }
        } else if (shown.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    if (apps.isEmpty()) "No apps found" else "No ${tab.title} apps found. Try All.",
                    color = theme.textSecondary,
                    fontSize = 18.sp,
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(if (compact) 96.dp else iconSize * 1.9f),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(top = 4.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 8.dp),
            ) {
                items(shown, key = { it.key }) { app ->
                    AppIconCell(
                        app = app,
                        iconSize = iconSize,
                        showPackage = debugPackages,
                        onClick = { onAppClick(app) },
                        onLongClick = { menuFor = app },
                    )
                }
            }
        }
    }

    menuFor?.let { app ->
        AppMenuDialog(
            app = app,
            tiles = tiles,
            onPutOnTile = { tileId ->
                menuFor = null
                onPutOnTile(tileId, app)
            },
            onAppInfo = {
                menuFor = null
                onAppInfo(app)
            },
            onDismiss = { menuFor = null },
        )
    }
}

/** Car / Media / All as small chips beside the title. The Apps screen opens only when parked. */
@Composable
private fun AppChips(selected: AppTab, counts: Map<AppTab, Int>, compact: Boolean, onSelect: (AppTab) -> Unit) {
    val theme = LocalAppTheme.current
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AppTab.entries.forEach { tab ->
            val on = tab == selected
            PressableSurface(
                shape = RoundedCornerShape(50),
                onClick = { onSelect(tab) },
                label = "${tab.title} apps",
                modifier = Modifier.height(48.dp),
                borderColor = if (on) theme.accent else theme.cardBorder,
            ) {
                Text(
                    "${tab.title} ${counts[tab] ?: 0}",
                    color = if (on) theme.accent else theme.textSecondary,
                    fontSize = if (compact) 14.sp else 16.sp,
                    fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = if (compact) 12.dp else 18.dp),
                )
            }
        }
    }
}

/**
 * One app in the Apps grid, as in the design picture: the app's own icon, big, with its name under
 * it. A soft accent circle shows while pressed.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppIconCell(
    app: AppEntry,
    iconSize: Dp,
    showPackage: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val theme = LocalAppTheme.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = "Open ${app.label}",
                onLongClick = onLongClick,
                onLongClickLabel = "More options for ${app.label}",
                onClick = onClick,
            )
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(iconSize * 1.18f)
                .clip(CircleShape)
                .background(if (pressed) theme.accent.copy(alpha = 0.25f) else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            if (app.icon != null) {
                Image(
                    bitmap = app.icon,
                    contentDescription = null,
                    filterQuality = FilterQuality.Medium,
                    modifier = Modifier.size(iconSize),
                )
            } else {
                Box(
                    Modifier
                        .size(iconSize)
                        .clip(RoundedCornerShape(iconSize * 0.24f))
                        .background(theme.card)
                        .border(1.dp, theme.accent.copy(alpha = 0.55f), RoundedCornerShape(iconSize * 0.24f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_apps),
                        contentDescription = null,
                        tint = theme.textSecondary,
                        modifier = Modifier.size(iconSize * 0.45f),
                    )
                }
            }
        }
        Text(
            text = app.label,
            color = theme.textPrimary,
            fontSize = if (iconSize < 70.dp) 14.sp else 19.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        if (showPackage) {
            Text(
                text = app.packageName,
                color = theme.accent,
                fontSize = 11.sp,
                maxLines = 2,
                textAlign = TextAlign.Center,
                lineHeight = 13.sp,
            )
        }
    }
}

/**
 * Long-press menu for an app: put it on a home tile, or open Android's App info page.
 * Two steps (menu, then which tile), every button at least [MinTouch] high.
 */
@Composable
private fun AppMenuDialog(
    app: AppEntry,
    tiles: List<TileConfig>,
    onPutOnTile: (String) -> Unit,
    onAppInfo: () -> Unit,
    onDismiss: () -> Unit,
) {
    val theme = LocalAppTheme.current
    var pickingTile by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .widthIn(min = 420.dp, max = 560.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(theme.card)
                .border(1.dp, theme.cardBorder, RoundedCornerShape(24.dp))
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                if (pickingTile) "Put ${app.label} on which tile?" else app.label,
                color = theme.textPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (pickingTile) {
                tiles.forEach { tile ->
                    MenuButton("${tile.label}", onClick = { onPutOnTile(tile.id) })
                }
                MenuButton("Back", onClick = { pickingTile = false }, quiet = true)
            } else {
                MenuButton("Put on home tile", onClick = { pickingTile = true })
                MenuButton("App info", onClick = onAppInfo)
                MenuButton("Cancel", onClick = onDismiss, quiet = true)
            }
        }
    }
}

@Composable
private fun MenuButton(label: String, onClick: () -> Unit, quiet: Boolean = false) {
    val theme = LocalAppTheme.current
    PressableSurface(
        shape = RoundedCornerShape(16.dp),
        onClick = onClick,
        label = label,
        modifier = Modifier.fillMaxWidth().height(MinTouch),
        borderColor = if (quiet) theme.cardBorder else theme.accent.copy(alpha = 0.6f),
    ) {
        Text(
            label,
            color = if (quiet) theme.textSecondary else theme.textPrimary,
            fontSize = 19.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/**
 * Car screen: 6 columns (PLAN.md). Short phone screens: more, smaller columns so at least two rows of
 * icons fit, each still well over 48 dp wide.
 */
fun appGridColumns(compact: Boolean): GridCells = if (compact) GridCells.Adaptive(104.dp) else GridCells.Fixed(6)

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun AppCell(app: AppEntry, showPackage: Boolean, onClick: () -> Unit, onLongClick: (() -> Unit)? = null) {
    val theme = LocalAppTheme.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = "Open ${app.label}",
                onLongClick = onLongClick,
                onLongClickLabel = if (onLongClick != null) "More options for ${app.label}" else null,
                onClick = onClick,
            )
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.82f)
                .aspectRatio(1f)
                .clip(PlateShape)
                .background(if (pressed) theme.cardPressed else theme.card)
                .border(
                    width = if (pressed) 2.dp else 1.dp,
                    color = theme.accent.copy(alpha = if (pressed) 1f else 0.55f),
                    shape = PlateShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (app.icon != null) {
                Image(
                    bitmap = app.icon,
                    contentDescription = null,
                    filterQuality = FilterQuality.Medium,
                    modifier = Modifier.fillMaxSize(0.62f),
                )
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_apps),
                    contentDescription = null,
                    tint = theme.textSecondary,
                    modifier = Modifier.size(40.dp),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = app.label,
            color = theme.textPrimary,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        if (showPackage) {
            Text(
                text = app.packageName,
                color = theme.accent,
                fontSize = 11.sp,
                maxLines = 2,
                textAlign = TextAlign.Center,
                lineHeight = 13.sp,
            )
        }
    }
}
