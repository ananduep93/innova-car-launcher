package com.ananduep.sportlauncher.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ananduep.sportlauncher.R
import com.ananduep.sportlauncher.audio.CarEqualizer
import com.ananduep.sportlauncher.audio.EqState
import com.ananduep.sportlauncher.ui.media.DockPlace
import com.ananduep.sportlauncher.ui.media.MediaShell
import com.ananduep.sportlauncher.ui.media.ScreenTitle
import com.ananduep.sportlauncher.ui.theme.LocalAppTheme

/**
 * Sound (design picture): a graphic equalizer on Android's system equalizer, with Bass / Flat / Rock,
 * and a button for the car's own Sound app. Many head units apply their own sound processor, so the
 * sliders may change nothing there: the note says so and the car's app is one tap away.
 */
@Composable
fun SoundScreen(
    eq: EqState,
    onOpen: () -> Unit,
    onBand: (Int, Int) -> Unit,
    onPreset: (String) -> Unit,
    onOpenCarSound: () -> Unit,
    onDock: (DockPlace) -> Unit,
) {
    val theme = LocalAppTheme.current
    LaunchedEffect(Unit) { onOpen() }
    MediaShell(selected = DockPlace.Sound, onDock = onDock) { shell ->
        val compact = shell.compact
        ScreenTitle(R.drawable.ic_tile_sound, "SOUND", compact = compact)
        Spacer(Modifier.height(if (compact) 6.dp else 12.dp))
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(if (compact) 12.dp else 28.dp)) {
            Box(Modifier.weight(3f).fillMaxHeight()) {
                if (eq.available && eq.bands.isNotEmpty()) {
                    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        eq.bands.forEachIndexed { i, band ->
                            Column(Modifier.fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                                EqSlider(
                                    levelMb = band.levelMb,
                                    minMb = eq.minMb,
                                    maxMb = eq.maxMb,
                                    onLevel = { onBand(i, it) },
                                    modifier = Modifier.weight(1f).width(if (compact) 44.dp else 64.dp),
                                )
                                Text(
                                    if (band.centerHz >= 1000) "%.1f kHz".format(band.centerHz / 1000f).replace(".0 ", " ") else "${band.centerHz} Hz",
                                    color = theme.textPrimary,
                                    fontSize = if (compact) 12.sp else 17.sp,
                                )
                            }
                        }
                    }
                } else {
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                        Text(
                            "This unit keeps its equalizer in the car's own Sound app.",
                            color = theme.textPrimary,
                            fontSize = if (compact) 16.sp else 24.sp,
                        )
                    }
                }
            }
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 16.dp)) {
                if (eq.available) {
                    listOf(CarEqualizer.PRESET_BASS, CarEqualizer.PRESET_FLAT, CarEqualizer.PRESET_ROCK).forEach { p ->
                        ChoiceButton(p, selected = eq.preset == p, onClick = { onPreset(p) }, compact = compact)
                    }
                }
                Spacer(Modifier.weight(1f))
                ChoiceButton("Car's sound settings", selected = false, onClick = onOpenCarSound, compact = compact)
                if (eq.available) {
                    Text(
                        "If the sliders change nothing, the car's sound processor has its own equalizer.",
                        color = theme.textSecondary,
                        fontSize = if (compact) 11.sp else 14.sp,
                    )
                }
            }
        }
    }
}

/** Vertical equalizer slider with dB marks: drag or tap to set the level. */
@Composable
private fun EqSlider(levelMb: Int, minMb: Int, maxMb: Int, onLevel: (Int) -> Unit, modifier: Modifier) {
    val theme = LocalAppTheme.current
    val latest by rememberUpdatedState(onLevel)
    fun levelAt(y: Float, h: Float): Int {
        val pad = 14f
        val f = 1f - ((y - pad) / (h - pad * 2)).coerceIn(0f, 1f)
        val raw = minMb + f * (maxMb - minMb)
        return (Math.round(raw / 100f) * 100).coerceIn(minMb, maxMb)
    }
    Canvas(
        modifier
            .padding(vertical = 6.dp)
            .pointerInput(minMb, maxMb) {
                detectTapGestures { latest(levelAt(it.y, size.height.toFloat())) }
            }
            .pointerInput(minMb, maxMb) {
                detectVerticalDragGestures { change, _ -> latest(levelAt(change.position.y, size.height.toFloat())) }
            },
    ) {
        val pad = 14.dp.toPx().coerceAtMost(size.height / 4)
        val x = size.width / 2
        val top = pad
        val bottom = size.height - pad
        val f = (levelMb - minMb).toFloat() / (maxMb - minMb).coerceAtLeast(1)
        val y = bottom - f * (bottom - top)
        val zero = bottom - (0 - minMb).toFloat() / (maxMb - minMb).coerceAtLeast(1) * (bottom - top)
        drawLine(theme.gaugeTrack, Offset(x, top), Offset(x, bottom), 6.dp.toPx(), cap = StrokeCap.Round)
        drawLine(theme.textSecondary.copy(alpha = 0.25f), Offset(0f, zero), Offset(size.width, zero), 1.dp.toPx())
        drawLine(theme.accent.copy(alpha = 0.3f * theme.glowAlpha + 0.1f), Offset(x, bottom), Offset(x, y), 16.dp.toPx(), cap = StrokeCap.Round)
        drawLine(theme.accent, Offset(x, bottom), Offset(x, y), 6.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(Color.White, 11.dp.toPx(), Offset(x, y))
    }
}

@Composable
internal fun ChoiceButton(label: String, selected: Boolean, onClick: () -> Unit, compact: Boolean) {
    val theme = LocalAppTheme.current
    com.ananduep.sportlauncher.ui.home.PressableSurface(
        shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
        onClick = onClick,
        label = label,
        modifier = Modifier.fillMaxWidth().height(if (compact) 46.dp else 66.dp),
        borderColor = if (selected) theme.accent else theme.accent.copy(alpha = 0.4f),
    ) {
        Text(
            label,
            color = if (selected) theme.accent else theme.textPrimary,
            fontSize = if (compact) 15.sp else 22.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
    }
}
