package com.tdvorak.nothingmodes.ui.components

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
    searchPlaceholder: String = "Find an item",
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
        remember(query, activeCategories, activeFilterLabels, entries, extraFilters, sortAlpha) {
            val base =
                entries.filter {
                    val matchesQuery =
                        query.isBlank() ||
                            it.label.contains(query, ignoreCase = true) ||
                            it.description.contains(query, ignoreCase = true) ||
                            it.badges.any { badge -> badge.contains(query, ignoreCase = true) }
                    val matchesCategory = activeCategories.isEmpty() || it.category in activeCategories
                    val matchesExtras = activeExtraFilters.all { f -> f.matches(it) }
                    matchesQuery && matchesCategory && matchesExtras
                }
            if (sortAlpha) base.sortedBy { it.label.lowercase() } else base
        }
    val grouped =
        if (sortAlpha) {
            mapOf("ALL ITEMS (A-Z)" to filtered)
        } else {
            filtered.groupBy { it.category.uppercase() }
        }
    val orderedCategories =
        remember(grouped, categoryOrder, sortAlpha) {
            if (sortAlpha) {
                grouped.keys.toList()
            } else {
                val preferred = categoryOrder.map { it.uppercase() }.filter { it in grouped.keys }
                preferred + (grouped.keys - preferred.toSet()).sorted()
            }
        }

    explainedBadge?.let { badge ->
        AlertDialog(
            onDismissRequest = { explainedBadge = null },
            confirmButton = { TextButton(onClick = { explainedBadge = null }) { Text("Got it") } },
            title = { Text(badge) },
            text = { Text(badgeExplanation(badge)) },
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
                contentDescription = "Filter catalog",
                onClick = { showFacets = true },
                subtle = true,
                badgeCount = activeFilterLabels.size,
            )
            NothingPopover(showFacets, { showFacets = false }) {
                extraFilters.groupBy { it.exclusiveGroup }.filterKeys { it != null }.forEach { (group, filters) ->
                    val groupLabels = filters.map { it.label }.toSet()
                    NothingEyebrow(group.orEmpty(), Modifier.padding(horizontal = 10.dp, vertical = 4.dp), color = NothingColors.muted)
                    NothingPopoverItem("Any", {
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
                NothingPopoverItem(if (sortAlpha) "Sort: A-Z" else "Sort: Category", { sortAlpha = !sortAlpha })
                NothingPopoverItem("Clear filters", ::clearFilters)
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
                    NothingFilterChip("All", activeCategories.isEmpty(), { activeCategories = emptySet() })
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
                    item { NothingEyebrow("Quick") }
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
                            Text("No results match the filters", style = MaterialTheme.typography.titleSmall)
                            NothingCompactPillButton("Clear filters", ::clearFilters, active = true)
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
                            text = if (onBadgeClick != null) "Ready - Info" else "Ready",
                            tone = NothingBadgeTone.GREEN,
                            modifier =
                                if (onBadgeClick != null) {
                                    Modifier.clickable { onBadgeClick("READY") }
                                } else {
                                    Modifier
                                },
                        )
                    }
                    if (entry.newEngine) NothingMicroTag("New engine")
                    entry.badges.take(3).forEach { badge ->
                        NothingMicroTag(
                            text = if (onBadgeClick != null) "$badge - Info" else badge,
                            tone = NothingBadgeTone.AMBER,
                            modifier =
                                if (onBadgeClick != null) {
                                    Modifier.clickable { onBadgeClick(badge) }
                                } else {
                                    Modifier
                                },
                        )
                    }
                    if (entry.reversible) NothingMicroTag("Reversible")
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

private fun badgeExplanation(badge: String): String =
    when (badge.uppercase()) {
        "SHIZUKU" -> "Needs Shizuku running and authorized for silent execution. Some actions fall back to opening the system panel."
        "DND" -> "Requires Do Not Disturb access in System Settings."
        "WRITE", "SETTINGS" -> "Requires the Modify system settings permission."
        "OVERLAY" -> "Requires Display over other apps for Ultra Dim."
        "LOC", "LOCATION" -> "Requires Location permission (background location for geofences)."
        "NOTIF", "LISTENER" -> "Requires Notification access."
        "USAGE" -> "Requires Usage access to inspect the foreground app."
        "SMS" -> "Requires SMS runtime permission."
        "PHONE" -> "Requires Phone state permission."
        "ADMIN" -> "Requires Device Admin to lock the screen."
        "GLYPH" -> "Uses Nothing phone rear Glyph hardware."
        "READY" -> "All required permissions and capabilities are already available on this device."
        else -> "Grant this capability in Settings > Permission health to use this item."
    }
