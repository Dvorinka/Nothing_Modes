package com.tdvorak.nothingmodes.ui

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.tdvorak.nothingmodes.capabilities.DeviceCapabilities
import com.tdvorak.nothingmodes.capabilities.ShizukuCapabilityStatus
import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.AutomationStatus
import com.tdvorak.nothingmodes.engine.model.AutomationType
import com.tdvorak.nothingmodes.engine.model.CreatedBy
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.ui.screens.AuditEntry
import com.tdvorak.nothingmodes.ui.screens.auditKindExplanation
import com.tdvorak.nothingmodes.ui.screens.auditKindLabel
import com.tdvorak.nothingmodes.ui.screens.computeExecutionStats
import com.tdvorak.nothingmodes.ui.screens.isReportableAuditEvent
import com.tdvorak.nothingmodes.ui.screens.starterModes
import com.tdvorak.nothingmodes.ui.util.isFailing
import com.tdvorak.nothingmodes.ui.util.permissionHealth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExecutionStatsAndHealthTest {
    @Test
    fun executionStatsCountUnlockReplaysAndIgnoreAlreadyActiveNoise() {
        val entries =
            listOf(
                AuditEntry("a", "FIRED", 1L, ""),
                AuditEntry("a", "ACTION_REPLAYED", 2L, ""),
                AuditEntry("a", "ACTION_REPLAYED", 3L, ""),
                AuditEntry("a", "SUPPRESSED_DUPLICATE", 4L, "already_active"),
                AuditEntry("a", "ACTION_FAILED", 5L, "boom"),
            )
        val stats = computeExecutionStats(entries)
        assertEquals(4, stats.totalEvents)
        assertEquals(1, stats.errorCount)
        assertEquals(0.75f, stats.successRate, 0.001f)
        assertEquals("Already active - duplicate edge ignored", auditKindLabel("SUPPRESSED_DUPLICATE", "already_active"))
        assertFalse(isReportableAuditEvent("SUPPRESSED_DUPLICATE", "already_active"))
        assertTrue(isReportableAuditEvent("SUPPRESSED_DUPLICATE", "other"))
        assertEquals(
            "Re-asserted after unlock",
            auditKindLabel("ACTION_REPLAYED", "reassert: WI-FI: OFF"),
        )
        assertTrue(
            auditKindExplanation("ACTION_REPLAYED", detail = "reassert: WI-FI: OFF")
                .contains("re-applied"),
        )
        assertEquals(
            "Replayed after unlock",
            auditKindLabel("ACTION_REPLAYED", "unlock replay: Open app"),
        )
    }

    @Test
    fun tryItNowStarterModeTriggersZeroPermissionHealthFailures() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val tryItNow = starterModes("UTC").first { it.automation.id.value == "starter-try-it" }.automation
        val rows = permissionHealth(context, deviceCapabilities(), listOf(tryItNow))
        val failing = rows.filter { it.isFailing }
        assertTrue("Expected no failing permissions for Try it now, got ${failing.map { it.label }}", failing.isEmpty())
    }

    @Test
    fun backgroundModesTreatBatteryAndStatusNotificationsAsOptional() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val automation =
            automation(
                id = "time-vibrate",
                trigger = Trigger.Time(cron = "0 9 * * *", tz = "UTC"),
                actions = listOf(Action.Vibrate(durationMs = 100)),
            )
        val rows = permissionHealth(context, deviceCapabilities(hasExactAlarm = true), listOf(automation))
        val battery = rows.first { it.label == "Battery optimization" }
        val notifications = rows.first { it.label == "Post notifications" }
        assertTrue(automation.name in battery.affectedModes)
        assertTrue(automation.name in notifications.affectedModes)
        assertFalse(battery.isFailing)
        assertFalse(notifications.isFailing)
    }

    @Test
    fun showNotificationActionKeepsPostNotificationGrantBlocking() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val automation =
            automation(
                id = "time-notify",
                trigger = Trigger.Time(cron = "0 9 * * *", tz = "UTC"),
                actions = listOf(Action.ShowNotification(title = "Done", text = "Automation finished")),
            )
        val rows = permissionHealth(context, deviceCapabilities(hasExactAlarm = true), listOf(automation))
        val notifications = rows.first { it.label == "Post notifications" }
        assertEquals(listOf(automation.name), notifications.affectedModes)
        assertTrue(notifications.isFailing)
    }

    @Test
    fun permissionHealthIncludesEndTriggersAndIgnoresDisabledModes() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val mode = automation("close", Trigger.Immediate, emptyList()).copy(endTrigger = Trigger.AppClosed("example"))
        val disabled = mode.copy(name = "disabled", enabled = false)
        val rows = permissionHealth(context, deviceCapabilities(), listOf(mode, disabled))
        assertEquals(listOf(mode.name), rows.single { it.label == "Usage access" }.affectedModes)
    }

    @Test
    fun cleanupWithUsageAccessDoesNotRequireNotificationAccess() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val mode = automation("cleanup", Trigger.Immediate, listOf(Action.PeriodicCleanup()))
        val rows = permissionHealth(context, deviceCapabilities().copy(hasUsageAccess = true), listOf(mode))
        assertFalse(rows.single { it.label == "Notification listener" }.isFailing)
    }

    private fun automation(
        id: String,
        trigger: Trigger,
        actions: List<Action>,
    ): Automation =
        Automation(
            id = AutomationId(id),
            name = id,
            type = AutomationType.ROUTINE,
            createdBy = CreatedBy.USER,
            status = AutomationStatus.ARMED,
            trigger = trigger,
            actions = actions,
        )

    private fun deviceCapabilities(
        hasExactAlarm: Boolean = false,
        hasPostNotifications: Boolean = false,
    ): DeviceCapabilities =
        DeviceCapabilities(
            hasWifi = true,
            hasBluetooth = true,
            hasFlashlight = true,
            hasVibrator = true,
            hasLocation = true,
            hasGlyphLightStripe = false,
            hasGlyphMatrix = false,
            shizukuStatus = ShizukuCapabilityStatus.NOT_INSTALLED,
            androidVersion = 34,
            hasExactAlarm = hasExactAlarm,
            hasWriteSettings = false,
            hasNotificationPolicyAccess = false,
            hasPostNotifications = hasPostNotifications,
            hasLocationPermission = false,
            hasCoarseLocationPermission = false,
            hasBackgroundLocationPermission = false,
            hasUsageAccess = false,
            hasOverlayPermission = false,
            hasNotificationListenerAccess = false,
            hasBluetoothConnect = false,
            hasReadPhoneState = false,
            hasReadCallLog = false,
            hasReceiveSms = false,
            hasSendSms = false,
            hasReadCalendar = false,
            hasMediaImages = false,
            hasActiveDeviceAdmin = false,
        )
}
