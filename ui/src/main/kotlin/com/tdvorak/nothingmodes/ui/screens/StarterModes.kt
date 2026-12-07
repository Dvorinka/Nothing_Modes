package com.tdvorak.nothingmodes.ui.screens

import com.tdvorak.nothingmodes.engine.model.Action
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

fun starterModes(tz: String): List<StarterMode> =
    listOf(
        StarterMode(
            subtitle = "No extra permissions. Open the mode and tap Run. Shows a toast and a short vibration.",
            automation =
                Automation(
                    id = AutomationId("starter-try-it"),
                    name = "Try it now",
                    type = AutomationType.ROUTINE,
                    createdBy = CreatedBy.IMPORT,
                    status = AutomationStatus.ARMED,
                    trigger = Trigger.Manual,
                    actions =
                        listOf(
                            Action.ShowToast("Nothing Modes is running"),
                            Action.Vibrate(durationMs = 200),
                        ),
                    icon = "check",
                    priority = 0,
                ),
        ),
        StarterMode(
            subtitle = "No trigger — run it from the Quick Settings tile when you enter a meeting. Actions: DND Total, ringer volume 0.",
            automation =
                Automation(
                    id = AutomationId("starter-quick-silence"),
                    name = "Quick silence",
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
            subtitle = "Trigger: time every night. Actions: DND Total, brightness 20%, screen timeout 30 s.",
            automation =
                Automation(
                    id = AutomationId("starter-bedtime"),
                    name = "Bedtime",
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
            subtitle = "Installs disabled — open it, set your work Wi-Fi name, then enable. Action: DND Priority.",
            automation =
                Automation(
                    id = AutomationId("starter-work-focus"),
                    name = "Work focus",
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
            subtitle = "When battery reaches 20%, lowers brightness and explains what changed. Installs disabled.",
            automation =
                Automation(
                    id = AutomationId("starter-battery-calm"),
                    name = "Battery Calm",
                    type = AutomationType.ROUTINE,
                    createdBy = CreatedBy.IMPORT,
                    status = AutomationStatus.ARMED,
                    trigger = Trigger.BatteryLevel(level = 20),
                    actions =
                        listOf(
                            Action.SetBrightness(20),
                            Action.ShowNotification(
                                title = "Battery low",
                                text = "Screen brightness was lowered to stretch the remaining charge.",
                            ),
                        ),
                    enabled = false,
                    quickAction = true,
                    icon = "battery",
                    iconBackground = "#1F2A14",
                ),
        ),
        StarterMode(
            subtitle = "Silences interruptions during calendar events and restores the previous Do Not Disturb state afterward. Installs disabled.",
            automation =
                Automation(
                    id = AutomationId("starter-meeting-quiet"),
                    name = "Meeting Quiet",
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
            subtitle = "Turns Data Saver on overnight and restores it in the morning. Needs Shizuku. Installs disabled.",
            automation =
                Automation(
                    id = AutomationId("starter-night-data-saver"),
                    name = "Night Data Saver",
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
