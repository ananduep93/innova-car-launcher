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
    /** Saved in settings. Never change a theme's key once released. */
    val key: String,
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
    /** Angled accent slashes after the wordmark and light streaks in the home screen corners. */
    val showAccentLines: Boolean,
    /** Dark tint behind the placeholder album art. */
    val artBackdrop: Color,
)

val SportRedTheme = AppTheme(
    key = "sport_red",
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
    showAccentLines = true,
    artBackdrop = Color(0xFF2A0D0F),
)

/**
 * Classic black (PLAN.md 3 and 4.2): a clean factory-style look inspired by the new Fortuner's
 * touchscreen. Plain black (no carbon weave), white and silver, no glow or accent streaks.
 * Original wording only: no Toyota names or logos.
 */
val ClassicBlackTheme = AppTheme(
    key = "classic_black",
    name = "Classic black",
    background = Color(0xFF050506),
    backgroundWeave = Color(0xFF050506),
    card = Color(0xFF131417),
    cardPressed = Color(0xFF1D1F24),
    cardBorder = Color(0xFF2B2E34),
    accent = Color(0xFFE3E6EA),
    accentDim = Color(0xFF3A3E45),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFA7ACB4),
    gaugeRing = Color(0xFF16171A),
    gaugeTrack = Color(0xFF26282D),
    gaugeTick = Color(0xFF7D828A),
    glowAlpha = 0f,
    glowAlphaPressed = 0.2f,
    wordmark = "CLASSIC",
    wordmarkItalic = false,
    showAccentLines = false,
    artBackdrop = Color(0xFF1A1C20),
)

/**
 * Blue glow (0.7.0): black with electric-blue glowing edges, from the design picture Anandu's friend
 * chose. Original wording only: no Toyota names or logos.
 */
val BlueGlowTheme = AppTheme(
    key = "blue_glow",
    name = "Blue glow",
    background = Color(0xFF020306),
    backgroundWeave = Color(0xFF020306),
    card = Color(0xFF060B14),
    cardPressed = Color(0xFF0D1A2E),
    cardBorder = Color(0xFF16345C),
    accent = Color(0xFF2E8BFF),
    accentDim = Color(0xFF0B2A55),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFB9C6DA),
    gaugeRing = Color(0xFF0A1322),
    gaugeTrack = Color(0xFF15253D),
    gaugeTick = Color(0xFF7E92B2),
    glowAlpha = 0.7f,
    glowAlphaPressed = 1f,
    wordmark = "SPORT",
    wordmarkItalic = true,
    showAccentLines = false,
    artBackdrop = Color(0xFF0A1A33),
)

/** Every theme, in the order Settings shows them. */
val AllThemes: List<AppTheme> = listOf(BlueGlowTheme, SportRedTheme, ClassicBlackTheme)

/** A saved choice keeps its theme; a unit that never picked one gets Blue glow (the new design). */
fun themeByKey(key: String?): AppTheme = AllThemes.firstOrNull { it.key == key } ?: BlueGlowTheme

val LocalAppTheme = staticCompositionLocalOf { BlueGlowTheme }

@Composable
fun SportLauncherTheme(theme: AppTheme = BlueGlowTheme, content: @Composable () -> Unit) {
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
