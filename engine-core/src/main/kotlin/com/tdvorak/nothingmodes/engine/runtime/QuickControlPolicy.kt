package com.tdvorak.nothingmodes.engine.runtime

import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationStatus
import com.tdvorak.nothingmodes.engine.model.isUsbDeskMode

/** Narrow actions exposed for an approved USB desk mode. */
enum class QuickControlAction(val wire: String) {
    START("start"),
    END("end"),
    RESTORE_DISPLAY("restore_display"),
}

/** Snapshot used to decide which quick actions a mode currently allows. */
data class QuickControlState(
    val approved: Boolean,
    val enabled: Boolean,
    val armed: Boolean,
    val active: Boolean,
    val snapshotsPending: Boolean,
    val usbPower: Boolean,
    val connectionPaused: Boolean,
    val capabilityReady: Boolean,
)

/** Structured reasons a quick start cannot run. */
enum class QuickControlBlock(val code: String) {
    MODE_NOT_APPROVED("MODE_NOT_APPROVED"),
    MODE_DISABLED("MODE_DISABLED"),
    ALREADY_ACTIVE("ALREADY_ACTIVE"),
    RESTORE_REQUIRED("RESTORE_REQUIRED"),
    USB_POWER_REQUIRED("USB_POWER_REQUIRED"),
    CONNECTION_PAUSED("CONNECTION_PAUSED"),
    CAPABILITY_MISSING("CAPABILITY_MISSING"),
}

/**
 * Shared, pure policy for the debug quick-control bridge. Keeping approval and
 * blockers here means the Android transport and unit tests use one contract.
 */
object QuickControlPolicy {
    fun isApproved(automation: Automation): Boolean =
        automation.isUsbDeskMode && automation.quickAction

    fun state(
        automation: Automation,
        active: Boolean,
        snapshotsPending: Boolean,
        usbPower: Boolean,
        connectionPaused: Boolean,
        capabilityReady: Boolean,
    ): QuickControlState =
        QuickControlState(
            approved = isApproved(automation),
            enabled = automation.enabled,
            armed = automation.status == AutomationStatus.ARMED,
            active = active,
            snapshotsPending = snapshotsPending,
            usbPower = usbPower,
            connectionPaused = connectionPaused,
            capabilityReady = capabilityReady,
        )

    fun allowedActions(state: QuickControlState): List<QuickControlAction> {
        if (!state.approved) return emptyList()
        val actions = mutableListOf<QuickControlAction>()
        if (startBlocker(state) == null) actions += QuickControlAction.START
        if (state.active || state.snapshotsPending) {
            actions += QuickControlAction.END
            actions += QuickControlAction.RESTORE_DISPLAY
        }
        return actions
    }

    /** First condition that blocks a start, or null when start is allowed. */
    fun startBlocker(state: QuickControlState): QuickControlBlock? =
        when {
            !state.approved -> QuickControlBlock.MODE_NOT_APPROVED
            !state.enabled || !state.armed -> QuickControlBlock.MODE_DISABLED
            state.active -> QuickControlBlock.ALREADY_ACTIVE
            state.snapshotsPending -> QuickControlBlock.RESTORE_REQUIRED
            !state.usbPower -> QuickControlBlock.USB_POWER_REQUIRED
            state.connectionPaused -> QuickControlBlock.CONNECTION_PAUSED
            !state.capabilityReady -> QuickControlBlock.CAPABILITY_MISSING
            else -> null
        }
}
