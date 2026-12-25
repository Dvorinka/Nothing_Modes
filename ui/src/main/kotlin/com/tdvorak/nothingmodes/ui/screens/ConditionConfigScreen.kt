package com.tdvorak.nothingmodes.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import com.tdvorak.nothingmodes.strings.R as StringsR
import com.tdvorak.nothingmodes.engine.model.CallState
import com.tdvorak.nothingmodes.engine.model.ChargerSource
import com.tdvorak.nothingmodes.engine.model.CmpOp
import com.tdvorak.nothingmodes.engine.model.Condition
import com.tdvorak.nothingmodes.engine.model.DeviceOrientation
import com.tdvorak.nothingmodes.engine.model.DayOfWeek
import com.tdvorak.nothingmodes.engine.model.ScreenState
import com.tdvorak.nothingmodes.engine.model.VolumeStream
import com.tdvorak.nothingmodes.ui.theme.NothingCardLarge
import com.tdvorak.nothingmodes.ui.theme.NothingEnumSelector
import com.tdvorak.nothingmodes.ui.theme.NothingTypedSelector
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingInput
import com.tdvorak.nothingmodes.ui.theme.NothingPillButton
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing
import com.tdvorak.nothingmodes.ui.theme.NothingToggle
import com.tdvorak.nothingmodes.ui.theme.NothingTopBar
import com.tdvorak.nothingmodes.ui.util.booleanStateLabel
import com.tdvorak.nothingmodes.ui.util.popBackStackOr
import com.tdvorak.nothingmodes.ui.util.rememberUnits
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Composable
fun ConditionConfigScreen(
    conditionJson: String,
    navController: NavController,
) {
    val initial =
        remember(conditionJson) {
            runCatching { Json.decodeFromString<Condition>(conditionJson) }.getOrNull()
                ?: Condition.BatteryLevel(CmpOp.LT, 20)
        }
    var condition by remember { mutableStateOf(initial) }
    val context = LocalContext.current
    val units = rememberUnits()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            NothingTopBar(
                title = stringResource(StringsR.string.cfg_condition_title),
                onBack = { navController.popBackStackOr("automations") },
            )
        },
    ) { padding ->
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(NothingSpacing.md),
        ) {
            NothingCardLarge(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
            ) {
                Spacer(modifier = Modifier.height(NothingSpacing.lg))

                when (val c = condition) {
                    is Condition.BatteryLevel -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement =
                                androidx.compose.foundation.layout.Arrangement
                                    .spacedBy(NothingSpacing.sm),
                        ) {
                            Box(modifier = Modifier.weight(0.35f)) {
                                NothingTypedSelector(
                                    label = stringResource(StringsR.string.cond_cfg_operator),
                                    selected = c.op,
                                    options = CmpOp.entries,
                                    optionLabel = { localizedEnumLabel(context, it) },
                                    onSelect = { op ->
                                        condition = c.copy(op = op)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            Box(modifier = Modifier.weight(0.65f)) {
                                NothingInput(
                                    value = c.level.toString(),
                                    onValueChange = { text ->
                                        condition = c.copy(level = text.toIntOrNull() ?: c.level)
                                    },
                                    label = stringResource(StringsR.string.cond_cfg_level_pct),
                                )
                            }
                        }
                    }

                    is Condition.Charging -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(StringsR.string.cond_cfg_is_charging),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontFamily = NothingFonts.mono(),
                            )
                            NothingToggle(
                                checked = c.isCharging,
                                onCheckedChange = { condition = c.copy(isCharging = it) },
                            )
                        }
                    }

                    is Condition.ScreenStateCondition -> {
                        NothingTypedSelector(
                            label = stringResource(StringsR.string.cond_cfg_screen_state),
                            selected = c.state,
                            options = ScreenState.entries,
                            optionLabel = { localizedEnumLabel(context, it) },
                            onSelect = { state ->
                                condition = c.copy(state = state)
                            },
                        )
                    }

                    is Condition.WifiConnected -> {
                        NothingInput(
                            value = c.ssid ?: "",
                            onValueChange = { condition = c.copy(ssid = it.ifBlank { null }) },
                            label = stringResource(StringsR.string.cond_cfg_ssid_any),
                        )
                    }

                    is Condition.BluetoothConnected -> {
                        NothingInput(
                            value = c.deviceName ?: "",
                            onValueChange = { condition = c.copy(deviceName = it.ifBlank { null }) },
                            label = stringResource(StringsR.string.cond_cfg_device_name_any),
                        )
                    }

                    is Condition.TimeWindow -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                        ) {
                            com.tdvorak.nothingmodes.ui.components.NothingTimeField(
                                label = stringResource(StringsR.string.cond_cfg_starts),
                                value = c.startLocal,
                                onValueChange = { condition = c.copy(startLocal = it) },
                                modifier = Modifier.weight(1f),
                            )
                            com.tdvorak.nothingmodes.ui.components.NothingTimeField(
                                label = stringResource(StringsR.string.cond_cfg_ends),
                                value = c.endLocal,
                                onValueChange = { condition = c.copy(endLocal = it) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Spacer(modifier = Modifier.height(NothingSpacing.sm))
                        com.tdvorak.nothingmodes.ui.components.NothingTimeZoneField(
                            value = c.tz,
                            onValueChange = { condition = c.copy(tz = it) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    is Condition.DayOfWeekCondition -> {
                        com.tdvorak.nothingmodes.ui.components.NothingDaySelector(
                            selected = c.days.toSet(),
                            onChange = { days ->
                                condition =
                                    c.copy(
                                        days = DayOfWeek.entries.filter { it in days },
                                    )
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    is Condition.CurrentModeActive -> {
                        NothingInput(
                            value = c.modeId,
                            onValueChange = { condition = c.copy(modeId = it) },
                            label = stringResource(StringsR.string.cond_cfg_mode_id),
                        )
                    }

                    is Condition.AppInForeground -> {
                        NothingInput(
                            value = c.pkg,
                            onValueChange = { condition = c.copy(pkg = it) },
                            label = stringResource(StringsR.string.cond_cfg_pkg_name),
                        )
                    }

                    is Condition.DarkModeActive -> {
                        BooleanRow(
                            label = stringResource(StringsR.string.cond_cfg_dark_active),
                            checked = c.active,
                            onChange = { condition = c.copy(active = it) },
                        )
                    }

                    is Condition.PowerSaving -> {
                        BooleanRow(
                            label = stringResource(StringsR.string.cond_cfg_power_saving_on),
                            checked = c.on,
                            onChange = { condition = c.copy(on = it) },
                        )
                    }

                    is Condition.MediaPlaying -> {
                        BooleanRow(
                            label = stringResource(StringsR.string.cond_cfg_media_playing),
                            checked = c.playing,
                            onChange = { condition = c.copy(playing = it) },
                        )
                    }

                    is Condition.OrientationIs -> {
                        NothingTypedSelector(
                            label = stringResource(StringsR.string.cfg_orientation),
                            selected = c.orientation,
                            options = listOf(DeviceOrientation.PORTRAIT, DeviceOrientation.LANDSCAPE),
                            optionLabel = {
                                stringResource(
                                    if (it == DeviceOrientation.LANDSCAPE) {
                                        StringsR.string.cfg_landscape
                                    } else {
                                        StringsR.string.cond_cfg_portrait
                                    },
                                )
                            },
                            onSelect = { condition = c.copy(orientation = it) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    is Condition.RingerMode -> {
                        RingerModeSelector(
                            mode = c.mode,
                            onChange = { condition = c.copy(mode = it) },
                        )
                    }

                    is Condition.AirplaneModeOn -> {
                        BooleanRow(
                            label = stringResource(StringsR.string.cond_cfg_airplane_on),
                            checked = c.on,
                            onChange = { condition = c.copy(on = it) },
                        )
                    }

                    is Condition.NfcEnabled -> {
                        BooleanRow(
                            label = stringResource(StringsR.string.cond_cfg_nfc_enabled),
                            checked = c.enabled,
                            onChange = { condition = c.copy(enabled = it) },
                        )
                    }

                    is Condition.LocationEnabled -> {
                        BooleanRow(
                            label = stringResource(StringsR.string.cond_cfg_location_enabled),
                            checked = c.enabled,
                            onChange = { condition = c.copy(enabled = it) },
                        )
                    }

                    is Condition.CallStateCondition -> {
                        CallState.entries.forEach { s ->
                            RadioOption(
                                text = localizedEnumLabel(context, s),
                                selected = c.state == s,
                                onClick = { condition = c.copy(state = s) },
                            )
                        }
                    }

                    is Condition.AlarmRinging -> {
                        Text(
                            text = stringResource(StringsR.string.cond_cfg_match_alarm_title),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = NothingFonts.mono(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.xs))
                        NothingInput(
                            value = c.titleMatch ?: "",
                            onValueChange = { condition = c.copy(titleMatch = it.ifBlank { null }) },
                            label = stringResource(StringsR.string.cond_cfg_title_contains),
                            placeholder = stringResource(StringsR.string.cond_cfg_alarm_ph),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    is Condition.ScreenTime -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement =
                                androidx.compose.foundation.layout.Arrangement
                                    .spacedBy(NothingSpacing.sm),
                        ) {
                            Box(modifier = Modifier.weight(0.35f)) {
                                NothingTypedSelector(
                                    label = stringResource(StringsR.string.cond_cfg_operator),
                                    selected = c.op,
                                    options = CmpOp.entries,
                                    optionLabel = { localizedEnumLabel(context, it) },
                                    onSelect = { op ->
                                        condition = c.copy(op = op)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            Box(modifier = Modifier.weight(0.65f)) {
                                NothingInput(
                                    value = c.minutes.toString(),
                                    onValueChange = { text ->
                                        condition = c.copy(minutes = text.toIntOrNull() ?: c.minutes)
                                    },
                                    label = stringResource(StringsR.string.cond_cfg_minutes),
                                )
                            }
                        }
                    }

                    is Condition.HeadphonesConnected -> {
                        BooleanRow(
                            label = stringResource(StringsR.string.state_connected),
                            checked = c.connected,
                            onChange = { condition = c.copy(connected = it) },
                        )
                    }

                    is Condition.DataSaverOn -> {
                        BooleanRow(
                            label = stringResource(StringsR.string.cond_cfg_data_saver_on),
                            checked = c.on,
                            onChange = { condition = c.copy(on = it) },
                        )
                    }

                    is Condition.AutoSyncOn -> {
                        BooleanRow(
                            label = stringResource(StringsR.string.cond_cfg_auto_sync_on),
                            checked = c.on,
                            onChange = { condition = c.copy(on = it) },
                        )
                    }

                    is Condition.AutoRotateOn -> {
                        BooleanRow(
                            label = stringResource(StringsR.string.cond_cfg_auto_rotate_on),
                            checked = c.on,
                            onChange = { condition = c.copy(on = it) },
                        )
                    }

                    is Condition.VolumeLevel -> {
                        Column {
                            Text(
                                text = stringResource(StringsR.string.cond_cfg_volume_hint),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontFamily = NothingFonts.mono(),
                            )
                            Spacer(modifier = Modifier.height(NothingSpacing.xs))
                            NothingTypedSelector(
                                label = stringResource(StringsR.string.cond_cfg_stream),
                                selected = c.stream,
                                options = VolumeStream.entries,
                                optionLabel = { localizedEnumLabel(context, it) },
                                onSelect = { stream ->
                                    condition = c.copy(stream = stream)
                                },
                            )
                            Spacer(modifier = Modifier.height(NothingSpacing.sm))
                            VolumePercentSlider(
                                stream = c.stream,
                                level = c.level,
                                onLevel = { level -> condition = c.copy(level = level) },
                            )
                            Spacer(modifier = Modifier.height(NothingSpacing.sm))
                            NothingTypedSelector(
                                label = stringResource(StringsR.string.cond_cfg_operator),
                                selected = c.op,
                                options = CmpOp.entries,
                                optionLabel = { localizedEnumLabel(context, it) },
                                onSelect = { op ->
                                    condition = c.copy(op = op)
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    is Condition.ScreenOffFor -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement =
                                androidx.compose.foundation.layout.Arrangement
                                    .spacedBy(NothingSpacing.sm),
                        ) {
                            Box(modifier = Modifier.weight(0.35f)) {
                                NothingTypedSelector(
                                    label = stringResource(StringsR.string.cond_cfg_operator),
                                    selected = c.op,
                                    options = CmpOp.entries,
                                    optionLabel = { localizedEnumLabel(context, it) },
                                    onSelect = { op ->
                                        condition = c.copy(op = op)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            Box(modifier = Modifier.weight(0.65f)) {
                                NothingInput(
                                    value = c.minutes.toString(),
                                    onValueChange = { text ->
                                        condition = c.copy(minutes = text.toIntOrNull() ?: c.minutes)
                                    },
                                    label = stringResource(StringsR.string.cond_cfg_minutes),
                                )
                            }
                        }
                    }

                    is Condition.ChargingSource -> {
                        NothingTypedSelector(
                            label = stringResource(StringsR.string.cond_cfg_source),
                            selected = c.source,
                            options = ChargerSource.entries,
                            optionLabel = { localizedEnumLabel(context, it) },
                            onSelect = { src ->
                                condition = c.copy(source = src)
                            },
                            infoText =
                                ChargerSource.entries.joinToString("\n\n") {
                                    "${localizedEnumLabel(context, it)} - ${localizedChargerSourceDescription(context, it)}."
                                },
                        )
                    }

                    is Condition.BatteryTemp -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement =
                                androidx.compose.foundation.layout.Arrangement
                                    .spacedBy(NothingSpacing.sm),
                        ) {
                            Box(modifier = Modifier.weight(0.35f)) {
                                NothingTypedSelector(
                                    label = stringResource(StringsR.string.cond_cfg_operator),
                                    selected = c.op,
                                    options = CmpOp.entries,
                                    optionLabel = { localizedEnumLabel(context, it) },
                                    onSelect = { op ->
                                        condition = c.copy(op = op)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            Box(modifier = Modifier.weight(0.65f)) {
                                NothingInput(
                                    value = units.tempToInput(c.celsius),
                                    onValueChange = { text ->
                                        condition = c.copy(celsius = units.inputToCelsius(text) ?: c.celsius)
                                    },
                                    label = units.tempUnit,
                                )
                            }
                        }
                    }

                    is Condition.BooleanState -> {
                        BooleanRow(
                            label = booleanStateLabel(c.key, context),
                            checked = c.on,
                            onChange = { condition = c.copy(on = it) },
                        )
                    }

                    is Condition.NumericState -> {
                        NumericStateScreenContent(
                            condition = c,
                            onChange = { condition = it },
                        )
                    }

                    is Condition.AtLocation -> {
                        AtLocationScreenContent(
                            condition = c,
                            onChange = { condition = it },
                        )
                    }

                    is Condition.EventActive -> {
                        EventActiveScreenContent(
                            condition = c,
                            onChange = { condition = it },
                        )
                    }

                    is Condition.NotificationPresent -> {
                        NotificationPresentScreenContent(
                            condition = c,
                            onChange = { condition = it },
                        )
                    }

                    is Condition.VariableCompare -> {
                        NothingInput(
                            value = c.name,
                            onValueChange = { condition = c.copy(name = it) },
                            label = stringResource(StringsR.string.cfg_variable_name),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.sm))
                        NothingTypedSelector(
                            label = stringResource(StringsR.string.cond_cfg_operator),
                            selected = c.op,
                            options = CmpOp.entries,
                            optionLabel = { localizedEnumLabel(context, it) },
                            onSelect = { op -> condition = c.copy(op = op) },
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.sm))
                        NothingInput(
                            value = c.expected,
                            onValueChange = { condition = c.copy(expected = it) },
                            label = stringResource(StringsR.string.cond_cfg_expected_value),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    is Condition.NetworkMetered -> {
                        NothingToggle(
                            checked = c.metered,
                            onCheckedChange = { condition = c.copy(metered = it) },
                        )
                    }

                    is Condition.ThermalLevel -> {
                        Text(
                            text = stringResource(StringsR.string.cond_cfg_thermal_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = NothingFonts.mono(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.xs))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement =
                                androidx.compose.foundation.layout.Arrangement
                                    .spacedBy(NothingSpacing.sm),
                        ) {
                            Box(modifier = Modifier.weight(0.35f)) {
                                NothingTypedSelector(
                                    label = stringResource(StringsR.string.cond_cfg_operator),
                                    selected = c.op,
                                    options = CmpOp.entries,
                                    optionLabel = { localizedEnumLabel(context, it) },
                                    onSelect = { op ->
                                        condition = c.copy(op = op)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            Box(modifier = Modifier.weight(0.65f)) {
                                NothingInput(
                                    value = c.level.toString(),
                                    onValueChange = { text ->
                                        condition = c.copy(level = text.toIntOrNull() ?: c.level)
                                    },
                                    label = stringResource(StringsR.string.cond_cfg_level),
                                )
                            }
                        }
                    }

                    else -> {
                        Text(
                            text = localizedConditionDescription(context, condition, units),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = NothingFonts.mono(),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(NothingSpacing.xxxl))
                NothingPillButton(
                    text = stringResource(StringsR.string.action_done),
                    onClick = {
                        val result = Json.encodeToString(condition)
                        navController.previousBackStackEntry
                            ?.savedStateHandle
                            ?.set("condition_config_result", result)
                        navController.popBackStack()
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun BooleanRow(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable { onChange(!checked) }
                .padding(vertical = NothingSpacing.sm),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontFamily = NothingFonts.mono(),
        )
        NothingToggle(
            checked = checked,
            onCheckedChange = onChange,
        )
    }
}

@Composable
private fun NumericStateScreenContent(
    condition: Condition.NumericState,
    onChange: (Condition.NumericState) -> Unit,
) {
    val context = LocalContext.current
    Column {
        NothingTypedSelector(
            label = stringResource(StringsR.string.cond_cfg_operator),
            selected = condition.op,
            options = CmpOp.entries,
            optionLabel = { localizedEnumLabel(context, it) },
            onSelect = { onChange(condition.copy(op = it)) },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        NothingInput(
            value = condition.value.toString(),
            onValueChange = { text ->
                text.toDoubleOrNull()?.let { onChange(condition.copy(value = it)) }
            },
            label = stringResource(StringsR.string.cond_cfg_value),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun AtLocationScreenContent(
    condition: Condition.AtLocation,
    onChange: (Condition.AtLocation) -> Unit,
) {
    val units = rememberUnits()
    Column {
        NothingInput(
            value = condition.lat.toString(),
            onValueChange = { text ->
                text.toDoubleOrNull()?.let { onChange(condition.copy(lat = it)) }
            },
            label = stringResource(StringsR.string.cond_cfg_lat),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        NothingInput(
            value = condition.lng.toString(),
            onValueChange = { text ->
                text.toDoubleOrNull()?.let { onChange(condition.copy(lng = it)) }
            },
            label = stringResource(StringsR.string.cond_cfg_lng),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        NothingInput(
            value = units.distanceToInput(condition.radiusM),
            onValueChange = { text ->
                units.inputToDistance(text)?.let { onChange(condition.copy(radiusM = it)) }
            },
            label = stringResource(StringsR.string.cond_cfg_radius_unit, units.distanceUnit),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun EventActiveScreenContent(
    condition: Condition.EventActive,
    onChange: (Condition.EventActive) -> Unit,
) {
    NothingInput(
        value = condition.titleMatch,
        onValueChange = { onChange(condition.copy(titleMatch = it)) },
        label = stringResource(StringsR.string.cond_cfg_title_contains),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun NotificationPresentScreenContent(
    condition: Condition.NotificationPresent,
    onChange: (Condition.NotificationPresent) -> Unit,
) {
    Column {
        NothingInput(
            value = condition.pkg,
            onValueChange = { onChange(condition.copy(pkg = it)) },
            label = stringResource(StringsR.string.cond_cfg_app_package),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        NothingInput(
            value = condition.titleMatch,
            onValueChange = { onChange(condition.copy(titleMatch = it)) },
            label = stringResource(StringsR.string.cond_cfg_title_contains_opt),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
