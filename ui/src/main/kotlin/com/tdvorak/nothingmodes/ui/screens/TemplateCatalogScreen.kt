package com.tdvorak.nothingmodes.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.tdvorak.nothingmodes.capabilities.CapabilitiesCache
import com.tdvorak.nothingmodes.capabilities.CapabilityResolver
import com.tdvorak.nothingmodes.capabilities.DeviceCapabilities
import com.tdvorak.nothingmodes.capabilities.controllers.UltraDimController
import com.tdvorak.nothingmodes.strings.R as StringsR
import com.tdvorak.nothingmodes.data.community.CommunityApi
import com.tdvorak.nothingmodes.engine.canonicalJson
import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.AutomationStatus
import com.tdvorak.nothingmodes.engine.model.CapabilityIds
import com.tdvorak.nothingmodes.engine.model.CapabilityLabels
import com.tdvorak.nothingmodes.engine.model.CapabilityRequirements
import com.tdvorak.nothingmodes.engine.model.EngineJson
import com.tdvorak.nothingmodes.engine.model.TemplateSummary
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.model.allTriggers
import com.tdvorak.nothingmodes.engine.model.ungatedSelf
import com.tdvorak.nothingmodes.engine.model.isUsbDeskMode
import com.tdvorak.nothingmodes.engine.runtime.AutomationStore
import com.tdvorak.nothingmodes.engine.runtime.ExportBundle
import com.tdvorak.nothingmodes.engine.runtime.ImportExportService
import com.tdvorak.nothingmodes.engine.runtime.ImportResult
import com.tdvorak.nothingmodes.ui.prefs.CreatorPreferences
import com.tdvorak.nothingmodes.ui.theme.NothingCard
import com.tdvorak.nothingmodes.ui.theme.NothingColors
import com.tdvorak.nothingmodes.ui.theme.NothingDragHandle
import com.tdvorak.nothingmodes.ui.theme.NothingEmptyState
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingIconCircle
import com.tdvorak.nothingmodes.ui.theme.NothingLabel
import com.tdvorak.nothingmodes.ui.theme.NothingListRow
import com.tdvorak.nothingmodes.ui.theme.NothingPrimaryButton
import com.tdvorak.nothingmodes.ui.theme.NothingSecondaryButton
import com.tdvorak.nothingmodes.ui.theme.NothingShapes
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing
import com.tdvorak.nothingmodes.ui.theme.NothingTag
import com.tdvorak.nothingmodes.ui.theme.NothingTopBar
import com.tdvorak.nothingmodes.ui.util.defaultTimeZone
import com.tdvorak.nothingmodes.ui.util.isHardwareBlocked
import com.tdvorak.nothingmodes.ui.util.rememberUnits
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.jsonPrimitive
import javax.inject.Inject

/** A template whose bundle was fetched and inspected, awaiting user confirmation. */
data class PendingTemplateInstall(
    val summary: TemplateSummary,
    val automations: List<Automation>,
    /** Human-readable requirements the device cannot satisfy. */
    val warnings: List<String>,
    /** Human-readable requirements the device can satisfy. */
    val satisfied: List<String>,
    val errors: List<String>,
    /** Automation id → private fields scrubbed from the shared template that
     *  must be configured before the automation works. */
    val setupRequirements: Map<String, List<String>> = emptyMap(),
    /** Built-in starters keep deterministic ids so reinstalling skips rather than duplicates. */
    val preserveIds: Boolean = false,
    val usbDeskOptions: Map<UsbDeskDisplayPreset, UsbDeskOption> = emptyMap(),
)

data class UsbDeskOption(
    val available: Boolean,
    val missing: List<String>,
    val warnings: List<String>,
    val satisfied: List<String>,
)

data class InstalledTemplateResult(
    val result: ImportResult,
    val automations: List<Automation>,
    val requiresSetup: Boolean,
    val enabled: Boolean = false,
)

@HiltViewModel
class TemplateCatalogViewModel
    @Inject
    constructor(
        @ApplicationContext private val context: android.content.Context,
        private val store: AutomationStore,
    ) : ViewModel() {
        private val _userTemplates =
            MutableStateFlow<List<com.tdvorak.nothingmodes.engine.model.UserTemplate>>(emptyList())
        val userTemplates: StateFlow<List<com.tdvorak.nothingmodes.engine.model.UserTemplate>> =
            _userTemplates.asStateFlow()

        private val _loading = MutableStateFlow(true)
        val loading: StateFlow<Boolean> = _loading.asStateFlow()

        private val _error = MutableStateFlow<String?>(null)
        val error: StateFlow<String?> = _error.asStateFlow()

        private val _pending = MutableStateFlow<PendingTemplateInstall?>(null)
        val pending: StateFlow<PendingTemplateInstall?> = _pending.asStateFlow()

        private val _installing = MutableStateFlow(false)
        val installing: StateFlow<Boolean> = _installing.asStateFlow()

        private val _installed = MutableStateFlow<InstalledTemplateResult?>(null)
        val installed: StateFlow<InstalledTemplateResult?> = _installed.asStateFlow()

        /** Approved community items from the website library (type=template). */
        private val _library = MutableStateFlow<List<CommunityApi.LibraryItem>>(emptyList())
        val library: StateFlow<List<CommunityApi.LibraryItem>> = _library.asStateFlow()

        private val _sharing = MutableStateFlow(false)
        val sharing: StateFlow<Boolean> = _sharing.asStateFlow()

        private val _shareResult = MutableStateFlow<CommunityApi.SubmitResult?>(null)
        val shareResult: StateFlow<CommunityApi.SubmitResult?> = _shareResult.asStateFlow()

        /** User template currently staged for publishing. */
        private val _shareTarget =
            MutableStateFlow<com.tdvorak.nothingmodes.engine.model.UserTemplate?>(null)
        val shareTarget: StateFlow<com.tdvorak.nothingmodes.engine.model.UserTemplate?> =
            _shareTarget.asStateFlow()

        val creatorProfile = CreatorPreferences(context)

        val starters: List<StarterMode> = starterModes(defaultTimeZone(), context)

        private val importExportService =
            ImportExportService(
                store,
                appVersion =
                    runCatching {
                        context.packageManager.getPackageInfo(context.packageName, 0).versionName
                    }.getOrNull().orEmpty(),
            )

        init {
            refresh()
        }

        fun refresh() {
            viewModelScope.launch {
                _loading.value = true
                _error.value = null
                _userTemplates.value = loadUserTemplates()
                // Local and built-in templates render immediately; the network
                // library must not block them on slow or offline connections.
                _loading.value = false
                _library.value =
                    runCatching { CommunityApi.list(type = "template") }
                        .getOrElse {
                            _error.value = context.getString(StringsR.string.tpl_load_community_failed, it.message.orEmpty())
                            emptyList()
                        }
            }
        }

        /** Local templates saved from the detail screen ("Template" action). */
        private fun templateDir() = java.io.File(context.filesDir, "user_templates").apply { mkdirs() }

        private suspend fun loadUserTemplates() =
            withContext(Dispatchers.IO) {
                templateDir()
                    .listFiles { f -> f.extension == "json" }
                    ?.mapNotNull { f ->
                        runCatching {
                            EngineJson.json.decodeFromString(
                                com.tdvorak.nothingmodes.engine.model.UserTemplate
                                    .serializer(),
                                f.readText(),
                            )
                        }.getOrNull()
                    }?.sortedBy { it.name }
                    ?: emptyList()
            }

        fun stageShare(template: com.tdvorak.nothingmodes.engine.model.UserTemplate) {
            _shareResult.value = null
            _shareTarget.value = template
        }

        fun dismissShare() {
            _shareTarget.value = null
            _shareResult.value = null
        }

        /** Publish a user template to the community library (goes to admin review). */
        fun publish(
            title: String,
            description: String,
            handle: String,
            email: String,
            github: String,
        ) {
            val template = _shareTarget.value ?: return
            viewModelScope.launch {
                _sharing.value = true
                try {
                    // One canonical shared bundle: scrubbed fields, setup
                    // requirements, required capabilities, creator attribution
                    // and the single GPL-3.0 community license.
                    val payload =
                        com.tdvorak.nothingmodes.engine.model.EngineJson.json
                            .parseToJsonElement(
                                importExportService.encodeShared(template.automations, creatorProfile.get()),
                            )
                    _shareResult.value =
                        CommunityApi.submit(
                            type = "template",
                            title = title,
                            description = description,
                            handle = handle,
                            email = email,
                            github = github,
                            payload = payload,
                        )
                } catch (e: Exception) {
                    _shareResult.value = CommunityApi.SubmitResult.Failed(e.message ?: context.getString(StringsR.string.detail_submit_failed))
                }
                _sharing.value = false
            }
        }

        /** Fetch an approved library item and stage it through the same review sheet. */
        fun selectLibraryItem(item: CommunityApi.LibraryItem) {
            viewModelScope.launch {
                _error.value = null
                try {
                    val payload = CommunityApi.fetchItem(item.id)
                    val payloadText = payload.canonicalJson()
                    val preview = importExportService.preview(payloadText, item.contentHash)
                    val summary =
                        TemplateSummary(
                            id = "lib:${item.id}",
                            name = item.title,
                            description = item.description,
                            creator = item.handle,
                            file = "",
                        )
                    if (!preview.isSupported) {
                        _pending.value =
                            PendingTemplateInstall(summary, emptyList(), emptyList(), emptyList(), preview.errors)
                        return@launch
                    }
                    val caps = CapabilitiesCache.peek() ?: CapabilitiesCache.refresh(context)
                    val resolution = CapabilityResolver(caps, context).resolve(item.id, preview.requiredCapabilities)
                    _pending.value =
                        PendingTemplateInstall(
                            summary = summary,
                            automations = preview.automations,
                            warnings =
                                resolution.missing
                                    .mapNotNull { CapabilityLabels.describe(it).ifBlank { null } }
                                    .distinct(),
                            satisfied =
                                (preview.requiredCapabilities - resolution.missing)
                                    .mapNotNull { CapabilityLabels.describe(it).ifBlank { null } }
                                    .distinct(),
                            errors = emptyList(),
                            setupRequirements = preview.setupRequirements,
                        )
                } catch (e: Exception) {
                    _error.value = context.getString(StringsR.string.tpl_load_item_failed, e.message.orEmpty())
                }
            }
        }

        fun deleteUserTemplate(id: String) {
            java.io.File(templateDir(), "$id.json").delete()
            _userTemplates.value = _userTemplates.value.filterNot { it.id == id }
        }

        /** Stage a built-in starter through the same review sheet as shared templates. */
        fun selectStarter(starter: StarterMode) {
            viewModelScope.launch {
                val automation = starter.automation
                val required =
                    CapabilityRequirements.derive(
                        automation.trigger,
                        automation.actions,
                        automation.conditions,
                        automation.endActions,
                        automation.endTrigger,
                        automation.additionalTriggers,
                    )
                val caps =
                    if (automation.isUsbDeskMode) CapabilitiesCache.refresh(context)
                    else CapabilitiesCache.peek() ?: CapabilitiesCache.refresh(context)
                val resolver = CapabilityResolver(caps, context)
                val resolution = resolver.resolve(automation.id.value, required)
                val usbDeskOptions =
                    if (automation.isUsbDeskMode) {
                        UsbDeskDisplayPreset.entries.associateWith { preset ->
                            val requirements = CapabilityRequirements.derive(automation.trigger, preset.actions, null)
                            val presetResolution = resolver.resolve(automation.id.value, requirements)
                            // GitHub's accessibility host can dim without the overlay
                            // permission; the Play manifest strips that service.
                            val dimmerAvailable = preset == UsbDeskDisplayPreset.ULTRA_DIM && UltraDimController.canDim(context)
                            val missing = if (dimmerAvailable) emptySet() else presetResolution.missing
                            val satisfied = if (dimmerAvailable) requirements else presetResolution.satisfied
                            UsbDeskOption(
                                available = missing.isEmpty(),
                                missing = missing.map { capabilityName(context, it) }.distinct(),
                                warnings = missing.map { capabilityName(context, it) }.distinct(),
                                satisfied = satisfied.map { capabilityName(context, it) }.distinct(),
                            )
                        }
                    } else {
                        emptyMap()
                    }
                val selectedPreset =
                    if (automation.isUsbDeskMode) {
                        defaultUsbDeskPreset(usbDeskOptions.mapValues { it.value.available })
                    } else {
                        null
                    }
                val selectedAutomation =
                    selectedPreset?.let { automation.copy(actions = it.actions) } ?: automation
                val selectedOption = selectedPreset?.let { usbDeskOptions.getValue(it) }
                _pending.value =
                    PendingTemplateInstall(
                        summary =
                            TemplateSummary(
                                id = "starter:${automation.id.value}",
                                name = automation.name,
                                description = starter.subtitle,
                                file = "",
                                icon = automation.icon,
                            ),
                        automations = listOf(selectedAutomation),
                        warnings =
                            selectedOption?.warnings
                                ?: resolution.missing
                                    .map { capabilityName(context, it) }
                                    .distinct(),
                        satisfied =
                            selectedOption?.satisfied
                                ?: (required - resolution.missing)
                                    .map { capabilityName(context, it) }
                                    .distinct(),
                        errors = emptyList(),
                        preserveIds = true,
                        usbDeskOptions = usbDeskOptions,
                    )
            }
        }

        fun selectUsbDeskPreset(preset: UsbDeskDisplayPreset) {
            val pending = _pending.value ?: return
            val option = pending.usbDeskOptions[preset] ?: return
            if (!option.available) return
            _pending.value = pending.copy(
                automations = pending.automations.map { it.copy(actions = preset.actions) },
                warnings = option.warnings,
                satisfied = option.satisfied,
            )
        }

        /** Stage a locally saved template - same review sheet as remote ones. */
        fun selectUserTemplate(template: com.tdvorak.nothingmodes.engine.model.UserTemplate) {
            _pending.value =
                PendingTemplateInstall(
                    summary =
                        TemplateSummary(
                            id = "user:${template.id}",
                            name = template.name,
                            description = template.description,
                            file = "",
                        ),
                    automations = template.automations,
                    warnings = emptyList(),
                    satisfied = emptyList(),
                    errors = emptyList(),
                )
        }

        /** Install with local timezone; shared templates get fresh IDs while built-ins keep deterministic ids. */
        fun confirmInstall() {
            val pending = _pending.value ?: return
            viewModelScope.launch {
                _installing.value = true
                try {
                    val now = System.currentTimeMillis()
                    val tz = defaultTimeZone()
                    val localized =
                        pending.automations.mapIndexed { index, automation ->
                            if (pending.preserveIds) {
                                automation.copy(trigger = localizeTz(automation.trigger, tz), additionalTriggers = automation.additionalTriggers.map { localizeTz(it, tz) })
                            } else {
                                automation.copy(
                                    id = AutomationId("${automation.id.value}-$now-$index"),
                                    trigger = localizeTz(automation.trigger, tz),
                                    additionalTriggers = automation.additionalTriggers.map { localizeTz(it, tz) },
                                )
                            }
                        }
                    // Setup requirements were keyed by the original ids -
                    // remap onto the fresh localized ids.
                    val setupRequirements =
                        pending.automations
                            .mapIndexedNotNull { index, automation ->
                                pending.setupRequirements[automation.id.value]
                                    ?.let { localized[index].id.value to it }
                            }.toMap()
                    val bundle =
                        ExportBundle(
                            schemaVersion = 1,
                            exportedAt = now,
                            automations = localized,
                            appVersion = "template:${pending.summary.id}",
                            setupRequirements = setupRequirements,
                        )
                    val result =
                        importExportService.import(
                            EngineJson.json.encodeToString(bundle),
                        )
                    _installed.value =
                        InstalledTemplateResult(
                            result = result,
                            automations = localized,
                            requiresSetup = setupRequirements.values.any { it.isNotEmpty() },
                        )
                    _pending.value = null
                } catch (e: Exception) {
                    _error.value = context.getString(StringsR.string.tpl_install_failed, e.message.orEmpty())
                }
                _installing.value = false
            }
        }

        /** Enable a freshly installed no-setup template on explicit user confirmation. */
        fun enableInstalled() {
            val installed = _installed.value ?: return
            if (installed.enabled || installed.requiresSetup) return
            viewModelScope.launch {
                installed.automations.forEach { automation ->
                    store.save(automation.copy(enabled = true, status = AutomationStatus.ARMED))
                }
                _installed.value = installed.copy(enabled = true)
            }
        }

        fun dismissPending() {
            _pending.value = null
        }

        fun clearInstalled() {
            _installed.value = null
        }

        private fun localizeTz(
            trigger: Trigger,
            tz: String,
        ): Trigger =
            when (trigger) {
                is Trigger.Time -> trigger.copy(tz = tz)
                is Trigger.TimeWindow -> trigger.copy(tz = tz)
                else -> trigger
            }
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplateCatalogScreen(
    onBack: () -> Unit,
    onOpenAutomation: (String) -> Unit = {},
    viewModel: TemplateCatalogViewModel = hiltViewModel(),
) {
    val userTemplates by viewModel.userTemplates.collectAsState()
    val loading by viewModel.loading.collectAsState()
    val error by viewModel.error.collectAsState()
    val pending by viewModel.pending.collectAsState()
    val installing by viewModel.installing.collectAsState()
    val installed by viewModel.installed.collectAsState()
    val library by viewModel.library.collectAsState()
    val shareTarget by viewModel.shareTarget.collectAsState()
    val sharing by viewModel.sharing.collectAsState()
    val shareResult by viewModel.shareResult.collectAsState()
    var search by remember { mutableStateOf("") }
    var librarySort by remember { mutableStateOf("newest") }
    var selectedCaps by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showCreatorProfile by remember { mutableStateOf(false) }

    // Hardware the phone permanently lacks (Glyph on non-Nothing devices)
    // hides the row entirely - same rule as the action/trigger catalogs.
    val context = androidx.compose.ui.platform.LocalContext.current
    var deviceCaps by remember { mutableStateOf(CapabilitiesCache.peek() ?: DeviceCapabilities()) }
    androidx.compose.runtime.LaunchedEffect(Unit) { deviceCaps = CapabilitiesCache.refresh(context) }
    val supportedLibrary = remember(library, deviceCaps) {
        library.filterNot { isHardwareBlocked(it.capabilities, deviceCaps) }
    }
    val allCaps = remember(supportedLibrary) { supportedLibrary.flatMap { it.capabilities }.distinct().sorted() }

    val visibleUser =
        userTemplates.filter {
            search.isBlank() ||
                it.name.contains(search, true) ||
                it.description.contains(search, true)
        }
    val visibleStarters =
        viewModel.starters.filter {
            search.isBlank() ||
                it.automation.name.contains(search, true) ||
                it.subtitle.contains(search, true)
        }
    val visibleLibrary =
        supportedLibrary
            .filter {
                search.isBlank() ||
                    it.title.contains(search, true) ||
                    it.description.contains(search, true) ||
                    it.handle.contains(search, true)
            }.filter { selectedCaps.isEmpty() || it.capabilities.any { c -> selectedCaps.contains(c) } }
            .let { list ->
                when (librarySort) {
                    "download" -> list.sortedByDescending { it.downloads }
                    "alpha" -> list.sortedBy { it.title.lowercase() }
                    else -> list
                }
            }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            NothingTopBar(
                title = stringResource(StringsR.string.screen_templates),
                showLeadingDot = true,
                onBack = onBack,
            )
        },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding),
        ) {
            when {
                loading ->
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(StringsR.string.tpl_loading_upper),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = NothingFonts.mono(),
                        )
                    }
                error != null && library.isEmpty() && userTemplates.isEmpty() && visibleStarters.isEmpty() ->
                    NothingEmptyState(
                        title = stringResource(StringsR.string.tpl_unavailable_title),
                        description = error.orEmpty(),
                        action = {
                            NothingPrimaryButton(
                                text = stringResource(StringsR.string.action_retry),
                                onClick = { viewModel.refresh() },
                            )
                        },
                    )
                visibleUser.isEmpty() && visibleLibrary.isEmpty() && visibleStarters.isEmpty() ->
                    NothingEmptyState(
                        title = stringResource(StringsR.string.tpl_none_found_title),
                        description = stringResource(StringsR.string.tpl_none_found_body),
                    )
                else ->
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding =
                            PaddingValues(
                                horizontal = NothingSpacing.md,
                                vertical = NothingSpacing.lg,
                            ),
                        verticalArrangement = Arrangement.spacedBy(NothingSpacing.md),
                    ) {
                        item {
                            com.tdvorak.nothingmodes.ui.theme.NothingInput(
                                value = search,
                                onValueChange = { search = it },
                                label = stringResource(StringsR.string.action_search),
                                placeholder = stringResource(StringsR.string.tpl_find_placeholder),
                            )
                        }

                        if (error != null && library.isEmpty()) {
                            item {
                                NothingCard(modifier = Modifier.fillMaxWidth()) {
                                    NothingListRow(
                                        title = stringResource(StringsR.string.tpl_community_unavailable),
                                        subtitle = error.orEmpty(),
                                        subtitleMaxLines = 3,
                                    )
                                    Spacer(modifier = Modifier.height(NothingSpacing.sm))
                                    NothingSecondaryButton(
                                        text = stringResource(StringsR.string.action_retry),
                                        onClick = { viewModel.refresh() },
                                    )
                                }
                            }
                        }

                        if (visibleStarters.isNotEmpty()) {
                            item {
                                NothingLabel(text = stringResource(StringsR.string.tpl_start_here))
                            }
                            items(visibleStarters, key = { "starter:${it.automation.id.value}" }) { starter ->
                                NothingCard(modifier = Modifier.fillMaxWidth()) {
                                    NothingListRow(
                                        title = starter.automation.name,
                                        subtitle = starter.subtitle,
                                        subtitleMaxLines = 4,
                                        onClick = { viewModel.selectStarter(starter) },
                                    )
                                }
                            }
                        }

                        if (visibleUser.isNotEmpty()) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    NothingLabel(text = stringResource(StringsR.string.tpl_my_templates))
                                    Text(
                                        text = stringResource(StringsR.string.share_creator_section),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontFamily = NothingFonts.mono(),
                                        modifier =
                                            Modifier
                                                .clickable { showCreatorProfile = true }
                                                .padding(horizontal = 4.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            items(visibleUser, key = { "u:${it.id}" }) { template ->
                                NothingCard(modifier = Modifier.fillMaxWidth()) {
                                    NothingListRow(
                                        title = template.name,
                                        subtitle =
                                            template.description.ifBlank {
                                                val n = template.automations.size
                                                pluralStringResource(StringsR.plurals.tpl_n_modes, n, n)
                                            },
                                        subtitleMaxLines = 4,
                                        onClick = { viewModel.selectUserTemplate(template) },
                                        trailing = {
                                            Row {
                                                Text(
                                                    text = stringResource(StringsR.string.tpl_share_upper),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    fontFamily = NothingFonts.mono(),
                                                    modifier =
                                                        Modifier
                                                            .clickable {
                                                                viewModel.stageShare(template)
                                                            }.padding(NothingSpacing.sm),
                                                )
                                                Text(
                                                    text = stringResource(StringsR.string.tpl_delete_upper),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = NothingColors.accent,
                                                    fontFamily = NothingFonts.mono(),
                                                    modifier =
                                                        Modifier
                                                            .clickable {
                                                                viewModel.deleteUserTemplate(template.id)
                                                            }.padding(NothingSpacing.sm),
                                                )
                                            }
                                        },
                                    )
                                }
                            }
                        }

                        if (library.isNotEmpty()) {
                            item {
                                NothingLabel(text = stringResource(StringsR.string.tpl_community_library))
                            }
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(NothingSpacing.sm)) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                    ) {
                                        listOf(
                                            "newest" to stringResource(StringsR.string.tpl_sort_newest),
                                            "download" to stringResource(StringsR.string.tpl_sort_downloads),
                                            "alpha" to stringResource(StringsR.string.tpl_sort_alpha),
                                        ).forEach { (key, label) ->
                                            NothingTag(
                                                text = label,
                                                active = librarySort == key,
                                                onClick = { librarySort = key },
                                            )
                                        }
                                    }
                                    if (allCaps.isNotEmpty()) {
                                        NothingLabel(text = stringResource(StringsR.string.tpl_filter_by_device))
                                        // Scrollable - the row clips to "a…" otherwise.
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                                            modifier =
                                                Modifier
                                                    .fillMaxWidth()
                                                    .horizontalScroll(rememberScrollState()),
                                        ) {
                                            allCaps.forEach { cap ->
                                                NothingTag(
                                                    text = friendlyCapabilityName(context, cap),
                                                    active = selectedCaps.contains(cap),
                                                    onClick = {
                                                        selectedCaps =
                                                            if (selectedCaps.contains(cap)) {
                                                                selectedCaps - cap
                                                            } else {
                                                                selectedCaps + cap
                                                            }
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            items(visibleLibrary, key = { "lib:${it.id}" }) { item ->
                                LibraryRow(
                                    item = item,
                                    onClick = { viewModel.selectLibraryItem(item) },
                                )
                            }
                        }
                    }
            }
        }
    }

    pending?.let { install ->
        ModalBottomSheet(
            onDismissRequest = { viewModel.dismissPending() },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = NothingShapes.sheet,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 0.dp,
            dragHandle = { NothingDragHandle() },
        ) {
            TemplateInstallSheet(
                install = install,
                installing = installing,
                onConfirm = { viewModel.confirmInstall() },
                onSelectUsbDeskPreset = viewModel::selectUsbDeskPreset,
            )
        }
    }

    shareTarget?.let { template ->
        ModalBottomSheet(
            onDismissRequest = { viewModel.dismissShare() },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = NothingShapes.sheet,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 0.dp,
            dragHandle = { NothingDragHandle() },
        ) {
            ShareSheet(
                initialTitle = template.name,
                initialDescription = template.description,
                profile = viewModel.creatorProfile.get(),
                sharing = sharing,
                result = shareResult,
                onPublish = { t, d, h, e, g -> viewModel.publish(t, d, h, e, g) },
                onDismiss = { viewModel.dismissShare() },
                scrubbedFields =
                    remember(template) {
                        template.automations
                            .flatMap {
                                com.tdvorak.nothingmodes.engine.runtime.PrivacyScrubber.scrub(it).second
                            }.distinct()
                    },
            )
        }
    }

    if (showCreatorProfile) {
        ModalBottomSheet(
            onDismissRequest = { showCreatorProfile = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = NothingShapes.sheet,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 0.dp,
            dragHandle = { NothingDragHandle() },
        ) {
            CreatorProfileSheet(
                initialProfile = viewModel.creatorProfile.get(),
                onDismiss = { showCreatorProfile = false },
            )
        }
    }

    installed?.let { installedResult ->
        val result = installedResult.result
        ModalBottomSheet(
            onDismissRequest = { viewModel.clearInstalled() },
            shape = NothingShapes.sheet,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 0.dp,
            dragHandle = { NothingDragHandle() },
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(NothingSpacing.lg)
                        .navigationBarsPadding(),
            ) {
                NothingLabel(text = stringResource(StringsR.string.tpl_install_complete))
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                Text(
                    text =
                        when {
                            installedResult.enabled ->
                                pluralStringResource(StringsR.plurals.tpl_imported_enabled, result.imported, result.imported)
                            installedResult.requiresSetup ->
                                pluralStringResource(StringsR.plurals.tpl_imported_setup, result.imported, result.imported)
                            else ->
                                pluralStringResource(StringsR.plurals.tpl_imported_disabled, result.imported, result.imported)
                        },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (result.errors.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(NothingSpacing.sm))
                    result.errors.forEach { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.labelSmall,
                            color = NothingColors.accent,
                            fontFamily = NothingFonts.mono(),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(NothingSpacing.lg))
                if (!installedResult.requiresSetup && result.errors.isEmpty()) {
                    NothingSecondaryButton(
                        text = stringResource(if (installedResult.enabled) StringsR.string.state_enabled else StringsR.string.tpl_enable_now),
                        onClick = { viewModel.enableInstalled() },
                        enabled = !installedResult.enabled,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(NothingSpacing.sm))
                }
                if (installedResult.requiresSetup && installedResult.automations.isNotEmpty()) {
                    NothingPrimaryButton(
                        text = stringResource(StringsR.string.tpl_open_editor),
                        onClick = {
                            val id = installedResult.automations.first().id.value
                            viewModel.clearInstalled()
                            onOpenAutomation(id)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(NothingSpacing.sm))
                }
                NothingPrimaryButton(
                    text = stringResource(StringsR.string.action_done),
                    onClick = { viewModel.clearInstalled() },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun LibraryRow(
    item: CommunityApi.LibraryItem,
    onClick: () -> Unit,
) {
    NothingCard(modifier = Modifier.fillMaxWidth()) {
        val iconName =
            item.preview
                ?.get("icon")
                ?.jsonPrimitive
                ?.content ?: "star"
        val bgHex =
            item.preview
                ?.get("iconBackground")
                ?.jsonPrimitive
                ?.content
        val fallback = MaterialTheme.colorScheme.surfaceVariant
        val bgColor =
            remember(bgHex, fallback) {
                runCatching { Color(android.graphics.Color.parseColor(bgHex)) }.getOrNull()
                    ?: fallback
            }
        val icon = iconForName(iconName)
        NothingListRow(
            title = item.title,
            subtitle = item.description.ifBlank { item.summary },
            subtitleMaxLines = 4,
            onClick = onClick,
            leading = {
                Box(
                    modifier =
                        Modifier
                            .size(48.dp)
                            .clip(NothingShapes.iconChip)
                            .background(bgColor),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            },
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(StringsR.string.tpl_by_handle, item.handle),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = NothingFonts.mono(),
            )
            // Scrollable - long summaries ("1 automation, 1 action, no setup")
            // were truncated to a single clipped tag otherwise.
            Row(
                horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
            ) {
                if (item.summary.isNotBlank()) {
                    NothingTag(text = item.summary, active = false)
                }
                if (CapabilityIds.SHIZUKU_REQUIRED in item.capabilities) {
                    NothingTag(text = "Shizuku", active = false)
                }
            }
        }
    }
}

@Composable
private fun TemplateInstallSheet(
    install: PendingTemplateInstall,
    installing: Boolean,
    onConfirm: () -> Unit,
    onSelectUsbDeskPreset: (UsbDeskDisplayPreset) -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(NothingSpacing.lg)
                .navigationBarsPadding(),
    ) {
        val context = androidx.compose.ui.platform.LocalContext.current
        val appLabel = rememberAppLabelResolver()
        val units = rememberUnits()
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NothingSpacing.md),
        ) {
            NothingIconCircle {
                Icon(
                    imageVector = if (install.summary.icon.isNotBlank()) iconForName(install.summary.icon) else iconForEmoji(install.summary.emoji),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
            Column {
                Text(
                    text = install.summary.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (install.summary.creator.isNotBlank()) {
                    Text(
                        text = stringResource(StringsR.string.tpl_by_creator, install.summary.creator),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = NothingFonts.mono(),
                    )
                }
            }
        }

        if (install.summary.description.isNotBlank()) {
            Spacer(modifier = Modifier.height(NothingSpacing.md))
            Text(
                text = install.summary.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (install.usbDeskOptions.isNotEmpty()) {
            Spacer(modifier = Modifier.height(NothingSpacing.md))
            install.usbDeskOptions.forEach { (preset, option) ->
                val selected = install.automations.single().actions == preset.actions
                val enabled = !installing && option.available
                Row(
                    modifier = Modifier.fillMaxWidth().selectable(
                        selected = selected,
                        enabled = enabled,
                        role = Role.RadioButton,
                        onClick = { onSelectUsbDeskPreset(preset) },
                    ).padding(vertical = NothingSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                ) {
                    RadioButton(selected = selected, onClick = null, enabled = enabled)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(stringResource(preset.label))
                        Text(
                            stringResource(preset.hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (option.missing.isNotEmpty()) {
                            Text(
                                stringResource(StringsR.string.tpl_requires_item, option.missing.joinToString(", ")),
                                style = MaterialTheme.typography.bodySmall,
                                color = NothingColors.accent,
                            )
                        }
                    }
                }
            }
        }

        if (install.automations.isNotEmpty()) {
            Spacer(modifier = Modifier.height(NothingSpacing.md))
            NothingLabel(text = stringResource(StringsR.string.tpl_includes))
            install.automations.forEach { automation ->
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                Text(
                    text = automation.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontFamily = NothingFonts.mono(),
                )
                Text(
                    text = stringResource(StringsR.string.tpl_trigger_line, localizedAutomationTriggerDescription(context, automation, units, appLabel)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                )
                automation.actions.forEach { action ->
                    val structuralAction = action.ungatedSelf()
                    if (structuralAction is com.tdvorak.nothingmodes.engine.model.Action.Group) {
                        // List the group's children so users see what it does.
                        structuralAction.actions.forEach { child ->
                            val displayChild =
                                if (action is Action.Conditional) Action.Conditional(action.condition, child) else child
                            Text(
                                text = "  > ${localizedActionDescriptionWithGate(context, displayChild, units)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontFamily = NothingFonts.mono(),
                            )
                        }
                    } else {
                        Text(
                            text = "  > ${localizedActionDescriptionWithGate(context, action, units)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = NothingFonts.mono(),
                        )
                    }
                }
            }
        }

        if (install.errors.isNotEmpty()) {
            Spacer(modifier = Modifier.height(NothingSpacing.md))
            NothingLabel(text = stringResource(StringsR.string.tpl_incompatible))
            install.errors.forEach { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.labelSmall,
                    color = NothingColors.accent,
                    fontFamily = NothingFonts.mono(),
                )
            }
        }

        val setupFields = install.setupRequirements.values.flatten().distinct()
        if (setupFields.isNotEmpty()) {
            Spacer(modifier = Modifier.height(NothingSpacing.md))
            NothingLabel(text = stringResource(StringsR.string.tpl_setup_required_header))
            Text(
                text = stringResource(StringsR.string.tpl_setup_required_body),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = NothingFonts.mono(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.xs))
            setupFields.forEachIndexed { index, field ->
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier =
                            Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(NothingColors.accentSubtle),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "${index + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            color = NothingColors.accent,
                            fontWeight = FontWeight.Bold,
                            fontFamily = NothingFonts.mono(),
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = field,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = stringResource(StringsR.string.tpl_setup_field_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        if (install.warnings.isNotEmpty()) {
            Spacer(modifier = Modifier.height(NothingSpacing.md))
            NothingLabel(text = stringResource(StringsR.string.tpl_may_not_work))
            install.warnings.forEach { warning ->
                Text(
                    text = stringResource(StringsR.string.tpl_requires_item, warning),
                    style = MaterialTheme.typography.labelSmall,
                    color = NothingColors.accent,
                    fontFamily = NothingFonts.mono(),
                )
            }
        }

        if (install.satisfied.isNotEmpty()) {
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            Text(
                text = stringResource(StringsR.string.tpl_works_on_device, install.satisfied.map { friendlyCapabilityName(context, it) }.distinct().joinToString(", ")),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = NothingFonts.mono(),
            )
        }

        Spacer(modifier = Modifier.height(NothingSpacing.lg))
        NothingPrimaryButton(
            text = stringResource(if (installing) StringsR.string.tpl_installing else StringsR.string.tpl_install),
            onClick = onConfirm,
            enabled = install.errors.isEmpty() && !installing,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.md))
    }
}

private fun capabilityName(
    context: android.content.Context,
    id: String,
): String = CapabilityLabels.describe(id).ifBlank { friendlyCapabilityName(context, id) }

/** Human-readable name for a satisfied capability ID in the install sheet. */
private fun friendlyCapabilityName(
    context: android.content.Context,
    id: String,
): String =
    when {
        id.contains("glyph_matrix") -> context.getString(StringsR.string.tpl_cap_glyph_matrix)
        id.contains("glyph") -> context.getString(StringsR.string.tpl_cap_glyph_lights)
        id.contains("flashlight") -> context.getString(StringsR.string.tpl_cap_flashlight)
        id.contains("vibrate") -> context.getString(StringsR.string.tpl_cap_vibration)
        id.contains("wifi") -> "Wi-Fi"
        id.contains("bluetooth") || id.contains("bt") -> "Bluetooth"
        id.contains("notification") -> context.getString(StringsR.string.tpl_cap_notif_access)
        id.contains("foreground_app") || id.contains("app_opened") -> context.getString(StringsR.string.tpl_cap_usage_access)
        id.contains("location") || id.contains("geofence") -> context.getString(StringsR.string.tpl_cap_location)
        id.contains("calendar") -> context.getString(StringsR.string.tpl_cap_calendar)
        id.contains("phone") || id.contains("sms") -> context.getString(StringsR.string.tpl_cap_phone)
        id.contains("shizuku") || id.startsWith("state_reader") -> "Shizuku"
        id.contains("auto_brightness") -> "Adaptive brightness"
        id.contains("extra_dim") -> "Extra Dim"
        id.contains("ultra_dim") -> "Ultra Dim"
        id.contains("brightness") -> "Brightness"
        else -> id.substringAfterLast('_').replaceFirstChar { it.uppercase() }
    }
