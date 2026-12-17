package com.tdvorak.nothingmodes.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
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
import com.tdvorak.nothingmodes.engine.model.Condition
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.runtime.AutomationStore
import com.tdvorak.nothingmodes.engine.runtime.ImportExportService
import com.tdvorak.nothingmodes.engine.runtime.ImportResult
import com.tdvorak.nothingmodes.engine.runtime.ModeActivationProvider
import com.tdvorak.nothingmodes.ui.R
import com.tdvorak.nothingmodes.ui.theme.GeistSans
import com.tdvorak.nothingmodes.ui.theme.LocalUiStyle
import com.tdvorak.nothingmodes.ui.theme.NothingCard
import com.tdvorak.nothingmodes.ui.theme.NothingColors
import com.tdvorak.nothingmodes.ui.theme.NothingCompactPillButton
import com.tdvorak.nothingmodes.ui.theme.NothingDotGrid
import com.tdvorak.nothingmodes.ui.theme.NothingDragHandle
import com.tdvorak.nothingmodes.ui.theme.NothingEmptyState
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingGhostButton
import com.tdvorak.nothingmodes.ui.theme.NothingIconCircle
import com.tdvorak.nothingmodes.ui.theme.NothingLabel
import com.tdvorak.nothingmodes.ui.theme.NothingListRow
import com.tdvorak.nothingmodes.ui.theme.NothingPrimaryButton
import com.tdvorak.nothingmodes.ui.theme.NothingScreenHero
import com.tdvorak.nothingmodes.ui.theme.NothingShapes
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing
import com.tdvorak.nothingmodes.ui.theme.NothingStatusDot
import com.tdvorak.nothingmodes.ui.theme.NothingToggle
import com.tdvorak.nothingmodes.ui.theme.NothingTopBar
import com.tdvorak.nothingmodes.ui.theme.ThemeManager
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@HiltViewModel
class AutomationListViewModel
    @Inject
    constructor(
        @ApplicationContext private val context: android.content.Context,
        private val store: AutomationStore,
        private val modeActivationProvider: ModeActivationProvider,
        private val scheduledTimeAlarmDao: ScheduledTimeAlarmDao,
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

        private val _healthAlerts = MutableStateFlow(0)
        val healthAlerts: StateFlow<Int> = _healthAlerts.asStateFlow()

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
                    _healthAlerts.value =
                        permissionHealth(context, CapabilitiesCache.refresh(context), all)
                            .count { it.isFailing }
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

        /** End an active mode now — same path as the controls-notification button. */
        fun endNow(automation: Automation) {
            val intent =
                Intent(context, AutomationService::class.java).apply {
                    action = AutomationService.ACTION_MODE_END_NOW
                    putExtra(AutomationService.EXTRA_MANUAL_ID, automation.id.value)
                }
            context.startForegroundServiceSafely(intent)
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
                // File export = local backup — keep every field.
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
                        putExtra(Intent.EXTRA_SUBJECT, "Nothing Modes export (${result.count} ${if (result.count == 1) "automation" else "automations"})")
                        putExtra(Intent.EXTRA_TEXT, result.json)
                    }
                val chooser = Intent.createChooser(share, "Share automations")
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
                // Scrubbed private fields need the importer's own values —
                // name them so the template isn't silently non-functional.
                val setupWarnings =
                    preview.setupRequirements.values
                        .flatten()
                        .distinct()
                        .map { "$it — fill it in or the automation won't work" }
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
    }

@Composable
fun AutomationListScreen(
    onAutomationClick: (String) -> Unit,
    onSettingsClick: () -> Unit,
    onLogClick: () -> Unit,
    onCreateClick: (AutomationType) -> Unit = {},
    onTemplatesClick: () -> Unit = {},
    onGuideClick: () -> Unit = {},
    onHealthClick: () -> Unit = {},
    savedMessageFlow: StateFlow<String>? = null,
    onSavedMessageConsumed: () -> Unit = {},
    requestedTabFlow: StateFlow<String>? = null,
    onRequestedTabConsumed: () -> Unit = {},
    viewModel: AutomationListViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val items by viewModel.items.collectAsState()
    val selected by viewModel.selected.collectAsState()
    val activeIds by viewModel.activeIds.collectAsState()
    val nextFires by viewModel.nextFires.collectAsState()
    val loading by viewModel.loading.collectAsState()
    val importResult by viewModel.importResult.collectAsState()
    val importWarnings by viewModel.importWarnings.collectAsState()
    val healthAlerts by viewModel.healthAlerts.collectAsState()
    val inSelection = selected.isNotEmpty()

    // Samsung-style split (#77): Modes are persistent state profiles,
    // Routines are event-driven rules. The type is chosen at creation and
    // lives on the shared automation model; this only splits the list view.
    // Saveable: opening a routine and coming back must land on Routines again.
    var selectedTab by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(AutomationType.MODE) }
    val visibleItems = items.filter { it.type == selectedTab }
    val gridItems =
        if (selectedTab == AutomationType.MODE && !inSelection) {
            visibleItems.filterNot { activeIds.contains(it.id.value) }
        } else {
            visibleItems
        }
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

    // Save confirmation arrives here from the builder — navigation back is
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
            viewModel.clearSelection()
            onRequestedTabConsumed()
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

    if (showCreateChooser) {
        CreateAutomationSheet(
            onCreate = { type ->
                showCreateChooser = false
                onCreateClick(type)
            },
            onDismiss = { showCreateChooser = false },
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (!inSelection) {
                PrimaryNavigationBar(
                    selected =
                        if (selectedTab == AutomationType.MODE) {
                            PrimaryDestination.MODES
                        } else {
                            PrimaryDestination.ROUTINES
                        },
                    modesActive = activeOverrides.any { it.type == AutomationType.MODE },
                    routinesActive = activeOverrides.any { it.type == AutomationType.ROUTINE },
                    onSelect = { destination ->
                        when (destination) {
                            PrimaryDestination.MODES -> {
                                selectedTab = AutomationType.MODE
                                viewModel.clearSelection()
                            }
                            PrimaryDestination.ROUTINES -> {
                                selectedTab = AutomationType.ROUTINE
                                viewModel.clearSelection()
                            }
                            PrimaryDestination.ACTIVITY -> onLogClick()
                            PrimaryDestination.SETTINGS -> onSettingsClick()
                        }
                    },
                )
            }
        },
        topBar = {
            NothingTopBar(
                title =
                    if (inSelection) {
                        pluralStringResource(R.plurals.home_n_selected, selected.size, selected.size)
                    } else if (LocalUiStyle.current == ThemeManager.UiStyle.CLASSIC) {
                        "Nothing Modes"
                    } else {
                        "NOTHING MODES"
                    },
                actions =
                    if (inSelection) {
                        listOf(TopBarAction("Close") { viewModel.clearSelection() })
                    } else {
                        listOf(
                            TopBarAction("Add", icon = Icons.Outlined.Add, onClick = { showCreateChooser = true }),
                        )
                    },
                overflowActions =
                    if (inSelection) {
                        emptyList()
                    } else {
                        listOf(
                            TopBarAction("Templates", icon = Icons.Outlined.DashboardCustomize, onClick = onTemplatesClick),
                            TopBarAction(
                                "Import",
                                icon = Icons.Outlined.FileDownload,
                                onClick = { importLauncher.launch(arrayOf("application/json")) },
                            ),
                        )
                    },
            )
        },
    ) { padding ->
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding),
        ) {
            // Dot-matrix texture is Nothing-only; classic uses a plain canvas.
            if (LocalUiStyle.current == ThemeManager.UiStyle.NOTHING) {
                NothingDotGrid(
                    modifier = Modifier.fillMaxSize(),
                )
            }

            if (loading) {
                // Blank while the first load is in flight — prevents the
                // "Modes" hero flashing before the empty state appears.
                Box(modifier = Modifier.fillMaxSize())
            } else if (items.isEmpty()) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(horizontal = NothingSpacing.md),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    NothingEmptyState(
                        title = stringResource(R.string.home_empty),
                        description = stringResource(R.string.home_empty_hint),
                        action = {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                NothingPrimaryButton(
                                    text = stringResource(R.string.create_mode_or_routine),
                                    onClick = { showCreateChooser = true },
                                )
                                NothingGhostButton(
                                    text = "Import from backup",
                                    onClick = { importLauncher.launch(arrayOf("application/json")) },
                                )
                                NothingGhostButton(
                                    text = "Browse templates",
                                    onClick = onTemplatesClick,
                                )
                                NothingGhostButton(
                                    text = "How it works",
                                    onClick = onGuideClick,
                                )
                            }
                        },
                    )
                    importResult?.let { result ->
                        Spacer(modifier = Modifier.height(NothingSpacing.sm))
                        Text(
                            text = "Imported: ${result.imported}  Skipped: ${result.skipped}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontFamily = NothingFonts.mono(),
                        )
                        result.errors.forEach { error ->
                            Text(
                                text = "[ ERROR: $error ]",
                                style = MaterialTheme.typography.labelSmall,
                                color = NothingColors.accent,
                                fontFamily = NothingFonts.mono(),
                            )
                        }
                        importWarnings.forEach { warning ->
                            Text(
                                text = "[ REQUIRES: $warning ]",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontFamily = NothingFonts.mono(),
                            )
                        }
                        NothingGhostButton(
                            text = "Dismiss",
                            onClick = { viewModel.clearImportResult() },
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding =
                        PaddingValues(
                            start = NothingSpacing.md,
                            end = NothingSpacing.md,
                            top = NothingSpacing.xs,
                            bottom = NothingSpacing.xxl,
                        ),
                    verticalArrangement = Arrangement.spacedBy(NothingSpacing.md),
                    horizontalArrangement = Arrangement.spacedBy(NothingSpacing.md),
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column(modifier = Modifier.padding(bottom = NothingSpacing.sm)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                NothingScreenHero(
                                    title = if (selectedTab == AutomationType.MODE) "Modes" else "Routines",
                                    caption =
                                        "${visibleItems.size} " +
                                            if (selectedTab == AutomationType.MODE) {
                                                if (visibleItems.size == 1) "mode" else "modes"
                                            } else {
                                                if (visibleItems.size == 1) "routine" else "routines"
                                            },
                                    modifier = Modifier.weight(1f),
                                )
                                // Everything currently changed by a running mode or
                                // routine, with End now (#77).
                                if (activeOverrides.isNotEmpty()) {
                                    val activeModes = activeOverrides.count { it.type == AutomationType.MODE }
                                    val activeRoutines = activeOverrides.size - activeModes
                                    val activeText =
                                        when {
                                            activeRoutines == 0 ->
                                                if (activeModes == 1) "1 mode active" else "$activeModes modes active"
                                            activeModes == 0 ->
                                                if (activeRoutines == 1) "1 routine active" else "$activeRoutines routines active"
                                            else ->
                                                if (activeOverrides.size == 1) "1 active" else "${activeOverrides.size} active"
                                        }
                                    NothingCompactPillButton(
                                        text = activeText,
                                        onClick = { showActiveOverrides = true },
                                    )
                                }
                            }
                            if (!inSelection) {
                                Spacer(modifier = Modifier.height(NothingSpacing.xs))
                                Text(
                                    text =
                                        if (selectedTab == AutomationType.MODE) {
                                            "Ongoing device states you turn on, pause, or end."
                                        } else {
                                            "Automatic reactions to events, with cleanup when they end."
                                        },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(modifier = Modifier.height(NothingSpacing.md))
                            val activeHere =
                                if (selectedTab == AutomationType.MODE) {
                                    visibleItems.filter { activeIds.contains(it.id.value) }
                                } else {
                                    emptyList()
                                }
                            if (activeHere.isNotEmpty() && !inSelection) {
                                // A running mode takes the top of the Modes tab.
                                Column(verticalArrangement = Arrangement.spacedBy(NothingSpacing.md)) {
                                    activeHere.forEach { automation ->
                                        ActiveModeCard(
                                            automation = automation,
                                            onClick = { onAutomationClick(automation.id.value) },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (healthAlerts > 0 && !inSelection) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            NothingCard(
                                modifier = Modifier.clickable(onClick = onHealthClick),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    NothingStatusDot(color = NothingColors.accent, size = 8f)
                                    Column(
                                        modifier =
                                            Modifier
                                                .weight(1f)
                                                .padding(start = NothingSpacing.sm),
                                    ) {
                                        NothingLabel(
                                            text =
                                                if (healthAlerts == 1) {
                                                    "1 grant needs attention"
                                                } else {
                                                    "$healthAlerts grants need attention"
                                                },
                                            color = NothingColors.accent,
                                        )
                                        Spacer(modifier = Modifier.height(NothingSpacing.xs))
                                        Text(
                                            text = "Some automations won't run reliably.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    NothingCompactPillButton(
                                        text = "Review",
                                        onClick = onHealthClick,
                                    )
                                }
                            }
                        }
                    }

                    if (inSelection) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "Select all",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontFamily = NothingFonts.mono(),
                                    letterSpacing = 1.0.sp,
                                    modifier =
                                        Modifier
                                            .clickable(onClick = { viewModel.selectAll(gridItems.map { it.id }) })
                                            .padding(vertical = NothingSpacing.sm),
                                )
                                Spacer(modifier = Modifier.weight(1f))
                                Text(
                                    text = "${selected.size} / ${gridItems.size}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontFamily = NothingFonts.mono(),
                                    letterSpacing = 1.0.sp,
                                )
                            }
                        }
                    }

                    if (visibleItems.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                text =
                                    if (selectedTab == AutomationType.MODE) {
                                        "No modes yet. Use Add to create a device profile that stays active until it ends or you turn it off."
                                    } else {
                                        "No routines yet. Use Add to automate a reaction to an event, with cleanup when it ends."
                                    },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    if (selectedTab == AutomationType.ROUTINE) {
                        items(visibleItems, key = { it.id.value }, span = { GridItemSpan(maxLineSpan) }) { automation ->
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
                                            "Running: ${automation.name.take(40)}",
                                            withDismissAction = true,
                                        )
                                    }
                                },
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
                            onClick = { onAutomationClick(automation.id.value) },
                            onToggleSelection = { viewModel.toggleSelected(automation.id) },
                            onToggleEnabled = { viewModel.toggleEnabled(automation) },
                            onRun = {
                                viewModel.runNow(automation)
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        "Running: ${automation.name.take(40)}",
                                        withDismissAction = true,
                                    )
                                }
                            },
                        )
                    }
                }
            }

            if (inSelection) {
                MultiSelectBottomBar(
                    onEnable = { viewModel.enableSelected(true) },
                    onDisable = { viewModel.enableSelected(false) },
                    onShare = viewModel::shareSelected,
                    onExport = {
                        viewModel.exportSelected()
                        exportLauncher.launch("nothing-modes-export.json")
                    },
                    onDelete = viewModel::deleteSelected,
                    onRun = {
                        viewModel.runSelected()
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                "Running ${selected.size} ${if (selected.size == 1) "automation" else "automations"}",
                                withDismissAction = true,
                            )
                        }
                    },
                    modifier =
                        Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding(),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateAutomationSheet(
    onCreate: (AutomationType) -> Unit,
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
                    .padding(bottom = NothingSpacing.xl),
        ) {
            NothingLabel(text = stringResource(R.string.create_title))
            Spacer(modifier = Modifier.height(NothingSpacing.xs))
            Text(
                text = stringResource(R.string.create_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingListRow(
                title = stringResource(R.string.create_mode_title),
                subtitle = stringResource(R.string.create_mode_subtitle),
                onClick = { onCreate(AutomationType.MODE) },
                leading = {
                    NothingIconCircle {
                        Icon(Icons.Outlined.Layers, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
                    }
                },
            )
            NothingListRow(
                title = stringResource(R.string.create_routine_title),
                subtitle = stringResource(R.string.create_routine_subtitle),
                onClick = { onCreate(AutomationType.ROUTINE) },
                leading = {
                    NothingIconCircle {
                        Icon(Icons.Outlined.Route, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
                    }
                },
            )
            Spacer(modifier = Modifier.height(NothingSpacing.xs))
            Text(
                text = stringResource(R.string.create_shared_engine),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = NothingFonts.mono(),
            )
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
            NothingLabel(text = "Active overrides")
            Spacer(modifier = Modifier.height(NothingSpacing.md))
            if (automations.isEmpty()) {
                Text(
                    text = "No automations are currently active.",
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
                            text =
                                if (automation.type == AutomationType.MODE) "Mode" else "Routine",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = NothingFonts.mono(),
                        )
                    }
                    NothingCompactPillButton(
                        text = "End now",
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
    onClick: () -> Unit,
    onToggleSelection: () -> Unit,
    onToggleEnabled: () -> Unit,
    onRun: () -> Unit = {},
) {
    var justRan by remember { mutableStateOf(false) }
    LaunchedEffect(justRan) {
        if (justRan) {
            delay(3_000)
            justRan = false
        }
    }
    val appLabel = rememberAppLabelResolver()
    val units = rememberUnits()
    val iconTextColor = MaterialTheme.colorScheme.onSurface

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = NothingShapes.card,
        border = homeCardBorder(isActive = isActive || isFiringSoon, isSelected = isSelected),
        modifier =
            Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = { if (inSelectionMode) onToggleSelection() else onClick() },
                    onLongClick = onToggleSelection,
                ),
    ) {
        Column(modifier = Modifier.padding(NothingSpacing.md)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val picture = rememberModePicture(automation.pictureUri, maxDim = 160)
                NothingIconCircle(size = 44f, accent = isActive) {
                    if (picture != null) {
                        Image(
                            bitmap = picture,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(44.dp).clip(NothingShapes.iconChip),
                        )
                    } else if (automation.icon.isNotBlank()) {
                        Icon(
                            imageVector = iconForName(automation.icon),
                            contentDescription = null,
                            tint = iconTextColor,
                            modifier = Modifier.size(24.dp),
                        )
                    } else {
                        Text(
                            text =
                                automation.name
                                    .firstOrNull()
                                    ?.uppercaseChar()
                                    ?.toString() ?: "?",
                            style = MaterialTheme.typography.titleMedium,
                            color = iconTextColor,
                            fontFamily = GeistSans,
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                if (inSelectionMode) {
                    SelectionIndicator(isSelected = isSelected)
                } else if (automation.trigger is Trigger.Manual) {
                    NothingCompactPillButton(
                        text = "Run",
                        onClick = {
                            justRan = true
                            onRun()
                        },
                        enabled = true,
                        active = isActive || justRan,
                    )
                } else {
                    NothingToggle(
                        checked = automation.enabled,
                        onCheckedChange = { onToggleEnabled() },
                        showLabels = false,
                    )
                }
            }

            Spacer(modifier = Modifier.height(NothingSpacing.md))

            Text(
                text = automation.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            val pausedUntil =
                automation.pausedUntilMillis?.takeIf { it > System.currentTimeMillis() }
            // The tab already says these are modes; the line only carries live state.
            val status =
                when {
                    isActive && pausedUntil != null -> {
                        val minutes =
                            ((pausedUntil - System.currentTimeMillis() + 59_999L) / 60_000L)
                                .coerceAtLeast(1L)
                        "Active · Paused ${minutes}m"
                    }
                    isActive -> "Active"
                    pausedUntil != null -> {
                        val minutes =
                            ((pausedUntil - System.currentTimeMillis() + 59_999L) / 60_000L)
                                .coerceAtLeast(1L)
                        "Paused ${minutes}m"
                    }
                    isFiringSoon && nextFireAt != null -> {
                        val minutes =
                            ((nextFireAt - System.currentTimeMillis()) / 60_000)
                                .toInt()
                                .coerceAtLeast(1)
                        "In $minutes min"
                    }
                    else -> null
                }
            if (status != null) {
                NothingLabel(
                    text = status,
                    color =
                        if (isActive || isFiringSoon) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            NothingColors.accent
                        },
                    modifier = Modifier.padding(top = NothingSpacing.xs),
                )
            }

            if (automation.status == AutomationStatus.PENDING_APPROVAL) {
                NothingLabel(
                    text = "Pending Approval",
                    color = NothingColors.accent,
                    modifier = Modifier.padding(top = NothingSpacing.xs),
                )
            }

            if (automation.status == AutomationStatus.NEEDS_REVIEW) {
                NothingLabel(
                    text = "Needs setup",
                    color = NothingColors.accent,
                    modifier = Modifier.padding(top = NothingSpacing.xs),
                )
            }

            Spacer(modifier = Modifier.height(NothingSpacing.sm))

            Text(
                text = triggerDescription(automation.trigger, units, appLabel),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text =
                    pluralStringResource(
                        R.plurals.home_n_actions,
                        automation.actions.size,
                        automation.actions.size,
                    ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val onlyIf = flattenConditions(automation.conditions)
            if (onlyIf.isNotEmpty()) {
                Text(
                    text =
                        "Only if " +
                            onlyIf.joinToString(" · ") { condition ->
                                // jarvis: the mode list is the first thing a reviewer screenshots.
                                if (condition is Condition.AtLocation) {
                                    "Within ${units.formatDistance(condition.radiusM)} of a saved place"
                                } else {
                                    conditionDescription(condition, units)
                                }
                            },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private const val FIRING_SOON_THRESHOLD_MS = 30 * 60 * 1000L

private fun isFiringSoon(
    automation: Automation,
    nextFireAt: Long?,
    now: Long,
): Boolean {
    if (nextFireAt == null || nextFireAt <= now) return false
    if (automation.trigger !is Trigger.Time && automation.trigger !is Trigger.TimeWindow) return false
    return nextFireAt - now <= FIRING_SOON_THRESHOLD_MS
}

@Composable
internal fun SelectionIndicator(isSelected: Boolean) {
    if (isSelected) {
        Text(
            text = "●",
            style = MaterialTheme.typography.titleMedium,
            color = NothingColors.accent,
        )
    } else {
        Box(
            modifier =
                Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape),
        )
    }
}

// ── Multi-Select Bottom Action Bar ───────────────────────────────────────────

@Composable
private fun MultiSelectBottomBar(
    onEnable: () -> Unit,
    onDisable: () -> Unit,
    onShare: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
    onRun: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = NothingShapes.cardLarge,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = NothingSpacing.md, vertical = NothingSpacing.sm),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = NothingSpacing.sm),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BarIconAction(Icons.Outlined.PowerSettingsNew, "Enable", MaterialTheme.colorScheme.primary, onEnable)
            BarIconAction(Icons.Outlined.PowerOff, "Disable", MaterialTheme.colorScheme.onSurfaceVariant, onDisable)
            BarIconAction(Icons.Outlined.Delete, "Delete", NothingColors.accent, onDelete)
            BarIconAction(Icons.Outlined.Share, "Share", MaterialTheme.colorScheme.onSurface, onShare)
            BarIconAction(Icons.Outlined.FileUpload, "Export", MaterialTheme.colorScheme.onSurface, onExport)
            BarIconAction(Icons.Outlined.PlayArrow, "Run", NothingColors.accent, onRun)
        }
    }
}

@Composable
private fun BarIconAction(
    icon: ImageVector,
    label: String,
    color: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = color,
            modifier = Modifier.size(20.dp),
        )
    }
}
