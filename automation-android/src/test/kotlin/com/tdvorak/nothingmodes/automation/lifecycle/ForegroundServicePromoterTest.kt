package com.tdvorak.nothingmodes.automation.lifecycle

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.UPSIDE_DOWN_CAKE])
class ForegroundServicePromoterTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val notificationManager = context.getSystemService(NotificationManager::class.java)

    @Test
    fun `blocked notifications still allow required foreground promotion`() {
        shadowOf(notificationManager).setNotificationsEnabled(false)
        notificationManager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Background", NotificationManager.IMPORTANCE_LOW),
        )
        val service = Robolectric.setupService(TestService::class.java)
        val notification =
            NotificationCompat
                .Builder(service, CHANNEL_ID)
                .setContentTitle("Background")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .build()

        assertTrue(ForegroundServicePromoter.promoteSpecialUse(service, NOTIFICATION_ID, notification))
        assertEquals(NOTIFICATION_ID, shadowOf(service).lastForegroundNotificationId)
        ForegroundServiceTracker.markNotForeground(service)
    }

    @Test
    fun `already foreground promotion does not repeat the binder call`() {
        notificationManager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Background", NotificationManager.IMPORTANCE_LOW),
        )
        val service = Robolectric.setupService(TestService::class.java)
        val notification =
            NotificationCompat
                .Builder(service, CHANNEL_ID)
                .setContentTitle("Background")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .build()
        try {
            assertTrue(ForegroundServicePromoter.promoteSpecialUse(service, NOTIFICATION_ID, notification))
            assertTrue(ForegroundServicePromoter.promoteSpecialUse(service, NOTIFICATION_ID + 1, notification))

            assertEquals(NOTIFICATION_ID, shadowOf(service).lastForegroundNotificationId)
        } finally {
            ForegroundServiceTracker.markNotForeground(service)
        }
    }

    @Test
    fun `successful promotion marks the process eligible for service redispatch`() {
        notificationManager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Background", NotificationManager.IMPORTANCE_LOW),
        )
        val service = Robolectric.setupService(TestService::class.java)
        ForegroundServiceTracker.markNotForeground(service)
        assertFalse(ForegroundServiceTracker.isAnyForeground)
        val notification =
            NotificationCompat
                .Builder(service, CHANNEL_ID)
                .setContentTitle("Background")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .build()

        assertTrue(ForegroundServicePromoter.promoteSpecialUse(service, NOTIFICATION_ID, notification))
        assertTrue(ForegroundServiceTracker.isAnyForeground)
        assertTrue(ForegroundServiceTracker.canRedispatchFromCurrentProcess(context))

        ForegroundServiceTracker.markNotForeground(service)
        assertFalse(ForegroundServiceTracker.isAnyForeground)
    }

    @Test
    fun `background listener processes cannot redispatch but visible processes can`() {
        ForegroundServiceTracker.markNotForeground(Robolectric.setupService(TestService::class.java))
        val registry = ProcessLifecycleOwner.get().lifecycle as LifecycleRegistry
        val originalState = registry.currentState
        val powerManager = shadowOf(context.getSystemService(PowerManager::class.java))
        try {
            registry.currentState = Lifecycle.State.CREATED
            assertFalse(ForegroundServiceTracker.canRedispatchFromCurrentProcess(context))

            registry.currentState = Lifecycle.State.STARTED
            assertTrue(ForegroundServiceTracker.canRedispatchFromCurrentProcess(context))

            registry.currentState = Lifecycle.State.CREATED
            powerManager.setIgnoringBatteryOptimizations(context.packageName, true)
            assertTrue(ForegroundServiceTracker.canRedispatchFromCurrentProcess(context))
        } finally {
            powerManager.setIgnoringBatteryOptimizations(context.packageName, false)
            registry.currentState = originalState
        }
    }

    class TestService : Service() {
        override fun onBind(intent: Intent?): IBinder? = null
    }

    private companion object {
        const val CHANNEL_ID = "test_foreground_channel"
        const val NOTIFICATION_ID = 42
    }
}
