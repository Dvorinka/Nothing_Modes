package com.tdvorak.nothingmodes.nothing

import android.content.Context
import android.os.Build
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.util.ReflectionHelpers

@RunWith(RobolectricTestRunner::class)
class NothingDeviceDetectorTest {
    private val detector =
        NothingDeviceDetector(ApplicationProvider.getApplicationContext<Context>())

    @Before
    fun setUp() {
        ReflectionHelpers.setStaticField(Build::class.java, "MANUFACTURER", "Nothing")
        ReflectionHelpers.setStaticField(Build::class.java, "BRAND", "Nothing")
    }

    private fun withModel(model: String) {
        ReflectionHelpers.setStaticField(Build::class.java, "MODEL", model)
    }

    @Test
    fun `A069 retail Phone 4a maps to PHONE_4A with light stripe`() {
        withModel("A069")
        assertEquals(NothingDeviceIds.PHONE_4A, detector.detectModel())
        assertEquals(GlyphHardware.LIGHT_STRIPE, detector.detectGlyphHardware())
    }

    @Test
    fun `A172 Phone 4a still maps to PHONE_4A`() {
        withModel("A172")
        assertEquals(NothingDeviceIds.PHONE_4A, detector.detectModel())
        assertEquals(GlyphHardware.LIGHT_STRIPE, detector.detectGlyphHardware())
    }

    @Test
    fun `A172P still maps to PHONE_4B not PHONE_4A`() {
        withModel("A172P")
        assertEquals(NothingDeviceIds.PHONE_4B, detector.detectModel())
    }

    @Test
    fun `unknown model yields no glyph hardware`() {
        withModel("A999")
        assertNull(detector.detectModel())
        assertEquals(GlyphHardware.NONE, detector.detectGlyphHardware())
    }

    @Test
    fun `catalog returns marketing names for sku variants`() {
        withModel("A059P")
        assertEquals("Phone (3a) Pro", detector.displayName())
        assertEquals(NothingDeviceIds.PHONE_3A, detector.detectModel())

        withModel("A024")
        assertEquals("Phone (3)", detector.displayName())
        assertEquals(GlyphHardware.MATRIX_25, detector.detectGlyphHardware())
    }

    @Test
    fun `stripe model picker derives from catalog without duplicates`() {
        val ids = NothingDeviceCatalog.stripeModels.map { it.modelId }
        assertEquals(ids.distinct(), ids)
        assertEquals(NothingDeviceIds.PHONE_4A, NothingDeviceCatalog.byModelId(NothingDeviceIds.PHONE_4A)?.modelId)
        assertEquals("DEVICE_25111", NothingDeviceCatalog.byModelId(NothingDeviceIds.PHONE_4B)?.stripeSdkDeviceId)
    }
}
