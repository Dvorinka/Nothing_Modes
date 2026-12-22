package com.tdvorak.nothingmodes.engine.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

enum class CmpOp { EQ, NEQ, GT, LT, GTE, LTE, CONTAINS }

/** Device orientation from Configuration (portrait/landscape). */
@Serializable
enum class DeviceOrientation { PORTRAIT, LANDSCAPE }

@Serializable
sealed interface Condition {
    @Serializable
    @SerialName("time_window")
    data class TimeWindow(
        val startLocal: String,
        val endLocal: String,
        val tz: String,
    ) : Condition

    @Serializable
    @SerialName("day_of_week")
    data class DayOfWeekCondition(
        val days: List<DayOfWeek>,
    ) : Condition

    @Serializable
    @SerialName("battery_level")
    data class BatteryLevel(
        val op: CmpOp,
        val level: Int,
    ) : Condition

    @Serializable
    @SerialName("charging")
    data class Charging(
        val isCharging: Boolean,
    ) : Condition

    @Serializable
    @SerialName("wifi_connected")
    data class WifiConnected(
        val ssid: String? = null,
    ) : Condition

    @Serializable
    @SerialName("bluetooth_connected")
    data class BluetoothConnected(
        val deviceName: String? = null,
    ) : Condition

    @Serializable
    @SerialName("screen_state")
    data class ScreenStateCondition(
        val state: ScreenState,
    ) : Condition

    @Serializable
    @SerialName("current_mode_active")
    data class CurrentModeActive(
        val modeId: String,
    ) : Condition

    @Serializable
    @SerialName("app_in_foreground")
    data class AppInForeground(
        val pkg: String,
    ) : Condition

    /** Dark mode (night mode) is active or not. Reads values["dark_mode"]. */
    @Serializable
    @SerialName("dark_mode_active")
    data class DarkModeActive(
        val active: Boolean,
    ) : Condition

    /** Battery saver / power saving mode is on or off. Reads values["power_saving"]. */
    @Serializable
    @SerialName("power_saving")
    data class PowerSaving(
        val on: Boolean,
    ) : Condition

    /** Media is currently playing. Reads values["media_playing"]. */
    @Serializable
    @SerialName("media_playing")
    data class MediaPlaying(
        val playing: Boolean,
    ) : Condition

    /** Device orientation is portrait or landscape. Reads values["orientation"]. */
    @Serializable
    @SerialName("orientation_is")
    data class OrientationIs(
        val orientation: DeviceOrientation,
    ) : Condition

    /** Ringer mode is one of: silent, vibrate, normal. Reads values["ringer_mode"]. */
    @Serializable
    @SerialName("ringer_mode")
    data class RingerMode(
        val mode: String,
    ) : Condition

    /** Airplane mode is on or off. Reads values["airplane_mode"]. */
    @Serializable
    @SerialName("airplane_mode_on")
    data class AirplaneModeOn(
        val on: Boolean,
    ) : Condition

    /** NFC is enabled. Reads values["nfc_enabled"]. */
    @Serializable
    @SerialName("nfc_enabled")
    data class NfcEnabled(
        val enabled: Boolean,
    ) : Condition

    /** Location services are enabled. Reads values["location_enabled"]. */
    @Serializable
    @SerialName("location_enabled")
    data class LocationEnabled(
        val enabled: Boolean,
    ) : Condition

    /** Phone call state. Reads values["call_state"]. */
    @Serializable
    @SerialName("call_state")
    data class CallStateCondition(
        val state: CallState,
    ) : Condition

    /** An alarm is currently ringing. Reads values["alarm_ringing"] as comma-separated titles. */
    @Serializable
    @SerialName("alarm_ringing")
    data class AlarmRinging(
        val titleMatch: String? = null,
    ) : Condition

    /** Screen time today. Reads values["screen_time_today_ms"] and compares against minutes. */
    @Serializable
    @SerialName("screen_time")
    data class ScreenTime(
        val op: CmpOp,
        val minutes: Int,
    ) : Condition

    /** An audio output device (headset, USB, BT) is connected. Reads values["headphones_connected"]. */
    @Serializable
    @SerialName("headphones_connected")
    data class HeadphonesConnected(
        val connected: Boolean,
    ) : Condition

    /** Data Saver is restricting background data. Reads values["data_saver"]. */
    @Serializable
    @SerialName("data_saver_on")
    data class DataSaverOn(
        val on: Boolean,
    ) : Condition

    /** Master auto-sync is enabled. Reads values["auto_sync"]. */
    @Serializable
    @SerialName("auto_sync_on")
    data class AutoSyncOn(
        val on: Boolean,
    ) : Condition

    /** Auto-rotate is enabled. Reads values["auto_rotate"]. */
    @Serializable
    @SerialName("auto_rotate_on")
    data class AutoRotateOn(
        val on: Boolean,
    ) : Condition

    /** Stream volume level. Reads values["volume_<stream>"] (0..max). */
    @Serializable
    @SerialName("volume_level")
    data class VolumeLevel(
        val stream: VolumeStream,
        val op: CmpOp,
        val level: Int,
    ) : Condition

    /** Screen has been off for the given duration. Reads values["screen_off_since_ms"]. */
    @Serializable
    @SerialName("screen_off_for")
    data class ScreenOffFor(
        val op: CmpOp,
        val minutes: Int,
    ) : Condition

    /** Battery is charging from the given source. Reads values["charging_source"]. */
    @Serializable
    @SerialName("charging_source")
    data class ChargingSource(
        val source: ChargerSource,
    ) : Condition

    /** Battery temperature in Celsius. Reads values["battery_temp_c"]. */
    @Serializable
    @SerialName("battery_temp")
    data class BatteryTemp(
        val op: CmpOp,
        val celsius: Double,
    ) : Condition

    /**
     * Device thermal status. Reads values["thermal_status"] as the
     * PowerManager.THERMAL_STATUS_* ordinal (0=none .. 6=shutdown).
     */
    @Serializable
    @SerialName("thermal_level")
    data class ThermalLevel(
        val op: CmpOp,
        val level: Int,
    ) : Condition

    /**
     * Generic boolean state check. Reads state.values[key].
     * Use StateKeys constants for key names.
     */
    @Serializable
    @SerialName("boolean_state")
    data class BooleanState(
        val key: String,
        val on: Boolean,
    ) : Condition

    /**
     * Generic numeric state check. Reads state.values[key] as a number.
     * Use StateKeys constants for key names.
     */
    @Serializable
    @SerialName("numeric_state")
    data class NumericState(
        val key: String,
        val op: CmpOp,
        val value: Double,
    ) : Condition

    /**
     * Device is currently within radiusM of (lat, lng).
     * Requires a location provider that populates values["lat"] and values["lng"].
     */
    @Serializable
    @SerialName("at_location")
    data class AtLocation(
        val lat: Double,
        val lng: Double,
        val radiusM: Double,
    ) : Condition

    /**
     * A calendar event is currently ongoing and its title contains titleMatch.
     * The state provider populates values["active_events"] with a pipe-separated
     * list of event titles.
     */
    @Serializable
    @SerialName("event_active")
    data class EventActive(
        val titleMatch: String,
    ) : Condition

    /**
     * An app currently has a visible notification. The state provider populates
     * values["active_notifications"] as semicolon-separated "pkg/title/text" entries.
     */
    @Serializable
    @SerialName("notification_present")
    data class NotificationPresent(
        val pkg: String,
        val titleMatch: String,
    ) : Condition

    /** Compares a user-defined variable (`values["var_<name>"]`) against [expected]. */
    @Serializable
    @SerialName("variable_compare")
    data class VariableCompare(
        val name: String,
        val op: CmpOp = CmpOp.EQ,
        val expected: String = "",
    ) : Condition

    /** Active network is metered or unmetered. Reads values["network_metered"]. */
    @Serializable
    @SerialName("network_metered")
    data class NetworkMetered(
        val metered: Boolean = true,
    ) : Condition

    @Serializable
    @SerialName("and")
    data class And(
        val all: List<Condition>,
    ) : Condition

    @Serializable
    @SerialName("or")
    data class Or(
        val any: List<Condition>,
    ) : Condition

    @Serializable
    @SerialName("not")
    data class Not(
        val cond: Condition,
    ) : Condition
}

@Serializable
enum class CallState { IDLE, INCOMING, ACTIVE, ENDED }
