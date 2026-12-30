package com.tdvorak.nothingmodes.ui.screens

import android.content.Context
import com.tdvorak.nothingmodes.capabilities.localizedActionDescription
import com.tdvorak.nothingmodes.capabilities.localizedOnOff
import com.tdvorak.nothingmodes.capabilities.localizedRingerMode
import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.ChargerSource
import com.tdvorak.nothingmodes.engine.model.CmpOp
import com.tdvorak.nothingmodes.engine.model.Condition
import com.tdvorak.nothingmodes.engine.model.DeviceStateKeys
import com.tdvorak.nothingmodes.engine.model.SolarEvent
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.model.allTriggers
import com.tdvorak.nothingmodes.engine.model.targetPackages
import com.tdvorak.nothingmodes.strings.R as StringsR
import com.tdvorak.nothingmodes.ui.util.DisplayUnits
import java.time.DayOfWeek
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

fun localizedActionTitle(
    context: Context,
    action: Action,
): String {
    val res =
        when (action) {
            is Action.SetWifi -> StringsR.string.act_title_wifi
            is Action.SetBluetooth -> StringsR.string.act_title_bluetooth
            is Action.ConnectBluetoothDevice -> StringsR.string.act_title_bt_connect
            is Action.DisconnectBluetoothDevice -> StringsR.string.act_title_bt_disconnect
            is Action.ForgetBluetoothDevice -> StringsR.string.act_title_bt_forget
            is Action.SetMobileData -> StringsR.string.act_title_mobile_data
            is Action.SetAirplaneMode -> StringsR.string.act_title_airplane
            is Action.SetDarkMode -> StringsR.string.act_title_dark_mode
            is Action.SetBrightness -> StringsR.string.act_title_brightness
            is Action.SetAutoBrightness -> StringsR.string.act_title_auto_brightness
            is Action.SetExtraDim -> StringsR.string.act_title_extra_dim
            is Action.SetUltraDim -> StringsR.string.act_title_ultra_dim
            is Action.SetScreenTimeout -> StringsR.string.act_title_screen_timeout
            is Action.SetWallpaper -> StringsR.string.act_title_wallpaper
            is Action.SetAlwaysOnDisplay -> StringsR.string.act_title_aod
            is Action.SetDnd -> StringsR.string.act_title_dnd
            is Action.SetVolume -> StringsR.string.act_title_volume
            is Action.Vibrate -> StringsR.string.act_title_vibrate
            is Action.SetAutoRotate -> StringsR.string.act_title_auto_rotate
            is Action.SetBatterySaver -> StringsR.string.act_title_battery_saver
            is Action.SetLocationMode -> StringsR.string.act_title_location_mode
            is Action.OpenSettingsScreen -> StringsR.string.act_title_open_settings
            is Action.SetFlashlight -> StringsR.string.act_title_flashlight
            is Action.GlyphPreset -> StringsR.string.act_title_glyph_preset
            is Action.GlyphText -> StringsR.string.act_title_glyph_text
            is Action.GlyphScrollingText -> StringsR.string.act_title_glyph_scrolling
            is Action.GlyphIcon -> StringsR.string.act_title_glyph_design
            is Action.SetGlyphInterface -> StringsR.string.act_title_glyph_interface
            is Action.GlyphNumber -> StringsR.string.act_title_glyph_number
            is Action.GlyphCountdown -> StringsR.string.act_title_glyph_countdown
            is Action.GlyphMusic -> StringsR.string.act_title_glyph_music
            is Action.CopyText -> StringsR.string.act_title_copy_text
            is Action.SetVariable -> StringsR.string.act_title_set_var
            is Action.JsonExtract -> StringsR.string.act_title_json_extract
            is Action.WithPolicy -> return localizedActionTitle(context, action.action)
            is Action.OpenUrl -> StringsR.string.act_title_open_url
            is Action.LaunchApp -> StringsR.string.act_title_launch_app
            is Action.ShowNotification -> StringsR.string.act_title_show_notif
            is Action.Wait -> StringsR.string.act_title_wait
            is Action.SetRinger -> StringsR.string.act_title_ringer
            is Action.SetNfc -> StringsR.string.act_title_nfc
            is Action.SetNothingFeature -> StringsR.string.act_title_nothing_feature
            is Action.SetDataSaver -> StringsR.string.act_title_data_saver
            is Action.SetStayAwake -> StringsR.string.act_title_stay_awake
            is Action.SetHotspot -> StringsR.string.act_title_hotspot
            is Action.SetAutoSync -> StringsR.string.act_title_auto_sync
            is Action.SetRefreshRate -> StringsR.string.act_title_refresh_rate
            is Action.SetScreenRotation -> StringsR.string.act_title_screen_rotation
            is Action.MediaControl -> StringsR.string.act_title_media_control
            is Action.SendSms -> StringsR.string.act_title_send_sms
            is Action.LockScreen -> StringsR.string.act_title_lock_screen
            is Action.ClearNotifications -> StringsR.string.act_title_clear_notifs
            is Action.TakeScreenshot -> StringsR.string.act_title_screenshot
            is Action.WriteSetting -> StringsR.string.act_title_write_setting
            is Action.SetGlyph -> StringsR.string.act_title_glyph
            is Action.SetGlyphMatrix -> StringsR.string.act_title_glyph_matrix
            is Action.GlyphProgress -> StringsR.string.act_title_glyph_progress
            is Action.GlyphAnimate -> StringsR.string.act_title_glyph_animate
            is Action.GlyphTurnOff -> StringsR.string.act_title_glyph_off
            is Action.SetFontScale -> StringsR.string.act_title_font_scale
            is Action.SetNightLight -> StringsR.string.act_title_night_light
            is Action.SetColorInversion -> StringsR.string.act_title_color_inversion
            is Action.SetDaltonizer -> StringsR.string.act_title_color_correction
            is Action.SetSensorPrivacy -> StringsR.string.act_title_sensor_privacy
            is Action.SetOneHandedMode -> StringsR.string.act_title_one_handed
            is Action.SetAlarm -> StringsR.string.act_title_set_alarm
            is Action.SetTimer -> StringsR.string.act_title_set_timer
            is Action.OpenClock -> StringsR.string.act_title_open_clock
            is Action.HttpRequest -> StringsR.string.act_title_http_request
            is Action.ShellCommand -> StringsR.string.act_title_shell_command
            is Action.ShowToast -> StringsR.string.act_title_show_toast
            is Action.SpeakText -> StringsR.string.act_title_speak_text
            is Action.RunMode -> StringsR.string.act_title_run_mode
            is Action.SetModeEnabled -> StringsR.string.act_title_set_mode_enabled
            is Action.RejectCall -> StringsR.string.act_title_reject_call
            is Action.SpeakerPhone -> StringsR.string.act_title_speakerphone
            is Action.ForceStopApp -> StringsR.string.act_title_force_stop
            is Action.ExpandStatusBar -> StringsR.string.act_title_expand_status_bar
            is Action.SendBroadcast -> StringsR.string.act_title_send_broadcast
            is Action.Conditional -> return localizedActionTitle(context, action.action)
            is Action.Group -> return action.name
            is Action.DndExceptions -> StringsR.string.act_title_dnd_exceptions
            is Action.PeriodicCleanup -> StringsR.string.act_title_cleanup
            is Action.AppUsageLimits -> StringsR.string.act_title_app_limit
            else -> StringsR.string.act_title_fallback
        }
    return context.getString(res)
}

fun localizedActionDescriptionWithGate(
    context: Context,
    action: Action,
    units: DisplayUnits,
    automationLabel: ((String) -> String?)? = null,
): String =
    when (action) {
        is Action.Conditional ->
            context.getString(
                StringsR.string.act_desc_with_gate,
                localizedActionDescriptionWithGate(context, action.action, units, automationLabel),
                localizedGateConditionDescription(context, action.condition, units),
            )
        else -> localizedActionDescription(context, action, automationLabel)
    }

fun localizedGateConditionDescription(
    context: Context,
    condition: Condition,
    units: DisplayUnits,
): String =
    when (condition) {
        is Condition.And -> condition.all.joinToString(context.getString(StringsR.string.common_and_join)) { localizedGateConditionDescription(context, it, units) }
        is Condition.Or -> condition.any.joinToString(context.getString(StringsR.string.common_or_join)) { localizedGateConditionDescription(context, it, units) }
        is Condition.Not ->
            context.getString(
                StringsR.string.common_not_prefix,
                when (val inner = condition.cond) {
                    is Condition.And, is Condition.Or ->
                        "(${localizedGateConditionDescription(context, inner, units)})"
                    else -> localizedGateConditionDescription(context, inner, units)
                },
            )
        else -> localizedConditionDescription(context, condition, units)
    }

fun localizedCronToSummary(
    context: Context,
    cron: String,
    units: DisplayUnits,
): String {
    val parts = cron.split(" ").filter { it.isNotBlank() }
    if (parts.size < 5) return cron

    val minute = parts[0]
    val hour = parts[1]
    val dayOfMonth = parts[2]
    val month = parts[3]
    val dayOfWeek = parts[4]

    if (hour == "*" || minute == "*") return context.getString(StringsR.string.common_every_minute)

    val time = units.formatLocalTime("${hour.padStart(2, '0')}:${minute.padStart(2, '0')}")
    val locale = Locale.getDefault()
    val dayLabel =
        when {
            dayOfMonth != "*" && month != "*" -> {
                val months = month.split(",").joinToString(", ") { localizedMonthShort(it, locale) }
                dayOfMonth.split(",").joinToString(", ") {
                    if (it.trim() == "L") context.getString(StringsR.string.common_last_day_of_month, months) else "${it.trim()}.$months"
                }
            }
            dayOfMonth != "*" -> {
                val labels = dayOfMonth.split(",").map { val t = it.trim(); if (t == "L") context.getString(StringsR.string.common_last_day) else t }
                context.getString(StringsR.string.common_monthly_on, labels.joinToString(", "))
            }
            dayOfWeek == "*" -> context.getString(StringsR.string.common_daily)
            dayOfWeek == "1-5" -> context.getString(StringsR.string.common_weekdays)
            dayOfWeek == "0,6" || dayOfWeek == "6,0" -> context.getString(StringsR.string.common_weekend)
            dayOfWeek == "5,6" -> context.getString(StringsR.string.common_fri_sat)
            dayOfWeek.contains(",") -> dayOfWeek.split(",").joinToString(", ") { localizedCronDayShort(it.trim(), locale) }
            dayOfWeek.contains("-") -> {
                val range = dayOfWeek.split("-")
                "${localizedCronDayShort(range[0], locale)}-${localizedCronDayShort(range[1], locale)}"
            }
            else -> localizedCronDayShort(dayOfWeek, locale)
        }
    return context.getString(StringsR.string.common_day_at_time, dayLabel, time)
}

private fun localizedMonthShort(
    month: String,
    locale: Locale,
): String =
    Month.of(month.trim().toIntOrNull()?.coerceIn(1, 12) ?: 1).getDisplayName(TextStyle.SHORT, locale)

private fun localizedCronDayShort(
    day: String,
    locale: Locale,
): String =
    when (day) {
        "0", "7" -> DayOfWeek.SUNDAY.getDisplayName(TextStyle.SHORT, locale)
        "1" -> DayOfWeek.MONDAY.getDisplayName(TextStyle.SHORT, locale)
        "2" -> DayOfWeek.TUESDAY.getDisplayName(TextStyle.SHORT, locale)
        "3" -> DayOfWeek.WEDNESDAY.getDisplayName(TextStyle.SHORT, locale)
        "4" -> DayOfWeek.THURSDAY.getDisplayName(TextStyle.SHORT, locale)
        "5" -> DayOfWeek.FRIDAY.getDisplayName(TextStyle.SHORT, locale)
        "6" -> DayOfWeek.SATURDAY.getDisplayName(TextStyle.SHORT, locale)
        else -> day
    }

fun localizedDeviceStateLabel(
    context: Context,
    key: String,
): String {
    val res =
        when (key) {
            DeviceStateKeys.POWER_SAVING -> StringsR.string.ds_power_saving
            DeviceStateKeys.DND_ACTIVE -> StringsR.string.ds_dnd_active
            DeviceStateKeys.RINGER_MODE -> StringsR.string.ds_ringer_mode
            DeviceStateKeys.VOLUME_MEDIA -> StringsR.string.ds_volume_media
            DeviceStateKeys.VOLUME_RING -> StringsR.string.ds_volume_ring
            DeviceStateKeys.VOLUME_ALARM -> StringsR.string.ds_volume_alarm
            DeviceStateKeys.HEADPHONES -> StringsR.string.ds_headphones
            DeviceStateKeys.NFC -> StringsR.string.ds_nfc
            DeviceStateKeys.LOCATION -> StringsR.string.ds_location
            DeviceStateKeys.DATA_SAVER -> StringsR.string.ds_data_saver
            DeviceStateKeys.HOTSPOT -> StringsR.string.ds_hotspot
            DeviceStateKeys.WIFI_RADIO -> StringsR.string.ds_wifi_radio
            DeviceStateKeys.BLUETOOTH_RADIO -> StringsR.string.ds_bluetooth_radio
            DeviceStateKeys.AIRPLANE -> StringsR.string.ds_airplane
            DeviceStateKeys.MOBILE_DATA -> StringsR.string.ds_mobile_data
            DeviceStateKeys.AUTO_ROTATE -> StringsR.string.ds_auto_rotate
            DeviceStateKeys.AOD -> StringsR.string.ds_aod
            DeviceStateKeys.DARK_MODE -> StringsR.string.ds_dark_mode
            DeviceStateKeys.CHARGING_STATUS -> StringsR.string.ds_charging_status
            DeviceStateKeys.CHARGING_LIMIT -> StringsR.string.ds_charging_limit
            DeviceStateKeys.BATTERY_SHARE -> StringsR.string.ds_battery_share
            DeviceStateKeys.BATTERY_SHARE_LIMIT -> StringsR.string.ds_battery_share_limit
            DeviceStateKeys.GLYPH_INTERFACE -> StringsR.string.ds_glyph_interface
            DeviceStateKeys.GLYPH_CHARGE_LED -> StringsR.string.ds_glyph_charge_led
            DeviceStateKeys.THERMAL -> StringsR.string.ds_thermal
            DeviceStateKeys.ORIENTATION -> StringsR.string.ds_orientation
            DeviceStateKeys.PROXIMITY -> StringsR.string.ds_proximity
            DeviceStateKeys.AMBIENT_LIGHT -> StringsR.string.ds_ambient_light
            DeviceStateKeys.PRESSURE_HPA -> StringsR.string.ds_pressure_hpa
            DeviceStateKeys.RELATIVE_HUMIDITY -> StringsR.string.ds_relative_humidity
            DeviceStateKeys.DOZE_IDLE -> StringsR.string.ds_doze_idle
            DeviceStateKeys.EXTERNAL_DISPLAY -> StringsR.string.ds_external_display
            else -> return key.replace('_', ' ').replaceFirstChar { it.uppercase() }
        }
    return context.getString(res)
}

fun localizedDeviceStateValueLabel(
    context: Context,
    key: String,
    value: String,
): String =
    when {
        value == DeviceStateKeys.ANY_VALUE -> context.getString(StringsR.string.ds_any_change)
        key == DeviceStateKeys.THERMAL ->
            when (value) {
                "0" -> context.getString(StringsR.string.thermal_0)
                "1" -> context.getString(StringsR.string.thermal_1)
                "2" -> context.getString(StringsR.string.thermal_2)
                "3" -> context.getString(StringsR.string.thermal_3)
                "4" -> context.getString(StringsR.string.thermal_4)
                "5" -> context.getString(StringsR.string.thermal_5)
                "6" -> context.getString(StringsR.string.thermal_6)
                else -> value
            }
        value == "true" -> context.getString(StringsR.string.state_on)
        value == "false" -> context.getString(StringsR.string.state_off)
        else -> value.replaceFirstChar { it.uppercase() }
    }

fun localizedChargerSourceDescription(
    context: Context,
    source: ChargerSource,
): String =
    context.getString(
        when (source) {
            ChargerSource.AC -> StringsR.string.charger_desc_ac
            ChargerSource.USB -> StringsR.string.charger_desc_usb
            ChargerSource.WIRELESS -> StringsR.string.charger_desc_wireless
            ChargerSource.DOCK -> StringsR.string.charger_desc_dock
        },
    )

fun localizedTriggerTypeDescription(
    context: Context,
    trigger: Trigger,
): String =
    when (trigger) {
        is Trigger.Time -> context.getString(StringsR.string.trig_type_time)
        is Trigger.TimeWindow -> context.getString(StringsR.string.trig_type_time_window)
        is Trigger.Interval -> context.getString(StringsR.string.interval_title)
        is Trigger.Solar -> context.getString(StringsR.string.trig_type_solar)
        is Trigger.Immediate -> context.getString(StringsR.string.trig_type_immediate)
        is Trigger.Notification -> context.getString(StringsR.string.trig_type_notification)
        is Trigger.PhoneState -> context.getString(StringsR.string.trig_type_phone_state)
        is Trigger.Connectivity -> context.getString(StringsR.string.trig_type_connectivity)
        is Trigger.Boot -> context.getString(StringsR.string.trig_type_boot)
        is Trigger.ScreenshotTaken -> context.getString(StringsR.string.trig_type_screenshot)
        is Trigger.NfcTag -> context.getString(StringsR.string.trig_type_nfc)
        is Trigger.BatteryLevel -> context.getString(StringsR.string.trig_type_battery)
        is Trigger.ScreenStateTrigger -> context.getString(StringsR.string.trig_type_screen)
        is Trigger.AppOpened -> context.getString(StringsR.string.trig_type_app_opened)
        is Trigger.AppClosed -> context.getString(StringsR.string.trig_type_app_closed)
        is Trigger.AppBackgroundStarted -> context.getString(StringsR.string.trig_type_app_background)
        is Trigger.Geofence -> context.getString(StringsR.string.trig_type_geofence)
        is Trigger.Manual -> context.getString(StringsR.string.trig_type_immediate)
        is Trigger.BluetoothDevice -> context.getString(StringsR.string.trig_type_bluetooth)
        is Trigger.WifiConnected -> context.getString(StringsR.string.trig_type_wifi)
        is Trigger.CalendarEvent -> context.getString(StringsR.string.trig_type_calendar)
        is Trigger.ChargerConnected -> context.getString(StringsR.string.trig_type_charger)
        is Trigger.DeviceUnlocked -> context.getString(StringsR.string.trig_type_unlocked)
        is Trigger.DeviceLocked -> context.getString(StringsR.string.trig_type_locked)
        is Trigger.TorchState -> context.getString(StringsR.string.trig_type_torch)
        is Trigger.MediaPlayback -> context.getString(StringsR.string.trig_type_media_playback)
        is Trigger.MediaTrackChanged -> context.getString(StringsR.string.trig_type_media_track)
        is Trigger.HeadphonesConnected -> context.getString(StringsR.string.trig_type_headphones)
        is Trigger.AppInstalledRemoved -> context.getString(StringsR.string.trig_type_app_pkg)
        is Trigger.IntentReceived -> context.getString(StringsR.string.trig_type_intent)
        is Trigger.Webhook -> context.getString(StringsR.string.trig_type_webhook)
        is Trigger.FailedLogin -> context.getString(StringsR.string.trig_type_failed_login)
        is Trigger.Shake -> context.getString(StringsR.string.trig_type_shake)
        is Trigger.AlarmDismissed -> context.getString(StringsR.string.trig_type_alarm_dismissed)
        is Trigger.DeviceState ->
            context.getString(StringsR.string.trig_type_device_state, localizedDeviceStateLabel(context, trigger.key).lowercase())
    }

fun localizedTriggerDescription(
    context: Context,
    trigger: Trigger,
    units: DisplayUnits,
    appLabel: (String) -> String = { it },
): String =
    when (trigger) {
        is Trigger.Time ->
            trigger.at?.let { context.getString(StringsR.string.trig_desc_once, units.formatIsoMinute(it)) }
                ?: trigger.cron?.let { localizedCronToSummary(context, it, units) }
                ?: trigger.afterMs?.let { context.getString(StringsR.string.trig_desc_in_seconds, it / 1000) }
                ?: context.getString(StringsR.string.trig_desc_time_based)
        is Trigger.TimeWindow ->
            "${units.formatLocalTime(trigger.startLocal)}-${units.formatLocalTime(trigger.endLocal)}"
        is Trigger.Interval -> context.getString(StringsR.string.interval_every, intervalLabel(trigger.intervalMs))
        is Trigger.Solar -> {
            val base = localizedEnumLabel(context, trigger.event)
            val offset =
                when {
                    trigger.offsetMinutes > 0 -> " +${trigger.offsetMinutes}m"
                    trigger.offsetMinutes < 0 -> " ${trigger.offsetMinutes}m"
                    else -> ""
                }
            base + offset
        }
        is Trigger.Immediate -> context.getString(StringsR.string.trig_desc_immediate)
        is Trigger.Notification ->
            if (trigger.pkg.isBlank()) {
                context.getString(StringsR.string.trig_desc_notif_any)
            } else {
                context.getString(StringsR.string.trig_desc_notif_from, appLabel(trigger.pkg))
            }
        is Trigger.PhoneState ->
            context.getString(StringsR.string.trig_desc_phone, localizedEnumLabel(context, trigger.event))
        is Trigger.Connectivity ->
            context.getString(
                StringsR.string.trig_desc_conn,
                localizedEnumLabel(context, trigger.medium),
                localizedEnumLabel(context, trigger.state),
            )
        is Trigger.Boot -> context.getString(StringsR.string.trig_desc_boot)
        is Trigger.ScreenshotTaken -> context.getString(StringsR.string.trig_desc_screenshot)
        is Trigger.NfcTag -> context.getString(StringsR.string.trig_desc_nfc)
        is Trigger.BatteryLevel -> context.getString(StringsR.string.trig_desc_battery, trigger.level)
        is Trigger.ScreenStateTrigger -> context.getString(StringsR.string.trig_desc_screen, localizedEnumLabel(context, trigger.state))
        is Trigger.AppOpened ->
            context.getString(
                StringsR.string.trig_desc_app_opened,
                trigger.targetPackages.joinToString(", ") { appLabel(it) },
            )
        is Trigger.AppClosed ->
            context.getString(
                StringsR.string.trig_desc_app_closed,
                trigger.targetPackages.joinToString(", ") { appLabel(it) },
            )
        is Trigger.AppBackgroundStarted ->
            context.getString(
                StringsR.string.trig_desc_app_background,
                trigger.packages.joinToString(", ") { appLabel(it) },
            )
        is Trigger.Geofence -> context.getString(StringsR.string.trig_desc_geofence, units.formatDistance(trigger.radiusM))
        is Trigger.Manual -> context.getString(StringsR.string.trig_desc_manual)
        is Trigger.BluetoothDevice -> {
            val state = localizedEnumLabel(context, trigger.state).lowercase()
            if (trigger.deviceName != null) {
                context.getString(StringsR.string.trig_desc_bt_device_named, state, trigger.deviceName)
            } else {
                context.getString(StringsR.string.trig_desc_bt_device, state)
            }
        }
        is Trigger.WifiConnected ->
            if (trigger.ssid != null) {
                context.getString(StringsR.string.trig_desc_wifi_ssid, trigger.ssid)
            } else {
                context.getString(StringsR.string.trig_desc_wifi)
            }
        is Trigger.CalendarEvent -> {
            val dir = localizedEnumLabel(context, trigger.direction).lowercase()
            when {
                trigger.events.size > 1 ->
                    context.getString(StringsR.string.trig_desc_calendar_multi, dir, trigger.events.first().title, trigger.events.size - 1)
                trigger.events.isNotEmpty() ->
                    context.getString(StringsR.string.trig_desc_calendar_named, dir, trigger.events.first().title)
                trigger.titleMatch != null ->
                    context.getString(StringsR.string.trig_desc_calendar_named, dir, trigger.titleMatch)
                else ->
                    context.getString(StringsR.string.trig_desc_calendar, dir)
            }
        }
        is Trigger.ChargerConnected -> {
            val base = context.getString(if (trigger.connected) StringsR.string.trig_desc_charger_on else StringsR.string.trig_desc_charger_off)
            trigger.source?.let { context.getString(StringsR.string.trig_desc_charger_source, base, localizedEnumLabel(context, it)) } ?: base
        }
        is Trigger.DeviceUnlocked -> context.getString(StringsR.string.trig_desc_unlocked)
        is Trigger.DeviceLocked -> context.getString(StringsR.string.trig_desc_locked)
        is Trigger.TorchState -> context.getString(StringsR.string.trig_desc_torch, localizedOnOff(context, trigger.on).lowercase())
        is Trigger.MediaPlayback -> {
            val base = context.getString(if (trigger.playing) StringsR.string.trig_desc_media_playing else StringsR.string.trig_desc_media_stopped)
            trigger.packageName?.let { context.getString(StringsR.string.trig_desc_media_pkg, base, appLabel(it)) } ?: base
        }
        is Trigger.MediaTrackChanged -> {
            val pkg = trigger.packageName
            if (pkg != null) {
                context.getString(StringsR.string.trig_desc_track_changed_pkg, appLabel(pkg))
            } else {
                context.getString(StringsR.string.trig_desc_track_changed)
            }
        }
        is Trigger.HeadphonesConnected ->
            context.getString(if (trigger.connected) StringsR.string.trig_desc_headphones_on else StringsR.string.trig_desc_headphones_off)
        is Trigger.AppInstalledRemoved -> {
            val base = context.getString(if (trigger.installed) StringsR.string.trig_desc_app_installed else StringsR.string.trig_desc_app_removed)
            trigger.packageName?.let { context.getString(StringsR.string.trig_desc_media_pkg, base, appLabel(it)) } ?: base
        }
        is Trigger.IntentReceived -> context.getString(StringsR.string.trig_desc_intent, trigger.action.take(30))
        is Trigger.Webhook -> context.getString(StringsR.string.trig_desc_webhook, trigger.path.trim('/').take(30))
        Trigger.FailedLogin -> context.getString(StringsR.string.trig_desc_failed_login)
        Trigger.Shake -> context.getString(StringsR.string.trig_desc_shake)
        is Trigger.AlarmDismissed ->
            trigger.labelMatch?.takeIf { it.isNotBlank() }?.let {
                context.getString(StringsR.string.trig_desc_alarm_dismissed_named, it)
            } ?: context.getString(StringsR.string.trig_desc_alarm_dismissed)
        is Trigger.DeviceState ->
            context.getString(
                StringsR.string.trig_desc_device_state,
                localizedDeviceStateLabel(context, trigger.key),
                localizedDeviceStateValueLabel(context, trigger.key, trigger.value),
            )
    }

/** All triggers of an automation joined for list/detail summaries. */
fun localizedAutomationTriggerDescription(
    context: Context,
    automation: Automation,
    units: DisplayUnits,
    appLabel: (String) -> String = { it },
): String =
    automation.allTriggers.joinToString(" / ") {
        localizedTriggerDescription(context, it, units, appLabel)
    }

private fun localizedCmpSymbol(
    context: Context,
    op: CmpOp,
): String =
    when (op) {
        CmpOp.EQ -> "="
        CmpOp.NEQ -> "!="
        CmpOp.GT -> ">"
        CmpOp.LT -> "<"
        CmpOp.GTE -> "≥"
        CmpOp.LTE -> "≤"
        CmpOp.CONTAINS -> context.getString(StringsR.string.cond_cmp_contains_symbol)
    }

fun localizedConditionDescription(
    context: Context,
    condition: Condition,
    units: DisplayUnits,
): String =
    when (condition) {
        is Condition.TimeWindow ->
            context.getString(
                StringsR.string.cond_desc_time_window,
                units.formatLocalTime(condition.startLocal),
                units.formatLocalTime(condition.endLocal),
            )
        is Condition.DayOfWeekCondition -> {
            val locale = Locale.getDefault()
            val days =
                condition.days.joinToString {
                    DayOfWeek.of(it.ordinal + 1).getDisplayName(TextStyle.SHORT, locale)
                }
            context.getString(StringsR.string.cond_desc_days, days)
        }
        is Condition.BatteryLevel ->
            context.getString(StringsR.string.cond_desc_battery, localizedCmpSymbol(context, condition.op), condition.level)
        is Condition.Charging ->
            context.getString(if (condition.isCharging) StringsR.string.cond_desc_charging else StringsR.string.cond_desc_not_charging)
        is Condition.WifiConnected ->
            if (condition.ssid != null) {
                context.getString(StringsR.string.cond_desc_wifi_ssid, condition.ssid)
            } else {
                context.getString(StringsR.string.cond_desc_wifi)
            }
        is Condition.BluetoothConnected ->
            if (condition.deviceName != null) {
                context.getString(StringsR.string.cond_desc_bt_named, condition.deviceName)
            } else {
                context.getString(StringsR.string.cond_desc_bt)
            }
        is Condition.ScreenStateCondition ->
            context.getString(StringsR.string.cond_desc_screen, localizedEnumLabel(context, condition.state).lowercase())
        is Condition.CurrentModeActive -> context.getString(StringsR.string.cond_desc_mode_active)
        is Condition.AppInForeground -> context.getString(StringsR.string.cond_desc_app_fg, condition.pkg)
        is Condition.DarkModeActive -> context.getString(StringsR.string.cond_desc_dark_mode, localizedOnOff(context, condition.active).lowercase())
        is Condition.PowerSaving -> context.getString(StringsR.string.cond_desc_power_saving, localizedOnOff(context, condition.on).lowercase())
        is Condition.MediaPlaying ->
            context.getString(if (condition.playing) StringsR.string.cond_desc_media_playing else StringsR.string.cond_desc_media_not_playing)
        is Condition.OrientationIs ->
            context.getString(StringsR.string.cond_desc_orientation, localizedEnumLabel(context, condition.orientation).lowercase())
        is Condition.RingerMode ->
            context.getString(StringsR.string.cond_desc_ringer, localizedRingerMode(context, condition.mode).lowercase())
        is Condition.AirplaneModeOn -> context.getString(StringsR.string.cond_desc_airplane, localizedOnOff(context, condition.on).lowercase())
        is Condition.NfcEnabled ->
            context.getString(if (condition.enabled) StringsR.string.cond_desc_nfc_on else StringsR.string.cond_desc_nfc_off)
        is Condition.LocationEnabled ->
            context.getString(if (condition.enabled) StringsR.string.cond_desc_location_on else StringsR.string.cond_desc_location_off)
        is Condition.CallStateCondition ->
            context.getString(StringsR.string.cond_desc_call, localizedEnumLabel(context, condition.state).lowercase())
        is Condition.AlarmRinging ->
            if (condition.titleMatch != null) {
                context.getString(StringsR.string.cond_desc_alarm_named, condition.titleMatch)
            } else {
                context.getString(StringsR.string.cond_desc_alarm)
            }
        is Condition.ScreenTime ->
            context.getString(StringsR.string.cond_desc_screen_time, localizedCmpSymbol(context, condition.op), condition.minutes)
        is Condition.HeadphonesConnected ->
            context.getString(if (condition.connected) StringsR.string.cond_desc_headphones_on else StringsR.string.cond_desc_headphones_off)
        is Condition.DataSaverOn -> context.getString(StringsR.string.cond_desc_data_saver, localizedOnOff(context, condition.on).lowercase())
        is Condition.AutoSyncOn -> context.getString(StringsR.string.cond_desc_auto_sync, localizedOnOff(context, condition.on).lowercase())
        is Condition.AutoRotateOn -> context.getString(StringsR.string.cond_desc_auto_rotate, localizedOnOff(context, condition.on).lowercase())
        is Condition.VolumeLevel ->
            context.getString(
                StringsR.string.cond_desc_volume,
                localizedEnumLabel(context, condition.stream).lowercase(),
                localizedCmpSymbol(context, condition.op),
                condition.level,
            )
        is Condition.ScreenOffFor ->
            context.getString(StringsR.string.cond_desc_screen_off_for, localizedCmpSymbol(context, condition.op), condition.minutes)
        is Condition.ChargingSource ->
            context.getString(StringsR.string.cond_desc_charging_source, localizedEnumLabel(context, condition.source))
        is Condition.BatteryTemp ->
            context.getString(
                StringsR.string.cond_desc_battery_temp,
                localizedCmpSymbol(context, condition.op),
                units.formatTemperature(condition.celsius),
            )
        is Condition.ThermalLevel ->
            context.getString(StringsR.string.cond_desc_thermal, localizedCmpSymbol(context, condition.op), condition.level)
        is Condition.BooleanState -> {
            val label = localizedBooleanStateLabel(context, condition.key).removeSuffix(" on").removeSuffix(" off")
            context.getString(StringsR.string.cond_desc_state_pair, label, localizedOnOff(context, condition.on).lowercase())
        }
        is Condition.NumericState ->
            context.getString(
                StringsR.string.cond_desc_numeric_state,
                localizedNumericStateLabel(context, condition.key),
                localizedCmpSymbol(context, condition.op),
                condition.value.toString(),
            )
        is Condition.AtLocation ->
            context.getString(
                StringsR.string.cond_desc_at_location,
                units.formatDistance(condition.radiusM),
                String.format("%.4f, %.4f", condition.lat, condition.lng),
            )
        is Condition.EventActive -> context.getString(StringsR.string.cond_desc_event_active, condition.titleMatch)
        is Condition.NotificationPresent ->
            context.getString(StringsR.string.cond_desc_notif_present, condition.pkg, condition.titleMatch)
        is Condition.VariableCompare ->
            context.getString(
                StringsR.string.cond_desc_variable,
                condition.name,
                localizedCmpSymbol(context, condition.op),
                condition.expected,
            )
        is Condition.NetworkMetered ->
            context.getString(if (condition.metered) StringsR.string.cond_desc_net_metered else StringsR.string.cond_desc_net_unmetered)
        is Condition.And -> context.getString(StringsR.string.cond_desc_and, condition.all.size)
        is Condition.Or -> context.getString(StringsR.string.cond_desc_or, condition.any.size)
        is Condition.Not -> context.getString(StringsR.string.cond_desc_not)
    }

fun localizedConditionTypeDescription(
    context: Context,
    condition: Condition,
): String =
    context.getString(
        when (condition) {
            is Condition.TimeWindow -> StringsR.string.cond_type_time_window
            is Condition.DayOfWeekCondition -> StringsR.string.cond_type_days
            is Condition.BatteryLevel -> StringsR.string.cond_type_battery
            is Condition.Charging -> StringsR.string.cond_type_charging
            is Condition.WifiConnected -> StringsR.string.cond_type_wifi
            is Condition.BluetoothConnected -> StringsR.string.cond_type_bt
            is Condition.ScreenStateCondition -> StringsR.string.cond_type_screen
            is Condition.CurrentModeActive -> StringsR.string.cond_type_mode_active
            is Condition.AppInForeground -> StringsR.string.cond_type_app_fg
            is Condition.DarkModeActive -> StringsR.string.cond_type_dark_mode
            is Condition.PowerSaving -> StringsR.string.cond_type_power_saving
            is Condition.MediaPlaying -> StringsR.string.cond_type_media
            is Condition.OrientationIs -> StringsR.string.cond_type_orientation
            is Condition.RingerMode -> StringsR.string.cond_type_ringer
            is Condition.AirplaneModeOn -> StringsR.string.cond_type_airplane
            is Condition.NfcEnabled -> StringsR.string.cond_type_nfc
            is Condition.LocationEnabled -> StringsR.string.cond_type_location
            is Condition.CallStateCondition -> StringsR.string.cond_type_call
            is Condition.AlarmRinging -> StringsR.string.cond_type_alarm
            is Condition.ScreenTime -> StringsR.string.cond_type_screen_time
            is Condition.HeadphonesConnected -> StringsR.string.cond_type_headphones
            is Condition.DataSaverOn -> StringsR.string.cond_type_data_saver
            is Condition.AutoSyncOn -> StringsR.string.cond_type_auto_sync
            is Condition.AutoRotateOn -> StringsR.string.cond_type_auto_rotate
            is Condition.VolumeLevel -> StringsR.string.cond_type_volume
            is Condition.ScreenOffFor -> StringsR.string.cond_type_screen_off_for
            is Condition.ChargingSource -> StringsR.string.cond_type_charging_source
            is Condition.BatteryTemp -> StringsR.string.cond_type_battery_temp
            is Condition.ThermalLevel -> StringsR.string.cond_type_thermal
            is Condition.BooleanState -> StringsR.string.cond_type_boolean_state
            is Condition.NumericState -> StringsR.string.cond_type_numeric_state
            is Condition.AtLocation -> StringsR.string.cond_type_at_location
            is Condition.EventActive -> StringsR.string.cond_type_event_active
            is Condition.NotificationPresent -> StringsR.string.cond_type_notif_present
            is Condition.VariableCompare -> StringsR.string.cond_type_variable
            is Condition.NetworkMetered -> StringsR.string.cond_type_net_metered
            is Condition.And -> StringsR.string.cond_type_and
            is Condition.Or -> StringsR.string.cond_type_or
            is Condition.Not -> StringsR.string.cond_type_not
        },
    )

fun localizedActionRequirementHint(
    context: Context,
    action: Action,
): String? {
    val res =
        when (action) {
            is Action.SetGlyph, is Action.SetGlyphMatrix, is Action.GlyphAnimate,
            is Action.GlyphProgress, is Action.GlyphText, is Action.GlyphScrollingText,
            is Action.GlyphPreset, is Action.GlyphIcon, is Action.GlyphNumber,
            is Action.GlyphCountdown, is Action.GlyphMusic,
            -> StringsR.string.act_req_glyph
            is Action.GlyphTurnOff -> StringsR.string.act_req_glyph_off
            is Action.SetGlyphInterface -> StringsR.string.act_req_glyph_interface
            is Action.SetWifi -> StringsR.string.act_req_wifi
            is Action.SetBluetooth -> StringsR.string.act_req_bt
            is Action.ConnectBluetoothDevice -> StringsR.string.act_req_bt_connect
            is Action.DisconnectBluetoothDevice -> StringsR.string.act_req_bt_disconnect
            is Action.ForgetBluetoothDevice -> StringsR.string.act_req_bt_forget
            is Action.SetMobileData -> StringsR.string.act_req_mobile_data
            is Action.SetAirplaneMode -> StringsR.string.act_req_airplane
            is Action.SetHotspot -> StringsR.string.act_req_hotspot
            is Action.SetNfc -> StringsR.string.act_req_nfc
            is Action.SetNothingFeature -> StringsR.string.act_req_nothing_feature
            is Action.SetDataSaver -> StringsR.string.act_req_data_saver
            is Action.SetAutoSync -> StringsR.string.act_req_auto_sync
            is Action.SetBatterySaver -> StringsR.string.act_req_battery_saver
            is Action.SetAlwaysOnDisplay -> StringsR.string.act_req_aod
            is Action.SetLocationMode -> StringsR.string.act_req_location
            is Action.SetStayAwake -> StringsR.string.act_req_stay_awake
            is Action.SetNightLight -> StringsR.string.act_req_night_light
            is Action.SetColorInversion -> StringsR.string.act_req_color_inversion
            is Action.SetDaltonizer -> StringsR.string.act_req_daltonizer
            is Action.SetOneHandedMode -> StringsR.string.act_req_one_handed
            is Action.SetSensorPrivacy -> StringsR.string.act_req_sensor_privacy
            is Action.SetFontScale,
            is Action.SetBrightness, is Action.SetAutoBrightness, is Action.SetExtraDim,
            is Action.SetScreenTimeout, is Action.SetAutoRotate, is Action.SetScreenRotation,
            is Action.SetRefreshRate, is Action.SetDarkMode,
            -> StringsR.string.act_req_write_settings
            is Action.SetAlarm, is Action.SetTimer -> StringsR.string.act_req_clock_handoff
            is Action.OpenClock -> StringsR.string.act_req_open_clock
            is Action.SetUltraDim -> StringsR.string.act_req_ultra_dim
            is Action.SetDnd -> StringsR.string.act_req_dnd
            is Action.ShowNotification -> StringsR.string.act_req_notif
            is Action.SendSms -> StringsR.string.act_req_sms
            is Action.LockScreen -> StringsR.string.act_req_lock_screen
            is Action.WriteSetting -> StringsR.string.act_req_write_setting
            is Action.TakeScreenshot -> StringsR.string.act_req_screenshot
            is Action.SetFlashlight -> StringsR.string.act_req_flashlight
            is Action.SetWallpaper -> StringsR.string.act_req_wallpaper
            is Action.SetRinger -> StringsR.string.act_req_ringer
            is Action.SetVolume -> StringsR.string.act_req_volume
            is Action.LaunchApp -> StringsR.string.act_req_launch_app
            is Action.OpenUrl -> StringsR.string.act_req_open_url
            is Action.OpenSettingsScreen -> StringsR.string.act_req_open_settings
            is Action.CopyText -> StringsR.string.act_req_copy_text
            is Action.TextTransform -> StringsR.string.act_req_text_transform
            is Action.Wait -> StringsR.string.act_req_wait
            is Action.Vibrate -> StringsR.string.act_req_vibrate
            is Action.MediaControl -> StringsR.string.act_req_media_control
            is Action.ClearNotifications -> StringsR.string.act_req_clear_notifs
            is Action.HttpRequest -> StringsR.string.act_req_http
            is Action.ShellCommand -> StringsR.string.act_req_shell
            is Action.ShowToast -> StringsR.string.act_req_toast
            is Action.SpeakText -> StringsR.string.act_req_speak
            is Action.RunMode -> StringsR.string.act_req_run_mode
            is Action.SetModeEnabled -> StringsR.string.act_req_set_mode_enabled
            is Action.RejectCall -> StringsR.string.act_req_reject_call
            is Action.SpeakerPhone -> StringsR.string.act_req_speakerphone
            is Action.ForceStopApp -> StringsR.string.act_req_force_stop
            is Action.ExpandStatusBar -> StringsR.string.act_req_expand_status_bar
            is Action.SendBroadcast -> StringsR.string.act_req_send_broadcast
            is Action.SetVariable -> StringsR.string.act_req_set_variable
            is Action.JsonExtract -> StringsR.string.act_req_json_extract
            is Action.WithPolicy -> return localizedActionRequirementHint(context, action.action)
            is Action.Conditional -> return localizedActionRequirementHint(context, action.action)
            else -> return null
        }
    return context.getString(res)
}

fun localizedActionFeatureDescription(
    context: Context,
    action: Action,
): String? {
    val res =
        when (action) {
            is Action.SetBrightness -> StringsR.string.act_feat_brightness
            is Action.SetAutoBrightness -> StringsR.string.act_feat_auto_brightness
            is Action.SetExtraDim -> StringsR.string.act_feat_extra_dim
            is Action.SetUltraDim -> StringsR.string.act_feat_ultra_dim
            is Action.SetScreenTimeout -> StringsR.string.act_feat_screen_timeout
            is Action.SetAutoRotate -> StringsR.string.act_feat_auto_rotate
            is Action.SetScreenRotation -> StringsR.string.act_feat_screen_rotation
            is Action.SetRefreshRate -> StringsR.string.act_feat_refresh_rate
            is Action.SetDarkMode -> StringsR.string.act_feat_dark_mode
            is Action.SetStayAwake -> StringsR.string.act_feat_stay_awake
            is Action.SetDnd -> StringsR.string.act_feat_dnd
            is Action.ShowNotification -> StringsR.string.act_feat_notif
            is Action.SendSms -> StringsR.string.act_feat_sms
            is Action.LockScreen -> StringsR.string.act_feat_lock_screen
            is Action.TakeScreenshot -> StringsR.string.act_feat_screenshot
            is Action.WriteSetting -> StringsR.string.act_feat_write_setting
            is Action.GlyphPreset -> StringsR.string.act_feat_glyph_preset
            is Action.GlyphText -> StringsR.string.act_feat_glyph_text
            is Action.GlyphScrollingText -> StringsR.string.act_feat_glyph_scroll
            is Action.GlyphIcon -> StringsR.string.act_feat_glyph_icon
            is Action.GlyphNumber -> StringsR.string.act_feat_glyph_number
            is Action.GlyphCountdown -> StringsR.string.act_feat_glyph_countdown
            is Action.GlyphMusic -> StringsR.string.act_feat_glyph_music
            is Action.GlyphProgress -> StringsR.string.act_feat_glyph_progress
            is Action.GlyphAnimate -> StringsR.string.act_feat_glyph_animate
            is Action.SetGlyph -> StringsR.string.act_feat_glyph
            is Action.SetGlyphMatrix -> StringsR.string.act_feat_glyph_matrix
            is Action.GlyphTurnOff -> StringsR.string.act_feat_glyph_off
            is Action.SetGlyphInterface -> StringsR.string.act_feat_glyph_interface
            is Action.SetWifi -> StringsR.string.act_feat_wifi
            is Action.SetBluetooth -> StringsR.string.act_feat_bt
            is Action.ConnectBluetoothDevice -> StringsR.string.act_feat_bt_connect
            is Action.DisconnectBluetoothDevice -> StringsR.string.act_feat_bt_disconnect
            is Action.ForgetBluetoothDevice -> StringsR.string.act_feat_bt_forget
            is Action.SetMobileData -> StringsR.string.act_feat_mobile_data
            is Action.SetAirplaneMode -> StringsR.string.act_feat_airplane
            is Action.SetHotspot -> StringsR.string.act_feat_hotspot
            is Action.SetNfc -> StringsR.string.act_feat_nfc
            is Action.SetNothingFeature -> StringsR.string.act_feat_nothing_feature
            is Action.SetDataSaver -> StringsR.string.act_feat_data_saver
            is Action.SetAutoSync -> StringsR.string.act_feat_auto_sync
            is Action.SetBatterySaver -> StringsR.string.act_feat_battery_saver
            is Action.SetAlwaysOnDisplay -> StringsR.string.act_feat_aod
            is Action.SetLocationMode -> StringsR.string.act_feat_location
            is Action.SetNightLight -> StringsR.string.act_feat_night_light
            is Action.SetColorInversion -> StringsR.string.act_feat_color_inversion
            is Action.SetDaltonizer -> StringsR.string.act_feat_daltonizer
            is Action.SetOneHandedMode -> StringsR.string.act_feat_one_handed
            is Action.SetSensorPrivacy -> StringsR.string.act_feat_sensor_privacy
            is Action.SetFontScale -> StringsR.string.act_feat_font_scale
            is Action.SetAlarm -> StringsR.string.act_feat_alarm
            is Action.SetTimer -> StringsR.string.act_feat_timer
            is Action.OpenClock -> StringsR.string.act_feat_open_clock
            is Action.SetFlashlight -> StringsR.string.act_feat_flashlight
            is Action.SetRinger -> StringsR.string.act_feat_ringer
            is Action.SetVolume -> StringsR.string.act_feat_volume
            is Action.LaunchApp -> StringsR.string.act_feat_launch_app
            is Action.OpenUrl -> StringsR.string.act_feat_open_url
            is Action.OpenSettingsScreen -> StringsR.string.act_feat_open_settings
            is Action.CopyText -> StringsR.string.act_feat_copy_text
            is Action.TextTransform -> StringsR.string.act_feat_text_transform
            is Action.Wait -> StringsR.string.act_feat_wait
            is Action.Vibrate -> StringsR.string.act_feat_vibrate
            is Action.MediaControl -> StringsR.string.act_feat_media_control
            is Action.ClearNotifications -> StringsR.string.act_feat_clear_notifs
            is Action.SetWallpaper -> StringsR.string.act_feat_wallpaper
            is Action.HttpRequest -> StringsR.string.act_feat_http
            is Action.ShellCommand -> StringsR.string.act_feat_shell
            is Action.ShowToast -> StringsR.string.act_feat_toast
            is Action.SpeakText -> StringsR.string.act_feat_speak
            is Action.RunMode -> StringsR.string.act_feat_run_mode
            is Action.SetModeEnabled -> StringsR.string.act_feat_set_mode_enabled
            is Action.RejectCall -> StringsR.string.act_feat_reject_call
            is Action.SpeakerPhone -> StringsR.string.act_feat_speakerphone
            is Action.ForceStopApp -> StringsR.string.act_feat_force_stop
            is Action.ExpandStatusBar -> StringsR.string.act_feat_expand_status_bar
            is Action.SendBroadcast -> StringsR.string.act_feat_send_broadcast
            is Action.SetVariable -> StringsR.string.act_feat_set_variable
            is Action.JsonExtract -> StringsR.string.act_feat_json_extract
            is Action.WithPolicy -> return localizedActionFeatureDescription(context, action.action)
            is Action.Conditional -> return localizedActionFeatureDescription(context, action.action)
            else -> return null
        }
    return context.getString(res)
}

internal fun localizedBooleanStateLabel(
    context: Context,
    key: String,
): String = localizedDeviceStateLabel(context, key)

internal fun localizedNumericStateLabel(
    context: Context,
    key: String,
): String = localizedDeviceStateLabel(context, key)
