package com.tdvorak.nothingmodes.capabilities

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.AlarmClock

/**
 * Checks which clock app handles [AlarmClock.ACTION_SET_TIMER] so the config UI
 * can warn honestly when a known DeskClock build drops length/label extras.
 */
object ClockCapabilityProbe {
    private val KNOWN_EXTRA_DROPPERS =
        setOf(
            "com.google.android.deskclock",
            "com.nothing.clock",
        )

    fun resolveTimerPackage(context: Context): String? =
        runCatching {
            val intent = Intent(AlarmClock.ACTION_SET_TIMER)
            val resolved = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            resolved?.activityInfo?.packageName
        }.getOrNull()

    /** Returns a plain-language warning if the default timer handler is known to drop extras. */
    fun timerExtrasWarning(context: Context): String? {
        val pkg = resolveTimerPackage(context) ?: return "No clock app found to handle timer intents."
        return if (pkg in KNOWN_EXTRA_DROPPERS) {
            "Default clock ($pkg) may ignore timer duration or label extras on some Nothing OS / Android builds. Test once before relying on it."
        } else {
            null
        }
    }
}
