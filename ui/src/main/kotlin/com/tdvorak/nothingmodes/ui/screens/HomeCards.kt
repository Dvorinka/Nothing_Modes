package com.tdvorak.nothingmodes.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationType
import com.tdvorak.nothingmodes.engine.model.Condition
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.model.affectedSettings
import com.tdvorak.nothingmodes.engine.model.isLifecycle
import com.tdvorak.nothingmodes.engine.model.supportsRestore
import com.tdvorak.nothingmodes.ui.theme.LocalUiStyle
import com.tdvorak.nothingmodes.ui.theme.NothingColors
import com.tdvorak.nothingmodes.ui.theme.NothingCompactPillButton
import com.tdvorak.nothingmodes.ui.theme.NothingDivider
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingRedDot
import com.tdvorak.nothingmodes.ui.theme.NothingShapes
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing
import com.tdvorak.nothingmodes.ui.theme.NothingStatusDot
import com.tdvorak.nothingmodes.ui.theme.NothingToggle
import com.tdvorak.nothingmodes.ui.theme.ThemeManager
import com.tdvorak.nothingmodes.ui.util.DisplayUnits
import com.tdvorak.nothingmodes.ui.util.rememberModePicture
import com.tdvorak.nothingmodes.ui.util.rememberUnits

// Home screen pieces for the Modes / Routines split (#77): a bottom bar, a
// picture card for each active mode, and routine cards that read top to
// bottom as If -> Only if -> Then -> When it ends.

/** Top-level destinations in the Samsung-style app structure. */
enum class PrimaryDestination { MODES, ROUTINES, ACTIVITY, SETTINGS }

/** Bottom navigation across Modes, Routines, Activity, and Settings. Red dots
 *  mark Modes/Routines tabs that have something running. */
@Composable
fun PrimaryNavigationBar(
    selected: PrimaryDestination,
    modesActive: Boolean,
    routinesActive: Boolean,
    onSelect: (PrimaryDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val classic = LocalUiStyle.current == ThemeManager.UiStyle.CLASSIC
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = NothingSpacing.md, vertical = NothingSpacing.sm),
    ) {
        Surface(
            color =
                if (classic) {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                } else {
                    MaterialTheme.colorScheme.surface
                },
            shape = if (classic) RoundedCornerShape(28.dp) else NothingShapes.card,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = if (classic) 3.dp else 0.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(60.dp),
            ) {
                BarTab(
                    label = "Modes",
                    icon = Icons.Outlined.Layers,
                    selected = selected == PrimaryDestination.MODES,
                    showDot = modesActive,
                    onClick = { onSelect(PrimaryDestination.MODES) },
                    modifier = Modifier.weight(1f),
                )
                BarTab(
                    label = "Routines",
                    icon = Icons.Outlined.Route,
                    selected = selected == PrimaryDestination.ROUTINES,
                    showDot = routinesActive,
                    onClick = { onSelect(PrimaryDestination.ROUTINES) },
                    modifier = Modifier.weight(1f),
                )
                BarTab(
                    label = "Activity",
                    icon = Icons.Outlined.History,
                    selected = selected == PrimaryDestination.ACTIVITY,
                    showDot = false,
                    onClick = { onSelect(PrimaryDestination.ACTIVITY) },
                    modifier = Modifier.weight(1f),
                )
                BarTab(
                    label = "Settings",
                    icon = Icons.Outlined.Settings,
                    selected = selected == PrimaryDestination.SETTINGS,
                    showDot = false,
                    onClick = { onSelect(PrimaryDestination.SETTINGS) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun BarTab(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    showDot: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val classic = LocalUiStyle.current == ThemeManager.UiStyle.CLASSIC
    val color =
        if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
    val iconTint = if (classic && selected) MaterialTheme.colorScheme.onPrimaryContainer else color
    Column(
        modifier =
            modifier
                .fillMaxHeight()
                .selectable(selected = selected, onClick = onClick, role = Role.Tab),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box {
            // Classic: Material 3 pill indicator behind the selected icon.
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    if (classic) {
                        Modifier
                            .size(width = 60.dp, height = 32.dp)
                            .background(
                                if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                NothingShapes.pill,
                            )
                    } else {
                        Modifier
                    },
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(24.dp))
            }
            if (showDot) {
                NothingRedDot(
                    size = 7f,
                    modifier =
                        Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = if (classic) (-12).dp else 5.dp, y = if (classic) 2.dp else (-3).dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(NothingSpacing.xs))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            fontWeight = if (selected) FontWeight.SemiBold else null,
        )
    }
}

/** Full-width card for a running mode, with its cover picture when set. */
@Composable
internal fun ActiveModeCard(
    automation: Automation,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val classic = LocalUiStyle.current == ThemeManager.UiStyle.CLASSIC
    val units = rememberUnits()
    val picture = rememberModePicture(automation.pictureUri, maxDim = 1080)
    val textColor =
        when {
            picture != null -> Color.White
            else -> MaterialTheme.colorScheme.onSurface
        }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = if (classic) NothingShapes.cardLarge else NothingShapes.card,
        border =
            BorderStroke(
                1.dp,
                if (classic) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
            ),
        modifier =
            modifier
                .fillMaxWidth()
                .height(if (picture != null) 196.dp else 132.dp)
                .clickable(onClick = onClick),
    ) {
        Box {
            if (picture != null) {
                Image(
                    bitmap = picture,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to Color.Transparent,
                                    0.42f to Color.Black.copy(alpha = 0.08f),
                                    1f to Color.Black.copy(alpha = 0.76f),
                                ),
                            ),
                )
            }

            Column(
                modifier =
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(
                            start = if (classic) NothingSpacing.lg else NothingSpacing.md,
                            end = 104.dp,
                            bottom = if (classic) NothingSpacing.lg else NothingSpacing.md,
                        ),
            ) {
                Text(
                    text = automation.name.ifBlank { "Untitled" },
                    style = if (classic) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleLarge,
                    color = textColor,
                    fontFamily = NothingFonts.sans(),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val shownActions = automation.actions.take(2).map { actionDescriptionWithGate(it, units) }
                val hiddenCount = automation.actions.size - shownActions.size
                val summary =
                    (shownActions + listOfNotNull(if (hiddenCount > 0) "+$hiddenCount more" else null))
                        .joinToString(" · ")
                if (summary.isNotBlank()) {
                    Spacer(modifier = Modifier.height(NothingSpacing.xs))
                    Box(
                        modifier =
                            Modifier
                                .clip(NothingShapes.pill)
                                .background(
                                    if (picture != null) {
                                        Color.Black.copy(alpha = 0.34f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                ).padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.labelSmall,
                            color = textColor.copy(alpha = 0.9f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(
                            end = if (classic) NothingSpacing.lg else NothingSpacing.md,
                            bottom = if (classic) NothingSpacing.lg else NothingSpacing.md,
                        ),
            ) {
                NothingStatusDot(color = NothingColors.accent, size = 8f)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Active",
                    style = MaterialTheme.typography.labelMedium,
                    color = textColor,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

private class TimelineStage(
    val label: String,
    val rows: List<Pair<ImageVector, String>>,
)

/** The stages a routine card shows, in run order. Empty stages are left out. */
@Composable
private fun timelineStages(automation: Automation): List<TimelineStage> {
    val units = rememberUnits()
    val appLabel = rememberAppLabelResolver()
    val stages = mutableListOf<TimelineStage>()
    stages +=
        TimelineStage(
            "If",
            listOf(iconForTrigger(automation.trigger) to triggerDescription(automation.trigger, units, appLabel)),
        )
    val onlyIf = flattenConditions(automation.conditions)
    if (onlyIf.isNotEmpty()) {
        stages +=
            TimelineStage(
                "Only if",
                onlyIf.map { condition ->
                    iconForCondition(condition) to
                        if (condition is Condition.AtLocation) {
                            // Never print saved coordinates on the home screen.
                            "Within ${units.formatDistance(condition.radiusM)} of a saved place"
                        } else {
                            conditionDescription(condition, units)
                        }
                },
            )
    }
    stages += TimelineStage("Then", automation.actions.toRows(units))
    if (automation.isLifecycle) {
        // An explicit end value for a setting replaces its revert.
        val endKeys = automation.endActions.flatMap { it.affectedSettings }.toSet()
        val reverts =
            automation.actions
                .filter { it.supportsRestore && it.affectedSettings.none { key -> key in endKeys } }
                .map { iconForAction(it) to "Restore: ${actionTitle(it)}" }
        val rows = capTimelineRows(reverts + automation.endActions.toActionRows(units))
        if (rows.isNotEmpty()) {
            val label = if (automation.type == AutomationType.ROUTINE) "When routine ends" else "When mode ends"
            stages += TimelineStage(label, rows)
        }
    }
    return stages
}

private const val MAX_ROWS = 4

private fun List<Action>.toRows(units: DisplayUnits): List<Pair<ImageVector, String>> =
    capTimelineRows(toActionRows(units))

private fun List<Action>.toActionRows(units: DisplayUnits): List<Pair<ImageVector, String>> =
    map { iconForAction(it) to actionDescriptionWithGate(it, units) }

internal fun capTimelineRows(rows: List<Pair<ImageVector, String>>): List<Pair<ImageVector, String>> {
    if (rows.size <= MAX_ROWS) return rows
    return rows.take(MAX_ROWS - 1) + (rows[MAX_ROWS - 1].first to "+${rows.size - (MAX_ROWS - 1)} more")
}

/** A routine laid out as a vertical If -> Only if -> Then -> When it ends rail. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun RoutineTimelineCard(
    automation: Automation,
    isActive: Boolean,
    isSelected: Boolean,
    inSelectionMode: Boolean,
    onClick: () -> Unit,
    onToggleSelection: () -> Unit,
    onToggleEnabled: () -> Unit,
    onRun: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = NothingShapes.card,
        border = homeCardBorder(isActive = isActive, isSelected = isSelected),
        modifier =
            modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = { if (inSelectionMode) onToggleSelection() else onClick() },
                    onLongClick = onToggleSelection,
                ),
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = NothingSpacing.lg, vertical = NothingSpacing.md),
            ) {
                Text(
                    text = automation.name.ifBlank { "Untitled" },
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = NothingFonts.doto(),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(NothingSpacing.sm))
                when {
                    inSelectionMode -> SelectionIndicator(isSelected = isSelected)
                    automation.trigger is Trigger.Manual ->
                        NothingCompactPillButton(text = "Run", onClick = onRun, active = isActive)
                    else ->
                        NothingToggle(
                            checked = automation.enabled,
                            onCheckedChange = { onToggleEnabled() },
                            showLabels = false,
                        )
                }
            }
            NothingDivider()
            val stages = timelineStages(automation)
            Column(
                modifier =
                    Modifier.padding(
                        start = NothingSpacing.md,
                        end = NothingSpacing.md,
                        bottom = NothingSpacing.md,
                        top = NothingSpacing.md,
                    ),
            ) {
                stages.forEachIndexed { index, stage ->
                    StageRow(stage = stage, isLast = index == stages.lastIndex)
                }
            }
        }
    }
}

/**
 * Card outline for home tiles. Nothing draws a hairline on every card;
 * Classic cards float borderless and only state (active, selected) earns a
 * stroke.
 */
@Composable
internal fun homeCardBorder(
    isActive: Boolean,
    isSelected: Boolean,
): BorderStroke? {
    val classic = LocalUiStyle.current == ThemeManager.UiStyle.CLASSIC
    return when {
        isSelected -> BorderStroke(2.dp, NothingColors.accent)
        isActive ->
            BorderStroke(
                1.dp,
                if (classic) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.outline
                },
            )
        classic -> null
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun StageLabel(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = NothingShapes.compact,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun StageRow(
    stage: TimelineStage,
    isLast: Boolean,
) {
    val rail = MaterialTheme.colorScheme.outlineVariant
    val dot = MaterialTheme.colorScheme.onSurfaceVariant
    Row(modifier = Modifier.height(IntrinsicSize.Min)) {
        Box(
            modifier =
                Modifier
                    .width(16.dp)
                    .fillMaxHeight(),
        ) {
            if (!isLast) {
                Box(
                    modifier =
                        Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp)
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(rail),
                )
            }
            NothingStatusDot(
                color = dot,
                size = 8f,
                modifier =
                    Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp),
            )
        }
        Column(
            modifier =
                Modifier
                    .padding(start = NothingSpacing.sm)
                    .padding(bottom = if (isLast) 0.dp else NothingSpacing.md),
        ) {
            StageLabel(text = stage.label)
            stage.rows.forEach { (icon, text) ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 6.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(NothingSpacing.sm))
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
