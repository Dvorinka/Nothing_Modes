package com.tdvorak.nothingmodes.engine.model

/** Capability IDs for triggers, conditions, and actions. Used for capability detection. */
object CapabilityIds {
    // Triggers
    const val TRIGGER_TIME = "trigger_time"
    const val TRIGGER_TIME_WINDOW = "trigger_time_window"
    const val TRIGGER_INTERVAL = "trigger_interval"
    const val TRIGGER_SOLAR = "trigger_solar"
    /** Approximate device location used only when a solar trigger has no fixed coordinates. */
    const val TRIGGER_SOLAR_LOCATION = "trigger_solar_location"
    const val TRIGGER_IMMEDIATE = "trigger_immediate"
    const val TRIGGER_NOTIFICATION = "trigger_notification"
    const val TRIGGER_PHONE_SMS = "trigger_phone_sms"
    const val TRIGGER_PHONE_CALL = "trigger_phone_call"
    /** Caller-number filter. PhoneStateListener returns a blank number without READ_CALL_LOG. */
    const val TRIGGER_PHONE_CALLER = "trigger_phone_caller"
    const val TRIGGER_CONNECTIVITY_WIFI = "trigger_connectivity_wifi"
    const val TRIGGER_CONNECTIVITY_WIFI_IDENTITY = "trigger_connectivity_wifi_identity"
    const val TRIGGER_CONNECTIVITY_BT = "trigger_connectivity_bt"
    const val TRIGGER_CONNECTIVITY_POWER = "trigger_connectivity_power"
    const val TRIGGER_CONNECTIVITY_AIRPLANE = "trigger_connectivity_airplane"
    const val TRIGGER_BOOT = "trigger_boot"
    const val TRIGGER_BATTERY_LEVEL = "trigger_battery_level"
    const val TRIGGER_SCREEN_STATE = "trigger_screen_state"
    const val TRIGGER_APP_OPENED = "trigger_app_opened"
    const val TRIGGER_APP_CLOSED = "trigger_app_closed"
    const val TRIGGER_APP_BACKGROUND_STARTED = "trigger_app_background_started"
    const val TRIGGER_GEOFENCE = "trigger_geofence"
    /** Android 10+ requires background location before geofences can fire while the app is closed. */
    const val TRIGGER_GEOFENCE_BACKGROUND = "trigger_geofence_background"
    const val TRIGGER_MANUAL = "trigger_manual"
    const val TRIGGER_BT_DEVICE = "trigger_bt_device"
    const val TRIGGER_WIFI_CONNECTED = "trigger_wifi_connected"
    const val TRIGGER_CALENDAR_EVENT = "trigger_calendar_event"
    const val TRIGGER_SCREENSHOT = "trigger_screenshot"
    const val TRIGGER_NFC_TAG = "trigger_nfc_tag"
    const val TRIGGER_TORCH_STATE = "trigger_torch_state"
    const val TRIGGER_MEDIA_PLAYBACK = "trigger_media_playback"
    const val TRIGGER_MEDIA_TRACK = "trigger_media_track"
    const val TRIGGER_HEADPHONES = "trigger_headphones"
    const val TRIGGER_APP_INSTALLED = "trigger_app_installed"
    const val TRIGGER_INTENT = "trigger_intent"
    const val TRIGGER_WEBHOOK = "trigger_webhook"
    const val TRIGGER_FAILED_LOGIN = "trigger_failed_login"
    const val TRIGGER_SHAKE = "trigger_shake"
    const val TRIGGER_ALARM_DISMISSED = "trigger_alarm_dismissed"
    const val TRIGGER_DEVICE_STATE = "trigger_device_state"

    // State readers
    const val STATE_READER_BUILTIN = "state_reader_builtin"
    const val STATE_READER_SETTING = "state_reader_setting"
    const val STATE_READER_SYSTEM_PROPERTY = "state_reader_system_property"
    const val STATE_READER_SYSFS = "state_reader_sysfs"
    const val STATE_READER_DUMPSYS_FIELD = "state_reader_dumpsys_field"
    const val STATE_FOREGROUND_APP = "state_foreground_app"
    const val STATE_LOCATION = "state_location"

    // Actions
    const val ACTION_SET_WIFI = "action_set_wifi"
    const val ACTION_SET_BLUETOOTH = "action_set_bluetooth"
    const val ACTION_CONNECT_BLUETOOTH_DEVICE = "action_connect_bluetooth_device"
    const val ACTION_DISCONNECT_BLUETOOTH_DEVICE = "action_disconnect_bluetooth_device"
    const val ACTION_FORGET_BLUETOOTH_DEVICE = "action_forget_bluetooth_device"
    const val ACTION_SET_MOBILE_DATA = "action_set_mobile_data"
    const val ACTION_SET_DND = "action_set_dnd"
    const val ACTION_SET_RINGER = "action_set_ringer"
    const val ACTION_LAUNCH_APP = "action_launch_app"
    const val ACTION_OPEN_URL = "action_open_url"
    const val ACTION_SHOW_NOTIFICATION = "action_show_notification"
    const val ACTION_SET_VOLUME = "action_set_volume"
    const val ACTION_SET_FLASHLIGHT = "action_set_flashlight"
    const val ACTION_SET_DARK_MODE = "action_set_dark_mode"
    const val ACTION_OPEN_SETTINGS_SCREEN = "action_open_settings_screen"
    const val ACTION_VIBRATE = "action_vibrate"
    const val ACTION_SET_BRIGHTNESS = "action_set_brightness"
    const val ACTION_SET_AUTO_BRIGHTNESS = "action_set_auto_brightness"
    const val ACTION_SET_EXTRA_DIM = "action_set_extra_dim"
    const val ACTION_SET_ULTRA_DIM = "action_set_ultra_dim"
    const val ACTION_SET_SCREEN_TIMEOUT = "action_set_screen_timeout"
    const val ACTION_SET_WALLPAPER = "action_set_wallpaper"
    const val ACTION_SET_GLYPH = "action_set_glyph"
    const val ACTION_SET_GLYPH_MATRIX = "action_set_glyph_matrix"
    const val ACTION_GLYPH_ANIMATE = "action_glyph_animate"
    const val ACTION_GLYPH_PROGRESS = "action_glyph_progress"
    const val ACTION_GLYPH_TEXT = "action_glyph_text"
    const val ACTION_GLYPH_SCROLLING_TEXT = "action_glyph_scrolling_text"
    const val ACTION_GLYPH_PRESET = "action_glyph_preset"
    const val ACTION_GLYPH_TURNOFF = "action_glyph_turnoff"
    const val ACTION_GLYPH_ICON = "action_glyph_icon"
    const val ACTION_GLYPH_NUMBER = "action_glyph_number"
    const val ACTION_GLYPH_COUNTDOWN = "action_glyph_countdown"
    const val ACTION_GLYPH_MUSIC = "action_glyph_music"
    const val ACTION_COPY_TEXT = "action_copy_text"
    const val ACTION_TEXT_TRANSFORM = "action_text_transform"
    const val ACTION_WAIT = "action_wait"
    const val ACTION_WRITE_SETTING = "action_write_setting"
    const val ACTION_SET_AUTO_ROTATE = "action_set_auto_rotate"
    const val ACTION_SET_BATTERY_SAVER = "action_set_battery_saver"
    const val ACTION_SET_AIRPLANE_MODE = "action_set_airplane_mode"
    const val ACTION_SET_DATA_SAVER = "action_set_data_saver"
    const val ACTION_SET_HOTSPOT = "action_set_hotspot"
    const val ACTION_SET_NFC = "action_set_nfc"
    const val ACTION_SET_REFRESH_RATE = "action_set_refresh_rate"
    const val ACTION_SET_SCREEN_ROTATION = "action_set_screen_rotation"
    const val ACTION_MEDIA_CONTROL = "action_media_control"
    const val ACTION_SEND_SMS = "action_send_sms"
    const val ACTION_LOCK_SCREEN = "action_lock_screen"
    const val ACTION_SET_LOCATION_MODE = "action_set_location_mode"
    const val ACTION_SET_AUTO_SYNC = "action_set_auto_sync"
    const val ACTION_CLEAR_NOTIFICATIONS = "action_clear_notifications"
    const val ACTION_SET_AOD = "action_set_aod"
    const val ACTION_TAKE_SCREENSHOT = "action_take_screenshot"
    const val ACTION_SET_STAY_AWAKE = "action_set_stay_awake"
    const val ACTION_SET_GLYPH_INTERFACE = "action_set_glyph_interface"
    const val ACTION_SET_FONT_SCALE = "action_set_font_scale"
    const val ACTION_SET_NIGHT_LIGHT = "action_set_night_light"
    const val ACTION_SET_COLOR_INVERSION = "action_set_color_inversion"
    const val ACTION_SET_DALTONIZER = "action_set_daltonizer"
    const val ACTION_SET_SENSOR_PRIVACY = "action_set_sensor_privacy"
    const val ACTION_SET_ONE_HANDED_MODE = "action_set_one_handed_mode"
    const val ACTION_SET_NOTHING_FEATURE = "action_set_nothing_feature"
    const val ACTION_SET_ALARM = "action_set_alarm"
    const val ACTION_SET_TIMER = "action_set_timer"
    const val ACTION_OPEN_CLOCK = "action_open_clock"
    const val ACTION_HTTP_REQUEST = "action_http_request"
    const val ACTION_SHELL_COMMAND = "action_shell_command"
    const val ACTION_SHOW_TOAST = "action_show_toast"
    const val ACTION_SPEAK_TEXT = "action_speak_text"
    const val ACTION_RUN_MODE = "action_run_mode"
    const val ACTION_SET_MODE_ENABLED = "action_set_mode_enabled"
    const val ACTION_REJECT_CALL = "action_reject_call"
    const val ACTION_SPEAKERPHONE = "action_speakerphone"
    const val ACTION_FORCE_STOP_APP = "action_force_stop_app"
    const val ACTION_EXPAND_STATUS_BAR = "action_expand_status_bar"
    const val ACTION_SEND_BROADCAST = "action_send_broadcast"
    const val ACTION_JSON_EXTRACT = "action_json_extract"
    const val ACTION_APP_PAIR = "action_app_pair"
    const val ACTION_HOME_SHORTCUT = "action_home_shortcut"
    const val ACTION_QS_TILE = "action_qs_tile"
    const val ACTION_DND_EXCEPTIONS = "action_dnd_exceptions"
    const val ACTION_APP_USAGE_LIMITS = "action_app_usage_limits"
    const val ACTION_PERIODIC_CLEANUP = "action_periodic_cleanup"
    const val ACTION_OCR_TEXT = "action_ocr_text"
    const val ACTION_SET_VARIABLE = "action_set_variable"
    const val ACTION_WITH_POLICY = "action_with_policy"

    // Shizuku
    const val SHIZUKU_REQUIRED = "shizuku_required"
}

/** Human-readable requirement text for capability IDs — used by import previews and warnings. */
object CapabilityLabels {
    fun describe(capabilityId: String): String =
        when (capabilityId) {
            CapabilityIds.SHIZUKU_REQUIRED -> "Shizuku"
            CapabilityIds.ACTION_SET_DND -> "Do Not Disturb access"
            CapabilityIds.ACTION_SET_BRIGHTNESS,
            CapabilityIds.ACTION_SET_AUTO_BRIGHTNESS,
            CapabilityIds.ACTION_SET_SCREEN_TIMEOUT,
            CapabilityIds.ACTION_SET_AUTO_ROTATE,
            CapabilityIds.ACTION_SET_REFRESH_RATE,
            CapabilityIds.ACTION_SET_SCREEN_ROTATION,
            -> "Write system settings permission"
            CapabilityIds.ACTION_SET_FONT_SCALE -> "Write system settings permission"
            CapabilityIds.ACTION_SET_SENSOR_PRIVACY -> "Sensor privacy controls"
            CapabilityIds.ACTION_SET_ALARM,
            CapabilityIds.ACTION_SET_TIMER,
            -> "Default clock app"
            CapabilityIds.ACTION_OPEN_CLOCK -> "Clock app"
            CapabilityIds.ACTION_SET_ULTRA_DIM -> "Display over other apps permission"
            CapabilityIds.ACTION_SET_WALLPAPER -> "Set wallpaper permission"
            CapabilityIds.ACTION_SET_WIFI -> "Wi-Fi hardware"
            CapabilityIds.ACTION_SET_BLUETOOTH -> "Bluetooth hardware"
            CapabilityIds.ACTION_SET_FLASHLIGHT -> "Camera flashlight"
            CapabilityIds.ACTION_VIBRATE -> "Vibrator"
            CapabilityIds.ACTION_SEND_SMS -> "Send SMS permission"
            CapabilityIds.ACTION_LOCK_SCREEN -> "Device admin or accessibility service"
            CapabilityIds.ACTION_CLEAR_NOTIFICATIONS -> "Notification listener access"
            CapabilityIds.ACTION_TAKE_SCREENSHOT -> "Screen capture consent"
            CapabilityIds.ACTION_SET_GLYPH,
            CapabilityIds.ACTION_GLYPH_ANIMATE,
            CapabilityIds.ACTION_GLYPH_PROGRESS,
            CapabilityIds.ACTION_GLYPH_PRESET,
            CapabilityIds.ACTION_GLYPH_TURNOFF,
            -> "Nothing Glyph light interface"
            CapabilityIds.ACTION_SET_GLYPH_MATRIX,
            CapabilityIds.ACTION_GLYPH_TEXT,
            CapabilityIds.ACTION_GLYPH_SCROLLING_TEXT,
            CapabilityIds.ACTION_GLYPH_ICON,
            CapabilityIds.ACTION_GLYPH_NUMBER,
            CapabilityIds.ACTION_GLYPH_COUNTDOWN,
            CapabilityIds.ACTION_GLYPH_MUSIC,
            -> "Nothing Glyph Matrix"
            CapabilityIds.ACTION_SET_GLYPH_INTERFACE -> "Nothing Glyph interface switch"
            CapabilityIds.ACTION_SET_NOTHING_FEATURE -> "Nothing OS feature flag"
            CapabilityIds.ACTION_SET_STAY_AWAKE -> "Stay awake while charging"
            CapabilityIds.TRIGGER_NOTIFICATION -> "Notification listener access"
            CapabilityIds.TRIGGER_PHONE_SMS -> "Receive SMS permission"
            CapabilityIds.TRIGGER_PHONE_CALL -> "Phone state permission"
            CapabilityIds.TRIGGER_PHONE_CALLER -> "Call log permission"
            CapabilityIds.TRIGGER_APP_OPENED,
            CapabilityIds.TRIGGER_APP_CLOSED,
            CapabilityIds.TRIGGER_APP_BACKGROUND_STARTED,
            CapabilityIds.STATE_FOREGROUND_APP,
            -> "Usage access"
            CapabilityIds.TRIGGER_TORCH_STATE -> "Camera torch callback"
            CapabilityIds.TRIGGER_MEDIA_PLAYBACK, CapabilityIds.TRIGGER_MEDIA_TRACK -> "Media session access"
            CapabilityIds.TRIGGER_FAILED_LOGIN -> "Device admin access"
            CapabilityIds.TRIGGER_SHAKE -> "Motion sensor"
            CapabilityIds.TRIGGER_GEOFENCE, CapabilityIds.STATE_LOCATION -> "Location permission"
            CapabilityIds.TRIGGER_GEOFENCE_BACKGROUND -> "Background location permission"
            CapabilityIds.TRIGGER_SOLAR_LOCATION -> "Approximate location permission"
            CapabilityIds.TRIGGER_WEBHOOK -> "Local API server"
            CapabilityIds.STATE_READER_SETTING,
            CapabilityIds.STATE_READER_SYSTEM_PROPERTY,
            CapabilityIds.STATE_READER_SYSFS,
            CapabilityIds.STATE_READER_DUMPSYS_FIELD,
            CapabilityIds.ACTION_SHELL_COMMAND,
            CapabilityIds.ACTION_REJECT_CALL,
            CapabilityIds.ACTION_FORCE_STOP_APP,
            CapabilityIds.ACTION_EXPAND_STATUS_BAR,
            -> "Shizuku"
            CapabilityIds.ACTION_APP_PAIR -> "Launch apps"
            CapabilityIds.ACTION_HOME_SHORTCUT -> "Install home shortcuts"
            CapabilityIds.ACTION_QS_TILE -> "Add quick settings tiles"
            CapabilityIds.ACTION_DND_EXCEPTIONS -> "Do Not Disturb access"
            CapabilityIds.ACTION_APP_USAGE_LIMITS -> "Usage access"
            CapabilityIds.ACTION_PERIODIC_CLEANUP -> "Notification listener / cache access"
            CapabilityIds.ACTION_OCR_TEXT -> "On-device text recognition"
            else -> ""
        }
}

/** Derives required capabilities from an automation's trigger, actions, and conditions. */
object CapabilityRequirements {
    fun derive(
        trigger: Trigger,
        actions: List<Action>,
        conditions: Condition? = null,
        endActions: List<Action> = emptyList(),
        endTrigger: Trigger? = null,
        additionalTriggers: List<Trigger> = emptyList(),
    ): Set<String> {
        val caps = mutableSetOf<String>()
        caps += triggerCapabilities(trigger)
        additionalTriggers.forEach { caps += triggerCapabilities(it) }
        endTrigger?.let { caps += triggerCapabilities(it) }
        actions.forEach { caps += actionCapabilities(it) }
        endActions.forEach { caps += actionCapabilities(it) }
        conditions?.let { caps += conditionCapabilities(it) }
        return caps
    }

    private fun triggerCapabilities(trigger: Trigger): Set<String> =
        when (trigger) {
            is Trigger.Time -> setOf(CapabilityIds.TRIGGER_TIME)
            is Trigger.Interval -> setOf(CapabilityIds.TRIGGER_INTERVAL)
            is Trigger.TimeWindow -> setOf(CapabilityIds.TRIGGER_TIME_WINDOW)
            is Trigger.Solar ->
                buildSet {
                    add(CapabilityIds.TRIGGER_SOLAR)
                    if (trigger.lat == null || trigger.lng == null) add(CapabilityIds.TRIGGER_SOLAR_LOCATION)
                }
            is Trigger.Immediate -> setOf(CapabilityIds.TRIGGER_IMMEDIATE)
            is Trigger.Notification -> setOf(CapabilityIds.TRIGGER_NOTIFICATION)
            is Trigger.PhoneState ->
                when (trigger.event) {
                    PhoneEvent.SMS_RECEIVED -> setOf(CapabilityIds.TRIGGER_PHONE_SMS)
                    PhoneEvent.INCOMING_CALL, PhoneEvent.CALL_ENDED ->
                        buildSet {
                            add(CapabilityIds.TRIGGER_PHONE_CALL)
                            if (!trigger.number.isNullOrBlank()) add(CapabilityIds.TRIGGER_PHONE_CALLER)
                        }
                }
            is Trigger.Connectivity ->
                when (trigger.medium) {
                    ConnMedium.WIFI -> setOf(CapabilityIds.TRIGGER_CONNECTIVITY_WIFI)
                    ConnMedium.BT -> setOf(CapabilityIds.TRIGGER_CONNECTIVITY_BT)
                    ConnMedium.POWER -> setOf(CapabilityIds.TRIGGER_CONNECTIVITY_POWER)
                    ConnMedium.AIRPLANE -> setOf(CapabilityIds.TRIGGER_CONNECTIVITY_AIRPLANE)
                }
            is Trigger.Boot -> setOf(CapabilityIds.TRIGGER_BOOT)
            is Trigger.BatteryLevel -> setOf(CapabilityIds.TRIGGER_BATTERY_LEVEL)
            is Trigger.ScreenStateTrigger -> setOf(CapabilityIds.TRIGGER_SCREEN_STATE)
            is Trigger.AppOpened -> setOf(CapabilityIds.TRIGGER_APP_OPENED)
            is Trigger.AppClosed -> setOf(CapabilityIds.TRIGGER_APP_CLOSED)
            is Trigger.AppBackgroundStarted -> setOf(CapabilityIds.TRIGGER_APP_BACKGROUND_STARTED)
            is Trigger.Geofence -> setOf(CapabilityIds.TRIGGER_GEOFENCE, CapabilityIds.TRIGGER_GEOFENCE_BACKGROUND)
            is Trigger.Manual -> setOf(CapabilityIds.TRIGGER_MANUAL)
            is Trigger.BluetoothDevice -> setOf(CapabilityIds.TRIGGER_BT_DEVICE)
            is Trigger.WifiConnected -> setOf(CapabilityIds.TRIGGER_WIFI_CONNECTED)
            is Trigger.CalendarEvent -> setOf(CapabilityIds.TRIGGER_CALENDAR_EVENT)
            is Trigger.ScreenshotTaken -> setOf(CapabilityIds.TRIGGER_SCREENSHOT)
            is Trigger.NfcTag -> setOf(CapabilityIds.TRIGGER_NFC_TAG)
            is Trigger.ChargerConnected -> setOf(CapabilityIds.TRIGGER_BATTERY_LEVEL)
            is Trigger.DeviceUnlocked -> setOf(CapabilityIds.TRIGGER_SCREEN_STATE)
            is Trigger.DeviceLocked -> setOf(CapabilityIds.TRIGGER_SCREEN_STATE)
            is Trigger.TorchState -> setOf(CapabilityIds.TRIGGER_TORCH_STATE)
            is Trigger.MediaPlayback -> setOf(CapabilityIds.TRIGGER_MEDIA_PLAYBACK)
            is Trigger.MediaTrackChanged -> setOf(CapabilityIds.TRIGGER_MEDIA_TRACK)
            is Trigger.HeadphonesConnected -> setOf(CapabilityIds.TRIGGER_HEADPHONES)
            is Trigger.AppInstalledRemoved -> setOf(CapabilityIds.TRIGGER_APP_INSTALLED)
            is Trigger.IntentReceived -> setOf(CapabilityIds.TRIGGER_INTENT)
            is Trigger.Webhook -> setOf(CapabilityIds.TRIGGER_WEBHOOK)
            is Trigger.FailedLogin -> setOf(CapabilityIds.TRIGGER_FAILED_LOGIN)
            is Trigger.Shake -> setOf(CapabilityIds.TRIGGER_SHAKE)
            is Trigger.AlarmDismissed -> setOf(CapabilityIds.TRIGGER_ALARM_DISMISSED)
            is Trigger.DeviceState -> setOf(CapabilityIds.TRIGGER_DEVICE_STATE)
        }

    private fun actionCapabilities(action: Action): Set<String> =
        when (action) {
            is Action.SetWifi -> setOf(CapabilityIds.ACTION_SET_WIFI, CapabilityIds.SHIZUKU_REQUIRED)
            is Action.SetBluetooth -> setOf(CapabilityIds.ACTION_SET_BLUETOOTH, CapabilityIds.SHIZUKU_REQUIRED)
            // BLE connect works without Shizuku; classic profiles degrade inside the executor.
            is Action.ConnectBluetoothDevice -> setOf(CapabilityIds.ACTION_CONNECT_BLUETOOTH_DEVICE)
            // No public disconnect/unpair API — both need the shell.
            is Action.DisconnectBluetoothDevice ->
                setOf(CapabilityIds.ACTION_DISCONNECT_BLUETOOTH_DEVICE, CapabilityIds.SHIZUKU_REQUIRED)
            is Action.ForgetBluetoothDevice ->
                setOf(CapabilityIds.ACTION_FORGET_BLUETOOTH_DEVICE, CapabilityIds.SHIZUKU_REQUIRED)
            is Action.SetMobileData -> setOf(CapabilityIds.ACTION_SET_MOBILE_DATA, CapabilityIds.SHIZUKU_REQUIRED)
            is Action.SetDnd -> setOf(CapabilityIds.ACTION_SET_DND)
            is Action.SetRinger -> setOf(CapabilityIds.ACTION_SET_RINGER)
            is Action.LaunchApp -> setOf(CapabilityIds.ACTION_LAUNCH_APP)
            is Action.OpenUrl -> setOf(CapabilityIds.ACTION_OPEN_URL)
            is Action.ShowNotification -> setOf(CapabilityIds.ACTION_SHOW_NOTIFICATION)
            is Action.SetVolume -> setOf(CapabilityIds.ACTION_SET_VOLUME)
            is Action.SetFlashlight -> setOf(CapabilityIds.ACTION_SET_FLASHLIGHT)
            is Action.SetDarkMode -> setOf(CapabilityIds.ACTION_SET_DARK_MODE)
            is Action.OpenSettingsScreen -> setOf(CapabilityIds.ACTION_OPEN_SETTINGS_SCREEN)
            is Action.Vibrate -> setOf(CapabilityIds.ACTION_VIBRATE)
            is Action.SetBrightness -> setOf(CapabilityIds.ACTION_SET_BRIGHTNESS)
            is Action.SetAutoBrightness -> setOf(CapabilityIds.ACTION_SET_AUTO_BRIGHTNESS)
            is Action.SetExtraDim -> setOf(CapabilityIds.ACTION_SET_EXTRA_DIM, CapabilityIds.SHIZUKU_REQUIRED)
            is Action.SetUltraDim -> setOf(CapabilityIds.ACTION_SET_ULTRA_DIM)
            is Action.SetScreenTimeout -> setOf(CapabilityIds.ACTION_SET_SCREEN_TIMEOUT)
            is Action.SetWallpaper -> setOf(CapabilityIds.ACTION_SET_WALLPAPER)
            is Action.SetGlyph -> setOf(CapabilityIds.ACTION_SET_GLYPH)
            is Action.SetGlyphMatrix -> setOf(CapabilityIds.ACTION_SET_GLYPH_MATRIX)
            is Action.GlyphAnimate -> setOf(CapabilityIds.ACTION_GLYPH_ANIMATE)
            is Action.GlyphProgress -> setOf(CapabilityIds.ACTION_GLYPH_PROGRESS)
            is Action.GlyphText -> setOf(CapabilityIds.ACTION_GLYPH_TEXT)
            is Action.GlyphScrollingText -> setOf(CapabilityIds.ACTION_GLYPH_SCROLLING_TEXT)
            is Action.GlyphPreset -> setOf(CapabilityIds.ACTION_GLYPH_PRESET)
            is Action.GlyphIcon -> setOf(CapabilityIds.ACTION_GLYPH_ICON)
            is Action.GlyphNumber -> setOf(CapabilityIds.ACTION_GLYPH_NUMBER)
            is Action.GlyphCountdown -> setOf(CapabilityIds.ACTION_GLYPH_COUNTDOWN)
            is Action.GlyphMusic -> setOf(CapabilityIds.ACTION_GLYPH_MUSIC)
            is Action.GlyphTurnOff -> setOf(CapabilityIds.ACTION_GLYPH_TURNOFF)
            is Action.SetGlyphInterface ->
                setOf(CapabilityIds.ACTION_SET_GLYPH_INTERFACE, CapabilityIds.SHIZUKU_REQUIRED)
            is Action.CopyText -> setOf(CapabilityIds.ACTION_COPY_TEXT)
            is Action.TextTransform -> setOf(CapabilityIds.ACTION_TEXT_TRANSFORM)
            is Action.Wait -> setOf(CapabilityIds.ACTION_WAIT)
            is Action.WriteSetting -> setOf(CapabilityIds.ACTION_WRITE_SETTING, CapabilityIds.SHIZUKU_REQUIRED)
            is Action.SetAutoRotate -> setOf(CapabilityIds.ACTION_SET_AUTO_ROTATE)
            is Action.SetBatterySaver -> setOf(CapabilityIds.ACTION_SET_BATTERY_SAVER, CapabilityIds.SHIZUKU_REQUIRED)
            is Action.SetAirplaneMode -> setOf(CapabilityIds.ACTION_SET_AIRPLANE_MODE, CapabilityIds.SHIZUKU_REQUIRED)
            is Action.SetDataSaver -> setOf(CapabilityIds.ACTION_SET_DATA_SAVER, CapabilityIds.SHIZUKU_REQUIRED)
            is Action.SetHotspot -> setOf(CapabilityIds.ACTION_SET_HOTSPOT, CapabilityIds.SHIZUKU_REQUIRED)
            is Action.SetNfc -> setOf(CapabilityIds.ACTION_SET_NFC, CapabilityIds.SHIZUKU_REQUIRED)
            is Action.SetRefreshRate -> setOf(CapabilityIds.ACTION_SET_REFRESH_RATE)
            is Action.SetScreenRotation -> setOf(CapabilityIds.ACTION_SET_SCREEN_ROTATION)
            is Action.MediaControl -> setOf(CapabilityIds.ACTION_MEDIA_CONTROL)
            is Action.SendSms -> setOf(CapabilityIds.ACTION_SEND_SMS)
            is Action.LockScreen -> if (action.force) emptySet() else setOf(CapabilityIds.ACTION_LOCK_SCREEN)
            is Action.SetLocationMode -> setOf(CapabilityIds.ACTION_SET_LOCATION_MODE, CapabilityIds.SHIZUKU_REQUIRED)
            is Action.SetAutoSync -> setOf(CapabilityIds.ACTION_SET_AUTO_SYNC, CapabilityIds.SHIZUKU_REQUIRED)
            is Action.ClearNotifications -> setOf(CapabilityIds.ACTION_CLEAR_NOTIFICATIONS)
            is Action.SetAlwaysOnDisplay -> setOf(CapabilityIds.ACTION_SET_AOD, CapabilityIds.SHIZUKU_REQUIRED)
            is Action.TakeScreenshot -> if (action.force) emptySet() else setOf(CapabilityIds.ACTION_TAKE_SCREENSHOT, CapabilityIds.SHIZUKU_REQUIRED)
            is Action.SetStayAwake -> setOf(CapabilityIds.ACTION_SET_STAY_AWAKE, CapabilityIds.SHIZUKU_REQUIRED)
            is Action.SetFontScale -> setOf(CapabilityIds.ACTION_SET_FONT_SCALE)
            is Action.SetNightLight -> setOf(CapabilityIds.ACTION_SET_NIGHT_LIGHT, CapabilityIds.SHIZUKU_REQUIRED)
            is Action.SetColorInversion -> setOf(CapabilityIds.ACTION_SET_COLOR_INVERSION, CapabilityIds.SHIZUKU_REQUIRED)
            is Action.SetDaltonizer -> setOf(CapabilityIds.ACTION_SET_DALTONIZER, CapabilityIds.SHIZUKU_REQUIRED)
            is Action.SetSensorPrivacy -> setOf(CapabilityIds.ACTION_SET_SENSOR_PRIVACY, CapabilityIds.SHIZUKU_REQUIRED)
            is Action.SetOneHandedMode -> setOf(CapabilityIds.ACTION_SET_ONE_HANDED_MODE, CapabilityIds.SHIZUKU_REQUIRED)
            is Action.SetNothingFeature -> setOf(CapabilityIds.ACTION_SET_NOTHING_FEATURE, CapabilityIds.SHIZUKU_REQUIRED)
            is Action.SetAlarm -> setOf(CapabilityIds.ACTION_SET_ALARM)
            is Action.SetTimer -> setOf(CapabilityIds.ACTION_SET_TIMER)
            is Action.OpenClock -> setOf(CapabilityIds.ACTION_OPEN_CLOCK)
            is Action.HttpRequest -> setOf(CapabilityIds.ACTION_HTTP_REQUEST)
            is Action.ShellCommand -> setOf(CapabilityIds.ACTION_SHELL_COMMAND, CapabilityIds.SHIZUKU_REQUIRED)
            is Action.ShowToast -> setOf(CapabilityIds.ACTION_SHOW_TOAST)
            is Action.SpeakText -> setOf(CapabilityIds.ACTION_SPEAK_TEXT)
            is Action.RunMode -> setOf(CapabilityIds.ACTION_RUN_MODE)
            is Action.SetModeEnabled -> setOf(CapabilityIds.ACTION_SET_MODE_ENABLED)
            is Action.RejectCall -> setOf(CapabilityIds.ACTION_REJECT_CALL, CapabilityIds.SHIZUKU_REQUIRED)
            is Action.SpeakerPhone -> setOf(CapabilityIds.ACTION_SPEAKERPHONE)
            is Action.ForceStopApp -> setOf(CapabilityIds.ACTION_FORCE_STOP_APP, CapabilityIds.SHIZUKU_REQUIRED)
            is Action.ExpandStatusBar -> setOf(CapabilityIds.ACTION_EXPAND_STATUS_BAR, CapabilityIds.SHIZUKU_REQUIRED)
            is Action.SendBroadcast -> setOf(CapabilityIds.ACTION_SEND_BROADCAST)
            is Action.JsonExtract -> setOf(CapabilityIds.ACTION_JSON_EXTRACT)
            is Action.AppPair -> setOf(CapabilityIds.ACTION_APP_PAIR)
            is Action.HomeShortcut -> setOf(CapabilityIds.ACTION_HOME_SHORTCUT)
            is Action.QsTile -> setOf(CapabilityIds.ACTION_QS_TILE)
            is Action.DndExceptions -> setOf(CapabilityIds.ACTION_DND_EXCEPTIONS)
            is Action.AppUsageLimits -> setOf(CapabilityIds.ACTION_APP_USAGE_LIMITS)
            is Action.PeriodicCleanup -> setOf(CapabilityIds.ACTION_PERIODIC_CLEANUP)
            is Action.OcrText -> setOf(CapabilityIds.ACTION_OCR_TEXT)
            is Action.SetVariable -> setOf(CapabilityIds.ACTION_SET_VARIABLE)
            is Action.WithPolicy -> actionCapabilities(action.action)
            is Action.Conditional ->
                actionCapabilities(action.action) + conditionCapabilities(action.condition)
            is Action.Group -> action.actions.flatMapTo(mutableSetOf()) { actionCapabilities(it) }
        }

    private fun conditionCapabilities(condition: Condition): Set<String> =
        when (condition) {
            is Condition.TimeWindow -> emptySet()
            is Condition.DayOfWeekCondition -> emptySet()
            is Condition.BatteryLevel -> setOf(CapabilityIds.STATE_READER_BUILTIN)
            is Condition.Charging -> setOf(CapabilityIds.STATE_READER_BUILTIN)
            is Condition.WifiConnected -> setOf(CapabilityIds.STATE_READER_BUILTIN)
            is Condition.BluetoothConnected -> setOf(CapabilityIds.STATE_READER_BUILTIN)
            is Condition.ScreenStateCondition -> setOf(CapabilityIds.STATE_READER_BUILTIN)
            is Condition.CurrentModeActive -> setOf(CapabilityIds.STATE_READER_BUILTIN)
            is Condition.AppInForeground -> setOf(CapabilityIds.STATE_FOREGROUND_APP)
            is Condition.DarkModeActive -> setOf(CapabilityIds.STATE_READER_SETTING)
            is Condition.PowerSaving -> setOf(CapabilityIds.STATE_READER_SETTING)
            is Condition.MediaPlaying -> setOf(CapabilityIds.STATE_READER_BUILTIN)
            is Condition.OrientationIs -> setOf(CapabilityIds.STATE_READER_BUILTIN)
            is Condition.RingerMode -> setOf(CapabilityIds.STATE_READER_BUILTIN)
            is Condition.AirplaneModeOn -> setOf(CapabilityIds.STATE_READER_SETTING)
            is Condition.NfcEnabled -> setOf(CapabilityIds.STATE_READER_SETTING)
            is Condition.LocationEnabled -> setOf(CapabilityIds.STATE_READER_BUILTIN)
            is Condition.CallStateCondition -> setOf(CapabilityIds.TRIGGER_PHONE_CALL)
            is Condition.AlarmRinging -> setOf(CapabilityIds.STATE_READER_BUILTIN)
            is Condition.ScreenTime -> setOf(CapabilityIds.STATE_FOREGROUND_APP)
            is Condition.HeadphonesConnected -> setOf(CapabilityIds.STATE_READER_BUILTIN)
            is Condition.DataSaverOn -> setOf(CapabilityIds.STATE_READER_BUILTIN)
            is Condition.AutoSyncOn -> setOf(CapabilityIds.STATE_READER_BUILTIN)
            is Condition.AutoRotateOn -> setOf(CapabilityIds.STATE_READER_BUILTIN)
            is Condition.VolumeLevel -> setOf(CapabilityIds.STATE_READER_BUILTIN)
            is Condition.ScreenOffFor -> setOf(CapabilityIds.STATE_READER_BUILTIN)
            is Condition.ChargingSource -> setOf(CapabilityIds.STATE_READER_BUILTIN)
            is Condition.BatteryTemp -> setOf(CapabilityIds.STATE_READER_BUILTIN)
            is Condition.ThermalLevel -> setOf(CapabilityIds.STATE_READER_BUILTIN)
            is Condition.BooleanState -> setOf(CapabilityIds.STATE_READER_BUILTIN)
            is Condition.NumericState -> setOf(CapabilityIds.STATE_READER_BUILTIN)
            is Condition.AtLocation -> setOf(CapabilityIds.STATE_LOCATION)
            is Condition.EventActive -> setOf(CapabilityIds.TRIGGER_CALENDAR_EVENT)
            is Condition.NotificationPresent -> setOf(CapabilityIds.TRIGGER_NOTIFICATION)
            is Condition.VariableCompare -> setOf(CapabilityIds.STATE_READER_BUILTIN)
            is Condition.NetworkMetered -> setOf(CapabilityIds.STATE_READER_BUILTIN)
            is Condition.And -> condition.all.flatMap { conditionCapabilities(it) }.toSet()
            is Condition.Or -> condition.any.flatMap { conditionCapabilities(it) }.toSet()
            is Condition.Not -> conditionCapabilities(condition.cond)
        }
}
