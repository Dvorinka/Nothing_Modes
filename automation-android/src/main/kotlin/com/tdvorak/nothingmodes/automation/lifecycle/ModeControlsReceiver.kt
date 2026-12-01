package com.tdvorak.nothingmodes.automation.lifecycle

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Actions on the active-mode controls notification:
 * END_NOW tears the mode down but keeps it armed, PAUSE_TODAY ends it and
 * suppresses automatic fires until midnight, STOP ends it and disables the
 * automation entirely. All forward to AutomationService — receivers can't suspend.
 */
class ModeControlsReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val automationId = intent.getStringExtra(AutomationService.EXTRA_MANUAL_ID) ?: return
        val serviceAction =
            when (intent.action) {
                ACTION_END_NOW -> AutomationService.ACTION_MODE_END_NOW
                ACTION_PAUSE_TODAY -> AutomationService.ACTION_MODE_PAUSE
                ACTION_STOP -> AutomationService.ACTION_MODE_STOP
                else -> return
            }
        val serviceIntent =
            Intent(context, AutomationService::class.java).apply {
                action = serviceAction
                putExtra(AutomationService.EXTRA_MANUAL_ID, automationId)
            }
        context.startForegroundServiceSafely(serviceIntent)
    }

    companion object {
        const val ACTION_END_NOW = "com.tdvorak.nothingmodes.CONTROLS_END_NOW"
        const val ACTION_PAUSE_TODAY = "com.tdvorak.nothingmodes.CONTROLS_PAUSE_TODAY"
        const val ACTION_STOP = "com.tdvorak.nothingmodes.CONTROLS_STOP"
    }
}
