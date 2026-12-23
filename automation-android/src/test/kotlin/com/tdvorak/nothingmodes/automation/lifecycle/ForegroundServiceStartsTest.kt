package com.tdvorak.nothingmodes.automation.lifecycle

import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.UPSIDE_DOWN_CAKE])
class ForegroundServiceStartsTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `cold target still uses the foreground start contract`() {
        val recording = RecordingContext(context)

        assertTrue(recording.startForegroundServiceSafely(Intent(recording, TestService::class.java)))

        assertEquals(0, recording.ordinaryStarts)
        assertEquals(1, recording.foregroundStarts)
    }

    @Test
    fun `already foreground target receives ordinary service redispatch`() {
        val service = Robolectric.setupService(TestService::class.java)
        val recording = RecordingContext(context)
        ForegroundServiceTracker.markForeground(service)
        try {
            assertTrue(recording.startForegroundServiceSafely(Intent(recording, TestService::class.java)))

            assertEquals(1, recording.ordinaryStarts)
            assertEquals(0, recording.foregroundStarts)
        } finally {
            ForegroundServiceTracker.markNotForeground(service)
        }
    }

    class TestService : android.app.Service() {
        override fun onBind(intent: Intent?): IBinder? = null
    }

    private class RecordingContext(base: Context) : ContextWrapper(base) {
        var ordinaryStarts = 0
        var foregroundStarts = 0

        override fun startService(service: Intent?): ComponentName? {
            ordinaryStarts++
            return service?.component
        }

        override fun startForegroundService(service: Intent?): ComponentName? {
            foregroundStarts++
            return service?.component
        }
    }
}
