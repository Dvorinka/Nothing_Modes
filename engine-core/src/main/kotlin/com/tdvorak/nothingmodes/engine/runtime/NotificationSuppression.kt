package com.tdvorak.nothingmodes.engine.runtime

import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.ungatedSelf

/**
 * Inverted per-mode notification exceptions (#77).
 *
 * Stock Android gives third-party apps no way to edit the system DND
 * exception list, so the feature is inverted: while a mode carrying
 * [Action.DndExceptions] is active, the bound notification listener cancels
 * shade posts from every package that is NOT excepted. The excepted set is
 * the union of every active mode's list. The app's own package is never
 * suppressed — its controls notifications are how the user ends the mode.
 */
object NotificationSuppression {
    @Volatile
    var allowedPackages: Set<String> = emptySet()
        private set

    @Volatile
    var active: Boolean = false
        private set

    /**
     * [requested] is true when at least one active mode carries the action,
     * even with an empty exception list — an empty list means "silence
     * everything", which is a legitimate focus configuration.
     */
    @Volatile
    private var suppressionRequested: Boolean = false

    fun configure(
        requested: Boolean,
        allowed: Set<String>,
    ) {
        suppressionRequested = requested
        allowedPackages = allowed
        active = requested
    }

    fun reset() {
        suppressionRequested = false
        allowedPackages = emptySet()
        active = false
    }
}

/** Union of excepted packages across automations, recursing into groups. */
fun exceptionPackages(automations: List<Automation>): Pair<Boolean, Set<String>> {
    var requested = false
    val allowed = mutableSetOf<String>()
    automations.forEach { automation ->
        automation.actions.forEach { action -> collectExceptions(action, allowed) { requested = true } }
    }
    return requested to allowed
}

private fun collectExceptions(
    action: Action,
    allowed: MutableSet<String>,
    markRequested: () -> Unit,
) {
    when (action) {
        is Action.DndExceptions -> {
            if (action.add) {
                markRequested()
                allowed += action.packageNames
            }
        }
        is Action.Group -> action.actions.forEach { collectExceptions(it, allowed, markRequested) }
        is Action.Conditional -> collectExceptions(action.ungatedSelf(), allowed, markRequested)
        else -> Unit
    }
}
