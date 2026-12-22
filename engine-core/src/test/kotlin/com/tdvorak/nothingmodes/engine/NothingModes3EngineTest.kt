package com.tdvorak.nothingmodes.engine

import com.tdvorak.nothingmodes.engine.model.AUTOMATION_SCHEMA_VERSION_V1
import com.tdvorak.nothingmodes.engine.model.AUTOMATION_SCHEMA_VERSION_V2
import com.tdvorak.nothingmodes.engine.model.AUTOMATION_SCHEMA_VERSION_V3
import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.ActionErrorPolicy
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.AutomationStatus
import com.tdvorak.nothingmodes.engine.model.AutomationType
import com.tdvorak.nothingmodes.engine.model.CapabilityIds
import com.tdvorak.nothingmodes.engine.model.CapabilityRequirements
import com.tdvorak.nothingmodes.engine.model.CmpOp
import com.tdvorak.nothingmodes.engine.model.Condition
import com.tdvorak.nothingmodes.engine.model.CreatedBy
import com.tdvorak.nothingmodes.engine.model.SettingNamespace
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.model.WriteSettingPolicy
import com.tdvorak.nothingmodes.engine.model.requiredSchemaVersion
import com.tdvorak.nothingmodes.engine.runtime.ActionResult
import com.tdvorak.nothingmodes.engine.runtime.AuditEvent
import com.tdvorak.nothingmodes.engine.runtime.AuditKind
import com.tdvorak.nothingmodes.engine.runtime.ConditionEvaluator
import com.tdvorak.nothingmodes.engine.runtime.ConflictResolver
import com.tdvorak.nothingmodes.engine.runtime.DeviceState
import com.tdvorak.nothingmodes.engine.runtime.EncryptedBackupCodec
import com.tdvorak.nothingmodes.engine.runtime.Engine
import com.tdvorak.nothingmodes.engine.runtime.FireContext
import com.tdvorak.nothingmodes.engine.runtime.ImportExportService
import com.tdvorak.nothingmodes.engine.runtime.InMemoryAutomationStore
import com.tdvorak.nothingmodes.engine.runtime.InMemoryVariableStore
import com.tdvorak.nothingmodes.engine.runtime.ModeActivationProvider
import com.tdvorak.nothingmodes.engine.runtime.ModeActivationSink
import com.tdvorak.nothingmodes.engine.runtime.PlannedActionDisposition
import com.tdvorak.nothingmodes.engine.runtime.TemplateSubstitutor
import com.tdvorak.nothingmodes.engine.runtime.TriggerEnvelope
import com.tdvorak.nothingmodes.engine.runtime.TriggerEvent
import com.tdvorak.nothingmodes.engine.runtime.TriggerMatcher
import com.tdvorak.nothingmodes.engine.runtime.VARIABLE_STATE_PREFIX
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.ZoneOffset
import java.time.ZonedDateTime

class NothingModes3EngineTest {
    @Test
    fun variableStoreAndTemplateSubstitutorExpandKnownAndPreserveUnknownTokens() {
        val vars = InMemoryVariableStore()
        vars.set(" desk_mode ", "focus")
        val nowMs = ZonedDateTime.of(2026, 12, 21, 9, 45, 0, 0, ZoneOffset.UTC).toInstant().toEpochMilli()
        val state =
            DeviceState(
                batteryLevel = 82,
                isCharging = true,
                wifiConnected = true,
                wifiSsid = "Studio5G",
                bluetoothConnected = true,
                bluetoothDeviceName = "Ear(2)",
                activeModeIds = setOf("sleep", "focus"),
                now = nowMs,
            )
        val ctx =
            FireContext(
                eventId = "e1",
                executionId = "x1",
                automationId = AutomationId("a1"),
                actionIndex = 0,
                priority = 0,
                notificationTitle = "Ping",
                notificationSender = "Alex",
                notificationPackage = "org.example",
            )
        val expanded =
            TemplateSubstitutor.expand(
                text = "{trigger.sender}:{trigger.title} {battery.level}% {wifi.ssid} {bt.device} {time} [{active_modes}] {desk_mode}/{var.desk_mode} {unknown} {{battery.level}} {unclosed",
                state = state,
                context = ctx,
                userVars = vars.all(),
                zoneId = ZoneOffset.UTC,
            )
        assertEquals(
            "Alex:Ping 82% Studio5G Ear(2) 09:45 [focus, sleep] focus/focus {unknown} {82} {unclosed",
            expanded,
        )
    }

    @Test
    fun conditionEvaluatorExplainsFailuresAndSupportsVariablesAndMeteredNetwork() {
        val evaluator = ConditionEvaluator()
        val state =
            DeviceState(
                batteryLevel = 74,
                values =
                    mapOf(
                        "${VARIABLE_STATE_PREFIX}count" to "5",
                        "network_metered" to "true",
                    ),
            )
        val cond =
            Condition.And(
                listOf(
                    Condition.BatteryLevel(CmpOp.LT, 20),
                    Condition.VariableCompare("count", CmpOp.GTE, "3"),
                    Condition.NetworkMetered(true),
                    Condition.NotificationPresent("com.missing", "hi"),
                ),
            )
        val leaves = evaluator.evaluateLeaves(cond, state)
        assertEquals(4, leaves.size)
        assertEquals(ConditionEvaluator.Result.NOT_MET, leaves[0].result)
        assertEquals(ConditionEvaluator.Result.MET, leaves[1].result)
        assertEquals(ConditionEvaluator.Result.MET, leaves[2].result)
        assertEquals(ConditionEvaluator.Result.STATE_UNAVAILABLE, leaves[3].result)
        val detail = evaluator.explainFailure(cond, state)
        assertTrue(detail.contains("74%"))
        assertTrue(detail.contains("unavailable"))
    }

    @Test
    fun engineRecordsExactConditionFailureDetail() =
        runBlocking {
            val store = InMemoryAutomationStore()
            val audits = mutableListOf<AuditEvent>()
            val automation =
                Automation(
                    id = AutomationId("m1"),
                    name = "Low Battery",
                    type = AutomationType.ROUTINE,
                    createdBy = CreatedBy.USER,
                    status = AutomationStatus.ARMED,
                    trigger = Trigger.Manual,
                    conditions = Condition.BatteryLevel(CmpOp.LT, 20),
                    actions = listOf(Action.ShowToast("hi")),
                )
            store.save(automation)
            val engine =
                Engine(
                    store = store,
                    executor = { _, _ -> ActionResult.Success },
                    audit = { audits += it },
                    stateProvider = { DeviceState(batteryLevel = 68) },
                )
            engine.onTrigger(
                TriggerEnvelope(
                    id = "env1",
                    event = TriggerEvent.ManualFired("ev1", AutomationId("m1")),
                    receivedAtMillis = 1000L,
                ),
            )
            val blocked = audits.firstOrNull { it.kind == AuditKind.CONDITIONS_NOT_MET }
            assertNotNull(blocked)
            assertTrue(blocked!!.detail.contains("68%"))
        }

    @Test
    fun engineEndTriggerDeactivatesActiveLifecycleModeAndStopPolicyHaltsExecution() =
        runBlocking {
            val store = InMemoryAutomationStore()
            val active = mutableSetOf<String>()
            val executed = mutableListOf<Action>()
            val audits = mutableListOf<AuditEvent>()
            val mode =
                Automation(
                    id = AutomationId("focus"),
                    name = "Focus",
                    type = AutomationType.MODE,
                    createdBy = CreatedBy.USER,
                    status = AutomationStatus.ARMED,
                    trigger = Trigger.DeviceUnlocked,
                    endTrigger = Trigger.AlarmDismissed("stop"),
                    actions =
                        listOf(
                            Action.WithPolicy(Action.ShowToast("fail-step"), onError = ActionErrorPolicy.STOP),
                            Action.ShowToast("never-runs"),
                        ),
                )
            store.save(mode)
            val engine =
                Engine(
                    store = store,
                    executor = { action, _ ->
                        executed += action
                        if (action is Action.WithPolicy) ActionResult.Failure("boom") else ActionResult.Success
                    },
                    audit = { audits += it },
                    modeActivationProvider =
                        object : ModeActivationProvider {
                            override suspend fun activeModeIds(): List<String> = active.toList()

                            override suspend fun activeEffectiveActions(): Map<String, List<Action>> = emptyMap()
                        },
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
                )
            engine.onTrigger(TriggerEnvelope("e1", TriggerEvent.DeviceUnlockedEvent("u1"), 1000L))
            assertEquals(1, executed.size)
            assertTrue("focus" in active)
            assertTrue(audits.any { it.kind == AuditKind.ACTION_FAILED && it.detail.contains("stopped on error") })

            val outcomes =
                engine.onTrigger(TriggerEnvelope("e2", TriggerEvent.AlarmDismissed("a1", "Morning stop"), 2000L))
            assertEquals(1, outcomes.size)
            assertTrue(outcomes.single().isDeactivation)
            assertFalse("focus" in active)
        }

    @Test
    fun diagnosticsAndConflictResolverReportOverlapsAndSkippedGates() {
        val target =
            Automation(
                id = AutomationId("a"),
                name = "Night",
                type = AutomationType.MODE,
                createdBy = CreatedBy.USER,
                status = AutomationStatus.ARMED,
                trigger = Trigger.Manual,
                priority = 10,
                conditions = Condition.BatteryLevel(CmpOp.LT, 50),
                actions =
                    listOf(
                        Action.SetBrightness(20, restore = true),
                        Action.Conditional(Condition.Charging(true), Action.SetWifi(false, restore = true)),
                    ),
            )
        val rival =
            target.copy(
                id = AutomationId("b"),
                name = "Reading",
                priority = 5,
                actions = listOf(Action.SetBrightness(80, restore = true)),
            )
        val disabled =
            target.copy(
                id = AutomationId("c"),
                name = "Disabled",
                enabled = false,
                priority = 99,
            )
        val conflicts = ConflictResolver.findConflicts(target, listOf(target, rival, disabled))
        assertEquals(1, conflicts.size)
        assertTrue(conflicts.single().wins)
        assertEquals(setOf("screen_brightness"), conflicts.single().keys)

        val engine = Engine(store = InMemoryAutomationStore(), executor = { _, _ -> ActionResult.Success })
        val diag = engine.evaluateDiagnostics(target, DeviceState(batteryLevel = 30, isCharging = false), listOf(target, rival))
        assertTrue(diag.allConditionsMet)
        assertEquals(PlannedActionDisposition.APPLY, diag.actions[0].disposition)
        assertEquals(PlannedActionDisposition.SKIPPED_GATE, diag.actions[1].disposition)
        assertEquals(setOf("screen_brightness"), diag.affectedKeys)
        assertEquals(setOf("screen_brightness"), diag.restoredKeys)
        assertEquals(1, diag.conflicts.size)
    }

    @Test
    fun encryptedBackupCodecRoundTripsAndRejectsWrongPassphrase() {
        val plaintext = """{"schemaVersion":3,"automations":[]}"""
        val encrypted = EncryptedBackupCodec.encrypt(plaintext, "correct-horse-battery-staple")
        assertTrue(EncryptedBackupCodec.isEncrypted(encrypted))
        assertEquals(plaintext, EncryptedBackupCodec.decrypt(encrypted, "correct-horse-battery-staple"))
        var failed = false
        try {
            EncryptedBackupCodec.decrypt(encrypted, "wrong-passphrase")
        } catch (_: Exception) {
            failed = true
        }
        assertTrue(failed)
    }

    @Test
    fun writeSettingShapeValidationHasActionableReasons() {
        assertNull(WriteSettingPolicy.validationError(Action.WriteSetting(SettingNamespace.GLOBAL, "custom_vendor_key", "42")))
        assertEquals(
            "Invalid key syntax (use letters, digits, _, ., -; max 96 chars)",
            WriteSettingPolicy.validationError(Action.WriteSetting(SettingNamespace.GLOBAL, "bad key!", "1")),
        )
        assertEquals(
            "Invalid value (non-empty, no control chars; max 1024 chars)",
            WriteSettingPolicy.validationError(Action.WriteSetting(SettingNamespace.GLOBAL, "custom_vendor_key", "")),
        )
    }

    @Test
    fun writeSettingCatalogAndSchemaVersionsAndAlarmDismissedTrigger() {
        assertNull(WriteSettingPolicy.validateAgainstCatalog(SettingNamespace.SYSTEM, "peak_refresh_rate", "120"))
        assertNotNull(WriteSettingPolicy.validateAgainstCatalog(SettingNamespace.SYSTEM, "peak_refresh_rate", "77"))
        assertNull(WriteSettingPolicy.validateAgainstCatalog(SettingNamespace.GLOBAL, "custom_vendor_key", "42"))
        assertNotNull(WriteSettingPolicy.validateAgainstCatalog(SettingNamespace.GLOBAL, "bad key!", "1"))

        assertEquals(AUTOMATION_SCHEMA_VERSION_V1, requiredSchemaVersion(listOf(Action.ShowToast("a"))))
        assertEquals(
            AUTOMATION_SCHEMA_VERSION_V2,
            requiredSchemaVersion(listOf(Action.Conditional(Condition.Charging(true), Action.ShowToast("a")))),
        )
        assertEquals(
            AUTOMATION_SCHEMA_VERSION_V3,
            requiredSchemaVersion(listOf(Action.SetVariable("x", "1"))),
        )
        assertEquals(
            AUTOMATION_SCHEMA_VERSION_V3,
            requiredSchemaVersion(listOf(Action.ShowToast("a")), tags = listOf("night")),
        )

        val matcher = TriggerMatcher()
        assertTrue(matcher.matches(Trigger.AlarmDismissed(), TriggerEvent.AlarmDismissed("1", "Wake")))
        assertTrue(matcher.matches(Trigger.AlarmDismissed("wake"), TriggerEvent.AlarmDismissed("1", "Morning Wake")))
        assertFalse(matcher.matches(Trigger.AlarmDismissed("gym"), TriggerEvent.AlarmDismissed("1", "Morning Wake")))

        val endCaps =
            CapabilityRequirements.derive(
                trigger = Trigger.Manual,
                actions = listOf(Action.ShowToast("hi")),
                endTrigger = Trigger.AppOpened("com.example.app"),
            )
        assertTrue(CapabilityIds.TRIGGER_APP_OPENED in endCaps)
    }

    @Test
    fun backupExportIncludesAndRestoresVariablesWhileTemplateExportScrubsThem() =
        runBlocking {
            val sourceStore = InMemoryAutomationStore()
            val sourceVars = InMemoryVariableStore()
            sourceVars.set("home_note", "ready")
            val auto =
                Automation(
                    id = AutomationId("var-backup-1"),
                    name = "Var Mode",
                    type = AutomationType.ROUTINE,
                    createdBy = CreatedBy.USER,
                    status = AutomationStatus.ARMED,
                    trigger = Trigger.Manual,
                    actions = listOf(Action.ShowToast("{home_note}")),
                )
            sourceStore.save(auto)
            val service = ImportExportService(sourceStore, appVersion = "0.20.0", variableStore = sourceVars)

            val shared = service.export()
            assertTrue(service.preview(shared.json).variables.isEmpty())

            val backup = service.exportBackup()
            assertEquals(mapOf("home_note" to "ready"), service.preview(backup.json).variables)

            val encrypted = EncryptedBackupCodec.encrypt(backup.json, "test-passphrase")
            val decrypted = EncryptedBackupCodec.decrypt(encrypted, "test-passphrase")
            val targetStore = InMemoryAutomationStore()
            val targetVars = InMemoryVariableStore()
            val restored = ImportExportService(targetStore, appVersion = "0.20.0", variableStore = targetVars).import(decrypted)
            assertEquals(1, restored.imported)
            assertEquals("ready", targetVars.get("home_note"))
        }
}
