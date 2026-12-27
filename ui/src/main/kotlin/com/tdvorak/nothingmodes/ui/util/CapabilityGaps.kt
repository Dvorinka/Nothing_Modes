package com.tdvorak.nothingmodes.ui.util

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PhonelinkSetup
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.ui.graphics.vector.ImageVector
import com.tdvorak.nothingmodes.capabilities.DeviceCapabilities
import com.tdvorak.nothingmodes.ui.components.PermissionDisclosure
import com.tdvorak.nothingmodes.ui.components.SpecialAccess
import com.tdvorak.nothingmodes.ui.components.permissionDisclosure
import com.tdvorak.nothingmodes.ui.components.specialAccessDisclosure
import com.tdvorak.nothingmodes.ui.util.openAppPermissionPage
import com.tdvorak.nothingmodes.capabilities.ShizukuCapabilityStatus
import com.tdvorak.nothingmodes.engine.model.CapabilityIds
import com.tdvorak.nothingmodes.strings.AppLinks
import com.tdvorak.nothingmodes.strings.R as StringsR

/** A missing capability with a human label, an icon, and a fix action.
 *  [fixLabel] is null when nothing on this device can fix the gap — the
 *  dialog then shows no dead-end button. */
data class CapabilityGap(
    val reason: String,
    val fixLabel: String?,
    val icon: ImageVector,
    val onFix: () -> Unit,
    val disclosure: PermissionDisclosure? = null,
)

/** Build a list of fixable gaps from the missing capability IDs. */
fun capabilityGaps(
    context: Context,
    missing: Map<String, String>,
    caps: DeviceCapabilities,
): List<CapabilityGap> =
    missing
        .map { (id, reason) ->
            CapabilityGap(
                reason = reason,
                fixLabel = fixLabelFor(context, id, caps),
                icon = iconFor(id),
                onFix = { openFixFor(context, id, caps) },
                disclosure = disclosureFor(context, id),
            )
        }.distinctBy { it.reason }

private fun iconFor(id: String): ImageVector =
    when (id) {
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
        CapabilityIds.ACTION_SET_NOTHING_FEATURE,
        CapabilityIds.ACTION_TAKE_SCREENSHOT,
        CapabilityIds.STATE_READER_SETTING,
        CapabilityIds.STATE_READER_SYSTEM_PROPERTY,
        CapabilityIds.STATE_READER_SYSFS,
        CapabilityIds.STATE_READER_DUMPSYS_FIELD,
        -> Icons.Outlined.Terminal

        CapabilityIds.ACTION_SET_DND -> Icons.Outlined.DoNotDisturbOn
        CapabilityIds.ACTION_SET_BRIGHTNESS,
        CapabilityIds.ACTION_SET_AUTO_BRIGHTNESS,
        CapabilityIds.ACTION_SET_SCREEN_TIMEOUT,
        CapabilityIds.ACTION_SET_AUTO_ROTATE,
        CapabilityIds.ACTION_SET_REFRESH_RATE,
        CapabilityIds.ACTION_SET_SCREEN_ROTATION,
        CapabilityIds.ACTION_SET_AOD,
        -> Icons.Outlined.PhonelinkSetup

        CapabilityIds.TRIGGER_NOTIFICATION,
        CapabilityIds.ACTION_CLEAR_NOTIFICATIONS,
        CapabilityIds.TRIGGER_MEDIA_PLAYBACK,
        -> Icons.Outlined.Notifications

        CapabilityIds.TRIGGER_APP_OPENED,
        CapabilityIds.STATE_FOREGROUND_APP,
        -> Icons.Outlined.QueryStats

        CapabilityIds.TRIGGER_PHONE_SMS,
        CapabilityIds.ACTION_SEND_SMS,
        -> Icons.Outlined.Sms

        CapabilityIds.TRIGGER_PHONE_CALL,
        CapabilityIds.TRIGGER_PHONE_CALLER,
        -> Icons.Outlined.Call
        CapabilityIds.TRIGGER_GEOFENCE,
        CapabilityIds.TRIGGER_GEOFENCE_BACKGROUND,
        CapabilityIds.STATE_LOCATION,
        CapabilityIds.TRIGGER_SOLAR_LOCATION,
        -> Icons.Outlined.Place

        CapabilityIds.TRIGGER_CALENDAR_EVENT -> Icons.Outlined.CalendarMonth
        CapabilityIds.ACTION_LOCK_SCREEN -> Icons.Outlined.Lock
        CapabilityIds.ACTION_SET_ULTRA_DIM -> Icons.Outlined.PhonelinkSetup
        CapabilityIds.ACTION_SET_WIFI -> Icons.Outlined.Wifi
        CapabilityIds.ACTION_SET_BLUETOOTH,
        CapabilityIds.ACTION_CONNECT_BLUETOOTH_DEVICE,
        -> Icons.Outlined.Bluetooth
        CapabilityIds.ACTION_SET_FLASHLIGHT -> Icons.Outlined.FlashlightOn
        CapabilityIds.ACTION_VIBRATE -> Icons.Outlined.Vibration

        in
        setOf(
            CapabilityIds.ACTION_SET_GLYPH,
            CapabilityIds.ACTION_SET_GLYPH_MATRIX,
            CapabilityIds.ACTION_GLYPH_ANIMATE,
            CapabilityIds.ACTION_GLYPH_PROGRESS,
            CapabilityIds.ACTION_GLYPH_TEXT,
            CapabilityIds.ACTION_GLYPH_SCROLLING_TEXT,
            CapabilityIds.ACTION_GLYPH_PRESET,
            CapabilityIds.ACTION_GLYPH_TURNOFF,
            CapabilityIds.ACTION_GLYPH_ICON,
            CapabilityIds.ACTION_GLYPH_NUMBER,
            CapabilityIds.ACTION_GLYPH_COUNTDOWN,
            CapabilityIds.ACTION_GLYPH_MUSIC,
        ),
        -> Icons.Outlined.Lightbulb

        else -> Icons.Outlined.Settings
    }

private fun fixLabelFor(
    context: Context,
    id: String,
    caps: DeviceCapabilities,
): String? =
    when (id) {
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
        CapabilityIds.ACTION_SET_NOTHING_FEATURE,
        CapabilityIds.ACTION_TAKE_SCREENSHOT,
        CapabilityIds.STATE_READER_SETTING,
        CapabilityIds.STATE_READER_SYSTEM_PROPERTY,
        CapabilityIds.STATE_READER_SYSFS,
        CapabilityIds.STATE_READER_DUMPSYS_FIELD,
        -> shizukuFixLabel(context, caps)

        CapabilityIds.ACTION_SET_DND -> context.getString(StringsR.string.perm_health_dnd_fix)
        CapabilityIds.ACTION_SET_BRIGHTNESS,
        CapabilityIds.ACTION_SET_AUTO_BRIGHTNESS,
        CapabilityIds.ACTION_SET_SCREEN_TIMEOUT,
        CapabilityIds.ACTION_SET_AUTO_ROTATE,
        CapabilityIds.ACTION_SET_REFRESH_RATE,
        CapabilityIds.ACTION_SET_SCREEN_ROTATION,
        CapabilityIds.ACTION_SET_AOD,
        -> context.getString(StringsR.string.perm_health_write_settings_fix)

        CapabilityIds.TRIGGER_NOTIFICATION,
        CapabilityIds.ACTION_CLEAR_NOTIFICATIONS,
        CapabilityIds.TRIGGER_MEDIA_PLAYBACK,
        -> context.getString(StringsR.string.perm_health_notif_listener_fix)

        CapabilityIds.TRIGGER_APP_OPENED,
        CapabilityIds.STATE_FOREGROUND_APP,
        -> context.getString(StringsR.string.perm_health_usage_fix)

        CapabilityIds.TRIGGER_PHONE_SMS -> context.getString(StringsR.string.gap_allow_receive_sms)
        CapabilityIds.ACTION_SEND_SMS -> context.getString(StringsR.string.gap_allow_send_sms)
        CapabilityIds.TRIGGER_PHONE_CALL -> context.getString(StringsR.string.gap_allow_phone_state)
        CapabilityIds.TRIGGER_PHONE_CALLER -> context.getString(StringsR.string.gap_allow_call_log)
        CapabilityIds.TRIGGER_GEOFENCE,
        CapabilityIds.STATE_LOCATION,
        -> context.getString(StringsR.string.gap_allow_precise_location)
        CapabilityIds.TRIGGER_GEOFENCE_BACKGROUND -> context.getString(StringsR.string.gap_allow_bg_location)
        CapabilityIds.TRIGGER_SOLAR_LOCATION -> context.getString(StringsR.string.gap_allow_coarse_location)

        CapabilityIds.TRIGGER_CALENDAR_EVENT -> context.getString(StringsR.string.gap_allow_calendar)
        CapabilityIds.ACTION_LOCK_SCREEN -> context.getString(StringsR.string.gap_enable_device_admin)
        CapabilityIds.ACTION_SET_ULTRA_DIM -> context.getString(StringsR.string.perm_health_overlay_fix)
        // Missing hardware can't be fixed in settings — no button.
        CapabilityIds.ACTION_SET_WIFI -> null
        CapabilityIds.ACTION_SET_BLUETOOTH -> null
        CapabilityIds.ACTION_SET_FLASHLIGHT -> null
        CapabilityIds.ACTION_VIBRATE -> null

        in
        setOf(
            CapabilityIds.ACTION_SET_GLYPH,
            CapabilityIds.ACTION_SET_GLYPH_MATRIX,
            CapabilityIds.ACTION_GLYPH_ANIMATE,
            CapabilityIds.ACTION_GLYPH_PROGRESS,
            CapabilityIds.ACTION_GLYPH_TEXT,
            CapabilityIds.ACTION_GLYPH_SCROLLING_TEXT,
            CapabilityIds.ACTION_GLYPH_PRESET,
            CapabilityIds.ACTION_GLYPH_TURNOFF,
            CapabilityIds.ACTION_GLYPH_ICON,
            CapabilityIds.ACTION_GLYPH_NUMBER,
            CapabilityIds.ACTION_GLYPH_COUNTDOWN,
            CapabilityIds.ACTION_GLYPH_MUSIC,
        ),
        -> null

        else -> context.getString(StringsR.string.action_open_settings)
    }

private fun shizukuFixLabel(
    context: Context,
    caps: DeviceCapabilities,
): String =
    context.getString(
        when (caps.shizukuStatus) {
            ShizukuCapabilityStatus.NOT_INSTALLED -> StringsR.string.gap_install_shizuku
            ShizukuCapabilityStatus.INSTALLED_NOT_RUNNING -> StringsR.string.gap_start_shizuku
            ShizukuCapabilityStatus.RUNNING_NOT_AUTHORIZED -> StringsR.string.gap_authorize_shizuku
            ShizukuCapabilityStatus.AUTHORIZED -> StringsR.string.gap_shizuku_authorized
            ShizukuCapabilityStatus.NOT_CHECKED,
            ShizukuCapabilityStatus.UNSUPPORTED,
            -> StringsR.string.gap_check_shizuku
        },
    )

private fun disclosureFor(
    context: Context,
    id: String,
): PermissionDisclosure? =
    when (id) {
        CapabilityIds.ACTION_SET_DND -> specialAccessDisclosure(SpecialAccess.NOTIFICATION_POLICY, context)
        CapabilityIds.ACTION_SET_BRIGHTNESS,
        CapabilityIds.ACTION_SET_AUTO_BRIGHTNESS,
        CapabilityIds.ACTION_SET_SCREEN_TIMEOUT,
        CapabilityIds.ACTION_SET_AUTO_ROTATE,
        CapabilityIds.ACTION_SET_REFRESH_RATE,
        CapabilityIds.ACTION_SET_SCREEN_ROTATION,
        CapabilityIds.ACTION_SET_AOD,
        -> specialAccessDisclosure(SpecialAccess.WRITE_SETTINGS, context)
        CapabilityIds.TRIGGER_NOTIFICATION,
        CapabilityIds.ACTION_CLEAR_NOTIFICATIONS,
        CapabilityIds.TRIGGER_MEDIA_PLAYBACK,
        CapabilityIds.TRIGGER_MEDIA_TRACK,
        -> specialAccessDisclosure(SpecialAccess.NOTIFICATION_LISTENER, context)
        CapabilityIds.TRIGGER_APP_OPENED,
        CapabilityIds.STATE_FOREGROUND_APP,
        -> specialAccessDisclosure(SpecialAccess.USAGE_ACCESS, context)
        CapabilityIds.ACTION_SET_ULTRA_DIM -> specialAccessDisclosure(SpecialAccess.OVERLAY, context)
        CapabilityIds.TRIGGER_PHONE_SMS -> permissionDisclosure(Manifest.permission.RECEIVE_SMS, context)
        CapabilityIds.ACTION_SEND_SMS -> permissionDisclosure(Manifest.permission.SEND_SMS, context)
        CapabilityIds.TRIGGER_PHONE_CALL -> permissionDisclosure(Manifest.permission.READ_PHONE_STATE, context)
        CapabilityIds.TRIGGER_PHONE_CALLER -> permissionDisclosure(Manifest.permission.READ_CALL_LOG, context)
        CapabilityIds.TRIGGER_GEOFENCE,
        CapabilityIds.STATE_LOCATION,
        -> permissionDisclosure(Manifest.permission.ACCESS_FINE_LOCATION, context)
        CapabilityIds.TRIGGER_GEOFENCE_BACKGROUND -> permissionDisclosure(Manifest.permission.ACCESS_BACKGROUND_LOCATION, context)
        CapabilityIds.TRIGGER_SOLAR_LOCATION -> permissionDisclosure(Manifest.permission.ACCESS_COARSE_LOCATION, context)
        CapabilityIds.TRIGGER_CALENDAR_EVENT -> permissionDisclosure(Manifest.permission.READ_CALENDAR, context)
        else -> null
    }

private fun openFixFor(
    context: Context,
    id: String,
    caps: DeviceCapabilities,
) {
    when (id) {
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
        CapabilityIds.ACTION_SET_NOTHING_FEATURE,
        CapabilityIds.ACTION_TAKE_SCREENSHOT,
        CapabilityIds.STATE_READER_SETTING,
        CapabilityIds.STATE_READER_SYSTEM_PROPERTY,
        CapabilityIds.STATE_READER_SYSFS,
        CapabilityIds.STATE_READER_DUMPSYS_FIELD,
        -> runCatching { context.startActivity(shizukuFixIntent(context, caps)) }

        CapabilityIds.ACTION_SET_DND ->
            runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)) }
        CapabilityIds.ACTION_SET_BRIGHTNESS,
        CapabilityIds.ACTION_SET_AUTO_BRIGHTNESS,
        CapabilityIds.ACTION_SET_SCREEN_TIMEOUT,
        CapabilityIds.ACTION_SET_AUTO_ROTATE,
        CapabilityIds.ACTION_SET_REFRESH_RATE,
        CapabilityIds.ACTION_SET_SCREEN_ROTATION,
        CapabilityIds.ACTION_SET_AOD,
        ->
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                        data = Uri.parse("package:${context.packageName}")
                    },
                )
            }

        CapabilityIds.TRIGGER_NOTIFICATION,
        CapabilityIds.ACTION_CLEAR_NOTIFICATIONS,
        CapabilityIds.TRIGGER_MEDIA_PLAYBACK,
        CapabilityIds.TRIGGER_MEDIA_TRACK,
        -> runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }

        CapabilityIds.TRIGGER_APP_OPENED,
        CapabilityIds.STATE_FOREGROUND_APP,
        -> runCatching { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }

        CapabilityIds.TRIGGER_PHONE_SMS ->
            openAppPermissionPage(context, android.Manifest.permission.RECEIVE_SMS)
        CapabilityIds.ACTION_SEND_SMS ->
            openAppPermissionPage(context, android.Manifest.permission.SEND_SMS)
        CapabilityIds.TRIGGER_PHONE_CALL ->
            openAppPermissionPage(context, android.Manifest.permission.READ_PHONE_STATE)
        CapabilityIds.TRIGGER_PHONE_CALLER ->
            openAppPermissionPage(context, android.Manifest.permission.READ_CALL_LOG)

        CapabilityIds.TRIGGER_GEOFENCE,
        CapabilityIds.STATE_LOCATION,
        ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                openAppPermissionPage(context, android.Manifest.permission.ACCESS_FINE_LOCATION)
            } else {
                runCatching { context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) }
            }

        CapabilityIds.TRIGGER_GEOFENCE_BACKGROUND ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                openAppPermissionPage(context, android.Manifest.permission.ACCESS_BACKGROUND_LOCATION)
            } else {
                openAppPermissionPage(context, android.Manifest.permission.ACCESS_FINE_LOCATION)
            }

        CapabilityIds.TRIGGER_SOLAR_LOCATION ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                openAppPermissionPage(context, android.Manifest.permission.ACCESS_COARSE_LOCATION)
            } else {
                runCatching { context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) }
            }

        CapabilityIds.TRIGGER_CALENDAR_EVENT ->
            openAppPermissionPage(context, android.Manifest.permission.READ_CALENDAR)

        CapabilityIds.ACTION_LOCK_SCREEN ->
            runCatching { context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS)) }
        CapabilityIds.ACTION_SET_ULTRA_DIM ->
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).apply {
                        data = Uri.parse("package:${context.packageName}")
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    },
                )
            }
        CapabilityIds.ACTION_SET_WIFI ->
            runCatching { context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS)) }
        CapabilityIds.ACTION_SET_BLUETOOTH ->
            runCatching { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }
        else ->
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.parse("package:${context.packageName}")
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    },
                )
            }
    }
}

private fun shizukuFixIntent(
    context: Context,
    caps: DeviceCapabilities,
): Intent =
    when (caps.shizukuStatus) {
        ShizukuCapabilityStatus.NOT_INSTALLED ->
            runCatching {
                context.packageManager.getLaunchIntentForPackage(AppLinks.SHIZUKU_PACKAGE)
                    ?: Intent(Intent.ACTION_VIEW, Uri.parse(AppLinks.SHIZUKU_DOWNLOAD_URL))
            }.getOrDefault(Intent(Intent.ACTION_VIEW, Uri.parse(AppLinks.SHIZUKU_DOWNLOAD_URL)))

        ShizukuCapabilityStatus.INSTALLED_NOT_RUNNING,
        ShizukuCapabilityStatus.RUNNING_NOT_AUTHORIZED,
        ->
            context.packageManager.getLaunchIntentForPackage(AppLinks.SHIZUKU_PACKAGE)
                ?: Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:${AppLinks.SHIZUKU_PACKAGE}")
                }

        else ->
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${AppLinks.SHIZUKU_PACKAGE}")
            }
    }
