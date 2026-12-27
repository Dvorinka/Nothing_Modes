package com.tdvorak.nothingmodes.ui.util

import com.tdvorak.nothingmodes.capabilities.DeviceCapabilities
import com.tdvorak.nothingmodes.engine.model.CapabilityIds
import com.tdvorak.nothingmodes.engine.model.DeviceStateKeys
import com.tdvorak.nothingmodes.engine.model.Trigger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogBadgesTest {
    @Test
    fun `badges are ordered and deduplicated and available actions need no setup`() {
        val ids = setOf(
            CapabilityIds.TRIGGER_APP_CLOSED,
            CapabilityIds.TRIGGER_MEDIA_TRACK,
            CapabilityIds.ACTION_SET_DARK_MODE,
            CapabilityIds.SHIZUKU_REQUIRED,
        )
        assertEquals(listOf("SHIZUKU", "NOTIFICATIONS", "USAGE ACCESS"), requirementBadges(ids))
        assertTrue(requirementBadges(setOf(CapabilityIds.ACTION_LAUNCH_APP)).isEmpty())
        assertEquals(listOf("SETUP NEEDED"), requirementBadges(setOf("unknown")))
        assertTrue(requirementBadges(setOf(CapabilityIds.ACTION_SET_FONT_SCALE), ready = true).isEmpty())
    }

    @Test
    fun `matrix text and master switch follow device support`() {
        val stripe = DeviceCapabilities(hasGlyphLightStripe = true)
        val text = setOf(CapabilityIds.ACTION_GLYPH_TEXT)
        assertTrue(isHardwareBlocked(text, stripe))
        assertFalse(isHardwareBlocked(text, DeviceCapabilities(hasGlyphMatrix = true)))
        assertTrue(isHardwareBlocked(setOf(CapabilityIds.ACTION_SET_GLYPH_INTERFACE), DeviceCapabilities()))
        assertFalse(isHardwareBlocked(setOf(CapabilityIds.ACTION_GLYPH_TURNOFF), stripe))
    }

    @Test
    fun `glyph state triggers stay hidden without glyph hardware`() {
        val trigger = Trigger.DeviceState(DeviceStateKeys.GLYPH_INTERFACE, "true")
        assertFalse(isDeviceStateTriggerSupported(trigger, DeviceCapabilities()))
        assertTrue(isDeviceStateTriggerSupported(trigger, DeviceCapabilities(hasGlyphLightStripe = true)))
        assertTrue(isDeviceStateTriggerSupported(Trigger.Immediate, DeviceCapabilities()))
    }

    @Test
    fun `missing Bluetooth permission is fixable on supported hardware`() {
        val connect = setOf(CapabilityIds.ACTION_CONNECT_BLUETOOTH_DEVICE)
        assertTrue(isHardwareBlocked(connect, DeviceCapabilities()))
        assertFalse(isHardwareBlocked(connect, DeviceCapabilities(hasBluetooth = true)))
    }
}
