package com.tdvorak.nothingmodes.ui.screens

import androidx.compose.ui.platform.LocalResources
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.SharingStarted
import com.tdvorak.nothingmodes.ui.theme.NothingPopoverItem
import com.tdvorak.nothingmodes.ui.theme.NothingPopover
import com.tdvorak.nothingmodes.ui.theme.NothingPopoverLabel
import com.tdvorak.nothingmodes.data.NothingModesDatabase
import androidx.activity.compose.BackHandler
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import com.tdvorak.nothingmodes.capabilities.controllers.UltraDimController
import com.tdvorak.nothingmodes.ui.theme.NothingBadgeTone
import com.tdvorak.nothingmodes.ui.theme.NothingMicroTag
import com.tdvorak.nothingmodes.ui.theme.SpaceGrotesk
import java.util.Locale
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewModelScope
import com.tdvorak.nothingmodes.automation.lifecycle.AutomationService
import com.tdvorak.nothingmodes.automation.lifecycle.startForegroundServiceSafely
import com.tdvorak.nothingmodes.automation.widget.WidgetRefreshHelper
import com.tdvorak.nothingmodes.capabilities.CapabilitiesCache
import com.tdvorak.nothingmodes.data.dao.ScheduledTimeAlarmDao
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.AutomationStatus
import com.tdvorak.nothingmodes.engine.model.AutomationType
import com.tdvorak.nothingmodes.engine.model.CapabilityLabels
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.model.allTriggers
import com.tdvorak.nothingmodes.engine.runtime.AutomationStore
import com.tdvorak.nothingmodes.engine.runtime.ImportExportService
import com.tdvorak.nothingmodes.engine.runtime.ImportPreview
import com.tdvorak.nothingmodes.engine.runtime.ImportResult
import com.tdvorak.nothingmodes.engine.runtime.ModeActivationProvider
import com.tdvorak.nothingmodes.data.community.CommunityApi
import com.tdvorak.nothingmodes.nothing.CustomGlyphStore
import com.tdvorak.nothingmodes.strings.ImportLink
import com.tdvorak.nothingmodes.strings.ImportLinks
import com.tdvorak.nothingmodes.strings.R as StringsR
import com.tdvorak.nothingmodes.ui.R
import com.tdvorak.nothingmodes.ui.components.ModePictureBackdrop
import com.tdvorak.nothingmodes.ui.components.ModePictureMood
import com.tdvorak.nothingmodes.ui.components.modePictureMood
import com.tdvorak.nothingmodes.ui.theme.NothingCircleIconButton
import com.tdvorak.nothingmodes.ui.theme.NothingColors
import com.tdvorak.nothingmodes.ui.theme.NothingCompactPillButton
import com.tdvorak.nothingmodes.ui.theme.NothingDivider
import com.tdvorak.nothingmodes.ui.theme.NothingDragHandle
import com.tdvorak.nothingmodes.ui.theme.NothingEditorialHeader
import com.tdvorak.nothingmodes.ui.theme.NothingEditorialTab
import com.tdvorak.nothingmodes.ui.theme.NothingEmptyState
import com.tdvorak.nothingmodes.ui.theme.NothingEyebrow
import com.tdvorak.nothingmodes.ui.theme.NothingFilterChip
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingGhostButton
import com.tdvorak.nothingmodes.ui.theme.NothingIconCircle
import com.tdvorak.nothingmodes.ui.theme.NothingLabel
import com.tdvorak.nothingmodes.ui.theme.NothingListRow
import com.tdvorak.nothingmodes.ui.theme.NothingPrimaryButton
import com.tdvorak.nothingmodes.ui.theme.NothingSearchPill
import com.tdvorak.nothingmodes.ui.theme.NothingShapes
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing
import com.tdvorak.nothingmodes.ui.theme.NothingToggle
import com.tdvorak.nothingmodes.ui.theme.TopBarAction
import com.tdvorak.nothingmodes.ui.util.isFailing
import com.tdvorak.nothingmodes.ui.util.permissionHealth
import com.tdvorak.nothingmodes.ui.util.rememberModePicture
import com.tdvorak.nothingmodes.ui.util.rememberUnits
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.tdvorak.nothingmodes.ui.util.decodeQrFromUri
import android.widget.Toast

@HiltViewModel
class AutomationListViewModel
    @Inject
    constructor(
        @ApplicationContext private val context: android.content.Context,
        private val store: AutomationStore,
        private val modeActivationProvider: ModeActivationProvider,
        private val scheduledTimeAlarmDao: ScheduledTimeAlarmDao,
        db: NothingModesDatabase,
    ) : ViewModel() {
        private val _items = MutableStateFlow<List<Automation>>(emptyList())
        val items: StateFlow<List<Automation>> = _items.asStateFlow()

        private val _loading = MutableStateFlow(true)
        val loading: StateFlow<Boolean> = _loading.asStateFlow()

        private val _selected = MutableStateFlow<Set<AutomationId>>(emptySet())
        val selected: StateFlow<Set<AutomationId>> = _selected.asStateFlow()

        private val _activeIds = MutableStateFlow<Set<String>>(emptySet())
        val activeIds: StateFlow<Set<String>> = _activeIds.asStateFlow()

        private val _nextFires = MutableStateFlow<Map<String, Long>>(emptyMap())
        val nextFires: StateFlow<Map<String, Long>> = _nextFires.asStateFlow()

        private val _exportReady = MutableStateFlow<String?>(null)
        val exportReady: StateFlow<String?> = _exportReady.asStateFlow()

        private val _importResult = MutableStateFlow<ImportResult?>(null)
        val importResult: StateFlow<ImportResult?> = _importResult.asStateFlow()

        private val _importWarnings = MutableStateFlow<List<String>>(emptyList())
        val importWarnings: StateFlow<List<String>> = _importWarnings.asStateFlow()

        private val _qrImport = MutableStateFlow<QrImportRequest?>(null)
        val qrImport: StateFlow<QrImportRequest?> = _qrImport.asStateFlow()

        val recentLatency = db.auditDao().observeRecent(500).map { entries ->
            entries.asSequence().filter { it.latencyMillis > 0 }
                .distinctBy { it.automationId }.associate { it.automationId to it.latencyMillis }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

        private val _healthAlerts = MutableStateFlow(0)
        val healthAlerts: StateFlow<Int> = _healthAlerts.asStateFlow()

        private val _healthSummary = MutableStateFlow(0 to 0)
        val healthSummary: StateFlow<Pair<Int, Int>> = _healthSummary.asStateFlow()

        private val importExportService =
            ImportExportService(
                store,
                appVersion =
                    runCatching {
                        context.packageManager.getPackageInfo(context.packageName, 0).versionName
                    }.getOrNull().orEmpty(),
            )

        init {
            load()
            viewModelScope.launch { dataChanges.collect { load() } }
        }

        fun load() {
            viewModelScope.launch {
                try {
                    val all = store.all().sortedBy { it.priority }
                    _items.value = all
                    _activeIds.value = modeActivationProvider.activeModeIds().toSet()
                    _nextFires.value =
                        all
                            .mapNotNull { automation ->
                                val next = scheduledTimeAlarmDao.getNextStart(automation.id.value)
                                next?.let { automation.id.value to it.wakeAtMillis }
                            }.toMap()
                    val healthRows = permissionHealth(context, CapabilitiesCache.refresh(context), all)
                    _healthAlerts.value = healthRows.count { it.isFailing }
                    _healthSummary.value = healthRows.count { it.granted } to healthRows.size
                } finally {
                    _loading.value = false
                }
            }
        }

        fun runNow(automation: Automation) {
            val intent =
                Intent(context, AutomationService::class.java).apply {
                    action = AutomationService.ACTION_MANUAL
                    putExtra(AutomationService.EXTRA_MANUAL_ID, automation.id.value)
                }
            context.startForegroundServiceSafely(intent)
        }

        fun runNow(id: AutomationId) {
            _items.value.find { it.id == id }?.let { runNow(it) }
        }

        /** End an active mode now - same path as the controls-notification button. */
        fun endNow(automation: Automation) {
            val intent =
                Intent(context, AutomationService::class.java).apply {
                    action = AutomationService.ACTION_MODE_END_NOW
                    putExtra(AutomationService.EXTRA_MANUAL_ID, automation.id.value)
                }
            context.startForegroundServiceSafely(intent)
            viewModelScope.launch {
                delay(400)
                load()
            }
        }

        /** Pause automatic fires for [minutes], or rest of today when null. */
        fun pause(
            automation: Automation,
            minutes: Int?,
        ) {
            val intent =
                Intent(context, AutomationService::class.java).apply {
                    action = AutomationService.ACTION_MODE_PAUSE
                    putExtra(AutomationService.EXTRA_MANUAL_ID, automation.id.value)
                    putExtra(AutomationService.EXTRA_PAUSE_INPUT, minutes?.toString().orEmpty())
                }
            context.startForegroundServiceSafely(intent)
            viewModelScope.launch {
                delay(300)
                load()
            }
        }

        fun resume(automation: Automation) {
            val intent = Intent(context, AutomationService::class.java).apply {
                action = AutomationService.ACTION_MODE_RESUME
                putExtra(AutomationService.EXTRA_MANUAL_ID, automation.id.value)
            }
            context.startForegroundServiceSafely(intent)
            viewModelScope.launch {
                delay(300)
                load()
            }
        }

        fun toggleEnabled(automation: Automation) {
            viewModelScope.launch {
                val updated = automation.copy(enabled = !automation.enabled)
                store.save(updated)
                load()
                WidgetRefreshHelper.refresh(context)
            }
        }

        fun delete(automation: Automation) {
            viewModelScope.launch {
                store.delete(automation.id)
                load()
                WidgetRefreshHelper.refresh(context)
            }
        }

        fun duplicate(automation: Automation) {
            viewModelScope.launch {
                val copy =
                    automation.copy(
                        id = AutomationId("${automation.id.value}-copy-${System.currentTimeMillis()}"),
                        name = "${automation.name} (copy)",
                        enabled = false,
                    )
                store.save(copy)
                load()
                WidgetRefreshHelper.refresh(context)
            }
        }

        fun moveUp(automation: Automation) {
            viewModelScope.launch {
                val list = _items.value.toMutableList()
                val index = list.indexOfFirst { it.id == automation.id }
                if (index <= 0) return@launch
                val prev = list[index - 1]
                val current = list[index]
                store.save(prev.copy(priority = current.priority))
                store.save(current.copy(priority = prev.priority))
                load()
                WidgetRefreshHelper.refresh(context)
            }
        }

        fun moveDown(automation: Automation) {
            viewModelScope.launch {
                val list = _items.value.toMutableList()
                val index = list.indexOfFirst { it.id == automation.id }
                if (index < 0 || index >= list.size - 1) return@launch
                val next = list[index + 1]
                val current = list[index]
                store.save(next.copy(priority = current.priority))
                store.save(current.copy(priority = next.priority))
                load()
                WidgetRefreshHelper.refresh(context)
            }
        }

        // ── Selection mode ─────────────────────────────────────────────────────────

        fun toggleSelected(id: AutomationId) {
            _selected.value = if (_selected.value.contains(id)) _selected.value - id else _selected.value + id
        }

        fun selectAll(ids: Collection<AutomationId>) {
            _selected.value = ids.toSet()
        }

        fun clearSelection() {
            _selected.value = emptySet()
        }

        fun deleteSelected() {
            viewModelScope.launch {
                _selected.value.forEach { store.delete(it) }
                _selected.value = emptySet()
                load()
                WidgetRefreshHelper.refresh(context)
            }
        }

        fun enableSelected(enabled: Boolean) {
            viewModelScope.launch {
                _selected.value.forEach { id ->
                    val item = _items.value.find { it.id == id } ?: return@forEach
                    store.save(item.copy(enabled = enabled))
                }
                _selected.value = emptySet()
                load()
                WidgetRefreshHelper.refresh(context)
            }
        }

        fun runSelected() {
            _selected.value.forEach { runNow(it) }
            _selected.value = emptySet()
        }

        fun exportSelected() {
            viewModelScope.launch {
                val ids = _selected.value.toList()
                if (ids.isEmpty()) return@launch
                // File export = local backup - keep every field.
                val result = withContext(Dispatchers.IO) { importExportService.exportBackup(ids) }
                _exportReady.value = result.json
                _selected.value = emptySet()
            }
        }

        fun writeExportToFile(uri: android.net.Uri) {
            viewModelScope.launch {
                val json = _exportReady.value ?: return@launch
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { output ->
                        output.write(json.toByteArray(Charsets.UTF_8))
                    }
                }
                _exportReady.value = null
            }
        }

        fun clearExportReady() {
            _exportReady.value = null
        }

        fun shareSelected() {
            viewModelScope.launch {
                val ids = _selected.value.toList()
                if (ids.isEmpty()) return@launch
                val result = withContext(Dispatchers.IO) { importExportService.export(ids) }
                val share =
                    Intent(Intent.ACTION_SEND).apply {
                        type = "application/json"
                        putExtra(
                            Intent.EXTRA_SUBJECT,
                            context.resources.getQuantityString(StringsR.plurals.list_export_subject, result.count, result.count),
                        )
                        putExtra(Intent.EXTRA_TEXT, result.json)
                    }
                val chooser = Intent.createChooser(share, context.getString(StringsR.string.list_share_automations))
                chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(chooser)
                _selected.value = emptySet()
            }
        }

        fun import(json: String) {
            viewModelScope.launch {
                // Surface compatibility warnings before the write, not after.
                val preview = importExportService.preview(json)
                val capWarnings =
                    preview.requiredCapabilities
                        .mapNotNull { CapabilityLabels.describe(it).ifBlank { null } }
                // Scrubbed private fields need the importer's own values -
                // name them so the template isn't silently non-functional.
                val setupWarnings =
                    preview.setupRequirements.values
                        .flatten()
                        .distinct()
                        .map { context.getString(StringsR.string.list_missing_field_warning, it) }
                _importWarnings.value = (capWarnings + setupWarnings).distinct()
                _importResult.value = importExportService.import(json)
                load()
                WidgetRefreshHelper.refresh(context)
            }
        }

        fun readImportFromFile(uri: android.net.Uri) {
            viewModelScope.launch {
                val json =
                    withContext(kotlinx.coroutines.Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            input.readBytes().toString(Charsets.UTF_8)
                        }
                    } ?: return@launch
                import(json)
            }
        }

        fun clearImportResult() {
            _importResult.value = null
            _importWarnings.value = emptyList()
        }

        /** Scans a QR from a picked image into the same review/import flow as other imports. */
        fun scanQrImage(uri: android.net.Uri) {
            viewModelScope.launch {
                val raw = withContext(Dispatchers.IO) { decodeQrFromUri(context, uri) }
                val link = raw?.let { ImportLinks.parseLink(it) ?: ImportLinks.findInText(it) }
                if (link == null) {
                    Toast.makeText(context, context.getString(StringsR.string.list_scan_qr_failed), Toast.LENGTH_SHORT).show()
                    return@launch
                }
                when (link) {
                    is ImportLink.Bundle -> stageQrImport(link.json)
                    is ImportLink.Community ->
                        when (link.type) {
                            "glyph" -> {
                                val payload =
                                    withContext(Dispatchers.IO) {
                                        runCatching { CommunityApi.fetchItem(link.id).toString() }.getOrNull()
                                    }
                                val name =
                                    payload?.let { runCatching { CustomGlyphStore(context).import(it, link.id) }.getOrNull() }
                                Toast.makeText(
                                    context,
                                    if (name != null) {
                                        context.getString(StringsR.string.import_glyph_named, name)
                                    } else {
                                        context.getString(StringsR.string.import_glyph_invalid)
                                    },
                                    Toast.LENGTH_LONG,
                                ).show()
                            }
                            else -> {
                                val payload =
                                    withContext(Dispatchers.IO) {
                                        runCatching { CommunityApi.fetchItem(link.id).toString() }.getOrNull()
                                    }
                                if (payload == null) {
                                    Toast.makeText(context, context.getString(StringsR.string.import_fetch_failed), Toast.LENGTH_LONG).show()
                                } else {
                                    stageQrImport(payload)
                                }
                            }
                        }
                }
            }
        }

        private fun stageQrImport(json: String) {
            val preview = importExportService.preview(json)
            if (!preview.isSupported || preview.automations.isEmpty()) {
                Toast.makeText(context, context.getString(StringsR.string.qr_invalid), Toast.LENGTH_LONG).show()
            } else {
                _qrImport.value = QrImportRequest(json, preview)
            }
        }

        fun dismissQrImport() {
            _qrImport.value = null
        }

        fun confirmQrImport() {
            val request = _qrImport.value ?: return
            _qrImport.value = null
            import(request.json)
        }

        companion object {
            private val dataChanges = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

            /** Refresh an already-composed Home list after an import handled by MainActivity. */
            fun notifyDataChanged() {
                dataChanges.tryEmit(Unit)
            }
        }
    }

data class QrImportRequest(
    val json: String,
    val preview: ImportPreview,
)

private enum class HomeSort(val labelRes: Int) {
    ACTIVE(StringsR.string.list_sort_active),
    PRIORITY(StringsR.string.list_sort_priority),
    FASTEST(StringsR.string.list_sort_fastest),
    NAME(StringsR.string.list_sort_name),
}

private fun homeFilterLabel(
    context: android.content.Context,
    key: String,
): String =
    when (key) {
        "All" -> context.getString(StringsR.string.action_all)
        "Active" -> context.getString(StringsR.string.list_filter_active)
        "Armed" -> context.getString(StringsR.string.list_filter_armed)
        "Paused" -> context.getString(StringsR.string.list_filter_paused)
        "Needs Setup" -> context.getString(StringsR.string.list_filter_needs_setup)
        "Scheduled" -> context.getString(StringsR.string.list_filter_scheduled)
        "Hardware" -> context.getString(StringsR.string.list_filter_hardware)
        "Manual" -> context.getString(StringsR.string.list_filter_manual)
        else -> key
    }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutomationListScreen(
    onAutomationClick: (String) -> Unit,
    onSettingsClick: () -> Unit,
    onLogClick: () -> Unit,
    onStudioClick: () -> Unit = {},
    onGraphClick: (String) -> Unit = onAutomationClick,
    onQuickSettingsClick: () -> Unit = {},
    cycleControls: @Composable () -> Unit = {},
    onCreateClick: (AutomationType?) -> Unit = {},
    onDescribeClick: () -> Unit = {},
    onTemplatesClick: () -> Unit = {},
    onGuideClick: () -> Unit = {},
    onHealthClick: () -> Unit = {},
    savedMessageFlow: StateFlow<String>? = null,
    onSavedMessageConsumed: () -> Unit = {},
    requestedTabFlow: StateFlow<String>? = null,
    onRequestedTabConsumed: () -> Unit = {},
    requestedQuickDeckFlow: StateFlow<Boolean>? = null,
    onRequestedQuickDeckConsumed: () -> Unit = {},
    viewModel: AutomationListViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val items by viewModel.items.collectAsState()
    val selected by viewModel.selected.collectAsState()
    val activeIds by viewModel.activeIds.collectAsState()
    val nextFires by viewModel.nextFires.collectAsState()
    val loading by viewModel.loading.collectAsState()
    val importResult by viewModel.importResult.collectAsState()
    val importWarnings by viewModel.importWarnings.collectAsState()
    val qrImport by viewModel.qrImport.collectAsState()
    val healthAlerts by viewModel.healthAlerts.collectAsState()
    val healthSummary by viewModel.healthSummary.collectAsState()
    val latencies by viewModel.recentLatency.collectAsState()
    val units = rememberUnits()
    val appLabel = rememberAppLabelResolver()
    var bulkMode by rememberSaveable { mutableStateOf(false) }
    val inSelection = bulkMode || selected.isNotEmpty()
    BackHandler(enabled = inSelection) {
        bulkMode = false
        viewModel.clearSelection()
    }

    var selectedTab by rememberSaveable { mutableStateOf(AutomationType.MODE) }
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(items.isEmpty()) {
        if (items.isEmpty()) {
            searchExpanded = false
            searchQuery = ""
        }
    }
    var activeFilter by rememberSaveable { mutableStateOf("All") }
    var listLayout by rememberSaveable { mutableStateOf(false) }
    var sortMode by rememberSaveable { mutableStateOf(HomeSort.ACTIVE) }
    var showQuickDeck by remember { mutableStateOf(false) }
    var pinnedIds by remember { mutableStateOf(QuickDeckPrefs.getPinned(context)) }
    val nowMs = System.currentTimeMillis()
    val automationNames = remember(items) { items.associate { it.id.value to it.name } }
    val automationLabel: (String) -> String? = { id -> automationNames[id]?.takeIf { it.isNotBlank() } }
    val userTags = remember(items) { items.flatMap { it.tags }.distinct().sorted() }
    val filterOptions =
        remember(userTags) {
            listOf("All", "Active", "Armed", "Paused", "Needs Setup", "Scheduled", "Hardware", "Manual") + userTags.map { "#$it" }
        }

    val typedItems = items.filter { it.type == selectedTab }
    val filteredItems =
        remember(typedItems, searchQuery, activeFilter, activeIds, sortMode, nowMs, latencies, units, appLabel) {
            typedItems
                .filter { auto ->
                    val q = searchQuery.trim()
                    val matchQuery =
                        q.isEmpty() ||
                            auto.name.contains(q, ignoreCase = true) ||
                            auto.tags.any { it.contains(q, ignoreCase = true) } ||
                            localizedAutomationTriggerDescription(context, auto, units, appLabel).contains(q, ignoreCase = true) ||
                            auto.actions.any { localizedActionDescriptionWithGate(context, it, units).contains(q, ignoreCase = true) }
                    val isActive = auto.id.value in activeIds
                    val isPaused = (auto.pausedUntilMillis ?: 0L) > nowMs
                    val matchFilter =
                        when {
                            activeFilter == "All" -> true
                            activeFilter == "Active" -> isActive
                            activeFilter == "Armed" -> auto.enabled
                            activeFilter == "Paused" -> isPaused
                            activeFilter == "Manual" -> auto.allTriggers.any { it is Trigger.Manual }
                            activeFilter == "Scheduled" -> auto.allTriggers.any { isScheduledTrigger(it) }
                            activeFilter == "Hardware" -> auto.allTriggers.any { isHardwareTrigger(it) }
                            activeFilter == "Needs Setup" ->
                                auto.status == AutomationStatus.NEEDS_REVIEW || auto.status == AutomationStatus.PENDING_APPROVAL
                            activeFilter.startsWith("#") -> activeFilter.removePrefix("#") in auto.tags
                            else -> true
                        }
                    matchQuery && matchFilter
                }.let { list ->
                    when (sortMode) {
                        HomeSort.NAME -> list.sortedBy { it.name.lowercase() }
                        HomeSort.ACTIVE -> list.sortedWith(compareByDescending<Automation> { it.id.value in activeIds }.thenByDescending { it.enabled })
                        HomeSort.FASTEST -> list.sortedBy { latencies[it.id.value] ?: Long.MAX_VALUE }
                        HomeSort.PRIORITY -> list.sortedByDescending { it.priority }
                    }
                }
        }
    val activeHere =
        if (selectedTab == AutomationType.MODE && !inSelection && activeFilter in setOf("All", "Active", "Armed", "Paused")) {
            filteredItems.filter { it.id.value in activeIds }
        } else {
            emptyList()
        }
    val gridItems = filteredItems - activeHere.toSet()
    val activeOverrides = items.filter { activeIds.contains(it.id.value) }
    var showActiveOverrides by remember { mutableStateOf(false) }
    var showCreateChooser by remember { mutableStateOf(false) }

    val importLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.OpenDocument(),
        ) { uri: Uri? ->
            uri?.let { viewModel.readImportFromFile(it) }
        }
    val exportLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("application/json"),
        ) { uri: Uri? ->
            if (uri != null) viewModel.writeExportToFile(uri) else viewModel.clearExportReady()
        }
    val qrLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.GetContent(),
        ) { uri: Uri? ->
            uri?.let { viewModel.scanQrImage(it) }
        }
    val lifecycleOwner = LocalLifecycleOwner.current

    // Reload on resume so changes from builder/detail are reflected immediately.
    DisposableEffect(lifecycleOwner) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    viewModel.load()
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Save confirmation arrives here from the builder - navigation back is
    // instant, this snackbar is shown on the destination instead of blocking it.
    val savedMessage by (savedMessageFlow ?: remember { MutableStateFlow("") }).collectAsState()
    LaunchedEffect(savedMessage) {
        if (savedMessage.isNotBlank()) {
            snackbarHostState.showSnackbar(savedMessage, withDismissAction = true)
            onSavedMessageConsumed()
        }
    }

    // Activity/Settings tabs return to the existing home entry and request
    // which half of the split it should show.
    val requestedTab by (requestedTabFlow ?: remember { MutableStateFlow("") }).collectAsState()
    LaunchedEffect(requestedTab) {
        val requestedType =
            when (requestedTab) {
                AutomationType.MODE.name -> AutomationType.MODE
                AutomationType.ROUTINE.name -> AutomationType.ROUTINE
                else -> null
            }
        if (requestedType != null) {
            selectedTab = requestedType
            activeFilter = "All"
            viewModel.clearSelection()
            onRequestedTabConsumed()
        }
    }

    val requestedQuickDeck by (requestedQuickDeckFlow ?: remember { MutableStateFlow(false) }).collectAsState()
    LaunchedEffect(requestedQuickDeck) {
        if (requestedQuickDeck) {
            showQuickDeck = true
            onRequestedQuickDeckConsumed()
        }
    }

    if (showActiveOverrides) {
        ActiveOverridesSheet(
            automations = activeOverrides,
            onEndNow = { viewModel.endNow(it) },
            onOpen = { id ->
                showActiveOverrides = false
                onAutomationClick(id)
            },
            onDismiss = {
                showActiveOverrides = false
                viewModel.load()
            },
        )
    }

    if (showQuickDeck) {
        QuickDeckSheet(
            automations = items,
            activeIds = activeIds,
            onRunNow = { auto ->
                viewModel.runNow(auto)
                scope.launch { snackbarHostState.showSnackbar(resources.getString(StringsR.string.list_running_toast, auto.name.take(40))) }
            },
            onEndNow = { viewModel.endNow(it) },
            onPause = { auto, mins -> viewModel.pause(auto, mins) },
            onOpenDetail = onAutomationClick,
            onOpenQuickSettings = onQuickSettingsClick,
            cycleControls = cycleControls,
            onDismiss = {
                showQuickDeck = false
                pinnedIds = QuickDeckPrefs.getPinned(context)
                viewModel.load()
            },
        )
    }

    if (showCreateChooser) {
        CreateAutomationSheet(
            onCreate = { type ->
                showCreateChooser = false
                onCreateClick(type)
            },
            onDescribe = {
                showCreateChooser = false
                onDescribeClick()
            },
            onTemplates = {
                showCreateChooser = false
                onTemplatesClick()
            },
            onDismiss = { showCreateChooser = false },
        )
    }

    qrImport?.let { request ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissQrImport() },
            title = { Text(stringResource(StringsR.string.qr_import_title)) },
            text = {
                val names = request.preview.automations.joinToString(", ") { it.name }.take(160)
                Text(
                    stringResource(StringsR.string.qr_import_body, request.preview.automations.size, names) +
                        if (request.preview.requiresSetup) "\n\n" + stringResource(StringsR.string.qr_import_needs_setup) else "",
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.confirmQrImport() }) {
                    Text(stringResource(StringsR.string.qr_import_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissQrImport() }) {
                    Text(stringResource(StringsR.string.action_cancel))
                }
            },
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = if (inSelection) 144.dp else 88.dp),
                )
            },
            topBar = {
            NothingEditorialHeader(
                actions = listOf(
                    TopBarAction(stringResource(StringsR.string.action_search), ImageVector.vectorResource(R.drawable.showcase_search), enabled = items.isNotEmpty(), solid = searchExpanded && items.isNotEmpty()) {
                        searchExpanded = !searchExpanded
                        if (!searchExpanded) searchQuery = ""
                    },
                    TopBarAction(stringResource(StringsR.string.qd_title), ImageVector.vectorResource(R.drawable.showcase_deck), showDot = activeOverrides.isNotEmpty()) {
                        showQuickDeck = true
                    },
                    TopBarAction(stringResource(StringsR.string.create_title), ImageVector.vectorResource(R.drawable.showcase_plus)) { showCreateChooser = true },
                ),
                trailing = {
                    if (inSelection) {
                        var bulkMenu by remember { mutableStateOf(false) }
                        Box {
                            NothingCircleIconButton(
                                ImageVector.vectorResource(R.drawable.showcase_more),
                                stringResource(StringsR.string.list_selection_options),
                                { bulkMenu = true },
                            )
                            NothingPopover(bulkMenu, { bulkMenu = false }) {
                                NothingPopoverItem(stringResource(StringsR.string.list_select_all), {
                                    bulkMenu = false
                                    viewModel.selectAll(gridItems.map { it.id })
                                })
                                if (selected.isNotEmpty()) {
                                    NothingPopoverItem(stringResource(StringsR.string.action_run), {
                                        bulkMenu = false
                                        bulkMode = false
                                        viewModel.runSelected()
                                    })
                                    NothingPopoverItem(stringResource(StringsR.string.list_share), {
                                        bulkMenu = false
                                        bulkMode = false
                                        viewModel.shareSelected()
                                    })
                                    NothingPopoverItem(stringResource(StringsR.string.action_export), {
                                        bulkMenu = false
                                        bulkMode = false
                                        viewModel.exportSelected()
                                        exportLauncher.launch("nothing-modes-export.json")
                                    })
                                }
                            }
                        }
                    } else {
                        HomeOrganizeMenu(
                            listLayout = listLayout,
                            sort = sortMode,
                            healthAlerts = healthAlerts,
                            healthSummary = healthSummary,
                            onLayout = { listLayout = it },
                            onSort = { sortMode = it },
                            onSelectMultiple = { bulkMode = true },
                            onHealth = onHealthClick,
                            onActive = { showActiveOverrides = true },
                            onTemplates = onTemplatesClick,
                            onImport = { importLauncher.launch(arrayOf("application/json")) },
                            onScanQr = { qrLauncher.launch("image/*") },
                        )
                    }
                },
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    NothingEyebrow(stringResource(StringsR.string.app_name), showRedDot = true)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        listOf(
                            AutomationType.MODE to stringResource(StringsR.string.screen_modes),
                            AutomationType.ROUTINE to stringResource(StringsR.string.screen_routines),
                        ).forEach { (tab, label) ->
                            NothingEditorialTab(label, selectedTab == tab, items.count { it.type == tab }) {
                                selectedTab = tab
                                activeFilter = "All"
                                viewModel.clearSelection()
                            }
                        }
                    }
                }
            }
        },
    ) { padding ->
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding),
        ) {
            if (loading) {
                // Blank while the first load is in flight - prevents the
                // "Modes" hero flashing before the empty state appears.
                Box(modifier = Modifier.fillMaxSize())
            } else if (items.isEmpty()) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp)
                            .padding(bottom = 104.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    NothingEmptyState(
                        title = stringResource(StringsR.string.home_empty),
                        description = stringResource(StringsR.string.home_empty_hint),
                        icon = ImageVector.vectorResource(R.drawable.showcase_layers),
                        action = {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                NothingPrimaryButton(
                                    text = stringResource(StringsR.string.create_mode_or_routine),
                                    onClick = { showCreateChooser = true },
                                    icon = ImageVector.vectorResource(R.drawable.showcase_plus),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    NothingCompactPillButton(stringResource(StringsR.string.screen_templates), onTemplatesClick)
                                    NothingCompactPillButton(stringResource(StringsR.string.list_import), { importLauncher.launch(arrayOf("application/json")) })
                                    NothingCompactPillButton(stringResource(StringsR.string.list_scan_qr), { qrLauncher.launch("image/*") })
                                }
                                NothingGhostButton(
                                    text = stringResource(StringsR.string.list_how_it_works),
                                    onClick = onGuideClick,
                                )
                            }
                        },
                    )
                    importResult?.let { result ->
                        Spacer(modifier = Modifier.height(NothingSpacing.sm))
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = stringResource(StringsR.string.list_imported_skipped, result.imported, result.skipped),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontFamily = NothingFonts.mono(),
                            )
                            result.errors.forEach { error ->
                                NothingMicroTag(error, tone = NothingBadgeTone.RED)
                            }
                            importWarnings.forEach { warning ->
                                NothingMicroTag(warning, tone = NothingBadgeTone.AMBER)
                            }
                            NothingGhostButton(
                                text = stringResource(StringsR.string.list_dismiss),
                                onClick = { viewModel.clearImportResult() },
                            )
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(if (listLayout || selectedTab == AutomationType.ROUTINE) 1 else 2),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding =
                        PaddingValues(
                            start = 20.dp,
                            end = 20.dp,
                            top = 12.dp,
                            bottom = if (inSelection) 156.dp else 152.dp,
                        ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (!inSelection) {
                        if (searchExpanded) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                NothingSearchPill(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    placeholder = stringResource(if (selectedTab == AutomationType.MODE) StringsR.string.list_search_modes else StringsR.string.list_search_routines),
                                    modifier = Modifier.padding(bottom = 6.dp),
                                )
                            }
                        }
                        if (selectedTab == AutomationType.MODE || searchQuery.isNotBlank()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    filterOptions.forEach { option ->
                                        NothingFilterChip(homeFilterLabel(context, option), activeFilter == option, { activeFilter = option })
                                    }
                                }
                            }
                        }
                        if (selectedTab == AutomationType.ROUTINE) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                NothingEyebrow(pluralStringResource(StringsR.plurals.list_event_reactions, filteredItems.size, filteredItems.size), modifier = Modifier.padding(bottom = 2.dp))
                            }
                        }
                        activeHere.forEach { automation ->
                            item(key = "active-${automation.id.value}", span = { GridItemSpan(maxLineSpan) }) {
                                ActiveModeCard(
                                    automation = automation,
                                    onClick = { onAutomationClick(automation.id.value) },
                                    onEndNow = { viewModel.endNow(automation) },
                                    onPause = { mins -> viewModel.pause(automation, mins) },
                                    onResume = { viewModel.resume(automation) },
                                    onFlow = { onGraphClick(automation.id.value) },
                                    automationLabel = automationLabel,
                                    modifier = Modifier.padding(bottom = 6.dp),
                                )
                            }
                        }
                        if (selectedTab == AutomationType.MODE && activeHere.isEmpty() && activeFilter == "All" && searchQuery.isBlank()) {
                            val nextUp =
                                gridItems
                                    .filter { it.enabled }
                                    .mapNotNull { automation ->
                                        nextFires[automation.id.value]
                                            ?.takeIf { it > System.currentTimeMillis() }
                                            ?.let { automation to it }
                                    }.minByOrNull { it.second }
                            if (nextUp != null) {
                                item(key = "next-up-${nextUp.first.id.value}", span = { GridItemSpan(maxLineSpan) }) {
                                    NextUpCard(
                                        automation = nextUp.first,
                                        nextFireAt = nextUp.second,
                                        onClick = { onAutomationClick(nextUp.first.id.value) },
                                        onRun = { viewModel.runNow(nextUp.first) },
                                        modifier = Modifier.padding(bottom = 6.dp),
                                    )
                                }
                            }
                        }
                    }

                    if (filteredItems.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            val filtering = searchQuery.isNotBlank() || activeFilter != "All"
                            NothingEmptyState(
                                title =
                                    stringResource(
                                        when {
                                            filtering && selectedTab == AutomationType.MODE -> StringsR.string.list_empty_modes_match
                                            filtering -> StringsR.string.list_empty_routines_match
                                            selectedTab == AutomationType.MODE -> StringsR.string.list_empty_modes
                                            else -> StringsR.string.list_empty_routines
                                        },
                                    ),
                                description =
                                    stringResource(
                                        when {
                                            filtering -> StringsR.string.list_empty_filter_hint
                                            selectedTab == AutomationType.MODE -> StringsR.string.list_empty_mode_hint
                                            else -> StringsR.string.list_empty_routine_hint
                                        },
                                    ),
                                icon =
                                    ImageVector.vectorResource(
                                        when {
                                            filtering -> R.drawable.showcase_search
                                            selectedTab == AutomationType.MODE -> R.drawable.showcase_layers
                                            else -> R.drawable.showcase_bolt
                                        },
                                    ),
                                action = {
                                    if (filtering) {
                                        NothingCompactPillButton(
                                            text = stringResource(StringsR.string.list_reset_filters),
                                            active = true,
                                            onClick = {
                                                searchQuery = ""
                                                activeFilter = "All"
                                            },
                                        )
                                    } else {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            NothingCompactPillButton(
                                                text = stringResource(if (selectedTab == AutomationType.MODE) StringsR.string.screen_new_mode else StringsR.string.screen_new_routine),
                                                active = true,
                                                icon = ImageVector.vectorResource(R.drawable.showcase_plus),
                                                onClick = { onCreateClick(selectedTab) },
                                            )
                                            NothingCompactPillButton(stringResource(StringsR.string.screen_templates), onTemplatesClick)
                                        }
                                    }
                                },
                            )
                        }
                    }

                    if (selectedTab == AutomationType.ROUTINE) {
                        items(filteredItems, key = { it.id.value }, span = { GridItemSpan(maxLineSpan) }) { automation ->
                            RoutineTimelineCard(
                                automation = automation,
                                isActive = activeIds.contains(automation.id.value),
                                isSelected = selected.contains(automation.id),
                                inSelectionMode = inSelection,
                                onClick = { onAutomationClick(automation.id.value) },
                                onToggleSelection = { viewModel.toggleSelected(automation.id) },
                                onToggleEnabled = { viewModel.toggleEnabled(automation) },
                                onRun = {
                                    viewModel.runNow(automation)
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            resources.getString(StringsR.string.list_running_toast, automation.name.take(40)),
                                            withDismissAction = true,
                                        )
                                    }
                                },
                                onFlow = { onGraphClick(automation.id.value) },
                                onDuplicate = { viewModel.duplicate(automation) },
                                onDelete = { viewModel.delete(automation) },
                                isPinned = automation.id.value in pinnedIds,
                                onTogglePin = {
                                    QuickDeckPrefs.togglePin(context, automation.id.value)
                                    pinnedIds = QuickDeckPrefs.getPinned(context)
                                },
                                automationLabel = automationLabel,
                            )
                        }
                    }

                    if (selectedTab == AutomationType.MODE) items(gridItems, key = { it.id.value }) { automation ->
                        val isActive = activeIds.contains(automation.id.value)
                        val nextFireAt = nextFires[automation.id.value]
                        ModeTile(
                            automation = automation,
                            isSelected = selected.contains(automation.id),
                            isActive = isActive,
                            isFiringSoon = !isActive && isFiringSoon(automation, nextFireAt, System.currentTimeMillis()),
                            nextFireAt = nextFireAt,
                            inSelectionMode = inSelection,
                            isListLayout = listLayout,
                            isPinned = automation.id.value in pinnedIds,
                            onClick = { onAutomationClick(automation.id.value) },
                            onToggleSelection = { viewModel.toggleSelected(automation.id) },
                            onToggleEnabled = { viewModel.toggleEnabled(automation) },
                            onFlow = { onGraphClick(automation.id.value) },
                            onDuplicate = { viewModel.duplicate(automation) },
                            onDelete = { viewModel.delete(automation) },
                            onTogglePin = {
                                QuickDeckPrefs.togglePin(context, automation.id.value)
                                pinnedIds = QuickDeckPrefs.getPinned(context)
                            },
                            onRun = {
                                if (isActive) {
                                    viewModel.endNow(automation)
                                } else {
                                    viewModel.runNow(automation)
                                    scope.launch { snackbarHostState.showSnackbar(resources.getString(StringsR.string.list_running_toast, automation.name.take(40))) }
                                }
                            },
                        )
                    }
                }
            }

        }
    }
    Column(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
        if (inSelection) {
            MultiSelectBottomBar(
                count = selected.size,
                onEnable = {
                    bulkMode = false
                    viewModel.enableSelected(true)
                },
                onDisable = {
                    bulkMode = false
                    viewModel.enableSelected(false)
                },
                onDelete = {
                    bulkMode = false
                    viewModel.deleteSelected()
                },
                onDone = {
                    bulkMode = false
                    viewModel.clearSelection()
                },
            )
        }
        PrimaryNavigationBar(
            selected = PrimaryDestination.HOME,
            modesActive = activeOverrides.any { it.type == AutomationType.MODE },
            routinesActive = activeOverrides.any { it.type == AutomationType.ROUTINE },
            dimActive = UltraDimController.percent > 0,
            hasMissingGrants = healthAlerts > 0,
            onSelect = { destination ->
                when (destination) {
                    PrimaryDestination.HOME -> Unit
                    PrimaryDestination.STUDIO -> onStudioClick()
                    PrimaryDestination.ACTIVITY -> onLogClick()
                    PrimaryDestination.SYSTEM -> onSettingsClick()
                }
            },
        )
    }
    }
}

@Composable
private fun HomeOrganizeMenu(
    listLayout: Boolean,
    sort: HomeSort,
    healthAlerts: Int,
    healthSummary: Pair<Int, Int>,
    onLayout: (Boolean) -> Unit,
    onSort: (HomeSort) -> Unit,
    onSelectMultiple: () -> Unit,
    onHealth: () -> Unit,
    onActive: () -> Unit,
    onTemplates: () -> Unit,
    onImport: () -> Unit,
    onScanQr: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }

    fun select(action: () -> Unit) {
        open = false
        action()
    }

    Box {
        NothingCircleIconButton(
            icon = ImageVector.vectorResource(R.drawable.showcase_more),
            contentDescription = stringResource(StringsR.string.list_organize_menu),
            onClick = { open = true },
            sizeDp = 30f,
            alertDot = healthAlerts > 0,
        )
        NothingPopover(open, { open = false }) {
            NothingPopoverLabel(stringResource(StringsR.string.list_layout))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf(
                    stringResource(StringsR.string.list_layout_grid) to false,
                    stringResource(StringsR.string.list_layout_list) to true,
                ).forEach { (label, isList) ->
                    val active = listLayout == isList
                    Surface(
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).clickable { select { onLayout(isList) } },
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, fontFamily = SpaceGrotesk),
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            NothingDivider()
            NothingPopoverLabel(stringResource(StringsR.string.list_sort_by))
            HomeSort.entries.forEach { option ->
                NothingPopoverItem(stringResource(option.labelRes), { select { onSort(option) } }, checked = sort == option)
            }
            NothingDivider()
            NothingPopoverItem(stringResource(StringsR.string.list_bulk_select), { select(onSelectMultiple) }, ImageVector.vectorResource(R.drawable.showcase_check_circle))
            val (granted, total) = healthSummary
            NothingPopoverItem(
                when {
                    total > 0 -> stringResource(StringsR.string.list_health_ratio, granted, total)
                    healthAlerts == 0 -> stringResource(StringsR.string.ph_title)
                    else -> stringResource(StringsR.string.list_health_fix, healthAlerts)
                },
                { select(onHealth) },
                ImageVector.vectorResource(R.drawable.showcase_shield),
            )
            NothingPopoverItem(stringResource(StringsR.string.list_import_json), { select(onImport) }, ImageVector.vectorResource(R.drawable.showcase_archive))
            NothingPopoverItem(stringResource(StringsR.string.list_scan_qr), { select(onScanQr) }, Icons.Outlined.QrCodeScanner)
            NothingPopoverItem(stringResource(StringsR.string.list_active_automations), { select(onActive) })
            NothingPopoverItem(stringResource(StringsR.string.screen_templates), { select(onTemplates) })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateAutomationSheet(
    onCreate: (AutomationType?) -> Unit,
    onDescribe: () -> Unit,
    onTemplates: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
            Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 18.dp, end = 18.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(StringsR.string.list_create_new), style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp), fontWeight = FontWeight.SemiBold)
                NothingCircleIconButton(ImageVector.vectorResource(R.drawable.showcase_close), stringResource(StringsR.string.action_close), onDismiss, subtle = true)
            }
            listOf(
                Triple<AutomationType?, Int, Int>(
                    null,
                    StringsR.string.create_auto_title,
                    StringsR.string.create_auto_subtitle,
                ),
                Triple(AutomationType.MODE, StringsR.string.create_mode_title, StringsR.string.create_mode_subtitle),
                Triple(AutomationType.ROUTINE, StringsR.string.create_routine_title, StringsR.string.create_routine_subtitle),
            ).forEach { (type, title, subtitle) ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = NothingShapes.cardCompact,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    NothingListRow(
                        title = stringResource(title),
                        subtitle = stringResource(subtitle),
                        subtitleMaxLines = 4,
                        onClick = { onCreate(type) },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        leading = {
                            NothingIconCircle(size = 38f) {
                                Icon(
                                    when (type) {
                                        AutomationType.MODE -> ImageVector.vectorResource(R.drawable.showcase_layers)
                                        AutomationType.ROUTINE -> ImageVector.vectorResource(R.drawable.showcase_bolt)
                                        null -> ImageVector.vectorResource(R.drawable.showcase_spark)
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        },
                    )
                }
            }
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = NothingShapes.cardCompact,
                modifier = Modifier.fillMaxWidth(),
            ) {
                NothingListRow(
                    title = stringResource(StringsR.string.describe_title),
                    subtitle = stringResource(StringsR.string.describe_subtitle),
                    subtitleMaxLines = 4,
                    onClick = onDescribe,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    leading = {
                        NothingIconCircle(size = 38f) {
                            Icon(
                                imageVector = ImageVector.vectorResource(R.drawable.showcase_spark),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    },
                )
            }
            NothingCompactPillButton(stringResource(StringsR.string.list_browse_templates), onTemplates, Modifier.fillMaxWidth())
        }
    }
}

/**
 * Everything currently overriding device state (#77): active modes with a
 * one-tap End now, which runs the same teardown as the controls
 * notification (snapshot restore, then end actions).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActiveOverridesSheet(
    automations: List<Automation>,
    onEndNow: (Automation) -> Unit,
    onOpen: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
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
                    .navigationBarsPadding()
                    .padding(NothingSpacing.md)
                    .padding(bottom = NothingSpacing.xl)
                    .verticalScroll(rememberScrollState()),
        ) {
            NothingLabel(text = stringResource(StringsR.string.list_active_overrides))
            Spacer(modifier = Modifier.height(NothingSpacing.md))
            if (automations.isEmpty()) {
                Text(
                    text = stringResource(StringsR.string.list_none_active),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            automations.forEach { automation ->
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clickable { onOpen(automation.id.value) }
                            .padding(vertical = NothingSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(NothingSpacing.md),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = automation.name,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(if (automation.type == AutomationType.MODE) StringsR.string.list_type_mode else StringsR.string.list_type_routine),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = NothingFonts.mono(),
                        )
                    }
                    NothingCompactPillButton(
                        text = stringResource(StringsR.string.list_end_now),
                        onClick = { onEndNow(automation) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeTile(
    automation: Automation,
    isSelected: Boolean,
    isActive: Boolean,
    isFiringSoon: Boolean,
    nextFireAt: Long?,
    inSelectionMode: Boolean,
    isListLayout: Boolean = false,
    isPinned: Boolean = false,
    onClick: () -> Unit,
    onToggleSelection: () -> Unit,
    onToggleEnabled: () -> Unit,
    onFlow: () -> Unit = {},
    onDuplicate: () -> Unit = {},
    onDelete: () -> Unit = {},
    onTogglePin: () -> Unit = {},
    onRun: () -> Unit = {},
) {
    var menuOpen by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val units = rememberUnits()
    val appLabel = rememberAppLabelResolver()
    val picture = rememberModePicture(automation.pictureUri, maxDim = 480)
    val photoCard = picture != null
    val trigger = localizedAutomationTriggerDescription(context, automation, units, appLabel)
    val paused = (automation.pausedUntilMillis ?: 0L) > System.currentTimeMillis()
    val needsSetup = automation.status == AutomationStatus.NEEDS_REVIEW || automation.status == AutomationStatus.PENDING_APPROVAL
    val pictureMood =
        modePictureMood(
            isActive = isActive,
            isPaused = paused,
            needsSetup = needsSetup,
            isScheduled = automation.allTriggers.any { isScheduledTrigger(it) },
            enabled = automation.enabled,
        )
    val contentColor =
        if (photoCard) {
            Color.White.copy(alpha = if (pictureMood == ModePictureMood.OFF) 0.78f else 1f)
        } else {
            MaterialTheme.colorScheme.onSurface
        }
    val subColor =
        if (photoCard) {
            Color.White.copy(alpha = if (pictureMood == ModePictureMood.OFF) 0.58f else 0.78f)
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }
    val status = when {
        isActive -> stringResource(StringsR.string.list_filter_active)
        paused -> stringResource(StringsR.string.list_filter_paused)
        needsSetup -> stringResource(StringsR.string.req_setup)
        isFiringSoon && nextFireAt != null -> stringResource(StringsR.string.list_starts_at, units.formatTimestamp(nextFireAt))
        else -> stringResource(StringsR.string.list_actions_priority, automation.actions.size, automation.priority)
    }
    val statusColor =
        when {
            needsSetup -> NothingColors.warning
            photoCard -> Color.White.copy(alpha = if (pictureMood == ModePictureMood.OFF) 0.55f else 0.72f)
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        }
    val name = automation.name.ifBlank { stringResource(StringsR.string.state_untitled) }
    val glassBg = Color.Black.copy(alpha = 0.42f)

    val icon: @Composable () -> Unit = {
        NothingIconCircle(
            size = 38f,
            backgroundColor = if (photoCard) glassBg else null,
        ) {
            val vector = if (automation.icon.isNotBlank()) iconForName(automation.icon) else iconForTrigger(automation.trigger)
            Icon(
                vector,
                contentDescription = null,
                tint = if (photoCard) Color.White else NothingColors.cardIconTint,
                modifier = Modifier.size(20.dp),
            )
        }
    }

    val run: @Composable () -> Unit = {
        NothingCircleIconButton(
            icon = ImageVector.vectorResource(if (isActive) R.drawable.showcase_stop else R.drawable.showcase_play),
            contentDescription = stringResource(if (isActive) StringsR.string.list_end_and_restore_cd else StringsR.string.list_start_cd, name),
            onClick = onRun,
            sizeDp = 30f,
            subtle = !photoCard,
            backgroundColor = if (photoCard) Color.White else null,
            tint = if (photoCard) Color.Black else null,
            iconSizeDp = 14f,
        )
    }

    val controls: @Composable () -> Unit = {
        if (inSelectionMode) {
            SelectionIndicator(isSelected = isSelected, onDark = photoCard)
        } else {
            if (automation.allTriggers.none { it is Trigger.Manual }) {
                NothingToggle(
                    checked = automation.enabled,
                    onCheckedChange = { onToggleEnabled() },
                    onDark = photoCard,
                )
            }
            Box {
                Icon(
                    imageVector = ImageVector.vectorResource(R.drawable.showcase_more),
                    contentDescription = stringResource(StringsR.string.list_more_options_cd, name),
                    tint = if (photoCard) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier =
                        Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(if (photoCard) glassBg else Color.Transparent)
                            .clickable { menuOpen = true }
                            .padding(4.dp),
                )
                NothingPopover(menuOpen, { menuOpen = false }) {
                    fun choose(handler: () -> Unit) {
                        menuOpen = false
                        handler()
                    }
                    NothingPopoverLabel(name)
                    NothingPopoverItem(
                        stringResource(if (isActive) StringsR.string.list_end_and_restore else StringsR.string.list_start_now),
                        { choose(onRun) },
                        ImageVector.vectorResource(if (isActive) R.drawable.showcase_stop else R.drawable.showcase_play),
                    )
                    NothingPopoverItem(stringResource(StringsR.string.list_open_overview), { choose(onClick) }, ImageVector.vectorResource(R.drawable.showcase_layers))
                    NothingPopoverItem(stringResource(StringsR.string.list_visual_flow), { choose(onFlow) }, ImageVector.vectorResource(R.drawable.showcase_flow))
                    NothingPopoverItem(
                        stringResource(if (isPinned) StringsR.string.list_unpin_deck else StringsR.string.list_pin_deck),
                        { choose(onTogglePin) },
                        ImageVector.vectorResource(R.drawable.showcase_deck),
                    )
                    NothingPopoverItem(stringResource(StringsR.string.list_duplicate), { choose(onDuplicate) }, ImageVector.vectorResource(R.drawable.showcase_copy))
                    NothingDivider()
                    NothingPopoverItem(stringResource(StringsR.string.action_delete), { choose(onDelete) }, ImageVector.vectorResource(R.drawable.showcase_trash), danger = true)
                }
            }
        }
    }

    val title: @Composable () -> Unit = {
        Text(
            text = name,
            style =
                if (isListLayout) {
                    MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp, lineHeight = 17.5.sp, fontWeight = FontWeight.Medium)
                } else {
                    MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, lineHeight = 18.4.sp, letterSpacing = (-0.32).sp, fontWeight = FontWeight.SemiBold)
                },
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = if (isListLayout) "$trigger - $status" else trigger,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 14.9.sp),
            color = subColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }

    Surface(
        color = if (photoCard) Color.Black else MaterialTheme.colorScheme.surface,
        contentColor = contentColor,
        shape = if (isListLayout) NothingShapes.cardCompact else NothingShapes.card,
        border =
            if (isSelected) {
                BorderStroke(1.5.dp, if (photoCard) Color.White else MaterialTheme.colorScheme.onSurface)
            } else {
                null
            },
        modifier = Modifier.fillMaxWidth()
            .alpha(if (!automation.enabled && !isSelected && !isActive && !photoCard) 0.62f else 1f)
            .combinedClickable(
                onClick = { if (inSelectionMode) onToggleSelection() else onClick() },
                onLongClick = onToggleSelection,
            ),
    ) {
        Box(Modifier.fillMaxWidth()) {
            if (picture != null) {
                ModePictureBackdrop(
                    picture = picture,
                    modifier = Modifier.matchParentSize(),
                    mood = pictureMood,
                )
            }
            if (isListLayout) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    icon()
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) { title() }
                    if (!inSelectionMode) run()
                    controls()
                }
            } else {
                Column(
                    Modifier.height(156.dp).padding(15.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        icon()
                        Spacer(Modifier.weight(1f))
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                            controls()
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) { title() }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = status.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.27.sp),
                            color = statusColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (!inSelectionMode) run()
                    }
                }
            }
        }
    }
}

private const val FIRING_SOON_THRESHOLD_MS = 30 * 60 * 1000L

internal fun isScheduledTrigger(trigger: Trigger): Boolean =
    trigger is Trigger.Interval || trigger is Trigger.Time || trigger is Trigger.TimeWindow || trigger is Trigger.Solar || trigger is Trigger.CalendarEvent

private fun isHardwareTrigger(trigger: Trigger): Boolean =
    trigger is Trigger.BluetoothDevice || trigger is Trigger.ChargerConnected ||
        trigger is Trigger.HeadphonesConnected || trigger is Trigger.NfcTag || trigger is Trigger.Shake ||
        trigger is Trigger.BatteryLevel || trigger is Trigger.TorchState

private fun isFiringSoon(
    automation: Automation,
    nextFireAt: Long?,
    now: Long,
): Boolean {
    if (nextFireAt == null || nextFireAt <= now) return false
    if (automation.allTriggers.none { it is Trigger.Time || it is Trigger.TimeWindow }) return false
    return nextFireAt - now <= FIRING_SOON_THRESHOLD_MS
}

@Composable
internal fun SelectionIndicator(isSelected: Boolean, onDark: Boolean = false) {
    val borderColor =
        when {
            onDark && isSelected -> Color.White
            onDark -> Color.White.copy(alpha = 0.72f)
            isSelected -> MaterialTheme.colorScheme.primary
            else -> NothingColors.muted
        }
    Box(
        modifier =
            Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(if (isSelected) borderColor else Color.Transparent)
                .border(1.5.dp, borderColor, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (isSelected) {
            Icon(
                imageVector = ImageVector.vectorResource(R.drawable.showcase_check),
                contentDescription = stringResource(StringsR.string.list_selected),
                tint = if (onDark) Color.Black else MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

// ── Multi-Select Bottom Action Bar ───────────────────────────────────────────

@Composable
private fun MultiSelectBottomBar(
    count: Int,
    onEnable: () -> Unit,
    onDisable: () -> Unit,
    onDelete: () -> Unit,
    onDone: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = NothingShapes.pill,
        border = BorderStroke(1.dp, NothingColors.lineStrong),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(StringsR.string.list_sel_count, count),
                fontFamily = NothingFonts.mono(),
                fontSize = 10.sp,
                modifier = Modifier.weight(1f),
            )
            NothingCompactPillButton(stringResource(StringsR.string.list_bulk_arm), onEnable, Modifier.weight(1f), enabled = count > 0, horizontalPadding = 6.dp)
            NothingCompactPillButton(stringResource(StringsR.string.state_off), onDisable, Modifier.weight(1f), enabled = count > 0, horizontalPadding = 6.dp)
            NothingCompactPillButton(stringResource(StringsR.string.list_bulk_del), onDelete, Modifier.weight(1f), enabled = count > 0, danger = true, horizontalPadding = 6.dp)
            NothingCompactPillButton(stringResource(StringsR.string.action_done), onDone, Modifier.weight(1.15f), active = true, horizontalPadding = 6.dp)
        }
    }
}
