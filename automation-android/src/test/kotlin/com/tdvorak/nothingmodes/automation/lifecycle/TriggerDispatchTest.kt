package com.tdvorak.nothingmodes.automation.lifecycle

import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.AutomationStatus
import com.tdvorak.nothingmodes.engine.model.AutomationType
import com.tdvorak.nothingmodes.engine.model.CreatedBy
import com.tdvorak.nothingmodes.engine.model.Trigger
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TriggerDispatchTest {
    @Test
    fun `no battery triggers means battery broadcasts do not wake the service`() {
        assertFalse(TriggerDispatch.needsBatteryEvents(emptyList()))
        assertFalse(
            TriggerDispatch.needsBatteryEvents(
                listOf(automation(Trigger.Time(cron = "0 9 * * *", tz = "UTC"))),
            ),
        )
    }

    @Test
    fun `battery level trigger in start additional or end trigger needs battery events`() {
        assertTrue(TriggerDispatch.needsBatteryEvents(listOf(automation(Trigger.BatteryLevel(20)))))
        assertTrue(
            TriggerDispatch.needsBatteryEvents(
                listOf(
                    automation(Trigger.Manual, additional = listOf(Trigger.BatteryLevel(80))),
                ),
            ),
        )
        assertTrue(
            TriggerDispatch.needsBatteryEvents(
                listOf(
                    automation(Trigger.Manual, end = Trigger.BatteryLevel(100)),
                ),
            ),
        )
    }

    private fun automation(
        trigger: Trigger,
        additional: List<Trigger> = emptyList(),
        end: Trigger? = null,
    ): Automation =
        Automation(
            id = AutomationId("a"),
            name = "A",
            type = AutomationType.ROUTINE,
            createdBy = CreatedBy.USER,
            status = AutomationStatus.ARMED,
            trigger = trigger,
            actions = listOf(Action.ShowToast("hi")),
            additionalTriggers = additional,
            endTrigger = end,
        )
}
