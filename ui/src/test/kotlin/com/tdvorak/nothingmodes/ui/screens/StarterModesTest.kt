package com.tdvorak.nothingmodes.ui.screens

import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.AutomationType
import com.tdvorak.nothingmodes.engine.model.ChargerSource
import com.tdvorak.nothingmodes.engine.model.NotifyRule
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.model.isUsbDeskMode
import com.tdvorak.nothingmodes.engine.model.supportsRestore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StarterModesTest {
    @Test
    fun `starter ids are unique and deterministic`() {
        val starters = starterModes("Europe/Prague")
        val ids = starters.map { it.automation.id.value }
        assertEquals(ids.size, ids.distinct().size)
        assertTrue("starter-try-it" in ids)
        assertTrue("starter-battery-calm" in ids)
        assertTrue("starter-meeting-quiet" in ids)
        assertTrue("starter-night-data-saver" in ids)
        assertTrue("starter-usb-desk" in ids)
    }

    @Test
    fun `lifecycle starters use lifecycle triggers and install disabled`() {
        val starters = starterModes("Asia/Kolkata").associateBy { it.automation.id.value }

        val meeting = starters.getValue("starter-meeting-quiet").automation
        assertEquals(AutomationType.MODE, meeting.type)
        assertTrue(meeting.trigger is Trigger.CalendarEvent)
        assertTrue(!meeting.enabled)

        val dataSaver = starters.getValue("starter-night-data-saver").automation
        assertEquals(AutomationType.MODE, dataSaver.type)
        val window = dataSaver.trigger as Trigger.TimeWindow
        assertEquals("Asia/Kolkata", window.tz)
        assertTrue(!dataSaver.enabled)
    }

    @Test
    fun `USB desk starter uses USB power trigger and installs disabled`() {
        val usb =
            starterModes("Europe/Prague")
                .associateBy { it.automation.id.value }
                .getValue("starter-usb-desk")
                .automation
        assertEquals(AutomationType.MODE, usb.type)
        assertTrue(usb.isUsbDeskMode)
        assertTrue(!usb.enabled)
        val trigger = usb.trigger as Trigger.ChargerConnected
        assertEquals(ChargerSource.USB, trigger.source)
        assertTrue(trigger.pauseUntilUnplugged)
        assertTrue(NotifyRule.Controls in usb.notifyRules)
    }

    @Test
    fun `every USB desk display option is reversible and explained`() {
        assertEquals(3, UsbDeskDisplayPreset.entries.size)
        UsbDeskDisplayPreset.entries.forEach { preset ->
            assertTrue(preset.label != 0)
            assertTrue(preset.hint != 0)
            assertTrue(preset.actions.isNotEmpty())
            assertTrue("${preset.name} must restore", preset.actions.all { it.supportsRestore })
            assertTrue(preset.actions.any { it is Action.SetUltraDim || it is Action.SetExtraDim || it is Action.SetBrightness })
        }
    }

    @Test
    fun `USB desk default prefers the first available option and falls back to brightness`() {
        assertEquals(
            UsbDeskDisplayPreset.EXTRA_DIM,
            defaultUsbDeskPreset(
                mapOf(
                    UsbDeskDisplayPreset.BRIGHTNESS to false,
                    UsbDeskDisplayPreset.EXTRA_DIM to true,
                    UsbDeskDisplayPreset.ULTRA_DIM to true,
                ),
            ),
        )
        assertEquals(
            UsbDeskDisplayPreset.BRIGHTNESS,
            defaultUsbDeskPreset(UsbDeskDisplayPreset.entries.associateWith { false }),
        )
        assertEquals(
            UsbDeskDisplayPreset.ULTRA_DIM,
            defaultUsbDeskPreset(UsbDeskDisplayPreset.entries.associateWith { it == UsbDeskDisplayPreset.ULTRA_DIM }),
        )
    }
}
