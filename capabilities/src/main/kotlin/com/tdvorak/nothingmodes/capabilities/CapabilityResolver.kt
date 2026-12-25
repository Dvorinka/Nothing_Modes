package com.tdvorak.nothingmodes.capabilities

import android.content.Context
import com.tdvorak.nothingmodes.engine.model.CapabilityIds
import com.tdvorak.nothingmodes.strings.R as StringsR

/** Resolves whether an automation's required capabilities are satisfied by the device. */
class CapabilityResolver(
    private val capabilities: DeviceCapabilities,
    private val context: Context? = null,
) {
    fun resolve(
        automationId: String,
        required: Set<String>,
    ): CapabilityResolution {
        val satisfied = required.filter { isSatisfied(it) }.toSet()
        val missing = required - satisfied
        val reasons = missing.associateWith { reasonFor(it) }
        return CapabilityResolution(
            automationId = automationId,
            satisfied = satisfied,
            missing = missing,
            canRun = missing.isEmpty(),
            missingReasons = reasons,
        )
    }

    private fun isSatisfied(capability: String): Boolean =
        when (capability) {
            // Triggers — always satisfied if the hardware exists
            CapabilityIds.TRIGGER_TIME,
            CapabilityIds.TRIGGER_TIME_WINDOW,
            CapabilityIds.TRIGGER_SOLAR,
            CapabilityIds.TRIGGER_IMMEDIATE,
            CapabilityIds.TRIGGER_BOOT,
            // Phones without NFC are told so in the tag writer.
            CapabilityIds.TRIGGER_NFC_TAG,
            -> true

            CapabilityIds.TRIGGER_NOTIFICATION -> capabilities.hasNotificationListenerAccess
            CapabilityIds.TRIGGER_PHONE_SMS -> capabilities.hasReceiveSms
            // Call state (ringing / off-hook / idle) is READ_PHONE_STATE.
            // The caller number on that callback is blank without READ_CALL_LOG.
            CapabilityIds.TRIGGER_PHONE_CALL -> capabilities.hasReadPhoneState
            CapabilityIds.TRIGGER_PHONE_CALLER -> capabilities.hasReadCallLog

            CapabilityIds.TRIGGER_CONNECTIVITY_WIFI,
            CapabilityIds.TRIGGER_CONNECTIVITY_WIFI_IDENTITY,
            CapabilityIds.TRIGGER_WIFI_CONNECTED,
            -> capabilities.hasWifi
            CapabilityIds.TRIGGER_CONNECTIVITY_BT,
            CapabilityIds.TRIGGER_BT_DEVICE,
            -> capabilities.hasBluetooth
            CapabilityIds.TRIGGER_CONNECTIVITY_POWER -> true
            CapabilityIds.TRIGGER_CONNECTIVITY_AIRPLANE -> true
            CapabilityIds.TRIGGER_BATTERY_LEVEL -> true
            CapabilityIds.TRIGGER_SCREEN_STATE -> true
            // DeviceStateMonitor watches all keys locally — no permission needed.
            CapabilityIds.TRIGGER_DEVICE_STATE -> true
            CapabilityIds.TRIGGER_ALARM_DISMISSED -> true
            CapabilityIds.TRIGGER_TORCH_STATE -> capabilities.hasFlashlight
            CapabilityIds.TRIGGER_APP_OPENED -> capabilities.hasUsageAccess
            CapabilityIds.TRIGGER_APP_CLOSED -> capabilities.hasUsageAccess
            CapabilityIds.TRIGGER_GEOFENCE -> capabilities.hasLocation && capabilities.hasLocationPermission
            CapabilityIds.TRIGGER_GEOFENCE_BACKGROUND ->
                capabilities.androidVersion < 29 || capabilities.hasBackgroundLocationPermission
            CapabilityIds.TRIGGER_MANUAL -> true
            CapabilityIds.TRIGGER_CALENDAR_EVENT -> capabilities.hasReadCalendar
            CapabilityIds.TRIGGER_SCREENSHOT -> capabilities.hasMediaImages
            CapabilityIds.TRIGGER_MEDIA_PLAYBACK,
            CapabilityIds.TRIGGER_MEDIA_TRACK,
            -> capabilities.hasNotificationListenerAccess
            // All three ride the same local monitors/receivers — no permission.
            CapabilityIds.TRIGGER_HEADPHONES,
            CapabilityIds.TRIGGER_APP_INSTALLED,
            CapabilityIds.TRIGGER_INTENT,
            -> true
            CapabilityIds.TRIGGER_FAILED_LOGIN -> capabilities.hasActiveDeviceAdmin

            // State readers
            CapabilityIds.STATE_READER_BUILTIN -> true
            CapabilityIds.STATE_READER_SETTING,
            CapabilityIds.STATE_READER_SYSTEM_PROPERTY,
            CapabilityIds.STATE_READER_SYSFS,
            CapabilityIds.STATE_READER_DUMPSYS_FIELD,
            -> capabilities.shizukuStatus == ShizukuCapabilityStatus.AUTHORIZED

            CapabilityIds.STATE_FOREGROUND_APP -> capabilities.hasUsageAccess
            CapabilityIds.STATE_LOCATION -> capabilities.hasLocation && capabilities.hasLocationPermission
            CapabilityIds.TRIGGER_SOLAR_LOCATION ->
                capabilities.hasLocation &&
                    (capabilities.hasLocationPermission || capabilities.hasCoarseLocationPermission)

            // Actions
            CapabilityIds.ACTION_SET_WIFI -> capabilities.hasWifi
            CapabilityIds.ACTION_SET_BLUETOOTH -> capabilities.hasBluetooth
            CapabilityIds.ACTION_CONNECT_BLUETOOTH_DEVICE ->
                capabilities.hasBluetooth && capabilities.hasBluetoothConnect
            // Disconnect/forget rely on shell-only hidden APIs.
            CapabilityIds.ACTION_DISCONNECT_BLUETOOTH_DEVICE -> capabilities.hasBluetooth
            CapabilityIds.ACTION_FORGET_BLUETOOTH_DEVICE -> capabilities.hasBluetooth
            CapabilityIds.ACTION_SET_DND -> capabilities.hasNotificationPolicyAccess
            CapabilityIds.ACTION_SET_RINGER -> true
            CapabilityIds.ACTION_LAUNCH_APP -> true
            CapabilityIds.ACTION_OPEN_URL -> true
            CapabilityIds.ACTION_SHOW_NOTIFICATION -> capabilities.hasPostNotifications
            CapabilityIds.ACTION_SET_VOLUME -> true
            CapabilityIds.ACTION_SET_FLASHLIGHT -> capabilities.hasFlashlight
            CapabilityIds.ACTION_SET_DARK_MODE,
            CapabilityIds.ACTION_SET_EXTRA_DIM,
            CapabilityIds.ACTION_SET_MOBILE_DATA,
            CapabilityIds.ACTION_WRITE_SETTING,
            -> capabilities.shizukuStatus == ShizukuCapabilityStatus.AUTHORIZED

            CapabilityIds.ACTION_SET_BRIGHTNESS -> capabilities.hasWriteSettings
            CapabilityIds.ACTION_SET_AUTO_BRIGHTNESS -> capabilities.hasWriteSettings
            CapabilityIds.ACTION_SET_SCREEN_TIMEOUT -> capabilities.hasWriteSettings
            CapabilityIds.ACTION_SET_AUTO_ROTATE,
            CapabilityIds.ACTION_SET_REFRESH_RATE,
            CapabilityIds.ACTION_SET_SCREEN_ROTATION,
            -> capabilities.hasWriteSettings
            CapabilityIds.ACTION_SET_AOD -> capabilities.hasWriteSettings
            CapabilityIds.ACTION_OPEN_SETTINGS_SCREEN -> true
            CapabilityIds.ACTION_VIBRATE -> capabilities.hasVibrator
            CapabilityIds.ACTION_SET_GLYPH -> capabilities.hasGlyphLightStripe
            CapabilityIds.ACTION_SET_GLYPH_MATRIX -> capabilities.hasGlyphMatrix
            // Animate/progress degrade to the matrix on stripe-less hardware —
            // the executor accepts either glyph surface.
            CapabilityIds.ACTION_GLYPH_ANIMATE -> capabilities.hasGlyphLightStripe || capabilities.hasGlyphMatrix
            CapabilityIds.ACTION_GLYPH_PROGRESS -> capabilities.hasGlyphLightStripe || capabilities.hasGlyphMatrix
            CapabilityIds.ACTION_GLYPH_TEXT -> capabilities.hasGlyphMatrix
            CapabilityIds.ACTION_GLYPH_SCROLLING_TEXT -> capabilities.hasGlyphMatrix
            CapabilityIds.ACTION_GLYPH_PRESET -> capabilities.hasGlyphLightStripe || capabilities.hasGlyphMatrix
            CapabilityIds.ACTION_GLYPH_TURNOFF -> capabilities.hasGlyphLightStripe || capabilities.hasGlyphMatrix
            CapabilityIds.ACTION_SET_GLYPH_INTERFACE -> capabilities.hasGlyphLightStripe || capabilities.hasGlyphMatrix
            CapabilityIds.ACTION_GLYPH_ICON,
            CapabilityIds.ACTION_GLYPH_NUMBER,
            CapabilityIds.ACTION_GLYPH_COUNTDOWN,
            CapabilityIds.ACTION_GLYPH_MUSIC,
            -> capabilities.hasGlyphMatrix
            CapabilityIds.ACTION_COPY_TEXT -> true
            CapabilityIds.ACTION_SET_VARIABLE -> true
            CapabilityIds.ACTION_WITH_POLICY -> true
            CapabilityIds.ACTION_WAIT -> true
            CapabilityIds.ACTION_SET_BATTERY_SAVER,
            CapabilityIds.ACTION_SET_AIRPLANE_MODE,
            CapabilityIds.ACTION_SET_DATA_SAVER,
            CapabilityIds.ACTION_SET_HOTSPOT,
            CapabilityIds.ACTION_SET_NFC,
            CapabilityIds.ACTION_SET_AUTO_SYNC,
            CapabilityIds.ACTION_SET_NOTHING_FEATURE,
            -> capabilities.shizukuStatus == ShizukuCapabilityStatus.AUTHORIZED
            CapabilityIds.ACTION_SET_LOCATION_MODE -> capabilities.shizukuStatus == ShizukuCapabilityStatus.AUTHORIZED
            CapabilityIds.ACTION_SET_STAY_AWAKE -> capabilities.shizukuStatus == ShizukuCapabilityStatus.AUTHORIZED
            CapabilityIds.ACTION_SET_NIGHT_LIGHT,
            CapabilityIds.ACTION_SET_COLOR_INVERSION,
            CapabilityIds.ACTION_SET_DALTONIZER,
            CapabilityIds.ACTION_SET_SENSOR_PRIVACY,
            CapabilityIds.ACTION_SET_ONE_HANDED_MODE,
            -> capabilities.shizukuStatus == ShizukuCapabilityStatus.AUTHORIZED
            CapabilityIds.ACTION_SET_FONT_SCALE -> capabilities.hasWriteSettings
            // AlarmClock intents — SET_ALARM is an install-grant permission.
            CapabilityIds.ACTION_SET_ALARM,
            CapabilityIds.ACTION_SET_TIMER,
            CapabilityIds.ACTION_OPEN_CLOCK,
            -> true
            CapabilityIds.ACTION_MEDIA_CONTROL -> true
            CapabilityIds.ACTION_SEND_SMS -> capabilities.hasSendSms
            CapabilityIds.ACTION_TAKE_SCREENSHOT -> capabilities.shizukuStatus == ShizukuCapabilityStatus.AUTHORIZED
            CapabilityIds.ACTION_LOCK_SCREEN -> capabilities.hasActiveDeviceAdmin
            CapabilityIds.ACTION_CLEAR_NOTIFICATIONS -> capabilities.hasNotificationListenerAccess
            CapabilityIds.ACTION_SET_WALLPAPER -> true
            CapabilityIds.ACTION_SET_ULTRA_DIM -> capabilities.hasOverlayPermission
            CapabilityIds.ACTION_HTTP_REQUEST,
            CapabilityIds.ACTION_SHOW_TOAST,
            CapabilityIds.ACTION_SPEAK_TEXT,
            CapabilityIds.ACTION_RUN_MODE,
            CapabilityIds.ACTION_SET_MODE_ENABLED,
            CapabilityIds.ACTION_SPEAKERPHONE,
            CapabilityIds.ACTION_SEND_BROADCAST,
            -> true
            CapabilityIds.ACTION_SHELL_COMMAND,
            CapabilityIds.ACTION_REJECT_CALL,
            CapabilityIds.ACTION_FORCE_STOP_APP,
            CapabilityIds.ACTION_EXPAND_STATUS_BAR,
            -> capabilities.shizukuStatus == ShizukuCapabilityStatus.AUTHORIZED

            // Shizuku
            CapabilityIds.SHIZUKU_REQUIRED -> capabilities.shizukuStatus == ShizukuCapabilityStatus.AUTHORIZED

            else -> false
        }

    private fun str(res: Int, fallback: String): String = context?.getString(res) ?: fallback

    private fun reasonFor(capability: String): String =
        when (capability) {
            CapabilityIds.SHIZUKU_REQUIRED,
            CapabilityIds.ACTION_SET_DARK_MODE,
            CapabilityIds.ACTION_SET_EXTRA_DIM,
            CapabilityIds.ACTION_SET_MOBILE_DATA,
            CapabilityIds.ACTION_SET_LOCATION_MODE,
            CapabilityIds.ACTION_WRITE_SETTING,
            CapabilityIds.ACTION_SET_BATTERY_SAVER,
            CapabilityIds.ACTION_SET_AIRPLANE_MODE,
            CapabilityIds.ACTION_SET_DATA_SAVER,
            CapabilityIds.ACTION_SET_HOTSPOT,
            CapabilityIds.ACTION_SET_NFC,
            CapabilityIds.ACTION_SET_AUTO_SYNC,
            CapabilityIds.ACTION_SET_STAY_AWAKE,
            CapabilityIds.ACTION_SET_NIGHT_LIGHT,
            CapabilityIds.ACTION_SET_COLOR_INVERSION,
            CapabilityIds.ACTION_SET_DALTONIZER,
            CapabilityIds.ACTION_SET_SENSOR_PRIVACY,
            CapabilityIds.ACTION_SET_ONE_HANDED_MODE,
            CapabilityIds.ACTION_SET_NOTHING_FEATURE,
            -> str(StringsR.string.cap_needs_shizuku, "Needs Shizuku — a free companion app that grants extra permissions")

            CapabilityIds.ACTION_SET_DND -> str(StringsR.string.cap_dnd_access, "Notification policy access required")
            CapabilityIds.ACTION_SET_BRIGHTNESS,
            CapabilityIds.ACTION_SET_AUTO_BRIGHTNESS,
            CapabilityIds.ACTION_SET_SCREEN_TIMEOUT,
            CapabilityIds.ACTION_SET_AUTO_ROTATE,
            CapabilityIds.ACTION_SET_REFRESH_RATE,
            CapabilityIds.ACTION_SET_SCREEN_ROTATION,
            CapabilityIds.ACTION_SET_AOD,
            CapabilityIds.ACTION_SET_FONT_SCALE,
            -> str(StringsR.string.cap_write_settings, "'Modify system settings' permission required")

            CapabilityIds.ACTION_SET_GLYPH -> str(StringsR.string.cap_no_glyph_stripe, "No Glyph light stripe on this device")
            CapabilityIds.ACTION_SET_GLYPH_MATRIX -> str(StringsR.string.cap_no_glyph_matrix, "No Glyph Matrix on this device")
            CapabilityIds.ACTION_GLYPH_ANIMATE -> str(StringsR.string.cap_no_glyph, "No Glyph hardware on this device")
            CapabilityIds.ACTION_GLYPH_PROGRESS -> str(StringsR.string.cap_no_glyph, "No Glyph hardware on this device")
            CapabilityIds.ACTION_GLYPH_TEXT -> str(StringsR.string.cap_no_glyph_matrix, "No Glyph Matrix on this device")
            CapabilityIds.ACTION_GLYPH_SCROLLING_TEXT -> str(StringsR.string.cap_no_glyph_matrix, "No Glyph Matrix on this device")
            CapabilityIds.ACTION_GLYPH_PRESET -> str(StringsR.string.cap_no_glyph, "No Glyph hardware on this device")
            CapabilityIds.ACTION_GLYPH_TURNOFF -> str(StringsR.string.cap_no_glyph, "No Glyph hardware on this device")
            CapabilityIds.ACTION_SET_GLYPH_INTERFACE -> str(StringsR.string.cap_no_glyph, "No Glyph hardware on this device")
            CapabilityIds.ACTION_GLYPH_ICON,
            CapabilityIds.ACTION_GLYPH_NUMBER,
            CapabilityIds.ACTION_GLYPH_COUNTDOWN,
            CapabilityIds.ACTION_GLYPH_MUSIC,
            -> str(StringsR.string.cap_no_glyph_matrix, "No Glyph Matrix on this device")
            CapabilityIds.TRIGGER_NOTIFICATION -> str(StringsR.string.cap_notif_access_incoming, "Notification access required — the app can't see incoming notifications")
            CapabilityIds.TRIGGER_APP_OPENED -> str(StringsR.string.cap_usage_access_app, "Usage access required — the app can't see which app is open")
            CapabilityIds.TRIGGER_APP_CLOSED -> str(StringsR.string.cap_usage_access_app, "Usage access required — the app can't see which app is open")
            CapabilityIds.TRIGGER_GEOFENCE -> str(StringsR.string.cap_location, "Location permission required")
            CapabilityIds.TRIGGER_GEOFENCE_BACKGROUND -> str(StringsR.string.cap_bg_location, "Background location required so geofences work while the app is closed")
            CapabilityIds.STATE_FOREGROUND_APP -> str(StringsR.string.cap_usage_access_app, "Usage access required — the app can't see which app is open")
            CapabilityIds.STATE_LOCATION -> str(StringsR.string.cap_location, "Location permission required")
            CapabilityIds.TRIGGER_SOLAR_LOCATION -> str(StringsR.string.cap_coarse_location, "Approximate location permission required")
            CapabilityIds.TRIGGER_PHONE_SMS -> str(StringsR.string.cap_receive_sms, "Receive SMS permission required")
            CapabilityIds.TRIGGER_PHONE_CALL -> str(StringsR.string.cap_phone_state, "Phone state permission required")
            CapabilityIds.TRIGGER_PHONE_CALLER -> str(StringsR.string.cap_call_log, "Call log permission required to match a caller number")
            CapabilityIds.TRIGGER_CALENDAR_EVENT -> str(StringsR.string.cap_calendar, "Calendar permission required")
            CapabilityIds.TRIGGER_SCREENSHOT -> str(StringsR.string.cap_photos, "Photos permission required — the app can't see new screenshots")
            CapabilityIds.TRIGGER_MEDIA_PLAYBACK,
            CapabilityIds.TRIGGER_MEDIA_TRACK,
            -> str(StringsR.string.cap_notif_access_media, "Notification access required — the app can't see media sessions")
            CapabilityIds.TRIGGER_FAILED_LOGIN -> str(StringsR.string.cap_device_admin, "Device admin required — enable it in Settings")
            CapabilityIds.ACTION_SEND_SMS -> str(StringsR.string.cap_send_sms, "Send SMS permission required")
            CapabilityIds.ACTION_CLEAR_NOTIFICATIONS -> str(StringsR.string.cap_notif_access, "Notification access required")
            CapabilityIds.ACTION_SET_ULTRA_DIM -> str(StringsR.string.cap_overlay, "'Display over other apps' permission required")
            CapabilityIds.ACTION_SET_WALLPAPER -> str(StringsR.string.cap_wallpaper, "Wallpaper permission required")
            CapabilityIds.ACTION_TAKE_SCREENSHOT -> str(StringsR.string.cap_needs_shizuku, "Needs Shizuku — a free companion app that grants extra permissions")
            CapabilityIds.ACTION_LOCK_SCREEN -> str(StringsR.string.cap_needs_shizuku, "Needs Shizuku — a free companion app that grants extra permissions")
            CapabilityIds.ACTION_SET_WIFI -> str(StringsR.string.cap_no_wifi, "This device has no Wi-Fi hardware")
            CapabilityIds.ACTION_SET_BLUETOOTH -> str(StringsR.string.cap_no_bt, "This device has no Bluetooth hardware")
            CapabilityIds.ACTION_CONNECT_BLUETOOTH_DEVICE ->
                if (!capabilities.hasBluetooth) {
                    str(StringsR.string.cap_no_bt, "This device has no Bluetooth hardware")
                } else {
                    str(StringsR.string.cap_bt_permission, "Bluetooth permission required — the app can't page paired devices")
                }
            CapabilityIds.ACTION_DISCONNECT_BLUETOOTH_DEVICE ->
                if (!capabilities.hasBluetooth) {
                    str(StringsR.string.cap_no_bt, "This device has no Bluetooth hardware")
                } else {
                    str(StringsR.string.cap_bt_disconnect_shizuku, "Needs Shizuku — Android gives normal apps no way to disconnect devices")
                }
            CapabilityIds.ACTION_FORGET_BLUETOOTH_DEVICE ->
                if (!capabilities.hasBluetooth) {
                    str(StringsR.string.cap_no_bt, "This device has no Bluetooth hardware")
                } else {
                    str(StringsR.string.cap_bt_forget_shizuku, "Needs Shizuku — forgetting a device is a system-only operation")
                }
            CapabilityIds.ACTION_SET_FLASHLIGHT -> str(StringsR.string.cap_no_flashlight, "This device has no flashlight")
            CapabilityIds.ACTION_VIBRATE -> str(StringsR.string.cap_no_vibrator, "This device has no vibrator")
            CapabilityIds.ACTION_SHELL_COMMAND -> str(StringsR.string.cap_shell_shizuku, "Needs Shizuku — the command runs inside its shell")
            CapabilityIds.ACTION_REJECT_CALL -> str(StringsR.string.cap_reject_call_shizuku, "Needs Shizuku — ending calls is a system-only operation")
            CapabilityIds.ACTION_FORCE_STOP_APP -> str(StringsR.string.cap_force_stop_shizuku, "Needs Shizuku — force-stopping apps is a system-only operation")
            CapabilityIds.ACTION_EXPAND_STATUS_BAR -> str(StringsR.string.cap_expand_bar_shizuku, "Needs Shizuku — expanding the shade is a system-only operation")
            else -> context?.getString(StringsR.string.cap_unknown, capability) ?: "Capability not available: $capability"
        }
}
