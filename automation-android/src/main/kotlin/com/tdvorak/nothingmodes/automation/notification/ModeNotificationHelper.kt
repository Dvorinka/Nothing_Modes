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
import com.tdvorak.nothingmodes.automation.lifecycle.GeofenceGateReceiver
import com.tdvorak.nothingmodes.automation.scheduler.AutomationAlarmReceiver
import com.tdvorak.nothingmodes.data.prefs.NotificationPreferences
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.GateDirection
import com.tdvorak.nothingmodes.engine.model.NotifyRule
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.model.actionDescription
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
                .map { (action, _) -> actionDescription(action) }
        val skipped = results.count { it is ActionResult.Skipped }
        val failed = results.size - applied.size - skipped
        if (failed > 0) {
            postFailure(automation, results)
            return
        }
        val text =
            buildString {
                append("just ran")
                if (applied.isNotEmpty()) {
                    append(" — ")
                    append(applied.take(4).joinToString(" · "))
                    if (applied.size > 4) append(" +${applied.size - 4} more")
                }
                if (skipped > 0) {
                    append(if (applied.isEmpty()) " — $skipped skipped" else ", $skipped skipped")
                }
            }
        post(automation, "Mode ran", text)
    }

    /** Call when a windowed mode ends. */
    fun postOnEnd(
        automation: Automation,
        restoredSettingCount: Int = 0,
    ) {
        if (!canPost()) return
        if (!effectiveRules(automation).contains(NotifyRule.OnEnd)) return

        val text = if (restoredSettingCount > 0) "mode ended — $restoredSettingCount settings restored" else "mode ended"
        post(automation, "Mode ended", text)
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
        val side = if (trigger.gate == GateDirection.INSIDE) "inside" else "outside"
        val text =
            "End pending — waiting until you're $side the area. " +
                "Auto-retry in ${trigger.snoozeMinutes} min."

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
                .setLabel("Snooze minutes")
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
                .Builder(null, "Snooze…", snoozeIntent)
                .addRemoteInput(snoozeInput)
                .build()

        val notification =
            NotificationCompat
                .Builder(context, GATE_CHANNEL_ID)
                .setContentTitle("End pending · ${automation.name.ifBlank { "Untitled" }}")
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
                .addAction(0, "End now", endIntent)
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
        val text = "Mode ended but $names did not switch back. Tap to change it."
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
                .setContentTitle("Finish ending · ${automation.name.ifBlank { "Untitled" }}")
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setSmallIcon(R.drawable.ic_notification)
                .setLargeIcon(appIcon())
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setAutoCancel(true)
                .setContentIntent(settingsIntent(targets.first().second, 0))
        // One button per setting when there is more than one to fix.
        if (targets.size > 1) {
            targets.take(3).forEachIndexed { i, (name, action) ->
                builder.addAction(0, name, settingsIntent(action, i + 1))
            }
        }
        notificationManager.notify(restoreNotificationId(automation.id), builder.build())
    }

    /** Human name and settings screen for a snapshotted setting key. */
    private fun restoreTarget(key: String): Pair<String, String> =
        when (key) {
            "location_mode" -> "Location" to android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS
            "bluetooth_enabled" -> "Bluetooth" to android.provider.Settings.ACTION_BLUETOOTH_SETTINGS
            "wifi_enabled" -> "Wi-Fi" to android.provider.Settings.ACTION_WIFI_SETTINGS
            "mobile_data_enabled" -> "Mobile data" to android.provider.Settings.ACTION_DATA_ROAMING_SETTINGS
            "nfc_enabled" -> "NFC" to android.provider.Settings.ACTION_NFC_SETTINGS
            "hotspot_enabled" -> "Hotspot" to "android.settings.TETHER_SETTINGS"
            "airplane_mode_on" -> "Airplane mode" to android.provider.Settings.ACTION_AIRPLANE_MODE_SETTINGS
            "dnd_mode" -> "Do Not Disturb" to "android.settings.ZEN_MODE_SETTINGS"
            "auto_sync" -> "Auto-sync" to android.provider.Settings.ACTION_SYNC_SETTINGS
            "data_saver" -> "Data Saver" to android.provider.Settings.ACTION_DATA_USAGE_SETTINGS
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
        val text = "Conditions aren't met right now — run it anyway?"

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
                .setContentTitle("Run blocked · ${automation.name.ifBlank { "Untitled" }}")
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setSmallIcon(R.drawable.ic_notification)
                .setLargeIcon(appIcon())
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setAutoCancel(true)
                .setContentIntent(contentIntent)
                .addAction(0, "Run anyway", runIntent)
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
                .setLabel("minutes · blank = today")
                .build()
        val pauseAction =
            NotificationCompat.Action
                .Builder(
                    0,
                    "Pause runs",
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
                    if (ongoing) "Active · ${automation.name.ifBlank { "Untitled" }}" else "Quick controls · ${automation.name.ifBlank { "Untitled" }}",
                )
                .setSmallIcon(R.drawable.ic_notification)
                .setLargeIcon(appIcon())
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setContentIntent(contentIntent)
                .addAction(pauseAction)
                .addAction(
                    0,
                    "Stop",
                    actionIntent(
                        com.tdvorak.nothingmodes.automation.lifecycle.ModeControlsReceiver.ACTION_STOP,
                        2,
                    ),
                )

        if (ongoing) {
            // Chronometer counts up from activation — "how long has this been on".
            builder
                .setContentText("Tap for details, or control it right here")
                .setOngoing(true)
                .setWhen(System.currentTimeMillis())
                .setUsesChronometer(true)
                .addAction(
                    0,
                    "End now",
                    actionIntent(
                        com.tdvorak.nothingmodes.automation.lifecycle.ModeControlsReceiver.ACTION_END_NOW,
                        0,
                    ),
                )
        } else {
            builder
                .setContentText("Pause future runs or stop this automation from here")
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
                if (time.toLocalDate() != now.toLocalDate()) " tomorrow" else ""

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
                .setContentTitle("Paused · ${automation.name.ifBlank { "Untitled" }}")
                .setContentText("${formatRemaining(remaining)} left · automatic runs resume at $timeText")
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
                .addAction(0, "+5 min", extendIntent)
                .addAction(0, "-5 min", reduceIntent)
                .addAction(0, "Resume", resumeIntent)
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
        val text = "fires in $minutes min$summary"
        post(automation, "Mode fires soon", text)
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
                "Action failed"
            } else {
                reasons.take(2).joinToString(" · ") +
                    if (reasons.size > 2) " · +${reasons.size - 2} more" else ""
            }

        val text = "$detail — tap to open the mode"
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
                .setContentTitle("Couldn't run · ${automation.name.ifBlank { "Untitled" }}")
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
        return if (count == 0) "" else " — $count action${if (count > 1) "s" else ""}"
    }

    private fun post(
        automation: Automation,
        titlePrefix: String,
        text: String,
    ) {
        val title = "$titlePrefix · ${automation.name.ifBlank { "Untitled" }}"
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
            hours > 0 -> "${hours}h ${minutes}m"
            minutes > 0 -> "${minutes}m ${seconds}s"
            else -> "${seconds}s"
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
                    "Mode notifications",
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply { description = "Heads-ups for your modes" }
            val gateChannel =
                NotificationChannel(
                    GATE_CHANNEL_ID,
                    "Pending mode ends",
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply { description = "Mode ends waiting on your position or a tap to finish" }
            val controlsChannel =
                NotificationChannel(
                    CONTROLS_CHANNEL_ID,
                    "Mode controls",
                    NotificationManager.IMPORTANCE_LOW,
                ).apply { description = "Pause, end or stop active modes from the shade" }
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
