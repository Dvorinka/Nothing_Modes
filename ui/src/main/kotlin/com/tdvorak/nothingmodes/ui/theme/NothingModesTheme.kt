package com.tdvorak.nothingmodes.ui.theme

import android.app.Activity
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

/**
 * Pure Nothing Modes 3.0 color palette.
 *
 * Dark mode (OLED): #000000 canvas, #111114 matte hardware modules, white hierarchy.
 * Light mode (Warm Paper): #F3F3EF canvas, #FFFFFF modules, #111114 ink.
 *
 * Crimson (#D71921) is reserved strictly as a live or urgent signal interrupt.
 */
private val NothingDark =
    darkColorScheme(
        primary = Color(0xFFFFFFFF),
        onPrimary = Color(0xFF09090B),
        primaryContainer = Color(0xFF1A1A1F),
        onPrimaryContainer = Color(0xFFFFFFFF),
        secondary = Color(0xFFE8E8EC),
        onSecondary = Color(0xFF09090B),
        secondaryContainer = Color(0xFF1A1A1F),
        onSecondaryContainer = Color(0xFFE8E8EC),
        tertiary = Color(0xFFD71921),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFF330C0E),
        onTertiaryContainer = Color(0xFFFF6B70),
        background = Color(0xFF000000),
        onBackground = Color(0xFFFFFFFF),
        surface = Color(0xFF111114),
        onSurface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFF1A1A1F),
        onSurfaceVariant = Color(0xFF94949C),
        outline = Color(0xFF2C2C34),
        outlineVariant = Color(0xFF1E1E24),
        error = Color(0xFFD71921),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFF330C0E),
        onErrorContainer = Color(0xFFFF6B70),
        inverseSurface = Color(0xFFFFFFFF),
        inverseOnSurface = Color(0xFF09090B),
        surfaceTint = Color(0xFF000000),
        surfaceBright = Color(0xFF24242B),
        surfaceDim = Color(0xFF000000),
        surfaceContainerLowest = Color(0xFF000000),
        surfaceContainerLow = Color(0xFF0C0C0F),
        surfaceContainer = Color(0xFF111114),
        surfaceContainerHigh = Color(0xFF1A1A1F),
        surfaceContainerHighest = Color(0xFF24242B),
    )

private val NothingLight =
    lightColorScheme(
        primary = Color(0xFF111114),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFEAEAE4),
        onPrimaryContainer = Color(0xFF111114),
        secondary = Color(0xFF1E1E24),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFEAEAE4),
        onSecondaryContainer = Color(0xFF111114),
        tertiary = Color(0xFFD71921),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFFCE8E9),
        onTertiaryContainer = Color(0xFFD71921),
        background = Color(0xFFF3F3EF),
        onBackground = Color(0xFF111114),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF111114),
        surfaceVariant = Color(0xFFEAEAE4),
        onSurfaceVariant = Color(0xFF62626A),
        outline = Color(0xFFCCCCC4),
        outlineVariant = Color(0xFFE2E2DA),
        error = Color(0xFFD71921),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFCE8E9),
        onErrorContainer = Color(0xFFD71921),
        inverseSurface = Color(0xFF111114),
        inverseOnSurface = Color(0xFFFFFFFF),
        surfaceTint = Color(0xFFFFFFFF),
        surfaceBright = Color(0xFFFFFFFF),
        surfaceDim = Color(0xFFE2E2DA),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF8F8F5),
        surfaceContainer = Color(0xFFF3F3EF),
        surfaceContainerHigh = Color(0xFFEAEAE4),
        surfaceContainerHighest = Color(0xFFDFDFD8),
    )

val LocalNothingDark = compositionLocalOf { true }
val LocalThemeStyle = compositionLocalOf { ThemeManager.ThemeStyle.NOTHING }
val LocalMaterialPalette = compositionLocalOf { MaterialPalette.CRIMSON }

/** Theme-aware semantic tokens for Nothing Modes 3.0 and the Material style. */
object NothingColors {
    val accent: Color
        @Composable
        @ReadOnlyComposable
        get() =
            if (LocalThemeStyle.current == ThemeManager.ThemeStyle.MATERIAL) {
                MaterialTheme.colorScheme.primary
            } else {
                Color(0xFFD71921)
            }

    val accentSubtle: Color
        @Composable
        @ReadOnlyComposable
        get() =
            if (LocalThemeStyle.current == ThemeManager.ThemeStyle.MATERIAL) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                if (LocalNothingDark.current) Color(0x29D71921) else Color(0x1CD71921)
            }

    val cardIconTint: Color
        @Composable
        @ReadOnlyComposable
        get() =
            if (LocalThemeStyle.current == ThemeManager.ThemeStyle.MATERIAL) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurface
            }

    val success: Color
        @Composable
        @ReadOnlyComposable
        get() = if (LocalNothingDark.current) Color(0xFF38B268) else Color(0xFF26874C)

    val successSubtle: Color
        @Composable
        @ReadOnlyComposable
        get() = if (LocalNothingDark.current) Color(0x2638B268) else Color(0x1F26874C)

    val warning: Color
        @Composable
        @ReadOnlyComposable
        get() = if (LocalNothingDark.current) Color(0xFFE0A82E) else Color(0xFFB27E12)

    val warningSubtle: Color
        @Composable
        @ReadOnlyComposable
        get() = if (LocalNothingDark.current) Color(0x29E0A82E) else Color(0x24B27E12)

    val muted: Color
        @Composable
        @ReadOnlyComposable
        get() =
            if (LocalThemeStyle.current == ThemeManager.ThemeStyle.MATERIAL) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                if (LocalNothingDark.current) Color(0xFF77777F) else Color(0xFF6A6A72)
            }

    val dockBg: Color
        @Composable
        @ReadOnlyComposable
        get() =
            if (LocalThemeStyle.current == ThemeManager.ThemeStyle.MATERIAL) {
                MaterialTheme.colorScheme.surfaceContainer
            } else {
                if (LocalNothingDark.current) Color(0xFF141418) else Color(0xFFFFFFFF)
            }

    val sheetScrim: Color
        @Composable
        @ReadOnlyComposable
        get() = if (LocalNothingDark.current) Color(0xB8000000) else Color(0x6B111114)

    val popoverBg: Color
        @Composable
        @ReadOnlyComposable
        get() =
            if (LocalThemeStyle.current == ThemeManager.ThemeStyle.MATERIAL) {
                MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
                if (LocalNothingDark.current) Color(0xFF18181D) else Color(0xFFFFFFFF)
            }

    val switchOffTrack: Color
        @Composable
        @ReadOnlyComposable
        get() =
            if (LocalThemeStyle.current == ThemeManager.ThemeStyle.MATERIAL) {
                MaterialTheme.colorScheme.surfaceContainerHighest
            } else {
                if (LocalNothingDark.current) Color(0xFF27272E) else Color(0xFFD9D9D1)
            }

    val switchOffThumb: Color
        @Composable
        @ReadOnlyComposable
        get() =
            if (LocalThemeStyle.current == ThemeManager.ThemeStyle.MATERIAL) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                if (LocalNothingDark.current) Color(0xFF8A8A94) else Color(0xFF6E6E76)
            }

    val invSub: Color
        @Composable
        @ReadOnlyComposable
        get() = if (LocalNothingDark.current) Color(0xFF5A5A63) else Color(0xFF9B9BA3)

    val invPill: Color
        @Composable
        @ReadOnlyComposable
        get() = if (LocalNothingDark.current) Color(0xFFECECE7) else Color(0xFF25252C)

    val invDotOff: Color
        @Composable
        @ReadOnlyComposable
        get() = if (LocalNothingDark.current) Color(0x2409090B) else Color(0x33FFFFFF)

    val dotGrid: Color
        @Composable
        @ReadOnlyComposable
        get() = if (LocalNothingDark.current) Color(0x17FFFFFF) else Color(0x17000000)

    val line: Color
        @Composable
        @ReadOnlyComposable
        get() =
            if (LocalThemeStyle.current == ThemeManager.ThemeStyle.MATERIAL) {
                MaterialTheme.colorScheme.outlineVariant
            } else {
                if (LocalNothingDark.current) Color(0x14FFFFFF) else Color(0x14000000)
            }

    val lineStrong: Color
        @Composable
        @ReadOnlyComposable
        get() =
            if (LocalThemeStyle.current == ThemeManager.ThemeStyle.MATERIAL) {
                MaterialTheme.colorScheme.outline
            } else {
                if (LocalNothingDark.current) Color(0x29FFFFFF) else Color(0x29000000)
            }

    val interactive: Color
        @Composable
        @ReadOnlyComposable
        get() = accent

    val interactiveLight: Color
        @Composable
        @ReadOnlyComposable
        get() = accent
}

@Composable
fun NothingModesTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    themeStyle: ThemeManager.ThemeStyle = LocalThemeStyle.current,
    materialPalette: MaterialPalette = LocalMaterialPalette.current,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val materialStyle = themeStyle == ThemeManager.ThemeStyle.MATERIAL
    val view = LocalView.current
    val colorScheme =
        remember(darkTheme, materialStyle, materialPalette, context) {
            if (materialStyle) {
                MaterialPalettes.scheme(context, materialPalette, darkTheme)
            } else {
                if (darkTheme) NothingDark else NothingLight
            }
        }
    if (!view.isInEditMode) {
        LaunchedEffect(view, darkTheme) {
            var ctx = view.context
            while (ctx is ContextWrapper) {
                if (ctx is Activity) break
                ctx = ctx.baseContext
            }
            val window = (ctx as? Activity)?.window ?: return@LaunchedEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }
    CompositionLocalProvider(
        LocalNothingDark provides darkTheme,
        LocalThemeStyle provides themeStyle,
        LocalMaterialPalette provides materialPalette,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = if (materialStyle) MaterialStandardTypography else NothingTypography.typography,
            shapes = if (materialStyle) Shapes() else NothingShapes.shapes,
            content = content,
        )
    }
}

/** Material style raises cards by a single tonal step; Nothing stays flat. */
@Composable
@ReadOnlyComposable
fun nothingCardTonalElevation(): Dp =
    if (LocalThemeStyle.current == ThemeManager.ThemeStyle.MATERIAL) 2.dp else 0.dp

/** Cards trade the Nothing 24/28dp radii for tighter Material 3 Expressive shapes. */
@Composable
@ReadOnlyComposable
fun themeCardShape(
    large: Boolean = false,
    compact: Boolean = false,
): Shape =
    if (LocalThemeStyle.current == ThemeManager.ThemeStyle.MATERIAL) {
        RoundedCornerShape(
            when {
                large -> 24.dp
                compact -> 16.dp
                else -> 20.dp
            },
        )
    } else {
        when {
            large -> NothingShapes.cardLarge
            compact -> NothingShapes.cardCompact
            else -> NothingShapes.card
        }
    }

/** Reads persisted dark/light/system preference from [ThemeManager]. */
@Composable
fun NothingModesThemeDynamic(content: @Composable () -> Unit) {
    val mode by ThemeManager.instance.mode.collectAsState()
    val style by ThemeManager.instance.style.collectAsState()
    val materialPalette by ThemeManager.instance.materialPalette.collectAsState()
    val isDark =
        when (mode) {
            ThemeManager.ThemeMode.SYSTEM -> isSystemInDarkTheme()
            ThemeManager.ThemeMode.DARK -> true
            ThemeManager.ThemeMode.LIGHT -> false
        }
    NothingModesTheme(
        darkTheme = isDark,
        themeStyle = style,
        materialPalette = materialPalette,
        content = content,
    )
}
