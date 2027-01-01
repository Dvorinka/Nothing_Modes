package com.tdvorak.nothingmodes.engine.runtime

import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Names and ownership of currently active modes, published on every
 * activation edge.
 *
 * The persistent monitor renders the names into its ongoing notification —
 * the same notification Wear OS mirrors onto paired watches, which is the
 * only standard-Android wearable sync path there is (#77). Ownership data
 * lets notification posters suppress the duplicate card of a routine that an
 * active mode already represents. In-memory by design: after process death
 * the repost path republishes from Room before any mode could meaningfully
 * have changed.
 */
object ActiveModeState {
    private val _activeNames = MutableStateFlow<List<String>>(emptyList())
    val activeNames: StateFlow<List<String>> = _activeNames.asStateFlow()

    private val _routineIds = MutableStateFlow<Set<String>>(emptySet())
    val routineIds: StateFlow<Set<String>> = _routineIds.asStateFlow()

    fun isRoutineOwned(id: String): Boolean = id in _routineIds.value

    fun publish(
        names: List<String>,
        routineIds: Set<String> = emptySet(),
    ) {
        _activeNames.value = names
        _routineIds.value = routineIds
    }

    /**
     * Resolves which routines active modes run. Follows RunMode edges
     * recursively (through groups/wrappers) using the same depth cap as the
     * engine's activation planner.
     */
    suspend fun ownership(
        activeAutomations: List<Automation>,
        store: AutomationStore,
    ): Set<String> {
        val routineIds = mutableSetOf<String>()

        suspend fun collectRoutines(
            actions: List<Action>,
            depth: Int,
            seen: Set<String>,
        ) {
            for (action in actions) {
                when (action) {
                    is Action.RunMode -> {
                        val id = action.automationId
                        if (id.isBlank() || depth >= MAX_RUN_MODE_DEPTH || id in seen) continue
                        routineIds.add(id)
                        val target = store.get(AutomationId(id)) ?: continue
                        if (target.enabled) {
                            collectRoutines(target.actions, depth + 1, seen + id)
                        }
                    }
                    is Action.Group -> collectRoutines(action.actions, depth, seen)
                    is Action.Conditional -> collectRoutines(listOf(action.action), depth, seen)
                    is Action.WithPolicy -> collectRoutines(listOf(action.action), depth, seen)
                    else -> Unit
                }
            }
        }

        for (automation in activeAutomations) {
            val seen = setOf(automation.id.value)
            collectRoutines(automation.actions, depth = 0, seen = seen)
        }
        return routineIds
    }

    private const val MAX_RUN_MODE_DEPTH = 8
}
