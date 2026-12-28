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
        assertNull(ImportLinks.findInText("nothing to import here"))
    }
}
