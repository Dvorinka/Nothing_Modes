package com.tdvorak.nothingmodes.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.tdvorak.nothingmodes.ui.theme.LocalNothingDark
import com.tdvorak.nothingmodes.ui.theme.LocalThemeStyle
import com.tdvorak.nothingmodes.ui.theme.NothingColors
import com.tdvorak.nothingmodes.ui.theme.ThemeManager

/** Runtime state drawn into the picture overlay, in precedence order. */
enum class ModePictureMood { LIVE, PAUSED, ATTENTION, OFF, SCHEDULED, ARMED }

fun modePictureMood(
    isActive: Boolean,
    isPaused: Boolean,
    needsSetup: Boolean,
    isScheduled: Boolean,
    enabled: Boolean,
): ModePictureMood =
    when {
        isActive -> ModePictureMood.LIVE
        isPaused -> ModePictureMood.PAUSED
        needsSetup -> ModePictureMood.ATTENTION
        !enabled -> ModePictureMood.OFF
        isScheduled -> ModePictureMood.SCHEDULED
        else -> ModePictureMood.ARMED
    }

/**
 * Shared treatment for user-picked mode pictures: fill-crop, theme-matched
 * gradient veil, and a quiet state texture so any photo stays legible and
 * automatically reflects the mode's current state.
 */
@Composable
fun ModePictureBackdrop(
    picture: ImageBitmap,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    mood: ModePictureMood = ModePictureMood.ARMED,
) {
    val dark = LocalNothingDark.current
    val accentColor = NothingColors.accent
    val veil =
        if (dark) {
            Brush.verticalGradient(
                0f to Color.Black.copy(alpha = 0.52f),
                0.35f to Color.Black.copy(alpha = 0.44f),
                0.7f to Color.Black.copy(alpha = 0.68f),
                1f to Color.Black.copy(alpha = 0.92f),
            )
        } else {
            // Warm Paper Ink: warm charcoal keeps white content legible on light paper.
            Brush.verticalGradient(
                0f to Color(0xFF2A2018).copy(alpha = 0.58f),
                0.35f to Color(0xFF33261C).copy(alpha = 0.46f),
                0.7f to Color(0xFF221A13).copy(alpha = 0.72f),
                1f to Color(0xFF120E0A).copy(alpha = 0.94f),
            )
        }
    val offFilter =
        remember {
            ColorFilter.colorMatrix(
                ColorMatrix().apply { setToSaturation(0.22f) },
            )
        }
    Box(modifier = modifier) {
        Image(
            bitmap = picture,
            contentDescription = null,
            contentScale = contentScale,
            colorFilter = if (mood == ModePictureMood.OFF) offFilter else null,
            modifier = Modifier.matchParentSize(),
        )
        Box(
            modifier =
                Modifier
                    .matchParentSize()
                    .background(veil),
        )
        if (mood == ModePictureMood.LIVE) {
            Box(
                modifier =
                    Modifier
                        .matchParentSize()
                        .drawBehind {
                            drawRect(
                                brush =
                                    Brush.radialGradient(
                                        colors = listOf(accentColor.copy(alpha = 0.34f), Color.Transparent),
                                        center = Offset(size.width * 0.9f, size.height * 0.08f),
                                        radius = size.width * 0.85f,
                                    ),
                            )
                        },
            )
        }
        if (mood != ModePictureMood.OFF) {
            Box(
                modifier =
                    Modifier
                        .matchParentSize()
                        .modePictureTexture(mood),
            )
        }
    }
}

@Composable
private fun Modifier.modePictureTexture(mood: ModePictureMood): Modifier {
    if (LocalThemeStyle.current == ThemeManager.ThemeStyle.MATERIAL) return this
    val white = Color.White
    val amber = Color(0xFFE0A82E)
    return drawBehind {
        when (mood) {
            ModePictureMood.ARMED, ModePictureMood.LIVE -> {
                drawDotGrid(
                    color = white.copy(alpha = if (mood == ModePictureMood.LIVE) 0.18f else 0.14f),
                    spacing = 11.dp.toPx(),
                    radius = 1.dp.toPx(),
                )
            }
            ModePictureMood.PAUSED -> {
                val step = 10.dp.toPx()
                val stroke = 1.dp.toPx()
                val color = amber.copy(alpha = 0.20f)
                var x = step / 2f
                while (x < size.width) {
                    drawLine(color, Offset(x, 0f), Offset(x, size.height), strokeWidth = stroke)
                    x += step
                }
            }
            ModePictureMood.ATTENTION -> {
                val step = 9.dp.toPx()
                val stroke = 1.2.dp.toPx()
                val color = amber.copy(alpha = 0.24f)
                var x = -size.height
                while (x < size.width + size.height) {
                    drawLine(color, Offset(x, 0f), Offset(x + size.height, size.height), strokeWidth = stroke)
                    x += step
                }
            }
            ModePictureMood.SCHEDULED -> {
                val step = 7.dp.toPx()
                val stroke = 0.8.dp.toPx()
                val color = white.copy(alpha = 0.12f)
                var y = step / 2f
                while (y < size.height) {
                    drawLine(color, Offset(0f, y), Offset(size.width, y), strokeWidth = stroke)
                    y += step
                }
            }
            ModePictureMood.OFF -> Unit
        }
    }
}

private fun DrawScope.drawDotGrid(
    color: Color,
    spacing: Float,
    radius: Float,
) {
    var y = spacing / 2f
    while (y < size.height) {
        var x = spacing / 2f
        while (x < size.width) {
            drawCircle(color = color, radius = radius, center = Offset(x, y))
            x += spacing
        }
        y += spacing
    }
}
