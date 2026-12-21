package com.tdvorak.nothingmodes.automation.lifecycle

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.UPSIDE_DOWN_CAKE])
class ForegroundServicePromoterTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val notificationManager = context.getSystemService(NotificationManager::class.java)

    @Test
    fun `globally blocked notifications cannot promote a foreground service`() {
        shadowOf(notificationManager).setNotificationsEnabled(false)

        assertFalse(ForegroundServicePromoter.canPostNotification(context, CHANNEL_ID))
    }

    @Test
    fun `a user-blocked foreground channel cannot promote a foreground service`() {
        shadowOf(notificationManager).setNotificationsEnabled(true)
        notificationManager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Background", NotificationManager.IMPORTANCE_NONE),
        )

        assertFalse(ForegroundServicePromoter.canPostNotification(context, CHANNEL_ID))
    }

    @Test
    fun `enabled low-importance foreground channel can promote a foreground service`() {
        shadowOf(notificationManager).setNotificationsEnabled(true)
        notificationManager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Background", NotificationManager.IMPORTANCE_LOW),
        )

        assertTrue(ForegroundServicePromoter.canPostNotification(context, CHANNEL_ID))
    }

    private companion object {
        const val CHANNEL_ID = "test_foreground_channel"
    }
}
