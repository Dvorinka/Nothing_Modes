package com.tdvorak.nothingmodes.ui.util

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.asImageBitmap

/**
 * Decodes [uri] with `inSampleSize` so the result's long edge lands near
 * [maxDim]. `BitmapFactory.decodeStream` alone materializes the full image —
 * a modern photo or video frame can exceed the whole heap on low-RAM
 * devices (OutOfMemoryError reports on a 192MB-heap Samsung A30).
 */
fun decodeSampledBitmap(
    resolver: ContentResolver,
    uri: Uri,
    maxDim: Int,
): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxDim) {
        sample *= 2
    }
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    return resolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, options)
    }
}

/**
 * A mode picture decoded off the main thread, sampled to about [maxDim].
 * Null while loading, for a blank URI, or when the file is gone.
 */
@androidx.compose.runtime.Composable
fun rememberModePicture(
    uri: String,
    maxDim: Int,
): androidx.compose.ui.graphics.ImageBitmap? {
    val resolver = androidx.compose.ui.platform.LocalContext.current.contentResolver
    val picture by androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, uri, maxDim) {
        value =
            if (uri.isBlank()) {
                null
            } else {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    runCatching {
                        decodeSampledBitmap(resolver, Uri.parse(uri), maxDim)
                            ?.let { it.asImageBitmap() }
                    }.getOrNull()
                }
            }
    }
    return picture
}
