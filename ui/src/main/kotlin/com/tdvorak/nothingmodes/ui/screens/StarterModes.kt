package com.tdvorak.nothingmodes.ui.screens

import android.content.Context
import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.strings.R as StringsR
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.AutomationStatus
import com.tdvorak.nothingmodes.engine.model.AutomationType
import com.tdvorak.nothingmodes.engine.model.CreatedBy
import com.tdvorak.nothingmodes.engine.model.DndMode
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.model.VolumeStream

/** A ready-made mode the app installs in one tap. */
data class StarterMode(
    val subtitle: String,
    val automation: Automation,
)

fun starterModes(
    tz: String,
    context: Context? = null,
): List<StarterMode> {
    fun s(res: Int, fallback: String): String = context?.getString(res) ?: fallback
    return listOf(
        StarterMode(
            subtitle = s(StringsR.string.starter_try_it_sub, "No extra permissions. Open the mode and tap Run. Shows a toast and a short vibration."),
            automation =
                Automation(
                    id = AutomationId("starter-try-it"),
                    name = s(StringsR.string.starter_try_it_name, "Try it now"),
                    type = AutomationType.ROUTINE,
                    createdBy = CreatedBy.IMPORT,
                    status = AutomationStatus.ARMED,
                    trigger = Trigger.Manual,
                    actions =
                        listOf(
                            Action.ShowToast(s(StringsR.string.starter_try_it_toast, "Nothing Modes is running")),
                            Action.Vibrate(durationMs = 200),
                        ),
                    icon = "check",
                    priority = 0,
                ),
        ),
        StarterMode(
            subtitle = s(StringsR.string.starter_quick_silence_sub, "No trigger - run it from the Quick Settings tile when you enter a meeting. Actions: DND Total, ringer volume 0."),
            automation =
                Automation(
                    id = AutomationId("starter-quick-silence"),
                    name = s(StringsR.string.starter_quick_silence_name, "Quick silence"),
                    type = AutomationType.ROUTINE,
                    createdBy = CreatedBy.IMPORT,
                    status = AutomationStatus.ARMED,
                    trigger = Trigger.Manual,
                    actions =
                        listOf(
                            Action.SetDnd(DndMode.TOTAL),
                            Action.SetVolume(mapOf(VolumeStream.RING to 0)),
                        ),
                    icon = "volume",
                ),
        ),
        StarterMode(
            subtitle = s(StringsR.string.starter_bedtime_sub, "Trigger: time every night. Actions: DND Total, brightness 20%, screen timeout 30 s."),
            automation =
                Automation(
                    id = AutomationId("starter-bedtime"),
                    name = s(StringsR.string.starter_bedtime_name, "Bedtime"),
                    type = AutomationType.ROUTINE,
                    createdBy = CreatedBy.IMPORT,
                    status = AutomationStatus.ARMED,
                    trigger = Trigger.Time(at = "23:00", tz = tz),
                    actions =
                        listOf(
                            Action.SetDnd(DndMode.TOTAL),
                            Action.SetBrightness(51),
                            Action.SetScreenTimeout(30_000),
                        ),
                    icon = "nights",
                ),
        ),
        StarterMode(
            // Installed disabled on purpose — an any-Wi-Fi trigger would fire
            // at home too. The user sets their network name, then enables it.
            subtitle = s(StringsR.string.starter_work_focus_sub, "Installs disabled - open it, set your work Wi-Fi name, then enable. Action: DND Priority."),
            automation =
                Automation(
                    id = AutomationId("starter-work-focus"),
                    name = s(StringsR.string.starter_work_focus_name, "Work focus"),
                    type = AutomationType.MODE,
                    createdBy = CreatedBy.IMPORT,
                    status = AutomationStatus.ARMED,
                    trigger = Trigger.WifiConnected(ssid = null),
                    actions = listOf(Action.SetDnd(DndMode.PRIORITY)),
                    enabled = false,
                    icon = "work",
                ),
        ),
        StarterMode(
            subtitle = s(StringsR.string.starter_battery_calm_sub, "When battery reaches 20%, lowers brightness and explains what changed. Installs disabled."),
            automation =
                Automation(
                    id = AutomationId("starter-battery-calm"),
                    name = s(StringsR.string.starter_battery_calm_name, "Battery Calm"),
                    type = AutomationType.ROUTINE,
                    createdBy = CreatedBy.IMPORT,
                    status = AutomationStatus.ARMED,
                    trigger = Trigger.BatteryLevel(level = 20),
                    actions =
                        listOf(
                            Action.SetBrightness(20),
                            Action.ShowNotification(
                                title = s(StringsR.string.starter_battery_calm_title, "Battery low"),
                                text = s(StringsR.string.starter_battery_calm_text, "Screen brightness was lowered to stretch the remaining charge."),
                            ),
                        ),
                    enabled = false,
                    quickAction = true,
                    icon = "battery",
                    iconBackground = "#1F2A14",
                ),
        ),
        StarterMode(
            subtitle = s(StringsR.string.starter_meeting_quiet_sub, "Silences interruptions during calendar events and restores the previous Do Not Disturb state afterward. Installs disabled."),
            automation =
                Automation(
                    id = AutomationId("starter-meeting-quiet"),
                    name = s(StringsR.string.starter_meeting_quiet_name, "Meeting Quiet"),
                    type = AutomationType.MODE,
                    createdBy = CreatedBy.IMPORT,
                    status = AutomationStatus.ARMED,
                    trigger = Trigger.CalendarEvent(),
                    actions = listOf(Action.SetDnd(DndMode.PRIORITY, restore = true)),
                    enabled = false,
                    quickAction = true,
                    icon = "event",
                    iconBackground = "#182338",
                ),
        ),
        StarterMode(
            subtitle = s(StringsR.string.starter_night_data_saver_sub, "Turns Data Saver on overnight and restores it in the morning. Needs Shizuku. Installs disabled."),
            automation =
                Automation(
                    id = AutomationId("starter-night-data-saver"),
                    name = s(StringsR.string.starter_night_data_saver_name, "Night Data Saver"),
                    type = AutomationType.MODE,
                    createdBy = CreatedBy.IMPORT,
                    status = AutomationStatus.ARMED,
                    trigger = Trigger.TimeWindow(startLocal = "00:30", endLocal = "05:30", tz = tz),
                    actions = listOf(Action.SetDataSaver(on = true, restore = true)),
                    enabled = false,
                    quickAction = true,
                    icon = "wifi",
                    iconBackground = "#101F2E",
                ),
        ),
    )
}
