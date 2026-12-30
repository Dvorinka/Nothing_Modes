package com.tdvorak.nothingmodes.capabilities

import android.content.Context
import com.tdvorak.nothingmodes.engine.model.targetsApp
import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.ActionErrorPolicy
import com.tdvorak.nothingmodes.engine.model.AodMode
import com.tdvorak.nothingmodes.engine.model.ClockSection
import com.tdvorak.nothingmodes.engine.model.DndMode
import com.tdvorak.nothingmodes.engine.model.LocationMode
import com.tdvorak.nothingmodes.engine.model.MediaCommand
import com.tdvorak.nothingmodes.engine.model.NightMode
import com.tdvorak.nothingmodes.engine.model.NothingFeatures
import com.tdvorak.nothingmodes.engine.model.PrivacySensor
import com.tdvorak.nothingmodes.engine.model.ScreenOrientation
import com.tdvorak.nothingmodes.engine.model.SettingNamespace
import com.tdvorak.nothingmodes.engine.model.SettingsScreen
import com.tdvorak.nothingmodes.engine.model.VolumeStream
import com.tdvorak.nothingmodes.strings.R as StringsR

/**
 * Android-localized companion to engine-core's pure-JVM actionDescription().
 * Shared by :capabilities, :automation-android (notifications), :ui, and :app.
 */
fun localizedDndMode(
    context: Context,
    mode: DndMode,
): String =
    context.getString(
        when (mode) {
            DndMode.OFF -> StringsR.string.enum_dnd_off
            DndMode.PRIORITY -> StringsR.string.enum_dnd_priority
            DndMode.TOTAL -> StringsR.string.enum_dnd_total
        },
    )

fun localizedVolumeStream(
    context: Context,
    stream: VolumeStream,
): String =
    context.getString(
        when (stream) {
            VolumeStream.MEDIA -> StringsR.string.enum_volume_media
            VolumeStream.RING -> StringsR.string.enum_volume_ring
            VolumeStream.ALARM -> StringsR.string.enum_volume_alarm
            VolumeStream.NOTIFICATION -> StringsR.string.enum_volume_notification
        },
    )

fun localizedOnOff(
    context: Context,
    on: Boolean,
): String = context.getString(if (on) StringsR.string.state_on else StringsR.string.state_off)

fun localizedDuration(
    context: Context,
    ms: Long,
): String =
    when {
        ms < 1_000 -> context.getString(StringsR.string.duration_ms, ms)
        ms % 60_000 == 0L -> context.getString(StringsR.string.duration_m, ms / 60_000)
        ms < 60_000 -> context.getString(StringsR.string.duration_s, ms / 1_000)
        else -> context.getString(StringsR.string.duration_m_s, ms / 60_000, (ms % 60_000) / 1_000)
    }

fun localizedScreenTimeoutLabel(
    context: Context,
    timeoutMs: Int,
): String =
    when (timeoutMs) {
        15_000 -> context.getString(StringsR.string.timeout_15s)
        30_000 -> context.getString(StringsR.string.timeout_30s)
        60_000 -> context.getString(StringsR.string.timeout_1m)
        120_000 -> context.getString(StringsR.string.timeout_2m)
        300_000 -> context.getString(StringsR.string.timeout_5m)
        600_000 -> context.getString(StringsR.string.timeout_10m)
        1_800_000 -> context.getString(StringsR.string.timeout_30m)
        Int.MAX_VALUE -> context.getString(StringsR.string.timeout_never)
        else -> context.getString(StringsR.string.duration_ms, timeoutMs.toLong())
    }

fun localizedVibrateLabel(
    context: Context,
    durationMs: Int,
): String =
    when (durationMs) {
        100 -> context.getString(StringsR.string.vibrate_short)
        300 -> context.getString(StringsR.string.vibrate_medium)
        500 -> context.getString(StringsR.string.vibrate_long)
        1_000 -> context.getString(StringsR.string.vibrate_1s)
        else -> context.getString(StringsR.string.duration_ms, durationMs.toLong())
    }

fun localizedNightMode(
    context: Context,
    mode: NightMode,
): String =
    context.getString(
        when (mode) {
            NightMode.OFF -> StringsR.string.enum_night_off
            NightMode.ON -> StringsR.string.enum_night_on
            NightMode.AUTO -> StringsR.string.enum_night_auto
        },
    )

fun localizedAodMode(
    context: Context,
    mode: AodMode,
): String =
    context.getString(
        when (mode) {
            AodMode.OFF -> StringsR.string.enum_aod_off
            AodMode.TAP_TO_SHOW -> StringsR.string.enum_aod_tap_to_show
            AodMode.ALWAYS_ON -> StringsR.string.enum_aod_always_on
            AodMode.SCHEDULE -> StringsR.string.enum_aod_schedule
        },
    )

fun localizedSettingsScreen(
    context: Context,
    screen: SettingsScreen,
): String =
    context.getString(
        when (screen) {
            SettingsScreen.WIFI -> StringsR.string.enum_settings_wifi
            SettingsScreen.BLUETOOTH -> StringsR.string.enum_settings_bluetooth
            SettingsScreen.DISPLAY -> StringsR.string.enum_settings_display
            SettingsScreen.SOUND -> StringsR.string.enum_settings_sound
            SettingsScreen.LOCATION -> StringsR.string.enum_settings_location
            SettingsScreen.BATTERY -> StringsR.string.enum_settings_battery
            SettingsScreen.DATE -> StringsR.string.enum_settings_date
            SettingsScreen.APP_NOTIFICATIONS -> StringsR.string.app_notifications
            SettingsScreen.APP_DETAILS -> StringsR.string.enum_settings_app_details
            SettingsScreen.STORAGE -> StringsR.string.enum_settings_storage
            SettingsScreen.SECURITY -> StringsR.string.enum_settings_security
            SettingsScreen.ACCESSIBILITY -> StringsR.string.enum_settings_accessibility
            SettingsScreen.NOTIFICATION -> StringsR.string.enum_settings_notification
            SettingsScreen.APPS -> StringsR.string.enum_settings_apps
            SettingsScreen.NETWORK -> StringsR.string.enum_settings_network
            SettingsScreen.ACCOUNTS -> StringsR.string.enum_settings_accounts
            SettingsScreen.SETTINGS -> StringsR.string.enum_settings_settings
        },
    )

fun localizedSettingNamespace(
    context: Context,
    namespace: SettingNamespace,
): String =
    context.getString(
        when (namespace) {
            SettingNamespace.SYSTEM -> StringsR.string.enum_namespace_system
            SettingNamespace.SECURE -> StringsR.string.enum_namespace_secure
            SettingNamespace.GLOBAL -> StringsR.string.enum_namespace_global
        },
    )

fun localizedScreenOrientation(
    context: Context,
    orientation: ScreenOrientation,
): String =
    context.getString(
        when (orientation) {
            ScreenOrientation.AUTO -> StringsR.string.enum_orientation_auto
            ScreenOrientation.PORTRAIT -> StringsR.string.enum_orientation_portrait
            ScreenOrientation.LANDSCAPE -> StringsR.string.enum_orientation_landscape
        },
    )

fun localizedMediaCommand(
    context: Context,
    command: MediaCommand,
): String =
    context.getString(
        when (command) {
            MediaCommand.PLAY_PAUSE -> StringsR.string.enum_media_play_pause
            MediaCommand.NEXT -> StringsR.string.enum_media_next
            MediaCommand.PREVIOUS -> StringsR.string.enum_media_previous
            MediaCommand.STOP -> StringsR.string.enum_media_stop
        },
    )

fun localizedLocationMode(
    context: Context,
    mode: LocationMode,
): String =
    context.getString(
        when (mode) {
            LocationMode.HIGH_ACCURACY -> StringsR.string.enum_location_high_accuracy
            LocationMode.BATTERY_SAVING -> StringsR.string.enum_location_battery_saving
            LocationMode.DEVICE_ONLY -> StringsR.string.enum_location_device_only
            LocationMode.OFF -> StringsR.string.enum_location_off
        },
    )

fun localizedPrivacySensor(
    context: Context,
    sensor: PrivacySensor,
): String =
    context.getString(
        when (sensor) {
            PrivacySensor.MIC -> StringsR.string.enum_privacy_mic
            PrivacySensor.CAMERA -> StringsR.string.enum_privacy_camera
        },
    )

fun localizedClockSection(
    context: Context,
    section: ClockSection,
): String =
    context.getString(
        when (section) {
            ClockSection.ALARMS -> StringsR.string.enum_clock_alarms
            ClockSection.TIMERS -> StringsR.string.enum_clock_timers
        },
    )

fun localizedRingerMode(
    context: Context,
    mode: String,
): String =
    when (mode.lowercase()) {
        "normal" -> context.getString(StringsR.string.enum_ringer_normal)
        "vibrate" -> context.getString(StringsR.string.enum_ringer_vibrate)
        "silent" -> context.getString(StringsR.string.enum_ringer_silent)
        else -> mode.replaceFirstChar { it.uppercase() }
    }

private fun resolveAppLabel(
    context: Context,
    pkg: String,
): String =
    runCatching {
        val pm = context.packageManager
        val info =
            if (android.os.Build.VERSION.SDK_INT >= 33) {
                pm.getApplicationInfo(pkg, android.content.pm.PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(pkg, 0)
            }
        pm.getApplicationLabel(info).toString().takeIf { it.isNotBlank() } ?: pkg
    }.getOrDefault(pkg)

fun localizedActionDescription(
    context: Context,
    action: Action,
    automationLabel: ((String) -> String?)? = null,
): String =
    when (action) {
        is Action.SetWifi -> context.getString(StringsR.string.act_desc_wifi, localizedOnOff(context, action.on))
        is Action.SetBluetooth -> context.getString(StringsR.string.act_desc_bluetooth, localizedOnOff(context, action.on))
        is Action.ConnectBluetoothDevice ->
            context.getString(
                StringsR.string.act_desc_bt_connect,
                action.deviceName?.takeIf { it.isNotBlank() } ?: action.address.ifBlank { context.getString(StringsR.string.act_desc_no_device) },
            )
        is Action.DisconnectBluetoothDevice ->
            context.getString(
                StringsR.string.act_desc_bt_disconnect,
                action.deviceName?.takeIf { it.isNotBlank() } ?: action.address.ifBlank { context.getString(StringsR.string.act_desc_no_device) },
            )
        is Action.ForgetBluetoothDevice ->
            context.getString(
                StringsR.string.act_desc_bt_forget,
                action.deviceName?.takeIf { it.isNotBlank() } ?: action.address.ifBlank { context.getString(StringsR.string.act_desc_no_device) },
            )
        is Action.SetMobileData -> context.getString(StringsR.string.act_desc_mobile_data, localizedOnOff(context, action.on))
        is Action.SetDnd -> context.getString(StringsR.string.act_desc_dnd, localizedDndMode(context, action.mode))
        is Action.SetRinger -> context.getString(StringsR.string.act_desc_ringer, localizedRingerMode(context, action.mode))
        is Action.LaunchApp ->
            if (action.packages.isEmpty()) {
                context.getString(StringsR.string.act_desc_launch_app_empty)
            } else {
                val labels = action.packages.map { resolveAppLabel(context, it) }
                if (labels.size == 1) {
                    context.getString(StringsR.string.act_desc_launch_app_named, labels.first())
                } else {
                    context.getString(StringsR.string.act_desc_launch_apps_named, labels.joinToString(", "))
                }
            }
        is Action.OpenUrl ->
            when {
                action.url.isBlank() -> context.getString(StringsR.string.act_desc_open_url_empty)
                action.packageName != null -> context.getString(StringsR.string.act_desc_open_url_in, action.packageName, action.url)
                else -> context.getString(StringsR.string.act_desc_open_url, action.url)
            }
        is Action.ShowNotification ->
            if (action.title.isBlank()) {
                context.getString(StringsR.string.act_desc_notif_empty)
            } else {
                context.getString(StringsR.string.act_desc_notif, action.title)
            }
        is Action.SetVolume ->
            if (action.volumes.isEmpty()) {
                context.getString(StringsR.string.act_desc_volume_empty)
            } else {
                val joined = action.volumes.entries.joinToString { "${localizedVolumeStream(context, it.key)} ${it.value}" }
                context.getString(StringsR.string.act_desc_volume, joined)
            }
        is Action.SetFlashlight -> context.getString(StringsR.string.act_desc_flashlight, localizedOnOff(context, action.on))
        is Action.SetDarkMode -> context.getString(StringsR.string.act_desc_dark_mode, localizedNightMode(context, action.mode))
        is Action.OpenSettingsScreen ->
            context.getString(StringsR.string.act_desc_open_settings, localizedSettingsScreen(context, action.screen)) +
                if (action.screen.targetsApp && !action.pkg.isNullOrBlank()) " · ${action.pkg}" else ""
        is Action.Vibrate -> context.getString(StringsR.string.act_desc_vibrate, localizedVibrateLabel(context, action.durationMs))
        is Action.SetBrightness -> context.getString(StringsR.string.act_desc_brightness, ((action.level * 100 + 127) / 255).coerceIn(0, 100))
        is Action.SetAutoBrightness -> context.getString(StringsR.string.act_desc_auto_brightness, localizedOnOff(context, action.on))
        is Action.SetExtraDim -> context.getString(StringsR.string.act_desc_extra_dim, localizedOnOff(context, action.on))
        is Action.SetUltraDim ->
            if (action.percent <= 0) {
                context.getString(StringsR.string.act_desc_ultra_dim_off)
            } else {
                context.getString(StringsR.string.act_desc_ultra_dim, action.percent)
            }
        is Action.SetScreenTimeout -> context.getString(StringsR.string.act_desc_screen_timeout, localizedScreenTimeoutLabel(context, action.timeoutMs))
        is Action.SetWallpaper ->
            context.getString(
                when (action.which) {
                    "lock" -> StringsR.string.act_desc_wallpaper_lock
                    "both" -> StringsR.string.act_desc_wallpaper_both
                    else -> StringsR.string.act_desc_wallpaper_home
                },
            )
        is Action.SetGlyph -> context.getString(StringsR.string.act_desc_glyph, localizedOnOff(context, action.on))
        is Action.SetGlyphMatrix ->
            context.getString(
                if (action.restore) StringsR.string.act_desc_glyph_matrix_restore else StringsR.string.act_desc_glyph_matrix_set,
            )
        is Action.GlyphAnimate ->
            context.getString(
                StringsR.string.act_desc_glyph_animate,
                action.zone ?: context.getString(StringsR.string.act_desc_glyph_zone_all),
                action.periodMs,
                action.cycles,
            )
        is Action.GlyphProgress -> context.getString(StringsR.string.act_desc_glyph_progress, action.progress)
        is Action.GlyphText -> context.getString(StringsR.string.act_desc_glyph_text, action.text.take(30))
        is Action.GlyphScrollingText -> context.getString(StringsR.string.act_desc_glyph_scroll, action.text.take(30))
        is Action.GlyphPreset -> context.getString(StringsR.string.act_desc_glyph_preset, action.preset)
        is Action.GlyphIcon -> context.getString(StringsR.string.act_desc_glyph_icon, action.name)
        is Action.GlyphNumber -> context.getString(StringsR.string.act_desc_glyph_number, action.number)
        is Action.GlyphCountdown -> context.getString(StringsR.string.act_desc_glyph_countdown, action.seconds)
        is Action.GlyphMusic -> context.getString(StringsR.string.act_desc_glyph_music, action.style)
        is Action.GlyphTurnOff -> context.getString(StringsR.string.act_desc_glyph_off)
        is Action.SetGlyphInterface -> context.getString(StringsR.string.act_desc_glyph_interface, localizedOnOff(context, action.on))
        is Action.CopyText ->
            if (action.text.isBlank()) {
                context.getString(StringsR.string.act_desc_copy_empty)
            } else {
                context.getString(StringsR.string.act_desc_copy, action.text.take(30))
            }
        is Action.TextTransform -> {
            val mode =
                context.getString(
                    when (action.transform) {
                        Action.TextTransformType.UPPERCASE -> StringsR.string.enum_transform_uppercase
                        Action.TextTransformType.LOWERCASE -> StringsR.string.enum_transform_lowercase
                        Action.TextTransformType.TRIM -> StringsR.string.enum_transform_trim
                        Action.TextTransformType.CAPITALIZE -> StringsR.string.enum_transform_capitalize
                    },
                )
            context.getString(StringsR.string.act_desc_text_transform, mode.lowercase(), action.input.take(30))
        }
        is Action.Wait -> context.getString(StringsR.string.act_desc_wait, localizedDuration(context, action.durationMs))
        is Action.WriteSetting ->
            context.getString(
                StringsR.string.act_desc_write_setting,
                localizedSettingNamespace(context, action.namespace),
                action.key,
                action.value,
            )
        is Action.SetAutoRotate -> context.getString(StringsR.string.act_desc_auto_rotate, localizedOnOff(context, action.on))
        is Action.SetBatterySaver -> context.getString(StringsR.string.act_desc_battery_saver, localizedOnOff(context, action.on))
        is Action.SetAirplaneMode -> context.getString(StringsR.string.act_desc_airplane_mode, localizedOnOff(context, action.on))
        is Action.SetDataSaver -> context.getString(StringsR.string.act_desc_data_saver, localizedOnOff(context, action.on))
        is Action.SetHotspot -> context.getString(StringsR.string.act_desc_hotspot, localizedOnOff(context, action.on))
        is Action.SetNfc -> context.getString(StringsR.string.act_desc_nfc, localizedOnOff(context, action.on))
        is Action.SetNothingFeature -> {
            val label = NothingFeatures.byKey(action.feature)?.label ?: action.feature
            context.getString(StringsR.string.common_label_colon_value, label, localizedOnOff(context, action.on))
        }
        is Action.SetStayAwake -> context.getString(StringsR.string.act_desc_stay_awake, localizedOnOff(context, action.on))
        is Action.SetRefreshRate -> context.getString(StringsR.string.act_desc_refresh_rate, "${action.hz} Hz")
        is Action.SetScreenRotation -> context.getString(StringsR.string.act_desc_rotation, localizedScreenOrientation(context, action.orientation))
        is Action.MediaControl -> context.getString(StringsR.string.act_desc_media, localizedMediaCommand(context, action.command))
        is Action.SendSms ->
            if (action.number.isBlank()) {
                context.getString(StringsR.string.act_desc_sms_empty)
            } else {
                context.getString(StringsR.string.act_desc_sms, action.number)
            }
        is Action.LockScreen ->
            context.getString(StringsR.string.act_desc_lock_screen) +
                if (action.force) context.getString(StringsR.string.common_override_suffix) else ""
        is Action.SetLocationMode -> context.getString(StringsR.string.act_desc_location, localizedLocationMode(context, action.mode))
        is Action.SetAutoSync -> context.getString(StringsR.string.act_desc_auto_sync, localizedOnOff(context, action.on))
        is Action.ClearNotifications -> context.getString(StringsR.string.act_desc_clear_notifications)
        is Action.SetAlwaysOnDisplay -> context.getString(StringsR.string.act_desc_aod, localizedAodMode(context, action.mode))
        is Action.TakeScreenshot ->
            context.getString(StringsR.string.act_desc_screenshot) +
                if (action.force) context.getString(StringsR.string.common_override_suffix) else ""
        is Action.SetFontScale -> context.getString(StringsR.string.act_desc_font_scale, (action.scale * 100).toInt())
        is Action.SetNightLight ->
            if (action.temperature != null) {
                context.getString(StringsR.string.act_desc_night_light_temp, localizedOnOff(context, action.on), action.temperature)
            } else {
                context.getString(StringsR.string.act_desc_night_light, localizedOnOff(context, action.on))
            }
        is Action.SetColorInversion -> context.getString(StringsR.string.act_desc_color_inversion, localizedOnOff(context, action.on))
        is Action.SetDaltonizer -> context.getString(StringsR.string.act_desc_daltonizer, localizedOnOff(context, action.on))
        is Action.SetSensorPrivacy ->
            context.getString(
                StringsR.string.act_desc_sensor_privacy,
                localizedPrivacySensor(context, action.sensor),
                context.getString(if (action.blocked) StringsR.string.state_blocked else StringsR.string.state_unblocked),
            )
        is Action.SetOneHandedMode -> context.getString(StringsR.string.act_desc_one_handed, localizedOnOff(context, action.on))
        is Action.SetAlarm -> {
            val time = "%02d:%02d".format(action.hour, action.minute)
            if (action.label.isBlank()) {
                context.getString(StringsR.string.act_desc_alarm, time)
            } else {
                context.getString(StringsR.string.act_desc_alarm_label, time, action.label.take(20))
            }
        }
        is Action.SetTimer -> {
            val dur = localizedDuration(context, action.seconds * 1_000L)
            if (action.label.isBlank()) {
                context.getString(StringsR.string.act_desc_timer, dur)
            } else {
                context.getString(StringsR.string.act_desc_timer_label, dur, action.label.take(20))
            }
        }
        is Action.OpenClock -> context.getString(StringsR.string.act_desc_open_clock, localizedClockSection(context, action.section))
        is Action.HttpRequest -> context.getString(StringsR.string.act_desc_http, action.method.name, action.url.take(40))
        is Action.JsonExtract ->
            context.getString(
                StringsR.string.act_desc_json_extract,
                action.sourceVariable.ifBlank { "?" },
                action.path.ifBlank { "?" },
                action.targetVariable.ifBlank { "?" },
            )
        is Action.ShellCommand -> context.getString(StringsR.string.act_desc_shell, action.command.take(40))
        is Action.ShowToast -> context.getString(StringsR.string.act_desc_toast, action.message.take(30))
        is Action.SpeakText -> context.getString(StringsR.string.act_desc_speak, action.text.take(30))
        is Action.RunMode ->
            context.getString(
                StringsR.string.act_desc_run_mode,
                automationLabel?.invoke(action.automationId)?.takeIf { it.isNotBlank() } ?: action.automationId,
            )
        is Action.SetModeEnabled ->
            context.getString(
                if (action.enabled) StringsR.string.act_desc_set_mode_enabled else StringsR.string.act_desc_set_mode_disabled,
                automationLabel?.invoke(action.automationId)?.takeIf { it.isNotBlank() } ?: action.automationId,
            )
        is Action.RejectCall -> context.getString(StringsR.string.act_desc_reject_call)
        is Action.SpeakerPhone -> context.getString(StringsR.string.act_desc_speakerphone, localizedOnOff(context, action.on))
        is Action.ForceStopApp -> context.getString(StringsR.string.act_desc_force_stop, action.packageName)
        is Action.ExpandStatusBar -> context.getString(StringsR.string.act_desc_expand_status_bar)
        is Action.SendBroadcast -> context.getString(StringsR.string.act_desc_send_broadcast, action.action.take(40))
        is Action.AppPair -> context.getString(StringsR.string.act_desc_app_pair, action.firstPackage, action.secondPackage)
        is Action.HomeShortcut ->
            context.getString(
                StringsR.string.act_desc_home_shortcut,
                action.label.ifBlank { context.getString(StringsR.string.state_untitled) },
            )
        is Action.QsTile ->
            context.getString(
                StringsR.string.act_desc_qs_tile,
                context.getString(if (action.add) StringsR.string.action_add else StringsR.string.action_remove),
                action.tileLabel.ifBlank { context.getString(StringsR.string.state_mode_fallback) },
            )
        is Action.DndExceptions ->
            if (action.packageNames.isEmpty()) {
                context.getString(StringsR.string.act_desc_dnd_exceptions_empty)
            } else {
                context.getString(StringsR.string.act_desc_dnd_exceptions, action.packageNames.joinToString(", "))
            }
        is Action.AppUsageLimits ->
            context.getString(StringsR.string.act_desc_app_usage_limit, action.packageName, action.dailyMinutes)
        is Action.PeriodicCleanup -> {
            val parts =
                buildList {
                    if (action.clearNotifications) add(context.getString(StringsR.string.act_desc_cleanup_clear_notifs))
                    if (action.clearCache) add(context.getString(StringsR.string.act_desc_cleanup_clear_cache))
                    if (action.reviewStorage) add(context.getString(StringsR.string.act_desc_cleanup_review_storage))
                }
            if (parts.isEmpty()) {
                context.getString(StringsR.string.act_desc_cleanup_empty)
            } else {
                context.getString(StringsR.string.act_desc_cleanup, parts.joinToString(", "))
            }
        }
        is Action.OcrText -> context.getString(StringsR.string.act_desc_ocr, action.imageUri.take(40))
        is Action.SetVariable ->
            context.getString(
                StringsR.string.act_desc_set_variable,
                action.name.ifBlank { "?" },
                action.value.take(24),
            )
        is Action.WithPolicy -> {
            val base = localizedActionDescription(context, action.action, automationLabel)
            val extras =
                buildList {
                    if (action.delayMs > 0) add(context.getString(StringsR.string.act_desc_after_delay, localizedDuration(context, action.delayMs)))
                    if (action.onError != ActionErrorPolicy.CONTINUE) {
                        add(
                            context.getString(
                                when (action.onError) {
                                    ActionErrorPolicy.CONTINUE -> StringsR.string.enum_error_continue
                                    ActionErrorPolicy.RETRY_ONCE -> StringsR.string.enum_error_retry_once
                                    ActionErrorPolicy.STOP -> StringsR.string.enum_error_stop
                                },
                            ),
                        )
                    }
                }
            if (extras.isEmpty()) base else "$base (${extras.joinToString(", ")})"
        }
        is Action.Conditional ->
            localizedActionDescription(context, action.action, automationLabel) + context.getString(StringsR.string.common_conditional_suffix)
        is Action.Group ->
            if (action.repeat > 1) {
                context.resources.getQuantityString(
                    StringsR.plurals.act_desc_group_actions_repeat,
                    action.actions.size,
                    action.name,
                    action.actions.size,
                    action.repeat,
                )
            } else {
                context.resources.getQuantityString(
                    StringsR.plurals.act_desc_group_actions,
                    action.actions.size,
                    action.name,
                    action.actions.size,
                )
            }
    }
