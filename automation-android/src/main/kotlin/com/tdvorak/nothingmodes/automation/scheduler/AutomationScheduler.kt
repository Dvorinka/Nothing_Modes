package com.tdvorak.nothingmodes.automation.scheduler

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.util.Log
import com.tdvorak.nothingmodes.automation.lifecycle.GeofenceMonitor
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.AutomationStatus
import com.tdvorak.nothingmodes.engine.model.Condition
import com.tdvorak.nothingmodes.engine.model.GeofenceEndMode
import com.tdvorak.nothingmodes.engine.model.NotifyRule
import com.tdvorak.nothingmodes.engine.model.Transition
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.model.TriggerLimits
import com.tdvorak.nothingmodes.engine.model.allTriggers
import com.tdvorak.nothingmodes.engine.runtime.SolarCalculator
import com.tdvorak.nothingmodes.engine.model.inverse
import com.tdvorak.nothingmodes.engine.runtime.CronSchedule
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Schedules time-based automations via AlarmManager and geofence-based automations via GeofencingClient.
 * Uses setExactAndAllowWhileIdle for exact alarms (Android 12+ SCHEDULE_EXACT_ALARM).
 * Not setAlarmClock: that API publishes each routine as the system's "next
 * alarm" in the status bar/QS — routines aren't user-visible clock alarms.
 * Uses setAndAllowWhileIdle for Doze compatibility on inexact triggers.
 * Geofence triggers are registered with Google Play Services Location API.
 */
class AutomationScheduler(
    private val context: Context,
) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)
    private val geofenceMonitor = GeofenceMonitor(context)
    private val registeredGeofences = mutableSetOf<String>()

    // Tracks scheduled BEFORE lead times per automation so cancel() can remove them.
    // ponytail: in-memory only; re-populated on each reschedule/boot.
    private val scheduledBefore = mutableMapOf<String, Set<Int>>()

    /** Schedule all triggers for an automation. */
    fun schedule(automation: Automation) {
        // ponytail: UI endTrigger options are broadcast/monitor-driven (AlarmDismissed, DeviceLocked, ScreenOff, Charger); schedule Time/Solar/Geofence endTriggers here when exposed.
        automation.allTriggers.forEachIndexed { index, trigger ->
            when (trigger) {
                is Trigger.Interval -> Unit // PersistentMonitorService owns elapsed-time deadlines.
                is Trigger.Time -> scheduleTime(automation, trigger, index)
                is Trigger.Solar -> scheduleSolar(automation, trigger, index)
                is Trigger.TimeWindow -> scheduleWindow(automation, trigger, index)
                is Trigger.Geofence -> scheduleGeofence(automation, trigger, index)
                else -> Unit
            }
        }
    }

    /** Cancel all alarms and geofences for an automation. */
    fun cancel(automationId: AutomationId) {
        for (index in 0 until TriggerLimits.MAX_TOTAL) {
            alarmManager.cancel(timePendingIntent(automationId, isStart = true, triggerIndex = index))
            alarmManager.cancel(timePendingIntent(automationId, isStart = false, triggerIndex = index))
            alarmManager.cancel(windowPendingIntent(automationId, isStart = true, triggerIndex = index))
            alarmManager.cancel(windowPendingIntent(automationId, isStart = false, triggerIndex = index))
            for (conditionIndex in 0 until MAX_GEOFENCE_CHECKS) {
                alarmManager.cancel(windowCheckPendingIntent(automationId, conditionIndex, index))
            }
            geofenceMonitor.removeGeofence(geofenceRegistrationId(automationId.value, index))
            registeredGeofences.remove(geofenceRegistrationId(automationId.value, index))
        }
        scheduledBefore[automationId.value]?.forEach { minutes ->
            alarmManager.cancel(beforePendingIntent(automationId, minutes))
        }
        scheduledBefore.remove(automationId.value)
        cancelGeofenceRecheck(automationId)
        alarmManager.cancel(solarRetryPendingIntent(automationId))
        // Always attempt removal — the registeredGeofences set is lost on
        // process death but the OS-side geofence registration persists.
        geofenceMonitor.removeGeofence(automationId.value)
        registeredGeofences.remove(automationId.value)
    }

    /** Re-check alarm for a deferred gated geofence end. Inexact is fine —
     *  the gate already waited; seconds don't matter. */
    fun scheduleGeofenceRecheck(
        id: AutomationId,
        delayMs: Long,
    ) {
        try {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                System.currentTimeMillis() + delayMs,
                recheckPendingIntent(id),
            )
        } catch (e: SecurityException) {
            Log.e(TAG, "Cannot schedule geofence recheck for ${id.value}: ${e.message}")
        }
    }

    fun cancelGeofenceRecheck(id: AutomationId) {
        alarmManager.cancel(recheckPendingIntent(id))
    }

    private fun recheckPendingIntent(id: AutomationId): PendingIntent {
        val intent =
            Intent(context, AutomationAlarmReceiver::class.java).apply {
                action = AutomationAlarmReceiver.ACTION_GEOFENCE_RECHECK
                data = Uri.parse("nothingmodes://alarm/${id.value}/geo_recheck")
                putExtra(AutomationAlarmReceiver.EXTRA_AUTOMATION_ID, id.value)
            }
        return PendingIntent.getBroadcast(
            context,
            requestCode(id.value, isStart = true) xor 0x5AFE,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun scheduleGeofence(
        automation: Automation,
        trigger: Trigger.Geofence,
        triggerIndex: Int,
    ) {
        val id = automation.id
        val registrationId = geofenceRegistrationId(id.value, triggerIndex)
        // Geofence.Builder throws on out-of-range values — reject them here so
        // one bad config can't take down the whole reschedule loop.
        val valid =
            trigger.lat in -90.0..90.0 &&
                trigger.lng in -180.0..180.0 &&
                trigger.radiusM.isFinite() &&
                trigger.radiusM > 0
        if (!valid) {
            Log.w(TAG, "Skipping invalid geofence for ${id.value}: lat=${trigger.lat} lng=${trigger.lng} r=${trigger.radiusM}")
            return
        }
        // Lifecycle modes need the inverse edge delivered too — an ENTER mode
        // ending on exit must see EXIT.
        val transitions =
            buildSet {
                add(trigger.transition)
                if (trigger.endMode != GeofenceEndMode.MANUAL) {
                    add(trigger.transition.inverse())
                }
            }
        geofenceMonitor.addGeofence(
            registrationId,
            trigger.lat,
            trigger.lng,
            trigger.radiusM.toFloat(),
            transitions,
            trigger.loiteringDelayMs,
        )
        registeredGeofences.add(registrationId)
        Log.i(TAG, "Geofence scheduled for $registrationId at (${trigger.lat}, ${trigger.lng}) r=${trigger.radiusM}m")
        if (trigger.transition == Transition.ENTER) {
            scheduleGeofenceWindowChecks(automation, triggerIndex)
        }
    }

    /**
     * Re-arms the next window-check occurrence after a check alarm fired.
     * Never fires "now" — the check that just ran was the immediate one.
     */
    fun rearmGeofenceChecks(automation: Automation) {
        if (!automation.enabled || automation.status != AutomationStatus.ARMED) return
        automation.allTriggers.forEachIndexed { index, trigger ->
            if (trigger is Trigger.Geofence && trigger.transition == Transition.ENTER) {
                scheduleGeofenceWindowChecks(automation, index, allowImmediate = false)
            }
        }
    }

    private fun geofenceRegistrationId(
        automationId: String,
        triggerIndex: Int,
    ): String = if (triggerIndex == 0) automationId else "$automationId#$triggerIndex"

    /**
     * GMS only fires on boundary crossings — a device already inside the
     * fence when a time-window condition opens never gets an ENTER edge.
     * Arm a check alarm at each window start; the engine then asks the
     * geofence gate for a live fix and treats "inside" as the missing edge.
     * [allowImmediate] is false on the re-arm path — scheduling "now" again
     * there would loop the position check until the window ends.
     */
    private fun scheduleGeofenceWindowChecks(
        automation: Automation,
        triggerIndex: Int,
        allowImmediate: Boolean = true,
    ) {
        val windows =
            (automation.conditions?.timeWindows() ?: emptyList()).take(MAX_GEOFENCE_CHECKS)
        windows.forEachIndexed { index, window ->
            val zone =
                runCatching { ZoneId.of(window.tz) }.getOrNull()
                    ?: run {
                        Log.e(TAG, "Invalid timezone '${window.tz}' in geofence conditions for ${automation.id.value}")
                        return@forEachIndexed
                    }
            val now = ZonedDateTime.now(zone)
            val startToday =
                runCatching { parseToday(window.startLocal, now) }.getOrNull()
                    ?: run {
                        Log.e(TAG, "Invalid start '${window.startLocal}' in geofence conditions for ${automation.id.value}")
                        return@forEachIndexed
                    }
            val endToday = runCatching { parseToday(window.endLocal, now) }.getOrNull() ?: return@forEachIndexed
            val crossesMidnight = !endToday.isAfter(startToday)
            val insideWindow =
                if (crossesMidnight) {
                    now >= startToday || now < endToday
                } else {
                    now >= startToday && now < endToday
                }
            val nextStart =
                when {
                    // Inside the window already — check position now so a
                    // device sitting in the fence fires without a crossing.
                    allowImmediate && insideWindow -> now
                    startToday.isAfter(now) -> startToday
                    else -> startToday.plusDays(1)
                }
            try {
                if (canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        nextStart.toInstant().toEpochMilli(),
                        windowCheckPendingIntent(automation.id, index, triggerIndex),
                    )
                } else {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        nextStart.toInstant().toEpochMilli(),
                        windowCheckPendingIntent(automation.id, index, triggerIndex),
                    )
                }
            } catch (e: SecurityException) {
                Log.e(TAG, "Cannot schedule geofence window check for ${automation.id.value}: ${e.message}")
            }
        }
    }

    private fun windowCheckPendingIntent(
        id: AutomationId,
        index: Int,
        triggerIndex: Int,
    ): PendingIntent {
        val intent =
            Intent(context, AutomationAlarmReceiver::class.java).apply {
                action = AutomationAlarmReceiver.ACTION_GEOFENCE_CHECK
                data = Uri.parse("nothingmodes://alarm/${id.value}/geo_check/$index/$triggerIndex")
                putExtra(AutomationAlarmReceiver.EXTRA_AUTOMATION_ID, id.value)
                putExtra(AutomationAlarmReceiver.EXTRA_TRIGGER_INDEX, triggerIndex)
            }
        return PendingIntent.getBroadcast(
            context,
            requestCode(id.value, isStart = true) xor (0x4C00 + index + triggerIndex * 8),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun scheduleTime(
        automation: Automation,
        trigger: Trigger.Time,
        triggerIndex: Int,
    ) {
        val id = automation.id
        val zone =
            runCatching { ZoneId.of(trigger.tz) }.getOrNull() ?: run {
                Log.e(TAG, "Invalid timezone '${trigger.tz}' for automation ${id.value}")
                return
            }

        // One-shot scheduled by an exact date/time string (ISO-8601 ZonedDateTime)
        if (trigger.at != null) {
            val at =
                runCatching { ZonedDateTime.parse(trigger.at) }.getOrNull() ?: run {
                    Log.e(TAG, "Invalid at time '${trigger.at}' for automation ${id.value}")
                    return
                }
            val triggerAtMillis = at.toInstant().toEpochMilli()
            if (triggerAtMillis <= System.currentTimeMillis()) {
                Log.w(TAG, "One-shot time for ${id.value} is in the past; not scheduling")
                return
            }
            setAlarm(id, triggerAtMillis, isTime = true, triggerIndex = triggerIndex)
            scheduleBefore(automation, triggerAtMillis)
            return
        }

        val cron = trigger.cron ?: return
        val schedule =
            runCatching { CronSchedule(cron, zone) }.getOrNull() ?: run {
                Log.e(TAG, "Invalid cron '$cron' for automation ${id.value}")
                return
            }
        val now = ZonedDateTime.now(zone)
        val next = schedule.nextFire(now) ?: return
        val triggerAtMillis = next.toInstant().toEpochMilli()
        setAlarm(id, triggerAtMillis, isTime = true, triggerIndex = triggerIndex)
        scheduleBefore(automation, triggerAtMillis)
    }

    /** Schedule the next daily sunrise/sunset occurrence. Coordinates explicit
     *  in the trigger win; otherwise the newest cached platform fix is enough —
     *  kilometre-scale error moves the solar edge by only a few minutes. */
    private fun scheduleSolar(
        automation: Automation,
        trigger: Trigger.Solar,
        triggerIndex: Int,
    ) {
        val id = automation.id
        val location = resolveSolarLocation(trigger)
        if (location == null) {
            Log.w(TAG, "Solar trigger for ${id.value} has no usable location yet; retrying later")
            scheduleSolarRetry(id)
            return
        }
        val zone = ZoneId.systemDefault()
        val now = ZonedDateTime.now(zone)
        val next =
            (0..SOLAR_SEARCH_DAYS)
                .asSequence()
                .map { now.toLocalDate().plusDays(it.toLong()) }
                .mapNotNull { date ->
                    SolarCalculator
                        .eventTime(trigger.event, date, location.first, location.second, zone)
                        ?.plusMinutes(trigger.offsetMinutes.toLong())
                }.firstOrNull { it.isAfter(now) }
        if (next == null) {
            Log.w(TAG, "Skipping solar trigger for ${id.value}: no event within $SOLAR_SEARCH_DAYS days")
            return
        }
        val triggerAtMillis = next.toInstant().toEpochMilli()
        setAlarm(id, triggerAtMillis, isTime = true, triggerIndex = triggerIndex)
        alarmManager.cancel(solarRetryPendingIntent(id))
        scheduleBefore(automation, triggerAtMillis)
    }

    private fun resolveSolarLocation(trigger: Trigger.Solar): Pair<Double, Double>? {
        val explicitLat = trigger.lat
        val explicitLng = trigger.lng
        if (explicitLat != null && explicitLng != null) {
            return if (explicitLat in -90.0..90.0 && explicitLng in -180.0..180.0) {
                explicitLat to explicitLng
            } else {
                null
            }
        }
        val granted =
            context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!granted) return null
        val manager = context.getSystemService(LocationManager::class.java) ?: return null
        val location =
            runCatching {
                manager
                    .getProviders(true)
                    .mapNotNull { provider ->
                        runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
                    }.maxWithOrNull(
                        compareBy<android.location.Location> { it.elapsedRealtimeNanos }
                            .thenBy { it.time },
                    )
            }.getOrNull() ?: return null
        return location.latitude to location.longitude
    }

    /** Location can be granted but still have no cached fix on a fresh or
     *  freshly-reset device. Retry inexactly; granting permission or any later
     *  platform fix lets the next attempt arm the real solar alarm. */
    private fun scheduleSolarRetry(id: AutomationId) {
        runCatching {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                System.currentTimeMillis() + SOLAR_RETRY_DELAY_MS,
                solarRetryPendingIntent(id),
            )
        }.onFailure { Log.w(TAG, "Cannot schedule solar retry for ${id.value}", it) }
    }

    private fun solarRetryPendingIntent(id: AutomationId): PendingIntent {
        val intent =
            Intent(context, AutomationAlarmReceiver::class.java).apply {
                action = AutomationAlarmReceiver.ACTION_SOLAR_RETRY
                data = Uri.parse("nothingmodes://alarm/${id.value}/solar_retry")
                putExtra(AutomationAlarmReceiver.EXTRA_AUTOMATION_ID, id.value)
            }
        return PendingIntent.getBroadcast(
            context,
            requestCode(id.value, isStart = true) xor 0x501A,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun canScheduleExactAlarms(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    private fun setAlarm(
        id: AutomationId,
        triggerAtMillis: Long,
        isTime: Boolean,
        triggerIndex: Int = 0,
    ) {
        val pendingIntent = timePendingIntent(id, isStart = isTime, triggerIndex = triggerIndex)
        try {
            if (canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent,
                )
            } else {
                // SCHEDULE_EXACT_ALARM is denied by default on Android 13+ —
                // fall back to an inexact alarm so the trigger still fires.
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent,
                )
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "Cannot schedule exact alarm for ${id.value}: ${e.message}")
        }
    }

    private fun scheduleWindow(
        automation: Automation,
        trigger: Trigger.TimeWindow,
        triggerIndex: Int,
    ) {
        val id = automation.id
        val zone =
            runCatching { ZoneId.of(trigger.tz) }.getOrNull() ?: run {
                Log.e(TAG, "Invalid timezone '${trigger.tz}' for automation ${id.value}")
                return
            }
        val now = ZonedDateTime.now(zone)
        val startToday =
            runCatching { parseToday(trigger.startLocal, now) }.getOrNull() ?: run {
                Log.e(TAG, "Invalid start time '${trigger.startLocal}' for automation ${id.value}")
                return
            }
        val endToday =
            runCatching { parseToday(trigger.endLocal, now) }.getOrNull() ?: run {
                Log.e(TAG, "Invalid end time '${trigger.endLocal}' for automation ${id.value}")
                return
            }

        // If the window is already active (including overnight windows where
        // startLocal > endLocal), fire the start alarm immediately so the
        // mode activates now instead of waiting for the next occurrence.
        val crossesMidnight = !endToday.isAfter(startToday)
        val insideWindow =
            if (crossesMidnight) {
                now >= startToday || now < endToday
            } else {
                now >= startToday && now < endToday
            }

        val nextStart =
            when {
                insideWindow -> now
                startToday.isAfter(now) -> startToday
                else -> startToday.plusDays(1)
            }
        val nextEnd = if (endToday.isAfter(now)) endToday else endToday.plusDays(1)

        try {
            if (canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    nextStart.toInstant().toEpochMilli(),
                    windowPendingIntent(id, isStart = true, triggerIndex = triggerIndex),
                )
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    nextEnd.toInstant().toEpochMilli(),
                    windowPendingIntent(id, isStart = false, triggerIndex = triggerIndex),
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    nextStart.toInstant().toEpochMilli(),
                    windowPendingIntent(id, isStart = true, triggerIndex = triggerIndex),
                )
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    nextEnd.toInstant().toEpochMilli(),
                    windowPendingIntent(id, isStart = false, triggerIndex = triggerIndex),
                )
            }
            scheduleBefore(automation, nextStart.toInstant().toEpochMilli())
        } catch (e: SecurityException) {
            Log.e(TAG, "Cannot schedule window alarms for ${id.value}: ${e.message}")
        }
    }

    private fun parseToday(
        time: String,
        now: ZonedDateTime,
    ): ZonedDateTime {
        val parts = time.split(":")
        require(parts.size >= 2) { "Invalid time format: $time" }
        val hour = parts[0].toInt()
        val minute = parts[1].toInt()
        require(hour in 0..23 && minute in 0..59) { "Invalid hour/minute: $hour:$minute" }
        return now
            .withHour(hour)
            .withMinute(minute)
            .withSecond(0)
            .withNano(0)
    }

    private fun timePendingIntent(
        id: AutomationId,
        isStart: Boolean,
        triggerIndex: Int = 0,
    ): PendingIntent {
        val intent =
            Intent(context, AutomationAlarmReceiver::class.java).apply {
                action = AutomationAlarmReceiver.ACTION_TIME_FIRED
                // Distinct data URI per automation — requestCode is hash-based
                // and can collide, but filterEquals includes data.
                data = Uri.parse("nothingmodes://alarm/${id.value}/time/$triggerIndex")
                putExtra(AutomationAlarmReceiver.EXTRA_AUTOMATION_ID, id.value)
                putExtra(AutomationAlarmReceiver.EXTRA_TRIGGER_INDEX, triggerIndex)
            }
        return PendingIntent.getBroadcast(
            context,
            requestCode(id.value, isStart) xor (triggerIndex shl 8),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun windowPendingIntent(
        id: AutomationId,
        isStart: Boolean,
        triggerIndex: Int = 0,
    ): PendingIntent {
        val intent =
            Intent(context, AutomationAlarmReceiver::class.java).apply {
                action =
                    if (isStart) {
                        AutomationAlarmReceiver.ACTION_WINDOW_START
                    } else {
                        AutomationAlarmReceiver.ACTION_WINDOW_END
                    }
                data = Uri.parse("nothingmodes://alarm/${id.value}/window/$isStart/$triggerIndex")
                putExtra(AutomationAlarmReceiver.EXTRA_AUTOMATION_ID, id.value)
                putExtra(AutomationAlarmReceiver.EXTRA_TRIGGER_INDEX, triggerIndex)
            }
        return PendingIntent.getBroadcast(
            context,
            requestCode(id.value, isStart) xor (triggerIndex shl 8),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun requestCode(
        id: String,
        isStart: Boolean,
    ): Int = (id.hashCode() and 0x7FFFFFFF) or (if (isStart) 0 else 1)

    private fun scheduleBefore(
        automation: Automation,
        triggerAtMillis: Long,
    ) {
        if (triggerAtMillis <= System.currentTimeMillis()) return
        val beforeRules = automation.notifyRules.filterIsInstance<NotifyRule.Before>()
        if (beforeRules.isEmpty()) {
            scheduledBefore.remove(automation.id.value)
            return
        }

        // Cancel any existing before alarms for this automation so we don't
        // leave stale alarms when the next occurrence changes.
        scheduledBefore[automation.id.value]?.forEach { minutes ->
            alarmManager.cancel(beforePendingIntent(automation.id, minutes))
        }

        val minutesSet = beforeRules.map { it.minutes }.toSortedSet()
        minutesSet.forEach { minutes ->
            val leadMs = minutes * 60_000L
            val beforeAtMillis = triggerAtMillis - leadMs
            if (beforeAtMillis > System.currentTimeMillis()) {
                setBeforeAlarm(automation, minutes, beforeAtMillis)
            }
        }
        scheduledBefore[automation.id.value] = minutesSet
    }

    private fun setBeforeAlarm(
        automation: Automation,
        minutes: Int,
        atMillis: Long,
    ) {
        val pendingIntent = beforePendingIntent(automation.id, minutes, automation.name)
        try {
            if (canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    atMillis,
                    pendingIntent,
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    atMillis,
                    pendingIntent,
                )
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "Cannot schedule before alarm for ${automation.id.value}: ${e.message}")
        }
    }

    private fun beforePendingIntent(
        id: AutomationId,
        minutes: Int,
        name: String = "",
    ): PendingIntent {
        val intent =
            Intent(context, AutomationAlarmReceiver::class.java).apply {
                action = AutomationAlarmReceiver.ACTION_NOTIFY_BEFORE
                data = Uri.parse("nothingmodes://alarm/${id.value}/before/$minutes")
                putExtra(AutomationAlarmReceiver.EXTRA_AUTOMATION_ID, id.value)
                putExtra(AutomationAlarmReceiver.EXTRA_AUTOMATION_NAME, name)
                putExtra(AutomationAlarmReceiver.EXTRA_LEAD_MINUTES, minutes)
            }
        return PendingIntent.getBroadcast(
            context,
            requestCode(id.value, isStart = true) + minutes + 10_000,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    companion object {
        const val TAG = "AutomationScheduler"

        /** Window-check alarms per geofence automation — also bounds the
         *  cancel() sweep. Time-window conditions beyond this are ignored. */
        private const val MAX_GEOFENCE_CHECKS = 4
        private const val SOLAR_SEARCH_DAYS = 370
        private const val SOLAR_RETRY_DELAY_MS = 6 * 60 * 60 * 1000L
    }
}

/** Every TimeWindow nested in a condition tree — one check alarm each. */
private fun Condition.timeWindows(): List<Condition.TimeWindow> =
    when (this) {
        is Condition.TimeWindow -> listOf(this)
        is Condition.And -> all.flatMap { it.timeWindows() }
        is Condition.Or -> any.flatMap { it.timeWindows() }
        is Condition.Not -> cond.timeWindows()
        else -> emptyList()
    }
