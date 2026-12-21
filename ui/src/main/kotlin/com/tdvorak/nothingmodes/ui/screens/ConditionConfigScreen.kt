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
import androidx.navigation.NavController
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
    val units = rememberUnits()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            NothingTopBar(
                title = "Configure Condition",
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
                                NothingEnumSelector(
                                    label = "Operator",
                                    value = c.op.name.enumLabel(),
                                    options = enumLabelList<CmpOp>(),
                                    onSelect = { op ->
                                        condition = c.copy(op = enumByLabel<CmpOp>(op))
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
                                    label = "Level (%)",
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
                                text = "Is charging",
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
                        NothingEnumSelector(
                            label = "Screen state",
                            value = c.state.name.enumLabel(),
                            options = enumLabelList<ScreenState>(),
                            onSelect = { state ->
                                condition = c.copy(state = enumByLabel<ScreenState>(state))
                            },
                        )
                    }

                    is Condition.WifiConnected -> {
                        NothingInput(
                            value = c.ssid ?: "",
                            onValueChange = { condition = c.copy(ssid = it.ifBlank { null }) },
                            label = "SSID (blank = any)",
                        )
                    }

                    is Condition.BluetoothConnected -> {
                        NothingInput(
                            value = c.deviceName ?: "",
                            onValueChange = { condition = c.copy(deviceName = it.ifBlank { null }) },
                            label = "Device name (blank = any)",
                        )
                    }

                    is Condition.TimeWindow -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                        ) {
                            com.tdvorak.nothingmodes.ui.components.NothingTimeField(
                                label = "Starts",
                                value = c.startLocal,
                                onValueChange = { condition = c.copy(startLocal = it) },
                                modifier = Modifier.weight(1f),
                            )
                            com.tdvorak.nothingmodes.ui.components.NothingTimeField(
                                label = "Ends",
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
                            label = "Mode ID",
                        )
                    }

                    is Condition.AppInForeground -> {
                        NothingInput(
                            value = c.pkg,
                            onValueChange = { condition = c.copy(pkg = it) },
                            label = "Package name",
                        )
                    }

                    is Condition.DarkModeActive -> {
                        BooleanRow(
                            label = "Dark mode active",
                            checked = c.active,
                            onChange = { condition = c.copy(active = it) },
                        )
                    }

                    is Condition.PowerSaving -> {
                        BooleanRow(
                            label = "Power saving on",
                            checked = c.on,
                            onChange = { condition = c.copy(on = it) },
                        )
                    }

                    is Condition.MediaPlaying -> {
                        BooleanRow(
                            label = "Media playing",
                            checked = c.playing,
                            onChange = { condition = c.copy(playing = it) },
                        )
                    }

                    is Condition.OrientationIs -> {
                        NothingEnumSelector(
                            label = "Orientation",
                            value = c.orientation.name.lowercase().replaceFirstChar { it.titlecase() },
                            options = listOf("Portrait", "Landscape"),
                            onSelect = {
                                condition =
                                    c.copy(
                                        orientation =
                                            if (it == "Landscape") {
                                                DeviceOrientation.LANDSCAPE
                                            } else {
                                                DeviceOrientation.PORTRAIT
                                            },
                                    )
                            },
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
                            label = "Airplane mode on",
                            checked = c.on,
                            onChange = { condition = c.copy(on = it) },
                        )
                    }

                    is Condition.NfcEnabled -> {
                        BooleanRow(
                            label = "NFC enabled",
                            checked = c.enabled,
                            onChange = { condition = c.copy(enabled = it) },
                        )
                    }

                    is Condition.LocationEnabled -> {
                        BooleanRow(
                            label = "Location enabled",
                            checked = c.enabled,
                            onChange = { condition = c.copy(enabled = it) },
                        )
                    }

                    is Condition.CallStateCondition -> {
                        CallState.entries.forEach { s ->
                            RadioOption(
                                text = s.name.enumLabel(),
                                selected = c.state == s,
                                onClick = { condition = c.copy(state = s) },
                            )
                        }
                    }

                    is Condition.AlarmRinging -> {
                        Text(
                            text = "Match alarm title (optional)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = NothingFonts.mono(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.xs))
                        NothingInput(
                            value = c.titleMatch ?: "",
                            onValueChange = { condition = c.copy(titleMatch = it.ifBlank { null }) },
                            label = "Title contains",
                            placeholder = "Leave blank for any alarm",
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
                                NothingEnumSelector(
                                    label = "Operator",
                                    value = c.op.name.enumLabel(),
                                    options = enumLabelList<CmpOp>(),
                                    onSelect = { op ->
                                        condition = c.copy(op = enumByLabel<CmpOp>(op))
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
                                    label = "Minutes",
                                )
                            }
                        }
                    }

                    is Condition.HeadphonesConnected -> {
                        BooleanRow(
                            label = "Connected",
                            checked = c.connected,
                            onChange = { condition = c.copy(connected = it) },
                        )
                    }

                    is Condition.DataSaverOn -> {
                        BooleanRow(
                            label = "Data saver on",
                            checked = c.on,
                            onChange = { condition = c.copy(on = it) },
                        )
                    }

                    is Condition.AutoSyncOn -> {
                        BooleanRow(
                            label = "Auto-sync on",
                            checked = c.on,
                            onChange = { condition = c.copy(on = it) },
                        )
                    }

                    is Condition.AutoRotateOn -> {
                        BooleanRow(
                            label = "Auto-rotate on",
                            checked = c.on,
                            onChange = { condition = c.copy(on = it) },
                        )
                    }

                    is Condition.VolumeLevel -> {
                        Column {
                            Text(
                                text = "Volume is tracked per channel — pick which one to check.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontFamily = NothingFonts.mono(),
                            )
                            Spacer(modifier = Modifier.height(NothingSpacing.xs))
                            NothingEnumSelector(
                                label = "Stream",
                                value = c.stream.name.enumLabel(),
                                options = enumLabelList<VolumeStream>(),
                                onSelect = { stream ->
                                    condition = c.copy(stream = enumByLabel<VolumeStream>(stream))
                                },
                            )
                            Spacer(modifier = Modifier.height(NothingSpacing.sm))
                            VolumePercentSlider(
                                stream = c.stream,
                                level = c.level,
                                onLevel = { level -> condition = c.copy(level = level) },
                            )
                            Spacer(modifier = Modifier.height(NothingSpacing.sm))
                            NothingEnumSelector(
                                label = "Operator",
                                value = c.op.name.enumLabel(),
                                options = enumLabelList<CmpOp>(),
                                onSelect = { op ->
                                    condition = c.copy(op = enumByLabel<CmpOp>(op))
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
                                NothingEnumSelector(
                                    label = "Operator",
                                    value = c.op.name.enumLabel(),
                                    options = enumLabelList<CmpOp>(),
                                    onSelect = { op ->
                                        condition = c.copy(op = enumByLabel<CmpOp>(op))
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
                                    label = "Minutes",
                                )
                            }
                        }
                    }

                    is Condition.ChargingSource -> {
                        NothingEnumSelector(
                            label = "Source",
                            value = c.source.name.enumLabel(),
                            options = enumLabelList<ChargerSource>(),
                            onSelect = { src ->
                                condition = c.copy(source = enumByLabel<ChargerSource>(src))
                            },
                            infoText =
                                ChargerSource.entries.joinToString("\n\n") {
                                    "${it.name.enumLabel()} — ${chargerSourceDescription(it)}."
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
                                NothingEnumSelector(
                                    label = "Operator",
                                    value = c.op.name.enumLabel(),
                                    options = enumLabelList<CmpOp>(),
                                    onSelect = { op ->
                                        condition = c.copy(op = enumByLabel<CmpOp>(op))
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
                            label = booleanStateLabel(c.key),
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
                            label = "Variable name",
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.sm))
                        NothingEnumSelector(
                            label = "Operator",
                            value = c.op.name.enumLabel(),
                            options = enumLabelList<CmpOp>(),
                            onSelect = { op -> condition = c.copy(op = enumByLabel<CmpOp>(op)) },
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.sm))
                        NothingInput(
                            value = c.expected,
                            onValueChange = { condition = c.copy(expected = it) },
                            label = "Expected value",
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
                            text = "Thermal level: 0 none · 1 light · 2 moderate · 3 severe · 4 critical · 5 emergency · 6 shutdown",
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
                                NothingEnumSelector(
                                    label = "Operator",
                                    value = c.op.name.enumLabel(),
                                    options = enumLabelList<CmpOp>(),
                                    onSelect = { op ->
                                        condition = c.copy(op = enumByLabel<CmpOp>(op))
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
                                    label = "Level",
                                )
                            }
                        }
                    }

                    else -> {
                        Text(
                            text = conditionDescription(condition, units),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = NothingFonts.mono(),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(NothingSpacing.xxxl))
                NothingPillButton(
                    text = "Done",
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
    val ops = remember { CmpOp.entries.map { it.name } }
    Column {
        NothingEnumSelector(
            label = "Operator",
            value = condition.op.name,
            options = ops,
            onSelect = { op ->
                runCatching { CmpOp.valueOf(op) }.getOrNull()?.let {
                    onChange(condition.copy(op = it))
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        NothingInput(
            value = condition.value.toString(),
            onValueChange = { text ->
                text.toDoubleOrNull()?.let { onChange(condition.copy(value = it)) }
            },
            label = "Value",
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
            label = "Latitude",
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        NothingInput(
            value = condition.lng.toString(),
            onValueChange = { text ->
                text.toDoubleOrNull()?.let { onChange(condition.copy(lng = it)) }
            },
            label = "Longitude",
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        NothingInput(
            value = units.distanceToInput(condition.radiusM),
            onValueChange = { text ->
                units.inputToDistance(text)?.let { onChange(condition.copy(radiusM = it)) }
            },
            label = "Radius (${units.distanceUnit})",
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
        label = "Title contains",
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
            label = "App package",
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        NothingInput(
            value = condition.titleMatch,
            onValueChange = { onChange(condition.copy(titleMatch = it)) },
            label = "Title contains (optional)",
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
