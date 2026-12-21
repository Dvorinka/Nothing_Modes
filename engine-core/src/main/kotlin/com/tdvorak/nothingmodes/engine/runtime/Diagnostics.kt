package com.tdvorak.nothingmodes.engine.runtime

import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.actionDescription
import com.tdvorak.nothingmodes.engine.model.affectedSettings
import com.tdvorak.nothingmodes.engine.model.supportsRestore

/** Overlap between [target] and another enabled automation on the same setting keys. */
data class ConflictInfo(
    val otherId: AutomationId,
    val otherName: String,
    val otherPriority: Int,
    val keys: Set<String>,
    val wins: Boolean,
)

/** Side-effect-free conflict check across enabled automations. */
object ConflictResolver {
    fun findConflicts(
        target: Automation,
        allAutomations: List<Automation>,
    ): List<ConflictInfo> {
        val targetKeys = target.actions.flatMap { it.affectedSettings }.toSet()
        if (targetKeys.isEmpty()) return emptyList()
        return allAutomations
            .asSequence()
            .filter { it.id != target.id && it.enabled }
            .mapNotNull { other ->
                val overlap = targetKeys intersect other.actions.flatMap { it.affectedSettings }.toSet()
                if (overlap.isEmpty()) {
                    null
                } else {
                    // Matches Engine candidate ordering: higher priority wins; tie breaks on lower id value.
                    val wins =
                        when {
                            target.priority > other.priority -> true
                            target.priority < other.priority -> false
                            else -> target.id.value < other.id.value
                        }
                    ConflictInfo(
                        otherId = other.id,
                        otherName = other.name,
                        otherPriority = other.priority,
                        keys = overlap,
                        wins = wins,
                    )
                }
            }.sortedWith(compareByDescending<ConflictInfo> { it.otherPriority }.thenBy { it.otherName })
            .toList()
    }
}

enum class PlannedActionDisposition { APPLY, SKIPPED_GATE }

data class PlannedActionCheck(
    val index: Int,
    val action: Action,
    val description: String,
    val disposition: PlannedActionDisposition,
    val reason: String = "",
)

/** Complete side-effect-free evaluation of how an automation would behave right now. */
data class AutomationDiagnostics(
    val conditions: List<ConditionCheck>,
    val allConditionsMet: Boolean,
    val actions: List<PlannedActionCheck>,
    val affectedKeys: Set<String>,
    val restoredKeys: Set<String>,
    val conflicts: List<ConflictInfo>,
)
