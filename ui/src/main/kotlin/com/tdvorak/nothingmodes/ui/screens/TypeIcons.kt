package com.tdvorak.nothingmodes.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.MobileScreenShare
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.BrightnessLow
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DataSaverOn
import androidx.compose.material.icons.rounded.DeviceThermostat
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Http
import androidx.compose.material.icons.rounded.InvertColors
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Message
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Power
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Rotate90DegreesCcw
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SignalCellular4Bar
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.ToggleOn
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.WatchLater
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.ui.graphics.vector.ImageVector
import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.ConnMedium
import com.tdvorak.nothingmodes.engine.model.Condition
import com.tdvorak.nothingmodes.engine.model.DeviceStateKeys
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.ui.util.BOOLEAN_STATE_ITEMS
import com.tdvorak.nothingmodes.ui.util.NUMERIC_STATE_ITEMS

/**
 * One icon vocabulary for triggers, conditions, and actions — the same glyphs
 * the catalogs use, so configured rows read identically everywhere.
 */

fun iconForTrigger(trigger: Trigger): ImageVector =
    when (trigger) {
        is Trigger.Time, is Trigger.TimeWindow -> Icons.Rounded.Schedule
        is Trigger.Interval -> Icons.Rounded.Timer
        is Trigger.Solar -> Icons.Rounded.WbTwilight
        is Trigger.Immediate -> Icons.Rounded.Bolt
        is Trigger.Manual -> Icons.Rounded.TouchApp
        is Trigger.Notification -> Icons.Rounded.Notifications
        is Trigger.PhoneState -> Icons.Rounded.Phone
        is Trigger.Connectivity ->
            when (trigger.medium) {
                ConnMedium.WIFI -> Icons.Rounded.Wifi
                ConnMedium.BT -> Icons.Rounded.Bluetooth
                ConnMedium.POWER -> Icons.Rounded.Power
                ConnMedium.AIRPLANE -> Icons.Rounded.AirplanemodeActive
            }
        is Trigger.Boot -> Icons.Rounded.PowerSettingsNew
        is Trigger.ScreenshotTaken -> Icons.Rounded.Devices
        is Trigger.NfcTag -> Icons.Rounded.Nfc
        is Trigger.BatteryLevel -> Icons.Rounded.BatteryFull
        is Trigger.ScreenStateTrigger -> Icons.Rounded.Devices
        is Trigger.AppOpened -> Icons.Rounded.Apps
        is Trigger.AppClosed -> Icons.AutoMirrored.Rounded.Logout
        is Trigger.AppBackgroundStarted -> Icons.Rounded.Autorenew
        is Trigger.Geofence -> Icons.Rounded.LocationOn
        is Trigger.BluetoothDevice -> Icons.Rounded.Bluetooth
        is Trigger.WifiConnected -> Icons.Rounded.Wifi
        is Trigger.CalendarEvent -> Icons.Rounded.CalendarMonth
        is Trigger.ChargerConnected -> Icons.Rounded.BatteryChargingFull
        is Trigger.DeviceUnlocked -> Icons.Rounded.LockOpen
        is Trigger.DeviceLocked -> Icons.Rounded.Lock
        is Trigger.TorchState -> Icons.Rounded.FlashlightOn
        is Trigger.MediaPlayback -> Icons.Rounded.PlayCircle
        is Trigger.MediaTrackChanged -> Icons.Rounded.SkipNext
        is Trigger.HeadphonesConnected -> Icons.Rounded.Headphones
        is Trigger.AppInstalledRemoved -> Icons.Rounded.InstallMobile
        is Trigger.IntentReceived -> Icons.Rounded.Podcasts
        is Trigger.Webhook -> Icons.Rounded.Http
        is Trigger.FailedLogin -> Icons.Rounded.Password
        is Trigger.Shake -> Icons.Rounded.Vibration
        is Trigger.AlarmDismissed -> Icons.Rounded.AlarmOff
        is Trigger.DeviceState -> iconForDeviceStateKey(trigger.key)
    }

fun iconForCondition(condition: Condition): ImageVector =
    when (condition) {
        is Condition.BatteryLevel -> Icons.Rounded.BatteryFull
        is Condition.Charging -> Icons.Rounded.Power
        is Condition.ScreenStateCondition -> Icons.Rounded.Devices
        is Condition.WifiConnected -> Icons.Rounded.Wifi
        is Condition.BluetoothConnected -> Icons.Rounded.Bluetooth
        is Condition.TimeWindow -> Icons.Rounded.Schedule
        is Condition.DayOfWeekCondition -> Icons.Rounded.CalendarMonth
        is Condition.AppInForeground -> Icons.Rounded.Apps
        is Condition.CurrentModeActive -> Icons.Rounded.Star
        is Condition.PowerSaving -> Icons.Rounded.PowerSettingsNew
        is Condition.DarkModeActive -> Icons.Rounded.DarkMode
        is Condition.MediaPlaying -> Icons.Rounded.GraphicEq
        is Condition.OrientationIs -> Icons.Rounded.ScreenRotation
        is Condition.RingerMode -> Icons.AutoMirrored.Rounded.VolumeUp
        is Condition.AirplaneModeOn -> Icons.Rounded.Flight
        is Condition.NfcEnabled -> Icons.Rounded.Nfc
        is Condition.LocationEnabled -> Icons.Rounded.LocationOn
        is Condition.CallStateCondition -> Icons.Rounded.PhoneAndroid
        is Condition.AlarmRinging -> Icons.Rounded.Alarm
        is Condition.ScreenTime -> Icons.Rounded.Timer
        is Condition.HeadphonesConnected -> Icons.Rounded.Headphones
        is Condition.DataSaverOn -> Icons.Rounded.DataSaverOn
        is Condition.AutoSyncOn -> Icons.Rounded.Sync
        is Condition.AutoRotateOn -> Icons.Rounded.ScreenRotation
        is Condition.VolumeLevel -> Icons.AutoMirrored.Rounded.VolumeUp
        is Condition.ChargingSource -> Icons.Rounded.ElectricBolt
        is Condition.BatteryTemp -> Icons.Rounded.Thermostat
        is Condition.ScreenOffFor -> Icons.Rounded.Bedtime
        is Condition.ThermalLevel -> Icons.Rounded.DeviceThermostat
        is Condition.AtLocation -> Icons.Rounded.LocationOn
        is Condition.EventActive -> Icons.Rounded.Event
        is Condition.NotificationPresent -> Icons.Rounded.NotificationsActive
        is Condition.VariableCompare -> Icons.Rounded.DataObject
        is Condition.NetworkMetered -> Icons.Rounded.DataSaverOn
        is Condition.BooleanState ->
            BOOLEAN_STATE_ITEMS.firstOrNull { it.key == condition.key }?.icon
                ?: Icons.Rounded.ToggleOn
        is Condition.NumericState ->
            NUMERIC_STATE_ITEMS.firstOrNull { it.key == condition.key }?.icon
                ?: Icons.Rounded.Timer
        is Condition.And -> Icons.Rounded.ToggleOn
        is Condition.Or -> Icons.Rounded.ToggleOn
        is Condition.Not -> Icons.Rounded.ToggleOn
    }

fun iconForAction(action: Action): ImageVector =
    when (action) {
        is Action.SetWifi -> Icons.Rounded.Wifi
        is Action.SetBluetooth -> Icons.Rounded.Bluetooth
        is Action.ConnectBluetoothDevice -> Icons.Rounded.BluetoothConnected
        is Action.DisconnectBluetoothDevice -> Icons.Rounded.LinkOff
        is Action.ForgetBluetoothDevice -> Icons.Rounded.RemoveCircleOutline
        is Action.SetMobileData -> Icons.Rounded.SignalCellular4Bar
        is Action.SetHotspot -> Icons.Rounded.WifiTethering
        is Action.SetAirplaneMode -> Icons.Rounded.Flight
        is Action.SetDarkMode -> Icons.Rounded.DarkMode
        is Action.SetBrightness -> Icons.Rounded.Brightness6
        is Action.SetAutoBrightness -> Icons.Rounded.Lightbulb
        is Action.SetExtraDim -> Icons.Rounded.Brightness6
        is Action.SetUltraDim -> Icons.Rounded.BrightnessLow
        is Action.SetScreenTimeout -> Icons.Rounded.Timer
        is Action.SetStayAwake -> Icons.Rounded.Bedtime
        is Action.SetWallpaper -> Icons.Rounded.Wallpaper
        is Action.SetAlwaysOnDisplay -> Icons.Rounded.WatchLater
        is Action.SetDnd -> Icons.Rounded.DoNotDisturbOn
        is Action.SetVolume -> Icons.AutoMirrored.Rounded.VolumeUp
        is Action.Vibrate -> Icons.Rounded.Vibration
        is Action.SetRinger -> Icons.AutoMirrored.Rounded.VolumeUp
        is Action.SetFlashlight -> Icons.Rounded.FlashlightOn
        is Action.SetAutoRotate -> Icons.Rounded.ScreenRotation
        is Action.SetScreenRotation -> Icons.Rounded.ScreenRotation
        is Action.SetBatterySaver -> Icons.Rounded.PowerSettingsNew
        is Action.SetDataSaver -> Icons.Rounded.SignalCellular4Bar
        is Action.SetNfc -> Icons.Rounded.Nfc
        is Action.SetNothingFeature -> Icons.Rounded.Tune
        is Action.SetLocationMode -> Icons.Rounded.LocationOn
        is Action.SetRefreshRate -> Icons.Rounded.Settings
        is Action.SetAutoSync -> Icons.Rounded.Snooze
        is Action.LockScreen -> Icons.Rounded.Lock
        is Action.TakeScreenshot -> Icons.AutoMirrored.Rounded.MobileScreenShare
        is Action.ClearNotifications -> Icons.Rounded.Notifications
        is Action.ShowNotification -> Icons.Rounded.Campaign
        is Action.OpenUrl -> Icons.Rounded.Link
        is Action.LaunchApp -> Icons.Rounded.OpenInBrowser
        is Action.OpenSettingsScreen -> Icons.Rounded.Settings
        is Action.MediaControl -> Icons.AutoMirrored.Rounded.VolumeUp
        is Action.Wait -> Icons.Rounded.Snooze
        is Action.SendSms -> Icons.Rounded.Sms
        is Action.CopyText -> Icons.Rounded.ContentCopy
        is Action.TextTransform -> Icons.Rounded.FormatSize
        is Action.WriteSetting -> Icons.Rounded.Settings
        is Action.SetGlyphInterface -> Icons.Rounded.ToggleOn
        is Action.SetFontScale -> Icons.Rounded.FormatSize
        is Action.SetNightLight -> Icons.Rounded.WbTwilight
        is Action.SetColorInversion -> Icons.Rounded.InvertColors
        is Action.SetDaltonizer -> Icons.Rounded.Palette
        is Action.SetSensorPrivacy -> Icons.Rounded.MicOff
        is Action.SetOneHandedMode -> Icons.Rounded.PhoneAndroid
        is Action.SetAlarm -> Icons.Rounded.Alarm
        is Action.SetTimer -> Icons.Rounded.Timer
        is Action.OpenClock -> Icons.Rounded.AccessTime
        is Action.HttpRequest -> Icons.Rounded.Http
        is Action.ShellCommand -> Icons.Rounded.Terminal
        is Action.ShowToast -> Icons.Rounded.Message
        is Action.SpeakText -> Icons.Rounded.RecordVoiceOver
        is Action.RunMode -> Icons.Rounded.PlayCircle
        is Action.SetModeEnabled -> Icons.Rounded.ToggleOn
        is Action.RejectCall -> Icons.Rounded.CallEnd
        is Action.SpeakerPhone -> Icons.AutoMirrored.Rounded.VolumeUp
        is Action.ForceStopApp -> Icons.Rounded.Block
        is Action.ExpandStatusBar -> Icons.Rounded.UnfoldMore
        is Action.SendBroadcast -> Icons.Rounded.Send
        is Action.AppPair -> Icons.Rounded.Apps
        is Action.HomeShortcut -> Icons.Rounded.InstallMobile
        is Action.QsTile -> Icons.Rounded.Settings
        is Action.DndExceptions -> Icons.Rounded.DoNotDisturbOn
        is Action.AppUsageLimits -> Icons.Rounded.Timer
        is Action.PeriodicCleanup -> Icons.Rounded.Schedule
        is Action.OcrText -> Icons.Rounded.FormatSize
        is Action.SetVariable, is Action.JsonExtract -> Icons.Rounded.DataObject
        is Action.WithPolicy -> iconForAction(action.action)
        is Action.Conditional -> iconForAction(action.action)
        is Action.Group -> Icons.Rounded.Bolt
        is Action.SetGlyph, is Action.SetGlyphMatrix, is Action.GlyphAnimate,
        is Action.GlyphProgress, is Action.GlyphText, is Action.GlyphScrollingText,
        is Action.GlyphPreset, is Action.GlyphIcon, is Action.GlyphNumber,
        is Action.GlyphCountdown, is Action.GlyphMusic, is Action.GlyphTurnOff,
        -> Icons.Rounded.Lightbulb
    }

/** Icon for a device-state key — mirrors the trigger catalog's spec icons. */
private fun iconForDeviceStateKey(key: String): ImageVector =
    when (key) {
        DeviceStateKeys.POWER_SAVING -> Icons.Rounded.BatterySaver
        DeviceStateKeys.CHARGING_LIMIT, DeviceStateKeys.BATTERY_SHARE,
        DeviceStateKeys.BATTERY_SHARE_LIMIT,
        -> Icons.Rounded.BatteryChargingFull
        DeviceStateKeys.DND_ACTIVE -> Icons.Rounded.DoNotDisturbOn
        DeviceStateKeys.RINGER_MODE, DeviceStateKeys.VOLUME_MEDIA,
        DeviceStateKeys.VOLUME_RING, DeviceStateKeys.VOLUME_ALARM,
        -> Icons.AutoMirrored.Rounded.VolumeUp
        DeviceStateKeys.HEADPHONES -> Icons.Rounded.Headphones
        DeviceStateKeys.DARK_MODE -> Icons.Rounded.DarkMode
        DeviceStateKeys.AUTO_ROTATE -> Icons.Rounded.ScreenRotation
        DeviceStateKeys.AOD -> Icons.Rounded.WatchLater
        DeviceStateKeys.THERMAL -> Icons.Rounded.Thermostat
        DeviceStateKeys.ORIENTATION -> Icons.Rounded.Rotate90DegreesCcw
        DeviceStateKeys.PROXIMITY -> Icons.Rounded.NearMe
        DeviceStateKeys.AMBIENT_LIGHT -> Icons.Rounded.WbSunny
        DeviceStateKeys.PRESSURE_HPA -> Icons.Rounded.Speed
        DeviceStateKeys.RELATIVE_HUMIDITY -> Icons.Rounded.WaterDrop
        DeviceStateKeys.DOZE_IDLE -> Icons.Rounded.Bedtime
        DeviceStateKeys.EXTERNAL_DISPLAY -> Icons.Rounded.Cast
        DeviceStateKeys.WIFI_RADIO -> Icons.Rounded.Wifi
        DeviceStateKeys.BLUETOOTH_RADIO -> Icons.Rounded.Bluetooth
        DeviceStateKeys.NFC -> Icons.Rounded.Nfc
        DeviceStateKeys.LOCATION -> Icons.Rounded.LocationOn
        DeviceStateKeys.HOTSPOT -> Icons.Rounded.WifiTethering
        DeviceStateKeys.MOBILE_DATA -> Icons.Rounded.SignalCellular4Bar
        DeviceStateKeys.DATA_SAVER -> Icons.Rounded.DataSaverOn
        DeviceStateKeys.AIRPLANE -> Icons.Rounded.AirplanemodeActive
        DeviceStateKeys.GLYPH_INTERFACE, DeviceStateKeys.GLYPH_CHARGE_LED ->
            Icons.Rounded.Lightbulb
        else -> Icons.Rounded.Settings
    }

/** Package name carried by a trigger/condition/action, if any — for app icons. */
internal fun appPackageOf(item: Any): String? =
    when (item) {
        is Trigger.AppOpened -> item.packages.firstOrNull() ?: item.pkg
        is Trigger.AppClosed -> item.packages.firstOrNull() ?: item.pkg
        is Trigger.AppBackgroundStarted -> item.packages.firstOrNull()
        is Trigger.Notification -> item.pkg
        is Trigger.MediaPlayback -> item.packageName
        is Trigger.MediaTrackChanged -> item.packageName
        is Condition.AppInForeground -> item.pkg
        is Condition.NotificationPresent -> item.pkg
        is Action.LaunchApp -> item.packages.firstOrNull()
        is Action.OpenUrl -> item.packageName
        is Action.OpenSettingsScreen -> item.pkg
        is Action.Conditional -> appPackageOf(item.action)
        is Action.WithPolicy -> appPackageOf(item.action)
        else -> null
    }
