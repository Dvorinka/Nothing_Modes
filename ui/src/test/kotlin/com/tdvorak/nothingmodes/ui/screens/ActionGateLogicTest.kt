package com.tdvorak.nothingmodes.ui.screens

import com.tdvorak.nothingmodes.engine.model.Condition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ActionGateLogicTest {
    @Test
    fun `single condition skip-if mode serializes to not condition and round-trips`() {
        val condition = Condition.BluetoothConnected("Car")
        val gate = combineGateConditions(listOf(condition), ConditionMode.NONE)

        assertEquals(Condition.Not(condition), gate)
        assertEquals(ConditionMode.NONE, gateModeFor(gate))
        assertEquals(listOf(condition), gateConditionRows(gate))
    }

    @Test
    fun `multi condition skip-if mode stores negated or and restores rows and mode`() {
        val car = Condition.BluetoothConnected("Car")
        val charging = Condition.Charging(true)
        val gate = combineGateConditions(listOf(car, charging), ConditionMode.NONE)

        assertEquals(Condition.Not(Condition.Or(listOf(car, charging))), gate)
        assertEquals(ConditionMode.NONE, gateModeFor(gate))
        assertEquals(listOf(car, charging), gateConditionRows(gate))
    }

    @Test
    fun `per-condition not survives inside all and any groups`() {
        val car = Condition.BluetoothConnected("Car")
        val charging = Condition.Charging(true)
        val inverted = Condition.Not(car)
        val allGate = combineGateConditions(listOf(inverted, charging), ConditionMode.ALL)
        val anyGate = combineGateConditions(listOf(inverted, charging), ConditionMode.ANY)

        assertEquals(Condition.And(listOf(inverted, charging)), allGate)
        assertEquals(Condition.Or(listOf(inverted, charging)), anyGate)
        assertEquals(ConditionMode.ALL, gateModeFor(allGate))
        assertEquals(ConditionMode.ANY, gateModeFor(anyGate))
        assertTrue(Condition.Not(car) in gateConditionRows(allGate))
        assertTrue(Condition.Not(car) in gateConditionRows(anyGate))
    }

    @Test
    fun `empty conditions produce no gate`() {
        assertEquals(null, combineGateConditions(emptyList(), ConditionMode.ALL))
        assertEquals(ConditionMode.ALL, gateModeFor(null))
        assertEquals(emptyList<Condition>(), gateConditionRows(null))
    }
}
