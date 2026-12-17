package com.tdvorak.nothingmodes.wallpaper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.UUID

class WallpaperOrphanSweepTest {
    private fun cropName() = "${UUID.randomUUID()}.jpg"

    @Test
    fun `managed file uri contributes its file name`() {
        val name = cropName()
        val uri = "file:///data/data/com.tdvorak.nothingmodes/files/wallpapers/$name"
        val names = WallpaperOrphanSweep.referencedNames(listOf(uri), emptyList())
        assertEquals(setOf(name), names)
    }

    @Test
    fun `external content uri contributes nothing`() {
        val names =
            WallpaperOrphanSweep.referencedNames(
                listOf("content://media/external/images/media/42"),
                emptyList(),
            )
        assertTrue(names.isEmpty())
    }

    @Test
    fun `draft blob keeps any embedded crop file name`() {
        val name = cropName()
        val blob = """{"actions":[{"type":"set_wallpaper","uri":"file:///x/wallpapers/$name"}]}"""
        val names = WallpaperOrphanSweep.referencedNames(emptyList(), listOf(blob))
        assertEquals(setOf(name), names)
    }

    @Test
    fun `orphans are unreferenced jpgs only`() {
        val keep = cropName()
        val orphans =
            WallpaperOrphanSweep.orphanedNames(
                onDisk = listOf(keep, cropName(), "not-a-wallpaper.txt"),
                referenced = setOf(keep),
            )
        assertEquals(1, orphans.size)
        assertTrue(orphans.single().endsWith(".jpg"))
    }

    @Test
    fun `sweep deletes orphans but spares young files`() {
        val dir = java.nio.file.Files.createTempDirectory("sweep").toFile()
        try {
            val wallDir = File(dir, WallpaperOrphanSweep.DIRECTORY_NAME).apply { mkdirs() }
            val old = File(wallDir, cropName()).apply { writeText("x") }
            val young = File(wallDir, cropName()).apply { writeText("x") }
            old.setLastModified(System.currentTimeMillis() - 48L * 60 * 60 * 1000)
            val removed = WallpaperOrphanSweep.sweep(dir, emptySet())
            assertEquals(1, removed)
            assertTrue(!old.exists())
            assertTrue(young.exists())
        } finally {
            dir.deleteRecursively()
        }
    }
}
