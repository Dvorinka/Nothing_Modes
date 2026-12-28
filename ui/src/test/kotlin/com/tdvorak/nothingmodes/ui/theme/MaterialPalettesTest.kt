package com.tdvorak.nothingmodes.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MaterialPalettesTest {
    @Test
    fun `every palette builds readable light and dark schemes`() {
        MaterialPalette.entries.forEach { palette ->
            listOf(false, true).forEach { dark ->
                val scheme = MaterialPalettes.scheme(palette, dark)
                assertTrue("$palette dark=$dark primary", scheme.primary.alpha == 1f)
                assertTrue("$palette dark=$dark background", scheme.background.alpha == 1f)
                assertContrast("$palette dark=$dark primary/onPrimary", scheme.primary, scheme.onPrimary, 4.5f)
                assertContrast("$palette dark=$dark surface/onSurface", scheme.surface, scheme.onSurface, 4.5f)
                assertContrast(
                    "$palette dark=$dark primaryContainer/onPrimaryContainer",
                    scheme.primaryContainer,
                    scheme.onPrimaryContainer,
                    4.5f,
                )
                assertContrast(
                    "$palette dark=$dark secondaryContainer/onSecondaryContainer",
                    scheme.secondaryContainer,
                    scheme.onSecondaryContainer,
                    4.5f,
                )
            }
        }
    }

    @Test
    fun `curated palettes are visually distinct`() {
        val primaries = MaterialPalette.entries
            .filter { it != MaterialPalette.WALLPAPER }
            .map { MaterialPalettes.scheme(it, true).primary }
        assertEquals(primaries.size, primaries.map { it.value }.distinct().size)
    }

    @Test
    fun `wallpaper palette seeds from supplied color without copying its raw scheme`() {
        val seed = Color(0xFF1E88E5)
        val wallpaper = MaterialPalettes.scheme(MaterialPalette.WALLPAPER, true, seed)
        val crimson = MaterialPalettes.scheme(MaterialPalette.CRIMSON, true)
        assertNotEquals(crimson.primary, wallpaper.primary)
        assertTrue(wallpaper.primary.alpha == 1f)
        assertContrast("wallpaper primary/onPrimary", wallpaper.primary, wallpaper.onPrimary, 4.5f)
    }

    @Test
    fun `wallpaper falls back to curated crimson when no seed is available`() {
        val wallpaper = MaterialPalettes.scheme(MaterialPalette.WALLPAPER, false, null)
        val crimson = MaterialPalettes.scheme(MaterialPalette.CRIMSON, false)
        assertEquals(crimson.primary, wallpaper.primary)
        assertEquals(crimson.background, wallpaper.background)
    }

    private fun assertContrast(label: String, a: Color, b: Color, minimum: Float) {
        val ratio = contrastRatio(a, b)
        assertTrue("$label contrast $ratio below $minimum", ratio >= minimum)
    }

    private fun contrastRatio(a: Color, b: Color): Float {
        val la = luminance(a)
        val lb = luminance(b)
        val lighter = maxOf(la, lb)
        val darker = minOf(la, lb)
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    private fun luminance(color: Color): Float {
        fun linearize(c: Float): Float =
            if (c <= 0.04045f) c / 12.92f else ((c + 0.055f) / 1.055f).pow(2.4f)
        return 0.2126f * linearize(color.red) +
            0.7152f * linearize(color.green) +
            0.0722f * linearize(color.blue)
    }
}
