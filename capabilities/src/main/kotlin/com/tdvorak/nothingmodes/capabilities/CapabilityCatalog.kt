package com.tdvorak.nothingmodes.capabilities

import androidx.annotation.StringRes
import com.tdvorak.nothingmodes.engine.model.CapabilityIds
import com.tdvorak.nothingmodes.strings.R as StringsR

/** Machine requirement attached to a capability id; evaluated against [DeviceCapabilities]. */
sealed interface CapabilityRequirement {
    fun satisfied(capabilities: DeviceCapabilities): Boolean

    data object Always : CapabilityRequirement {
        override fun satisfied(capabilities: DeviceCapabilities): Boolean = true
    }

    data object Shizuku : CapabilityRequirement {
        override fun satisfied(capabilities: DeviceCapabilities): Boolean =
            capabilities.shizukuStatus == ShizukuCapabilityStatus.AUTHORIZED
    }

    data class Predicate(
        private val check: (DeviceCapabilities) -> Boolean,
    ) : CapabilityRequirement {
        override fun satisfied(capabilities: DeviceCapabilities): Boolean = check(capabilities)
    }
}

/** Localizable explanation for a missing capability. */
sealed interface CapabilityReason {
    fun resolve(capabilities: DeviceCapabilities): ReasonMessage

    data class Fixed(
        @StringRes val res: Int?,
        val fallback: String,
    ) : CapabilityReason {
        override fun resolve(capabilities: DeviceCapabilities): ReasonMessage = ReasonMessage(res, fallback)
    }

    data class Conditional(
        val select: (DeviceCapabilities) -> Fixed,
    ) : CapabilityReason {
        override fun resolve(capabilities: DeviceCapabilities): ReasonMessage {
            val fixed = select(capabilities)
            return ReasonMessage(fixed.res, fixed.fallback)
        }
    }
}

data class ReasonMessage(
    @StringRes val res: Int?,
    val fallback: String,
)

data class CapabilityRule(
    val requirement: CapabilityRequirement,
    val reason: CapabilityReason? = null,
)

/**
 * Declarative registry of capability requirements and human-readable failure reasons.
 *
 * Adding a new action/trigger/condition should add one capability id to [rules], not a new
 * branch in `CapabilityResolver`.
 */
object CapabilityCatalog {
    private val rules = linkedMapOf<String, CapabilityRule>()

    fun ruleFor(capabilityId: String): CapabilityRule? = rules[capabilityId]

    val knownCapabilityIds: Set<String> get() = rules.keys

    private fun register(
        ids: Collection<String>,
        requirement: CapabilityRequirement,
        reason: CapabilityReason? = null,
    ) {
        ids.forEach { id -> rules[id] = CapabilityRule(requirement, reason) }
    }

    private fun register(
        vararg ids: String,
        requirement: CapabilityRequirement,
        reason: CapabilityReason? = null,
    ) = register(ids.asList(), requirement, reason)

    private fun fixed(
        @StringRes res: Int?,
        fallback: String,
    ): CapabilityReason = CapabilityReason.Fixed(res, fallback)

    private fun shizukuReason(): CapabilityReason =
        fixed(
            StringsR.string.cap_needs_shizuku,
            "Needs Shizuku — a free companion app that grants extra permissions",
        )

    private fun writeSettingsReason(): CapabilityReason =
        fixed(
            StringsR.string.cap_write_settings,
            "'Modify system settings' permission required",
        )

    private fun noGlyphReason(): CapabilityReason =
        fixed(StringsR.string.cap_no_glyph, "No Glyph hardware on this device")

    private fun noGlyphMatrixReason(): CapabilityReason =
        fixed(StringsR.string.cap_no_glyph_matrix, "No Glyph Matrix on this device")

    private fun notificationAccessReason(
        res: Int = StringsR.string.cap_notif_access,
        fallback: String = "Notification access required",
    ): CapabilityReason = fixed(res, fallback)

    private fun has(
        predicate: (DeviceCapabilities) -> Boolean,
    ): CapabilityRequirement = CapabilityRequirement.Predicate(predicate)

    init {
        // ── Always available / no runtime permission ─────────────────────────
        register(
            CapabilityIds.TRIGGER_TIME,
            CapabilityIds.TRIGGER_TIME_WINDOW,
            CapabilityIds.TRIGGER_SOLAR,
            CapabilityIds.TRIGGER_IMMEDIATE,
            CapabilityIds.TRIGGER_BOOT,
            CapabilityIds.TRIGGER_NFC_TAG,
            CapabilityIds.TRIGGER_CONNECTIVITY_POWER,
            CapabilityIds.TRIGGER_CONNECTIVITY_AIRPLANE,
            CapabilityIds.TRIGGER_BATTERY_LEVEL,
            CapabilityIds.TRIGGER_SCREEN_STATE,
            CapabilityIds.TRIGGER_DEVICE_STATE,
            CapabilityIds.TRIGGER_ALARM_DISMISSED,
            CapabilityIds.TRIGGER_MANUAL,
            CapabilityIds.TRIGGER_HEADPHONES,
            CapabilityIds.TRIGGER_APP_INSTALLED,
            CapabilityIds.TRIGGER_INTENT,
            CapabilityIds.STATE_READER_BUILTIN,
            CapabilityIds.ACTION_SET_RINGER,
            CapabilityIds.ACTION_LAUNCH_APP,
            CapabilityIds.ACTION_OPEN_URL,
            CapabilityIds.ACTION_SET_VOLUME,
            CapabilityIds.ACTION_OPEN_SETTINGS_SCREEN,
            CapabilityIds.ACTION_COPY_TEXT,
            CapabilityIds.ACTION_SET_VARIABLE,
            CapabilityIds.ACTION_WITH_POLICY,
            CapabilityIds.ACTION_WAIT,
            CapabilityIds.ACTION_SET_ALARM,
            CapabilityIds.ACTION_SET_TIMER,
            CapabilityIds.ACTION_OPEN_CLOCK,
            CapabilityIds.ACTION_MEDIA_CONTROL,
            CapabilityIds.ACTION_HTTP_REQUEST,
            CapabilityIds.ACTION_SHOW_TOAST,
            CapabilityIds.ACTION_SPEAK_TEXT,
            CapabilityIds.ACTION_RUN_MODE,
            CapabilityIds.ACTION_SET_MODE_ENABLED,
            CapabilityIds.ACTION_SPEAKERPHONE,
            CapabilityIds.ACTION_SEND_BROADCAST,
            requirement = CapabilityRequirement.Always,
        )

        // ── Shizuku-backed capabilities ──────────────────────────────────────
        register(
            CapabilityIds.STATE_READER_SETTING,
            CapabilityIds.STATE_READER_SYSTEM_PROPERTY,
            CapabilityIds.STATE_READER_SYSFS,
            CapabilityIds.STATE_READER_DUMPSYS_FIELD,
            CapabilityIds.ACTION_SET_DARK_MODE,
            CapabilityIds.ACTION_SET_EXTRA_DIM,
            CapabilityIds.ACTION_SET_MOBILE_DATA,
            CapabilityIds.ACTION_WRITE_SETTING,
            CapabilityIds.ACTION_SET_BATTERY_SAVER,
            CapabilityIds.ACTION_SET_AIRPLANE_MODE,
            CapabilityIds.ACTION_SET_DATA_SAVER,
            CapabilityIds.ACTION_SET_HOTSPOT,
            CapabilityIds.ACTION_SET_NFC,
            CapabilityIds.ACTION_SET_AUTO_SYNC,
            CapabilityIds.ACTION_SET_NOTHING_FEATURE,
            CapabilityIds.ACTION_SET_LOCATION_MODE,
            CapabilityIds.ACTION_SET_STAY_AWAKE,
            CapabilityIds.ACTION_SET_NIGHT_LIGHT,
            CapabilityIds.ACTION_SET_COLOR_INVERSION,
            CapabilityIds.ACTION_SET_DALTONIZER,
            CapabilityIds.ACTION_SET_SENSOR_PRIVACY,
            CapabilityIds.ACTION_SET_ONE_HANDED_MODE,
            CapabilityIds.ACTION_TAKE_SCREENSHOT,
            CapabilityIds.ACTION_SHELL_COMMAND,
            CapabilityIds.ACTION_REJECT_CALL,
            CapabilityIds.ACTION_FORCE_STOP_APP,
            CapabilityIds.ACTION_EXPAND_STATUS_BAR,
            CapabilityIds.SHIZUKU_REQUIRED,
            requirement = CapabilityRequirement.Shizuku,
            reason = shizukuReason(),
        )

        register(
            CapabilityIds.ACTION_LOCK_SCREEN,
            requirement = has { it.hasActiveDeviceAdmin },
            reason = shizukuReason(),
        )

        // ── Write-settings capabilities ──────────────────────────────────────
        register(
            CapabilityIds.ACTION_SET_BRIGHTNESS,
            CapabilityIds.ACTION_SET_AUTO_BRIGHTNESS,
            CapabilityIds.ACTION_SET_SCREEN_TIMEOUT,
            CapabilityIds.ACTION_SET_AUTO_ROTATE,
            CapabilityIds.ACTION_SET_REFRESH_RATE,
            CapabilityIds.ACTION_SET_SCREEN_ROTATION,
            CapabilityIds.ACTION_SET_AOD,
            CapabilityIds.ACTION_SET_FONT_SCALE,
            requirement = has { it.hasWriteSettings },
            reason = writeSettingsReason(),
        )

        // ── Notification listener ────────────────────────────────────────────
        register(
            CapabilityIds.TRIGGER_NOTIFICATION,
            requirement = has { it.hasNotificationListenerAccess },
            reason =
                notificationAccessReason(
                    StringsR.string.cap_notif_access_incoming,
                    "Notification access required — the app can't see incoming notifications",
                ),
        )
        register(
            CapabilityIds.TRIGGER_MEDIA_PLAYBACK,
            CapabilityIds.TRIGGER_MEDIA_TRACK,
            requirement = has { it.hasNotificationListenerAccess },
            reason =
                notificationAccessReason(
                    StringsR.string.cap_notif_access_media,
                    "Notification access required — the app can't see media sessions",
                ),
        )
        register(
            CapabilityIds.ACTION_CLEAR_NOTIFICATIONS,
            requirement = has { it.hasNotificationListenerAccess },
            reason = notificationAccessReason(),
        )

        // ── Usage access ─────────────────────────────────────────────────────
        register(
            CapabilityIds.TRIGGER_APP_OPENED,
            CapabilityIds.TRIGGER_APP_CLOSED,
            CapabilityIds.STATE_FOREGROUND_APP,
            requirement = has { it.hasUsageAccess },
            reason =
                fixed(
                    StringsR.string.cap_usage_access_app,
                    "Usage access required — the app can't see which app is open",
                ),
        )

        // ── Connectivity and hardware ────────────────────────────────────────
        register(
            CapabilityIds.TRIGGER_CONNECTIVITY_WIFI,
            CapabilityIds.TRIGGER_CONNECTIVITY_WIFI_IDENTITY,
            CapabilityIds.TRIGGER_WIFI_CONNECTED,
            requirement = has { it.hasWifi },
        )
        register(
            CapabilityIds.ACTION_SET_WIFI,
            requirement = has { it.hasWifi },
            reason = fixed(StringsR.string.cap_no_wifi, "This device has no Wi-Fi hardware"),
        )
        register(
            CapabilityIds.TRIGGER_CONNECTIVITY_BT,
            CapabilityIds.TRIGGER_BT_DEVICE,
            requirement = has { it.hasBluetooth },
        )
        register(
            CapabilityIds.ACTION_SET_BLUETOOTH,
            requirement = has { it.hasBluetooth },
            reason = fixed(StringsR.string.cap_no_bt, "This device has no Bluetooth hardware"),
        )
        register(
            CapabilityIds.ACTION_CONNECT_BLUETOOTH_DEVICE,
            requirement = has { it.hasBluetooth && it.hasBluetoothConnect },
            reason =
                CapabilityReason.Conditional { caps ->
                    if (!caps.hasBluetooth) {
                        CapabilityReason.Fixed(
                            StringsR.string.cap_no_bt,
                            "This device has no Bluetooth hardware",
                        )
                    } else {
                        CapabilityReason.Fixed(
                            StringsR.string.cap_bt_permission,
                            "Bluetooth permission required — the app can't page paired devices",
                        )
                    }
                },
        )
        register(
            CapabilityIds.ACTION_DISCONNECT_BLUETOOTH_DEVICE,
            requirement = has { it.hasBluetooth },
            reason =
                CapabilityReason.Conditional { caps ->
                    if (!caps.hasBluetooth) {
                        CapabilityReason.Fixed(
                            StringsR.string.cap_no_bt,
                            "This device has no Bluetooth hardware",
                        )
                    } else {
                        CapabilityReason.Fixed(
                            StringsR.string.cap_bt_disconnect_shizuku,
                            "Needs Shizuku — Android gives normal apps no way to disconnect devices",
                        )
                    }
                },
        )
        register(
            CapabilityIds.ACTION_FORGET_BLUETOOTH_DEVICE,
            requirement = has { it.hasBluetooth },
            reason =
                CapabilityReason.Conditional { caps ->
                    if (!caps.hasBluetooth) {
                        CapabilityReason.Fixed(
                            StringsR.string.cap_no_bt,
                            "This device has no Bluetooth hardware",
                        )
                    } else {
                        CapabilityReason.Fixed(
                            StringsR.string.cap_bt_forget_shizuku,
                            "Needs Shizuku — forgetting a device is a system-only operation",
                        )
                    }
                },
        )
        register(
            CapabilityIds.TRIGGER_TORCH_STATE,
            CapabilityIds.ACTION_SET_FLASHLIGHT,
            requirement = has { it.hasFlashlight },
            reason = fixed(StringsR.string.cap_no_flashlight, "This device has no flashlight"),
        )
        register(
            CapabilityIds.ACTION_VIBRATE,
            requirement = has { it.hasVibrator },
            reason = fixed(StringsR.string.cap_no_vibrator, "This device has no vibrator"),
        )

        // ── Location and sensitive permissions ───────────────────────────────
        register(
            CapabilityIds.TRIGGER_GEOFENCE,
            CapabilityIds.STATE_LOCATION,
            requirement = has { it.hasLocation && it.hasLocationPermission },
            reason = fixed(StringsR.string.cap_location, "Location permission required"),
        )
        register(
            CapabilityIds.TRIGGER_GEOFENCE_BACKGROUND,
            requirement = has { it.androidVersion < 29 || it.hasBackgroundLocationPermission },
            reason =
                fixed(
                    StringsR.string.cap_bg_location,
                    "Background location required so geofences work while the app is closed",
                ),
        )
        register(
            CapabilityIds.TRIGGER_SOLAR_LOCATION,
            requirement =
                has {
                    it.hasLocation && (it.hasLocationPermission || it.hasCoarseLocationPermission)
                },
            reason = fixed(StringsR.string.cap_coarse_location, "Approximate location permission required"),
        )
        register(
            CapabilityIds.TRIGGER_PHONE_SMS,
            requirement = has { it.hasReceiveSms },
            reason = fixed(StringsR.string.cap_receive_sms, "Receive SMS permission required"),
        )
        register(
            CapabilityIds.TRIGGER_PHONE_CALL,
            requirement = has { it.hasReadPhoneState },
            reason = fixed(StringsR.string.cap_phone_state, "Phone state permission required"),
        )
        register(
            CapabilityIds.TRIGGER_PHONE_CALLER,
            requirement = has { it.hasReadCallLog },
            reason = fixed(StringsR.string.cap_call_log, "Call log permission required to match a caller number"),
        )
        register(
            CapabilityIds.TRIGGER_CALENDAR_EVENT,
            requirement = has { it.hasReadCalendar },
            reason = fixed(StringsR.string.cap_calendar, "Calendar permission required"),
        )
        register(
            CapabilityIds.TRIGGER_SCREENSHOT,
            requirement = has { it.hasMediaImages },
            reason =
                fixed(
                    StringsR.string.cap_photos,
                    "Photos permission required — the app can't see new screenshots",
                ),
        )
        register(
            CapabilityIds.TRIGGER_FAILED_LOGIN,
            requirement = has { it.hasActiveDeviceAdmin },
            reason = fixed(StringsR.string.cap_device_admin, "Device admin required — enable it in Settings"),
        )
        register(
            CapabilityIds.ACTION_SET_DND,
            requirement = has { it.hasNotificationPolicyAccess },
            reason = fixed(StringsR.string.cap_dnd_access, "Notification policy access required"),
        )
        register(
            CapabilityIds.ACTION_SHOW_NOTIFICATION,
            requirement = has { it.hasPostNotifications },
        )
        register(
            CapabilityIds.ACTION_SEND_SMS,
            requirement = has { it.hasSendSms },
            reason = fixed(StringsR.string.cap_send_sms, "Send SMS permission required"),
        )
        register(
            CapabilityIds.ACTION_SET_ULTRA_DIM,
            requirement = has { it.hasOverlayPermission },
            reason = fixed(StringsR.string.cap_overlay, "'Display over other apps' permission required"),
        )
        register(
            CapabilityIds.ACTION_SET_WALLPAPER,
            requirement = CapabilityRequirement.Always,
            reason = fixed(StringsR.string.cap_wallpaper, "Wallpaper permission required"),
        )

        register(
            CapabilityIds.TRIGGER_SHAKE,
            requirement = has { it.hasAccelerometer },
            reason = fixed(null, "Motion sensor required"),
        )
        register(
            CapabilityIds.ACTION_TEXT_TRANSFORM,
            CapabilityIds.ACTION_APP_PAIR,
            CapabilityIds.ACTION_HOME_SHORTCUT,
            CapabilityIds.ACTION_QS_TILE,
            requirement = CapabilityRequirement.Always,
        )
        register(
            CapabilityIds.ACTION_DND_EXCEPTIONS,
            requirement = has { it.hasNotificationPolicyAccess },
            reason = fixed(StringsR.string.cap_dnd_access, "Notification policy access required"),
        )
        register(
            CapabilityIds.ACTION_APP_USAGE_LIMITS,
            requirement = has { it.hasUsageAccess },
            reason =
                fixed(
                    StringsR.string.cap_usage_access_app,
                    "Usage access required — the app can't see which app is open",
                ),
        )
        register(
            CapabilityIds.ACTION_PERIODIC_CLEANUP,
            requirement = has { it.hasNotificationListenerAccess || it.hasUsageAccess },
            reason =
                fixed(
                    StringsR.string.cap_notif_access,
                    "Notification access required",
                ),
        )

        // ── Glyph hardware and actions ───────────────────────────────────────
        register(
            CapabilityIds.ACTION_SET_GLYPH,
            requirement = has { it.hasGlyphLightStripe },
            reason = fixed(StringsR.string.cap_no_glyph_stripe, "No Glyph light stripe on this device"),
        )
        register(
            CapabilityIds.ACTION_SET_GLYPH_MATRIX,
            requirement = has { it.hasGlyphMatrix },
            reason = noGlyphMatrixReason(),
        )
        register(
            CapabilityIds.ACTION_GLYPH_ANIMATE,
            CapabilityIds.ACTION_GLYPH_PROGRESS,
            CapabilityIds.ACTION_GLYPH_PRESET,
            CapabilityIds.ACTION_GLYPH_TURNOFF,
            CapabilityIds.ACTION_SET_GLYPH_INTERFACE,
            requirement = has { it.hasGlyphLightStripe || it.hasGlyphMatrix },
            reason = noGlyphReason(),
        )
        register(
            CapabilityIds.ACTION_GLYPH_TEXT,
            CapabilityIds.ACTION_GLYPH_SCROLLING_TEXT,
            CapabilityIds.ACTION_GLYPH_ICON,
            CapabilityIds.ACTION_GLYPH_NUMBER,
            CapabilityIds.ACTION_GLYPH_COUNTDOWN,
            CapabilityIds.ACTION_GLYPH_MUSIC,
            requirement = has { it.hasGlyphMatrix },
            reason = noGlyphMatrixReason(),
        )
    }
}
