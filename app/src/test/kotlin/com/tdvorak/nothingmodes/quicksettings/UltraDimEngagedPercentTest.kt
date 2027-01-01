package com.tdvorak.nothingmodes.quicksettings

import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.AutomationStatus
import com.tdvorak.nothingmodes.engine.model.AutomationType
import com.tdvorak.nothingmodes.engine.model.CmpOp
import com.tdvorak.nothingmodes.engine.model.Condition
import com.tdvorak.nothingmodes.engine.model.CreatedBy
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.runtime.InMemoryAutomationStore
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The quiet "Turn on" entry is the only way back to a dim that a mode engages,
 * so the lookup must see a dim buried in the wrappers stored plans keep
 * (groups, per-action error policies, conditions) and in routines a mode runs.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UltraDimEngagedPercentTest {
    private val store = InMemoryAutomationStore()

    @Test
    fun `reads a top level dim`() =
        runBlocking {
            assertEquals(50, engaged(listOf(Action.SetUltraDim(50))))
        }

    @Test
    fun `reads a dim inside nested groups`() =
        runBlocking {
            val actions =
                listOf(
                    Action.Group(
                        name = "outer",
                        actions = listOf(Action.Group(name = "inner", actions = listOf(Action.SetUltraDim(70)))),
                    ),
                )
            assertEquals(70, engaged(actions))
        }

    @Test
    fun `reads a dim behind an error policy or a condition`() =
        runBlocking {
            assertEquals(40, engaged(listOf(Action.WithPolicy(Action.SetUltraDim(40)))))
            assertEquals(
                30,
                engaged(
                    listOf(
                        Action.Conditional(
                            condition = Condition.BatteryLevel(CmpOp.LT, 30),
                            action = Action.SetUltraDim(30),
                        ),
                    ),
                ),
            )
        }

    @Test
    fun `reads a dim inside a routine the mode runs`() =
        runBlocking {
            store.save(
                Automation(
                    id = AutomationId("sleep-steps"),
                    name = "Sleep steps",
                    type = AutomationType.ROUTINE,
                    createdBy = CreatedBy.USER,
                    status = AutomationStatus.ARMED,
                    trigger = Trigger.Manual,
                    actions = listOf(Action.Group(name = "steps", actions = listOf(Action.SetUltraDim(25)))),
                ),
            )
            assertEquals(25, engaged(listOf(Action.RunMode("sleep-steps"))))
        }

    @Test
    fun `ignores a mode that turns the dim off or has no dim`() =
        runBlocking {
            assertNull(engaged(listOf(Action.SetUltraDim(0))))
            assertNull(engaged(listOf(Action.Group(name = "none", actions = listOf(Action.SetBrightness(40))))))
        }

    private suspend fun engaged(actions: List<Action>): Int? =
        UltraDimNotifier.engagedPercentFrom(listOf("sleep"), mapOf("sleep" to actions), store)
}
