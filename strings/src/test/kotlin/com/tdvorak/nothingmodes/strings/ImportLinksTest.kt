package com.tdvorak.nothingmodes.strings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ImportLinksTest {
    @Test
    fun `https app link and legacy scheme parse to the same community request`() {
        val https = ImportLinks.parseLink("https://nothing-modes-infos-team.tdvorak.dev/import?type=template&id=abc-123")
        val legacy = ImportLinks.parseLink("nothingmodes://import?type=template&id=abc-123")
        assertEquals(ImportLink.Community("template", "abc-123"), https)
        assertEquals(https, legacy)
        assertEquals(
            "https://nothing-modes-infos-team.tdvorak.dev/import?type=glyph&id=abc",
            ImportLinks.communityUrl("glyph", "abc"),
        )
    }

    @Test
    fun `rejects unknown hosts, types and malformed ids`() {
        assertNull(ImportLinks.parseLink("https://evil.example/import?type=template&id=abc"))
        assertNull(ImportLinks.parseLink("nothingmodes://import?type=setting&id=abc"))
        assertNull(ImportLinks.parseLink("nothingmodes://import?type=template&id=../secret"))
        assertNull(ImportLinks.parseLink("https://nothing-modes-infos-team.tdvorak.dev/library?type=template&id=abc"))
    }

    @Test
    fun `offline bundle round trips inside the qr size cap`() {
        val json = """{"schemaVersion":4,"automations":[{"id":"qa-qr","name":"QR Test"}]}"""
        val url = ImportLinks.bundleUrl(json)
        assertTrue(url != null)
        val parsed = ImportLinks.parseLink(url.orEmpty())
        assertEquals(ImportLink.Bundle(json), parsed)
        assertNull(ImportLinks.bundleUrl("x".repeat(70_000)))
    }

    @Test
    fun `finds an import link in shared text and strips trailing punctuation`() {
        val link = "https://nothing-modes-infos-team.tdvorak.dev/import?type=glyph&id=design-1"
        assertEquals(ImportLink.Community("glyph", "design-1"), ImportLinks.findInText("Try this: $link."))
        assertEquals(ImportLink.Community("glyph", "design-1"), ImportLinks.findInText("Try this: $link!"))
        assertEquals(ImportLink.Community("glyph", "design-1"), ImportLinks.findInText("Try this: $link?"))
        assertNull(ImportLinks.findInText("nothing to import here"))
    }

    @Test
    fun `finds case-insensitive scheme links in shared text`() {
        assertEquals(
            ImportLink.Community("template", "abc-123"),
            ImportLinks.findInText("OPEN HTTPS://nothing-modes-infos-team.tdvorak.dev/import?type=template&id=abc-123"),
        )
        assertEquals(
            ImportLink.Community("glyph", "abc"),
            ImportLinks.findInText("open NOTHINGMODES://import?type=glyph&id=abc"),
        )
    }

    @Test
    fun `rejects bundle payloads over the size and encoded limits`() {
        val bomb = ByteArray(70_000) { 'a'.code.toByte() }
        val compressed = deflateRaw(bomb)
        val encoded = "nmqr1:" + java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(compressed)
        assertTrue(encoded.length <= ImportLinks.MAX_ENCODED_BUNDLE_CHARS)
        assertNull(ImportLinks.decodeBundle(encoded))
        assertNull(ImportLinks.decodeBundle("nmqr1:" + "A".repeat(ImportLinks.MAX_ENCODED_BUNDLE_CHARS)))
        assertNull(ImportLinks.bundleUrl("x".repeat(70_000)))
    }

    private fun deflateRaw(bytes: ByteArray): ByteArray {
        val deflater = java.util.zip.Deflater(java.util.zip.Deflater.BEST_COMPRESSION, true)
        return try {
            deflater.setInput(bytes)
            deflater.finish()
            val out = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(1024)
            while (!deflater.finished()) {
                val count = deflater.deflate(buffer)
                if (count > 0) out.write(buffer, 0, count)
            }
            out.toByteArray()
        } finally {
            deflater.end()
        }
    }
}
