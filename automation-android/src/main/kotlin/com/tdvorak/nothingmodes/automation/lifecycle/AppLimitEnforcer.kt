package com.tdvorak.nothingmodes.automation.lifecycle

import com.tdvorak.nothingmodes.strings.R as StringsR
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import com.tdvorak.nothingmodes.capabilities.controllers.AccessibilityHome
import com.tdvorak.nothingmodes.engine.runtime.AppLimits
import java.util.Calendar

/**
 * Soft enforcement for per-mode app-usage limits (#77).
 *
 * Stock Android has no API to hard-block another app, so over-budget use is
 * interrupted instead: the user is bounced home through the accessibility
 * host (when bound) and a heads-up explains why. Budget reads come from the
 * system's own daily usage stats — nothing is counted locally, so the total
 * survives process death and includes time spent before the mode started.
 */
class AppLimitEnforcer(
    private val context: Context,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
    private val notificationManager = context.getSystemService(NotificationManager::class.java)

    /** pkg -> (usedMs, readAtMs) cache so the binder read runs at most once a minute per package. */
    private val usageCache = mutableMapOf<String, Pair<Long, Long>>()
    private var lastBounceAtMs = 0L
    private var lastBouncedPkg: String? = null
    private var lastWarningAtMs = 0L

    /** Called on every foreground poll with the package currently in front. */
    fun onForegroundPoll(pkg: String) {
        val budgetMin = AppLimits.limits[pkg] ?: return
        if (pkg == context.packageName) return
        val usedMs = dailyUsageMs(pkg) ?: return
        val budgetMs = budgetMin * 60_000L
        if (usedMs < budgetMs) return
        bounceIfDue(pkg, budgetMin)
    }

    /** Visible for tests: the pure over-budget decision. */
    internal fun isOverBudget(
        usedMs: Long,
        budgetMinutes: Int,
    ): Boolean = usedMs >= budgetMinutes * 60_000L

    private fun bounceIfDue(
        pkg: String,
        budgetMin: Int,
    ) {
        val nowMs = now()
        // The bounce itself fires on every over-budget detection — anything
        // weaker teaches the user that reopening buys free time. Only the
        // heads-up is throttled; the notification is the explanation, not
        // the enforcement.
        if (nowMs - lastBounceAtMs < 1_500L && pkg == lastBouncedPkg) return
        lastBounceAtMs = nowMs
        lastBouncedPkg = pkg
        Log.i(TAG, "Usage limit reached for $pkg (${budgetMin}min/day) — bouncing home")
        if (nowMs - lastWarningAtMs >= WARNING_COOLDOWN_MS) {
            lastWarningAtMs = nowMs
            postWarning(pkg, budgetMin)
        }
        AccessibilityHome.performer?.invoke()
    }

    private fun dailyUsageMs(pkg: String): Long? {
        val nowMs = now()
        val cached = usageCache[pkg]
        if (cached != null && nowMs - cached.second < USAGE_CACHE_MS) return cached.first
        val manager = usageStatsManager ?: return null
        val startOfDay =
            Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        val stats =
            runCatching {
                manager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startOfDay, nowMs)
            }.getOrNull() ?: return null
        val usedMs = stats.firstOrNull { it.packageName == pkg }?.totalTimeInForeground ?: 0L
        usageCache[pkg] = usedMs to nowMs
        return usedMs
    }

    private fun postWarning(
        pkg: String,
        budgetMin: Int,
    ) {
        val nm = notificationManager ?: return
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, context.getString(StringsR.string.app_limit_channel), NotificationManager.IMPORTANCE_HIGH),
            )
        }
        @Suppress("DEPRECATION")
        val label =
            runCatching {
                val pm = context.packageManager
                pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
            }.getOrDefault(pkg)
        val openApp =
            context.packageManager.getLaunchIntentForPackage(context.packageName)?.let { intent ->
                PendingIntent.getActivity(
                    context,
                    0,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
            }
        val notification =
            NotificationCompat
                .Builder(context, CHANNEL_ID)
                .setSmallIcon(com.tdvorak.nothingmodes.automation.R.drawable.ic_notification)
                .setContentTitle(context.getString(StringsR.string.app_limit_paused_title, label))
                .setContentText(context.getString(StringsR.string.app_limit_reached_text, budgetMin))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .apply { openApp?.let { setContentIntent(it) } }
                .build()
        runCatching { nm.notify(NOTIFICATION_ID, notification) }
    }

    companion object {
        private const val TAG = "AppLimitEnforcer"
        private const val CHANNEL_ID = "app_usage_limits"
        private const val NOTIFICATION_ID = 1007
        private const val USAGE_CACHE_MS = 60_000L
        private const val WARNING_COOLDOWN_MS = 300_000L
    }
}
