package com.tdvorak.nothingmodes.ui.components

import com.tdvorak.nothingmodes.strings.R as StringsR
import androidx.compose.ui.res.stringResource
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.isGlyphAction
import com.tdvorak.nothingmodes.nothing.GlyphIconLibrary
import com.tdvorak.nothingmodes.nothing.GlyphRasterizer
import com.tdvorak.nothingmodes.nothing.MusicGlyphRenderer
import com.tdvorak.nothingmodes.ui.theme.NothingColors
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingShapes
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private const val GRID = 25
private const val GRID_PIXELS = GRID * GRID
private val LED_OFF = Color(0xFF1B1B1B)
private val LED_ON = Color(0xFFEDEDED)
private val PREVIEW_BG = Color(0xFF060606)
private const val LED_BRIGHT_MAX = 4095

/**
 * A WYSIWYG preview of a glyph action rendered on a 25x25 LED grid like the
 * real Glyph Matrix — the frames come from the app's own rasterizer and icon
 * library, so the preview is what the hardware will show.
 */
@Composable
fun GlyphMatrixPreview(
    action: Action,
    modifier: Modifier = Modifier,
) {
    val animated =
        action is Action.GlyphMusic || action is Action.GlyphAnimate ||
            action is Action.GlyphPreset
    val phase by
        rememberInfiniteTransition(label = "glyph").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec =
                infiniteRepeatable(
                    animation = tween(1600, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                ),
            label = "glyph-phase",
        )
    // Static frames are rasterized once per action; animated ones are drawn per frame.
    val staticFrame = remember(action) { if (animated) null else matrixFrame(action, 0f) }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(StringsR.string.glyph_matrix_preview),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = NothingFonts.mono(),
            )
            if (animated) {
                Text(
                    text = "  • " + stringResource(StringsR.string.glyph_matrix_live),
                    style = MaterialTheme.typography.labelSmall,
                    color = NothingColors.accent,
                    fontFamily = NothingFonts.mono(),
                )
            }
        }
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(top = NothingSpacing.xs)
                    .aspectRatio(1f)
                    .clip(NothingShapes.input)
                    .background(PREVIEW_BG)
                    .border(1.dp, MaterialTheme.colorScheme.outline, NothingShapes.input),
        ) {
            Canvas(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(NothingSpacing.lg),
            ) {
                val frame = staticFrame ?: matrixFrame(action, phase)
                val cell = min(size.width, size.height) / GRID
                val center = size.minDimension / 2f
                val radius = size.minDimension / 2f
                for (y in 0 until GRID) {
                    for (x in 0 until GRID) {
                        val cx = (x + 0.5f) * cell
                        val cy = (y + 0.5f) * cell
                        // The matrix is a disc — skip dots outside it.
                        if (sqrt((cx - center) * (cx - center) + (cy - center) * (cy - center)) > radius) continue
                        val argb = frame[y * GRID + x]
                        val color = if (argb == 0) LED_OFF else Color(argb)
                        drawCircle(color = color, radius = cell * 0.34f, center = Offset(cx, cy))
                    }
                }
            }
        }
    }
}

/** Builds the 25x25 ARGB frame for [action]; [phase] is 0..1 for animated actions. */
private fun matrixFrame(
    action: Action,
    phase: Float,
): IntArray =
    when (action) {
        is Action.SetGlyphMatrix -> {
            val colors = action.colors
            if (action.restore || colors.isNullOrEmpty()) {
                IntArray(GRID_PIXELS)
            } else {
                IntArray(GRID_PIXELS) { i ->
                    val v = colors.getOrElse(i) { 0 }
                    when {
                        v <= 0 -> 0
                        v <= LED_BRIGHT_MAX ->
                            // Brightness values 1..4095 → white LED scaled.
                            (0xFF000000.toInt() or scaleWhite(v / LED_BRIGHT_MAX.toFloat()))
                        else -> 0xFF000000.toInt() or (v and 0xFFFFFF)
                    }
                }
            }
        }
        is Action.GlyphText -> rasterized(action.text.take(8), 0.5f)
        is Action.GlyphScrollingText -> rasterized(action.text.take(5), 0.6f)
        is Action.GlyphIcon -> iconFrame(action.name)
        is Action.GlyphNumber -> dotMatrixText(action.number.coerceIn(0, 99).toString())
        is Action.GlyphCountdown -> {
            val s = action.seconds.coerceIn(1, 599)
            dotMatrixText(String.format("%d:%02d", s / 60, s % 60))
        }
        is Action.GlyphPreset -> {
            // Named presets are animations on hardware — breathe the frame so
            // the preview reads as motion, not a frozen icon.
            val base =
                GlyphIconLibrary.frameFor(action.preset)?.toArgb()
                    ?: rasterized(action.preset.take(1).uppercase(), 0.6f)
            val level = 0.55f + 0.45f * abs(sin(phase * 2 * Math.PI)).toFloat()
            IntArray(GRID_PIXELS) { i ->
                if (base[i] == 0) 0 else 0xFF000000.toInt() or scaleWhite(level)
            }
        }
        is Action.GlyphProgress -> progressFrame(action.progress, action.reverse)
        is Action.GlyphMusic -> musicFrame(action.style, phase)
        is Action.GlyphAnimate -> breatheFrame(phase)
        is Action.SetGlyph -> stripeFrame(action)
        is Action.GlyphTurnOff -> IntArray(GRID_PIXELS)
        is Action.Conditional -> matrixFrame(action.action, phase)
        is Action.Group ->
            action.actions.firstOrNull { it.isGlyphAction }
                ?.let { matrixFrame(it, phase) }
                ?: IntArray(GRID_PIXELS)
        else -> IntArray(GRID_PIXELS)
    }

private fun rasterized(
    text: String,
    fontScale: Float,
): IntArray {
    val t = text.ifBlank { "·" }
    return runCatching { GlyphRasterizer.rasterize(t, GRID, fontScale).toArgb() }
        .getOrElse { IntArray(GRID_PIXELS) }
}

private fun iconFrame(name: String): IntArray =
    GlyphIconLibrary.frameFor(name)?.toArgb()
        ?: rasterized(name.take(1).uppercase(), 0.6f)

/** 5x7 dot-matrix glyphs — the same font Nothing's countdown uses on hardware.
 *  Far crisper on a 25x25 grid than downscaled system text. */
private val DOT_FONT =
    mapOf(
        '0' to arrayOf("01110", "10001", "10011", "10101", "11001", "10001", "01110"),
        '1' to arrayOf("00100", "01100", "00100", "00100", "00100", "00100", "01110"),
        '2' to arrayOf("01110", "10001", "00001", "00010", "00100", "01000", "11111"),
        '3' to arrayOf("11111", "00010", "00100", "00010", "00001", "10001", "01110"),
        '4' to arrayOf("00010", "00110", "01010", "10010", "11111", "00010", "00010"),
        '5' to arrayOf("11111", "10000", "11110", "00001", "00001", "10001", "01110"),
        '6' to arrayOf("00110", "01000", "10000", "11110", "10001", "10001", "01110"),
        '7' to arrayOf("11111", "00001", "00010", "00100", "01000", "01000", "01000"),
        '8' to arrayOf("01110", "10001", "10001", "01110", "10001", "10001", "01110"),
        '9' to arrayOf("01110", "10001", "10001", "01111", "00001", "00010", "01100"),
        ':' to arrayOf("00", "10", "00", "00", "10", "00", "00"),
        '-' to arrayOf("00000", "00000", "00000", "11111", "00000", "00000", "00000"),
    )

private const val DOT_HEIGHT = 7
private const val DOT_SPACING = 2

/** Renders [text] (digits, colon, minus) in the dot font, centered on the grid.
 *  Falls back to the generic rasterizer for any other characters. */
private fun dotMatrixText(text: String): IntArray {
    if (text.any { it !in DOT_FONT }) return rasterized(text, 0.55f)
    val widths = text.map { DOT_FONT.getValue(it)[0].length }
    val totalW = widths.sum() + DOT_SPACING * (text.length - 1)
    val x0 = (GRID - totalW) / 2
    val y0 = (GRID - DOT_HEIGHT) / 2
    val out = IntArray(GRID_PIXELS)
    var x = x0
    text.forEachIndexed { i, ch ->
        val rows = DOT_FONT.getValue(ch)
        rows.forEachIndexed { dy, row ->
            row.forEachIndexed { dx, c ->
                if (c == '1') out[(y0 + dy) * GRID + (x + dx)] = 0xFFEDEDED.toInt()
            }
        }
        x += row0Width(rows) + DOT_SPACING
    }
    return out
}

private fun row0Width(rows: Array<String>) = rows[0].length

/** Rasterizer output (0/4095) → ARGB white LED. */
private fun IntArray.toArgb(): IntArray =
    IntArray(size) { i -> if (this[i] > 0) 0xFFEDEDED.toInt() else 0 }

private fun scaleWhite(intensity: Float): Int {
    val v = (intensity * 255).coerceIn(0f, 255f).toInt()
    return (v shl 16) or (v shl 8) or v
}

/** Nothing's progress mode fills the matrix bottom-up like a gauge. */
private fun progressFrame(
    progress: Int,
    reverse: Boolean,
): IntArray {
    val litRows = ((GRID * progress.coerceIn(0, 100)) / 100f)
    return IntArray(GRID_PIXELS) { i ->
        val row = i / GRID
        val lit = if (reverse) row < litRows else row >= GRID - litRows
        if (lit) 0xFFEDEDED.toInt() else 0
    }
}

/** Live audio isn't available in a preview — synthesize a wave/bands pair from
 *  [phase] and run it through the real MusicGlyphRenderer, so every style
 *  renders exactly as the hardware will draw it. */
private fun musicFrame(
    style: String,
    phase: Float,
): IntArray {
    val t = phase * 2 * Math.PI
    val wave =
        FloatArray(GRID) { x ->
            (sin(t + x * 0.55) * 0.55f + sin(t * 1.7 + x * 1.3) * 0.35f)
                .toFloat()
                .coerceIn(-1f, 1f)
        }
    val bands =
        FloatArray(GRID) { x ->
            (0.15f + 0.85f * abs(sin(t * 0.75 + x * 0.42))).toFloat()
        }
    val frame =
        MusicGlyphRenderer.render(
            style = style,
            wave = wave,
            bands = bands,
            size = GRID,
            tick = (phase * 120).toInt(),
        )
    // Renderer output is 0..255 brightness — map to LED ARGB.
    return IntArray(GRID_PIXELS) { i ->
        if (frame[i] <= 0) 0 else 0xFF000000.toInt() or scaleWhite(frame[i] / 255f)
    }
}

/** Breathing pulse over the whole matrix. */
private fun breatheFrame(phase: Float): IntArray {
    val level = 0.25f + 0.75f * abs(sin(phase * 2 * Math.PI)).toFloat()
    val argb = 0xFF000000.toInt() or scaleWhite(level)
    return IntArray(GRID_PIXELS) { argb }
}

/** The light stripe (Phone 1/2) is not the matrix — render it as lit segments. */
private fun stripeFrame(action: Action.SetGlyph): IntArray {
    if (!action.on) return IntArray(GRID_PIXELS)
    val out = IntArray(GRID_PIXELS)
    // Five horizontal "zones" like the physical stripe segments.
    for (z in 0 until 5) {
        val y = 3 + z * 5
        for (x in 6 until GRID - 6) {
            out[y * GRID + x] = 0xFFEDEDED.toInt()
            out[(y + 1) * GRID + x] = 0xFFEDEDED.toInt()
        }
    }
    return out
}
