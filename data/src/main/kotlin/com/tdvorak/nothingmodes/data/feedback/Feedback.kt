package com.tdvorak.nothingmodes.data.feedback

import com.tdvorak.nothingmodes.strings.AppLinks

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.util.Base64
import android.util.Log
import com.tdvorak.nothingmodes.engine.runtime.FeatureFlags
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.max

/**
 * User-initiated feedback channel — the Settings "Send feedback" form POSTs
 * here. Unlike crash reports there is no queue: sending is itself the consent,
 * so a failure is reported back to the dialog instead of being retried.
 *
 * No third-party SDK — plain HttpURLConnection + kotlinx.serialization.
 */
object Feedback {
    private const val TAG = "Feedback"
    private const val MAX_MESSAGE = 4000
    private const val MAX_CONTACT = 200
    private const val MAX_IMAGE_BYTES = 420 * 1024
    private const val MAX_IMAGE_DIMENSION = 1280

    /** Ingest endpoint. Same for all builds; override only for tests. */
    var endpoint: String = AppLinks.FEEDBACK_ENDPOINT

    /**
     * @param category one of "bug" | "idea" | "other" (server clamps unknowns)
     * @return true when the server accepted the report
     */
    suspend fun send(
        context: Context,
        category: String,
        message: String,
        contact: String,
        imageBytes: ByteArray? = null,
    ): Boolean =
        withContext(Dispatchers.IO) {
            val packageInfo =
                runCatching {
                    context.packageManager.getPackageInfo(context.packageName, 0)
                }.getOrNull()

            val body =
                buildJsonObject {
                    put("app", "nothing-modes")
                    put("category", category)
                    put("message", message.trim().take(MAX_MESSAGE))
                    put("contact", contact.trim().take(MAX_CONTACT))
                    put("app_version", packageInfo?.versionName ?: "")
                    put("version_code", packageInfo?.longVersionCode?.toInt() ?: 0)
                    put("flavor", FeatureFlags.distribution)
                    put("device", "${Build.MANUFACTURER} ${Build.MODEL}")
                    put("android_release", Build.VERSION.RELEASE)
                    put("sdk_int", Build.VERSION.SDK_INT)
                    put("client_time", System.currentTimeMillis())
                    imageBytes?.takeIf { it.isNotEmpty() && it.size <= MAX_IMAGE_BYTES }?.let { bytes ->
                        put("image_mime", "image/jpeg")
                        put("image_data", Base64.encodeToString(bytes, Base64.NO_WRAP))
                    }
                }.toString()

            runCatching { post(body) }
                .onFailure { Log.d(TAG, "feedback upload failed: ${it.message}") }
                .getOrDefault(false)
        }


    /**
     * Decodes a picked image, strips EXIF/GPS metadata by re-encoding pixels as
     * a JPEG, shrinks it to at most [MAX_IMAGE_DIMENSION] px and keeps it under
     * [MAX_IMAGE_BYTES] so feedback uploads stay small and private.
     */
    fun prepareImage(
        context: Context,
        uri: Uri,
    ): ByteArray? {
        val resolver = context.contentResolver
        val orientation = readOrientation(context, uri)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching { resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) } }
            .getOrNull()
        val width = bounds.outWidth
        val height = bounds.outHeight
        if (width <= 0 || height <= 0) return null

        val maxSource = max(width, height).toFloat()
        val scale = (MAX_IMAGE_DIMENSION / maxSource).coerceAtMost(1f)
        val targetW = max(1, (width * scale).toInt())
        val targetH = max(1, (height * scale).toInt())

        var quality = 82
        repeat(4) { attempt ->
            val sample = IntArray(1) { 1 }
            while (width / (sample[0] * 2) >= targetW && height / (sample[0] * 2) >= targetH) sample[0] *= 2
            val opts =
                BitmapFactory.Options().apply {
                    inSampleSize = if (attempt == 0) sample[0] else sample[0] * (1 shl attempt)
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
            val bitmap =
                runCatching {
                    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                }.getOrNull() ?: return null
            val scaled =
                if (bitmap.width > targetW || bitmap.height > targetH) {
                    Bitmap.createScaledBitmap(bitmap, targetW, targetH, true).also {
                        if (it !== bitmap) bitmap.recycle()
                    }
                } else {
                    bitmap
                }
            val oriented = rotateForOrientation(scaled, orientation)
            val out = ByteArrayOutputStream()
            oriented.compress(Bitmap.CompressFormat.JPEG, quality, out)
            oriented.recycle()
            val bytes = out.toByteArray()
            if (bytes.size <= MAX_IMAGE_BYTES) return bytes
            quality = (quality - 12).coerceAtLeast(48)
        }
        return null
    }

    private fun readOrientation(
        context: Context,
        uri: Uri,
    ): Int =
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                ExifInterface(input).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

    /**
     * EXIF orientation is removed by recompressing pixels, so apply it to the
     * bitmap first; otherwise portrait photos would arrive sideways.
     */
    private fun rotateForOrientation(
        bitmap: Bitmap,
        orientation: Int,
    ): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return bitmap
        }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotated !== bitmap) bitmap.recycle()
        return rotated
    }

    private fun post(body: String): Boolean {
        val conn = URL(endpoint).openConnection() as HttpURLConnection
        return try {
            conn.requestMethod = "POST"
            conn.setRequestProperty("Content-Type", "application/json")
            conn.connectTimeout = 10_000
            conn.readTimeout = 10_000
            conn.doOutput = true
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            conn.responseCode in 200..299
        } finally {
            conn.disconnect()
        }
    }
}
