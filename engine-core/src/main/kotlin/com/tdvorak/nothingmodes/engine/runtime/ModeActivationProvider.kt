package com.tdvorak.nothingmodes.engine.runtime

import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.AutomationId

/** Provides active mode IDs for DeviceState population. */
fun interface ModeActivationProvider {
    suspend fun activeModeIds(): List<String>

    /**
     * Fire-time action plans for active modes, keyed by mode id. Modes missing
     * here predate plan persistence and fall back to their current action list.
     */
    suspend fun activeEffectiveActions(): Map<String, List<Action>> = emptyMap()
}

object NoopModeActivationProvider : ModeActivationProvider {
    override suspend fun activeModeIds(): List<String> = emptyList()
}

/** Records mode activation/deactivation lifecycle for state queries. */
interface ModeActivationSink {
    suspend fun activate(
        automationId: AutomationId,
        atMillis: Long,
    )

    /** Records activation together with the action plan that passed its gates. */
    suspend fun activateWithActions(
        automationId: AutomationId,
        atMillis: Long,
        effectiveActions: List<Action>,
    ) = activate(automationId, atMillis)

    suspend fun deactivate(
        automationId: AutomationId,
        atMillis: Long,
    )
}

object NoopModeActivationSink : ModeActivationSink {
    override suspend fun activate(
        automationId: AutomationId,
        atMillis: Long,
    ) = Unit

    override suspend fun deactivate(
        automationId: AutomationId,
        atMillis: Long,
    ) = Unit
}
