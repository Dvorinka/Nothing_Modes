package com.tdvorak.nothingmodes.automation.lifecycle

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * "Run anyway" action on the conditions-blocked notification: re-fires the
 * manual run with EXTRA_MANUAL_BYPASS so the engine skips the ONLY-IF gate.
 */
class RunConfirmReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        if (intent.action != ACTION_RUN_ANYWAY) return
        val automationId = intent.getStringExtra(AutomationService.EXTRA_MANUAL_ID) ?: return
        val serviceIntent =
            Intent(context, AutomationService::class.java).apply {
                action = AutomationService.ACTION_MANUAL
                putExtra(AutomationService.EXTRA_MANUAL_ID, automationId)
                putExtra(AutomationService.EXTRA_MANUAL_BYPASS, true)
            }
        context.startForegroundServiceSafely(serviceIntent)
    }

    companion object {
        const val ACTION_RUN_ANYWAY = "com.tdvorak.nothingmodes.RUN_ANYWAY"
    }
}
