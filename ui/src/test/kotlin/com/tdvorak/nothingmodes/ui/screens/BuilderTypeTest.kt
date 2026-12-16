package com.tdvorak.nothingmodes.ui.screens

import com.tdvorak.nothingmodes.engine.model.AutomationType
import com.tdvorak.nothingmodes.engine.model.Trigger
import org.junit.Assert.assertEquals
import org.junit.Test

class BuilderTypeTest {
    @Test
    fun `type follows the trigger until the user picks one`() {
        val charger = BuilderState(trigger = Trigger.ChargerConnected())
        assertEquals(AutomationType.MODE, charger.effectiveType())
        assertEquals(AutomationType.ROUTINE, BuilderState(trigger = Trigger.Manual).effectiveType())
        // A stale default type is ignored while nothing was picked.
        assertEquals(AutomationType.MODE, charger.copy(type = AutomationType.ROUTINE).effectiveType())
    }

    @Test
    fun `a picked type wins over the derived one`() {
        val picked = BuilderState(trigger = Trigger.ChargerConnected(), type = AutomationType.ROUTINE, typeChosen = true)
        assertEquals(AutomationType.ROUTINE, picked.effectiveType())
        val manualMode = BuilderState(trigger = Trigger.Manual, type = AutomationType.MODE, typeChosen = true)
        assertEquals(AutomationType.MODE, manualMode.effectiveType())
    }
}
