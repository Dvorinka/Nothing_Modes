package com.tdvorak.nothingmodes.quicksettings

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.tdvorak.nothingmodes.capabilities.controllers.UltraDimController

/**
 * Wakes the app when an ultra-dim pause expires. Handler callbacks cover a
 * live process; this alarm covers the normal case where Android reclaims the
 * process while the screen is un-dimmed.
 */
object UltraDimPauseScheduler {
    private const val TAG = "UltraDimPause"
    private const val REQUEST_CODE = 4211

    fun sync(
        context: Context,
        deadlineMillis: Long?,
    ) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pending = pendingIntent(context)
        if (deadlineMillis == null) {
            alarmManager.cancel(pending)
            return
        }
        val exact =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                alarmManager.canScheduleExactAlarms()
        try {
            if (exact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, deadlineMillis, pending)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, deadlineMillis, pending)
            }
        } catch (e: SecurityException) {
            // The grant can disappear between the check and the write. A late
            // inexact resume is still better than never restoring the dimmer.
            runCatching {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, deadlineMillis, pending)
            }.onFailure { Log.w(TAG, "pause expiry alarm rejected", it) }
        }
    }

    private fun pendingIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            Intent(context, UltraDimPauseReceiver::class.java)
                .setAction(UltraDimPauseReceiver.ACTION_PAUSE_EXPIRED),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
}

/** Non-exported alarm target — only this app's scheduler can fire it. */
class UltraDimPauseReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        if (intent.action != ACTION_PAUSE_EXPIRED) return
        UltraDimController.restorePersistedState(context)
        // Inexact alarms may wake before the deadline. Re-arm the remainder
        // instead of treating that wake as the expiry itself.
        UltraDimController.timedPauseEndsAtMillis?.let { UltraDimPauseScheduler.sync(context, it) }
        UltraDimNotifier.sync(context)
    }

    companion object {
        const val ACTION_PAUSE_EXPIRED = "com.tdvorak.nothingmodes.ULTRA_DIM_PAUSE_EXPIRED"
    }
}
