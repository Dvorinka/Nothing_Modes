package com.tdvorak.nothingmodes.ui.screens

import androidx.compose.ui.platform.LocalResources
import com.tdvorak.nothingmodes.engine.model.conditionGate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Tune
import com.tdvorak.nothingmodes.ui.theme.NothingPopoverItem
import com.tdvorak.nothingmodes.ui.theme.NothingPopover
import com.tdvorak.nothingmodes.ui.theme.NothingCircleIconButton
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.ExpandLess
import com.tdvorak.nothingmodes.ui.theme.SpaceGrotesk
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Undo
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.tdvorak.nothingmodes.capabilities.CapabilitiesCache
import com.tdvorak.nothingmodes.capabilities.CapabilityResolver
import com.tdvorak.nothingmodes.capabilities.DeviceCapabilities
import com.tdvorak.nothingmodes.capabilities.localizedActionDescription
import com.tdvorak.nothingmodes.data.prefs.NotificationPreferences
import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.ActionErrorPolicy
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.AutomationStatus
import com.tdvorak.nothingmodes.engine.model.AutomationType
import com.tdvorak.nothingmodes.engine.model.CapabilityIds
import com.tdvorak.nothingmodes.engine.model.CapabilityRequirements
import com.tdvorak.nothingmodes.engine.model.Condition
import com.tdvorak.nothingmodes.engine.model.CreatedBy
import com.tdvorak.nothingmodes.engine.model.DayOfWeek
import com.tdvorak.nothingmodes.engine.model.NotifyRule
import com.tdvorak.nothingmodes.engine.model.ScreenState
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.model.TriggerLimits
import com.tdvorak.nothingmodes.engine.model.actionDescription
import com.tdvorak.nothingmodes.engine.model.affectedSettings
import com.tdvorak.nothingmodes.engine.model.canRestore
import com.tdvorak.nothingmodes.engine.model.hasStateLifecycle
import com.tdvorak.nothingmodes.engine.model.isGlyphAction
import com.tdvorak.nothingmodes.engine.model.supportsRestore
import com.tdvorak.nothingmodes.engine.model.ungatedSelf
import com.tdvorak.nothingmodes.engine.model.withRestore
import com.tdvorak.nothingmodes.engine.runtime.ConditionEvaluator
import com.tdvorak.nothingmodes.engine.runtime.ConflictResolver
import com.tdvorak.nothingmodes.engine.runtime.PlannedActionDisposition
import com.tdvorak.nothingmodes.strings.R as StringsR
import com.tdvorak.nothingmodes.ui.R
import com.tdvorak.nothingmodes.ui.components.InfoFieldLabel
import com.tdvorak.nothingmodes.ui.components.NotifyRulesEditor
import com.tdvorak.nothingmodes.ui.components.ModePictureBackdrop
import com.tdvorak.nothingmodes.ui.components.ModePictureMood
import com.tdvorak.nothingmodes.ui.components.localizedBadgeLabel
import com.tdvorak.nothingmodes.ui.theme.NothingBadgeTone
import com.tdvorak.nothingmodes.ui.theme.NothingCard
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.tdvorak.nothingmodes.ui.theme.NothingCardCompact
import com.tdvorak.nothingmodes.ui.theme.NothingCardLarge
import com.tdvorak.nothingmodes.ui.theme.NothingColors
import com.tdvorak.nothingmodes.ui.theme.NothingCompactPillButton
import com.tdvorak.nothingmodes.ui.theme.NothingDestructiveButton
import com.tdvorak.nothingmodes.ui.theme.NothingDivider
import com.tdvorak.nothingmodes.ui.theme.NothingDragHandle
import com.tdvorak.nothingmodes.ui.theme.NothingEyebrow
import com.tdvorak.nothingmodes.ui.theme.NothingFilterChip
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingIconCircle
import com.tdvorak.nothingmodes.ui.theme.NothingInput
import com.tdvorak.nothingmodes.ui.theme.NothingLabel
import com.tdvorak.nothingmodes.ui.theme.NothingListRow
import com.tdvorak.nothingmodes.ui.theme.NothingMicroTag
import com.tdvorak.nothingmodes.ui.theme.NothingPillButton
import com.tdvorak.nothingmodes.ui.theme.NothingPodTone
import com.tdvorak.nothingmodes.ui.theme.NothingRedDot
import com.tdvorak.nothingmodes.ui.theme.NothingSecondaryButton
import com.tdvorak.nothingmodes.ui.theme.NothingShapes
import com.tdvorak.nothingmodes.ui.theme.NothingSignalRailItem
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing
import com.tdvorak.nothingmodes.ui.theme.NothingToggle
import com.tdvorak.nothingmodes.ui.theme.NothingTopBar
import com.tdvorak.nothingmodes.ui.theme.TopBarAction
import com.tdvorak.nothingmodes.ui.util.rememberModePicture
import com.tdvorak.nothingmodes.ui.util.BuilderResults
import com.tdvorak.nothingmodes.ui.util.DisplayUnits
import com.tdvorak.nothingmodes.ui.util.TriggerSlotResult
import com.tdvorak.nothingmodes.ui.util.booleanStateLabel
import com.tdvorak.nothingmodes.ui.util.collectBuilderResult
import com.tdvorak.nothingmodes.ui.util.numericStateLabel
import com.tdvorak.nothingmodes.ui.util.rememberUnits
import com.tdvorak.nothingmodes.ui.util.requirementBadges
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import sh.calvin.reorderable.ReorderableColumn
import sh.calvin.reorderable.ReorderableListItemScope

/** Per-action "when the mode ends" behavior shown in the AFTER IT ENDS card. */
private enum class EndChoice { REVERT, KEEP, SET }

// ─── Screen ──────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CustomAutomationBuilderScreen(
    onBack: () -> Unit,
    onSaved: (message: String) -> Unit,
    automationId: String? = null,
    initialType: AutomationType? = null,
    initialDraftJson: String? = null,
    navController: NavController? = null,
    onConfigureTrigger: ((String, Int) -> Unit)? = null,
    onAddCondition: (() -> Unit)? = null,
    onEditCondition: ((String) -> Unit)? = null,
    onAddAction: (() -> Unit)? = null,
    onAddEndAction: (() -> Unit)? = null,
    onEditAction: ((String) -> Unit)? = null,
    onOpenAutomation: ((String) -> Unit)? = null,
    viewModel: CustomBuilderViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val saved by viewModel.saved.collectAsState()
    val originalState by viewModel.originalState.collectAsState()
    val pendingDraft by viewModel.pendingDraft.collectAsState()
    val canUndo by viewModel.canUndo.collectAsState()
    val dryRunDiagnostics by viewModel.dryRunDiagnostics.collectAsState()
    val dryRunTriggerPass by viewModel.dryRunTriggerPass.collectAsState()
    val allAutomations by viewModel.allAutomations.collectAsState()
    val automationNames = remember(allAutomations) { allAutomations.associate { it.id.value to it.name } }
    val automationLabel: (String) -> String? = { id -> automationNames[id]?.takeIf { it.isNotBlank() } }
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    var tagsText by rememberSaveable(automationId) { mutableStateOf("") }
    var pinnedToDeck by remember(automationId) {
        mutableStateOf(automationId?.let { QuickDeckPrefs.isPinned(context, it) } ?: false)
    }
    androidx.compose.runtime.LaunchedEffect(state.tags) {
        val joined = state.tags.joinToString(", ")
        if (tagsText.split(',').map { it.trim() }.filter { it.isNotEmpty() } != state.tags) {
            tagsText = joined
        }
    }

    // Dirty tracking - editing an untouched mode shows no save/cancel UI.
    // A brand-new automation counts as dirty only after a real edit. The
    // creation sheet's Mode/Routine choice is intentional input, not an edit.
    val pristineState =
        remember(initialType) {
            BuilderState(
                type = initialType ?: AutomationType.ROUTINE,
                typeChosen = initialType != null,
            )
        }
    val dirty = originalState?.let { state != it } ?: (state != pristineState)

    var showTriggerPicker by rememberSaveable { mutableStateOf(false) }
    var triggerPickerAddMode by rememberSaveable { mutableStateOf(false) }
    var caps by remember { mutableStateOf(CapabilitiesCache.peek() ?: DeviceCapabilities()) }
    androidx.compose.runtime.LaunchedEffect(Unit) { caps = CapabilitiesCache.refresh(context) }

    val combinedCondition = state.combinedCondition()
    val resolution =
        remember(state.trigger, state.additionalTriggers, state.endTrigger, state.actions, combinedCondition, caps, context) {
            CapabilityResolver(caps, context).resolve(
                automationId ?: "new",
                CapabilityRequirements.derive(
                    state.trigger,
                    state.actions,
                    combinedCondition,
                    endTrigger = state.endTrigger,
                    additionalTriggers = state.additionalTriggers,
                ),
            )
        }
    val saveHint = saveSummary(context, resolution, state.actions)
    val restorableActions =
        state.actions.mapIndexedNotNull { i, a -> if (a.canRestore) i to a else null }
    val hasEndSection =
        state.effectiveType() == AutomationType.MODE ||
            state.allTriggers.any { it.hasStateLifecycle } ||
            state.endTrigger != null ||
            state.endActions.isNotEmpty() ||
            restorableActions.isNotEmpty()
    val linkedRestoreCount =
        remember(state.actions, allAutomations) { linkedRoutineRestoreCount(state.actions, allAutomations) }

    androidx.compose.runtime.LaunchedEffect(automationId, initialType, initialDraftJson) {
        if (automationId != null) {
            viewModel.loadForEdit(automationId)
        } else if (initialDraftJson != null) {
            viewModel.applyDraftJson(initialDraftJson)
        } else if (initialType != null) {
            viewModel.applyInitialType(initialType)
        }
        viewModel.checkForDraft(automationId)
        viewModel.loadAllAutomations()
    }

    // Picker screens post typed results into our SavedStateHandle - see
    // BuilderResults for the contract. No shared ViewModel needed.
    val backStackEntry by navController?.currentBackStackEntryAsState()
        ?: remember { mutableStateOf<androidx.navigation.NavBackStackEntry?>(null) }
    backStackEntry.collectBuilderResult<Trigger>(BuilderResults.TRIGGER) {
        viewModel.updateTrigger(it)
    }
    backStackEntry.collectBuilderResult<TriggerSlotResult>(BuilderResults.TRIGGER_EXTRA) { result ->
        viewModel.updateAdditionalTrigger(result.slot, result.trigger)
    }

    // Handle condition result from catalog (all conditions use the bottom sheet).
    var editingConditionIndex by rememberSaveable { mutableStateOf(-1) }
    var conditionSheetCondition by remember { mutableStateOf<Condition?>(null) }

    // Multi-select catalog result: already-configured conditions, added at once.
    backStackEntry.collectBuilderResult<List<Condition>>(BuilderResults.CONDITIONS) { list ->
        list.forEach(viewModel::addCondition)
    }

    // Handle action result from catalog (already configured by the catalog sheets).
    var editingActionIndex by rememberSaveable { mutableStateOf(-1) }
    var editingChildIndex by rememberSaveable { mutableStateOf(-1) }
    var actionSheetAction by remember { mutableStateOf<Action?>(null) }
    var editingEndActionIndex by rememberSaveable { mutableStateOf(-1) }
    var endActionSheetAction by remember { mutableStateOf<Action?>(null) }
    var showIconPicker by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    val pictureLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.OpenDocument(),
        ) { uri: Uri? ->
            uri?.let {
                // Keep the grant for the fallback path, where the picked URI
                // itself is stored because the copy into app storage failed.
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        it,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                }
                viewModel.importPicture(it)
            }
        }
    backStackEntry.collectBuilderResult<List<Action>>(BuilderResults.ACTIONS) { list ->
        list.forEach(viewModel::addAction)
    }
    backStackEntry.collectBuilderResult<List<Action>>(BuilderResults.END_ACTIONS) { list ->
        list.forEach(viewModel::addEndAction)
    }

    // Intercept system back and the back-swipe gesture - prompt only when dirty.
    BackHandler { if (dirty) showDiscardDialog = true else onBack() }

    val saveError by viewModel.saveError.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    androidx.compose.runtime.LaunchedEffect(saveError) {
        saveError?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearSaveError()
        }
    }

    // Navigate out the moment the write lands - the confirmation snackbar is
    // shown by the destination (list) screen, not awaited here.
    androidx.compose.runtime.LaunchedEffect(saved) {
        if (saved) {
            viewModel.clearSaved()
            val noun =
                resources.getString(
                    if (state.effectiveType() == AutomationType.ROUTINE) {
                        StringsR.string.builder_noun_routine
                    } else {
                        StringsR.string.builder_noun_mode
                    },
                )
            onSaved(
                resources.getString(
                    if (automationId != null) StringsR.string.builder_updated else StringsR.string.builder_saved,
                    noun,
                ),
            )
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            NothingTopBar(
                title = "",
                onBack = { if (dirty) showDiscardDialog = true else onBack() },
                actions = listOf(
                    TopBarAction(
                        label = stringResource(StringsR.string.builder_undo),
                        icon = ImageVector.vectorResource(R.drawable.showcase_undo),
                        enabled = canUndo,
                        onClick = { viewModel.undo() },
                    ),
                    TopBarAction(stringResource(StringsR.string.builder_dry), onClick = { viewModel.runDryRun() }),
                    TopBarAction(
                        label = stringResource(StringsR.string.action_save),
                        enabled = dirty && state.actions.isNotEmpty(),
                        solid = true,
                        onClick = { viewModel.save() },
                    ),
                ),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding),
            contentPadding =
                PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 12.dp,
                    bottom = 40.dp,
                ),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val changeIconCd = stringResource(StringsR.string.builder_change_icon)
                        val nameCd = stringResource(StringsR.string.builder_automation_name)
                        NothingIconCircle(
                            size = 48f,
                            modifier = Modifier.clickable { showIconPicker = true }.semantics { contentDescription = changeIconCd },
                        ) {
                            Icon(
                                if (state.icon.isBlank()) iconForTrigger(state.trigger) else iconForName(state.icon),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        val nameStyle = MaterialTheme.typography.headlineMedium.copy(fontSize = 28.sp, lineHeight = 32.sp)
                        BasicTextField(
                            value = state.name,
                            onValueChange = viewModel::updateName,
                            modifier = Modifier.weight(1f).semantics { contentDescription = nameCd },
                            singleLine = true,
                            textStyle = nameStyle.copy(color = MaterialTheme.colorScheme.onSurface),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.onSurface),
                            decorationBox = { input ->
                                Box {
                                    if (state.name.isEmpty()) Text(stringResource(StringsR.string.state_untitled), style = nameStyle, color = NothingColors.muted)
                                    input()
                                }
                            },
                        )
                    }
                    val type = state.effectiveType()
                    val typeAdvice =
                        remember(state.trigger, state.additionalTriggers, state.endActions, context) {
                            adviseAutomationType(state.allTriggers, state.endActions, context)
                        }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        NothingFilterChip(stringResource(StringsR.string.builder_auto), !state.typeChosen, { viewModel.useAutoType() })
                        NothingFilterChip(stringResource(StringsR.string.builder_noun_mode), type == AutomationType.MODE, { viewModel.updateType(AutomationType.MODE) })
                        NothingFilterChip(stringResource(StringsR.string.builder_noun_routine), type == AutomationType.ROUTINE, { viewModel.updateType(AutomationType.ROUTINE) })
                        Spacer(Modifier.weight(1f))
                        if (state.actions.isNotEmpty()) {
                            NothingMicroTag(
                                text = stringResource(if (resolution.canRun) StringsR.string.builder_ready_on_phone else StringsR.string.builder_needs_setup),
                                tone = if (resolution.canRun) NothingBadgeTone.GREEN else NothingBadgeTone.AMBER,
                            )
                        }
                    }
                    if (!state.typeChosen) {
                        Text(
                            text = typeAdvice.reason,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = NothingFonts.mono(),
                        )
                    }
                    val split =
                        remember(state.name, state.actions, type, context) {
                            splitSuggestion(state.name, state.actions, type, context)
                        }
                    if (split != null) {
                        NothingCardCompact(Modifier.fillMaxWidth()) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                NothingEyebrow(stringResource(StringsR.string.detail_smart_split))
                                NothingMicroTag(
                                    pluralStringResource(StringsR.plurals.detail_n_reusable_steps, split.actionCount, split.actionCount),
                                    tone = NothingBadgeTone.AMBER,
                                )
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = stringResource(StringsR.string.detail_reuse_steps_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = split.detail,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(8.dp))
                            NothingCompactPillButton(
                                text = stringResource(StringsR.string.detail_split_into_routine),
                                onClick = {
                                    viewModel.splitActionsIntoRoutine { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    }
                                },
                                active = true,
                            )
                        }
                    }
                    if (saveHint.isNotEmpty()) {
                        Text(saveHint, style = MaterialTheme.typography.bodySmall, color = NothingColors.warning)
                    }
                    Spacer(Modifier.height(4.dp))
                }
            }

            // 01 WHEN: any of the triggers starts the automation.
            item {
                NothingSignalRailItem(iconForTrigger(state.trigger), lineLit = true) {
                    val label = rememberAppLabelResolver()
                    val units = rememberUnits()
                    val allTriggers = state.allTriggers
                    val configureAt: (Int, Trigger) -> Unit = { slot, trigger ->
                        onConfigureTrigger?.invoke(Json.encodeToString(trigger), slot)
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        NothingEyebrow(stringResource(StringsR.string.builder_01_when), Modifier.weight(1f))
                        Text(
                            stringResource(StringsR.string.builder_change),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
                            color = NothingColors.accent,
                            fontFamily = NothingFonts.sans(),
                            modifier =
                                Modifier
                                    .clickable {
                                        triggerPickerAddMode = false
                                        showTriggerPicker = true
                                    }.padding(vertical = 6.dp),
                        )
                    }
                    allTriggers.forEachIndexed { triggerIndex, trigger ->
                        val triggerDesc = localizedTriggerDescription(context, trigger, units, label)
                        val triggerTitle = localizedTriggerTypeDescription(context, trigger)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text =
                                    if (triggerTitle.isNotBlank() && triggerDesc != triggerTitle) {
                                        buildAnnotatedString {
                                            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)) {
                                                append(triggerTitle)
                                            }
                                            withStyle(SpanStyle(fontWeight = FontWeight.Normal, color = MaterialTheme.colorScheme.onSurfaceVariant)) {
                                                append(" - $triggerDesc")
                                            }
                                        }
                                    } else {
                                        buildAnnotatedString {
                                            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)) {
                                                append(triggerDesc)
                                            }
                                        }
                                    },
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f).clickable(enabled = onConfigureTrigger != null) {
                                    configureAt(triggerIndex, trigger)
                                },
                            )
                            if (triggerIndex > 0) {
                                NothingCircleIconButton(
                                    icon = Icons.Outlined.Delete,
                                    contentDescription = stringResource(StringsR.string.builder_remove_trigger),
                                    onClick = { viewModel.removeAdditionalTrigger(triggerIndex - 1) },
                                    subtle = true,
                                    sizeDp = 26f,
                                )
                            }
                        }
                    }
                    if (allTriggers.size > 1) {
                        Text(
                            text = stringResource(StringsR.string.builder_any_trigger_help, allTriggers.size),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                    if (allTriggers.size < TriggerLimits.MAX_TOTAL) {
                        Text(
                            text = stringResource(StringsR.string.builder_add_trigger),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
                            color = NothingColors.accent,
                            fontFamily = NothingFonts.sans(),
                            modifier =
                                Modifier
                                    .clickable {
                                        triggerPickerAddMode = true
                                        showTriggerPicker = true
                                    }.padding(vertical = 6.dp),
                        )
                    }
                    val window = state.trigger as? Trigger.TimeWindow
                    if (window != null) {
                        val selectedDays = window.days ?: DayOfWeek.entries
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            DayOfWeek.entries.forEach { day ->
                                val selected = day in selectedDays
                                Box(
                                    modifier = Modifier.weight(1f).height(30.dp).clip(NothingShapes.dayPill)
                                        .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                        .semantics { contentDescription = day.wireName }
                                        .clickable {
                                            val updated = DayOfWeek.entries.filter { candidate ->
                                                if (candidate == day) candidate !in selectedDays else candidate in selectedDays
                                            }
                                            if (updated.isNotEmpty()) {
                                                viewModel.updateTrigger(window.copy(days = updated.takeIf { it.size < DayOfWeek.entries.size }))
                                            }
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        day.wireName.take(1).uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 10.sp,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                NothingSignalRailItem(Icons.Outlined.Shield) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        NothingEyebrow(stringResource(StringsR.string.builder_02_only_if), Modifier.weight(1f))
                        if (state.conditions.isNotEmpty()) {
                            ConditionMode.entries.forEach { mode ->
                                NothingFilterChip(
                                    text = localizedEnumLabel(context, mode),
                                    selected = state.conditionMode == mode,
                                    onClick = { viewModel.updateConditionMode(mode) },
                                    onCard = true,
                                    compact = true,
                                )
                            }
                        }
                    }
                    if (state.conditions.isEmpty()) {
                        Text(
                            stringResource(StringsR.string.builder_always_runs_dot),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = NothingFonts.sans(),
                            modifier = Modifier.padding(vertical = 4.dp),
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            val condUnits = rememberUnits()
                            state.conditions.forEachIndexed { index, condition ->
                                val condLabel = localizedConditionDescription(context, condition, condUnits)
                                Row(
                                    Modifier
                                        .clip(NothingShapes.pill)
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .padding(start = 10.dp, end = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = condLabel,
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier
                                            .clickable {
                                                editingConditionIndex = index
                                                conditionSheetCondition = condition
                                            }
                                            .padding(vertical = 5.dp),
                                    )
                                    Box(
                                        Modifier
                                            .size(20.dp)
                                            .clip(NothingShapes.pill)
                                            .clickable { viewModel.removeCondition(index) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = ImageVector.vectorResource(R.drawable.showcase_close),
                                            contentDescription = stringResource(StringsR.string.builder_remove_named, condLabel),
                                            tint = NothingColors.muted,
                                            modifier = Modifier.size(10.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Text(
                        stringResource(StringsR.string.builder_add_condition_plus),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
                        color = NothingColors.accent,
                        fontFamily = NothingFonts.sans(),
                        modifier = Modifier.clickable(enabled = onAddCondition != null) { onAddCondition?.invoke() }
                            .padding(vertical = 6.dp),
                    )
                }
            }

            // 03 THEN: Actions
            item {
                NothingSignalRailItem(
                    Icons.Outlined.Bolt,
                    isLast = !hasEndSection,
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        NothingEyebrow(stringResource(StringsR.string.builder_03_then_steps, state.actions.size), Modifier.weight(1f))
                        Text(
                            stringResource(StringsR.string.builder_tap_to_edit),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = NothingColors.muted,
                            fontFamily = NothingFonts.mono(),
                        )
                    }
                    if (state.actions.isEmpty()) {
                        Text(
                            stringResource(StringsR.string.builder_no_actions_yet),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = NothingFonts.mono(),
                            modifier = Modifier.padding(vertical = NothingSpacing.md),
                        )
                    } else {
                        ReorderableColumn(
                            list = state.actions,
                            onSettle = { fromIndex, toIndex ->
                                viewModel.moveAction(fromIndex, toIndex)
                            },
                        ) { index, action, _ ->
                            ReorderableItem {
                                ActionRow(
                                    action = action,
                                    index = index,
                                    isLast = index == state.actions.lastIndex,
                                    onRemove = { viewModel.removeAction(index) },
                                    onMove = { delta -> viewModel.moveAction(index, index + delta) },
                                    onDuplicate = { viewModel.duplicateAction(index) },
                                    onConfigure = { action ->
                                        editingActionIndex = index
                                        editingChildIndex = -1
                                        actionSheetAction = action
                                    },
                                    onConfigureChild = { childIndex, child ->
                                        editingActionIndex = index
                                        editingChildIndex = childIndex
                                        actionSheetAction = child
                                    },
                                    onGroupWithNext = {
                                        if (index < state.actions.lastIndex) {
                                            viewModel.groupActions(index, index + 1)
                                        }
                                    },
                                    onUngroup = { viewModel.ungroup(index) },
                                    onToggleCollapsed = { viewModel.toggleGroupCollapsed(index) },
                                    automationLabel = automationLabel,
                                )
                            }
                        }
                    }
                    NothingDivider()
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        NothingCompactPillButton(stringResource(StringsR.string.builder_add_action_plus), { onAddAction?.invoke() }, active = true)
                        NothingCompactPillButton(stringResource(StringsR.string.builder_add_wait_5s), { viewModel.addAction(Action.Wait(5_000L)) })
                        NothingCompactPillButton(stringResource(StringsR.string.builder_add_set_var), {
                            editingActionIndex = -1
                            editingChildIndex = -1
                            actionSheetAction = Action.SetVariable()
                        })
                    }
                }
            }

            // AFTER IT ENDS - every state-lifecycle trigger (time window, charger,
            // Bluetooth device, torch, ...) restores by default. Per action:
            // revert to previous / keep new value / set a specific end value.
            // Always shown for Modes and lifecycle triggers so end actions can
            // be added even after steps were split into a reusable Routine.
            if (hasEndSection) {
                item {
                    val units = rememberUnits()
                    val endLocal = state.allTriggers.filterIsInstance<Trigger.TimeWindow>().firstOrNull()?.endLocal
                    val endTriggerOptions: List<Pair<String, Trigger?>> =
                        listOf(
                            stringResource(
                                if (state.allTriggers.any { it is Trigger.TimeWindow }) {
                                    StringsR.string.builder_end_window_ends
                                } else {
                                    StringsR.string.builder_end_none
                                },
                            ) to null,
                            stringResource(StringsR.string.builder_end_alarm_dismissed) to Trigger.AlarmDismissed(),
                            stringResource(StringsR.string.builder_end_device_locked) to Trigger.DeviceLocked,
                            stringResource(StringsR.string.builder_end_screen_off) to Trigger.ScreenStateTrigger(ScreenState.OFF),
                            stringResource(StringsR.string.builder_end_charger_unplugged) to Trigger.ChargerConnected(connected = false),
                        )
                    NothingSignalRailItem(Icons.Outlined.CheckCircle, iconTone = NothingPodTone.GREEN, isLast = true) {
                        NothingEyebrow(
                            if (endLocal == null) {
                                stringResource(StringsR.string.builder_04_when_ends)
                            } else {
                                stringResource(StringsR.string.builder_04_ends_at, units.formatLocalTime(endLocal))
                            },
                        )
                        Text(
                            text = stringResource(StringsR.string.builder_end_trigger_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = NothingFonts.mono(),
                            modifier = Modifier.padding(top = NothingSpacing.xs),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            endTriggerOptions.forEach { (optionLabel, option) ->
                                val selected =
                                    if (option == null) {
                                        state.endTrigger == null
                                    } else {
                                        state.endTrigger != null && state.endTrigger!!::class == option::class
                                    }
                                NothingFilterChip(
                                    text = optionLabel,
                                    selected = selected,
                                    onCard = true,
                                    compact = true,
                                    onClick = { viewModel.updateEndTrigger(option) },
                                )
                            }
                        }
                        val restorable = restorableActions
                        if (linkedRestoreCount > 0) {
                            Text(
                                text = stringResource(StringsR.string.builder_nested_restores, linkedRestoreCount),
                                style = MaterialTheme.typography.labelSmall,
                                color = NothingColors.success,
                                fontFamily = NothingFonts.mono(),
                                modifier = Modifier.padding(top = NothingSpacing.xs),
                            )
                        }
                        if (restorable.isEmpty() && state.endActions.isEmpty()) {
                            if (linkedRestoreCount == 0) {
                                Text(
                                    text = stringResource(StringsR.string.builder_no_revertible),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontFamily = NothingFonts.mono(),
                                    modifier = Modifier.padding(vertical = NothingSpacing.xs),
                                )
                            }
                        } else {
                            NothingDivider()
                            restorable.forEach { (index, action) ->
                                // An end action matches by the setting it writes -
                                // e.g. a SetVolume end action binds to the volume row.
                                val endIndex =
                                    state.endActions.indexOfFirst {
                                        (it.affectedSettings intersect action.affectedSettings).isNotEmpty()
                                    }
                                val endAction = state.endActions.getOrNull(endIndex)
                                val endChoice =
                                    when {
                                        endAction != null -> EndChoice.SET
                                        action.supportsRestore -> EndChoice.REVERT
                                        else -> EndChoice.KEEP
                                    }
                                Column {
                                    NothingListRow(
                                        title = localizedActionDescription(context, action, automationLabel),
                                        subtitle =
                                            when (endChoice) {
                                                EndChoice.REVERT -> stringResource(StringsR.string.builder_end_revert_sub)
                                                EndChoice.KEEP -> stringResource(StringsR.string.builder_end_keep_sub)
                                                EndChoice.SET -> stringResource(StringsR.string.builder_end_set_sub, localizedActionDescription(context, endAction!!, automationLabel))
                                            },
                                        onClick = {
                                            editingActionIndex = index
                                            editingChildIndex = -1
                                            actionSheetAction = action
                                        },
                                    )
                                    Row(
                                        modifier =
                                            Modifier
                                                    .fillMaxWidth()
                                                    .padding(
                                                        start = NothingSpacing.lg,
                                                        bottom = NothingSpacing.xs,
                                                    ),
                                        horizontalArrangement = Arrangement.spacedBy(NothingSpacing.xs),
                                    ) {
                                        EndChoice.entries.forEach { choice ->
                                            val selected = choice == endChoice
                                            Text(
                                                text =
                                                    stringResource(
                                                        when (choice) {
                                                            EndChoice.REVERT -> StringsR.string.builder_end_revert_chip
                                                            EndChoice.KEEP -> StringsR.string.builder_end_keep_chip
                                                            EndChoice.SET -> StringsR.string.builder_end_set_chip
                                                        },
                                                    ),
                                                style = MaterialTheme.typography.labelSmall,
                                                color =
                                                    if (selected) {
                                                        MaterialTheme.colorScheme.onPrimary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                fontFamily = NothingFonts.mono(),
                                                modifier =
                                                    Modifier
                                                        .clip(NothingShapes.pill)
                                                        .background(
                                                            if (selected) {
                                                                MaterialTheme.colorScheme.primary
                                                            } else {
                                                                MaterialTheme.colorScheme.surfaceVariant
                                                            },
                                                        ).clickable {
                                                            when (choice) {
                                                                EndChoice.REVERT -> {
                                                                    if (endIndex >= 0) {
                                                                        viewModel.removeEndAction(endIndex)
                                                                    }
                                                                    viewModel.updateAction(index, action.withRestore(true))
                                                                }
                                                                EndChoice.KEEP -> {
                                                                    if (endIndex >= 0) {
                                                                        viewModel.removeEndAction(endIndex)
                                                                    }
                                                                    viewModel.updateAction(index, action.withRestore(false))
                                                                }
                                                                EndChoice.SET -> {
                                                                    viewModel.updateAction(index, action.withRestore(false))
                                                                    if (endAction != null) {
                                                                        editingEndActionIndex = endIndex
                                                                        endActionSheetAction = endAction
                                                                    } else {
                                                                        // Seed the end action from the
                                                                        // same action; user edits the value.
                                                                        viewModel.addEndAction(action.withRestore(false))
                                                                        editingEndActionIndex =
                                                                            state.endActions.size
                                                                        endActionSheetAction =
                                                                            action.withRestore(false)
                                                                    }
                                                                }
                                                            }
                                                        }.padding(
                                                            horizontal = NothingSpacing.sm,
                                                            vertical = NothingSpacing.xs,
                                                        ),
                                            )
                                        }
                                    }
                                }
                            }
                            // End actions whose source action was removed still
                            // run - list them so they stay editable/removable.
                            val orphanEndActions =
                                state.endActions.mapIndexedNotNull { i, a ->
                                    val claimed =
                                        state.actions.any { src ->
                                            src.canRestore &&
                                                (src.affectedSettings intersect a.affectedSettings).isNotEmpty()
                                        }
                                    if (claimed) null else i to a
                                }
                            orphanEndActions.forEach { (endIndex, endAction) ->
                                NothingListRow(
                                    title = localizedActionDescriptionWithGate(context, endAction, units, automationLabel),
                                    subtitle = stringResource(StringsR.string.builder_also_runs_end),
                                    onClick = {
                                        editingEndActionIndex = endIndex
                                        endActionSheetAction = endAction
                                    },
                                    trailing = {
                                        Box(
                                            modifier =
                                                Modifier
                                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                                    .clickable { viewModel.removeEndAction(endIndex) },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Delete,
                                                contentDescription = stringResource(StringsR.string.builder_remove),
                                                tint = NothingColors.accent,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    },
                                )
                            }
                        }
                        Text(
                            text = stringResource(StringsR.string.builder_end_actions_help),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = NothingFonts.mono(),
                            modifier = Modifier.padding(top = NothingSpacing.sm),
                        )
                        if (onAddEndAction != null) {
                            Spacer(Modifier.height(NothingSpacing.xs))
                            NothingCompactPillButton(
                                text = stringResource(StringsR.string.builder_add_end_action),
                                onClick = { onAddEndAction() },
                                active = true,
                            )
                        }
                        if (state.actions.any { it.isGlyphAction }) {
                            Text(
                                text = stringResource(StringsR.string.builder_glyph_turnoff_note),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontFamily = NothingFonts.mono(),
                                modifier = Modifier.padding(top = NothingSpacing.sm),
                            )
                        }
                    }
                }
            }

            // NOTIFY: per-mode heads-up rules. Off by default.
            // ENABLED: default true.
            // Both are folded into the Advanced card below so an untouched
            // routine fits on one page.

            // Engine Options - folded away; most modes never need it.
            item {
                var showAdvanced by rememberSaveable { mutableStateOf(false) }
                NothingCardCompact(modifier = Modifier.padding(top = 12.dp, bottom = NothingSpacing.md)) {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable { showAdvanced = !showAdvanced }
                                .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        NothingEyebrow(stringResource(StringsR.string.builder_engine_options))
                        Icon(
                            imageVector = ImageVector.vectorResource(if (showAdvanced) R.drawable.showcase_up else R.drawable.showcase_chev_down),
                            contentDescription = stringResource(if (showAdvanced) StringsR.string.builder_collapse else StringsR.string.builder_expand),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    if (showAdvanced) {
                        Spacer(Modifier.height(10.dp))
                        NothingDivider()
                        Spacer(Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(stringResource(StringsR.string.builder_priority), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                text = "P${state.priority}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontFamily = NothingFonts.mono(),
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        PrioritySegmentedBar(
                            total = 10,
                            filled = state.priority.coerceIn(0, 10),
                            onSegmentClick = { viewModel.updatePriority(it) },
                        )
                        val liveConflicts =
                            remember(state.actions, state.priority, state.enabled, allAutomations, automationId) {
                                val probe =
                                    Automation(
                                        id = AutomationId(automationId ?: "builder-preview"),
                                        name = state.name.ifBlank { "Untitled" },
                                        type = state.effectiveType(),
                                        createdBy = CreatedBy.USER,
                                        status = if (state.enabled) AutomationStatus.ARMED else AutomationStatus.DISABLED,
                                        trigger = state.trigger,
                                        additionalTriggers = state.additionalTriggers,
                                        conditions = combinedCondition,
                                        actions = state.actions,
                                        endActions = state.endActions,
                                        priority = state.priority,
                                        enabled = state.enabled,
                                        endTrigger = state.endTrigger,
                                        tags = state.tags,
                                    )
                                ConflictResolver.findConflicts(
                                    probe,
                                    allAutomations.filter { it.id.value != (automationId ?: "") },
                                )
                            }
                        if (liveConflicts.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = ImageVector.vectorResource(R.drawable.showcase_alert),
                                    contentDescription = null,
                                    tint = NothingColors.warning,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = stringResource(StringsR.string.builder_shares_settings_with, liveConflicts.joinToString(", ") { it.otherName }.take(80)),
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                    color = NothingColors.warning,
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(stringResource(StringsR.string.builder_cooldown), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                val offLabel = stringResource(StringsR.string.state_off)
                                val onceADay = stringResource(StringsR.string.builder_freq_once_a_day)
                                listOf(0L to offLabel, 5L to "5m", 15L to "15m", 60L to "1h", 360L to "6h", 1440L to onceADay).forEach { (mins, label) ->
                                    NothingFilterChip(
                                        text = label,
                                        selected = state.cooldownMs == mins * 60_000L,
                                        onCard = true,
                                        compact = true,
                                        onClick = { viewModel.updateCooldown(mins) },
                                    )
                                }
                            }
                        }

                        if (automationId != null) {
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(stringResource(StringsR.string.detail_pin_quick_deck), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                NothingToggle(
                                    checked = pinnedToDeck,
                                    onCheckedChange = {
                                        pinnedToDeck = QuickDeckPrefs.togglePin(context, automationId)
                                    },
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            listOf(
                                "Night" to StringsR.string.builder_tag_night,
                                "Scheduled" to StringsR.string.builder_tag_scheduled,
                                "Audio" to StringsR.string.builder_tag_audio,
                                "Commute" to StringsR.string.builder_tag_commute,
                            ).forEach { (tag, tagRes) ->
                                val hasTag = state.tags.any { it.equals(tag, ignoreCase = true) }
                                NothingFilterChip(
                                    text = stringResource(tagRes),
                                    selected = hasTag,
                                    onCard = true,
                                    compact = true,
                                    onClick = {
                                        val next =
                                            if (hasTag) state.tags.filterNot { it.equals(tag, ignoreCase = true) }
                                            else state.tags + tag
                                        viewModel.updateTags(next)
                                    },
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        NothingInput(
                            value = tagsText,
                            onValueChange = { raw ->
                                tagsText = raw
                                viewModel.updateTags(
                                    raw.split(',').map { it.trim() }.filter { it.isNotEmpty() }.distinct(),
                                )
                            },
                            label = stringResource(StringsR.string.builder_tags),
                            placeholder = stringResource(StringsR.string.builder_tags_placeholder),
                        )

                        Spacer(Modifier.height(10.dp))
                        NothingDivider()
                        Spacer(Modifier.height(8.dp))
                        if (state.pictureUri.isNotBlank()) {
                            val previewPicture = rememberModePicture(state.pictureUri, maxDim = 480)
                            if (previewPicture != null) {
                                Box(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .height(112.dp)
                                            .clip(NothingShapes.cardCompact),
                                ) {
                                    ModePictureBackdrop(
                                        picture = previewPicture,
                                        modifier = Modifier.matchParentSize(),
                                        mood =
                                            when {
                                                !state.enabled -> ModePictureMood.OFF
                                                isScheduledTrigger(state.trigger) -> ModePictureMood.SCHEDULED
                                                else -> ModePictureMood.ARMED
                                            },
                                    )
                                    Row(
                                        modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(14.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        NothingIconCircle(
                                            size = 30f,
                                            backgroundColor = Color.Black.copy(alpha = 0.42f),
                                        ) {
                                            Icon(
                                                if (state.icon.isBlank()) iconForTrigger(state.trigger) else iconForName(state.icon),
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            NothingEyebrow(
                                                stringResource(
                                                    if (state.effectiveType() == AutomationType.MODE) {
                                                        StringsR.string.list_type_mode
                                                    } else {
                                                        StringsR.string.list_type_routine
                                                    },
                                                ),
                                                color = Color.White.copy(alpha = 0.8f),
                                            )
                                            Text(
                                                text =
                                                    state.name.ifBlank {
                                                        stringResource(
                                                            if (state.effectiveType() == AutomationType.MODE) {
                                                                StringsR.string.builder_noun_mode
                                                            } else {
                                                                StringsR.string.builder_noun_routine
                                                            },
                                                        )
                                                    },
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                NothingCompactPillButton(stringResource(StringsR.string.builder_change_picture), { pictureLauncher.launch(arrayOf("image/*")) })
                                NothingCompactPillButton(stringResource(StringsR.string.builder_remove_picture), { viewModel.updatePictureUri("") })
                            }
                        } else {
                            NothingCompactPillButton(stringResource(StringsR.string.builder_add_picture), { pictureLauncher.launch(arrayOf("image/*")) })
                        }
                        Spacer(Modifier.height(8.dp))
                        NothingListRow(
                            title = stringResource(StringsR.string.state_enabled),
                            subtitle = stringResource(StringsR.string.builder_enabled_sub),
                            onClick = { viewModel.updateEnabled(!state.enabled) },
                            trailing = {
                                NothingToggle(
                                    checked = state.enabled,
                                    onCheckedChange = viewModel::updateEnabled,
                                )
                            },
                        )
                        NothingDivider()
                        Text(
                            text = stringResource(StringsR.string.builder_notify).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = NothingFonts.mono(),
                            modifier = Modifier.padding(top = 10.dp, bottom = 4.dp),
                        )
                        val defaultNotifySummary =
                            remember(context, resources) {
                                val defaults = NotificationPreferences(context).getDefaultRules()
                                when {
                                    defaults.isEmpty() -> resources.getString(StringsR.string.builder_notify_default_off)
                                    defaults.all { it == NotifyRule.Controls } -> resources.getString(StringsR.string.builder_notify_default_controls)
                                    else -> context.resources.getQuantityString(StringsR.plurals.builder_notify_default_n_rules, defaults.size, defaults.size)
                                }
                            }
                        NotifyRulesEditor(
                            rules = state.notifyRules,
                            onChange = viewModel::updateNotifyRules,
                            emptyLabel = defaultNotifySummary,
                        )
                    }
                }
            }
        }

        dryRunDiagnostics?.let { diag ->
            ModalBottomSheet(
                onDismissRequest = { viewModel.clearDryRun() },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                shape = NothingShapes.dialog,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                scrimColor = NothingColors.sheetScrim,
                tonalElevation = 0.dp,
                dragHandle = { NothingDragHandle() },
            ) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 18.dp)
                            .padding(bottom = 24.dp)
                            .verticalScroll(rememberScrollState()),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            val dryRunBlocked = !diag.allConditionsMet || dryRunTriggerPass == false
                            if (dryRunBlocked) NothingRedDot(size = 7f)
                            if (dryRunBlocked) Spacer(modifier = Modifier.width(NothingSpacing.sm))
                            Text(
                                text = stringResource(if (!dryRunBlocked) StringsR.string.builder_dry_run_ready else StringsR.string.builder_dry_run_blocked),
                                style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontFamily = SpaceGrotesk,
                            )
                        }
                        NothingCircleIconButton(
                            icon = ImageVector.vectorResource(R.drawable.showcase_close),
                            contentDescription = stringResource(StringsR.string.action_close),
                            onClick = { viewModel.clearDryRun() },
                            subtle = true,
                            sizeDp = 30f,
                        )
                    }
                    Spacer(modifier = Modifier.height(NothingSpacing.sm))
                    dryRunTriggerPass?.let { pass ->
                        Text(
                            text = stringResource(if (pass) StringsR.string.builder_trigger_met else StringsR.string.builder_trigger_not_met),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (pass) MaterialTheme.colorScheme.onSurface else NothingColors.accent,
                            fontFamily = NothingFonts.mono(),
                            modifier = Modifier.padding(vertical = 2.dp),
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.xs))
                    }
                    if (diag.conditions.isNotEmpty()) {
                        Text(
                            text = stringResource(StringsR.string.builder_conditions_header),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = NothingFonts.mono(),
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.xs))
                        diag.conditions.forEach { check ->
                            val passed = check.result == ConditionEvaluator.Result.MET
                            Text(
                                text = (if (passed) stringResource(StringsR.string.builder_pass_prefix) else "${check.result.name}  ") + "${check.label} (${check.actual})",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (passed) MaterialTheme.colorScheme.onSurface else NothingColors.accent,
                                fontFamily = NothingFonts.mono(),
                                modifier = Modifier.padding(vertical = 2.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(NothingSpacing.md))
                    }
                    Text(
                        text = stringResource(StringsR.string.builder_planned_actions_header, diag.actions.size),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = NothingFonts.mono(),
                    )
                    Spacer(modifier = Modifier.height(NothingSpacing.xs))
                    diag.actions.forEachIndexed { idx, step ->
                        val tag =
                            stringResource(
                                when (step.disposition) {
                                    PlannedActionDisposition.APPLY -> StringsR.string.builder_plan_run
                                    PlannedActionDisposition.SKIPPED_GATE -> StringsR.string.builder_plan_skip
                                },
                            )
                        Text(
                            text = "${(idx + 1).toString().padStart(2, '0')} [$tag] ${step.description}",
                            style = MaterialTheme.typography.bodySmall,
                            color =
                                if (step.disposition == PlannedActionDisposition.APPLY) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            fontFamily = NothingFonts.mono(),
                            modifier = Modifier.padding(vertical = 3.dp),
                        )
                    }
                    if (diag.conflicts.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(NothingSpacing.md))
                        Text(
                            text = stringResource(StringsR.string.builder_conflicts_header, diag.conflicts.size),
                            style = MaterialTheme.typography.labelSmall,
                            color = NothingColors.accent,
                            fontFamily = NothingFonts.mono(),
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.xs))
                        diag.conflicts.forEach { c ->
                            Text(
                                text = "${c.otherName} (P${c.otherPriority}): ${c.keys.sorted().joinToString(", ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontFamily = NothingFonts.mono(),
                                modifier = Modifier.padding(vertical = 2.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(NothingSpacing.lg))
                    NothingPillButton(
                        text = stringResource(StringsR.string.action_close),
                        onClick = { viewModel.clearDryRun() },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        if (showTriggerPicker) {
            TriggerTypePickerSheet(
                selected = state.trigger,
                onSelect = { trigger ->
                    if (triggerPickerAddMode) {
                        viewModel.addTrigger(trigger)
                        triggerPickerAddMode = false
                        if (trigger is Trigger.Interval) {
                            onConfigureTrigger?.invoke(Json.encodeToString<Trigger>(trigger), state.additionalTriggers.size + 1)
                        }
                    } else {
                        viewModel.updateTrigger(trigger)
                        if (trigger is Trigger.Interval) onConfigureTrigger?.invoke(Json.encodeToString<Trigger>(trigger), 0)
                    }
                },
                onDismiss = {
                    showTriggerPicker = false
                    triggerPickerAddMode = false
                },
                caps = caps,
            )
        }

        conditionSheetCondition?.let { condition ->
            ConditionConfigSheet(
                condition = condition,
                onDone = { updated ->
                    if (editingConditionIndex >= 0) {
                        viewModel.updateCondition(editingConditionIndex, updated)
                    } else {
                        viewModel.addCondition(updated)
                    }
                    conditionSheetCondition = null
                    editingConditionIndex = -1
                },
                onDismiss = {
                    conditionSheetCondition = null
                    editingConditionIndex = -1
                },
            )
        }

        actionSheetAction?.let { action ->
            ActionConfigSheet(
                action = action,
                caps = caps,
                onOpenGlyphStudio = navController?.let { nav -> { nav.navigate("glyph_editor") } },
                onOpenGlyphMuseum = navController?.let { nav -> { nav.navigate("glyph_museum") } },
                onOpenAutomation = onOpenAutomation,
                onDone = { updated ->
                    val parent = state.actions.getOrNull(editingActionIndex)
                    val parentGroup = parent?.ungatedSelf() as? Action.Group
                    if (editingChildIndex >= 0 && parent != null && parentGroup != null) {
                        // Editing inside a group: rebuild the parent, keep siblings
                        // and keep any gate wrapping the whole group.
                        val children = parentGroup.actions.toMutableList()
                        if (editingChildIndex < children.size) {
                            children[editingChildIndex] = updated
                            val updatedGroup = parentGroup.copy(actions = children)
                            viewModel.updateAction(
                                editingActionIndex,
                                if (parent is Action.Conditional) parent.copy(action = updatedGroup) else updatedGroup,
                            )
                        }
                    } else if (editingActionIndex >= 0) {
                        viewModel.updateAction(editingActionIndex, updated)
                    } else {
                        viewModel.addAction(updated)
                    }
                    actionSheetAction = null
                    editingActionIndex = -1
                    editingChildIndex = -1
                },
                onDismiss = {
                    actionSheetAction = null
                    editingActionIndex = -1
                    editingChildIndex = -1
                },
            )
        }

        endActionSheetAction?.let { action ->
            ActionConfigSheet(
                action = action,
                caps = caps,
                onOpenGlyphStudio = null,
                onOpenGlyphMuseum = null,
                onOpenAutomation = onOpenAutomation,
                endAction = true,
                onDone = { updated ->
                    if (editingEndActionIndex >= 0 &&
                        editingEndActionIndex < state.endActions.size
                    ) {
                        viewModel.updateEndAction(editingEndActionIndex, updated)
                    } else {
                        viewModel.addEndAction(updated)
                    }
                    endActionSheetAction = null
                    editingEndActionIndex = -1
                },
                onDismiss = {
                    endActionSheetAction = null
                    editingEndActionIndex = -1
                },
            )
        }

        if (showIconPicker) {
            IconColorPickerSheet(
                initialIcon = state.icon,
                initialColor = state.iconBackground,
                initialTint = state.iconTint,
                onDone = { icon, color, tint ->
                    viewModel.updateIcon(icon)
                    viewModel.updateIconBackground(color)
                    viewModel.updateIconTint(tint)
                    showIconPicker = false
                },
                onDismiss = { showIconPicker = false },
            )
        }

        if (showDiscardDialog) {
            BasicAlertDialog(
                onDismissRequest = { showDiscardDialog = false },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = NothingSpacing.md),
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = NothingShapes.dialog,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(NothingSpacing.lg)) {
                        Text(
                            text = stringResource(StringsR.string.builder_leave_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontFamily = NothingFonts.mono(),
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.sm))
                        Text(
                            text = stringResource(StringsR.string.builder_leave_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.lg))
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                        ) {
                            NothingPillButton(
                                text = stringResource(StringsR.string.action_save),
                                onClick = {
                                    showDiscardDialog = false
                                    viewModel.save()
                                },
                                enabled = state.actions.isNotEmpty(),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            NothingSecondaryButton(
                                text = stringResource(StringsR.string.builder_save_as_draft),
                                onClick = {
                                    showDiscardDialog = false
                                    viewModel.saveDraft(automationId) { onBack() }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                            ) {
                                NothingSecondaryButton(
                                    text = stringResource(StringsR.string.action_cancel),
                                    onClick = { showDiscardDialog = false },
                                    modifier = Modifier.weight(1f),
                                )
                                NothingDestructiveButton(
                                    text = stringResource(StringsR.string.action_discard),
                                    onClick = {
                                        showDiscardDialog = false
                                        viewModel.discardDraft()
                                        onBack()
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }

        pendingDraft?.let { draft ->
            BasicAlertDialog(
                onDismissRequest = { viewModel.discardDraft() },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = NothingSpacing.md),
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = NothingShapes.dialog,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(NothingSpacing.lg)) {
                        Text(
                            text = stringResource(StringsR.string.builder_resume_draft_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontFamily = NothingFonts.mono(),
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.sm))
                        Text(
                            text = stringResource(StringsR.string.builder_resume_draft_body, draft.name),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.lg))
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                        ) {
                            NothingPillButton(
                                text = stringResource(StringsR.string.builder_resume_draft),
                                onClick = { viewModel.resumeDraft() },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            NothingDestructiveButton(
                                text = stringResource(StringsR.string.builder_delete_draft),
                                onClick = { viewModel.discardDraft() },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}

// ─── Add Row Button (red circled + label) ────────────────────────────────────

@Composable
private fun AddRowButton(
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(vertical = NothingSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .size(28.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(NothingColors.accent),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "+",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                fontFamily = NothingFonts.mono(),
            )
        }
        Spacer(modifier = Modifier.width(NothingSpacing.md))
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = NothingColors.accent,
            fontFamily = NothingFonts.mono(),
        )
    }
}

// ─── Action Row & Picker ─────────────────────────────────────────────────────

@Composable
private fun ReorderableListItemScope.ActionRow(
    action: Action,
    index: Int,
    isLast: Boolean,
    onRemove: () -> Unit,
    onMove: (Int) -> Unit,
    onDuplicate: () -> Unit,
    onConfigure: (Action) -> Unit,
    onConfigureChild: (Int, Action) -> Unit,
    onGroupWithNext: () -> Unit,
    onUngroup: () -> Unit,
    onToggleCollapsed: () -> Unit,
    automationLabel: (String) -> String? = { null },
) {
    val context = LocalContext.current
    val units = rememberUnits()
    val unwrapped = action.ungatedSelf()
    val group = unwrapped as? Action.Group
    val policy = action as? Action.WithPolicy
    val gate = action.conditionGate
    var menuOpen by remember { mutableStateOf(false) }

    Column {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = (index + 1).toString().padStart(2, '0'),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = NothingColors.muted,
                modifier = Modifier.draggableHandle().width(16.dp),
            )
            Column(
                Modifier.weight(1f).clickable { onConfigure(action) },
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                val label = localizedActionDescription(context, unwrapped, automationLabel)
                Text(
                    text = actionRailTitle(unwrapped, units, context),
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp),
                    fontWeight = FontWeight.SemiBold,
                )
                val detail = label.substringAfter(':', "").trim()
                val metadata = listOfNotNull(
                    detail.takeIf { it.isNotEmpty() },
                    policy?.delayMs?.takeIf { it > 0L }?.let { "+${it / 1_000L}s" },
                    stringResource(StringsR.string.builder_reverts).takeIf { action.canRestore },
                ).joinToString(" - ")
                if (metadata.isNotEmpty()) {
                    Text(metadata, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                gate?.let { NothingMicroTag(stringResource(StringsR.string.builder_if_chip, localizedGateConditionDescription(context, it, units)), tone = NothingBadgeTone.AMBER) }
                if (policy?.onError == ActionErrorPolicy.RETRY_ONCE) NothingMicroTag(stringResource(StringsR.string.builder_retry_once))
                if (policy?.onError == ActionErrorPolicy.STOP) NothingMicroTag(stringResource(StringsR.string.builder_stop_on_error))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(NothingShapes.pill)
                        .clickable(enabled = index > 0) { onMove(-1) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = ImageVector.vectorResource(R.drawable.showcase_up),
                        contentDescription = stringResource(StringsR.string.builder_move_step_up),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (index > 0) 1f else 0.22f),
                        modifier = Modifier.size(13.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(NothingShapes.pill)
                        .clickable(enabled = !isLast) { onMove(1) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = ImageVector.vectorResource(R.drawable.showcase_chev_down),
                        contentDescription = stringResource(StringsR.string.builder_move_step_down),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (!isLast) 1f else 0.22f),
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
            Box {
                Icon(
                    imageVector = ImageVector.vectorResource(R.drawable.showcase_more),
                    contentDescription = stringResource(StringsR.string.builder_step_menu),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(24.dp)
                        .clip(NothingShapes.pill)
                        .clickable { menuOpen = true }
                        .padding(4.dp),
                )
                NothingPopover(menuOpen, { menuOpen = false }) {
                    NothingPopoverItem(stringResource(StringsR.string.builder_configure_step), {
                        menuOpen = false
                        onConfigure(action)
                    }, Icons.Outlined.Tune)
                    NothingPopoverItem(stringResource(StringsR.string.builder_duplicate), {
                        menuOpen = false
                        onDuplicate()
                    }, Icons.Outlined.ContentCopy)
                    if (group != null) {
                        NothingPopoverItem(stringResource(if (group.collapsed) StringsR.string.builder_show_grouped else StringsR.string.builder_hide_grouped), {
                            menuOpen = false
                            onToggleCollapsed()
                        })
                        NothingPopoverItem(stringResource(StringsR.string.builder_ungroup), {
                            menuOpen = false
                            onUngroup()
                        }, Icons.Outlined.LinkOff)
                    }
                    if (!isLast) {
                        NothingPopoverItem(stringResource(StringsR.string.builder_group_with_next), {
                            menuOpen = false
                            onGroupWithNext()
                        }, Icons.Outlined.Link)
                    }
                    NothingDivider()
                    NothingPopoverItem(stringResource(StringsR.string.builder_remove), {
                        menuOpen = false
                        onRemove()
                    }, Icons.Outlined.Delete, danger = true)
                }
            }
        }
        if (group != null && !group.collapsed) {
            group.actions.forEachIndexed { childIndex, child ->
                NothingListRow(
                    title = localizedActionDescriptionWithGate(context, child, units, automationLabel),
                    modifier = Modifier.padding(start = 24.dp),
                    onClick = { onConfigureChild(childIndex, child) },
                )
            }
        }
        if (!isLast) NothingDivider()
    }
}

// ─── Condition Row & Picker ──────────────────────────────────────────────────

@Composable
private fun ReorderableListItemScope.ConditionRow(
    condition: Condition,
    onRemove: () -> Unit,
    onConfigure: (Condition) -> Unit,
) {
    val context = LocalContext.current
    val label = localizedConditionDescription(context, condition, rememberUnits())
    Row(
        Modifier.padding(vertical = 3.dp).clip(NothingShapes.pill)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(start = 9.dp, end = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f, fill = false).draggableHandle()
                .clickable { onConfigure(condition) }.padding(vertical = 5.dp),
        )
        Box(
            Modifier.size(24.dp).clip(NothingShapes.pill).clickable(onClick = onRemove),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = stringResource(StringsR.string.builder_remove_named, label),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(11.dp),
            )
        }
    }
}

// ─── Nothing Picker Dialog (shared) ──────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> NothingPickerDialog(
    title: String,
    items: List<Pair<String, T>>,
    onDismiss: () -> Unit,
    onPick: (T) -> Unit,
) {
    BasicAlertDialog(
        onDismissRequest = onDismiss,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = NothingSpacing.md),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = NothingShapes.dialog,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.background)
                            .padding(NothingSpacing.md),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = title.uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontFamily = NothingFonts.mono(),
                    )
                    Text(
                        text = stringResource(StringsR.string.action_close).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = NothingFonts.mono(),
                        modifier = Modifier.clickable(onClick = onDismiss),
                    )
                }
                NothingDivider()

                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                ) {
                    items.forEachIndexed { index, (label, item) ->
                        if (index > 0) NothingDivider()
                        NothingListRow(
                            title = label,
                            leading = {
                                NothingIconCircle(size = 36f) {
                                    Text(
                                        text = String.format("%02d", index + 1),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontFamily = NothingFonts.mono(),
                                    )
                                }
                            },
                            onClick = { onPick(item) },
                        )
                    }
                }
            }
        }
    }
}

// ─── Priority Segmented Bar (tappable) ───────────────────────────────────────

@Composable
private fun PrioritySegmentedBar(
    total: Int,
    filled: Int,
    onSegmentClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    height: Float = 14f,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(height.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            for (i in 0 until total) {
                val active = i < filled
                val priorityCd = stringResource(StringsR.string.builder_priority_level_cd, i + 1, total)
                Box(
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(
                                if (active) {
                                    NothingColors.accent
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                            ).clickable { onSegmentClick(i + 1) }
                            .semantics { contentDescription = priorityCd },
                )
            }
        }
        Spacer(modifier = Modifier.height(NothingSpacing.xs))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(StringsR.string.builder_low),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = NothingFonts.mono(),
            )
            Text(
                text = stringResource(StringsR.string.builder_high),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = NothingFonts.mono(),
            )
        }
    }
}

private fun cmpSymbol(op: com.tdvorak.nothingmodes.engine.model.CmpOp): String =
    when (op) {
        com.tdvorak.nothingmodes.engine.model.CmpOp.EQ -> "="
        com.tdvorak.nothingmodes.engine.model.CmpOp.NEQ -> "≠"
        com.tdvorak.nothingmodes.engine.model.CmpOp.GT -> ">"
        com.tdvorak.nothingmodes.engine.model.CmpOp.LT -> "<"
        com.tdvorak.nothingmodes.engine.model.CmpOp.GTE -> "≥"
        com.tdvorak.nothingmodes.engine.model.CmpOp.LTE -> "≤"
        com.tdvorak.nothingmodes.engine.model.CmpOp.CONTAINS -> "contains"
    }

internal fun conditionDescription(
    condition: Condition,
    units: DisplayUnits,
): String =
    when (condition) {
        is Condition.TimeWindow ->
            "Time window: ${units.formatLocalTime(condition.startLocal)}-${units.formatLocalTime(condition.endLocal)}"
        is Condition.DayOfWeekCondition ->
            "Days: ${condition.days.joinToString { it.wireName.replaceFirstChar { c -> c.uppercase() } }}"
        is Condition.BatteryLevel -> "Battery ${cmpSymbol(condition.op)} ${condition.level}%"
        is Condition.Charging -> if (condition.isCharging) "Charging" else "Not charging"
        is Condition.WifiConnected -> "Wi-Fi connected${condition.ssid?.let { " ($it)" } ?: ""}"
        is Condition.BluetoothConnected -> "Bluetooth connected${condition.deviceName?.let { " ($it)" } ?: ""}"
        is Condition.ScreenStateCondition -> "Screen ${condition.state.name.lowercase()}"
        is Condition.CurrentModeActive -> "Another mode is active"
        is Condition.AppInForeground -> "App ${condition.pkg} in foreground"
        is Condition.DarkModeActive -> "Dark mode ${if (condition.active) "on" else "off"}"
        is Condition.PowerSaving -> "Power saving ${if (condition.on) "on" else "off"}"
        is Condition.MediaPlaying -> "Media ${if (condition.playing) "playing" else "not playing"}"
        is Condition.OrientationIs -> "Orientation: ${condition.orientation.name.lowercase()}"
        is Condition.RingerMode -> "Ringer: ${condition.mode.lowercase()}"
        is Condition.AirplaneModeOn -> "Airplane mode ${if (condition.on) "on" else "off"}"
        is Condition.NfcEnabled -> "NFC ${if (condition.enabled) "enabled" else "disabled"}"
        is Condition.LocationEnabled -> "Location ${if (condition.enabled) "enabled" else "disabled"}"
        is Condition.CallStateCondition -> "Call: ${condition.state.name.lowercase()}"
        is Condition.AlarmRinging -> "Alarm ringing${condition.titleMatch?.let { " ($it)" } ?: ""}"
        is Condition.ScreenTime -> "Screen time ${cmpSymbol(condition.op)} ${condition.minutes}m"
        is Condition.HeadphonesConnected -> "Headphones ${if (condition.connected) "connected" else "disconnected"}"
        is Condition.DataSaverOn -> "Data saver ${if (condition.on) "on" else "off"}"
        is Condition.AutoSyncOn -> "Auto-sync ${if (condition.on) "on" else "off"}"
        is Condition.AutoRotateOn -> "Auto-rotate ${if (condition.on) "on" else "off"}"
        is Condition.VolumeLevel -> "Volume ${condition.stream.name.lowercase()} ${cmpSymbol(condition.op)} ${condition.level}"
        is Condition.ScreenOffFor -> "Screen off ${cmpSymbol(condition.op)} ${condition.minutes}m"
        is Condition.ChargingSource -> "Charging via ${condition.source.name.lowercase()}"
        is Condition.BatteryTemp -> "Battery temp ${cmpSymbol(condition.op)} ${units.formatTemperature(condition.celsius)}"
        is Condition.ThermalLevel -> "Heat level ${cmpSymbol(condition.op)} ${condition.level}"
        is Condition.BooleanState -> {
            val label = booleanStateLabel(condition.key).removeSuffix(" on").removeSuffix(" off")
            "$label ${if (condition.on) "on" else "off"}"
        }
        is Condition.NumericState -> "${numericStateLabel(condition.key)} ${cmpSymbol(condition.op)} ${condition.value}"
        is Condition.AtLocation ->
            "Within ${units.formatDistance(condition.radiusM)} of " +
                String.format("%.4f, %.4f", condition.lat, condition.lng)
        is Condition.EventActive -> "Calendar event contains \"${condition.titleMatch}\""
        is Condition.NotificationPresent -> "Notification from ${condition.pkg} contains \"${condition.titleMatch}\""
        is Condition.VariableCompare -> "Variable ${condition.name} ${cmpSymbol(condition.op)} ${condition.expected}"
        is Condition.NetworkMetered -> if (condition.metered) "Metered network" else "Unmetered network"
        is Condition.And -> "All of ${condition.all.size} conditions"
        is Condition.Or -> "Any of ${condition.any.size} conditions"
        is Condition.Not -> "Not"
    }

/** Friendly per-type description for the catalog - what the condition checks,
 *  not the configured value (that is what [conditionDescription] shows). */
internal fun conditionTypeDescription(condition: Condition): String =
    when (condition) {
        is Condition.TimeWindow -> "Only during a time range"
        is Condition.DayOfWeekCondition -> "Only on selected days"
        is Condition.BatteryLevel -> "Battery is above or below a level"
        is Condition.Charging -> "Device is charging or not"
        is Condition.WifiConnected -> "Wi-Fi is connected, optionally to a network"
        is Condition.BluetoothConnected -> "A Bluetooth device is connected"
        is Condition.ScreenStateCondition -> "Screen is on or off"
        is Condition.CurrentModeActive -> "Another mode is currently active"
        is Condition.AppInForeground -> "An app is in the foreground"
        is Condition.DarkModeActive -> "Dark mode is on or off"
        is Condition.PowerSaving -> "Power saving is on or off"
        is Condition.MediaPlaying -> "Audio is playing or not"
        is Condition.OrientationIs -> "Device is portrait or landscape"
        is Condition.RingerMode -> "Ringer is normal, vibrate, or silent"
        is Condition.AirplaneModeOn -> "Airplane mode is on or off"
        is Condition.NfcEnabled -> "NFC is enabled or disabled"
        is Condition.LocationEnabled -> "Location is on or off"
        is Condition.CallStateCondition -> "A call is ringing, active, or ended"
        is Condition.AlarmRinging -> "An alarm is ringing"
        is Condition.ScreenTime -> "Screen time today passes a limit"
        is Condition.HeadphonesConnected -> "Headphones are connected or not"
        is Condition.DataSaverOn -> "Data saver is on or off"
        is Condition.AutoSyncOn -> "Auto-sync is on or off"
        is Condition.AutoRotateOn -> "Auto-rotate is on or off"
        is Condition.VolumeLevel -> "A volume stream passes a level"
        is Condition.ScreenOffFor -> "Screen has been off for a while"
        is Condition.ChargingSource -> "Charging over USB, wireless, or dock"
        is Condition.BatteryTemp -> "Battery temperature passes a limit"
        is Condition.ThermalLevel -> "Device thermal state passes a level"
        is Condition.BooleanState -> "A device state is on or off"
        is Condition.NumericState -> "A device value passes a limit"
        is Condition.AtLocation -> "Device is inside or outside an area"
        is Condition.EventActive -> "A calendar event is active"
        is Condition.NotificationPresent -> "A matching notification is posted"
        is Condition.VariableCompare -> "Compare a saved variable against a value"
        is Condition.NetworkMetered -> "Active network is metered or unmetered"
        is Condition.And -> "All conditions must hold"
        is Condition.Or -> "Any condition may hold"
        is Condition.Not -> "Condition must not hold"
    }

private fun saveSummary(
    context: Context,
    resolution: com.tdvorak.nothingmodes.capabilities.CapabilityResolution,
    actions: List<Action>,
): String {
    if (resolution.canRun) return ""
    val badges = requirementBadges(resolution.missing).map { localizedBadgeLabel(context, it) }
    val needsShizuku = CapabilityIds.SHIZUKU_REQUIRED in resolution.missing
    val fallbackCount =
        if (needsShizuku) {
            actions.count { it::class in PANEL_FALLBACK_ACTIONS }
        } else {
            0
        }
    val summary = context.getString(StringsR.string.builder_save_needs, badges.joinToString(", "))
    return if (fallbackCount > 0) context.getString(StringsR.string.builder_save_needs_fallback, summary, fallbackCount) else summary
}

private val PANEL_FALLBACK_ACTIONS =
    setOf(
        Action.SetWifi::class,
        Action.SetBluetooth::class,
        Action.SetMobileData::class,
        Action.SetBatterySaver::class,
        Action.SetAirplaneMode::class,
        Action.SetDataSaver::class,
        Action.SetHotspot::class,
        Action.SetNfc::class,
        Action.SetNothingFeature::class,
        Action.SetAutoSync::class,
        Action.SetAlwaysOnDisplay::class,
        Action.SetLocationMode::class,
    )
