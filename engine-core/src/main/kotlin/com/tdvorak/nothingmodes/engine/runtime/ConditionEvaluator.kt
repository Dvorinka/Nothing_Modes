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

/** Single evaluated condition leaf for diagnostics and failure reporting. */
data class ConditionCheck(
    val label: String,
    val actual: String,
    val result: ConditionEvaluator.Result,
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
            is Condition.VariableCompare -> evaluateVariableCompare(condition, state)
            is Condition.NetworkMetered -> evaluateBooleanValue(condition.metered, "network_metered", state)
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

    private fun evaluateVariableCompare(
        condition: Condition.VariableCompare,
        state: DeviceState,
    ): Result {
        val raw = state.values["$VARIABLE_STATE_PREFIX${condition.name}"] ?: return Result.STATE_UNAVAILABLE
        val actualNum = raw.toDoubleOrNull()
        val expectedNum = condition.expected.toDoubleOrNull()
        if (actualNum != null && expectedNum != null && condition.op != CmpOp.CONTAINS) {
            return compareNumeric(condition.op, actualNum, expectedNum)
        }
        return when (condition.op) {
            CmpOp.EQ -> if (raw.equals(condition.expected, ignoreCase = true)) Result.MET else Result.NOT_MET
            CmpOp.NEQ -> if (!raw.equals(condition.expected, ignoreCase = true)) Result.MET else Result.NOT_MET
            CmpOp.CONTAINS -> if (raw.contains(condition.expected, ignoreCase = true)) Result.MET else Result.NOT_MET
            else -> Result.STATE_UNAVAILABLE
        }
    }

    /** Flattens a condition tree into leaf diagnostics with observed device values. */
    fun evaluateLeaves(
        condition: Condition,
        state: DeviceState,
    ): List<ConditionCheck> =
        when (condition) {
            is Condition.And -> condition.all.flatMap { evaluateLeaves(it, state) }
            is Condition.Or -> condition.any.flatMap { evaluateLeaves(it, state) }
            is Condition.Not -> {
                val res = result(condition, state)
                val inner = evaluateLeaves(condition.cond, state)
                val actual =
                    if (inner.size == 1) {
                        inner.single().actual
                    } else {
                        res.name.lowercase()
                    }
                listOf(
                    ConditionCheck(
                        label = "not (${conditionLabel(condition.cond)})",
                        actual = actual,
                        result = res,
                    ),
                )
            }
            else ->
                listOf(
                    ConditionCheck(
                        label = conditionLabel(condition),
                        actual = actualValue(condition, state),
                        result = result(condition, state),
                    ),
                )
        }

    /** Human-readable summary of failing or unavailable leaves for audit logs. */
    fun explainFailure(
        condition: Condition,
        state: DeviceState,
    ): String {
        val failing = evaluateLeaves(condition, state).filter { it.result != Result.MET }
        if (failing.isEmpty()) return ""
        return failing.take(3).joinToString("; ") { check ->
            val tag = if (check.result == Result.STATE_UNAVAILABLE) "unavailable" else "got ${check.actual}"
            "${check.label} ($tag)"
        } + if (failing.size > 3) "; +${failing.size - 3} more" else ""
    }

    private fun conditionLabel(condition: Condition): String =
        when (condition) {
            is Condition.TimeWindow -> "time ${condition.startLocal}-${condition.endLocal}"
            is Condition.DayOfWeekCondition -> "days ${condition.days.joinToString(",") { it.wireName }}"
            is Condition.BatteryLevel -> "battery ${opSymbol(condition.op)} ${condition.level}%"
            is Condition.Charging -> if (condition.isCharging) "charging" else "not charging"
            is Condition.WifiConnected -> condition.ssid?.let { "wifi = $it" } ?: "wifi connected"
            is Condition.BluetoothConnected -> condition.deviceName?.let { "bt = $it" } ?: "bt connected"
            is Condition.ScreenStateCondition -> "screen ${condition.state.name.lowercase()}"
            is Condition.CurrentModeActive -> "mode ${condition.modeId} active"
            is Condition.AppInForeground -> "app ${condition.pkg}"
            is Condition.DarkModeActive -> if (condition.active) "dark mode on" else "dark mode off"
            is Condition.PowerSaving -> if (condition.on) "power saver on" else "power saver off"
            is Condition.MediaPlaying -> if (condition.playing) "media playing" else "media stopped"
            is Condition.OrientationIs -> "orientation ${condition.orientation.name.lowercase()}"
            is Condition.RingerMode -> "ringer ${condition.mode}"
            is Condition.AirplaneModeOn -> if (condition.on) "airplane on" else "airplane off"
            is Condition.NfcEnabled -> if (condition.enabled) "nfc on" else "nfc off"
            is Condition.LocationEnabled -> if (condition.enabled) "location on" else "location off"
            is Condition.CallStateCondition -> "call ${condition.state.name.lowercase()}"
            is Condition.AlarmRinging -> condition.titleMatch?.let { "alarm '$it'" } ?: "alarm ringing"
            is Condition.ScreenTime -> "screen time ${opSymbol(condition.op)} ${condition.minutes}m"
            is Condition.HeadphonesConnected -> if (condition.connected) "headphones on" else "headphones off"
            is Condition.DataSaverOn -> if (condition.on) "data saver on" else "data saver off"
            is Condition.AutoSyncOn -> if (condition.on) "auto sync on" else "auto sync off"
            is Condition.AutoRotateOn -> if (condition.on) "auto rotate on" else "auto rotate off"
            is Condition.VolumeLevel -> "${condition.stream.name.lowercase()} vol ${opSymbol(condition.op)} ${condition.level}"
            is Condition.ScreenOffFor -> "screen off ${opSymbol(condition.op)} ${condition.minutes}m"
            is Condition.ChargingSource -> "charger ${condition.source.name.lowercase()}"
            is Condition.BatteryTemp -> "battery temp ${opSymbol(condition.op)} ${condition.celsius}C"
            is Condition.ThermalLevel -> "thermal ${opSymbol(condition.op)} ${condition.level}"
            is Condition.BooleanState -> "${condition.key} = ${condition.on}"
            is Condition.NumericState -> "${condition.key} ${opSymbol(condition.op)} ${condition.value}"
            is Condition.AtLocation -> "within ${condition.radiusM.toInt()}m"
            is Condition.EventActive -> "event '${condition.titleMatch}'"
            is Condition.NotificationPresent -> "notif ${condition.pkg}"
            is Condition.VariableCompare -> "var ${condition.name} ${opSymbol(condition.op)} ${condition.expected}"
            is Condition.NetworkMetered -> if (condition.metered) "network metered" else "network unmetered"
            is Condition.And -> "all of ${condition.all.size}"
            is Condition.Or -> "any of ${condition.any.size}"
            is Condition.Not -> "not"
        }

    private fun actualValue(
        condition: Condition,
        state: DeviceState,
    ): String =
        when (condition) {
            is Condition.TimeWindow -> {
                val zone = runCatching { ZoneId.of(condition.tz) }.getOrNull()
                if (zone == null) {
                    "invalid tz"
                } else {
                    ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(state.now), zone).toLocalTime()
                        .format(DateTimeFormatter.ofPattern("HH:mm"))
                }
            }
            is Condition.DayOfWeekCondition ->
                ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(state.now), ZoneId.systemDefault())
                    .dayOfWeek.name.lowercase().take(3)
            is Condition.BatteryLevel -> if (state.batteryLevel < 0) "unknown" else "${state.batteryLevel}%"
            is Condition.Charging -> if (state.isCharging) "charging" else "discharging"
            is Condition.WifiConnected -> if (!state.wifiConnected) "disconnected" else state.wifiSsid ?: "connected"
            is Condition.BluetoothConnected -> if (!state.bluetoothConnected) "disconnected" else state.bluetoothDeviceName ?: "connected"
            is Condition.ScreenStateCondition -> state.screenState.name.lowercase()
            is Condition.CurrentModeActive -> if (condition.modeId in state.activeModeIds) "active" else "inactive"
            is Condition.AppInForeground -> state.foregroundApp ?: "unknown"
            is Condition.DarkModeActive -> state.values["dark_mode"] ?: "unknown"
            is Condition.PowerSaving -> state.values["power_saving"] ?: "unknown"
            is Condition.MediaPlaying -> state.values["media_playing"] ?: "unknown"
            is Condition.OrientationIs -> state.values["orientation"] ?: "unknown"
            is Condition.RingerMode -> state.values["ringer_mode"] ?: "unknown"
            is Condition.AirplaneModeOn -> state.values["airplane_mode"] ?: "unknown"
            is Condition.NfcEnabled -> state.values["nfc_enabled"] ?: "unknown"
            is Condition.LocationEnabled -> state.values["location_enabled"] ?: "unknown"
            is Condition.CallStateCondition -> state.values["call_state"] ?: "unknown"
            is Condition.AlarmRinging -> state.values["alarm_ringing"] ?: "unknown"
            is Condition.ScreenTime ->
                state.values["screen_time_today_ms"]?.toLongOrNull()?.let { "${it / 60_000}m" } ?: "unknown"
            is Condition.HeadphonesConnected -> state.values["headphones_connected"] ?: "unknown"
            is Condition.DataSaverOn -> state.values["data_saver"] ?: "unknown"
            is Condition.AutoSyncOn -> state.values["auto_sync"] ?: "unknown"
            is Condition.AutoRotateOn -> state.values["auto_rotate"] ?: "unknown"
            is Condition.VolumeLevel -> state.values["volume_${condition.stream.name.lowercase()}"] ?: "unknown"
            is Condition.ScreenOffFor -> {
                val offSince = state.values["screen_off_since_ms"]?.toLongOrNull()
                when {
                    state.screenState == ScreenState.ON -> "0m"
                    offSince == null -> "unknown"
                    else -> "${((state.now - offSince).coerceAtLeast(0) / 60_000)}m"
                }
            }
            is Condition.ChargingSource -> state.values["charging_source"] ?: "unknown"
            is Condition.BatteryTemp -> state.values["battery_temp_c"]?.let { "${it}C" } ?: "unknown"
            is Condition.ThermalLevel -> state.values["thermal_status"] ?: "unknown"
            is Condition.BooleanState -> state.values[condition.key] ?: "unknown"
            is Condition.NumericState -> state.values[condition.key] ?: "unknown"
            is Condition.AtLocation -> {
                val lat = state.values[StateKeys.LAT]?.toDoubleOrNull()
                val lng = state.values[StateKeys.LNG]?.toDoubleOrNull()
                if (lat == null || lng == null) {
                    "unknown"
                } else {
                    "${haversineMeters(lat, lng, condition.lat, condition.lng).toInt()}m away"
                }
            }
            is Condition.EventActive -> state.values[StateKeys.ACTIVE_EVENTS]?.ifBlank { "none" } ?: "unknown"
            is Condition.NotificationPresent -> state.values[StateKeys.ACTIVE_NOTIFICATIONS]?.ifBlank { "none" } ?: "unknown"
            is Condition.VariableCompare -> state.values["$VARIABLE_STATE_PREFIX${condition.name}"] ?: "unset"
            is Condition.NetworkMetered -> state.values["network_metered"] ?: "unknown"
            is Condition.And, is Condition.Or, is Condition.Not -> result(condition, state).name.lowercase()
        }

    private fun opSymbol(op: CmpOp): String =
        when (op) {
            CmpOp.EQ -> "="
            CmpOp.NEQ -> "!="
            CmpOp.GT -> ">"
            CmpOp.LT -> "<"
            CmpOp.GTE -> ">="
            CmpOp.LTE -> "<="
            CmpOp.CONTAINS -> "contains"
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
