package com.tdvorak.nothingmodes.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.tdvorak.nothingmodes.strings.R as StringsR
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewModelScope
import com.tdvorak.nothingmodes.capabilities.CapabilitiesCache
import com.tdvorak.nothingmodes.engine.runtime.AutomationStore
import com.tdvorak.nothingmodes.ui.theme.NothingCard
import com.tdvorak.nothingmodes.ui.theme.NothingColors
import com.tdvorak.nothingmodes.ui.theme.NothingDivider
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingGhostButton
import com.tdvorak.nothingmodes.ui.theme.NothingLabel
import com.tdvorak.nothingmodes.ui.theme.NothingLedBar
import com.tdvorak.nothingmodes.ui.theme.NothingPillButton
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing
import com.tdvorak.nothingmodes.ui.theme.NothingStatusDot
import com.tdvorak.nothingmodes.ui.theme.NothingTopBar
import com.tdvorak.nothingmodes.ui.util.PermissionHealth
import com.tdvorak.nothingmodes.ui.util.SystemDiagnostics
import com.tdvorak.nothingmodes.ui.util.isFailing
import com.tdvorak.nothingmodes.ui.util.permissionHealth
import com.tdvorak.nothingmodes.ui.util.systemDiagnostics
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PermissionHealthViewModel
    @Inject
    constructor(
        @ApplicationContext private val context: android.content.Context,
        private val store: AutomationStore,
    ) : ViewModel() {
        private val _rows = MutableStateFlow<List<PermissionHealth>>(emptyList())
        val rows: StateFlow<List<PermissionHealth>> = _rows.asStateFlow()

        private val _loading = MutableStateFlow(true)
        val loading: StateFlow<Boolean> = _loading.asStateFlow()

        private val _diagnostics = MutableStateFlow(systemDiagnostics(context))
        val diagnostics: StateFlow<SystemDiagnostics> = _diagnostics.asStateFlow()

        init {
            load()
        }

        fun load() {
            viewModelScope.launch {
                val caps = CapabilitiesCache.refresh(context)
                _rows.value = permissionHealth(context, caps, store.all())
                _diagnostics.value = systemDiagnostics(context)
                _loading.value = false
            }
        }
    }

@Composable
fun PermissionHealthScreen(
    onBack: () -> Unit,
    viewModel: PermissionHealthViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val rows by viewModel.rows.collectAsState()
    val loading by viewModel.loading.collectAsState()
    val diagnostics by viewModel.diagnostics.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current
    var reportRow by remember { mutableStateOf<PermissionHealth?>(null) }

    // Grants are toggled in system settings - re-check on resume.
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

    reportRow?.let { row ->
        FeedbackDialog(
            onDismiss = { reportRow = null },
            diagnosticContext = permissionReportContext(row),
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            NothingTopBar(
                title = stringResource(StringsR.string.ph_title),
                onBack = onBack,
            )
        },
    ) { padding ->
        if (loading) {
            Box(modifier = Modifier.fillMaxSize().padding(padding))
        } else {
            LazyColumn(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(padding),
                contentPadding =
                    PaddingValues(
                        horizontal = NothingSpacing.md,
                        vertical = NothingSpacing.lg,
                    ),
                verticalArrangement = Arrangement.spacedBy(NothingSpacing.md),
            ) {
                item(key = "summary") {
                    val grantedCount = rows.count { it.granted }
                    val failingCount = rows.count { it.isFailing }
                    val ledCount = 7
                    val litDots =
                        if (rows.isEmpty()) {
                            0
                        } else {
                            ((grantedCount.toFloat() / rows.size) * ledCount).toInt().coerceIn(0, ledCount)
                        }
                    NothingCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = stringResource(StringsR.string.ph_granted_summary, grantedCount, rows.size),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text =
                                        if (failingCount == 0) {
                                            stringResource(StringsR.string.ph_all_ready)
                                        } else {
                                            pluralStringResource(StringsR.plurals.ph_missing_summary, failingCount, failingCount)
                                        },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            NothingLedBar(
                                total = ledCount,
                                filled = litDots,
                                activeColor = if (failingCount > 0) NothingColors.accent else MaterialTheme.colorScheme.onSurface,
                                dotSizeDp = 7f,
                            )
                        }
                    }
                }
                item(key = "diagnostics") {
                    DiagnosticsCard(diagnostics)
                }
                items(rows, key = { it.label }) { row ->
                    HealthRow(
                        row = row,
                        onFix = { row.fix(context) },
                        onReport = { reportRow = row },
                    )
                }
            }
        }
    }
}

@Composable
private fun DiagnosticsCard(diagnostics: SystemDiagnostics) {
    val context = LocalContext.current
    val timeFormat = remember(context) { android.text.format.DateFormat.getTimeFormat(context) }
    val dateFormat = remember(context) { android.text.format.DateFormat.getMediumDateFormat(context) }
    NothingCard {
        Text(
            text = stringResource(StringsR.string.ph_diag_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        DiagnosticsLine(
            ok = diagnostics.batteryOptimizationExempt,
            label = stringResource(StringsR.string.ph_diag_battery),
            value =
                stringResource(
                    if (diagnostics.batteryOptimizationExempt) {
                        StringsR.string.ph_diag_battery_ok
                    } else {
                        StringsR.string.ph_diag_battery_opt
                    },
                ),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.xs))
        DiagnosticsLine(
            ok = diagnostics.exactAlarmsAllowed,
            label = stringResource(StringsR.string.ph_diag_exact_alarms),
            value =
                stringResource(
                    if (diagnostics.exactAlarmsAllowed) {
                        StringsR.string.ph_diag_exact_ok
                    } else {
                        StringsR.string.ph_diag_exact_off
                    },
                ),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.xs))
        val next = diagnostics.nextAlarmAtMillis
        DiagnosticsLine(
            ok = true,
            label = stringResource(StringsR.string.ph_diag_next_alarm),
            value =
                if (next == null) {
                    stringResource(StringsR.string.ph_diag_next_alarm_none)
                } else {
                    val date = java.util.Date(next)
                    "${dateFormat.format(date)} ${timeFormat.format(date)}"
                },
        )
    }
}

@Composable
private fun DiagnosticsLine(
    ok: Boolean,
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
    ) {
        NothingStatusDot(
            color = if (ok) MaterialTheme.colorScheme.primary else NothingColors.warning,
            size = 6f,
            modifier = Modifier.padding(top = 6.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun HealthRow(
    row: PermissionHealth,
    onFix: () -> Unit,
    onReport: () -> Unit,
) {
    NothingCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = row.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(NothingSpacing.xs))
                Text(
                    text = row.detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.width(NothingSpacing.md))
            Row(verticalAlignment = Alignment.CenterVertically) {
                NothingStatusDot(
                    color =
                        if (row.granted) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            NothingColors.accent
                        },
                    size = 6f,
                )
                Spacer(modifier = Modifier.width(NothingSpacing.xs))
                Text(
                    text =
                        stringResource(
                            when {
                                row.granted -> StringsR.string.ph_status_granted
                                row.degradedOnly -> StringsR.string.ph_status_optional
                                else -> StringsR.string.ph_status_missing
                            },
                        ),
                    style = MaterialTheme.typography.labelSmall,
                    color =
                        if (row.granted) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    fontFamily = NothingFonts.mono(),
                )
            }
        }

        if (!row.granted && row.affectedModes.isNotEmpty()) {
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingDivider()
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            val shown = row.affectedModes.take(3)
            val extra = row.affectedModes.size - shown.size
            val joined = shown.joinToString(", ")
            NothingLabel(
                text =
                    if (extra > 0) {
                        stringResource(StringsR.string.ph_affects_more, joined, extra)
                    } else {
                        stringResource(StringsR.string.ph_affects, joined)
                    },
                color = if (row.isFailing) NothingColors.accent else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (!row.granted) {
            Spacer(modifier = Modifier.height(NothingSpacing.md))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NothingPillButton(
                    text = row.fixLabel,
                    onClick = onFix,
                    modifier = Modifier.weight(1f),
                )
                NothingGhostButton(
                    text = stringResource(StringsR.string.ph_report),
                    onClick = onReport,
                )
            }
        }
    }
}

internal fun permissionReportContext(row: PermissionHealth): String =
    listOf(
        "Permission health report",
        "Permission: ${row.label}",
        "State: " + if (row.degradedOnly) "optional, not enabled" else "missing",
        "What it affects: ${row.detail}",
        "Affected modes: " + (row.affectedModes.takeIf { it.isNotEmpty() }?.joinToString(", ") ?: "-"),
        "Suggested fix: ${row.fixLabel}",
    ).joinToString("\n")
