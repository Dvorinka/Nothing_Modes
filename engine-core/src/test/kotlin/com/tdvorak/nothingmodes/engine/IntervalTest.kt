package com.tdvorak.nothingmodes.engine

import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.AppTarget
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.AutomationStatus
import com.tdvorak.nothingmodes.engine.model.AutomationType
import com.tdvorak.nothingmodes.engine.model.CapabilityIds
import com.tdvorak.nothingmodes.engine.model.CapabilityRequirements
import com.tdvorak.nothingmodes.engine.model.CreatedBy
import com.tdvorak.nothingmodes.engine.model.EngineJson
import com.tdvorak.nothingmodes.engine.model.SettingsScreen
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.runtime.Engine
import com.tdvorak.nothingmodes.engine.runtime.ImportExportService
import com.tdvorak.nothingmodes.engine.runtime.InMemoryAutomationStore
import com.tdvorak.nothingmodes.engine.runtime.IntervalSchedule
import com.tdvorak.nothingmodes.engine.runtime.NoopActionExecutor
import com.tdvorak.nothingmodes.engine.runtime.TriggerEnvelope
import com.tdvorak.nothingmodes.engine.runtime.TriggerEvent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class IntervalTest {
    private val rule = Automation(
        id = AutomationId("pulse"),
        name = "Pulse",
        type = AutomationType.ROUTINE,
        createdBy = CreatedBy.USER,
        status = AutomationStatus.ARMED,
        trigger = Trigger.Interval(500),
        actions = listOf(Action.SetBrightness(90)),
    )

    @Test
    fun `bounds apply to decoded rules too`() {
        val json = EngineJson.json
        for (ms in listOf(1L, 100L, 499L, 500L, 501L, 86_400_000L)) {
            val value = Trigger.Interval(ms)
            val encoded = json.encodeToString(Trigger.serializer(), value)
            assertEquals(value, json.decodeFromString(Trigger.serializer(), encoded))
        }
        for (ms in listOf(-1L, 0L, 86_400_001L, Long.MAX_VALUE)) {
            assertThrows(IllegalArgumentException::class.java) {
                json.decodeFromString(Trigger.serializer(), """{"type":"interval","intervalMs":$ms}""")
            }
        }
        assertEquals(setOf(CapabilityIds.TRIGGER_INTERVAL), CapabilityRequirements.derive(rule.trigger, emptyList()))
    }

    @Test
    fun `refresh preserves phase and completion skips missed ticks`() {
        val schedule = IntervalSchedule()
        val rules = listOf(rule, rule.copy(id = AutomationId("second"), trigger = Trigger.Interval(1_000)))
        schedule.refresh(rules, 100)
        schedule.refresh(rules, 500)
        assertEquals(100L, schedule.nextDelay(500))
        assertTrue(schedule.due(599).isEmpty())
        val batch = schedule.due(600)
        assertEquals(mapOf(rule.id to setOf(500L)), batch)
        schedule.completed(batch, 2_280)
        assertEquals(setOf(AutomationId("second")), schedule.due(2_280).keys)
        schedule.completed(schedule.due(2_280), 2_300)
        assertEquals(300L, schedule.nextDelay(2_300))
        assertEquals(2, schedule.due(3_100).size)
    }

    @Test
    fun `change disable delete and restart discard stale deadlines`() {
        val schedule = IntervalSchedule()
        schedule.refresh(listOf(rule), 0)
        schedule.refresh(listOf(rule.copy(trigger = Trigger.Interval(900))), 400)
        assertEquals(900L, schedule.nextDelay(400))
        for (rules in listOf(listOf(rule.copy(enabled = false)), listOf(rule.copy(status = AutomationStatus.DISABLED)), emptyList())) {
            schedule.refresh(rules, 500)
            assertNull(schedule.nextDelay(500))
            schedule.refresh(listOf(rule), 550)
            assertEquals(500L, schedule.nextDelay(550))
        }
        assertNull(IntervalSchedule().nextDelay(700))
    }

    @Test
    fun `only due armed periods compete and cooldown applies`() = runTest {
        val store = InMemoryAutomationStore()
        val high = rule.copy(id = AutomationId("z"), priority = 10, cooldownMs = 1_500)
        store.save(rule)
        store.save(high)
        var now = 500L
        val engine = Engine(store, NoopActionExecutor, now = { now })
        suspend fun tick() = engine.onTrigger(
            TriggerEnvelope("tick$now", TriggerEvent.IntervalElapsed("tick$now", mapOf(
                rule.id to setOf(500L), high.id to setOf(500L),
            )), now),
        ).map { it.automation.id }
        assertEquals(listOf(high.id), tick())
        now += 500
        assertEquals(listOf(rule.id), tick())
        store.save(rule.copy(trigger = Trigger.Interval(750)))
        store.save(high.copy(enabled = false))
        now += 2_000
        assertTrue(tick().isEmpty())
        store.delete(high.id)
        assertTrue(tick().isEmpty())
    }

    @Test
    fun `shared targets scrub while backup restores disabled with schema four`() = runTest {
        val store = InMemoryAutomationStore()
        val pkg = "org.example.hidden"
        val actions = listOf(Action.ForceStopApp(pkg), Action.OpenSettingsScreen(SettingsScreen.APP_NOTIFICATIONS, pkg))
        store.save(rule.copy(actions = actions))
        val service = ImportExportService(store) { 123L }
        val shared = service.export().json
        assertFalse(shared.contains(pkg))
        assertTrue(CapabilityIds.SHIZUKU_REQUIRED in service.preview(shared).requiredCapabilities)
        val backup = service.exportBackup().json
        assertEquals(4, service.preview(backup).schemaVersion)
        store.delete(rule.id)
        assertEquals(1, service.import(backup).imported)
        val restored = requireNotNull(store.get(rule.id))
        assertEquals(rule.trigger, restored.trigger)
        assertEquals(actions, restored.actions)
        assertFalse(restored.enabled)
    }

    @Test
    fun `manual packages reject malformed values self and protected targets`() {
        assertTrue(AppTarget.canForceStop("com.example.Test_2", "my.app"))
        for (pkg in listOf("", "app", "com..app", "--user", "a.b;id", "a.b c", "a.3", "a." + "a".repeat(256))) {
            assertFalse(AppTarget.valid(pkg))
        }
        for (pkg in listOf("android", "com.android.systemui", "com.android.phone", "my.app", "moe.shizuku.privileged.api")) {
            assertFalse(AppTarget.canForceStop(pkg, "my.app"))
        }
    }
}
