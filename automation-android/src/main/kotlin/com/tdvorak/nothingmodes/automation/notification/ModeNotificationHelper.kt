package com.tdvorak.nothingmodes.automation.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import com.tdvorak.nothingmodes.automation.R
import com.tdvorak.nothingmodes.capabilities.localizedActionDescription
import com.tdvorak.nothingmodes.strings.R as StringsR
import com.tdvorak.nothingmodes.automation.lifecycle.GeofenceGateReceiver
import com.tdvorak.nothingmodes.automation.scheduler.AutomationAlarmReceiver
import com.tdvorak.nothingmodes.data.prefs.NotificationPreferences
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.GateDirection
import com.tdvorak.nothingmodes.engine.model.NotifyRule
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.model.actionDescription
import com.tdvorak.nothingmodes.engine.model.isUsbDeskMode
import com.tdvorak.nothingmodes.engine.runtime.ActionResult
import com.tdvorak.nothingmodes.engine.runtime.failureLabel

/**
 * Posts per-mode notifications: quiet quick controls by default, optional
 * heads-ups only when a mode (or the global default) opts in.
 * Explicit per-mode rules win over the global default.
 */
class ModeNotificationHelper(
    context: Context,
) {
    private val context = context.applicationContext
    private val notificationManager = context.getSystemService(NotificationManager::class.java)
    private val prefs = NotificationPreferences(context)

    init {
        createChannel()
    }

    /** Rules that apply for this automation. */
    fun effectiveRules(automation: Automation): List<NotifyRule> = if (automation.notifyRules.isNotEmpty()) automation.notifyRules else prefs.getDefaultRules()

    /** Call after a mode fires and its actions have run.
     *  [force] skips the NotifyRule check — manual runs always confirm. */
    fun postOnTrigger(
        automation: Automation,
        results: List<ActionResult>,
        force: Boolean = false,
    ) {
        if (!canPost()) return
        if (!force && !effectiveRules(automation).contains(NotifyRule.OnTrigger)) return

        val zipped = automation.actions.zip(results)
        val applied =
            zipped
                .filter { (_, result) ->
                    result is ActionResult.Success ||
                        result is ActionResult.NeedsUserAction ||
                        result is ActionResult.DeferredUntilUnlock
                }
                .map { (action, _) -> localizedActionDescription(context, action) }
        val skipped = results.count { it is ActionResult.Skipped }
        val failed = results.size - applied.size - skipped
        if (failed > 0) {
            postFailure(automation, results)
            return
        }
        val text =
            buildString {
                append(context.getString(StringsR.string.notif_just_ran))
                if (applied.isNotEmpty()) {
                    append(" - ")
                    append(applied.take(4).joinToString(" · "))
                    if (applied.size > 4) append(context.getString(StringsR.string.notif_more_n, applied.size - 4))
                }
                if (skipped > 0) {
                    append(if (applied.isEmpty()) " - " else ", ")
                    append(context.getString(StringsR.string.notif_skipped_n, skipped))
                }
            }
        post(automation, context.getString(StringsR.string.notif_title_mode_ran), text)
    }

    /** Call when a windowed mode ends. */
    fun postOnEnd(
        automation: Automation,
        restoredSettingCount: Int = 0,
    ) {
        if (!canPost()) return
        if (!effectiveRules(automation).contains(NotifyRule.OnEnd)) return

        val text =
            if (restoredSettingCount > 0) {
                context.getString(StringsR.string.notif_mode_ended_restored, restoredSettingCount)
            } else {
                context.getString(StringsR.string.notif_mode_ended)
            }
        post(automation, context.getString(StringsR.string.notif_title_mode_ended), text)
    }

    /**
     * A gated geofence end is waiting on position. This one bypasses
     * NotifyRules — it asks for a decision (end now / snooze), it isn't a
     * fire report. RemoteInput gives the user a custom snooze inline.
     */
    fun postGateDeferred(
        automation: Automation,
        trigger: Trigger.Geofence,
    ) {
        if (!canPost(GATE_CHANNEL_ID)) return
        val side =
            context.getString(
                if (trigger.gate == GateDirection.INSIDE) StringsR.string.notif_side_inside else StringsR.string.notif_side_outside,
            )
        val text = context.getString(StringsR.string.notif_gate_pending, side, trigger.snoozeMinutes)

        val launch =
            context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtra(EXTRA_AUTOMATION_ID, automation.id.value)
            }
        val contentIntent =
            launch?.let {
                PendingIntent.getActivity(
                    context,
                    automation.id.value.hashCode(),
                    it,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
            }

        val endIntent =
            PendingIntent.getBroadcast(
                context,
                gateRequestCode(automation.id),
                Intent(context, GeofenceGateReceiver::class.java).apply {
                    action = GeofenceGateReceiver.ACTION_GATE_END
                    putExtra(AutomationAlarmReceiver.EXTRA_AUTOMATION_ID, automation.id.value)
                },
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )

        // RemoteInput writes the reply into the intent — needs MUTABLE.
        val snoozeInput =
            RemoteInput.Builder(GeofenceGateReceiver.KEY_SNOOZE_MINUTES)
                .setLabel(context.getString(StringsR.string.notif_snooze_label))
                .build()
        val snoozeIntent =
            PendingIntent.getBroadcast(
                context,
                gateRequestCode(automation.id) + 1,
                Intent(context, GeofenceGateReceiver::class.java).apply {
                    action = GeofenceGateReceiver.ACTION_GATE_SNOOZE
                    putExtra(AutomationAlarmReceiver.EXTRA_AUTOMATION_ID, automation.id.value)
                },
                PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        val snoozeAction =
            NotificationCompat.Action
                .Builder(null, context.getString(StringsR.string.notif_action_snooze), snoozeIntent)
                .addRemoteInput(snoozeInput)
                .build()

        val notification =
            NotificationCompat
                .Builder(context, GATE_CHANNEL_ID)
                .setContentTitle(context.getString(StringsR.string.notif_gate_title, automation.name.ifBlank { context.getString(StringsR.string.notif_untitled) }))
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setSmallIcon(R.drawable.ic_notification)
                .setLargeIcon(appIcon())
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                // Ongoing: the pending end survives swipes; only the actions
                // or a real mode end dismiss it.
                .setOngoing(true)
                .setContentIntent(contentIntent)
                .addAction(0, context.getString(StringsR.string.notif_action_end_now), endIntent)
                .addAction(snoozeAction)
                .build()

        notificationManager.notify(gateNotificationId(automation.id), notification)
    }

    /**
     * A mode ended but some settings did not go back (read-back mismatch).
     * Android blocks silent Location/Bluetooth toggles for normal apps and
     * drops settings panels opened from the background, so the user gets a
     * one-tap way to finish the revert. Bypasses NotifyRules like the gate:
     * it asks for an action, it isn't a fire report.
     */
    fun postRestoreNeeded(
        automation: Automation,
        keys: Set<String>,
    ) {
        if (keys.isEmpty() || !canPost(GATE_CHANNEL_ID)) return
        val targets = keys.sorted().map { restoreTarget(it) }
        val names = targets.joinToString(", ") { it.first }
        val text = context.getString(StringsR.string.notif_restore_text, names)
        fun settingsIntent(
            action: String,
            index: Int,
        ): PendingIntent =
            PendingIntent.getActivity(
                context,
                restoreRequestCode(automation.id) + index,
                Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        val builder =
            NotificationCompat
                .Builder(context, GATE_CHANNEL_ID)
                .setContentTitle(context.getString(StringsR.string.notif_restore_title, automation.name.ifBlank { context.getString(StringsR.string.notif_untitled) }))
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setSmallIcon(R.drawable.ic_notification)
                .setLargeIcon(appIcon())
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setAutoCancel(true)
                .setContentIntent(settingsIntent(targets.first().second, 0))
        // One button per setting when there is more than one to fix.
        if (automation.isUsbDeskMode) {
            builder.addAction(
                0,
                context.getString(StringsR.string.usb_desk_restore),
                controlActionIntent(
                    automation,
                    com.tdvorak.nothingmodes.automation.lifecycle.ModeControlsReceiver.ACTION_END_NOW,
                    restoreRequestCode(automation.id),
                ),
            )
        } else if (targets.size > 1) {
            targets.take(3).forEachIndexed { i, (name, action) ->
                builder.addAction(0, name, settingsIntent(action, i + 1))
            }
        }
        notificationManager.notify(restoreNotificationId(automation.id), builder.build())
    }

    fun cancelRestoreNeeded(id: AutomationId) {
        notificationManager.cancel(restoreNotificationId(id))
    }

    /** Human name and settings screen for a snapshotted setting key. */
    private fun restoreTarget(key: String): Pair<String, String> =
        when (key) {
            "screen_brightness" -> context.getString(StringsR.string.act_label_brightness) to android.provider.Settings.ACTION_DISPLAY_SETTINGS
            "screen_brightness_mode" -> context.getString(StringsR.string.act_label_auto_brightness) to android.provider.Settings.ACTION_DISPLAY_SETTINGS
            "reduce_bright_colors_activated" -> context.getString(StringsR.string.act_label_extra_dim) to android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS
            "ultra_dim" -> context.getString(StringsR.string.act_label_ultra_dim) to android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS
            "location_mode" -> context.getString(StringsR.string.notif_restore_location) to android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS
            "bluetooth_enabled" -> context.getString(StringsR.string.notif_restore_bluetooth) to android.provider.Settings.ACTION_BLUETOOTH_SETTINGS
            "wifi_enabled" -> context.getString(StringsR.string.notif_restore_wifi) to android.provider.Settings.ACTION_WIFI_SETTINGS
            "mobile_data_enabled" -> context.getString(StringsR.string.notif_restore_mobile_data) to android.provider.Settings.ACTION_DATA_ROAMING_SETTINGS
            "nfc_enabled" -> context.getString(StringsR.string.notif_restore_nfc) to android.provider.Settings.ACTION_NFC_SETTINGS
            "hotspot_enabled" -> context.getString(StringsR.string.notif_restore_hotspot) to "android.settings.TETHER_SETTINGS"
            "airplane_mode_on" -> context.getString(StringsR.string.notif_restore_airplane) to android.provider.Settings.ACTION_AIRPLANE_MODE_SETTINGS
            "dnd_mode" -> context.getString(StringsR.string.notif_restore_dnd) to "android.settings.ZEN_MODE_SETTINGS"
            "auto_sync" -> context.getString(StringsR.string.notif_restore_auto_sync) to android.provider.Settings.ACTION_SYNC_SETTINGS
            "data_saver" -> context.getString(StringsR.string.notif_restore_data_saver) to android.provider.Settings.ACTION_DATA_USAGE_SETTINGS
            else ->
                key.replace('_', ' ').replaceFirstChar { it.uppercase() } to
                    android.provider.Settings.ACTION_SETTINGS
        }

    fun cancelGate(automationId: AutomationId) {
        notificationManager.cancel(gateNotificationId(automationId))
    }

    /**
     * A manual run hit the ONLY-IF gate. Bypasses NotifyRules — it asks for a
     * decision (run anyway / dismiss), it isn't a fire report.
     */
    fun postRunBlocked(automation: Automation) {
        if (!canPost()) return
        val text = context.getString(StringsR.string.notif_run_blocked_text)

        val launch =
            context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtra(EXTRA_AUTOMATION_ID, automation.id.value)
            }
        val contentIntent =
            launch?.let {
                PendingIntent.getActivity(
                    context,
                    automation.id.value.hashCode(),
                    it,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
            }

        val runIntent =
            PendingIntent.getBroadcast(
                context,
                runRequestCode(automation.id),
                Intent(context, com.tdvorak.nothingmodes.automation.lifecycle.RunConfirmReceiver::class.java).apply {
                    action = com.tdvorak.nothingmodes.automation.lifecycle.RunConfirmReceiver.ACTION_RUN_ANYWAY
                    putExtra(
                        com.tdvorak.nothingmodes.automation.lifecycle.AutomationService.EXTRA_MANUAL_ID,
                        automation.id.value,
                    )
                },
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )

        val notification =
            NotificationCompat
                .Builder(context, CHANNEL_ID)
                .setContentTitle(context.getString(StringsR.string.notif_run_blocked_title, automation.name.ifBlank { context.getString(StringsR.string.notif_untitled) }))
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setSmallIcon(R.drawable.ic_notification)
                .setLargeIcon(appIcon())
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setAutoCancel(true)
                .setContentIntent(contentIntent)
                .addAction(0, context.getString(StringsR.string.notif_action_run_anyway), runIntent)
                .build()

        notificationManager.notify(runNotificationId(automation.id), notification)
    }

    /**
     * Ongoing quick-controls surface for an active mode (or a fire-and-forget
     * controls card for a routine): END NOW tears the mode down, PAUSE RUNS
     * suppresses future automatic fires for the entered time (blank = today),
     * STOP disables the automation.
     * Bypasses the silent-channel check only in spirit — it IS a NotifyRule,
     * so the user asked for it explicitly.
     */
    fun postControls(
        automation: Automation,
        ongoing: Boolean,
    ) {
        if (!canPost(CONTROLS_CHANNEL_ID)) return

        val launch =
            context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtra(EXTRA_AUTOMATION_ID, automation.id.value)
            }
        val contentIntent =
            launch?.let {
                PendingIntent.getActivity(
                    context,
                    automation.id.value.hashCode(),
                    it,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
            }

        fun actionIntent(
            action: String,
            offset: Int,
            mutable: Boolean = false,
        ): PendingIntent =
            controlActionIntent(
                automation,
                action,
                controlsRequestCode(automation.id) + offset,
                mutable,
            )

        // Inline minutes input — blank means "rest of today", a number pauses
        // for that many minutes. RemoteInput actions require a mutable PI.
        val pauseInput =
            RemoteInput
                .Builder(com.tdvorak.nothingmodes.automation.lifecycle.ModeControlsReceiver.KEY_PAUSE_MINUTES)
                .setLabel(context.getString(StringsR.string.notif_pause_input_label))
                .build()
        val pauseAction =
            NotificationCompat.Action
                .Builder(
                    0,
                    context.getString(StringsR.string.notif_action_pause_runs),
                    actionIntent(
                        com.tdvorak.nothingmodes.automation.lifecycle.ModeControlsReceiver.ACTION_PAUSE,
                        1,
                        mutable = true,
                    ),
                ).addRemoteInput(pauseInput)
                .build()

        val builder =
            NotificationCompat
                .Builder(context, CONTROLS_CHANNEL_ID)
                .setContentTitle(
                    if (ongoing) {
                        context.getString(StringsR.string.notif_title_active, automation.name.ifBlank { context.getString(StringsR.string.notif_untitled) })
                    } else {
                        context.getString(StringsR.string.notif_title_quick_controls, automation.name.ifBlank { context.getString(StringsR.string.notif_untitled) })
                    },
                )
                .setSmallIcon(R.drawable.ic_notification)
                .setLargeIcon(appIcon())
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setContentIntent(contentIntent)
                .addAction(
                    0,
                    context.getString(StringsR.string.cfg_policy_stop),
                    actionIntent(
                        com.tdvorak.nothingmodes.automation.lifecycle.ModeControlsReceiver.ACTION_STOP,
                        2,
                    ),
                )

        if (automation.isUsbDeskMode) {
            builder.addAction(
                0,
                context.getString(StringsR.string.usb_desk_restore),
                actionIntent(com.tdvorak.nothingmodes.automation.lifecycle.ModeControlsReceiver.ACTION_END_NOW, 0),
            )
        } else {
            builder.addAction(pauseAction)
        }

        if (ongoing) {
            // Chronometer counts up from activation — "how long has this been on".
            builder
                .setContentText(context.getString(StringsR.string.notif_controls_active_text))
                .setOngoing(true)
                .setWhen(System.currentTimeMillis())
                .setUsesChronometer(true)
            if (!automation.isUsbDeskMode) builder.addAction(
                    0,
                    context.getString(StringsR.string.notif_action_end_now),
                    actionIntent(
                        com.tdvorak.nothingmodes.automation.lifecycle.ModeControlsReceiver.ACTION_END_NOW,
                        0,
                    ),
                )
        } else {
            builder
                .setContentText(context.getString(StringsR.string.notif_controls_other_text))
                .setAutoCancel(true)
        }

        notificationManager.notify(controlsNotificationId(automation.id), builder.build())
    }

    fun cancelControls(automationId: AutomationId) {
        notificationManager.cancel(controlsNotificationId(automationId))
    }

    /**
     * Ongoing control card after a pause — live countdown, add/remove time,
     * and a Resume escape hatch. The system expires it with the pause itself.
     */
    fun postPaused(
        automation: Automation,
        untilMillis: Long,
    ) {
        if (!canPost(CONTROLS_CHANNEL_ID)) return

        val time =
            java.time.ZonedDateTime
                .ofInstant(java.time.Instant.ofEpochMilli(untilMillis), java.time.ZoneId.systemDefault())
        val now = java.time.ZonedDateTime.now()
        val timeText =
            java.time.format.DateTimeFormatter.ofPattern("HH:mm").format(time) +
                if (time.toLocalDate() != now.toLocalDate()) context.getString(StringsR.string.notif_tomorrow) else ""

        val launch =
            context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtra(EXTRA_AUTOMATION_ID, automation.id.value)
            }
        val contentIntent =
            launch?.let {
                PendingIntent.getActivity(
                    context,
                    pausedRequestCode(automation.id),
                    it,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
            }

        val extendIntent =
            controlActionIntent(
                automation,
                com.tdvorak.nothingmodes.automation.lifecycle.ModeControlsReceiver.ACTION_PAUSE_EXTEND,
                pausedRequestCode(automation.id) + 1,
            )
        val reduceIntent =
            controlActionIntent(
                automation,
                com.tdvorak.nothingmodes.automation.lifecycle.ModeControlsReceiver.ACTION_PAUSE_REDUCE,
                pausedRequestCode(automation.id) + 2,
            )
        val resumeIntent =
            controlActionIntent(
                automation,
                com.tdvorak.nothingmodes.automation.lifecycle.ModeControlsReceiver.ACTION_RESUME,
                pausedRequestCode(automation.id) + 3,
            )
        val remaining = (untilMillis - System.currentTimeMillis()).coerceAtLeast(0L)

        val notification =
            NotificationCompat
                .Builder(context, CONTROLS_CHANNEL_ID)
                .setContentTitle(context.getString(StringsR.string.notif_title_paused, automation.name.ifBlank { context.getString(StringsR.string.notif_untitled) }))
                .setContentText(context.getString(StringsR.string.notif_paused_text, formatRemaining(remaining), timeText))
                .setSmallIcon(R.drawable.ic_notification)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setOngoing(true)
                .setWhen(untilMillis)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setTimeoutAfter(remaining)
                .setContentIntent(contentIntent)
                .addAction(0, context.getString(StringsR.string.notif_action_plus5), extendIntent)
                .addAction(0, context.getString(StringsR.string.notif_action_minus5), reduceIntent)
                .addAction(0, context.getString(StringsR.string.notif_action_resume), resumeIntent)
                .build()

        notificationManager.notify(pausedNotificationId(automation.id), notification)
    }

    fun cancelPaused(automationId: AutomationId) {
        notificationManager.cancel(pausedNotificationId(automationId))
    }

    /** Call for a BEFORE rule. */
    fun postBefore(
        automation: Automation,
        minutes: Int,
    ) {
        if (!canPost()) return
        val hasBefore = effectiveRules(automation).any { it is NotifyRule.Before && it.minutes == minutes }
        if (!hasBefore) return

        val summary = actionSummary(automation)
        val text = context.getString(StringsR.string.notif_before_text, minutes, summary)
        post(automation, context.getString(StringsR.string.notif_title_fires_soon), text)
    }

    /** High-priority heads-up naming the concrete reason(s) an action failed. */
    private fun postFailure(
        automation: Automation,
        results: List<ActionResult>,
    ) {
        val reasons =
            automation.actions
                .zip(results)
                .mapNotNull { (a, r) -> r.failureLabel(a) }
                .distinct()

        val detail =
            if (reasons.isEmpty()) {
                context.getString(StringsR.string.notif_action_failed)
            } else {
                reasons.take(2).joinToString(" · ") +
                    if (reasons.size > 2) " · " + context.getString(StringsR.string.notif_more_n, reasons.size - 2) else ""
            }

        val text = context.getString(StringsR.string.notif_failure_text, detail)
        val launch =
            context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtra(EXTRA_AUTOMATION_ID, automation.id.value)
            }
        val contentIntent =
            launch?.let {
                PendingIntent.getActivity(
                    context,
                    (automation.id.value.hashCode() and 0x7FFFFFFF),
                    it,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
            }

        val notification =
            NotificationCompat
                .Builder(context, CHANNEL_ID)
                .setContentTitle(context.getString(StringsR.string.notif_title_couldnt_run, automation.name.ifBlank { context.getString(StringsR.string.notif_untitled) }))
                .setContentText(text)
                .setSmallIcon(R.drawable.ic_notification)
                .setLargeIcon(appIcon())
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_ERROR)
                .setAutoCancel(true)
                .setContentIntent(contentIntent)
                .build()

        notificationManager.notify(notificationId(automation) + 1, notification)
    }

    private fun actionSummary(automation: Automation): String {
        val count = automation.actions.size
        return if (count == 0) {
            ""
        } else {
            " - " + context.resources.getQuantityString(StringsR.plurals.notif_action_count, count, count)
        }
    }

    private fun post(
        automation: Automation,
        titlePrefix: String,
        text: String,
    ) {
        val title = context.getString(StringsR.string.notif_title_join, titlePrefix, automation.name.ifBlank { context.getString(StringsR.string.notif_untitled) })
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
        val contentIntent =
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                PendingIntent.getActivity(
                    context,
                    automation.id.value.hashCode(),
                    launch,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
            } else {
                null
            }

        val notification =
            NotificationCompat
                .Builder(context, CHANNEL_ID)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setSmallIcon(R.drawable.ic_notification)
                .setLargeIcon(appIcon())
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(contentIntent)
                .build()

        notificationManager.notify(notificationId(automation), notification)
    }

    private fun appIcon(): Bitmap? {
        val id = context.resources.getIdentifier("ic_launcher", "mipmap", context.packageName)
        if (id == 0) return null
        return runCatching { BitmapFactory.decodeResource(context.resources, id) }.getOrNull()
    }

    private fun controlActionIntent(
        automation: Automation,
        action: String,
        requestCode: Int,
        mutable: Boolean = false,
    ): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            requestCode,
            Intent(context, com.tdvorak.nothingmodes.automation.lifecycle.ModeControlsReceiver::class.java).apply {
                this.action = action
                putExtra(
                    com.tdvorak.nothingmodes.automation.lifecycle.AutomationService.EXTRA_MANUAL_ID,
                    automation.id.value,
                )
            },
            (if (mutable) PendingIntent.FLAG_MUTABLE else PendingIntent.FLAG_IMMUTABLE) or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    private fun formatRemaining(ms: Long): String {
        val totalSeconds = ((ms + 999L) / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3_600L
        val minutes = (totalSeconds % 3_600L) / 60L
        val seconds = totalSeconds % 60L
        return when {
            hours > 0 -> context.getString(StringsR.string.notif_time_hm, hours, minutes)
            minutes > 0 -> context.getString(StringsR.string.notif_time_ms, minutes, seconds)
            else -> context.getString(StringsR.string.notif_time_s, seconds)
        }
    }

    private fun notificationId(automation: Automation): Int {
        // Keep different IDs for the same mode by hashing the name, stable enough.
        return (automation.id.value.hashCode() and 0x7FFFFFFF) + 2000
    }

    private fun canPost(channelId: String = CHANNEL_ID): Boolean {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = notificationManager.getNotificationChannel(channelId) ?: return true
            return channel.importance != NotificationManager.IMPORTANCE_NONE
        }
        return true
    }

    private fun gateNotificationId(id: AutomationId): Int =
        (id.value.hashCode() and 0x7FFFFFFF) + 3000

    private fun gateRequestCode(id: AutomationId): Int =
        (id.value.hashCode() and 0x7FFFFFFF) xor 0x6A7E

    private fun restoreNotificationId(id: AutomationId): Int =
        (id.value.hashCode() and 0x7FFFFFFF) + 6000

    private fun restoreRequestCode(id: AutomationId): Int =
        (id.value.hashCode() and 0x7FFFFFFF) xor 0x7E57

    private fun runNotificationId(id: AutomationId): Int =
        (id.value.hashCode() and 0x7FFFFFFF) + 4000

    private fun runRequestCode(id: AutomationId): Int =
        (id.value.hashCode() and 0x7FFFFFFF) xor 0x51DE

    private fun controlsNotificationId(id: AutomationId): Int =
        (id.value.hashCode() and 0x7FFFFFFF) + 5000

    private fun controlsRequestCode(id: AutomationId): Int =
        (id.value.hashCode() and 0x7FFFFFFF) xor 0x2C70

    private fun pausedNotificationId(id: AutomationId): Int = controlsNotificationId(id) + 1

    // Request-code offsets live apart from the controls actions (0/1/2):
    // the paused card uses +16 content, +17/+18/+19 actions.
    private fun pausedRequestCode(id: AutomationId): Int = controlsRequestCode(id) + 16

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel =
                NotificationChannel(
                    CHANNEL_ID,
                    context.getString(StringsR.string.notif_channel_modes),
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply { description = context.getString(StringsR.string.notif_channel_modes_desc) }
            val gateChannel =
                NotificationChannel(
                    GATE_CHANNEL_ID,
                    context.getString(StringsR.string.notif_channel_gate),
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply { description = context.getString(StringsR.string.notif_channel_gate_desc) }
            val controlsChannel =
                NotificationChannel(
                    CONTROLS_CHANNEL_ID,
                    context.getString(StringsR.string.notif_channel_controls),
                    NotificationManager.IMPORTANCE_LOW,
                ).apply { description = context.getString(StringsR.string.notif_channel_controls_desc) }
            notificationManager.createNotificationChannel(channel)
            notificationManager.createNotificationChannel(gateChannel)
            notificationManager.createNotificationChannel(controlsChannel)
        }
    }

    companion object {
        const val CHANNEL_ID = "mode_notifications"
        const val GATE_CHANNEL_ID = "mode_end_gate"
        const val CONTROLS_CHANNEL_ID = "mode_controls"
        const val EXTRA_AUTOMATION_ID = "com.tdvorak.nothingmodes.OPEN_AUTOMATION_ID"
    }
}
