package com.tdvorak.nothingmodes.engine

import com.tdvorak.nothingmodes.engine.model.BatteryDirection
import com.tdvorak.nothingmodes.engine.model.ChargerSource
import com.tdvorak.nothingmodes.engine.model.ConnMedium
import com.tdvorak.nothingmodes.engine.model.ConnState
import com.tdvorak.nothingmodes.engine.model.DayOfWeek
import com.tdvorak.nothingmodes.engine.model.DeviceStateKeys
import com.tdvorak.nothingmodes.engine.model.PhoneEvent
import com.tdvorak.nothingmodes.engine.model.ScreenState
import com.tdvorak.nothingmodes.engine.model.SolarEvent
import com.tdvorak.nothingmodes.engine.model.TextMatchMode
import com.tdvorak.nothingmodes.engine.model.Transition
import com.tdvorak.nothingmodes.engine.model.hasStateLifecycle
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.runtime.TextMatcher
import com.tdvorak.nothingmodes.engine.runtime.TriggerEvent
import com.tdvorak.nothingmodes.engine.runtime.TriggerMatcher
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDateTime
import java.time.ZoneId

class TriggerMatcherTest {
    private val matcher = TriggerMatcher()

    // --- Time ---

    @Test
    fun `Time trigger matches TimeFired event`() {
        val trigger = Trigger.Time(cron = "0 8 * * *", tz = "UTC")
        val event =
            TriggerEvent.TimeFired(
                "e1",
                com.tdvorak.nothingmodes.engine.model
                    .AutomationId("a1"),
                1000L,
            )
        assertTrue(matcher.matches(trigger, event))
    }

    @Test
    fun `Time trigger does not match BootCompleted event`() {
        val trigger = Trigger.Time(cron = "0 8 * * *", tz = "UTC")
        val event = TriggerEvent.BootCompleted("e1")
        assertFalse(matcher.matches(trigger, event))
    }

    // --- Immediate ---

    @Test
    fun `Immediate trigger matches Registered event`() {
        val trigger = Trigger.Immediate
        val event =
            TriggerEvent.Registered(
                "e1",
                com.tdvorak.nothingmodes.engine.model
                    .AutomationId("a1"),
            )
        assertTrue(matcher.matches(trigger, event))
    }

    @Test
    fun `Immediate trigger does not match BootCompleted event`() {
        val trigger = Trigger.Immediate
        val event = TriggerEvent.BootCompleted("e1")
        assertFalse(matcher.matches(trigger, event))
    }

    // --- TimeWindow ---

    @Test
    fun `TimeWindow trigger matches ModeWindowStart event`() {
        val trigger = Trigger.TimeWindow("22:00", "07:00", "UTC")
        val event =
            TriggerEvent.ModeWindowStart(
                "e1",
                com.tdvorak.nothingmodes.engine.model
                    .AutomationId("a1"),
                1000L,
            )
        assertTrue(matcher.matches(trigger, event))
    }

    @Test
    fun `TimeWindow trigger matches ModeWindowEnd event`() {
        val trigger = Trigger.TimeWindow("22:00", "07:00", "UTC")
        val event =
            TriggerEvent.ModeWindowEnd(
                "e1",
                com.tdvorak.nothingmodes.engine.model
                    .AutomationId("a1"),
                1000L,
            )
        assertTrue(matcher.matches(trigger, event))
    }

    @Test
    fun `TimeWindow trigger does not match TimeFired event`() {
        val trigger = Trigger.TimeWindow("22:00", "07:00", "UTC")
        val event =
            TriggerEvent.TimeFired(
                "e1",
                com.tdvorak.nothingmodes.engine.model
                    .AutomationId("a1"),
                1000L,
            )
        assertFalse(matcher.matches(trigger, event))
    }

    @Test
    fun `TimeWindow isWindowActive - inside window`() {
        val trigger = Trigger.TimeWindow("08:00", "12:00", "UTC")
        val now = LocalDateTime.of(2026, 6, 15, 10, 0, 0, 0)
        assertTrue(matcher.isWindowActive(trigger, now, ZoneId.of("UTC")))
    }

    @Test
    fun `TimeWindow isWindowActive - outside window`() {
        val trigger = Trigger.TimeWindow("08:00", "12:00", "UTC")
        val now = LocalDateTime.of(2026, 6, 15, 14, 0, 0, 0)
        assertFalse(matcher.isWindowActive(trigger, now, ZoneId.of("UTC")))
    }

    @Test
    fun `TimeWindow isWindowActive - crossing midnight before end`() {
        val trigger = Trigger.TimeWindow("22:00", "07:00", "UTC")
        val now = LocalDateTime.of(2026, 6, 15, 3, 0, 0, 0)
        assertTrue(matcher.isWindowActive(trigger, now, ZoneId.of("UTC")))
    }

    @Test
    fun `TimeWindow isWindowActive - crossing midnight after start`() {
        val trigger = Trigger.TimeWindow("22:00", "07:00", "UTC")
        val now = LocalDateTime.of(2026, 6, 15, 23, 0, 0, 0)
        assertTrue(matcher.isWindowActive(trigger, now, ZoneId.of("UTC")))
    }

    @Test
    fun `TimeWindow isWindowActive - day filter excludes today`() {
        val trigger = Trigger.TimeWindow("08:00", "12:00", "UTC", days = listOf(DayOfWeek.SATURDAY))
        val monday = LocalDateTime.of(2026, 6, 15, 10, 0, 0, 0)
        assertFalse(matcher.isWindowActive(trigger, monday, ZoneId.of("UTC")))
    }

    @Test
    fun `TimeWindow isWindowActive - day filter includes today`() {
        val trigger = Trigger.TimeWindow("08:00", "12:00", "UTC", days = listOf(DayOfWeek.MONDAY))
        val monday = LocalDateTime.of(2026, 6, 15, 10, 0, 0, 0)
        assertTrue(matcher.isWindowActive(trigger, monday, ZoneId.of("UTC")))
    }

    // 2026-06-19 is a Friday, 2026-06-20 a Saturday.
    @Test
    fun `TimeWindow overnight tail uses the start day for the day filter`() {
        val trigger = Trigger.TimeWindow("22:00", "07:00", "UTC", days = listOf(DayOfWeek.FRIDAY))
        // Saturday 03:00 — tail of Friday's window, must stay active.
        val saturdayEarly = LocalDateTime.of(2026, 6, 20, 3, 0, 0, 0)
        assertTrue(matcher.isWindowActive(trigger, saturdayEarly, ZoneId.of("UTC")))
    }

    @Test
    fun `TimeWindow overnight head uses the current day for the day filter`() {
        val trigger = Trigger.TimeWindow("22:00", "07:00", "UTC", days = listOf(DayOfWeek.FRIDAY))
        // Saturday 23:00 — a new window would start on Saturday, not selected.
        val saturdayLate = LocalDateTime.of(2026, 6, 20, 23, 0, 0, 0)
        assertFalse(matcher.isWindowActive(trigger, saturdayLate, ZoneId.of("UTC")))
    }

    @Test
    fun `TimeWindow overnight window stays off outside the window even on a selected day`() {
        val trigger = Trigger.TimeWindow("22:00", "07:00", "UTC", days = listOf(DayOfWeek.FRIDAY))
        val fridayNoon = LocalDateTime.of(2026, 6, 19, 12, 0, 0, 0)
        assertFalse(matcher.isWindowActive(trigger, fridayNoon, ZoneId.of("UTC")))
    }

    @Test
    fun `Time shouldFireOnDay - null days fires every day`() {
        val trigger = Trigger.Time(cron = "0 8 * * *", tz = "UTC")
        assertTrue(matcher.shouldFireOnDay(trigger, java.time.DayOfWeek.MONDAY))
        assertTrue(matcher.shouldFireOnDay(trigger, java.time.DayOfWeek.SUNDAY))
    }

    @Test
    fun `Time shouldFireOnDay - filtered days`() {
        val trigger = Trigger.Time(cron = "0 8 * * *", tz = "UTC", days = listOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY))
        assertTrue(matcher.shouldFireOnDay(trigger, java.time.DayOfWeek.MONDAY))
        assertFalse(matcher.shouldFireOnDay(trigger, java.time.DayOfWeek.TUESDAY))
        assertTrue(matcher.shouldFireOnDay(trigger, java.time.DayOfWeek.FRIDAY))
    }

    // --- Notification ---

    @Test
    fun `Notification trigger matches with package only`() {
        val trigger = Trigger.Notification(pkg = "com.whatsapp")
        val event = TriggerEvent.NotificationPosted("e1", "com.whatsapp", "Hello", "World", null)
        assertTrue(matcher.matches(trigger, event))
    }

    @Test
    fun `Notification trigger does not match different package`() {
        val trigger = Trigger.Notification(pkg = "com.whatsapp")
        val event = TriggerEvent.NotificationPosted("e1", "com.telegram", "Hello", "World", null)
        assertFalse(matcher.matches(trigger, event))
    }

    @Test
    fun `Notification trigger matches with sender filter`() {
        val trigger = Trigger.Notification(pkg = "com.whatsapp", sender = "Mom")
        val event = TriggerEvent.NotificationPosted("e1", "com.whatsapp", "Hi", "msg", "Mom")
        assertTrue(matcher.matches(trigger, event))
    }

    @Test
    fun `Notification trigger does not match when sender differs`() {
        val trigger = Trigger.Notification(pkg = "com.whatsapp", sender = "Mom")
        val event = TriggerEvent.NotificationPosted("e1", "com.whatsapp", "Hi", "msg", "Dad")
        assertFalse(matcher.matches(trigger, event))
    }

    @Test
    fun `Notification trigger matches with titleMatch contains`() {
        val trigger = Trigger.Notification(pkg = "com.whatsapp", titleMatch = "OTP")
        val event = TriggerEvent.NotificationPosted("e1", "com.whatsapp", "Your OTP code", "1234", null)
        assertTrue(matcher.matches(trigger, event))
    }

    @Test
    fun `NFC tag trigger matches only its own tag`() {
        val trigger = Trigger.NfcTag(tagId = "abc123")
        assertTrue(matcher.matches(trigger, TriggerEvent.NfcTagScanned("e1", "abc123")))
        assertFalse(matcher.matches(trigger, TriggerEvent.NfcTagScanned("e2", "other")))
        assertFalse(matcher.matches(Trigger.NfcTag(), TriggerEvent.NfcTagScanned("e3", "")))
    }

    @Test
    fun `any-app notification trigger skips ongoing and own notifications`() {
        val trigger = Trigger.Notification(pkg = "", textMatch = "code")
        assertTrue(matcher.matches(trigger, TriggerEvent.NotificationPosted("e1", "com.bank", "Bank", "Your code", null)))
        assertFalse(
            matcher.matches(trigger, TriggerEvent.NotificationPosted("e2", "com.music", "Song", "code", null, ongoing = true)),
        )
        assertFalse(
            matcher.matches(trigger, TriggerEvent.NotificationPosted("e3", "com.self", "Mode", "code", null, fromSelf = true)),
        )
    }

    @Test
    fun `regex notification filter matches a 6-digit code`() {
        val trigger = Trigger.Notification(pkg = "", textMatch = "\\b\\d{6}\\b", matchMode = TextMatchMode.REGEX)
        assertTrue(matcher.matches(trigger, TriggerEvent.NotificationPosted("e1", "com.bank", "Bank", "Code 482913 expires", null)))
        assertFalse(matcher.matches(trigger, TriggerEvent.NotificationPosted("e2", "com.bank", "Bank", "Code 4829 expires", null)))
    }

    @Test
    fun `exact notification filter needs the whole text`() {
        val trigger = Trigger.Notification(pkg = "com.a", titleMatch = "Mom", matchMode = TextMatchMode.EXACT)
        assertTrue(matcher.matches(trigger, TriggerEvent.NotificationPosted("e1", "com.a", " mom ", "hi", null)))
        assertFalse(matcher.matches(trigger, TriggerEvent.NotificationPosted("e2", "com.a", "Mom and Dad", "hi", null)))
    }

    @Test
    fun `invalid regex never matches`() {
        val trigger = Trigger.Notification(pkg = "", textMatch = "([a-z", matchMode = TextMatchMode.REGEX)
        assertFalse(matcher.matches(trigger, TriggerEvent.NotificationPosted("e1", "com.a", "t", "([a-z", null)))
        assertFalse(TextMatcher.isValidRegex("([a-z"))
    }

    @Test
    fun `catastrophic regex is cut off instead of hanging`() {
        val text = "a".repeat(3_000) + "!"
        val started = System.nanoTime()
        assertFalse(TextMatcher.matches("(a+)+$", text, TextMatchMode.REGEX))
        assertTrue(System.nanoTime() - started < 2_000_000_000L)
    }

    @Test
    fun `Notification trigger does not match when title does not contain match`() {
        val trigger = Trigger.Notification(pkg = "com.whatsapp", titleMatch = "OTP")
        val event = TriggerEvent.NotificationPosted("e1", "com.whatsapp", "Hello", "msg", null)
        assertFalse(matcher.matches(trigger, event))
    }

    @Test
    fun `Notification trigger matches with textMatch contains`() {
        val trigger = Trigger.Notification(pkg = "com.whatsapp", textMatch = "code")
        val event = TriggerEvent.NotificationPosted("e1", "com.whatsapp", "Msg", "Your code is 1234", null)
        assertTrue(matcher.matches(trigger, event))
    }

    @Test
    fun `Notification trigger survives null title and text`() {
        val trigger = Trigger.Notification(pkg = "com.example")
        val event = TriggerEvent.NotificationPosted("e1", "com.example", "", "", null)
        assertTrue(matcher.matches(trigger, event))
    }

    @Test
    fun `Notification trigger applies title, text and sender together`() {
        val trigger =
            Trigger.Notification(
                pkg = "com.slack",
                titleMatch = "New message",
                textMatch = "release",
                sender = "Deploy",
            )
        assertTrue(
            matcher.matches(
                trigger,
                TriggerEvent.NotificationPosted(
                    "e1",
                    "com.slack",
                    "New message in #release",
                    "release pipeline started",
                    "Deploy",
                ),
            ),
        )
        assertFalse(
            matcher.matches(
                trigger,
                TriggerEvent.NotificationPosted(
                    "e1",
                    "com.slack",
                    "New message in #release",
                    "release pipeline started",
                    "Other",
                ),
            ),
        )
    }

    // --- PhoneState ---

    @Test
    fun `PhoneState trigger matches incoming call`() {
        val trigger = Trigger.PhoneState(event = PhoneEvent.INCOMING_CALL)
        val event = TriggerEvent.PhoneStateChanged("e1", PhoneEvent.INCOMING_CALL, "+1234567890", null)
        assertTrue(matcher.matches(trigger, event))
    }

    @Test
    fun `PhoneState trigger does not match different event`() {
        val trigger = Trigger.PhoneState(event = PhoneEvent.INCOMING_CALL)
        val event = TriggerEvent.PhoneStateChanged("e1", PhoneEvent.CALL_ENDED, null, null)
        assertFalse(matcher.matches(trigger, event))
    }

    @Test
    fun `PhoneState trigger matches with number filter`() {
        val trigger = Trigger.PhoneState(event = PhoneEvent.INCOMING_CALL, number = "+1234567890")
        val event = TriggerEvent.PhoneStateChanged("e1", PhoneEvent.INCOMING_CALL, "+1234567890", null)
        assertTrue(matcher.matches(trigger, event))
    }

    @Test
    fun `PhoneState trigger does not match when number differs`() {
        val trigger = Trigger.PhoneState(event = PhoneEvent.INCOMING_CALL, number = "+1234567890")
        val event = TriggerEvent.PhoneStateChanged("e1", PhoneEvent.INCOMING_CALL, "+9999999999", null)
        assertFalse(matcher.matches(trigger, event))
    }

    @Test
    fun `PhoneState trigger matches SMS with textMatch`() {
        val trigger = Trigger.PhoneState(event = PhoneEvent.SMS_RECEIVED, textMatch = "OTP")
        val event = TriggerEvent.PhoneStateChanged("e1", PhoneEvent.SMS_RECEIVED, null, "Your OTP is 1234")
        assertTrue(matcher.matches(trigger, event))
    }

    @Test
    fun `PhoneState trigger does not match SMS when text does not contain match`() {
        val trigger = Trigger.PhoneState(event = PhoneEvent.SMS_RECEIVED, textMatch = "OTP")
        val event = TriggerEvent.PhoneStateChanged("e1", PhoneEvent.SMS_RECEIVED, null, "Hello there")
        assertFalse(matcher.matches(trigger, event))
    }

    // --- Connectivity ---

    @Test
    fun `Connectivity trigger matches WiFi connected`() {
        val trigger = Trigger.Connectivity(medium = ConnMedium.WIFI, state = ConnState.CONNECTED)
        val event = TriggerEvent.ConnectivityChanged("e1", ConnMedium.WIFI, ConnState.CONNECTED, null)
        assertTrue(matcher.matches(trigger, event))
    }

    @Test
    fun `Connectivity trigger does not match different medium`() {
        val trigger = Trigger.Connectivity(medium = ConnMedium.WIFI, state = ConnState.CONNECTED)
        val event = TriggerEvent.ConnectivityChanged("e1", ConnMedium.BT, ConnState.CONNECTED, null)
        assertFalse(matcher.matches(trigger, event))
    }

    @Test
    fun `Connectivity trigger does not match different state`() {
        val trigger = Trigger.Connectivity(medium = ConnMedium.WIFI, state = ConnState.CONNECTED)
        val event = TriggerEvent.ConnectivityChanged("e1", ConnMedium.WIFI, ConnState.DISCONNECTED, null)
        assertFalse(matcher.matches(trigger, event))
    }

    @Test
    fun `Connectivity trigger matches with SSID match filter`() {
        val trigger = Trigger.Connectivity(medium = ConnMedium.WIFI, state = ConnState.CONNECTED, match = "HomeWiFi")
        val event = TriggerEvent.ConnectivityChanged("e1", ConnMedium.WIFI, ConnState.CONNECTED, "HomeWiFi_5G")
        assertTrue(matcher.matches(trigger, event))
    }

    @Test
    fun `Connectivity trigger does not match when SSID does not contain match`() {
        val trigger = Trigger.Connectivity(medium = ConnMedium.WIFI, state = ConnState.CONNECTED, match = "HomeWiFi")
        val event = TriggerEvent.ConnectivityChanged("e1", ConnMedium.WIFI, ConnState.CONNECTED, "OtherWiFi")
        assertFalse(matcher.matches(trigger, event))
    }

    // --- Boot ---

    @Test
    fun `Boot trigger matches BootCompleted event`() {
        assertTrue(matcher.matches(Trigger.Boot, TriggerEvent.BootCompleted("e1")))
    }

    @Test
    fun `Boot trigger does not match TimeFired event`() {
        assertFalse(
            matcher.matches(
                Trigger.Boot,
                TriggerEvent.TimeFired(
                    "e1",
                    com.tdvorak.nothingmodes.engine.model
                        .AutomationId("a1"),
                    1000L,
                ),
            ),
        )
    }

    // --- BatteryLevel ---

    @Test
    fun `BatteryLevel trigger matches exact level`() {
        val trigger = Trigger.BatteryLevel(level = 20)
        val event = TriggerEvent.BatteryLevelChanged("e1", 20, isCharging = false)
        assertTrue(matcher.matches(trigger, event))
    }

    @Test
    fun `BatteryLevel trigger does not match different level`() {
        val trigger = Trigger.BatteryLevel(level = 20)
        val event = TriggerEvent.BatteryLevelChanged("e1", 50, isCharging = false)
        assertFalse(matcher.matches(trigger, event))
    }

    @Test
    fun `BatteryLevel trigger matches with charging direction`() {
        val trigger = Trigger.BatteryLevel(level = 20, direction = BatteryDirection.CHARGING_STARTED)
        val event = TriggerEvent.BatteryLevelChanged("e1", 20, isCharging = true)
        assertTrue(matcher.matches(trigger, event))
    }

    @Test
    fun `BatteryLevel trigger does not match when direction does not match`() {
        val trigger = Trigger.BatteryLevel(level = 20, direction = BatteryDirection.CHARGING_STARTED)
        val event = TriggerEvent.BatteryLevelChanged("e1", 20, isCharging = false)
        assertFalse(matcher.matches(trigger, event))
    }

    @Test
    fun `BatteryLevel trigger matches with charging stopped direction`() {
        val trigger = Trigger.BatteryLevel(level = 20, direction = BatteryDirection.CHARGING_STOPPED)
        val event = TriggerEvent.BatteryLevelChanged("e1", 20, isCharging = false)
        assertTrue(matcher.matches(trigger, event))
    }

    // --- ScreenStateTrigger ---

    @Test
    fun `ScreenStateTrigger matches screen ON`() {
        val trigger = Trigger.ScreenStateTrigger(state = ScreenState.ON)
        val event = TriggerEvent.ScreenStateChanged("e1", ScreenState.ON)
        assertTrue(matcher.matches(trigger, event))
    }

    @Test
    fun `ScreenStateTrigger does not match screen OFF when trigger is ON`() {
        val trigger = Trigger.ScreenStateTrigger(state = ScreenState.ON)
        val event = TriggerEvent.ScreenStateChanged("e1", ScreenState.OFF)
        assertFalse(matcher.matches(trigger, event))
    }

    // --- AppOpened ---

    @Test
    fun `AppOpened trigger matches when app comes to foreground`() {
        val trigger = Trigger.AppOpened(pkg = "com.android.chrome")
        val event = TriggerEvent.AppForegroundChanged("e1", "com.android.chrome", inForeground = true)
        assertTrue(matcher.matches(trigger, event))
    }

    @Test
    fun `AppOpened trigger does not match when app goes to background`() {
        val trigger = Trigger.AppOpened(pkg = "com.android.chrome")
        val event = TriggerEvent.AppForegroundChanged("e1", "com.android.chrome", inForeground = false)
        assertFalse(matcher.matches(trigger, event))
    }

    @Test
    fun `AppOpened trigger does not match different package`() {
        val trigger = Trigger.AppOpened(pkg = "com.android.chrome")
        val event = TriggerEvent.AppForegroundChanged("e1", "com.whatsapp", inForeground = true)
        assertFalse(matcher.matches(trigger, event))
    }

    @Test
    fun `AppOpened mode ends when that app leaves the foreground`() {
        val trigger = Trigger.AppOpened(pkg = "com.android.chrome")
        assertTrue(trigger.hasStateLifecycle)
        val exit = TriggerEvent.AppForegroundChanged("e1", "com.android.chrome", inForeground = false)
        assertTrue(matcher.isInverseEdge(trigger, exit))
    }

    @Test
    fun `AppOpened mode does not end when another app closes`() {
        val trigger = Trigger.AppOpened(pkg = "com.android.chrome")
        val otherExit = TriggerEvent.AppForegroundChanged("e1", "com.whatsapp", inForeground = false)
        val reopen = TriggerEvent.AppForegroundChanged("e2", "com.android.chrome", inForeground = true)
        assertFalse(matcher.isInverseEdge(trigger, otherExit))
        assertFalse(matcher.isInverseEdge(trigger, reopen))
    }

    // --- AppClosed ---

    @Test
    fun `AppClosed trigger matches when app leaves foreground`() {
        val trigger = Trigger.AppClosed(pkg = "com.android.chrome")
        val event = TriggerEvent.AppForegroundChanged("e1", "com.android.chrome", inForeground = false)
        assertTrue(matcher.matches(trigger, event))
    }

    @Test
    fun `AppClosed trigger does not match when app comes to foreground`() {
        val trigger = Trigger.AppClosed(pkg = "com.android.chrome")
        val event = TriggerEvent.AppForegroundChanged("e1", "com.android.chrome", inForeground = true)
        assertFalse(matcher.matches(trigger, event))
    }

    @Test
    fun `AppClosed trigger does not match different package`() {
        val trigger = Trigger.AppClosed(pkg = "com.android.chrome")
        val event = TriggerEvent.AppForegroundChanged("e1", "com.whatsapp", inForeground = false)
        assertFalse(matcher.matches(trigger, event))
    }

    // --- Geofence ---

    @Test
    fun `Geofence trigger matches ENTER transition`() {
        val trigger = Trigger.Geofence(lat = 50.0, lng = 14.0, radiusM = 100.0, transition = Transition.ENTER)
        val event = TriggerEvent.GeofenceTriggered("e1", 50.0, 14.0, Transition.ENTER)
        assertTrue(matcher.matches(trigger, event))
    }

    @Test
    fun `Geofence trigger matches EXIT transition`() {
        val trigger = Trigger.Geofence(lat = 50.0, lng = 14.0, radiusM = 100.0, transition = Transition.EXIT)
        val event = TriggerEvent.GeofenceTriggered("e1", 50.0, 14.0, Transition.EXIT)
        assertTrue(matcher.matches(trigger, event))
    }

    @Test
    fun `Geofence trigger does not match different transition`() {
        val trigger = Trigger.Geofence(lat = 50.0, lng = 14.0, radiusM = 100.0, transition = Transition.ENTER)
        val event = TriggerEvent.GeofenceTriggered("e1", 50.0, 14.0, Transition.EXIT)
        assertFalse(matcher.matches(trigger, event))
    }

    // --- ChargerConnected ---

    @Test
    fun `ChargerConnected trigger matches any source on connect`() {
        val trigger = Trigger.ChargerConnected(connected = true)
        val event = TriggerEvent.ChargerConnectedChanged("e1", connected = true, source = ChargerSource.USB)
        assertTrue(matcher.matches(trigger, event))
    }

    @Test
    fun `ChargerConnected trigger matches wireless source filter`() {
        val trigger = Trigger.ChargerConnected(connected = true, source = ChargerSource.WIRELESS)
        val event = TriggerEvent.ChargerConnectedChanged("e1", connected = true, source = ChargerSource.WIRELESS)
        assertTrue(matcher.matches(trigger, event))
    }

    @Test
    fun `ChargerConnected trigger does not match different source`() {
        val trigger = Trigger.ChargerConnected(connected = true, source = ChargerSource.WIRELESS)
        val event = TriggerEvent.ChargerConnectedChanged("e1", connected = true, source = ChargerSource.AC)
        assertFalse(matcher.matches(trigger, event))
    }

    @Test
    fun `ChargerConnected trigger does not match disconnect when connect expected`() {
        val trigger = Trigger.ChargerConnected(connected = true)
        val event = TriggerEvent.ChargerConnectedChanged("e1", connected = false, source = null)
        assertFalse(matcher.matches(trigger, event))
    }

    @Test
    fun `ChargerConnected disconnect trigger matches disconnect event`() {
        val trigger = Trigger.ChargerConnected(connected = false)
        val event = TriggerEvent.ChargerConnectedChanged("e1", connected = false, source = null)
        assertTrue(matcher.matches(trigger, event))
    }

    @Test
    fun `ChargerConnected trigger does not match BatteryLevelChanged event`() {
        val trigger = Trigger.ChargerConnected(connected = true)
        val event = TriggerEvent.BatteryLevelChanged("e1", 50, isCharging = true)
        assertFalse(matcher.matches(trigger, event))
    }

    // --- DeviceUnlocked ---

    @Test
    fun `DeviceUnlocked trigger matches unlock event`() {
        assertTrue(matcher.matches(Trigger.DeviceUnlocked, TriggerEvent.DeviceUnlockedEvent("e1")))
    }

    @Test
    fun `DeviceUnlocked trigger does not match screen off event`() {
        assertFalse(
            matcher.matches(Trigger.DeviceUnlocked, TriggerEvent.ScreenStateChanged("e1", ScreenState.OFF)),
        )
    }

    // --- MediaPlayback ---

    @Test
    fun `MediaPlayback trigger matches playing event`() {
        val trigger = Trigger.MediaPlayback(playing = true)
        val event = TriggerEvent.MediaPlaybackChanged("e1", playing = true, packageName = null, artist = null, title = null)
        assertTrue(matcher.matches(trigger, event))
    }

    @Test
    fun `MediaPlayback trigger does not match playing when stopped is expected`() {
        val trigger = Trigger.MediaPlayback(playing = false)
        val event = TriggerEvent.MediaPlaybackChanged("e1", playing = true, packageName = null, artist = null, title = null)
        assertFalse(matcher.matches(trigger, event))
    }

    @Test
    fun `MediaPlayback trigger matches package name filter`() {
        val trigger = Trigger.MediaPlayback(playing = true, packageName = "com.spotify.music")
        val event = TriggerEvent.MediaPlaybackChanged("e1", playing = true, packageName = "com.spotify.music", artist = null, title = null)
        assertTrue(matcher.matches(trigger, event))
    }

    @Test
    fun `MediaPlayback trigger does not match different package`() {
        val trigger = Trigger.MediaPlayback(playing = true, packageName = "com.spotify.music")
        val event = TriggerEvent.MediaPlaybackChanged("e1", playing = true, packageName = "com.apple.android.music", artist = null, title = null)
        assertFalse(matcher.matches(trigger, event))
    }

    // --- Airplane ---

    @Test
    fun `Connectivity trigger matches airplane mode on`() {
        val trigger = Trigger.Connectivity(medium = ConnMedium.AIRPLANE, state = ConnState.CONNECTED)
        val event = TriggerEvent.ConnectivityChanged("e1", ConnMedium.AIRPLANE, ConnState.CONNECTED, null)
        assertTrue(matcher.matches(trigger, event))
    }

    @Test
    fun `Connectivity trigger matches airplane mode off`() {
        val trigger = Trigger.Connectivity(medium = ConnMedium.AIRPLANE, state = ConnState.DISCONNECTED)
        val event = TriggerEvent.ConnectivityChanged("e1", ConnMedium.AIRPLANE, ConnState.DISCONNECTED, null)
        assertTrue(matcher.matches(trigger, event))
    }

    // --- DeviceState ---

    @Test
    fun `DeviceState trigger matches transition to target value`() {
        val trigger = Trigger.DeviceState(DeviceStateKeys.GLYPH_INTERFACE, "1")
        val event = TriggerEvent.DeviceStateChanged("e1", DeviceStateKeys.GLYPH_INTERFACE, value = "1", previous = "0")
        assertTrue(matcher.matches(trigger, event))
    }

    @Test
    fun `DeviceState trigger does not match a different value`() {
        val trigger = Trigger.DeviceState(DeviceStateKeys.GLYPH_INTERFACE, "1")
        val event = TriggerEvent.DeviceStateChanged("e1", DeviceStateKeys.GLYPH_INTERFACE, value = "0", previous = "1")
        assertFalse(matcher.matches(trigger, event))
    }

    @Test
    fun `DeviceState trigger does not match a different key`() {
        val trigger = Trigger.DeviceState(DeviceStateKeys.GLYPH_INTERFACE, "1")
        val event = TriggerEvent.DeviceStateChanged("e1", DeviceStateKeys.AIRPLANE, value = "1", previous = "0")
        assertFalse(matcher.matches(trigger, event))
    }

    @Test
    fun `DeviceState trigger ignores repeat events without a real change`() {
        val trigger = Trigger.DeviceState(DeviceStateKeys.GLYPH_INTERFACE, "1")
        val event = TriggerEvent.DeviceStateChanged("e1", DeviceStateKeys.GLYPH_INTERFACE, value = "1", previous = "1")
        assertFalse(matcher.matches(trigger, event))
    }

    @Test
    fun `DeviceState wildcard matches any value change`() {
        val trigger = Trigger.DeviceState(DeviceStateKeys.VOLUME_MEDIA, DeviceStateKeys.ANY_VALUE)
        val event = TriggerEvent.DeviceStateChanged("e1", DeviceStateKeys.VOLUME_MEDIA, value = "12", previous = "8")
        assertTrue(matcher.matches(trigger, event))
    }

    @Test
    fun `DeviceState wildcard ignores repeat events`() {
        val trigger = Trigger.DeviceState(DeviceStateKeys.VOLUME_MEDIA, DeviceStateKeys.ANY_VALUE)
        val event = TriggerEvent.DeviceStateChanged("e1", DeviceStateKeys.VOLUME_MEDIA, value = "12", previous = "12")
        assertFalse(matcher.matches(trigger, event))
    }

    // --- Inverse edges ---

    @Test
    fun `charger-on trigger has inverse edge on disconnect`() {
        val trigger = Trigger.ChargerConnected(connected = true)
        val event = TriggerEvent.ChargerConnectedChanged("e1", connected = false, source = null)
        assertTrue(matcher.isInverseEdge(trigger, event))
        assertFalse(matcher.matches(trigger, event))
    }

    @Test
    fun `charger-on trigger has no inverse edge on reconnect`() {
        val trigger = Trigger.ChargerConnected(connected = true)
        val event = TriggerEvent.ChargerConnectedChanged("e1", connected = true, source = null)
        assertFalse(matcher.isInverseEdge(trigger, event))
    }

    @Test
    fun `torch-on trigger has inverse edge on torch off`() {
        val trigger = Trigger.TorchState(on = true)
        assertTrue(matcher.isInverseEdge(trigger, TriggerEvent.TorchStateChanged("e1", on = false)))
    }

    @Test
    fun `DeviceState trigger has inverse edge when value moves away`() {
        val trigger = Trigger.DeviceState(DeviceStateKeys.BATTERY_SHARE, "1")
        val event = TriggerEvent.DeviceStateChanged("e1", DeviceStateKeys.BATTERY_SHARE, value = "0", previous = "1")
        assertTrue(matcher.isInverseEdge(trigger, event))
    }

    @Test
    fun `DeviceState wildcard has no inverse edge`() {
        val trigger = Trigger.DeviceState(DeviceStateKeys.VOLUME_MEDIA, DeviceStateKeys.ANY_VALUE)
        val event = TriggerEvent.DeviceStateChanged("e1", DeviceStateKeys.VOLUME_MEDIA, value = "9", previous = "12")
        assertFalse(matcher.isInverseEdge(trigger, event))
    }

    @Test
    fun `DeviceState inverse edge ignores unrelated keys`() {
        val trigger = Trigger.DeviceState(DeviceStateKeys.BATTERY_SHARE, "1")
        val event = TriggerEvent.DeviceStateChanged("e1", DeviceStateKeys.AIRPLANE, value = "0", previous = "1")
        assertFalse(matcher.isInverseEdge(trigger, event))
    }

    // --- Battery threshold crossing ---

    @Test
    fun `BatteryLevel trigger fires when level crosses threshold downward`() {
        val trigger = Trigger.BatteryLevel(level = 20)
        val event = TriggerEvent.BatteryLevelChanged("e1", level = 19, isCharging = false, previousLevel = 21)
        assertTrue(matcher.matches(trigger, event))
    }

    @Test
    fun `BatteryLevel trigger fires when level crosses threshold upward`() {
        val trigger = Trigger.BatteryLevel(level = 80)
        val event = TriggerEvent.BatteryLevelChanged("e1", level = 81, isCharging = true, previousLevel = 79)
        assertTrue(matcher.matches(trigger, event))
    }

    @Test
    fun `BatteryLevel trigger does not fire when threshold not crossed`() {
        val trigger = Trigger.BatteryLevel(level = 50)
        val event = TriggerEvent.BatteryLevelChanged("e1", level = 30, isCharging = false, previousLevel = 31)
        assertFalse(matcher.matches(trigger, event))
    }

    // --- Legacy POWER connectivity ---

    @Test
    fun `legacy POWER connectivity trigger matches charger connect`() {
        val trigger = Trigger.Connectivity(medium = ConnMedium.POWER, state = ConnState.CONNECTED)
        val event = TriggerEvent.ChargerConnectedChanged("e1", connected = true, source = null)
        assertTrue(matcher.matches(trigger, event))
    }

    @Test
    fun `legacy POWER connectivity trigger has inverse edge on unplug`() {
        val trigger = Trigger.Connectivity(medium = ConnMedium.POWER, state = ConnState.CONNECTED)
        val event = TriggerEvent.ChargerConnectedChanged("e1", connected = false, source = null)
        assertTrue(matcher.isInverseEdge(trigger, event))
        assertFalse(matcher.matches(trigger, event))
    }

    // --- Phone number normalization ---

    @Test
    fun `PhoneState number filter matches national format against E164`() {
        val trigger = Trigger.PhoneState(event = PhoneEvent.INCOMING_CALL, number = "777 123 456")
        val event = TriggerEvent.PhoneStateChanged("e1", PhoneEvent.INCOMING_CALL, "+420777123456", null)
        assertTrue(matcher.matches(trigger, event))
    }

    @Test
    fun `PhoneState short number does not suffix-match`() {
        val trigger = Trigger.PhoneState(event = PhoneEvent.INCOMING_CALL, number = "456")
        val event = TriggerEvent.PhoneStateChanged("e1", PhoneEvent.INCOMING_CALL, "+420777123456", null)
        assertFalse(matcher.matches(trigger, event))
    }

    // --- Wi-Fi network switch ---

    @Test
    fun `SSID-filtered WifiConnected trigger has inverse edge on network hop`() {
        val trigger = Trigger.WifiConnected(ssid = "HomeNet")
        val event = TriggerEvent.WifiConnectedChanged("e1", ssid = "CafeWifi")
        assertTrue(matcher.isInverseEdge(trigger, event))
    }

    @Test
    fun `WifiConnected trigger has inverse edge when link drops`() {
        val trigger = Trigger.WifiConnected(ssid = "HomeNet")
        val event = TriggerEvent.WifiConnectedChanged("e1", ssid = null)
        assertTrue(matcher.isInverseEdge(trigger, event))
    }

    @Test
    fun `match-filtered Connectivity trigger has inverse edge on different network`() {
        val trigger = Trigger.Connectivity(medium = ConnMedium.WIFI, state = ConnState.CONNECTED, match = "Home")
        val event = TriggerEvent.ConnectivityChanged("e1", ConnMedium.WIFI, ConnState.CONNECTED, "Office")
        assertTrue(matcher.isInverseEdge(trigger, event))
    }
    @Test
    fun `solar trigger matches time fired`() {
        val trigger = Trigger.Solar(SolarEvent.SUNSET)
        val event =
            TriggerEvent.TimeFired(
                eventId = "test",
                automationId = com.tdvorak.nothingmodes.engine.model.AutomationId("a"),
                atMillis = 1L,
            )
        assertTrue(matcher.matches(trigger, event))
    }

}
