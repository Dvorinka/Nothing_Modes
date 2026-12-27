package com.tdvorak.nothingmodes.capabilities

import com.tdvorak.nothingmodes.engine.model.CapabilityIds
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CapabilityCatalogTest {
    private fun everything() =
        DeviceCapabilities(
            hasWifi = true,
            hasBluetooth = true,
            hasLocation = true,
            hasLocationPermission = true,
            hasCoarseLocationPermission = true,
            hasBackgroundLocationPermission = true,
            hasNotificationPolicyAccess = true,
            hasWriteSettings = true,
            hasNotificationListenerAccess = true,
            hasUsageAccess = true,
            hasFlashlight = true,
            hasVibrator = true,
            hasAccelerometer = true,
            hasPostNotifications = true,
            hasGlyphLightStripe = true,
            hasGlyphMatrix = true,
            shizukuStatus = ShizukuCapabilityStatus.AUTHORIZED,
            hasTelephony = true,
            hasActiveDeviceAdmin = true,
            hasReadCalendar = true,
            hasReceiveSms = true,
            hasSendSms = true,
            hasReadPhoneState = true,
            hasReadCallLog = true,
        )

    @Test
    fun `previously unregistered supported actions resolve cleanly`() {
        val ids =
            setOf(
                CapabilityIds.ACTION_TEXT_TRANSFORM,
                CapabilityIds.ACTION_APP_PAIR,
                CapabilityIds.ACTION_HOME_SHORTCUT,
                CapabilityIds.ACTION_QS_TILE,
                CapabilityIds.ACTION_DND_EXCEPTIONS,
                CapabilityIds.ACTION_APP_USAGE_LIMITS,
                CapabilityIds.ACTION_PERIODIC_CLEANUP,
                CapabilityIds.TRIGGER_SHAKE,
            )
        val resolution = CapabilityResolver(everything()).resolve("catalog-test", ids)
        assertTrue(resolution.missing.toString(), resolution.canRun)
    }

    @Test
    fun `catalog is the only lookup path for unknown ids`() {
        assertNotNull(CapabilityCatalog.ruleFor(CapabilityIds.TRIGGER_SHAKE))
        assertFalse(
            CapabilityResolver(everything().copy(hasAccelerometer = false))
                .resolve("catalog-test", setOf(CapabilityIds.TRIGGER_SHAKE))
                .canRun,
        )
    }
}
