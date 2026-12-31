package com.tdvorak.nothingmodes.engine

import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.AutomationStatus
import com.tdvorak.nothingmodes.engine.model.AutomationType
import com.tdvorak.nothingmodes.engine.model.CreatedBy
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.runtime.ActionExecutor
import com.tdvorak.nothingmodes.engine.runtime.ActionResult
import com.tdvorak.nothingmodes.engine.runtime.ActiveModeState
import com.tdvorak.nothingmodes.engine.runtime.Engine
import com.tdvorak.nothingmodes.engine.runtime.InMemoryAutomationStore
import com.tdvorak.nothingmodes.engine.runtime.ModeActivationProvider
import com.tdvorak.nothingmodes.engine.runtime.ModeActivationSink
import com.tdvorak.nothingmodes.engine.runtime.TriggerEnvelope
import com.tdvorak.nothingmodes.engine.runtime.TriggerEvent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ActiveModeOwnershipTest {
    @Test
    fun `active mode publishes referenced routine and ultra dim ownership then clears on end`() =
        runTest {
            ActiveModeState.publish(emptyList())
            val store = InMemoryAutomationStore()
            val steps =
                Automation(
                    id = AutomationId("sleep-steps"),
                    name = "Sleep steps",
                    type = AutomationType.ROUTINE,
                    createdBy = CreatedBy.USER,
                    status = AutomationStatus.ARMED,
                    trigger = Trigger.Manual,
                    actions = listOf(Action.SetUltraDim(70)),
                )
            val mode =
                Automation(
                    id = AutomationId("sleep"),
                    name = "Sleep",
                    type = AutomationType.MODE,
                    createdBy = CreatedBy.USER,
                    status = AutomationStatus.ARMED,
                    trigger = Trigger.Manual,
                    actions = listOf(Action.RunMode(steps.id.value)),
                )
            store.save(steps)
            store.save(mode)
            val active = mutableSetOf<String>()
            val sink =
                object : ModeActivationSink {
                    override suspend fun activate(
                        automationId: AutomationId,
                        atMillis: Long,
                    ) {
                        active.add(automationId.value)
                    }

                    override suspend fun deactivate(
                        automationId: AutomationId,
                        atMillis: Long,
                    ) {
                        active.remove(automationId.value)
                    }
                }
            val engine =
                Engine(
                    store = store,
                    executor = ActionExecutor { _, _ -> ActionResult.Success },
                    modeActivationSink = sink,
                    modeActivationProvider = ModeActivationProvider { active.toList() },
                )

            engine.onTrigger(
                TriggerEnvelope(
                    id = "ev-1",
                    event = TriggerEvent.ManualFired("ev-1", mode.id),
                    receivedAtMillis = 1L,
                ),
            )

            assertEquals(listOf("Sleep"), ActiveModeState.activeNames.value)
            assertTrue("sleep-steps" in ActiveModeState.routineIds.value)
            assertTrue(ActiveModeState.isRoutineOwned("sleep-steps"))
            assertTrue(ActiveModeState.isUltraDimOwned())

            engine.endAutomation(mode)

            assertTrue(ActiveModeState.activeNames.value.isEmpty())
            assertFalse(ActiveModeState.isRoutineOwned("sleep-steps"))
            assertFalse(ActiveModeState.isUltraDimOwned())
        }
}
