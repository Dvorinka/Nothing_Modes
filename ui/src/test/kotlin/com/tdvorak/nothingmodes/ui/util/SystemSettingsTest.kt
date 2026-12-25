package com.tdvorak.nothingmodes.ui.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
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
