package com.ananduep.sportlauncher.ui.apps

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ananduep.sportlauncher.R
import com.ananduep.sportlauncher.data.AppEntry
import com.ananduep.sportlauncher.ui.common.CarbonBackground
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
) {
    val theme = LocalAppTheme.current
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

                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PressableSurface(
                        shape = RoundedCornerShape(percent = 50),
                        onClick = onBack,
                        label = "Back to home",
                        modifier = Modifier
                            .height(MinTouch)
                            .width(150.dp),
                    ) {
                        Text("‹  Home", color = theme.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.width(20.dp))
                    Text(
                        text = if (loaded) "All apps (${apps.size})" else "All apps",
                        color = theme.textPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    // Debug toggle: the whole row is the touch target, not just the small switch.
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .height(MinTouch)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(role = Role.Switch) { onDebugChange(!debugPackages) }
                            .padding(horizontal = 12.dp),
                    ) {
                        Text("Debug: list apps", color = theme.textSecondary, fontSize = 15.sp)
                        Spacer(Modifier.width(10.dp))
                        Switch(
                            checked = debugPackages,
                            onCheckedChange = onDebugChange,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = theme.accent,
                                checkedThumbColor = theme.textPrimary,
                                uncheckedTrackColor = theme.card,
                                uncheckedThumbColor = theme.textSecondary,
                                uncheckedBorderColor = theme.cardBorder,
                            ),
                        )
                    }
                }

                if (!loaded) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("Loading apps…", color = theme.textSecondary, fontSize = 18.sp)
                    }
                } else if (apps.isEmpty()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("No apps found", color = theme.textSecondary, fontSize = 18.sp)
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(6),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(m.gap),
                        verticalArrangement = Arrangement.spacedBy(m.gap),
                    ) {
                        items(apps, key = { it.key }) { app ->
                            AppCell(app = app, showPackage = debugPackages, onClick = { onAppClick(app) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AppCell(app: AppEntry, showPackage: Boolean, onClick: () -> Unit) {
    val theme = LocalAppTheme.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = "Open ${app.label}",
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
