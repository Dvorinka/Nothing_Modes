package com.tdvorak.nothingmodes.automation.notification

import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.tdvorak.nothingmodes.automation.lifecycle.AutomationService
import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.AutomationStatus
import com.tdvorak.nothingmodes.engine.model.AutomationType
import com.tdvorak.nothingmodes.engine.model.CreatedBy
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.runtime.ActionResult
import com.tdvorak.nothingmodes.engine.runtime.FireOutcome
import com.tdvorak.nothingmodes.engine.runtime.TriggerEvent
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReportOutcomesNotificationTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val notificationManager = context.getSystemService(NotificationManager::class.java)

    @After
    fun clearNotifications() {
        notificationManager.cancelAll()
        com.tdvorak.nothingmodes.engine.runtime.ActiveModeState.publish(emptyList())
    }

    @Test
    fun `nested routine run posts no duplicate controls or confirm notification`() {
        val routine = routine()
        val outcome =
            FireOutcome(
                automation = routine,
                actions = routine.actions,
                results = listOf(ActionResult.Success),
                eventId = "ev",
                executionId = "exec",
                isNestedRun = true,
            )

        AutomationService.reportOutcomes(
            context,
            TriggerEvent.ManualFired("ev", routine.id, chainDepth = 1),
            listOf(outcome),
        )

        assertTrue(shadowOf(notificationManager).allNotifications.isEmpty())
    }

    @Test
    fun `top-level routine run keeps its own controls notification`() {
        val routine = routine()
        val outcome =
            FireOutcome(
                automation = routine,
                actions = routine.actions,
                results = listOf(ActionResult.Success),
                eventId = "ev",
                executionId = "exec",
            )

        AutomationService.reportOutcomes(
            context,
            TriggerEvent.ManualFired("ev", routine.id),
            listOf(outcome),
        )

        val notifications = shadowOf(notificationManager).allNotifications
        assertEquals(2, notifications.size)
        assertTrue(notifications.any { it.channelId == ModeNotificationHelper.CONTROLS_CHANNEL_ID })
    }

    @Test
    fun `routine owned by an active mode suppresses its confirm and controls cards`() {
        val routine = routine()
        com.tdvorak.nothingmodes.engine.runtime.ActiveModeState.publish(
            names = listOf("Sleep"),
            routineIds = setOf(routine.id.value),
        )
        val outcome =
            FireOutcome(
                automation = routine,
                actions = routine.actions,
                results = listOf(ActionResult.Success),
                eventId = "ev",
                executionId = "exec",
            )

        AutomationService.reportOutcomes(
            context,
            TriggerEvent.ManualFired("ev", routine.id),
            listOf(outcome),
        )

        assertTrue(shadowOf(notificationManager).allNotifications.isEmpty())
    }

    private fun routine(): Automation =
        Automation(
            id = AutomationId("routine-steps"),
            name = "Mode steps",
            type = AutomationType.ROUTINE,
            createdBy = CreatedBy.USER,
            status = AutomationStatus.ARMED,
            trigger = Trigger.Manual,
            actions = listOf(Action.ShowToast("hi")),
        )
}
