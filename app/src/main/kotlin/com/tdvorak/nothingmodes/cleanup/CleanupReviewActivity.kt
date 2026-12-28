package com.tdvorak.nothingmodes.cleanup

import com.tdvorak.nothingmodes.strings.R as StringsR
import androidx.compose.ui.res.stringResource
import android.content.Context
import android.content.Intent
import com.tdvorak.nothingmodes.strings.AppLocales
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.tdvorak.nothingmodes.capabilities.controllers.CleanupScanner
import com.tdvorak.nothingmodes.engine.runtime.AppUsageFact
import com.tdvorak.nothingmodes.engine.runtime.CleanupFindings
import com.tdvorak.nothingmodes.engine.runtime.DownloadFact
import com.tdvorak.nothingmodes.ui.theme.NothingCompactPillButton
import com.tdvorak.nothingmodes.ui.theme.NothingCard
import com.tdvorak.nothingmodes.ui.theme.NothingDivider
import com.tdvorak.nothingmodes.ui.theme.NothingModesThemeDynamic
import com.tdvorak.nothingmodes.ui.util.setupEdgeToEdge
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing
import com.tdvorak.nothingmodes.ui.theme.NothingTopBar

/**
 * Storage review sheet (#77): the periodic-cleanup scan opens here.
 *
 * Everything is actionable through system surfaces only — uninstall asks the
 * system, file deletion goes through the MediaStore confirmation dialog, and
 * the full picture is always one tap away in system storage settings. The
 * app itself never deletes anything silently.
 */
class CleanupReviewActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocales.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupEdgeToEdge()
        setContent {
            NothingModesThemeDynamic {
                CleanupReviewScreen(onBack = { finish() })
            }
        }
    }

    companion object {
        const val ACTION_REVIEW = "com.tdvorak.nothingmodes.action.CLEANUP_REVIEW"
    }
}

private sealed class ScanState {
    data object Loading : ScanState()

    data class Done(val findings: CleanupFindings, val usageAccess: Boolean) : ScanState()
}

@Composable
private fun CleanupReviewScreen(onBack: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var state by remember { mutableStateOf<ScanState>(ScanState.Loading) }
    var refreshTick by remember { mutableStateOf(0) }

    val deleteLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) {
            // Result does not say which rows died — rescan and let the truth
            // fall out of MediaStore.
            refreshTick++
        }

    LaunchedEffect(refreshTick) {
        val scanner = CleanupScanner(context.applicationContext)
        state = ScanState.Done(scanner.scan(), scanner.hasUsageAccess())
    }

    Column(modifier = Modifier.fillMaxSize()) {
        NothingTopBar(title = stringResource(StringsR.string.cleanup_notif_title), onBack = onBack)
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(NothingSpacing.md),
            verticalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
        ) {
            when (val s = state) {
                ScanState.Loading ->
                    Text(
                        "Scanning…",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                is ScanState.Done -> {
                    if (!s.usageAccess) {
                        NothingCard {
                            Column(modifier = Modifier.padding(NothingSpacing.md)) {
                                Text(
                                    "Usage access is off",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    "Unused-app detection needs usage access. Grant it, then reopen the review.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                NothingCompactPillButton(
                                    text = stringResource(StringsR.string.cleanup_open_usage),
                                    onClick = {
                                        context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                                    },
                                )
                            }
                        }
                    }

                    if (s.findings.unusedApps.isNotEmpty()) {
                        SectionHeader("Rarely used apps")
                        s.findings.unusedApps.forEach { app -> UnusedAppRow(app) }
                    }

                    if (s.findings.oldDownloads.isNotEmpty()) {
                        SectionHeader("Stale downloads")
                        s.findings.oldDownloads.forEach { file ->
                            StaleDownloadRow(
                                file = file,
                                onDelete = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                        val request =
                                            MediaStore.createDeleteRequest(
                                                context.contentResolver,
                                                listOf(Uri.parse(file.uri)),
                                            )
                                        val senderRequest =
                                            androidx.activity.result.IntentSenderRequest
                                                .Builder(request.intentSender)
                                                .build()
                                        runCatching { deleteLauncher.launch(senderRequest) }
                                    }
                                },
                            )
                        }
                    }

                    if (s.findings.isEmpty && s.usageAccess) {
                        Text(
                            "Nothing worth cleaning right now.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    NothingDivider()
                    Text(
                        "MediaStore only exposes part of shared storage to apps. The system screen has the complete picture.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    NothingCompactPillButton(
                        text = stringResource(StringsR.string.cleanup_open_storage),
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS))
                            }.recoverCatching {
                                context.startActivity(Intent(Settings.ACTION_SETTINGS))
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = NothingSpacing.sm),
    )
}

@Composable
private fun UnusedAppRow(app: AppUsageFact) {
    val context = androidx.compose.ui.platform.LocalContext.current
    NothingCard {
        Row(
            modifier = Modifier.fillMaxWidth().padding(NothingSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    app.label,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    buildString {
                        append(
                            if (app.lastUsedMillis <= 0L) {
                                "never used"
                            } else {
                                "unused ${daysAgo(app.lastUsedMillis)}"
                            },
                        )
                        if (app.totalBytes > 0) {
                            append(" · ")
                            append(android.text.format.Formatter.formatShortFileSize(context, app.totalBytes))
                        }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            NothingCompactPillButton(
                text = stringResource(StringsR.string.cleanup_uninstall),
                onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_DELETE, Uri.parse("package:${app.packageName}")),
                        )
                    }
                },
            )
        }
    }
}

@Composable
private fun StaleDownloadRow(
    file: DownloadFact,
    onDelete: () -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    NothingCard {
        Row(
            modifier = Modifier.fillMaxWidth().padding(NothingSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    file.displayName,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    buildString {
                        if (file.isApk) append("leftover installer · ")
                        append("modified ${daysAgo(file.lastModifiedMillis)}")
                        if (file.sizeBytes > 0) {
                            append(" · ")
                            append(android.text.format.Formatter.formatShortFileSize(context, file.sizeBytes))
                        }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            // Below API 30 there is no batch delete confirmation; the row is
            // informational there and the system storage screen does the work.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                NothingCompactPillButton(text = stringResource(StringsR.string.cleanup_delete), onClick = onDelete)
            }
        }
    }
}

private fun daysAgo(epochMillis: Long): String {
    if (epochMillis <= 0L) return "never used"
    val days = (System.currentTimeMillis() - epochMillis) / (24L * 60 * 60 * 1000)
    return when {
        days <= 0L -> "today"
        days == 1L -> "1 day ago"
        days < 30L -> "$days days ago"
        days < 60L -> "1 month ago"
        else -> "${days / 30} months ago"
    }
}
