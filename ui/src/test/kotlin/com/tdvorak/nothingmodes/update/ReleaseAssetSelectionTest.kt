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

    @Test
    fun `unsupported x86_64 device does not receive an arm apk`() {
        assertNull(selectReleaseApk(assets, "v0.26.0", listOf("x86_64", "x86")))
    }

    @Test
    fun `legacy single universal apk is still offered on x86_64`() {
        val legacy = listOf(GitHubAsset("nothing-modes-v0.25.1.apk", "https://example/universal.apk", 60_000_000))
        assertEquals(
            "nothing-modes-v0.25.1.apk",
            selectReleaseApk(legacy, "v0.25.1", listOf("x86_64", "x86"))?.name,
        )
    }

    @Test
    fun `arm64 device falls back to armv7 when arm64 asset is absent`() {
        val onlyV7 = assets.filter { it.name.contains("armeabi-v7a") }
        assertEquals(
            "nothing-modes-v0.26.0-armeabi-v7a.apk",
            selectReleaseApk(onlyV7, "v0.26.0", listOf("arm64-v8a", "armeabi-v7a"))?.name,
        )
    }
}
