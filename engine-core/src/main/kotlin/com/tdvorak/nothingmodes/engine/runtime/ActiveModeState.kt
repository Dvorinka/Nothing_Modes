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
 * lets notification posters suppress duplicate routine/Ultra Dim cards while
 * an active mode already represents them. In-memory by design: after process
 * death the repost path republishes from Room before any mode could
 * meaningfully have changed.
 */
object ActiveModeState {
    data class Ownership(
        val routineIds: Set<String> = emptySet(),
        val ultraDimOwned: Boolean = false,
    )

    private val _activeNames = MutableStateFlow<List<String>>(emptyList())
    val activeNames: StateFlow<List<String>> = _activeNames.asStateFlow()

    private val _routineIds = MutableStateFlow<Set<String>>(emptySet())
    val routineIds: StateFlow<Set<String>> = _routineIds.asStateFlow()

    private val _ultraDimOwned = MutableStateFlow(false)
    val ultraDimOwned: StateFlow<Boolean> = _ultraDimOwned.asStateFlow()

    fun isRoutineOwned(id: String): Boolean = id in _routineIds.value

    fun isUltraDimOwned(): Boolean = _ultraDimOwned.value

    fun publish(
        names: List<String>,
        routineIds: Set<String> = emptySet(),
        ultraDimOwned: Boolean = false,
    ) {
        _activeNames.value = names
        _routineIds.value = routineIds
        _ultraDimOwned.value = ultraDimOwned
    }

    /**
     * Resolves which routines and features active modes own. Follows RunMode
     * edges recursively (through groups/wrappers) using the same depth cap as
     * the engine's activation planner.
     */
    suspend fun ownership(
        activeAutomations: List<Automation>,
        effectivePlans: Map<String, List<Action>>,
        store: AutomationStore,
    ): Ownership {
        val routineIds = mutableSetOf<String>()
        var ultraDimOwned = false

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

        suspend fun hasUltraDim(
            actions: List<Action>,
            depth: Int,
            seen: Set<String>,
        ): Boolean {
            for (action in actions) {
                when (action) {
                    is Action.SetUltraDim -> if (action.percent > 0) return true
                    is Action.RunMode -> {
                        val id = action.automationId
                        if (id.isBlank() || depth >= MAX_RUN_MODE_DEPTH || id in seen) continue
                        val target = store.get(AutomationId(id)) ?: continue
                        if (target.enabled && hasUltraDim(target.actions, depth + 1, seen + id)) return true
                    }
                    is Action.Group -> if (hasUltraDim(action.actions, depth, seen)) return true
                    is Action.Conditional -> if (hasUltraDim(listOf(action.action), depth, seen)) return true
                    is Action.WithPolicy -> if (hasUltraDim(listOf(action.action), depth, seen)) return true
                    else -> Unit
                }
            }
            return false
        }

        for (automation in activeAutomations) {
            val seen = setOf(automation.id.value)
            collectRoutines(automation.actions, depth = 0, seen = seen)
            val plan = effectivePlans[automation.id.value]
            if (plan != null) {
                if (hasUltraDim(plan, depth = 0, seen = seen)) ultraDimOwned = true
            } else if (hasUltraDim(automation.actions, depth = 0, seen = seen)) {
                ultraDimOwned = true
            }
        }
        return Ownership(routineIds, ultraDimOwned)
    }

    private const val MAX_RUN_MODE_DEPTH = 8
}
