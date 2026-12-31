package com.tdvorak.nothingmodes.ui.screens

import com.tdvorak.nothingmodes.ui.theme.NothingFilterChip
import android.content.Context
import android.content.Intent
import android.media.ThumbnailUtils
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.tdvorak.nothingmodes.automation.widget.WidgetRefreshHelper
import com.tdvorak.nothingmodes.capabilities.CapabilitiesCache
import com.tdvorak.nothingmodes.capabilities.localizedActionDescription
import com.tdvorak.nothingmodes.capabilities.localizedOnOff
import com.tdvorak.nothingmodes.capabilities.localizedRingerMode
import com.tdvorak.nothingmodes.capabilities.localizedScreenOrientation
import com.tdvorak.nothingmodes.strings.ImportLinks
import com.tdvorak.nothingmodes.strings.R as StringsR
import com.tdvorak.nothingmodes.data.community.CommunityApi
import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.AutomationStatus
import com.tdvorak.nothingmodes.engine.model.AutomationType
import com.tdvorak.nothingmodes.engine.model.CapabilityRequirements
import com.tdvorak.nothingmodes.engine.model.CreatedBy
import com.tdvorak.nothingmodes.engine.model.EngineJson
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.model.allTriggers
import com.tdvorak.nothingmodes.engine.model.affectedSettings
import com.tdvorak.nothingmodes.engine.model.canRestore
import com.tdvorak.nothingmodes.engine.model.hasStateLifecycle
import com.tdvorak.nothingmodes.engine.model.ungatedSelf
import com.tdvorak.nothingmodes.engine.model.conditionGate
import com.tdvorak.nothingmodes.engine.model.requiredSchemaVersion
import com.tdvorak.nothingmodes.engine.runtime.AutomationDiagnostics
import com.tdvorak.nothingmodes.engine.runtime.AutomationStore
import com.tdvorak.nothingmodes.engine.runtime.PrivacyScrubber
import com.tdvorak.nothingmodes.engine.runtime.ConditionEvaluator
import com.tdvorak.nothingmodes.engine.runtime.Engine
import com.tdvorak.nothingmodes.engine.runtime.ImportExportService
import com.tdvorak.nothingmodes.engine.runtime.PlannedActionDisposition
import com.tdvorak.nothingmodes.engine.runtime.StateProvider
import com.tdvorak.nothingmodes.ui.R
import com.tdvorak.nothingmodes.ui.prefs.CreatorPreferences
import com.tdvorak.nothingmodes.ui.theme.NothingBadgeTone
import com.tdvorak.nothingmodes.ui.theme.NothingCard
import com.tdvorak.nothingmodes.ui.theme.NothingCardCompact
import com.tdvorak.nothingmodes.ui.theme.NothingCardLarge
import com.tdvorak.nothingmodes.ui.theme.NothingCircleIconButton
import com.tdvorak.nothingmodes.ui.components.ModePictureBackdrop
import com.tdvorak.nothingmodes.ui.components.QrShareDialog
import com.tdvorak.nothingmodes.ui.components.modePictureMood
import com.tdvorak.nothingmodes.ui.theme.NothingColors
import com.tdvorak.nothingmodes.ui.theme.NothingCompactPillButton
import com.tdvorak.nothingmodes.ui.theme.NothingDivider
import com.tdvorak.nothingmodes.ui.theme.NothingDiffPill
import com.tdvorak.nothingmodes.ui.theme.NothingDragHandle
import com.tdvorak.nothingmodes.ui.theme.NothingEditorialTab
import com.tdvorak.nothingmodes.ui.theme.NothingEyebrow
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingIconCircle
import com.tdvorak.nothingmodes.ui.theme.NothingListRow
import com.tdvorak.nothingmodes.ui.theme.NothingMicroTag
import com.tdvorak.nothingmodes.ui.theme.NothingPillButton
import com.tdvorak.nothingmodes.ui.theme.NothingPopover
import com.tdvorak.nothingmodes.ui.theme.NothingPopoverItem
import com.tdvorak.nothingmodes.ui.theme.NothingPopoverLabel
import com.tdvorak.nothingmodes.ui.theme.NothingPrimaryButton
import com.tdvorak.nothingmodes.ui.theme.NothingPulsingDot
import com.tdvorak.nothingmodes.ui.theme.NothingSecondaryButton
import com.tdvorak.nothingmodes.ui.theme.NothingPodTone
import com.tdvorak.nothingmodes.ui.theme.NothingSectionHeader
import com.tdvorak.nothingmodes.ui.theme.NothingShapes
import com.tdvorak.nothingmodes.ui.theme.NothingSignalRailItem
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
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@HiltViewModel
class AutomationDetailViewModel
    @Inject
    constructor(
        @dagger.hilt.android.qualifiers.ApplicationContext private val context: Context,
        private val store: AutomationStore,
        db: com.tdvorak.nothingmodes.data.NothingModesDatabase,
        private val modeActivationProvider: com.tdvorak.nothingmodes.engine.runtime.ModeActivationProvider,
        private val stateProvider: StateProvider,
        private val engine: Engine,
    ) : ViewModel() {
        private val _automation = MutableStateFlow<Automation?>(null)
        val automation: StateFlow<Automation?> = _automation.asStateFlow()

        private val _automationNames = MutableStateFlow<Map<String, String>>(emptyMap())
        val automationNames: StateFlow<Map<String, String>> = _automationNames.asStateFlow()

        private val _diagnostics = MutableStateFlow<AutomationDiagnostics?>(null)
        val diagnostics: StateFlow<AutomationDiagnostics?> = _diagnostics.asStateFlow()

        private val _simulating = MutableStateFlow(false)
        val simulating: StateFlow<Boolean> = _simulating.asStateFlow()

        private val _liveScenario = MutableStateFlow(CircuitScenario(wifi = false, lowBattery = false, charging = false))
        val liveScenario: StateFlow<CircuitScenario> = _liveScenario.asStateFlow()

        private val auditDao = db.auditDao()
        private val scheduledTimeAlarmDao = db.scheduledTimeAlarmDao()

        private val _nextFireAt = MutableStateFlow<Long?>(null)
        val nextFireAt: StateFlow<Long?> = _nextFireAt.asStateFlow()

        private val _missingGrants = MutableStateFlow<List<PermissionHealth>>(emptyList())
        val missingGrants: StateFlow<List<PermissionHealth>> = _missingGrants.asStateFlow()

        private val _recentEvents = MutableStateFlow<List<AuditEntry>>(emptyList())
        val recentEvents: StateFlow<List<AuditEntry>> = _recentEvents.asStateFlow()

        /** True while this mode is running - drives the in-app quick controls. */
        private val _isActive = MutableStateFlow(false)
        val isActive: StateFlow<Boolean> = _isActive.asStateFlow()

        private var simulationJob: kotlinx.coroutines.Job? = null

        internal fun refreshDiagnostics(scenario: CircuitScenario = CircuitScenario()) {
            val current = _automation.value ?: return
            simulationJob?.cancel()
            simulationJob = viewModelScope.launch {
                _simulating.value = true
                runCatching {
                    val state = withContext(Dispatchers.IO) { stateProvider.read() }
                    _liveScenario.value =
                        CircuitScenario(
                            wifi = state.wifiConnected,
                            lowBattery = state.batteryLevel in 0..29,
                            charging = state.isCharging,
                        )
                    val all = withContext(Dispatchers.IO) { store.all() }
                    _diagnostics.value = engine.evaluateDiagnostics(current, scenario.applyTo(state, current), all)
                }
                _simulating.value = false
            }
        }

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
            Toast.makeText(
                context,
                context.getString(StringsR.string.list_running_toast, current.name.take(40)),
                Toast.LENGTH_SHORT,
            ).show()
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
                Toast.makeText(context, context.getString(StringsR.string.detail_shortcut_unsupported), Toast.LENGTH_SHORT).show()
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
                        .setShortLabel(current.name.ifBlank { context.getString(StringsR.string.state_mode_fallback) }.take(24))
                        .setLongLabel(context.getString(StringsR.string.detail_shortcut_long_label, current.name).take(48))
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

        /** Clears an active pause - automatic fires resume at once. The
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

        /** Pauses until just past the next scheduled fire - skips exactly one run. */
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
                _automationNames.value =
                    runCatching { store.all() }.getOrDefault(emptyList())
                        .associate { it.id.value to it.name }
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
                    refreshDiagnostics()
                }
            }
            viewModelScope.launch {
                auditDao.observeForAutomation(id, limit = 25).collect { entities ->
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
                            putExtra(Intent.EXTRA_SUBJECT, context.getString(StringsR.string.detail_share_subject, current.name))
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                    val chooser = Intent.createChooser(share, context.getString(StringsR.string.detail_share_chooser))
                    chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(chooser)
                }.onFailure {
                    Toast.makeText(context, context.getString(StringsR.string.detail_share_failed, it.message.orEmpty()), Toast.LENGTH_SHORT).show()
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

        private val _qrLink = MutableStateFlow<String?>(null)
        val qrLink: StateFlow<String?> = _qrLink.asStateFlow()

        fun prepareQr() {
            val current = _automation.value ?: return
            viewModelScope.launch {
                runCatching {
                    val appVersion =
                        runCatching {
                            context.packageManager.getPackageInfo(context.packageName, 0).versionName
                        }.getOrNull().orEmpty()
                    val export =
                        ImportExportService(store, appVersion)
                            .export(listOf(current.id), creatorProfile.get())
                    ImportLinks.bundleUrl(export.json)
                }.getOrNull()?.let { link ->
                    _qrLink.value = link
                } ?: Toast.makeText(context, context.getString(StringsR.string.detail_qr_too_large), Toast.LENGTH_LONG).show()
            }
        }

        fun dismissQr() {
            _qrLink.value = null
        }

        fun stageShare() {
            _shareResult.value = null
            _shareOpen.value = true
        }

        fun dismissShare() {
            _shareOpen.value = false
            _shareResult.value = null
        }

        /**
         * Push this mode to the public catalog - POSTs an export bundle to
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
                        CommunityApi.SubmitResult.Failed(e.message ?: context.getString(StringsR.string.detail_submit_failed))
                }
                _sharing.value = false
            }
        }

        /** Smart split: move the steps into a new Routine and call it from here. */
        fun splitIntoRoutine(onDone: (String) -> Unit) {
            val current = _automation.value ?: return
            if (current.actions.size < 2) return
            viewModelScope.launch {
                runCatching {
                    val routineId = AutomationId("auto-routine-${System.currentTimeMillis()}")
                    val routineName =
                        context.getString(
                            StringsR.string.split_steps_name,
                            current.name.ifBlank { context.getString(StringsR.string.state_untitled) },
                        )
                    val routine =
                        Automation(
                            id = routineId,
                            name = routineName,
                            type = AutomationType.ROUTINE,
                            createdBy = CreatedBy.USER,
                            status = AutomationStatus.ARMED,
                            trigger = Trigger.Manual,
                            actions = current.actions,
                            enabled = true,
                            quickAction = true,
                            priority = current.priority,
                            tags = current.tags,
                            schemaVersion = requiredSchemaVersion(current.actions, emptyList(), current.tags, null),
                        )
                    store.save(routine)
                    val updated = current.copy(actions = listOf(Action.RunMode(routineId.value)))
                    store.save(updated)
                    _automation.value = updated
                    _automationNames.value = _automationNames.value + (routineId.value to routineName)
                    WidgetRefreshHelper.refresh(context)
                    refreshDiagnostics()
                    onDone(context.getString(StringsR.string.detail_split_done, routineName))
                }.onFailure { onDone(it.message ?: context.getString(StringsR.string.detail_split_failed)) }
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
                    Toast.makeText(context, context.getString(StringsR.string.detail_saved_to_templates), Toast.LENGTH_SHORT).show()
                }.onFailure {
                    Toast.makeText(context, context.getString(StringsR.string.detail_save_failed, it.message.orEmpty()), Toast.LENGTH_SHORT).show()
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
                        name = context.getString(StringsR.string.list_copy_suffix, current.name),
                        enabled = false,
                    )
                store.save(copy)
                onDuplicated()
            }
        }
    }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AutomationDetailScreen(
    automationId: String,
    onBack: () -> Unit,
    onEdit: () -> Unit = {},
    onGraph: () -> Unit = {},
    onOpenAutomation: (String) -> Unit = {},
    viewModel: AutomationDetailViewModel = hiltViewModel(),
) {
    LaunchedEffect(automationId) { viewModel.load(automationId) }
    val automation by viewModel.automation.collectAsState()
    val shareOpen by viewModel.shareOpen.collectAsState()
    val sharing by viewModel.sharing.collectAsState()
    val shareResult by viewModel.shareResult.collectAsState()
    val qrLink by viewModel.qrLink.collectAsState()
    val recentEvents by viewModel.recentEvents.collectAsState()
    val missingGrants by viewModel.missingGrants.collectAsState()
    val liveScenario by viewModel.liveScenario.collectAsState()
    val isActive by viewModel.isActive.collectAsState()
    val diagnostics by viewModel.diagnostics.collectAsState()
    val simulating by viewModel.simulating.collectAsState()
    val nextFireAt =
        viewModel.nextFireAt.collectAsState().value
            ?.takeIf { it > System.currentTimeMillis() }
    val context = androidx.compose.ui.platform.LocalContext.current
    var detailAction by remember { mutableStateOf<com.tdvorak.nothingmodes.engine.model.Action?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    var showConflicts by remember { mutableStateOf(false) }
    var showPauseMenu by remember { mutableStateOf(false) }
    var selectedDetailTab by remember { mutableStateOf(0) }
    var historyFilter by remember { mutableStateOf("ALL") }
    var overviewScenario by remember { mutableStateOf(CircuitScenario()) }
    var pinned by remember(automation?.id) { mutableStateOf(automation?.let { QuickDeckPrefs.isPinned(context, it.id.value) } ?: false) }
    var reportContext by remember { mutableStateOf<String?>(null) }
    val appLabel = rememberAppLabelResolver()
    val appIcon = rememberAppIconResolver()
    val automationNames by viewModel.automationNames.collectAsState()
    val automationLabel: (String) -> String? = { id -> automationNames[id]?.takeIf { it.isNotBlank() } }
    val units = rememberUnits()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            NothingTopBar(
                title = "",
                onBack = onBack,
                actions =
                    listOf(
                        TopBarAction(stringResource(StringsR.string.detail_flow), icon = ImageVector.vectorResource(R.drawable.showcase_flow), inlineIcon = true, onClick = onGraph),
                        TopBarAction(stringResource(StringsR.string.detail_edit), onClick = onEdit),
                    ),
                overflowActions =
                    listOf(
                        TopBarAction(
                            stringResource(StringsR.string.detail_dry_run_check),
                            icon = ImageVector.vectorResource(R.drawable.showcase_spark),
                            onClick = {
                                selectedDetailTab = 0
                                viewModel.refreshDiagnostics(overviewScenario)
                            },
                        ),
                        TopBarAction(
                            stringResource(StringsR.string.detail_conflicts_priority),
                            icon = ImageVector.vectorResource(R.drawable.showcase_shield),
                            onClick = { showConflicts = true },
                        ),
                        TopBarAction(stringResource(StringsR.string.detail_stop_no_restore), enabled = isActive, onClick = viewModel::stop),
                        TopBarAction(stringResource(StringsR.string.detail_qr_title), icon = Icons.Filled.QrCode2, onClick = { viewModel.prepareQr() }),
                        TopBarAction(stringResource(StringsR.string.list_share), icon = Icons.Filled.Share, onClick = { viewModel.share() }),
                        TopBarAction(stringResource(StringsR.string.detail_copy), icon = ImageVector.vectorResource(R.drawable.showcase_copy), onClick = { viewModel.duplicate(onBack) }),
                        TopBarAction(stringResource(StringsR.string.detail_home_screen), icon = Icons.AutoMirrored.Filled.AddToHomeScreen, onClick = { viewModel.pinShortcut() }),
                        TopBarAction(stringResource(StringsR.string.action_delete), icon = ImageVector.vectorResource(R.drawable.showcase_trash), accent = true, onClick = { confirmDelete = true }),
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
                    stringResource(StringsR.string.detail_loading),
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
                        .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
                val pausedDeadline = data.pausedUntilMillis
                LaunchedEffect(pausedDeadline, isActive, data.id.value) {
                    while (isActive || (pausedDeadline != null && pausedDeadline > System.currentTimeMillis())) {
                        nowMillis = System.currentTimeMillis()
                        delay(1_000)
                    }
                    nowMillis = System.currentTimeMillis()
                }
                val pausedUntil = data.pausedUntilMillis?.takeIf { it > nowMillis }
                val window = data.allTriggers.filterIsInstance<com.tdvorak.nothingmodes.engine.model.Trigger.TimeWindow>().firstOrNull()
                val windowProgress = window?.let { activeWindowProgress(it, nowMillis) }
                val heroReadout =
                    when {
                        pausedUntil != null ->
                            stringResource(
                                StringsR.string.detail_hero_min_short,
                                ((pausedUntil - nowMillis + 59_999L) / 60_000L).coerceAtLeast(1L).toInt(),
                            )
                        isActive && windowProgress != null -> {
                            val minutes = (windowProgress.first + 59L) / 60L
                            "${minutes / 60}:${(minutes % 60).toString().padStart(2, '0')}"
                        }
                        isActive -> stringResource(StringsR.string.detail_hero_live)
                        else -> stringResource(StringsR.string.detail_hero_off)
                    }
                val statusText =
                    when {
                        !data.enabled -> stringResource(StringsR.string.detail_status_disarmed)
                        pausedUntil != null -> stringResource(StringsR.string.detail_status_paused)
                        isActive -> stringResource(StringsR.string.detail_status_active_now)
                        else ->
                            when (data.status) {
                                AutomationStatus.ARMED -> stringResource(StringsR.string.detail_status_armed)
                                AutomationStatus.DISABLED -> stringResource(StringsR.string.detail_status_disarmed)
                                AutomationStatus.PENDING_APPROVAL -> stringResource(StringsR.string.detail_status_pending_review)
                                AutomationStatus.NEEDS_REVIEW -> stringResource(StringsR.string.detail_status_needs_review)
                            }
                    }
                val statusDotColor =
                    when {
                        !data.enabled -> MaterialTheme.colorScheme.outline
                        pausedUntil != null -> NothingColors.warning
                        isActive -> NothingColors.accent
                        data.status == AutomationStatus.ARMED -> NothingColors.success
                        else -> MaterialTheme.colorScheme.outline
                    }

                val picture = rememberModePicture(data.pictureUri, maxDim = 1080)
                val photoHero = picture != null
                val pictureMood =
                    modePictureMood(
                        isActive = isActive,
                        isPaused = pausedUntil != null,
                        needsSetup =
                            data.status == AutomationStatus.NEEDS_REVIEW ||
                                data.status == AutomationStatus.PENDING_APPROVAL,
                        isScheduled = data.allTriggers.any { isScheduledTrigger(it) },
                        enabled = data.enabled,
                    )
                val heroContent = if (photoHero) Color.White else MaterialTheme.colorScheme.onSurface
                val heroSub =
                    if (photoHero) Color.White.copy(alpha = 0.82f) else MaterialTheme.colorScheme.onSurfaceVariant
                val heroGlass = Color.Black.copy(alpha = 0.42f)

                Column(
                    Modifier.padding(top = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .then(if (photoHero) Modifier.clip(NothingShapes.card) else Modifier),
                    ) {
                        if (picture != null) {
                            ModePictureBackdrop(
                                picture = picture,
                                modifier = Modifier.matchParentSize(),
                                mood = pictureMood,
                            )
                        }
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .then(if (photoHero) Modifier.padding(16.dp) else Modifier),
                            verticalArrangement = Arrangement.spacedBy(if (photoHero) 14.dp else 10.dp),
                        ) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    NothingIconCircle(
                                        size = 48f,
                                        backgroundColor = if (photoHero) heroGlass else null,
                                    ) {
                                        Icon(
                                            if (data.icon.isNotBlank()) iconForName(data.icon) else iconForTrigger(data.trigger),
                                            contentDescription = null,
                                            tint = if (photoHero) Color.White else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            NothingPulsingDot(
                                                color =
                                                    if (photoHero && !data.enabled) {
                                                        Color.White.copy(alpha = 0.55f)
                                                    } else {
                                                        statusDotColor
                                                    },
                                                size = 6f,
                                                pulse = isActive && pausedUntil == null,
                                            )
                                            NothingEyebrow(
                                                statusText,
                                                color = if (photoHero) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        if (isActive) {
                                            Text(
                                                text = heroReadout,
                                                style = MaterialTheme.typography.displaySmall.copy(fontSize = 26.sp, lineHeight = 25.sp),
                                                color = heroContent,
                                                fontFamily = NothingFonts.doto(),
                                            )
                                        }
                                    }
                                }
                                NothingToggle(
                                    checked = data.enabled,
                                    onCheckedChange = viewModel::setEnabled,
                                    showLabels = false,
                                    onDark = photoHero,
                                )
                            }
                            if (photoHero) {
                                Spacer(Modifier.height(26.dp))
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = data.name,
                                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 32.sp, lineHeight = 33.6.sp, letterSpacing = (-0.96).sp),
                                    fontWeight = FontWeight.SemiBold,
                                    color = heroContent,
                                )
                                Text(
                                    text =
                                        data.actions
                                            .take(3)
                                            .joinToString(", ") { localizedActionDescriptionWithGate(context, it, units, automationLabel) }
                                            .ifBlank { localizedAutomationTriggerDescription(context, data, units, appLabel) },
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                    color = heroSub,
                                    maxLines = 2,
                                )
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NothingPrimaryButton(
                            text = stringResource(if (isActive) StringsR.string.detail_end_restore else StringsR.string.detail_start_now),
                            onClick = { if (isActive) viewModel.endNow() else viewModel.runNow() },
                            icon = ImageVector.vectorResource(if (isActive) R.drawable.showcase_stop else R.drawable.showcase_play),
                            modifier = Modifier.weight(1f),
                        )
                        if (isActive && pausedUntil == null) {
                            Box {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = NothingShapes.pill,
                                    modifier = Modifier.height(36.dp).clickable { showPauseMenu = true },
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                    ) {
                                        Icon(
                                            imageVector = ImageVector.vectorResource(R.drawable.showcase_pause),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = stringResource(StringsR.string.detail_pause),
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Icon(
                                            imageVector = ImageVector.vectorResource(R.drawable.showcase_chev_down),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(12.dp),
                                        )
                                    }
                                }
                                NothingPopover(showPauseMenu, { showPauseMenu = false }) {
                                    NothingPopoverLabel(stringResource(StringsR.string.detail_pause_active_mode))
                                    val todayLabel = stringResource(StringsR.string.detail_pause_today)
                                    listOf("15m" to 15, "30m" to 30, "1h" to 60, todayLabel to null).forEach { (label, minutes) ->
                                        NothingPopoverItem(
                                            label = stringResource(StringsR.string.detail_pause_duration, label),
                                            onClick = {
                                                showPauseMenu = false
                                                viewModel.pauseRuns(minutes)
                                            },
                                            trailingIcon = ImageVector.vectorResource(R.drawable.showcase_clock),
                                        )
                                    }
                                }
                            }
                        } else {
                            NothingSecondaryButton(
                                text = stringResource(StringsR.string.detail_dry_run),
                                onClick = {
                                    selectedDetailTab = 0
                                    viewModel.refreshDiagnostics(overviewScenario)
                                },
                                enabled = !simulating,
                                icon = ImageVector.vectorResource(R.drawable.showcase_spark),
                            )
                        }
                    }

                    if (!data.enabled) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            NothingStatusDot(color = NothingColors.accent, size = 6f)
                            Spacer(modifier = Modifier.width(NothingSpacing.sm))
                            Text(
                                text =
                                    if (data.status == AutomationStatus.NEEDS_REVIEW) {
                                        stringResource(StringsR.string.detail_needs_review_banner)
                                    } else {
                                        stringResource(StringsR.string.detail_disabled_banner)
                                    },
                                style = MaterialTheme.typography.bodySmall,
                                color = NothingColors.accent,
                                fontFamily = NothingFonts.mono(),
                            )
                        }
                    }

                    if (data.enabled && pausedUntil != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            NothingStatusDot(color = NothingColors.accent, size = 6f)
                            Spacer(modifier = Modifier.width(NothingSpacing.sm))
                            Text(
                                text =
                                    stringResource(
                                        StringsR.string.detail_paused_banner,
                                        formatPauseRemaining(context, pausedUntil - nowMillis),
                                        formatPauseEnd(context, pausedUntil),
                                    ),
                                style = MaterialTheme.typography.bodySmall,
                                color = NothingColors.accent,
                                fontFamily = NothingFonts.mono(),
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(modifier = Modifier.width(NothingSpacing.sm))
                            NothingCompactPillButton(
                                text = stringResource(StringsR.string.detail_resume),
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
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            NothingStatusDot(color = MaterialTheme.colorScheme.onSurfaceVariant, size = 6f)
                            Spacer(modifier = Modifier.width(NothingSpacing.sm))
                            Text(
                                text = stringResource(StringsR.string.detail_next_run_banner, formatPauseEnd(context, nextFireAt!!)),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontFamily = NothingFonts.mono(),
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(modifier = Modifier.width(NothingSpacing.sm))
                            NothingCompactPillButton(
                                text = stringResource(StringsR.string.detail_skip),
                                onClick = { viewModel.skipNext() },
                            )
                        }
                    }

                }

                Spacer(modifier = Modifier.height(NothingSpacing.md))

                // 3-cell matte telemetry strip: Touches / Reliable / clickable Priority + Conflicts
                val stats = remember(recentEvents) { computeExecutionStats(recentEvents) }
                val avgLatencyMs = remember(recentEvents) {
                    val values = recentEvents.map { it.latencyMillis }.filter { it > 0L }
                    if (values.isEmpty()) 0L else values.average().toLong()
                }
                val touchCount = data.actions.size
                val restoreCount = diagnostics?.restoredKeys?.size ?: plannedRestoreCount(data.actions)
                val conflictCount = diagnostics?.conflicts?.size ?: 0
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                ) {
                    TelemetryCell(
                        label = stringResource(StringsR.string.detail_touches),
                        value = "$touchCount",
                        sub = pluralStringResource(StringsR.plurals.detail_n_reverts, restoreCount, restoreCount),
                        modifier = Modifier.weight(1f),
                    )
                    TelemetryCell(
                        label = stringResource(StringsR.string.detail_reliable),
                        value = if (stats.totalEvents == 0) "-" else String.format(androidx.compose.ui.platform.LocalLocale.current.platformLocale, "%.1f%%", stats.successRate * 100f),
                        sub =
                            if (avgLatencyMs > 0L) {
                                stringResource(StringsR.string.detail_latency_avg, avgLatencyMs)
                            } else {
                                pluralStringResource(StringsR.plurals.detail_n_runs, stats.totalEvents, stats.totalEvents)
                            },
                        valueColor = if (stats.errorCount > 0) NothingColors.accent else if (stats.totalEvents > 0) NothingColors.success else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    TelemetryCell(
                        label = stringResource(StringsR.string.detail_priority),
                        value = "P${data.priority}",
                        sub = stringResource(StringsR.string.detail_conflicts_arrow),
                        valueColor = if (conflictCount > 0) NothingColors.warning else MaterialTheme.colorScheme.onSurface,
                        onClick = { showConflicts = true },
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.height(NothingSpacing.md))

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    listOf(
                        stringResource(StringsR.string.detail_tab_overview),
                        stringResource(StringsR.string.detail_tab_visual_flow),
                        stringResource(StringsR.string.detail_tab_history),
                    ).forEachIndexed { index, label ->
                        NothingEditorialTab(label, selectedDetailTab == index, compact = true) { selectedDetailTab = index }
                    }
                }

                Spacer(modifier = Modifier.height(NothingSpacing.md))

                if (selectedDetailTab == 1) {
                    AutomationCircuit(
                        automation = data,
                        diagnostics = diagnostics,
                        liveScenario = liveScenario,
                        simulating = simulating,
                        onSimulate = viewModel::refreshDiagnostics,
                        onEditNodes = onGraph,
                        onEdit = onEdit,
                        includeSimulationState = true,
                    )
                    Spacer(modifier = Modifier.height(NothingSpacing.xxxl))
                } else if (selectedDetailTab == 2) {
                    val lastEnd = recentEvents.firstOrNull { it.kind == "MODE_DEACTIVATED" }
                    val history = recentEvents.filter { entry ->
                        when (historyFilter) {
                            "STARTS" -> entry.kind == "MODE_ACTIVATED" || entry.kind == "FIRED"
                            "RESTORES" -> entry.kind == "MODE_DEACTIVATED"
                            "REPLAYS" -> entry.kind == "ACTION_REPLAYED"
                            else -> true
                        }
                    }
                    NothingCardCompact {
                        NothingEyebrow(stringResource(StringsR.string.detail_last_mode_end))
                        Text(
                            lastEnd?.let { units.formatTimestamp(it.timestamp) } ?: stringResource(StringsR.string.detail_no_mode_end),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(
                            "ALL" to stringResource(StringsR.string.action_all),
                            "STARTS" to stringResource(StringsR.string.detail_history_starts),
                            "RESTORES" to stringResource(StringsR.string.detail_history_restores),
                            "REPLAYS" to stringResource(StringsR.string.detail_history_replays),
                        ).forEach { (key, label) ->
                            NothingFilterChip(label, key == historyFilter, { historyFilter = key })
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Column {
                        if (history.isEmpty()) {
                            Text(
                                text = stringResource(StringsR.string.detail_history_empty),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = NothingSpacing.md),
                            )
                        } else {
                            history.forEachIndexed { index, entry ->
                                if (index > 0) NothingDivider()
                                val isFailure = entry.kind == "ACTION_FAILED" || entry.kind == "ERROR"
                                val canReport = isReportableAuditEvent(entry.kind, entry.detail)
                                NothingListRow(
                                    title = auditKindLabel(entry.kind, entry.detail, context),
                                    titleColor = if (isFailure) NothingColors.accent else null,
                                    infoText = auditKindExplanation(entry.kind, context, entry.detail),
                                    subtitle =
                                        (if (entry.detail.isNotEmpty()) "${entry.detail} - " else "") +
                                            units.formatTimestamp(entry.timestamp),
                                    leading = {
                                        val podTone =
                                            when {
                                                isFailure -> NothingPodTone.RED
                                                entry.kind.startsWith("SUPPRESSED") -> NothingPodTone.AMBER
                                                else -> NothingPodTone.DEFAULT
                                            }
                                        val iconRes =
                                            when {
                                                entry.kind == "ACTION_REPLAYED" -> R.drawable.showcase_lock
                                                isFailure -> R.drawable.showcase_alert
                                                entry.kind.startsWith("SUPPRESSED") -> R.drawable.showcase_shield
                                                entry.kind == "MODE_DEACTIVATED" -> R.drawable.showcase_check_circle
                                                entry.kind == "MODE_ACTIVATED" || entry.kind == "FIRED" -> R.drawable.showcase_bolt
                                                else -> R.drawable.showcase_bell
                                            }
                                        val iconTint =
                                            when (podTone) {
                                                NothingPodTone.RED -> NothingColors.accent
                                                NothingPodTone.AMBER -> NothingColors.warning
                                                else -> MaterialTheme.colorScheme.onSurface
                                            }
                                        NothingIconCircle(size = 32f, tone = podTone) {
                                            Icon(
                                                imageVector = ImageVector.vectorResource(iconRes),
                                                contentDescription = null,
                                                tint = iconTint,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    },
                                    trailing = {
                                        if (canReport) {
                                            NothingCompactPillButton(
                                                text = stringResource(StringsR.string.detail_report),
                                                onClick = {
                                                    reportContext =
                                                        auditReportContext(
                                                            entry,
                                                            data.name,
                                                            units.formatTimestamp(entry.timestamp),
                                                        )
                                                },
                                            )
                                        } else {
                                            Text(
                                                text =
                                                    java.time.format.DateTimeFormatter
                                                        .ofPattern(if (units.clock12h) "h:mm a" else "HH:mm")
                                                        .withZone(java.time.ZoneId.systemDefault())
                                                        .format(java.time.Instant.ofEpochMilli(entry.timestamp)),
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontFamily = NothingFonts.mono(),
                                            )
                                        }
                                    },
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(NothingSpacing.xxxl))
                } else {
                    val split = remember(data.name, data.actions, data.type, context) { splitSuggestion(data, context) }
                    if (split != null) {
                        NothingCardCompact {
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
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stringResource(StringsR.string.detail_reuse_steps_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = split.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(8.dp))
                            NothingCompactPillButton(
                                text = stringResource(StringsR.string.detail_split_into_routine),
                                onClick = {
                                    viewModel.splitIntoRoutine { msg ->
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                },
                                active = true,
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                    NothingCardCompact {
                        val diag = diagnostics
                        val ready = data.enabled && pausedUntil == null && missingGrants.isEmpty() && diag?.allConditionsMet == true
                        val verdict = when {
                            !data.enabled -> stringResource(StringsR.string.detail_verdict_disabled)
                            pausedUntil != null -> stringResource(StringsR.string.detail_verdict_paused)
                            missingGrants.isNotEmpty() -> stringResource(StringsR.string.detail_verdict_blocked_grant)
                            simulating || diag == null -> stringResource(StringsR.string.detail_verdict_checking)
                            ready -> stringResource(StringsR.string.detail_verdict_ready)
                            else -> stringResource(StringsR.string.detail_verdict_blocked_condition)
                        }
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            NothingEyebrow(stringResource(StringsR.string.detail_will_it_fire))
                            NothingMicroTag(verdict, tone = if (ready) NothingBadgeTone.GREEN else NothingBadgeTone.RED)
                        }
                        Spacer(Modifier.height(6.dp))
                        CircuitScenarioChips(overviewScenario, liveScenario) {
                            overviewScenario = it
                            viewModel.refreshDiagnostics(it)
                        }
                        if (diag != null || !data.enabled || missingGrants.isNotEmpty()) {
                            val skipped = diag?.actions?.count { it.disposition == PlannedActionDisposition.SKIPPED_GATE } ?: 0
                            val detailText =
                                when {
                                    ready && diag != null ->
                                        stringResource(StringsR.string.detail_predicted_apply_skip, diag.actions.size - skipped, skipped)
                                    !data.enabled -> stringResource(StringsR.string.detail_enable_before_fire)
                                    missingGrants.isNotEmpty() -> stringResource(StringsR.string.detail_grant_before_fire)
                                    pausedUntil != null -> stringResource(StringsR.string.detail_paused_skip_note)
                                    diag != null -> stringResource(StringsR.string.detail_condition_false_note)
                                    else -> stringResource(StringsR.string.detail_checking_state_note)
                                }
                            Text(
                                detailText,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 15.4.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    val conditions = flattenConditions(data.conditions)
                    val restorable = data.actions.filter { it.canRestore }
                    val hasEnd =
                        data.endTrigger != null ||
                            data.endActions.isNotEmpty() ||
                            restorable.isNotEmpty() ||
                            data.type == AutomationType.MODE ||
                            data.allTriggers.any { it.hasStateLifecycle }
                    NothingSignalRailItem(
                        icon = iconForTrigger(data.trigger),
                        iconBitmap = appPackageOf(data.trigger)?.let { appIcon(it) },
                        lineLit = true,
                        onCardClick = onEdit,
                    ) {
                        NothingEyebrow(stringResource(StringsR.string.detail_when_trigger))
                        Text(
                            localizedAutomationTriggerDescription(context, data, units, appLabel),
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp, lineHeight = 17.5.sp, fontWeight = FontWeight.SemiBold),
                        )
                        Text(
                            pluralStringResource(StringsR.plurals.detail_snapshots_n_settings, restoreCount, restoreCount),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 15.2.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    val conditionsMet = diagnostics?.allConditionsMet
                    NothingSignalRailItem(
                        icon = Icons.Outlined.Shield,
                        iconTone = when (conditionsMet) {
                            true -> NothingPodTone.GREEN
                            false -> NothingPodTone.RED
                            null -> NothingPodTone.DEFAULT
                        },
                        lineLit = conditionsMet == true,
                        isLast = data.actions.isEmpty() && !hasEnd,
                        onCardClick = onEdit,
                    ) {
                        NothingEyebrow(stringResource(StringsR.string.detail_only_if_mode, conditionModeLabel(data.conditions, context)))
                        if (conditions.isEmpty()) {
                            Text(
                                stringResource(StringsR.string.detail_always_runs),
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp, lineHeight = 16.9.sp, fontWeight = FontWeight.Medium),
                            )
                        }
                        conditions.forEach { condition ->
                            Text(
                                localizedConditionDescription(context, condition, units),
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp, lineHeight = 16.9.sp, fontWeight = FontWeight.Medium),
                            )
                        }
                    }
                    data.actions.forEachIndexed { index, action ->
                        val plan = diagnostics?.actions?.getOrNull(index)
                        val skipped = plan?.disposition == PlannedActionDisposition.SKIPPED_GATE
                        val linkedId =
                            when (val unwrapped = action.ungatedSelf()) {
                                is com.tdvorak.nothingmodes.engine.model.Action.RunMode -> unwrapped.automationId
                                is com.tdvorak.nothingmodes.engine.model.Action.SetModeEnabled -> unwrapped.automationId
                                else -> null
                            }
                        NothingSignalRailItem(
                            icon = iconForAction(action),
                            iconBitmap = appPackageOf(action)?.let { appIcon(it) },
                            iconTone = if (skipped) NothingPodTone.AMBER else NothingPodTone.DEFAULT,
                            isLast = index == data.actions.lastIndex && !hasEnd,
                            onCardClick = {
                                if (!linkedId.isNullOrBlank() && linkedId != data.id.value && automationLabel(linkedId) != null) {
                                    onOpenAutomation(linkedId)
                                } else {
                                    detailAction = action
                                }
                            },
                        ) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    actionRailTitle(action, units, context),
                                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp, lineHeight = 17.5.sp, fontWeight = FontWeight.SemiBold),
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    (index + 1).toString().padStart(2, '0'),
                                    fontFamily = NothingFonts.mono(),
                                    fontSize = 9.sp,
                                    color = NothingColors.muted,
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                actionDiffLabel(context, action, automationLabel, appLabel)?.let { NothingDiffPill(it) }
                                action.conditionGate?.let { NothingMicroTag(stringResource(StringsR.string.detail_if_prefix, localizedGateConditionDescription(context, it, units)), tone = NothingBadgeTone.AMBER) }
                                if (action.canRestore) NothingMicroTag(stringResource(StringsR.string.detail_tag_revert), tone = NothingBadgeTone.GREEN)
                                if (skipped) NothingMicroTag(stringResource(StringsR.string.detail_tag_will_skip), tone = NothingBadgeTone.AMBER)
                            }
                        }
                    }
                    if (hasEnd) {
                        NothingSignalRailItem(
                            icon = Icons.Outlined.CheckCircle,
                            iconTone = NothingPodTone.GREEN,
                            isLast = true,
                            onCardClick = onEdit,
                        ) {
                            NothingEyebrow(
                                if (window != null) {
                                    stringResource(StringsR.string.detail_ends_at, units.formatLocalTime(window.endLocal))
                                } else {
                                    stringResource(StringsR.string.detail_when_it_ends)
                                },
                            )
                            data.endTrigger?.let { trigger ->
                                Text(localizedTriggerDescription(context, trigger, units, appLabel), style = MaterialTheme.typography.bodySmall)
                            }
                            if (restoreCount > 0) {
                                Text(
                                    pluralStringResource(StringsR.plurals.detail_restores_n_settings, restoreCount, restoreCount),
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 16.9.sp, fontWeight = FontWeight.Medium),
                                    color = NothingColors.success,
                                )
                            }
                            if (data.endActions.isEmpty() && restoreCount == 0) {
                                Text(
                                    stringResource(StringsR.string.builder_end_actions_help),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            data.endActions.forEach { action ->
                                Text(localizedActionDescriptionWithGate(context, action, units, automationLabel), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    NothingCardCompact {
                        NothingListRow(
                            title = stringResource(StringsR.string.detail_pin_quick_deck),
                            subtitle = stringResource(StringsR.string.detail_pin_quick_deck_sub),
                            leading = {
                                NothingIconCircle(size = 32f) {
                                    Icon(
                                        imageVector = ImageVector.vectorResource(R.drawable.showcase_deck),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            },
                            trailing = {
                                NothingToggle(pinned, onCheckedChange = {
                                    pinned = QuickDeckPrefs.togglePin(context, data.id.value)
                                })
                            },
                        )
                        NothingDivider()
                        NothingListRow(
                            title = stringResource(StringsR.string.detail_open_flow),
                            subtitle = stringResource(StringsR.string.detail_open_flow_sub),
                            leading = {
                                NothingIconCircle(size = 32f) {
                                    Icon(
                                        imageVector = ImageVector.vectorResource(R.drawable.showcase_flow),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            },
                            trailing = {
                                Icon(
                                    imageVector = ImageVector.vectorResource(R.drawable.showcase_chev),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp),
                                )
                            },
                            onClick = onGraph,
                        )
                    }

                Spacer(modifier = Modifier.height(NothingSpacing.xxxl))
                }
            }
        }
    }

    if (showConflicts) {
        ConflictInspectorSheet(
            automation = automation,
            conflicts = diagnostics?.conflicts.orEmpty(),
            onDismiss = { showConflicts = false },
        )
    }

    reportContext?.let { contextText ->
        FeedbackDialog(
            onDismiss = { reportContext = null },
            diagnosticContext = contextText,
        )
    }

    detailAction?.let { action ->
        com.tdvorak.nothingmodes.ui.components.InfoDialog(
            title = localizedActionDescriptionWithGate(context, action, units, automationLabel),
            text = actionDetailText(context, action),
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
                ) { Text(stringResource(StringsR.string.action_delete)) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(StringsR.string.action_cancel)) } },
            icon = { Icon(Icons.Filled.Delete, contentDescription = null) },
            title = { Text(stringResource(StringsR.string.detail_delete_title)) },
            text = { Text(automation?.name.orEmpty()) },
        )
    }

    if (shareOpen) {
        ModalBottomSheet(
            onDismissRequest = { viewModel.dismissShare() },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            val scrubbedFields =
                remember(automation) { automation?.let { PrivacyScrubber.scrub(it).second }.orEmpty() }
            ShareSheet(
                initialTitle = automation?.name.orEmpty(),
                initialDescription = "",
                profile = viewModel.creatorProfile.get(),
                sharing = sharing,
                result = shareResult,
                onPublish = { t, d, h, e, g -> viewModel.publish(t, d, h, e, g) },
                onDismiss = { viewModel.dismissShare() },
                scrubbedFields = scrubbedFields,
            )
        }
    }

    qrLink?.let { link ->
        QrShareDialog(
            title = stringResource(StringsR.string.detail_qr_title),
            message = stringResource(StringsR.string.detail_qr_body),
            content = link,
            onDismiss = { viewModel.dismissQr() },
        )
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
                automation.endTrigger,
                automation.additionalTriggers,
            ).sorted().joinToString(", ").ifBlank { "-" },
        "Missing grants: " + (missingGrants.takeIf { it.isNotEmpty() }?.joinToString(", ") { it.label } ?: "-"),
    ).joinToString("\n")

/** Audit kinds that blocked or degraded a run - the raw material for the
 *  "why it may not fire" verdict. Pause and disabled never reach the audit
 *  log (the engine skips them silently), so they aren't listed here. */
private val BLOCKING_AUDIT_KINDS = REPORTABLE_AUDIT_KINDS

/** Compact target diff shown under action rail cards. Current values are not always readable without grants, so the left side intentionally stays generic. */
private fun actionDiffLabel(
    context: Context,
    action: com.tdvorak.nothingmodes.engine.model.Action,
    automationLabel: (String) -> String?,
    appLabel: (String) -> String,
): String? =
    when (action) {
        is com.tdvorak.nothingmodes.engine.model.Action.Conditional -> actionDiffLabel(context, action.action, automationLabel, appLabel)
        is com.tdvorak.nothingmodes.engine.model.Action.WithPolicy -> actionDiffLabel(context, action.action, automationLabel, appLabel)
        is com.tdvorak.nothingmodes.engine.model.Action.RunMode ->
            automationLabel(action.automationId)?.let { context.getString(StringsR.string.common_current_arrow, it) }
        is com.tdvorak.nothingmodes.engine.model.Action.SetModeEnabled ->
            automationLabel(action.automationId)?.let { context.getString(StringsR.string.common_current_arrow, it) }
        is com.tdvorak.nothingmodes.engine.model.Action.LaunchApp ->
            action.packages
                .takeIf { it.size > 1 }
                ?.joinToString(", ") { appLabel(it) }
                ?.let { context.getString(StringsR.string.common_current_arrow, it) }
        is com.tdvorak.nothingmodes.engine.model.Action.SetAutoRotate ->
            context.getString(StringsR.string.common_current_arrow, localizedOnOff(context, action.on))
        is com.tdvorak.nothingmodes.engine.model.Action.SetScreenRotation ->
            context.getString(StringsR.string.common_current_arrow, localizedScreenOrientation(context, action.orientation))
        is com.tdvorak.nothingmodes.engine.model.Action.SetRefreshRate ->
            context.getString(StringsR.string.common_current_arrow, "${action.hz} Hz")
        is com.tdvorak.nothingmodes.engine.model.Action.SetDnd -> context.getString(StringsR.string.common_current_arrow, localizedEnumLabel(context, action.mode))
        is com.tdvorak.nothingmodes.engine.model.Action.SetBrightness -> context.getString(StringsR.string.common_current_arrow, "${((action.level * 100 + 127) / 255).coerceIn(0, 100)}%")
        is com.tdvorak.nothingmodes.engine.model.Action.SetUltraDim -> context.getString(StringsR.string.common_current_arrow, "${action.percent}%")
        is com.tdvorak.nothingmodes.engine.model.Action.SetBatterySaver -> context.getString(StringsR.string.common_current_arrow, localizedOnOff(context, action.on))
        is com.tdvorak.nothingmodes.engine.model.Action.SetRinger -> context.getString(StringsR.string.common_current_arrow, localizedRingerMode(context, action.mode))
        is com.tdvorak.nothingmodes.engine.model.Action.SetWifi -> context.getString(StringsR.string.common_current_arrow, localizedOnOff(context, action.on))
        is com.tdvorak.nothingmodes.engine.model.Action.SetBluetooth -> context.getString(StringsR.string.common_current_arrow, localizedOnOff(context, action.on))
        is com.tdvorak.nothingmodes.engine.model.Action.SetMobileData -> context.getString(StringsR.string.common_current_arrow, localizedOnOff(context, action.on))
        is com.tdvorak.nothingmodes.engine.model.Action.SetFlashlight -> context.getString(StringsR.string.common_current_arrow, localizedOnOff(context, action.on))
        is com.tdvorak.nothingmodes.engine.model.Action.SetExtraDim -> context.getString(StringsR.string.common_current_arrow, localizedOnOff(context, action.on))
        is com.tdvorak.nothingmodes.engine.model.Action.SetAutoBrightness -> context.getString(StringsR.string.common_current_arrow, localizedOnOff(context, action.on))
        is com.tdvorak.nothingmodes.engine.model.Action.SetGlyph -> context.getString(StringsR.string.common_current_arrow, localizedOnOff(context, action.on))
        is com.tdvorak.nothingmodes.engine.model.Action.SetGlyphInterface -> context.getString(StringsR.string.common_current_arrow, localizedOnOff(context, action.on))
        else -> null
    }

/** Detail text for the action overview dialog - description plus requirement. */
private fun actionDetailText(
    context: Context,
    action: com.tdvorak.nothingmodes.engine.model.Action,
): String {
    val lines = mutableListOf<String>()
    localizedActionFeatureDescription(context, action)?.let { lines += it }
    localizedActionRequirementHint(context, action)?.let { lines += context.getString(StringsR.string.detail_requires_line, it) }
    return lines.joinToString("\n").ifBlank { context.getString(StringsR.string.detail_no_extra_details) }
}

private fun formatPauseRemaining(
    context: Context,
    remainingMillis: Long,
): String {
    val totalSeconds = ((remainingMillis + 999L) / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3_600L
    val minutes = (totalSeconds % 3_600L) / 60L
    val seconds = totalSeconds % 60L
    return when {
        hours > 0 -> context.getString(StringsR.string.detail_duration_hm, hours, minutes)
        minutes > 0 -> context.getString(StringsR.string.detail_duration_ms, minutes, seconds)
        else -> context.getString(StringsR.string.detail_duration_s, seconds)
    }
}

/** "at 09:30" or "at 09:30 tomorrow" - matches the paused-card wording. */
private fun formatPauseEnd(
    context: Context,
    untilMillis: Long,
): String {
    val zone = java.time.ZoneId.systemDefault()
    val time = java.time.ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(untilMillis), zone)
    val now = java.time.ZonedDateTime.now(zone)
    val hm = java.time.format.DateTimeFormatter.ofPattern("HH:mm").format(time)
    return if (time.toLocalDate() != now.toLocalDate()) {
        context.getString(StringsR.string.detail_pause_at_time_tomorrow, hm)
    } else {
        context.getString(StringsR.string.detail_pause_at_time, hm)
    }
}

private const val SHORTCUT_ICON_PX = 192

@Composable
private fun TelemetryCell(
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    onClick: (() -> Unit)? = null,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = NothingShapes.railCard,
        modifier = if (onClick != null) modifier.clickable(onClick = onClick) else modifier,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.72.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = NothingFonts.mono(),
                maxLines = 1,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp, lineHeight = 20.sp, letterSpacing = (-0.34).sp, fontWeight = FontWeight.SemiBold),
                color = valueColor,
                fontFamily = NothingFonts.sans(),
                maxLines = 1,
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp, lineHeight = 12.5.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = NothingFonts.sans(),
                maxLines = 1,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ConflictInspectorSheet(
    automation: Automation?,
    conflicts: List<com.tdvorak.nothingmodes.engine.runtime.ConflictInfo>,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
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
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(NothingSpacing.md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(StringsR.string.detail_conflict_inspector),
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                NothingCircleIconButton(
                    icon = ImageVector.vectorResource(R.drawable.showcase_close),
                    contentDescription = stringResource(StringsR.string.action_close),
                    onClick = onDismiss,
                    subtle = true,
                    sizeDp = 30f,
                )
            }
            Text(
                text = stringResource(StringsR.string.detail_conflict_priority_note, automation?.priority ?: 0),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (conflicts.isEmpty()) {
                Text(
                    text = stringResource(StringsR.string.detail_no_conflicts),
                    style = MaterialTheme.typography.bodyMedium,
                    color = NothingColors.success,
                )
            } else {
                conflicts.forEach { conflict ->
                    androidx.compose.material3.Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = NothingShapes.card,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(NothingSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "${conflict.otherName} (P${conflict.otherPriority})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = stringResource(if (conflict.wins) StringsR.string.detail_conflict_you_win else StringsR.string.detail_conflict_other_wins),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (conflict.wins) NothingColors.success else NothingColors.accent,
                                    fontFamily = NothingFonts.mono(),
                                )
                            }
                            Text(
                                text = stringResource(StringsR.string.detail_conflict_shared_keys, conflict.keys.sorted().joinToString(", ")),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Two balanced columns; mono Nothing labels are too wide for one row. */
