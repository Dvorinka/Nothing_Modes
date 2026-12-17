package com.tdvorak.nothingmodes.ui.util

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt

/** Integer source-image rectangle selected by the interactive wallpaper cropper. */
data class WallpaperCropRect(
    val left: Int,
    val top: Int,
    val width: Int,
    val height: Int,
)

data class WallpaperCropOffset(
    val x: Float,
    val y: Float,
)

object WallpaperCropMath {
    fun coverScale(
        imageWidth: Int,
        imageHeight: Int,
        frameWidth: Float,
        frameHeight: Float,
    ): Float {
        require(imageWidth > 0 && imageHeight > 0 && frameWidth > 0f && frameHeight > 0f)
        return max(frameWidth / imageWidth, frameHeight / imageHeight)
    }

    fun clampedOffset(
        offset: WallpaperCropOffset,
        imageWidth: Int,
        imageHeight: Int,
        frameWidth: Float,
        frameHeight: Float,
        zoom: Float,
    ): WallpaperCropOffset {
        val scale = coverScale(imageWidth, imageHeight, frameWidth, frameHeight) * zoom
        val maxX = ((imageWidth * scale - frameWidth) / 2f).coerceAtLeast(0f)
        val maxY = ((imageHeight * scale - frameHeight) / 2f).coerceAtLeast(0f)
        return WallpaperCropOffset(
            x = offset.x.coerceIn(-maxX, maxX),
            y = offset.y.coerceIn(-maxY, maxY),
        )
    }

    /** Maps the centered, zoomed, panned preview back into source-image pixels. */
    fun visibleCrop(
        imageWidth: Int,
        imageHeight: Int,
        frameWidth: Float,
        frameHeight: Float,
        zoom: Float,
        offset: WallpaperCropOffset,
    ): WallpaperCropRect? {
        if (imageWidth <= 0 || imageHeight <= 0 || frameWidth <= 0f || frameHeight <= 0f || zoom <= 0f) return null
        val scale = coverScale(imageWidth, imageHeight, frameWidth, frameHeight) * zoom
        val clamped = clampedOffset(offset, imageWidth, imageHeight, frameWidth, frameHeight, zoom)
        val scaledWidth = imageWidth * scale
        val scaledHeight = imageHeight * scale
        val drawLeft = frameWidth / 2f + clamped.x - scaledWidth / 2f
        val drawTop = frameHeight / 2f + clamped.y - scaledHeight / 2f

        val left = floor(-drawLeft / scale).toInt().coerceIn(0, imageWidth - 1)
        val top = floor(-drawTop / scale).toInt().coerceIn(0, imageHeight - 1)
        val right = ceil((frameWidth - drawLeft) / scale).toInt().coerceIn(left + 1, imageWidth)
        val bottom = ceil((frameHeight - drawTop) / scale).toInt().coerceIn(top + 1, imageHeight)
        return WallpaperCropRect(
            left = left,
            top = top,
            width = right - left,
            height = bottom - top,
        )
    }

    /** Keeps the screen aspect ratio while capping the long edge of the exported wallpaper. */
    fun outputSize(
        aspectRatio: Float,
        longEdge: Int = 2400,
    ): Pair<Int, Int> {
        require(aspectRatio > 0f && longEdge > 0)
        return if (aspectRatio < 1f) {
            (longEdge * aspectRatio).roundToInt().coerceAtLeast(1) to longEdge
        } else {
            longEdge to (longEdge / aspectRatio).roundToInt().coerceAtLeast(1)
        }
    }
}
