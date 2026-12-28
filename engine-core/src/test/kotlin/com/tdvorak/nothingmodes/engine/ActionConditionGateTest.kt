package com.tdvorak.nothingmodes.engine

import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.AutomationStatus
import com.tdvorak.nothingmodes.engine.model.AutomationType
import com.tdvorak.nothingmodes.engine.model.CapabilityIds
import com.tdvorak.nothingmodes.engine.model.CapabilityRequirements
import com.tdvorak.nothingmodes.engine.model.Condition
import com.tdvorak.nothingmodes.engine.model.DndMode
import com.tdvorak.nothingmodes.engine.model.CreatedBy
import com.tdvorak.nothingmodes.engine.model.EngineJson
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.model.VolumeStream
import com.tdvorak.nothingmodes.engine.runtime.ActionExecutor
import com.tdvorak.nothingmodes.engine.runtime.ActionResult
import com.tdvorak.nothingmodes.engine.runtime.AuditEvent
import com.tdvorak.nothingmodes.engine.runtime.AuditKind
import com.tdvorak.nothingmodes.engine.runtime.AuditSink
import com.tdvorak.nothingmodes.engine.runtime.DeviceState
import com.tdvorak.nothingmodes.engine.runtime.Engine
import com.tdvorak.nothingmodes.engine.runtime.ImportExportService
import com.tdvorak.nothingmodes.engine.runtime.InMemoryAutomationStore
import com.tdvorak.nothingmodes.engine.runtime.ModeActivationProvider
import com.tdvorak.nothingmodes.engine.runtime.ModeActivationSink
import com.tdvorak.nothingmodes.engine.runtime.NotificationSuppression
import com.tdvorak.nothingmodes.engine.runtime.PrivacyScrubber
import com.tdvorak.nothingmodes.engine.runtime.SettingReader
import com.tdvorak.nothingmodes.engine.runtime.StateSnapshot
import com.tdvorak.nothingmodes.engine.runtime.StateSnapshotStore
import com.tdvorak.nothingmodes.engine.runtime.TriggerEnvelope
import com.tdvorak.nothingmodes.engine.runtime.TriggerEvent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlinx.serialization.encodeToString

class ActionConditionGateTest {
    private fun automation(
        id: String,
        actions: List<Action>,
        type: AutomationType = AutomationType.ROUTINE,
        endActions: List<Action> = emptyList(),
    ) = Automation(
        id = AutomationId(id),
        name = id,
        type = type,
        createdBy = CreatedBy.USER,
        status = AutomationStatus.ARMED,
        trigger = Trigger.Boot,
        actions = actions,
        endActions = endActions,
    )

    private fun boot(id: String = "evt") = TriggerEnvelope(id, TriggerEvent.BootCompleted(id), 1_000L)

    private class MapSnapshotStore : StateSnapshotStore {
        val snapshots = mutableListOf<StateSnapshot>()

        override suspend fun save(snapshot: StateSnapshot) {
            snapshots += snapshot
        }

        override suspend fun forAutomation(id: AutomationId): List<StateSnapshot> = snapshots.filter { it.automationId == id }

        override suspend fun deleteForAutomation(id: AutomationId) {
            snapshots.removeAll { it.automationId == id }
        }
    }

    private class RecordingAudit : AuditSink {
        val events = mutableListOf<AuditEvent>()

        override suspend fun record(event: AuditEvent) {
            events += event
        }
    }

    private class RecordingActivationState : ModeActivationSink, ModeActivationProvider {
        private val active = mutableListOf<String>()
        private val plans = mutableMapOf<String, List<Action>>()

        override suspend fun activate(
            automationId: AutomationId,
            atMillis: Long,
        ) {
            activateWithActions(automationId, atMillis, emptyList())
        }

        override suspend fun activateWithActions(
            automationId: AutomationId,
            atMillis: Long,
            effectiveActions: List<Action>,
        ) {
            if (automationId.value !in active) active += automationId.value
            plans[automationId.value] = effectiveActions
        }

        override suspend fun deactivate(
            automationId: AutomationId,
            atMillis: Long,
        ) {
            active -= automationId.value
            plans -= automationId.value
        }

        override suspend fun activeModeIds(): List<String> = active

        override suspend fun activeEffectiveActions(): Map<String, List<Action>> =
            plans.filterKeys { it in active }
    }

    @Test
    fun `false action condition skips only that action and reports it`() =
        runTest {
            val store = InMemoryAutomationStore()
            store.save(
                automation(
                    "sleep",
                    listOf(
                        Action.Conditional(Condition.BluetoothConnected(), Action.SetBrightness(12)),
                        Action.SetDarkMode(com.tdvorak.nothingmodes.engine.model.NightMode.ON),
                    ),
                ),
            )
            val executed = mutableListOf<Action>()
            val audit = RecordingAudit()
            val engine =
                Engine(
                    store = store,
                    executor =
                        ActionExecutor { action, _ ->
                            executed += action
                            ActionResult.Success
                        },
                    audit = audit,
                    stateProvider = { DeviceState(bluetoothConnected = false) },
                )

            val outcome = engine.onTrigger(boot()).single()

            assertEquals(listOf(Action.SetDarkMode(com.tdvorak.nothingmodes.engine.model.NightMode.ON)), executed)
            assertTrue(outcome.results[0] is ActionResult.Skipped)
            assertTrue(outcome.results[1] is ActionResult.Success)
            assertTrue(audit.events.any { it.kind == AuditKind.ACTION_SKIPPED && it.detail.contains("Brightness") })
        }

    @Test
    fun `true action condition executes the unwrapped inner action`() =
        runTest {
            val store = InMemoryAutomationStore()
            val gated = Action.Conditional(Condition.BluetoothConnected(), Action.SetBrightness(12))
            store.save(automation("sleep", listOf(gated)))
            val executed = mutableListOf<Action>()
            val engine =
                Engine(
                    store = store,
                    executor =
                        ActionExecutor { action, _ ->
                            executed += action
                            ActionResult.Success
                        },
                    stateProvider = { DeviceState(bluetoothConnected = true) },
                )

            val outcome = engine.onTrigger(boot()).single()

            assertEquals(listOf(Action.SetBrightness(12)), executed)
            assertTrue(outcome.results.single() is ActionResult.Success)
        }

    @Test
    fun `state unavailable fails closed for action gates`() =
        runTest {
            val store = InMemoryAutomationStore()
            store.save(
                automation(
                    "home-only",
                    listOf(
                        Action.Conditional(
                            Condition.AtLocation(50.0, 14.0, 200.0),
                            Action.SetBrightness(12),
                        ),
                    ),
                ),
            )
            var executed = false
            val engine =
                Engine(
                    store = store,
                    executor =
                        ActionExecutor { _, _ ->
                            executed = true
                            ActionResult.Success
                        },
                    stateProvider = { DeviceState() },
                )

            val outcome = engine.onTrigger(boot()).single()

            assertFalse(executed)
            assertTrue(outcome.results.single() is ActionResult.Skipped)
        }

    @Test
    fun `skipped restorable action captures no snapshot and restores nothing`() =
        runTest {
            val store = InMemoryAutomationStore()
            val mode =
                automation(
                    "sleep",
                    listOf(Action.Conditional(Condition.BluetoothConnected(), Action.SetBrightness(12, restore = true))),
                    type = AutomationType.MODE,
                )
            store.save(mode)
            val snapshots = MapSnapshotStore()
            val executed = mutableListOf<Action>()
            val engine =
                Engine(
                    store = store,
                    executor =
                        ActionExecutor { action, _ ->
                            executed += action
                            ActionResult.Success
                        },
                    snapshotStore = snapshots,
                    settingReader = SettingReader { "200" },
                    stateProvider = { DeviceState(bluetoothConnected = false) },
                )

            engine.onTrigger(boot())
            assertTrue(snapshots.snapshots.isEmpty())

            engine.endAutomation(mode)

            assertTrue(executed.none { it is Action.WriteSetting && it.key == "screen_brightness" })
        }

    @Test
    fun `met restorable action snapshots through the wrapper`() =
        runTest {
            val store = InMemoryAutomationStore()
            store.save(
                automation(
                    "sleep",
                    listOf(Action.Conditional(Condition.BluetoothConnected(), Action.SetBrightness(12, restore = true))),
                    type = AutomationType.MODE,
                ),
            )
            val snapshots = MapSnapshotStore()
            val engine =
                Engine(
                    store = store,
                    executor = ActionExecutor { _, _ -> ActionResult.Success },
                    snapshotStore = snapshots,
                    settingReader = SettingReader { "200" },
                    stateProvider = { DeviceState(bluetoothConnected = true) },
                )

            engine.onTrigger(boot())

            assertEquals(listOf("screen_brightness"), snapshots.snapshots.map { it.settingKey })
            assertEquals("200", snapshots.snapshots.single().previousValue)
        }

    @Test
    fun `nested conditional child is removed while unconditional siblings run`() =
        runTest {
            val store = InMemoryAutomationStore()
            store.save(
                automation(
                    "grouped",
                    listOf(
                        Action.Group(
                            name = "Display",
                            actions =
                                listOf(
                                    Action.Conditional(Condition.BluetoothConnected(), Action.SetBrightness(12)),
                                    Action.SetAutoBrightness(false),
                                ),
                        ),
                    ),
                ),
            )
            val executed = mutableListOf<Action>()
            val engine =
                Engine(
                    store = store,
                    executor =
                        ActionExecutor { action, _ ->
                            executed += action
                            ActionResult.Success
                        },
                    stateProvider = { DeviceState(bluetoothConnected = false) },
                )

            engine.onTrigger(boot())

            val group = executed.filterIsInstance<Action.Group>().single()
            assertEquals(listOf(Action.SetAutoBrightness(false)), group.actions)
        }

    @Test
    fun `skipped settings do not claim conflict priority`() =
        runTest {
            val store = InMemoryAutomationStore()
            store.save(
                automation(
                    "high",
                    listOf(Action.Conditional(Condition.BluetoothConnected(), Action.SetBrightness(12))),
                ).copy(priority = 10),
            )
            store.save(automation("low", listOf(Action.SetBrightness(30))).copy(priority = 1))
            val executed = mutableListOf<Pair<String, Action>>()
            val engine =
                Engine(
                    store = store,
                    executor =
                        ActionExecutor { action, context ->
                            executed += context.automationId.value to action
                            ActionResult.Success
                        },
                    stateProvider = { DeviceState(bluetoothConnected = false) },
                )

            val outcomes = engine.onTrigger(boot())

            assertEquals(2, outcomes.size)
            assertEquals(listOf("low"), executed.map { it.first })
            assertEquals(Action.SetBrightness(30), executed.single().second)
        }

    @Test
    fun `reapply preserves the fire-time gate decision`() =
        runTest {
            val store = InMemoryAutomationStore()
            val mode =
                automation(
                    "sleep",
                    listOf(Action.Conditional(Condition.BluetoothConnected(), Action.SetBrightness(12))),
                    type = AutomationType.MODE,
                )
            store.save(mode)
            val activationState = RecordingActivationState()
            var bluetoothOn = true
            val executed = mutableListOf<Action>()
            val engine =
                Engine(
                    store = store,
                    executor =
                        ActionExecutor { action, _ ->
                            executed += action
                            ActionResult.Success
                        },
                    stateProvider = { DeviceState(bluetoothConnected = bluetoothOn) },
                    modeActivationSink = activationState,
                    modeActivationProvider = activationState,
                )

            engine.onTrigger(boot())
            assertEquals(listOf(Action.SetBrightness(12)), executed)
            assertEquals(listOf(Action.SetBrightness(12)), activationState.activeEffectiveActions()["sleep"])

            executed.clear()
            bluetoothOn = false
            engine.reapplyActiveModes()
            assertEquals(listOf(Action.SetBrightness(12)), executed)
        }

    @Test
    fun `conditional end action is evaluated when the mode ends`() =
        runTest {
            val store = InMemoryAutomationStore()
            val mode =
                automation(
                    "sleep",
                    actions = listOf(Action.SetBrightness(12)),
                    type = AutomationType.MODE,
                    endActions = listOf(Action.Conditional(Condition.BluetoothConnected(), Action.SetBrightness(200, restore = false))),
                )
            store.save(mode)
            val active = mutableListOf(mode.id.value)
            val executed = mutableListOf<Action>()
            val engine =
                Engine(
                    store = store,
                    executor =
                        ActionExecutor { action, _ ->
                            executed += action
                            ActionResult.Success
                        },
                    stateProvider = { DeviceState(bluetoothConnected = false) },
                    modeActivationProvider = ModeActivationProvider { active },
                )

            engine.endAutomation(mode)

            assertFalse(executed.any { it == Action.SetBrightness(200, restore = false) })
        }

    @Test
    fun `sleep mode skips ultra dim in car while dnd and volume still run`() =
        runTest {
            val store = InMemoryAutomationStore()
            store.save(
                automation(
                    "sleep",
                    listOf(
                        Action.Conditional(
                            Condition.Not(Condition.BluetoothConnected("Car")),
                            Action.SetUltraDim(70),
                        ),
                        Action.SetDnd(DndMode.TOTAL),
                        Action.SetVolume(mapOf(VolumeStream.MEDIA to 20)),
                    ),
                    type = AutomationType.MODE,
                ),
            )
            val executed = mutableListOf<Action>()
            val engine =
                Engine(
                    store = store,
                    executor =
                        ActionExecutor { action, _ ->
                            executed += action
                            ActionResult.Success
                        },
                    stateProvider =
                        {
                            DeviceState(
                                bluetoothConnected = true,
                                bluetoothDeviceName = "Car",
                            )
                        },
                )

            val outcome = engine.onTrigger(boot()).single()

            assertEquals(
                listOf(
                    Action.SetDnd(DndMode.TOTAL),
                    Action.SetVolume(mapOf(VolumeStream.MEDIA to 20)),
                ),
                executed,
            )
            assertTrue(outcome.results[0] is ActionResult.Skipped)
            assertTrue(outcome.results[1] is ActionResult.Success)
            assertTrue(outcome.results[2] is ActionResult.Success)
        }

    @Test
    fun `skip-if-any gate skips on one match and runs when none match`() =
        runTest {
            val store = InMemoryAutomationStore()
            val gate =
                Condition.Not(
                    Condition.Or(
                        listOf(
                            Condition.BluetoothConnected("Car"),
                            Condition.Charging(true),
                        ),
                    ),
                )
            store.save(
                automation(
                    "sleep",
                    listOf(
                        Action.Conditional(gate, Action.SetUltraDim(70)),
                        Action.SetDnd(DndMode.TOTAL),
                    ),
                ),
            )
            val executed = mutableListOf<Action>()
            var inCar = true
            val engine =
                Engine(
                    store = store,
                    executor =
                        ActionExecutor { action, _ ->
                            executed += action
                            ActionResult.Success
                        },
                    stateProvider =
                        {
                            DeviceState(
                                bluetoothConnected = inCar,
                                bluetoothDeviceName = if (inCar) "Car" else null,
                            )
                        },
                )

            val whileInCar = engine.onTrigger(boot("first")).single()
            assertEquals(listOf(Action.SetDnd(DndMode.TOTAL)), executed)
            assertTrue(whileInCar.results[0] is ActionResult.Skipped)

            executed.clear()
            inCar = false
            val atHome = engine.onTrigger(boot("second")).single()
            assertEquals(
                listOf(
                    Action.SetUltraDim(70),
                    Action.SetDnd(DndMode.TOTAL),
                ),
                executed,
            )
            assertTrue(atHome.results[0] is ActionResult.Success)
    }

    @Test
    fun `conditional action serialization uses a stable discriminator`() {
        val action = Action.Conditional(Condition.BluetoothConnected("car"), Action.SetBrightness(12))
        val encoded = EngineJson.json.encodeToString(Action.serializer(), action)

        assertTrue(encoded.contains("\"type\":\"conditional\""))
        assertEquals(action, EngineJson.json.decodeFromString(Action.serializer(), encoded))
    }

    @Test
    fun `capability derivation includes the gate and inner action`() {
        val caps =
            CapabilityRequirements.derive(
                Trigger.Immediate,
                listOf(
                    Action.Conditional(
                        Condition.AtLocation(50.0, 14.0, 200.0),
                        Action.SetBluetooth(true),
                    ),
                ),
            )

        assertTrue(CapabilityIds.STATE_LOCATION in caps)
        assertTrue(CapabilityIds.ACTION_SET_BLUETOOTH in caps)
    }

    @Test
    fun `privacy scrubber descends into conditional actions and gates`() {
        val automation =
            automation(
                "private",
                listOf(
                    Action.Conditional(
                        Condition.BluetoothConnected("car bt"),
                        Action.SendSms("+420123456789", "secret"),
                    ),
                ),
            )

        val (scrubbed, missing) = PrivacyScrubber.scrub(automation)
        val conditional = scrubbed.actions.single() as Action.Conditional

        assertEquals(null, (conditional.condition as Condition.BluetoothConnected).deviceName)
        assertEquals("", (conditional.action as Action.SendSms).number)
        assertTrue(missing.contains("Bluetooth device"))
        assertTrue(missing.contains("SMS recipient and text"))
    }

    @Test
    fun `all actions skipped still activates the mode without later resurrection`() =
        runTest {
            val store = InMemoryAutomationStore()
            val mode =
                automation(
                    "sleep",
                    listOf(Action.Conditional(Condition.BluetoothConnected(), Action.SetBrightness(12, restore = true))),
                    type = AutomationType.MODE,
                )
            store.save(mode)
            val activationState = RecordingActivationState()
            var bluetoothOn = false
            val snapshots = MapSnapshotStore()
            val executed = mutableListOf<Action>()
            val engine =
                Engine(
                    store = store,
                    executor =
                        ActionExecutor { action, _ ->
                            executed += action
                            ActionResult.Success
                        },
                    snapshotStore = snapshots,
                    settingReader = SettingReader { "200" },
                    stateProvider = { DeviceState(bluetoothConnected = bluetoothOn) },
                    modeActivationSink = activationState,
                    modeActivationProvider = activationState,
                )

            engine.onTrigger(boot())

            assertEquals(listOf("sleep"), activationState.activeModeIds())
            assertEquals(emptyList<Action>(), activationState.activeEffectiveActions()["sleep"])
            assertTrue(executed.isEmpty())
            assertTrue(snapshots.snapshots.isEmpty())

            bluetoothOn = true
            engine.reapplyActiveModes()

            assertTrue(executed.isEmpty())
            assertTrue(snapshots.snapshots.isEmpty())
        }



    @Test
    fun `confirmed manual run bypasses action gates`() =
        runTest {
            val store = InMemoryAutomationStore()
            val mode = automation("sleep", listOf(Action.Conditional(Condition.BluetoothConnected(), Action.SetBrightness(12))))
            store.save(mode)
            val executed = mutableListOf<Action>()
            val engine =
                Engine(
                    store = store,
                    executor =
                        ActionExecutor { action, _ ->
                            executed += action
                            ActionResult.Success
                        },
                    stateProvider = { DeviceState(bluetoothConnected = false) },
                )

            engine.onTrigger(
                TriggerEnvelope(
                    "manual",
                    TriggerEvent.ManualFired("manual", mode.id, bypassConditions = true),
                    1_000L,
                ),
            )

            assertEquals(listOf(Action.SetBrightness(12)), executed)
        }

    @Test
    fun `ongoing notification control follows the stored fire-time plan`() =
        runTest {
            val store = InMemoryAutomationStore()
            store.save(
                automation(
                    "focus",
                    listOf(
                        Action.Conditional(
                            Condition.BluetoothConnected(),
                            Action.DndExceptions(add = true, packageNames = listOf("com.example.allowed")),
                        ),
                    ),
                    type = AutomationType.MODE,
                ),
            )
            val activationState = RecordingActivationState()
            var bluetoothOn = false
            val engine =
                Engine(
                    store = store,
                    executor = ActionExecutor { _, _ -> ActionResult.Success },
                    stateProvider = { DeviceState(bluetoothConnected = bluetoothOn) },
                    modeActivationSink = activationState,
                    modeActivationProvider = activationState,
                )

            try {
                engine.onTrigger(boot("first"))
                assertFalse(NotificationSuppression.active)

                // A later mode edge recomputes controls from the stored activation
                // plan, not from the now-changed Bluetooth state.
                bluetoothOn = true
                store.save(automation("other", emptyList(), type = AutomationType.MODE))
                engine.onTrigger(boot("second"))

                assertFalse(NotificationSuppression.active)
                assertTrue(NotificationSuppression.allowedPackages.isEmpty())
            } finally {
                NotificationSuppression.reset()
            }
        }

    @Test
    fun `ongoing notification control remains active after its gate state changes`() =
        runTest {
            val store = InMemoryAutomationStore()
            store.save(
                automation(
                    "focus",
                    listOf(
                        Action.Conditional(
                            Condition.BluetoothConnected(),
                            Action.DndExceptions(add = true, packageNames = listOf("com.example.allowed")),
                        ),
                    ),
                    type = AutomationType.MODE,
                ),
            )
            val activationState = RecordingActivationState()
            var bluetoothOn = true
            val engine =
                Engine(
                    store = store,
                    executor = ActionExecutor { _, _ -> ActionResult.Success },
                    stateProvider = { DeviceState(bluetoothConnected = bluetoothOn) },
                    modeActivationSink = activationState,
                    modeActivationProvider = activationState,
                )

            try {
                engine.onTrigger(boot("first"))
                assertTrue(NotificationSuppression.active)
                assertEquals(setOf("com.example.allowed"), NotificationSuppression.allowedPackages)

                bluetoothOn = false
                store.save(automation("other", emptyList(), type = AutomationType.MODE))
                engine.onTrigger(boot("second"))

                assertTrue(NotificationSuppression.active)
                assertEquals(setOf("com.example.allowed"), NotificationSuppression.allowedPackages)
            } finally {
                NotificationSuppression.reset()
            }
        }

    @Test
    fun `schema version stays v1 without gates and becomes v2 with gates`() =
        runTest {
            val store = InMemoryAutomationStore()
            store.save(automation("plain", listOf(Action.SetBrightness(12))))
            store.save(
                automation(
                    "gated",
                    listOf(Action.Conditional(Condition.BluetoothConnected(), Action.SetBrightness(12))),
                ),
            )
            val service = ImportExportService(store, appVersion = "test")

            val plain = service.export(listOf(AutomationId("plain")))
            val gated = service.export(listOf(AutomationId("gated")))

            assertTrue(plain.json.contains("\"schemaVersion\":1"))
            assertTrue(gated.json.contains("\"schemaVersion\":2"))
            assertTrue(service.preview(plain.json).isSupported)
            assertTrue(service.preview(gated.json).isSupported)
        }

}
