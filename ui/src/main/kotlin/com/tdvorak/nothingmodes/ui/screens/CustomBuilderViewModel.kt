package com.tdvorak.nothingmodes.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tdvorak.nothingmodes.automation.widget.WidgetRefreshHelper
import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationDraft
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.AutomationStatus
import com.tdvorak.nothingmodes.engine.model.EngineJson
import com.tdvorak.nothingmodes.engine.model.AutomationType
import com.tdvorak.nothingmodes.engine.model.Condition
import com.tdvorak.nothingmodes.engine.model.CreatedBy
import com.tdvorak.nothingmodes.engine.model.NotifyRule
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.model.TriggerLimits
import com.tdvorak.nothingmodes.engine.model.allTriggers
import com.tdvorak.nothingmodes.engine.model.hasStateLifecycle
import com.tdvorak.nothingmodes.engine.model.requiredSchemaVersion
import com.tdvorak.nothingmodes.engine.runtime.AutomationDiagnostics
import com.tdvorak.nothingmodes.engine.runtime.AutomationStore
import com.tdvorak.nothingmodes.engine.runtime.Engine
import com.tdvorak.nothingmodes.engine.runtime.StateProvider
import com.tdvorak.nothingmodes.ui.util.copyPictureToStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject

data class BuilderState(
    val name: String = "",
    val type: AutomationType = AutomationType.ROUTINE,
    val trigger: Trigger = Trigger.Manual,
    val additionalTriggers: List<Trigger> = emptyList(),
    val actions: List<Action> = emptyList(),
    val endActions: List<Action> = emptyList(),
    val conditions: List<Condition> = emptyList(),
    val priority: Int = 5,
    val icon: String = "",
    val iconBackground: String = "",
    val iconTint: String = "",
    val pictureUri: String = "",
    val enabled: Boolean = true,
    val quickAction: Boolean = true,
    val cooldownMs: Long = 0,
    val notifyRules: List<NotifyRule> = emptyList(),
    /** How multiple conditions combine - engine maps to Condition.And / Condition.Or. */
    val conditionMode: ConditionMode = ConditionMode.ALL,
    /** The user picked Mode or Routine; until then [type] follows the trigger. */
    val typeChosen: Boolean = false,
    val tags: List<String> = emptyList(),
    val endTrigger: Trigger? = null,
)

enum class ConditionMode { ALL, ANY, NONE }

internal fun BuilderState.combinedCondition(): Condition? =
    when {
        conditions.isEmpty() -> null
        conditionMode == ConditionMode.NONE -> Condition.Not(Condition.Or(conditions))
        conditions.size == 1 -> conditions.single()
        conditionMode == ConditionMode.ANY -> Condition.Or(conditions)
        else -> Condition.And(conditions)
    }

/** Primary plus extra triggers, in builder order. */
val BuilderState.allTriggers: List<Trigger>
    get() = if (additionalTriggers.isEmpty()) listOf(trigger) else listOf(trigger) + additionalTriggers

/** Legacy fallback when no creation choice exists; the creation sheet normally picks explicitly. */
fun BuilderState.derivedType(): AutomationType =
    if (allTriggers.any { it.hasStateLifecycle } || endActions.isNotEmpty()) AutomationType.MODE else AutomationType.ROUTINE

/** The type that will be saved: the user's pick, or the derived default. */
fun BuilderState.effectiveType(): AutomationType = if (typeChosen) type else derivedType()

/** Serializable mirror of [BuilderState] persisted in pending_drafts.draftJson. */
@Serializable
private data class BuilderDraft(
    val name: String = "",
    val type: AutomationType = AutomationType.ROUTINE,
    val trigger: Trigger = Trigger.Manual,
    val additionalTriggers: List<Trigger> = emptyList(),
    val actions: List<Action> = emptyList(),
    val endActions: List<Action> = emptyList(),
    val conditions: List<Condition> = emptyList(),
    val priority: Int = 5,
    val icon: String = "",
    val iconBackground: String = "",
    val iconTint: String = "",
    val pictureUri: String = "",
    val enabled: Boolean = true,
    val quickAction: Boolean = true,
    val cooldownMs: Long = 0,
    val notifyRules: List<NotifyRule> = emptyList(),
    val conditionMode: ConditionMode = ConditionMode.ALL,
    val typeChosen: Boolean = false,
    val tags: List<String> = emptyList(),
    val endTrigger: Trigger? = null,
)

private fun BuilderState.toDraft() =
    BuilderDraft(
        name = name,
        type = type,
        trigger = trigger,
        additionalTriggers = additionalTriggers,
        actions = actions,
        endActions = endActions,
        conditions = conditions,
        priority = priority,
        icon = icon,
        iconBackground = iconBackground,
        iconTint = iconTint,
        pictureUri = pictureUri,
        enabled = enabled,
        quickAction = quickAction,
        cooldownMs = cooldownMs,
        notifyRules = notifyRules,
        conditionMode = conditionMode,
        typeChosen = typeChosen,
        tags = tags,
        endTrigger = endTrigger,
    )

private fun BuilderDraft.toState() =
    BuilderState(
        name = name,
        type = type,
        trigger = trigger,
        additionalTriggers = additionalTriggers,
        actions = actions,
        endActions = endActions,
        conditions = conditions,
        priority = priority,
        icon = icon,
        iconBackground = iconBackground,
        iconTint = iconTint,
        pictureUri = pictureUri,
        enabled = enabled,
        quickAction = quickAction,
        cooldownMs = cooldownMs,
        notifyRules = notifyRules,
        conditionMode = conditionMode,
        typeChosen = typeChosen,
        tags = tags,
        endTrigger = endTrigger,
    )

@HiltViewModel
class CustomBuilderViewModel
    @Inject
    constructor(
        @ApplicationContext private val context: android.content.Context,
        private val store: AutomationStore,
        private val draftDao: com.tdvorak.nothingmodes.data.dao.DraftDao,
        private val stateProvider: StateProvider,
        private val engine: Engine,
    ) : ViewModel() {
        private val _state = MutableStateFlow(BuilderState())
        val state: StateFlow<BuilderState> = _state.asStateFlow()

        private val undoHistory = ArrayDeque<BuilderState>()
        private val _canUndo = MutableStateFlow(false)
        val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

        private val _dryRunDiagnostics = MutableStateFlow<AutomationDiagnostics?>(null)
        val dryRunDiagnostics: StateFlow<AutomationDiagnostics?> = _dryRunDiagnostics.asStateFlow()

        private val _dryRunTriggerPass = MutableStateFlow<Boolean?>(null)
        val dryRunTriggerPass: StateFlow<Boolean?> = _dryRunTriggerPass.asStateFlow()

        private val _allAutomations = MutableStateFlow<List<Automation>>(emptyList())
        val allAutomations: StateFlow<List<Automation>> = _allAutomations.asStateFlow()

        private fun mutateState(next: BuilderState) {
            if (next == _state.value) return
            undoHistory.addLast(_state.value)
            if (undoHistory.size > 20) undoHistory.removeFirst()
            _canUndo.value = undoHistory.isNotEmpty()
            _state.value = next
        }

        fun undo() {
            if (undoHistory.isEmpty()) return
            _state.value = undoHistory.removeLast()
            _canUndo.value = undoHistory.isNotEmpty()
        }

        fun clearDryRun() {
            _dryRunDiagnostics.value = null
            _dryRunTriggerPass.value = null
        }

        fun runDryRun() {
            val s = _state.value
            val candidate =
                Automation(
                    id = AutomationId(_editingId.value ?: "dry-run"),
                    name = s.name.ifBlank { "Draft" },
                    type = s.effectiveType(),
                    createdBy = CreatedBy.USER,
                    status = AutomationStatus.ARMED,
                    trigger = s.trigger,
                    additionalTriggers = s.additionalTriggers,
                    actions = s.actions,
                    endActions = s.endActions,
                    conditions = s.combinedCondition(),
                    priority = s.priority,
                    tags = s.tags,
                    endTrigger = s.endTrigger,
                )
            viewModelScope.launch {
                runCatching {
                    val live = withContext(Dispatchers.IO) { stateProvider.read() }
                    val all = withContext(Dispatchers.IO) { store.all() }
                    _allAutomations.value = all
                    _dryRunDiagnostics.value = engine.evaluateDiagnostics(candidate, live, all)
                    _dryRunTriggerPass.value =
                        candidate.allTriggers.any {
                            circuitTriggerPass(
                                it,
                                CircuitScenario(timeMinutes = currentLocalMinutes()),
                                CircuitScenario(),
                            ) == true
                        }
                }
            }
        }

        private val _saved = MutableStateFlow(false)
        val saved: StateFlow<Boolean> = _saved.asStateFlow()

        private val _saveError = MutableStateFlow<String?>(null)
        val saveError: StateFlow<String?> = _saveError.asStateFlow()

        private val _editingId = MutableStateFlow<String?>(null)
        val editingId: StateFlow<String?> = _editingId.asStateFlow()

        /** Snapshot taken when an existing automation was loaded - dirty check. */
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
                ?.let {
                    undoHistory.clear()
                    _canUndo.value = false
                    _state.value = it
                }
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

        fun loadAllAutomations() {
            viewModelScope.launch {
                _allAutomations.value = runCatching { store.all() }.getOrDefault(emptyList())
            }
        }

        fun clearSaved() {
            _saved.value = false
        }

        fun loadForEdit(automationId: String) {
            // Load once - returning from a child screen (trigger config,
            // catalogs) recomposes this screen and re-fires the effect; a
            // reload would clobber unsaved edits, e.g. a just-picked time range.
            if (_editingId.value == automationId) return
            viewModelScope.launch {
                val automation = store.get(AutomationId(automationId)) ?: return@launch
                _editingId.value = automationId
                undoHistory.clear()
                _canUndo.value = false
                val condition = automation.conditions
                val negatedOptions = (condition as? Condition.Not)?.cond as? Condition.Or
                _state.value =
                    BuilderState(
                        name = automation.name,
                        type = automation.type,
                        trigger = automation.trigger,
                        additionalTriggers = automation.additionalTriggers,
                        actions = automation.actions,
                        endActions = automation.endActions,
                        conditions = when {
                            negatedOptions != null -> negatedOptions.any
                            condition is Condition.Or -> condition.any
                            else -> flattenConditions(condition)
                        },
                        conditionMode = when {
                            negatedOptions != null -> ConditionMode.NONE
                            condition is Condition.Or -> ConditionMode.ANY
                            else -> ConditionMode.ALL
                        },
                        priority = automation.priority,
                        icon = automation.icon,
                        iconBackground = automation.iconBackground,
                        iconTint = automation.iconTint,
                        pictureUri = automation.pictureUri,
                        enabled = automation.enabled,
                        quickAction = automation.quickAction,
                        cooldownMs = automation.cooldownMs,
                        notifyRules = automation.notifyRules,
                        tags = automation.tags,
                        endTrigger = automation.endTrigger,
                    ).copy(typeChosen = true)
                _originalState.value = _state.value
                _allAutomations.value = store.all()
            }
        }

        fun updateTags(tags: List<String>) {
            mutateState(_state.value.copy(tags = tags.map { it.trim() }.filter { it.isNotEmpty() }.distinct()))
        }

        fun updateEndTrigger(trigger: Trigger?) {
            mutateState(_state.value.copy(endTrigger = trigger))
        }

        fun updateName(name: String) {
            mutateState(_state.value.copy(name = name))
        }

        private var appliedDraftJson: String? = null

        fun applyDraftJson(json: String) {
            if (appliedDraftJson == json) return
            val draft =
                runCatching { EngineJson.json.decodeFromString(AutomationDraft.serializer(), json) }.getOrNull()
                    ?: return
            appliedDraftJson = json
            applyDraft(draft)
        }

        fun applyDraft(draft: AutomationDraft) {
            undoHistory.clear()
            _canUndo.value = false
            val condition = draft.conditions
            val conditionMode =
                when {
                    condition is Condition.Not -> ConditionMode.NONE
                    condition is Condition.Or -> ConditionMode.ANY
                    else -> ConditionMode.ALL
                }
            _state.value =
                BuilderState(
                    name = draft.name,
                    type = draft.type,
                    trigger = draft.trigger,
                    additionalTriggers = draft.additionalTriggers,
                    actions = draft.actions,
                    conditions = flattenConditions(condition),
                    conditionMode = conditionMode,
                    cooldownMs = draft.cooldownMs,
                    notifyRules = draft.notifyRules,
                    typeChosen = true,
                )
        }

        fun updateTrigger(trigger: Trigger) {
            mutateState(_state.value.copy(trigger = trigger))
        }

        fun addTrigger(trigger: Trigger) {
            val current = _state.value
            if (current.allTriggers.size >= TriggerLimits.MAX_TOTAL) return
            mutateState(current.copy(additionalTriggers = current.additionalTriggers + trigger))
        }

        fun updateAdditionalTrigger(
            index: Int,
            trigger: Trigger,
        ) {
            val current = _state.value
            if (index !in current.additionalTriggers.indices) return
            mutateState(
                current.copy(
                    additionalTriggers =
                        current.additionalTriggers.toMutableList().also { it[index] = trigger },
                ),
            )
        }

        fun removeAdditionalTrigger(index: Int) {
            val current = _state.value
            if (index !in current.additionalTriggers.indices) return
            mutateState(
                current.copy(
                    additionalTriggers = current.additionalTriggers.filterIndexed { i, _ -> i != index },
                ),
            )
        }

        fun updatePriority(priority: Int) {
            mutateState(_state.value.copy(priority = priority))
        }

        fun updateConditionMode(mode: ConditionMode) {
            mutateState(_state.value.copy(conditionMode = mode))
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

        fun updateCooldownMs(ms: Long) {
            _state.value = _state.value.copy(cooldownMs = ms.coerceIn(0, 86_400_000L))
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

        fun updateType(type: AutomationType) {
            _state.value = _state.value.copy(type = type, typeChosen = true)
        }

        fun useAutoType() {
            val s = _state.value
            val next = s.copy(type = s.derivedType(), typeChosen = false)
            mutateState(next)
        }

        /**
         * Smart split: save the current steps as a reusable Routine and
         * replace them in this automation with one Run routine step. The
         * caller's state stays dirty so Save still persists the wrapper link.
         */
        fun splitActionsIntoRoutine(onDone: (String) -> Unit) {
            val s = _state.value
            val routineActions = s.actions
            if (routineActions.size < 2) return
            viewModelScope.launch {
                runCatching {
                    val routineId = AutomationId("auto-routine-${System.currentTimeMillis()}")
                    val routineName = "${s.name.ifBlank { "Untitled" }} steps"
                    val routine =
                        Automation(
                            id = routineId,
                            name = routineName,
                            type = AutomationType.ROUTINE,
                            createdBy = CreatedBy.USER,
                            status = AutomationStatus.ARMED,
                            trigger = Trigger.Manual,
                            actions = routineActions,
                            enabled = true,
                            quickAction = true,
                            priority = s.priority,
                            tags = s.tags,
                            schemaVersion = requiredSchemaVersion(routineActions, emptyList(), s.tags, null),
                        )
                    store.save(routine)
                    _allAutomations.value = _allAutomations.value.filterNot { it.id == routineId } + routine
                    WidgetRefreshHelper.refresh(context)
                    mutateState(s.copy(actions = listOf(Action.RunMode(routineId.value))))
                    onDone("Routine \"$routineName\" saved — save this automation to link it")
                }.onFailure { _saveError.value = it.message ?: "Could not split into a routine" }
            }
        }

        /** Apply the creation sheet's Mode/Routine choice once to a pristine new builder. */
        fun applyInitialType(type: AutomationType) {
            if (_editingId.value != null) return
            if (_state.value == BuilderState()) {
                _state.value = BuilderState(type = type, typeChosen = true)
            }
        }

        fun updatePictureUri(uri: String) {
            _state.value = _state.value.copy(pictureUri = uri)
        }

        /**
         * Copies a picked picture into app storage (#77) so deleting it from
         * the gallery never breaks the mode. ImageDecoder applies the photo's
         * EXIF rotation and downsamples to [PICTURE_MAX_DIM]. Falls back to
         * the picked URI if the copy fails.
         */
        fun importPicture(source: android.net.Uri) {
            viewModelScope.launch {
                val stored =
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        copyPictureToStorage(context.contentResolver, context.filesDir, source, PICTURE_MAX_DIM)
                    }
                updatePictureUri(stored ?: source.toString())
            }
        }

        fun addAction(action: Action) {
            // Identical duplicates are usually noise - except the Glyph light
            // on/off, which users deliberately stack to blink or sequence.
            val repeatable = action is Action.SetGlyph || action is Action.SetGlyphMatrix
            if (!repeatable && action in _state.value.actions) return
            _state.value = _state.value.copy(actions = _state.value.actions + action)
        }

        fun duplicateAction(index: Int) {
            val current = _state.value
            val action = current.actions.getOrNull(index) ?: return
            _state.value = current.copy(actions = current.actions.toMutableList().apply { add(index + 1, action) })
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
            val children =
                when (val action = actions[index]) {
                    is Action.Group -> action.actions
                    is Action.Conditional ->
                        (action.action as? Action.Group)
                            ?.actions
                            ?.map { child -> Action.Conditional(action.condition, child) }
                    else -> null
                } ?: return
            actions.removeAt(index)
            actions.addAll(index, children)
            _state.value = _state.value.copy(actions = actions)
        }

        fun toggleGroupCollapsed(index: Int) {
            val actions = _state.value.actions.toMutableList()
            if (index < 0 || index >= actions.size) return
            actions[index] =
                when (val action = actions[index]) {
                    is Action.Group -> action.copy(collapsed = !action.collapsed)
                    is Action.Conditional ->
                        (action.action as? Action.Group)
                            ?.let { group -> action.copy(action = group.copy(collapsed = !group.collapsed)) }
                            ?: return
                    else -> return
                }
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
                val conditions = s.combinedCondition()
                val existing = if (existingId != null) store.get(id) else null
                val automation =
                    Automation(
                        id = id,
                        name = s.name.ifBlank { "Untitled" },
                        type = s.effectiveType(),
                        createdBy = existing?.createdBy ?: CreatedBy.USER,
                        status = existing?.status ?: AutomationStatus.ARMED,
                        trigger = s.trigger,
                        additionalTriggers = s.additionalTriggers,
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
                        pictureUri = s.pictureUri,
                        pausedUntilMillis = existing?.pausedUntilMillis,
                        tags = s.tags,
                        endTrigger = s.endTrigger,
                        schemaVersion = requiredSchemaVersion(s.actions, s.endActions, s.tags, s.endTrigger, s.trigger, s.additionalTriggers),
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
                val conditions = s.combinedCondition()
                val automation =
                    Automation(
                        id = id,
                        name = "${s.name.ifBlank { "Untitled" }} (copy)",
                        type = s.effectiveType(),
                        createdBy = CreatedBy.USER,
                        status = AutomationStatus.ARMED,
                        trigger = s.trigger,
                        additionalTriggers = s.additionalTriggers,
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
                        pictureUri = s.pictureUri,
                        tags = s.tags,
                        endTrigger = s.endTrigger,
                        schemaVersion = requiredSchemaVersion(s.actions, s.endActions, s.tags, s.endTrigger, s.trigger, s.additionalTriggers),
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

private const val PICTURE_MAX_DIM = 1440
