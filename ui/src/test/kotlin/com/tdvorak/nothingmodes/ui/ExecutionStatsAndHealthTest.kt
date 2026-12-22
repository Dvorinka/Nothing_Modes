package com.tdvorak.nothingmodes.ui

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.tdvorak.nothingmodes.capabilities.DeviceCapabilities
import com.tdvorak.nothingmodes.capabilities.ShizukuCapabilityStatus
import com.tdvorak.nothingmodes.ui.screens.AuditEntry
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
    }

    @Test
    fun tryItNowStarterModeTriggersZeroPermissionHealthFailures() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val tryItNow = starterModes("UTC").first { it.automation.id.value == "starter-try-it" }.automation
        val caps =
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
                hasExactAlarm = false,
                hasWriteSettings = false,
                hasNotificationPolicyAccess = false,
                hasPostNotifications = false,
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
        val rows = permissionHealth(context, caps, listOf(tryItNow))
        val failing = rows.filter { it.isFailing }
        assertTrue("Expected no failing permissions for Try it now, got ${failing.map { it.label }}", failing.isEmpty())
    }
}
