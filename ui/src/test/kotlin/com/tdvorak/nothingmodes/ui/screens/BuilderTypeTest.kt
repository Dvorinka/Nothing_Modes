package com.tdvorak.nothingmodes.ui.screens

import com.tdvorak.nothingmodes.engine.model.AutomationType
import com.tdvorak.nothingmodes.engine.model.Condition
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
    fun `additional state trigger also derives a mode`() {
        val state =
            BuilderState(
                trigger = Trigger.Manual,
                additionalTriggers = listOf(Trigger.ChargerConnected()),
            )
        assertEquals(AutomationType.MODE, state.effectiveType())
        assertEquals(2, state.allTriggers.size)
    }

    @Test
    fun `a picked type wins over the derived one`() {
        val picked = BuilderState(trigger = Trigger.ChargerConnected(), type = AutomationType.ROUTINE, typeChosen = true)
        assertEquals(AutomationType.ROUTINE, picked.effectiveType())
        val manualMode = BuilderState(trigger = Trigger.Manual, type = AutomationType.MODE, typeChosen = true)
        assertEquals(AutomationType.MODE, manualMode.effectiveType())
    }

    @Test
    fun `none inverts a single condition as well as a list`() {
        val first = Condition.Charging(true)
        val second = Condition.WifiConnected("Home")
        val state = BuilderState(conditionMode = ConditionMode.NONE, conditions = listOf(first))
        assertEquals(Condition.Not(Condition.Or(listOf(first))), state.combinedCondition())
        assertEquals(
            Condition.Not(Condition.Or(listOf(first, second))),
            state.copy(conditions = listOf(first, second)).combinedCondition(),
        )
        assertEquals(null, state.copy(conditions = emptyList()).combinedCondition())
    }
}
