package com.tdvorak.nothingmodes.engine.runtime

import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.ungatedSelf

/**
 * Active app-usage limits while modes run (#77).
 *
 * Stock Android has no API for one app to hard-block another, so enforcement
 * is soft: the foreground watcher notices a limited app over its daily budget
 * (the system's own usage stats, not anything we count), bounces the user
 * home through the accessibility host when one is bound, and posts a heads-up
 * explaining why. [limits] maps package name to daily minutes; the smallest
 * budget wins when several active modes limit the same app.
 */
object AppLimits {
    @Volatile
    var limits: Map<String, Int> = emptyMap()
        private set

    fun configure(active: Map<String, Int>) {
        limits = active
    }

    fun reset() {
        limits = emptyMap()
    }
}

/** Union of per-app budgets across active automations; smallest wins. */
fun limitPackages(automations: List<Automation>): Map<String, Int> {
    val result = mutableMapOf<String, Int>()
    automations.forEach { automation ->
        automation.actions.forEach { action -> collectLimits(action, result) }
    }
    return result
}

private fun collectLimits(
    action: Action,
    out: MutableMap<String, Int>,
) {
    when (action) {
        is Action.AppUsageLimits -> {
            if (action.enforce && action.packageName.isNotBlank() && action.dailyMinutes > 0) {
                val existing = out[action.packageName]
                if (existing == null || action.dailyMinutes < existing) {
                    out[action.packageName] = action.dailyMinutes
                }
            }
        }
        is Action.Group -> action.actions.forEach { collectLimits(it, out) }
        is Action.Conditional -> collectLimits(action.ungatedSelf(), out)
        else -> Unit
    }
}
