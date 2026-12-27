package com.tdvorak.nothingmodes.capabilities

import android.content.Context
import android.os.Build
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import com.tdvorak.nothingmodes.capabilities.controllers.PlatformAdapters
import com.tdvorak.nothingmodes.capabilities.controllers.PlatformFamily
import com.tdvorak.nothingmodes.shizuku.ShizukuGateway
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.util.ReflectionHelpers

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CapabilityDetectorTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @After
    fun clearCache() = CapabilityDetector.clearCache()

    @Test
    fun `Samsung uses generic Android even with a colliding SKU`() {
        ReflectionHelpers.setStaticField(Build::class.java, "MANUFACTURER", "samsung")
        ReflectionHelpers.setStaticField(Build::class.java, "BRAND", "samsung")
        for (model in listOf("SM-A336B", "A024")) {
            ReflectionHelpers.setStaticField(Build::class.java, "MODEL", model)
            CapabilityDetector.clearCache()
            val caps = CapabilityDetector(context).detect()
            assertEquals(model, caps.deviceName)
            assertFalse(caps.isNothingDevice || caps.hasGlyphLightStripe || caps.hasGlyphMatrix || caps.hasGlyphTouch)
            assertEquals(PlatformFamily.AOSP, PlatformAdapters.current().family)
        }
    }

    @Test
    fun `notification access requires the exact package in the listener list`() {
        fun detects(listeners: String): Boolean {
            Settings.Secure.putString(context.contentResolver, "enabled_notification_listeners", listeners)
            CapabilityDetector.clearCache()
            return CapabilityDetector(context).detect().hasNotificationListenerAccess
        }
        val pkg = context.packageName
        assertFalse(detects("$pkg.debug/.Listener"))
        assertTrue(detects("other/.Listener:$pkg/.Listener"))
    }

    @Test
    fun `unchecked Shizuku snapshots cannot mask a full check`() {
        assertEquals(ShizukuCapabilityStatus.NOT_CHECKED, CapabilityDetector(context).detect().shizukuStatus)
        ShizukuGateway(context).use {
            assertNotEquals(ShizukuCapabilityStatus.NOT_CHECKED, CapabilityDetector(context, it).detect().shizukuStatus)
        }
    }
}
