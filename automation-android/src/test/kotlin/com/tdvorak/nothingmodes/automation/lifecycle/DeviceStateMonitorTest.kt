package com.tdvorak.nothingmodes.automation.lifecycle

import android.app.Application
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.location.LocationManager
import android.os.BatteryManager
import android.os.Build
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import com.tdvorak.nothingmodes.engine.model.DeviceStateKeys
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.UPSIDE_DOWN_CAKE])
class DeviceStateMonitorTest {
    private val context: Application = ApplicationProvider.getApplicationContext()

    private fun pluggedBattery(status: Int): Intent =
        Intent(Intent.ACTION_BATTERY_CHANGED)
            .putExtra(BatteryManager.EXTRA_PLUGGED, BatteryManager.BATTERY_PLUGGED_USB)
            .putExtra(BatteryManager.EXTRA_STATUS, status)

    @Test
    @Suppress("DEPRECATION")
    fun `charging status follows battery state even when the charger stays connected`() {
        fun report(status: Int): String? {
            context.sendStickyBroadcast(pluggedBattery(status))
            return DeviceStateMonitor.currentValue(context, DeviceStateKeys.CHARGING_STATUS)
        }

        assertEquals("charging", report(BatteryManager.BATTERY_STATUS_CHARGING))
        assertEquals("charging", report(BatteryManager.BATTERY_STATUS_FULL))
        assertEquals("discharging", report(BatteryManager.BATTERY_STATUS_NOT_CHARGING))
        assertEquals("discharging", report(BatteryManager.BATTERY_STATUS_DISCHARGING))
        assertNull(report(BatteryManager.BATTERY_STATUS_UNKNOWN))
    }

    @Test
    fun `only a known charging transition dispatches a device state event`() {
        val monitor = DeviceStateMonitor(context)
        val app = shadowOf(context)
        monitor.onBatteryChanged(pluggedBattery(BatteryManager.BATTERY_STATUS_CHARGING))
        monitor.onBatteryChanged(pluggedBattery(BatteryManager.BATTERY_STATUS_FULL))
        monitor.onBatteryChanged(pluggedBattery(BatteryManager.BATTERY_STATUS_UNKNOWN))
        assertNull(app.nextStartedService)

        monitor.onBatteryChanged(pluggedBattery(BatteryManager.BATTERY_STATUS_NOT_CHARGING))
        val event = app.nextStartedService
        assertEquals(AutomationService.ACTION_DEVICE_STATE, event.action)
        assertEquals(DeviceStateKeys.CHARGING_STATUS, event.getStringExtra(DeviceStateMonitor.EXTRA_STATE_KEY))
        assertEquals("charging", event.getStringExtra(DeviceStateMonitor.EXTRA_STATE_PREVIOUS))
        assertEquals("discharging", event.getStringExtra(DeviceStateMonitor.EXTRA_STATE_VALUE))
        monitor.onBatteryChanged(pluggedBattery(BatteryManager.BATTERY_STATUS_NOT_CHARGING))
        assertNull(app.nextStartedService)
    }

    @Test
    fun `location preview follows the system switch without a location grant`() {
        val manager = shadowOf(context.getSystemService(LocationManager::class.java))
        manager.setLocationEnabled(true)
        assertEquals("true", DeviceStateMonitor.currentValue(context, DeviceStateKeys.LOCATION))
        manager.setLocationEnabled(false)
        assertEquals("false", DeviceStateMonitor.currentValue(context, DeviceStateKeys.LOCATION))
    }

    @Test
    @Suppress("DEPRECATION")
    fun `location reader falls back to the system setting when the service is restricted`() {
        val restrictedContext =
            object : ContextWrapper(context) {
                override fun getApplicationContext(): Context = this

                override fun getSystemService(name: String): Any? =
                    if (name == LOCATION_SERVICE) throw SecurityException("Location service unavailable") else super.getSystemService(name)
            }
        Settings.Secure.putInt(context.contentResolver, Settings.Secure.LOCATION_MODE, Settings.Secure.LOCATION_MODE_HIGH_ACCURACY)
        assertEquals("true", DeviceStateMonitor.currentValue(restrictedContext, DeviceStateKeys.LOCATION))
        Settings.Secure.putInt(context.contentResolver, Settings.Secure.LOCATION_MODE, Settings.Secure.LOCATION_MODE_OFF)
        assertEquals("false", DeviceStateMonitor.currentValue(restrictedContext, DeviceStateKeys.LOCATION))
    }
}
