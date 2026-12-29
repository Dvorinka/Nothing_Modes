package com.tdvorak.nothingmodes.engine

import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.AutomationStatus
import com.tdvorak.nothingmodes.engine.model.AutomationType
import com.tdvorak.nothingmodes.engine.model.ChargerSource
import com.tdvorak.nothingmodes.engine.model.CreatedBy
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.runtime.QuickControlAction
import com.tdvorak.nothingmodes.engine.runtime.QuickControlBlock
import com.tdvorak.nothingmodes.engine.runtime.QuickControlPolicy
import com.tdvorak.nothingmodes.engine.runtime.QuickControlState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class QuickControlPolicyTest {
    private fun usbMode(
        id: String = "usb",
        status: AutomationStatus = AutomationStatus.ARMED,
        enabled: Boolean = true,
        quickAction: Boolean = true,
    ) = Automation(
        id = AutomationId(id),
        name = "USB desk",
        type = AutomationType.MODE,
        createdBy = CreatedBy.IMPORT,
        status = status,
        trigger = Trigger.ChargerConnected(
            connected = true,
            source = ChargerSource.USB,
            pauseUntilUnplugged = true,
        ),
        actions = listOf(Action.SetBrightness(26, restore = true)),
        enabled = enabled,
        quickAction = quickAction,
    )

    private fun state(
        approved: Boolean = true,
        enabled: Boolean = true,
        armed: Boolean = true,
        active: Boolean = false,
        snapshotsPending: Boolean = false,
        usbPower: Boolean = true,
        connectionPaused: Boolean = false,
        capabilityReady: Boolean = true,
    ) = QuickControlState(
        approved = approved,
        enabled = enabled,
        armed = armed,
        active = active,
        snapshotsPending = snapshotsPending,
        usbPower = usbPower,
        connectionPaused = connectionPaused,
        capabilityReady = capabilityReady,
    )

    @Test
    fun `only USB desk modes opted into quick actions are approved`() {
        assertTrue(QuickControlPolicy.isApproved(usbMode()))
        assertFalse(QuickControlPolicy.isApproved(usbMode(quickAction = false)))
        val manual = usbMode().copy(trigger = Trigger.Manual)
        assertFalse(QuickControlPolicy.isApproved(manual))
        val ordinaryCharger = usbMode().copy(
            trigger = Trigger.ChargerConnected(connected = true, source = ChargerSource.USB),
        )
        assertFalse(QuickControlPolicy.isApproved(ordinaryCharger))
    }

    @Test
    fun `state maps automation eligibility and connection state`() {
        val s = QuickControlPolicy.state(
            automation = usbMode(status = AutomationStatus.DISABLED, enabled = false),
            active = false,
            snapshotsPending = true,
            usbPower = true,
            connectionPaused = true,
            capabilityReady = false,
        )
        assertTrue(s.approved)
        assertFalse(s.enabled)
        assertFalse(s.armed)
        assertTrue(s.snapshotsPending)
        assertTrue(s.connectionPaused)
        assertFalse(s.capabilityReady)
    }

    @Test
    fun `idle ready mode offers only start and restore offers end and restore`() {
        assertEquals(listOf(QuickControlAction.START), QuickControlPolicy.allowedActions(state()))
        assertEquals(
            listOf(QuickControlAction.END, QuickControlAction.RESTORE_DISPLAY),
            QuickControlPolicy.allowedActions(state(active = true, snapshotsPending = true)),
        )
        assertEquals(emptyList<QuickControlAction>(), QuickControlPolicy.allowedActions(state(approved = false)))
        assertEquals(
            listOf(QuickControlAction.END, QuickControlAction.RESTORE_DISPLAY),
            QuickControlPolicy.allowedActions(state(active = false, snapshotsPending = true)),
        )
    }

    @Test
    fun `start blockers follow the precedence contract`() {
        assertEquals(QuickControlBlock.MODE_NOT_APPROVED, QuickControlPolicy.startBlocker(state(approved = false)))
        assertEquals(QuickControlBlock.MODE_DISABLED, QuickControlPolicy.startBlocker(state(enabled = false)))
        assertEquals(QuickControlBlock.MODE_DISABLED, QuickControlPolicy.startBlocker(state(armed = false)))
        assertEquals(QuickControlBlock.ALREADY_ACTIVE, QuickControlPolicy.startBlocker(state(active = true)))
        assertEquals(QuickControlBlock.RESTORE_REQUIRED, QuickControlPolicy.startBlocker(state(snapshotsPending = true)))
        assertEquals(QuickControlBlock.USB_POWER_REQUIRED, QuickControlPolicy.startBlocker(state(usbPower = false)))
        assertEquals(QuickControlBlock.CONNECTION_PAUSED, QuickControlPolicy.startBlocker(state(connectionPaused = true)))
        assertEquals(QuickControlBlock.CAPABILITY_MISSING, QuickControlPolicy.startBlocker(state(capabilityReady = false)))
        assertNull(QuickControlPolicy.startBlocker(state()))
    }
}
