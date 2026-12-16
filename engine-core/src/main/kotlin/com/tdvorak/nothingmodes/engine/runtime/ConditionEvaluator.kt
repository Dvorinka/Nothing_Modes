package com.tdvorak.nothingmodes.engine.runtime

import com.tdvorak.nothingmodes.engine.model.CmpOp
import com.tdvorak.nothingmodes.engine.model.Condition
import com.tdvorak.nothingmodes.engine.model.DayOfWeek
import com.tdvorak.nothingmodes.engine.model.ScreenState
import com.tdvorak.nothingmodes.engine.model.StateKeys
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import java.time.DayOfWeek as JavaDayOfWeek

/** Snapshot of device state for condition evaluation. */
data class DeviceState(
    val batteryLevel: Int = -1,
    val isCharging: Boolean = false,
    val wifiConnected: Boolean = false,
    val wifiSsid: String? = null,
    val bluetoothConnected: Boolean = false,
    val bluetoothDeviceName: String? = null,
    val screenState: ScreenState = ScreenState.OFF,
    val foregroundApp: String? = null,
    val activeModeIds: Set<String> = emptySet(),
    val values: Map<String, String> = emptyMap(),
    val now: Long = System.currentTimeMillis(),
)

/** Evaluates conditions against device state. */
class ConditionEvaluator {
    enum class Result { MET, NOT_MET, STATE_UNAVAILABLE }

    fun result(
        condition: Condition,
        state: DeviceState,
    ): Result =
        when (condition) {
            is Condition.TimeWindow -> evaluateTimeWindow(condition, state)
            is Condition.DayOfWeekCondition -> evaluateDayOfWeek(condition, state)
            is Condition.BatteryLevel -> evaluateBatteryLevel(condition, state)
            is Condition.Charging -> evaluateCharging(condition, state)
            is Condition.WifiConnected -> evaluateWifi(condition, state)
            is Condition.BluetoothConnected -> evaluateBluetooth(condition, state)
            is Condition.ScreenStateCondition -> evaluateScreenState(condition, state)
            is Condition.CurrentModeActive -> evaluateCurrentMode(condition, state)
            is Condition.AppInForeground -> evaluateAppInForeground(condition, state)
            is Condition.DarkModeActive -> evaluateDarkMode(condition, state)
            is Condition.PowerSaving -> evaluatePowerSaving(condition, state)
            is Condition.MediaPlaying -> evaluateMediaPlaying(condition, state)
            is Condition.OrientationIs -> evaluateOrientation(condition, state)
            is Condition.RingerMode -> evaluateRingerMode(condition, state)
            is Condition.AirplaneModeOn -> evaluateBooleanValue(condition.on, "airplane_mode", state)
            is Condition.NfcEnabled -> evaluateBooleanValue(condition.enabled, "nfc_enabled", state)
            is Condition.LocationEnabled -> evaluateBooleanValue(condition.enabled, "location_enabled", state)
            is Condition.CallStateCondition -> evaluateCallState(condition, state)
            is Condition.AlarmRinging -> evaluateAlarmRinging(condition, state)
            is Condition.ScreenTime -> evaluateScreenTime(condition, state)
            is Condition.HeadphonesConnected -> evaluateBooleanValue(condition.connected, "headphones_connected", state)
            is Condition.DataSaverOn -> evaluateBooleanValue(condition.on, "data_saver", state)
            is Condition.AutoSyncOn -> evaluateBooleanValue(condition.on, "auto_sync", state)
            is Condition.AutoRotateOn -> evaluateBooleanValue(condition.on, "auto_rotate", state)
            is Condition.VolumeLevel -> evaluateVolumeLevel(condition, state)
            is Condition.ScreenOffFor -> evaluateScreenOffFor(condition, state)
            is Condition.ChargingSource -> evaluateChargingSource(condition, state)
            is Condition.BatteryTemp -> evaluateBatteryTemp(condition, state)
            is Condition.ThermalLevel -> evaluateThermalLevel(condition, state)
            is Condition.BooleanState -> evaluateBooleanState(condition, state)
            is Condition.NumericState -> evaluateNumericState(condition, state)
            is Condition.AtLocation -> evaluateAtLocation(condition, state)
            is Condition.EventActive -> evaluateEventActive(condition, state)
            is Condition.NotificationPresent -> evaluateNotificationPresent(condition, state)
            is Condition.And -> {
                val results = condition.all.map { result(it, state) }
                when {
                    results.any { it == Result.STATE_UNAVAILABLE } -> Result.STATE_UNAVAILABLE
                    results.all { it == Result.MET } -> Result.MET
                    else -> Result.NOT_MET
                }
            }
            is Condition.Or -> {
                val results = condition.any.map { result(it, state) }
                when {
                    results.all { it == Result.NOT_MET } -> Result.NOT_MET
                    results.any { it == Result.MET } -> Result.MET
                    else -> Result.STATE_UNAVAILABLE
                }
            }
            is Condition.Not ->
                when (result(condition.cond, state)) {
                    Result.MET -> Result.NOT_MET
                    Result.NOT_MET -> Result.MET
                    Result.STATE_UNAVAILABLE -> Result.STATE_UNAVAILABLE
                }
        }

    private fun evaluateTimeWindow(
        condition: Condition.TimeWindow,
        state: DeviceState,
    ): Result {
        val zone =
            runCatching { ZoneId.of(condition.tz) }.getOrNull()
                ?: return Result.STATE_UNAVAILABLE
        val now = ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(state.now), zone)
        val start = parseTime(condition.startLocal) ?: return Result.STATE_UNAVAILABLE
        val end = parseTime(condition.endLocal) ?: return Result.STATE_UNAVAILABLE
        val current = now.toLocalTime()
        val inWindow =
            if (start <= end) {
                current >= start && current < end
            } else {
                current >= start || current < end
            }
        return if (inWindow) Result.MET else Result.NOT_MET
    }

    /** Parses "HH:mm" or "H:mm" leniently. */
    private fun parseTime(text: String): LocalTime? =
        runCatching {
            LocalTime.parse(text.padStart(5, '0'), DateTimeFormatter.ofPattern("HH:mm"))
        }.getOrNull()

    private fun evaluateDayOfWeek(
        condition: Condition.DayOfWeekCondition,
        state: DeviceState,
    ): Result {
        val zone = ZoneId.systemDefault()
        val now = ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(state.now), zone)
        val mapped =
            when (now.dayOfWeek) {
                JavaDayOfWeek.MONDAY -> DayOfWeek.MONDAY
                JavaDayOfWeek.TUESDAY -> DayOfWeek.TUESDAY
                JavaDayOfWeek.WEDNESDAY -> DayOfWeek.WEDNESDAY
                JavaDayOfWeek.THURSDAY -> DayOfWeek.THURSDAY
                JavaDayOfWeek.FRIDAY -> DayOfWeek.FRIDAY
                JavaDayOfWeek.SATURDAY -> DayOfWeek.SATURDAY
                JavaDayOfWeek.SUNDAY -> DayOfWeek.SUNDAY
            }
        return if (mapped in condition.days) Result.MET else Result.NOT_MET
    }

    private fun compareNumeric(
        op: CmpOp,
        actual: Long,
        threshold: Long,
    ): Result =
        when (op) {
            CmpOp.EQ -> if (actual == threshold) Result.MET else Result.NOT_MET
            CmpOp.NEQ -> if (actual != threshold) Result.MET else Result.NOT_MET
            CmpOp.GT -> if (actual > threshold) Result.MET else Result.NOT_MET
            CmpOp.LT -> if (actual < threshold) Result.MET else Result.NOT_MET
            CmpOp.GTE -> if (actual >= threshold) Result.MET else Result.NOT_MET
            CmpOp.LTE -> if (actual <= threshold) Result.MET else Result.NOT_MET
            CmpOp.CONTAINS -> Result.STATE_UNAVAILABLE
        }

    private fun compareNumeric(
        op: CmpOp,
        actual: Double,
        threshold: Double,
    ): Result =
        when (op) {
            CmpOp.EQ -> if (actual == threshold) Result.MET else Result.NOT_MET
            CmpOp.NEQ -> if (actual != threshold) Result.MET else Result.NOT_MET
            CmpOp.GT -> if (actual > threshold) Result.MET else Result.NOT_MET
            CmpOp.LT -> if (actual < threshold) Result.MET else Result.NOT_MET
            CmpOp.GTE -> if (actual >= threshold) Result.MET else Result.NOT_MET
            CmpOp.LTE -> if (actual <= threshold) Result.MET else Result.NOT_MET
            CmpOp.CONTAINS -> Result.STATE_UNAVAILABLE
        }

    private fun evaluateBatteryLevel(
        condition: Condition.BatteryLevel,
        state: DeviceState,
    ): Result {
        if (state.batteryLevel < 0) return Result.STATE_UNAVAILABLE
        return compareNumeric(condition.op, state.batteryLevel.toLong(), condition.level.toLong())
    }

    private fun evaluateScreenTime(
        condition: Condition.ScreenTime,
        state: DeviceState,
    ): Result {
        val actualMs = state.values["screen_time_today_ms"]?.toLongOrNull() ?: return Result.STATE_UNAVAILABLE
        return compareNumeric(condition.op, actualMs, condition.minutes.toLong() * 60_000)
    }

    private fun evaluateVolumeLevel(
        condition: Condition.VolumeLevel,
        state: DeviceState,
    ): Result {
        val key = "volume_${condition.stream.name.lowercase()}"
        val level = state.values[key]?.toLongOrNull() ?: return Result.STATE_UNAVAILABLE
        return compareNumeric(condition.op, level, condition.level.toLong())
    }

    private fun evaluateScreenOffFor(
        condition: Condition.ScreenOffFor,
        state: DeviceState,
    ): Result {
        val offSince =
            when {
                state.screenState == ScreenState.ON -> return compareNumeric(condition.op, 0L, condition.minutes.toLong() * 60_000)
                else -> state.values["screen_off_since_ms"]?.toLongOrNull() ?: return Result.STATE_UNAVAILABLE
            }
        val elapsed = (state.now - offSince).coerceAtLeast(0)
        return compareNumeric(condition.op, elapsed, condition.minutes.toLong() * 60_000)
    }

    private fun evaluateChargingSource(
        condition: Condition.ChargingSource,
        state: DeviceState,
    ): Result {
        val raw = state.values["charging_source"] ?: return Result.STATE_UNAVAILABLE
        return if (raw.trim().lowercase() == condition.source.name.lowercase()) Result.MET else Result.NOT_MET
    }

    private fun evaluateBatteryTemp(
        condition: Condition.BatteryTemp,
        state: DeviceState,
    ): Result {
        val temp = state.values["battery_temp_c"]?.toDoubleOrNull() ?: return Result.STATE_UNAVAILABLE
        return compareNumeric(condition.op, temp, condition.celsius)
    }

    private fun evaluateThermalLevel(
        condition: Condition.ThermalLevel,
        state: DeviceState,
    ): Result {
        val level = state.values["thermal_status"]?.toLongOrNull() ?: return Result.STATE_UNAVAILABLE
        return compareNumeric(condition.op, level, condition.level.toLong())
    }

    private fun evaluateCharging(
        condition: Condition.Charging,
        state: DeviceState,
    ): Result = if (state.isCharging == condition.isCharging) Result.MET else Result.NOT_MET

    private fun evaluateWifi(
        condition: Condition.WifiConnected,
        state: DeviceState,
    ): Result {
        if (!state.wifiConnected && condition.ssid == null) return Result.NOT_MET
        if (!state.wifiConnected) return Result.NOT_MET
        return if (condition.ssid == null || state.wifiSsid?.equals(condition.ssid, ignoreCase = true) == true) {
            Result.MET
        } else {
            Result.NOT_MET
        }
    }

    private fun evaluateBluetooth(
        condition: Condition.BluetoothConnected,
        state: DeviceState,
    ): Result {
        if (!state.bluetoothConnected) return Result.NOT_MET
        return if (condition.deviceName == null ||
            state.bluetoothDeviceName?.equals(condition.deviceName, ignoreCase = true) == true
        ) {
            Result.MET
        } else {
            Result.NOT_MET
        }
    }

    private fun evaluateScreenState(
        condition: Condition.ScreenStateCondition,
        state: DeviceState,
    ): Result = if (state.screenState == condition.state) Result.MET else Result.NOT_MET

    private fun evaluateCurrentMode(
        condition: Condition.CurrentModeActive,
        state: DeviceState,
    ): Result = if (condition.modeId in state.activeModeIds) Result.MET else Result.NOT_MET

    private fun evaluateAppInForeground(
        condition: Condition.AppInForeground,
        state: DeviceState,
    ): Result = if (state.foregroundApp == condition.pkg) Result.MET else Result.NOT_MET

    private fun evaluateDarkMode(
        condition: Condition.DarkModeActive,
        state: DeviceState,
    ): Result = evaluateBooleanValue(condition.active, "dark_mode", state)

    private fun evaluatePowerSaving(
        condition: Condition.PowerSaving,
        state: DeviceState,
    ): Result = evaluateBooleanValue(condition.on, "power_saving", state)

    private fun evaluateMediaPlaying(
        condition: Condition.MediaPlaying,
        state: DeviceState,
    ): Result = evaluateBooleanValue(condition.playing, "media_playing", state)

    private fun evaluateOrientation(
        condition: Condition.OrientationIs,
        state: DeviceState,
    ): Result {
        val raw = state.values["orientation"] ?: return Result.STATE_UNAVAILABLE
        return if (raw.trim().lowercase() == condition.orientation.name.lowercase()) {
            Result.MET
        } else {
            Result.NOT_MET
        }
    }

    private fun evaluateRingerMode(
        condition: Condition.RingerMode,
        state: DeviceState,
    ): Result {
        val raw = state.values["ringer_mode"] ?: return Result.STATE_UNAVAILABLE
        return if (raw.trim().lowercase() == condition.mode.trim().lowercase()) Result.MET else Result.NOT_MET
    }

    private fun evaluateBooleanValue(
        expected: Boolean,
        key: String,
        state: DeviceState,
    ): Result {
        val raw = state.values[key] ?: return Result.STATE_UNAVAILABLE
        val on = raw.trim().lowercase() in setOf("true", "1", "on", "yes")
        return if (on == expected) Result.MET else Result.NOT_MET
    }

    private fun evaluateCallState(
        condition: Condition.CallStateCondition,
        state: DeviceState,
    ): Result {
        val raw = state.values["call_state"] ?: return Result.STATE_UNAVAILABLE
        return if (raw.trim().lowercase() == condition.state.name.lowercase()) Result.MET else Result.NOT_MET
    }

    private fun evaluateBooleanState(
        condition: Condition.BooleanState,
        state: DeviceState,
    ): Result = evaluateBooleanValue(condition.on, condition.key, state)

    private fun evaluateNumericState(
        condition: Condition.NumericState,
        state: DeviceState,
    ): Result {
        val actual = state.values[condition.key]?.toDoubleOrNull() ?: return Result.STATE_UNAVAILABLE
        return compareNumeric(condition.op, actual, condition.value)
    }

    private fun evaluateAtLocation(
        condition: Condition.AtLocation,
        state: DeviceState,
    ): Result {
        val lat = state.values[StateKeys.LAT]?.toDoubleOrNull() ?: return Result.STATE_UNAVAILABLE
        val lng = state.values[StateKeys.LNG]?.toDoubleOrNull() ?: return Result.STATE_UNAVAILABLE
        // Fold fix accuracy into the radius — same policy as the geofence
        // gate: a borderline reading counts as inside so a jittery fix
        // can't flip the edge.
        val accuracy = state.values[StateKeys.LOCATION_ACCURACY]?.toDoubleOrNull() ?: 0.0
        return if (haversineMeters(lat, lng, condition.lat, condition.lng) - accuracy <= condition.radiusM) {
            Result.MET
        } else {
            Result.NOT_MET
        }
    }

    private fun evaluateEventActive(
        condition: Condition.EventActive,
        state: DeviceState,
    ): Result {
        val raw = state.values[StateKeys.ACTIVE_EVENTS] ?: return Result.STATE_UNAVAILABLE
        val match = condition.titleMatch.trim().lowercase()
        if (raw.isBlank() || match.isBlank()) return Result.NOT_MET
        val titles = raw.split("|").map { it.trim() }.filter { it.isNotBlank() }
        return if (titles.any { it.lowercase().contains(match) }) Result.MET else Result.NOT_MET
    }

    private fun evaluateNotificationPresent(
        condition: Condition.NotificationPresent,
        state: DeviceState,
    ): Result {
        val raw = state.values[StateKeys.ACTIVE_NOTIFICATIONS] ?: return Result.STATE_UNAVAILABLE
        if (raw.isBlank()) return Result.NOT_MET
        val targetPkg = condition.pkg.trim().lowercase()
        val targetTitle = condition.titleMatch.trim().lowercase()
        return raw
            .split(";")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .map { it.split("/", limit = 3) }
            .filter { it.size == 3 }
            .any {
                val pkg = it[0].trim().lowercase()
                val title = it[1].trim().lowercase()
                val text = it[2].trim().lowercase()
                pkg == targetPkg && (targetTitle.isBlank() || title.contains(targetTitle) || text.contains(targetTitle))
            }.let { if (it) Result.MET else Result.NOT_MET }
    }

    // ponytail: AlarmRinging only works if a RingingAlarmProvider is wired; otherwise the value is absent
    //          and the condition reports STATE_UNAVAILABLE. Upgrade by populating values["alarm_ringing"].
    private fun haversineMeters(
        lat1: Double,
        lng1: Double,
        lat2: Double,
        lng2: Double,
    ): Double {
        val r = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a =
            sin(dLat / 2).let { it * it } +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).let { it * it }
        return 2 * r * atan2(sqrt(a), sqrt(1 - a))
    }

    private fun evaluateAlarmRinging(
        condition: Condition.AlarmRinging,
        state: DeviceState,
    ): Result {
        val titles = state.values["alarm_ringing"] ?: return Result.STATE_UNAVAILABLE
        if (titles.isBlank()) return Result.NOT_MET
        val match = condition.titleMatch?.lowercase()
        return if (match == null || titles.split(",").any { it.trim().lowercase().contains(match) }) {
            Result.MET
        } else {
            Result.NOT_MET
        }
    }
}
