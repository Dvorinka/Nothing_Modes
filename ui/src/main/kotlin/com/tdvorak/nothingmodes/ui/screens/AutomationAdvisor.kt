package com.tdvorak.nothingmodes.ui.screens

import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationType
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.model.hasStateLifecycle

/** Why a trigger/end-action shape looks like a Mode or a Routine. */
data class TypeAdvice(
    val type: AutomationType,
    val reason: String,
)

/**
 * Separates "Auto" from the user's explicit Mode/Routine pick. Auto-detection
 * is deterministic and explainable so the builder can show why it guessed.
 */
fun adviseAutomationType(
    trigger: Trigger,
    endActions: List<Action>,
): TypeAdvice =
    when {
        trigger.hasStateLifecycle ->
            TypeAdvice(
                AutomationType.MODE,
                "Auto-detected Mode — the trigger holds a state, so the mode stays active and ends itself.",
            )
        endActions.isNotEmpty() ->
            TypeAdvice(
                AutomationType.MODE,
                "Auto-detected Mode — end actions define lifecycle work for when it stops.",
            )
        trigger is Trigger.TimeWindow ->
            TypeAdvice(
                AutomationType.MODE,
                "Auto-detected Mode — a time window turns it on and off automatically.",
            )
        else ->
            TypeAdvice(
                AutomationType.ROUTINE,
                "Auto-detected Routine — a one-shot trigger with steps; it runs once and stops.",
            )
    }

/** A suggestion to extract the steps into a reusable Routine. */
data class SplitSuggestion(
    val routineName: String,
    val detail: String,
    val actionCount: Int,
)

/**
 * Smart split detector. A Mode or longer Routine whose steps can be reused
 * elsewhere is offered as a one-tap extraction into a Routine; a wrapper that
 * already just calls a routine is never suggested again.
 */
fun splitSuggestion(
    name: String,
    actions: List<Action>,
    type: AutomationType? = null,
): SplitSuggestion? {
    val reusable = actions.count { it !is Action.RunMode }
    if (reusable < 2) return null
    // A routine shorter than three steps is already the reusable unit.
    if (type == AutomationType.ROUTINE && reusable < 3) return null
    val noun = if (type == AutomationType.ROUTINE) "routine" else "mode"
    return SplitSuggestion(
        routineName = "${name.ifBlank { "Untitled" }} steps",
        detail =
            "$reusable steps can live in one reusable Routine. This $noun then calls it " +
                "with a single Run routine step — edit it once and every caller picks it up.",
        actionCount = reusable,
    )
}

/** Convenience for detail screens holding a saved automation. */
fun splitSuggestion(automation: Automation): SplitSuggestion? =
    splitSuggestion(automation.name, automation.actions, automation.type)
