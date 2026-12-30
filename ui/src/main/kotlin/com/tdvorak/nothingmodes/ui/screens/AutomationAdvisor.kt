package com.tdvorak.nothingmodes.ui.screens

import android.content.Context
import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationType
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.model.affectedSettings
import com.tdvorak.nothingmodes.engine.model.hasStateLifecycle
import com.tdvorak.nothingmodes.engine.model.supportsRestore
import com.tdvorak.nothingmodes.engine.model.ungatedSelf
import com.tdvorak.nothingmodes.strings.R as StringsR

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
    context: Context? = null,
): TypeAdvice = adviseAutomationType(listOf(trigger), endActions, context)

/** Multi-trigger variant: any stateful trigger makes the automation a Mode. */
fun adviseAutomationType(
    triggers: List<Trigger>,
    endActions: List<Action>,
    context: Context? = null,
): TypeAdvice =
    when {
        triggers.any { it.hasStateLifecycle } ->
            TypeAdvice(
                AutomationType.MODE,
                context?.getString(StringsR.string.advise_state_mode)
                    ?: "Auto-detected Mode - the trigger holds a state, so the mode stays active and ends itself.",
            )
        endActions.isNotEmpty() ->
            TypeAdvice(
                AutomationType.MODE,
                context?.getString(StringsR.string.advise_end_mode)
                    ?: "Auto-detected Mode - end actions define lifecycle work for when it stops.",
            )
        triggers.any { it is Trigger.TimeWindow } ->
            TypeAdvice(
                AutomationType.MODE,
                context?.getString(StringsR.string.advise_window_mode)
                    ?: "Auto-detected Mode - a time window turns it on and off automatically.",
            )
        else ->
            TypeAdvice(
                AutomationType.ROUTINE,
                context?.getString(StringsR.string.advise_routine)
                    ?: "Auto-detected Routine - a one-shot trigger with steps; it runs once and stops.",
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
    context: Context? = null,
): SplitSuggestion? {
    val reusable = actions.count { it !is Action.RunMode }
    if (reusable < 2) return null
    // A routine shorter than three steps is already the reusable unit.
    if (type == AutomationType.ROUTINE && reusable < 3) return null
    val baseName = name.ifBlank { context?.getString(StringsR.string.state_untitled) ?: "Untitled" }
    val noun =
        if (type == AutomationType.ROUTINE) {
            context?.getString(StringsR.string.split_noun_routine) ?: "routine"
        } else {
            context?.getString(StringsR.string.split_noun_mode) ?: "mode"
        }
    return SplitSuggestion(
        routineName = context?.getString(StringsR.string.split_steps_name, baseName) ?: "$baseName steps",
        detail =
            context?.getString(StringsR.string.split_detail, reusable, noun)
                ?: "$reusable steps can live in one reusable Routine. This $noun then calls it " +
                    "with a single Run routine step - edit it once and every caller picks it up.",
        actionCount = reusable,
    )
}

/** Convenience for detail screens holding a saved automation. */
fun splitSuggestion(
    automation: Automation,
    context: Context? = null,
): SplitSuggestion? = splitSuggestion(automation.name, automation.actions, automation.type, context)

/**
 * Counts restoring settings hidden behind Run automation steps. After a smart
 * split the wrapper only shows a Run step; the end section uses this to explain
 * that the linked routine still restores its settings when the wrapper ends.
 */
fun linkedRoutineRestoreCount(
    actions: List<Action>,
    automations: List<Automation>,
): Int {
    val byId = automations.associateBy { it.id.value }
    fun expand(
        list: List<Action>,
        seen: Set<String>,
    ): List<Action> =
        list.flatMap { action ->
            when (val unwrapped = action.ungatedSelf()) {
                is Action.RunMode -> {
                    val id = unwrapped.automationId
                    val target = if (id.isBlank() || id in seen) null else byId[id]
                    if (target != null && target.enabled) expand(target.actions, seen + id) else emptyList()
                }
                is Action.Group -> expand(unwrapped.actions, seen)
                else -> listOf(action)
            }
        }
    return expand(actions, emptySet())
        .filter { it.supportsRestore }
        .flatMap { it.affectedSettings }
        .toSet()
        .size
}
