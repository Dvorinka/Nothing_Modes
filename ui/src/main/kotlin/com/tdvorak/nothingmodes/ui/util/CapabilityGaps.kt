package com.tdvorak.nothingmodes.ui.util

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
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
import com.tdvorak.nothingmodes.capabilities.CapabilityCatalog
import com.tdvorak.nothingmodes.capabilities.CapabilityFix
import com.tdvorak.nothingmodes.capabilities.DeviceCapabilities
import com.tdvorak.nothingmodes.capabilities.DeviceRequirement
import com.tdvorak.nothingmodes.capabilities.SdkCompat
import com.tdvorak.nothingmodes.capabilities.ShizukuCapabilityStatus
import com.tdvorak.nothingmodes.ui.components.PermissionDisclosure
import com.tdvorak.nothingmodes.ui.components.SpecialAccess
import com.tdvorak.nothingmodes.ui.components.permissionDisclosure
import com.tdvorak.nothingmodes.ui.components.specialAccessDisclosure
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
    missing.entries.distinctBy { it.value }.map { (id, reason) ->
        val rule = CapabilityCatalog.ruleFor(id)
        if (rule != null && rule.blockedOn(caps)) {
            CapabilityGap(reason, null, hardwareIcon(rule.device), onFix = {})
        } else {
            fixableGap(context, reason, rule?.fix, caps)
        }
    }

private fun hardwareIcon(device: DeviceRequirement?): ImageVector =
    when (device) {
        DeviceRequirement.WIFI -> Icons.Outlined.Wifi
        DeviceRequirement.BLUETOOTH -> Icons.Outlined.Bluetooth
        DeviceRequirement.FLASHLIGHT -> Icons.Outlined.FlashlightOn
        DeviceRequirement.VIBRATOR -> Icons.Outlined.Vibration
        DeviceRequirement.GLYPH, DeviceRequirement.GLYPH_STRIPE, DeviceRequirement.GLYPH_MATRIX -> Icons.Outlined.Lightbulb
        else -> Icons.Outlined.Settings
    }

private fun fixableGap(
    context: Context,
    reason: String,
    fix: CapabilityFix?,
    caps: DeviceCapabilities,
): CapabilityGap {
    fun permission(permission: String, label: Int, icon: ImageVector) =
        CapabilityGap(
            reason, context.getString(label), icon,
            onFix = { openAppPermissionPage(context, permission) },
            disclosure = permissionDisclosure(permission, context),
        )

    fun settings(
        action: String,
        label: Int,
        icon: ImageVector,
        access: SpecialAccess? = null,
        forPackage: Boolean = false,
    ) = CapabilityGap(
        reason, context.getString(label), icon,
        onFix = {
            val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (forPackage) intent.data = Uri.parse("package:${context.packageName}")
            openSystemSettings(context, intent)
        },
        disclosure = access?.let { specialAccessDisclosure(it, context) },
    )

    return when (fix) {
        CapabilityFix.SHIZUKU -> CapabilityGap(
            reason, shizukuFixLabel(context, caps), Icons.Outlined.Terminal,
            onFix = { runCatching { context.startActivity(shizukuFixIntent(context, caps)) } },
        )
        CapabilityFix.DND -> settings(
            Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS, StringsR.string.perm_health_dnd_fix,
            Icons.Outlined.DoNotDisturbOn, SpecialAccess.NOTIFICATION_POLICY,
        )
        CapabilityFix.WRITE_SETTINGS -> settings(
            Settings.ACTION_MANAGE_WRITE_SETTINGS, StringsR.string.perm_health_write_settings_fix,
            Icons.Outlined.PhonelinkSetup, SpecialAccess.WRITE_SETTINGS, forPackage = true,
        )
        CapabilityFix.NOTIFICATION_LISTENER -> settings(
            Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS, StringsR.string.perm_health_notif_listener_fix,
            Icons.Outlined.Notifications, SpecialAccess.NOTIFICATION_LISTENER,
        )
        CapabilityFix.USAGE_ACCESS -> settings(
            Settings.ACTION_USAGE_ACCESS_SETTINGS, StringsR.string.perm_health_usage_fix,
            Icons.Outlined.QueryStats, SpecialAccess.USAGE_ACCESS,
        )
        CapabilityFix.OVERLAY -> settings(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION, StringsR.string.perm_health_overlay_fix,
            Icons.Outlined.PhonelinkSetup, SpecialAccess.OVERLAY, forPackage = true,
        )
        CapabilityFix.DEVICE_ADMIN -> settings(
            Settings.ACTION_SECURITY_SETTINGS, StringsR.string.gap_enable_device_admin, Icons.Outlined.Lock,
        )
        CapabilityFix.RECEIVE_SMS -> permission(
            Manifest.permission.RECEIVE_SMS, StringsR.string.gap_allow_receive_sms, Icons.Outlined.Sms,
        )
        CapabilityFix.SEND_SMS -> permission(
            Manifest.permission.SEND_SMS, StringsR.string.gap_allow_send_sms, Icons.Outlined.Sms,
        )
        CapabilityFix.PHONE_STATE -> permission(
            Manifest.permission.READ_PHONE_STATE, StringsR.string.gap_allow_phone_state, Icons.Outlined.Call,
        )
        CapabilityFix.CALL_LOG -> permission(
            Manifest.permission.READ_CALL_LOG, StringsR.string.gap_allow_call_log, Icons.Outlined.Call,
        )
        CapabilityFix.PRECISE_LOCATION -> permission(
            Manifest.permission.ACCESS_FINE_LOCATION, StringsR.string.gap_allow_precise_location, Icons.Outlined.Place,
        )
        CapabilityFix.BACKGROUND_LOCATION -> permission(
            Manifest.permission.ACCESS_BACKGROUND_LOCATION, StringsR.string.gap_allow_bg_location, Icons.Outlined.Place,
        )
        CapabilityFix.COARSE_LOCATION -> permission(
            Manifest.permission.ACCESS_COARSE_LOCATION, StringsR.string.gap_allow_coarse_location, Icons.Outlined.Place,
        )
        CapabilityFix.CALENDAR -> permission(
            Manifest.permission.READ_CALENDAR, StringsR.string.gap_allow_calendar, Icons.Outlined.CalendarMonth,
        )
        CapabilityFix.POST_NOTIFICATIONS -> permission(
            Manifest.permission.POST_NOTIFICATIONS, StringsR.string.perm_health_post_notifs_fix, Icons.Outlined.Notifications,
        )
        CapabilityFix.BLUETOOTH_CONNECT -> permission(
            Manifest.permission.BLUETOOTH_CONNECT, StringsR.string.action_open_settings, Icons.Outlined.Bluetooth,
        )
        CapabilityFix.PHOTOS -> permission(
            SdkCompat.readMediaImagesPermission(), StringsR.string.action_open_settings, Icons.Outlined.Settings,
        )
        null -> settings(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS, StringsR.string.action_open_settings, Icons.Outlined.Settings, forPackage = true,
        )
    }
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
