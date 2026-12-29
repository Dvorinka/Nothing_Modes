package com.tdvorak.nothingmodes.automation.notification

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import androidx.test.core.app.ApplicationProvider
import com.tdvorak.nothingmodes.automation.lifecycle.AutomationService
import com.tdvorak.nothingmodes.automation.lifecycle.ModeControlsReceiver
import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.AutomationStatus
import com.tdvorak.nothingmodes.engine.model.AutomationType
import com.tdvorak.nothingmodes.engine.model.ChargerSource
import com.tdvorak.nothingmodes.engine.model.CreatedBy
import com.tdvorak.nothingmodes.engine.model.DndMode
import com.tdvorak.nothingmodes.engine.model.NotifyRule
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.strings.R as StringsR
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ModeNotificationHelperTest {
    private val app: Application = ApplicationProvider.getApplicationContext()
    private val notificationManager = app.getSystemService(NotificationManager::class.java)
    private val helper = ModeNotificationHelper(app)

    @Before
    fun allowNotifications() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    }

    private fun usbMode(id: String = "usb-desk") = Automation(
        id = AutomationId(id),
        name = "USB desk",
        type = AutomationType.MODE,
        createdBy = CreatedBy.IMPORT,
        status = AutomationStatus.ARMED,
        trigger = Trigger.ChargerConnected(
            connected = true,
            source = ChargerSource.USB,
            pauseUntilUnplugged = true,
        ),
        actions = listOf(Action.SetBrightness(26, restore = true)),
        notifyRules = listOf(NotifyRule.Controls),
    )

    private fun windowedMode(id: String = "window") = Automation(
        id = AutomationId(id),
        name = "Windowed",
        type = AutomationType.MODE,
        createdBy = CreatedBy.USER,
        status = AutomationStatus.ARMED,
        trigger = Trigger.TimeWindow("22:00", "07:00", "Europe/Prague"),
        actions = listOf(Action.SetDnd(DndMode.PRIORITY)),
        notifyRules = listOf(NotifyRule.Controls),
    )

    @Test
    fun `USB desk controls expose one-tap restore and stop without clock pause`() {
        helper.postControls(usbMode(), ongoing = true)
        val notification = shadowOf(notificationManager).allNotifications.single()
        val titles = notification.actions.map { it.title.toString() }
        assertTrue(titles.contains(app.getString(StringsR.string.usb_desk_restore)))
        assertTrue(titles.contains(app.getString(StringsR.string.cfg_policy_stop)))
        assertFalse(titles.contains(app.getString(StringsR.string.notif_action_pause_runs)))
        assertFalse(titles.contains(app.getString(StringsR.string.notif_action_end_now)))

        val restore = notification.actions.first { it.title.toString() == app.getString(StringsR.string.usb_desk_restore) }
        val intent = shadowOf(restore.actionIntent).savedIntent
        assertEquals(ModeControlsReceiver.ACTION_END_NOW, intent.action)
        assertEquals(usbMode().id.value, intent.getStringExtra(AutomationService.EXTRA_MANUAL_ID))
    }

    @Test
    fun `non-USB lifecycle controls keep pause and end-now actions`() {
        helper.postControls(windowedMode(), ongoing = true)
        val notification = shadowOf(notificationManager).allNotifications.single()
        val titles = notification.actions.map { it.title.toString() }
        assertTrue(titles.contains(app.getString(StringsR.string.notif_action_pause_runs)))
        assertTrue(titles.contains(app.getString(StringsR.string.cfg_policy_stop)))
        assertTrue(titles.contains(app.getString(StringsR.string.notif_action_end_now)))
        assertFalse(titles.contains(app.getString(StringsR.string.usb_desk_restore)))
    }

    @Test
    fun `USB restore-needed notification wires retry to manual restore receiver`() {
        helper.postRestoreNeeded(usbMode(), setOf("screen_brightness", "screen_brightness_mode"))
        val notification = shadowOf(notificationManager).allNotifications.single()
        val restore = notification.actions.first { it.title.toString() == app.getString(StringsR.string.usb_desk_restore) }
        val intent = shadowOf(restore.actionIntent).savedIntent
        assertEquals(ModeControlsReceiver.ACTION_END_NOW, intent.action)
        assertEquals("usb-desk", intent.getStringExtra(AutomationService.EXTRA_MANUAL_ID))
        assertEquals(ModeControlsReceiver::class.java.name, intent.component?.className)
    }
}
