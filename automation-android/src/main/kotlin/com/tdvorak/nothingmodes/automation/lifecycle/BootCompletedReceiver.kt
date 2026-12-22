package com.tdvorak.nothingmodes.automation.lifecycle

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Reschedules all armed automations after device reboot, and re-arms the
 * wall-clock schedules after a time/timezone change (#77): exact alarms are
 * epoch-based, so a zone switch otherwise leaves every automation firing at
 * the old zone's instant.
 *
 * BOOT_COMPLETED, MY_PACKAGE_REPLACED, TIME_CHANGED, and TIMEZONE_CHANGED
 * receivers are explicit foreground-service-start exemptions. Android 15
 * blocks only dataSync/camera/mediaPlayback/phoneCall/mediaProjection/
 * microphone from boot; both services here are specialUse. Starting them in
 * the receiver preserves that exemption - deferring to WorkManager runs the
 * same start later without it.
 */
class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val serviceAction =
            when (intent.action) {
                Intent.ACTION_BOOT_COMPLETED,
                Intent.ACTION_LOCKED_BOOT_COMPLETED,
                Intent.ACTION_MY_PACKAGE_REPLACED,
                -> AutomationService.ACTION_BOOT
                Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_TIMEZONE_CHANGED,
                -> AutomationService.ACTION_RESCHEDULE
                else -> return
            }

        context.startForegroundServiceSafely(
            Intent(context, AutomationService::class.java)
                .setAction(serviceAction),
        )
        context.startForegroundServiceSafely(
            Intent(context, PersistentMonitorService::class.java),
        )
    }
}
