package com.tdvorak.nothingmodes.quicksettings

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.tdvorak.nothingmodes.capabilities.controllers.UltraDimController
import com.tdvorak.nothingmodes.strings.R as StringsR
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UltraDimNotifierTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val notificationManager = context.getSystemService(NotificationManager::class.java)

    @After
    fun resetDimmer() {
        com.tdvorak.nothingmodes.engine.runtime.ActiveModeState.publish(emptyList())
        UltraDimController.hide(context)
        notificationManager.cancel(ULTRA_DIM_NOTIFICATION_ID)
        shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun `an active mode owning the dim still gets the live notification`() {
        setPercent(60)
        // The mode card carries mode controls only (end / pause runs / stop),
        // so the dim must keep its own system-level surface while a mode owns
        // the dimmer — a mode owning the dim used to cancel this card.
        com.tdvorak.nothingmodes.engine.runtime.ActiveModeState.publish(listOf("Sleep"))

        UltraDimNotifier.sync(context)
        shadowOf(Looper.getMainLooper()).idle()

        val posted = shadowOf(notificationManager).getNotification(ULTRA_DIM_NOTIFICATION_ID)
        assertNotNull(posted)
        assertEquals(3, posted.actions.size)
        assertEquals(
            context.getString(StringsR.string.dim_turn_off),
            posted.actions[2].title.toString(),
        )
    }

    @Test
    fun `dismissing the live notification while a mode owns the dim posts it back`() {
        setPercent(60)
        com.tdvorak.nothingmodes.engine.runtime.ActiveModeState.publish(listOf("Sleep"))
        UltraDimNotifier.sync(context)
        assertNotNull(shadowOf(notificationManager).getNotification(ULTRA_DIM_NOTIFICATION_ID))

        val receiver = UltraDimControlReceiver()
        context.registerReceiver(
            receiver,
            IntentFilter(UltraDimControlReceiver.ACTION_DIM_DISMISSED),
            Context.RECEIVER_NOT_EXPORTED,
        )
        try {
            notificationManager.cancel(ULTRA_DIM_NOTIFICATION_ID)
            context.sendBroadcast(Intent(UltraDimControlReceiver.ACTION_DIM_DISMISSED))
            shadowOf(Looper.getMainLooper()).idle()

            assertNotNull(shadowOf(notificationManager).getNotification(ULTRA_DIM_NOTIFICATION_ID))
        } finally {
            context.unregisterReceiver(receiver)
        }
    }

    @Test
    fun `dismissing the active notification posts its replacement`() {
        setPercent(60)
        UltraDimNotifier.sync(context)
        val posted = shadowOf(notificationManager).getNotification(ULTRA_DIM_NOTIFICATION_ID)
        assertNotNull(posted)
        assertTrue(
            posted.actions.any { it.title?.toString() == context.getString(StringsR.string.ud_action_shield) },
        )
        assertEquals(
            context.getString(StringsR.string.dim_turn_off),
            posted.actions[2].title.toString(),
        )
        assertEquals(3, posted.actions.size)
        assertNotNull(posted.deleteIntent)
        val deleteIntent = shadowOf(posted.deleteIntent)
        assertTrue(deleteIntent.isBroadcast)
        assertEquals(UltraDimControlReceiver.ACTION_DIM_DISMISSED, deleteIntent.savedIntent.action)
        assertEquals(UltraDimControlReceiver::class.java.name, deleteIntent.savedIntent.component?.className)

        val receiver = UltraDimControlReceiver()
        context.registerReceiver(
            receiver,
            IntentFilter(UltraDimControlReceiver.ACTION_DIM_DISMISSED),
            Context.RECEIVER_NOT_EXPORTED,
        )
        try {
            notificationManager.cancel(ULTRA_DIM_NOTIFICATION_ID)
            context.sendBroadcast(Intent(UltraDimControlReceiver.ACTION_DIM_DISMISSED))
            shadowOf(Looper.getMainLooper()).idle()

            assertNotNull(shadowOf(notificationManager).getNotification(ULTRA_DIM_NOTIFICATION_ID))
        } finally {
            context.unregisterReceiver(receiver)
        }
    }

    @Test
    fun `timed and indefinite paused notifications keep turn off visible`() {
        setPercent(60)
        UltraDimController.pauseFor(context, 5 * 60_000L)
        UltraDimNotifier.sync(context)
        val timed = shadowOf(notificationManager).getNotification(ULTRA_DIM_NOTIFICATION_ID)
        assertNotNull(timed)
        val timedActions = timed.actions ?: emptyArray()
        assertEquals(3, timedActions.size)
        assertEquals(context.getString(StringsR.string.dim_turn_off), timedActions[2].title.toString())

        UltraDimController.pauseIndefinitely(context)
        UltraDimNotifier.sync(context)
        val indefinite = shadowOf(notificationManager).getNotification(ULTRA_DIM_NOTIFICATION_ID)
        assertNotNull(indefinite)
        assertEquals(
            context.getString(StringsR.string.ud_text_paused_until_on, 60),
            indefinite.extras.getCharSequence(android.app.Notification.EXTRA_TEXT)?.toString(),
        )
        val actions = indefinite.actions ?: emptyArray()
        assertEquals(2, actions.size)
        assertEquals(context.getString(StringsR.string.ui_resume), actions[0].title.toString())
        assertEquals(context.getString(StringsR.string.dim_turn_off), actions[1].title.toString())
    }

    private fun setPercent(value: Int) {
        val field = UltraDimController::class.java.getDeclaredField("percent")
        field.isAccessible = true
        field.setInt(UltraDimController, value)
    }

    private companion object {
        const val ULTRA_DIM_NOTIFICATION_ID = 4100
    }
}
