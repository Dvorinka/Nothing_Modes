package com.tdvorak.nothingmodes.ui.screens

import android.content.Context
import com.tdvorak.nothingmodes.capabilities.localizedRingerMode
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tdvorak.nothingmodes.strings.R as StringsR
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
import com.tdvorak.nothingmodes.ui.theme.NothingTypedSelector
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
    val context = LocalContext.current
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
                text = conditionTitle(context, condition),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontFamily = SpaceGrotesk,
            )
            Text(
                text = localizedConditionTypeDescription(context, condition),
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
                        label = stringResource(StringsR.string.cond_cfg_dark_active),
                        checked = c.active,
                        onChange = { current = c.copy(active = it) },
                    )

                is Condition.PowerSaving ->
                    BooleanConditionContent(
                        label = stringResource(StringsR.string.cond_cfg_power_saving_on),
                        checked = c.on,
                        onChange = { current = c.copy(on = it) },
                    )

                is Condition.MediaPlaying ->
                    BooleanConditionContent(
                        label = stringResource(StringsR.string.cond_cfg_media_playing),
                        checked = c.playing,
                        onChange = { current = c.copy(playing = it) },
                    )

                is Condition.OrientationIs ->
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
                        onSelect = { current = c.copy(orientation = it) },
                        modifier = Modifier.fillMaxWidth(),
                    )

                is Condition.RingerMode ->
                    RingerModeSheetContent(
                        mode = c.mode,
                        onChange = { current = c.copy(mode = it) },
                    )

                is Condition.AirplaneModeOn ->
                    BooleanConditionContent(
                        label = stringResource(StringsR.string.cond_cfg_airplane_on),
                        checked = c.on,
                        onChange = { current = c.copy(on = it) },
                    )

                is Condition.NfcEnabled ->
                    BooleanConditionContent(
                        label = stringResource(StringsR.string.cond_cfg_nfc_enabled),
                        checked = c.enabled,
                        onChange = { current = c.copy(enabled = it) },
                    )

                is Condition.LocationEnabled ->
                    BooleanConditionContent(
                        label = stringResource(StringsR.string.cond_cfg_location_enabled),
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
                        label = stringResource(StringsR.string.state_connected),
                        checked = c.connected,
                        onChange = { current = c.copy(connected = it) },
                    )

                is Condition.DataSaverOn ->
                    BooleanConditionContent(
                        label = stringResource(StringsR.string.cond_cfg_data_saver_on),
                        checked = c.on,
                        onChange = { current = c.copy(on = it) },
                    )

                is Condition.AutoSyncOn ->
                    BooleanConditionContent(
                        label = stringResource(StringsR.string.cond_cfg_auto_sync_on),
                        checked = c.on,
                        onChange = { current = c.copy(on = it) },
                    )

                is Condition.AutoRotateOn ->
                    BooleanConditionContent(
                        label = stringResource(StringsR.string.cond_cfg_auto_rotate_on),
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
                            label = stringResource(StringsR.string.cfg_variable_name),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.sm))
                        NothingTypedSelector(
                            label = stringResource(StringsR.string.cond_cfg_operator),
                            selected = c.op,
                            options = CmpOp.entries,
                            optionLabel = { localizedEnumLabel(context, it) },
                            onSelect = { current = c.copy(op = it) },
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.sm))
                        NothingInput(
                            value = c.expected,
                            onValueChange = { current = c.copy(expected = it) },
                            label = stringResource(StringsR.string.cond_cfg_expected_value),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                is Condition.NetworkMetered ->
                    BooleanConditionContent(
                        label = stringResource(StringsR.string.cond_cfg_metered),
                        checked = c.metered,
                        onChange = { current = c.copy(metered = it) },
                    )

                is Condition.BooleanState ->
                    BooleanConditionContent(
                        label = booleanStateLabel(c.key, context),
                        checked = c.on,
                        onChange = { current = c.copy(on = it) },
                    )

                else -> {
                    Text(
                        text = localizedConditionDescription(context, current, units),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = NothingFonts.mono(),
                    )
                }
            }

            NothingBottomActionBar(
                primaryText = stringResource(StringsR.string.action_done),
                onPrimaryClick = { onDone(current) },
                secondaryText = stringResource(StringsR.string.action_cancel),
                onSecondaryClick = onDismiss,
                containerColor = MaterialTheme.colorScheme.surface,
            )
        }
    }
}

internal fun cmpOpLabel(
    op: CmpOp,
    context: Context? = null,
): String =
    if (context != null) {
        localizedEnumLabel(context, op)
    } else {
        when (op) {
            CmpOp.EQ -> "Equals"
            CmpOp.NEQ -> "Not equal"
            CmpOp.GT -> "Above"
            CmpOp.LT -> "Below"
            CmpOp.GTE -> "At least"
            CmpOp.LTE -> "At most"
            CmpOp.CONTAINS -> "Contains"
        }
    }

private fun conditionTitle(
    context: Context,
    condition: Condition,
): String =
    when (condition) {
        is Condition.BatteryLevel -> context.getString(StringsR.string.cond_title_battery)
        is Condition.Charging -> context.getString(StringsR.string.cond_title_charging)
        is Condition.ScreenStateCondition -> context.getString(StringsR.string.cond_title_screen_state)
        is Condition.WifiConnected -> context.getString(StringsR.string.cond_title_wifi)
        is Condition.BluetoothConnected -> context.getString(StringsR.string.cond_title_bt)
        is Condition.TimeWindow -> context.getString(StringsR.string.cond_title_time_period)
        is Condition.DayOfWeekCondition -> context.getString(StringsR.string.cond_title_day_of_week)
        is Condition.AppInForeground -> context.getString(StringsR.string.cond_title_app_fg)
        is Condition.CurrentModeActive -> context.getString(StringsR.string.cond_title_mode_active)
        is Condition.DarkModeActive -> context.getString(StringsR.string.cond_title_dark_mode)
        is Condition.PowerSaving -> context.getString(StringsR.string.cond_title_power_saving)
        is Condition.MediaPlaying -> context.getString(StringsR.string.cond_title_media_playing)
        is Condition.OrientationIs -> context.getString(StringsR.string.cond_title_orientation)
        is Condition.RingerMode -> context.getString(StringsR.string.cond_title_ringer)
        is Condition.AirplaneModeOn -> context.getString(StringsR.string.cond_title_airplane)
        is Condition.NfcEnabled -> context.getString(StringsR.string.cond_title_nfc)
        is Condition.LocationEnabled -> context.getString(StringsR.string.cond_title_location)
        is Condition.CallStateCondition -> context.getString(StringsR.string.cond_title_call_state)
        is Condition.AlarmRinging -> context.getString(StringsR.string.cond_title_alarm_ringing)
        is Condition.ScreenTime -> context.getString(StringsR.string.cond_title_screen_time)
        is Condition.HeadphonesConnected -> context.getString(StringsR.string.cond_title_headphones)
        is Condition.DataSaverOn -> context.getString(StringsR.string.cond_title_data_saver)
        is Condition.AutoSyncOn -> context.getString(StringsR.string.cond_title_auto_sync)
        is Condition.AutoRotateOn -> context.getString(StringsR.string.cond_title_auto_rotate)
        is Condition.VolumeLevel -> context.getString(StringsR.string.cond_title_volume)
        is Condition.ScreenOffFor -> context.getString(StringsR.string.cond_title_screen_off_for)
        is Condition.ChargingSource -> context.getString(StringsR.string.cond_title_charging_source)
        is Condition.BatteryTemp -> context.getString(StringsR.string.cond_title_battery_temp)
        is Condition.ThermalLevel -> context.getString(StringsR.string.cond_title_thermal)
        is Condition.BooleanState -> booleanStateLabel(condition.key, context)
        is Condition.NumericState -> numericStateLabel(condition.key, context)
        is Condition.AtLocation -> context.getString(StringsR.string.cond_title_at_location)
        is Condition.EventActive -> context.getString(StringsR.string.cond_title_event_active)
        is Condition.NotificationPresent -> context.getString(StringsR.string.cond_title_notif_present)
        is Condition.VariableCompare -> context.getString(StringsR.string.cond_title_var_check)
        is Condition.NetworkMetered -> context.getString(StringsR.string.cond_title_metered)
        else -> context.getString(StringsR.string.cond_title_fallback)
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
            label = stringResource(StringsR.string.cond_cfg_level_pct),
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(NothingSpacing.md))

        val belowSelected = condition.op == CmpOp.LT
        RadioOption(
            text = stringResource(StringsR.string.cond_cfg_below),
            selected = belowSelected,
            onClick = { onChange(condition.copy(op = CmpOp.LT)) },
        )
        RadioOption(
            text = stringResource(StringsR.string.cond_cfg_gte),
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
            text = stringResource(StringsR.string.cond_cfg_charging),
            selected = condition.isCharging,
            onClick = { onChange(condition.copy(isCharging = true)) },
        )
        RadioOption(
            text = stringResource(StringsR.string.cond_cfg_not_charging),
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
            text = stringResource(StringsR.string.state_on),
            selected = condition.state == ScreenState.ON,
            onClick = { onChange(condition.copy(state = ScreenState.ON)) },
        )
        RadioOption(
            text = stringResource(StringsR.string.state_off),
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
        label = stringResource(StringsR.string.cond_cfg_ssid_any),
        infoText = stringResource(StringsR.string.cond_cfg_ssid_info),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun DeviceNameSheetContent(
    name: String,
    onChange: (String) -> Unit,
) {
    val context = LocalContext.current
    var showDevicePicker by remember { mutableStateOf(false) }
    Column {
        com.tdvorak.nothingmodes.ui.components.PermissionGate(
            permissions =
                listOf(
                    android.Manifest.permission.BLUETOOTH_CONNECT,
                    android.Manifest.permission.BLUETOOTH_SCAN,
                ),
            rationale = stringResource(StringsR.string.cfg_nearby_rationale),
            disclosure =
                com.tdvorak.nothingmodes.ui.components.combinedDisclosure(
                    listOf(
                        android.Manifest.permission.BLUETOOTH_CONNECT,
                        android.Manifest.permission.BLUETOOTH_SCAN,
                    ),
                    context,
                ),
            disclosureTitle = stringResource(StringsR.string.cfg_nearby_devices),
            modifier = Modifier.fillMaxWidth(),
        ) {
            com.tdvorak.nothingmodes.ui.theme.NothingPillButton(
                text = stringResource(StringsR.string.cfg_pick_paired_device),
                onClick = { showDevicePicker = true },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        NothingInput(
            value = name,
            onValueChange = onChange,
            label = stringResource(StringsR.string.cond_cfg_device_name_any),
            infoText = stringResource(StringsR.string.cond_cfg_bt_name_info),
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
            text = stringResource(StringsR.string.cond_cfg_pkg_watch_help),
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
            text = stringResource(StringsR.string.cond_cfg_mode_active_help),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = NothingFonts.mono(),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        if (modes.isNotEmpty()) {
            val selectedPair = modes.firstOrNull { it.first == modeId }
            val chooseText = stringResource(StringsR.string.cond_cfg_choose)
            NothingEnumSelector(
                label = stringResource(StringsR.string.cond_cfg_mode_label),
                value = selectedPair?.let { "${it.second} (${it.first})" } ?: chooseText,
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
                label = stringResource(StringsR.string.cond_cfg_mode_id),
                infoText = stringResource(StringsR.string.cond_cfg_mode_id_info),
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
                label = stringResource(StringsR.string.cond_cfg_starts),
                value = condition.startLocal,
                onValueChange = { onChange(condition.copy(startLocal = it)) },
                modifier = Modifier.weight(1f),
            )
            com.tdvorak.nothingmodes.ui.components.NothingTimeField(
                label = stringResource(StringsR.string.cond_cfg_ends),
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
    val context = LocalContext.current
    val modes = listOf("silent", "vibrate", "normal")
    modes.forEach { m ->
        RadioOption(
            text = localizedRingerMode(context, m),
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
    val context = LocalContext.current
    CallState.entries.forEach { s ->
        RadioOption(
            text = localizedEnumLabel(context, s),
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
        text = stringResource(StringsR.string.cond_cfg_match_alarm_title),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontFamily = NothingFonts.mono(),
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(modifier = Modifier.height(NothingSpacing.xs))
    NothingInput(
        value = titleMatch,
        onValueChange = onChange,
        label = stringResource(StringsR.string.cond_cfg_title_contains),
        placeholder = stringResource(StringsR.string.cond_cfg_alarm_ph),
        infoText = stringResource(StringsR.string.cond_cfg_alarm_info),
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
            text = stringResource(StringsR.string.cond_cfg_volume_hint),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = NothingFonts.mono(),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.xs))
        val context = LocalContext.current
        VolumeStream.entries.forEach { stream ->
            RadioOption(
                text = localizedEnumLabel(context, stream),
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
            text = stringResource(StringsR.string.cond_cfg_operator),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = NothingFonts.mono(),
            modifier = Modifier.fillMaxWidth(),
        )
        CmpOp.entries.forEach { op ->
            RadioOption(
                text = cmpOpLabel(op, context),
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
    val context = LocalContext.current
    Column {
        NothingInput(
            value = condition.minutes.toString(),
            onValueChange = { onChange(condition.copy(minutes = it.toIntOrNull() ?: condition.minutes)) },
            label = stringResource(StringsR.string.cond_cfg_minutes),
            infoText = stringResource(StringsR.string.cond_cfg_screen_off_info),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        Text(
            text = stringResource(StringsR.string.cond_cfg_operator),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = NothingFonts.mono(),
            modifier = Modifier.fillMaxWidth(),
        )
        CmpOp.entries.forEach { op ->
            RadioOption(
                text = cmpOpLabel(op, context),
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
    val context = LocalContext.current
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
                    text = localizedEnumLabel(context, s),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontFamily = NothingFonts.mono(),
                )
                Text(
                    text = localizedChargerSourceDescription(context, s),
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
    val context = LocalContext.current
    val units = rememberUnits()
    Column {
        NothingInput(
            value = units.tempToInput(condition.celsius),
            onValueChange = {
                onChange(condition.copy(celsius = units.inputToCelsius(it) ?: condition.celsius))
            },
            label = units.tempUnit,
            infoText = stringResource(if (units.fahrenheit) StringsR.string.cond_cfg_temp_info_f else StringsR.string.cond_cfg_temp_info_c),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        Text(
            text = stringResource(StringsR.string.cond_cfg_operator),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = NothingFonts.mono(),
            modifier = Modifier.fillMaxWidth(),
        )
        CmpOp.entries.forEach { op ->
            RadioOption(
                text = cmpOpLabel(op, context),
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
    val context = LocalContext.current
    Column {
        NothingInput(
            value = condition.level.toString(),
            onValueChange = { onChange(condition.copy(level = it.toIntOrNull() ?: condition.level)) },
            label = stringResource(StringsR.string.cond_cfg_level_thermal),
            infoText = stringResource(StringsR.string.cond_cfg_thermal_info),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        Text(
            text = stringResource(StringsR.string.cond_cfg_operator),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = NothingFonts.mono(),
            modifier = Modifier.fillMaxWidth(),
        )
        CmpOp.entries.forEach { op ->
            RadioOption(
                text = cmpOpLabel(op, context),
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
            infoText = stringResource(StringsR.string.cond_cfg_numeric_info),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun AtLocationSheetContent(
    condition: Condition.AtLocation,
    onChange: (Condition.AtLocation) -> Unit,
) {
    val context = LocalContext.current
    val units = rememberUnits()
    Column {
        com.tdvorak.nothingmodes.ui.components.PermissionGate(
            permissions =
                listOf(
                    android.Manifest.permission.ACCESS_FINE_LOCATION,
                    android.Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            rationale = stringResource(StringsR.string.cond_cfg_loc_rationale),
            disclosure =
                com.tdvorak.nothingmodes.ui.components.permissionDisclosure(
                    android.Manifest.permission.ACCESS_FINE_LOCATION,
                    context,
                ).body,
            disclosureTitle = stringResource(StringsR.string.settings_perm_location),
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
            text = stringResource(StringsR.string.cond_cfg_map_tap_radius, units.formatDistance(condition.radiusM)),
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
            label = stringResource(StringsR.string.cond_cfg_radius_unit, units.distanceUnit),
            infoText = stringResource(if (units.miles) StringsR.string.cond_cfg_radius_info_ft else StringsR.string.cond_cfg_radius_info_m),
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
        label = stringResource(StringsR.string.cond_cfg_title_contains),
        infoText = stringResource(StringsR.string.cond_cfg_event_info),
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
            text = stringResource(StringsR.string.cond_cfg_notif_watch_help),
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
            label = stringResource(StringsR.string.cond_cfg_title_contains_opt),
            infoText = stringResource(StringsR.string.cond_cfg_notif_title_info),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
