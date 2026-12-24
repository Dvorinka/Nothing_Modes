package com.tdvorak.nothingmodes.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Star
import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.CmpOp
import com.tdvorak.nothingmodes.engine.model.Condition
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.ui.util.DisplayUnits
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private fun testUnits() = DisplayUnits(clock12h = false, miles = false, fahrenheit = false)

class CircuitPresentationTest {
    @Test
    fun `restore count includes only actions opted into restoration`() {
        val actions =
            listOf(
                Action.SetBrightness(level = 38, restore = false),
                Action.SetUltraDim(percent = 50, restore = true),
            )

        assertEquals(1, plannedRestoreCount(actions))
    }

    @Test
    fun `restore count deduplicates shared setting keys`() {
        val actions =
            listOf(
                Action.SetBrightness(level = 38, restore = true),
                Action.SetBrightness(level = 80, restore = true),
            )

        assertEquals(1, plannedRestoreCount(actions))
    }

    @Test
    fun `circuit condition evaluation uses simulated wifi and battery leaves`() {
        val condition =
            Condition.And(
                listOf(
                    Condition.WifiConnected(),
                    Condition.BatteryLevel(CmpOp.LT, 30),
                ),
            )

        assertEquals(true, circuitConditionPass(condition, CircuitScenario(wifi = true, lowBattery = true), CircuitScenario()))
        assertEquals(false, circuitConditionPass(condition, CircuitScenario(wifi = true, lowBattery = false), CircuitScenario()))
    }

    @Test
    fun `circuit condition evaluation leaves unsupported leaves unknown`() {
        assertNull(circuitConditionPass(Condition.AirplaneModeOn(true), CircuitScenario(), CircuitScenario()))
    }

    @Test
    fun `circuit labels use compact showcase wording`() {
        val units = testUnits()
        val actions =
            listOf(
                Action.SetDnd(com.tdvorak.nothingmodes.engine.model.DndMode.PRIORITY),
                Action.SetBrightness(38),
                Action.SetUltraDim(50),
                Action.SetBatterySaver(true),
            )

        assertEquals("DND", circuitActionDisplayName(actions[0], units))
        assertEquals("15%", circuitActionNodeLabel(actions[1], units))
        assertEquals("Dim 50%", circuitActionNodeLabel(actions[2], units))
        assertEquals("Battery Saver", circuitActionDisplayName(actions[3], units))
        assertEquals("Do Not Disturb", actionRailTitle(actions[0], units))
    }

    @Test
    fun `condition mode labels match builder combinators`() {
        assertEquals("ALL", conditionModeLabel(Condition.WifiConnected()))
        assertEquals("ANY", conditionModeLabel(Condition.Or(listOf(Condition.Charging(true)))))
        assertEquals("NONE", conditionModeLabel(Condition.Not(Condition.Or(listOf(Condition.Charging(true))))))
    }

    @Test
    fun `icon aliases map showcase names to semantic icons`() {
        assertEquals(Icons.Outlined.DarkMode, iconForName("moon"))
        assertEquals(Icons.Outlined.Headphones, iconForName("headphones"))
        assertEquals(Icons.Outlined.Headphones, iconForName("buds"))
        assertEquals(Icons.Outlined.School, iconForName("school"))
        assertNotEquals(Icons.Outlined.Star, iconForName("zap"))
        assertNotEquals(Icons.Outlined.Star, iconForName("shield"))
        assertNotEquals(Icons.Outlined.Star, iconForName("dim"))
    }

    @Test
    fun `time window trigger is met inside the overnight window and red outside`() {
        val trigger = Trigger.TimeWindow("22:00", "06:50", "UTC")
        assertEquals(true, circuitTriggerPass(trigger, CircuitScenario(timeMinutes = 22 * 60 + 30), CircuitScenario()))
        assertEquals(true, circuitTriggerPass(trigger, CircuitScenario(timeMinutes = 6 * 60 + 49), CircuitScenario()))
        assertEquals(false, circuitTriggerPass(trigger, CircuitScenario(timeMinutes = 14 * 60), CircuitScenario()))
        assertEquals(false, circuitTriggerPass(trigger, CircuitScenario(timeMinutes = 6 * 60 + 50), CircuitScenario()))
    }

    @Test
    fun `time window condition evaluates simulated time`() {
        val condition = Condition.TimeWindow("22:00", "06:50", "UTC")
        assertEquals(true, circuitConditionPass(condition, CircuitScenario(timeMinutes = 23 * 60), CircuitScenario()))
        assertEquals(false, circuitConditionPass(condition, CircuitScenario(timeMinutes = 12 * 60), CircuitScenario()))
    }

    @Test
    fun `time window test chips pick an inside and an outside minute`() {
        val inside = windowInsideMinutes("22:00", "06:50")!!
        val outside = windowOutsideMinutes("22:00", "06:50")!!
        assertEquals(true, circuitConditionPass(Condition.TimeWindow("22:00", "06:50", "UTC"), CircuitScenario(timeMinutes = inside), CircuitScenario()))
        assertEquals(false, circuitConditionPass(Condition.TimeWindow("22:00", "06:50", "UTC"), CircuitScenario(timeMinutes = outside), CircuitScenario()))
    }

    @Test
    fun `time window trigger type label reads Time window`() {
        assertEquals("Time window", triggerTypeLabel(Trigger.TimeWindow("06:00", "18:00", "UTC"), testUnits()))
    }
}
