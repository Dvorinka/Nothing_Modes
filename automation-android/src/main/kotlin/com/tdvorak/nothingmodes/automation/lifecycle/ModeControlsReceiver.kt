package com.tdvorak.nothingmodes.automation.lifecycle

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.RemoteInput

/**
 * Actions on the active-mode controls notification:
 * END_NOW tears the mode down but keeps it armed, PAUSE carries an optional
 * user-typed RemoteInput minutes value (blank/invalid = rest of today),
 * STOP ends it and disables the automation entirely, RESUME clears a pause
 * early. All forward to AutomationService — receivers can't suspend.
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
                ACTION_PAUSE -> AutomationService.ACTION_MODE_PAUSE
                ACTION_STOP -> AutomationService.ACTION_MODE_STOP
                ACTION_RESUME -> AutomationService.ACTION_MODE_RESUME
                else -> return
            }
        val serviceIntent =
            Intent(context, AutomationService::class.java).apply {
                action = serviceAction
                putExtra(AutomationService.EXTRA_MANUAL_ID, automationId)
                if (intent.action == ACTION_PAUSE) {
                    val minutes =
                        RemoteInput
                            .getResultsFromIntent(intent)
                            ?.getCharSequence(KEY_PAUSE_MINUTES)
                            ?.toString()
                            ?.trim()
                            ?.toIntOrNull()
                    // -1 = no valid input → rest-of-today semantics.
                    putExtra(AutomationService.EXTRA_PAUSE_MINUTES, minutes ?: -1)
                }
            }
        context.startForegroundServiceSafely(serviceIntent)
    }

    companion object {
        const val ACTION_END_NOW = "com.tdvorak.nothingmodes.CONTROLS_END_NOW"
        const val ACTION_PAUSE = "com.tdvorak.nothingmodes.CONTROLS_PAUSE"
        const val ACTION_STOP = "com.tdvorak.nothingmodes.CONTROLS_STOP"
        const val ACTION_RESUME = "com.tdvorak.nothingmodes.CONTROLS_RESUME"
        const val KEY_PAUSE_MINUTES = "pause_minutes"
    }
}
