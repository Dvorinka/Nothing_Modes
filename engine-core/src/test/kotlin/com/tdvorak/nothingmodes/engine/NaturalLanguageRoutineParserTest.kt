package com.tdvorak.nothingmodes.engine

import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.AutomationType
import com.tdvorak.nothingmodes.engine.model.CmpOp
import com.tdvorak.nothingmodes.engine.model.Condition
import com.tdvorak.nothingmodes.engine.model.DayOfWeek
import com.tdvorak.nothingmodes.engine.model.DndMode
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.model.VolumeStream
import com.tdvorak.nothingmodes.engine.runtime.NaturalLanguageParseResult
import com.tdvorak.nothingmodes.engine.runtime.NaturalLanguageRoutineParser
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.ZoneId

class NaturalLanguageRoutineParserTest {
    private val utc = ZoneId.of("UTC")

    private fun parse(
        text: String,
        volumeMax: (VolumeStream) -> Int = { 100 },
    ): NaturalLanguageParseResult = NaturalLanguageRoutineParser.parse(text, utc, volumeMax)

    @Test
    fun `weekday evening sentence produces schedule and actions`() {
        val result =
            parse("Every weekday at 10 pm turn on do not disturb and set media volume to 20%") {
                if (it == VolumeStream.MEDIA) 15 else 100
            }
        assertTrue(result is NaturalLanguageParseResult.Success)
        val draft = (result as NaturalLanguageParseResult.Success).result.draft
        val trigger = draft.trigger as Trigger.Time
        assertEquals("0 22 * * *", trigger.cron)
        assertEquals("UTC", trigger.tz)
        assertEquals(
            listOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY),
            trigger.days,
        )
        assertEquals(AutomationType.ROUTINE, draft.type)
        assertEquals(listOf(Action.SetDnd(DndMode.TOTAL), Action.SetVolume(mapOf(VolumeStream.MEDIA to 3))), draft.actions)
    }

    @Test
    fun `battery trigger and only if condition are wired`() {
        val result =
            parse(
                "When battery drops below 20%, turn on battery saver and set brightness to 30%, only if charging",
            )
        val parsed = result as NaturalLanguageParseResult.Success
        assertEquals(Trigger.BatteryLevel(level = 20), parsed.result.draft.trigger)
        assertEquals(Condition.Charging(true), parsed.result.draft.conditions)
        assertEquals(AutomationType.ROUTINE, parsed.result.draft.type)
        val actions = parsed.result.draft.actions
        assertEquals(2, actions.size)
        assertEquals(Action.SetBatterySaver(true), actions[0])
        assertEquals(Action.SetBrightness(level = 76), actions[1])
    }

    @Test
    fun `interval, wifi and event triggers parse`() {
        val interval = parse("Every 30 minutes vibrate for 500 ms") as NaturalLanguageParseResult.Success
        assertEquals(Trigger.Interval(1_800_000), interval.result.draft.trigger)
        assertEquals(listOf(Action.Vibrate(500)), interval.result.draft.actions)

        val wifi = parse("When Wi-Fi connects, turn off mobile data and show toast Connected") as NaturalLanguageParseResult.Success
        assertEquals(Trigger.WifiConnected(null), wifi.result.draft.trigger)
        assertEquals(listOf(Action.SetMobileData(false), Action.ShowToast("Connected")), wifi.result.draft.actions)

        val bluetooth =
            parse("When Bluetooth device Car Audio connects, launch com.spotify.music") as NaturalLanguageParseResult.Success
        assertEquals(
            Trigger.BluetoothDevice(
                state = com.tdvorak.nothingmodes.engine.model.ConnState.CONNECTED,
                deviceName = "Car Audio",
            ),
            bluetooth.result.draft.trigger,
        )
        assertEquals(listOf(Action.LaunchApp(listOf("com.spotify.music"))), bluetooth.result.draft.actions)
    }

    @Test
    fun `manual action list is supported and unknown clauses warn`() {
        val manual =
            parse("turn on dark mode, lock screen and set variable counter to 5") as NaturalLanguageParseResult.Success
        assertEquals(Trigger.Manual, manual.result.draft.trigger)
        assertEquals(
            listOf(
                Action.SetDarkMode(com.tdvorak.nothingmodes.engine.model.NightMode.ON),
                Action.LockScreen(),
                Action.SetVariable("counter", "5"),
            ),
            manual.result.draft.actions,
        )

        val withWarning = parse("turn on dark mode and dance wildly") as NaturalLanguageParseResult.Success
        assertEquals(listOf(Action.SetDarkMode(com.tdvorak.nothingmodes.engine.model.NightMode.ON)), withWarning.result.draft.actions)
        assertTrue(withWarning.result.warnings.single().contains("dance wildly"))
    }

    @Test
    fun `unparseable descriptions fail with a reason`() {
        assertTrue(parse("   ") is NaturalLanguageParseResult.Failure)
        assertTrue(parse("when the moon turns blue") is NaturalLanguageParseResult.Failure)
        assertTrue(parse("please do something mysterious") is NaturalLanguageParseResult.Failure)
    }

    @Test
    fun `json path extracts nested object array and bracket keys`() {
        val json =
            """{"choices":[{"message":{"content":"Hello","count":3}}],"flag":true,"nil":null,"obj":{"a":1}}"""
        assertEquals(
            com.tdvorak.nothingmodes.engine.runtime.JsonPath.Result.Found("Hello"),
            com.tdvorak.nothingmodes.engine.runtime.JsonPath.extract(json, "choices[0].message.content"),
        )
        assertEquals(
            com.tdvorak.nothingmodes.engine.runtime.JsonPath.Result.Found("3"),
            com.tdvorak.nothingmodes.engine.runtime.JsonPath.extract(json, "choices[0]['message'].count"),
        )
        assertEquals(
            com.tdvorak.nothingmodes.engine.runtime.JsonPath.Result.Found("true"),
            com.tdvorak.nothingmodes.engine.runtime.JsonPath.extract(json, "flag"),
        )
        assertEquals(
            com.tdvorak.nothingmodes.engine.runtime.JsonPath.Result.Found("null"),
            com.tdvorak.nothingmodes.engine.runtime.JsonPath.extract(json, "nil"),
        )
        assertEquals(
            com.tdvorak.nothingmodes.engine.runtime.JsonPath.Result.Found("""{"a":1}"""),
            com.tdvorak.nothingmodes.engine.runtime.JsonPath.extract(json, "obj"),
        )
        assertTrue(com.tdvorak.nothingmodes.engine.runtime.JsonPath.extract(json, "choices[2].message") is com.tdvorak.nothingmodes.engine.runtime.JsonPath.Result.Failure)
        assertTrue(com.tdvorak.nothingmodes.engine.runtime.JsonPath.extract("{bad", "a") is com.tdvorak.nothingmodes.engine.runtime.JsonPath.Result.Failure)
        assertTrue(com.tdvorak.nothingmodes.engine.runtime.JsonPath.extract(json, "$") is com.tdvorak.nothingmodes.engine.runtime.JsonPath.Result.Found)
    }
}
