package com.tdvorak.nothingmodes.engine

import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.AutomationStatus
import com.tdvorak.nothingmodes.engine.model.AutomationType
import com.tdvorak.nothingmodes.engine.model.Condition
import com.tdvorak.nothingmodes.engine.model.CreatedBy
import com.tdvorak.nothingmodes.engine.model.DndMode
import com.tdvorak.nothingmodes.engine.model.LocationMode
import com.tdvorak.nothingmodes.engine.model.ScreenOrientation
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.runtime.ActionExecutor
import com.tdvorak.nothingmodes.engine.runtime.ActionResult
import com.tdvorak.nothingmodes.engine.runtime.AuditEvent
import com.tdvorak.nothingmodes.engine.runtime.AuditKind
import com.tdvorak.nothingmodes.engine.runtime.AuditSink
import com.tdvorak.nothingmodes.engine.runtime.DeviceState
import com.tdvorak.nothingmodes.engine.runtime.Engine
import com.tdvorak.nothingmodes.engine.runtime.InMemoryAutomationStore
import com.tdvorak.nothingmodes.engine.runtime.ModeActivationProvider
import com.tdvorak.nothingmodes.engine.runtime.ModeActivationSink
import com.tdvorak.nothingmodes.engine.runtime.RestoreIssueSink
import com.tdvorak.nothingmodes.engine.runtime.SettingReader
import com.tdvorak.nothingmodes.engine.runtime.StateSnapshot
import com.tdvorak.nothingmodes.engine.runtime.StateSnapshotStore
import com.tdvorak.nothingmodes.engine.runtime.TriggerEnvelope
import com.tdvorak.nothingmodes.engine.runtime.TriggerEvent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.concurrent.atomic.AtomicInteger

class ConflictAndRestoreTest {
    private fun makeMode(
        id: String,
        name: String,
        priority: Int,
        actions: List<Action>,
        trigger: Trigger = Trigger.TimeWindow("22:00", "07:00", "Europe/Prague"),
    ) = Automation(
        id = AutomationId(id),
        name = name,
        type = AutomationType.MODE,
        createdBy = CreatedBy.USER,
        status = AutomationStatus.ARMED,
        trigger = trigger,
        actions = actions,
        priority = priority,
    )

    private fun envelope(
        id: String,
        event: TriggerEvent,
    ) = TriggerEnvelope(id = id, event = event, receivedAtMillis = 1000L)

    @Test
    fun `higher priority mode executes first`() =
        runTest {
            val store = InMemoryAutomationStore()
            val lowPriority =
                makeMode(
                    "mode-low",
                    "Low",
                    priority = 1,
                    actions = listOf(Action.SetBrightness(128)),
                    trigger = Trigger.Boot,
                )
            val highPriority =
                makeMode(
                    "mode-high",
                    "High",
                    priority = 10,
                    actions = listOf(Action.SetDnd(DndMode.TOTAL)),
                    trigger = Trigger.Boot,
                )
            store.save(lowPriority)
            store.save(highPriority)

            val executionOrder = mutableListOf<String>()
            val executor =
                ActionExecutor { _, context ->
                    executionOrder.add(context.automationId.value)
                    ActionResult.Success
                }

            val engine = Engine(store = store, executor = executor)
            engine.onTrigger(envelope("evt1", TriggerEvent.BootCompleted("evt1")))

            assertEquals(listOf("mode-high", "mode-low"), executionOrder)
        }

    @Test
    fun `mode activation records to mode activation sink`() =
        runTest {
            val store = InMemoryAutomationStore()
            val mode = makeMode("mode-sleep", "Sleep", priority = 10, actions = listOf(Action.SetDnd(DndMode.PRIORITY)))
            store.save(mode)

            val activations = mutableListOf<Pair<String, Long>>()
            val sink =
                object : ModeActivationSink {
                    override suspend fun activate(
                        automationId: AutomationId,
                        atMillis: Long,
                    ) {
                        activations.add(automationId.value to atMillis)
                    }

                    override suspend fun deactivate(
                        automationId: AutomationId,
                        atMillis: Long,
                    ) {}
                }

            val engine =
                Engine(
                    store = store,
                    executor = ActionExecutor { _, _ -> ActionResult.Success },
                    modeActivationSink = sink,
                )
            engine.onTrigger(envelope("evt1", TriggerEvent.ModeWindowStart("evt1", AutomationId("mode-sleep"), 1000L)))

            assertEquals(1, activations.size)
            assertEquals("mode-sleep", activations[0].first)
        }

    @Test
    fun `mode deactivation records to mode activation sink`() =
        runTest {
            val store = InMemoryAutomationStore()
            val mode = makeMode("mode-sleep", "Sleep", priority = 10, actions = listOf(Action.SetDnd(DndMode.PRIORITY)))
            store.save(mode)

            val deactivations = mutableListOf<Pair<String, Long>>()
            val sink =
                object : ModeActivationSink {
                    override suspend fun activate(
                        automationId: AutomationId,
                        atMillis: Long,
                    ) {}

                    override suspend fun deactivate(
                        automationId: AutomationId,
                        atMillis: Long,
                    ) {
                        deactivations.add(automationId.value to atMillis)
                    }
                }

            val engine =
                Engine(
                    store = store,
                    executor = ActionExecutor { _, _ -> ActionResult.Success },
                    modeActivationSink = sink,
                )
            engine.onTrigger(envelope("evt1", TriggerEvent.ModeWindowEnd("evt1", AutomationId("mode-sleep"), 1000L)))

            assertEquals(1, deactivations.size)
            assertEquals("mode-sleep", deactivations[0].first)
        }

    @Test
    fun `mode window start snapshots affected settings`() =
        runTest {
            val store = InMemoryAutomationStore()
            val mode =
                makeMode(
                    "mode-sleep",
                    "Sleep",
                    priority = 10,
                    actions =
                        listOf(
                            Action.SetBrightness(26, restore = true),
                            Action.SetExtraDim(true, restore = true),
                        ),
                )
            store.save(mode)

            val snapshots = mutableListOf<StateSnapshot>()
            val snapshotStore =
                object : StateSnapshotStore {
                    override suspend fun save(snapshot: StateSnapshot) {
                        snapshots.add(snapshot)
                    }

                    override suspend fun forAutomation(id: AutomationId): List<StateSnapshot> = snapshots.filter { it.automationId == id }

                    override suspend fun deleteForAutomation(id: AutomationId) {
                        snapshots.removeAll { it.automationId == id }
                    }
                }
            val settingReader =
                SettingReader { key ->
                    when (key) {
                        "screen_brightness" -> "128"
                        "reduce_bright_colors_activated" -> "0"
                        else -> null
                    }
                }

            val engine =
                Engine(
                    store = store,
                    executor = ActionExecutor { _, _ -> ActionResult.Success },
                    snapshotStore = snapshotStore,
                    settingReader = settingReader,
                )
            engine.onTrigger(envelope("evt1", TriggerEvent.ModeWindowStart("evt1", AutomationId("mode-sleep"), 1000L)))

            assertEquals(2, snapshots.size)
            assertTrue(snapshots.any { it.settingKey == "screen_brightness" && it.previousValue == "128" })
            assertTrue(snapshots.any { it.settingKey == "reduce_bright_colors_activated" && it.previousValue == "0" })
        }

    @Test
    fun `run mode step carries nested settings into mode snapshot and restore`() =
        runTest {
            val store = InMemoryAutomationStore()
            val routine =
                Automation(
                    id = AutomationId("routine-steps"),
                    name = "Mode steps",
                    type = AutomationType.ROUTINE,
                    createdBy = CreatedBy.USER,
                    status = AutomationStatus.ARMED,
                    trigger = Trigger.Manual,
                    actions = listOf(Action.SetUltraDim(percent = 70, restore = true)),
                )
            val mode =
                makeMode(
                    "mode-split",
                    "Split",
                    priority = 5,
                    trigger = Trigger.Manual,
                    actions = listOf(Action.RunMode(routine.id.value)),
                )
            store.save(routine)
            store.save(mode)

            val snapshots = mutableListOf<StateSnapshot>()
            val snapshotStore =
                object : StateSnapshotStore {
                    override suspend fun save(snapshot: StateSnapshot) {
                        snapshots.add(snapshot)
                    }

                    override suspend fun forAutomation(id: AutomationId): List<StateSnapshot> = snapshots.filter { it.automationId == id }

                    override suspend fun deleteForAutomation(id: AutomationId) {
                        snapshots.removeAll { it.automationId == id }
                    }
                }
            val activated = mutableListOf<Pair<String, List<Action>>>()
            val active = mutableSetOf<String>()
            val sink =
                object : ModeActivationSink {
                    override suspend fun activate(
                        automationId: AutomationId,
                        atMillis: Long,
                    ) = Unit

                    override suspend fun activateWithActions(
                        automationId: AutomationId,
                        atMillis: Long,
                        effectiveActions: List<Action>,
                    ) {
                        active.add(automationId.value)
                        activated.add(automationId.value to effectiveActions)
                    }

                    override suspend fun deactivate(
                        automationId: AutomationId,
                        atMillis: Long,
                    ) {
                        active.remove(automationId.value)
                    }
                }
            val executed = mutableListOf<Action>()
            val engine =
                Engine(
                    store = store,
                    executor =
                        ActionExecutor { action, _ ->
                            executed.add(action)
                            ActionResult.Success
                        },
                    snapshotStore = snapshotStore,
                    settingReader = SettingReader { key -> if (key == "ultra_dim") "0" else null },
                    modeActivationSink = sink,
                    modeActivationProvider = ModeActivationProvider { active.toList() },
                )

            engine.onTrigger(envelope("split-on", TriggerEvent.ManualFired("split-on", mode.id)))

            assertEquals(1, activated.size)
            assertTrue(activated.single().second.any { it is Action.SetUltraDim && it.percent == 70 })
            assertTrue(snapshots.any { it.automationId == mode.id && it.settingKey == "ultra_dim" && it.previousValue == "0" })

            val diagnostics = engine.evaluateDiagnostics(mode, DeviceState(now = 1000L), listOf(mode, routine))
            assertTrue("ultra_dim" in diagnostics.restoredKeys)

            engine.endAutomation(mode)

            assertTrue(executed.any { it is Action.SetUltraDim && it.percent == 0 })
            assertTrue(snapshots.none { it.automationId == mode.id })
        }

    @Test
    fun `mode window end restores previous settings via WriteSetting`() =
        runTest {
            val store = InMemoryAutomationStore()
            val mode =
                makeMode(
                    "mode-sleep",
                    "Sleep",
                    priority = 10,
                    actions =
                        listOf(
                            Action.SetBrightness(26, restore = true),
                            Action.SetExtraDim(true, restore = true),
                        ),
                )
            store.save(mode)

            val snapshots =
                mutableListOf(
                    StateSnapshot(AutomationId("mode-sleep"), "screen_brightness", "128", 1000),
                    StateSnapshot(AutomationId("mode-sleep"), "reduce_bright_colors_activated", "0", 1000),
                )
            val snapshotStore =
                object : StateSnapshotStore {
                    override suspend fun save(snapshot: StateSnapshot) {
                        snapshots.add(snapshot)
                    }

                    override suspend fun forAutomation(id: AutomationId): List<StateSnapshot> = snapshots.filter { it.automationId == id }

                    override suspend fun deleteForAutomation(id: AutomationId) {
                        snapshots.removeAll { it.automationId == id }
                    }
                }

            val executedActions = mutableListOf<Action>()
            val executor =
                ActionExecutor { action, _ ->
                    executedActions.add(action)
                    ActionResult.Success
                }

            val engine =
                Engine(
                    store = store,
                    executor = executor,
                    snapshotStore = snapshotStore,
                )
            engine.onTrigger(envelope("evt1", TriggerEvent.ModeWindowEnd("evt1", AutomationId("mode-sleep"), 1000L)))

            val restoreActions = executedActions.filterIsInstance<Action.WriteSetting>()
            assertEquals(2, restoreActions.size)
            assertTrue(restoreActions.any { it.key == "screen_brightness" && it.value == "128" })
            assertTrue(restoreActions.any { it.key == "reduce_bright_colors_activated" && it.value == "0" })
            assertEquals(0, snapshots.size)
            // Regression: the mode's own actions must not re-run at window end —
            // they would immediately overwrite the restored values.
            assertTrue(executedActions.none { it is Action.SetBrightness })
            assertTrue(executedActions.none { it is Action.SetExtraDim })
        }

    @Test
    fun `mode window end runs endActions after snapshot restore`() =
        runTest {
            val store = InMemoryAutomationStore()
            val mode =
                makeMode(
                    "mode-end",
                    "End",
                    priority = 10,
                    actions = listOf(Action.SetBrightness(26, restore = true)),
                ).copy(
                    endActions =
                        listOf(
                            Action.SetVolume(
                                volumes = mapOf(com.tdvorak.nothingmodes.engine.model.VolumeStream.MEDIA to 5),
                                restore = false,
                            ),
                        ),
                )
            store.save(mode)

            val snapshots =
                mutableListOf(
                    StateSnapshot(AutomationId("mode-end"), "screen_brightness", "128", 1000),
                )
            val snapshotStore =
                object : StateSnapshotStore {
                    override suspend fun save(snapshot: StateSnapshot) {
                        snapshots.add(snapshot)
                    }

                    override suspend fun forAutomation(id: AutomationId): List<StateSnapshot> = snapshots.filter { it.automationId == id }

                    override suspend fun deleteForAutomation(id: AutomationId) {
                        snapshots.removeAll { it.automationId == id }
                    }
                }

            val executed = mutableListOf<Action>()
            val engine =
                Engine(
                    store = store,
                    executor =
                        ActionExecutor { action, _ ->
                            executed.add(action)
                            ActionResult.Success
                        },
                    snapshotStore = snapshotStore,
                )
            engine.onTrigger(envelope("evt1", TriggerEvent.ModeWindowEnd("evt1", AutomationId("mode-end"), 1000L)))

            // Snapshot restore (WriteSetting) first, then the explicit end value.
            assertEquals(2, executed.size)
            assertTrue(executed[0] is Action.WriteSetting)
            assertTrue(executed[1] is Action.SetVolume)
            assertEquals(0, snapshots.size)
        }

    @Test
    fun `wallpaper restore previous snapshots live wallpaper and restores on end`() =
        runTest {
            val store = InMemoryAutomationStore()
            val mode =
                makeMode(
                    "mode-college",
                    "College",
                    priority = 10,
                    actions =
                        listOf(
                            Action.SetWallpaper(
                                uri = "content://new-wallpaper",
                                which = "home",
                                restore = true,
                                endMode = "previous",
                            ),
                        ),
                )
            store.save(mode)

            val snapshots = mutableListOf<StateSnapshot>()
            val snapshotStore =
                object : StateSnapshotStore {
                    override suspend fun save(snapshot: StateSnapshot) {
                        snapshots.add(snapshot)
                    }

                    override suspend fun forAutomation(id: AutomationId): List<StateSnapshot> = snapshots.filter { it.automationId == id }

                    override suspend fun deleteForAutomation(id: AutomationId) {
                        snapshots.removeAll { it.automationId == id }
                    }
                }

            val executed = mutableListOf<Action>()
            val engine =
                Engine(
                    store = store,
                    executor =
                        ActionExecutor { action, _ ->
                            executed.add(action)
                            ActionResult.Success
                        },
                    snapshotStore = snapshotStore,
                    settingReader = SettingReader { key -> if (key == "wallpaper_home") "file:///matched/live.jpg" else null },
                )

            engine.onTrigger(envelope("evt1", TriggerEvent.ModeWindowStart("evt1", AutomationId("mode-college"), 1000L)))

            assertEquals(1, snapshots.size)
            assertEquals("wallpaper_home", snapshots[0].settingKey)
            assertEquals("file:///matched/live.jpg", snapshots[0].previousValue)
            assertEquals(
                listOf(Action.SetWallpaper(uri = "content://new-wallpaper", which = "home", restore = true, endMode = "previous")),
                executed,
            )

            executed.clear()
            engine.onTrigger(envelope("evt2", TriggerEvent.ModeWindowEnd("evt2", AutomationId("mode-college"), 2000L)))

            assertEquals(
                listOf(Action.SetWallpaper(uri = "file:///matched/live.jpg", which = "home", restore = false, endMode = "keep")),
                executed,
            )
            assertTrue(snapshots.isEmpty())
        }

    @Test
    fun `wallpaper specific restore uses fallback image for both screens`() =
        runTest {
            val store = InMemoryAutomationStore()
            val mode =
                makeMode(
                    "mode-focus",
                    "Focus",
                    priority = 10,
                    actions =
                        listOf(
                            Action.SetWallpaper(
                                uri = "content://new-wallpaper",
                                which = "both",
                                restore = true,
                                endMode = "specific",
                                fallbackUri = "file:///fallback/restore.jpg",
                            ),
                        ),
                )
            store.save(mode)

            val snapshots = mutableListOf<StateSnapshot>()
            val snapshotStore =
                object : StateSnapshotStore {
                    override suspend fun save(snapshot: StateSnapshot) {
                        snapshots.add(snapshot)
                    }

                    override suspend fun forAutomation(id: AutomationId): List<StateSnapshot> = snapshots.filter { it.automationId == id }

                    override suspend fun deleteForAutomation(id: AutomationId) {
                        snapshots.removeAll { it.automationId == id }
                    }
                }

            val executed = mutableListOf<Action>()
            val engine =
                Engine(
                    store = store,
                    executor =
                        ActionExecutor { action, _ ->
                            executed.add(action)
                            ActionResult.Success
                        },
                    snapshotStore = snapshotStore,
                    settingReader = SettingReader { key -> error("specific restore must not read $key") },
                )

            engine.onTrigger(envelope("evt1", TriggerEvent.ModeWindowStart("evt1", AutomationId("mode-focus"), 1000L)))

            assertEquals(setOf("wallpaper_home", "wallpaper_lock"), snapshots.map { it.settingKey }.toSet())
            assertTrue(snapshots.all { it.previousValue == "file:///fallback/restore.jpg" })

            executed.clear()
            engine.onTrigger(envelope("evt2", TriggerEvent.ModeWindowEnd("evt2", AutomationId("mode-focus"), 2000L)))

            assertEquals(2, executed.size)
            assertTrue(
                executed.contains(
                    Action.SetWallpaper(uri = "file:///fallback/restore.jpg", which = "home", restore = false, endMode = "keep"),
                ),
            )
            assertTrue(
                executed.contains(
                    Action.SetWallpaper(uri = "file:///fallback/restore.jpg", which = "lock", restore = false, endMode = "keep"),
                ),
            )
            assertTrue(snapshots.isEmpty())
        }

    @Test
    fun `disabled automation does not fire`() =
        runTest {
            val store = InMemoryAutomationStore()
            val mode = makeMode("mode-disabled", "Disabled", priority = 10, actions = listOf(Action.SetDnd(DndMode.PRIORITY)))
            store.save(mode.copy(enabled = false))

            var fired = false
            val engine =
                Engine(
                    store = store,
                    executor =
                        ActionExecutor { _, _ ->
                            fired = true
                            ActionResult.Success
                        },
                )
            engine.onTrigger(envelope("evt1", TriggerEvent.ModeWindowStart("evt1", AutomationId("mode-disabled"), 1000L)))

            assertTrue(!fired, "Disabled automation should not fire")
        }

    @Test
    fun `condition not met prevents execution`() =
        runTest {
            val store = InMemoryAutomationStore()
            val mode =
                makeMode(
                    "mode-conditional",
                    "Conditional",
                    priority = 10,
                    actions = listOf(Action.SetDnd(DndMode.PRIORITY)),
                ).copy(
                    conditions = Condition.BatteryLevel(com.tdvorak.nothingmodes.engine.model.CmpOp.LT, 20),
                )
            store.save(mode)

            var fired = false
            val engine =
                Engine(
                    store = store,
                    executor =
                        ActionExecutor { _, _ ->
                            fired = true
                            ActionResult.Success
                        },
                    stateProvider = { DeviceState(batteryLevel = 80) },
                )
            engine.onTrigger(envelope("evt1", TriggerEvent.ModeWindowStart("evt1", AutomationId("mode-conditional"), 1000L)))

            assertTrue(!fired, "Condition not met should prevent execution")
        }

    @Test
    fun `cooldown suppresses duplicate firing`() =
        runTest {
            val store = InMemoryAutomationStore()
            val automation =
                Automation(
                    id = AutomationId("routine-test"),
                    name = "Test",
                    type = AutomationType.ROUTINE,
                    createdBy = CreatedBy.USER,
                    status = AutomationStatus.ARMED,
                    trigger = Trigger.Boot,
                    actions = listOf(Action.SetDnd(DndMode.PRIORITY)),
                    cooldownMs = 60_000,
                )
            store.save(automation)

            val fireCount = AtomicInteger(0)
            val engine =
                Engine(
                    store = store,
                    executor =
                        ActionExecutor { _, _ ->
                            fireCount.incrementAndGet()
                            ActionResult.Success
                        },
                    now = { 1000L },
                )

            engine.onTrigger(envelope("evt1", TriggerEvent.BootCompleted("evt1")))
            engine.onTrigger(TriggerEnvelope(id = "evt2", event = TriggerEvent.BootCompleted("evt2"), receivedAtMillis = 2000L))

            assertEquals(1, fireCount.get(), "Cooldown should suppress second fire")
        }

    @Test
    fun `failed action records failed execution status`() =
        runTest {
            val store = InMemoryAutomationStore()
            val mode = makeMode("mode-fail", "Fail", priority = 10, actions = listOf(Action.SetDnd(DndMode.PRIORITY)))
            store.save(mode)

            val engine =
                Engine(
                    store = store,
                    executor = ActionExecutor { _, _ -> ActionResult.Failure("test_failure") },
                )
            val outcomes = engine.onTrigger(envelope("evt1", TriggerEvent.ModeWindowStart("evt1", AutomationId("mode-fail"), 1000L)))

            assertEquals(1, outcomes.size)
            assertTrue(outcomes[0].results.any { it is ActionResult.Failure })
        }

    @Test
    fun `routine does not snapshot or restore`() =
        runTest {
            val store = InMemoryAutomationStore()
            val routine =
                Automation(
                    id = AutomationId("routine-test"),
                    name = "Test Routine",
                    type = AutomationType.ROUTINE,
                    createdBy = CreatedBy.USER,
                    status = AutomationStatus.ARMED,
                    trigger = Trigger.Time(cron = "0 12 * * *", tz = "UTC"),
                    actions = listOf(Action.SetBrightness(26, restore = true)),
                )
            store.save(routine)

            val snapshots = mutableListOf<StateSnapshot>()
            val snapshotStore =
                object : StateSnapshotStore {
                    override suspend fun save(snapshot: StateSnapshot) {
                        snapshots.add(snapshot)
                    }

                    override suspend fun forAutomation(id: AutomationId): List<StateSnapshot> = snapshots.filter { it.automationId == id }

                    override suspend fun deleteForAutomation(id: AutomationId) {
                        snapshots.removeAll { it.automationId == id }
                    }
                }

            val engine =
                Engine(
                    store = store,
                    executor = ActionExecutor { _, _ -> ActionResult.Success },
                    snapshotStore = snapshotStore,
                    settingReader = SettingReader { "128" },
                )
            engine.onTrigger(envelope("evt1", TriggerEvent.TimeFired("evt1", AutomationId("routine-test"), 1000L)))

            assertEquals(0, snapshots.size, "Routines should not snapshot settings")
        }

    @Test
    fun `mode window end without snapshots does not crash`() =
        runTest {
            val store = InMemoryAutomationStore()
            val mode = makeMode("mode-empty", "Empty", priority = 10, actions = listOf(Action.SetDnd(DndMode.PRIORITY)))
            store.save(mode)

            val engine =
                Engine(
                    store = store,
                    executor = ActionExecutor { _, _ -> ActionResult.Success },
                )
            val outcomes = engine.onTrigger(envelope("evt1", TriggerEvent.ModeWindowEnd("evt1", AutomationId("mode-empty"), 1000L)))

            assertEquals(1, outcomes.size)
        }

    @Test
    fun `current mode active condition evaluates with state`() =
        runTest {
            val store = InMemoryAutomationStore()
            val mode =
                makeMode(
                    "mode-dependent",
                    "Dependent",
                    priority = 10,
                    actions = listOf(Action.SetDnd(DndMode.PRIORITY)),
                ).copy(
                    conditions = Condition.CurrentModeActive("mode-sleep"),
                )
            store.save(mode)

            var fired = false
            val engine =
                Engine(
                    store = store,
                    executor =
                        ActionExecutor { _, _ ->
                            fired = true
                            ActionResult.Success
                        },
                    stateProvider = { DeviceState(activeModeIds = setOf("mode-sleep")) },
                )
            engine.onTrigger(envelope("evt1", TriggerEvent.ModeWindowStart("evt1", AutomationId("mode-dependent"), 1000L)))

            assertTrue(fired, "CurrentModeActive condition should be met when mode is in activeModeIds")
        }

    @Test
    fun `lower priority mode blocked when higher priority claimed same setting`() =
        runTest {
            val store = InMemoryAutomationStore()
            val lowPriority =
                makeMode(
                    "mode-low",
                    "Low",
                    priority = 1,
                    actions = listOf(Action.SetDnd(DndMode.PRIORITY)),
                    trigger = Trigger.Boot,
                )
            val highPriority =
                makeMode(
                    "mode-high",
                    "High",
                    priority = 10,
                    actions = listOf(Action.SetDnd(DndMode.TOTAL)),
                    trigger = Trigger.Boot,
                )
            store.save(lowPriority)
            store.save(highPriority)

            val executionOrder = mutableListOf<String>()
            val audit = RecordingAuditSink()
            val executor =
                ActionExecutor { _, context ->
                    executionOrder.add(context.automationId.value)
                    ActionResult.Success
                }
            val engine = Engine(store = store, executor = executor, audit = audit)
            engine.onTrigger(envelope("evt1", TriggerEvent.BootCompleted("evt1")))

            assertEquals(listOf("mode-high"), executionOrder)
            assertTrue(audit.events.any { it.kind == AuditKind.SUPPRESSED_CONFLICT && it.automationId.value == "mode-low" })
        }

    @Test
    fun `mode window end audits failed snapshot restore`() =
        runTest {
            val store = InMemoryAutomationStore()
            val mode =
                makeMode(
                    "mode-sleep",
                    "Sleep",
                    priority = 10,
                    actions = listOf(Action.SetBrightness(26, restore = true)),
                )
            store.save(mode)

            val snapshots =
                mutableListOf(
                    StateSnapshot(AutomationId("mode-sleep"), "screen_brightness", "128", 1000),
                )
            val snapshotStore =
                object : StateSnapshotStore {
                    override suspend fun save(snapshot: StateSnapshot) {
                        snapshots.add(snapshot)
                    }

                    override suspend fun forAutomation(id: AutomationId): List<StateSnapshot> = snapshots.filter { it.automationId == id }

                    override suspend fun deleteForAutomation(id: AutomationId) {
                        snapshots.removeAll { it.automationId == id }
                    }
                }

            val audit = RecordingAuditSink()
            val engine =
                Engine(
                    store = store,
                    executor = ActionExecutor { _, _ -> ActionResult.Failure("shizuku_gone") },
                    audit = audit,
                    snapshotStore = snapshotStore,
                )
            engine.onTrigger(envelope("evt1", TriggerEvent.ModeWindowEnd("evt1", AutomationId("mode-sleep"), 1000L)))

            val failed = audit.events.filter { it.kind == AuditKind.ACTION_FAILED }
            assertEquals(1, failed.size)
            assertTrue(failed[0].detail.startsWith("restore:"), "restore failure should be audited: ${failed[0].detail}")
            assertTrue(failed[0].detail.contains("shizuku_gone"))
            assertTrue(
                audit.events.any { it.kind == AuditKind.MODE_DEACTIVATED },
                "mode must still deactivate even when a restore fails",
            )
        }

    @Test
    fun `mode window end audits failed endActions`() =
        runTest {
            val store = InMemoryAutomationStore()
            val mode =
                makeMode(
                    "mode-end",
                    "End",
                    priority = 10,
                    actions = listOf(Action.SetDnd(DndMode.PRIORITY)),
                ).copy(
                    endActions = listOf(Action.SetExtraDim(false)),
                )
            store.save(mode)

            val audit = RecordingAuditSink()
            val engine =
                Engine(
                    store = store,
                    executor = ActionExecutor { _, _ -> ActionResult.Failure("no_shizuku") },
                    audit = audit,
                )
            engine.onTrigger(envelope("evt1", TriggerEvent.ModeWindowEnd("evt1", AutomationId("mode-end"), 1000L)))

            val failed = audit.events.filter { it.kind == AuditKind.ACTION_FAILED }
            assertEquals(1, failed.size)
            assertTrue(failed[0].detail.startsWith("end:"), "end action failure should be audited: ${failed[0].detail}")
            assertTrue(failed[0].detail.contains("no_shizuku"))
        }

    @Test
    fun `mode window end cancellation propagates`() =
        runTest {
            val store = InMemoryAutomationStore()
            val mode =
                makeMode(
                    "mode-cancel",
                    "Cancel",
                    priority = 10,
                    actions = listOf(Action.SetDnd(DndMode.PRIORITY)),
                ).copy(
                    endActions = listOf(Action.SetExtraDim(false), Action.SetBrightness(64)),
                )
            store.save(mode)

            val engine =
                Engine(
                    store = store,
                    executor = ActionExecutor { _, _ -> throw kotlinx.coroutines.CancellationException() },
                )
            var cancelled = false
            try {
                engine.onTrigger(envelope("evt1", TriggerEvent.ModeWindowEnd("evt1", AutomationId("mode-cancel"), 1000L)))
            } catch (_: kotlinx.coroutines.CancellationException) {
                cancelled = true
            }
            assertTrue(cancelled, "CancellationException must propagate, not be swallowed by end-path error handling")
        }

    @Test
    fun `ending mode restore does not overwrite still-active mode settings`() =
        runTest {
            // Regression (2026-12-14): Car activated first and snapshotted
            // dnd=OFF; School activated under it at 07:30. When Car ended,
            // its restore wrote dnd=OFF over School's still-active settings
            // and nothing re-applied School — the phone rang in class while
            // the app reported School ACTIVE.
            val store = InMemoryAutomationStore()
            val car =
                Automation(
                    id = AutomationId("mode-car"),
                    name = "Car",
                    type = AutomationType.MODE,
                    createdBy = CreatedBy.USER,
                    status = AutomationStatus.ARMED,
                    trigger = Trigger.ChargerConnected(connected = true),
                    actions = listOf(Action.SetDnd(DndMode.PRIORITY)),
                )
            val school =
                Automation(
                    id = AutomationId("mode-school"),
                    name = "School",
                    type = AutomationType.MODE,
                    createdBy = CreatedBy.USER,
                    status = AutomationStatus.ARMED,
                    trigger = Trigger.Time(cron = "30 7 * * *", tz = "Europe/Prague"),
                    actions = listOf(Action.SetDnd(DndMode.TOTAL)),
                )
            store.save(car)
            store.save(school)

            var currentDnd = "OFF"
            val executed = mutableListOf<Action>()
            val active = mutableListOf<String>()
            val snapshots = mutableListOf<StateSnapshot>()
            val snapshotStore =
                object : StateSnapshotStore {
                    override suspend fun save(snapshot: StateSnapshot) {
                        snapshots.add(snapshot)
                    }

                    override suspend fun forAutomation(id: AutomationId): List<StateSnapshot> = snapshots.filter { it.automationId == id }

                    override suspend fun deleteForAutomation(id: AutomationId) {
                        snapshots.removeAll { it.automationId == id }
                    }
                }
            val engine =
                Engine(
                    store = store,
                    executor =
                        ActionExecutor { action, _ ->
                            executed.add(action)
                            if (action is Action.SetDnd) currentDnd = action.mode.name
                            ActionResult.Success
                        },
                    snapshotStore = snapshotStore,
                    settingReader = SettingReader { key -> if (key == "dnd_mode") currentDnd else null },
                    modeActivationSink =
                        object : ModeActivationSink {
                            override suspend fun activate(
                                automationId: AutomationId,
                                atMillis: Long,
                            ) {
                                active += automationId.value
                            }

                            override suspend fun deactivate(
                                automationId: AutomationId,
                                atMillis: Long,
                            ) {
                                active -= automationId.value
                            }
                        },
                    modeActivationProvider = ModeActivationProvider { active.toList() },
                )

            fun env(
                id: String,
                event: TriggerEvent,
            ) = TriggerEnvelope(id = id, event = event, receivedAtMillis = 1000L)

            // Car connects: snapshots dnd=OFF, applies PRIORITY.
            engine.onTrigger(env("car-on", TriggerEvent.ChargerConnectedChanged("car-on", connected = true, source = null)))
            assertEquals("PRIORITY", currentDnd)
            // School time fires: snapshots dnd=PRIORITY, applies TOTAL.
            engine.onTrigger(env("school-on", TriggerEvent.TimeFired("school-on", AutomationId("mode-school"), 1000L)))
            assertEquals("TOTAL", currentDnd)

            // Car disconnects: restores its snapshot (OFF), then School's
            // still-active settings must be re-applied last.
            executed.clear()
            engine.onTrigger(env("car-off", TriggerEvent.ChargerConnectedChanged("car-off", connected = false, source = null)))

            assertEquals("TOTAL", currentDnd, "School settings must survive Car's end-restore")
            assertEquals(Action.SetDnd(DndMode.OFF, restore = false), executed[0])
            assertEquals(Action.SetDnd(DndMode.TOTAL), executed.last())
            assertTrue("mode-school" in active)
            assertTrue("mode-car" !in active)
            assertTrue(
                snapshots.none { it.automationId.value == "mode-car" },
                "ended mode snapshots cleared",
            )
            assertTrue(
                snapshots.any { it.automationId.value == "mode-school" },
                "still-active mode snapshots retained for its own end",
            )

            // Unlock drain re-apply: a stale queued write (DND OFF) replayed
            // after unlock must not stick while School is active.
            currentDnd = "OFF"
            engine.reapplyActiveModes()
            assertEquals("TOTAL", currentDnd)
        }

    private class RecordingAuditSink : AuditSink {
        val events = mutableListOf<AuditEvent>()

        override suspend fun record(event: AuditEvent) {
            events += event
        }
    }

    // ── Restore read-back (#77: Location/Bluetooth stuck on after a mode) ──

    private class MapSnapshotStore : StateSnapshotStore {
        val snapshots = mutableListOf<StateSnapshot>()

        override suspend fun save(snapshot: StateSnapshot) {
            snapshots.add(snapshot)
        }

        override suspend fun forAutomation(id: AutomationId): List<StateSnapshot> = snapshots.filter { it.automationId == id }

        override suspend fun deleteForAutomation(id: AutomationId) {
            snapshots.removeAll { it.automationId == id }
        }
    }

    /** Runs one window start + end against a fake device whose state only the
     *  executor can change, and returns what the issue sink was told. */
    private suspend fun endWithDevice(
        device: MutableMap<String, String>,
        actions: List<Action>,
        endActions: List<Action> = emptyList(),
        apply: (Action) -> Unit,
    ): List<Set<String>> {
        val store = InMemoryAutomationStore()
        store.save(makeMode("mode-car", "Car", priority = 1, actions = actions).copy(endActions = endActions))
        val reported = mutableListOf<Set<String>>()
        val engine =
            Engine(
                store = store,
                executor =
                    ActionExecutor { action, _ ->
                        apply(action)
                        ActionResult.Success
                    },
                snapshotStore = MapSnapshotStore(),
                settingReader = SettingReader { key -> device[key] },
                restoreIssues = RestoreIssueSink { _, keys -> reported += keys },
            )
        engine.onTrigger(envelope("s", TriggerEvent.ModeWindowStart("s", AutomationId("mode-car"), 1000L)))
        engine.onTrigger(envelope("e", TriggerEvent.ModeWindowEnd("e", AutomationId("mode-car"), 2000L)))
        return reported
    }

    @Test
    fun `restore that does not take effect is reported`() =
        runTest {
            val device = mutableMapOf("location_mode" to "OFF")
            // Without Shizuku the location write never lands — only the
            // mode's own "turn on" was applied by the user earlier.
            val reported =
                endWithDevice(device, listOf(Action.SetLocationMode(LocationMode.HIGH_ACCURACY))) { action ->
                    if (action is Action.SetLocationMode && action.mode != LocationMode.OFF) {
                        device["location_mode"] = action.mode.name
                    }
                }
            assertEquals(listOf(setOf("location_mode")), reported)
        }

    @Test
    fun `restore that settles within the read-back window is not reported`() =
        runTest {
            val device = mutableMapOf("bluetooth_enabled" to "false")
            var reads = 0
            val store = InMemoryAutomationStore()
            store.save(makeMode("mode-car", "Car", priority = 1, actions = listOf(Action.SetBluetooth(on = true))))
            val reported = mutableListOf<Set<String>>()
            val engine =
                Engine(
                    store = store,
                    executor =
                        ActionExecutor { action, _ ->
                            // The radio turns on at once but turns off lazily.
                            if (action is Action.SetBluetooth && action.on) device["bluetooth_enabled"] = "true"
                            ActionResult.Success
                        },
                    snapshotStore = MapSnapshotStore(),
                    settingReader =
                        SettingReader { key ->
                            if (key == "bluetooth_enabled" && device[key] == "true" && ++reads > 2) {
                                device[key] = "false"
                            }
                            device[key]
                        },
                    restoreIssues = RestoreIssueSink { _, keys -> reported += keys },
                )
            engine.onTrigger(envelope("s", TriggerEvent.ModeWindowStart("s", AutomationId("mode-car"), 1000L)))
            engine.onTrigger(envelope("e", TriggerEvent.ModeWindowEnd("e", AutomationId("mode-car"), 2000L)))
            assertTrue(reported.isEmpty())
        }

    @Test
    fun `restore that works is not reported`() =
        runTest {
            val device = mutableMapOf("bluetooth_enabled" to "false")
            val reported =
                endWithDevice(device, listOf(Action.SetBluetooth(on = true))) { action ->
                    if (action is Action.SetBluetooth) device["bluetooth_enabled"] = action.on.toString()
                }
            assertTrue(reported.isEmpty())
        }

    @Test
    fun `brightness moved by adaptive brightness is not a missed restore`() =
        runTest {
            val device = mutableMapOf("screen_brightness" to "120")
            val reported =
                endWithDevice(device, listOf(Action.SetBrightness(26, restore = true))) { action ->
                    // Adaptive brightness keeps moving the level after restore.
                    if (action is Action.SetBrightness) device["screen_brightness"] = (action.level + 7).toString()
                }
            assertTrue(reported.isEmpty())
        }

    @Test
    fun `explicit end value for the same key is not a missed restore`() =
        runTest {
            val device = mutableMapOf("bluetooth_enabled" to "false")
            val reported =
                endWithDevice(
                    device,
                    actions = listOf(Action.SetBluetooth(on = true)),
                    endActions = listOf(Action.SetBluetooth(on = true, restore = false)),
                ) { action ->
                    // Only "on" lands, so the snapshot restore (off) never does.
                    if (action is Action.SetBluetooth && action.on) device["bluetooth_enabled"] = "true"
                }
            assertTrue(reported.isEmpty())
        }

    @Test
    fun `app opened mode restores rotation when the app closes`() =
        runTest {
            val device = mutableMapOf("accelerometer_rotation" to "1", "user_rotation" to "0")
            val store = InMemoryAutomationStore()
            store.save(
                makeMode(
                    "mode-maps",
                    "Maps portrait",
                    priority = 1,
                    actions = listOf(Action.SetScreenRotation(ScreenOrientation.PORTRAIT)),
                    trigger = Trigger.AppOpened("com.google.android.apps.maps"),
                ),
            )
            val engine =
                Engine(
                    store = store,
                    executor =
                        ActionExecutor { action, _ ->
                            when (action) {
                                is Action.SetScreenRotation -> device["accelerometer_rotation"] = "0"
                                is Action.WriteSetting -> device[action.key] = action.value
                                else -> Unit
                            }
                            ActionResult.Success
                        },
                    snapshotStore = MapSnapshotStore(),
                    settingReader = SettingReader { key -> device[key] },
                )
            val pkg = "com.google.android.apps.maps"
            engine.onTrigger(envelope("open", TriggerEvent.AppForegroundChanged("open", pkg, inForeground = true)))
            assertEquals("0", device["accelerometer_rotation"])
            val outcomes =
                engine.onTrigger(envelope("close", TriggerEvent.AppForegroundChanged("close", pkg, inForeground = false)))
            assertTrue(outcomes.single().isDeactivation)
            assertEquals("1", device["accelerometer_rotation"])
        }

    @Test
    fun `routine with a natural end reverts when it ends`() =
        runTest {
            val device = mutableMapOf("bluetooth_enabled" to "false")
            val store = InMemoryAutomationStore()
            store.save(
                makeMode(
                    "routine-car",
                    "Car",
                    priority = 1,
                    actions = listOf(Action.SetBluetooth(on = true)),
                    trigger = Trigger.ChargerConnected(connected = true),
                ).copy(type = AutomationType.ROUTINE),
            )
            val engine =
                Engine(
                    store = store,
                    executor =
                        ActionExecutor { action, _ ->
                            if (action is Action.SetBluetooth) device["bluetooth_enabled"] = action.on.toString()
                            ActionResult.Success
                        },
                    snapshotStore = MapSnapshotStore(),
                    settingReader = SettingReader { key -> device[key] },
                )
            engine.onTrigger(envelope("on", TriggerEvent.ChargerConnectedChanged("on", connected = true, source = null)))
            assertEquals("true", device["bluetooth_enabled"])
            engine.onTrigger(envelope("off", TriggerEvent.ChargerConnectedChanged("off", connected = false, source = null)))
            assertEquals("false", device["bluetooth_enabled"])
        }
}
