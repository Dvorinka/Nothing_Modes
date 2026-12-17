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
 * Copies a picked picture into app storage. ImageDecoder defaults to hardware
 * bitmaps on API 28+, which Bitmap.compress cannot write, so force a software
 * allocation before scaling. Returns null when the copy fails.
 */
fun copyPictureToStorage(
    resolver: ContentResolver,
    filesDir: java.io.File,
    source: Uri,
    maxDim: Int,
): String? {
    val bitmap = decodeSoftwareBitmap(resolver, source, maxDim) ?: return null
    return runCatching {
        // shortcut: replaced or never-saved pictures stay in mode_pictures;
        // prune files no automation references if storage use ever matters.
        val dir = java.io.File(filesDir, "mode_pictures").apply { mkdirs() }
        val file = java.io.File(dir, "${java.util.UUID.randomUUID()}.jpg")
        try {
            val written =
                file.outputStream().use {
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 88, it)
                }
            if (!written) error("picture compress failed")
            Uri.fromFile(file).toString()
        } catch (e: Exception) {
            file.delete()
            throw e
        } finally {
            bitmap.recycle()
        }
    }.getOrNull()
}

private fun decodeSoftwareBitmap(
    resolver: ContentResolver,
    source: Uri,
    maxDim: Int,
): Bitmap? =
    runCatching {
        val imageSource = android.graphics.ImageDecoder.createSource(resolver, source)
        android.graphics.ImageDecoder.decodeBitmap(imageSource) { decoder, info, _ ->
            decoder.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
            val longEdge = maxOf(info.size.width, info.size.height)
            if (longEdge > maxDim) {
                val scale = maxDim.toFloat() / longEdge
                decoder.setTargetSize(
                    (info.size.width * scale).toInt().coerceAtLeast(1),
                    (info.size.height * scale).toInt().coerceAtLeast(1),
                )
            }
        }
    }.getOrNull() ?: decodeScaledBitmap(resolver, source, maxDim)

private fun decodeScaledBitmap(
    resolver: ContentResolver,
    source: Uri,
    maxDim: Int,
): Bitmap? {
    val decoded = decodeSampledBitmap(resolver, source, maxDim) ?: return null
    val longEdge = maxOf(decoded.width, decoded.height)
    if (longEdge <= maxDim) return decoded
    val scale = maxDim.toFloat() / longEdge
    val scaled =
        Bitmap.createScaledBitmap(
            decoded,
            (decoded.width * scale).toInt().coerceAtLeast(1),
            (decoded.height * scale).toInt().coerceAtLeast(1),
            true,
        )
    if (scaled != decoded) decoded.recycle()
    return scaled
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
