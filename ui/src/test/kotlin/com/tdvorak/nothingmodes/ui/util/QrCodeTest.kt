package com.tdvorak.nothingmodes.ui.util

import android.graphics.Bitmap
import android.graphics.Color
import com.tdvorak.nothingmodes.strings.ImportLink
import com.tdvorak.nothingmodes.strings.ImportLinks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class QrCodeTest {
    @Test
    fun `qr code round trips an offline import link`() {
        val json = """{"schemaVersion":4,"automations":[{"id":"qr-1","name":"QR Roundtrip"}]}"""
        val link = ImportLinks.bundleUrl(json)
        assertNotNull(link)
        val bitmap = encodeQrBitmap(link!!, 480)
        assertNotNull(bitmap)
        assertEquals(link, decodeQrFromBitmap(bitmap!!))
        assertEquals(ImportLink.Bundle(json), ImportLinks.parseLink(decodeQrFromBitmap(bitmap) ?: ""))
    }

    @Test
    fun `qr code round trips a dense offline import link`() {
        val random = java.util.Random(1120)
        val chars = CharArray(1120) { ('a' + random.nextInt(26)) }
        val json = """{"a":"${String(chars)}"}"""
        val link = ImportLinks.bundleUrl(json)
        assertNotNull(link)
        val bitmap = encodeQrBitmap(link!!)
        assertNotNull(bitmap)
        val decoded = decodeQrFromBitmap(bitmap!!)
        assertEquals(link, decoded)
        assertEquals(ImportLink.Bundle(json), ImportLinks.parseLink(decoded ?: ""))
    }

    @Test
    fun `blank image yields no qr payload`() {
        val bitmap = Bitmap.createBitmap(120, 120, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.WHITE) }
        assertNull(decodeQrFromBitmap(bitmap))
    }
}
