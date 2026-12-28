package com.tdvorak.nothingmodes.capabilities.controllers

import android.Manifest
import android.app.ActivityManager
import android.app.Application
import android.app.NotificationManager
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.SettingsScreen
import com.tdvorak.nothingmodes.engine.runtime.ActionResult
import com.tdvorak.nothingmodes.engine.runtime.FireContext
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class AppControlTest {
    private val app: Application = ApplicationProvider.getApplicationContext()
    private val fire = FireContext("test", "execution", AutomationId("test"), 0, 0)
    private val executor = RealActionExecutor.create(app)

    @Test
    fun forceStopFailsClosedWithoutShell() = runTest {
        assertTrue(executor.execute(Action.ForceStopApp(app.packageName), fire) is ActionResult.Failure)
        assertTrue(executor.execute(Action.ForceStopApp("com.android.systemui"), fire) is ActionResult.Failure)
        assertEquals(ActionResult.ShizukuRequired, executor.execute(Action.ForceStopApp("org.example.hidden"), fire))
    }

    @Test
    fun backgroundSettingsRequireNotificationAndCarryOnlyTheSelectedPackage() = runTest {
        shadowOf(app.getSystemService(ActivityManager::class.java)).setProcesses(emptyList())
        val action = Action.OpenSettingsScreen(SettingsScreen.APP_NOTIFICATIONS, "org.example.hidden")
        assertTrue(executor.execute(action.copy(pkg = "invalid"), fire) is ActionResult.Failure)
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        assertEquals(ActionResult.PermissionRequired, executor.execute(action, fire))
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        assertEquals(ActionResult.NeedsUserAction, executor.execute(action, fire))
        val notification = shadowOf(app.getSystemService(NotificationManager::class.java)).allNotifications.single()
        val intent = shadowOf(notification.contentIntent).savedIntent
        assertEquals(Settings.ACTION_APP_NOTIFICATION_SETTINGS, intent.action)
        assertEquals(action.pkg, intent.getStringExtra(Settings.EXTRA_APP_PACKAGE))
    }
}
