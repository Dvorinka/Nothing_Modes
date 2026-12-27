package com.tdvorak.nothingmodes.engine.runtime

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CleanupScanTest {
    private val now = 1_800_000_000_000L
    private val dayMs = 24L * 60 * 60 * 1000

    private fun app(
        pkg: String,
        daysSinceUse: Long,
        bytes: Long = 1_000,
    ) = AppUsageFact(pkg, pkg, now - daysSinceUse * dayMs, bytes)

    private fun file(
        name: String,
        daysOld: Long,
        apk: Boolean = false,
    ) = DownloadFact("content://x/$name", name, 100, now - daysOld * dayMs, apk)

    @Test
    fun `app unused beyond cutoff is flagged`() {
        val result = evaluate(listOf(app("a", 45)), emptyList())
        assertEquals(listOf("a"), result.unusedApps.map { it.packageName })
    }

    @Test
    fun `recently used app is not flagged`() {
        val result = evaluate(listOf(app("a", 5)), emptyList())
        assertTrue(result.unusedApps.isEmpty())
    }

    @Test
    fun `scanner and review exclude apps used exactly at the cutoff`() {
        val cutoff = CleanupScan.unusedAppCutoff(now)
        assertEquals(now - 30 * dayMs, cutoff)
        val recent = app("recent", 30)
        val stale = recent.copy(packageName = "stale", lastUsedMillis = cutoff - 1)
        assertEquals(listOf(stale), evaluate(listOf(recent, stale), emptyList()).unusedApps)
    }

    @Test
    fun `unused apps sort largest first`() {
        val result =
            evaluate(
                listOf(app("small", 60, 10), app("big", 60, 9999)),
                emptyList(),
            )
        assertEquals(listOf("big", "small"), result.unusedApps.map { it.packageName })
    }

    @Test
    fun `old file is flagged, fresh file is not`() {
        val result =
            evaluate(emptyList(), listOf(file("old.zip", 60), file("new.zip", 2)))
        assertEquals(listOf("old.zip"), result.oldDownloads.map { it.displayName })
    }

    @Test
    fun `apk is flagged regardless of age`() {
        val result = evaluate(emptyList(), listOf(file("fresh.apk", 1, apk = true)))
        assertEquals(listOf("fresh.apk"), result.oldDownloads.map { it.displayName })
    }

    @Test
    fun `non-apk fresh file stays out even with apks present`() {
        val result =
            evaluate(emptyList(), listOf(file("fresh.apk", 1, apk = true), file("new.zip", 1)))
        assertEquals(1, result.oldDownloads.size)
    }

    @Test
    fun `reclaimable total sums both sections`() {
        val result =
            evaluate(
                listOf(app("a", 45, 500)),
                listOf(file("old.zip", 60)), // size 100
            )
        assertEquals(600L, result.totalReclaimableBytes)
    }

    private fun evaluate(apps: List<AppUsageFact>, files: List<DownloadFact>) =
        CleanupScan.evaluate(apps, files, now)
}
