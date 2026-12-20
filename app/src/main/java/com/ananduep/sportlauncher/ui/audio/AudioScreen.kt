package com.ananduep.sportlauncher.ui.audio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ananduep.sportlauncher.data.TileConfig
import com.ananduep.sportlauncher.ui.common.SubScreen
import com.ananduep.sportlauncher.ui.home.MinTouch
import com.ananduep.sportlauncher.ui.home.PressableSurface
import com.ananduep.sportlauncher.ui.theme.LocalAppTheme

/**
 * Audio sources (PLAN.md 4.3): one big button per source found on this unit. Each opens the stock
 * or installed app, which keeps its own look. [sources] is null while the list is being worked out.
 */
@Composable
fun AudioScreen(
    sources: List<TileConfig>?,
    onOpen: (TileConfig) -> Unit,
    onBack: () -> Unit,
) {
    val theme = LocalAppTheme.current
    SubScreen(title = "Audio sources", backLabel = "Home", onBack = onBack) { size ->
        when {
            sources == null -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Looking for audio apps…", color = theme.textSecondary, fontSize = 18.sp)
            }
            sources.isEmpty() -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    "No audio apps found on this unit. Use All apps to open one.",
                    color = theme.textSecondary,
                    fontSize = 18.sp,
                )
            }
            else -> LazyVerticalGrid(
                columns = if (size.compact) GridCells.Adaptive(220.dp) else GridCells.Fixed(3),
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(size.metrics.gap),
                verticalArrangement = Arrangement.spacedBy(size.metrics.gap),
            ) {
                items(sources, key = { it.id }) { source ->
                    PressableSurface(
                        shape = RoundedCornerShape(20.dp),
                        onClick = { onOpen(source) },
                        label = "Open ${source.label}",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (size.compact) MinTouch else 120.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 20.dp),
                        ) {
                            Icon(
                                painterResource(source.iconRes),
                                contentDescription = null,
                                tint = theme.accent,
                                modifier = Modifier.size(if (size.compact) 32.dp else 44.dp),
                            )
                            Spacer(Modifier.width(16.dp))
                            Text(
                                source.label,
                                color = theme.textPrimary,
                                fontSize = if (size.compact) 19.sp else 22.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
