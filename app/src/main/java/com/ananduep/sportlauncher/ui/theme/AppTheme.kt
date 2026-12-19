package com.ananduep.sportlauncher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Every colour the UI uses lives here. Layouts read colours only through [LocalAppTheme],
 * so a second theme (Fortuner classic: black, white, silver) is just another instance.
 */
@Immutable
data class AppTheme(
    val name: String,
    val background: Color,
    /** Lighter weave colour for the carbon texture. Set equal to [background] for a plain background. */
    val backgroundWeave: Color,
    val card: Color,
    val cardPressed: Color,
    val cardBorder: Color,
    val accent: Color,
    val accentDim: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val gaugeRing: Color,
    val gaugeTrack: Color,
    val gaugeTick: Color,
    /** Strength of the glow line under tiles (0 = flat line, no glow). */
    val glowAlpha: Float,
    val glowAlphaPressed: Float,
    val wordmark: String,
    val wordmarkItalic: Boolean,
)

val SportRedTheme = AppTheme(
    name = "Sport red",
    background = Color(0xFF0B0B0D),
    backgroundWeave = Color(0xFF141418),
    card = Color(0xFF17171B),
    cardPressed = Color(0xFF1E1E23),
    cardBorder = Color(0xFF26262C),
    accent = Color(0xFFE10600),
    accentDim = Color(0xFF5A0A08),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFB5B5BA),
    gaugeRing = Color(0xFF1C1C21),
    gaugeTrack = Color(0xFF2A2A30),
    gaugeTick = Color(0xFF8A8A90),
    glowAlpha = 0.45f,
    glowAlphaPressed = 0.9f,
    wordmark = "SPORT",
    wordmarkItalic = true,
)

val LocalAppTheme = staticCompositionLocalOf { SportRedTheme }

@Composable
fun SportLauncherTheme(theme: AppTheme = SportRedTheme, content: @Composable () -> Unit) {
    val scheme = darkColorScheme(
        primary = theme.accent,
        onPrimary = theme.textPrimary,
        background = theme.background,
        onBackground = theme.textPrimary,
        surface = theme.card,
        onSurface = theme.textPrimary,
        onSurfaceVariant = theme.textSecondary,
    )
    CompositionLocalProvider(LocalAppTheme provides theme) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
