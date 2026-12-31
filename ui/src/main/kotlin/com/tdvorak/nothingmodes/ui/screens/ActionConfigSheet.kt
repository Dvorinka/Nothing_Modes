package com.tdvorak.nothingmodes.ui.screens

import com.tdvorak.nothingmodes.capabilities.localizedActionDescription
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.tdvorak.nothingmodes.strings.R as StringsR

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.viewModelScope
import com.tdvorak.nothingmodes.capabilities.CapabilityResolver
import com.tdvorak.nothingmodes.capabilities.ClockCapabilityProbe
import com.tdvorak.nothingmodes.capabilities.DeviceCapabilities
import com.tdvorak.nothingmodes.capabilities.controllers.UltraDimController
import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.ActionErrorPolicy
import com.tdvorak.nothingmodes.engine.model.AodMode
import com.tdvorak.nothingmodes.engine.model.AodSchedule
import com.tdvorak.nothingmodes.engine.model.CapabilityRequirements
import com.tdvorak.nothingmodes.engine.model.ClockSection
import com.tdvorak.nothingmodes.engine.model.Condition
import com.tdvorak.nothingmodes.engine.model.DndMode
import com.tdvorak.nothingmodes.engine.model.HttpMethod
import com.tdvorak.nothingmodes.engine.model.LocationMode
import com.tdvorak.nothingmodes.engine.model.MediaCommand
import com.tdvorak.nothingmodes.engine.model.MusicVisualizerStyles
import com.tdvorak.nothingmodes.engine.model.NightMode
import com.tdvorak.nothingmodes.engine.model.NothingFeatures
import com.tdvorak.nothingmodes.engine.model.PrivacySensor
import com.tdvorak.nothingmodes.engine.model.ScreenOrientation
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.model.VolumeStream
import com.tdvorak.nothingmodes.engine.model.actionDescription
import com.tdvorak.nothingmodes.engine.model.conditionGate
import com.tdvorak.nothingmodes.engine.model.displayName
import com.tdvorak.nothingmodes.engine.model.isGlyphAction
import com.tdvorak.nothingmodes.engine.model.screenTimeoutPresets
import com.tdvorak.nothingmodes.engine.model.ungatedSelf
import com.tdvorak.nothingmodes.engine.model.vibratePresets
import com.tdvorak.nothingmodes.engine.model.withConditionGate
import com.tdvorak.nothingmodes.ui.components.BondedDevicePickerDialog
import com.tdvorak.nothingmodes.ui.components.ContactNumberPickerButton
import com.tdvorak.nothingmodes.ui.components.GlyphMatrixPreview
import com.tdvorak.nothingmodes.ui.components.PermissionDisclosureDialog
import com.tdvorak.nothingmodes.ui.components.PermissionGate
import com.tdvorak.nothingmodes.ui.components.RefreshRateSelector
import com.tdvorak.nothingmodes.ui.components.SpecialAccess
import com.tdvorak.nothingmodes.ui.components.WallpaperActionEditor
import com.tdvorak.nothingmodes.ui.components.WriteSettingSelector
import com.tdvorak.nothingmodes.ui.components.combinedDisclosure
import com.tdvorak.nothingmodes.ui.components.specialAccessDisclosure
import com.tdvorak.nothingmodes.ui.screens.MediaProjectionRequestActivity
import com.tdvorak.nothingmodes.ui.theme.NothingCardCompact
import com.tdvorak.nothingmodes.ui.theme.NothingCircleIconButton
import com.tdvorak.nothingmodes.ui.theme.NothingCompactPillButton
import com.tdvorak.nothingmodes.ui.theme.NothingColors
import com.tdvorak.nothingmodes.ui.theme.NothingDragHandle
import com.tdvorak.nothingmodes.ui.theme.NothingEnumSelector
import com.tdvorak.nothingmodes.ui.theme.NothingFilterChip
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingInput
import com.tdvorak.nothingmodes.ui.theme.NothingPillButton
import com.tdvorak.nothingmodes.ui.theme.NothingShapes
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing
import com.tdvorak.nothingmodes.ui.theme.NothingToggle
import com.tdvorak.nothingmodes.ui.theme.NothingTypedSelector
import com.tdvorak.nothingmodes.ui.util.rememberUnits
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActionConfigSheet(
    action: Action,
    onDone: (Action) -> Unit,
    onDismiss: () -> Unit,
    caps: DeviceCapabilities = DeviceCapabilities(),
    onOpenGlyphStudio: (() -> Unit)? = null,
    onOpenGlyphMuseum: (() -> Unit)? = null,
    onOpenAutomation: ((String) -> Unit)? = null,
    endAction: Boolean = false,
) {
    val initialPolicy = action as? Action.WithPolicy
    var current by remember(action) { mutableStateOf(action.ungatedSelf()) }
    var onErrorPolicy by remember(action) { mutableStateOf(initialPolicy?.onError ?: ActionErrorPolicy.CONTINUE) }
    var stepDelayMs by remember(action) { mutableStateOf(initialPolicy?.delayMs ?: 0L) }
    val initialGate = action.conditionGate
    var gateConditions by remember(action) { mutableStateOf(gateConditionRows(initialGate)) }
    var gateMode by remember(action) { mutableStateOf(gateModeFor(initialGate)) }
    var gateEditorIndex by remember { mutableStateOf<Int?>(null) }
    var gateEditorCondition by remember { mutableStateOf<Condition?>(null) }
    var gateEditorNegated by remember { mutableStateOf(false) }
    var showGatePicker by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetContext = LocalContext.current

    fun currentGate(): Condition? = combineGateConditions(gateConditions, gateMode)

    fun wrapWithPolicy(base: Action): Action =
        if (onErrorPolicy == ActionErrorPolicy.CONTINUE && stepDelayMs == 0L) {
            base
        } else {
            Action.WithPolicy(action = base, onError = onErrorPolicy, delayMs = stepDelayMs)
        }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = NothingShapes.dialog,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
        scrimColor = NothingColors.sheetScrim,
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
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = localizedActionTitle(sheetContext, current),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                NothingCircleIconButton(Icons.Outlined.Close, stringResource(StringsR.string.action_close), onDismiss, subtle = true)
            }
            Spacer(Modifier.height(8.dp))

            // Requirement note - tells the user upfront what this action needs.
            // When everything is already satisfied, show what it does instead
            // of a stale "Needs …" claim.
            val gatedCurrent = current.withConditionGate(currentGate())
            val required = CapabilityRequirements.derive(Trigger.Manual, listOf(gatedCurrent))
            val canRun = CapabilityResolver(caps).resolve("", required).canRun
            val subtitle =
                if (canRun) {
                    localizedActionFeatureDescription(sheetContext, current)
                        ?: localizedActionRequirementHint(sheetContext, current)
                        ?: localizedActionDescription(sheetContext, current)
                } else {
                    localizedActionRequirementHint(sheetContext, current)
                }
            subtitle?.let { hint ->
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                    modifier = Modifier.padding(bottom = NothingSpacing.sm),
                )
            }

            // Combined glyph composer - one sheet for every design type.
            // Switching types swaps `current` to that variant's defaults; the
            // per-type editor below and the live preview follow automatically.
            if (current.isGlyphAction) {
                val designTypes = remember(caps, sheetContext) { glyphDesignTypes(sheetContext, caps) }
                // Hardware without glyph support filters the list to empty -
                // hide the selector entirely rather than crash on .first().
                if (designTypes.isNotEmpty()) {
                    NothingEnumSelector(
                        label = stringResource(StringsR.string.cfg_design_type),
                        value = designTypes.firstOrNull { it.second::class == current::class }?.first
                            ?: designTypes.first().first,
                        options = designTypes.map { it.first },
                        onSelect = { label ->
                            designTypes.firstOrNull { it.first == label }?.let {
                                current = it.second
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                GlyphSheetExtras(
                    onOpenGlyphStudio = onOpenGlyphStudio,
                    onOpenGlyphMuseum = onOpenGlyphMuseum,
                    onPickSaved = { current = Action.GlyphIcon(it) },
                )
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
            }

            ActionConfigContent(
                action = current,
                onActionChange = { current = it },
                caps = caps,
            )

            Spacer(modifier = Modifier.height(NothingSpacing.md))
            NothingCardCompact {
                ActionGateEditor(
                    conditions = gateConditions,
                    endAction = endAction,
                    mode = gateMode,
                    onModeChange = { gateMode = it },
                    onOpenPicker = { showGatePicker = true },
                    onEdit = { index ->
                        gateEditorIndex = index
                        val row = gateConditions.getOrNull(index)
                        gateEditorNegated = row is Condition.Not
                        gateEditorCondition = if (row is Condition.Not) row.cond else row
                    },
                    onToggleInvert = { index ->
                        gateConditions =
                            gateConditions.toMutableList().also { rows ->
                                val row = rows.getOrNull(index) ?: return@also
                                rows[index] = if (row is Condition.Not) row.cond else Condition.Not(row)
                            }
                    },
                    onRemove = { index ->
                        gateConditions = gateConditions.filterIndexed { i, _ -> i != index }
                    },
                )
            }
            Spacer(Modifier.height(14.dp))
            NothingCardCompact {
                StepPolicyEditor(
                    onError = onErrorPolicy,
                    delayMs = stepDelayMs,
                    onErrorChange = { onErrorPolicy = it },
                    onDelayChange = { stepDelayMs = it },
                )
            }
            Spacer(Modifier.height(14.dp))
            NothingPillButton(
                text = stringResource(StringsR.string.action_done),
                enabled = validAppTarget(current, sheetContext),
                onClick = { onDone(wrapWithPolicy(current.withConditionGate(currentGate()))) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    gateEditorCondition?.let { condition ->
        ConditionConfigSheet(
            condition = condition,
            onDone = { updated ->
                val index = gateEditorIndex
                val row = if (gateEditorNegated) Condition.Not(updated) else updated
                gateConditions =
                    if (index != null && index < gateConditions.size) {
                        gateConditions.toMutableList().also { it[index] = row }
                    } else {
                        gateConditions + row
                    }
                gateEditorIndex = null
                gateEditorCondition = null
                gateEditorNegated = false
            },
            onDismiss = {
                gateEditorIndex = null
                gateEditorCondition = null
                gateEditorNegated = false
            },
        )
    }

    if (showGatePicker) {
        GateConditionPickerSheet(
            onConfirm = { selected ->
                gateConditions = gateConditions + selected
                showGatePicker = false
            },
            onDismiss = { showGatePicker = false },
        )
    }
}

internal fun gateConditionRows(condition: Condition?): List<Condition> =
    when (condition) {
        null -> emptyList()
        is Condition.And -> condition.all
        is Condition.Or -> condition.any
        is Condition.Not ->
            when (val inner = condition.cond) {
                is Condition.Or -> inner.any
                else -> listOf(inner)
            }
        else -> listOf(condition)
    }

internal fun gateModeFor(condition: Condition?): ConditionMode =
    when (condition) {
        is Condition.Or -> ConditionMode.ANY
        is Condition.Not -> ConditionMode.NONE
        else -> ConditionMode.ALL
    }

internal fun combineGateConditions(
    conditions: List<Condition>,
    mode: ConditionMode,
): Condition? =
    when {
        conditions.isEmpty() -> null
        mode == ConditionMode.ANY ->
            if (conditions.size == 1) conditions.single() else Condition.Or(conditions)
        mode == ConditionMode.NONE ->
            if (conditions.size == 1) Condition.Not(conditions.single()) else Condition.Not(Condition.Or(conditions))
        conditions.size == 1 -> conditions.single()
        else -> Condition.And(conditions)
    }

@Composable
private fun ActionGateEditor(
    conditions: List<Condition>,
    endAction: Boolean,
    mode: ConditionMode,
    onModeChange: (ConditionMode) -> Unit,
    onOpenPicker: () -> Unit,
    onEdit: (Int) -> Unit,
    onToggleInvert: (Int) -> Unit,
    onRemove: (Int) -> Unit,
) {
    val units = rememberUnits()
    val gateContext = LocalContext.current
    val gateTimingText =
        stringResource(
            if (endAction) StringsR.string.cfg_gate_end_desc else StringsR.string.cfg_gate_start_desc,
        )

    Text(
        text = stringResource(StringsR.string.graph_lane_only_if),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontFamily = NothingFonts.mono(),
    )
    Text(
        text = gateTimingText,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontFamily = NothingFonts.mono(),
        modifier = Modifier.padding(bottom = NothingSpacing.sm),
    )

    conditions.forEachIndexed { index, condition ->
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable { onEdit(index) }
                    .padding(vertical = NothingSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = localizedGateConditionDescription(gateContext, condition, units),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontFamily = NothingFonts.mono(),
                modifier = Modifier.weight(1f),
            )
            val negated = condition is Condition.Not
            Text(
                text = stringResource(StringsR.string.cfg_req_invert),
                style = MaterialTheme.typography.labelSmall,
                color = if (negated) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = NothingFonts.mono(),
                modifier =
                    Modifier
                        .clickable { onToggleInvert(index) }
                        .padding(horizontal = NothingSpacing.xs),
            )
            Text(
                text = "[X]",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
                fontFamily = NothingFonts.mono(),
                modifier =
                    Modifier
                        .clickable { onRemove(index) }
                        .padding(start = NothingSpacing.sm),
            )
        }
    }

    if (conditions.isNotEmpty()) {
        Text(
            text = stringResource(StringsR.string.cfg_reqs_met_when),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = NothingFonts.mono(),
            modifier = Modifier.padding(top = NothingSpacing.sm, bottom = NothingSpacing.xs),
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(NothingSpacing.xs),
        ) {
            ConditionMode.entries.forEach { option ->
                NothingFilterChip(
                    text = localizedEnumLabel(gateContext, option),
                    selected = mode == option,
                    onClick = { onModeChange(option) },
                    onCard = true,
                    compact = true,
                )
            }
        }
        Spacer(Modifier.height(NothingSpacing.sm))
    }

    NothingCompactPillButton(
        text = stringResource(if (conditions.isEmpty()) StringsR.string.cfg_add_req else StringsR.string.cfg_add_another_req),
        onClick = onOpenPicker,
        active = true,
        modifier = Modifier.fillMaxWidth(),
    )
    Text(
        text = stringResource(StringsR.string.cfg_req_info),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontFamily = NothingFonts.mono(),
        modifier = Modifier.padding(top = NothingSpacing.xs),
    )
}

@Composable
fun ActionConfigContent(
    action: Action,
    onActionChange: (Action) -> Unit,
    caps: DeviceCapabilities = DeviceCapabilities(),
) {
    val contentContext = LocalContext.current
    // Glyph actions get a live matrix preview at the top of the sheet.
    if (action.isGlyphAction) {
        GlyphMatrixPreview(
            action = action,
            modifier = Modifier.padding(bottom = NothingSpacing.sm),
        )
    }
    when (val a = action) {
        is Action.SetWifi -> {
            BooleanRow(
                label = stringResource(StringsR.string.cfg_wifi_enabled),
                checked = a.on,
                onChange = { onActionChange(a.copy(on = it)) },
            )
        }

        is Action.SetBluetooth -> {
            BooleanRow(
                label = stringResource(StringsR.string.cfg_bt_enabled),
                checked = a.on,
                onChange = { onActionChange(a.copy(on = it)) },
            )
            // Explicit revert (#77): snapshot-restore is the default; turning
            // this off leaves Bluetooth as-is when the mode/routine ends.
            BooleanRow(
                label = stringResource(StringsR.string.cfg_revert_when_ends),
                checked = a.restore,
                onChange = { onActionChange(a.copy(restore = it)) },
            )
        }

        is Action.ConnectBluetoothDevice -> ConnectBluetoothDeviceConfig(a, onActionChange)

        is Action.DisconnectBluetoothDevice -> DisconnectBluetoothDeviceConfig(a, onActionChange)

        is Action.ForgetBluetoothDevice -> ForgetBluetoothDeviceConfig(a, onActionChange)

        is Action.SetMobileData -> {
            BooleanRow(
                label = stringResource(StringsR.string.cfg_mobile_data_enabled),
                checked = a.on,
                onChange = { onActionChange(a.copy(on = it)) },
            )
        }

        is Action.SetAirplaneMode -> {
            BooleanRow(
                label = stringResource(StringsR.string.cfg_airplane_enabled),
                checked = a.on,
                onChange = { onActionChange(a.copy(on = it)) },
            )
        }

        is Action.SetDarkMode -> {
            val ctx = LocalContext.current
            NothingTypedSelector(
                label = stringResource(StringsR.string.ds_dark_mode),
                selected = a.mode,
                options = NightMode.entries,
                optionLabel = { localizedEnumLabel(ctx, it) },
                onSelect = { onActionChange(a.copy(mode = it)) },
            )
        }

        is Action.SetBrightness -> {
            // Percentage slider (0-100) mapped to 0-255 internally.
            val percent = (a.level.toFloat() / 255f * 100f).toInt().coerceIn(0, 100)
            Text(
                text = stringResource(StringsR.string.cfg_brightness_upper),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = NothingFonts.mono(),
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(15, 25, 50).forEach { preset ->
                    val level = (preset * 255 + 50) / 100
                    NothingFilterChip(stringResource(StringsR.string.cfg_n_percent, preset), a.level == level, { onActionChange(a.copy(level = level)) }, onCard = true)
                }
                NothingFilterChip(stringResource(StringsR.string.enum_night_auto), false, { onActionChange(Action.SetAutoBrightness(on = true)) }, onCard = true)
            }
            Spacer(modifier = Modifier.height(NothingSpacing.xs))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
            ) {
                Text(
                    text = stringResource(StringsR.string.cfg_n_percent, percent),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontFamily = NothingFonts.mono(),
                    modifier = Modifier.width(56.dp),
                )
                androidx.compose.material3.Slider(
                    value = percent.toFloat(),
                    onValueChange = { v ->
                        onActionChange(a.copy(level = (v / 100f * 255f).toInt().coerceIn(0, 255)))
                    },
                    valueRange = 0f..100f,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        is Action.SetAutoBrightness -> {
            BooleanRow(
                label = stringResource(StringsR.string.cfg_auto_brightness_enabled),
                checked = a.on,
                onChange = { onActionChange(a.copy(on = it)) },
            )
        }

        is Action.SetExtraDim -> {
            BooleanRow(
                label = stringResource(StringsR.string.cfg_extra_dim_enabled),
                checked = a.on,
                onChange = { onActionChange(a.copy(on = it)) },
            )
        }

        is Action.SetUltraDim -> {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            var previewing by remember { mutableStateOf(false) }
            val enabled = a.percent > 0
            val level = if (enabled) a.percent else 50
            BooleanRow(
                label = stringResource(StringsR.string.cfg_ultra_dim_overlay),
                checked = enabled,
                onChange = { on -> onActionChange(a.copy(percent = if (on) level else 0)) },
            )
            if (enabled) {
                Text(
                    text = stringResource(StringsR.string.cfg_dimming_intensity),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                )
                Spacer(modifier = Modifier.height(NothingSpacing.xs))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                ) {
                    Text(
                        text = stringResource(StringsR.string.cfg_n_percent, level),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontFamily = NothingFonts.mono(),
                        modifier = Modifier.width(56.dp),
                    )
                    androidx.compose.material3.Slider(
                        value = level.toFloat(),
                        onValueChange = { v -> onActionChange(a.copy(percent = v.toInt().coerceIn(5, 95))) },
                        valueRange = 5f..95f,
                        modifier = Modifier.weight(1f),
                    )
                }
                Text(
                    text = stringResource(StringsR.string.cfg_ultra_dim_a11y_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            BooleanRow(
                label = stringResource(StringsR.string.cfg_revert_when_ends),
                checked = a.restore,
                onChange = { onActionChange(a.copy(restore = it)) },
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            val canOverlay = UltraDimController.canDrawOverlays(context)
            var showOverlayDisclosure by remember { mutableStateOf(false) }
            NothingPillButton(
                text =
                    stringResource(
                        when {
                            previewing -> StringsR.string.cfg_previewing
                            canOverlay -> StringsR.string.cfg_preview_on_screen
                            else -> StringsR.string.cfg_grant_overlay
                        },
                    ),
                onClick = {
                    if (!canOverlay) {
                        showOverlayDisclosure = true
                    } else if (!previewing) {
                        previewing = true
                        scope.launch {
                            UltraDimController.show(context, if (enabled) level else 50)
                            delay(2500)
                            UltraDimController.hide(context)
                            previewing = false
                        }
                    }
                },
            )
            if (showOverlayDisclosure) {
                val copy = specialAccessDisclosure(SpecialAccess.OVERLAY, context)
                PermissionDisclosureDialog(
                    title = copy.title,
                    body = copy.body,
                    onConfirm = {
                        showOverlayDisclosure = false
                        runCatching { context.startActivity(UltraDimController.permissionIntent(context)) }
                    },
                    onDismiss = { showOverlayDisclosure = false },
                )
            }
            if (!canOverlay) {
                Spacer(modifier = Modifier.height(NothingSpacing.xs))
                Text(
                    text = stringResource(StringsR.string.cfg_overlay_perm_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                )
            }
            if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
                Spacer(modifier = Modifier.height(NothingSpacing.xs))
                Text(
                    text = stringResource(StringsR.string.cfg_live_dim_controls_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                )
                Spacer(modifier = Modifier.height(NothingSpacing.xs))
                NothingPillButton(
                    text = stringResource(StringsR.string.cfg_enable_dim_controls),
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                            )
                        }
                    },
                )
            }
        }

        is Action.SetScreenTimeout -> {
            val selected = screenTimeoutPresets.firstOrNull { it.second == a.timeoutMs }?.first
            NothingEnumSelector(
                label = stringResource(StringsR.string.cfg_timeout),
                value = selected ?: a.timeoutMs.toString(),
                options = screenTimeoutPresets.map { it.first },
                infoText = stringResource(StringsR.string.cfg_timeout_info),
                onSelect = { label ->
                    screenTimeoutPresets.firstOrNull { it.first == label }?.let {
                        onActionChange(a.copy(timeoutMs = it.second))
                    }
                },
            )
        }

        is Action.SetStayAwake -> {
            BooleanRow(
                label = stringResource(StringsR.string.cfg_stay_awake),
                checked = a.on,
                onChange = { onActionChange(a.copy(on = it)) },
            )
        }

        is Action.SetWallpaper -> {
            WallpaperActionEditor(
                action = a,
                onActionChange = onActionChange,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        is Action.SetAlwaysOnDisplay -> {
            val ctx = LocalContext.current
            Column {
                NothingTypedSelector(
                    label = stringResource(StringsR.string.cfg_aod_mode),
                    selected = a.mode,
                    options = AodMode.entries,
                    optionLabel = { localizedEnumLabel(ctx, it) },
                    onSelect = { onActionChange(a.copy(mode = it)) },
                    infoText = stringResource(StringsR.string.cfg_aod_mode_info),
                )
                Text(
                    text =
                        stringResource(
                            when (a.mode) {
                                AodMode.OFF -> StringsR.string.cfg_aod_off_desc
                                AodMode.TAP_TO_SHOW -> StringsR.string.cfg_aod_tap_desc
                                AodMode.ALWAYS_ON -> StringsR.string.cfg_aod_always_desc
                                AodMode.SCHEDULE -> StringsR.string.cfg_aod_schedule_desc
                            },
                        ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                    modifier = Modifier.padding(top = NothingSpacing.sm),
                )
                if (a.mode == AodMode.SCHEDULE) {
                    Spacer(modifier = Modifier.height(NothingSpacing.sm))
                    Text(
                        text = stringResource(StringsR.string.cfg_start),
                        style = MaterialTheme.typography.labelMedium,
                    )
                    Row(modifier = Modifier.fillMaxWidth()) {
                        NothingInput(
                            value = (a.schedule?.startHour ?: 0).toString(),
                            onValueChange = {
                                onActionChange(
                                    a.copy(
                                        schedule =
                                            (a.schedule ?: AodSchedule()).copy(
                                                startHour = it.toIntOrNull()?.coerceIn(0, 23) ?: 0,
                                            ),
                                    ),
                                )
                            },
                            label = stringResource(StringsR.string.cfg_hour),
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(NothingSpacing.sm))
                        NothingInput(
                            value = (a.schedule?.startMinute ?: 0).toString(),
                            onValueChange = {
                                onActionChange(
                                    a.copy(
                                        schedule =
                                            (a.schedule ?: AodSchedule()).copy(
                                                startMinute = it.toIntOrNull()?.coerceIn(0, 59) ?: 0,
                                            ),
                                    ),
                                )
                            },
                            label = stringResource(StringsR.string.cfg_minute),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(modifier = Modifier.height(NothingSpacing.sm))
                    Text(
                        text = stringResource(StringsR.string.cfg_end),
                        style = MaterialTheme.typography.labelMedium,
                    )
                    Row(modifier = Modifier.fillMaxWidth()) {
                        NothingInput(
                            value = (a.schedule?.endHour ?: 0).toString(),
                            onValueChange = {
                                onActionChange(
                                    a.copy(
                                        schedule =
                                            (a.schedule ?: AodSchedule()).copy(
                                                endHour = it.toIntOrNull()?.coerceIn(0, 23) ?: 0,
                                            ),
                                    ),
                                )
                            },
                            label = stringResource(StringsR.string.cfg_hour),
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(NothingSpacing.sm))
                        NothingInput(
                            value = (a.schedule?.endMinute ?: 0).toString(),
                            onValueChange = {
                                onActionChange(
                                    a.copy(
                                        schedule =
                                            (a.schedule ?: AodSchedule()).copy(
                                                endMinute = it.toIntOrNull()?.coerceIn(0, 59) ?: 0,
                                            ),
                                    ),
                                )
                            },
                            label = stringResource(StringsR.string.cfg_minute),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        is Action.SetDnd -> {
            NothingEnumSelector(
                label = stringResource(StringsR.string.cfg_dnd_mode),
                value = a.mode.displayName(),
                options = DndMode.entries.map { it.displayName() },
                onSelect = { sel ->
                    onActionChange(
                        a.copy(mode = DndMode.entries.first { it.displayName() == sel }),
                    )
                },
            )
        }

        is Action.SetVolume -> {
            VolumeRow(
                action = a,
                onChange = onActionChange,
            )
        }

        is Action.Vibrate -> {
            val selected = vibratePresets.firstOrNull { it.second == a.durationMs }?.first
            NothingEnumSelector(
                label = stringResource(StringsR.string.cfg_duration),
                value = selected ?: a.durationMs.toString(),
                options = vibratePresets.map { it.first },
                onSelect = { label ->
                    vibratePresets.firstOrNull { it.first == label }?.let {
                        onActionChange(a.copy(durationMs = it.second))
                    }
                },
            )
        }

        is Action.SetAutoRotate -> {
            BooleanRow(
                label = stringResource(StringsR.string.cfg_auto_rotate_enabled),
                checked = a.on,
                onChange = { onActionChange(a.copy(on = it)) },
            )
        }

        is Action.SetBatterySaver -> {
            BooleanRow(
                label = stringResource(StringsR.string.cfg_battery_saver_enabled),
                checked = a.on,
                onChange = { onActionChange(a.copy(on = it)) },
            )
        }

        is Action.SetLocationMode -> {
            val ctx = LocalContext.current
            Column {
                NothingTypedSelector(
                    label = stringResource(StringsR.string.cfg_location_mode),
                    selected = a.mode,
                    options = LocationMode.entries,
                    optionLabel = { localizedEnumLabel(ctx, it) },
                    onSelect = { onActionChange(a.copy(mode = it)) },
                )
                Text(
                    text = stringResource(StringsR.string.cfg_location_mode_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                    modifier = Modifier.padding(top = NothingSpacing.sm),
                )
            }
        }

        is Action.OpenSettingsScreen -> AppSettingsPicker(a, onActionChange)

        is Action.SetFlashlight -> {
            Column {
                BooleanRow(
                    label = stringResource(StringsR.string.cfg_glyph_type_flashlight),
                    checked = a.on,
                    onChange = { onActionChange(a.copy(on = it)) },
                )
                Text(
                    text = stringResource(StringsR.string.cfg_flashlight_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                )
            }
        }

        is Action.GlyphPreset -> {
            val presetContext = LocalContext.current
            val presetLabels = GLYPH_PRESET_NAMES.map { localizedGlyphPresetLabel(presetContext, it) }
            NothingEnumSelector(
                label = stringResource(StringsR.string.cfg_preset),
                value = localizedGlyphPresetLabel(presetContext, a.preset),
                options = presetLabels,
                onSelect = { label ->
                    GLYPH_PRESET_NAMES.getOrNull(presetLabels.indexOf(label))?.let {
                        onActionChange(a.copy(preset = it))
                    }
                },
                infoText = stringResource(StringsR.string.cfg_preset_info),
            )
        }

        is Action.GlyphText -> {
            NothingInput(
                value = a.text,
                onValueChange = { onActionChange(a.copy(text = it)) },
                label = stringResource(StringsR.string.cfg_text),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.xs))
            TokenChipRow(onInsert = { tok -> onActionChange(a.copy(text = a.text + tok)) })
        }

        is Action.GlyphScrollingText -> {
            NothingInput(
                value = a.text,
                onValueChange = { onActionChange(a.copy(text = it)) },
                label = stringResource(StringsR.string.cfg_scrolling_text),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.xs))
            TokenChipRow(onInsert = { tok -> onActionChange(a.copy(text = a.text + tok)) })
        }

        is Action.GlyphIcon -> {
            var showIconPicker by remember { mutableStateOf(false) }
            GlyphIconField(
                value = a.name,
                onClick = { showIconPicker = true },
                modifier = Modifier.fillMaxWidth(),
            )
            if (showIconPicker) {
                GlyphIconPickerDialog(
                    initial = a.name,
                    onSelect = {
                        onActionChange(a.copy(name = it))
                        showIconPicker = false
                    },
                    onDismiss = { showIconPicker = false },
                )
            }
        }

        is Action.GlyphNumber -> {
            NothingInput(
                value = a.number.toString(),
                onValueChange = { onActionChange(a.copy(number = it.toIntOrNull() ?: a.number)) },
                label = stringResource(StringsR.string.cfg_number_0_99),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        is Action.GlyphCountdown -> {
            NothingInput(
                value = a.seconds.toString(),
                onValueChange = { onActionChange(a.copy(seconds = it.toIntOrNull() ?: a.seconds)) },
                label = stringResource(StringsR.string.cfg_seconds_1_599),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        is Action.GlyphMusic -> {
            val ctx = LocalContext.current
            PermissionGate(
                permissions = listOf(android.Manifest.permission.RECORD_AUDIO),
                rationale = stringResource(StringsR.string.cfg_music_rationale),
                disclosure = stringResource(StringsR.string.cfg_music_disclosure),
            ) {
                val hasMediaProjection = remember { MediaProjectionRequestActivity.isGranted() }
                Text(
                    text = stringResource(StringsR.string.cfg_music_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                )
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                MusicStyleSelector(
                    style = a.style,
                    onChange = { onActionChange(a.copy(style = MusicVisualizerStyles.normalize(it))) },
                )
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                NothingPillButton(
                    text =
                        stringResource(
                            if (hasMediaProjection) StringsR.string.cfg_audio_capture_granted else StringsR.string.cfg_grant_audio_capture,
                        ),
                    onClick = { ctx.startActivity(MediaProjectionRequestActivity.intent(ctx)) },
                    enabled = !hasMediaProjection,
                )
            }
        }

        is Action.CopyText -> {
            NothingInput(
                value = a.text,
                onValueChange = { onActionChange(a.copy(text = it)) },
                label = stringResource(StringsR.string.cfg_text_to_copy),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.xs))
            TokenChipRow(onInsert = { tok -> onActionChange(a.copy(text = a.text + tok)) })
        }

        is Action.SetVariable -> {
            NothingInput(
                value = a.name,
                onValueChange = { onActionChange(a.copy(name = it)) },
                label = stringResource(StringsR.string.cfg_variable_name),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingInput(
                value = a.value,
                onValueChange = { onActionChange(a.copy(value = it)) },
                label = stringResource(StringsR.string.cfg_value_tokens),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.xs))
            TokenChipRow(onInsert = { tok -> onActionChange(a.copy(value = a.value + tok)) })
        }

        is Action.JsonExtract -> {
            NothingInput(
                value = a.sourceVariable,
                onValueChange = { onActionChange(a.copy(sourceVariable = it)) },
                label = stringResource(StringsR.string.cfg_json_source),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingInput(
                value = a.path,
                onValueChange = { onActionChange(a.copy(path = it)) },
                label = stringResource(StringsR.string.cfg_json_path),
                placeholder = "choices[0].message.content",
                infoText = stringResource(StringsR.string.cfg_json_path_info),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingInput(
                value = a.targetVariable,
                onValueChange = { onActionChange(a.copy(targetVariable = it)) },
                label = stringResource(StringsR.string.cfg_json_target),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        is Action.WithPolicy -> {
            ActionConfigContent(
                action = a.action,
                onActionChange = { updated -> onActionChange(a.copy(action = updated)) },
                caps = caps,
            )
        }

        is Action.TextTransform -> {
            NothingInput(
                value = a.input,
                onValueChange = { onActionChange(a.copy(input = it)) },
                label = stringResource(StringsR.string.cfg_text_to_transform),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            val ctx = LocalContext.current
            NothingTypedSelector(
                label = stringResource(StringsR.string.cfg_transform),
                selected = a.transform,
                options = Action.TextTransformType.entries,
                optionLabel = { localizedEnumLabel(ctx, it) },
                onSelect = { onActionChange(a.copy(transform = it)) },
                infoText = stringResource(StringsR.string.cfg_transform_info),
            )
        }

        is Action.OpenUrl -> {
            NothingInput(
                value = a.url,
                onValueChange = { onActionChange(a.copy(url = it)) },
                label = stringResource(StringsR.string.cfg_url),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            AppPicker(
                currentPackage = a.packageName ?: "",
                onPkgChange = { pkg ->
                    onActionChange(a.copy(packageName = pkg.takeIf { it.isNotBlank() }))
                },
                browserOnly = true,
            )
        }

        is Action.HttpRequest -> {
            val ctx = LocalContext.current
            NothingTypedSelector(
                label = stringResource(StringsR.string.cfg_method),
                selected = a.method,
                options = HttpMethod.entries,
                optionLabel = { localizedEnumLabel(ctx, it) },
                onSelect = { onActionChange(a.copy(method = it)) },
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingInput(
                value = a.url,
                onValueChange = { onActionChange(a.copy(url = it)) },
                label = stringResource(StringsR.string.cfg_url),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.xs))
            TokenChipRow(onInsert = { tok -> onActionChange(a.copy(url = a.url + tok)) })
            Spacer(modifier = Modifier.height(NothingSpacing.xs))
            Text(
                text = stringResource(StringsR.string.cfg_http_lan_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = NothingFonts.mono(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingInput(
                value = a.headers,
                onValueChange = { onActionChange(a.copy(headers = it)) },
                label = stringResource(StringsR.string.cfg_headers_opt),
                placeholder = "Authorization: Bearer ...",
                singleLine = false,
                modifier = Modifier.fillMaxWidth(),
                infoText = stringResource(StringsR.string.cfg_headers_info),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingInput(
                value = a.body,
                onValueChange = { onActionChange(a.copy(body = it)) },
                label = stringResource(StringsR.string.cfg_body_opt),
                singleLine = false,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.xs))
            TokenChipRow(onInsert = { tok -> onActionChange(a.copy(body = a.body + tok)) })
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingInput(
                value = a.responseVariable,
                onValueChange = { onActionChange(a.copy(responseVariable = it)) },
                label = stringResource(StringsR.string.cfg_http_response_var),
                infoText = stringResource(StringsR.string.cfg_http_response_var_info),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingInput(
                value = a.statusVariable,
                onValueChange = { onActionChange(a.copy(statusVariable = it)) },
                label = stringResource(StringsR.string.cfg_http_status_var),
                infoText = stringResource(StringsR.string.cfg_http_status_var_info),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        is Action.ShellCommand -> {
            NothingInput(
                value = a.command,
                onValueChange = { onActionChange(a.copy(command = it)) },
                label = stringResource(StringsR.string.cfg_shell_command),
                singleLine = false,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        is Action.ShowToast -> {
            NothingInput(
                value = a.message,
                onValueChange = { onActionChange(a.copy(message = it)) },
                label = stringResource(StringsR.string.cfg_message),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.xs))
            TokenChipRow(onInsert = { tok -> onActionChange(a.copy(message = a.message + tok)) })
        }

        is Action.SpeakText -> {
            NothingInput(
                value = a.text,
                onValueChange = { onActionChange(a.copy(text = it)) },
                label = stringResource(StringsR.string.cfg_text_to_speak),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.xs))
            TokenChipRow(onInsert = { tok -> onActionChange(a.copy(text = a.text + tok)) })
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            SpeakTextOptionsEditor(action = a, onActionChange = onActionChange)
        }

        is Action.RunMode -> {
            AutomationSelector(
                currentId = a.automationId,
                onSelect = { onActionChange(a.copy(automationId = it)) },
            )
        }

        is Action.SetModeEnabled -> {
            Column {
                AutomationSelector(
                    currentId = a.automationId,
                    onSelect = { onActionChange(a.copy(automationId = it)) },
                )
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                BooleanRow(
                    label = stringResource(StringsR.string.state_enabled),
                    checked = a.enabled,
                    onChange = { onActionChange(a.copy(enabled = it)) },
                )
            }
        }

        is Action.RejectCall -> Unit

        is Action.SpeakerPhone -> {
            BooleanRow(
                label = stringResource(StringsR.string.cfg_speakerphone_on),
                checked = a.on,
                onChange = { onActionChange(a.copy(on = it)) },
            )
        }

        is Action.ForceStopApp -> {
            AppPicker(
                currentPackage = a.packageName,
                forceStop = true,
                onPkgChange = { onActionChange(a.copy(packageName = it)) },
            )
        }

        is Action.ExpandStatusBar -> Unit

        is Action.SendBroadcast -> {
            SendBroadcastEditor(action = a, onActionChange = onActionChange)
        }

        is Action.LaunchApp -> {
            MultiAppPicker(
                currentPackages = a.packages,
                onChange = { onActionChange(a.copy(packages = it)) },
            )
        }

        is Action.DndExceptions -> {
            HelpText(
                text = stringResource(StringsR.string.cfg_dnd_exceptions_help),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            MultiAppPicker(
                currentPackages = a.packageNames,
                onChange = { onActionChange(a.copy(packageNames = it)) },
            )
        }

        is Action.PeriodicCleanup -> {
            HelpText(
                text = stringResource(StringsR.string.cfg_cleanup_help),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            BooleanRow(
                label = stringResource(StringsR.string.cfg_cleanup_clear_notifs),
                checked = a.clearNotifications,
                onChange = { onActionChange(a.copy(clearNotifications = it)) },
            )
            BooleanRow(
                label = stringResource(StringsR.string.cfg_cleanup_clear_cache),
                checked = a.clearCache,
                onChange = { onActionChange(a.copy(clearCache = it)) },
            )
            BooleanRow(
                label = stringResource(StringsR.string.cfg_cleanup_review_storage),
                checked = a.reviewStorage,
                onChange = { onActionChange(a.copy(reviewStorage = it)) },
            )
        }

        is Action.AppUsageLimits -> {
            HelpText(
                text = stringResource(StringsR.string.cfg_app_limit_help),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            AppPicker(
                currentPackage = a.packageName,
                onPkgChange = { onActionChange(a.copy(packageName = it)) },
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            val budgetOptions = listOf(5, 15, 30, 60, 120)
            val budgetLabels = budgetOptions.map { stringResource(StringsR.string.cfg_n_min, it) }
            NothingEnumSelector(
                label = stringResource(StringsR.string.cfg_daily_budget),
                value = stringResource(StringsR.string.cfg_n_min, a.dailyMinutes),
                options = budgetLabels,
                onSelect = { label ->
                    budgetOptions.getOrNull(budgetLabels.indexOf(label))?.let {
                        onActionChange(a.copy(dailyMinutes = it))
                    }
                },
            )
        }

        is Action.ShowNotification -> {
            NothingInput(
                value = a.title,
                onValueChange = { onActionChange(a.copy(title = it)) },
                label = stringResource(StringsR.string.cfg_title),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingInput(
                value = a.text,
                onValueChange = { onActionChange(a.copy(text = it)) },
                label = stringResource(StringsR.string.cfg_body),
                singleLine = false,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.xs))
            TokenChipRow(onInsert = { tok -> onActionChange(a.copy(text = a.text + tok)) })
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingEnumSelector(
                label = stringResource(StringsR.string.cfg_glyph_pattern_opt),
                value = a.glyphPreset.orEmpty(),
                options = listOf("") + GLYPH_PRESET_NAMES,
                onSelect = { onActionChange(a.copy(glyphPreset = it.ifBlank { null })) },
                infoText = stringResource(StringsR.string.cfg_glyph_pattern_info),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingInput(
                value = (a.glyphTimeoutMs / 1000).toString(),
                onValueChange = {
                    onActionChange(
                        a.copy(
                            glyphTimeoutMs = (it.toIntOrNull()?.coerceIn(0, 60) ?: 0) * 1000,
                        ),
                    )
                },
                label = stringResource(StringsR.string.cfg_glyph_timeout_s),
                infoText = stringResource(StringsR.string.cfg_glyph_timeout_info),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        is Action.SetRinger -> {
            RingerModeSelector(
                mode = a.mode,
                onChange = { onActionChange(a.copy(mode = it)) },
            )
        }

        is Action.SetNfc -> {
            BooleanRow(
                label = stringResource(StringsR.string.cfg_nfc_enabled),
                checked = a.on,
                onChange = { onActionChange(a.copy(on = it)) },
            )
        }

        is Action.SetNothingFeature -> {
            NothingEnumSelector(
                label = stringResource(StringsR.string.cfg_nothing_feature),
                value = NothingFeatures.byKey(a.feature)?.label ?: a.feature,
                options = NothingFeatures.ALL.map { it.label },
                onSelect = { label ->
                    NothingFeatures.ALL.firstOrNull { it.label == label }?.let {
                        onActionChange(a.copy(feature = it.key))
                    }
                },
            )
            BooleanRow(
                label = stringResource(StringsR.string.state_enabled),
                checked = a.on,
                onChange = { onActionChange(a.copy(on = it)) },
            )
        }

        is Action.SetDataSaver -> {
            BooleanRow(
                label = stringResource(StringsR.string.cfg_data_saver_enabled),
                checked = a.on,
                onChange = { onActionChange(a.copy(on = it)) },
            )
        }

        is Action.SetHotspot -> {
            BooleanRow(
                label = stringResource(StringsR.string.cfg_hotspot_enabled),
                checked = a.on,
                onChange = { onActionChange(a.copy(on = it)) },
            )
        }

        is Action.SetAutoSync -> {
            Column {
                BooleanRow(
                    label = stringResource(StringsR.string.act_label_auto_sync),
                    checked = a.on,
                    onChange = { onActionChange(a.copy(on = it)) },
                )
                Text(
                    text = stringResource(StringsR.string.cfg_auto_sync_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                )
            }
        }

        is Action.SetRefreshRate -> {
            RefreshRateSelector(
                hz = a.hz,
                onChange = { onActionChange(a.copy(hz = it)) },
            )
        }

        is Action.SetScreenRotation -> {
            val ctx = LocalContext.current
            NothingTypedSelector(
                label = stringResource(StringsR.string.cfg_orientation),
                selected = a.orientation,
                options = ScreenOrientation.entries,
                optionLabel = { localizedEnumLabel(ctx, it) },
                onSelect = { onActionChange(a.copy(orientation = it)) },
            )
        }

        is Action.MediaControl -> {
            val ctx = LocalContext.current
            NothingTypedSelector(
                label = stringResource(StringsR.string.cfg_media_command),
                selected = a.command,
                options = MediaCommand.entries,
                optionLabel = { localizedEnumLabel(ctx, it) },
                onSelect = { onActionChange(a.copy(command = it)) },
            )
        }

        is Action.SendSms -> {
            PermissionGate(
                permissions = listOf(android.Manifest.permission.SEND_SMS),
                rationale = stringResource(StringsR.string.cfg_sms_rationale),
                disclosure = stringResource(StringsR.string.cfg_sms_disclosure),
            ) {
                NothingInput(
                    value = a.number,
                    onValueChange = { onActionChange(a.copy(number = it)) },
                    label = stringResource(StringsR.string.cfg_number),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                ContactNumberPickerButton(
                    onNumber = { onActionChange(a.copy(number = it)) },
                    text = stringResource(StringsR.string.cfg_pick_contact),
                )
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                NothingInput(
                    value = a.text,
                    onValueChange = { onActionChange(a.copy(text = it)) },
                    label = stringResource(StringsR.string.cfg_message),
                    singleLine = false,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        is Action.WriteSetting -> {
            WriteSettingSelector(
                action = a,
                onChange = onActionChange,
            )
        }

        is Action.SetGlyph -> {
            BooleanRow(
                label = stringResource(StringsR.string.cfg_glyph_on),
                checked = a.on,
                onChange = { onActionChange(a.copy(on = it)) },
            )
            if (caps.hasGlyphLightStripe) {
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                NothingInput(
                    value = a.channels?.joinToString(",") ?: "",
                    onValueChange = { text ->
                        val list = text.split(",").mapNotNull { it.trim().toIntOrNull() }
                        onActionChange(a.copy(channels = list.ifEmpty { null }))
                    },
                    label = stringResource(StringsR.string.cfg_led_zones_all),
                    infoText = stringResource(StringsR.string.cfg_led_zones_info),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        is Action.SetGlyphMatrix -> {
            // Friendly presets instead of raw hex lists; custom stays available.
            val allOn = stringResource(StringsR.string.cfg_all_on)
            val off = stringResource(StringsR.string.state_off)
            val custom = stringResource(StringsR.string.cfg_custom)
            var matrixMode by remember(a) {
                mutableStateOf(
                    when {
                        a.restore -> off
                        a.colors.isNullOrEmpty() -> off
                        a.colors!!.all { it == 0xFFFFFF.toInt() } -> allOn
                        else -> custom
                    },
                )
            }
            NothingEnumSelector(
                label = stringResource(StringsR.string.cfg_matrix),
                value = matrixMode,
                options = listOf(allOn, off, custom),
                onSelect = { sel ->
                    matrixMode = sel
                    when (sel) {
                        allOn ->
                            onActionChange(
                                a.copy(
                                    colors = List(25 * 25) { 0xFFFFFF.toInt() },
                                    restore = false,
                                ),
                            )
                        off -> onActionChange(a.copy(colors = null, restore = false))
                        else -> Unit
                    }
                },
            )
            if (matrixMode == custom) {
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                NothingInput(
                    value = a.colors?.joinToString(",") { String.format("#%06X", 0xFFFFFF and it) } ?: "",
                    onValueChange = { text ->
                        val list = text.split(",").mapNotNull { parseColorHex(it.trim()) }
                        onActionChange(a.copy(colors = list.ifEmpty { null }, restore = false))
                    },
                    label = stringResource(StringsR.string.cfg_colors_hex_row),
                    infoText = stringResource(StringsR.string.cfg_colors_hex_info),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        is Action.GlyphProgress -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
            ) {
                Text(
                    text = stringResource(StringsR.string.cfg_n_percent, a.progress),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontFamily = NothingFonts.mono(),
                    modifier = Modifier.width(56.dp),
                )
                androidx.compose.material3.Slider(
                    value = a.progress.toFloat(),
                    onValueChange = { onActionChange(a.copy(progress = it.toInt().coerceIn(0, 100))) },
                    valueRange = 0f..100f,
                    modifier = Modifier.weight(1f),
                )
            }
            BooleanRow(
                label = stringResource(StringsR.string.cfg_reverse_fill),
                checked = a.reverse,
                onChange = { onActionChange(a.copy(reverse = it)) },
            )
            HelpText(text = stringResource(StringsR.string.cfg_reverse_fill_help))
        }

        is Action.GlyphAnimate -> {
            if (caps.hasGlyphLightStripe) {
                val allZones = stringResource(StringsR.string.action_all)
                NothingEnumSelector(
                    label = stringResource(StringsR.string.cfg_zone),
                    value = a.zone ?: allZones,
                    options = listOf(allZones, "A", "B", "C", "D", "E"),
                    onSelect = { onActionChange(a.copy(zone = if (it == allZones) null else it)) },
                )
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
            }
            val customBlink = stringResource(StringsR.string.cfg_custom)
            val blinkLabels = blinkPresets.map { stringResource(it.first) to it.second }
            NothingEnumSelector(
                label = stringResource(StringsR.string.cfg_blink_speed),
                value = blinkLabels.firstOrNull { it.second == a.periodMs }?.first ?: customBlink,
                options = blinkLabels.map { it.first } + customBlink,
                infoText = stringResource(StringsR.string.cfg_blink_speed_info),
                onSelect = { label ->
                    blinkLabels.firstOrNull { it.first == label }?.let {
                        onActionChange(a.copy(periodMs = it.second))
                    }
                },
            )
            if (blinkPresets.none { it.second == a.periodMs }) {
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                NothingInput(
                    value = a.periodMs.toString(),
                    onValueChange = { onActionChange(a.copy(periodMs = it.toIntOrNull() ?: a.periodMs)) },
                    label = stringResource(StringsR.string.cfg_custom_blink_ms),
                    infoText = stringResource(StringsR.string.cfg_custom_blink_info),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingInput(
                value = a.cycles.toString(),
                onValueChange = { onActionChange(a.copy(cycles = it.toIntOrNull() ?: a.cycles)) },
                label = stringResource(StringsR.string.cfg_repeats),
                infoText = stringResource(StringsR.string.cfg_repeats_info),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingInput(
                value = a.channels?.joinToString(",") ?: "",
                onValueChange = { text ->
                    val list = text.split(",").mapNotNull { it.trim().toIntOrNull() }
                    onActionChange(a.copy(channels = list.ifEmpty { null }))
                },
                label = stringResource(StringsR.string.cfg_raw_zones),
                infoText = stringResource(StringsR.string.cfg_raw_zones_info),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        is Action.SetGlyphInterface -> {
            Column {
                BooleanRow(
                    label = stringResource(StringsR.string.cfg_glyph_interface_enabled),
                    checked = a.on,
                    onChange = { onActionChange(a.copy(on = it)) },
                )
                Text(
                    text = stringResource(StringsR.string.cfg_glyph_interface_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                )
            }
        }

        is Action.GlyphTurnOff,
        is Action.ClearNotifications,
        -> {
            Text(
                text = localizedActionDescription(contentContext, action),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = NothingFonts.mono(),
            )
        }

        is Action.LockScreen -> {
            Column(verticalArrangement = Arrangement.spacedBy(NothingSpacing.sm)) {
                Text(
                    text = stringResource(StringsR.string.cfg_lock_screen_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                )
                BooleanRow(
                    label = stringResource(StringsR.string.cfg_override_try_anyway),
                    checked = a.force,
                    onChange = { onActionChange(a.copy(force = it)) },
                )
            }
        }

        is Action.TakeScreenshot -> {
            Column(verticalArrangement = Arrangement.spacedBy(NothingSpacing.sm)) {
                Text(
                    text = stringResource(StringsR.string.cfg_screenshot_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                )
                BooleanRow(
                    label = stringResource(StringsR.string.cfg_override_try_anyway),
                    checked = a.force,
                    onChange = { onActionChange(a.copy(force = it)) },
                )
            }
        }

        is Action.Group -> {
            Column(verticalArrangement = Arrangement.spacedBy(NothingSpacing.sm)) {
                NothingInput(
                    value = a.name,
                    onValueChange = { onActionChange(a.copy(name = it)) },
                    label = stringResource(StringsR.string.cfg_group_name),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = pluralStringResource(StringsR.plurals.cfg_contains_n_actions, a.actions.size, a.actions.size),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                )
                var times by remember(a.repeat) { mutableStateOf(a.repeat.toString()) }
                NothingInput(
                    value = times,
                    onValueChange = {
                        times = it
                        it.toIntOrNull()?.let { n -> onActionChange(a.copy(repeat = n.coerceIn(1, 20))) }
                    },
                    label = stringResource(StringsR.string.cfg_run_times),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (a.repeat > 1) {
                    // All pauses share a 5-minute budget (the engine waits on them).
                    val maxGap = 300L / (a.repeat - 1)
                    var gapSecs by remember(a.repeatIntervalMs) { mutableStateOf((a.repeatIntervalMs / 1000).toString()) }
                    NothingInput(
                        value = gapSecs,
                        onValueChange = {
                            gapSecs = it
                            it.toLongOrNull()?.let { s -> onActionChange(a.copy(repeatIntervalMs = s.coerceIn(0, maxGap) * 1000)) }
                        },
                        label = stringResource(StringsR.string.cfg_seconds_between_runs, maxGap),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        is Action.Wait -> {
            val customLabel = stringResource(StringsR.string.cfg_custom)
            val waitLabels = waitPresets.map { stringResource(it.first) to it.second }
            val selected = waitLabels.firstOrNull { it.second == a.durationMs }?.first ?: customLabel
            var customSecs by remember(a.durationMs) { mutableStateOf((a.durationMs / 1000).toString()) }
            Column {
                NothingEnumSelector(
                    label = stringResource(StringsR.string.cfg_wait_for),
                    value = selected,
                    options = waitLabels.map { it.first } + customLabel,
                    onSelect = { label ->
                        waitLabels.firstOrNull { it.first == label }?.let {
                            onActionChange(a.copy(durationMs = it.second))
                        }
                    },
                )
                if (selected == customLabel) {
                    Spacer(modifier = Modifier.height(NothingSpacing.sm))
                    NothingInput(
                        value = customSecs,
                        onValueChange = {
                            customSecs = it
                            it.toLongOrNull()?.let { s -> onActionChange(a.copy(durationMs = s * 1000)) }
                        },
                        label = stringResource(StringsR.string.cfg_custom_seconds),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        is Action.SetFontScale -> {
            val percent = (a.scale * 100).toInt().coerceIn(85, 130)
            Text(
                text = stringResource(StringsR.string.cfg_font_scale_upper),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = NothingFonts.mono(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.xs))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
            ) {
                Text(
                    text = stringResource(StringsR.string.cfg_n_percent, percent),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontFamily = NothingFonts.mono(),
                    modifier = Modifier.width(56.dp),
                )
                androidx.compose.material3.Slider(
                    value = percent.toFloat(),
                    onValueChange = { v -> onActionChange(a.copy(scale = (v / 100f))) },
                    valueRange = 85f..130f,
                    modifier = Modifier.weight(1f),
                )
            }
            BooleanRow(
                label = stringResource(StringsR.string.cfg_revert_when_ends),
                checked = a.restore,
                onChange = { onActionChange(a.copy(restore = it)) },
            )
        }

        is Action.SetNightLight -> {
            BooleanRow(
                label = stringResource(StringsR.string.cfg_night_light_enabled),
                checked = a.on,
                onChange = { onActionChange(a.copy(on = it)) },
            )
            if (a.on) {
                BooleanRow(
                    label = stringResource(StringsR.string.cfg_custom_warmth),
                    checked = a.temperature != null,
                    onChange = { on -> onActionChange(a.copy(temperature = if (on) 3900 else null)) },
                )
                val temp = a.temperature
                if (temp != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                    ) {
                        Text(
                            text = stringResource(StringsR.string.cfg_n_kelvin, temp),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontFamily = NothingFonts.mono(),
                            modifier = Modifier.width(56.dp),
                        )
                        androidx.compose.material3.Slider(
                            value = temp.toFloat(),
                            onValueChange = { v -> onActionChange(a.copy(temperature = v.toInt())) },
                            valueRange = 2000f..4500f,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            BooleanRow(
                label = stringResource(StringsR.string.cfg_revert_when_ends),
                checked = a.restore,
                onChange = { onActionChange(a.copy(restore = it)) },
            )
        }

        is Action.SetColorInversion -> {
            BooleanRow(
                label = stringResource(StringsR.string.cfg_color_inversion_enabled),
                checked = a.on,
                onChange = { onActionChange(a.copy(on = it)) },
            )
            BooleanRow(
                label = stringResource(StringsR.string.cfg_revert_when_ends),
                checked = a.restore,
                onChange = { onActionChange(a.copy(restore = it)) },
            )
        }

        is Action.SetDaltonizer -> {
            BooleanRow(
                label = stringResource(StringsR.string.cfg_color_correction_enabled),
                checked = a.on,
                onChange = { onActionChange(a.copy(on = it)) },
            )
            BooleanRow(
                label = stringResource(StringsR.string.cfg_revert_when_ends),
                checked = a.restore,
                onChange = { onActionChange(a.copy(restore = it)) },
            )
        }

        is Action.SetOneHandedMode -> {
            BooleanRow(
                label = stringResource(StringsR.string.cfg_one_handed_enabled),
                checked = a.on,
                onChange = { onActionChange(a.copy(on = it)) },
            )
            BooleanRow(
                label = stringResource(StringsR.string.cfg_revert_when_ends),
                checked = a.restore,
                onChange = { onActionChange(a.copy(restore = it)) },
            )
        }

        is Action.SetSensorPrivacy -> {
            val ctx = LocalContext.current
            NothingTypedSelector(
                label = stringResource(StringsR.string.cfg_sensor),
                selected = a.sensor,
                options = PrivacySensor.entries,
                optionLabel = { localizedEnumLabel(ctx, it) },
                onSelect = { onActionChange(a.copy(sensor = it)) },
                infoText = stringResource(StringsR.string.cfg_sensor_info),
            )
            BooleanRow(
                label = stringResource(StringsR.string.cfg_sensor_blocked),
                checked = a.blocked,
                onChange = { onActionChange(a.copy(blocked = it)) },
            )
        }

        is Action.SetAlarm -> {
            Row(modifier = Modifier.fillMaxWidth()) {
                NothingInput(
                    value = a.hour.toString(),
                    onValueChange = {
                        onActionChange(a.copy(hour = it.toIntOrNull()?.coerceIn(0, 23) ?: 0))
                    },
                    label = stringResource(StringsR.string.cfg_hour),
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(NothingSpacing.sm))
                NothingInput(
                    value = a.minute.toString(),
                    onValueChange = {
                        onActionChange(a.copy(minute = it.toIntOrNull()?.coerceIn(0, 59) ?: 0))
                    },
                    label = stringResource(StringsR.string.cfg_minute),
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingInput(
                value = a.label,
                onValueChange = { onActionChange(a.copy(label = it)) },
                label = stringResource(StringsR.string.cfg_label_opt),
                modifier = Modifier.fillMaxWidth(),
            )
            BooleanRow(
                label = stringResource(StringsR.string.cfg_set_silently),
                checked = a.skipUi,
                onChange = { onActionChange(a.copy(skipUi = it)) },
            )
        }

        is Action.SetTimer -> {
            val ctx = LocalContext.current
            val timerWarning = remember(ctx) { ClockCapabilityProbe.timerExtrasWarning(ctx) }
            timerWarning?.let { warning ->
                Text(
                    text = warning,
                    style = MaterialTheme.typography.labelSmall,
                    color = NothingColors.warning,
                    modifier = Modifier.padding(bottom = NothingSpacing.sm),
                )
            }
            val customLabel = stringResource(StringsR.string.cfg_custom)
            val waitLabels = waitPresets.map { stringResource(it.first) to it.second }
            val selected = waitLabels.firstOrNull { it.second == a.seconds * 1_000L }?.first ?: customLabel
            var customSecs by remember(a.seconds) { mutableStateOf(a.seconds.toString()) }
            NothingEnumSelector(
                label = stringResource(StringsR.string.cfg_duration),
                value = selected,
                options = waitLabels.map { it.first } + customLabel,
                onSelect = { label ->
                    waitLabels.firstOrNull { it.first == label }?.let {
                        onActionChange(a.copy(seconds = (it.second / 1_000).toInt()))
                    }
                },
            )
            if (selected == customLabel) {
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                NothingInput(
                    value = customSecs,
                    onValueChange = {
                        customSecs = it
                        it.toIntOrNull()?.let { s -> onActionChange(a.copy(seconds = s)) }
                    },
                    label = stringResource(StringsR.string.cfg_custom_seconds),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingInput(
                value = a.label,
                onValueChange = { onActionChange(a.copy(label = it)) },
                label = stringResource(StringsR.string.cfg_label_opt),
                modifier = Modifier.fillMaxWidth(),
            )
            BooleanRow(
                label = stringResource(StringsR.string.cfg_set_silently),
                checked = a.skipUi,
                onChange = { onActionChange(a.copy(skipUi = it)) },
            )
        }

        is Action.OpenClock -> {
            val ctx = LocalContext.current
            NothingTypedSelector(
                label = stringResource(StringsR.string.cfg_section),
                selected = a.section,
                options = ClockSection.entries,
                optionLabel = { localizedEnumLabel(ctx, it) },
                onSelect = { onActionChange(a.copy(section = it)) },
                infoText = stringResource(StringsR.string.cfg_section_info),
            )
        }

        else -> {
            Text(
                text = localizedActionDescription(contentContext, action),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = NothingFonts.mono(),
            )
        }
    }
}

/** All glyph design types as (label, default action) pairs, filtered to what
 *  this hardware can render - stripe-only types are dropped on matrix phones
 *  and vice versa, same rule as the catalog rows. */
internal fun glyphDesignTypes(context: android.content.Context, caps: DeviceCapabilities): List<Pair<String, Action>> {
    // Studio-first: raw text/icon/number/matrix rows were dropped - a saved
    // or imported design (Glyph Studio, Glyph Museum) covers them better.
    return listOf(
        context.getString(StringsR.string.cfg_glyph_type_design) to Action.GlyphIcon("check"),
        context.getString(StringsR.string.cfg_glyph_type_preset) to Action.GlyphPreset("sleep"),
        context.getString(StringsR.string.cfg_glyph_type_animation) to Action.GlyphAnimate(),
        context.getString(StringsR.string.cfg_glyph_type_progress) to Action.GlyphProgress(50),
        context.getString(StringsR.string.cfg_glyph_type_countdown) to Action.GlyphCountdown(30),
        context.getString(StringsR.string.cfg_glyph_type_music) to Action.GlyphMusic(),
        context.getString(StringsR.string.cfg_glyph_type_light_stripe) to Action.SetGlyph(true),
        context.getString(StringsR.string.cfg_glyph_type_light) to Action.SetGlyphMatrix(colors = List(625) { 0xFFFFFF.toInt() }),
        // Torch plus glyph at full brightness - a flashlight that works face-down.
        context.getString(StringsR.string.cfg_glyph_type_flashlight) to
            Action.Group(
                name = context.getString(StringsR.string.cfg_glyph_flashlight_group),
                actions =
                    listOf(
                        Action.SetFlashlight(true),
                        if (caps.hasGlyphMatrix) {
                            Action.SetGlyphMatrix(colors = List(625) { 0xFFFFFF.toInt() })
                        } else {
                            Action.SetGlyph(true)
                        },
                    ),
            ),
    ).filter { (_, action) ->
        val required = CapabilityRequirements.derive(Trigger.Immediate, listOf(action))
        !com.tdvorak.nothingmodes.ui.util.isHardwareBlocked(required, caps)
    }
}

/** Saved-design chips plus links to Glyph Studio / Glyph Museum, shown under
 *  the design-type selector so every glyph entry point lives in one sheet. */
@Composable
private fun GlyphSheetExtras(
    onOpenGlyphStudio: (() -> Unit)?,
    onOpenGlyphMuseum: (() -> Unit)?,
    onPickSaved: (String) -> Unit,
) {
    val context = LocalContext.current
    val savedDesigns = remember { com.tdvorak.nothingmodes.nothing.CustomGlyphStore(context).names() }
    if (savedDesigns.isNotEmpty()) {
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        Text(
            text = stringResource(StringsR.string.cfg_saved_designs_upper),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = NothingFonts.mono(),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.xs))
        Row(horizontalArrangement = Arrangement.spacedBy(NothingSpacing.xs)) {
            savedDesigns.take(4).forEach { name ->
                NothingPillButton(text = name, onClick = { onPickSaved(name) })
            }
        }
    }
    if (onOpenGlyphStudio != null || onOpenGlyphMuseum != null) {
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        Row(horizontalArrangement = Arrangement.spacedBy(NothingSpacing.xs)) {
            if (onOpenGlyphStudio != null) {
                NothingPillButton(text = stringResource(StringsR.string.cfg_open_glyph_studio), onClick = onOpenGlyphStudio)
            }
            if (onOpenGlyphMuseum != null) {
                NothingPillButton(text = stringResource(StringsR.string.glyph_prev_museum), onClick = onOpenGlyphMuseum)
            }
        }
    }
}

/** Display label for a canonical glyph preset name - "charging_start" → "Charging start". */
internal fun glyphPresetLabel(name: String): String =
    name.split('_').joinToString(" ") { part ->
        if (part.equals("dnd", true) || part.equals("aod", true)) part.uppercase()
        else part.replaceFirstChar { it.uppercase() }
    }

internal fun localizedGlyphPresetLabel(
    context: android.content.Context,
    name: String,
): String {
    val res =
        when (name) {
            "sleep" -> StringsR.string.glyph_preset_sleep
            "morning" -> StringsR.string.glyph_preset_morning
            "work" -> StringsR.string.glyph_preset_work
            "dnd" -> StringsR.string.glyph_preset_dnd
            "dnd_off" -> StringsR.string.glyph_preset_dnd_off
            "fired" -> StringsR.string.glyph_preset_fired
            "error" -> StringsR.string.glyph_preset_error
            "success" -> StringsR.string.glyph_preset_success
            "charging_start" -> StringsR.string.glyph_preset_charging_start
            "charging_complete" -> StringsR.string.glyph_preset_charging_complete
            "call" -> StringsR.string.glyph_preset_call
            "sms" -> StringsR.string.glyph_preset_sms
            "timer" -> StringsR.string.glyph_preset_timer
            "timer_done" -> StringsR.string.glyph_preset_timer_done
            "alarm" -> StringsR.string.glyph_preset_alarm
            "notification_low" -> StringsR.string.glyph_preset_notification_low
            "notification_high" -> StringsR.string.glyph_preset_notification_high
            "notification_critical" -> StringsR.string.glyph_preset_notification_critical
            "volume_25" -> StringsR.string.glyph_preset_volume_25
            "volume_50" -> StringsR.string.glyph_preset_volume_50
            "volume_75" -> StringsR.string.glyph_preset_volume_75
            "brightness_25" -> StringsR.string.glyph_preset_brightness_25
            "brightness_50" -> StringsR.string.glyph_preset_brightness_50
            "brightness_75" -> StringsR.string.glyph_preset_brightness_75
            "wifi" -> StringsR.string.glyph_preset_wifi
            "wifi_disconnected" -> StringsR.string.glyph_preset_wifi_disconnected
            "bluetooth" -> StringsR.string.glyph_preset_bluetooth
            "bluetooth_disconnected" -> StringsR.string.glyph_preset_bluetooth_disconnected
            "airplane" -> StringsR.string.glyph_preset_airplane
            "airplane_off" -> StringsR.string.glyph_preset_airplane_off
            "now_playing" -> StringsR.string.glyph_preset_now_playing
            "off" -> StringsR.string.glyph_preset_off
            else -> return glyphPresetLabel(name)
        }
    return context.getString(res)
}

/** Named glyph presets understood by the executor's presetFor() - canonical names only. */
internal val GLYPH_PRESET_NAMES =
    listOf(
        "sleep",
        "morning",
        "work",
        "dnd",
        "dnd_off",
        "fired",
        "error",
        "success",
        "charging_start",
        "charging_complete",
        "call",
        "sms",
        "timer",
        "timer_done",
        "alarm",
        "notification_low",
        "notification_high",
        "notification_critical",
        "volume_25",
        "volume_50",
        "volume_75",
        "brightness_25",
        "brightness_50",
        "brightness_75",
        "wifi",
        "wifi_disconnected",
        "bluetooth",
        "bluetooth_disconnected",
        "airplane",
        "airplane_off",
        "now_playing",
        "off",
    )

internal val waitPresets =
    listOf(
        StringsR.string.cfg_wait_1s to 1_000L,
        StringsR.string.cfg_wait_5s to 5_000L,
        StringsR.string.cfg_wait_10s to 10_000L,
        StringsR.string.cfg_wait_30s to 30_000L,
        StringsR.string.cfg_wait_1m to 60_000L,
        StringsR.string.cfg_wait_5m to 300_000L,
    )

private val blinkPresets =
    listOf(
        StringsR.string.cfg_blink_slow to 1_000,
        StringsR.string.cfg_blink_normal to 500,
        StringsR.string.cfg_blink_fast to 250,
        StringsR.string.cfg_blink_strobe to 100,
    )

internal fun actionTitle(action: Action): String =
    when (action) {
        is Action.SetWifi -> "Wi-Fi"
        is Action.SetBluetooth -> "Bluetooth"
        is Action.ConnectBluetoothDevice -> "Connect Bluetooth device"
        is Action.DisconnectBluetoothDevice -> "Disconnect Bluetooth device"
        is Action.ForgetBluetoothDevice -> "Forget Bluetooth device"
        is Action.SetMobileData -> "Mobile data"
        is Action.SetAirplaneMode -> "Airplane mode"
        is Action.SetDarkMode -> "Dark mode"
        is Action.SetBrightness -> "Brightness"
        is Action.SetAutoBrightness -> "Auto brightness"
        is Action.SetExtraDim -> "Extra dim"
        is Action.SetUltraDim -> "Ultra dim"
        is Action.SetScreenTimeout -> "Screen timeout"
        is Action.SetWallpaper -> "Wallpaper"
        is Action.SetAlwaysOnDisplay -> "Always-on display"
        is Action.SetDnd -> "Do not disturb"
        is Action.SetVolume -> "Volume"
        is Action.Vibrate -> "Vibrate"
        is Action.SetAutoRotate -> "Auto-rotate"
        is Action.SetBatterySaver -> "Battery saver"
        is Action.SetLocationMode -> "Location mode"
        is Action.OpenSettingsScreen -> "Open settings"
        is Action.SetFlashlight -> "Flashlight"
        is Action.GlyphPreset -> "Glyph preset"
        is Action.GlyphText -> "Glyph text"
        is Action.GlyphScrollingText -> "Glyph scrolling text"
        is Action.GlyphIcon -> "Glyph design"
        is Action.SetGlyphInterface -> "Glyph interface"
        is Action.GlyphNumber -> "Glyph number"
        is Action.GlyphCountdown -> "Glyph countdown"
        is Action.GlyphMusic -> "Glyph music"
        is Action.CopyText -> "Copy text"
        is Action.SetVariable -> "Set variable"
        is Action.JsonExtract -> "Extract JSON field"
        is Action.WithPolicy -> actionTitle(action.action)
        is Action.OpenUrl -> "Open URL"
        is Action.LaunchApp -> "Launch app"
        is Action.ShowNotification -> "Show notification"
        is Action.Wait -> "Wait"
        is Action.SetRinger -> "Ringer mode"
        is Action.SetNfc -> "NFC"
        is Action.SetNothingFeature -> "Nothing feature"
        is Action.SetDataSaver -> "Data saver"
        is Action.SetStayAwake -> "Stay awake"
        is Action.SetHotspot -> "Hotspot"
        is Action.SetAutoSync -> "Auto-sync"
        is Action.SetRefreshRate -> "Refresh rate"
        is Action.SetScreenRotation -> "Screen rotation"
        is Action.MediaControl -> "Media control"
        is Action.SendSms -> "Send SMS"
        is Action.LockScreen -> "Lock screen"
        is Action.ClearNotifications -> "Clear notifications"
        is Action.TakeScreenshot -> "Take screenshot"
        is Action.WriteSetting -> "Write setting"
        is Action.SetGlyph -> "Glyph"
        is Action.SetGlyphMatrix -> "Glyph matrix"
        is Action.GlyphProgress -> "Glyph progress"
        is Action.GlyphAnimate -> "Glyph animate"
        is Action.GlyphTurnOff -> "Glyph off"
        is Action.SetFontScale -> "Font scale"
        is Action.SetNightLight -> "Night light"
        is Action.SetColorInversion -> "Color inversion"
        is Action.SetDaltonizer -> "Color correction"
        is Action.SetSensorPrivacy -> "Sensor privacy"
        is Action.SetOneHandedMode -> "One-handed mode"
        is Action.SetAlarm -> "Set alarm"
        is Action.SetTimer -> "Set timer"
        is Action.OpenClock -> "Open clock"
        is Action.HttpRequest -> "HTTP request"
        is Action.ShellCommand -> "Shell command"
        is Action.ShowToast -> "Show toast"
        is Action.SpeakText -> "Speak text"
        is Action.RunMode -> "Run automation"
        is Action.SetModeEnabled -> "Enable automation"
        is Action.RejectCall -> "Reject call"
        is Action.SpeakerPhone -> "Speakerphone"
        is Action.ForceStopApp -> "Force stop app"
        is Action.ExpandStatusBar -> "Expand status bar"
        is Action.SendBroadcast -> "Send broadcast"
        is Action.Conditional -> actionTitle(action.action)
        is Action.Group -> action.name
        is Action.DndExceptions -> "Silence notifications"
        is Action.PeriodicCleanup -> "Cleanup"
        is Action.AppUsageLimits -> "App usage limit"
        else -> "Action"
    }

/** Retry budgets offered in the picker, in minutes. The executor caps at 10. */
private val retryBudgetMinutes = listOf(1, 2, 5, 10)

@Composable
internal fun ConnectBluetoothDeviceConfig(
    action: Action.ConnectBluetoothDevice,
    onChange: (Action.ConnectBluetoothDevice) -> Unit,
) {
    var showPicker by remember { mutableStateOf(false) }
    val minutes = (action.retryBudgetMs / 60_000L).toInt().coerceIn(1, 10)
    Column {
        PermissionGate(
            permissions =
                listOf(
                    android.Manifest.permission.BLUETOOTH_CONNECT,
                    android.Manifest.permission.BLUETOOTH_SCAN,
                ),
            rationale = stringResource(StringsR.string.cfg_nearby_rationale),
            disclosure =
                combinedDisclosure(
                    listOf(
                        android.Manifest.permission.BLUETOOTH_CONNECT,
                        android.Manifest.permission.BLUETOOTH_SCAN,
                    ),
                    LocalContext.current,
                ),
            disclosureTitle = stringResource(StringsR.string.cfg_nearby_devices),
        ) {
            NothingPillButton(
                text = stringResource(StringsR.string.cfg_pick_paired_device),
                onClick = { showPicker = true },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        val chosen = action.deviceName?.takeIf { it.isNotBlank() }
        Text(
            text = chosen ?: stringResource(StringsR.string.cfg_no_device_selected),
            style = MaterialTheme.typography.bodyMedium,
            color =
                if (chosen == null) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            fontFamily = NothingFonts.mono(),
        )
        if (action.address.isNotBlank()) {
            Text(
                text = action.address,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = NothingFonts.mono(),
            )
        }
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        val retryLabels = retryBudgetMinutes.map { stringResource(StringsR.string.cfg_n_min, it) }
        NothingEnumSelector(
            label = stringResource(StringsR.string.cfg_keep_trying_for),
            value = stringResource(StringsR.string.cfg_n_min, minutes),
            options = retryLabels,
            onSelect = { label ->
                val picked = retryBudgetMinutes.getOrNull(retryLabels.indexOf(label)) ?: 2
                onChange(action.copy(retryBudgetMs = picked * 60_000L))
            },
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        BooleanRow(
            label = stringResource(StringsR.string.cfg_turn_bt_first),
            checked = action.enableRadio,
            onChange = { onChange(action.copy(enableRadio = it)) },
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        HelpText(
            text = stringResource(StringsR.string.cfg_bt_connect_help),
        )
    }
    if (showPicker) {
        BondedDevicePickerDialog(
            onSelect = { name, address ->
                if (address != null) onChange(action.copy(deviceName = name, address = address))
                showPicker = false
            },
            onDismiss = { showPicker = false },
        )
    }
}

/**
 * Shared config for disconnect / forget: pick one bonded device, no other
 * knobs. Both actions run hidden APIs and require Shizuku.
 */
@Composable
internal fun BluetoothDeviceOnlyConfig(
    chosenName: String?,
    chosenAddress: String,
    onPick: (String?, String?) -> Unit,
) {
    var showPicker by remember { mutableStateOf(false) }
    Column {
        PermissionGate(
            permissions =
                listOf(
                    android.Manifest.permission.BLUETOOTH_CONNECT,
                    android.Manifest.permission.BLUETOOTH_SCAN,
                ),
            rationale = stringResource(StringsR.string.cfg_nearby_rationale),
            disclosure =
                combinedDisclosure(
                    listOf(
                        android.Manifest.permission.BLUETOOTH_CONNECT,
                        android.Manifest.permission.BLUETOOTH_SCAN,
                    ),
                    LocalContext.current,
                ),
            disclosureTitle = stringResource(StringsR.string.cfg_nearby_devices),
        ) {
            NothingPillButton(
                text = stringResource(StringsR.string.cfg_pick_paired_device),
                onClick = { showPicker = true },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        Text(
            text = chosenName?.takeIf { it.isNotBlank() } ?: stringResource(StringsR.string.cfg_no_device_selected),
            style = MaterialTheme.typography.bodyMedium,
            color =
                if (chosenName.isNullOrBlank()) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            fontFamily = NothingFonts.mono(),
        )
        if (chosenAddress.isNotBlank()) {
            Text(
                text = chosenAddress,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = NothingFonts.mono(),
            )
        }
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        HelpText(
            text = stringResource(StringsR.string.cfg_bt_only_help),
        )
    }
    if (showPicker) {
        BondedDevicePickerDialog(
            onSelect = { name, address ->
                if (address != null) onPick(name, address)
                showPicker = false
            },
            onDismiss = { showPicker = false },
        )
    }
}

@Composable
internal fun DisconnectBluetoothDeviceConfig(
    action: Action.DisconnectBluetoothDevice,
    onChange: (Action.DisconnectBluetoothDevice) -> Unit,
) {
    BluetoothDeviceOnlyConfig(
        chosenName = action.deviceName,
        chosenAddress = action.address,
        onPick = { name, address ->
            if (address != null) onChange(action.copy(deviceName = name, address = address))
        },
    )
}

@Composable
internal fun ForgetBluetoothDeviceConfig(
    action: Action.ForgetBluetoothDevice,
    onChange: (Action.ForgetBluetoothDevice) -> Unit,
) {
    BluetoothDeviceOnlyConfig(
        chosenName = action.deviceName,
        chosenAddress = action.address,
        onPick = { name, address ->
            if (address != null) onChange(action.copy(deviceName = name, address = address))
        },
    )
}

@Composable
private fun BooleanRow(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    val displayLabel =
        if (label.endsWith(" enabled", ignoreCase = true)) {
            label.removeSuffix(" enabled")
        } else {
            label
        }
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable { onChange(!checked) }
                .padding(vertical = NothingSpacing.sm),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = displayLabel,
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
internal fun RingerModeSelector(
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
    Text(
        text = stringResource(StringsR.string.cfg_ringer_help),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontFamily = NothingFonts.mono(),
        modifier = Modifier.padding(top = NothingSpacing.sm),
    )
}

@Composable
internal fun MusicStyleSelector(
    style: String,
    onChange: (String) -> Unit,
) {
    val styles = MusicVisualizerStyles.ALL
    styles.forEach { s ->
        RadioOption(
            text = s.replaceFirstChar { it.uppercase() },
            selected = style == s,
            onClick = { onChange(s) },
        )
    }
}

/** Real device maximum for a stream - Media/Ring/Alarm/Notification differ. */
internal fun streamMaxLevel(
    context: android.content.Context,
    stream: VolumeStream,
): Int {
    val audio = context.getSystemService(android.media.AudioManager::class.java)
    return runCatching {
        audio?.getStreamMaxVolume(
            when (stream) {
                VolumeStream.MEDIA -> android.media.AudioManager.STREAM_MUSIC
                VolumeStream.RING -> android.media.AudioManager.STREAM_RING
                VolumeStream.ALARM -> android.media.AudioManager.STREAM_ALARM
                VolumeStream.NOTIFICATION -> android.media.AudioManager.STREAM_NOTIFICATION
            },
        )
    }.getOrNull() ?: 15
}

/** Volume level as a percentage slider - shared by actions and conditions. */
@Composable
internal fun VolumePercentSlider(
    stream: VolumeStream,
    level: Int,
    onLevel: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val maxLevel = remember(stream) { streamMaxLevel(context, stream) }
    val percent = if (maxLevel > 0) (level * 100 / maxLevel).coerceIn(0, 100) else 0

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
    ) {
        Text(
            text = stringResource(StringsR.string.cfg_n_percent, percent),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontFamily = NothingFonts.mono(),
            modifier = Modifier.width(56.dp),
        )
        androidx.compose.material3.Slider(
            value = percent.toFloat(),
            onValueChange = { v ->
                onLevel((v / 100f * maxLevel).toInt().coerceIn(0, maxLevel))
            },
            valueRange = 0f..100f,
            enabled = enabled,
            modifier = Modifier.weight(1f),
        )
    }
}

/** Volume as a percentage slider against the real stream maximum. */
@Composable
internal fun VolumeRow(
    action: Action.SetVolume,
    onChange: (Action.SetVolume) -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    Column {
        VolumeStream.entries.forEach { stream ->
            val included = stream in action.volumes
            val maxLevel = remember(stream) { streamMaxLevel(context, stream) }
            val level = action.volumes[stream] ?: (maxLevel / 2)
            BooleanRow(
                label = localizedEnumLabel(context, stream),
                checked = included,
                onChange = { on ->
                    onChange(
                        action.copy(
                            volumes =
                                if (on) {
                                    action.volumes + (stream to (action.volumes[stream] ?: (maxLevel / 2)))
                                } else {
                                    action.volumes - stream
                                },
                        ),
                    )
                },
            )
            VolumePercentSlider(
                stream = stream,
                level = if (included) level else 0,
                onLevel = { onChange(action.copy(volumes = action.volumes + (stream to it))) },
                enabled = included,
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
        }
    }
}

internal fun parseColorHex(text: String): Int? =
    runCatching {
        val hex = text.removePrefix("#").removePrefix("0x")
        if (hex.length != 6) return@runCatching null
        Integer.parseInt(hex, 16) or 0xFF000000.toInt()
    }.getOrNull()

/** Loads automations for the Run/Enable automation pickers. */
@HiltViewModel
class AutomationPickerViewModel
    @Inject
    constructor(
        store: com.tdvorak.nothingmodes.engine.runtime.AutomationStore,
    ) : androidx.lifecycle.ViewModel() {
        data class AutomationEntry(
            val id: String,
            val name: String,
        )

        val automations = kotlinx.coroutines.flow.MutableStateFlow<List<AutomationEntry>>(emptyList())

        init {
            viewModelScope.launch {
                automations.value =
                    store.all().map {
                        AutomationEntry(it.id.value, it.name)
                    }
            }
        }
    }

/** Dropdown of saved modes and routines that an automation can start or control. */
@Composable
internal fun AutomationSelector(
    currentId: String,
    onSelect: (String) -> Unit,
    viewModel: AutomationPickerViewModel = hiltViewModel(),
) {
    val options by viewModel.automations.collectAsState()
    val current = options.firstOrNull { it.id == currentId }
    NothingEnumSelector(
        label = stringResource(StringsR.string.cfg_automation),
        value = current?.name ?: stringResource(StringsR.string.cfg_pick_automation),
        options = options.map { it.name },
        onSelect = { sel -> options.firstOrNull { it.name == sel }?.let { onSelect(it.id) } },
    )
}

private val TEMPLATE_TOKEN_OPTIONS =
    listOf(
        "{trigger.title}",
        "{trigger.sender}",
        "{battery.level}",
        "{wifi.ssid}",
        "{time}",
        "{active_modes}",
    )

private val STEP_DELAY_OPTIONS_MS = listOf(0L, 1_000L, 3_000L, 5_000L, 10_000L)

@Composable
private fun TokenChipRow(
    onInsert: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(NothingSpacing.xs),
    ) {
        TEMPLATE_TOKEN_OPTIONS.forEach { token ->
            NothingFilterChip(
                text = token,
                selected = false,
                onClick = { onInsert(token) },
            )
        }
    }
}

@Composable
private fun StepPolicyEditor(
    onError: ActionErrorPolicy,
    delayMs: Long,
    onErrorChange: (ActionErrorPolicy) -> Unit,
    onDelayChange: (Long) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(StringsR.string.cfg_step_policy_upper),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontFamily = NothingFonts.mono(),
        )
        Text(
            text = stringResource(StringsR.string.cfg_step_policy_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = NothingFonts.mono(),
            modifier = Modifier.padding(top = 2.dp, bottom = NothingSpacing.sm),
        )
        Text(
            text = stringResource(StringsR.string.cfg_on_error_upper),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = NothingFonts.mono(),
            modifier = Modifier.padding(bottom = NothingSpacing.xs),
        )
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(NothingSpacing.xs),
        ) {
            listOf(
                ActionErrorPolicy.CONTINUE to stringResource(StringsR.string.cfg_policy_continue),
                ActionErrorPolicy.RETRY_ONCE to stringResource(StringsR.string.cfg_policy_retry),
                ActionErrorPolicy.STOP to stringResource(StringsR.string.cfg_policy_stop),
            ).forEach { (policy, label) ->
                NothingFilterChip(
                    text = label,
                    selected = onError == policy,
                    onClick = { onErrorChange(policy) },
                )
            }
        }
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        Text(
            text = stringResource(StringsR.string.cfg_delay_before_upper),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = NothingFonts.mono(),
            modifier = Modifier.padding(bottom = NothingSpacing.xs),
        )
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(NothingSpacing.xs),
        ) {
            STEP_DELAY_OPTIONS_MS.forEach { ms ->
                NothingFilterChip(
                    text = stringResource(StringsR.string.cfg_delay_n_sec, (ms / 1_000L).toInt()),
                    selected = delayMs == ms,
                    onClick = { onDelayChange(ms) },
                )
            }
        }
    }
}
