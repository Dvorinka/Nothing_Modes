package com.tdvorak.nothingmodes.ui.util

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import com.tdvorak.nothingmodes.capabilities.DeviceCapabilities
import com.tdvorak.nothingmodes.capabilities.controllers.UltraDimController
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.CapabilityIds
import com.tdvorak.nothingmodes.engine.model.CapabilityRequirements
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.strings.R as StringsR

/**
 * One system grant plus the enabled modes that need it — the unit the
 * permission-health screen and the modes-list banner both render.
 */
data class PermissionHealth(
    val label: String,
    val detail: String,
    val granted: Boolean,
    /** Names of enabled modes that stop working (or degrade) without the grant. */
    val affectedModes: List<String>,
    val fixLabel: String,
    val fix: (Context) -> Unit,
    /** True when the grant only degrades the feature — shown on the health
     *  screen but never turns the modes-list banner red. */
    val degradedOnly: Boolean = false,
)

/** Missing and blocking at least one enabled mode. */
val PermissionHealth.isFailing: Boolean
    get() = !granted && !degradedOnly && affectedModes.isNotEmpty()

private val WRITE_SETTINGS_IDS =
    setOf(
        CapabilityIds.ACTION_SET_BRIGHTNESS,
        CapabilityIds.ACTION_SET_AUTO_BRIGHTNESS,
        CapabilityIds.ACTION_SET_SCREEN_TIMEOUT,
        CapabilityIds.ACTION_SET_AUTO_ROTATE,
        CapabilityIds.ACTION_SET_REFRESH_RATE,
        CapabilityIds.ACTION_SET_SCREEN_ROTATION,
        CapabilityIds.ACTION_SET_AOD,
        CapabilityIds.ACTION_SET_FONT_SCALE,
    )

private val NOTIFICATION_LISTENER_IDS =
    setOf(
        CapabilityIds.TRIGGER_NOTIFICATION,
        CapabilityIds.TRIGGER_MEDIA_PLAYBACK,
        CapabilityIds.TRIGGER_MEDIA_TRACK,
        CapabilityIds.ACTION_CLEAR_NOTIFICATIONS,
    )

private val PRECISE_LOCATION_IDS =
    setOf(
        CapabilityIds.TRIGGER_GEOFENCE,
        CapabilityIds.STATE_LOCATION,
    )

private val BACKGROUND_LOCATION_IDS =
    setOf(
        CapabilityIds.TRIGGER_GEOFENCE_BACKGROUND,
    )

private val APPROXIMATE_LOCATION_IDS =
    setOf(
        CapabilityIds.TRIGGER_SOLAR_LOCATION,
    )

private val USAGE_ACCESS_IDS =
    setOf(
        CapabilityIds.TRIGGER_APP_OPENED,
        CapabilityIds.STATE_FOREGROUND_APP,
    )

/** Builds the full health list. [automations] may include disabled modes —
 *  only enabled ones count as affected. */
fun permissionHealth(
    context: Context,
    caps: DeviceCapabilities,
    automations: List<Automation>,
): List<PermissionHealth> {
    val enabled = automations.filter { it.enabled }
    val requiredByMode =
        enabled.associateWith {
            CapabilityRequirements.derive(it.trigger, it.actions, it.conditions, it.endActions)
        }

    // Battery optimization and the monitoring notification improve background
    // reliability but do not stop the automation engine itself. Explicit Show
    // notification actions still hard-require POST_NOTIFICATIONS.
    val backgroundAffectedModes =
        enabled
            .filterNot { it.trigger is Trigger.Manual && CapabilityIds.ACTION_SHOW_NOTIFICATION !in requiredByMode[it].orEmpty() }
            .map { it.name }
    val notificationActionModes =
        enabled
            .filter { CapabilityIds.ACTION_SHOW_NOTIFICATION in requiredByMode[it].orEmpty() }
            .map { it.name }
    val notificationAffectedModes = notificationActionModes.ifEmpty { backgroundAffectedModes }

    fun affectedBy(ids: Set<String>): List<String> =
        requiredByMode.filter { (_, required) -> required.any { it in ids } }.keys.map { it.name }

    fun appIntent(action: String): Intent =
        Intent(action).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    val preciseLocationModes = affectedBy(PRECISE_LOCATION_IDS)
    val backgroundLocationModes = affectedBy(BACKGROUND_LOCATION_IDS)
    val approximateLocationModes = affectedBy(APPROXIMATE_LOCATION_IDS)
    val locationAffectedModes = (preciseLocationModes + approximateLocationModes).distinct()
    val locationGranted =
        if (preciseLocationModes.isNotEmpty()) {
            caps.hasLocationPermission &&
                (backgroundLocationModes.isEmpty() || caps.hasBackgroundLocationPermission)
        } else {
            caps.hasLocationPermission || caps.hasCoarseLocationPermission
        }

    val rows =
        mutableListOf(
            PermissionHealth(
                label = context.getString(StringsR.string.perm_health_exact_alarms),
                detail = context.getString(StringsR.string.perm_health_exact_alarms_detail),
                granted = caps.hasExactAlarm,
                affectedModes =
                    enabled
                        .filter { it.trigger is Trigger.Time || it.trigger is Trigger.TimeWindow || it.trigger is Trigger.Solar }
                        .map { it.name },
                fixLabel = context.getString(StringsR.string.perm_health_exact_alarms_fix),
                fix = { ctx ->
                    openSystemSettings(ctx, appIntent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                },
            ),
            PermissionHealth(
                label = context.getString(StringsR.string.perm_health_write_settings),
                detail = context.getString(StringsR.string.perm_health_write_settings_detail),
                granted = caps.hasWriteSettings,
                affectedModes = affectedBy(WRITE_SETTINGS_IDS),
                fixLabel = context.getString(StringsR.string.perm_health_write_settings_fix),
                fix = { ctx ->
                    openSystemSettings(ctx, appIntent(Settings.ACTION_MANAGE_WRITE_SETTINGS))
                },
            ),
            PermissionHealth(
                label = context.getString(StringsR.string.perm_health_dnd),
                detail = context.getString(StringsR.string.perm_health_dnd_detail),
                granted = caps.hasNotificationPolicyAccess,
                affectedModes = affectedBy(setOf(CapabilityIds.ACTION_SET_DND)),
                fixLabel = context.getString(StringsR.string.perm_health_dnd_fix),
                fix = { ctx ->
                    openSystemSettings(ctx, Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                },
            ),
            PermissionHealth(
                label = context.getString(StringsR.string.perm_health_battery),
                detail = context.getString(StringsR.string.perm_health_battery_detail),
                granted = isIgnoringBatteryOptimizations(context),
                affectedModes = backgroundAffectedModes,
                fixLabel = context.getString(StringsR.string.perm_health_battery_fix),
                fix = { ctx ->
                    openSystemSettings(ctx, appIntent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS))
                },
                degradedOnly = true,
            ),
            PermissionHealth(
                label = context.getString(StringsR.string.perm_health_post_notifs),
                detail = context.getString(StringsR.string.perm_health_post_notifs_detail),
                granted = caps.hasPostNotifications,
                affectedModes = notificationAffectedModes,
                fixLabel = context.getString(StringsR.string.perm_health_post_notifs_fix),
                fix = { ctx -> openAppPermissionPage(ctx, Manifest.permission.POST_NOTIFICATIONS) },
                degradedOnly = notificationActionModes.isEmpty(),
            ),
            PermissionHealth(
                label = context.getString(StringsR.string.perm_health_location),
                detail = context.getString(StringsR.string.perm_health_location_detail),
                granted = locationGranted,
                affectedModes = locationAffectedModes,
                fixLabel = context.getString(StringsR.string.perm_health_location_fix),
                fix = { ctx ->
                    openAppPermissionPage(
                        ctx,
                        when {
                            preciseLocationModes.isNotEmpty() && !caps.hasLocationPermission ->
                                Manifest.permission.ACCESS_FINE_LOCATION
                            backgroundLocationModes.isNotEmpty() -> Manifest.permission.ACCESS_BACKGROUND_LOCATION
                            preciseLocationModes.isNotEmpty() -> Manifest.permission.ACCESS_FINE_LOCATION
                            else -> Manifest.permission.ACCESS_COARSE_LOCATION
                        },
                    )
                },
            ),
            PermissionHealth(
                label = context.getString(StringsR.string.perm_health_usage),
                detail = context.getString(StringsR.string.perm_health_usage_detail),
                granted = caps.hasUsageAccess,
                affectedModes = affectedBy(USAGE_ACCESS_IDS),
                fixLabel = context.getString(StringsR.string.perm_health_usage_fix),
                fix = { ctx ->
                    openSystemSettings(ctx, Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                },
            ),
            PermissionHealth(
                label = context.getString(StringsR.string.perm_health_overlay),
                detail = context.getString(StringsR.string.perm_health_overlay_detail),
                granted = caps.hasOverlayPermission || UltraDimController.accessibilityServiceEnabled(context),
                affectedModes = affectedBy(setOf(CapabilityIds.ACTION_SET_ULTRA_DIM)),
                fixLabel = context.getString(StringsR.string.perm_health_overlay_fix),
                fix = { ctx ->
                    openSystemSettings(ctx, appIntent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
                },
            ),
            PermissionHealth(
                label = context.getString(StringsR.string.perm_health_notif_listener),
                detail = context.getString(StringsR.string.perm_health_notif_listener_detail),
                granted = caps.hasNotificationListenerAccess,
                affectedModes = affectedBy(NOTIFICATION_LISTENER_IDS),
                fixLabel = context.getString(StringsR.string.perm_health_notif_listener_fix),
                fix = { ctx ->
                    openSystemSettings(ctx, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                },
            ),
        )

    // The Play manifest strips the dim accessibility service — the row is
    // meaningless there, so it only exists when the build declares it.
    if (UltraDimController.serviceDeclared(context)) {
        rows +=
            PermissionHealth(
                label = context.getString(StringsR.string.perm_health_a11y),
                detail = context.getString(StringsR.string.perm_health_a11y_detail),
                granted = UltraDimController.accessibilityServiceEnabled(context),
                affectedModes = affectedBy(setOf(CapabilityIds.ACTION_SET_ULTRA_DIM)),
                fixLabel = context.getString(StringsR.string.perm_health_a11y_fix),
                fix = { ctx ->
                    openSystemSettings(ctx, UltraDimController.accessibilitySettingsIntent())
                },
                degradedOnly = true,
            )
    }

    return rows
}

private fun isIgnoringBatteryOptimizations(context: Context): Boolean {
    val pm = context.getSystemService(PowerManager::class.java) ?: return true
    return runCatching { pm.isIgnoringBatteryOptimizations(context.packageName) }.getOrDefault(true)
}
