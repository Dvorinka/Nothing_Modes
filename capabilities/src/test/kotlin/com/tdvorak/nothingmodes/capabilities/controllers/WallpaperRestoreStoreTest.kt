package com.tdvorak.nothingmodes.capabilities.controllers

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WallpaperRestoreStoreTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        WallpaperRestoreStore.clearFallback(context, "both")
    }

    @Test
    fun `saves fallback image for home lock and both targets`() {
        val dir = File(context.filesDir, "wallpapers").apply { mkdirs() }
        val file = File(dir, "fallback.jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val uri = Uri.fromFile(file).toString()

        WallpaperRestoreStore.saveFallback(context, "home", uri)
        assertEquals(uri, WallpaperRestoreStore.fallbackUri(context, "home"))
        assertNull(WallpaperRestoreStore.fallbackUri(context, "lock"))

        WallpaperRestoreStore.saveFallback(context, "both", uri)
        assertEquals(uri, WallpaperRestoreStore.fallbackUri(context, "lock"))

        WallpaperRestoreStore.clearFallback(context, "both")
        assertNull(WallpaperRestoreStore.fallbackUri(context, "home"))
        assertNull(WallpaperRestoreStore.fallbackUri(context, "lock"))
    }

    @Test
    fun `fallback image missing on disk is ignored`() {
        val file = File(context.filesDir, "wallpapers/missing.jpg")
        WallpaperRestoreStore.saveFallback(context, "home", Uri.fromFile(file).toString())
        assertNull(WallpaperRestoreStore.fallbackUri(context, "home"))
    }

    @Test
    fun `snapshot cleanup only deletes files in snapshot directory`() {
        val snapDir = File(context.filesDir, WallpaperRestoreStore.SNAPSHOT_DIR).apply { mkdirs() }
        val snapshot = File(snapDir, "home_test.jpg").apply { writeBytes(byteArrayOf(1)) }
        val userImage = File(context.filesDir, "wallpapers/user.jpg").apply {
            parentFile?.mkdirs()
            writeBytes(byteArrayOf(2))
        }

        assertTrue(WallpaperRestoreStore.deleteSnapshotIfOwned(context, Uri.fromFile(snapshot).toString()))
        assertFalse(snapshot.exists())
        assertFalse(WallpaperRestoreStore.deleteSnapshotIfOwned(context, Uri.fromFile(userImage).toString()))
        assertTrue(userImage.exists())
    }

    @Test
    fun `capture falls back when live wallpaper is unreadable`() {
        val dir = File(context.filesDir, "wallpapers").apply { mkdirs() }
        val file = File(dir, "fallback.jpg").apply { writeBytes(byteArrayOf(1)) }
        val uri = Uri.fromFile(file).toString()
        WallpaperRestoreStore.saveFallback(context, "lock", uri)

        assertEquals(uri, WallpaperRestoreStore.captureOrFallback(context, "lock"))
    }
}
