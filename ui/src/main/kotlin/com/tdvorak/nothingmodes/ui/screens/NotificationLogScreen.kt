package com.tdvorak.nothingmodes.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tdvorak.nothingmodes.strings.R as StringsR
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tdvorak.nothingmodes.data.NothingModesDatabase
import com.tdvorak.nothingmodes.data.entities.NotificationLogEntity
import com.tdvorak.nothingmodes.ui.theme.NothingCard
import com.tdvorak.nothingmodes.ui.theme.NothingDivider
import com.tdvorak.nothingmodes.ui.theme.NothingEmptyState
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingIconCircle
import com.tdvorak.nothingmodes.ui.theme.NothingInput
import com.tdvorak.nothingmodes.ui.theme.NothingListRow
import com.tdvorak.nothingmodes.ui.theme.NothingSectionHeader
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing
import com.tdvorak.nothingmodes.ui.theme.NothingTopBar
import com.tdvorak.nothingmodes.ui.util.rememberUnits
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class NotificationLogViewModel
    @Inject
    constructor(
        db: NothingModesDatabase,
    ) : ViewModel() {
        private val dao = db.notificationLogDao()

        val recent: StateFlow<List<NotificationLogEntity>> =
            dao.getRecentAsFlow(200).stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                emptyList(),
            )
    }

@Composable
fun NotificationLogScreen(
    onBack: () -> Unit,
    viewModel: NotificationLogViewModel = hiltViewModel(),
) {
    val entries by viewModel.recent.collectAsState()
    val units = rememberUnits()
    var query by remember { mutableStateOf("") }
    val filtered =
        remember(entries, query) {
            if (query.isBlank()) {
                entries
            } else {
                entries.filter {
                    it.title.contains(query, true) ||
                        it.text.contains(query, true) ||
                        it.packageName.contains(query, true)
                }
            }
        }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            NothingTopBar(title = stringResource(StringsR.string.screen_notification_log), onBack = onBack)
        },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding),
        ) {
            if (entries.isEmpty()) {
                NothingEmptyState(
                    title = stringResource(StringsR.string.nlog_empty_title),
                    description = stringResource(StringsR.string.nlog_empty_desc),
                )
            } else {
                NothingInput(
                    value = query,
                    onValueChange = { query = it },
                    label = stringResource(StringsR.string.action_search),
                    placeholder = stringResource(StringsR.string.nlog_search_ph),
                    modifier =
                        Modifier.padding(
                            start = NothingSpacing.md,
                            end = NothingSpacing.md,
                            top = NothingSpacing.sm,
                        ),
                )
                if (filtered.isEmpty()) {
                    NothingEmptyState(
                        title = stringResource(StringsR.string.nlog_no_matches),
                        description = stringResource(StringsR.string.nlog_try_different),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding =
                            PaddingValues(
                                start = NothingSpacing.md,
                                end = NothingSpacing.md,
                                top = NothingSpacing.md,
                                bottom = NothingSpacing.xxxl,
                            ),
                    ) {
                        item {
                            NothingSectionHeader(text = stringResource(StringsR.string.nlog_recent_count, filtered.size))
                            NothingCard {
                                filtered.forEachIndexed { index, entry ->
                                    if (index > 0) NothingDivider()
                                    NothingListRow(
                                        title = entry.title.ifEmpty { entry.packageName },
                                        subtitle = listOfNotNull(entry.packageName, entry.text.takeIf { it.isNotEmpty() }).joinToString(" - "),
                                        leading = {
                                            NothingIconCircle(size = 38f) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Notifications,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        },
                                        trailing = {
                                            Text(
                                                text = units.formatTimestamp(entry.postTime),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontFamily = NothingFonts.mono(),
                                            )
                                        },
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(NothingSpacing.lg))
                        }
                    }
                }
            }
        }
    }
}
