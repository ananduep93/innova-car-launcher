package com.ananduep.sportlauncher.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ananduep.sportlauncher.ui.home.HomeMetrics
import com.ananduep.sportlauncher.ui.home.MinTouch
import com.ananduep.sportlauncher.ui.home.PressableSurface
import com.ananduep.sportlauncher.ui.home.TopBar
import com.ananduep.sportlauncher.ui.home.homeMetrics
import com.ananduep.sportlauncher.ui.theme.LocalAppTheme

/** Below this height (phones in landscape) sub-screens drop the big top bar to give content room. */
val CompactHeight: Dp = 560.dp

/** What a sub-screen's content needs to size itself. */
data class SubScreenSize(val metrics: HomeMetrics, val compact: Boolean)

/**
 * Frame for All apps, Settings and Edit shortcuts: carbon background, safe-area padding, the SPORT top
 * bar (car screen) or nothing (short screens), and one header row with a back button, title and
 * optional actions on the right.
 */
@Composable
fun SubScreen(
    title: String,
    backLabel: String,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.(SubScreenSize) -> Unit,
) {
    val theme = LocalAppTheme.current
    CarbonBackground(Modifier.fillMaxSize()) {
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            val m = homeMetrics(maxWidth, maxHeight)
            val compact = maxHeight < CompactHeight
            val size = SubScreenSize(m, compact)
            val headerHeight = if (compact) 60.dp else MinTouch
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = m.padding, vertical = if (compact) 8.dp else m.gap),
                verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else m.gap),
            ) {
                if (!compact) TopBar(height = m.topBar * 0.8f, centerLabel = null, showWordmark = false)
                Row(
                    Modifier.fillMaxWidth().height(headerHeight),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PressableSurface(
                        shape = RoundedCornerShape(percent = 50),
                        onClick = onBack,
                        label = backLabel,
                        modifier = Modifier.height(headerHeight).width(if (compact) 150.dp else 190.dp),
                    ) {
                        Text(
                            "‹  $backLabel",
                            color = theme.textPrimary,
                            fontSize = if (compact) 18.sp else 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                    Spacer(Modifier.width(if (compact) 14.dp else 20.dp))
                    Text(
                        title,
                        color = theme.textPrimary,
                        fontSize = if (compact) 20.sp else 24.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    actions()
                }
                content(size)
            }
        }
    }
}
