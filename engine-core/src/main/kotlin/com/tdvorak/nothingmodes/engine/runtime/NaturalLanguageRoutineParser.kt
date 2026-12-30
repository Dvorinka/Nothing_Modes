package com.tdvorak.nothingmodes.engine.runtime

import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.AutomationDraft
import com.tdvorak.nothingmodes.engine.model.AutomationType
import com.tdvorak.nothingmodes.engine.model.CmpOp
import com.tdvorak.nothingmodes.engine.model.Condition
import com.tdvorak.nothingmodes.engine.model.DayOfWeek
import com.tdvorak.nothingmodes.engine.model.DndMode
import com.tdvorak.nothingmodes.engine.model.MediaCommand
import com.tdvorak.nothingmodes.engine.model.NightMode
import com.tdvorak.nothingmodes.engine.model.ScreenState
import com.tdvorak.nothingmodes.engine.model.SolarEvent
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.model.VolumeStream
import com.tdvorak.nothingmodes.engine.model.hasStateLifecycle
import java.time.ZoneId

data class NaturalLanguageDraft(
    val name: String,
    val draft: AutomationDraft,
    val warnings: List<String>,
)

sealed interface NaturalLanguageParseResult {
    data class Success(
        val result: NaturalLanguageDraft,
    ) : NaturalLanguageParseResult

    data class Failure(
        val reason: String,
    ) : NaturalLanguageParseResult
}

/**
 * Deterministic on-device parser for common English routine descriptions.
 * Produces an editable draft; unsupported clauses are reported as warnings
 * instead of being silently dropped.
 */
object NaturalLanguageRoutineParser {
    fun parse(
        input: String,
        zoneId: ZoneId = ZoneId.systemDefault(),
        volumeMax: (VolumeStream) -> Int = { 100 },
    ): NaturalLanguageParseResult {
        val original = input.trim()
        if (original.length < 3) return NaturalLanguageParseResult.Failure("Describe what the routine should do.")
        val warnings = mutableListOf<String>()
        var working = original

        // Optional ONLY IF conditions.
        val conditions = mutableListOf<Condition>()
        working =
            consumeMatches(
                working,
                Regex("""\bonly\s+if\s+(?:the\s+)?battery\s+(?:is\s+)?(?:below|under|less\s+than)\s+(\d+)\s*%?""", RegexOption.IGNORE_CASE),
            ) { match ->
                conditions += Condition.BatteryLevel(CmpOp.LT, match.groupValues[1].toInt().coerceIn(0, 100))
            }
        working =
            consumeMatches(
                working,
                Regex("""\bonly\s+if\s+(?:not\s+)?charging\b""", RegexOption.IGNORE_CASE),
            ) { match ->
                conditions += Condition.Charging(!match.value.contains("not", ignoreCase = true))
            }
        working =
            consumeMatches(
                working,
                Regex("""\bonly\s+if\s+(?:on\s+)?wi-?fi(?:\s+is)?(?:\s+connected)?\b""", RegexOption.IGNORE_CASE),
            ) { conditions += Condition.WifiConnected(null) }
        working =
            consumeMatches(
                working,
                Regex("""\bonly\s+if\s+headphones\s+(?:are\s+)?connected\b""", RegexOption.IGNORE_CASE),
            ) { conditions += Condition.HeadphonesConnected(true) }

        // Trigger.
        val triggerResult = parseTrigger(working, zoneId, warnings)
            ?: return NaturalLanguageParseResult.Failure(
                if (Regex("""^\s*when\b""", RegexOption.IGNORE_CASE).containsMatchIn(working)) {
                    "Could not understand the trigger. Try: when Wi-Fi connects, when battery drops below 20%, or every day at 7 am."
                } else {
                    "Could not find an action. Try: every day at 10 pm turn on do not disturb."
                },
            )
        var trigger = triggerResult.first
        working = triggerResult.second

        trigger = trigger
        var remainder = working.trim().replace(Regex("""^(?:,|then|and)\s*""", RegexOption.IGNORE_CASE), "").trim()
        if (remainder.isBlank()) {
            return NaturalLanguageParseResult.Failure("No actions found. Add something like 'turn on do not disturb'.")
        }

        // Drop common filler before the action list.
        remainder = remainder.replace(Regex("""^(?:then\s+|please\s+|,\s*)+""", RegexOption.IGNORE_CASE), "").trim()

        val clauses =
            remainder
                .split(
                    Regex(
                        """\s*(?:;|,|\bthen\b|\band\b(?=\s+(?:turn|set|show|speak|vibrate|wait|launch|open|lock|enable|disable|switch|toggle|start|stop|play|send|put|make|do|extract|toast|notify|dim|silence|say)))\s*""",
                        RegexOption.IGNORE_CASE,
                    ),
                ).map { it.trim() }
                .filter { it.isNotBlank() }

        val actions = mutableListOf<Action>()
        for (clause in clauses) {
            val parsed = parseAction(clause, volumeMax)
            if (parsed != null) {
                actions += parsed
                continue
            }
            // A failed clause may still hide a valid action before "and", e.g. "turn on dark mode and dance wildly".
            val parts = clause.split(Regex("""\band\b""", RegexOption.IGNORE_CASE)).map { it.trim() }.filter { it.isNotBlank() }
            if (parts.size > 1) {
                for (part in parts) {
                    val partParsed = parseAction(part, volumeMax)
                    if (partParsed == null) warnings += "Not understood: ${part.take(80)}" else actions += partParsed
                }
            } else {
                warnings += "Not understood: ${clause.take(80)}"
            }
        }
        if (actions.isEmpty()) {
            return NaturalLanguageParseResult.Failure(
                if (warnings.isEmpty()) "No actions found." else "Could not understand these actions: ${warnings.joinToString("; ")}",
            )
        }

        val condition =
            when (conditions.size) {
                0 -> null
                1 -> conditions.single()
                else -> Condition.And(conditions)
            }
        val type = if (trigger.hasStateLifecycle) AutomationType.MODE else AutomationType.ROUTINE
        val name = routineName(original)
        val draft =
            AutomationDraft(
                name = name,
                type = type,
                trigger = trigger,
                actions = actions,
                conditions = condition,
                rationale = "Created from a description; review before saving.",
            )
        return NaturalLanguageParseResult.Success(NaturalLanguageDraft(name, draft, warnings))
    }

    private fun routineName(input: String): String {
        val cleaned = input.replace(Regex("""\s+"""), " ").trim()
        val short = if (cleaned.length <= 48) cleaned else cleaned.take(45).trimEnd() + "..."
        return short.replaceFirstChar { it.uppercase() }
    }

    private fun consumeMatches(
        text: String,
        regex: Regex,
        onMatch: (MatchResult) -> Unit,
    ): String {
        val matches = regex.findAll(text).toList()
        if (matches.isEmpty()) return text
        val builder = StringBuilder(text)
        for (match in matches) {
            onMatch(match)
            for (i in match.range) builder.setCharAt(i, ' ')
        }
        return builder.toString().replace(Regex("""\s+"""), " ").trim()
    }

    private fun parseTrigger(
        raw: String,
        zoneId: ZoneId,
        warnings: MutableList<String>,
    ): Pair<Trigger, String>? {
        var text = raw
        // Interval.
        Regex("""\bevery\s+(\d+)\s*(seconds?|secs?|minutes?|mins?|hours?|hrs?)\b""", RegexOption.IGNORE_CASE)
            .find(text)
            ?.let { match ->
                val amount = match.groupValues[1].toLongOrNull() ?: return@let
                val unit = match.groupValues[2].lowercase()
                val factor = if (unit.startsWith("h")) 3_600_000L else if (unit.startsWith("m")) 60_000L else 1_000L
                val ms = amount * factor
                if (ms !in Trigger.Interval.RANGE_MS) {
                    warnings += "Interval ${amount}${unit.first()} is outside 1 ms to 24 h."
                }
                text = text.removeRange(match.range).trim()
                return Trigger.Interval(ms.coerceIn(Trigger.Interval.RANGE_MS.first, Trigger.Interval.RANGE_MS.last)) to text
            }
        // Solar.
        Regex("""\b(?:at\s+)?(sunrise|sunset)(?:\s*([+-])\s*(\d+)\s*(?:min|minutes?))?""", RegexOption.IGNORE_CASE)
            .find(text)
            ?.let { match ->
                val event = if (match.groupValues[1].equals("sunrise", ignoreCase = true)) SolarEvent.SUNRISE else SolarEvent.SUNSET
                val sign = if (match.groupValues[2] == "-") -1 else 1
                val offset = sign * (match.groupValues[3].toIntOrNull() ?: 0)
                text = text.removeRange(match.range).trim()
                return Trigger.Solar(event = event, offsetMinutes = offset) to text
            }
        // Time with day words before or after.
        val dayWord = """(weekdays?|weekends?|daily|every\s+day|every\s+night|monday|tuesday|wednesday|thursday|friday|saturday|sunday)"""
        val timeAfterDay =
            Regex("""\b(?:every\s+)?$dayWord(?:\s*,)?\s*(?:at\s+)?(\d{1,2})(?::(\d{2}))?\s*(am|pm)?\b""", RegexOption.IGNORE_CASE)
                .find(text)
        val dayAfterTime =
            Regex("""\b(?:at\s+)?(\d{1,2})(?::(\d{2}))?\s*(am|pm)(?:\s+(?:on\s+)?$dayWord)?\b""", RegexOption.IGNORE_CASE)
                .find(text)
                ?: Regex("""\bat\s+(\d{1,2}):(\d{2})(?:\s+(?:on\s+)?$dayWord)?\b""", RegexOption.IGNORE_CASE)
                    .find(text)
        val timeMatch = timeAfterDay ?: dayAfterTime
        if (timeMatch != null) {
            val groups = timeMatch.groups
            val dayText =
                if (timeMatch === timeAfterDay) {
                    groups[1]?.value.orEmpty()
                } else {
                    groups[4]?.value.orEmpty()
                }
            val hourIndex = if (timeMatch === timeAfterDay) 2 else 1
            val minuteIndex = if (timeMatch === timeAfterDay) 3 else 2
            val ampmIndex = if (timeMatch === timeAfterDay) 4 else 3
            var hour = groups[hourIndex]?.value?.toIntOrNull()
            val minute = groups[minuteIndex]?.value?.toIntOrNull() ?: 0
            val ampm = groups[ampmIndex]?.value?.lowercase()
            if (hour == null || minute !in 0..59) return null
            if (ampm == "pm" && hour < 12) hour += 12
            if (ampm == "am" && hour == 12) hour = 0
            if (hour !in 0..23) return null
            if (ampm == null && timeMatch === timeAfterDay && groups[ampmIndex]?.value.isNullOrEmpty() && hour > 23) return null
            val days = parseDays(dayText)
            val cron = "$minute $hour * * *"
            val rest = text.removeRange(timeMatch.range).trim()
            return Trigger.Time(cron = cron, tz = zoneId.id, days = days) to rest
        }

        // Event triggers.
        val eventPatterns =
            listOf<Pair<Regex, (MatchResult) -> Trigger?>>(
                Regex("""\bwhen\s+(?:the\s+)?battery\s+(?:drops\s+|falls\s+|goes\s+)?(?:below|under|to)\s+(\d+)\s*%?""", RegexOption.IGNORE_CASE) to { m ->
                    Trigger.BatteryLevel(level = m.groupValues[1].toIntOrNull()?.coerceIn(0, 100) ?: 20)
                },
                Regex("""\bwhen\s+(?:i\s+)?(?:connect|join)\s+to\s+(?:the\s+)?(?:wi-?fi|wifi)\b""", RegexOption.IGNORE_CASE) to { Trigger.WifiConnected(null) },
                Regex("""\bwhen\s+(?:i\s+)?(?:connect|join)\s+(?:to\s+)?(?:the\s+)?(?:wi-?fi\s+)?(?:network\s+)?["']?([^,"']+?)["']?(?=\s*(?:,|then\b|$))""", RegexOption.IGNORE_CASE) to { m ->
                    Trigger.WifiConnected(ssid = m.groupValues[1].trim().takeIf { it.isNotBlank() && !it.equals("wifi", true) && !it.equals("wi-fi", true) })
                },
                Regex("""\bwhen\s+(?:wi-?fi|wifi)\s+(?:connects?|is\s+connected)\b""", RegexOption.IGNORE_CASE) to { Trigger.WifiConnected(null) },
                Regex("""\bwhen\s+(?:the\s+)?charger\s+(?:is\s+)?(?:connected|plugged\s+in)\b|\bwhen\s+charging\b|\bwhen\s+i\s+plug\s+in\b""", RegexOption.IGNORE_CASE) to { Trigger.ChargerConnected(true) },
                Regex("""\bwhen\s+charger\s+(?:disconnects?|unplugs?)\b""", RegexOption.IGNORE_CASE) to { Trigger.ChargerConnected(false) },
                Regex("""\bwhen\s+(?:a\s+)?headphones?\s+(?:connects?|are\s+connected|plug\s+in)\b""", RegexOption.IGNORE_CASE) to { Trigger.HeadphonesConnected(true) },
                Regex("""\bwhen\s+(?:a\s+)?bluetooth\s+(?:device\s+)?["']?(.+?)["']?\s+connects?\b""", RegexOption.IGNORE_CASE) to { m ->
                    Trigger.BluetoothDevice(
                        state = com.tdvorak.nothingmodes.engine.model.ConnState.CONNECTED,
                        deviceName = m.groupValues[1].trim().takeIf { it.isNotBlank() },
                    )
                },
                Regex("""\bwhen\s+(?:i\s+)?(?:open|launch|start)\s+([a-z0-9_.]+)\b""", RegexOption.IGNORE_CASE) to { m ->
                    val pkg = m.groupValues[1]
                    if (pkg.contains('.')) Trigger.AppOpened(pkg) else null
                },
                Regex("""\bwhen\s+(?:the\s+)?screen\s+(?:turns?|goes?)\s+(on|off)\b""", RegexOption.IGNORE_CASE) to { m ->
                    Trigger.ScreenStateTrigger(if (m.groupValues[1].equals("on", true)) ScreenState.ON else ScreenState.OFF)
                },
                Regex("""\bwhen\s+(?:the\s+)?(?:device|phone)\s+(?:is\s+)?(unlocked|locked)\b""", RegexOption.IGNORE_CASE) to { m ->
                    if (m.groupValues[1].equals("unlocked", true)) Trigger.DeviceUnlocked else Trigger.DeviceLocked
                },
                Regex("""\bwhen\s+(?:the\s+)?phone\s+boots?\b|\bon\s+boot\b""", RegexOption.IGNORE_CASE) to { Trigger.Boot },
                Regex("""\bwhen\s+(?:i\s+)?shake\s+(?:the\s+)?phone\b""", RegexOption.IGNORE_CASE) to { Trigger.Shake },
                Regex("""\bwhen\s+(?:a\s+)?notification\s+(?:arrives\s+)?from\s+([a-z0-9_.]+)\b""", RegexOption.IGNORE_CASE) to { m ->
                    Trigger.Notification(pkg = m.groupValues[1])
                },
            )
        for ((regex, factory) in eventPatterns) {
            val match = regex.find(text) ?: continue
            val trigger = factory(match)
            if (trigger == null) {
                warnings += "Use a package name for app triggers, e.g. com.spotify.music."
                return Trigger.Manual to text.removeRange(match.range).trim()
            }
            return trigger to text.removeRange(match.range).trim()
        }
        // No explicit trigger -> manual routine; strip leading punctuation.
        return Trigger.Manual to text.replace(Regex("""^(?:,|then|and)\s*""", RegexOption.IGNORE_CASE), "").trim()
    }

    private fun parseDays(raw: String): List<DayOfWeek>? {
        val lower = raw.trim().lowercase()
        if (lower.isEmpty() || lower.contains("daily") || lower.contains("every day") || lower.contains("every night")) return null
        val days = linkedSetOf<DayOfWeek>()
        if (lower.startsWith("weekday")) {
            days +=
                listOf(
                    DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY,
                )
            return days.toList()
        }
        if (lower.startsWith("weekend")) {
            return listOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
        }
        val names =
            mapOf(
                "monday" to DayOfWeek.MONDAY,
                "tuesday" to DayOfWeek.TUESDAY,
                "wednesday" to DayOfWeek.WEDNESDAY,
                "thursday" to DayOfWeek.THURSDAY,
                "friday" to DayOfWeek.FRIDAY,
                "saturday" to DayOfWeek.SATURDAY,
                "sunday" to DayOfWeek.SUNDAY,
            )
        Regex("""monday|tuesday|wednesday|thursday|friday|saturday|sunday""", RegexOption.IGNORE_CASE)
            .findAll(lower)
            .forEach { days += names.getValue(it.value.lowercase()) }
        return days.takeIf { it.isNotEmpty() }?.toList()
    }

    private fun parseAction(
        clause: String,
        volumeMax: (VolumeStream) -> Int,
    ): Action? {
        val lower = clause.trim().lowercase().trimEnd('.', '!')
        if (lower.isEmpty()) return null

        // Volume percentages map to each stream's real hardware steps.
        Regex("""^(?:set|change|put|turn)\s+(?:the\s+)?(media|music|alarm|ring|ringtone|notification|call)\s+volume\s+(?:to\s+)?(\d{1,3})\s*%?$""")
            .matchEntire(lower)?.let { m ->
                val stream =
                    when (m.groupValues[1]) {
                        "media", "music" -> VolumeStream.MEDIA
                        "alarm" -> VolumeStream.ALARM
                        "ring", "ringtone" -> VolumeStream.RING
                        else -> VolumeStream.NOTIFICATION
                    }
                val pct = m.groupValues[2].toInt().coerceIn(0, 100)
                val max = volumeMax(stream).coerceAtLeast(1)
                return Action.SetVolume(mapOf(stream to (pct * max / 100).coerceIn(0, max)))
            }
        Regex("""^(?:set|change|dim|turn)\s+(?:the\s+)?(?:screen\s+)?brightness\s+(?:to\s+)?(\d{1,3})\s*%?$""")
            .matchEntire(lower)?.let { m ->
                val pct = m.groupValues[1].toInt().coerceIn(0, 100)
                return Action.SetBrightness(level = (pct * 255 / 100).coerceIn(0, 255))
            }
        Regex("""^(?:turn|switch)\s+(on|off)\s+(do\s+not\s+disturb|dnd)$""").matchEntire(lower)?.let { m ->
            return Action.SetDnd(if (m.groupValues[1] == "on") DndMode.TOTAL else DndMode.OFF)
        }
        Regex("""^(?:enable|disable)\s+(do\s+not\s+disturb|dnd)$""").matchEntire(lower)?.let { m ->
            return Action.SetDnd(if (m.groupValues[1] == "enable") DndMode.TOTAL else DndMode.OFF)
        }
        Regex("""^(?:set\s+)?(do\s+not\s+disturb|dnd)\s+(?:to\s+)?(priority|total|silent|off)$""").matchEntire(lower)?.let { m ->
            return Action.SetDnd(
                when (m.groupValues[2]) {
                    "priority" -> DndMode.PRIORITY
                    "off" -> DndMode.OFF
                    else -> DndMode.TOTAL
                },
            )
        }
        Regex("""^(?:silence\s+(?:the\s+)?phone|silent\s+mode)$""").matchEntire(lower)?.let {
            return Action.SetRinger("SILENT")
        }
        Regex("""^(?:set\s+|switch\s+|put\s+)?(?:the\s+)?(?:phone\s+|ringer\s+)?(?:to\s+)?(silent|vibrate|normal)(?:\s+mode)?$""")
            .matchEntire(lower)?.let { m ->
                return Action.SetRinger(m.groupValues[1].uppercase())
            }
        Regex("""^(?:turn|switch)\s+(on|off)\s+(battery\s+saver|power\s+saving)$""").matchEntire(lower)?.let { m ->
            return Action.SetBatterySaver(m.groupValues[1] == "on")
        }
        Regex("""^(?:turn|switch)\s+(on|off)\s+(dark\s+mode|night\s+mode)$""").matchEntire(lower)?.let { m ->
            return Action.SetDarkMode(if (m.groupValues[1] == "on") NightMode.ON else NightMode.OFF)
        }
        Regex("""^(?:turn|switch)\s+(on|off)\s+(wi-?fi|bluetooth|mobile\s+data|data\s+saver|hotspot|nfc)$""").matchEntire(lower)?.let { m ->
            val on = m.groupValues[1] == "on"
            return when (m.groupValues[2]) {
                "wi-fi", "wifi" -> Action.SetWifi(on)
                "bluetooth" -> Action.SetBluetooth(on)
                "mobile data" -> Action.SetMobileData(on)
                "data saver" -> Action.SetDataSaver(on)
                "hotspot" -> Action.SetHotspot(on)
                else -> Action.SetNfc(on)
            }
        }
        Regex("""^(?:turn|switch)\s+(on|off)\s+(flashlight|torch)$""").matchEntire(lower)?.let { m ->
            return Action.SetFlashlight(m.groupValues[1] == "on")
        }
        Regex("""^(?:turn|switch)\s+(on|off)\s+auto[- ]?rotate$""").matchEntire(lower)?.let { m ->
            return Action.SetAutoRotate(m.groupValues[1] == "on")
        }
        Regex("""^(?:lock|lock\s+(?:the\s+)?(?:phone|screen|device))$""").matchEntire(lower)?.let {
            return Action.LockScreen()
        }
        Regex("""^vibrate(?:\s+for\s+(\d+)\s*(ms|milliseconds?|seconds?|secs?))?$""").matchEntire(lower)?.let { m ->
            val amount = m.groupValues[1].toIntOrNull() ?: 300
            val unit = m.groupValues[2]
            val ms = if (unit.startsWith("s")) amount * 1000 else amount
            return Action.Vibrate(ms.coerceIn(1, 5_000))
        }
        Regex("""^wait(?:\s+for)?\s+(\d+)\s*(seconds?|secs?|minutes?|mins?|hours?|hrs?)""").matchEntire(lower)?.let { m ->
            val amount = m.groupValues[1].toLong()
            val unit = m.groupValues[2].lowercase()
            val factor = if (unit.startsWith("h")) 3_600_000L else if (unit.startsWith("m")) 60_000L else 1_000L
            return Action.Wait((amount * factor).coerceIn(0, 300_000L))
        }
        Regex("""^(?:set\s+)?(?:screen\s+)?timeout\s+(?:to\s+)?(\d+)\s*(seconds?|secs?|minutes?|mins?)""").matchEntire(lower)?.let { m ->
            val amount = m.groupValues[1].toLong()
            val ms = if (m.groupValues[2].lowercase().startsWith("m")) amount * 60_000 else amount * 1_000
            return Action.SetScreenTimeout(ms.coerceIn(5_000L, Int.MAX_VALUE.toLong()).toInt())
        }
        Regex("""^(?:show|make)\s+play\s+(play\s+pause|pause|play)$""").matchEntire(lower)?.let { m ->
            return Action.MediaControl(MediaCommand.PLAY_PAUSE)
        }
        Regex("""^(?:play|pause|toggle)\s+(?:music|media|playback)?$""").matchEntire(lower)?.let {
            return Action.MediaControl(MediaCommand.PLAY_PAUSE)
        }
        Regex("""^(?:next|skip)\s+(?:track|song|music)?$""").matchEntire(lower)?.let {
            return Action.MediaControl(MediaCommand.NEXT)
        }
        Regex("""^(?:previous|prev)\s+(?:track|song|music)?$""").matchEntire(lower)?.let {
            return Action.MediaControl(MediaCommand.PREVIOUS)
        }
        Regex("""^stop\s+(?:music|media|playback)$""").matchEntire(lower)?.let {
            return Action.MediaControl(MediaCommand.STOP)
        }
        Regex("""^(?:show\s+)?(?:a\s+)?toast(?:\s+(?:saying|with|:))?\s+(.+)$""").matchEntire(clause.trim())?.let { m ->
            return Action.ShowToast(m.groupValues[1].trim())
        }
        Regex("""^(?:speak|say)(?:\s+out\s+loud)?\s+(.+)$""", RegexOption.IGNORE_CASE).matchEntire(clause.trim())?.let { m ->
            return Action.SpeakText(m.groupValues[1].trim())
        }
        Regex("""^(?:show|send|post)\s+(?:a\s+)?notification(?:\s+(?:saying|with\s+text|:))?\s+(.+)$""", RegexOption.IGNORE_CASE)
            .matchEntire(clause.trim())?.let { m ->
                return Action.ShowNotification(title = "Nothing Modes", text = m.groupValues[1].trim())
            }
        Regex("""^(?:launch|open|start)\s+(?:the\s+)?(?:app\s+)?([a-z0-9_.]+)$""", RegexOption.IGNORE_CASE).matchEntire(lower)?.let { m ->
            val pkg = m.groupValues[1]
            return if (pkg.contains('.')) Action.LaunchApp(listOf(pkg)) else null
        }
        Regex("""^set\s+variable\s+([a-z0-9_]+)\s+to\s+(.+)$""", RegexOption.IGNORE_CASE).matchEntire(clause.trim())?.let { m ->
            return Action.SetVariable(name = m.groupValues[1], value = m.groupValues[2].trim())
        }
        Regex("""^(?:open|visit)\s+((?:https?://)\S+)$""", RegexOption.IGNORE_CASE).matchEntire(clause.trim())?.let { m ->
            return Action.OpenUrl(m.groupValues[1].trim())
        }
        return null
    }
}
