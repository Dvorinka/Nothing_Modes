package com.tdvorak.nothingmodes.ui.screens

import com.tdvorak.nothingmodes.engine.model.AutomationType
import com.tdvorak.nothingmodes.engine.model.Trigger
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
}
