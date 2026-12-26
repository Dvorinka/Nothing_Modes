package com.tdvorak.nothingmodes.ui.screens

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.graphics.vector.ImageVector
import com.tdvorak.nothingmodes.engine.model.CallState
import com.tdvorak.nothingmodes.engine.model.ChargerSource
import com.tdvorak.nothingmodes.engine.model.CmpOp
import com.tdvorak.nothingmodes.engine.model.Condition
import com.tdvorak.nothingmodes.engine.model.DayOfWeek
import com.tdvorak.nothingmodes.engine.model.DeviceOrientation
import com.tdvorak.nothingmodes.engine.model.ScreenState
import com.tdvorak.nothingmodes.engine.model.VolumeStream
import com.tdvorak.nothingmodes.strings.R as StringsR
import com.tdvorak.nothingmodes.ui.util.BOOLEAN_STATE_ITEMS
import com.tdvorak.nothingmodes.ui.util.NUMERIC_STATE_ITEMS
import com.tdvorak.nothingmodes.ui.util.defaultTimeZone

internal data class ConditionItem(
    val label: String,
    val category: String,
    val icon: ImageVector,
    val condition: Condition,
    val searchAliases: String = "",
)

/** Every condition type offered by the catalog, with its default values. */
internal fun conditionCatalogItems(context: Context? = null): List<ConditionItem> {
    fun s(res: Int, fallback: String): String = context?.getString(res) ?: fallback

    val catDevice = s(StringsR.string.cat_device_status, "Device status")
    val catConn = s(StringsR.string.cat_connections, "Connections")
    val catTime = s(StringsR.string.cat_time, "Time")
    val catApps = s(StringsR.string.cat_apps, "Apps")
    val catLoc = s(StringsR.string.cat_location, "Location")
    val catNotifs = s(StringsR.string.cat_notifications, "Notifications")
    val catVars = s(StringsR.string.cat_variables, "Variables")

    return listOf(
        ConditionItem(
            label = s(StringsR.string.cond_label_battery_level, "Battery level"),
            category = catDevice,
            icon = Icons.Outlined.BatteryFull,
            condition = Condition.BatteryLevel(CmpOp.LT, 20),
            searchAliases = "battery level percent low",
        ),
        ConditionItem(
            label = s(StringsR.string.cond_label_charging_status, "Charging status"),
            category = catDevice,
            icon = Icons.Outlined.Power,
            condition = Condition.Charging(true),
            searchAliases = "charging power plugged charger",
        ),
        ConditionItem(
            label = s(StringsR.string.cond_label_screen_state, "Screen state"),
            category = catDevice,
            icon = Icons.Outlined.Devices,
            condition = Condition.ScreenStateCondition(ScreenState.ON),
            searchAliases = "screen on off display",
        ),
        ConditionItem(
            label = s(StringsR.string.act_label_wifi, "Wi-Fi"),
            category = catConn,
            icon = Icons.Outlined.Wifi,
            condition = Condition.WifiConnected(),
            searchAliases = "wifi wi-fi ssid network",
        ),
        ConditionItem(
            label = s(StringsR.string.act_label_bluetooth, "Bluetooth"),
            category = catConn,
            icon = Icons.Outlined.Bluetooth,
            condition = Condition.BluetoothConnected(),
            searchAliases = "bluetooth bt device headphones",
        ),
        ConditionItem(
            label = s(StringsR.string.cond_label_time_period, "Time period"),
            category = catTime,
            icon = Icons.Outlined.Schedule,
            condition = Condition.TimeWindow("22:00", "07:00", defaultTimeZone()),
            searchAliases = "time window period schedule hours",
        ),
        ConditionItem(
            label = s(StringsR.string.cond_label_day_of_week, "Day of week"),
            category = catTime,
            icon = Icons.Outlined.CalendarMonth,
            condition = Condition.DayOfWeekCondition(DayOfWeek.entries),
            searchAliases = "day week weekdays weekend",
        ),
        ConditionItem(
            label = s(StringsR.string.cond_label_app_fg, "App in foreground"),
            category = catApps,
            icon = Icons.Outlined.Devices,
            condition = Condition.AppInForeground("com.example.app"),
            searchAliases = "app foreground open active usage",
        ),
        ConditionItem(
            label = s(StringsR.string.cond_label_mode_active, "Current mode active"),
            category = catDevice,
            icon = Icons.Outlined.Star,
            condition = Condition.CurrentModeActive("mode-id"),
            searchAliases = "current mode active running",
        ),
        ConditionItem(
            label = s(StringsR.string.cond_label_power_saving, "Power saving"),
            category = catDevice,
            icon = Icons.Outlined.PowerSettingsNew,
            condition = Condition.PowerSaving(true),
            searchAliases = "power battery saver low power",
        ),
        ConditionItem(
            label = s(StringsR.string.act_label_dark_mode, "Dark mode"),
            category = catDevice,
            icon = Icons.Outlined.DarkMode,
            condition = Condition.DarkModeActive(true),
            searchAliases = "dark mode night theme",
        ),
        ConditionItem(
            label = s(StringsR.string.cond_label_media_playing, "Media playing"),
            category = catDevice,
            icon = Icons.Outlined.GraphicEq,
            condition = Condition.MediaPlaying(true),
            searchAliases = "media music audio playing",
        ),
        ConditionItem(
            label = s(StringsR.string.cond_label_orientation, "Orientation"),
            category = catDevice,
            icon = Icons.Outlined.ScreenRotation,
            condition = Condition.OrientationIs(DeviceOrientation.PORTRAIT),
            searchAliases = "orientation portrait landscape rotation",
        ),
        ConditionItem(
            label = s(StringsR.string.cond_label_ringer_mode, "Ringer mode"),
            category = catDevice,
            icon = Icons.AutoMirrored.Outlined.VolumeUp,
            condition = Condition.RingerMode("normal"),
            searchAliases = "ringer silent vibrate normal sound",
        ),
        ConditionItem(
            label = s(StringsR.string.act_label_airplane, "Airplane mode"),
            category = catConn,
            icon = Icons.Outlined.Flight,
            condition = Condition.AirplaneModeOn(true),
            searchAliases = "airplane flight mode",
        ),
        ConditionItem(
            label = s(StringsR.string.act_label_nfc, "NFC"),
            category = catConn,
            icon = Icons.Outlined.Nfc,
            condition = Condition.NfcEnabled(true),
            searchAliases = "nfc tag contactless",
        ),
        ConditionItem(
            label = s(StringsR.string.cat_location, "Location"),
            category = catConn,
            icon = Icons.Outlined.LocationOn,
            condition = Condition.LocationEnabled(true),
            searchAliases = "location gps",
        ),
        ConditionItem(
            label = s(StringsR.string.cond_label_call_state, "Call state"),
            category = catDevice,
            icon = Icons.Outlined.PhoneAndroid,
            condition = Condition.CallStateCondition(CallState.INCOMING),
            searchAliases = "call phone ringing active ended",
        ),
        ConditionItem(
            label = s(StringsR.string.cond_label_alarm_ringing, "Alarm ringing"),
            category = catTime,
            icon = Icons.Outlined.Alarm,
            condition = Condition.AlarmRinging(),
            searchAliases = "alarm ringing clock",
        ),
        ConditionItem(
            label = s(StringsR.string.cond_label_screen_time, "Screen time"),
            category = catDevice,
            icon = Icons.Outlined.Timer,
            condition = Condition.ScreenTime(CmpOp.GT, 120),
            searchAliases = "screen time usage limit",
        ),
        ConditionItem(
            label = s(StringsR.string.cond_label_headphones, "Headphones connected"),
            category = catDevice,
            icon = Icons.Outlined.Headphones,
            condition = Condition.HeadphonesConnected(true),
            searchAliases = "headphones headset earphones earbuds",
        ),
        ConditionItem(
            label = s(StringsR.string.act_label_data_saver, "Data saver"),
            category = catDevice,
            icon = Icons.Outlined.DataSaverOn,
            condition = Condition.DataSaverOn(true),
            searchAliases = "data saver mobile",
        ),
        ConditionItem(
            label = s(StringsR.string.act_label_auto_sync, "Auto-sync"),
            category = catDevice,
            icon = Icons.Outlined.Sync,
            condition = Condition.AutoSyncOn(true),
            searchAliases = "auto sync background accounts",
        ),
        ConditionItem(
            label = s(StringsR.string.act_label_auto_rotate, "Auto-rotate"),
            category = catDevice,
            icon = Icons.Outlined.ScreenRotation,
            condition = Condition.AutoRotateOn(true),
            searchAliases = "auto rotate screen rotation",
        ),
        ConditionItem(
            label = s(StringsR.string.cond_label_volume_level, "Volume level"),
            category = catDevice,
            icon = Icons.AutoMirrored.Outlined.VolumeUp,
            condition = Condition.VolumeLevel(VolumeStream.MEDIA, CmpOp.GT, 5),
            searchAliases = "volume level media ring alarm",
        ),
        ConditionItem(
            label = s(StringsR.string.cond_label_charging_source, "Charging source"),
            category = catDevice,
            icon = Icons.Outlined.ElectricBolt,
            condition = Condition.ChargingSource(ChargerSource.WIRELESS),
            searchAliases = "charging source ac usb wireless dock",
        ),
        ConditionItem(
            label = s(StringsR.string.cond_label_battery_temp, "Battery temperature"),
            category = catDevice,
            icon = Icons.Outlined.Thermostat,
            condition = Condition.BatteryTemp(CmpOp.GTE, 40.0),
            searchAliases = "battery temperature heat celsius fahrenheit",
        ),
        ConditionItem(
            label = s(StringsR.string.cond_label_screen_off_for, "Screen off for"),
            category = catTime,
            icon = Icons.Outlined.Bedtime,
            condition = Condition.ScreenOffFor(CmpOp.GTE, 30),
            searchAliases = "screen off idle duration",
        ),
        ConditionItem(
            label = s(StringsR.string.cond_label_thermal_status, "Thermal status"),
            category = catDevice,
            icon = Icons.Outlined.DeviceThermostat,
            condition = Condition.ThermalLevel(CmpOp.GTE, 3),
            searchAliases = "thermal heat throttling temperature",
        ),
        ConditionItem(
            label = s(StringsR.string.cond_label_at_location, "At location"),
            category = catLoc,
            icon = Icons.Outlined.LocationOn,
            condition = Condition.AtLocation(50.0755, 14.4378, 500.0),
            searchAliases = "location geofence place area gps",
        ),
        ConditionItem(
            label = s(StringsR.string.cond_label_calendar_event, "Calendar event active"),
            category = catTime,
            icon = Icons.Outlined.Event,
            condition = Condition.EventActive("meeting"),
            searchAliases = "calendar event meeting active",
        ),
        ConditionItem(
            label = s(StringsR.string.cond_label_notif_present, "Notification present"),
            category = catNotifs,
            icon = Icons.Outlined.NotificationsActive,
            condition = Condition.NotificationPresent(pkg = "com.example", titleMatch = ""),
            searchAliases = "notification present active alert",
        ),
        ConditionItem(
            label = s(StringsR.string.cond_label_variable_value, "Variable value"),
            category = catVars,
            icon = Icons.Outlined.DataObject,
            condition = Condition.VariableCompare(name = "state", op = CmpOp.EQ, expected = "on"),
            searchAliases = "variable compare token state",
        ),
        ConditionItem(
            label = s(StringsR.string.cond_label_metered_network, "Metered network"),
            category = catConn,
            icon = Icons.Outlined.DataSaverOn,
            condition = Condition.NetworkMetered(metered = true),
            searchAliases = "metered network mobile data wifi",
        ),
    ) +
        BOOLEAN_STATE_ITEMS.map {
            ConditionItem(
                label = s(it.labelRes, it.label),
                category = s(it.categoryRes, it.category),
                icon = it.icon,
                condition = Condition.BooleanState(it.key, true),
                searchAliases = "${it.label} ${it.key}",
            )
        } +
        NUMERIC_STATE_ITEMS.map {
            ConditionItem(
                label = s(it.labelRes, it.label),
                category = s(it.categoryRes, it.category),
                icon = it.icon,
                condition = Condition.NumericState(it.key, it.defaultOp, it.defaultValue),
                searchAliases = "${it.label} ${it.key}",
            )
        }
}
