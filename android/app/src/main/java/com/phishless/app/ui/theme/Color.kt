package com.phishless.app.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// ── Direction A: "Warm Daylight Sanctuary" ──────────────────────────────────
// Fixed brand palette (never overridden by wallpaper dynamic colour) so contrast
// and warning colours stay predictable and legible for older users.

private val LightBackground = Color(0xFFFAF8F4)
private val LightOnBackground = Color(0xFF191C1B)
private val LightSurface = Color(0xFFFAF8F4)
private val LightOnSurface = Color(0xFF191C1B)
private val LightSurfaceVariant = Color(0xFFF0ECE3)
private val LightOnSurfaceVariant = Color(0xFF454A48)
private val LightSurfaceContainer = Color(0xFFF2EFE8)
private val LightSurfaceContainerHigh = Color(0xFFEAE5DB)

private val LightPrimary = Color(0xFF0F5C5C)
private val LightOnPrimary = Color(0xFFFFFFFF)
private val LightPrimaryContainer = Color(0xFFCFECE9)
private val LightOnPrimaryContainer = Color(0xFF062929)

private val LightSecondary = Color(0xFF4A6B62)
private val LightOnSecondary = Color(0xFFFFFFFF)
private val LightSecondaryContainer = Color(0xFFD6E7DF)
private val LightOnSecondaryContainer = Color(0xFF142B24)

private val LightTertiary = Color(0xFF9A5800)
private val LightOnTertiary = Color(0xFFFFFFFF)
private val LightTertiaryContainer = Color(0xFFFCE8C7)
private val LightOnTertiaryContainer = Color(0xFF321A00)

private val LightError = Color(0xFFB3261E)
private val LightOnError = Color(0xFFFFFFFF)
private val LightErrorContainer = Color(0xFFFADEDC)
private val LightOnErrorContainer = Color(0xFF410E0B)

private val LightOutline = Color(0xFF727876)
private val LightOutlineVariant = Color(0xFFC8C4BA)

private val DarkBackground = Color(0xFF111514)
private val DarkOnBackground = Color(0xFFE4E8E6)
private val DarkSurface = Color(0xFF111514)
private val DarkOnSurface = Color(0xFFE4E8E6)
private val DarkSurfaceVariant = Color(0xFF232A28)
private val DarkOnSurfaceVariant = Color(0xFFBEC6C2)
private val DarkSurfaceContainer = Color(0xFF1B2120)
private val DarkSurfaceContainerHigh = Color(0xFF252D2B)

private val DarkPrimary = Color(0xFF6FD0C8)
private val DarkOnPrimary = Color(0xFF062F2E)
private val DarkPrimaryContainer = Color(0xFF0D4B4A)
private val DarkOnPrimaryContainer = Color(0xFFBFECE7)

private val DarkSecondary = Color(0xFFA2C7BA)
private val DarkOnSecondary = Color(0xFF112A23)
private val DarkSecondaryContainer = Color(0xFF2B453D)
private val DarkOnSecondaryContainer = Color(0xFFD4EAE1)

private val DarkTertiary = Color(0xFFF6B84B)
private val DarkOnTertiary = Color(0xFF3D2200)
private val DarkTertiaryContainer = Color(0xFF573400)
private val DarkOnTertiaryContainer = Color(0xFFFDE8C4)

private val DarkError = Color(0xFFF28B82)
private val DarkOnError = Color(0xFF56120E)
private val DarkErrorContainer = Color(0xFF731A14)
private val DarkOnErrorContainer = Color(0xFFFADEDC)

private val DarkOutline = Color(0xFF8B9390)
private val DarkOutlineVariant = Color(0xFF3B4441)

val PhishlessLightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary,
    onTertiary = LightOnTertiary,
    tertiaryContainer = LightTertiaryContainer,
    onTertiaryContainer = LightOnTertiaryContainer,
    error = LightError,
    onError = LightOnError,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
)

val PhishlessDarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    error = DarkError,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
)

@Immutable
data class VerdictColors(
    val safeBg: Color,
    val safeFg: Color,
    val safeBorder: Color,
    val suspiciousBg: Color,
    val suspiciousFg: Color,
    val suspiciousBorder: Color,
    val scamBg: Color,
    val scamFg: Color,
    val scamBorder: Color,
)

val LightVerdictColors = VerdictColors(
    safeBg = Color(0xFFDCF4E5),
    safeFg = Color(0xFF14522D),
    safeBorder = Color(0xFF1B6E3D),
    suspiciousBg = Color(0xFFFDF0D5),
    suspiciousFg = Color(0xFF6B3D00),
    suspiciousBorder = Color(0xFF9A5800),
    scamBg = Color(0xFFFADEDC),
    scamFg = Color(0xFF7A1914),
    scamBorder = Color(0xFFB3261E),
)

val DarkVerdictColors = VerdictColors(
    safeBg = Color(0xFF133822),
    safeFg = Color(0xFF9CE3B2),
    safeBorder = Color(0xFF6DD58C),
    suspiciousBg = Color(0xFF3D2807),
    suspiciousFg = Color(0xFFFCD286),
    suspiciousBorder = Color(0xFFF6B84B),
    scamBg = Color(0xFF491613),
    scamFg = Color(0xFFF9B8B2),
    scamBorder = Color(0xFFF28B82),
)

val LocalVerdictColors = staticCompositionLocalOf { LightVerdictColors }
