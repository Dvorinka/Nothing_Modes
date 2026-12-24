package com.tdvorak.nothingmodes.ui.screens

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
import com.tdvorak.nothingmodes.engine.model.SettingsScreen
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
    endAction: Boolean = false,
) {
    val initialPolicy = action as? Action.WithPolicy
    var current by remember(action) { mutableStateOf(action.ungatedSelf()) }
    var onErrorPolicy by remember(action) { mutableStateOf(initialPolicy?.onError ?: ActionErrorPolicy.CONTINUE) }
    var stepDelayMs by remember(action) { mutableStateOf(initialPolicy?.delayMs ?: 0L) }
    val initialGate = action.conditionGate
    var gateConditions by remember(action) { mutableStateOf(gateConditionRows(initialGate)) }
    var gateMode by remember(action) {
        mutableStateOf(if (initialGate is Condition.Or) ConditionMode.ANY else ConditionMode.ALL)
    }
    var gateEditorIndex by remember { mutableStateOf<Int?>(null) }
    var gateEditorCondition by remember { mutableStateOf<Condition?>(null) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
                    text = actionTitle(current),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                NothingCircleIconButton(Icons.Outlined.Close, "Close", onDismiss, subtle = true)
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
                    actionFeatureDescription(current)
                        ?: actionRequirementHint(current)
                        ?: actionDescription(current)
                } else {
                    actionRequirementHint(current)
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
                val designTypes = remember(caps) { glyphDesignTypes(caps) }
                // Hardware without glyph support filters the list to empty -
                // hide the selector entirely rather than crash on .first().
                if (designTypes.isNotEmpty()) {
                    NothingEnumSelector(
                        label = "Design type",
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
                    onAdd = { condition ->
                        gateEditorIndex = null
                        gateEditorCondition = condition
                    },
                    onEdit = { index ->
                        gateEditorIndex = index
                        gateEditorCondition = gateConditions.getOrNull(index)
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
                text = "Done",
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
                gateConditions =
                    if (index != null && index < gateConditions.size) {
                        gateConditions.toMutableList().also { it[index] = updated }
                    } else {
                        gateConditions + updated
                    }
                gateEditorIndex = null
                gateEditorCondition = null
            },
            onDismiss = {
                gateEditorIndex = null
                gateEditorCondition = null
            },
        )
    }
}

private fun gateConditionRows(condition: Condition?): List<Condition> =
    when (condition) {
        null -> emptyList()
        is Condition.And -> condition.all
        is Condition.Or -> condition.any
        else -> listOf(condition)
    }

private fun combineGateConditions(
    conditions: List<Condition>,
    mode: ConditionMode,
): Condition? =
    when {
        conditions.isEmpty() -> null
        conditions.size == 1 -> conditions.single()
        mode == ConditionMode.ANY -> Condition.Or(conditions)
        else -> Condition.And(conditions)
    }

@Composable
private fun ActionGateEditor(
    conditions: List<Condition>,
    endAction: Boolean,
    mode: ConditionMode,
    onModeChange: (ConditionMode) -> Unit,
    onAdd: (Condition) -> Unit,
    onEdit: (Int) -> Unit,
    onRemove: (Int) -> Unit,
) {
    val units = rememberUnits()
    val items = remember { conditionCatalogItems() }
    val gateTimingText =
        if (endAction) {
            "Checked when this automation ends. If false, only this end action is skipped; the mode or routine still ends normally."
        } else {
            "Checked once when this automation starts. If false, only this action is skipped; the mode or routine still runs."
        }

    Text(
        text = "ONLY IF",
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
                text = conditionDescription(condition, units),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontFamily = NothingFonts.mono(),
                modifier = Modifier.weight(1f),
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

    if (conditions.size > 1) {
        NothingEnumSelector(
            label = "Requirements are met when",
            value = if (mode == ConditionMode.ANY) "Any requirement is true" else "All requirements are true",
            options = listOf("All requirements are true", "Any requirement is true"),
            onSelect = { selected ->
                onModeChange(if (selected == "Any requirement is true") ConditionMode.ANY else ConditionMode.ALL)
            },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
    }

    NothingEnumSelector(
        label = if (conditions.isEmpty()) "Add requirement" else "Add another requirement",
        value = "Choose a type",
        options = items.map { it.label },
        onSelect = { label ->
            items.firstOrNull { it.label == label }?.let { onAdd(it.condition) }
        },
        modifier = Modifier.fillMaxWidth(),
        infoText = "These requirements gate only this action. Use the automation-level ONLY IF section when the whole mode or routine should not run.",
    )
}

@Composable
fun ActionConfigContent(
    action: Action,
    onActionChange: (Action) -> Unit,
    caps: DeviceCapabilities = DeviceCapabilities(),
) {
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
                label = "Wi-Fi enabled",
                checked = a.on,
                onChange = { onActionChange(a.copy(on = it)) },
            )
        }

        is Action.SetBluetooth -> {
            BooleanRow(
                label = "Bluetooth enabled",
                checked = a.on,
                onChange = { onActionChange(a.copy(on = it)) },
            )
            // Explicit revert (#77): snapshot-restore is the default; turning
            // this off leaves Bluetooth as-is when the mode/routine ends.
            BooleanRow(
                label = "Revert when it ends",
                checked = a.restore,
                onChange = { onActionChange(a.copy(restore = it)) },
            )
        }

        is Action.ConnectBluetoothDevice -> ConnectBluetoothDeviceConfig(a, onActionChange)

        is Action.DisconnectBluetoothDevice -> DisconnectBluetoothDeviceConfig(a, onActionChange)

        is Action.ForgetBluetoothDevice -> ForgetBluetoothDeviceConfig(a, onActionChange)

        is Action.SetMobileData -> {
            BooleanRow(
                label = "Mobile data enabled",
                checked = a.on,
                onChange = { onActionChange(a.copy(on = it)) },
            )
        }

        is Action.SetAirplaneMode -> {
            BooleanRow(
                label = "Airplane mode enabled",
                checked = a.on,
                onChange = { onActionChange(a.copy(on = it)) },
            )
        }

        is Action.SetDarkMode -> {
            NothingEnumSelector(
                label = "Dark mode",
                value = a.mode.name.enumLabel(),
                options = enumLabelList<NightMode>(),
                onSelect = { onActionChange(a.copy(mode = enumByLabel<NightMode>(it))) },
            )
        }

        is Action.SetBrightness -> {
            // Percentage slider (0-100) mapped to 0-255 internally.
            val percent = (a.level.toFloat() / 255f * 100f).toInt().coerceIn(0, 100)
            Text(
                text = "BRIGHTNESS",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = NothingFonts.mono(),
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(15, 25, 50).forEach { preset ->
                    val level = (preset * 255 + 50) / 100
                    NothingFilterChip("$preset%", a.level == level, { onActionChange(a.copy(level = level)) }, onCard = true)
                }
                NothingFilterChip("Auto", false, { onActionChange(Action.SetAutoBrightness(on = true)) }, onCard = true)
            }
            Spacer(modifier = Modifier.height(NothingSpacing.xs))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
            ) {
                Text(
                    text = "$percent%",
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
                label = "Auto brightness enabled",
                checked = a.on,
                onChange = { onActionChange(a.copy(on = it)) },
            )
        }

        is Action.SetExtraDim -> {
            BooleanRow(
                label = "Extra dim enabled",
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
                label = "Ultra dim overlay",
                checked = enabled,
                onChange = { on -> onActionChange(a.copy(percent = if (on) level else 0)) },
            )
            if (enabled) {
                Text(
                    text = "DIMMING INTENSITY",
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
                        text = "$level%",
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
                    text = "Without the optional accessibility dim service, Android 12+ may cap the overlay near 80%. With usage access, Ultra Dim pauses itself in secure apps such as Google Play so taps keep working.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            BooleanRow(
                label = "Revert when it ends",
                checked = a.restore,
                onChange = { onActionChange(a.copy(restore = it)) },
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            val canOverlay = UltraDimController.canDrawOverlays(context)
            var showOverlayDisclosure by remember { mutableStateOf(false) }
            NothingPillButton(
                text =
                    when {
                        previewing -> "Previewing…"
                        canOverlay -> "Preview on screen"
                        else -> "Grant overlay permission"
                    },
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
                val copy = specialAccessDisclosure(SpecialAccess.OVERLAY)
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
                    text = "The overlay needs the \"Display over other apps\" permission to dim the screen.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                )
            }
            if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
                Spacer(modifier = Modifier.height(NothingSpacing.xs))
                Text(
                    text = "Live dim controls - the ±10% notification, slider panel and turn-off action - need the notification permission.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                )
                Spacer(modifier = Modifier.height(NothingSpacing.xs))
                NothingPillButton(
                    text = "Enable dim controls",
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
                label = "Timeout",
                value = selected ?: a.timeoutMs.toString(),
                options = screenTimeoutPresets.map { it.first },
                infoText = "How long the screen stays on before it sleeps.",
                onSelect = { label ->
                    screenTimeoutPresets.firstOrNull { it.first == label }?.let {
                        onActionChange(a.copy(timeoutMs = it.second))
                    }
                },
            )
        }

        is Action.SetStayAwake -> {
            BooleanRow(
                label = "Stay awake while charging",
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
            Column {
                NothingEnumSelector(
                    label = "AOD mode",
                    value = a.mode.name.enumLabel(),
                    options = enumLabelList<AodMode>(),
                    onSelect = { onActionChange(a.copy(mode = enumByLabel<AodMode>(it))) },
                    infoText = "Off, tap-to-show, always on, or on a daily schedule. Schedule needs the hours below.",
                )
                Text(
                    text =
                        when (a.mode) {
                            AodMode.OFF -> "AOD is turned off."
                            AodMode.TAP_TO_SHOW -> "Screen lights up when tapped while dozing."
                            AodMode.ALWAYS_ON -> "Screen stays on at all times."
                            AodMode.SCHEDULE -> "AOD is active only within the hours below."
                        },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                    modifier = Modifier.padding(top = NothingSpacing.sm),
                )
                if (a.mode == AodMode.SCHEDULE) {
                    Spacer(modifier = Modifier.height(NothingSpacing.sm))
                    Text(
                        text = "Start",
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
                            label = "Hour",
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
                            label = "Minute",
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(modifier = Modifier.height(NothingSpacing.sm))
                    Text(
                        text = "End",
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
                            label = "Hour",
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
                            label = "Minute",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        is Action.SetDnd -> {
            NothingEnumSelector(
                label = "DND mode",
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
                label = "Duration",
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
                label = "Auto-rotate enabled",
                checked = a.on,
                onChange = { onActionChange(a.copy(on = it)) },
            )
        }

        is Action.SetBatterySaver -> {
            BooleanRow(
                label = "Battery saver enabled",
                checked = a.on,
                onChange = { onActionChange(a.copy(on = it)) },
            )
        }

        is Action.SetLocationMode -> {
            Column {
                NothingEnumSelector(
                    label = "Location mode",
                    value = a.mode.name.enumLabel(),
                    options = enumLabelList<LocationMode>(),
                    onSelect = { onActionChange(a.copy(mode = enumByLabel<LocationMode>(it))) },
                )
                Text(
                    text = "System-wide location switch and accuracy mode. High accuracy uses GPS + networks; Battery saving uses networks only; Device only uses GPS; Off disables location.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                    modifier = Modifier.padding(top = NothingSpacing.sm),
                )
            }
        }

        is Action.OpenSettingsScreen -> {
            Column {
                NothingEnumSelector(
                    label = "Settings screen",
                    value = a.screen.name.enumLabel(),
                    options = enumLabelList<SettingsScreen>(),
                    onSelect = { onActionChange(a.copy(screen = enumByLabel<SettingsScreen>(it))) },
                )
                Text(
                    text = "Opens the selected Android Settings page. App details requires a package name below.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                    modifier = Modifier.padding(top = NothingSpacing.sm),
                )
                if (a.screen == SettingsScreen.APP_DETAILS) {
                    Spacer(modifier = Modifier.height(NothingSpacing.sm))
                    NothingInput(
                        value = a.pkg ?: "",
                        onValueChange = { onActionChange(a.copy(pkg = it.takeIf { it.isNotBlank() })) },
                        label = "Package name",
                        placeholder = "com.android.vending",
                        infoText = "The app's package id - shown in Settings → Apps → (app) → App details, or in its Play Store URL.",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        is Action.SetFlashlight -> {
            Column {
                BooleanRow(
                    label = "Flashlight",
                    checked = a.on,
                    onChange = { onActionChange(a.copy(on = it)) },
                )
                Text(
                    text = "Camera flashlight. The engine reads state where possible, but some devices report it unreliably; restore may not always return to the exact previous state.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                )
            }
        }

        is Action.GlyphPreset -> {
            val presetLabels = remember { GLYPH_PRESET_NAMES.map { glyphPresetLabel(it) } }
            NothingEnumSelector(
                label = "Preset",
                value = glyphPresetLabel(a.preset),
                options = presetLabels,
                onSelect = { label ->
                    GLYPH_PRESET_NAMES.getOrNull(presetLabels.indexOf(label))?.let {
                        onActionChange(a.copy(preset = it))
                    }
                },
                infoText = "A named glyph animation shipped with the app - flashes once when the action runs.",
            )
        }

        is Action.GlyphText -> {
            NothingInput(
                value = a.text,
                onValueChange = { onActionChange(a.copy(text = it)) },
                label = "Text",
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.xs))
            TokenChipRow(onInsert = { tok -> onActionChange(a.copy(text = a.text + tok)) })
        }

        is Action.GlyphScrollingText -> {
            NothingInput(
                value = a.text,
                onValueChange = { onActionChange(a.copy(text = it)) },
                label = "Scrolling text",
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
                label = "Number (0-99)",
                modifier = Modifier.fillMaxWidth(),
            )
        }

        is Action.GlyphCountdown -> {
            NothingInput(
                value = a.seconds.toString(),
                onValueChange = { onActionChange(a.copy(seconds = it.toIntOrNull() ?: a.seconds)) },
                label = "Seconds (1-599)",
                modifier = Modifier.fillMaxWidth(),
            )
        }

        is Action.GlyphMusic -> {
            val ctx = LocalContext.current
            PermissionGate(
                permissions = listOf(android.Manifest.permission.RECORD_AUDIO),
                rationale = "The music visualizer needs microphone access to analyse playback audio and drive the Glyph Matrix.",
                disclosure =
                    "Nothing Modes uses the microphone to capture playback audio for the live music-reactive Glyph visualizer. " +
                        "This lets the glyph react to music playing through the speaker, headphones, or Bluetooth devices. " +
                        "Audio is processed on your device and is never recorded, stored, sold, or shared.",
            ) {
                val hasMediaProjection = remember { MediaProjectionRequestActivity.isGranted() }
                Text(
                    text = "Live music-reactive visualizer. Stays active until Glyph off or another glyph action. Grant audio capture to react to music playing through headphones or Bluetooth.",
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
                    text = if (hasMediaProjection) "Audio capture granted" else "Grant audio capture for headphones",
                    onClick = { ctx.startActivity(MediaProjectionRequestActivity.intent(ctx)) },
                    enabled = !hasMediaProjection,
                )
            }
        }

        is Action.CopyText -> {
            NothingInput(
                value = a.text,
                onValueChange = { onActionChange(a.copy(text = it)) },
                label = "Text to copy",
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.xs))
            TokenChipRow(onInsert = { tok -> onActionChange(a.copy(text = a.text + tok)) })
        }

        is Action.SetVariable -> {
            NothingInput(
                value = a.name,
                onValueChange = { onActionChange(a.copy(name = it)) },
                label = "Variable name",
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingInput(
                value = a.value,
                onValueChange = { onActionChange(a.copy(value = it)) },
                label = "Value (supports {tokens})",
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.xs))
            TokenChipRow(onInsert = { tok -> onActionChange(a.copy(value = a.value + tok)) })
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
                label = "Text to transform",
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingEnumSelector(
                label = "Transform",
                value = a.transform.name.enumLabel(),
                options = enumLabelList<Action.TextTransformType>(),
                onSelect = { onActionChange(a.copy(transform = enumByLabel<Action.TextTransformType>(it))) },
                infoText = "Uppercase / lowercase / trim / capitalize the text, then copy the result to the clipboard.",
            )
        }

        is Action.OpenUrl -> {
            NothingInput(
                value = a.url,
                onValueChange = { onActionChange(a.copy(url = it)) },
                label = "URL",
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
            NothingEnumSelector(
                label = "Method",
                value = a.method.name.enumLabel(),
                options = enumLabelList<HttpMethod>(),
                onSelect = { sel ->
                    onActionChange(a.copy(method = HttpMethod.entries.first { it.name.enumLabel() == sel }))
                },
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingInput(
                value = a.url,
                onValueChange = { onActionChange(a.copy(url = it)) },
                label = "URL",
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.xs))
            TokenChipRow(onInsert = { tok -> onActionChange(a.copy(url = a.url + tok)) })
            Spacer(modifier = Modifier.height(NothingSpacing.xs))
            Text(
                text = "A request to a device on your Wi-Fi stays on that network. It is not uploaded.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = NothingFonts.mono(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingInput(
                value = a.headers,
                onValueChange = { onActionChange(a.copy(headers = it)) },
                label = "Headers (optional)",
                placeholder = "Authorization: Bearer ...",
                singleLine = false,
                modifier = Modifier.fillMaxWidth(),
                infoText = "One Name: value pair per line. Header values can carry tokens - they are stripped from shared exports.",
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingInput(
                value = a.body,
                onValueChange = { onActionChange(a.copy(body = it)) },
                label = "Body (optional)",
                singleLine = false,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.xs))
            TokenChipRow(onInsert = { tok -> onActionChange(a.copy(body = a.body + tok)) })
        }

        is Action.ShellCommand -> {
            NothingInput(
                value = a.command,
                onValueChange = { onActionChange(a.copy(command = it)) },
                label = "Shell command",
                singleLine = false,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        is Action.ShowToast -> {
            NothingInput(
                value = a.message,
                onValueChange = { onActionChange(a.copy(message = it)) },
                label = "Message",
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.xs))
            TokenChipRow(onInsert = { tok -> onActionChange(a.copy(message = a.message + tok)) })
        }

        is Action.SpeakText -> {
            NothingInput(
                value = a.text,
                onValueChange = { onActionChange(a.copy(text = it)) },
                label = "Text to speak",
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.xs))
            TokenChipRow(onInsert = { tok -> onActionChange(a.copy(text = a.text + tok)) })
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
                    label = "Enabled",
                    checked = a.enabled,
                    onChange = { onActionChange(a.copy(enabled = it)) },
                )
            }
        }

        is Action.RejectCall -> Unit

        is Action.SpeakerPhone -> {
            BooleanRow(
                label = "Speakerphone on",
                checked = a.on,
                onChange = { onActionChange(a.copy(on = it)) },
            )
        }

        is Action.ForceStopApp -> {
            AppPicker(
                currentPackage = a.packageName,
                onPkgChange = { onActionChange(a.copy(packageName = it)) },
            )
        }

        is Action.ExpandStatusBar -> Unit

        is Action.SendBroadcast -> {
            NothingInput(
                value = a.action,
                onValueChange = { onActionChange(a.copy(action = it)) },
                label = "Intent action",
                infoText = "Exact action of the broadcast to send, e.g. com.example.EVENT. Pair it with an Intent received trigger.",
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            AppPicker(
                currentPackage = a.packageName,
                onPkgChange = { onActionChange(a.copy(packageName = it.takeIf { pkg -> pkg.isNotBlank() } ?: "")) },
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            HelpText(text = "Empty app selection broadcasts device-wide; picking an app scopes it to that one.")
        }

        is Action.LaunchApp -> {
            MultiAppPicker(
                currentPackages = a.packages,
                onChange = { onActionChange(a.copy(packages = it)) },
            )
        }

        is Action.DndExceptions -> {
            HelpText(
                text = "While this automation is active, notifications from every app are silenced except the ones you pick here. Pick none to silence everything. Needs notification access.",
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            MultiAppPicker(
                currentPackages = a.packageNames,
                onChange = { onActionChange(a.copy(packageNames = it)) },
            )
        }

        is Action.PeriodicCleanup -> {
            HelpText(
                text = "Runs when the automation fires - pair it with a repeating time trigger for weekly or monthly maintenance. Storage review scans for rarely used apps and stale downloads, then posts a review sheet when something is worth cleaning. Nothing is deleted without your confirmation.",
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            BooleanRow(
                label = "Clear the notification shade",
                checked = a.clearNotifications,
                onChange = { onActionChange(a.copy(clearNotifications = it)) },
            )
            BooleanRow(
                label = "Clear own cache",
                checked = a.clearCache,
                onChange = { onActionChange(a.copy(clearCache = it)) },
            )
            BooleanRow(
                label = "Scan storage and surface the review sheet",
                checked = a.reviewStorage,
                onChange = { onActionChange(a.copy(reviewStorage = it)) },
            )
        }

        is Action.AppUsageLimits -> {
            HelpText(
                text = "While this automation is active, opening the app after its daily budget is spent bounces you back home. The budget counts the whole day, including time before the mode started. Needs usage access; the home bounce needs the accessibility service, without it you get a warning instead.",
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            AppPicker(
                currentPackage = a.packageName,
                onPkgChange = { onActionChange(a.copy(packageName = it)) },
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            val budgetOptions = listOf(5, 15, 30, 60, 120)
            NothingEnumSelector(
                label = "Daily budget",
                value = "${a.dailyMinutes} min",
                options = budgetOptions.map { "$it min" },
                onSelect = { label ->
                    label.removeSuffix(" min").toIntOrNull()?.let {
                        onActionChange(a.copy(dailyMinutes = it))
                    }
                },
            )
        }

        is Action.ShowNotification -> {
            NothingInput(
                value = a.title,
                onValueChange = { onActionChange(a.copy(title = it)) },
                label = "Title",
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingInput(
                value = a.text,
                onValueChange = { onActionChange(a.copy(text = it)) },
                label = "Body",
                singleLine = false,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.xs))
            TokenChipRow(onInsert = { tok -> onActionChange(a.copy(text = a.text + tok)) })
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingEnumSelector(
                label = "Glyph pattern (optional)",
                value = a.glyphPreset.orEmpty(),
                options = listOf("") + GLYPH_PRESET_NAMES,
                onSelect = { onActionChange(a.copy(glyphPreset = it.ifBlank { null })) },
                infoText = "Optional glyph animation flashed when the notification posts. Blank keeps the glyph untouched.",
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
                label = "Glyph timeout (seconds, 0 = stays on)",
                infoText = "How long the glyph stays lit after the notification posts. 0 keeps it on until the mode ends or you turn it off.",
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
                label = "NFC enabled",
                checked = a.on,
                onChange = { onActionChange(a.copy(on = it)) },
            )
        }

        is Action.SetNothingFeature -> {
            NothingEnumSelector(
                label = "Nothing OS feature",
                value = NothingFeatures.byKey(a.feature)?.label ?: a.feature,
                options = NothingFeatures.ALL.map { it.label },
                onSelect = { label ->
                    NothingFeatures.ALL.firstOrNull { it.label == label }?.let {
                        onActionChange(a.copy(feature = it.key))
                    }
                },
            )
            BooleanRow(
                label = "Enabled",
                checked = a.on,
                onChange = { onActionChange(a.copy(on = it)) },
            )
        }

        is Action.SetDataSaver -> {
            BooleanRow(
                label = "Data saver enabled",
                checked = a.on,
                onChange = { onActionChange(a.copy(on = it)) },
            )
        }

        is Action.SetHotspot -> {
            BooleanRow(
                label = "Hotspot enabled",
                checked = a.on,
                onChange = { onActionChange(a.copy(on = it)) },
            )
        }

        is Action.SetAutoSync -> {
            Column {
                BooleanRow(
                    label = "Auto-sync",
                    checked = a.on,
                    onChange = { onActionChange(a.copy(on = it)) },
                )
                Text(
                    text = "Master switch for background account sync (Settings → Passwords & accounts → Auto-sync). Off means apps only sync when opened.",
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
            NothingEnumSelector(
                label = "Orientation",
                value = a.orientation.name.enumLabel(),
                options = enumLabelList<ScreenOrientation>(),
                onSelect = { onActionChange(a.copy(orientation = enumByLabel<ScreenOrientation>(it))) },
            )
        }

        is Action.MediaControl -> {
            NothingEnumSelector(
                label = "Media command",
                value = a.command.name.enumLabel(),
                options = enumLabelList<MediaCommand>(),
                onSelect = { onActionChange(a.copy(command = enumByLabel<MediaCommand>(it))) },
            )
        }

        is Action.SendSms -> {
            PermissionGate(
                permissions = listOf(android.Manifest.permission.SEND_SMS),
                rationale = "Send SMS needs permission to send text messages.",
                disclosure =
                    "Nothing Modes sends SMS only when an automation you create runs the 'Send SMS' action. " +
                        "The app uses the recipient number and message you provide. No SMS content is uploaded, sold, or shared.",
            ) {
                NothingInput(
                    value = a.number,
                    onValueChange = { onActionChange(a.copy(number = it)) },
                    label = "Number",
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                ContactNumberPickerButton(
                    onNumber = { onActionChange(a.copy(number = it)) },
                    text = "Pick contact",
                )
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                NothingInput(
                    value = a.text,
                    onValueChange = { onActionChange(a.copy(text = it)) },
                    label = "Message",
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
                label = "Glyph on",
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
                    label = "LED zones (comma separated, blank = all)",
                    infoText = "Glyph strip zones, numbered per Nothing's zone map (0-4 on Phone 1/2). Blank lights every zone.",
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        is Action.SetGlyphMatrix -> {
            // Friendly presets instead of raw hex lists; custom stays available.
            var matrixMode by remember(a) {
                mutableStateOf(
                    when {
                        a.restore -> "Off"
                        a.colors.isNullOrEmpty() -> "Off"
                        a.colors!!.all { it == 0xFFFFFF.toInt() } -> "All on"
                        else -> "Custom"
                    },
                )
            }
            NothingEnumSelector(
                label = "Matrix",
                value = matrixMode,
                options = listOf("All on", "Off", "Custom"),
                onSelect = { sel ->
                    matrixMode = sel
                    when (sel) {
                        "All on" ->
                            onActionChange(
                                a.copy(
                                    colors = List(25 * 25) { 0xFFFFFF.toInt() },
                                    restore = false,
                                ),
                            )
                        "Off" -> onActionChange(a.copy(colors = null, restore = false))
                        else -> Unit
                    }
                },
            )
            if (matrixMode == "Custom") {
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                NothingInput(
                    value = a.colors?.joinToString(",") { String.format("#%06X", 0xFFFFFF and it) } ?: "",
                    onValueChange = { text ->
                        val list = text.split(",").mapNotNull { parseColorHex(it.trim()) }
                        onActionChange(a.copy(colors = list.ifEmpty { null }, restore = false))
                    },
                    label = "Colors (comma separated hex, row-major)",
                    infoText = "625 hex colors for the 25x25 LED matrix, listed left-to-right, top row first - e.g. #FF0000 for red. Blank cells count as off.",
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
                    text = "${a.progress}%",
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
                label = "Reverse fill",
                checked = a.reverse,
                onChange = { onActionChange(a.copy(reverse = it)) },
            )
            HelpText(text = "Reverse fill empties the bar from the top instead of filling from the bottom - use for draining progress.")
        }

        is Action.GlyphAnimate -> {
            if (caps.hasGlyphLightStripe) {
                NothingEnumSelector(
                    label = "Zone",
                    value = a.zone ?: "All",
                    options = listOf("All", "A", "B", "C", "D", "E"),
                    onSelect = { onActionChange(a.copy(zone = if (it == "All") null else it)) },
                )
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
            }
            NothingEnumSelector(
                label = "Blink speed",
                value = blinkPresets.firstOrNull { it.second == a.periodMs }?.first ?: "Custom",
                options = blinkPresets.map { it.first } + "Custom",
                infoText = "How fast the light blinks. Normal is a gentle pulse.",
                onSelect = { label ->
                    blinkPresets.firstOrNull { it.first == label }?.let {
                        onActionChange(a.copy(periodMs = it.second))
                    }
                },
            )
            if (blinkPresets.none { it.second == a.periodMs }) {
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                NothingInput(
                    value = a.periodMs.toString(),
                    onValueChange = { onActionChange(a.copy(periodMs = it.toIntOrNull() ?: a.periodMs)) },
                    label = "Custom blink (ms per cycle)",
                    infoText = "Milliseconds for one on-off blink. Lower = faster. 500 is a gentle pulse.",
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingInput(
                value = a.cycles.toString(),
                onValueChange = { onActionChange(a.copy(cycles = it.toIntOrNull() ?: a.cycles)) },
                label = "Repeats",
                infoText = "How many blink cycles to run before stopping.",
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingInput(
                value = a.channels?.joinToString(",") ?: "",
                onValueChange = { text ->
                    val list = text.split(",").mapNotNull { it.trim().toIntOrNull() }
                    onActionChange(a.copy(channels = list.ifEmpty { null }))
                },
                label = "Advanced - raw LED zone numbers (overrides the zone above)",
                infoText = "Comma-separated zone indices per Nothing's zone map (0-4 on Phone 1/2). Leave blank to use the named zone picker above.",
                modifier = Modifier.fillMaxWidth(),
            )
        }

        is Action.SetGlyphInterface -> {
            Column {
                BooleanRow(
                    label = "Glyph interface enabled",
                    checked = a.on,
                    onChange = { onActionChange(a.copy(on = it)) },
                )
                Text(
                    text = "Nothing OS master switch for the whole Glyph interface. Off disables every Glyph light feature device-wide.",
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
                text = actionDescription(action),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = NothingFonts.mono(),
            )
        }

        is Action.LockScreen -> {
            Column(verticalArrangement = Arrangement.spacedBy(NothingSpacing.sm)) {
                Text(
                    text = "Turns the screen off and locks the device, like pressing the power button. Verified on Phone 3 via Device Admin. The next unlock requires your PIN once (Android security rule).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                )
                BooleanRow(
                    label = "Override: try anyway",
                    checked = a.force,
                    onChange = { onActionChange(a.copy(force = it)) },
                )
            }
        }

        is Action.TakeScreenshot -> {
            Column(verticalArrangement = Arrangement.spacedBy(NothingSpacing.sm)) {
                Text(
                    text = "Captures the screen and saves it to app cache. Requires Shizuku and may not work on every device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                )
                BooleanRow(
                    label = "Override: try anyway",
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
                    label = "Group name",
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = "Contains ${a.actions.size} action${if (a.actions.size == 1) "" else "s"}.",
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
                    label = "Run times (1-20)",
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
                        label = "Seconds between runs (max $maxGap)",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        is Action.Wait -> {
            val customLabel = "Custom"
            val selected = waitPresets.firstOrNull { it.second == a.durationMs }?.first ?: customLabel
            var customSecs by remember(a.durationMs) { mutableStateOf((a.durationMs / 1000).toString()) }
            Column {
                NothingEnumSelector(
                    label = "Wait for",
                    value = selected,
                    options = waitPresets.map { it.first } + customLabel,
                    onSelect = { label ->
                        waitPresets.firstOrNull { it.first == label }?.let {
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
                        label = "Custom seconds",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        is Action.SetFontScale -> {
            val percent = (a.scale * 100).toInt().coerceIn(85, 130)
            Text(
                text = "FONT SCALE",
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
                    text = "$percent%",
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
                label = "Revert when it ends",
                checked = a.restore,
                onChange = { onActionChange(a.copy(restore = it)) },
            )
        }

        is Action.SetNightLight -> {
            BooleanRow(
                label = "Night light enabled",
                checked = a.on,
                onChange = { onActionChange(a.copy(on = it)) },
            )
            if (a.on) {
                BooleanRow(
                    label = "Custom warmth",
                    checked = a.temperature != null,
                    onChange = { on -> onActionChange(a.copy(temperature = if (on) 3900 else null)) },
                )
                if (a.temperature != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                    ) {
                        Text(
                            text = "${a.temperature}K",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontFamily = NothingFonts.mono(),
                            modifier = Modifier.width(56.dp),
                        )
                        androidx.compose.material3.Slider(
                            value = a.temperature!!.toFloat(),
                            onValueChange = { v -> onActionChange(a.copy(temperature = v.toInt())) },
                            valueRange = 2000f..4500f,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            BooleanRow(
                label = "Revert when it ends",
                checked = a.restore,
                onChange = { onActionChange(a.copy(restore = it)) },
            )
        }

        is Action.SetColorInversion -> {
            BooleanRow(
                label = "Color inversion enabled",
                checked = a.on,
                onChange = { onActionChange(a.copy(on = it)) },
            )
            BooleanRow(
                label = "Revert when it ends",
                checked = a.restore,
                onChange = { onActionChange(a.copy(restore = it)) },
            )
        }

        is Action.SetDaltonizer -> {
            BooleanRow(
                label = "Color correction enabled",
                checked = a.on,
                onChange = { onActionChange(a.copy(on = it)) },
            )
            BooleanRow(
                label = "Revert when it ends",
                checked = a.restore,
                onChange = { onActionChange(a.copy(restore = it)) },
            )
        }

        is Action.SetOneHandedMode -> {
            BooleanRow(
                label = "One-handed mode enabled",
                checked = a.on,
                onChange = { onActionChange(a.copy(on = it)) },
            )
            BooleanRow(
                label = "Revert when it ends",
                checked = a.restore,
                onChange = { onActionChange(a.copy(restore = it)) },
            )
        }

        is Action.SetSensorPrivacy -> {
            NothingEnumSelector(
                label = "Sensor",
                value = a.sensor.name.enumLabel(),
                options = enumLabelList<PrivacySensor>(),
                onSelect = { onActionChange(a.copy(sensor = enumByLabel<PrivacySensor>(it))) },
                infoText = "Which privacy sensor this toggle controls.",
            )
            BooleanRow(
                label = "Sensor blocked",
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
                    label = "Hour",
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(NothingSpacing.sm))
                NothingInput(
                    value = a.minute.toString(),
                    onValueChange = {
                        onActionChange(a.copy(minute = it.toIntOrNull()?.coerceIn(0, 59) ?: 0))
                    },
                    label = "Minute",
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingInput(
                value = a.label,
                onValueChange = { onActionChange(a.copy(label = it)) },
                label = "Label (optional)",
                modifier = Modifier.fillMaxWidth(),
            )
            BooleanRow(
                label = "Set silently (no clock UI)",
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
            val customLabel = "Custom"
            val selected = waitPresets.firstOrNull { it.second == a.seconds * 1_000L }?.first ?: customLabel
            var customSecs by remember(a.seconds) { mutableStateOf(a.seconds.toString()) }
            NothingEnumSelector(
                label = "Duration",
                value = selected,
                options = waitPresets.map { it.first } + customLabel,
                onSelect = { label ->
                    waitPresets.firstOrNull { it.first == label }?.let {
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
                    label = "Custom seconds",
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingInput(
                value = a.label,
                onValueChange = { onActionChange(a.copy(label = it)) },
                label = "Label (optional)",
                modifier = Modifier.fillMaxWidth(),
            )
            BooleanRow(
                label = "Set silently (no clock UI)",
                checked = a.skipUi,
                onChange = { onActionChange(a.copy(skipUi = it)) },
            )
        }

        is Action.OpenClock -> {
            NothingEnumSelector(
                label = "Section",
                value = a.section.name.enumLabel(),
                options = enumLabelList<ClockSection>(),
                onSelect = { onActionChange(a.copy(section = enumByLabel<ClockSection>(it))) },
                infoText = "Which clock app tab to open.",
            )
        }

        else -> {
            Text(
                text = actionDescription(action),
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
internal fun glyphDesignTypes(caps: DeviceCapabilities): List<Pair<String, Action>> {
    val resolver = CapabilityResolver(caps)
    // Studio-first: raw text/icon/number/matrix rows were dropped - a saved
    // or imported design (Glyph Studio, Glyph Museum) covers them better.
    return listOf(
        "Design" to Action.GlyphIcon("check"),
        "Preset" to Action.GlyphPreset("sleep"),
        "Animation" to Action.GlyphAnimate(),
        "Progress" to Action.GlyphProgress(50),
        "Countdown" to Action.GlyphCountdown(30),
        "Music visualizer" to Action.GlyphMusic(),
        "Light stripe" to Action.SetGlyph(true),
        "Light" to Action.SetGlyphMatrix(colors = List(625) { 0xFFFFFF.toInt() }),
        // Torch plus glyph at full brightness - a flashlight that works face-down.
        "Flashlight" to
            Action.Group(
                name = "Glyph flashlight",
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
        !com.tdvorak.nothingmodes.ui.util.isHardwareBlocked(
            resolver.resolve(action::class.simpleName ?: "", required).missing,
            caps,
        )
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
            text = "SAVED DESIGNS",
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
                NothingPillButton(text = "Open Glyph Studio", onClick = onOpenGlyphStudio)
            }
            if (onOpenGlyphMuseum != null) {
                NothingPillButton(text = "Glyph Museum", onClick = onOpenGlyphMuseum)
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
        "1 second" to 1_000L,
        "5 seconds" to 5_000L,
        "10 seconds" to 10_000L,
        "30 seconds" to 30_000L,
        "1 minute" to 60_000L,
        "5 minutes" to 300_000L,
    )

private val blinkPresets =
    listOf(
        "Slow pulse" to 1_000,
        "Normal" to 500,
        "Fast" to 250,
        "Strobe" to 100,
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
            rationale = "Listing your paired Bluetooth devices needs the nearby-devices permission.",
            disclosure =
                combinedDisclosure(
                    listOf(
                        android.Manifest.permission.BLUETOOTH_CONNECT,
                        android.Manifest.permission.BLUETOOTH_SCAN,
                    ),
                ),
            disclosureTitle = "Nearby devices",
        ) {
            NothingPillButton(
                text = "Pick paired device",
                onClick = { showPicker = true },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        val chosen = action.deviceName?.takeIf { it.isNotBlank() }
        Text(
            text = chosen ?: "No device selected",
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
        NothingEnumSelector(
            label = "Keep trying for",
            value = "$minutes min",
            options = retryBudgetMinutes.map { "$it min" },
            onSelect = { label ->
                val picked = label.substringBefore(' ').toIntOrNull() ?: 2
                onChange(action.copy(retryBudgetMs = picked * 60_000L))
            },
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        BooleanRow(
            label = "Turn Bluetooth on first",
            checked = action.enableRadio,
            onChange = { onChange(action.copy(enableRadio = it)) },
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        HelpText(
            text = "Pages the device until it connects or the time runs out. " +
                "Headphones and some watches need Shizuku; without it only BLE devices can be reached.",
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
            rationale = "Listing your paired Bluetooth devices needs the nearby-devices permission.",
            disclosure =
                combinedDisclosure(
                    listOf(
                        android.Manifest.permission.BLUETOOTH_CONNECT,
                        android.Manifest.permission.BLUETOOTH_SCAN,
                    ),
                ),
            disclosureTitle = "Nearby devices",
        ) {
            NothingPillButton(
                text = "Pick paired device",
                onClick = { showPicker = true },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        Text(
            text = chosenName?.takeIf { it.isNotBlank() } ?: "No device selected",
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
            text = "Needs Shizuku. Android gives normal apps no way to disconnect a device or drop a bond.",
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
        text = "How the phone rings: Normal (sound), Vibrate, or Silent.",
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
            text = "$percent%",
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
                label = stream.name.enumLabel(),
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
        label = "Automation",
        value = current?.name ?: "(pick an automation)",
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
            text = "STEP POLICY",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontFamily = NothingFonts.mono(),
        )
        Text(
            text = "Delay before running and behavior if this step fails.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = NothingFonts.mono(),
            modifier = Modifier.padding(top = 2.dp, bottom = NothingSpacing.sm),
        )
        Text(
            text = "ON ERROR",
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
                ActionErrorPolicy.CONTINUE to "Continue",
                ActionErrorPolicy.RETRY_ONCE to "Retry once",
                ActionErrorPolicy.STOP to "Stop",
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
            text = "DELAY BEFORE STEP",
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
                    text = "${ms / 1_000L}s",
                    selected = delayMs == ms,
                    onClick = { onDelayChange(ms) },
                )
            }
        }
    }
}
