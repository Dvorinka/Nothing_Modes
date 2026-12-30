package com.tdvorak.nothingmodes.ui.screens

import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.AutomationStatus
import com.tdvorak.nothingmodes.engine.model.AutomationType
import com.tdvorak.nothingmodes.engine.model.CreatedBy
import com.tdvorak.nothingmodes.engine.model.DndMode
import com.tdvorak.nothingmodes.engine.model.Trigger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AutomationAdvisorTest {
    @Test
    fun `state trigger auto detects mode`() {
        val advice = adviseAutomationType(Trigger.ChargerConnected(), emptyList())
        assertEquals(AutomationType.MODE, advice.type)
    }

    @Test
    fun `additional state trigger auto detects mode`() {
        val advice = adviseAutomationType(listOf(Trigger.Manual, Trigger.ChargerConnected()), emptyList())
        assertEquals(AutomationType.MODE, advice.type)
    }

    @Test
    fun `manual trigger auto detects routine`() {
        val advice = adviseAutomationType(Trigger.Manual, emptyList())
        assertEquals(AutomationType.ROUTINE, advice.type)
    }

    @Test
    fun `end actions auto detect mode even for a manual trigger`() {
        val advice = adviseAutomationType(Trigger.Manual, listOf(Action.SetDnd(DndMode.PRIORITY)))
        assertEquals(AutomationType.MODE, advice.type)
    }

    @Test
    fun `mode with reusable steps suggests split`() {
        val suggestion =
            splitSuggestion(
                "Bedtime",
                listOf(Action.SetDnd(DndMode.TOTAL), Action.SetBrightness(level = 20)),
                AutomationType.MODE,
            )
        assertNotNull(suggestion)
        assertEquals("Bedtime steps", suggestion!!.routineName)
        assertEquals(2, suggestion.actionCount)
    }

    @Test
    fun `single step is never split`() {
        assertNull(splitSuggestion("One", listOf(Action.SetDnd(DndMode.TOTAL)), AutomationType.MODE))
        assertNull(splitSuggestion("One", listOf(Action.SetDnd(DndMode.TOTAL)), AutomationType.ROUTINE))
    }

    @Test
    fun `short routine is not split until it has three reusable steps`() {
        val two = listOf(Action.SetDnd(DndMode.TOTAL), Action.SetBrightness(level = 20))
        assertNull(splitSuggestion("Short", two, AutomationType.ROUTINE))
        assertNotNull(splitSuggestion("Short", two + Action.SetDnd(DndMode.OFF), AutomationType.ROUTINE))
    }

    @Test
    fun `linked routine restore count explains hidden restores after split`() {
        val routine =
            Automation(
                id = AutomationId("bedtime-steps"),
                name = "Bedtime steps",
                type = AutomationType.ROUTINE,
                createdBy = CreatedBy.USER,
                status = AutomationStatus.ARMED,
                trigger = Trigger.Manual,
                actions = listOf(Action.SetDnd(DndMode.TOTAL), Action.SetBrightness(level = 20, restore = true)),
            )
        assertEquals(
            2,
            linkedRoutineRestoreCount(listOf(Action.RunMode("bedtime-steps")), listOf(routine)),
        )
        assertEquals(
            0,
            linkedRoutineRestoreCount(listOf(Action.RunMode("missing")), listOf(routine)),
        )
    }

    @Test
    fun `an existing run routine wrapper is not suggested again`() {
        val wrapped = listOf(Action.RunMode("routine-id"), Action.SetDnd(DndMode.OFF))
        assertNull(splitSuggestion("Wrapper", wrapped, AutomationType.ROUTINE))
    }
}
