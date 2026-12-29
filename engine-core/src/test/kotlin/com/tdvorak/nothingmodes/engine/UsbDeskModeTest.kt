package com.tdvorak.nothingmodes.engine

import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.AutomationStatus
import com.tdvorak.nothingmodes.engine.model.AutomationType
import com.tdvorak.nothingmodes.engine.model.ChargerSource
import com.tdvorak.nothingmodes.engine.model.CreatedBy
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.runtime.ActionExecutor
import com.tdvorak.nothingmodes.engine.runtime.ActionResult
import com.tdvorak.nothingmodes.engine.runtime.DeviceState
import com.tdvorak.nothingmodes.engine.runtime.Engine
import com.tdvorak.nothingmodes.engine.runtime.InMemoryAutomationStore
import com.tdvorak.nothingmodes.engine.runtime.ModeActivationProvider
import com.tdvorak.nothingmodes.engine.runtime.ModeActivationSink
import com.tdvorak.nothingmodes.engine.runtime.RestoreIssueSink
import com.tdvorak.nothingmodes.engine.runtime.SettingReader
import com.tdvorak.nothingmodes.engine.runtime.StateProvider
import com.tdvorak.nothingmodes.engine.runtime.StateSnapshot
import com.tdvorak.nothingmodes.engine.runtime.StateSnapshotStore
import com.tdvorak.nothingmodes.engine.runtime.TriggerEnvelope
import com.tdvorak.nothingmodes.engine.runtime.TriggerEvent
import com.tdvorak.nothingmodes.engine.runtime.UsbDeskPause
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class UsbDeskModeTest {
    private class Fixture(
        val actions: List<Action> = listOf(Action.SetAutoBrightness(false), Action.SetBrightness(26, restore = true)),
        val paused: Boolean = false,
    ) {
        var powerSource: String = "none"
        val device = mutableMapOf(
            "screen_brightness" to "180",
            "screen_brightness_mode" to "1",
            "reduce_bright_colors_activated" to "0",
            "ultra_dim" to "0",
        )
        val activeIds = mutableSetOf<String>()
        val snapshots = mutableListOf<StateSnapshot>()
        val executed = mutableListOf<Action>()
        val restoredIssues = mutableListOf<Set<String>>()
        var failAction: (Action) -> Boolean = { false }
        val pause = object : UsbDeskPause {
            override var paused: Boolean = this@Fixture.paused
        }
        val store = InMemoryAutomationStore()
        val mode = Automation(
            id = AutomationId("usb-desk"),
            name = "USB desk mode",
            type = AutomationType.MODE,
            createdBy = CreatedBy.IMPORT,
            status = AutomationStatus.ARMED,
            trigger = Trigger.ChargerConnected(
                connected = true,
                source = ChargerSource.USB,
                pauseUntilUnplugged = true,
            ),
            actions = actions,
            enabled = true,
        )

        init {
            kotlinx.coroutines.runBlocking { store.save(mode) }
        }

        fun engine(): Engine =
            Engine(
                store = store,
                executor = ActionExecutor { action, _ ->
                    executed += action
                    if (failAction(action)) {
                        ActionResult.PermissionRequired
                    } else {
                        when (action) {
                            is Action.SetBrightness -> device["screen_brightness"] = action.level.toString()
                            is Action.SetAutoBrightness -> device["screen_brightness_mode"] = if (action.on) "1" else "0"
                            is Action.SetExtraDim -> device["reduce_bright_colors_activated"] = if (action.on) "1" else "0"
                            is Action.SetUltraDim -> device["ultra_dim"] = action.percent.toString()
                            else -> Unit
                        }
                        ActionResult.Success
                    }
                },
                snapshotStore = object : StateSnapshotStore {
                    override suspend fun save(snapshot: StateSnapshot) {
                        snapshots.removeAll { it.automationId == snapshot.automationId && it.settingKey == snapshot.settingKey }
                        snapshots += snapshot
                    }

                    override suspend fun forAutomation(id: AutomationId): List<StateSnapshot> =
                        snapshots.filter { it.automationId == id }

                    override suspend fun deleteForAutomation(id: AutomationId) {
                        snapshots.removeAll { it.automationId == id }
                    }
                },
                settingReader = SettingReader { key -> device[key] },
                modeActivationProvider = ModeActivationProvider { activeIds.toList() },
                modeActivationSink = object : ModeActivationSink {
                    override suspend fun activate(automationId: AutomationId, atMillis: Long) {
                        activeIds += automationId.value
                    }

                    override suspend fun deactivate(automationId: AutomationId, atMillis: Long) {
                        activeIds -= automationId.value
                    }
                },
                stateProvider = StateProvider {
                    DeviceState(values = mapOf("charging_source" to powerSource))
                },
                restoreIssues = RestoreIssueSink { _, keys -> restoredIssues += keys },
                usbDeskPause = pause,
                now = { 1_000L },
            )

        fun event(
            id: String,
            connected: Boolean,
            source: ChargerSource? = if (connected) ChargerSource.USB else null,
            initial: Boolean = false,
        ): TriggerEnvelope {
            powerSource = if (connected) (source?.name?.lowercase() ?: "unknown") else "none"
            return TriggerEnvelope(
                id = id,
                event = TriggerEvent.ChargerConnectedChanged(
                    eventId = id,
                    connected = connected,
                    source = source,
                    initialObservation = initial,
                ),
                receivedAtMillis = 1_000L,
            )
        }
    }

    @Test
    fun `USB power applies reversible brightness and adaptive brightness, unplug preserves both`() =
        runTest {
            val f = Fixture()
            val engine = f.engine()

            val applied = engine.onTrigger(f.event("connect", connected = true))
            assertEquals(1, applied.size)
            assertEquals("26", f.device["screen_brightness"])
            assertEquals("0", f.device["screen_brightness_mode"])
            assertEquals(setOf("screen_brightness", "screen_brightness_mode"), f.snapshots.map { it.settingKey }.toSet())
            assertTrue("usb-desk" in f.activeIds)

            val ended = engine.onTrigger(f.event("unplug", connected = false))
            assertEquals(1, ended.size)
            assertTrue(ended.single().isDeactivation)
            assertEquals("180", f.device["screen_brightness"])
            assertEquals("1", f.device["screen_brightness_mode"])
            assertTrue(f.snapshots.isEmpty())
            assertFalse("usb-desk" in f.activeIds)
        }

    @Test
    fun `manual restore pauses the rest of the connection and duplicate events do not reapply`() =
        runTest {
            val f = Fixture()
            val engine = f.engine()
            engine.onTrigger(f.event("connect", connected = true))

            assertTrue(engine.endAutomationManually(f.mode))
            assertEquals("180", f.device["screen_brightness"])
            assertEquals("1", f.device["screen_brightness_mode"])
            assertTrue(f.pause.paused)
            val executedAfterRestore = f.executed.size

            engine.onTrigger(f.event("duplicate-connect", connected = true))
            assertEquals(executedAfterRestore, f.executed.size)
            assertFalse("usb-desk" in f.activeIds)

            // Still paused across a second duplicate while attached.
            engine.onTrigger(f.event("duplicate-connect-2", connected = true))
            assertEquals(executedAfterRestore, f.executed.size)

            // Unplug clears the override without touching the untouched display.
            engine.onTrigger(f.event("unplug", connected = false))
            assertFalse(f.pause.paused)

            engine.onTrigger(f.event("reconnect", connected = true))
            assertEquals("26", f.device["screen_brightness"])
            assertTrue("usb-desk" in f.activeIds)
        }

    @Test
    fun `connection pause survives process death and rearms only after reconnect`() =
        runTest {
            val f = Fixture()
            val firstProcess = f.engine()
            firstProcess.onTrigger(f.event("connect", connected = true))
            firstProcess.endAutomationManually(f.mode)
            assertTrue(f.pause.paused)

            // New engine instance, same persisted override and still attached.
            val secondProcess = f.engine()
            val beforeUnplug = secondProcess.onTrigger(f.event("initial-attached", connected = true, initial = true))
            assertTrue(beforeUnplug.isEmpty())
            assertFalse("usb-desk" in f.activeIds)
            assertEquals("180", f.device["screen_brightness"])

            secondProcess.onTrigger(f.event("unplug", connected = false))
            assertFalse(f.pause.paused)
            assertEquals(1, secondProcess.onTrigger(f.event("reconnect", connected = true)).size)
            assertTrue("usb-desk" in f.activeIds)
        }

    @Test
    fun `process restart while active restores the display and holds pause until replug`() =
        runTest {
            val f = Fixture()
            val firstProcess = f.engine()
            firstProcess.onTrigger(f.event("connect", connected = true))
            assertTrue("usb-desk" in f.activeIds)
            assertEquals("26", f.device["screen_brightness"])

            val secondProcess = f.engine()
            val outcomes = secondProcess.onTrigger(f.event("process-restart", connected = true, initial = true))
            assertEquals(1, outcomes.size)
            assertTrue(outcomes.single().isDeactivation)
            assertEquals("180", f.device["screen_brightness"])
            assertEquals("1", f.device["screen_brightness_mode"])
            assertFalse("usb-desk" in f.activeIds)
            assertTrue(f.pause.paused)
            assertTrue(f.snapshots.isEmpty())
        }

    @Test
    fun `initial observation starts an enabled inactive mode when USB power is already present`() =
        runTest {
            val f = Fixture()
            val outcome = f.engine().onTrigger(f.event("initial-powered", connected = true, initial = true))
            assertEquals(1, outcome.size)
            assertEquals("26", f.device["screen_brightness"])
            assertTrue("usb-desk" in f.activeIds)
        }

    @Test
    fun `permission denial during apply restores what ran, clears state, and pauses the connection`() =
        runTest {
            val f = Fixture()
            f.failAction = { it is Action.SetBrightness }
            val engine = f.engine()
            val outcomes = engine.onTrigger(f.event("connect", connected = true))

            val applied = outcomes.single().results
            assertEquals(ActionResult.Success, applied[0])
            assertEquals(ActionResult.PermissionRequired, applied[1])
            // Auto-brightness was written before the failure and must be put back.
            assertEquals("1", f.device["screen_brightness_mode"])
            assertEquals("180", f.device["screen_brightness"])
            assertTrue(f.snapshots.isEmpty())
            assertFalse("usb-desk" in f.activeIds)
            assertTrue(f.pause.paused)
        }

    @Test
    fun `failed restore keeps snapshots and reports the display keys for manual escape`() =
        runTest {
            val f = Fixture()
            val engine = f.engine()
            engine.onTrigger(f.event("connect", connected = true))

            f.failAction = { it is Action.SetAutoBrightness }
            val ended = engine.onTrigger(f.event("unplug", connected = false))
            assertTrue(ended.single().isDeactivation)
            assertFalse("usb-desk" in f.activeIds)
            assertEquals(setOf("screen_brightness_mode"), f.restoredIssues.single())
            assertEquals(2, f.snapshots.size)
            assertEquals("180", f.device["screen_brightness"])
        }

    @Test
    fun `unrelated power sources neither start nor break the USB trigger`() =
        runTest {
            val f = Fixture()
            val engine = f.engine()

            assertTrue(engine.onTrigger(f.event("ac", connected = true, source = ChargerSource.AC)).isEmpty())
            assertTrue(engine.onTrigger(f.event("wireless", connected = true, source = ChargerSource.WIRELESS)).isEmpty())
            assertTrue(engine.onTrigger(f.event("dock", connected = true, source = ChargerSource.DOCK)).isEmpty())
            assertFalse("usb-desk" in f.activeIds)
            assertEquals("180", f.device["screen_brightness"])
            assertTrue(f.executed.isEmpty())
        }

    @Test
    fun `extra dim option snapshots and restores its previous state`() =
        runTest {
            val f = Fixture(actions = listOf(Action.SetExtraDim(true, restore = true)))
            val engine = f.engine()
            engine.onTrigger(f.event("connect", connected = true))
            assertEquals("1", f.device["reduce_bright_colors_activated"])
            assertEquals("0", f.snapshots.single().previousValue)

            engine.onTrigger(f.event("unplug", connected = false))
            assertEquals("0", f.device["reduce_bright_colors_activated"])
            assertTrue(f.snapshots.isEmpty())
        }
}
