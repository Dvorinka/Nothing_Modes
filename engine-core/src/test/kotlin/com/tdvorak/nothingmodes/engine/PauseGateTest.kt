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
import com.tdvorak.nothingmodes.engine.runtime.Engine
import com.tdvorak.nothingmodes.engine.runtime.InMemoryAutomationStore
import com.tdvorak.nothingmodes.engine.runtime.ModeActivationProvider
import com.tdvorak.nothingmodes.engine.runtime.TriggerEnvelope
import com.tdvorak.nothingmodes.engine.runtime.TriggerEvent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** The user-pause gate: automatic fires are suppressed while
 *  pausedUntilMillis lies in the future; manual runs and window ends are not. */
class PauseGateTest {
    private val now = 1_000_000L

    private fun makeAutomation(
        id: String,
        trigger: Trigger = Trigger.Boot,
        type: AutomationType = AutomationType.ROUTINE,
        pausedUntil: Long? = null,
    ) = Automation(
        id = AutomationId(id),
        name = id,
        type = type,
        createdBy = CreatedBy.USER,
        status = AutomationStatus.ARMED,
        trigger = trigger,
        actions = listOf(Action.Vibrate(100)),
        pausedUntilMillis = pausedUntil,
    )

    private fun engine(store: InMemoryAutomationStore, activeIds: List<String> = emptyList()) =
        Engine(
            store = store,
            executor = ActionExecutor { _, _ -> ActionResult.Success },
            modeActivationProvider = ModeActivationProvider { activeIds },
            now = { now },
        )

    private fun envelope(event: TriggerEvent) =
        TriggerEnvelope(id = event.eventId, event = event, receivedAtMillis = now)

    @Test
    fun `automatic fire is suppressed while pause is in the future`() =
        runTest {
            val store = InMemoryAutomationStore()
            store.save(makeAutomation("paused", pausedUntil = now + 60_000))

            val outcomes = engine(store).onTrigger(envelope(TriggerEvent.BootCompleted("e1")))

            assertEquals(0, outcomes.size)
        }

    @Test
    fun `automatic fire proceeds once the pause has expired`() =
        runTest {
            val store = InMemoryAutomationStore()
            store.save(makeAutomation("expired", pausedUntil = now - 1))

            val outcomes = engine(store).onTrigger(envelope(TriggerEvent.BootCompleted("e2")))

            assertEquals(1, outcomes.size)
        }

    @Test
    fun `unpaused automation fires normally`() =
        runTest {
            val store = InMemoryAutomationStore()
            store.save(makeAutomation("plain", pausedUntil = null))

            val outcomes = engine(store).onTrigger(envelope(TriggerEvent.BootCompleted("e3")))

            assertEquals(1, outcomes.size)
        }

    @Test
    fun `manual run bypasses an active pause`() =
        runTest {
            val store = InMemoryAutomationStore()
            store.save(makeAutomation("manual", pausedUntil = now + 60_000))

            val outcomes =
                engine(store).onTrigger(
                    envelope(TriggerEvent.ManualFired("e4", AutomationId("manual"))),
                )

            assertEquals(1, outcomes.size)
            assertFalse(outcomes.single().isNestedRun)
        }

    @Test
    fun `manual run targets an automation whose own trigger is automatic`() =
        runTest {
            // Routines activate modes through this path: the forced run skips
            // trigger-shape matching but still targets exactly one automation.
            val store = InMemoryAutomationStore()
            store.save(makeAutomation("automatic", trigger = Trigger.Boot, type = AutomationType.MODE))

            var seenDepth = -1
            val depthEngine =
                Engine(
                    store = store,
                    executor =
                        ActionExecutor { _, context ->
                            seenDepth = context.chainDepth
                            ActionResult.Success
                        },
                    modeActivationProvider = ModeActivationProvider { emptyList() },
                    now = { now },
                )

            val outcomes =
                depthEngine.onTrigger(
                    envelope(TriggerEvent.ManualFired("e4b", AutomationId("automatic"), chainDepth = 3)),
                )

            assertEquals(1, outcomes.size)
            assertEquals(3, seenDepth)
            assertTrue(outcomes.single().isNestedRun)
        }

    @Test
    fun `window end is never blocked by a pause`() =
        runTest {
            // A swallowed end would strand the mode active with its settings
            // stuck on — this is the case the gate must never suppress.
            val store = InMemoryAutomationStore()
            val automation =
                makeAutomation(
                    "windowed",
                    trigger = Trigger.TimeWindow("22:00", "07:00", "Europe/Prague"),
                    type = AutomationType.MODE,
                    pausedUntil = now + 60_000,
                )
            store.save(automation)
            val active = engine(store, activeIds = listOf("windowed"))

            val outcomes =
                active.onTrigger(
                    envelope(TriggerEvent.ModeWindowEnd("e5", automation.id, atMillis = now)),
                )

            assertEquals(1, outcomes.size)
        }
}
