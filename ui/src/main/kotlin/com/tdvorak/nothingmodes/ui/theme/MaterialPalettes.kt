package com.tdvorak.nothingmodes.ui.theme

import android.content.Context
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import kotlin.math.abs

/**
 * Selectable Material 3 color systems. CURATED palettes give the Material style
 * a confident, consistent look; WALLPAPER derives a refined seed from the
 * Android 12+ dynamic system palette instead of inheriting every pastel role.
 */
enum class MaterialPalette(
    val seedHue: Float,
    val saturation: Float,
    val tertiaryShift: Float,
) {
    WALLPAPER(-1f, 0f, 42f),
    CRIMSON(356f, 0.74f, 38f),
    OCEAN(204f, 0.64f, 44f),
    FOREST(148f, 0.54f, 52f),
    AMBER(32f, 0.76f, -48f),
    VIOLET(266f, 0.60f, 46f),
    ROSE(336f, 0.62f, 42f),
    GRAPHITE(220f, 0.08f, 0f),
}

object MaterialPalettes {
    /** Whether Android provides a system dynamic palette to seed WALLPAPER from. */
    fun wallpaperAvailable(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    /**
     * Builds a complete Material color scheme for [palette] and [darkTheme].
     * For WALLPAPER, [wallpaperSeed] carries the current system dynamic primary.
     */
    fun scheme(
        palette: MaterialPalette,
        darkTheme: Boolean,
        wallpaperSeed: Color? = null,
    ): ColorScheme {
        val hue: Float
        val saturation: Float
        val tertiaryShift: Float
        if (palette == MaterialPalette.WALLPAPER && wallpaperSeed != null) {
            val seedHsl = rgbToHsl(wallpaperSeed)
            hue = seedHsl[0]
            saturation = seedHsl[1].coerceIn(0.30f, 0.72f)
            tertiaryShift = palette.tertiaryShift
        } else {
            // Fall back to a curated palette if the wallpaper seed is unavailable.
            val fallback = if (palette == MaterialPalette.WALLPAPER) MaterialPalette.CRIMSON else palette
            hue = fallback.seedHue
            saturation = fallback.saturation
            tertiaryShift = fallback.tertiaryShift
        }
        return paletteScheme(darkTheme, hue, saturation, tertiaryShift)
    }

    /** Resolves WALLPAPER from the current Android dynamic palette, then builds the scheme. */
    fun scheme(
        context: Context,
        palette: MaterialPalette,
        darkTheme: Boolean,
    ): ColorScheme {
        val wallpaperSeed =
            if (palette == MaterialPalette.WALLPAPER && wallpaperAvailable()) {
                val dynamic =
                    if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
                dynamic.primary
            } else {
                null
            }
        return scheme(palette, darkTheme, wallpaperSeed)
    }

    private fun paletteScheme(
        darkTheme: Boolean,
        hue: Float,
        saturation: Float,
        tertiaryShift: Float,
    ): ColorScheme {
        val h = normalizeHue(hue)
        val s = saturation.coerceIn(0.04f, 0.90f)
        val th = normalizeHue(h + tertiaryShift)
        return if (darkTheme) {
            val primary = hsl(h, s * 0.95f, 0.73f)
            darkColorScheme(
                primary = primary,
                onPrimary = hsl(h, s * 0.65f, 0.14f),
                primaryContainer = hsl(h, s * 0.72f, 0.28f),
                onPrimaryContainer = hsl(h, s * 0.35f, 0.94f),
                inversePrimary = hsl(h, s * 0.80f, 0.40f),
                secondary = hsl(h + 8f, s * 0.35f, 0.74f),
                onSecondary = hsl(h, s * 0.35f, 0.14f),
                secondaryContainer = hsl(h, s * 0.28f, 0.28f),
                onSecondaryContainer = hsl(h, s * 0.35f, 0.92f),
                tertiary = hsl(th, s * 0.75f, 0.75f),
                onTertiary = hsl(th, s * 0.55f, 0.14f),
                tertiaryContainer = hsl(th, s * 0.60f, 0.30f),
                onTertiaryContainer = hsl(th, s * 0.35f, 0.94f),
                background = hsl(h, 0.13f, 0.050f),
                onBackground = hsl(h, 0.05f, 0.96f),
                surface = hsl(h, 0.11f, 0.105f),
                onSurface = hsl(h, 0.05f, 0.96f),
                surfaceVariant = hsl(h, 0.10f, 0.20f),
                onSurfaceVariant = hsl(h, 0.10f, 0.75f),
                surfaceTint = primary,
                inverseSurface = hsl(h, 0.06f, 0.92f),
                inverseOnSurface = hsl(h, 0.10f, 0.14f),
                error = Color(0xFFFFB4AB),
                onError = Color(0xFF690005),
                errorContainer = Color(0xFF93000A),
                onErrorContainer = Color(0xFFFFDAD6),
                outline = hsl(h, 0.08f, 0.44f),
                outlineVariant = hsl(h, 0.09f, 0.27f),
                scrim = Color(0xFF000000),
                surfaceBright = hsl(h, 0.10f, 0.30f),
                surfaceDim = hsl(h, 0.13f, 0.058f),
                surfaceContainerLowest = hsl(h, 0.12f, 0.070f),
                surfaceContainerLow = hsl(h, 0.11f, 0.095f),
                surfaceContainer = hsl(h, 0.11f, 0.125f),
                surfaceContainerHigh = hsl(h, 0.10f, 0.17f),
                surfaceContainerHighest = hsl(h, 0.09f, 0.22f),
            )
        } else {
            val primary = hsl(h, s * 0.95f, 0.34f)
            lightColorScheme(
                primary = primary,
                onPrimary = hsl(h, s * 0.25f, 0.99f),
                primaryContainer = hsl(h, s * 0.65f, 0.90f),
                onPrimaryContainer = hsl(h, s * 0.75f, 0.16f),
                inversePrimary = hsl(h, s * 0.80f, 0.80f),
                secondary = hsl(h + 8f, s * 0.38f, 0.34f),
                onSecondary = hsl(h, s * 0.25f, 0.99f),
                secondaryContainer = hsl(h + 8f, s * 0.28f, 0.89f),
                onSecondaryContainer = hsl(h, s * 0.50f, 0.17f),
                tertiary = hsl(th, s * 0.70f, 0.34f),
                onTertiary = hsl(th, s * 0.25f, 0.99f),
                tertiaryContainer = hsl(th, s * 0.55f, 0.90f),
                onTertiaryContainer = hsl(th, s * 0.65f, 0.17f),
                background = hsl(h, 0.20f, 0.968f),
                onBackground = hsl(h, 0.20f, 0.11f),
                surface = hsl(h, 0.12f, 0.992f),
                onSurface = hsl(h, 0.20f, 0.11f),
                surfaceVariant = hsl(h, 0.13f, 0.90f),
                onSurfaceVariant = hsl(h, 0.12f, 0.34f),
                surfaceTint = primary,
                inverseSurface = hsl(h, 0.16f, 0.12f),
                inverseOnSurface = hsl(h, 0.06f, 0.95f),
                error = Color(0xFFBA1A1A),
                onError = Color(0xFFFFFFFF),
                errorContainer = Color(0xFFFFDAD6),
                onErrorContainer = Color(0xFF410002),
                outline = hsl(h, 0.10f, 0.50f),
                outlineVariant = hsl(h, 0.14f, 0.80f),
                scrim = Color(0xFF000000),
                surfaceBright = hsl(h, 0.10f, 0.995f),
                surfaceDim = hsl(h, 0.15f, 0.885f),
                surfaceContainerLowest = hsl(h, 0.08f, 0.995f),
                surfaceContainerLow = hsl(h, 0.14f, 0.965f),
                surfaceContainer = hsl(h, 0.14f, 0.94f),
                surfaceContainerHigh = hsl(h, 0.13f, 0.912f),
                surfaceContainerHighest = hsl(h, 0.12f, 0.88f),
            )
        }
    }

    private fun normalizeHue(hue: Float): Float = ((hue % 360f) + 360f) % 360f

    /** HSL -> sRGB, where hue is degrees and saturation/lightness are 0..1. */
    private fun hsl(hue: Float, saturation: Float, lightness: Float): Color {
        val h = normalizeHue(hue)
        val s = saturation.coerceIn(0f, 1f)
        val l = lightness.coerceIn(0f, 1f)
        val c = (1f - abs(2f * l - 1f)) * s
        val x = c * (1f - abs(((h / 60f) % 2f) - 1f))
        val m = l - c / 2f
        val (r, g, b) =
            when {
                h < 60f -> Triple(c, x, 0f)
                h < 120f -> Triple(x, c, 0f)
                h < 180f -> Triple(0f, c, x)
                h < 240f -> Triple(0f, x, c)
                h < 300f -> Triple(x, 0f, c)
                else -> Triple(c, 0f, x)
            }
        return Color(
            red = (r + m).coerceIn(0f, 1f),
            green = (g + m).coerceIn(0f, 1f),
            blue = (b + m).coerceIn(0f, 1f),
            alpha = 1f,
        )
    }

    /** sRGB -> HSL as [hueDegrees, saturation, lightness]. */
    private fun rgbToHsl(color: Color): FloatArray {
        val r = color.red.coerceIn(0f, 1f)
        val g = color.green.coerceIn(0f, 1f)
        val b = color.blue.coerceIn(0f, 1f)
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val delta = max - min
        val l = (max + min) / 2f
        if (delta == 0f) return floatArrayOf(0f, 0f, l)
        val s = delta / (1f - abs(2f * l - 1f))
        val hue =
            when (max) {
                r -> 60f * (((g - b) / delta) % 6f)
                g -> 60f * (((b - r) / delta) + 2f)
                else -> 60f * (((r - g) / delta) + 4f)
            }
        return floatArrayOf(normalizeHue(hue), s, l)
    }
}
