package com.tdvorak.nothingmodes.automation.lifecycle

import android.content.Context
import android.os.Build
import androidx.test.core.app.ApplicationProvider
import com.tdvorak.nothingmodes.capabilities.PendingUnlockStore
import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.AutomationStatus
import com.tdvorak.nothingmodes.engine.model.AutomationType
import com.tdvorak.nothingmodes.engine.model.CreatedBy
import com.tdvorak.nothingmodes.engine.model.DndMode
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.runtime.ActionExecutor
import com.tdvorak.nothingmodes.engine.runtime.ActionResult
import com.tdvorak.nothingmodes.engine.runtime.Engine
import com.tdvorak.nothingmodes.engine.runtime.InMemoryAutomationStore
import com.tdvorak.nothingmodes.engine.runtime.ModeActivationProvider
import com.tdvorak.nothingmodes.engine.runtime.NoopAuditSink
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Pins unlock replay scope: manual setting changes stay untouched unless a
 *  queued write had to win the keyguard race. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.UPSIDE_DOWN_CAKE])
class UnlockReapplyTest {
    private class Harness(
        private val result: (Action) -> ActionResult = { ActionResult.Success },
    ) {
        val mode =
            Automation(
                id = AutomationId("mode-night"),
                name = "Night",
                type = AutomationType.MODE,
                createdBy = CreatedBy.USER,
                status = AutomationStatus.ARMED,
                trigger = Trigger.TimeWindow("22:00", "07:00", "Europe/Prague"),
                actions =
                    listOf(
                        Action.SetBrightness(32),
                        Action.SetDnd(DndMode.PRIORITY),
                    ),
            )
        val executed = mutableListOf<Action>()
        private val executor =
            ActionExecutor { action, _ ->
                executed.add(action)
                result(action)
            }
        val store = InMemoryAutomationStore()
        private val engine =
            Engine(
                store = store,
                executor = executor,
                modeActivationProvider = ModeActivationProvider { listOf(mode.id.value) },
            )
        private val context: Context = ApplicationProvider.getApplicationContext()
        private val suffix = System.nanoTime().toString()
        val lockedStore = PendingUnlockStore(context, "locked-test-$suffix")
        val pendingStore = PendingUnlockStore(context, "pending-test-$suffix")
        val service =
            AutomationService().apply {
                engine = this@Harness.engine
                pendingUnlockStore = this@Harness.pendingStore
                lockedWriteStore = this@Harness.lockedStore
                actionExecutor = executor
                auditSink = NoopAuditSink
            }
    }

    @Test
    fun `unlock without replayed writes does not reapply active mode settings`() =
        runTest {
            val harness = Harness()
            harness.store.save(harness.mode)

            harness.service.processUnlockQueuesAndReapply()

            assertTrue(harness.executed.isEmpty())
        }

    @Test
    fun `unlock replay reapplies only the settings the replay touched`() =
        runTest {
            val harness = Harness()
            harness.store.save(harness.mode)
            harness.lockedStore.enqueue(AutomationId("mode-night"), Action.SetDnd(DndMode.TOTAL))

            harness.service.processUnlockQueuesAndReapply()

            assertEquals(2, harness.executed.count { it is Action.SetDnd })
            assertEquals(DndMode.TOTAL, (harness.executed[0] as Action.SetDnd).mode)
            assertEquals(DndMode.PRIORITY, (harness.executed[1] as Action.SetDnd).mode)
            assertEquals(0, harness.executed.count { it is Action.SetBrightness })
        }

    @Test
    fun `still deferred replay does not reapply active mode settings`() =
        runTest {
            val harness = Harness { ActionResult.DeferredUntilUnlock }
            harness.store.save(harness.mode)
            harness.lockedStore.enqueue(AutomationId("mode-night"), Action.SetDnd(DndMode.TOTAL))

            harness.service.processUnlockQueuesAndReapply()

            assertEquals(listOf(Action.SetDnd(DndMode.TOTAL)), harness.executed)
        }
}
