package com.tdvorak.nothingmodes.ui.components

import androidx.compose.ui.platform.LocalConfiguration
import com.tdvorak.nothingmodes.ui.theme.NothingPopoverItem
import com.tdvorak.nothingmodes.ui.theme.NothingPopover
import com.tdvorak.nothingmodes.ui.theme.NothingCompactPillButton
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import android.content.Context
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.tdvorak.nothingmodes.strings.R as StringsR
import com.tdvorak.nothingmodes.ui.R
import com.tdvorak.nothingmodes.ui.theme.NothingBadgeTone
import com.tdvorak.nothingmodes.ui.theme.NothingCard
import com.tdvorak.nothingmodes.ui.theme.NothingCircleIconButton
import com.tdvorak.nothingmodes.ui.theme.NothingColors
import com.tdvorak.nothingmodes.ui.theme.NothingDivider
import com.tdvorak.nothingmodes.ui.theme.NothingEyebrow
import com.tdvorak.nothingmodes.ui.theme.NothingFilterChip
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingIconCircle
import com.tdvorak.nothingmodes.ui.theme.NothingMicroTag
import com.tdvorak.nothingmodes.ui.theme.NothingSearchPill
import com.tdvorak.nothingmodes.ui.theme.NothingSectionHeader
import com.tdvorak.nothingmodes.ui.theme.NothingShapes
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing

/** A single catalog row: label, category grouping, icon, one-line description,
 *  and capability badges (e.g. "SHIZUKU", "LOC") shown when the entry cannot run. */
data class CatalogEntry(
    val label: String,
    val category: String,
    val icon: ImageVector,
    val description: String = "",
    val badges: List<String> = emptyList(),
    /** Red-accented icon circle - used for the Glyph group, the app's signature. */
    val accent: Boolean = false,
    /** Whether the action can automatically revert when a mode ends. */
    val reversible: Boolean = false,
    val ready: Boolean = badges.isEmpty(),
    val newEngine: Boolean = false,
    val playSafe: Boolean = true,
    /** Non-localized search keywords (English/technical names) so users can find items in any language. */
    val searchAliases: String = "",
)

/** An extra caller-defined chip filter (e.g. "No Shizuku", "Needs setup").
 *  Selected by label so it survives recomposition and process death. */
data class CatalogFilter(
    val label: String,
    val exclusiveGroup: String? = null,
    val matches: (CatalogEntry) -> Boolean,
)

/** Saver for the active category chip set. */
private val CatalogCategorySaver: Saver<Set<String>, String> =
    Saver(
        save = { it.joinToString(",") },
        restore = { if (it.isEmpty()) emptySet() else it.split(",").toSet() },
    )

/**
 * One unified picker list used by the trigger, condition, and action catalogs.
 * Renders a search field, category chips, and category-grouped cards of
 * [CatalogRow]s. The caller supplies the entries and the click handler, so each
 * kind (trigger/condition/action) limits what is shown while the look stays
 * identical.
 */
@Composable
fun CatalogPickerContent(
    entries: List<CatalogEntry>,
    onSelect: (CatalogEntry) -> Unit,
    modifier: Modifier = Modifier,
    searchPlaceholder: String = stringResource(StringsR.string.catalog_find_item),
    categoryOrder: List<String> = emptyList(),
    extraFilters: List<CatalogFilter> = emptyList(),
    isSelected: (CatalogEntry) -> Boolean = { false },
    onDeselect: ((CatalogEntry) -> Unit)? = null,
    selectedTray: (@Composable () -> Unit)? = null,
    horizontalPadding: androidx.compose.ui.unit.Dp = NothingSpacing.md,
    bottomPadding: androidx.compose.ui.unit.Dp = 160.dp,
    quickLabels: List<String> = emptyList(),
    flatRows: Boolean = false,
    header: (@Composable (filter: @Composable () -> Unit) -> Unit)? = null,
) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val allItemsAzHeader = stringResource(StringsR.string.catalog_all_items_az).uppercase(locale)
    var query by rememberSaveable { mutableStateOf("") }
    var activeCategories by rememberSaveable(stateSaver = CatalogCategorySaver) { mutableStateOf(emptySet<String>()) }
    var activeFilterLabels by rememberSaveable(stateSaver = CatalogCategorySaver) { mutableStateOf(emptySet<String>()) }
    var sortAlpha by rememberSaveable { mutableStateOf(false) }
    var showFacets by remember { mutableStateOf(false) }
    var explainedBadge by remember { mutableStateOf<String?>(null) }

    val categories = remember(entries, categoryOrder) {
        val existing = entries.map { it.category }.distinct()
        categoryOrder.filter { it in existing } + (existing - categoryOrder.toSet())
    }
    val activeExtraFilters = extraFilters.filter { it.label in activeFilterLabels }
    val filtered =
        remember(query, activeCategories, activeFilterLabels, entries, extraFilters, sortAlpha, context, locale) {
            val base =
                entries.filter {
                    val matchesQuery = catalogEntryMatchesQuery(it, query, context)
                    val matchesCategory = activeCategories.isEmpty() || it.category in activeCategories
                    val matchesExtras = activeExtraFilters.all { f -> f.matches(it) }
                    matchesQuery && matchesCategory && matchesExtras
                }
            if (sortAlpha) base.sortedBy { it.label.lowercase(locale) } else base
        }
    val grouped =
        if (sortAlpha) {
            mapOf(allItemsAzHeader to filtered)
        } else {
            filtered.groupBy { it.category.uppercase(locale) }
        }
    val orderedCategories =
        remember(grouped, categoryOrder, sortAlpha, locale) {
            if (sortAlpha) {
                grouped.keys.toList()
            } else {
                val preferred = categoryOrder.map { it.uppercase(locale) }.filter { it in grouped.keys }
                preferred + (grouped.keys - preferred.toSet()).sorted()
            }
        }

    explainedBadge?.let { badge ->
        AlertDialog(
            onDismissRequest = { explainedBadge = null },
            confirmButton = { TextButton(onClick = { explainedBadge = null }) { Text(stringResource(StringsR.string.action_got_it)) } },
            title = { Text(localizedBadgeLabel(context, badge)) },
            text = { Text(localizedBadgeExplanation(context, badge)) },
        )
    }

    fun clearFilters() {
        activeCategories = emptySet()
        activeFilterLabels = emptySet()
        query = ""
        showFacets = false
    }

    val filterMenu: @Composable () -> Unit = {
        Box {
            NothingCircleIconButton(
                icon = ImageVector.vectorResource(R.drawable.showcase_filter),
                contentDescription = stringResource(StringsR.string.catalog_filter),
                onClick = { showFacets = true },
                subtle = true,
                badgeCount = activeFilterLabels.size,
            )
            NothingPopover(showFacets, { showFacets = false }) {
                extraFilters.groupBy { it.exclusiveGroup }.filterKeys { it != null }.forEach { (group, filters) ->
                    val groupLabels = filters.map { it.label }.toSet()
                    NothingEyebrow(group.orEmpty(), Modifier.padding(horizontal = 10.dp, vertical = 4.dp), color = NothingColors.muted)
                    NothingPopoverItem(stringResource(StringsR.string.state_any), {
                        activeFilterLabels -= groupLabels
                        showFacets = false
                    }, checked = activeFilterLabels.intersect(groupLabels).isEmpty())
                    filters.forEach { option ->
                        NothingPopoverItem(option.label, {
                            activeFilterLabels = (activeFilterLabels - groupLabels) + option.label
                            showFacets = false
                        }, checked = option.label in activeFilterLabels)
                    }
                    NothingDivider()
                }
                extraFilters.filter { it.exclusiveGroup == null }.forEach { option ->
                    val checked = option.label in activeFilterLabels
                    NothingPopoverItem(option.label, {
                        activeFilterLabels = if (checked) activeFilterLabels - option.label else activeFilterLabels + option.label
                    }, checked = checked)
                }
                if (extraFilters.isNotEmpty()) NothingDivider()
                NothingPopoverItem(
                    stringResource(if (sortAlpha) StringsR.string.catalog_sort_az else StringsR.string.catalog_sort_category),
                    { sortAlpha = !sortAlpha },
                )
                NothingPopoverItem(stringResource(StringsR.string.catalog_clear_filters), ::clearFilters)
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        header?.invoke(filterMenu)
        Column(Modifier.fillMaxSize().padding(horizontal = horizontalPadding)) {
            Spacer(Modifier.height(12.dp))
            if (header != null) {
                NothingSearchPill(query, { query = it }, searchPlaceholder)
            } else {
                val context = LocalContext.current
    Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NothingSearchPill(query, { query = it }, searchPlaceholder, Modifier.weight(1f))
                    filterMenu()
                }
            }
            LazyRow(
                contentPadding = PaddingValues(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                item {
                    NothingFilterChip(stringResource(StringsR.string.action_all), activeCategories.isEmpty(), { activeCategories = emptySet() })
                }
                items(categories) { category ->
                    val selected = category in activeCategories
                    NothingFilterChip(category, selected, { activeCategories = if (selected) emptySet() else setOf(category) })
                }
            }
            if (quickLabels.isNotEmpty()) {
                val quickEntries = quickLabels.mapNotNull { label -> entries.firstOrNull { it.label == label } }
                LazyRow(
                    modifier = Modifier.padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    item { NothingEyebrow(stringResource(StringsR.string.catalog_quick)) }
                    items(quickEntries) { entry ->
                        NothingFilterChip(entry.label, isSelected(entry), { onSelect(entry) }, onCard = true, compact = true)
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomPadding),
            ) {
                if (selectedTray != null) {
                    item { selectedTray() }
                }

                if (filtered.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(stringResource(StringsR.string.catalog_no_results), style = MaterialTheme.typography.titleSmall)
                            NothingCompactPillButton(stringResource(StringsR.string.catalog_clear_filters), ::clearFilters, active = true)
                        }
                    }
                }

                if (flatRows) {
                    items(filtered.size) { index ->
                        val entry = filtered[index]
                        CatalogRow(
                            entry = entry,
                            selected = isSelected(entry),
                            onClick = { onSelect(entry) },
                            onBadgeClick = { explainedBadge = it },
                            onSelectionClick = {
                                if (isSelected(entry) && onDeselect != null) onDeselect(entry) else onSelect(entry)
                            },
                        )
                        if (index < filtered.lastIndex) NothingDivider()
                    }
                } else {
                    orderedCategories.forEach { category ->
                        val groupItems = grouped.getValue(category)
                        item {
                            NothingSectionHeader(text = category)
                            NothingCard {
                                groupItems.forEachIndexed { index, entry ->
                                    if (index > 0) NothingDivider()
                                    CatalogRow(
                                        entry = entry,
                                        selected = isSelected(entry),
                                        onClick = { onSelect(entry) },
                                        onBadgeClick = { explainedBadge = it },
                                    )
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(NothingSpacing.lg)) }
            }
        }
    }
}

/** One catalog row with full-width description and clickable requirement badges below. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CatalogRow(
    entry: CatalogEntry,
    onClick: () -> Unit,
    selected: Boolean = false,
    onBadgeClick: ((String) -> Unit)? = null,
    onSelectionClick: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(vertical = 12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        NothingIconCircle(size = 32f) {
            Icon(
                imageVector = entry.icon,
                contentDescription = entry.label,
                tint =
                    when {
                        selected -> MaterialTheme.colorScheme.primary
                        entry.accent -> NothingColors.accent
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            val context = LocalContext.current
    Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = entry.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
            }
            if (entry.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = entry.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                )
            }
            if (onSelectionClick != null || entry.badges.isNotEmpty() || entry.reversible) {
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(NothingSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(NothingSpacing.xs),
                ) {
                    if (onSelectionClick != null && entry.ready && !entry.newEngine) {
                        NothingMicroTag(
                            text = stringResource(if (onBadgeClick != null) StringsR.string.catalog_ready_info else StringsR.string.catalog_ready),
                            tone = NothingBadgeTone.GREEN,
                            modifier =
                                if (onBadgeClick != null) {
                                    Modifier.clickable { onBadgeClick("READY") }
                                } else {
                                    Modifier
                                },
                        )
                    }
                    if (entry.newEngine) NothingMicroTag(stringResource(StringsR.string.catalog_new_engine))
                    entry.badges.take(3).forEach { badge ->
                        val label = localizedBadgeLabel(context, badge)
                        NothingMicroTag(
                            text = if (onBadgeClick != null) stringResource(StringsR.string.catalog_badge_info, label) else label,
                            tone = NothingBadgeTone.AMBER,
                            modifier =
                                if (onBadgeClick != null) {
                                    Modifier.clickable { onBadgeClick(badge) }
                                } else {
                                    Modifier
                                },
                        )
                    }
                    if (entry.reversible) NothingMicroTag(stringResource(StringsR.string.catalog_reversible))
                }
            }
        }
        if (onSelectionClick != null) {
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier.size(22.dp)
                    .clip(CircleShape)
                    .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .border(1.5.dp, if (selected) MaterialTheme.colorScheme.primary else NothingColors.muted, CircleShape)
                    .toggleable(selected, role = Role.Checkbox, onValueChange = { onSelectionClick() }),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) Icon(Icons.Outlined.Check, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(14.dp))
            }
        }
    }
}

fun catalogEntryMatchesQuery(
    entry: CatalogEntry,
    query: String,
    context: Context? = null,
): Boolean {
    if (query.isBlank()) return true
    if (entry.label.contains(query, ignoreCase = true)) return true
    if (entry.description.contains(query, ignoreCase = true)) return true
    if (entry.searchAliases.contains(query, ignoreCase = true)) return true
    if (entry.badges.any { badge -> badge.contains(query, ignoreCase = true) }) return true
    if (context != null && entry.badges.any { badge -> localizedBadgeLabel(context, badge).contains(query, ignoreCase = true) }) return true
    return false
}

fun localizedBadgeLabel(
    context: Context,
    badge: String,
): String =
    when (badge.uppercase(java.util.Locale.ROOT)) {
        "SHIZUKU" -> context.getString(StringsR.string.badge_shizuku)
        "NOTIFICATIONS", "NOTIF", "LISTENER" -> context.getString(StringsR.string.badge_notifications)
        "USAGE ACCESS", "USAGE" -> context.getString(StringsR.string.badge_usage_access)
        "PHONE" -> context.getString(StringsR.string.badge_phone)
        "LOCATION", "LOC" -> context.getString(StringsR.string.badge_location)
        "CALENDAR" -> context.getString(StringsR.string.badge_calendar)
        "GLYPH" -> context.getString(StringsR.string.badge_glyph)
        "SETUP NEEDED" -> context.getString(StringsR.string.badge_setup_needed)
        "READY" -> context.getString(StringsR.string.badge_ready)
        else -> badge
    }

private fun localizedBadgeExplanation(
    context: Context,
    badge: String,
): String =
    context.getString(
        when (badge.uppercase(java.util.Locale.ROOT)) {
            "SHIZUKU" -> StringsR.string.badge_explain_shizuku
            "DND" -> StringsR.string.badge_explain_dnd
            "WRITE", "SETTINGS" -> StringsR.string.badge_explain_write
            "OVERLAY" -> StringsR.string.badge_explain_overlay
            "LOC", "LOCATION" -> StringsR.string.badge_explain_location
            "NOTIF", "LISTENER", "NOTIFICATIONS" -> StringsR.string.badge_explain_notifications
            "USAGE", "USAGE ACCESS" -> StringsR.string.badge_explain_usage
            "SMS" -> StringsR.string.badge_explain_sms
            "PHONE" -> StringsR.string.badge_explain_phone
            "ADMIN" -> StringsR.string.badge_explain_admin
            "GLYPH" -> StringsR.string.badge_explain_glyph
            "READY" -> StringsR.string.badge_explain_ready
            else -> StringsR.string.badge_explain_default
        },
    )
