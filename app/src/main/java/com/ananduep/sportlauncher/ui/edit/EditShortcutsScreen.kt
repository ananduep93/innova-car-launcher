package com.ananduep.sportlauncher.ui.edit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ananduep.sportlauncher.LauncherViewModel
import com.ananduep.sportlauncher.data.AppEntry
import com.ananduep.sportlauncher.data.TileConfig
import com.ananduep.sportlauncher.data.TileIcon
import com.ananduep.sportlauncher.data.TileOverride
import com.ananduep.sportlauncher.ui.apps.AppCell
import com.ananduep.sportlauncher.ui.common.CarbonBackground
import com.ananduep.sportlauncher.ui.home.MinTouch
import com.ananduep.sportlauncher.ui.home.PressableSurface
import com.ananduep.sportlauncher.ui.home.TopBar
import com.ananduep.sportlauncher.ui.home.homeMetrics
import com.ananduep.sportlauncher.ui.theme.LocalAppTheme

private val CardShape = RoundedCornerShape(18.dp)

/**
 * Edit shortcuts (PLAN.md 4.5): the 6 tiles; tap one to pick its app, its icon from our built-in set,
 * rename it, or reset it. Every change is saved at once (DataStore).
 */
@Composable
fun EditShortcutsScreen(
    tiles: List<TileConfig>,
    overrides: Map<String, TileOverride>,
    targets: Map<String, String?>,
    editingId: String?,
    apps: List<AppEntry>,
    appsLoaded: Boolean,
    onEdit: (String?) -> Unit,
    onPickApp: (String, AppEntry) -> Unit,
    onPickIcon: (String, TileIcon) -> Unit,
    onRename: (String, String) -> Unit,
    onReset: (String) -> Unit,
    onBack: () -> Unit,
) {
    val theme = LocalAppTheme.current
    val editing = tiles.firstOrNull { it.id == editingId }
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
                    HeaderButton(
                        text = if (editing == null) "‹  Home" else "‹  All tiles",
                        onClick = { if (editing == null) onBack() else onEdit(null) },
                    )
                    Spacer(Modifier.width(20.dp))
                    Text(
                        if (editing == null) "Edit shortcuts: tap a tile to change it" else "Edit tile: ${editing.label}",
                        color = theme.textPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (editing == null) {
                    TileList(tiles, overrides, targets, onEdit, Modifier.weight(1f))
                } else {
                    TileEditor(
                        tile = editing,
                        isCustomised = overrides[editing.id]?.isEmpty == false,
                        target = targets[editing.id],
                        apps = apps,
                        appsLoaded = appsLoaded,
                        onPickApp = { onPickApp(editing.id, it) },
                        onPickIcon = { onPickIcon(editing.id, it) },
                        onRename = { onRename(editing.id, it) },
                        onReset = { onReset(editing.id) },
                        onDone = { onEdit(null) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun TileList(
    tiles: List<TileConfig>,
    overrides: Map<String, TileOverride>,
    targets: Map<String, String?>,
    onEdit: (String) -> Unit,
    modifier: Modifier,
) {
    val theme = LocalAppTheme.current
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        tiles.chunked(3).forEach { row ->
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                row.forEach { tile ->
                    val target = targets[tile.id]
                    PressableSurface(
                        shape = CardShape,
                        onClick = { onEdit(tile.id) },
                        label = "Edit ${tile.label}",
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        borderColor = theme.accent.copy(alpha = 0.55f),
                    ) {
                        Row(
                            Modifier.fillMaxSize().padding(horizontal = 20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                painterResource(tile.iconRes),
                                contentDescription = null,
                                tint = theme.accent,
                                modifier = Modifier.size(56.dp),
                            )
                            Spacer(Modifier.width(18.dp))
                            Column(Modifier.weight(1f)) {
                                Text(tile.label, color = theme.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    when {
                                        target != null -> "Opens: $target"
                                        targets.isEmpty() -> "Checking…"
                                        else -> "No app found. Tap to pick one"
                                    },
                                    color = if (target == null && targets.isNotEmpty()) theme.accent else theme.textSecondary,
                                    fontSize = 15.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (overrides[tile.id]?.isEmpty == false) {
                                    Text("Customised", color = theme.textSecondary, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private enum class EditTab { App, Icon }

@Composable
private fun TileEditor(
    tile: TileConfig,
    isCustomised: Boolean,
    target: String?,
    apps: List<AppEntry>,
    appsLoaded: Boolean,
    onPickApp: (AppEntry) -> Unit,
    onPickIcon: (TileIcon) -> Unit,
    onRename: (String) -> Unit,
    onReset: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier,
) {
    val theme = LocalAppTheme.current
    val focus = LocalFocusManager.current
    var tab by rememberSaveable(tile.id) { mutableStateOf(EditTab.App) }
    var name by rememberSaveable(tile.id) { mutableStateOf(tile.label) }
    // Show the saved label again after "Reset to default".
    var lastSaved by remember(tile.id) { mutableStateOf(tile.label) }
    LaunchedEffect(tile.label) {
        if (tile.label != lastSaved) {
            name = tile.label
            lastSaved = tile.label
        }
    }
    val saveName = {
        val clean = name.trim().take(LauncherViewModel.MAX_LABEL)
        if (clean.isNotEmpty() && clean != tile.label) onRename(clean)
        focus.clearFocus()
    }

    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        // Left: preview, name, reset, done.
        Column(
            Modifier
                .width(340.dp)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(CardShape)
                    .background(theme.card)
                    .border(1.dp, theme.accent.copy(alpha = 0.55f), CardShape)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(painterResource(tile.iconRes), null, tint = theme.accent, modifier = Modifier.size(52.dp))
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(tile.label, color = theme.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        if (target != null) "Opens: $target" else "No app found",
                        color = if (target == null) theme.accent else theme.textSecondary,
                        fontSize = 15.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(LauncherViewModel.MAX_LABEL) },
                label = { Text("Tile name") },
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 20.sp, color = theme.textPrimary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { saveName() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = theme.accent,
                    unfocusedBorderColor = theme.cardBorder,
                    focusedLabelColor = theme.accent,
                    unfocusedLabelColor = theme.textSecondary,
                    cursorColor = theme.accent,
                    focusedTextColor = theme.textPrimary,
                    unfocusedTextColor = theme.textPrimary,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            if (name.trim() != tile.label && name.isNotBlank()) {
                WideButton("Save name", saveName)
            }
            WideButton(if (isCustomised) "Reset to default" else "Reset to default (not changed)", onReset)
            WideButton("Done", { saveName(); onDone() }, strong = true)
        }

        // Right: app or icon picker.
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TabButton("Pick app", tab == EditTab.App) { tab = EditTab.App }
                TabButton("Pick icon", tab == EditTab.Icon) { tab = EditTab.Icon }
            }
            when (tab) {
                EditTab.App -> when {
                    !appsLoaded -> CenterNote("Loading apps…")
                    apps.isEmpty() -> CenterNote("No apps found")
                    else -> LazyVerticalGrid(
                        columns = GridCells.Fixed(5),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(apps, key = { it.key }) { app ->
                            AppCell(app = app, showPackage = false, onClick = { onPickApp(app) })
                        }
                    }
                }
                EditTab.Icon -> LazyVerticalGrid(
                    columns = GridCells.Fixed(5),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(TileIcon.entries, key = { it.key }) { icon ->
                        IconChoice(icon, selected = icon == tile.icon, onClick = { onPickIcon(icon) })
                    }
                }
            }
        }
    }
}

@Composable
private fun IconChoice(icon: TileIcon, selected: Boolean, onClick: () -> Unit) {
    val theme = LocalAppTheme.current
    PressableSurface(
        shape = CardShape,
        onClick = onClick,
        label = "Use ${icon.title} icon",
        modifier = Modifier.fillMaxWidth().aspectRatio(1f),
        borderColor = if (selected) theme.accent else theme.cardBorder,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                painterResource(icon.res),
                contentDescription = null,
                tint = if (selected) theme.accent else theme.textPrimary,
                modifier = Modifier.size(48.dp),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                icon.title + if (selected) " ✓" else "",
                color = if (selected) theme.accent else theme.textSecondary,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun TabButton(text: String, selected: Boolean, onClick: () -> Unit) {
    val theme = LocalAppTheme.current
    PressableSurface(
        shape = RoundedCornerShape(percent = 50),
        onClick = onClick,
        label = text,
        modifier = Modifier.height(MinTouch).width(200.dp),
        borderColor = if (selected) theme.accent else theme.cardBorder,
    ) {
        Text(
            text,
            color = if (selected) theme.accent else theme.textPrimary,
            fontSize = 19.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
        )
    }
}

@Composable
private fun HeaderButton(text: String, onClick: () -> Unit) {
    val theme = LocalAppTheme.current
    PressableSurface(
        shape = RoundedCornerShape(percent = 50),
        onClick = onClick,
        label = text,
        modifier = Modifier.height(MinTouch).width(190.dp),
    ) {
        Text(text, color = theme.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun WideButton(text: String, onClick: () -> Unit, strong: Boolean = false) {
    val theme = LocalAppTheme.current
    PressableSurface(
        shape = RoundedCornerShape(16.dp),
        onClick = onClick,
        label = text,
        modifier = Modifier.fillMaxWidth().height(MinTouch),
        borderColor = theme.accent.copy(alpha = if (strong) 1f else 0.6f),
    ) {
        Text(text, color = theme.textPrimary, fontSize = 19.sp, fontWeight = if (strong) FontWeight.Bold else FontWeight.SemiBold)
    }
}

@Composable
private fun CenterNote(text: String) {
    val theme = LocalAppTheme.current
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text, color = theme.textSecondary, fontSize = 18.sp)
    }
}
