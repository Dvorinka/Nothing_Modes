package com.tdvorak.nothingmodes.automation.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.tdvorak.nothingmodes.automation.lifecycle.AutomationService
import com.tdvorak.nothingmodes.automation.lifecycle.startForegroundServiceSafely

/**
 * Receives AlarmManager broadcasts and forwards them to AutomationService.
 */
class AutomationAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val automationId = intent.getStringExtra(EXTRA_AUTOMATION_ID) ?: return
        val action = intent.action ?: return

        val serviceIntent =
            Intent(context, AutomationService::class.java).apply {
                this.action = action
                // Forward ALL extras — NOTIFY_BEFORE also carries lead
                // minutes and the automation name; dropping them left
                // handleNotifyBefore with minutes=0 and the rule check
                // never matched, so before-notifications silently died.
                intent.extras?.let { putExtras(it) }
            }
        context.startForegroundServiceSafely(serviceIntent)
    }

    companion object {
        const val ACTION_TIME_FIRED = "com.tdvorak.nothingmodes.TIME_FIRED"
        const val ACTION_WINDOW_START = "com.tdvorak.nothingmodes.WINDOW_START"
        const val ACTION_WINDOW_END = "com.tdvorak.nothingmodes.WINDOW_END"
        const val ACTION_NOTIFY_BEFORE = "com.tdvorak.nothingmodes.NOTIFY_BEFORE"
        const val ACTION_GEOFENCE_RECHECK = "com.tdvorak.nothingmodes.GEOFENCE_RECHECK"
        const val ACTION_GEOFENCE_CHECK = "com.tdvorak.nothingmodes.GEOFENCE_CHECK"
        const val ACTION_SOLAR_RETRY = "com.tdvorak.nothingmodes.SOLAR_RETRY"
        const val EXTRA_AUTOMATION_ID = "automation_id"
        const val EXTRA_TRIGGER_INDEX = "trigger_index"
        const val EXTRA_AUTOMATION_NAME = "automation_name"
        const val EXTRA_LEAD_MINUTES = "lead_minutes"
    }
}
