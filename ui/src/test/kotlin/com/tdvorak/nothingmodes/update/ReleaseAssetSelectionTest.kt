package com.tdvorak.nothingmodes.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReleaseAssetSelectionTest {
    private val assets =
        listOf(
            GitHubAsset("nothing-modes-v0.26.0.apk", "https://example/arm64.apk", 24_306_018),
            GitHubAsset("nothing-modes-v0.26.0-armeabi-v7a.apk", "https://example/armv7.apk", 20_417_506),
            GitHubAsset("nothing-modes-v0.26.0.aab", "https://example/play.aab", 40_000_000),
        )

    @Test
    fun `arm64 devices get the canonical split apk`() {
        assertEquals(
            "nothing-modes-v0.26.0.apk",
            selectReleaseApk(assets, "v0.26.0", listOf("arm64-v8a", "armeabi-v7a"))?.name,
        )
    }

    @Test
    fun `32 bit devices get the armeabi split apk`() {
        assertEquals(
            "nothing-modes-v0.26.0-armeabi-v7a.apk",
            selectReleaseApk(assets, "v0.26.0", listOf("armeabi-v7a"))?.name,
        )
    }

    @Test
    fun `no apk assets yields null`() {
        assertNull(selectReleaseApk(assets.filter { !it.name.endsWith(".apk") }, "v0.26.0", listOf("arm64-v8a")))
    }
}
