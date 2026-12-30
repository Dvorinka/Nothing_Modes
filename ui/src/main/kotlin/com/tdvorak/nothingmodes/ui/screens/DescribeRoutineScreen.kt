package com.tdvorak.nothingmodes.ui.screens

import android.content.Context
import android.media.AudioManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tdvorak.nothingmodes.automation.widget.WidgetRefreshHelper
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationDraft
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.AutomationStatus
import com.tdvorak.nothingmodes.engine.model.AutomationType
import com.tdvorak.nothingmodes.engine.model.CreatedBy
import com.tdvorak.nothingmodes.engine.model.EngineJson
import com.tdvorak.nothingmodes.engine.model.VolumeStream
import com.tdvorak.nothingmodes.engine.model.requiredSchemaVersion
import com.tdvorak.nothingmodes.engine.runtime.AutomationStore
import com.tdvorak.nothingmodes.engine.runtime.NaturalLanguageParseResult
import com.tdvorak.nothingmodes.engine.runtime.NaturalLanguageRoutineParser
import com.tdvorak.nothingmodes.strings.R as StringsR
import com.tdvorak.nothingmodes.ui.theme.NothingCardLarge
import com.tdvorak.nothingmodes.ui.theme.NothingColors
import com.tdvorak.nothingmodes.ui.theme.NothingFilterChip
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingGhostButton
import com.tdvorak.nothingmodes.ui.theme.NothingInput
import com.tdvorak.nothingmodes.ui.theme.NothingPillButton
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing
import com.tdvorak.nothingmodes.ui.theme.NothingTopBar
import com.tdvorak.nothingmodes.ui.util.rememberUnits
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import java.time.ZoneId
import javax.inject.Inject

@HiltViewModel
class DescribeRoutineViewModel
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val store: AutomationStore,
    ) : ViewModel() {
        private val _draft = MutableStateFlow<AutomationDraft?>(null)
        val draft: StateFlow<AutomationDraft?> = _draft.asStateFlow()

        private val _warnings = MutableStateFlow<List<String>>(emptyList())
        val warnings: StateFlow<List<String>> = _warnings.asStateFlow()

        private val _error = MutableStateFlow<String?>(null)
        val error: StateFlow<String?> = _error.asStateFlow()

        private val _saved = MutableStateFlow(false)
        val saved: StateFlow<Boolean> = _saved.asStateFlow()

        fun build(text: String) {
            val audio = context.getSystemService(AudioManager::class.java)
            fun maxFor(stream: VolumeStream): Int {
                val androidStream =
                    when (stream) {
                        VolumeStream.MEDIA -> AudioManager.STREAM_MUSIC
                        VolumeStream.RING -> AudioManager.STREAM_RING
                        VolumeStream.ALARM -> AudioManager.STREAM_ALARM
                        VolumeStream.NOTIFICATION -> AudioManager.STREAM_NOTIFICATION
                    }
                return audio?.getStreamMaxVolume(androidStream)?.takeIf { it > 0 } ?: 100
            }
            when (val result = NaturalLanguageRoutineParser.parse(text, ZoneId.systemDefault(), ::maxFor)) {
                is NaturalLanguageParseResult.Success -> {
                    _draft.value = result.result.draft
                    _warnings.value = result.result.warnings
                    _error.value = null
                }
                is NaturalLanguageParseResult.Failure -> {
                    _draft.value = null
                    _warnings.value = emptyList()
                    _error.value = result.reason
                }
            }
        }

        fun updateDraft(updated: AutomationDraft) {
            _draft.value = updated
            _error.value = null
        }

        fun reset() {
            _draft.value = null
            _warnings.value = emptyList()
            _error.value = null
            _saved.value = false
        }

        fun draftJson(): String? =
            _draft.value?.let { EngineJson.json.encodeToString(AutomationDraft.serializer(), it) }

        fun save(onSaved: (String) -> Unit) {
            val current = _draft.value ?: return
            viewModelScope.launch {
                val name = current.name.ifBlank { "Described routine" }
                val automation =
                    Automation(
                        id = AutomationId("auto-${System.currentTimeMillis()}"),
                        name = name,
                        type = current.type,
                        createdBy = CreatedBy.USER,
                        status = AutomationStatus.ARMED,
                        trigger = current.trigger,
                        additionalTriggers = current.additionalTriggers,
                        actions = current.actions,
                        endActions = emptyList(),
                        conditions = current.conditions,
                        notifyRules = current.notifyRules,
                        cooldownMs = current.cooldownMs,
                        schemaVersion =
                            requiredSchemaVersion(
                                actions = current.actions,
                                endActions = emptyList(),
                                tags = emptyList(),
                                endTrigger = null,
                                trigger = current.trigger,
                                additionalTriggers = current.additionalTriggers,
                            ),
                    )
                runCatching {
                    store.save(automation)
                    WidgetRefreshHelper.refresh(context)
                    _saved.value = true
                    onSaved(name)
                }.onFailure { _error.value = it.message ?: "Save failed" }
            }
        }
    }

@Composable
fun DescribeRoutineScreen(
    onBack: () -> Unit,
    onSaved: (message: String) -> Unit,
    onEditInBuilder: (draftJson: String) -> Unit,
    viewModel: DescribeRoutineViewModel = hiltViewModel(),
) {
    val draft by viewModel.draft.collectAsState()
    val warnings by viewModel.warnings.collectAsState()
    val error by viewModel.error.collectAsState()
    val context = LocalContext.current
    val resources = LocalResources.current
    val units = rememberUnits()
    val appLabel = rememberAppLabelResolver()
    var input by rememberSaveable { mutableStateOf("") }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            NothingTopBar(
                title = stringResource(StringsR.string.describe_title),
                showLeadingDot = true,
                onBack = onBack,
            )
        },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(NothingSpacing.md),
            verticalArrangement = Arrangement.spacedBy(NothingSpacing.md),
        ) {
            Text(
                text = stringResource(StringsR.string.describe_help),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            NothingInput(
                value = input,
                onValueChange = { input = it },
                label = stringResource(StringsR.string.describe_input_label),
                placeholder = stringResource(StringsR.string.describe_example),
                singleLine = false,
            )
            NothingPillButton(
                text = stringResource(StringsR.string.describe_build),
                enabled = input.isNotBlank(),
                onClick = { viewModel.build(input) },
                modifier = Modifier.fillMaxWidth(),
            )
            error?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = NothingColors.accent,
                    fontFamily = NothingFonts.mono(),
                )
            }
            draft?.let { current ->
                if (warnings.isNotEmpty()) {
                    Text(
                        text = stringResource(StringsR.string.describe_warnings),
                        style = MaterialTheme.typography.labelMedium,
                        color = NothingColors.warning,
                    )
                    warnings.forEach { warning ->
                        Text(
                            text = "- $warning",
                            style = MaterialTheme.typography.bodySmall,
                            color = NothingColors.warning,
                        )
                    }
                }
                NothingCardLarge {
                    Column(verticalArrangement = Arrangement.spacedBy(NothingSpacing.sm)) {
                        Text(
                            text = stringResource(StringsR.string.describe_review),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        NothingInput(
                            value = current.name,
                            onValueChange = { viewModel.updateDraft(current.copy(name = it)) },
                            label = stringResource(StringsR.string.describe_name),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(NothingSpacing.xs)) {
                            NothingFilterChip(
                                text = stringResource(StringsR.string.describe_mode),
                                selected = current.type == AutomationType.MODE,
                                onCard = true,
                                compact = true,
                                onClick = { viewModel.updateDraft(current.copy(type = AutomationType.MODE)) },
                            )
                            NothingFilterChip(
                                text = stringResource(StringsR.string.describe_routine),
                                selected = current.type == AutomationType.ROUTINE,
                                onCard = true,
                                compact = true,
                                onClick = { viewModel.updateDraft(current.copy(type = AutomationType.ROUTINE)) },
                            )
                        }
                        ReviewSection(
                            label = stringResource(StringsR.string.describe_when),
                            lines = listOf(localizedTriggerDescription(context, current.trigger, units, appLabel)),
                        )
                        current.conditions?.let { condition ->
                            ReviewSection(
                                label = stringResource(StringsR.string.describe_only_if),
                                lines = listOf(localizedConditionDescription(context, condition, units)),
                            )
                        }
                        ReviewSection(
                            label = stringResource(StringsR.string.describe_then),
                            lines = current.actions.map { localizedActionDescriptionWithGate(context, it, units) },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(NothingSpacing.xs))
                NothingPillButton(
                    text = stringResource(StringsR.string.describe_save),
                    enabled = current.actions.isNotEmpty(),
                    onClick = {
                        viewModel.save { name ->
                            onSaved(resources.getString(StringsR.string.builder_saved, name))
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                NothingGhostButton(
                    text = stringResource(StringsR.string.describe_edit_builder),
                    onClick = { viewModel.draftJson()?.let(onEditInBuilder) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun ReviewSection(
    label: String,
    lines: List<String>,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = NothingFonts.mono(),
        )
        lines.forEach { line ->
            Text(
                text = line,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}
