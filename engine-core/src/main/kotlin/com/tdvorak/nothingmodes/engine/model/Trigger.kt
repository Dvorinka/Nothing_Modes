@file:OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)

package com.tdvorak.nothingmodes.engine.model

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Structural limits shared by the builder and the platform scheduler. */
object TriggerLimits {
    /** Primary trigger plus additional ones. Bounds alarm/geofence cleanup sweeps. */
    const val MAX_TOTAL = 16
}

enum class Transition { ENTER, EXIT, DWELL }

/** The edge that ends a lifecycle started by this transition. */
fun Transition.inverse(): Transition =
    when (this) {
        Transition.ENTER -> Transition.EXIT
        Transition.EXIT -> Transition.ENTER
        Transition.DWELL -> Transition.EXIT
    }

/** How a geofence mode may end. */
@Serializable
enum class GeofenceEndMode {
    /** Stays active until manually stopped. */
    MANUAL,

    /** Ends on the inverse edge — an ENTER mode ends on EXIT. */
    ON_EXIT,

    /** Automatic ends are deferred until [Geofence.gate] is satisfied;
     *  position is re-checked every [Geofence.snoozeMinutes]. */
    GATED,
}

/** Which side of the circle must hold before a gated end is allowed. */
@Serializable
enum class GateDirection { INSIDE, OUTSIDE }

enum class PhoneEvent { INCOMING_CALL, CALL_ENDED, SMS_RECEIVED }

enum class ConnMedium { WIFI, BT, POWER, AIRPLANE }

enum class ConnState { CONNECTED, DISCONNECTED }

enum class TimePrecision { FLEXIBLE, EXACT }

/** How a text filter compares. Every mode ignores case. */
@Serializable
enum class TextMatchMode { CONTAINS, EXACT, REGEX }

/** Solar edge used by [Trigger.Solar]. */
@Serializable
enum class SolarEvent { SUNRISE, SUNSET }

enum class ScreenState { ON, OFF }

enum class BatteryDirection { CHARGING_STARTED, CHARGING_STOPPED }

/** Physical power source reported by the battery intent's `plugged` extra. */
@Serializable
enum class ChargerSource { AC, USB, WIRELESS, DOCK }

/** Day filter for recurring triggers. */
@Serializable
enum class DayOfWeek(
    val wireName: String,
) {
    @SerialName("mon")
    MONDAY("mon"),

    @SerialName("tue")
    TUESDAY("tue"),

    @SerialName("wed")
    WEDNESDAY("wed"),

    @SerialName("thu")
    THURSDAY("thu"),

    @SerialName("fri")
    FRIDAY("fri"),

    @SerialName("sat")
    SATURDAY("sat"),

    @SerialName("sun")
    SUNDAY("sun"),
}

@Serializable
sealed interface Trigger {
    /** Cron-based recurring time trigger. */
    @Serializable
    @SerialName("time")
    data class Time(
        val cron: String? = null,
        val at: String? = null,
        @EncodeDefault(EncodeDefault.Mode.NEVER) val afterMs: Long? = null,
        val tz: String,
        val precision: TimePrecision = TimePrecision.FLEXIBLE,
        /** Days filter for recurring triggers. null = every day. */
        @EncodeDefault(EncodeDefault.Mode.NEVER) val days: List<DayOfWeek>? = null,
    ) : Trigger

    @Serializable
    @SerialName("interval")
    data class Interval(val intervalMs: Long) : Trigger {
        init {
            require(intervalMs in RANGE_MS) { "Interval must be 1 ms to 24 h" }
        }

        companion object {
            val RANGE_MS = 1L..86_400_000L
            const val RECOMMENDED_MIN_MS = 500L
        }
    }

    /** Fire once at arm time. */
    @Serializable
    @SerialName("immediate")
    data object Immediate : Trigger

    /**
     * Sunrise or sunset at the device's current location, repeating daily.
     * [offsetMinutes] shifts the fire time; negative values fire before the
     * solar edge. Explicit coordinates override the device location and make
     * the trigger work without location permission.
     */
    @Serializable
    @SerialName("solar")
    data class Solar(
        val event: SolarEvent,
        @EncodeDefault(EncodeDefault.Mode.NEVER) val offsetMinutes: Int = 0,
        @EncodeDefault(EncodeDefault.Mode.NEVER) val lat: Double? = null,
        @EncodeDefault(EncodeDefault.Mode.NEVER) val lng: Double? = null,
    ) : Trigger

    /** Mode schedule: active during a time window, deactivates at end. */
    @Serializable
    @SerialName("time_window")
    data class TimeWindow(
        val startLocal: String,
        val endLocal: String,
        val tz: String,
        @EncodeDefault(EncodeDefault.Mode.NEVER) val days: List<DayOfWeek>? = null,
    ) : Trigger

    /** A notification was posted. A blank [pkg] matches any app except
     *  ongoing notifications and this app's own (#77). */
    @Serializable
    @SerialName("notification")
    data class Notification(
        val pkg: String,
        val conversationId: String? = null,
        val sender: String? = null,
        val isGroup: Boolean? = null,
        val titleMatch: String? = null,
        val textMatch: String? = null,
        /** How [titleMatch] and [textMatch] compare. */
        @EncodeDefault(EncodeDefault.Mode.NEVER) val matchMode: TextMatchMode = TextMatchMode.CONTAINS,
    ) : Trigger

    @Serializable
    @SerialName("phone_state")
    data class PhoneState(
        val event: PhoneEvent,
        val number: String? = null,
        val textMatch: String? = null,
    ) : Trigger

    @Serializable
    @SerialName("connectivity")
    data class Connectivity(
        val medium: ConnMedium,
        val state: ConnState,
        val match: String? = null,
    ) : Trigger

    @Serializable
    @SerialName("boot")
    data object Boot : Trigger

    @Serializable
    @SerialName("battery_level")
    data class BatteryLevel(
        val level: Int,
        val direction: BatteryDirection? = null,
    ) : Trigger

    @Serializable
    @SerialName("screen_state")
    data class ScreenStateTrigger(
        val state: ScreenState,
    ) : Trigger

    @Serializable
    @SerialName("app_opened")
    data class AppOpened(
        val pkg: String,
        /** Additional packages matched by this trigger; empty keeps [pkg]. */
        @EncodeDefault(EncodeDefault.Mode.NEVER) val packages: List<String> = emptyList(),
    ) : Trigger

    /** Fires when [pkg] leaves the foreground (app exit / switch away) (#77). */
    @Serializable
    @SerialName("app_closed")
    data class AppClosed(
        val pkg: String,
        /** Additional packages matched by this trigger; empty keeps [pkg]. */
        @EncodeDefault(EncodeDefault.Mode.NEVER) val packages: List<String> = emptyList(),
    ) : Trigger

    /** Fires when an app starts a foreground service (or opens while the
     *  screen is off) while it is not the foreground app. Usage access is
     *  required; Android exposes no public event for plain background services. */
    @Serializable
    @SerialName("app_background_started")
    data class AppBackgroundStarted(
        val packages: List<String> = emptyList(),
    ) : Trigger

    @Serializable
    @SerialName("geofence")
    data class Geofence(
        val lat: Double = 0.0,
        val lng: Double = 0.0,
        val radiusM: Double,
        val transition: Transition,
        @EncodeDefault(EncodeDefault.Mode.NEVER) val loiteringDelayMs: Long = 0,
        /** Deactivation policy for lifecycle modes. MANUAL keeps the legacy
         *  one-shot behaviour; ON_EXIT/GATED register the inverse edge too. */
        @EncodeDefault(EncodeDefault.Mode.NEVER) val endMode: GeofenceEndMode = GeofenceEndMode.MANUAL,
        /** Position requirement for [GeofenceEndMode.GATED] ends. */
        @EncodeDefault(EncodeDefault.Mode.NEVER) val gate: GateDirection = GateDirection.OUTSIDE,
        /** Re-check interval while a gated end is pending. */
        @EncodeDefault(EncodeDefault.Mode.NEVER) val snoozeMinutes: Int = 15,
    ) : Trigger

    /** Manual trigger: fires when the user taps a "Run" button in the app. */
    @Serializable
    @SerialName("manual")
    data object Manual : Trigger

    /** Bluetooth device connected/disconnected (ACL connection, not adapter state). */
    @Serializable
    @SerialName("bt_device")
    data class BluetoothDevice(
        val state: ConnState,
        val deviceName: String? = null,
        val deviceAddress: String? = null,
    ) : Trigger

    /** WiFi connected to a specific network (SSID). */
    @Serializable
    @SerialName("wifi_connected")
    data class WifiConnected(
        val ssid: String? = null,
    ) : Trigger

    /** Calendar event starts or ends. Requires calendar read permission. */
    @Serializable
    @SerialName("calendar_event")
    data class CalendarEvent(
        val calendarId: String? = null,
        val titleMatch: String? = null,
        val direction: CalendarDirection = CalendarDirection.START,
        /** Explicitly picked events; empty falls back to the title/calendar filters. */
        val events: List<PickedCalendarEvent> = emptyList(),
    ) : Trigger

    /** A screenshot was saved. Requires media-images read permission. */
    @Serializable
    @SerialName("screenshot_taken")
    data object ScreenshotTaken : Trigger

    /**
     * An NFC tag written by this app was tapped (#77). The tag holds
     * `nothingmodes://nfc/<tagId>`; [tagId] is random so other apps and
     * tags cannot guess it.
     */
    @Serializable
    @SerialName("nfc_tag")
    data class NfcTag(
        val tagId: String = "",
    ) : Trigger

    /** Charger plugged in or unplugged. source = optional filter (e.g. WIRELESS). */
    @Serializable
    @SerialName("charger_connected")
    data class ChargerConnected(
        val connected: Boolean = true,
        val source: ChargerSource? = null,
        @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
        val pauseUntilUnplugged: Boolean = false,
    ) : Trigger

    /** Device unlocked (ACTION_USER_PRESENT). */
    @Serializable
    @SerialName("device_unlocked")
    data object DeviceUnlocked : Trigger

    /**
     * Device locked: fires when the screen turns off while a secure keyguard
     * is (or becomes) engaged. Distinct from screen-off — the screen can be
     * off without the device being locked.
     */
    @Serializable
    @SerialName("device_locked")
    data object DeviceLocked : Trigger

    /** Flashlight turned on or off. Requires `CameraManager.registerTorchCallback`. */
    @Serializable
    @SerialName("torch_state")
    data class TorchState(
        val on: Boolean = true,
    ) : Trigger

    /** Media playback started or stopped on any active session. */
    @Serializable
    @SerialName("media_playback")
    data class MediaPlayback(
        val playing: Boolean = true,
        val packageName: String? = null,
    ) : Trigger

    /** The now-playing track changed on an active media session. */
    @Serializable
    @SerialName("media_track_changed")
    data class MediaTrackChanged(
        val packageName: String? = null,
    ) : Trigger

    /** Headphones or a headset connected/disconnected (wired, BT, BLE, USB). */
    @Serializable
    @SerialName("headphones_connected")
    data class HeadphonesConnected(
        val connected: Boolean = true,
    ) : Trigger

    /** An app package was installed or removed; packageName filters to one app. */
    @Serializable
    @SerialName("app_installed_removed")
    data class AppInstalledRemoved(
        val installed: Boolean = true,
        val packageName: String? = null,
    ) : Trigger

    /** A broadcast intent with the given action arrived — the interop edge
     *  paired with [Action.SendBroadcast] and other apps' broadcasts. */
    @Serializable
    @SerialName("intent_received")
    data class IntentReceived(
        val action: String,
    ) : Trigger

    /** An authenticated request to the local HTTP API server hit [path].
     *  Requires the Local API server enabled in Settings. */
    @Serializable
    @SerialName("webhook_received")
    data class Webhook(
        val path: String = "hook",
    ) : Trigger

    /** A lock-screen unlock attempt failed. Requires the device admin to be
     *  active — the platform only reports failures to admin receivers. */
    @Serializable
    @SerialName("failed_login")
    data object FailedLogin : Trigger

    /** The user shook the phone — a quick wrist-flip spike pattern on the
     *  accelerometer. Works with the screen on or off while the monitor runs. */
    @Serializable
    @SerialName("shake")
    data object Shake : Trigger

    /** A ringing alarm was dismissed or snoozed. Optional case-insensitive [labelMatch]. */
    @Serializable
    @SerialName("alarm_dismissed")
    data class AlarmDismissed(
        val labelMatch: String? = null,
    ) : Trigger

    /**
     * Generic device-state edge: fires when the named state key transitions
     * TO [value]. `"*"` matches any change. Keys come from
     * [DeviceStateKeys]; values match the strings written into
     * `DeviceState.values` by the state providers.
     */
    @Serializable
    @SerialName("device_state")
    data class DeviceState(
        val key: String,
        val value: String,
    ) : Trigger
}

/** State keys the monitor services can emit as change events. Shared with the
 *  UI catalog so trigger rows and receivers agree on names. Values mirror the
 *  strings produced by `AndroidStateProvider` / the platform broadcasts. */
object DeviceStateKeys {
    const val POWER_SAVING = "power_saving"
    const val DND_ACTIVE = "dnd_active"
    const val RINGER_MODE = "ringer_mode"
    const val VOLUME_MEDIA = "volume_media"
    const val VOLUME_RING = "volume_ring"
    const val VOLUME_ALARM = "volume_alarm"
    const val HEADPHONES = "headphones_connected"
    const val NFC = "nfc_enabled"
    const val LOCATION = "location_enabled"
    const val DATA_SAVER = "data_saver"
    const val HOTSPOT = "hotspot_enabled"
    const val WIFI_RADIO = "wifi_radio"
    const val BLUETOOTH_RADIO = "bluetooth_radio"
    const val AIRPLANE = "airplane_mode"
    const val MOBILE_DATA = "mobile_data"
    const val AUTO_ROTATE = "auto_rotate"
    const val AOD = "aod_enabled"
    const val DARK_MODE = "dark_mode"
    const val CHARGING_STATUS = "charging_status"
    const val CHARGING_LIMIT = "charging_limit"
    const val BATTERY_SHARE = "battery_share"
    const val BATTERY_SHARE_LIMIT = "battery_share_limit"
    const val GLYPH_INTERFACE = "glyph_interface"
    const val GLYPH_CHARGE_LED = "glyph_charge_led"
    const val THERMAL = "thermal_status"
    const val ORIENTATION = "orientation"
    const val PROXIMITY = "proximity"
    const val DOZE_IDLE = "doze_idle"

    /** "true" while a TV, monitor or screen-mirroring target is connected (#77). */
    const val EXTERNAL_DISPLAY = "external_display"
    const val AMBIENT_LIGHT = "ambient_light"
    const val PRESSURE_HPA = "pressure_hpa"
    const val RELATIVE_HUMIDITY = "relative_humidity"

    /** Wildcard: fires on any change of the key. */
    const val ANY_VALUE = "*"
}

/**
 * Triggers describing a sustained device state rather than a one-shot event.
 * A mode armed with one of these is "active while the state holds": the
 * engine ends it — restoring snapshots and clearing glyph output — when the
 * inverse edge fires (e.g. charger unplugged ends a "charging on" mode).
 */
/** Canonical path used for webhook matching and URLs (no leading/trailing slash). */
fun normalizeWebhookPath(raw: String): String = raw.trim().trim('/')

/** Packages selected by an app trigger; legacy single-package rules keep working. */
val Trigger.AppOpened.targetPackages: List<String>
    get() = packages.ifEmpty { listOfNotNull(pkg.takeIf { it.isNotBlank() }) }

val Trigger.AppClosed.targetPackages: List<String>
    get() = packages.ifEmpty { listOfNotNull(pkg.takeIf { it.isNotBlank() }) }

val Trigger.hasStateLifecycle: Boolean
    get() =
        when (this) {
            is Trigger.TimeWindow,
            is Trigger.ChargerConnected,
            is Trigger.TorchState,
            is Trigger.ScreenStateTrigger,
            is Trigger.MediaPlayback,
            is Trigger.HeadphonesConnected,
            is Trigger.BluetoothDevice,
            is Trigger.WifiConnected,
            is Trigger.Connectivity,
            is Trigger.DeviceUnlocked,
            is Trigger.DeviceLocked,
            is Trigger.AppOpened,
            -> true
            // A geofence with a deactivation policy is a lifecycle mode;
            // MANUAL stays a plain edge trigger.
            is Trigger.Geofence -> endMode != GeofenceEndMode.MANUAL
            // A wildcard ("any change") device-state trigger has no defined
            // end edge — it is a one-shot routine, not a lifecycle mode.
            is Trigger.DeviceState -> value != DeviceStateKeys.ANY_VALUE
            is Trigger.CalendarEvent -> direction == CalendarDirection.START
            else -> false
        }

@Serializable
enum class CalendarDirection { START, END }

/** A calendar event chosen in the picker. [eventId] is the provider's stable ID —
 *  recurring instances share it, so picking one occurrence selects the series. */
@Serializable
data class PickedCalendarEvent(
    val eventId: Long,
    val title: String,
    val calendarName: String = "",
)

fun Trigger.Time.isOneShot(): Boolean = at != null || afterMs != null
