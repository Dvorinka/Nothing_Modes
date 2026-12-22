package com.tdvorak.nothingmodes.automation.lifecycle

import android.app.Application
import android.content.Intent
import android.os.Build
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.UPSIDE_DOWN_CAKE])
class BootCompletedReceiverTest {
    private val context: Application = ApplicationProvider.getApplicationContext()

    @Test
    fun `boot completed starts both foreground services inside the exempt receiver`() {
        BootCompletedReceiver().onReceive(context, Intent(Intent.ACTION_BOOT_COMPLETED))

        val app = shadowOf(context)
        val automation = app.nextStartedService
        assertEquals(AutomationService::class.java.name, automation.component?.className)
        assertEquals(AutomationService.ACTION_BOOT, automation.action)
        val monitor = app.nextStartedService
        assertEquals(PersistentMonitorService::class.java.name, monitor.component?.className)
        assertNull(monitor.action)
    }

    @Test
    fun `time change starts a reschedule inside the exempt receiver`() {
        BootCompletedReceiver().onReceive(context, Intent(Intent.ACTION_TIME_CHANGED))

        val app = shadowOf(context)
        val automation = app.nextStartedService
        assertEquals(AutomationService::class.java.name, automation.component?.className)
        assertEquals(AutomationService.ACTION_RESCHEDULE, automation.action)
        val monitor = app.nextStartedService
        assertEquals(PersistentMonitorService::class.java.name, monitor.component?.className)
    }
}
