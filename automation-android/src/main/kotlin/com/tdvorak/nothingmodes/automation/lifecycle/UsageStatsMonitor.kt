package com.tdvorak.nothingmodes.automation.lifecycle

import android.app.KeyguardManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.util.Log
import com.tdvorak.nothingmodes.capabilities.SdkCompat
import com.tdvorak.nothingmodes.capabilities.controllers.UltraDimController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

/**
 * Polls UsageStatsManager to detect foreground app changes.
 * Dispatches AppForegroundChanged trigger events to AutomationService.
 *
 * Requires PACKAGE_USAGE_STATS permission (granted via Settings > Usage Access).
 * Does NOT require a foreground service — polling runs via Handler postDelayed.
 */
class UsageStatsMonitor(
    private val context: Context,
    private val onForegroundPackage: (String) -> Unit = {},
    private val onUsageAccessLost: () -> Unit = {},
    /** Invoked on every poll with the current foreground package — unlike
     *  [onForegroundPackage], which fires on changes only. Budget enforcement
     *  needs the repetition: staying inside one over-budget app is exactly
     *  the case a change edge never reports. */
    private val onForegroundPoll: (String) -> Unit = {},
) {
    private val handler = Handler(Looper.getMainLooper())
    private val bgScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
    private var lastForegroundPackage: String? = null
    private var foregroundPrimed = false
    private var usageAccessWasAvailable = false
    private var polling = false
    private var lastEventTimestamp: Long? = null

    @Volatile
    private var automationDispatchEnabled = true

    private val pollRunnable =
        object : Runnable {
            override fun run() {
                if (!polling) return
                // Run queryUsageStats on IO dispatcher to avoid blocking main thread
                bgScope.launch { checkForegroundApp() }
                // The accessibility host reports window changes itself; fast
                // usage polling is only needed for the untrusted SAW fallback.
                val interval =
                    if (UltraDimController.isActive && !UltraDimController.hasTrustedHost) {
                        ACTIVE_POLL_INTERVAL_MS
                    } else {
                        POLL_INTERVAL_MS
                    }
                handler.postDelayed(this, interval)
            }
        }

    fun start() {
        if (polling) return
        if (usageStatsManager == null) {
            Log.w(TAG, "UsageStatsManager not available")
            return
        }
        polling = true
        handler.post(pollRunnable)
        Log.i(TAG, "Usage stats monitoring started")
    }

    fun stop() {
        polling = false
        handler.removeCallbacks(pollRunnable)
        Log.i(TAG, "Usage stats monitoring stopped")
    }

    /** App switches are irrelevant unless a trigger consumes them or Ultra Dim is active. */
    fun setAutomationDispatchEnabled(enabled: Boolean) {
        automationDispatchEnabled = enabled
    }

    private fun checkForegroundApp() {
        if (!SdkCompat.hasUsageAccess(context)) {
            if (usageAccessWasAvailable) {
                usageAccessWasAvailable = false
                lastForegroundPackage = null
                foregroundPrimed = false
                lastEventTimestamp = null
                onUsageAccessLost()
            }
            return
        }
        usageAccessWasAvailable = true
        // App-limit enforcement is a third consumer next to trigger dispatch
        // and Ultra Dim — skipping the read while a budgeted mode is active
        // would silently disable the bounce (#77).
        if (!automationDispatchEnabled && !UltraDimController.isActive &&
            com.tdvorak.nothingmodes.engine.runtime.AppLimits.limits.isEmpty()
        ) {
            lastEventTimestamp = System.currentTimeMillis()
            return
        }
        val now = System.currentTimeMillis()
        // queryEvents emits MOVE_TO_FOREGROUND as it happens; queryUsageStats
        // aggregates can lag minutes behind, which would fire the trigger late.
        // After process death there is no previous package in memory. Look
        // much further back for that first read so Ultra Dim does not stay
        // hidden merely because the user had already been in the secure app
        // when the process was reclaimed.
        val priming = !foregroundPrimed
        val lookback =
            if (priming) {
                TimeUnit.HOURS.toMillis(1)
            } else {
                TimeUnit.SECONDS.toMillis(10)
            }
        val events =
            usageStatsManager?.queryEvents(
                now - lookback,
                now,
            ) ?: return
        foregroundPrimed = true

        val event = UsageEvents.Event()
        var pkg: String? = null
        var runningForeground = lastForegroundPackage
        val backgroundStarts = linkedSetOf<String>()
        val previousEventTimestamp = lastEventTimestamp
        val interactive = (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isInteractive != false
        val keyguardLocked =
            (context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager)?.isKeyguardLocked == true
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val eventPkg = event.packageName
            when {
                event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND -> {
                    if (eventPkg != null) {
                        pkg = eventPkg
                        runningForeground = eventPkg
                        if (previousEventTimestamp != null &&
                            event.timeStamp > previousEventTimestamp &&
                            automationDispatchEnabled &&
                            (!interactive || keyguardLocked)
                        ) {
                            backgroundStarts += eventPkg
                        }
                    }
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                    event.eventType == UsageEvents.Event.FOREGROUND_SERVICE_START -> {
                    if (previousEventTimestamp != null &&
                        event.timeStamp > previousEventTimestamp &&
                        automationDispatchEnabled &&
                        eventPkg != null &&
                        (eventPkg != runningForeground || !interactive || keyguardLocked)
                    ) {
                        backgroundStarts += eventPkg
                    }
                }
            }
        }
        lastEventTimestamp = now
        if (pkg != null) {
            onForegroundPoll(pkg)
            if (pkg != lastForegroundPackage) {
                Log.d(TAG, "Foreground app changed: $lastForegroundPackage -> $pkg")
                val previousPkg = lastForegroundPackage
                lastForegroundPackage = pkg
                onForegroundPackage(pkg)
                // The first read only establishes the baseline. Replaying an app
                // switch from before process death would fire AppOpened triggers
                // long after the user actually opened the app.
                if (!priming && automationDispatchEnabled) {
                    // The previous app left the foreground first — AppClosed triggers
                    // (e.g. rotation-on-exit) key off this edge (#77).
                    if (previousPkg != null) {
                        val exitIntent =
                            Intent(context, AutomationService::class.java).apply {
                                action = AutomationService.ACTION_APP_FOREGROUND
                                putExtra(EXTRA_PACKAGE, previousPkg)
                                putExtra(EXTRA_IN_FOREGROUND, false)
                            }
                        context.startForegroundServiceSafely(exitIntent)
                    }
                    val intent =
                        Intent(context, AutomationService::class.java).apply {
                            action = AutomationService.ACTION_APP_FOREGROUND
                            putExtra(EXTRA_PACKAGE, pkg)
                            putExtra(EXTRA_IN_FOREGROUND, true)
                        }
                    context.startForegroundServiceSafely(intent)
                }
            }
        }
        if (priming || !automationDispatchEnabled) return
        backgroundStarts.forEach { backgroundPkg ->
            Log.d(TAG, "Background app start: $backgroundPkg")
            val intent =
                Intent(context, AutomationService::class.java).apply {
                    action = AutomationService.ACTION_APP_BACKGROUND
                    putExtra(EXTRA_PACKAGE, backgroundPkg)
                }
            context.startForegroundServiceSafely(intent)
        }
    }

    companion object {
        private const val TAG = "UsageStatsMonitor"
        private const val POLL_INTERVAL_MS = 5000L
        private const val ACTIVE_POLL_INTERVAL_MS = 1500L
        const val EXTRA_PACKAGE = "foreground_pkg"
        const val EXTRA_IN_FOREGROUND = "in_foreground"
    }
}
