package com.tdvorak.nothingmodes.ui.screens

import com.tdvorak.nothingmodes.ui.theme.SpaceGrotesk
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import android.content.Context
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import com.tdvorak.nothingmodes.strings.R as StringsR
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tdvorak.nothingmodes.ui.R
import com.tdvorak.nothingmodes.ui.theme.NothingPodTone
import com.tdvorak.nothingmodes.ui.theme.NothingPopover
import com.tdvorak.nothingmodes.ui.theme.NothingPopoverItem
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tdvorak.nothingmodes.data.NothingModesDatabase
import com.tdvorak.nothingmodes.data.entities.NotificationLogEntity
import com.tdvorak.nothingmodes.engine.model.AutomationType
import com.tdvorak.nothingmodes.ui.theme.NothingBadgeTone
import com.tdvorak.nothingmodes.ui.theme.NothingCardCompact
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
import com.tdvorak.nothingmodes.ui.theme.NothingListRow
import com.tdvorak.nothingmodes.ui.theme.NothingMicroTag
import com.tdvorak.nothingmodes.ui.theme.NothingPillButton
import com.tdvorak.nothingmodes.ui.theme.NothingSearchPill
import com.tdvorak.nothingmodes.ui.theme.NothingShapes
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing
import com.tdvorak.nothingmodes.ui.theme.NothingStatusDot
import com.tdvorak.nothingmodes.ui.util.rememberUnits
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val LOG_PAGE_SIZE = 15
private const val HISTOGRAM_BUCKETS = 12
private const val DAY_MS = 24L * 3_600_000L

private enum class ActivityFilter(val labelRes: Int) {
    ALL(StringsR.string.action_all),
    FAILED(StringsR.string.elog_filter_failed),
    MODES(StringsR.string.screen_modes),
    ROUTINES(StringsR.string.screen_routines),
    REPLAYS(StringsR.string.elog_filter_replays),
    SUPPRESSED(StringsR.string.elog_filter_suppressed),
}

private enum class ActivityTab(val labelRes: Int) {
    EXECUTIONS(StringsR.string.elog_tab_executions),
    NOTIFICATIONS(StringsR.string.elog_tab_notifications),
}

/** User-facing label for an audit kind - raw enum names read as jargon. */
internal fun auditKindLabel(
    kind: String,
    detail: String = "",
    context: Context? = null,
): String {
    if (kind == "ACTION_REPLAYED" && detail.startsWith("reassert:")) {
        return context?.getString(StringsR.string.elog_kind_reasserted) ?: "Re-asserted after unlock"
    }
    if (context != null) {
        if (kind == "SUPPRESSED_DUPLICATE" && detail == "already_active") {
            return context.getString(StringsR.string.elog_kind_already_active)
        }
        val res =
            when (kind) {
                "FIRED" -> StringsR.string.elog_kind_fired
                "ACTION_FAILED" -> StringsR.string.elog_kind_action_failed
                "ACTION_SKIPPED" -> StringsR.string.elog_kind_action_skipped
                "ACTION_REPLAYED" -> StringsR.string.elog_kind_replayed
                "MODE_ACTIVATED" -> StringsR.string.elog_kind_started
                "MODE_DEACTIVATED" -> StringsR.string.elog_kind_ended
                "SUPPRESSED_COOLDOWN" -> StringsR.string.elog_kind_cooldown
                "SUPPRESSED_CONFLICT" -> StringsR.string.elog_kind_conflict
                "SUPPRESSED_DUPLICATE" -> StringsR.string.elog_kind_duplicate
                "CONDITIONS_NOT_MET" -> StringsR.string.elog_kind_cond_not_met
                "BLOCKED_POLICY" -> StringsR.string.elog_kind_blocked_policy
                "RULE_NEEDS_REVIEW" -> StringsR.string.elog_kind_needs_review
                "ERROR" -> StringsR.string.elog_kind_error
                else -> return kind.replace("_", " ").lowercase().replaceFirstChar { it.uppercase() }
            }
        return context.getString(res)
    }
    return when {
        kind == "SUPPRESSED_DUPLICATE" && detail == "already_active" -> "Already active - duplicate edge ignored"
        else ->
            when (kind) {
                "FIRED" -> "Fired"
                "ACTION_FAILED" -> "Action failed"
                "ACTION_SKIPPED" -> "Action skipped"
                "ACTION_REPLAYED" -> "Replayed after unlock"
                "MODE_ACTIVATED" -> "Automation started"
                "MODE_DEACTIVATED" -> "Automation ended"
                "SUPPRESSED_COOLDOWN" -> "Skipped - cooldown"
                "SUPPRESSED_CONFLICT" -> "Skipped - another automation holds a setting"
                "SUPPRESSED_DUPLICATE" -> "Skipped - duplicate event"
                "CONDITIONS_NOT_MET" -> "Conditions not met"
                "BLOCKED_POLICY" -> "Blocked - policy"
                "RULE_NEEDS_REVIEW" -> "Needs review"
                "ERROR" -> "Error"
                else -> kind.replace("_", " ").lowercase().replaceFirstChar { it.uppercase() }
            }
    }
}

internal fun isReportableAuditEvent(
    kind: String,
    detail: String = "",
): Boolean = !(kind == "SUPPRESSED_DUPLICATE" && detail == "already_active") && kind in REPORTABLE_AUDIT_KINDS

/** Computes execution log statistics, counting unlock replays as completed runs. */
internal fun computeExecutionStats(entries: List<AuditEntry>): ExecutionStats {
    val meaningful =
        entries.filterNot { it.kind == "SUPPRESSED_DUPLICATE" && it.detail == "already_active" }
    val total = meaningful.size
    val fired = entries.count { it.kind == "FIRED" }
    val activated = entries.count { it.kind == "MODE_ACTIVATED" }
    val deactivated = entries.count { it.kind == "MODE_DEACTIVATED" }
    val replayed = entries.count { it.kind == "ACTION_REPLAYED" }
    val suppressed = entries.count { it.kind == "SUPPRESSED_COOLDOWN" }
    val notMet = entries.count { it.kind == "CONDITIONS_NOT_MET" }
    val errors = entries.count { it.kind == "ERROR" || it.kind == "ACTION_FAILED" }
    val successful = fired + activated + deactivated + replayed
    val rate = if (total > 0) (successful.toFloat() / total).coerceIn(0f, 1f) else 0f
    return ExecutionStats(total, fired, activated, deactivated, suppressed, notMet, errors, rate)
}

internal fun auditKindExplanation(
    kind: String,
    context: Context? = null,
    detail: String = "",
): String {
    if (kind == "ACTION_REPLAYED" && detail.startsWith("reassert:")) {
        return context?.getString(StringsR.string.elog_exp_reasserted)
            ?: "Nothing OS reverts setting writes made while locked, so Nothing Modes re-applied this automation's settings after unlock."
    }
    if (context != null) {
        val res =
            when (kind) {
                "FIRED" -> StringsR.string.elog_exp_fired
                "ACTION_FAILED" -> StringsR.string.elog_exp_action_failed
                "ACTION_SKIPPED" -> StringsR.string.elog_exp_action_skipped
                "ACTION_REPLAYED" -> StringsR.string.elog_exp_replayed
                "MODE_ACTIVATED" -> StringsR.string.elog_exp_started
                "MODE_DEACTIVATED" -> StringsR.string.elog_exp_ended
                "SUPPRESSED_COOLDOWN" -> StringsR.string.elog_exp_cooldown
                "SUPPRESSED_CONFLICT" -> StringsR.string.elog_exp_conflict
                "SUPPRESSED_DUPLICATE" -> StringsR.string.elog_exp_duplicate
                "END_DEFERRED" -> StringsR.string.elog_exp_end_deferred
                "CONDITIONS_NOT_MET" -> StringsR.string.elog_exp_cond_not_met
                "BLOCKED_POLICY" -> StringsR.string.elog_exp_blocked_policy
                "RULE_NEEDS_REVIEW" -> StringsR.string.elog_exp_needs_review
                "ERROR" -> StringsR.string.elog_exp_error
                else -> StringsR.string.elog_exp_default
            }
        return context.getString(res)
    }
    return when (kind) {
        "FIRED" -> "The trigger was seen and the automation started running its actions."
        "ACTION_FAILED" -> "The automation started, but this action did not complete. The detail is the controller's error; permissions, Shizuku, or a missing device capability are the usual causes."
        "ACTION_SKIPPED" -> "The automation fired, but this action's own only-if requirement was false or unavailable when that apply pass started. The rest of the automation still ran."
        "ACTION_REPLAYED" -> "This action could not run while the phone was locked, so Nothing Modes completed it after unlock."
        "MODE_ACTIVATED" -> "The mode became active and its start actions were applied."
        "MODE_DEACTIVATED" -> "The mode ended. Restore and end actions were applied where configured."
        "SUPPRESSED_COOLDOWN" -> "The trigger was seen again too soon. Cooldown prevents rapid repeated runs."
        "SUPPRESSED_CONFLICT" -> "Another active mode already controls one of the same settings, so this run was skipped rather than fighting over it."
        "SUPPRESSED_DUPLICATE" -> "This exact lifecycle edge was already handled. It is recorded here so the skip is visible instead of silent."
        "END_DEFERRED" -> "The mode reached its end, but its location gate was not satisfied. Nothing Modes postponed the end and will re-check position instead of ending blindly."
        "CONDITIONS_NOT_MET" -> "The trigger fired, but at least one only-if condition was false, so no actions ran."
        "BLOCKED_POLICY" -> "Android or Nothing Modes policy blocked the run. Check the detail and permission health."
        "RULE_NEEDS_REVIEW" -> "This automation needs review before it can run, usually because its capabilities or rules changed."
        "ERROR" -> "Something unexpected failed inside the automation engine. The detail is the technical error."
        else -> "Engine event recorded by Nothing Modes."
    }
}

internal val REPORTABLE_AUDIT_KINDS =
    setOf(
        "SUPPRESSED_COOLDOWN",
        "SUPPRESSED_CONFLICT",
        "SUPPRESSED_DUPLICATE",
        "CONDITIONS_NOT_MET",
        "BLOCKED_POLICY",
        "END_DEFERRED",
        "RULE_NEEDS_REVIEW",
        "ERROR",
        "ACTION_FAILED",
        "ACTION_SKIPPED",
    )

internal fun auditReportContext(
    entry: AuditEntry,
    automationName: String,
    formattedTime: String,
): String =
    listOf(
        "Execution log report",
        "Event: ${auditKindLabel(entry.kind, entry.detail)}",
        "Mode: $automationName",
        "Automation id: ${entry.automationId}",
        "Time: $formattedTime",
        "Detail: ${entry.detail.ifBlank { "-" }}",
        "Meaning: ${auditKindExplanation(entry.kind, detail = entry.detail)}",
    ).joinToString("\n")


private fun clockTime(millis: Long, clock12h: Boolean): String =
    DateTimeFormatter
        .ofPattern(if (clock12h) "h:mm a" else "HH:mm")
        .withZone(ZoneId.systemDefault())
        .format(Instant.ofEpochMilli(millis))

private fun hourLabel(millis: Long): String =
    DateTimeFormatter
        .ofPattern("HH")
        .withZone(ZoneId.systemDefault())
        .format(Instant.ofEpochMilli(millis))

private fun formatLatency(ms: Long): String =
    if (ms >= 1000) "%.1f s".format(ms / 1000f) else "$ms ms"

data class AuditEntry(
    val automationId: String,
    val kind: String,
    val timestamp: Long,
    val detail: String,
    val latencyMillis: Long = 0,
)

data class ExecutionStats(
    val totalEvents: Int,
    val firedCount: Int,
    val modeActivatedCount: Int,
    val modeDeactivatedCount: Int,
    val suppressedCount: Int,
    val conditionsNotMetCount: Int,
    val errorCount: Int,
    val successRate: Float,
)

data class HourBucket(
    val index: Int,
    val total: Int,
    val errors: Int,
    val startMillis: Long,
    val endMillis: Long,
)

@HiltViewModel
class ExecutionLogViewModel
    @Inject
    constructor(
        db: NothingModesDatabase,
    ) : ViewModel() {
        private val _entries = MutableStateFlow<List<AuditEntry>>(emptyList())
        val entries: StateFlow<List<AuditEntry>> = _entries.asStateFlow()

        private val _last24h = MutableStateFlow<List<AuditEntry>>(emptyList())
        val last24h: StateFlow<List<AuditEntry>> = _last24h.asStateFlow()

        private val _stats = MutableStateFlow(ExecutionStats(0, 0, 0, 0, 0, 0, 0, 0f))
        val stats: StateFlow<ExecutionStats> = _stats.asStateFlow()

        private val _names = MutableStateFlow<Map<String, String>>(emptyMap())
        val names: StateFlow<Map<String, String>> = _names.asStateFlow()
        private val _types = MutableStateFlow<Map<String, AutomationType>>(emptyMap())
        val types: StateFlow<Map<String, AutomationType>> = _types.asStateFlow()

        val notifications: StateFlow<List<NotificationLogEntity>> =
            db.notificationLogDao().getRecentAsFlow(120).stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                emptyList(),
            )

        private val auditDao = db.auditDao()

        init {
            viewModelScope.launch {
                db.automationDao().observeAll().collect { list ->
                    _names.value = list.associate { it.id to it.name }
                    _types.value = list.associate { it.id to it.type }
                }
            }
            viewModelScope.launch {
                auditDao.observeRecent(500).collect { entities ->
                    val mapped =
                        entities.map { entity ->
                            AuditEntry(
                                automationId = entity.automationId,
                                kind = entity.kind,
                                timestamp = entity.atMillis,
                                detail = entity.detail,
                                latencyMillis = entity.latencyMillis,
                            )
                        }
                    _entries.value = mapped
                    _stats.value = computeExecutionStats(mapped)
                }
            }
            viewModelScope.launch {
                val since = System.currentTimeMillis() - DAY_MS
                auditDao.observeSince(since).collect { entities ->
                    _last24h.value =
                        entities.map { entity ->
                            AuditEntry(
                                automationId = entity.automationId,
                                kind = entity.kind,
                                timestamp = entity.atMillis,
                                detail = entity.detail,
                                latencyMillis = entity.latencyMillis,
                            )
                        }
                }
            }
        }
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExecutionLogScreen(
    onBack: () -> Unit,
    bottomBar: @Composable () -> Unit = {},
    onCreateRoutineFromNotification: ((packageName: String) -> Unit)? = null,
    onOpenFullNotificationLog: (() -> Unit)? = null,
    onOpenAutomation: ((String) -> Unit)? = null,
    viewModel: ExecutionLogViewModel = hiltViewModel(),
) {
    val entries by viewModel.entries.collectAsState()
    val last24h by viewModel.last24h.collectAsState()
    val stats by viewModel.stats.collectAsState()
    val names by viewModel.names.collectAsState()
    val types by viewModel.types.collectAsState()
    val notifications by viewModel.notifications.collectAsState()
    val units = rememberUnits()
    val clipboard = LocalClipboardManager.current

    var tab by rememberSaveable { mutableStateOf(ActivityTab.EXECUTIONS) }
    var page by remember { mutableIntStateOf(0) }
    var modeMenu by remember { mutableStateOf(false) }
    var filter by rememberSaveable { mutableStateOf(ActivityFilter.ALL) }
    var notificationQuery by rememberSaveable { mutableStateOf("") }
    val appLabel = rememberAppLabelResolver()
    val visibleNotifications = remember(notifications, notificationQuery) {
        val term = notificationQuery.trim()
        notifications.filter { listOf(it.packageName, it.title, it.text).any { value -> value.contains(term, ignoreCase = true) } }
    }
    var selectedModeId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedBucketIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    var diagnosticEntry by remember { mutableStateOf<AuditEntry?>(null) }
    var reportContext by remember { mutableStateOf<String?>(null) }

    val nowMillis = remember(last24h) { System.currentTimeMillis() }
    val buckets =
        remember(last24h, nowMillis) {
            val start = nowMillis - DAY_MS
            val bucketWidth = DAY_MS / HISTOGRAM_BUCKETS
            (0 until HISTOGRAM_BUCKETS).map { idx ->
                val bStart = start + idx * bucketWidth
                val bEnd = if (idx == HISTOGRAM_BUCKETS - 1) nowMillis + 1L else bStart + bucketWidth
                val inBucket = last24h.filter { it.timestamp in bStart until bEnd }
                HourBucket(
                    index = idx,
                    total = inBucket.size,
                    errors = inBucket.count { it.kind == "ERROR" || it.kind == "ACTION_FAILED" },
                    startMillis = bStart,
                    endMillis = bEnd,
                )
            }
        }

    val filteredEntries =
        remember(entries, selectedModeId, selectedBucketIndex, buckets, filter, types) {
            val bucket = selectedBucketIndex?.let { buckets.getOrNull(it) }
            entries.filter { entry ->
                val modeOk = selectedModeId == null || entry.automationId == selectedModeId
                val bucketOk = bucket == null || entry.timestamp in bucket.startMillis until bucket.endMillis
                val kindOk = when (filter) {
                    ActivityFilter.ALL -> true
                    ActivityFilter.FAILED -> entry.kind == "ACTION_FAILED" || entry.kind == "ERROR"
                    ActivityFilter.MODES -> types[entry.automationId] == AutomationType.MODE
                    ActivityFilter.ROUTINES -> types[entry.automationId] == AutomationType.ROUTINE
                    ActivityFilter.REPLAYS -> entry.kind == "ACTION_REPLAYED"
                    ActivityFilter.SUPPRESSED -> entry.kind.startsWith("SUPPRESSED_")
                }
                modeOk && bucketOk && kindOk
            }
        }

    val pageCount = maxOf(1, (filteredEntries.size + LOG_PAGE_SIZE - 1) / LOG_PAGE_SIZE)
    val safePage = page.coerceIn(0, pageCount - 1)
    val pageEntries = filteredEntries.drop(safePage * LOG_PAGE_SIZE).take(LOG_PAGE_SIZE)

    val modeFilterOptions =
        remember(entries, names) {
            entries.map { it.automationId }.distinct().sortedBy { names[it] ?: it }
        }

    reportContext?.let { contextText ->
        FeedbackDialog(
            onDismiss = { reportContext = null },
            diagnosticContext = contextText,
        )
    }

    diagnosticEntry?.let { entry ->
        val modeName = names[entry.automationId] ?: entry.automationId
        val formattedTime = units.formatTimestamp(entry.timestamp)
        val report = auditReportContext(entry, modeName, formattedTime)
        val color = when {
            entry.kind == "ERROR" || entry.kind == "ACTION_FAILED" -> NothingColors.accent
            isReportableAuditEvent(entry.kind, entry.detail) || entry.kind.startsWith("SUPPRESSED_") -> NothingColors.warning
            else -> NothingColors.success
        }
        ModalBottomSheet(
            onDismissRequest = { diagnosticEntry = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            shape = NothingShapes.dialog,
            containerColor = MaterialTheme.colorScheme.surface,
            scrimColor = NothingColors.sheetScrim,
            dragHandle = { NothingDragHandle() },
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().verticalScroll(rememberScrollState())
                    .padding(start = 18.dp, end = 18.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val latency = entry.latencyMillis.takeIf { it > 0 }?.let(::formatLatency)
                    NothingEyebrow(listOfNotNull(formattedTime, latency).joinToString(" - "), modifier = Modifier.weight(1f))
                    NothingCircleIconButton(ImageVector.vectorResource(R.drawable.showcase_close), stringResource(StringsR.string.action_close), { diagnosticEntry = null }, subtle = true, sizeDp = 30f)
                }
                val diagCtx = LocalContext.current
                Text(
                    text = "$modeName - ${auditKindLabel(entry.kind, entry.detail, diagCtx)}",
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                    fontFamily = SpaceGrotesk,
                )
                Text(
                    text = entry.detail.ifBlank { auditKindLabel(entry.kind, context = diagCtx) },
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = NothingFonts.mono(),
                    color = color,
                    modifier = Modifier.fillMaxWidth().clip(NothingShapes.compact)
                        .background(color.copy(alpha = 0.1f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                )
                Text(
                    text = auditKindExplanation(entry.kind, diagCtx, entry.detail),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NothingCompactPillButton(stringResource(StringsR.string.elog_copy_report), { clipboard.setText(AnnotatedString(report)) }, Modifier.weight(1f))
                    if (onOpenAutomation != null && entry.automationId in names) {
                        NothingCompactPillButton(
                            stringResource(StringsR.string.elog_open_mode),
                            {
                                diagnosticEntry = null
                                onOpenAutomation(entry.automationId)
                            },
                            Modifier.weight(1f),
                            active = true,
                        )
                    }
                }
                if (isReportableAuditEvent(entry.kind, entry.detail)) {
                    NothingGhostButton(stringResource(StringsR.string.elog_report_issue), {
                        reportContext = report
                        diagnosticEntry = null
                    })
                }
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                NothingEditorialHeader {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ActivityTab.entries.forEach { item ->
                            NothingEditorialTab(stringResource(item.labelRes), tab == item) { tab = item }
                        }
                    }
                }
            },
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                if (tab == ActivityTab.NOTIFICATIONS) {
                    if (notifications.isEmpty()) {
                        Box(
                            Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp).padding(bottom = 112.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            NothingEmptyState(
                                title = stringResource(StringsR.string.nlog_empty_title),
                                description = stringResource(StringsR.string.elog_notifs_empty_desc),
                                icon = ImageVector.vectorResource(R.drawable.showcase_bell),
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding =
                                PaddingValues(
                                    start = 20.dp,
                                    end = 20.dp,
                                    top = 12.dp,
                                    bottom = 112.dp,
                                ),
                            verticalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                        ) {
                            item {
                                NothingSearchPill(notificationQuery, { notificationQuery = it }, stringResource(StringsR.string.elog_filter_alerts_ph))
                            }
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    NothingEyebrow(stringResource(StringsR.string.elog_captured_alerts, visibleNotifications.size))
                                    if (onOpenFullNotificationLog != null) {
                                        NothingCompactPillButton(
                                            text = stringResource(StringsR.string.elog_full_log),
                                            onClick = onOpenFullNotificationLog,
                                        )
                                    }
                                }
                            }
                            if (visibleNotifications.isEmpty()) {
                                item { Text(stringResource(StringsR.string.elog_no_notifs_match), style = MaterialTheme.typography.bodySmall) }
                            }
                            item {
                                Column {
                                    visibleNotifications.forEachIndexed { index, note ->
                                        if (index > 0) NothingDivider()
                                        Row(
                                            modifier =
                                                Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = NothingSpacing.sm),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            NothingIconCircle(size = 32f) {
                                                Icon(
                                                    imageVector = ImageVector.vectorResource(R.drawable.showcase_bell),
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(NothingSpacing.sm))
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = "${appLabel(note.packageName)} - ${note.title.ifEmpty { stringResource(StringsR.string.enum_volume_notification) }}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text =
                                                        listOfNotNull(
                                                            note.text.takeIf { it.isNotEmpty() },
                                                        ).joinToString(" - "),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                NothingEyebrow(
                                                    text = clockTime(note.postTime, units.clock12h),
                                                    color = NothingColors.muted,
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(NothingSpacing.xs))
                                            if (onCreateRoutineFromNotification != null) {
                                                NothingCompactPillButton(
                                                    text = stringResource(StringsR.string.elog_add_routine_chip),
                                                    onClick = { onCreateRoutineFromNotification(note.packageName) },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (entries.isEmpty()) {
                    Box(
                        Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp).padding(bottom = 112.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        NothingEmptyState(
                            title = stringResource(StringsR.string.elog_empty_title),
                            description = stringResource(StringsR.string.elog_empty_desc),
                            icon = ImageVector.vectorResource(R.drawable.showcase_activity),
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding =
                            PaddingValues(
                                start = 20.dp,
                                end = 20.dp,
                                top = 12.dp,
                                bottom = 112.dp,
                            ),
                    ) {
                        item {
                            val replayCount = entries.count { it.kind == "ACTION_REPLAYED" }
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        String.format(androidx.compose.ui.platform.LocalLocale.current.platformLocale, "%.1f%%", stats.successRate * 100),
                                        style = MaterialTheme.typography.displayMedium.copy(fontSize = 50.sp, lineHeight = 48.sp),
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    NothingEyebrow(stringResource(StringsR.string.elog_stats_summary, stats.totalEvents, replayCount))
                                }
                                if (stats.errorCount > 0) {
                                    NothingMicroTag(
                                        stringResource(StringsR.string.elog_stats_failed, stats.errorCount),
                                        tone = NothingBadgeTone.RED,
                                        modifier = Modifier.padding(top = 6.dp),
                                    )
                                }
                            }

                        Spacer(Modifier.height(18.dp))
                        NothingCardCompact {
                            val maxCount = maxOf(1, buckets.maxOfOrNull { it.total } ?: 1)
                            val hourFormat = remember { DateTimeFormatter.ofPattern("HH").withZone(ZoneId.systemDefault()) }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                buckets.forEach { bucket ->
                                    val dots = if (bucket.total == 0) 0 else ((bucket.total.toFloat() / maxCount) * 6).toInt().coerceIn(1, 6)
                                    val selected = selectedBucketIndex == bucket.index
                                    Column(
                                        modifier = Modifier.weight(1f).clip(NothingShapes.compact)
                                            .background(if (selected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
                                            .clickable {
                                                selectedBucketIndex = if (selected) null else bucket.index
                                                page = 0
                                            }
                                            .padding(vertical = 5.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        for (level in 6 downTo 1) {
                                            val color = when {
                                                level > dots -> MaterialTheme.colorScheme.surfaceContainerHighest
                                                level == dots && bucket.errors > 0 -> NothingColors.accent
                                                else -> MaterialTheme.colorScheme.onSurface
                                            }
                                            NothingStatusDot(color, size = 5f)
                                        }
                                        Text(
                                            hourFormat.format(Instant.ofEpochMilli(bucket.startMillis)),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp, lineHeight = 9.sp),
                                            color = if (selected) MaterialTheme.colorScheme.onSurface else NothingColors.muted,
                                        )
                                    }
                                }
                            }
                        }
                        selectedBucketIndex?.let { index ->
                            val bucket = buckets[index]
                            Row(
                                Modifier.fillMaxWidth().padding(top = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                NothingEyebrow(stringResource(StringsR.string.elog_hour_window, hourLabel(bucket.startMillis), bucket.total), Modifier.weight(1f))
                                NothingCompactPillButton(stringResource(StringsR.string.elog_clear_hour), {
                                    selectedBucketIndex = null
                                    page = 0
                                })
                            }
                        }

                        Spacer(Modifier.height(18.dp))
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box {
                                androidx.compose.material3.Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = NothingShapes.pill,
                                    modifier = Modifier.clickable { modeMenu = true },
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    ) {
                                        Text(
                                            text = selectedModeId?.let { names[it] ?: it }?.take(16) ?: stringResource(StringsR.string.elog_all_modes),
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, fontFamily = SpaceGrotesk),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                        )
                                        Icon(
                                            imageVector = ImageVector.vectorResource(R.drawable.showcase_chev_down),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(12.dp),
                                        )
                                    }
                                }
                                NothingPopover(modeMenu, { modeMenu = false }) {
                                    (listOf(null) + modeFilterOptions).forEach { id ->
                                        NothingPopoverItem(
                                            label = id?.let { names[it] ?: it } ?: stringResource(StringsR.string.elog_all_modes),
                                            checked = selectedModeId == id,
                                            onClick = {
                                                selectedModeId = id
                                                modeMenu = false
                                                page = 0
                                            },
                                        )
                                    }
                                }
                            }
                            Row(
                                Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                ActivityFilter.entries.forEach { option ->
                                    NothingFilterChip(stringResource(option.labelRes), option == filter, {
                                        filter = option
                                        page = 0
                                    })
                                }
                            }
                        }
                    }

                    // Paginated timeline with tappable diagnostic sheets.
                    item {
                        Spacer(modifier = Modifier.height(NothingSpacing.lg))
                        Column {
                            if (pageEntries.isEmpty()) {
                                Text(
                                    text = stringResource(StringsR.string.elog_no_events_match),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = NothingSpacing.md),
                                )
                            }
                            pageEntries.forEachIndexed { index, entry ->
                                val isError = entry.kind == "ERROR" || entry.kind == "ACTION_FAILED"
                                val kindColor =
                                    when (entry.kind) {
                                        "FIRED", "MODE_ACTIVATED", "ACTION_REPLAYED" -> MaterialTheme.colorScheme.primary
                                        "ERROR", "ACTION_FAILED" -> NothingColors.accent
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                val zone = ZoneId.systemDefault()
                                val day = Instant.ofEpochMilli(entry.timestamp).atZone(zone).toLocalDate()
                                val previous = pageEntries.getOrNull(index - 1)?.let { Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate() }
                                if (day != previous) {
                                    val today = LocalDate.now(zone)
                                    NothingEyebrow(
                                        when (day) {
                                            today -> stringResource(StringsR.string.qd_today)
                                            today.minusDays(1) -> stringResource(StringsR.string.elog_yesterday)
                                            else -> day.toString()
                                        },
                                        Modifier.padding(vertical = 6.dp),
                                    )
                                } else {
                                    NothingDivider()
                                }
                                val latencySuffix =
                                    if (entry.latencyMillis > 0) {
                                        " - ${formatLatency(entry.latencyMillis)}"
                                    } else {
                                        ""
                                    }
                                val entryCtx = LocalContext.current
                                NothingListRow(
                                    title = auditKindLabel(entry.kind, entry.detail, entryCtx),
                                    titleColor = if (isError) NothingColors.accent else null,
                                    subtitle =
                                        (names[entry.automationId] ?: entry.automationId) +
                                            (if (entry.detail.isNotEmpty()) " - ${entry.detail}" else "") +
                                            latencySuffix,
                                    onClick = { diagnosticEntry = entry },
                                    leading = {
                                        val podTone =
                                            when {
                                                isError -> NothingPodTone.RED
                                                entry.kind.startsWith("SUPPRESSED") -> NothingPodTone.AMBER
                                                else -> NothingPodTone.DEFAULT
                                            }
                                        val iconRes =
                                            when {
                                                entry.kind == "ACTION_REPLAYED" -> R.drawable.showcase_lock
                                                isError -> R.drawable.showcase_alert
                                                entry.kind.startsWith("SUPPRESSED") -> R.drawable.showcase_shield
                                                entry.kind == "MODE_DEACTIVATED" -> R.drawable.showcase_check_circle
                                                entry.kind == "MODE_ACTIVATED" || entry.kind == "FIRED" -> R.drawable.showcase_bolt
                                                else -> R.drawable.showcase_bell
                                            }
                                        val tint =
                                            when (podTone) {
                                                NothingPodTone.RED -> NothingColors.accent
                                                NothingPodTone.AMBER -> NothingColors.warning
                                                else -> MaterialTheme.colorScheme.onSurface
                                            }
                                        NothingIconCircle(size = 32f, tone = podTone) {
                                            Icon(
                                                imageVector = ImageVector.vectorResource(iconRes),
                                                contentDescription = null,
                                                tint = tint,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    },
                                    trailing = {
                                        Text(
                                            text = clockTime(entry.timestamp, units.clock12h),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isError) NothingColors.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontFamily = NothingFonts.mono(),
                                        )
                                    },
                                )
                            }
                            if (pageCount > 1) {
                                NothingDivider()
                                Row(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = NothingSpacing.sm),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = stringResource(StringsR.string.elog_newer),
                                        style = MaterialTheme.typography.labelSmall,
                                        color =
                                            if (safePage > 0) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                        fontFamily = NothingFonts.mono(),
                                        modifier =
                                            Modifier
                                                .clickable(enabled = safePage > 0) { page = safePage - 1 }
                                                .padding(NothingSpacing.sm),
                                    )
                                    Text(
                                        text = "${safePage + 1} / $pageCount",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontFamily = NothingFonts.mono(),
                                        modifier = Modifier.padding(NothingSpacing.sm),
                                    )
                                    Text(
                                        text = stringResource(StringsR.string.elog_older),
                                        style = MaterialTheme.typography.labelSmall,
                                        color =
                                            if (safePage < pageCount - 1) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                        fontFamily = NothingFonts.mono(),
                                        modifier =
                                            Modifier
                                                .clickable(enabled = safePage < pageCount - 1) { page = safePage + 1 }
                                                .padding(NothingSpacing.sm),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        }
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
            bottomBar()
        }
    }
}
