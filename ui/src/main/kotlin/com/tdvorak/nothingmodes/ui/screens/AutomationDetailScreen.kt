package com.tdvorak.nothingmodes.ui.screens

import android.content.Context
import android.content.Intent
import android.media.ThumbnailUtils
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tdvorak.nothingmodes.automation.lifecycle.AutomationService
import com.tdvorak.nothingmodes.automation.lifecycle.ModeControlMath
import com.tdvorak.nothingmodes.automation.lifecycle.startForegroundServiceSafely
import com.tdvorak.nothingmodes.automation.quickactions.RunShortcutActivity
import com.tdvorak.nothingmodes.capabilities.CapabilitiesCache
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationStatus
import com.tdvorak.nothingmodes.engine.model.AutomationType
import com.tdvorak.nothingmodes.engine.model.CapabilityRequirements
import com.tdvorak.nothingmodes.data.community.CommunityApi
import com.tdvorak.nothingmodes.engine.model.EngineJson
import com.tdvorak.nothingmodes.engine.model.actionDescription
import com.tdvorak.nothingmodes.engine.model.affectedSettings
import com.tdvorak.nothingmodes.engine.model.canRestore
import com.tdvorak.nothingmodes.engine.model.hasStateLifecycle
import com.tdvorak.nothingmodes.engine.model.supportsRestore
import com.tdvorak.nothingmodes.engine.runtime.AutomationStore
import com.tdvorak.nothingmodes.engine.runtime.ImportExportService
import com.tdvorak.nothingmodes.ui.prefs.CreatorPreferences
import com.tdvorak.nothingmodes.ui.theme.NothingCardLarge
import com.tdvorak.nothingmodes.ui.theme.NothingColors
import com.tdvorak.nothingmodes.ui.theme.NothingCompactPillButton
import com.tdvorak.nothingmodes.ui.theme.NothingDivider
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingIconCircle
import com.tdvorak.nothingmodes.ui.theme.NothingListRow
import com.tdvorak.nothingmodes.ui.theme.NothingPillButton
import com.tdvorak.nothingmodes.ui.theme.NothingSectionHeader
import com.tdvorak.nothingmodes.ui.theme.NothingShapes
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing
import com.tdvorak.nothingmodes.ui.theme.NothingStatusDot
import com.tdvorak.nothingmodes.ui.theme.NothingToggle
import com.tdvorak.nothingmodes.ui.theme.NothingTopBar
import com.tdvorak.nothingmodes.ui.theme.TopBarAction
import com.tdvorak.nothingmodes.ui.util.PermissionHealth
import com.tdvorak.nothingmodes.ui.util.decodeSampledBitmap
import com.tdvorak.nothingmodes.ui.util.isFailing
import com.tdvorak.nothingmodes.ui.util.permissionHealth
import com.tdvorak.nothingmodes.ui.util.rememberModePicture
import com.tdvorak.nothingmodes.ui.util.rememberUnits
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import java.io.File
import javax.inject.Inject

@HiltViewModel
class AutomationDetailViewModel
    @Inject
    constructor(
        @dagger.hilt.android.qualifiers.ApplicationContext private val context: Context,
        private val store: AutomationStore,
        db: com.tdvorak.nothingmodes.data.NothingModesDatabase,
        private val modeActivationProvider: com.tdvorak.nothingmodes.engine.runtime.ModeActivationProvider,
    ) : ViewModel() {
        private val _automation = MutableStateFlow<Automation?>(null)
        val automation: StateFlow<Automation?> = _automation.asStateFlow()

        private val auditDao = db.auditDao()
        private val scheduledTimeAlarmDao = db.scheduledTimeAlarmDao()

        private val _nextFireAt = MutableStateFlow<Long?>(null)
        val nextFireAt: StateFlow<Long?> = _nextFireAt.asStateFlow()

        private val _missingGrants = MutableStateFlow<List<PermissionHealth>>(emptyList())
        val missingGrants: StateFlow<List<PermissionHealth>> = _missingGrants.asStateFlow()

        private val _recentEvents = MutableStateFlow<List<AuditEntry>>(emptyList())
        val recentEvents: StateFlow<List<AuditEntry>> = _recentEvents.asStateFlow()

        /** True while this mode is running — drives the in-app quick controls. */
        private val _isActive = MutableStateFlow(false)
        val isActive: StateFlow<Boolean> = _isActive.asStateFlow()

        private fun refreshActive(id: String) {
            viewModelScope.launch {
                _isActive.value = runCatching { modeActivationProvider.activeModeIds().contains(id) }.getOrDefault(false)
            }
        }

        /** In-app twin of the controls notification's END NOW: tear down, stay armed. */
        fun endNow() {
            val current = _automation.value ?: return
            _isActive.value = false
            controlIntent(AutomationService.ACTION_MODE_END_NOW, current)
        }

        /** In-app twin of PAUSE RUNS. `minutes == null` pauses for the rest of today. */
        fun pauseRuns(minutes: Int?) {
            val current = _automation.value ?: return
            _automation.value =
                current.copy(
                    pausedUntilMillis =
                        ModeControlMath.pauseInputUntilMillis(
                            minutes,
                            current.pausedUntilMillis,
                            System.currentTimeMillis(),
                            java.time.ZoneId.systemDefault(),
                        ),
                )
            controlIntent(AutomationService.ACTION_MODE_PAUSE, current) {
                putExtra(AutomationService.EXTRA_PAUSE_INPUT, minutes?.toString().orEmpty())
            }
        }

        /** In-app twin of STOP: end the running mode and disable it. */
        fun stop() {
            val current = _automation.value ?: return
            _isActive.value = false
            _automation.value = current.copy(enabled = false)
            controlIntent(AutomationService.ACTION_MODE_STOP, current)
        }

        fun runNow() {
            val current = _automation.value ?: return
            val intent =
                Intent(context, AutomationService::class.java).apply {
                    action = AutomationService.ACTION_MANUAL
                    putExtra(AutomationService.EXTRA_MANUAL_ID, current.id.value)
                }
            context.startForegroundServiceSafely(intent)
            viewModelScope.launch {
                delay(1_500)
                refreshActive(current.id.value)
            }
        }

        /**
         * Asks the launcher to pin a one-tap shortcut that runs this mode
         * (#77). Uses the mode's picture as the icon when it has one.
         */
        fun pinShortcut() {
            val current = _automation.value ?: return
            if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
                Toast.makeText(context, "Your launcher does not support pinned shortcuts", Toast.LENGTH_SHORT).show()
                return
            }
            viewModelScope.launch {
                val picture =
                    withContext(Dispatchers.IO) {
                        current.pictureUri.takeIf { it.isNotBlank() }?.let { uri ->
                            runCatching {
                                decodeSampledBitmap(context.contentResolver, Uri.parse(uri), SHORTCUT_ICON_PX)
                                    ?.let { ThumbnailUtils.extractThumbnail(it, SHORTCUT_ICON_PX, SHORTCUT_ICON_PX) }
                            }.getOrNull()
                        }
                    }
                val run =
                    Intent(RunShortcutActivity.ACTION_RUN)
                        .setClass(context, RunShortcutActivity::class.java)
                        .putExtra(RunShortcutActivity.EXTRA_AUTOMATION_ID, current.id.value)
                val shortcut =
                    ShortcutInfoCompat
                        .Builder(context, "mode_${current.id.value}")
                        .setShortLabel(current.name.ifBlank { "Mode" }.take(24))
                        .setLongLabel("Run ${current.name}".take(48))
                        .setIcon(
                            picture?.let(IconCompat::createWithBitmap)
                                ?: IconCompat.createWithResource(context, context.applicationInfo.icon),
                        ).setIntent(run)
                        .build()
                ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
            }
        }

        fun setEnabled(enabled: Boolean) {
            val current = _automation.value ?: return
            val updated = current.copy(enabled = enabled)
            _automation.value = updated
            viewModelScope.launch { store.save(updated) }
        }

        /** Clears an active pause — automatic fires resume at once. The
         *  service owns the notification state; the local copy is optimistic. */
        fun resume() {
            val current = _automation.value ?: return
            val updated = current.copy(pausedUntilMillis = null)
            _automation.value = updated
            viewModelScope.launch { store.save(updated) }
            controlIntent(AutomationService.ACTION_MODE_RESUME, current)
        }

        /** Move the pause deadline. Positive values stack; negative values
         *  shorten it and may resume immediately. */
        fun adjustPause(deltaMinutes: Int) {
            val current = _automation.value ?: return
            val updatedUntil =
                ModeControlMath.adjustPauseUntilMillis(
                    current.pausedUntilMillis,
                    deltaMinutes,
                    System.currentTimeMillis(),
                )
            _automation.value = current.copy(pausedUntilMillis = updatedUntil)
            controlIntent(AutomationService.ACTION_MODE_PAUSE_ADJUST, current) {
                putExtra(AutomationService.EXTRA_PAUSE_DELTA_MINUTES, deltaMinutes)
            }
        }

        private fun controlIntent(
            action: String,
            automation: Automation,
            configure: Intent.() -> Unit = {},
        ) {
            val intent =
                Intent(context, AutomationService::class.java).apply {
                    this.action = action
                    putExtra(AutomationService.EXTRA_MANUAL_ID, automation.id.value)
                    configure()
                }
            context.startForegroundServiceSafely(intent)
        }

        /** Pauses until just past the next scheduled fire — skips exactly one run. */
        fun skipNext() {
            val current = _automation.value ?: return
            val next = _nextFireAt.value ?: return
            val until = next + 60_000L
            val updated = current.copy(pausedUntilMillis = until)
            _automation.value = updated
            viewModelScope.launch { store.save(updated) }
            controlIntent(AutomationService.ACTION_MODE_PAUSE_SET, current) {
                putExtra(AutomationService.EXTRA_PAUSE_UNTIL, until)
            }
        }

        fun load(id: String) {
            viewModelScope.launch {
                _automation.value =
                    store.get(
                        com.tdvorak.nothingmodes.engine.model
                            .AutomationId(id),
                    )
                _nextFireAt.value = scheduledTimeAlarmDao.getNextStart(id)?.wakeAtMillis
                refreshActive(id)
                _automation.value?.let { automation ->
                    runCatching {
                        _missingGrants.value =
                            permissionHealth(
                                context,
                                CapabilitiesCache.refresh(context),
                                listOf(automation),
                            ).filter { it.isFailing }
                    }
                }
            }
            viewModelScope.launch {
                auditDao.observeForAutomation(id, limit = 6).collect { entities ->
                    _recentEvents.value =
                        entities.map {
                            AuditEntry(
                                automationId = it.automationId,
                                kind = it.kind,
                                timestamp = it.atMillis,
                                detail = it.detail,
                                latencyMillis = it.latencyMillis,
                            )
                        }
                }
            }
        }

        /** Shares the mode as a downloadable .json file via FileProvider. */
        fun share() {
            val current = _automation.value ?: return
            viewModelScope.launch {
                runCatching {
                    val appVersion =
                        runCatching {
                            context.packageManager.getPackageInfo(context.packageName, 0).versionName
                        }.getOrNull().orEmpty()
                    val creator = CreatorPreferences(context).get()
                    val export =
                        com.tdvorak.nothingmodes.engine.runtime
                            .ImportExportService(store, appVersion)
                            .export(listOf(current.id), creator)
                    val dir = File(context.cacheDir, "mode_exports").apply { mkdirs() }
                    val safeName = current.name.replace(Regex("[^A-Za-z0-9._-]+"), "_").ifBlank { "mode" }
                    val file = File(dir, "$safeName.nothingmode.json")
                    file.writeText(export.json)
                    val uri =
                        FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            file,
                        )
                    val share =
                        Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            putExtra(Intent.EXTRA_SUBJECT, "Nothing Modes automation: ${current.name}")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                    val chooser = Intent.createChooser(share, "Save or share automation file")
                    chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(chooser)
                }.onFailure {
                    Toast.makeText(context, "Share failed: ${it.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }

        val creatorProfile = CreatorPreferences(context)

        private val _shareOpen = MutableStateFlow(false)
        val shareOpen: StateFlow<Boolean> = _shareOpen.asStateFlow()

        private val _sharing = MutableStateFlow(false)
        val sharing: StateFlow<Boolean> = _sharing.asStateFlow()

        private val _shareResult = MutableStateFlow<CommunityApi.SubmitResult?>(null)
        val shareResult: StateFlow<CommunityApi.SubmitResult?> = _shareResult.asStateFlow()

        fun stageShare() {
            _shareResult.value = null
            _shareOpen.value = true
        }

        fun dismissShare() {
            _shareOpen.value = false
            _shareResult.value = null
        }

        /**
         * Push this mode to the public catalog — POSTs an export bundle to
         * the website's /api/share (queues for admin review) and keeps a
         * local copy in "My templates" once accepted into the queue.
         */
        fun publish(
            title: String,
            description: String,
            handle: String,
            email: String,
            github: String,
        ) {
            val current = _automation.value ?: return
            viewModelScope.launch {
                _sharing.value = true
                try {
                    val appVersion =
                        runCatching {
                            context.packageManager.getPackageInfo(context.packageName, 0).versionName
                        }.getOrNull().orEmpty()
                    val export =
                        ImportExportService(store, appVersion)
                            .export(listOf(current.id), creatorProfile.get())
                    val payload = EngineJson.json.parseToJsonElement(export.json)
                    val result =
                        CommunityApi.submit(
                            type = "template",
                            title = title,
                            description = description,
                            handle = handle,
                            email = email,
                            github = github,
                            payload = payload,
                        )
                    _shareResult.value = result
                    if (result is CommunityApi.SubmitResult.Queued) {
                        saveAsTemplate()
                    }
                } catch (e: Exception) {
                    _shareResult.value =
                        CommunityApi.SubmitResult.Failed(e.message ?: "submit failed")
                }
                _sharing.value = false
            }
        }

        /** Save this automation into the local "My templates" collection. */
        fun saveAsTemplate() {
            val current = _automation.value ?: return
            viewModelScope.launch {
                runCatching {
                    val dir = File(context.filesDir, "user_templates").apply { mkdirs() }
                    val template =
                        com.tdvorak.nothingmodes.engine.model.UserTemplate(
                            id = current.id.value,
                            name = current.name,
                            automations = listOf(current),
                        )
                    File(dir, "${template.id}.json")
                        .writeText(
                            com.tdvorak.nothingmodes.engine.model.EngineJson.json
                                .encodeToString(
                                    com.tdvorak.nothingmodes.engine.model.UserTemplate
                                        .serializer(),
                                    template,
                                ),
                        )
                }.onSuccess {
                    Toast.makeText(context, "Saved to My templates", Toast.LENGTH_SHORT).show()
                }.onFailure {
                    Toast.makeText(context, "Save failed: ${it.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }

        fun delete(onDeleted: () -> Unit) {
            val current = _automation.value ?: return
            viewModelScope.launch {
                store.delete(current.id)
                onDeleted()
            }
        }

        fun duplicate(onDuplicated: () -> Unit) {
            val current = _automation.value ?: return
            viewModelScope.launch {
                val copy =
                    current.copy(
                        id =
                            com.tdvorak.nothingmodes.engine.model.AutomationId(
                                "${current.id.value}-copy-${System.currentTimeMillis()}",
                            ),
                        name = "${current.name} (copy)",
                        enabled = false,
                    )
                store.save(copy)
                onDuplicated()
            }
        }
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutomationDetailScreen(
    automationId: String,
    onBack: () -> Unit,
    onEdit: () -> Unit = {},
    onGraph: () -> Unit = {},
    viewModel: AutomationDetailViewModel = hiltViewModel(),
) {
    LaunchedEffect(automationId) { viewModel.load(automationId) }
    val automation by viewModel.automation.collectAsState()
    val shareOpen by viewModel.shareOpen.collectAsState()
    val sharing by viewModel.sharing.collectAsState()
    val shareResult by viewModel.shareResult.collectAsState()
    val recentEvents by viewModel.recentEvents.collectAsState()
    val missingGrants by viewModel.missingGrants.collectAsState()
    val isActive by viewModel.isActive.collectAsState()
    val nextFireAt =
        viewModel.nextFireAt.collectAsState().value
            ?.takeIf { it > System.currentTimeMillis() }
    val context = androidx.compose.ui.platform.LocalContext.current
    var detailAction by remember { mutableStateOf<com.tdvorak.nothingmodes.engine.model.Action?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    var reportContext by remember { mutableStateOf<String?>(null) }
    val appLabel = rememberAppLabelResolver()
    val appIconResolver = rememberAppIconResolver()
    val units = rememberUnits()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            NothingTopBar(
                title = if (automation?.type == AutomationType.ROUTINE) "Routine" else "Mode",
                onBack = onBack,
                actions =
                    listOf(
                        TopBarAction("Run", icon = Icons.Outlined.PlayArrow, accent = true, onClick = { viewModel.runNow() }),
                        TopBarAction("Edit", icon = Icons.Outlined.Edit, onClick = onEdit),
                    ),
                overflowActions =
                    listOf(
                        TopBarAction("Graph", icon = Icons.Filled.AccountTree, onClick = onGraph),
                        TopBarAction("Share", icon = Icons.Filled.Share, onClick = { viewModel.share() }),
                        TopBarAction("Copy", icon = Icons.Filled.ContentCopy, onClick = { viewModel.duplicate(onBack) }),
                        TopBarAction("Home screen", icon = Icons.AutoMirrored.Filled.AddToHomeScreen, onClick = { viewModel.pinShortcut() }),
                        TopBarAction("Delete", icon = Icons.Filled.Delete, accent = true, onClick = { confirmDelete = true }),
                    ),
            )
        },
    ) { padding ->
        val data = automation
        if (data == null) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    "Loading…",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = NothingSpacing.md),
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
                val pausedDeadline = data.pausedUntilMillis
                LaunchedEffect(pausedDeadline) {
                    while (pausedDeadline != null && pausedDeadline > System.currentTimeMillis()) {
                        nowMillis = System.currentTimeMillis()
                        delay(1_000)
                    }
                    nowMillis = System.currentTimeMillis()
                }
                val pausedUntil = data.pausedUntilMillis?.takeIf { it > nowMillis }
                val statusText =
                    when {
                        !data.enabled -> "Off"
                        isActive -> "Active"
                        pausedUntil != null -> "Paused"
                        else ->
                            when (data.status) {
                                AutomationStatus.ARMED -> "On"
                                AutomationStatus.DISABLED -> "Off"
                                AutomationStatus.PENDING_APPROVAL -> "Pending review"
                                AutomationStatus.NEEDS_REVIEW -> "Needs review"
                            }
                    }
                val statusColor =
                    if (!data.enabled) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        when (data.status) {
                            AutomationStatus.ARMED -> if (isActive) NothingColors.accent else MaterialTheme.colorScheme.primary
                            AutomationStatus.DISABLED -> MaterialTheme.colorScheme.onSurfaceVariant
                            AutomationStatus.PENDING_APPROVAL -> NothingColors.accent
                            AutomationStatus.NEEDS_REVIEW -> NothingColors.accent
                        }
                    }

                NothingCardLarge(
                    modifier = Modifier.padding(top = NothingSpacing.lg),
                ) {
                    val picture = rememberModePicture(data.pictureUri, maxDim = 1080)
                    val typeLabel = if (data.type == AutomationType.ROUTINE) "Routine" else "Mode"
                    if (picture != null) {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(196.dp)
                                    .clip(NothingShapes.card),
                        ) {
                            Image(
                                bitmap = picture,
                                contentDescription = null,
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                0f to Color.Transparent,
                                                0.45f to Color.Black.copy(alpha = 0.08f),
                                                1f to Color.Black.copy(alpha = 0.74f),
                                            ),
                                        ),
                            )
                            Box(
                                modifier =
                                    Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(NothingSpacing.md)
                                        .clip(NothingShapes.pill)
                                        .background(Color.Black.copy(alpha = 0.42f))
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                            ) {
                                NothingToggle(
                                    checked = data.enabled,
                                    onCheckedChange = viewModel::setEnabled,
                                    showLabels = false,
                                )
                            }
                            Column(
                                modifier =
                                    Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(NothingSpacing.lg),
                            ) {
                                Text(
                                    text = data.name,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White,
                                    fontFamily = NothingFonts.sans(),
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Spacer(modifier = Modifier.height(NothingSpacing.xs))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    NothingStatusDot(color = statusColor, size = 6f)
                                    Spacer(modifier = Modifier.width(NothingSpacing.sm))
                                    Text(
                                        text = "$typeLabel · $statusText",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.86f),
                                        fontFamily = NothingFonts.mono(),
                                    )
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            NothingIconCircle(size = 52f) {
                                Text(
                                    text =
                                        data.name
                                            .firstOrNull()
                                            ?.uppercaseChar()
                                            ?.toString() ?: "?",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontFamily = NothingFonts.mono(),
                                )
                            }
                            Spacer(modifier = Modifier.width(NothingSpacing.md))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = data.name,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontFamily = NothingFonts.sans(),
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Spacer(modifier = Modifier.height(NothingSpacing.xs))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    NothingStatusDot(color = statusColor, size = 6f)
                                    Spacer(modifier = Modifier.width(NothingSpacing.sm))
                                    Text(
                                        text = "$typeLabel · $statusText",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontFamily = NothingFonts.mono(),
                                    )
                                }
                            }
                            NothingToggle(
                                checked = data.enabled,
                                onCheckedChange = viewModel::setEnabled,
                                showLabels = false,
                            )
                        }
                    }

                    if (!data.enabled) {
                        Spacer(modifier = Modifier.height(NothingSpacing.md))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            NothingStatusDot(color = NothingColors.accent, size = 6f)
                            Spacer(modifier = Modifier.width(NothingSpacing.sm))
                            Text(
                                text =
                                    if (data.status == AutomationStatus.NEEDS_REVIEW) {
                                        "Setup required — this shared template had private values removed. Fill them in, then enable."
                                    } else {
                                        "Disabled — open the editor to enable."
                                    },
                                style = MaterialTheme.typography.bodySmall,
                                color = NothingColors.accent,
                                fontFamily = NothingFonts.mono(),
                            )
                        }
                    }

                    if (data.enabled && pausedUntil != null) {
                        Spacer(modifier = Modifier.height(NothingSpacing.md))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            NothingStatusDot(color = NothingColors.accent, size = 6f)
                            Spacer(modifier = Modifier.width(NothingSpacing.sm))
                            Text(
                                text =
                                    "Paused — ${formatPauseRemaining(pausedUntil - nowMillis)} left · " +
                                        "automatic runs resume ${formatPauseEnd(pausedUntil)}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = NothingColors.accent,
                                fontFamily = NothingFonts.mono(),
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(modifier = Modifier.width(NothingSpacing.sm))
                            NothingCompactPillButton(
                                text = "Resume",
                                onClick = { viewModel.resume() },
                            )
                        }
                        Spacer(modifier = Modifier.height(NothingSpacing.sm))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(NothingSpacing.xs),
                        ) {
                            NothingCompactPillButton(
                                text = "-5m",
                                onClick = { viewModel.adjustPause(-5) },
                                modifier = Modifier.weight(1f),
                            )
                            NothingCompactPillButton(
                                text = "-1m",
                                onClick = { viewModel.adjustPause(-1) },
                                modifier = Modifier.weight(1f),
                            )
                            NothingCompactPillButton(
                                text = "+1m",
                                onClick = { viewModel.adjustPause(1) },
                                modifier = Modifier.weight(1f),
                            )
                            NothingCompactPillButton(
                                text = "+5m",
                                onClick = { viewModel.adjustPause(5) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    if (data.enabled && pausedUntil == null && nextFireAt != null) {
                        Spacer(modifier = Modifier.height(NothingSpacing.md))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            NothingStatusDot(color = MaterialTheme.colorScheme.onSurfaceVariant, size = 6f)
                            Spacer(modifier = Modifier.width(NothingSpacing.sm))
                            Text(
                                text = "Next run ${formatPauseEnd(nextFireAt!!)}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontFamily = NothingFonts.mono(),
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(modifier = Modifier.width(NothingSpacing.sm))
                            NothingCompactPillButton(
                                text = "Skip",
                                onClick = { viewModel.skipNext() },
                            )
                        }
                    }

                    // In-app quick controls — the same actions as the optional
                    // "Quick controls" notification, available without it.
                    if (data.enabled && (isActive || pausedUntil == null)) {
                        Spacer(modifier = Modifier.height(NothingSpacing.md))
                        Text(
                            text = "Quick controls",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.xs))
                        QuickControlsRow(
                            isActive = isActive,
                            canPause = pausedUntil == null,
                            onEndNow = viewModel::endNow,
                            onPause = viewModel::pauseRuns,
                            onStop = viewModel::stop,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(NothingSpacing.xl))

                NothingCardLarge {
                    NothingSectionHeader(text = "If")
                    NothingListRow(
                        title = triggerDescription(data.trigger, units, appLabel),
                        subtitle = "Tap to reconfigure",
                        onClick = onEdit,
                        leading = {
                            NothingIconCircle(size = 44f, accent = true) {
                                val iconBitmap = appPackageOf(data.trigger)?.let(appIconResolver)
                                if (iconBitmap != null) {
                                    Image(
                                        bitmap = iconBitmap,
                                        contentDescription = null,
                                        modifier = Modifier.size(22.dp),
                                    )
                                } else {
                                    Icon(
                                        imageVector = iconForTrigger(data.trigger),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        },
                    )

                    NothingSectionHeader(text = "Only if")
                    val conditionRows = flattenConditions(data.conditions)
                    if (conditionRows.isEmpty()) {
                        NothingDivider()
                        Text(
                            text = "Always — no extra conditions",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = NothingSpacing.md),
                        )
                    } else {
                        conditionRows.forEach { condition ->
                            NothingDivider()
                            NothingListRow(
                                title = conditionDescription(condition, units),
                                subtitle = "Must hold while it runs",
                                onClick = onEdit,
                                leading = {
                                    NothingIconCircle(size = 40f) {
                                        val iconBitmap = appPackageOf(condition)?.let(appIconResolver)
                                        if (iconBitmap != null) {
                                            Image(
                                                bitmap = iconBitmap,
                                                contentDescription = null,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        } else {
                                            Icon(
                                                imageVector = iconForCondition(condition),
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                },
                            )
                        }
                    }

                    NothingSectionHeader(text = "Then")
                    if (data.actions.isEmpty()) {
                        NothingDivider()
                        Text(
                            text = "No actions configured",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = NothingSpacing.md),
                        )
                    } else {
                        data.actions.forEach { action ->
                            NothingDivider()
                            NothingListRow(
                                title = actionDescriptionWithGate(action, units),
                                subtitle = actionFeatureDescription(action) ?: "Tap for details",
                                onClick = { detailAction = action },
                                leading = {
                                    NothingIconCircle(size = 40f) {
                                        val iconBitmap = appPackageOf(action)?.let(appIconResolver)
                                        if (iconBitmap != null) {
                                            Image(
                                                bitmap = iconBitmap,
                                                contentDescription = null,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        } else {
                                            Icon(
                                                imageVector = iconForAction(action),
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                },
                            )
                        }
                    }

                    // Imported modes can carry endActions on non-lifecycle
                    // triggers (e.g. a Manual MODE stopped via disable) — show
                    // them whenever there is something to display.
                    if (data.trigger.hasStateLifecycle || data.endActions.isNotEmpty()) {
                        val restorable = data.actions.filter { it.canRestore }
                        if (restorable.isNotEmpty() || data.endActions.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(NothingSpacing.md))
                            NothingSectionHeader(text = "When it ends")
                            restorable.forEach { action ->
                                val endAction =
                                    data.endActions.firstOrNull {
                                        (it.affectedSettings intersect action.affectedSettings).isNotEmpty()
                                    }
                                val modeValue = actionDescriptionWithGate(action, units)
                                val featureName = modeValue.substringBefore(':')
                                val (title, subtitle) =
                                    when {
                                        endAction != null ->
                                            actionDescriptionWithGate(endAction, units) to "While active: $modeValue"
                                        action.supportsRestore ->
                                            "$featureName: reverts to previous value" to
                                                "While active: $modeValue"
                                        else ->
                                            "$featureName: keeps the new value" to
                                                "While active: $modeValue"
                                    }
                                NothingDivider()
                                NothingListRow(
                                    title = title,
                                    subtitle = subtitle,
                                    onClick = onEdit,
                                    leading = {
                                        NothingIconCircle(size = 40f) {
                                            Icon(
                                                imageVector = iconForAction(action),
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    },
                                )
                            }
                            data.endActions.forEach { endAction ->
                                val claimed =
                                    data.actions.any {
                                        it.canRestore &&
                                            (it.affectedSettings intersect endAction.affectedSettings).isNotEmpty()
                                    }
                                if (!claimed) {
                                    NothingDivider()
                                    NothingListRow(
                                        title = actionDescriptionWithGate(endAction, units),
                                        subtitle = "Runs when it ends",
                                        onClick = onEdit,
                                        leading = {
                                            NothingIconCircle(size = 40f) {
                                                Icon(
                                                    imageVector = iconForAction(endAction),
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                // Why it may not fire — a verdict folded from current
                // state, missing grants, and the last blocking audit row.
                // The pause and disabled gates never write audit entries,
                // so this card is the only place those skips surface.
                run {
                    val blocker = recentEvents.firstOrNull { isReportableAuditEvent(it.kind, it.detail) }
                    val verdict: String
                    val verdictDetail: String?
                    val problem: Boolean
                    when {
                        !data.enabled -> {
                            verdict = "Disabled"
                            verdictDetail = "It will not run until you enable it."
                            problem = true
                        }
                        pausedUntil != null -> {
                            verdict = "Paused ${formatPauseEnd(pausedUntil)}"
                            verdictDetail = "Automatic runs are skipped until then."
                            problem = true
                        }
                        missingGrants.isNotEmpty() -> {
                            verdict = "Missing grant"
                            verdictDetail = "Required by this automation's trigger or actions."
                            problem = true
                        }
                        blocker != null -> {
                            verdict = "Last run blocked"
                            verdictDetail =
                                auditKindLabel(blocker.kind, blocker.detail) +
                                    (if (blocker.detail.isNotEmpty()) " - ${blocker.detail}" else "") +
                                    " - ${units.formatTimestamp(blocker.timestamp)}"
                            problem = true
                        }
                        recentEvents.isEmpty() -> {
                            verdict = "No trigger seen"
                            verdictDetail = nextFireAt?.let { "Next scheduled run ${formatPauseEnd(it)}." }
                            problem = false
                        }
                        else -> {
                            verdict = "No blockers"
                            verdictDetail =
                                "Last event: ${auditKindLabel(recentEvents.first().kind, recentEvents.first().detail)} - " +
                                    units.formatTimestamp(recentEvents.first().timestamp)
                            problem = false
                        }
                    }

                    Spacer(modifier = Modifier.height(NothingSpacing.xl))

                    NothingCardLarge {
                        NothingSectionHeader(text = "Why it may not fire")
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            NothingStatusDot(
                                color =
                                    if (problem) {
                                        NothingColors.accent
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                size = 6f,
                            )
                            Spacer(modifier = Modifier.width(NothingSpacing.sm))
                            Text(
                                text = verdict,
                                style = MaterialTheme.typography.labelMedium,
                                color =
                                    if (problem) {
                                        NothingColors.accent
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                fontFamily = NothingFonts.mono(),
                            )
                        }
                        verdictDetail?.let {
                            Spacer(modifier = Modifier.height(NothingSpacing.sm))
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        missingGrants.forEachIndexed { index, grant ->
                            if (index == 0) {
                                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                                NothingDivider()
                            }
                            NothingListRow(
                                title = grant.label,
                                titleColor = NothingColors.accent,
                                subtitle = grant.detail,
                                trailing = {
                                    NothingCompactPillButton(text = "Fix", onClick = { grant.fix(context) })
                                },
                            )
                        }
                        if (problem) {
                            Spacer(modifier = Modifier.height(NothingSpacing.md))
                            NothingCompactPillButton(
                                text = "Report this diagnosis",
                                onClick = {
                                    reportContext =
                                        modeDiagnosticContext(
                                            data,
                                            verdict,
                                            verdictDetail,
                                            missingGrants,
                                        )
                                },
                            )
                        }
                    }
                }

                if (recentEvents.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(NothingSpacing.xl))

                    NothingCardLarge {
                        NothingSectionHeader(text = "Recent activity")
                        recentEvents.forEachIndexed { index, entry ->
                            if (index > 0) NothingDivider()
                            val isFailure = entry.kind == "ACTION_FAILED" || entry.kind == "ERROR"
                            val canReport = isReportableAuditEvent(entry.kind, entry.detail)
                            NothingListRow(
                                title = auditKindLabel(entry.kind, entry.detail),
                                titleColor = if (isFailure) NothingColors.accent else null,
                                infoText = auditKindExplanation(entry.kind),
                                subtitle =
                                    (if (entry.detail.isNotEmpty()) "${entry.detail} · " else "") +
                                        units.formatTimestamp(entry.timestamp),
                                trailing = {
                                    if (canReport) {
                                        NothingCompactPillButton(
                                            text = "Report",
                                            onClick = {
                                                reportContext =
                                                    auditReportContext(
                                                        entry,
                                                        data.name,
                                                        units.formatTimestamp(entry.timestamp),
                                                    )
                                            },
                                        )
                                    }
                                },
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(NothingSpacing.xl))

                NothingCardLarge {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        NothingIconCircle(size = 44f) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(NothingSpacing.md))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "Share this automation",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Publish it to the public catalog after a quick review.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(NothingSpacing.lg))
                    NothingPillButton(
                        text = "Submit to public catalog",
                        onClick = { viewModel.stageShare() },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Spacer(modifier = Modifier.height(NothingSpacing.xxxl))
            }
        }
    }

    reportContext?.let { contextText ->
        FeedbackDialog(
            onDismiss = { reportContext = null },
            diagnosticContext = contextText,
        )
    }

    detailAction?.let { action ->
        com.tdvorak.nothingmodes.ui.components.InfoDialog(
            title = actionDescriptionWithGate(action, units),
            text = actionDetailText(action),
            onDismiss = { detailAction = null },
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        viewModel.delete(onBack)
                    },
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
            icon = { Icon(Icons.Filled.Delete, contentDescription = null) },
            title = { Text("Delete this automation?") },
            text = { Text(automation?.name.orEmpty()) },
        )
    }

    if (shareOpen) {
        ModalBottomSheet(
            onDismissRequest = { viewModel.dismissShare() },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            ShareSheet(
                initialTitle = automation?.name.orEmpty(),
                initialDescription = "",
                profile = viewModel.creatorProfile.get(),
                sharing = sharing,
                result = shareResult,
                onPublish = { t, d, h, e, g -> viewModel.publish(t, d, h, e, g) },
                onDismiss = { viewModel.dismissShare() },
            )
        }
    }
}


internal fun modeDiagnosticContext(
    automation: Automation,
    verdict: String,
    verdictDetail: String?,
    missingGrants: List<PermissionHealth>,
): String =
    listOf(
        "Automation diagnostic report",
        "Automation: ${automation.name}",
        "Automation id: ${automation.id.value}",
        "Enabled: ${automation.enabled}",
        "Verdict: $verdict",
        "Why: ${verdictDetail ?: "-"}",
        "Capabilities: " +
            CapabilityRequirements.derive(
                automation.trigger,
                automation.actions,
                automation.conditions,
                automation.endActions,
            ).sorted().joinToString(", ").ifBlank { "-" },
        "Missing grants: " + (missingGrants.takeIf { it.isNotEmpty() }?.joinToString(", ") { it.label } ?: "-"),
    ).joinToString("\n")

/** Audit kinds that blocked or degraded a run — the raw material for the
 *  "why it may not fire" verdict. Pause and disabled never reach the audit
 *  log (the engine skips them silently), so they aren't listed here. */
private val BLOCKING_AUDIT_KINDS = REPORTABLE_AUDIT_KINDS

/** Detail text for the action overview dialog — description plus requirement. */
private fun actionDetailText(action: com.tdvorak.nothingmodes.engine.model.Action): String {
    val lines = mutableListOf<String>()
    actionFeatureDescription(action)?.let { lines += it }
    actionRequirementHint(action)?.let { lines += "\nRequires: $it" }
    return lines.joinToString("\n").ifBlank { "No extra details." }
}

private fun formatPauseRemaining(remainingMillis: Long): String {
    val totalSeconds = ((remainingMillis + 999L) / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3_600L
    val minutes = (totalSeconds % 3_600L) / 60L
    val seconds = totalSeconds % 60L
    return when {
        hours > 0 -> "${hours}h ${minutes}m"
        minutes > 0 -> "${minutes}m ${seconds}s"
        else -> "${seconds}s"
    }
}

/** "at 09:30" or "at 09:30 tomorrow" — matches the paused-card wording. */
private fun formatPauseEnd(untilMillis: Long): String {
    val zone = java.time.ZoneId.systemDefault()
    val time = java.time.ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(untilMillis), zone)
    val now = java.time.ZonedDateTime.now(zone)
    val hm = java.time.format.DateTimeFormatter.ofPattern("HH:mm").format(time)
    return "at " + hm + if (time.toLocalDate() != now.toLocalDate()) " tomorrow" else ""
}

private const val SHORTCUT_ICON_PX = 192

/** Two balanced columns; mono Nothing labels are too wide for one row. */
@Composable
private fun QuickControlsRow(
    isActive: Boolean,
    canPause: Boolean,
    onEndNow: () -> Unit,
    onPause: (Int?) -> Unit,
    onStop: () -> Unit,
) {
    val controls: List<Triple<String, Boolean, () -> Unit>> =
        buildList {
            if (isActive) add(Triple("End now", true, onEndNow))
            if (canPause) {
                add(Triple("Pause 1h", false, { onPause(60) }))
                add(Triple("Pause today", false, { onPause(null) }))
            }
            if (isActive) add(Triple("Stop", false, onStop))
        }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
    ) {
        controls.chunked(2).forEach { rowControls ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
            ) {
                rowControls.forEach { (text, active, action) ->
                    NothingCompactPillButton(
                        text = text,
                        onClick = action,
                        active = active,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (rowControls.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}
