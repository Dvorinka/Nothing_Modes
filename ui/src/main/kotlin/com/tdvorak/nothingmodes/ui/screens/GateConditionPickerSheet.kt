package com.tdvorak.nothingmodes.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import com.tdvorak.nothingmodes.engine.model.Condition
import com.tdvorak.nothingmodes.strings.R as StringsR
import com.tdvorak.nothingmodes.ui.components.CatalogEntry
import com.tdvorak.nothingmodes.ui.components.CatalogPickerContent
import com.tdvorak.nothingmodes.ui.theme.NothingBottomActionBar
import com.tdvorak.nothingmodes.ui.theme.NothingCircleIconButton
import com.tdvorak.nothingmodes.ui.theme.NothingColors
import com.tdvorak.nothingmodes.ui.theme.NothingDivider
import com.tdvorak.nothingmodes.ui.theme.NothingDragHandle
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingIconCircle
import com.tdvorak.nothingmodes.ui.theme.NothingListRow
import com.tdvorak.nothingmodes.ui.theme.NothingSectionHeader
import com.tdvorak.nothingmodes.ui.theme.NothingShapes
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing
import com.tdvorak.nothingmodes.ui.util.rememberUnits

/**
 * Multi-select condition picker used by per-action "Only if" gates. Conditions
 * are added with their default configuration and can then be edited in place,
 * matching the full condition catalog instead of a cramped dropdown.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GateConditionPickerSheet(
    onConfirm: (List<Condition>) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val units = rememberUnits()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val items = remember(context) { conditionCatalogItems(context) }
    var selectedLabels by remember { mutableStateOf(listOf<String>()) }
    val entries =
        remember(items, context) {
            items.map { item ->
                CatalogEntry(
                    label = item.label,
                    category = item.category,
                    icon = item.icon,
                    description = localizedConditionTypeDescription(context, item.condition),
                    searchAliases = item.searchAliases,
                )
            }
        }
    val categoryOrder =
        listOf(
            stringResource(StringsR.string.cat_device_status),
            stringResource(StringsR.string.cat_connections),
            stringResource(StringsR.string.cat_time),
            stringResource(StringsR.string.cat_apps),
            stringResource(StringsR.string.cat_location),
            stringResource(StringsR.string.cat_notifications),
            stringResource(StringsR.string.cat_variables),
        )

    fun toggle(label: String) {
        selectedLabels = if (label in selectedLabels) selectedLabels - label else selectedLabels + label
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = NothingShapes.dialog,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
        scrimColor = NothingColors.sheetScrim,
        dragHandle = { NothingDragHandle() },
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.9f)
                    .navigationBarsPadding(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 12.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(StringsR.string.picker_add_condition),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(StringsR.string.cfg_req_info),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                NothingCircleIconButton(
                    icon = Icons.Outlined.Close,
                    contentDescription = stringResource(StringsR.string.action_close),
                    onClick = onDismiss,
                    subtle = true,
                )
            }
            Box(Modifier.fillMaxSize().weight(1f)) {
                CatalogPickerContent(
                    entries = entries,
                    onSelect = { toggle(it.label) },
                    isSelected = { it.label in selectedLabels },
                    onDeselect = { toggle(it.label) },
                    searchPlaceholder = stringResource(StringsR.string.picker_find_condition),
                    categoryOrder = categoryOrder,
                    horizontalPadding = NothingSpacing.md,
                    bottomPadding = 120.dp,
                    selectedTray = {
                        if (selectedLabels.isNotEmpty()) {
                            NothingSectionHeader(text = stringResource(StringsR.string.picker_selected))
                            com.tdvorak.nothingmodes.ui.theme.NothingCard {
                                selectedLabels.forEachIndexed { index, label ->
                                    if (index > 0) NothingDivider()
                                    val item = items.firstOrNull { it.label == label }
                                    NothingListRow(
                                        title = label,
                                        subtitle =
                                            item?.let { localizedConditionDescription(context, it.condition, units) }.orEmpty(),
                                        onClick = { toggle(label) },
                                        leading = {
                                            NothingIconCircle(size = 40f) {
                                                if (item != null) {
                                                    Icon(
                                                        imageVector = item.icon,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onSurface,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }
                                            }
                                        },
                                        trailing = {
                                            Text(
                                                text = "[X]",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = NothingColors.accent,
                                                fontFamily = NothingFonts.mono(),
                                                modifier = Modifier.clickable { toggle(label) },
                                            )
                                        },
                                    )
                                }
                            }
                            Spacer(Modifier.padding(bottom = NothingSpacing.sm))
                        }
                    },
                )
                NothingBottomActionBar(
                    text =
                        if (selectedLabels.isEmpty()) {
                            stringResource(StringsR.string.picker_select_at_least_one_condition)
                        } else {
                            pluralStringResource(StringsR.plurals.picker_add_n_conditions, selectedLabels.size, selectedLabels.size)
                        },
                    onClick = {
                        val conditions =
                            selectedLabels.mapNotNull { label -> items.firstOrNull { it.label == label }?.condition }
                        if (conditions.isNotEmpty()) onConfirm(conditions)
                    },
                    enabled = selectedLabels.isNotEmpty(),
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
    }
}
