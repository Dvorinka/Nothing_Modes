package com.tdvorak.nothingmodes.ui.screens

import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.AutomationStatus
import com.tdvorak.nothingmodes.engine.model.AutomationType
import com.tdvorak.nothingmodes.engine.model.CreatedBy
import com.tdvorak.nothingmodes.engine.model.Transition
import com.tdvorak.nothingmodes.engine.model.Trigger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedbackPayloadTest {
    @Test
    fun `plain feedback remains the user message`() {
        assertEquals("please add dark mode", feedbackPayload(null, "  please add dark mode  "))
    }

    @Test
    fun `diagnostic report can be sent without a note`() {
        assertEquals("Event: Action failed", feedbackPayload(" Event: Action failed ", ""))
    }

    @Test
    fun `diagnostic context stays visible before the user note`() {
        assertEquals(
            "Event: Action failed\n\nUser note:\nit happened at school",
            feedbackPayload("Event: Action failed", "it happened at school"),
        )
    }

    @Test
    fun `mode diagnostics include stable capabilities without configuration secrets`() {
        val automation =
            Automation(
                id = AutomationId("test-mode"),
                name = "School",
                type = AutomationType.MODE,
                createdBy = CreatedBy.USER,
                status = AutomationStatus.ARMED,
                trigger =
                    Trigger.Geofence(
                        lat = 50.1234,
                        lng = 14.5678,
                        radiusM = 100.0,
                        transition = Transition.ENTER,
                    ),
                actions = listOf(Action.SendSms(number = "+420123456789", text = "private message")),
            )

        val report = modeDiagnosticContext(automation, "LAST RUN BLOCKED", "conditions not met", emptyList())

        assertTrue(report.contains("trigger_geofence"))
        assertTrue(report.contains("action_send_sms"))
        assertFalse(report.contains("50.1234"))
        assertFalse(report.contains("14.5678"))
        assertFalse(report.contains("+420123456789"))
        assertFalse(report.contains("private message"))
    }
}
