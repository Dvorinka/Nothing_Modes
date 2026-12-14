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
 * early, and EXTEND/REDUCE move an existing pause deadline in five-minute
 * steps. All forward to AutomationService — receivers can't suspend.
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
                ACTION_PAUSE_EXTEND, ACTION_PAUSE_REDUCE -> AutomationService.ACTION_MODE_PAUSE_ADJUST
                else -> return
            }
        val serviceIntent =
            Intent(context, AutomationService::class.java).apply {
                action = serviceAction
                putExtra(AutomationService.EXTRA_MANUAL_ID, automationId)
                if (intent.action == ACTION_PAUSE) {
                    // Keep the raw text: null/blank means rest-of-today, while
                    // a real negative number is a valid "reduce pause" input.
                    val input =
                        RemoteInput
                            .getResultsFromIntent(intent)
                            ?.getCharSequence(KEY_PAUSE_MINUTES)
                            ?.toString()
                    putExtra(AutomationService.EXTRA_PAUSE_INPUT, input)
                }
                if (intent.action == ACTION_PAUSE_EXTEND || intent.action == ACTION_PAUSE_REDUCE) {
                    val delta = if (intent.action == ACTION_PAUSE_EXTEND) QUICK_PAUSE_STEP_MINUTES else -QUICK_PAUSE_STEP_MINUTES
                    putExtra(AutomationService.EXTRA_PAUSE_DELTA_MINUTES, delta)
                }
            }
        context.startForegroundServiceSafely(serviceIntent)
    }

    companion object {
        const val ACTION_END_NOW = "com.tdvorak.nothingmodes.CONTROLS_END_NOW"
        const val ACTION_PAUSE = "com.tdvorak.nothingmodes.CONTROLS_PAUSE"
        const val ACTION_STOP = "com.tdvorak.nothingmodes.CONTROLS_STOP"
        const val ACTION_RESUME = "com.tdvorak.nothingmodes.CONTROLS_RESUME"
        const val ACTION_PAUSE_EXTEND = "com.tdvorak.nothingmodes.CONTROLS_PAUSE_EXTEND"
        const val ACTION_PAUSE_REDUCE = "com.tdvorak.nothingmodes.CONTROLS_PAUSE_REDUCE"
        const val KEY_PAUSE_MINUTES = "pause_minutes"
        const val QUICK_PAUSE_STEP_MINUTES = 5
    }
}
