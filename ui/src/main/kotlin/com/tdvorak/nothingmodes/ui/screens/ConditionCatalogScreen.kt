package com.tdvorak.nothingmodes.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.tdvorak.nothingmodes.capabilities.CapabilitiesCache
import com.tdvorak.nothingmodes.capabilities.CapabilityResolver
import com.tdvorak.nothingmodes.capabilities.DeviceCapabilities
import com.tdvorak.nothingmodes.engine.model.CallState
import com.tdvorak.nothingmodes.engine.model.CapabilityRequirements
import com.tdvorak.nothingmodes.engine.model.ChargerSource
import com.tdvorak.nothingmodes.engine.model.CmpOp
import com.tdvorak.nothingmodes.engine.model.Condition
import com.tdvorak.nothingmodes.engine.model.DayOfWeek
import com.tdvorak.nothingmodes.engine.model.DeviceOrientation
import com.tdvorak.nothingmodes.engine.model.ScreenState
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.model.VolumeStream
import com.tdvorak.nothingmodes.ui.components.CatalogEntry
import com.tdvorak.nothingmodes.ui.components.CatalogPickerContent
import com.tdvorak.nothingmodes.ui.components.UnsavedChangesDialog
import com.tdvorak.nothingmodes.ui.theme.NothingBottomActionBar
import com.tdvorak.nothingmodes.ui.theme.NothingCard
import com.tdvorak.nothingmodes.ui.theme.NothingColors
import com.tdvorak.nothingmodes.ui.theme.NothingDivider
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingIconCircle
import com.tdvorak.nothingmodes.ui.theme.NothingListRow
import com.tdvorak.nothingmodes.ui.theme.NothingSectionHeader
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing
import com.tdvorak.nothingmodes.ui.theme.NothingTopBar
import com.tdvorak.nothingmodes.ui.util.postConditionResults
import com.tdvorak.nothingmodes.ui.util.BOOLEAN_STATE_ITEMS
import com.tdvorak.nothingmodes.ui.util.NUMERIC_STATE_ITEMS
import com.tdvorak.nothingmodes.ui.util.capabilityGaps
import com.tdvorak.nothingmodes.ui.util.defaultTimeZone
import com.tdvorak.nothingmodes.ui.util.isHardwareBlocked
import com.tdvorak.nothingmodes.ui.util.missingCapabilityHint
import com.tdvorak.nothingmodes.ui.util.rememberUnits
import com.tdvorak.nothingmodes.ui.util.requirementBadges
import com.tdvorak.nothingmodes.ui.util.popBackStackOr
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.tdvorak.nothingmodes.strings.R as StringsR
import com.tdvorak.nothingmodes.ui.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext


@Composable
fun ConditionCatalogScreen(navController: NavController) {
    val context = LocalContext.current
    // Conditions are configured in a bottom sheet before being added.
    var selected by remember { mutableStateOf<List<Condition>>(emptyList()) }
    var configCondition by remember { mutableStateOf<Condition?>(null) }
    var pendingCondition by remember { mutableStateOf<Condition?>(null) }
    var editingIndex by remember { mutableStateOf<Int?>(null) }
    var caps by remember { mutableStateOf(CapabilitiesCache.peek() ?: DeviceCapabilities()) }
    LaunchedEffect(Unit) { caps = CapabilitiesCache.refresh(context) }
    val resolver = remember(caps) { CapabilityResolver(caps) }
    val units = rememberUnits()
    // Back with a pending selection asks to commit instead of silently dropping it.
    var showLeavePrompt by remember { mutableStateOf(false) }

    fun commitSelection() {
        if (selected.isNotEmpty()) {
            navController.previousBackStackEntry
                ?.savedStateHandle
                ?.postConditionResults(selected)
        }
        navController.popBackStack()
    }

    fun tryLeave() {
        if (selected.isNotEmpty()) showLeavePrompt = true else navController.popBackStackOr("automations")
    }

    androidx.activity.compose.BackHandler { tryLeave() }

    val items = remember(context) { conditionCatalogItems(context) }

    val catalogEntries =
        remember(items, caps, context) {
            items.mapNotNull { item ->
                val (subtitle, badges, blocked) = conditionCatalogMeta(context, item.condition, caps)
                if (blocked) {
                    null
                } else {
                    CatalogEntry(
                        label = item.label,
                        category = item.category,
                        icon = item.icon,
                        description = subtitle,
                        badges = badges,
                        searchAliases = item.searchAliases,
                    )
                }
            }
        }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            NothingTopBar(
                title = stringResource(StringsR.string.picker_add_condition),
                onBack = { tryLeave() },
            )
        },
    ) { padding ->
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding),
        ) {
            CatalogPickerContent(
                entries = catalogEntries,
                onSelect = { entry ->
                    val conditionItem = items.firstOrNull { it.label == entry.label } ?: return@CatalogPickerContent
                    editingIndex = null
                    val required = CapabilityRequirements.derive(Trigger.Immediate, emptyList(), conditionItem.condition)
                    if (resolver.resolve(conditionItem.label, required).canRun) {
                        configCondition = conditionItem.condition
                    } else {
                        pendingCondition = conditionItem.condition
                    }
                },
                searchPlaceholder = stringResource(StringsR.string.picker_find_condition),
                categoryOrder =
                    listOf(
                        stringResource(StringsR.string.cat_device_status),
                        stringResource(StringsR.string.cat_connections),
                        stringResource(StringsR.string.cat_time),
                        stringResource(StringsR.string.cat_apps),
                        stringResource(StringsR.string.cat_location),
                        stringResource(StringsR.string.cat_notifications),
                        stringResource(StringsR.string.cat_variables),
                    ),
                horizontalPadding = NothingSpacing.md,
                bottomPadding = 160.dp,
                selectedTray = {
                    if (selected.isNotEmpty()) {
                        NothingSectionHeader(text = stringResource(StringsR.string.picker_selected))
                        NothingCard {
                            selected.forEachIndexed { index, condition ->
                                if (index > 0) NothingDivider()
                                val item = items.find { it.condition::class == condition::class }
                                NothingListRow(
                                    title = item?.label ?: stringResource(StringsR.string.cond_cat_fallback),
                                    subtitle = localizedConditionDescription(context, condition, units),
                                    onClick = {
                                        editingIndex = index
                                        configCondition = condition
                                    },
                                    leading = {
                                        NothingIconCircle(size = 44f) {
                                            Icon(
                                                imageVector = item?.icon ?: Icons.AutoMirrored.Outlined.HelpOutline,
                                                contentDescription = item?.label,
                                                tint = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(24.dp),
                                            )
                                        }
                                    },
                                    trailing = {
                                        Text(
                                            text = "[X]",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NothingColors.accent,
                                            fontFamily = NothingFonts.mono(),
                                            modifier =
                                                Modifier.clickable {
                                                    selected = selected.filterIndexed { i, _ -> i != index }
                                                },
                                        )
                                    },
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(NothingSpacing.lg))
                    }
                },
            )

            // Sticky bottom bar — confirms every configured condition in one shot.
            NothingBottomActionBar(
                text =
                    if (selected.isEmpty()) {
                        stringResource(StringsR.string.picker_select_at_least_one_condition)
                    } else {
                        pluralStringResource(StringsR.plurals.picker_add_n_conditions, selected.size, selected.size)
                    },
                onClick = { commitSelection() },
                enabled = selected.isNotEmpty(),
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }

    pendingCondition?.let { condition ->
        val required = CapabilityRequirements.derive(Trigger.Immediate, emptyList(), condition)
        val resolution = resolver.resolve(condition::class.simpleName ?: "", required)
        CapabilityWarningDialog(
            gaps = capabilityGaps(context, resolution.missingReasons, caps),
            onDismiss = { pendingCondition = null },
            onConfirm = {
                configCondition = condition
                pendingCondition = null
            },
        )
    }

    configCondition?.let { condition ->
        ConditionConfigSheet(
            condition = condition,
            onDone = { updated ->
                if (editingIndex != null) {
                    selected = selected.toMutableList().also { it[editingIndex!!] = updated }
                } else {
                    selected = selected + updated
                }
                configCondition = null
                editingIndex = null
            },
            onDismiss = {
                configCondition = null
                editingIndex = null
            },
        )
    }

    if (showLeavePrompt) {
        UnsavedChangesDialog(
            title = stringResource(StringsR.string.cond_cat_leave_title),
            body = pluralStringResource(StringsR.plurals.cond_cat_leave_body, selected.size, selected.size),
            confirmText = stringResource(StringsR.string.act_cat_add_n, selected.size),
            onConfirm = {
                showLeavePrompt = false
                commitSelection()
            },
            onDiscard = {
                showLeavePrompt = false
                navController.popBackStack()
            },
            onCancel = { showLeavePrompt = false },
        )
    }
}

private fun conditionCatalogMeta(
    context: android.content.Context,
    condition: Condition,
    caps: DeviceCapabilities,
): Triple<String, List<String>, Boolean> {
    val static = localizedConditionTypeDescription(context, condition)
    val required = CapabilityRequirements.derive(Trigger.Immediate, emptyList(), condition)
    val resolution = CapabilityResolver(caps).resolve("", required)
    val badges = requirementBadges(required)
    val subtitle =
        if (!resolution.canRun) {
            missingCapabilityHint(badges, resolution.missingReasons.values.firstOrNull() ?: static, context)
        } else {
            static
        }
    return Triple(subtitle, badges, isHardwareBlocked(resolution.missing, caps))
}
