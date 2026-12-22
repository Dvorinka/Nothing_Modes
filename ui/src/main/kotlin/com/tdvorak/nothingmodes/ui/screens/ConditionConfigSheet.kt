package com.tdvorak.nothingmodes.ui.screens

import com.tdvorak.nothingmodes.ui.theme.SpaceGrotesk
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.tdvorak.nothingmodes.engine.model.CallState
import com.tdvorak.nothingmodes.engine.model.ChargerSource
import com.tdvorak.nothingmodes.engine.model.CmpOp
import com.tdvorak.nothingmodes.engine.model.Condition
import com.tdvorak.nothingmodes.engine.model.DayOfWeek
import com.tdvorak.nothingmodes.engine.model.DeviceOrientation
import com.tdvorak.nothingmodes.engine.model.ScreenState
import com.tdvorak.nothingmodes.engine.model.VolumeStream
import com.tdvorak.nothingmodes.ui.theme.NothingBottomActionBar
import com.tdvorak.nothingmodes.ui.theme.NothingDragHandle
import com.tdvorak.nothingmodes.ui.theme.NothingEnumSelector
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingInput
import com.tdvorak.nothingmodes.ui.theme.NothingRadio
import com.tdvorak.nothingmodes.ui.theme.NothingShapes
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing
import com.tdvorak.nothingmodes.ui.theme.NothingToggle
import com.tdvorak.nothingmodes.engine.runtime.AutomationStore
import com.tdvorak.nothingmodes.ui.util.booleanStateLabel
import com.tdvorak.nothingmodes.ui.util.numericStateLabel
import com.tdvorak.nothingmodes.ui.util.rememberUnits
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Lets plain composables reach the mode list without a ViewModel. */
@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface ConditionSheetEntryPoint {
    fun automationStore(): AutomationStore
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConditionConfigSheet(
    condition: Condition,
    onDone: (Condition) -> Unit,
    onDismiss: () -> Unit,
) {
    var current by remember(condition) { mutableStateOf(condition) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val units = rememberUnits()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = NothingShapes.sheet,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
        scrimColor = Color.Black.copy(alpha = 0.8f),
        dragHandle = { NothingDragHandle() },
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(NothingSpacing.md)
                    .padding(bottom = NothingSpacing.xl)
                    .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = conditionTitle(condition),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontFamily = SpaceGrotesk,
            )
            Text(
                text = conditionTypeDescription(condition),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = NothingFonts.mono(),
                modifier = Modifier.padding(bottom = NothingSpacing.md),
            )

            when (val c = current) {
                is Condition.BatteryLevel ->
                    BatteryLevelSheetContent(
                        condition = c,
                        onChange = { current = it },
                    )

                is Condition.Charging ->
                    ChargingSheetContent(
                        condition = c,
                        onChange = { current = it },
                    )

                is Condition.ScreenStateCondition ->
                    ScreenStateSheetContent(
                        condition = c,
                        onChange = { current = it },
                    )

                is Condition.WifiConnected ->
                    SsidSheetContent(
                        ssid = c.ssid ?: "",
                        onChange = { current = c.copy(ssid = it.ifBlank { null }) },
                    )

                is Condition.BluetoothConnected ->
                    DeviceNameSheetContent(
                        name = c.deviceName ?: "",
                        onChange = { current = c.copy(deviceName = it.ifBlank { null }) },
                    )

                is Condition.AppInForeground ->
                    PackageSheetContent(
                        pkg = c.pkg,
                        onChange = { current = c.copy(pkg = it) },
                    )

                is Condition.CurrentModeActive ->
                    ModeIdSheetContent(
                        modeId = c.modeId,
                        onChange = { current = c.copy(modeId = it) },
                    )

                is Condition.DarkModeActive ->
                    BooleanConditionContent(
                        label = "Dark mode active",
                        checked = c.active,
                        onChange = { current = c.copy(active = it) },
                    )

                is Condition.PowerSaving ->
                    BooleanConditionContent(
                        label = "Power saving on",
                        checked = c.on,
                        onChange = { current = c.copy(on = it) },
                    )

                is Condition.MediaPlaying ->
                    BooleanConditionContent(
                        label = "Media playing",
                        checked = c.playing,
                        onChange = { current = c.copy(playing = it) },
                    )

                is Condition.OrientationIs ->
                    NothingEnumSelector(
                        label = "Orientation",
                        value = c.orientation.name.lowercase().replaceFirstChar { it.titlecase() },
                        options = listOf("Portrait", "Landscape"),
                        onSelect = {
                            current =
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

                is Condition.RingerMode ->
                    RingerModeSheetContent(
                        mode = c.mode,
                        onChange = { current = c.copy(mode = it) },
                    )

                is Condition.AirplaneModeOn ->
                    BooleanConditionContent(
                        label = "Airplane mode on",
                        checked = c.on,
                        onChange = { current = c.copy(on = it) },
                    )

                is Condition.NfcEnabled ->
                    BooleanConditionContent(
                        label = "NFC enabled",
                        checked = c.enabled,
                        onChange = { current = c.copy(enabled = it) },
                    )

                is Condition.LocationEnabled ->
                    BooleanConditionContent(
                        label = "Location enabled",
                        checked = c.enabled,
                        onChange = { current = c.copy(enabled = it) },
                    )

                is Condition.CallStateCondition ->
                    CallStateSheetContent(
                        state = c.state,
                        onChange = { current = c.copy(state = it) },
                    )

                is Condition.AlarmRinging ->
                    AlarmRingingSheetContent(
                        titleMatch = c.titleMatch ?: "",
                        onChange = { current = c.copy(titleMatch = it.ifBlank { null }) },
                    )

                is Condition.TimeWindow ->
                    TimeWindowSheetContent(
                        condition = c,
                        onChange = { current = it },
                    )

                is Condition.DayOfWeekCondition ->
                    DayOfWeekSheetContent(
                        condition = c,
                        onChange = { current = it },
                    )

                is Condition.HeadphonesConnected ->
                    BooleanConditionContent(
                        label = "Connected",
                        checked = c.connected,
                        onChange = { current = c.copy(connected = it) },
                    )

                is Condition.DataSaverOn ->
                    BooleanConditionContent(
                        label = "Data saver on",
                        checked = c.on,
                        onChange = { current = c.copy(on = it) },
                    )

                is Condition.AutoSyncOn ->
                    BooleanConditionContent(
                        label = "Auto-sync on",
                        checked = c.on,
                        onChange = { current = c.copy(on = it) },
                    )

                is Condition.AutoRotateOn ->
                    BooleanConditionContent(
                        label = "Auto-rotate on",
                        checked = c.on,
                        onChange = { current = c.copy(on = it) },
                    )

                is Condition.VolumeLevel ->
                    VolumeLevelSheetContent(
                        condition = c,
                        onChange = { current = it },
                    )

                is Condition.ScreenOffFor ->
                    ScreenOffForSheetContent(
                        condition = c,
                        onChange = { current = it },
                    )

                is Condition.ChargingSource ->
                    ChargingSourceSheetContent(
                        source = c.source,
                        onChange = { current = c.copy(source = it) },
                    )

                is Condition.BatteryTemp ->
                    BatteryTempSheetContent(
                        condition = c,
                        onChange = { current = it },
                    )

                is Condition.ThermalLevel ->
                    ThermalLevelSheetContent(
                        condition = c,
                        onChange = { current = it },
                    )

                is Condition.NumericState ->
                    NumericStateSheetContent(
                        condition = c,
                        onChange = { current = it },
                    )

                is Condition.AtLocation ->
                    AtLocationSheetContent(
                        condition = c,
                        onChange = { current = it },
                    )

                is Condition.EventActive ->
                    EventActiveSheetContent(
                        condition = c,
                        onChange = { current = it },
                    )

                is Condition.NotificationPresent ->
                    NotificationPresentSheetContent(
                        condition = c,
                        onChange = { current = it },
                    )

                is Condition.VariableCompare ->
                    Column {
                        NothingInput(
                            value = c.name,
                            onValueChange = { current = c.copy(name = it) },
                            label = "Variable name",
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.sm))
                        NothingEnumSelector(
                            label = "Operator",
                            value = cmpOpLabel(c.op),
                            options = CmpOp.entries.map { cmpOpLabel(it) },
                            onSelect = { label ->
                                CmpOp.entries.firstOrNull { cmpOpLabel(it) == label }?.let {
                                    current = c.copy(op = it)
                                }
                            },
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.sm))
                        NothingInput(
                            value = c.expected,
                            onValueChange = { current = c.copy(expected = it) },
                            label = "Expected value",
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                is Condition.NetworkMetered ->
                    BooleanConditionContent(
                        label = "Active network is metered",
                        checked = c.metered,
                        onChange = { current = c.copy(metered = it) },
                    )

                is Condition.BooleanState ->
                    BooleanConditionContent(
                        label = booleanStateLabel(c.key),
                        checked = c.on,
                        onChange = { current = c.copy(on = it) },
                    )

                else -> {
                    Text(
                        text = conditionDescription(current, units),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = NothingFonts.mono(),
                    )
                }
            }

            NothingBottomActionBar(
                primaryText = "Done",
                onPrimaryClick = { onDone(current) },
                secondaryText = "Cancel",
                onSecondaryClick = onDismiss,
                containerColor = MaterialTheme.colorScheme.surface,
            )
        }
    }
}

internal fun cmpOpLabel(op: CmpOp): String =
    when (op) {
        CmpOp.EQ -> "Equals"
        CmpOp.NEQ -> "Not equal"
        CmpOp.GT -> "Above"
        CmpOp.LT -> "Below"
        CmpOp.GTE -> "At least"
        CmpOp.LTE -> "At most"
        CmpOp.CONTAINS -> "Contains"
    }

private fun conditionTitle(condition: Condition): String =
    when (condition) {
        is Condition.BatteryLevel -> "Battery level"
        is Condition.Charging -> "Charging status"
        is Condition.ScreenStateCondition -> "Screen state"
        is Condition.WifiConnected -> "Wi-Fi"
        is Condition.BluetoothConnected -> "Bluetooth"
        is Condition.TimeWindow -> "Time period"
        is Condition.DayOfWeekCondition -> "Day of week"
        is Condition.AppInForeground -> "App in foreground"
        is Condition.CurrentModeActive -> "Mode active"
        is Condition.DarkModeActive -> "Dark mode"
        is Condition.PowerSaving -> "Power saving"
        is Condition.MediaPlaying -> "Media playing"
        is Condition.OrientationIs -> "Orientation"
        is Condition.RingerMode -> "Ringer mode"
        is Condition.AirplaneModeOn -> "Airplane mode"
        is Condition.NfcEnabled -> "NFC"
        is Condition.LocationEnabled -> "Location services"
        is Condition.CallStateCondition -> "Call state"
        is Condition.AlarmRinging -> "Alarm ringing"
        is Condition.ScreenTime -> "Screen time"
        is Condition.HeadphonesConnected -> "Headphones"
        is Condition.DataSaverOn -> "Data saver"
        is Condition.AutoSyncOn -> "Auto-sync"
        is Condition.AutoRotateOn -> "Auto-rotate"
        is Condition.VolumeLevel -> "Volume level"
        is Condition.ScreenOffFor -> "Screen off for"
        is Condition.ChargingSource -> "Charging source"
        is Condition.BatteryTemp -> "Battery temperature"
        is Condition.ThermalLevel -> "Thermal status"
        is Condition.BooleanState -> booleanStateLabel(condition.key)
        is Condition.NumericState -> numericStateLabel(condition.key)
        is Condition.AtLocation -> "At location"
        is Condition.EventActive -> "Calendar event active"
        is Condition.NotificationPresent -> "Notification present"
        is Condition.VariableCompare -> "Variable check"
        is Condition.NetworkMetered -> "Metered network"
        else -> "Condition"
    }

@Composable
private fun BatteryLevelSheetContent(
    condition: Condition.BatteryLevel,
    onChange: (Condition.BatteryLevel) -> Unit,
) {
    Column {
        NothingInput(
            value = condition.level.toString(),
            onValueChange = { onChange(condition.copy(level = it.toIntOrNull() ?: condition.level)) },
            label = "Level (%)",
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(NothingSpacing.md))

        val belowSelected = condition.op == CmpOp.LT
        RadioOption(
            text = "Below",
            selected = belowSelected,
            onClick = { onChange(condition.copy(op = CmpOp.LT)) },
        )
        RadioOption(
            text = "Equal to or above",
            selected = !belowSelected,
            onClick = { onChange(condition.copy(op = CmpOp.GTE)) },
        )
    }
}

@Composable
private fun ChargingSheetContent(
    condition: Condition.Charging,
    onChange: (Condition.Charging) -> Unit,
) {
    Column {
        RadioOption(
            text = "Charging",
            selected = condition.isCharging,
            onClick = { onChange(condition.copy(isCharging = true)) },
        )
        RadioOption(
            text = "Not charging",
            selected = !condition.isCharging,
            onClick = { onChange(condition.copy(isCharging = false)) },
        )
    }
}

@Composable
private fun ScreenStateSheetContent(
    condition: Condition.ScreenStateCondition,
    onChange: (Condition.ScreenStateCondition) -> Unit,
) {
    Column {
        RadioOption(
            text = "On",
            selected = condition.state == ScreenState.ON,
            onClick = { onChange(condition.copy(state = ScreenState.ON)) },
        )
        RadioOption(
            text = "Off",
            selected = condition.state == ScreenState.OFF,
            onClick = { onChange(condition.copy(state = ScreenState.OFF)) },
        )
    }
}

@Composable
private fun SsidSheetContent(
    ssid: String,
    onChange: (String) -> Unit,
) {
    NothingInput(
        value = ssid,
        onValueChange = onChange,
        label = "SSID (blank = any)",
        infoText = "The Wi-Fi network name, exactly as it appears in the system Wi-Fi list. Leave blank to match any connected network.",
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun DeviceNameSheetContent(
    name: String,
    onChange: (String) -> Unit,
) {
    var showDevicePicker by remember { mutableStateOf(false) }
    Column {
        com.tdvorak.nothingmodes.ui.components.PermissionGate(
            permissions =
                listOf(
                    android.Manifest.permission.BLUETOOTH_CONNECT,
                    android.Manifest.permission.BLUETOOTH_SCAN,
                ),
            rationale = "Listing your paired Bluetooth devices needs the nearby-devices permission.",
            disclosure =
                com.tdvorak.nothingmodes.ui.components.combinedDisclosure(
                    listOf(
                        android.Manifest.permission.BLUETOOTH_CONNECT,
                        android.Manifest.permission.BLUETOOTH_SCAN,
                    ),
                ),
            disclosureTitle = "Nearby devices",
            modifier = Modifier.fillMaxWidth(),
        ) {
            com.tdvorak.nothingmodes.ui.theme.NothingPillButton(
                text = "Pick paired device",
                onClick = { showDevicePicker = true },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        NothingInput(
            value = name,
            onValueChange = onChange,
            label = "Device name (blank = any)",
            infoText = "The Bluetooth device's broadcast name — e.g. the name your earbuds or car stereo report. Blank matches any connected device.",
            modifier = Modifier.fillMaxWidth(),
        )
    }
    if (showDevicePicker) {
        com.tdvorak.nothingmodes.ui.components.BondedDevicePickerDialog(
            onSelect = { deviceName, _ ->
                onChange(deviceName ?: "")
                showDevicePicker = false
            },
            onDismiss = { showDevicePicker = false },
        )
    }
}

@Composable
private fun PackageSheetContent(
    pkg: String,
    onChange: (String) -> Unit,
) {
    Column {
        Text(
            text = "The app to watch. Pick it — package names are handled for you.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = NothingFonts.mono(),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        AppPicker(currentPackage = pkg, onPkgChange = onChange)
    }
}

@Composable
private fun ModeIdSheetContent(
    modeId: String,
    onChange: (String) -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val modes by androidx.compose.runtime.produceState<List<Pair<String, String>>>(initialValue = emptyList()) {
        value =
            withContext(Dispatchers.IO) {
                runCatching {
                    EntryPointAccessors
                        .fromApplication(context.applicationContext, ConditionSheetEntryPoint::class.java)
                        .automationStore()
                        .all()
                        .map { it.id.value to it.name }
                }.getOrDefault(emptyList())
            }
    }

    Column {
        Text(
            text = "True while the chosen mode is active — useful for modes that should not overlap.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = NothingFonts.mono(),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        if (modes.isNotEmpty()) {
            NothingEnumSelector(
                label = "Mode",
                value = modes.firstOrNull { it.first == modeId }?.let { "${it.second} (${it.first})" } ?: "Choose…",
                options = modes.map { "${it.second} (${it.first})" },
                onSelect = { selected ->
                    modes.firstOrNull { "${it.second} (${it.first})" == selected }?.let { onChange(it.first) }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            NothingInput(
                value = modeId,
                onValueChange = onChange,
                label = "Mode ID",
                infoText = "The mode's ID, from its detail page.",
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun TimeWindowSheetContent(
    condition: Condition.TimeWindow,
    onChange: (Condition.TimeWindow) -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
        ) {
            com.tdvorak.nothingmodes.ui.components.NothingTimeField(
                label = "Starts",
                value = condition.startLocal,
                onValueChange = { onChange(condition.copy(startLocal = it)) },
                modifier = Modifier.weight(1f),
            )
            com.tdvorak.nothingmodes.ui.components.NothingTimeField(
                label = "Ends",
                value = condition.endLocal,
                onValueChange = { onChange(condition.copy(endLocal = it)) },
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        com.tdvorak.nothingmodes.ui.components.NothingTimeZoneField(
            value = condition.tz,
            onValueChange = { onChange(condition.copy(tz = it)) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun DayOfWeekSheetContent(
    condition: Condition.DayOfWeekCondition,
    onChange: (Condition.DayOfWeekCondition) -> Unit,
) {
    com.tdvorak.nothingmodes.ui.components.NothingDaySelector(
        selected = condition.days.toSet(),
        onChange = { days ->
            onChange(
                condition.copy(
                    days = DayOfWeek.entries.filter { it in days },
                ),
            )
        },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
internal fun RadioOption(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(vertical = NothingSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NothingSpacing.md),
    ) {
        NothingRadio(selected = selected, onClick = onClick)
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontFamily = NothingFonts.mono(),
        )
    }
}

@Composable
private fun BooleanConditionContent(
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
private fun RingerModeSheetContent(
    mode: String,
    onChange: (String) -> Unit,
) {
    val modes = listOf("silent", "vibrate", "normal")
    modes.forEach { m ->
        RadioOption(
            text = m.replaceFirstChar { it.uppercase() },
            selected = mode == m,
            onClick = { onChange(m) },
        )
    }
}

@Composable
private fun CallStateSheetContent(
    state: CallState,
    onChange: (CallState) -> Unit,
) {
    CallState.entries.forEach { s ->
        RadioOption(
            text = s.name.enumLabel(),
            selected = state == s,
            onClick = { onChange(s) },
        )
    }
}

@Composable
private fun AlarmRingingSheetContent(
    titleMatch: String,
    onChange: (String) -> Unit,
) {
    // ponytail: Alarm title matching is not yet wired to a live alarm provider.
    //          This input is stored for when the broadcast receiver is added.
    Text(
        text = "Match alarm title (optional)",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontFamily = NothingFonts.mono(),
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(modifier = Modifier.height(NothingSpacing.xs))
    NothingInput(
        value = titleMatch,
        onValueChange = onChange,
        label = "Title contains",
        placeholder = "Leave blank for any alarm",
        infoText = "Only alarms whose title contains this text match — e.g. 'Wake up' skips timers. Blank matches every alarm.",
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun VolumeLevelSheetContent(
    condition: Condition.VolumeLevel,
    onChange: (Condition.VolumeLevel) -> Unit,
) {
    Column {
        Text(
            text = "Volume is tracked per channel — pick which one to check.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = NothingFonts.mono(),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.xs))
        VolumeStream.entries.forEach { stream ->
            RadioOption(
                text = stream.name.enumLabel(),
                selected = condition.stream == stream,
                onClick = { onChange(condition.copy(stream = stream)) },
            )
        }
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        VolumePercentSlider(
            stream = condition.stream,
            level = condition.level,
            onLevel = { onChange(condition.copy(level = it)) },
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        Text(
            text = "Operator",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = NothingFonts.mono(),
            modifier = Modifier.fillMaxWidth(),
        )
        CmpOp.entries.forEach { op ->
            RadioOption(
                text = cmpOpLabel(op),
                selected = condition.op == op,
                onClick = { onChange(condition.copy(op = op)) },
            )
        }
    }
}

@Composable
private fun ScreenOffForSheetContent(
    condition: Condition.ScreenOffFor,
    onChange: (Condition.ScreenOffFor) -> Unit,
) {
    Column {
        NothingInput(
            value = condition.minutes.toString(),
            onValueChange = { onChange(condition.copy(minutes = it.toIntOrNull() ?: condition.minutes)) },
            label = "Minutes",
            infoText = "How long the screen must stay off before the condition holds. Pairs with the operator below.",
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        Text(
            text = "Operator",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = NothingFonts.mono(),
            modifier = Modifier.fillMaxWidth(),
        )
        CmpOp.entries.forEach { op ->
            RadioOption(
                text = cmpOpLabel(op),
                selected = condition.op == op,
                onClick = { onChange(condition.copy(op = op)) },
            )
        }
    }
}

@Composable
private fun ChargingSourceSheetContent(
    source: ChargerSource,
    onChange: (ChargerSource) -> Unit,
) {
    ChargerSource.entries.forEach { s ->
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable { onChange(s) }
                    .padding(vertical = NothingSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NothingSpacing.md),
        ) {
            NothingRadio(selected = source == s, onClick = { onChange(s) })
            Column {
                Text(
                    text = s.name.enumLabel(),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontFamily = NothingFonts.mono(),
                )
                Text(
                    text = chargerSourceDescription(s),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                )
            }
        }
    }
}

@Composable
private fun BatteryTempSheetContent(
    condition: Condition.BatteryTemp,
    onChange: (Condition.BatteryTemp) -> Unit,
) {
    val units = rememberUnits()
    Column {
        NothingInput(
            value = units.tempToInput(condition.celsius),
            onValueChange = {
                onChange(condition.copy(celsius = units.inputToCelsius(it) ?: condition.celsius))
            },
            label = units.tempUnit,
            infoText =
                if (units.fahrenheit) {
                    "Battery temperature threshold. Above ~104 °F the battery is getting hot; below ~41 °F charging slows down."
                } else {
                    "Battery temperature threshold. Above ~40 °C the battery is getting hot; below ~5 °C charging slows down."
                },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        Text(
            text = "Operator",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = NothingFonts.mono(),
            modifier = Modifier.fillMaxWidth(),
        )
        CmpOp.entries.forEach { op ->
            RadioOption(
                text = cmpOpLabel(op),
                selected = condition.op == op,
                onClick = { onChange(condition.copy(op = op)) },
            )
        }
    }
}

@Composable
private fun ThermalLevelSheetContent(
    condition: Condition.ThermalLevel,
    onChange: (Condition.ThermalLevel) -> Unit,
) {
    Column {
        NothingInput(
            value = condition.level.toString(),
            onValueChange = { onChange(condition.copy(level = it.toIntOrNull() ?: condition.level)) },
            label = "Level (0 none .. 6 shutdown)",
            infoText = "Android thermal level: 0 = cool, 3 = heavy load, 4+ = the system is throttling to cool down.",
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        Text(
            text = "Operator",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = NothingFonts.mono(),
            modifier = Modifier.fillMaxWidth(),
        )
        CmpOp.entries.forEach { op ->
            RadioOption(
                text = cmpOpLabel(op),
                selected = condition.op == op,
                onClick = { onChange(condition.copy(op = op)) },
            )
        }
    }
}

@Composable
private fun NumericStateSheetContent(
    condition: Condition.NumericState,
    onChange: (Condition.NumericState) -> Unit,
) {
    val opLabels = remember { CmpOp.entries.map { cmpOpLabel(it) } }
    Column {
        NothingEnumSelector(
            label = "Operator",
            value = cmpOpLabel(condition.op),
            options = opLabels,
            onSelect = { label ->
                CmpOp.entries.getOrNull(opLabels.indexOf(label))?.let {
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
            infoText = "The number this device value is compared against, using the operator above.",
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun AtLocationSheetContent(
    condition: Condition.AtLocation,
    onChange: (Condition.AtLocation) -> Unit,
) {
    val units = rememberUnits()
    Column {
        com.tdvorak.nothingmodes.ui.components.PermissionGate(
            permissions =
                listOf(
                    android.Manifest.permission.ACCESS_FINE_LOCATION,
                    android.Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            rationale = "Checking your location against this area needs location access.",
            disclosure =
                com.tdvorak.nothingmodes.ui.components.permissionDisclosure(
                    android.Manifest.permission.ACCESS_FINE_LOCATION,
                ).body,
            disclosureTitle = "Location",
            modifier = Modifier.fillMaxWidth(),
        ) {
            com.tdvorak.nothingmodes.ui.components.LocationMapPicker(
                lat = condition.lat,
                lng = condition.lng,
                radiusM = condition.radiusM,
                onPick = { lat, lng -> onChange(condition.copy(lat = lat, lng = lng)) },
                heightDp = 180,
            )
        }
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        Text(
            text = "Tap the map to place the point. Radius ${units.formatDistance(condition.radiusM)} around it.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = NothingFonts.mono(),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        NothingInput(
            value = units.distanceToInput(condition.radiusM),
            onValueChange = { text ->
                units.inputToDistance(text)?.let { onChange(condition.copy(radiusM = it)) }
            },
            label = "Radius (${units.distanceUnit})",
            infoText =
                if (units.miles) {
                    "How far from the point counts as \"at location\". Below ~150 ft GPS " +
                        "jitter can flip the condition in and out — use 300 ft or more."
                } else {
                    "How far from the point counts as \"at location\". Below ~50 m GPS " +
                        "jitter can flip the condition in and out — use 100 m or more."
                },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun EventActiveSheetContent(
    condition: Condition.EventActive,
    onChange: (Condition.EventActive) -> Unit,
) {
    NothingInput(
        value = condition.titleMatch,
        onValueChange = { onChange(condition.copy(titleMatch = it)) },
        label = "Title contains",
        infoText = "Matches when a calendar event title contains this text, case-insensitive. Blank matches any event.",
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun NotificationPresentSheetContent(
    condition: Condition.NotificationPresent,
    onChange: (Condition.NotificationPresent) -> Unit,
) {
    Column {
        Text(
            text = "The app whose notification to watch for.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = NothingFonts.mono(),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        AppPicker(currentPackage = condition.pkg, onPkgChange = { onChange(condition.copy(pkg = it)) })
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        NothingInput(
            value = condition.titleMatch,
            onValueChange = { onChange(condition.copy(titleMatch = it)) },
            label = "Title contains (optional)",
            infoText = "Only matches when the notification title contains this text. Blank matches any notification from the app.",
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
