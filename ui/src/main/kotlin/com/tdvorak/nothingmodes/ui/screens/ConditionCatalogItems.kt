package com.tdvorak.nothingmodes.ui.screens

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
import com.tdvorak.nothingmodes.ui.util.BOOLEAN_STATE_ITEMS
import com.tdvorak.nothingmodes.ui.util.NUMERIC_STATE_ITEMS
import com.tdvorak.nothingmodes.ui.util.defaultTimeZone

internal data class ConditionItem(
    val label: String,
    val category: String,
    val icon: ImageVector,
    val condition: Condition,
)

/** Every condition type offered by the catalog, with its default values. */
internal fun conditionCatalogItems(): List<ConditionItem> =
            listOf(
                ConditionItem(
                    label = "Battery level",
                    category = "Device status",
                    icon = Icons.Outlined.BatteryFull,
                    condition = Condition.BatteryLevel(CmpOp.LT, 20),
                ),
                ConditionItem(
                    label = "Charging status",
                    category = "Device status",
                    icon = Icons.Outlined.Power,
                    condition = Condition.Charging(true),
                ),
                ConditionItem(
                    label = "Screen state",
                    category = "Device status",
                    icon = Icons.Outlined.Devices,
                    condition = Condition.ScreenStateCondition(ScreenState.ON),
                ),
                ConditionItem(
                    label = "Wi-Fi",
                    category = "Connections",
                    icon = Icons.Outlined.Wifi,
                    condition = Condition.WifiConnected(),
                ),
                ConditionItem(
                    label = "Bluetooth",
                    category = "Connections",
                    icon = Icons.Outlined.Bluetooth,
                    condition = Condition.BluetoothConnected(),
                ),
                ConditionItem(
                    label = "Time period",
                    category = "Time",
                    icon = Icons.Outlined.Schedule,
                    condition = Condition.TimeWindow("22:00", "07:00", defaultTimeZone()),
                ),
                ConditionItem(
                    label = "Day of week",
                    category = "Time",
                    icon = Icons.Outlined.CalendarMonth,
                    condition = Condition.DayOfWeekCondition(DayOfWeek.entries),
                ),
                ConditionItem(
                    label = "App in foreground",
                    category = "Apps",
                    icon = Icons.Outlined.Devices,
                    condition = Condition.AppInForeground("com.example.app"),
                ),
                ConditionItem(
                    label = "Current mode active",
                    category = "Device status",
                    icon = Icons.Outlined.Star,
                    condition = Condition.CurrentModeActive("mode-id"),
                ),
                // ── Device status (extended) ──
                ConditionItem(
                    label = "Power saving",
                    category = "Device status",
                    icon = Icons.Outlined.PowerSettingsNew,
                    condition = Condition.PowerSaving(true),
                ),
                ConditionItem(
                    label = "Dark mode",
                    category = "Device status",
                    icon = Icons.Outlined.DarkMode,
                    condition = Condition.DarkModeActive(true),
                ),
                ConditionItem(
                    label = "Media playing",
                    category = "Device status",
                    icon = Icons.Outlined.GraphicEq,
                    condition = Condition.MediaPlaying(true),
                ),
                ConditionItem(
                    label = "Orientation",
                    category = "Device status",
                    icon = Icons.Outlined.ScreenRotation,
                    condition = Condition.OrientationIs(DeviceOrientation.PORTRAIT),
                ),
                ConditionItem(
                    label = "Ringer mode",
                    category = "Device status",
                    icon = Icons.AutoMirrored.Outlined.VolumeUp,
                    condition = Condition.RingerMode("normal"),
                ),
                // ── Connections / system ──
                ConditionItem(
                    label = "Airplane mode",
                    category = "Connections",
                    icon = Icons.Outlined.Flight,
                    condition = Condition.AirplaneModeOn(true),
                ),
                ConditionItem(
                    label = "NFC",
                    category = "Connections",
                    icon = Icons.Outlined.Nfc,
                    condition = Condition.NfcEnabled(true),
                ),
                ConditionItem(
                    label = "Location",
                    category = "Connections",
                    icon = Icons.Outlined.LocationOn,
                    condition = Condition.LocationEnabled(true),
                ),
                ConditionItem(
                    label = "Call state",
                    category = "Device status",
                    icon = Icons.Outlined.PhoneAndroid,
                    condition = Condition.CallStateCondition(CallState.INCOMING),
                ),
                ConditionItem(
                    label = "Alarm ringing",
                    category = "Time",
                    icon = Icons.Outlined.Alarm,
                    condition = Condition.AlarmRinging(),
                ),
                ConditionItem(
                    label = "Screen time",
                    category = "Device status",
                    icon = Icons.Outlined.Timer,
                    condition = Condition.ScreenTime(CmpOp.GT, 120),
                ),
                // ── Device status (charger / audio / system toggles) ──
                ConditionItem(
                    label = "Headphones connected",
                    category = "Device status",
                    icon = Icons.Outlined.Headphones,
                    condition = Condition.HeadphonesConnected(true),
                ),
                ConditionItem(
                    label = "Data saver",
                    category = "Device status",
                    icon = Icons.Outlined.DataSaverOn,
                    condition = Condition.DataSaverOn(true),
                ),
                ConditionItem(
                    label = "Auto-sync",
                    category = "Device status",
                    icon = Icons.Outlined.Sync,
                    condition = Condition.AutoSyncOn(true),
                ),
                ConditionItem(
                    label = "Auto-rotate",
                    category = "Device status",
                    icon = Icons.Outlined.ScreenRotation,
                    condition = Condition.AutoRotateOn(true),
                ),
                ConditionItem(
                    label = "Volume level",
                    category = "Device status",
                    icon = Icons.AutoMirrored.Outlined.VolumeUp,
                    condition = Condition.VolumeLevel(VolumeStream.MEDIA, CmpOp.GT, 5),
                ),
                ConditionItem(
                    label = "Charging source",
                    category = "Device status",
                    icon = Icons.Outlined.ElectricBolt,
                    condition = Condition.ChargingSource(ChargerSource.WIRELESS),
                ),
                ConditionItem(
                    label = "Battery temperature",
                    category = "Device status",
                    icon = Icons.Outlined.Thermostat,
                    condition = Condition.BatteryTemp(CmpOp.GTE, 40.0),
                ),
                ConditionItem(
                    label = "Screen off for",
                    category = "Time",
                    icon = Icons.Outlined.Bedtime,
                    condition = Condition.ScreenOffFor(CmpOp.GTE, 30),
                ),
                ConditionItem(
                    label = "Thermal status",
                    category = "Device status",
                    icon = Icons.Outlined.DeviceThermostat,
                    condition = Condition.ThermalLevel(CmpOp.GTE, 3),
                ),
                ConditionItem(
                    label = "At location",
                    category = "Location",
                    icon = Icons.Outlined.LocationOn,
                    condition = Condition.AtLocation(50.0755, 14.4378, 500.0),
                ),
                ConditionItem(
                    label = "Calendar event active",
                    category = "Time",
                    icon = Icons.Outlined.Event,
                    condition = Condition.EventActive("meeting"),
                ),
                ConditionItem(
                    label = "Notification present",
                    category = "Notifications",
                    icon = Icons.Outlined.NotificationsActive,
                    condition = Condition.NotificationPresent(pkg = "com.example", titleMatch = ""),
                ),
                ConditionItem(
                    label = "Variable value",
                    category = "Variables",
                    icon = Icons.Outlined.DataObject,
                    condition = Condition.VariableCompare(name = "state", op = CmpOp.EQ, expected = "on"),
                ),
                ConditionItem(
                    label = "Metered network",
                    category = "Connections",
                    icon = Icons.Outlined.DataSaverOn,
                    condition = Condition.NetworkMetered(metered = true),
                ),
            ) +
                BOOLEAN_STATE_ITEMS.map {
                    ConditionItem(
                        label = it.label,
                        category = it.category,
                        icon = it.icon,
                        condition = Condition.BooleanState(it.key, true),
                    )
                } +
                NUMERIC_STATE_ITEMS.map {
                    ConditionItem(
                        label = it.label,
                        category = it.category,
                        icon = it.icon,
                        condition = Condition.NumericState(it.key, it.defaultOp, it.defaultValue),
                    )
                }
