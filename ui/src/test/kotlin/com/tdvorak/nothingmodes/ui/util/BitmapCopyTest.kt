package com.tdvorak.nothingmodes.ui.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BitmapCopyTest {
    @Test
    fun `picked picture is copied as a compressed scaled file`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val source = Bitmap.createBitmap(2000, 1000, Bitmap.Config.ARGB_8888)
        source.eraseColor(Color.RED)
        val sourceFile = File(context.cacheDir, "source-picture.jpg")
        sourceFile.outputStream().use { source.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        source.recycle()

        val stored = copyPictureToStorage(context.contentResolver, context.filesDir, Uri.fromFile(sourceFile), 1440)

        assertNotNull(stored)
        val copiedFile = File(Uri.parse(stored).path.orEmpty())
        assertNotEquals(sourceFile.absolutePath, copiedFile.absolutePath)
        assertTrue(copiedFile.isFile)
        val copied = BitmapFactory.decodeFile(copiedFile.absolutePath)
        assertNotNull(copied)
        assertEquals(1440, maxOf(copied.width, copied.height))
        copied.recycle()
    }
}
