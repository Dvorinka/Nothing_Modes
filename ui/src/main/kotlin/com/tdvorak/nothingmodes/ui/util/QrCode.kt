package com.tdvorak.nothingmodes.ui.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

private const val QR_SIZE_PX = 720
private const val MAX_SCAN_EDGE_PX = 1600

/** Renders a QR code for an import link; null only if the payload is too large or invalid. */
fun encodeQrBitmap(content: String, sizePx: Int = QR_SIZE_PX): Bitmap? =
    runCatching {
        val hints =
            buildMap<EncodeHintType, Any> {
                put(EncodeHintType.MARGIN, 1)
                put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.L)
                // ASCII import links need no ECI header; declaring UTF-8 anyway makes ZXing emit one,
                // which its detector then fails on for some larger payloads.
                if (content.any { it.code > 0x7F }) put(EncodeHintType.CHARACTER_SET, "UTF-8")
            }
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val pixels = IntArray(matrix.width * matrix.height)
        for (y in 0 until matrix.height) {
            val offset = y * matrix.width
            for (x in 0 until matrix.width) {
                pixels[offset + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
            }
        }
        Bitmap.createBitmap(pixels, matrix.width, matrix.height, Bitmap.Config.ARGB_8888)
    }.getOrNull()

fun encodeQrImage(content: String, sizePx: Int = QR_SIZE_PX): ImageBitmap? =
    encodeQrBitmap(content, sizePx)?.asImageBitmap()

/** Decodes a QR code from a picked image, applying EXIF rotation through ImageDecoder. */
fun decodeQrFromUri(context: Context, uri: Uri): String? =
    runCatching {
        val bitmap =
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val longest = maxOf(info.size.width, info.size.height)
                if (longest > MAX_SCAN_EDGE_PX) {
                    val scale = MAX_SCAN_EDGE_PX.toFloat() / longest.toFloat()
                    decoder.setTargetSize(
                        (info.size.width * scale).toInt().coerceAtLeast(1),
                        (info.size.height * scale).toInt().coerceAtLeast(1),
                    )
                }
            }
        decodeQrFromBitmap(bitmap)
    }.getOrNull()

fun decodeQrFromBitmap(bitmap: Bitmap): String? {
    val pixels = IntArray(bitmap.width * bitmap.height)
    bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
    fun attempt(pure: Boolean): String? {
        val source = RGBLuminanceSource(bitmap.width, bitmap.height, pixels)
        val binary = BinaryBitmap(HybridBinarizer(source))
        val hints =
            buildMap<DecodeHintType, Any> {
                put(DecodeHintType.TRY_HARDER, true)
                put(DecodeHintType.CHARACTER_SET, "UTF-8")
                put(DecodeHintType.POSSIBLE_FORMATS, listOf(BarcodeFormat.QR_CODE))
                if (pure) put(DecodeHintType.PURE_BARCODE, true)
            }
        return runCatching { MultiFormatReader().decode(binary, hints).text }.getOrNull()
    }
    // The full finder-pattern detector can reject clean high-version QRs at some scales;
    // fall back to pure-barcode mode, which reads the module grid directly.
    return attempt(pure = false) ?: attempt(pure = true)
}
