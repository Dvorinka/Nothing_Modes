package com.tdvorak.nothingmodes.ui.util

import org.junit.Assert.assertEquals
import org.junit.Test

class WallpaperCropMathTest {
    @Test
    fun `same aspect crop at rest uses the whole image`() {
        val crop =
            WallpaperCropMath.visibleCrop(
                imageWidth = 1000,
                imageHeight = 2000,
                frameWidth = 500f,
                frameHeight = 1000f,
                zoom = 1f,
                offset = WallpaperCropOffset(0f, 0f),
            )

        assertEquals(WallpaperCropRect(0, 0, 1000, 2000), crop)
    }

    @Test
    fun `landscape image is center cropped to a portrait frame`() {
        val crop =
            WallpaperCropMath.visibleCrop(
                imageWidth = 2000,
                imageHeight = 1000,
                frameWidth = 500f,
                frameHeight = 1000f,
                zoom = 1f,
                offset = WallpaperCropOffset(0f, 0f),
            )

        assertEquals(WallpaperCropRect(750, 0, 500, 1000), crop)
    }

    @Test
    fun `maximum pan keeps the opposite image edge inside the frame`() {
        val crop =
            WallpaperCropMath.visibleCrop(
                imageWidth = 2000,
                imageHeight = 1000,
                frameWidth = 500f,
                frameHeight = 1000f,
                zoom = 1f,
                offset = WallpaperCropOffset(-10_000f, 0f),
            )

        assertEquals(WallpaperCropRect(1500, 0, 500, 1000), crop)
    }

    @Test
    fun `zooming narrows the source crop`() {
        val crop =
            WallpaperCropMath.visibleCrop(
                imageWidth = 2000,
                imageHeight = 1000,
                frameWidth = 500f,
                frameHeight = 1000f,
                zoom = 2f,
                offset = WallpaperCropOffset(0f, 0f),
            )

        assertEquals(WallpaperCropRect(875, 250, 250, 500), crop)
    }

    @Test
    fun `phone output keeps portrait aspect and capped long edge`() {
        assertEquals(1080 to 2400, WallpaperCropMath.outputSize(0.45f, 2400))
    }
}
