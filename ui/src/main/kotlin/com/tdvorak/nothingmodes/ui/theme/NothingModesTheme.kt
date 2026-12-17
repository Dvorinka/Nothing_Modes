package com.tdvorak.nothingmodes.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Nothing Design System color palette.
 *
 * Dark mode: OLED black background, white data glowing.
 * Light mode: off-white paper (#F5F5F5), black ink.
 *
 * Gray scale IS the hierarchy:
 *   text-display   100% → hero numbers, headlines
 *   text-primary    90% → body text
 *   text-secondary  60% → labels, captions
 *   text-disabled   40% → disabled, hints
 *
 * Red (#FF3030) is an interrupt, not decoration. One per screen max.
 */

// ── Dark Mode ────────────────────────────────────────────────────────────────
private val NothingDark =
    darkColorScheme(
        primary = Color(0xFFFFFFFF), // text-display
        onPrimary = Color(0xFF000000), // black
        secondary = Color(0xFFE8E8E8), // text-primary
        onSecondary = Color(0xFF000000),
        tertiary = Color(0xFFFF3030), // Nothing Red accent
        onTertiary = Color(0xFFFFFFFF),
        background = Color(0xFF000000), // pure black canvas
        onBackground = Color(0xFFFFFFFF),
        surface = Color(0xFF141414), // card surfaces
        onSurface = Color(0xFFE8E8E8), // text-primary on surface
        surfaceVariant = Color(0xFF1A1A1A), // elevated / raised surfaces
        onSurfaceVariant = Color(0xFF8A8A8A), // text-secondary
        outline = Color(0xFF2B2B2B), // visible borders
        outlineVariant = Color(0xFF222222), // hairline separators
        error = Color(0xFFFF3030),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFF3A0A0A),
        onErrorContainer = Color(0xFFFF3030),
        // Neutral greys so sheets/menus stay monochrome, not Material purple.
        surfaceTint = Color(0xFF000000),
        surfaceBright = Color(0xFF242424),
        surfaceDim = Color(0xFF000000),
        surfaceContainerLowest = Color(0xFF000000),
        surfaceContainerLow = Color(0xFF0E0E0E),
        surfaceContainer = Color(0xFF141414),
        surfaceContainerHigh = Color(0xFF1A1A1A),
        surfaceContainerHighest = Color(0xFF222222),
        primaryContainer = Color(0xFF1F1F1F),
        onPrimaryContainer = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFF1F1F1F),
        onSecondaryContainer = Color(0xFFE8E8E8),
    )

// ── Light Mode ───────────────────────────────────────────────────────────────
private val NothingLight =
    lightColorScheme(
        primary = Color(0xFF000000), // text-display (black ink)
        onPrimary = Color(0xFFFFFFFF),
        secondary = Color(0xFF1A1A1A), // text-primary
        onSecondary = Color(0xFFFFFFFF),
        tertiary = Color(0xFFFF3030), // Nothing Red accent
        onTertiary = Color(0xFFFFFFFF),
        background = Color(0xFFF2F2F2), // off-white paper
        onBackground = Color(0xFF000000),
        surface = Color(0xFFFFFFFF), // white cards on off-white
        onSurface = Color(0xFF1A1A1A), // text-primary
        surfaceVariant = Color(0xFFF0F0F0), // surface-raised
        onSurfaceVariant = Color(0xFF666666), // text-secondary
        outline = Color(0xFFD4D4D4), // visible borders
        outlineVariant = Color(0xFFE3E3E3), // hairlines; must differ from the canvas
        error = Color(0xFFFF3030),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFFF0F0),
        onErrorContainer = Color(0xFFFF3030),
        surfaceTint = Color(0xFFFFFFFF),
        surfaceBright = Color(0xFFFFFFFF),
        surfaceDim = Color(0xFFE6E6E6),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFFAFAFA),
        surfaceContainer = Color(0xFFF2F2F2),
        surfaceContainerHigh = Color(0xFFEDEDED),
        surfaceContainerHighest = Color(0xFFE6E6E6),
        primaryContainer = Color(0xFFEDEDED),
        onPrimaryContainer = Color(0xFF000000),
        secondaryContainer = Color(0xFFEDEDED),
        onSecondaryContainer = Color(0xFF1A1A1A),
    )

// ── Classic Theme (curated, non-dynamic) ─────────────────────────────────────
// Soft tonal: cool-grey canvas, floating cards, one cobalt accent for state
// (active, selected, switches). Identical on every device — no wallpaper
// tinting. Every surfaceContainer slot is set so sheets and menus never fall
// back to Material's purple-tinted baseline.
private val ClassicDark =
    darkColorScheme(
        primary = Color(0xFFAABFFF),
        onPrimary = Color(0xFF0B2577),
        primaryContainer = Color(0xFF22397F),
        onPrimaryContainer = Color(0xFFDDE4FF),
        inversePrimary = Color(0xFF2C54D6),
        secondary = Color(0xFFBCC3D4),
        onSecondary = Color(0xFF262D3C),
        secondaryContainer = Color(0xFF2A2F3B),
        onSecondaryContainer = Color(0xFFDDE2EE),
        tertiary = Color(0xFFFFB77A),
        onTertiary = Color(0xFF3A1D00),
        tertiaryContainer = Color(0xFF5A2E00),
        onTertiaryContainer = Color(0xFFFFDCC2),
        background = Color(0xFF0D0E12),
        onBackground = Color(0xFFE5E7ED),
        surface = Color(0xFF17191F), // cards float one step above the canvas
        onSurface = Color(0xFFE5E7ED),
        surfaceVariant = Color(0xFF22252D),
        onSurfaceVariant = Color(0xFF9CA2B3),
        surfaceTint = Color(0xFFAABFFF),
        inverseSurface = Color(0xFFE5E7ED),
        inverseOnSurface = Color(0xFF2A2D35),
        outline = Color(0xFF3A3E4A),
        outlineVariant = Color(0xFF272A33),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
        surfaceBright = Color(0xFF2B2E36),
        surfaceDim = Color(0xFF0D0E12),
        surfaceContainerLowest = Color(0xFF08090C),
        surfaceContainerLow = Color(0xFF14161B),
        surfaceContainer = Color(0xFF1A1C22),
        surfaceContainerHigh = Color(0xFF22252C),
        surfaceContainerHighest = Color(0xFF2B2E36),
    )

private val ClassicLight =
    lightColorScheme(
        primary = Color(0xFF2C54D6),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFDDE4FF),
        onPrimaryContainer = Color(0xFF0B2577),
        inversePrimary = Color(0xFFAABFFF),
        secondary = Color(0xFF586175),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFE6E9F2),
        onSecondaryContainer = Color(0xFF1B2333),
        tertiary = Color(0xFF9A4D00),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFFFE2C7),
        onTertiaryContainer = Color(0xFF331600),
        background = Color(0xFFF2F3F7), // cool-grey canvas
        onBackground = Color(0xFF15171C),
        surface = Color(0xFFFFFFFF), // white cards float on it
        onSurface = Color(0xFF15171C),
        surfaceVariant = Color(0xFFE8EAF0),
        onSurfaceVariant = Color(0xFF5A6072),
        surfaceTint = Color(0xFF2C54D6),
        inverseSurface = Color(0xFF2A2D35),
        inverseOnSurface = Color(0xFFF0F1F5),
        outline = Color(0xFFC9CDD8),
        outlineVariant = Color(0xFFE3E5EC),
        error = Color(0xFFBA1A1A),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002),
        surfaceBright = Color(0xFFFFFFFF),
        surfaceDim = Color(0xFFDCDEE5),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF7F8FB),
        surfaceContainer = Color(0xFFF0F1F5),
        surfaceContainerHigh = Color(0xFFEAECF1),
        surfaceContainerHighest = Color(0xFFE4E6EC),
    )

private val ClassicShapes =
    Shapes(
        extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
        small = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
        medium = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
        large = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
        extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(32.dp),
    )

// ── Semantic Colors (identical in both modes) ────────────────────────────────
object NothingColors {
    private val accentConstant = Color(0xFFFF3030)
    private val accentSubtleConstant = Color(0x33FF3030)
    private val mutedConstant = Color(0xFF555555)

    /**
     * Nothing Red accent. In CLASSIC UI style this resolves to the Material 3
     * primary color so shared components read as a normal Material 3 app.
     */
    val accent
        @Composable get() =
            if (LocalUiStyle.current == ThemeManager.UiStyle.CLASSIC) {
                MaterialTheme.colorScheme.primary
            } else {
                accentConstant
            }

    val accentSubtle
        @Composable get() =
            if (LocalUiStyle.current == ThemeManager.UiStyle.CLASSIC) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                accentSubtleConstant
            }

    val interactive
        @Composable get() =
            if (LocalUiStyle.current == ThemeManager.UiStyle.CLASSIC) {
                MaterialTheme.colorScheme.primary
            } else {
                accentConstant
            }

    val interactiveLight
        @Composable get() =
            if (LocalUiStyle.current == ThemeManager.UiStyle.CLASSIC) {
                MaterialTheme.colorScheme.primary
            } else {
                accentConstant
            }

    val muted
        @Composable get() =
            if (LocalUiStyle.current == ThemeManager.UiStyle.CLASSIC) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                mutedConstant
            }
}

/**
 * The active visual language — resolved [ThemeManager.UiStyle].
 * Components may read this to degrade Nothing-specific decoration
 * (dot-matrix glyphs, hairline frames) to plain Material equivalents.
 */
val LocalUiStyle = compositionLocalOf { ThemeManager.UiStyle.NOTHING }

@Composable
fun NothingModesTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    uiStyle: ThemeManager.UiStyle = ThemeManager.UiStyle.NOTHING,
    content: @Composable () -> Unit,
) {
    if (uiStyle == ThemeManager.UiStyle.CLASSIC) {
        // Curated classic Material 3 — single cobalt accent over cool-neutral
        // surfaces. No dynamic color: identical look across all devices.
        // Geist Sans typography matches the landing page's normal style.
        val scheme = if (darkTheme) ClassicDark else ClassicLight
        CompositionLocalProvider(LocalUiStyle provides ThemeManager.UiStyle.CLASSIC) {
            MaterialTheme(
                colorScheme = scheme,
                typography = ClassicTypography.typography,
                shapes = ClassicShapes,
                content = content,
            )
        }
        return
    }
    CompositionLocalProvider(LocalUiStyle provides ThemeManager.UiStyle.NOTHING) {
        MaterialTheme(
            colorScheme = if (darkTheme) NothingDark else NothingLight,
            typography = NothingTypography.typography,
            shapes = NothingShapes.shapes,
            content = content,
        )
    }
}

/**
 * Theme wrapper that reads the persisted theme mode and UI style
 * from [ThemeManager]. AUTO style resolves to Nothing on Nothing
 * devices, classic Material everywhere else.
 */
@Composable
fun NothingModesThemeDynamic(content: @Composable () -> Unit) {
    val themeManager = ThemeManager.instance
    val mode by themeManager.mode.collectAsState()
    val uiStyle by themeManager.uiStyle.collectAsState()
    val isDark =
        when (mode) {
            ThemeManager.ThemeMode.SYSTEM -> isSystemInDarkTheme()
            ThemeManager.ThemeMode.DARK -> true
            ThemeManager.ThemeMode.LIGHT -> false
        }
    val resolvedStyle =
        when (uiStyle) {
            ThemeManager.UiStyle.AUTO ->
                if (com.tdvorak.nothingmodes.nothing.DeviceIdentity.isNothingFamily()) {
                    ThemeManager.UiStyle.NOTHING
                } else {
                    ThemeManager.UiStyle.CLASSIC
                }
            else -> uiStyle
        }
    NothingModesTheme(
        darkTheme = isDark,
        uiStyle = resolvedStyle,
        content = content,
    )
}
