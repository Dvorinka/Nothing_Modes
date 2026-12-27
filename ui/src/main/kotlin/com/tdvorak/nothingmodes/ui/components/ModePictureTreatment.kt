package com.tdvorak.nothingmodes.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale

/**
 * Shared treatment for user-picked mode pictures: fill-crop plus a dark
 * gradient veil so any photo stays legible under white card content.
 */
@Composable
fun ModePictureBackdrop(
    picture: ImageBitmap,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    Box(modifier = modifier) {
        Image(
            bitmap = picture,
            contentDescription = null,
            contentScale = contentScale,
            modifier = Modifier.matchParentSize(),
        )
        Box(
            modifier =
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.52f),
                            0.35f to Color.Black.copy(alpha = 0.44f),
                            0.7f to Color.Black.copy(alpha = 0.68f),
                            1f to Color.Black.copy(alpha = 0.92f),
                        ),
                    ),
        )
    }
}
