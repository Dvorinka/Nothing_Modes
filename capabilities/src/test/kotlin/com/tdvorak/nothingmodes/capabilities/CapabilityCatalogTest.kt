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
    fun `interval and settings shortcuts need no shell but force stop does`() {
        val missing = CapabilityResolver(DeviceCapabilities(shizukuStatus = ShizukuCapabilityStatus.NOT_INSTALLED))
        assertTrue(missing.resolve("", setOf(CapabilityIds.TRIGGER_INTERVAL, CapabilityIds.ACTION_OPEN_SETTINGS_SCREEN)).canRun)
        val stop = setOf(CapabilityIds.ACTION_FORCE_STOP_APP, CapabilityIds.SHIZUKU_REQUIRED)
        assertFalse(missing.resolve("", stop).canRun)
        assertTrue(CapabilityResolver(everything()).resolve("", stop).canRun)
    }

    @Test
    fun `Nothing OS settings need both a compatible device and Shizuku`() {
        val samsung = DeviceCapabilities(
            deviceModel = "SM-A336B",
            androidVersion = 36,
            shizukuStatus = ShizukuCapabilityStatus.AUTHORIZED,
        )
        val feature = setOf(CapabilityIds.ACTION_SET_NOTHING_FEATURE)
        assertFalse(CapabilityResolver(samsung).resolve("", feature).canRun)
        assertTrue(CapabilityResolver(samsung).resolve("", setOf(CapabilityIds.ACTION_LAUNCH_APP)).canRun)
        val nothing = samsung.copy(isNothingDevice = true)
        assertTrue(CapabilityResolver(nothing).resolve("", feature).canRun)
        assertFalse(CapabilityResolver(nothing.copy(shizukuStatus = ShizukuCapabilityStatus.NOT_INSTALLED)).resolve("", feature).canRun)
    }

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
