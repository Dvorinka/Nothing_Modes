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
import androidx.compose.ui.unit.dp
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
            NothingTopBar(title = "Notification Log", onBack = onBack)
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
                    title = "No notifications logged",
                    description = "Posted notifications will appear here",
                )
            } else {
                NothingInput(
                    value = query,
                    onValueChange = { query = it },
                    label = "Search",
                    placeholder = "Filter by app, title, or text",
                    modifier =
                        Modifier.padding(
                            start = NothingSpacing.md,
                            end = NothingSpacing.md,
                            top = NothingSpacing.sm,
                        ),
                )
                if (filtered.isEmpty()) {
                    NothingEmptyState(
                        title = "No matches",
                        description = "Try a different search term",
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
                            NothingSectionHeader(text = "Recent (${filtered.size})")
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
