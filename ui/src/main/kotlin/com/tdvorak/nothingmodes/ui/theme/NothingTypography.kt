package com.tdvorak.nothingmodes.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.tdvorak.nothingmodes.ui.R

/**
 * Pure Nothing Modes 3.0 typography backed by valid bundled OFL fonts:
 * - Display telemetry (32sp+ numbers): Doto (dot-matrix, tabular numerals)
 * - Body / UI / Headings: Space Grotesk (bundled variable font)
 * - Micro-labels / Data / Timestamps: Space Mono (regular + bold, tabular numerals)
 */
@OptIn(ExperimentalTextApi::class)
val Doto =
    FontFamily(
        Font(R.font.doto, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
        Font(R.font.doto, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
        Font(R.font.doto, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
        Font(R.font.doto, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
    )

@OptIn(ExperimentalTextApi::class)
val SpaceGrotesk =
    FontFamily(
        Font(
            R.font.space_grotesk,
            weight = FontWeight.Normal,
            variationSettings = FontVariation.Settings(FontVariation.weight(400)),
        ),
        Font(
            R.font.space_grotesk,
            weight = FontWeight.Medium,
            variationSettings = FontVariation.Settings(FontVariation.weight(500)),
        ),
        Font(
            R.font.space_grotesk,
            weight = FontWeight.SemiBold,
            variationSettings = FontVariation.Settings(FontVariation.weight(600)),
        ),
        Font(
            R.font.space_grotesk,
            weight = FontWeight.Bold,
            variationSettings = FontVariation.Settings(FontVariation.weight(700)),
        ),
    )

val SpaceMono =
    FontFamily(
        Font(R.font.space_mono_regular, FontWeight.Normal),
        Font(R.font.space_mono_bold, FontWeight.Bold),
    )

object NothingTypography {
    val typography =
        Typography(
            displayLarge =
                TextStyle(
                    fontFamily = Doto,
                    fontWeight = FontWeight.Bold,
                    fontSize = 64.sp,
                    lineHeight = 61.4.sp,
                    letterSpacing = (-2.56).sp,
                    fontFeatureSettings = "tnum",
                ),
            displayMedium =
                TextStyle(
                    fontFamily = Doto,
                    fontWeight = FontWeight.Bold,
                    fontSize = 48.sp,
                    lineHeight = 46.1.sp,
                    letterSpacing = (-1.92).sp,
                    fontFeatureSettings = "tnum",
                ),
            displaySmall =
                TextStyle(
                    fontFamily = Doto,
                    fontWeight = FontWeight.Bold,
                    fontSize = 32.sp,
                    lineHeight = 30.7.sp,
                    letterSpacing = (-1.28).sp,
                    fontFeatureSettings = "tnum",
                ),
            headlineLarge =
                TextStyle(
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 30.sp,
                    lineHeight = 34.sp,
                    letterSpacing = (-0.8).sp,
                ),
            headlineMedium =
                TextStyle(
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 26.sp,
                    lineHeight = 30.sp,
                    letterSpacing = (-0.6).sp,
                ),
            headlineSmall =
                TextStyle(
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 22.sp,
                    lineHeight = 26.sp,
                    letterSpacing = (-0.4).sp,
                ),
            titleLarge =
                TextStyle(
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 20.sp,
                    lineHeight = 24.sp,
                    letterSpacing = (-0.3).sp,
                ),
            titleMedium =
                TextStyle(
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.Medium,
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                    letterSpacing = (-0.1).sp,
                ),
            titleSmall =
                TextStyle(
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                    letterSpacing = 0.sp,
                ),
            bodyLarge =
                TextStyle(
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.Normal,
                    fontSize = 15.sp,
                    lineHeight = 21.sp,
                    letterSpacing = 0.sp,
                ),
            bodyMedium =
                TextStyle(
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.Normal,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    letterSpacing = 0.1.sp,
                ),
            bodySmall =
                TextStyle(
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.Normal,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    letterSpacing = 0.15.sp,
                ),
            labelLarge =
                TextStyle(
                    fontFamily = SpaceMono,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    letterSpacing = 0.6.sp,
                    fontFeatureSettings = "tnum",
                ),
            labelMedium =
                TextStyle(
                    fontFamily = SpaceMono,
                    fontWeight = FontWeight.Normal,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    letterSpacing = 0.7.sp,
                    fontFeatureSettings = "tnum",
                ),
            labelSmall =
                TextStyle(
                    fontFamily = SpaceMono,
                    fontWeight = FontWeight.Normal,
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                    letterSpacing = 0.8.sp,
                    fontFeatureSettings = "tnum",
                ),
        )
}

/** Material 3 standard typography used by the non-Nothing theme style. */
val MaterialStandardTypography: Typography =
    Typography(
        displayLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 57.sp, lineHeight = 64.sp),
        displayMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 45.sp, lineHeight = 52.sp),
        displaySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 36.sp, lineHeight = 44.sp),
        headlineLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 32.sp, lineHeight = 40.sp),
        headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 28.sp, lineHeight = 36.sp),
        headlineSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 24.sp, lineHeight = 32.sp),
        titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 22.sp, lineHeight = 28.sp),
        titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 24.sp),
        titleSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
        bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
        bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
        bodySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
        labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
        labelMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
        labelSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 16.sp),
    )

/** Theme-aware font accessors: Nothing uses bundled display fonts, Material uses system sans. */
object NothingFonts {
    @Composable
    fun doto(): FontFamily =
        if (LocalThemeStyle.current == ThemeManager.ThemeStyle.MATERIAL) FontFamily.SansSerif else Doto

    @Composable
    fun mono(): FontFamily =
        if (LocalThemeStyle.current == ThemeManager.ThemeStyle.MATERIAL) FontFamily.SansSerif else SpaceMono

    @Composable
    fun sans(): FontFamily =
        if (LocalThemeStyle.current == ThemeManager.ThemeStyle.MATERIAL) FontFamily.SansSerif else SpaceGrotesk
}
