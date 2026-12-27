package com.tdvorak.nothingmodes.ui.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import com.tdvorak.nothingmodes.capabilities.CapabilityResolver
import com.tdvorak.nothingmodes.capabilities.DeviceCapabilities
import com.tdvorak.nothingmodes.capabilities.ShizukuCapabilityStatus
import com.tdvorak.nothingmodes.engine.model.CapabilityIds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SystemSettingsTest {
    private val base: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `missing exact alarm settings falls back instead of throwing`() {
        val exactAlarm = "android.settings.REQUEST_SCHEDULE_EXACT_ALARM"
        val context = RecordingContext(base, failActions = setOf(exactAlarm))

        val opened = openSystemSettings(context, Intent(exactAlarm))

        assertTrue(opened)
        assertEquals(listOf(exactAlarm, Settings.ACTION_SETTINGS), context.startedActions)
    }

    @Test
    fun `working settings intent does not open the fallback`() {
        val context = RecordingContext(base, failActions = emptySet())

        val opened = openSystemSettings(context, Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))

        assertTrue(opened)
        assertEquals(listOf(Settings.ACTION_USAGE_ACCESS_SETTINGS), context.startedActions)
    }

    @Test
    fun `failure to open even generic settings is reported`() {
        val context = RecordingContext(base, failActions = setOf(Settings.ACTION_SETTINGS))

        val opened = openSystemSettings(context, Intent(Settings.ACTION_SETTINGS))

        assertFalse(opened)
        assertEquals(listOf(Settings.ACTION_SETTINGS), context.startedActions)
    }

    @Test
    fun `catalog fixes disclose special access and fall back on missing OEM screens`() {
        val context = RecordingContext(base, failActions = setOf(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        val missing = mapOf(
            CapabilityIds.TRIGGER_APP_CLOSED to "usage",
            CapabilityIds.ACTION_SET_FONT_SCALE to "write",
            CapabilityIds.TRIGGER_MEDIA_TRACK to "listener",
        )
        val gaps = capabilityGaps(context, missing, DeviceCapabilities())
        assertTrue(gaps.all { it.disclosure != null && it.fixLabel != null })
        gaps.forEach { it.onFix() }
        assertEquals(
            listOf(
                Settings.ACTION_USAGE_ACCESS_SETTINGS,
                Settings.ACTION_SETTINGS,
                Settings.ACTION_MANAGE_WRITE_SETTINGS,
                Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS,
            ),
            context.startedActions,
        )
    }

    @Test
    fun `missing hardware never offers a permission fix`() {
        val missing = mapOf(CapabilityIds.ACTION_CONNECT_BLUETOOTH_DEVICE to "Bluetooth")
        val gap = capabilityGaps(base, missing, DeviceCapabilities()).single()
        assertTrue(gap.fixLabel == null && gap.disclosure == null)
        val fixable = capabilityGaps(base, missing, DeviceCapabilities(hasBluetooth = true)).single()
        assertTrue(fixable.fixLabel != null && fixable.disclosure != null)
    }

    @Test
    fun `a granted Shizuku badge cannot hide a missing write grant`() {
        val caps = DeviceCapabilities(shizukuStatus = ShizukuCapabilityStatus.AUTHORIZED)
        val required = setOf(CapabilityIds.ACTION_SET_AOD, CapabilityIds.SHIZUKU_REQUIRED)
        val resolution = CapabilityResolver(caps, base).resolve("", required)
        assertEquals(resolution.missingReasons.getValue(CapabilityIds.ACTION_SET_AOD), missingCapabilityHint(resolution, "", base))
    }

    private class RecordingContext(
        base: Context,
        private val failActions: Set<String>,
    ) : ContextWrapper(base) {
        val startedActions = mutableListOf<String?>()

        override fun startActivity(intent: Intent) {
            startedActions += intent.action
            if (intent.action in failActions) throw ActivityNotFoundException(intent.action)
        }
    }
}
