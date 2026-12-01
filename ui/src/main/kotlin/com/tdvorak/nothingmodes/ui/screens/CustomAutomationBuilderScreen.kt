package com.tdvorak.nothingmodes.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.tdvorak.nothingmodes.automation.widget.WidgetRefreshHelper
import com.tdvorak.nothingmodes.capabilities.CapabilitiesCache
import com.tdvorak.nothingmodes.capabilities.CapabilityResolver
import com.tdvorak.nothingmodes.capabilities.DeviceCapabilities
import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.AutomationStatus
import com.tdvorak.nothingmodes.engine.model.AutomationType
import com.tdvorak.nothingmodes.engine.model.CapabilityIds
import com.tdvorak.nothingmodes.engine.model.CapabilityRequirements
import com.tdvorak.nothingmodes.engine.model.Condition
import com.tdvorak.nothingmodes.engine.model.CreatedBy
import com.tdvorak.nothingmodes.engine.model.NotifyRule
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.model.actionDescription
import com.tdvorak.nothingmodes.engine.model.canRestore
import com.tdvorak.nothingmodes.engine.model.hasStateLifecycle
import com.tdvorak.nothingmodes.engine.model.isGlyphAction
import com.tdvorak.nothingmodes.engine.model.affectedSettings
import com.tdvorak.nothingmodes.engine.model.supportsRestore
import com.tdvorak.nothingmodes.engine.model.withRestore
import com.tdvorak.nothingmodes.engine.runtime.AutomationStore
import com.tdvorak.nothingmodes.ui.components.InfoFieldLabel
import com.tdvorak.nothingmodes.ui.components.NotifyRulesEditor
import com.tdvorak.nothingmodes.ui.theme.GeistSans
import com.tdvorak.nothingmodes.ui.theme.NothingBottomActionBar
import com.tdvorak.nothingmodes.ui.theme.NothingCard
import com.tdvorak.nothingmodes.ui.theme.NothingCardLarge
import com.tdvorak.nothingmodes.ui.theme.NothingColors
import com.tdvorak.nothingmodes.ui.theme.NothingDestructiveButton
import com.tdvorak.nothingmodes.ui.theme.NothingDivider
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingIconCircle
import com.tdvorak.nothingmodes.ui.theme.NothingInput
import com.tdvorak.nothingmodes.ui.theme.NothingLabel
import com.tdvorak.nothingmodes.ui.theme.NothingListRow
import com.tdvorak.nothingmodes.ui.theme.NothingPillButton
import com.tdvorak.nothingmodes.ui.theme.NothingSecondaryButton
import com.tdvorak.nothingmodes.ui.theme.NothingShapes
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing
import com.tdvorak.nothingmodes.ui.theme.NothingToggle
import com.tdvorak.nothingmodes.ui.theme.NothingTopBar
import com.tdvorak.nothingmodes.ui.util.DisplayUnits
import com.tdvorak.nothingmodes.ui.util.booleanStateLabel
import com.tdvorak.nothingmodes.ui.util.numericStateLabel
import com.tdvorak.nothingmodes.ui.util.rememberUnits
import com.tdvorak.nothingmodes.ui.util.requirementBadges
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.tdvorak.nothingmodes.ui.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import sh.calvin.reorderable.ReorderableColumn
import sh.calvin.reorderable.ReorderableListItemScope
import javax.inject.Inject

// ─── Builder State ───────────────────────────────────────────────────────────

data class BuilderState(
    val name: String = "",
    val type: AutomationType = AutomationType.ROUTINE,
    val trigger: Trigger = Trigger.Manual,
    val actions: List<Action> = emptyList(),
    val endActions: List<Action> = emptyList(),
    val conditions: List<Condition> = emptyList(),
    val priority: Int = 5,
    val icon: String = "",
    val iconBackground: String = "",
    val iconTint: String = "",
    val enabled: Boolean = true,
    val quickAction: Boolean = true,
    val cooldownMs: Long = 0,
    val notifyRules: List<NotifyRule> = emptyList(),
    /** How multiple conditions combine — engine maps to Condition.And / Condition.Or. */
    val conditionMode: ConditionMode = ConditionMode.ALL,
)

enum class ConditionMode { ALL, ANY }

/** Per-action "when the mode ends" behavior shown in the AFTER IT ENDS card. */
private enum class EndChoice { REVERT, KEEP, SET }

/** Serializable mirror of [BuilderState] persisted in pending_drafts.draftJson. */
@kotlinx.serialization.Serializable
private data class BuilderDraft(
    val name: String = "",
    val type: AutomationType = AutomationType.ROUTINE,
    val trigger: Trigger = Trigger.Manual,
    val actions: List<Action> = emptyList(),
    val endActions: List<Action> = emptyList(),
    val conditions: List<Condition> = emptyList(),
    val priority: Int = 5,
    val icon: String = "",
    val iconBackground: String = "",
    val iconTint: String = "",
    val enabled: Boolean = true,
    val quickAction: Boolean = true,
    val cooldownMs: Long = 0,
    val notifyRules: List<NotifyRule> = emptyList(),
    val conditionMode: ConditionMode = ConditionMode.ALL,
)

private fun BuilderState.toDraft() =
    BuilderDraft(
        name = name,
        type = type,
        trigger = trigger,
        actions = actions,
        endActions = endActions,
        conditions = conditions,
        priority = priority,
        icon = icon,
        iconBackground = iconBackground,
        iconTint = iconTint,
        enabled = enabled,
        quickAction = quickAction,
        cooldownMs = cooldownMs,
        notifyRules = notifyRules,
        conditionMode = conditionMode,
    )

private fun BuilderDraft.toState() =
    BuilderState(
        name = name,
        type = type,
        trigger = trigger,
        actions = actions,
        endActions = endActions,
        conditions = conditions,
        priority = priority,
        icon = icon,
        iconBackground = iconBackground,
        iconTint = iconTint,
        enabled = enabled,
        quickAction = quickAction,
        cooldownMs = cooldownMs,
        notifyRules = notifyRules,
        conditionMode = conditionMode,
    )

@HiltViewModel
class CustomBuilderViewModel
    @Inject
    constructor(
        @ApplicationContext private val context: android.content.Context,
        private val store: AutomationStore,
        private val draftDao: com.tdvorak.nothingmodes.data.dao.DraftDao,
    ) : ViewModel() {
        private val _state = MutableStateFlow(BuilderState())
        val state: StateFlow<BuilderState> = _state.asStateFlow()

        private val _saved = MutableStateFlow(false)
        val saved: StateFlow<Boolean> = _saved.asStateFlow()

        private val _saveError = MutableStateFlow<String?>(null)
        val saveError: StateFlow<String?> = _saveError.asStateFlow()

        private val _editingId = MutableStateFlow<String?>(null)
        val editingId: StateFlow<String?> = _editingId.asStateFlow()

        /** Snapshot taken when an existing automation was loaded — dirty check. */
        private val _originalState = MutableStateFlow<BuilderState?>(null)
        val originalState: StateFlow<BuilderState?> = _originalState.asStateFlow()

        /** A saved draft for this builder session, if one exists. */
        private val _pendingDraft =
            MutableStateFlow<com.tdvorak.nothingmodes.data.entities.PendingDraftEntity?>(null)
        val pendingDraft: StateFlow<com.tdvorak.nothingmodes.data.entities.PendingDraftEntity?> =
            _pendingDraft.asStateFlow()

        private var draftChecked = false

        private fun draftKey(automationId: String?) = "builder-${automationId ?: "new"}"

        /** One-shot draft lookup for this builder session. */
        fun checkForDraft(automationId: String?) {
            if (draftChecked) return
            draftChecked = true
            viewModelScope.launch {
                _pendingDraft.value = draftDao.get(draftKey(automationId))
            }
        }

        /** Restore the saved draft into the editor. */
        fun resumeDraft() {
            val draft = _pendingDraft.value ?: return
            _pendingDraft.value = null
            runCatching { Json.decodeFromString<BuilderDraft>(draft.draftJson).toState() }
                .getOrNull()
                ?.let { _state.value = it }
        }

        /** Drop the saved draft without restoring it. */
        fun discardDraft() {
            val draft = _pendingDraft.value
            _pendingDraft.value = null
            viewModelScope.launch {
                draftDao.delete(draft?.id ?: return@launch)
            }
        }

        /** Persist the current editor state as a draft, then invoke [onDone]. */
        fun saveDraft(
            automationId: String?,
            onDone: () -> Unit,
        ) {
            viewModelScope.launch {
                val id = draftKey(automationId)
                val existing = draftDao.get(id)
                val now = System.currentTimeMillis()
                val s = _state.value
                draftDao.upsert(
                    com.tdvorak.nothingmodes.data.entities.PendingDraftEntity(
                        id = id,
                        automationId = automationId ?: "",
                        name = s.name.ifBlank { "Untitled draft" },
                        revision = (existing?.revision ?: 0) + 1,
                        fingerprint = "",
                        createdBy = "builder",
                        priority = s.priority,
                        schemaVersion = 1,
                        createdAtMillis = existing?.createdAtMillis ?: now,
                        updatedAtMillis = now,
                        draftJson = Json.encodeToString(s.toDraft()),
                    ),
                )
                onDone()
            }
        }

        private suspend fun deleteDraftFor(automationId: String?) {
            runCatching { draftDao.delete(draftKey(automationId)) }
        }

        fun clearSaveError() {
            _saveError.value = null
        }

        fun clearSaved() {
            _saved.value = false
        }

        fun loadForEdit(automationId: String) {
            // Load once — returning from a child screen (trigger config,
            // catalogs) recomposes this screen and re-fires the effect; a
            // reload would clobber unsaved edits, e.g. a just-picked time range.
            if (_editingId.value == automationId) return
            viewModelScope.launch {
                val automation = store.get(AutomationId(automationId)) ?: return@launch
                _editingId.value = automationId
                _state.value =
                    BuilderState(
                        name = automation.name,
                        type = automation.type,
                        trigger = automation.trigger,
                        actions = automation.actions,
                        endActions = automation.endActions,
                        conditions = flattenConditions(automation.conditions),
                        conditionMode = if (automation.conditions is Condition.Or) ConditionMode.ANY else ConditionMode.ALL,
                        priority = automation.priority,
                        icon = automation.icon,
                        iconBackground = automation.iconBackground,
                        iconTint = automation.iconTint,
                        enabled = automation.enabled,
                        quickAction = automation.quickAction,
                        cooldownMs = automation.cooldownMs,
                        notifyRules = automation.notifyRules,
                    )
                _originalState.value = _state.value
            }
        }

        fun updateName(name: String) {
            _state.value = _state.value.copy(name = name)
        }

        fun updateType(type: AutomationType) {
            _state.value = _state.value.copy(type = type)
        }

        fun updateTrigger(trigger: Trigger) {
            _state.value = _state.value.copy(trigger = trigger)
        }

        fun updatePriority(priority: Int) {
            _state.value = _state.value.copy(priority = priority)
        }

        fun updateConditionMode(mode: ConditionMode) {
            _state.value = _state.value.copy(conditionMode = mode)
        }

        fun updateIcon(icon: String) {
            _state.value = _state.value.copy(icon = icon)
        }

        fun updateEnabled(enabled: Boolean) {
            _state.value = _state.value.copy(enabled = enabled)
        }

        fun updateQuickAction(quick: Boolean) {
            _state.value = _state.value.copy(quickAction = quick)
        }

        fun updateCooldown(minutes: Long) {
            _state.value = _state.value.copy(cooldownMs = minutes.coerceIn(0, 1440) * 60_000)
        }

        fun addNotifyRule(rule: NotifyRule) {
            _state.value = _state.value.copy(notifyRules = _state.value.notifyRules + rule)
        }

        fun removeNotifyRule(rule: NotifyRule) {
            _state.value = _state.value.copy(notifyRules = _state.value.notifyRules - rule)
        }

        fun updateNotifyRules(rules: List<NotifyRule>) {
            _state.value = _state.value.copy(notifyRules = rules)
        }

        fun updateIconBackground(color: String) {
            _state.value = _state.value.copy(iconBackground = color)
        }

        fun updateIconTint(color: String) {
            _state.value = _state.value.copy(iconTint = color)
        }

        fun addAction(action: Action) {
            // Identical duplicates are usually noise — except the Glyph light
            // on/off, which users deliberately stack to blink or sequence.
            val repeatable = action is Action.SetGlyph || action is Action.SetGlyphMatrix
            if (!repeatable && action in _state.value.actions) return
            _state.value = _state.value.copy(actions = _state.value.actions + action)
        }

        fun updateAction(
            index: Int,
            action: Action,
        ) {
            _state.value =
                _state.value.copy(
                    actions =
                        _state.value.actions
                            .toMutableList()
                            .also { it[index] = action },
                )
        }

        fun removeAction(index: Int) {
            _state.value =
                _state.value.copy(
                    actions =
                        _state.value.actions
                            .toMutableList()
                            .also { it.removeAt(index) },
                )
        }

        fun moveAction(
            fromIndex: Int,
            toIndex: Int,
        ) {
            val actions = _state.value.actions.toMutableList()
            if (fromIndex < 0 || fromIndex >= actions.size || toIndex < 0 || toIndex >= actions.size) return
            val moved = actions.removeAt(fromIndex)
            actions.add(toIndex, moved)
            _state.value = _state.value.copy(actions = actions)
        }

        /** Group actions [startIndex, endIndex] inclusive into a new Action.Group. */
        fun groupActions(
            startIndex: Int,
            endIndex: Int,
        ) {
            val actions = _state.value.actions.toMutableList()
            if (startIndex < 0 || endIndex >= actions.size || startIndex > endIndex) return
            val grouped = actions.slice(startIndex..endIndex)
            repeat(endIndex - startIndex + 1) { actions.removeAt(startIndex) }
            val name =
                if (grouped.size == 2 && grouped[0] is Action.Group) {
                    (grouped[0] as Action.Group).name
                } else {
                    "Group"
                }
            val children =
                grouped.flatMap {
                    when (it) {
                        is Action.Group -> it.actions
                        else -> listOf(it)
                    }
                }
            actions.add(startIndex, Action.Group(name = name, actions = children))
            _state.value = _state.value.copy(actions = actions)
        }

        fun ungroup(index: Int) {
            val actions = _state.value.actions.toMutableList()
            if (index < 0 || index >= actions.size) return
            val group = actions[index] as? Action.Group ?: return
            actions.removeAt(index)
            actions.addAll(index, group.actions)
            _state.value = _state.value.copy(actions = actions)
        }

        fun toggleGroupCollapsed(index: Int) {
            val actions = _state.value.actions.toMutableList()
            if (index < 0 || index >= actions.size) return
            val group = actions[index] as? Action.Group ?: return
            actions[index] = group.copy(collapsed = !group.collapsed)
            _state.value = _state.value.copy(actions = actions)
        }

        fun addEndAction(action: Action) {
            _state.value = _state.value.copy(endActions = _state.value.endActions + action)
        }

        fun updateEndAction(
            index: Int,
            action: Action,
        ) {
            _state.value =
                _state.value.copy(
                    endActions =
                        _state.value.endActions
                            .toMutableList()
                            .also { it[index] = action },
                )
        }

        fun removeEndAction(index: Int) {
            _state.value =
                _state.value.copy(
                    endActions =
                        _state.value.endActions
                            .toMutableList()
                            .also { it.removeAt(index) },
                )
        }

        fun addCondition(condition: Condition) {
            _state.value = _state.value.copy(conditions = _state.value.conditions + condition)
        }

        fun removeCondition(index: Int) {
            _state.value =
                _state.value.copy(
                    conditions =
                        _state.value.conditions
                            .toMutableList()
                            .also { it.removeAt(index) },
                )
        }

        fun updateCondition(
            index: Int,
            condition: Condition,
        ) {
            _state.value =
                _state.value.copy(
                    conditions =
                        _state.value.conditions
                            .toMutableList()
                            .also { it[index] = condition },
                )
        }

        fun moveCondition(
            fromIndex: Int,
            toIndex: Int,
        ) {
            val conditions = _state.value.conditions.toMutableList()
            if (fromIndex < 0 || fromIndex >= conditions.size || toIndex < 0 || toIndex >= conditions.size) return
            val moved = conditions.removeAt(fromIndex)
            conditions.add(toIndex, moved)
            _state.value = _state.value.copy(conditions = conditions)
        }

        // ponytail: save() accepts icon/color directly to eliminate any state-propagation race
        //          between the picker sheet and the async store write.
        fun save(
            icon: String? = null,
            color: String? = null,
        ) {
            viewModelScope.launch {
                val current = _state.value
                val s =
                    if (icon != null || color != null) {
                        current.copy(
                            icon = icon ?: current.icon,
                            iconBackground = color ?: current.iconBackground,
                        )
                    } else {
                        current
                    }
                _state.value = s
                val existingId = _editingId.value
                val id = existingId?.let { AutomationId(it) } ?: AutomationId("auto-${System.currentTimeMillis()}")
                val conditions =
                    when {
                        s.conditions.isEmpty() -> null
                        s.conditions.size == 1 -> s.conditions[0]
                        else -> Condition.And(s.conditions)
                    }
                val existing = if (existingId != null) store.get(id) else null
                val automation =
                    Automation(
                        id = id,
                        name = s.name.ifBlank { "Untitled" },
                        // jarvis: modes and routines merged — any state-lifecycle
                        // trigger (window, charger on, torch on, ...) is a mode.
                        // So is anything with end actions: they only run on the
                        // mode-end path, which requires mode semantics.
                        type = if (s.trigger.hasStateLifecycle || s.endActions.isNotEmpty()) AutomationType.MODE else AutomationType.ROUTINE,
                        createdBy = existing?.createdBy ?: CreatedBy.USER,
                        status = existing?.status ?: AutomationStatus.ARMED,
                        trigger = s.trigger,
                        actions = s.actions,
                        endActions = s.endActions,
                        conditions = conditions,
                        priority = s.priority,
                        quickAction = s.quickAction,
                        cooldownMs = s.cooldownMs,
                        notifyRules = s.notifyRules,
                        enabled = s.enabled,
                        icon = s.icon,
                        iconBackground = s.iconBackground,
                        iconTint = s.iconTint,
                        // Pause is runtime state, not configuration — an edit
                        // must not silently un-pause the mode.
                        pausedUntilMillis = existing?.pausedUntilMillis,
                    )
                runCatching {
                    store.save(automation)
                    WidgetRefreshHelper.refresh(context)
                    deleteDraftFor(existingId)
                    _originalState.value = s
                    _saved.value = true
                }.onFailure { _saveError.value = it.message ?: "Save failed" }
            }
        }

        /** Save a copy as a new automation (Save as). Leaves the original untouched. */
        fun saveAs(
            icon: String? = null,
            color: String? = null,
        ) {
            viewModelScope.launch {
                val current = _state.value
                val s =
                    if (icon != null || color != null) {
                        current.copy(
                            icon = icon ?: current.icon,
                            iconBackground = color ?: current.iconBackground,
                        )
                    } else {
                        current
                    }
                _state.value = s
                val id = AutomationId("auto-${System.currentTimeMillis()}")
                val conditions =
                    when {
                        s.conditions.isEmpty() -> null
                        s.conditions.size == 1 -> s.conditions[0]
                        else -> Condition.And(s.conditions)
                    }
                val automation =
                    Automation(
                        id = id,
                        name = "${s.name.ifBlank { "Untitled" }} (copy)",
                        type = if (s.trigger.hasStateLifecycle || s.endActions.isNotEmpty()) AutomationType.MODE else AutomationType.ROUTINE,
                        createdBy = CreatedBy.USER,
                        status = AutomationStatus.ARMED,
                        trigger = s.trigger,
                        actions = s.actions,
                        endActions = s.endActions,
                        conditions = conditions,
                        priority = s.priority,
                        quickAction = s.quickAction,
                        cooldownMs = s.cooldownMs,
                        notifyRules = s.notifyRules,
                        enabled = s.enabled,
                        icon = s.icon,
                        iconBackground = s.iconBackground,
                        iconTint = s.iconTint,
                    )
                runCatching {
                    store.save(automation)
                    WidgetRefreshHelper.refresh(context)
                    deleteDraftFor(_editingId.value)
                    _saved.value = true
                }.onFailure { _saveError.value = it.message ?: "Save failed" }
            }
        }
    }

// ─── Screen ──────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomAutomationBuilderScreen(
    onBack: () -> Unit,
    onSaved: (message: String) -> Unit,
    automationId: String? = null,
    navController: NavController? = null,
    onConfigureTrigger: ((String) -> Unit)? = null,
    onAddCondition: (() -> Unit)? = null,
    onEditCondition: ((String) -> Unit)? = null,
    onAddAction: (() -> Unit)? = null,
    onEditAction: ((String) -> Unit)? = null,
    viewModel: CustomBuilderViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val saved by viewModel.saved.collectAsState()
    val originalState by viewModel.originalState.collectAsState()
    val pendingDraft by viewModel.pendingDraft.collectAsState()
    val context = LocalContext.current

    // Dirty tracking — editing an untouched mode shows no save/cancel UI.
    // A brand-new mode counts as dirty only after a real edit, not from the pristine default.
    val dirty = originalState?.let { state != it } ?: (state != BuilderState())

    var caps by remember { mutableStateOf(CapabilitiesCache.peek() ?: DeviceCapabilities()) }
    androidx.compose.runtime.LaunchedEffect(Unit) { caps = CapabilitiesCache.refresh(context) }

    val combinedCondition =
        when {
            state.conditions.isEmpty() -> null
            state.conditions.size == 1 -> state.conditions.first()
            state.conditionMode == ConditionMode.ANY -> Condition.Or(state.conditions)
            else -> Condition.And(state.conditions)
        }
    val resolution =
        remember(state.trigger, state.actions, combinedCondition, caps) {
            CapabilityResolver(caps).resolve(automationId ?: "new", CapabilityRequirements.derive(state.trigger, state.actions, combinedCondition))
        }
    val saveHint = saveSummary(resolution, state.actions)

    androidx.compose.runtime.LaunchedEffect(automationId) {
        if (automationId != null) viewModel.loadForEdit(automationId)
        viewModel.checkForDraft(automationId)
    }

    // Handle trigger config result.
    // ponytail: using savedStateHandle to pass the trigger JSON back avoids a shared ViewModel for now.
    //          If more cross-screen state appears, introduce a builder-scoped ViewModel.
    val backStackEntry by navController?.currentBackStackEntryAsState()
        ?: remember { mutableStateOf<androidx.navigation.NavBackStackEntry?>(null) }
    val resultFlow =
        remember(backStackEntry) {
            backStackEntry?.savedStateHandle?.getStateFlow("trigger_result", "")
                ?: MutableStateFlow("")
        }
    val result by resultFlow.collectAsStateWithLifecycle()
    androidx.compose.runtime.LaunchedEffect(result, backStackEntry) {
        if (result.isNotEmpty()) {
            runCatching { Json.decodeFromString<Trigger>(result) }.getOrNull()?.let {
                viewModel.updateTrigger(it)
            }
            backStackEntry?.savedStateHandle?.set("trigger_result", "")
        }
    }

    // Handle condition result from catalog (all conditions use the bottom sheet).
    var editingConditionIndex by rememberSaveable { mutableStateOf(-1) }
    var conditionSheetCondition by remember { mutableStateOf<Condition?>(null) }

    // Multi-select catalog result: a JSON array of already-configured conditions, added at once.
    val conditionsResultFlow =
        remember(backStackEntry) {
            backStackEntry?.savedStateHandle?.getStateFlow("condition_results", "")
                ?: MutableStateFlow("")
        }
    val conditionsResult by conditionsResultFlow.collectAsStateWithLifecycle()
    androidx.compose.runtime.LaunchedEffect(conditionsResult, backStackEntry) {
        if (conditionsResult.isNotEmpty()) {
            runCatching { Json.decodeFromString<List<Condition>>(conditionsResult) }
                .getOrNull()
                ?.let { conditions ->
                    conditions.forEach(viewModel::addCondition)
                }
            backStackEntry?.savedStateHandle?.set("condition_results", "")
        }
    }

    // Handle action result from catalog (already configured by the catalog sheets).
    var editingActionIndex by rememberSaveable { mutableStateOf(-1) }
    var editingChildIndex by rememberSaveable { mutableStateOf(-1) }
    var actionSheetAction by remember { mutableStateOf<Action?>(null) }
    var editingEndActionIndex by rememberSaveable { mutableStateOf(-1) }
    var endActionSheetAction by remember { mutableStateOf<Action?>(null) }
    var showIconPicker by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    val actionsResultFlow =
        remember(backStackEntry) {
            backStackEntry?.savedStateHandle?.getStateFlow("action_results", "")
                ?: MutableStateFlow("")
        }
    val actionsResult by actionsResultFlow.collectAsStateWithLifecycle()
    androidx.compose.runtime.LaunchedEffect(actionsResult, backStackEntry) {
        if (actionsResult.isNotEmpty()) {
            runCatching { Json.decodeFromString<List<Action>>(actionsResult) }
                .getOrNull()
                ?.let { actions ->
                    actions.forEach(viewModel::addAction)
                }
            backStackEntry?.savedStateHandle?.set("action_results", "")
        }
    }

    // Intercept system back and the back-swipe gesture — prompt only when dirty.
    BackHandler { if (dirty) showDiscardDialog = true else onBack() }

    val saveError by viewModel.saveError.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    androidx.compose.runtime.LaunchedEffect(saveError) {
        saveError?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearSaveError()
        }
    }

    // Navigate out the moment the write lands — the confirmation snackbar is
    // shown by the destination (list) screen, not awaited here.
    androidx.compose.runtime.LaunchedEffect(saved) {
        if (saved) {
            viewModel.clearSaved()
            onSaved(if (automationId != null) "Mode updated" else "Mode saved")
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            NothingTopBar(
                title = stringResource(if (automationId != null) R.string.screen_edit_mode else R.string.screen_new_mode),
                onBack = { if (dirty) showDiscardDialog = true else onBack() },
            )
        },
        // Sticky bottom bar — shown only when there is something to save.
        bottomBar = {
            if (dirty) {
                NothingBottomActionBar(
                    text = if (automationId != null) "Save Changes" else "Create Mode",
                    onClick = { viewModel.save() },
                    // A mode with no actions does nothing — keep it un-savable.
                    enabled = state.actions.isNotEmpty(),
                    subtitle =
                        if (state.actions.isEmpty()) {
                            "Add at least one action under THEN"
                        } else {
                            saveHint
                        },
                )
            }
        },
    ) { padding ->
        LazyColumn(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding),
            contentPadding =
                PaddingValues(
                    start = NothingSpacing.md,
                    end = NothingSpacing.md,
                    top = NothingSpacing.lg,
                    bottom = NothingSpacing.xxl,
                ),
        ) {
            item {
                Text(
                    text = "IF · THEN",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                    letterSpacing = 1.0.sp,
                    modifier = Modifier.padding(top = NothingSpacing.xxs),
                )
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
            }

            // Name (Mode/Routine type selector removed — keep If/Then semantics only)
            item {
                NothingInput(
                    value = state.name,
                    onValueChange = viewModel::updateName,
                    label = "Name",
                    placeholder = "Untitled",
                )
            }

            // Preview tile — live visual of the saved mode card, tappable to pick icon/color
            item {
                AutomationPreviewTile(
                    state = state,
                    onClick = { showIconPicker = true },
                    modifier = Modifier.padding(vertical = NothingSpacing.sm),
                )
            }

            // IF: the trigger decides when the mode fires.
            item {
                NothingCardLarge(modifier = Modifier.padding(vertical = NothingSpacing.sm)) {
                    Text(
                        text = stringResource(R.string.builder_if).uppercase(),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontFamily = NothingFonts.sans(),
                        modifier = Modifier.padding(bottom = NothingSpacing.xs),
                    )
                    Text(
                        text = "When this happens",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = NothingFonts.mono(),
                        modifier = Modifier.padding(bottom = NothingSpacing.sm),
                    )
                    TriggerEditor(
                        trigger = state.trigger,
                        onUpdate = viewModel::updateTrigger,
                        onConfigure = { onConfigureTrigger?.invoke(Json.encodeToString(state.trigger)) },
                    )

                    Spacer(modifier = Modifier.height(NothingSpacing.md))
                    Text(
                        text = stringResource(R.string.builder_only_if).uppercase(),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontFamily = NothingFonts.sans(),
                        modifier = Modifier.padding(top = NothingSpacing.xs, bottom = NothingSpacing.xs),
                    )
                    if (state.conditions.size < 2) {
                        Text(
                            text = "Optional extra checks on top of the trigger",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = NothingFonts.mono(),
                            modifier = Modifier.padding(bottom = NothingSpacing.sm),
                        )
                    } else {
                        // PLC-style match selector: all conditions (AND) vs any condition (OR).
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(NothingSpacing.xs),
                            modifier = Modifier.padding(bottom = NothingSpacing.sm),
                        ) {
                            ConditionMode.entries.forEach { mode ->
                                val selected = state.conditionMode == mode
                                Text(
                                    text = when (mode) {
                                        ConditionMode.ALL -> "AND — ALL MUST MATCH"
                                        ConditionMode.ANY -> "OR — ANY MATCHES"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color =
                                        if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontFamily = NothingFonts.mono(),
                                    modifier =
                                        Modifier
                                            .clip(NothingShapes.pill)
                                            .background(
                                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                            ).clickable { viewModel.updateConditionMode(mode) }
                                            .padding(horizontal = NothingSpacing.sm, vertical = NothingSpacing.xs),
                                )
                            }
                        }
                    }
                    NothingDivider()
                    if (state.conditions.isEmpty()) {
                        Text(
                            "Always — runs whenever the trigger fires",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = NothingFonts.mono(),
                            modifier = Modifier.padding(vertical = NothingSpacing.md),
                        )
                    } else {
                        ReorderableColumn(
                            list = state.conditions,
                            onSettle = { fromIndex, toIndex ->
                                viewModel.moveCondition(fromIndex, toIndex)
                            },
                        ) { index, condition, _ ->
                            ReorderableItem {
                                ConditionRow(
                                    condition = condition,
                                    index = index,
                                    onRemove = { viewModel.removeCondition(index) },
                                    onUpdate = { viewModel.updateCondition(index, it) },
                                    onConfigure = { condition ->
                                        editingConditionIndex = index
                                        conditionSheetCondition = condition
                                    },
                                )
                            }
                        }
                    }
                    NothingDivider()
                    AddRowButton(
                        label = stringResource(R.string.picker_add_condition),
                        onClick = { onAddCondition?.invoke() },
                    )
                }
            }

            // THEN: Actions
            item {
                NothingCardLarge(modifier = Modifier.padding(bottom = NothingSpacing.sm)) {
                    Text(
                        text = stringResource(R.string.builder_then).uppercase(),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontFamily = NothingFonts.sans(),
                        modifier = Modifier.padding(bottom = NothingSpacing.sm),
                    )
                    NothingDivider()
                    if (state.actions.isEmpty()) {
                        Text(
                            "No actions yet — add what this mode should do below.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = NothingFonts.mono(),
                            modifier = Modifier.padding(vertical = NothingSpacing.md),
                        )
                    } else {
                        Text(
                            text = "${state.actions.size} ACTION${if (state.actions.size > 1) "S" else ""}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontFamily = NothingFonts.mono(),
                            modifier = Modifier.padding(vertical = NothingSpacing.md),
                        )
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
                                    onUpdate = { viewModel.updateAction(index, it) },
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
                                )
                            }
                        }
                    }
                    NothingDivider()
                    AddRowButton(
                        label = stringResource(R.string.picker_add_action),
                        onClick = { onAddAction?.invoke() },
                    )
                }
            }

            // AFTER IT ENDS — every state-lifecycle trigger (time window, charger,
            // Bluetooth device, torch, ...) restores by default. Per action:
            // revert to previous / keep new value / set a specific end value.
            // Also shown when imported endActions exist on a non-lifecycle
            // trigger so they stay visible and editable. Hidden entirely when
            // the mode has nothing to revert and no end actions.
            val restorableActions =
                state.actions.mapIndexedNotNull { i, a -> if (a.canRestore) i to a else null }
            if ((state.trigger.hasStateLifecycle && (restorableActions.isNotEmpty() || state.endActions.isNotEmpty())) ||
                state.endActions.isNotEmpty()
            ) {
                item {
                    val units = rememberUnits()
                    val endLocal = (state.trigger as? Trigger.TimeWindow)?.endLocal
                    NothingCardLarge(modifier = Modifier.padding(bottom = NothingSpacing.md)) {
                        Text(
                            text =
                                if (endLocal != null) {
                                    "AFTER IT ENDS (${units.formatLocalTime(endLocal)})"
                                } else {
                                    "WHEN THE MODE ENDS"
                                },
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontFamily = NothingFonts.sans(),
                            modifier = Modifier.padding(bottom = NothingSpacing.sm),
                        )
                        Text(
                            text = "Per change: revert to how it was, keep the mode's value, or set a specific value for after it ends.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = NothingFonts.mono(),
                            modifier = Modifier.padding(bottom = NothingSpacing.sm),
                        )
                        val restorable = restorableActions
                        if (restorable.isEmpty() && state.endActions.isEmpty()) {
                            Text(
                                text = "No revertible changes — the mode just stops.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontFamily = NothingFonts.mono(),
                                modifier = Modifier.padding(vertical = NothingSpacing.sm),
                            )
                        } else {
                            NothingDivider()
                            restorable.forEach { (index, action) ->
                                // An end action matches by the setting it writes —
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
                                        title = actionDescription(action),
                                        subtitle =
                                            when (endChoice) {
                                                EndChoice.REVERT -> "Revert to previous value"
                                                EndChoice.KEEP -> "Keep the mode's value"
                                                EndChoice.SET -> "Set to: ${actionDescription(endAction!!)}"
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
                                                    when (choice) {
                                                        EndChoice.REVERT -> "REVERT"
                                                        EndChoice.KEEP -> "KEEP"
                                                        EndChoice.SET -> "SET…"
                                                    },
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
                            // run — list them so they stay editable/removable.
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
                                    title = actionDescription(endAction),
                                    subtitle = "Also runs when the mode ends",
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
                                                contentDescription = "Remove",
                                                tint = NothingColors.accent,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    },
                                )
                            }
                        }
                        if (state.actions.any { it.isGlyphAction }) {
                            Text(
                                text = "Glyph lights always turn off when the mode ends.",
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

            // Advanced — folded away; most modes never need it.
            item {
                var showAdvanced by rememberSaveable { mutableStateOf(false) }
                NothingCardLarge(modifier = Modifier.padding(bottom = NothingSpacing.md)) {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable { showAdvanced = !showAdvanced }
                                .padding(vertical = NothingSpacing.sm),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        NothingLabel(text = stringResource(R.string.builder_advanced))
                        Icon(
                            imageVector =
                                if (showAdvanced) {
                                    Icons.Filled.ExpandLess
                                } else {
                                    Icons.Filled.ExpandMore
                                },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    if (showAdvanced) {
                        NothingDivider()

                        // NOTIFY (folded here): per-mode heads-up rules.
                        Text(
                            text = stringResource(R.string.builder_notify).uppercase(),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontFamily = NothingFonts.sans(),
                            modifier = Modifier.padding(top = NothingSpacing.sm, bottom = NothingSpacing.xs),
                        )
                        Text(
                            text = "Heads-up about this mode. Off unless you add a rule.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = NothingFonts.mono(),
                            modifier = Modifier.padding(bottom = NothingSpacing.sm),
                        )
                        NotifyRulesEditor(
                            rules = state.notifyRules,
                            onChange = viewModel::updateNotifyRules,
                        )

                        // ENABLED (folded here): default is true.
                        NothingDivider()
                        NothingListRow(
                            title = "Enabled",
                            subtitle = "Off means the mode is saved but never fires",
                            onClick = { viewModel.updateEnabled(!state.enabled) },
                            trailing = {
                                NothingToggle(
                                    checked = state.enabled,
                                    onCheckedChange = viewModel::updateEnabled,
                                )
                            },
                        )

                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(top = NothingSpacing.md),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                InfoFieldLabel(
                                    text = stringResource(R.string.builder_cooldown),
                                    infoTitle = stringResource(R.string.builder_cooldown),
                                    infoText =
                                        "Minimum minutes between two runs of this mode. " +
                                            "Stops a mode from re-firing every time its trigger re-triggers — " +
                                            "e.g. Wi-Fi flapping would otherwise toggle it constantly.",
                                )
                                Text(
                                    text = "Minimum minutes before the mode can fire again.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = NothingSpacing.xs),
                                )
                            }
                            NothingInput(
                                value = (state.cooldownMs / 60_000).toString(),
                                onValueChange = { text ->
                                    viewModel.updateCooldown(text.toLongOrNull() ?: 0)
                                },
                                label = "min",
                                keyboardOptions =
                                    androidx.compose.foundation.text.KeyboardOptions.Default.copy(
                                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
                                        imeAction = androidx.compose.ui.text.input.ImeAction.Done,
                                    ),
                                modifier = Modifier.width(96.dp),
                            )
                        }

                        NothingDivider()

                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(top = NothingSpacing.md),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                InfoFieldLabel(
                                    text = stringResource(R.string.builder_priority),
                                    infoTitle = stringResource(R.string.builder_priority),
                                    infoText =
                                        "When two enabled modes conflict over the same setting " +
                                            "(for example both want to control volume), the mode with the " +
                                            "higher priority wins. 0 is lowest, 10 is highest.",
                                )
                                Text(
                                    text = "Higher wins when two modes fight.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = NothingSpacing.xs),
                                )
                            }
                            Text(
                                text = state.priority.toString().padStart(2, '0'),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontFamily = NothingFonts.mono(),
                            )
                        }
                        Spacer(modifier = Modifier.height(NothingSpacing.xs))
                        PrioritySegmentedBar(
                            total = 10,
                            filled = state.priority.coerceIn(0, 10),
                            onSegmentClick = { viewModel.updatePriority(it) },
                        )
                    }
                }
            }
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
                onDone = { updated ->
                    val parent =
                        state.actions.getOrNull(editingActionIndex)
                    if (editingChildIndex >= 0 && parent is Action.Group) {
                        // Editing inside a group: rebuild the parent, keep siblings.
                        val children = parent.actions.toMutableList()
                        if (editingChildIndex < children.size) {
                            children[editingChildIndex] = updated
                            viewModel.updateAction(
                                editingActionIndex,
                                parent.copy(actions = children),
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
                            text = "Leave without saving?",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontFamily = NothingFonts.mono(),
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.sm))
                        Text(
                            text = "You have unsaved changes.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.lg))
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                        ) {
                            NothingPillButton(
                                text = "Save",
                                onClick = {
                                    showDiscardDialog = false
                                    viewModel.save()
                                },
                                enabled = state.actions.isNotEmpty(),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            NothingSecondaryButton(
                                text = "Save as draft",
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
                                    text = "Cancel",
                                    onClick = { showDiscardDialog = false },
                                    modifier = Modifier.weight(1f),
                                )
                                NothingDestructiveButton(
                                    text = "Discard",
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
                            text = "Resume unsaved draft?",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontFamily = NothingFonts.mono(),
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.sm))
                        Text(
                            text = "\"${draft.name}\" was saved as a draft. Continue editing it?",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.lg))
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                        ) {
                            NothingPillButton(
                                text = "Resume draft",
                                onClick = { viewModel.resumeDraft() },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            NothingDestructiveButton(
                                text = "Delete draft",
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

// ─── Trigger Editor ──────────────────────────────────────────────────────────

@Composable
private fun TriggerEditor(
    trigger: Trigger,
    onUpdate: (Trigger) -> Unit,
    onConfigure: () -> Unit,
) {
    val appLabel = rememberAppLabelResolver()
    val appIcon = rememberAppIconResolver()
    val units = rememberUnits()
    NothingListRow(
        title = triggerDescription(trigger, units, appLabel),
        subtitle = "When this happens — tap to change",
        onClick = onConfigure,
        leading = {
            NothingIconCircle(size = 44f) {
                val iconBitmap = appPackageOf(trigger)?.let(appIcon)
                if (iconBitmap != null) {
                    androidx.compose.foundation.Image(
                        bitmap = iconBitmap,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                    )
                } else {
                    Icon(
                        imageVector = iconForTrigger(trigger),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        },
    )
}

// ─── Action Row & Picker ─────────────────────────────────────────────────────

@Composable
private fun ReorderableListItemScope.ActionRow(
    action: Action,
    index: Int,
    isLast: Boolean,
    onRemove: () -> Unit,
    onUpdate: (Action) -> Unit = {},
    onConfigure: (Action) -> Unit = {},
    onConfigureChild: (Int, Action) -> Unit = { _, child -> onConfigure(child) },
    onGroupWithNext: () -> Unit = {},
    onUngroup: () -> Unit = {},
    onToggleCollapsed: () -> Unit = {},
) {
    if (action is Action.Group) {
        // jarvis: ceiling — children edit in place; nested reordering still via ungroup.
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
        ) {
            NothingListRow(
                title = actionDescription(action),
                onClick = { onConfigure(action) },
                leading = {
                    NothingIconCircle(size = 44f) {
                        Icon(
                            imageVector = iconForAction(action),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                },
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier =
                                Modifier
                                    .sizeIn(minWidth = 40.dp, minHeight = 48.dp)
                                    .clickable(onClick = onToggleCollapsed),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (action.collapsed) "▶" else "▼",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontFamily = NothingFonts.mono(),
                            )
                        }
                        if (!isLast) {
                            Box(
                                modifier =
                                    Modifier
                                        .sizeIn(minWidth = 40.dp, minHeight = 48.dp)
                                        .clickable(onClick = onGroupWithNext),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Link,
                                    contentDescription = "Group with next",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Box(
                            modifier =
                                Modifier
                                    .sizeIn(minWidth = 56.dp, minHeight = 48.dp)
                                    .clickable(onClick = onUngroup),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LinkOff,
                                contentDescription = "Ungroup",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Box(
                            modifier =
                                Modifier
                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    .clickable(onClick = onRemove),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = "Remove",
                                tint = NothingColors.accent,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        // Drag affordance lives on the trailing edge so the
                        // leading slot can carry the action's real icon.
                        Box(
                            modifier =
                                Modifier
                                    .draggableHandle()
                                    .size(40.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "≡",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
            )
            if (!action.collapsed) {
                NothingCard(
                    modifier = Modifier.padding(start = NothingSpacing.xl),
                ) {
                    Column(
                        modifier = Modifier.padding(NothingSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(NothingSpacing.xs),
                    ) {
                        action.actions.forEachIndexed { childIndex, child ->
                            NothingListRow(
                                title = actionDescription(child),
                                onClick = { onConfigureChild(childIndex, child) },
                                trailing = {
                                    Text(
                                        text = "∙",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontFamily = NothingFonts.mono(),
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }
    } else {
        val appIcon = rememberAppIconResolver()
        NothingListRow(
            title = actionDescription(action),
            onClick = { onConfigure(action) },
            leading = {
                NothingIconCircle(size = 44f) {
                    val iconBitmap = appPackageOf(action)?.let(appIcon)
                    if (iconBitmap != null) {
                        androidx.compose.foundation.Image(
                            bitmap = iconBitmap,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                        )
                    } else {
                        Icon(
                            imageVector = iconForAction(action),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            },
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!isLast) {
                        Box(
                            modifier =
                                Modifier
                                    .sizeIn(minWidth = 40.dp, minHeight = 48.dp)
                                    .clickable(onClick = onGroupWithNext),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Link,
                                contentDescription = "Group with next",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Box(
                        modifier =
                            Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .clickable(onClick = onRemove),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Remove",
                            tint = NothingColors.accent,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Box(
                        modifier =
                            Modifier
                                .draggableHandle()
                                .size(40.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "≡",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
        )
    }
}

// ─── Condition Row & Picker ──────────────────────────────────────────────────

@Composable
private fun ReorderableListItemScope.ConditionRow(
    condition: Condition,
    index: Int,
    onRemove: () -> Unit,
    onUpdate: (Condition) -> Unit = {},
    onConfigure: (Condition) -> Unit = {},
) {
    val appIcon = rememberAppIconResolver()
    val units = rememberUnits()
    NothingListRow(
        title = conditionDescription(condition, units),
        onClick = { onConfigure(condition) },
        leading = {
            NothingIconCircle(size = 44f) {
                val iconBitmap = appPackageOf(condition)?.let(appIcon)
                if (iconBitmap != null) {
                    androidx.compose.foundation.Image(
                        bitmap = iconBitmap,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                    )
                } else {
                    Icon(
                        imageVector = iconForCondition(condition),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        },
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier =
                        Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .clickable(onClick = onRemove),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "Remove",
                        tint = NothingColors.accent,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Box(
                    modifier =
                        Modifier
                            .draggableHandle()
                            .size(40.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "≡",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
    )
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
                        text = "CLOSE",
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
                            .semantics { contentDescription = "Priority level ${i + 1} of $total" },
                )
            }
        }
        Spacer(modifier = Modifier.height(NothingSpacing.xs))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "LOW",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = NothingFonts.mono(),
            )
            Text(
                text = "HIGH",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = NothingFonts.mono(),
            )
        }
    }
}

@Composable
private fun AutomationPreviewTile(
    state: BuilderState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    NothingCard(modifier = modifier) {
        NothingListRow(
            title = state.name.ifBlank { "Untitled" },
            subtitle = "${state.actions.size} actions · ${state.conditions.size} conditions — tap to set icon",
            onClick = onClick,
            leading = {
                val bgColor =
                    state.iconBackground
                        .takeIf { it.isNotBlank() }
                        ?.let { runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull() }
                val tintColor =
                    state.iconTint
                        .takeIf { it.isNotBlank() }
                        ?.let { runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull() }
                        ?: MaterialTheme.colorScheme.onSurface
                NothingIconCircle(size = 48f, backgroundColor = bgColor) {
                    if (state.icon.isNotBlank()) {
                        Icon(
                            imageVector = iconForName(state.icon),
                            contentDescription = null,
                            tint = tintColor,
                            modifier = Modifier.size(28.dp),
                        )
                    } else {
                        Text(
                            text =
                                state.name
                                    .firstOrNull()
                                    ?.uppercaseChar()
                                    ?.toString() ?: "?",
                            style = MaterialTheme.typography.titleMedium,
                            color = tintColor,
                            fontFamily = GeistSans,
                        )
                    }
                }
            },
        )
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
        is Condition.And -> "All of ${condition.all.size} conditions"
        is Condition.Or -> "Any of ${condition.any.size} conditions"
        is Condition.Not -> "Not"
    }

/** Friendly per-type description for the catalog — what the condition checks,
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
        is Condition.And -> "All conditions must hold"
        is Condition.Or -> "Any condition may hold"
        is Condition.Not -> "Condition must not hold"
    }

private fun saveSummary(
    resolution: com.tdvorak.nothingmodes.capabilities.CapabilityResolution,
    actions: List<Action>,
): String {
    if (resolution.canRun) return ""
    val badges = requirementBadges(resolution.missing)
    val needsShizuku = CapabilityIds.SHIZUKU_REQUIRED in resolution.missing
    val fallbackCount =
        if (needsShizuku) {
            actions.count { it::class in PANEL_FALLBACK_ACTIONS }
        } else {
            0
        }
    val summary = "Needs: " + badges.joinToString(", ")
    return if (fallbackCount > 0) "$summary · will open $fallbackCount system panel(s)" else summary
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
