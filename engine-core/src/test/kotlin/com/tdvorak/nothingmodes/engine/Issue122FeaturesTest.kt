package com.tdvorak.nothingmodes.engine

import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.AutomationSchema
import com.tdvorak.nothingmodes.engine.model.AutomationStatus
import com.tdvorak.nothingmodes.engine.model.AutomationType
import com.tdvorak.nothingmodes.engine.model.AUTOMATION_SCHEMA_VERSION_V4
import com.tdvorak.nothingmodes.engine.model.AUTOMATION_SCHEMA_VERSION_V5
import com.tdvorak.nothingmodes.engine.model.CapabilityIds
import com.tdvorak.nothingmodes.engine.model.CapabilityRequirements
import com.tdvorak.nothingmodes.engine.model.CreatedBy
import com.tdvorak.nothingmodes.engine.model.DayOfWeek
import com.tdvorak.nothingmodes.engine.model.DndMode
import com.tdvorak.nothingmodes.engine.model.EngineJson
import com.tdvorak.nothingmodes.engine.model.IntentExtra
import com.tdvorak.nothingmodes.engine.model.IntentExtraType
import com.tdvorak.nothingmodes.engine.model.IntentTarget
import com.tdvorak.nothingmodes.engine.model.SpeechStream
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.model.TriggerLimits
import com.tdvorak.nothingmodes.engine.model.allTriggers
import com.tdvorak.nothingmodes.engine.model.minimumSchemaVersion
import com.tdvorak.nothingmodes.engine.model.requiredSchemaVersion
import com.tdvorak.nothingmodes.engine.model.targetPackages
import com.tdvorak.nothingmodes.engine.runtime.ActionExecutor
import com.tdvorak.nothingmodes.engine.runtime.ActionResult
import com.tdvorak.nothingmodes.engine.runtime.Engine
import com.tdvorak.nothingmodes.engine.runtime.InMemoryAutomationStore
import com.tdvorak.nothingmodes.engine.runtime.IntervalSchedule
import com.tdvorak.nothingmodes.engine.runtime.ModeActivationProvider
import com.tdvorak.nothingmodes.engine.runtime.ModeActivationSink
import com.tdvorak.nothingmodes.engine.runtime.PrivacyScrubber
import com.tdvorak.nothingmodes.engine.runtime.TriggerEnvelope
import com.tdvorak.nothingmodes.engine.runtime.TriggerEvent
import com.tdvorak.nothingmodes.engine.runtime.TriggerMatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant

class Issue122FeaturesTest {
    private val matcher = TriggerMatcher()

    private fun automation(
        id: String,
        trigger: Trigger,
        additional: List<Trigger> = emptyList(),
        type: AutomationType = AutomationType.ROUTINE,
    ) = Automation(
        id = AutomationId(id),
        name = id,
        type = type,
        createdBy = CreatedBy.USER,
        status = AutomationStatus.ARMED,
        trigger = trigger,
        additionalTriggers = additional,
        actions = listOf(Action.SetDnd(DndMode.TOTAL)),
    )

    @Test
    fun `app opened and closed match every selected package`() {
        val opened = Trigger.AppOpened(pkg = "com.a", packages = listOf("com.a", "com.b"))
        assertTrue(matcher.matches(opened, TriggerEvent.AppForegroundChanged("e1", "com.b", true)))
        assertFalse(matcher.matches(opened, TriggerEvent.AppForegroundChanged("e2", "com.c", true)))
        assertTrue(matcher.isInverseEdge(opened, TriggerEvent.AppForegroundChanged("e3", "com.b", false)))
        assertFalse(matcher.isInverseEdge(opened, TriggerEvent.AppForegroundChanged("e4", "com.c", false)))

        val closed = Trigger.AppClosed(pkg = "com.a", packages = listOf("com.a", "com.b"))
        assertTrue(matcher.matches(closed, TriggerEvent.AppForegroundChanged("e5", "com.b", false)))
        assertFalse(matcher.matches(closed, TriggerEvent.AppForegroundChanged("e6", "com.b", true)))
        val legacy = EngineJson.json.decodeFromString(Trigger.serializer(), """{"type":"app_opened","pkg":"com.legacy"}""")
        assertEquals(listOf("com.legacy"), (legacy as Trigger.AppOpened).targetPackages)
    }

    @Test
    fun `background app trigger matches selected packages only`() {
        val trigger = Trigger.AppBackgroundStarted(packages = listOf("com.a", "com.b"))
        assertTrue(matcher.matches(trigger, TriggerEvent.AppBackgroundStarted("e1", "com.b")))
        assertFalse(matcher.matches(trigger, TriggerEvent.AppBackgroundStarted("e2", "com.c")))
        assertFalse(matcher.matches(Trigger.AppBackgroundStarted(), TriggerEvent.AppBackgroundStarted("e3", "com.a")))
    }

    @Test
    fun `additional trigger starts mode and its inverse edge ends it`() =
        runTest {
            val store = InMemoryAutomationStore()
            val active = mutableSetOf<String>()
            val sink =
                object : ModeActivationSink {
                    override suspend fun activate(automationId: AutomationId, atMillis: Long) {
                        active += automationId.value
                    }

                    override suspend fun deactivate(automationId: AutomationId, atMillis: Long) {
                        active -= automationId.value
                    }
                }
            val mode =
                automation(
                    id = "multi",
                    trigger = Trigger.WifiConnected(ssid = "Home"),
                    additional = listOf(Trigger.BluetoothDevice(state = com.tdvorak.nothingmodes.engine.model.ConnState.CONNECTED, deviceName = "Watch")),
                    type = AutomationType.MODE,
                )
            store.save(mode)
            val engine =
                Engine(
                    store = store,
                    executor = ActionExecutor { _, _ -> ActionResult.Success },
                    modeActivationSink = sink,
                    modeActivationProvider = ModeActivationProvider { active.toList() },
                )
            val started =
                engine.onTrigger(
                    TriggerEnvelope("e1", TriggerEvent.BluetoothDeviceChanged("e1", com.tdvorak.nothingmodes.engine.model.ConnState.CONNECTED, "Watch", null), 1),
                )
            assertEquals(1, started.size)
            assertEquals(setOf("multi"), active)
            val ended =
                engine.onTrigger(
                    TriggerEnvelope("e2", TriggerEvent.BluetoothDeviceChanged("e2", com.tdvorak.nothingmodes.engine.model.ConnState.DISCONNECTED, "Watch", null), 2),
                )
            assertTrue(ended.single().isDeactivation)
            assertTrue(active.isEmpty())
        }

    @Test
    fun `time trigger index selects the matching additional trigger and day filter`() =
        runTest {
            val store = InMemoryAutomationStore()
            val mondayMorning = Trigger.Time(cron = "0 8 * * *", tz = "UTC", days = listOf(DayOfWeek.MONDAY))
            val tuesdayMorning = Trigger.Time(cron = "0 9 * * *", tz = "UTC", days = listOf(DayOfWeek.TUESDAY))
            val rule = automation("two-times", mondayMorning, additional = listOf(tuesdayMorning))
            store.save(rule)
            val monday = Instant.parse("2026-12-28T08:00:00Z").toEpochMilli()
            val engine =
                Engine(
                    store = store,
                    executor = ActionExecutor { _, _ -> ActionResult.Success },
                    now = { monday },
                )
            val wrongSlot =
                engine.onTrigger(
                    TriggerEnvelope("e1", TriggerEvent.TimeFired("e1", rule.id, monday, triggerIndex = 1), monday),
                )
            assertTrue(wrongSlot.isEmpty())
            val rightSlot =
                engine.onTrigger(
                    TriggerEnvelope("e2", TriggerEvent.TimeFired("e2", rule.id, monday, triggerIndex = 0), monday),
                )
            assertEquals(1, rightSlot.size)
        }

    @Test
    fun `additional interval trigger participates in schedule and capabilities`() {
        val schedule = IntervalSchedule()
        val rule = automation("pulse", Trigger.Manual, additional = listOf(Trigger.Interval(250)))
        schedule.refresh(listOf(rule), 0)
        assertEquals(250L, schedule.nextDelay(0))
        assertEquals(mapOf(rule.id to setOf(250L)), schedule.due(250))
        assertTrue(CapabilityIds.TRIGGER_INTERVAL in CapabilityRequirements.derive(rule.trigger, emptyList(), additionalTriggers = rule.additionalTriggers))
        assertTrue(CapabilityIds.TRIGGER_APP_BACKGROUND_STARTED in CapabilityRequirements.derive(Trigger.AppBackgroundStarted(listOf("com.a")), emptyList()))
        assertTrue(TriggerLimits.MAX_TOTAL >= 2)
    }

    @Test
    fun `speech and intent options round-trip and require schema v5`() {
        val json = EngineJson.json
        val speak =
            Action.SpeakText(
                text = "Hello",
                language = "cs-CZ",
                stream = SpeechStream.ALARM,
            )
        assertEquals(speak, json.decodeFromString(Action.serializer(), json.encodeToString(Action.serializer(), speak)))
        val intent =
            Action.SendBroadcast(
                action = "com.example.RUN",
                target = IntentTarget.ACTIVITY,
                packageName = "com.example",
                className = "com.example.MainActivity",
                data = "content://example/1",
                mimeType = "text/plain",
                categories = listOf("android.intent.category.DEFAULT"),
                extras = listOf(IntentExtra("count", "3", IntentExtraType.INT), IntentExtra("flag", "true", IntentExtraType.BOOLEAN)),
                flags = 0x10000000,
            )
        assertEquals(intent, json.decodeFromString(Action.serializer(), json.encodeToString(Action.serializer(), intent)))
        val http =
            Action.HttpRequest(
                method = com.tdvorak.nothingmodes.engine.model.HttpMethod.POST,
                url = "https://example.com/hook",
                body = "{}",
                responseVariable = "reply",
                statusVariable = "http_status",
            )
        assertEquals(http, json.decodeFromString(Action.serializer(), json.encodeToString(Action.serializer(), http)))
        val jsonExtract = Action.JsonExtract(sourceVariable = "response", path = "data[0].id", targetVariable = "id")
        assertEquals(jsonExtract, json.decodeFromString(Action.serializer(), json.encodeToString(Action.serializer(), jsonExtract)))
        assertEquals(AUTOMATION_SCHEMA_VERSION_V5, requiredSchemaVersion(listOf(speak)))
        assertEquals(AUTOMATION_SCHEMA_VERSION_V5, requiredSchemaVersion(listOf(intent)))
        assertEquals(AUTOMATION_SCHEMA_VERSION_V5, requiredSchemaVersion(listOf(http)))
        assertEquals(AUTOMATION_SCHEMA_VERSION_V5, requiredSchemaVersion(listOf(jsonExtract)))
        assertEquals(1, requiredSchemaVersion(listOf(Action.SpeakText("plain"))))
        assertTrue(AUTOMATION_SCHEMA_VERSION_V5 in AutomationSchema.supportedVersions)
        assertEquals(
            AUTOMATION_SCHEMA_VERSION_V5,
            automation("extra", Trigger.Manual, additional = listOf(Trigger.Boot)).minimumSchemaVersion,
        )
        assertEquals(
            AUTOMATION_SCHEMA_VERSION_V5,
            automation("bg", Trigger.AppBackgroundStarted(listOf("com.a"))).minimumSchemaVersion,
        )
        assertEquals(
            AUTOMATION_SCHEMA_VERSION_V5,
            automation("fast", Trigger.Interval(100)).minimumSchemaVersion,
        )
        assertEquals(
            AUTOMATION_SCHEMA_VERSION_V4,
            automation("normal", Trigger.Interval(500)).minimumSchemaVersion,
        )
        assertEquals(2, automation("extra", Trigger.Manual, additional = listOf(Trigger.Boot)).allTriggers.size)
    }

    @Test
    fun `local api webhook matches normalized path and requires schema v5`() {
        val trigger = Trigger.Webhook("/hook/")
        assertTrue(matcher.matches(trigger, TriggerEvent.WebhookReceived("e1", "hook", "POST", "{}")))
        assertFalse(matcher.matches(trigger, TriggerEvent.WebhookReceived("e2", "other", "POST", "{}")))
        val json = EngineJson.json
        assertEquals(trigger, json.decodeFromString(Trigger.serializer(), json.encodeToString(Trigger.serializer(), trigger)))
        assertEquals(AUTOMATION_SCHEMA_VERSION_V5, automation("hook", trigger).minimumSchemaVersion)
        assertTrue(CapabilityIds.TRIGGER_WEBHOOK in CapabilityRequirements.derive(trigger, emptyList()))
    }

    @Test
    fun `scrubber delegates to additional triggers and intent extras`() {
        val rule =
            automation(
                id = "scrub",
                trigger = Trigger.Boot,
                additional = listOf(Trigger.WifiConnected(ssid = "Secret Home")),
            ).copy(
                actions =
                    listOf(
                        Action.SendBroadcast(
                            action = "com.example.SEND",
                            data = "https://example.com/token",
                            extras = listOf(IntentExtra("token", "secret")),
                        ),
                    ),
            )
        val (scrubbed, missing) = PrivacyScrubber.scrub(rule)
        assertEquals(null, (scrubbed.additionalTriggers.single() as Trigger.WifiConnected).ssid)
        val intent = scrubbed.actions.single() as Action.SendBroadcast
        assertEquals("", intent.data)
        assertTrue(intent.extras.isEmpty())
        assertTrue("Wi-Fi network" in missing)
        assertTrue("intent data and extras" in missing)
    }
}
