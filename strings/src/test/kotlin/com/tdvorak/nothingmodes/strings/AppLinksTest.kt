package com.tdvorak.nothingmodes.strings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLinksTest {
    @Test
    fun `external links are built from one configuration source`() {
        assertEquals(
            "https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api",
            AppLinks.playStoreUrl(AppLinks.SHIZUKU_PACKAGE),
        )
        assertEquals("market://details?id=moe.shizuku.privileged.api", AppLinks.marketUri(AppLinks.SHIZUKU_PACKAGE))
        assertEquals("https://nothing-modes-infos-team.tdvorak.dev/library", AppLinks.COMMUNITY_LIBRARY_URL)
        assertTrue(AppLinks.GITHUB_RELEASES_API.endsWith("/releases/latest"))
    }
}
