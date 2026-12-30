@file:OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)

package com.tdvorak.nothingmodes.engine.model

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

enum class DndMode { OFF, PRIORITY, TOTAL }

@Serializable
enum class NightMode { OFF, ON, AUTO }

@Serializable
enum class VolumeStream { MEDIA, RING, ALARM, NOTIFICATION }

/** Audio usage for spoken text — alarm/media/call route to different outputs. */
@Serializable
enum class SpeechStream { MEDIA, ALARM, NOTIFICATION, RINGTONE, CALL, SYSTEM, ACCESSIBILITY }

@Serializable
enum class IntentExtraType { STRING, INT, LONG, FLOAT, DOUBLE, BOOLEAN }

/** How a custom intent is delivered: broadcast, activity start or service start. */
@Serializable
enum class IntentTarget { BROADCAST, ACTIVITY, SERVICE }

/** One typed extra attached to a custom intent. */
@Serializable
data class IntentExtra(
    val name: String = "",
    val value: String = "",
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val type: IntentExtraType = IntentExtraType.STRING,
)

val SettingsScreen.targetsApp: Boolean
    get() = this == SettingsScreen.APP_DETAILS || this == SettingsScreen.APP_NOTIFICATIONS

enum class SettingsScreen { WIFI, BLUETOOTH, DISPLAY, SOUND, LOCATION, BATTERY, DATE, APP_DETAILS, APP_NOTIFICATIONS, STORAGE, SECURITY, ACCESSIBILITY, NOTIFICATION, APPS, NETWORK, ACCOUNTS, SETTINGS }

/** Stable wire discriminators shared by JSON, manifest capability, and journal. */
object ActionTypeIds {
    const val SET_WIFI = "set_wifi"
    const val SET_BLUETOOTH = "set_bluetooth"
    const val CONNECT_BLUETOOTH_DEVICE = "connect_bluetooth_device"
    const val DISCONNECT_BLUETOOTH_DEVICE = "disconnect_bluetooth_device"
    const val FORGET_BLUETOOTH_DEVICE = "forget_bluetooth_device"
    const val SET_DND = "set_dnd"
    const val SET_RINGER = "set_ringer"
    const val LAUNCH_APP = "launch_app"
    const val OPEN_URL = "open_url"
    const val SHOW_NOTIFICATION = "show_notification"
    const val SET_VOLUME = "set_volume"
    const val SET_FLASHLIGHT = "set_flashlight"
    const val SET_DARK_MODE = "set_dark_mode"
    const val OPEN_SETTINGS_SCREEN = "open_settings_screen"
    const val VIBRATE = "vibrate"
    const val SET_BRIGHTNESS = "set_brightness"
    const val SET_AUTO_BRIGHTNESS = "set_auto_brightness"
    const val SET_EXTRA_DIM = "set_extra_dim"
    const val SET_ULTRA_DIM = "set_ultra_dim"
    const val SET_SCREEN_TIMEOUT = "set_screen_timeout"
    const val SET_WALLPAPER = "set_wallpaper"
    const val SET_GLYPH = "set_glyph"
    const val SET_GLYPH_MATRIX = "set_glyph_matrix"
    const val GLYPH_ANIMATE = "glyph_animate"
    const val GLYPH_PROGRESS = "glyph_progress"
    const val GLYPH_TEXT = "glyph_text"
    const val GLYPH_SCROLLING_TEXT = "glyph_scrolling_text"
    const val GLYPH_PRESET = "glyph_preset"
    const val GLYPH_TURNOFF = "glyph_turnoff"
    const val GLYPH_ICON = "glyph_icon"
    const val GLYPH_NUMBER = "glyph_number"
    const val GLYPH_COUNTDOWN = "glyph_countdown"
    const val GLYPH_MUSIC = "glyph_music"
    const val SET_GLYPH_INTERFACE = "set_glyph_interface"
    const val SET_MOBILE_DATA = "set_mobile_data"
    const val COPY_TEXT = "copy_text"
    const val TEXT_TRANSFORM = "text_transform"
    const val APP_PAIR = "app_pair"
    const val HOME_SHORTCUT = "home_shortcut"
    const val QS_TILE = "qs_tile"
    const val DND_EXCEPTIONS = "dnd_exceptions"
    const val APP_USAGE_LIMITS = "app_usage_limits"
    const val PERIODIC_CLEANUP = "periodic_cleanup"
    const val OCR_TEXT = "ocr_text"
    const val SET_VARIABLE = "set_variable"
    const val WITH_POLICY = "with_policy"
    const val WAIT = "wait"
    const val WRITE_SETTING = "write_setting"
    const val SET_AUTO_ROTATE = "set_auto_rotate"
    const val SET_BATTERY_SAVER = "set_battery_saver"
    const val SET_AIRPLANE_MODE = "set_airplane_mode"
    const val SET_DATA_SAVER = "set_data_saver"
    const val SET_HOTSPOT = "set_hotspot"
    const val SET_NFC = "set_nfc"
    const val SET_REFRESH_RATE = "set_refresh_rate"
    const val SET_SCREEN_ROTATION = "set_screen_rotation"
    const val MEDIA_CONTROL = "media_control"
    const val SEND_SMS = "send_sms"
    const val LOCK_SCREEN = "lock_screen"
    const val SET_LOCATION_MODE = "set_location_mode"
    const val SET_AUTO_SYNC = "set_auto_sync"
    const val CLEAR_NOTIFICATIONS = "clear_notifications"
    const val SET_AOD = "set_aod"
    const val TAKE_SCREENSHOT = "take_screenshot"
    const val SET_STAY_AWAKE = "set_stay_awake"
    const val SET_FONT_SCALE = "set_font_scale"
    const val SET_NIGHT_LIGHT = "set_night_light"
    const val SET_COLOR_INVERSION = "set_color_inversion"
    const val SET_DALTONIZER = "set_daltonizer"
    const val SET_SENSOR_PRIVACY = "set_sensor_privacy"
    const val SET_ONE_HANDED_MODE = "set_one_handed_mode"
    const val SET_NOTHING_FEATURE = "set_nothing_feature"
    const val SET_ALARM = "set_alarm"
    const val SET_TIMER = "set_timer"
    const val OPEN_CLOCK = "open_clock"
    const val HTTP_REQUEST = "http_request"
    const val SHELL_COMMAND = "shell_command"
    const val SHOW_TOAST = "show_toast"
    const val SPEAK_TEXT = "speak_text"
    const val RUN_MODE = "run_mode"
    const val SET_MODE_ENABLED = "set_mode_enabled"
    const val REJECT_CALL = "reject_call"
    const val SPEAKERPHONE = "speakerphone"
    const val FORCE_STOP_APP = "force_stop_app"
    const val EXPAND_STATUS_BAR = "expand_status_bar"
    const val SEND_BROADCAST = "send_broadcast"
    const val JSON_EXTRACT = "json_extract"
    const val GROUP = "group"
    const val CONDITIONAL = "conditional"
}

@Serializable
sealed interface Action {
    @Serializable
    @SerialName(ActionTypeIds.SET_WIFI)
    data class SetWifi(
        val on: Boolean,
        /** Revert to the pre-run state when a windowed mode ends. */
        val restore: Boolean = true,
    ) : Action

    @Serializable
    @SerialName(ActionTypeIds.SET_BLUETOOTH)
    data class SetBluetooth(
        val on: Boolean,
        /** Revert to the pre-run state when a windowed mode ends. */
        val restore: Boolean = true,
    ) : Action

    /**
     * Turn Bluetooth on, then page a paired device until it connects.
     *
     * Two transports, tried in order. BLE via the public connectGatt call needs
     * only BLUETOOTH_CONNECT. Classic profiles (headset, media) need the hidden
     * BluetoothDevice.connect(), reachable only through the Shizuku shell or a
     * Companion Device association. A device that has forgotten the bond cannot
     * be fixed by retrying — the budget exists so a dead device can't loop.
     */
    @Serializable
    @SerialName(ActionTypeIds.CONNECT_BLUETOOTH_DEVICE)
    data class ConnectBluetoothDevice(
        /** MAC address of a bonded device. Required — connecting to "any" is meaningless. */
        val address: String,
        /** Display name, shown in summaries. Not used for matching. */
        val deviceName: String? = null,
        /** How long to keep paging before reporting failure. Capped at 10 minutes. */
        val retryBudgetMs: Long = DEFAULT_RETRY_BUDGET_MS,
        /** Turn the radio on first if it is off. */
        val enableRadio: Boolean = true,
    ) : Action {
        companion object {
            const val DEFAULT_RETRY_BUDGET_MS = 120_000L
            const val MAX_RETRY_BUDGET_MS = 600_000L
        }
    }

    /**
     * Disconnects a paired device while keeping the radio on. Android offers no
     * public disconnect API — this runs the hidden BluetoothDevice.disconnect()
     * inside the Shizuku shell, which holds BLUETOOTH_PRIVILEGED.
     */
    @Serializable
    @SerialName(ActionTypeIds.DISCONNECT_BLUETOOTH_DEVICE)
    data class DisconnectBluetoothDevice(
        val address: String,
        val deviceName: String? = null,
    ) : Action

    /**
     * Removes the bond ("forget device"). Hidden BluetoothDevice.removeBond()
     * inside the Shizuku shell. Irreversible on the phone — the device usually
     * needs re-pairing by hand afterwards.
     */
    @Serializable
    @SerialName(ActionTypeIds.FORGET_BLUETOOTH_DEVICE)
    data class ForgetBluetoothDevice(
        val address: String,
        val deviceName: String? = null,
    ) : Action

    @Serializable
    @SerialName(ActionTypeIds.SET_MOBILE_DATA)
    data class SetMobileData(
        val on: Boolean,
        /** Revert to the pre-run state when a windowed mode ends. */
        val restore: Boolean = true,
    ) : Action

    @Serializable
    @SerialName(ActionTypeIds.SET_DND)
    data class SetDnd(
        val mode: DndMode,
        /** Revert to the pre-run value when a windowed mode ends. */
        val restore: Boolean = true,
    ) : Action

    @Serializable
    @SerialName(ActionTypeIds.SET_RINGER)
    data class SetRinger(
        val mode: String,
        /** Revert to the pre-run state when a windowed mode ends. */
        val restore: Boolean = true,
    ) : Action

    @Serializable
    @SerialName(ActionTypeIds.LAUNCH_APP)
    data class LaunchApp(
        val packages: List<String> = emptyList(),
    ) : Action

    @Serializable
    @SerialName(ActionTypeIds.OPEN_URL)
    data class OpenUrl(
        val url: String,
        val packageName: String? = null,
    ) : Action

    @Serializable
    @SerialName(ActionTypeIds.SHOW_NOTIFICATION)
    data class ShowNotification(
        val title: String,
        val text: String,
        /** Optional Glyph preset to show while the notification is visible. */
        val glyphPreset: String? = null,
        /** How long to keep the Glyph on, in milliseconds. 0 = until the next Glyph action. */
        val glyphTimeoutMs: Int = 0,
    ) : Action

    @Serializable
    @SerialName(ActionTypeIds.SET_VOLUME)
    data class SetVolume(
        val volumes: Map<VolumeStream, Int> = emptyMap(),
        /** Revert to the pre-run level when a windowed mode ends. */
        val restore: Boolean = true,
    ) : Action

    @Serializable
    @SerialName(ActionTypeIds.SET_FLASHLIGHT)
    data class SetFlashlight(
        val on: Boolean,
        /** Revert to the pre-run state when a windowed mode ends. */
        val restore: Boolean = true,
    ) : Action

    @Serializable
    @SerialName(ActionTypeIds.SET_DARK_MODE)
    data class SetDarkMode(
        val mode: NightMode,
        /** Revert to the pre-run mode when a windowed mode ends. */
        val restore: Boolean = true,
    ) : Action

    @Serializable
    @SerialName(ActionTypeIds.OPEN_SETTINGS_SCREEN)
    data class OpenSettingsScreen(
        val screen: SettingsScreen,
        val pkg: String? = null,
    ) : Action

    @Serializable
    @SerialName(ActionTypeIds.VIBRATE)
    data class Vibrate(
        val durationMs: Int,
    ) : Action

    /** Brightness level 0..255. Use RESTORE to snapshot/restore previous value. */
    @Serializable
    @SerialName(ActionTypeIds.SET_BRIGHTNESS)
    data class SetBrightness(
        val level: Int,
        val restore: Boolean = false,
    ) : Action

    /** Enable/disable adaptive brightness. */
    @Serializable
    @SerialName(ActionTypeIds.SET_AUTO_BRIGHTNESS)
    data class SetAutoBrightness(
        val on: Boolean,
        /** Revert to the pre-run state when a windowed mode ends. */
        val restore: Boolean = true,
    ) : Action

    /** Extra Dim (reduce_bright_colors). restore = restore previous state. */
    @Serializable
    @SerialName(ActionTypeIds.SET_EXTRA_DIM)
    data class SetExtraDim(
        val on: Boolean,
        val restore: Boolean = false,
    ) : Action

    /**
     * Ultra-dim overlay: draws a black layer over the whole screen to push
     * brightness below the hardware minimum. percent = 0 turns it off,
     * 1-100 sets dimming intensity. Requires "display over other apps".
     */
    @Serializable
    @SerialName(ActionTypeIds.SET_ULTRA_DIM)
    data class SetUltraDim(
        val percent: Int,
        /** Hide the overlay when a windowed mode ends (restores pre-run level). */
        val restore: Boolean = true,
    ) : Action

    /** Screen timeout in milliseconds. restore = restore previous value. */
    @Serializable
    @SerialName(ActionTypeIds.SET_SCREEN_TIMEOUT)
    data class SetScreenTimeout(
        val timeoutMs: Int,
        val restore: Boolean = false,
    ) : Action

    /**
     * Set the device wallpaper from a content URI. which = "home", "lock" or "both".
     *
     * [restore] keeps backward compatibility with older automations: true means
     * restore the previous wallpaper when the routine or mode ends. [endMode]
     * makes the three exit choices explicit ("keep", "previous", "specific"),
     * and [fallbackUri] is the local restore image used for "specific" or as
     * the fallback when Android blocks reading the live wallpaper.
     */
    @Serializable
    @SerialName(ActionTypeIds.SET_WALLPAPER)
    data class SetWallpaper(
        val uri: String,
        val which: String = "home",
        val restore: Boolean = false,
        val endMode: String = "",
        val fallbackUri: String = "",
    ) : Action

    /** Glyph light stripe on/off. channels = specific LED zones (null = all). */
    @Serializable
    @SerialName(ActionTypeIds.SET_GLYPH)
    data class SetGlyph(
        val on: Boolean,
        val channels: List<Int>? = null,
        val restore: Boolean = false,
    ) : Action

    /** Glyph Matrix frame. colors = 25x25 (or 13x13) int array. restore = turn off / restore. */
    @Serializable
    @SerialName(ActionTypeIds.SET_GLYPH_MATRIX)
    data class SetGlyphMatrix(
        val colors: List<Int>? = null,
        val restore: Boolean = false,
    ) : Action

    /** Animate glyph channels with breathing effect. zone = A/B/C/D/E (null = all). */
    @Serializable
    @SerialName(ActionTypeIds.GLYPH_ANIMATE)
    data class GlyphAnimate(
        val zone: String? = null,
        val channels: List<Int>? = null,
        val periodMs: Int = 3000,
        val cycles: Int = 3,
        val intervalMs: Int = 10,
    ) : Action

    /** Display progress bar on glyph (0-100). reverse = fill from top. */
    @Serializable
    @SerialName(ActionTypeIds.GLYPH_PROGRESS)
    data class GlyphProgress(
        val progress: Int,
        val reverse: Boolean = false,
    ) : Action

    /** Display text on Glyph Matrix. */
    @Serializable
    @SerialName(ActionTypeIds.GLYPH_TEXT)
    data class GlyphText(
        val text: String,
        val x: Int = -1,
        val y: Int = -1,
        val scale: Int = 100,
        val brightness: Int = 255,
    ) : Action

    /** Display scrolling text (marquee) on Glyph Matrix. */
    @Serializable
    @SerialName(ActionTypeIds.GLYPH_SCROLLING_TEXT)
    data class GlyphScrollingText(
        val text: String,
        /** Milliseconds between marquee ticks. */
        val intervalMs: Int = 100,
        /** Matrix dots shifted per tick. */
        val stepPx: Int = 1,
    ) : Action

    /** Display a named visual preset (sleep, morning, charging, timer, etc.). */
    @Serializable
    @SerialName(ActionTypeIds.GLYPH_PRESET)
    data class GlyphPreset(
        val preset: String,
    ) : Action

    /** Display a baked 25x25 icon on the Glyph Matrix by name. */
    @Serializable
    @SerialName(ActionTypeIds.GLYPH_ICON)
    data class GlyphIcon(
        val name: String,
    ) : Action

    /** Display a 0-99 number centered on the Glyph Matrix. */
    @Serializable
    @SerialName(ActionTypeIds.GLYPH_NUMBER)
    data class GlyphNumber(
        val number: Int,
    ) : Action

    /** Countdown timer: renders the remaining seconds on the matrix, ticking once per second. */
    @Serializable
    @SerialName(ActionTypeIds.GLYPH_COUNTDOWN)
    data class GlyphCountdown(
        val seconds: Int,
    ) : Action

    /** Live music-reactive visualizer. Runs until another glyph action or [GlyphTurnOff] cancels it. */
    @Serializable
    @SerialName(ActionTypeIds.GLYPH_MUSIC)
    data class GlyphMusic(
        val style: String = MusicVisualizerStyles.default(),
    ) : Action

    /** Turn off all glyphs. */
    @Serializable
    @SerialName(ActionTypeIds.GLYPH_TURNOFF)
    data object GlyphTurnOff : Action

    /**
     * Master Glyph interface switch (Nothing OS `led_effect_enable`).
     * Off disables every Glyph light feature device-wide; on re-enables it.
     * Writes a Global settings key — requires Shizuku.
     */
    @Serializable
    @SerialName(ActionTypeIds.SET_GLYPH_INTERFACE)
    data class SetGlyphInterface(
        val on: Boolean,
        /** Revert to the pre-run state when a windowed mode ends. */
        val restore: Boolean = true,
    ) : Action

    @Serializable
    @SerialName(ActionTypeIds.COPY_TEXT)
    data class CopyText(
        val text: String,
    ) : Action

    /** Transforms input text (upper/lower/trim/capitalize) and copies the result to the clipboard. */
    @Serializable
    @SerialName(ActionTypeIds.TEXT_TRANSFORM)
    data class TextTransform(
        val input: String = "",
        val transform: TextTransformType = TextTransformType.UPPERCASE,
    ) : Action

    @Serializable
    enum class TextTransformType { UPPERCASE, LOWERCASE, TRIM, CAPITALIZE }

    @Serializable
    @SerialName(ActionTypeIds.WAIT)
    data class Wait(
        val durationMs: Long,
    ) : Action

    /** Parametric settings write (system|secure|global). Always PRIVILEGED (Shizuku). */
    @Serializable
    @SerialName(ActionTypeIds.WRITE_SETTING)
    data class WriteSetting(
        val namespace: SettingNamespace,
        val key: String,
        val value: String,
    ) : Action

    // ── System settings toggles (Phase 4) ──

    /** Toggle auto-rotate. Uses Settings.System.ACCELEROMETER_ROTATION. */
    @Serializable
    @SerialName(ActionTypeIds.SET_AUTO_ROTATE)
    data class SetAutoRotate(
        val on: Boolean,
        /** Revert to the pre-run state when a windowed mode ends. */
        val restore: Boolean = true,
    ) : Action

    /** Toggle battery saver. Uses Settings.Global.LOW_POWER_MODE (requires Shizuku or WRITE_SECURE_SETTINGS). */
    @Serializable
    @SerialName(ActionTypeIds.SET_BATTERY_SAVER)
    data class SetBatterySaver(
        val on: Boolean,
        /** Revert to the pre-run state when a windowed mode ends. */
        val restore: Boolean = true,
    ) : Action

    /** Toggle airplane mode. Requires Shizuku (settings put global airplane_mode_on). */
    @Serializable
    @SerialName(ActionTypeIds.SET_AIRPLANE_MODE)
    data class SetAirplaneMode(
        val on: Boolean,
        /** Revert to the pre-run state when a windowed mode ends. */
        val restore: Boolean = true,
    ) : Action

    /** Toggle data saver (NetworkPolicyManager restrict-background via shell; requires Shizuku). */
    @Serializable
    @SerialName(ActionTypeIds.SET_DATA_SAVER)
    data class SetDataSaver(
        val on: Boolean,
        /** Revert to the pre-run state when a windowed mode ends. */
        val restore: Boolean = true,
    ) : Action

    /** Toggle hotspot. Requires Shizuku. */
    @Serializable
    @SerialName(ActionTypeIds.SET_HOTSPOT)
    data class SetHotspot(
        val on: Boolean,
        /** Revert to the pre-run state when a windowed mode ends. */
        val restore: Boolean = true,
    ) : Action

    /** Toggle NFC. Requires Shizuku. */
    @Serializable
    @SerialName(ActionTypeIds.SET_NFC)
    data class SetNfc(
        val on: Boolean,
        /** Revert to the pre-run state when a windowed mode ends. */
        val restore: Boolean = true,
    ) : Action

    /** Set display refresh rate (Hz). Uses Settings.System. */
    @Serializable
    @SerialName(ActionTypeIds.SET_REFRESH_RATE)
    data class SetRefreshRate(
        val hz: Int,
        /** Revert to the pre-run rate when a windowed mode ends. */
        val restore: Boolean = true,
    ) : Action

    /** Lock screen rotation to a specific orientation. */
    @Serializable
    @SerialName(ActionTypeIds.SET_SCREEN_ROTATION)
    data class SetScreenRotation(
        val orientation: ScreenOrientation,
        /** Revert to the pre-run rotation when a windowed mode ends. */
        val restore: Boolean = true,
    ) : Action

    /** Media playback control. */
    @Serializable
    @SerialName(ActionTypeIds.MEDIA_CONTROL)
    data class MediaControl(
        val command: MediaCommand,
    ) : Action

    // ── Extended actions (Phase 5) ──

    /** Send an SMS to a phone number. Requires SEND_SMS permission. */
    @Serializable
    @SerialName(ActionTypeIds.SEND_SMS)
    data class SendSms(
        val number: String,
        val text: String,
    ) : Action

    /** Lock the screen. Requires Device Admin or accessibility service. */
    @Serializable
    @SerialName(ActionTypeIds.LOCK_SCREEN)
    data class LockScreen(
        /** Force-run even if device-admin capability is not detected. */
        val force: Boolean = false,
    ) : Action

    /** Set location mode (high accuracy, battery saving, device only, off). Requires Shizuku. */
    @Serializable
    @SerialName(ActionTypeIds.SET_LOCATION_MODE)
    data class SetLocationMode(
        val mode: LocationMode,
        /** Revert to the pre-run state when a windowed mode ends. */
        val restore: Boolean = true,
    ) : Action

    /** Toggle auto-sync (background data sync). Requires Shizuku. */
    @Serializable
    @SerialName(ActionTypeIds.SET_AUTO_SYNC)
    data class SetAutoSync(
        val on: Boolean,
        /** Revert to the pre-run state when a windowed mode ends. */
        val restore: Boolean = true,
    ) : Action

    /** Clear all notifications. Requires notification listener access. */
    @Serializable
    @SerialName(ActionTypeIds.CLEAR_NOTIFICATIONS)
    data object ClearNotifications : Action

    /** Toggle Always-On Display. Requires Shizuku. */
    @Serializable
    @SerialName(ActionTypeIds.SET_AOD)
    data class SetAlwaysOnDisplay(
        val mode: AodMode = AodMode.OFF,
        val schedule: AodSchedule? = null,
        /** Revert to the pre-run state when a windowed mode ends. */
        val restore: Boolean = true,
    ) : Action

    /** Keep the screen on while plugged in. Requires Shizuku (Settings.Global stay_on_while_plugged_in). */
    @Serializable
    @SerialName(ActionTypeIds.SET_STAY_AWAKE)
    data class SetStayAwake(
        val on: Boolean,
        /** Revert to the pre-run state when a windowed mode ends. */
        val restore: Boolean = true,
    ) : Action

    /** Take a screenshot. Requires MediaProjection (user consent per capture). */
    @Serializable
    @SerialName(ActionTypeIds.TAKE_SCREENSHOT)
    data class TakeScreenshot(
        /** Force-run even if MediaProjection is not detected. */
        val force: Boolean = false,
    ) : Action

    // ── Extended actions (settings & clock batch) ──

    /** Set system font scale (0.85–1.30). Public path needs WRITE_SETTINGS. */
    @Serializable
    @SerialName(ActionTypeIds.SET_FONT_SCALE)
    data class SetFontScale(
        val scale: Float,
        /** Revert to the pre-run state when a windowed mode ends. */
        val restore: Boolean = true,
    ) : Action

    /** Toggle Night Light; optional color temperature in Kelvin. Requires Shizuku. */
    @Serializable
    @SerialName(ActionTypeIds.SET_NIGHT_LIGHT)
    data class SetNightLight(
        val on: Boolean,
        /** Optional warmth in Kelvin (~2000–4500); null leaves the user's setting. */
        val temperature: Int? = null,
        /** Revert to the pre-run state when a windowed mode ends. */
        val restore: Boolean = true,
    ) : Action

    /** Toggle accessibility colour inversion. Requires Shizuku. */
    @Serializable
    @SerialName(ActionTypeIds.SET_COLOR_INVERSION)
    data class SetColorInversion(
        val on: Boolean,
        /** Revert to the pre-run state when a windowed mode ends. */
        val restore: Boolean = true,
    ) : Action

    /** Toggle accessibility colour correction (daltonizer). Requires Shizuku. */
    @Serializable
    @SerialName(ActionTypeIds.SET_DALTONIZER)
    data class SetDaltonizer(
        val on: Boolean,
        /** Revert to the pre-run state when a windowed mode ends. */
        val restore: Boolean = true,
    ) : Action

    /** Block or unblock a privacy sensor (mic/camera). Requires Shizuku. */
    @Serializable
    @SerialName(ActionTypeIds.SET_SENSOR_PRIVACY)
    data class SetSensorPrivacy(
        val sensor: PrivacySensor,
        val blocked: Boolean,
    ) : Action

    /**
     * Toggle a Nothing OS feature flag (`nt_*`, `led_*` settings keys).
     * [feature] is a key from [NothingFeatures]; unknown keys fail honestly.
     */
    @Serializable
    @SerialName(ActionTypeIds.SET_NOTHING_FEATURE)
    data class SetNothingFeature(
        val feature: String,
        val on: Boolean,
        /** Revert to the pre-run state when a windowed mode ends. */
        val restore: Boolean = true,
    ) : Action

    /** Toggle one-handed mode. Requires Shizuku. */
    @Serializable
    @SerialName(ActionTypeIds.SET_ONE_HANDED_MODE)
    data class SetOneHandedMode(
        val on: Boolean,
        /** Revert to the pre-run state when a windowed mode ends. */
        val restore: Boolean = true,
    ) : Action

    /** Create an alarm in the default clock app. SET_ALARM permission (install-grant). */
    @Serializable
    @SerialName(ActionTypeIds.SET_ALARM)
    data class SetAlarm(
        val hour: Int,
        val minute: Int,
        val label: String = "",
        /** Skip the clock app's confirmation UI. */
        val skipUi: Boolean = true,
    ) : Action

    /** Start a countdown timer in the default clock app. SET_ALARM permission (install-grant). */
    @Serializable
    @SerialName(ActionTypeIds.SET_TIMER)
    data class SetTimer(
        val seconds: Int,
        val label: String = "",
        /** Skip the clock app's confirmation UI. */
        val skipUi: Boolean = true,
    ) : Action

    /** Open the clock app on a given section. */
    @Serializable
    @SerialName(ActionTypeIds.OPEN_CLOCK)
    data class OpenClock(
        val section: ClockSection = ClockSection.ALARMS,
    ) : Action

    /**
     * Fires a background HTTP request — webhooks, Home Assistant, IFTTT.
     * The response is not stored; this is fire-and-report, not data fetching.
     */
    @Serializable
    @SerialName(ActionTypeIds.HTTP_REQUEST)
    data class HttpRequest(
        val method: HttpMethod = HttpMethod.GET,
        val url: String = "",
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        val body: String = "",
        /** Optional headers, one `Name: value` pair per line. */
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        val headers: String = "",
        /** Store the response body into this variable; blank discards it. */
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        val responseVariable: String = "",
        /** Store the numeric HTTP status into this variable; blank discards it. */
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        val statusVariable: String = "",
    ) : Action

    /**
     * Runs a shell command inside the Shizuku user service (uid 2000).
     * Escape hatch for everything Android blocks — force-stop apps, reboot,
     * settings writes the catalog doesn't model.
     */
    @Serializable
    @SerialName(ActionTypeIds.SHELL_COMMAND)
    data class ShellCommand(
        val command: String = "",
    ) : Action

    /** Shows a short toast message. */
    @Serializable
    @SerialName(ActionTypeIds.SHOW_TOAST)
    data class ShowToast(
        val message: String = "",
    ) : Action

    /** Extract a JSON field/array value from [sourceVariable] into [targetVariable]. */
    @Serializable
    @SerialName(ActionTypeIds.JSON_EXTRACT)
    data class JsonExtract(
        val sourceVariable: String = "",
        /** Dot/bracket path such as `choices[0].message.content`. */
        val path: String = "",
        val targetVariable: String = "",
    ) : Action

    /** Speaks text aloud through the default text-to-speech engine. */
    @Serializable
    @SerialName(ActionTypeIds.SPEAK_TEXT)
    data class SpeakText(
        val text: String = "",
        /** BCP-47 language tag; blank follows the engine default. */
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        val language: String = "",
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        val stream: SpeechStream = SpeechStream.MEDIA,
    ) : Action

    /**
     * Runs another automation by id — subroutines, like MacroDroid's run-macro.
     * Firing the automation's own id is rejected and nested chains are
     * depth-capped to keep loops out.
     */
    @Serializable
    @SerialName(ActionTypeIds.RUN_MODE)
    data class RunMode(
        val automationId: String = "",
    ) : Action

    /** Enables or disables another automation by id. */
    @Serializable
    @SerialName(ActionTypeIds.SET_MODE_ENABLED)
    data class SetModeEnabled(
        val automationId: String = "",
        val enabled: Boolean = true,
    ) : Action

    /**
     * Ends the ringing/active call via the Shizuku shell
     * (input keyevent KEYCODE_ENDCALL) — ANSWER_PHONE_CALLS is a
     * signature-or-role permission normal apps can't hold.
     */
    @Serializable
    @SerialName(ActionTypeIds.REJECT_CALL)
    data object RejectCall : Action

    /** Routes call audio to the loudspeaker (MODIFY_AUDIO_SETTINGS, install-grant). */
    @Serializable
    @SerialName(ActionTypeIds.SPEAKERPHONE)
    data class SpeakerPhone(
        val on: Boolean,
    ) : Action

    /** Force-stops an app inside the Shizuku shell (am force-stop). */
    @Serializable
    @SerialName(ActionTypeIds.FORCE_STOP_APP)
    data class ForceStopApp(
        val packageName: String = "",
    ) : Action

    /** Expands the notification shade via the Shizuku shell (cmd statusbar expand). */
    @Serializable
    @SerialName(ActionTypeIds.EXPAND_STATUS_BAR)
    data object ExpandStatusBar : Action

    /**
     * Sends a broadcast intent — the send half of the Intent-received
     * trigger and the Tasker-style interop primitive. [packageName] scopes
     * delivery to one app; empty broadcasts device-wide.
     */
    @Serializable
    @SerialName(ActionTypeIds.SEND_BROADCAST)
    data class SendBroadcast(
        val action: String = "",
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        val target: IntentTarget = IntentTarget.BROADCAST,
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        val packageName: String = "",
        /** Explicit component class; requires [packageName] to target. */
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        val className: String = "",
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        val data: String = "",
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        val mimeType: String = "",
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        val categories: List<String> = emptyList(),
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        val extras: List<IntentExtra> = emptyList(),
        /** Raw Intent flag bits (e.g. 0x10000000 = FLAG_ACTIVITY_NEW_TASK). */
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        val flags: Int = 0,
    ) : Action

    /**
     * Runs [action] only when [condition] holds for that apply pass.
     *
     * Start-action gates are evaluated once when the automation starts; end-action
     * gates are evaluated when the mode ends. Re-apply replays the activation's
     * stored fire-time plan rather than making a skipped branch run later.
     * The engine unwraps this before execution so executors never bypass the
     * gate. Skipped actions neither write settings nor capture restore snapshots.
     */
    @Serializable
    @SerialName(ActionTypeIds.CONDITIONAL)
    data class Conditional(
        val condition: Condition,
        val action: Action,
    ) : Action

    /** A named group of actions that are run together and can be collapsed. */
    @Serializable
    @SerialName(ActionTypeIds.GROUP)
    data class Group(
        val name: String = "Group",
        val actions: List<Action> = emptyList(),
        /** Whether the group should appear collapsed in the builder. */
        val collapsed: Boolean = false,
        /** How many times to run the group (#77), 1–20. */
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        val repeat: Int = 1,
        /** Pause between runs; all pauses together are capped at 5 minutes, like one Wait. */
        @EncodeDefault(EncodeDefault.Mode.NEVER)
        val repeatIntervalMs: Long = 0,
    ) : Action

    /** Launch a pair of apps together — e.g. a media app and its remote. */
    @Serializable
    @SerialName(ActionTypeIds.APP_PAIR)
    data class AppPair(
        val firstPackage: String = "",
        val secondPackage: String = "",
        /** Revert both app launches when a windowed mode ends. */
        val restore: Boolean = true,
    ) : Action

    /** Create a home-screen shortcut that runs this mode when tapped. */
    @Serializable
    @SerialName(ActionTypeIds.HOME_SHORTCUT)
    data class HomeShortcut(
        val label: String = "",
        val shortcutId: String = "",
        /** Revert (remove) the shortcut when a windowed mode ends. */
        val restore: Boolean = true,
    ) : Action

    /** Add or remove a Quick Settings tile bound to this mode. */
    @Serializable
    @SerialName(ActionTypeIds.QS_TILE)
    data class QsTile(
        val add: Boolean = true,
        val tileLabel: String = "",
        val restore: Boolean = true,
    ) : Action

    /** Add or remove apps/packages from DND exception (allow) list. */
    @Serializable
    @SerialName(ActionTypeIds.DND_EXCEPTIONS)
    data class DndExceptions(
        val packageNames: List<String> = emptyList(),
        val add: Boolean = true,
        val restore: Boolean = true,
    ) : Action

    /** Limit an app's daily usage in minutes; 0 clears the limit. */
    @Serializable
    @SerialName(ActionTypeIds.APP_USAGE_LIMITS)
    data class AppUsageLimits(
        val packageName: String = "",
        val dailyMinutes: Int = 0,
        val enforce: Boolean = true,
    ) : Action

    /** Periodic cleanup — clear notifications or cache every N minutes. */
    @Serializable
    @SerialName(ActionTypeIds.PERIODIC_CLEANUP)
    data class PeriodicCleanup(
        val clearNotifications: Boolean = true,
        val clearCache: Boolean = false,
        val everyMinutes: Int = 60,
        /** Scan for unused apps and stale downloads; surface the review sheet. */
        @EncodeDefault(EncodeDefault.Mode.NEVER) val reviewStorage: Boolean = false,
    ) : Action

    /** Extract text from an image URI via on-device OCR and copy it. */
    @Serializable
    @SerialName(ActionTypeIds.OCR_TEXT)
    data class OcrText(
        val imageUri: String = "",
    ) : Action

    /** Sets a user-defined automation variable (supports `{token}` expansion). */
    @Serializable
    @SerialName(ActionTypeIds.SET_VARIABLE)
    data class SetVariable(
        val name: String = "",
        val value: String = "",
    ) : Action

    /** Wraps an action with an execution error policy and optional pre-delay. */
    @Serializable
    @SerialName(ActionTypeIds.WITH_POLICY)
    data class WithPolicy(
        val action: Action,
        val onError: ActionErrorPolicy = ActionErrorPolicy.CONTINUE,
        val delayMs: Long = 0L,
    ) : Action
}

@Serializable
enum class ActionErrorPolicy { CONTINUE, RETRY_ONCE, STOP }

@Serializable
enum class HttpMethod { GET, POST, PUT, DELETE }

@Serializable
enum class ScreenOrientation { AUTO, PORTRAIT, LANDSCAPE }

@Serializable
enum class MediaCommand { PLAY_PAUSE, NEXT, PREVIOUS, STOP }

@Serializable
enum class LocationMode { HIGH_ACCURACY, BATTERY_SAVING, DEVICE_ONLY, OFF }

/** Sensors guarded by the system privacy toggles (SensorPrivacyManager ids). */
@Serializable
enum class PrivacySensor { MIC, CAMERA }

/** Clock app sections reachable through AlarmClock show intents. */
@Serializable
enum class ClockSection { ALARMS, TIMERS }

/** Actions that draw on Glyph hardware — used to auto-clear output on mode end. */
val Action.isGlyphAction: Boolean
    get() =
        when (this) {
            is Action.SetGlyph,
            is Action.SetGlyphMatrix,
            is Action.GlyphAnimate,
            is Action.GlyphProgress,
            is Action.GlyphText,
            is Action.GlyphScrollingText,
            is Action.GlyphPreset,
            is Action.GlyphIcon,
            is Action.GlyphNumber,
            is Action.GlyphCountdown,
            is Action.GlyphMusic,
            -> true
            is Action.GlyphTurnOff -> false
            is Action.Conditional -> action.isGlyphAction
            is Action.WithPolicy -> action.isGlyphAction
            is Action.Group -> actions.any { it.isGlyphAction }
            else -> false
        }

/** Exit behaviour for [Action.SetWallpaper]. */
object WallpaperEndMode {
    const val KEEP = "keep"
    const val PREVIOUS = "previous"
    const val SPECIFIC = "specific"

    fun resolve(action: Action.SetWallpaper): String =
        when {
            action.endMode.isNotBlank() -> action.endMode.lowercase()
            action.restore -> PREVIOUS
            else -> KEEP
        }
}

val Action.SetWallpaper.effectiveEndMode: String
    get() = WallpaperEndMode.resolve(this)

/** Whether this action type can revert at all (has a restorable setting). */
val Action.canRestore: Boolean
    get() =
        when (this) {
            is Action.SetBrightness,
            is Action.SetAutoBrightness,
            is Action.SetExtraDim,
            is Action.SetUltraDim,
            is Action.SetScreenTimeout,
            is Action.SetDnd,
            is Action.SetVolume,
            is Action.SetDarkMode,
            is Action.SetAutoRotate,
            is Action.SetBatterySaver,
            is Action.SetAirplaneMode,
            is Action.SetDataSaver,
            is Action.SetRefreshRate,
            is Action.SetScreenRotation,
            is Action.SetWifi,
            is Action.SetBluetooth,
            is Action.SetMobileData,
            is Action.SetFlashlight,
            is Action.SetAlwaysOnDisplay,
            is Action.SetNfc,
            is Action.SetHotspot,
            is Action.SetLocationMode,
            is Action.SetAutoSync,
            is Action.SetRinger,
            is Action.SetStayAwake,
            is Action.SetGlyph,
            is Action.SetGlyphMatrix,
            is Action.SetGlyphInterface,
            is Action.SetFontScale,
            is Action.SetNightLight,
            is Action.SetColorInversion,
            is Action.SetDaltonizer,
            is Action.SetOneHandedMode,
            is Action.SetNothingFeature,
            is Action.SetWallpaper,
            -> true
            is Action.Conditional -> action.canRestore
            is Action.WithPolicy -> action.canRestore
            is Action.Group -> actions.any { it.canRestore }
            else -> false
        }

/** Copy with the revert flag set; returns this unchanged when not restorable. */
fun Action.withRestore(restore: Boolean): Action =
    when (this) {
        is Action.SetBrightness -> copy(restore = restore)
        is Action.SetAutoBrightness -> copy(restore = restore)
        is Action.SetExtraDim -> copy(restore = restore)
        is Action.SetUltraDim -> copy(restore = restore)
        is Action.SetScreenTimeout -> copy(restore = restore)
        is Action.SetDnd -> copy(restore = restore)
        is Action.SetVolume -> copy(restore = restore)
        is Action.SetDarkMode -> copy(restore = restore)
        is Action.SetAutoRotate -> copy(restore = restore)
        is Action.SetBatterySaver -> copy(restore = restore)
        is Action.SetAirplaneMode -> copy(restore = restore)
        is Action.SetDataSaver -> copy(restore = restore)
        is Action.SetRefreshRate -> copy(restore = restore)
        is Action.SetScreenRotation -> copy(restore = restore)
        is Action.SetWifi -> copy(restore = restore)
        is Action.SetBluetooth -> copy(restore = restore)
        is Action.SetMobileData -> copy(restore = restore)
        is Action.SetFlashlight -> copy(restore = restore)
        is Action.SetAlwaysOnDisplay -> copy(restore = restore)
        is Action.SetNfc -> copy(restore = restore)
        is Action.SetHotspot -> copy(restore = restore)
        is Action.SetLocationMode -> copy(restore = restore)
        is Action.SetAutoSync -> copy(restore = restore)
        is Action.SetRinger -> copy(restore = restore)
        is Action.SetStayAwake -> copy(restore = restore)
        is Action.SetGlyph -> copy(restore = restore)
        is Action.SetGlyphMatrix -> copy(restore = restore)
        is Action.SetGlyphInterface -> copy(restore = restore)
        is Action.SetFontScale -> copy(restore = restore)
        is Action.SetNightLight -> copy(restore = restore)
        is Action.SetColorInversion -> copy(restore = restore)
        is Action.SetDaltonizer -> copy(restore = restore)
        is Action.SetOneHandedMode -> copy(restore = restore)
        is Action.SetNothingFeature -> copy(restore = restore)
        is Action.SetWallpaper ->
            if (restore) {
                copy(
                    restore = true,
                    endMode = effectiveEndMode.takeIf { it != WallpaperEndMode.KEEP } ?: WallpaperEndMode.PREVIOUS,
                    fallbackUri = fallbackUri,
                )
            } else {
                copy(restore = false, endMode = WallpaperEndMode.KEEP, fallbackUri = "")
            }
        is Action.Conditional -> copy(action = action.withRestore(restore))
        is Action.WithPolicy -> copy(action = action.withRestore(restore))
        is Action.Group -> copy(actions = actions.map { it.withRestore(restore) })
        else -> this
    }

/** Actions opted into state restoration (snapshot previous value before applying). */
val Action.supportsRestore: Boolean
    get() =
        when (this) {
            is Action.SetBrightness -> restore
            is Action.SetAutoBrightness -> restore
            is Action.SetExtraDim -> restore
            is Action.SetUltraDim -> restore
            is Action.SetScreenTimeout -> restore
            is Action.SetDnd -> restore
            is Action.SetVolume -> restore
            is Action.SetDarkMode -> restore
            is Action.SetAutoRotate -> restore
            is Action.SetBatterySaver -> restore
            is Action.SetAirplaneMode -> restore
            is Action.SetDataSaver -> restore
            is Action.SetRefreshRate -> restore
            is Action.SetScreenRotation -> restore
            is Action.SetGlyph -> restore
            is Action.SetGlyphMatrix -> restore
            is Action.SetWifi -> restore
            is Action.SetBluetooth -> restore
            is Action.SetMobileData -> restore
            is Action.SetFlashlight -> restore
            is Action.SetAlwaysOnDisplay -> restore
            is Action.SetNfc -> restore
            is Action.SetHotspot -> restore
            is Action.SetLocationMode -> restore
            is Action.SetAutoSync -> restore
            is Action.SetRinger -> restore
            is Action.SetStayAwake -> restore
            is Action.SetGlyphInterface -> restore
            is Action.SetFontScale -> restore
            is Action.SetNightLight -> restore
            is Action.SetColorInversion -> restore
            is Action.SetDaltonizer -> restore
            is Action.SetOneHandedMode -> restore
            is Action.SetNothingFeature -> restore
            is Action.SetWallpaper -> effectiveEndMode != WallpaperEndMode.KEEP
            is Action.Conditional -> action.supportsRestore
            is Action.WithPolicy -> action.supportsRestore
            is Action.Group -> actions.any { it.supportsRestore }
            else -> false
        }

/** All settings keys this action modifies (for conflict detection and snapshot). */
val Action.affectedSettings: Set<String>
    get() =
        when (this) {
            is Action.SetBrightness -> setOf("screen_brightness")
            is Action.SetAutoBrightness -> setOf("screen_brightness_mode")
            is Action.SetExtraDim -> setOf("reduce_bright_colors_activated")
            is Action.SetUltraDim -> setOf("ultra_dim")
            is Action.SetScreenTimeout -> setOf("screen_off_timeout")
            is Action.SetWallpaper ->
                when (which.lowercase()) {
                    "lock" -> setOf("wallpaper_lock")
                    "both" -> setOf("wallpaper_home", "wallpaper_lock")
                    else -> setOf("wallpaper_home")
                }
            is Action.SetDarkMode -> setOf("night_mode")
            is Action.SetDnd -> setOf("dnd_mode")
            is Action.SetVolume -> volumes.keys.map { "volume_${it.name.lowercase()}" }.toSet()
            is Action.SetGlyph -> setOf("glyph_state")
            is Action.SetGlyphMatrix -> setOf("glyph_matrix_state")
            is Action.SetAutoRotate -> setOf("accelerometer_rotation")
            is Action.SetBatterySaver -> setOf("low_power")
            is Action.SetAirplaneMode -> setOf("airplane_mode_on")
            is Action.SetDataSaver -> setOf("data_saver")
            is Action.SetFontScale -> setOf("font_scale")
            is Action.SetNightLight -> setOf("night_display_activated", "night_display_color_temperature")
            is Action.SetColorInversion -> setOf("accessibility_display_inversion_enabled")
            is Action.SetDaltonizer -> setOf("accessibility_display_daltonizer_enabled")
            is Action.SetOneHandedMode -> setOf("one_handed_mode_enabled")
            is Action.SetRefreshRate -> setOf("peak_refresh_rate", "min_refresh_rate")
            is Action.SetScreenRotation -> setOf("accelerometer_rotation", "user_rotation")
            is Action.SetWifi -> setOf("wifi_enabled")
            is Action.SetBluetooth -> setOf("bluetooth_enabled")
            is Action.SetMobileData -> setOf("mobile_data_enabled")
            is Action.SetFlashlight -> setOf("flashlight_on")
            is Action.SetAlwaysOnDisplay -> setOf("aod_enabled")
            is Action.SetNfc -> setOf("nfc_enabled")
            is Action.SetHotspot -> setOf("hotspot_enabled")
            is Action.SetLocationMode -> setOf("location_mode")
            is Action.SetAutoSync -> setOf("auto_sync")
            is Action.SetRinger -> setOf("ringer_mode")
            is Action.SetStayAwake -> setOf("stay_on_while_plugged_in")
            is Action.SetGlyphInterface -> setOf("led_effect_enable")
            is Action.SetNothingFeature -> setOf(feature)
            is Action.WriteSetting -> setOf(key)
            is Action.Conditional -> action.affectedSettings
            is Action.WithPolicy -> action.affectedSettings
            is Action.Group -> actions.flatMap { it.affectedSettings }.toSet()
            else -> emptySet()
        }

/** The outermost only-if gate attached directly to this action, if any. */
val Action.conditionGate: Condition?
    get() =
        when (this) {
            is Action.Conditional -> condition
            is Action.WithPolicy -> action.conditionGate
            else -> null
        }

/** Returns this action with [condition] as its outermost gate; null removes it. */
fun Action.withConditionGate(condition: Condition?): Action =
    when {
        this is Action.WithPolicy -> copy(action = action.withConditionGate(condition))
        condition == null -> (this as? Action.Conditional)?.action ?: this
        this is Action.Conditional -> copy(condition = condition)
        else -> Action.Conditional(condition, this)
    }

/** Removes the outer gate and policy wrapper for display/editing; nested gates are preserved as data. */
fun Action.ungatedSelf(): Action =
    when (this) {
        is Action.Conditional -> action.ungatedSelf()
        is Action.WithPolicy -> action.ungatedSelf()
        else -> this
    }

/** Whether this action or anything inside it carries an only-if gate. */
val Action.hasConditionGates: Boolean
    get() =
        when (this) {
            is Action.Conditional -> true
            is Action.WithPolicy -> action.hasConditionGates
            is Action.Group -> actions.any { it.hasConditionGates }
            else -> false
        }

/** Whether this action or anything inside it requires schema v3. */
val Action.usesV3Action: Boolean
    get() =
        when (this) {
            is Action.SetVariable, is Action.WithPolicy -> true
            is Action.Conditional -> action.usesV3Action
            is Action.Group -> actions.any { it.usesV3Action }
            else -> false
        }
