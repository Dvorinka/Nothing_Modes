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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationType
import com.tdvorak.nothingmodes.engine.model.Condition
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.model.affectedSettings
import com.tdvorak.nothingmodes.engine.model.isLifecycle
import com.tdvorak.nothingmodes.engine.model.supportsRestore
import com.tdvorak.nothingmodes.engine.runtime.TriggerMatcher
import com.tdvorak.nothingmodes.ui.R
import com.tdvorak.nothingmodes.ui.theme.NothingBadgeTone
import com.tdvorak.nothingmodes.ui.theme.NothingCircleIconButton
import com.tdvorak.nothingmodes.ui.theme.NothingColors
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingIconCircle
import com.tdvorak.nothingmodes.ui.theme.NothingLedBar
import com.tdvorak.nothingmodes.ui.theme.NothingMicroTag
import com.tdvorak.nothingmodes.ui.theme.NothingPodTone
import com.tdvorak.nothingmodes.ui.theme.NothingEyebrow
import com.tdvorak.nothingmodes.ui.theme.NothingPrimaryButton
import com.tdvorak.nothingmodes.ui.theme.NothingPopover
import com.tdvorak.nothingmodes.ui.theme.NothingPopoverItem
import com.tdvorak.nothingmodes.ui.theme.NothingPopoverLabel
import com.tdvorak.nothingmodes.ui.theme.NothingPulsingDot
import com.tdvorak.nothingmodes.ui.theme.NothingShapes
import com.tdvorak.nothingmodes.ui.theme.NothingStatusDot
import com.tdvorak.nothingmodes.ui.theme.NothingToggle
import com.tdvorak.nothingmodes.ui.theme.SpaceGrotesk
import com.tdvorak.nothingmodes.ui.theme.nothingDotMatrixBg
import com.tdvorak.nothingmodes.ui.util.DisplayUnits
import com.tdvorak.nothingmodes.ui.util.rememberModePicture
import com.tdvorak.nothingmodes.ui.util.rememberUnits
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

// Pure Nothing 3.0 home shell: 4-pillar floating dock, inverted active mode slab,
// and human-sentence routine cards.

/** Top-level destinations in the 4-pillar Nothing Modes 3.0 dock. */
enum class PrimaryDestination { HOME, STUDIO, ACTIVITY, SYSTEM }

/** Floating icon-only pill navigation dock matching showcase .dock-host / .dock 1:1. */
@Composable
fun PrimaryNavigationBar(
    selected: PrimaryDestination,
    modesActive: Boolean = false,
    routinesActive: Boolean = false,
    dimActive: Boolean = false,
    hasMissingGrants: Boolean = false,
    onSelect: (PrimaryDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = MaterialTheme.colorScheme.background
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.38f to bg.copy(alpha = 0.92f),
                        1f to bg,
                    ),
                ).navigationBarsPadding()
                .padding(start = 22.dp, end = 22.dp, top = 20.dp, bottom = 10.dp),
    ) {
        Surface(
            color = NothingColors.dockBg,
            shape = NothingShapes.pill,
            border = BorderStroke(1.dp, NothingColors.line),
            modifier = Modifier.fillMaxWidth().height(54.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(5.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BarTab(
                    label = "Home",
                    icon = ImageVector.vectorResource(R.drawable.showcase_layers),
                    selected = selected == PrimaryDestination.HOME,
                    showDot = modesActive || routinesActive,
                    onClick = { onSelect(PrimaryDestination.HOME) },
                    modifier = Modifier.weight(1f),
                )
                BarTab(
                    label = "Studio",
                    icon = ImageVector.vectorResource(R.drawable.showcase_studio),
                    selected = selected == PrimaryDestination.STUDIO,
                    showDot = dimActive,
                    onClick = { onSelect(PrimaryDestination.STUDIO) },
                    modifier = Modifier.weight(1f),
                )
                BarTab(
                    label = "Activity",
                    icon = ImageVector.vectorResource(R.drawable.showcase_activity),
                    selected = selected == PrimaryDestination.ACTIVITY,
                    showDot = false,
                    onClick = { onSelect(PrimaryDestination.ACTIVITY) },
                    modifier = Modifier.weight(1f),
                )
                BarTab(
                    label = "System",
                    icon = ImageVector.vectorResource(R.drawable.showcase_sliders),
                    selected = selected == PrimaryDestination.SYSTEM,
                    showDot = hasMissingGrants,
                    onClick = { onSelect(PrimaryDestination.SYSTEM) },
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
    val iconColor = if (selected) MaterialTheme.colorScheme.onSurface else NothingColors.muted
    Box(
        modifier =
            modifier
                .fillMaxHeight()
                .clip(NothingShapes.pill)
                .background(if (selected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
                .semantics { contentDescription = label }
                .selectable(selected = selected, onClick = onClick, role = Role.Tab),
        contentAlignment = Alignment.Center,
    ) {
        Box {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(18.dp),
            )
            if (showDot) {
                Box(
                    modifier =
                        Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 4.dp, y = (-2).dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(NothingColors.accent),
                )
            }
        }
    }
}


/** Showcase "next up" tile shown when no mode is currently active. */
@Composable
internal fun NextUpCard(
    automation: Automation,
    nextFireAt: Long,
    onClick: () -> Unit,
    onRun: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val units = rememberUnits()
    val remainingMinutes = ((nextFireAt - System.currentTimeMillis() + 59_999L) / 60_000L).coerceAtLeast(1L)
    val countdown =
        if (remainingMinutes >= 60) {
            "${remainingMinutes / 60}h ${remainingMinutes % 60}m"
        } else {
            "${remainingMinutes}m"
        }
    val timeText =
        java.time.format.DateTimeFormatter
            .ofPattern(if (units.clock12h) "h:mm a" else "HH:mm")
            .withZone(ZoneId.systemDefault())
            .format(Instant.ofEpochMilli(nextFireAt))

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = NothingShapes.card,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().nothingDotMatrixBg().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f).clickable(onClick = onClick),
                ) {
                    NothingIconCircle(size = 48f) {
                        Icon(
                            imageVector =
                                if (automation.icon.isNotBlank()) {
                                    iconForName(automation.icon)
                                } else {
                                    iconForTrigger(automation.trigger)
                                },
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Column {
                        NothingEyebrow("Next up", showRedDot = true)
                        Text(
                            text = automation.name.ifBlank { "Untitled" },
                            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp, lineHeight = 24.sp),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Scheduled in $countdown",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 14.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 30.sp, lineHeight = 30.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontFamily = NothingFonts.doto(),
                )
            }
            NothingPrimaryButton(
                text = "Start ${automation.name.ifBlank { "mode" }} now",
                onClick = onRun,
                icon = ImageVector.vectorResource(R.drawable.showcase_play),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Inverted high-contrast slab matching showcase .inv-slab 1:1. */
@Composable
internal fun ActiveModeCard(
    automation: Automation,
    onClick: () -> Unit,
    onEndNow: () -> Unit = {},
    onPause: (Int?) -> Unit = {},
    onResume: () -> Unit = {},
    onFlow: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val units = rememberUnits()
    val picture = rememberModePicture(automation.pictureUri, maxDim = 1080)
    var pauseOpen by remember { mutableStateOf(false) }
    val textColor =
        if (picture != null) Color.White else MaterialTheme.colorScheme.inverseOnSurface
    val subColor =
        if (picture != null) Color.White.copy(alpha = 0.72f) else NothingColors.invSub
    val softPillBg =
        if (picture != null) Color.Black.copy(alpha = 0.42f) else NothingColors.invPill
    val solidPillBg =
        if (picture != null) Color.White else MaterialTheme.colorScheme.inverseOnSurface
    val solidPillFg =
        if (picture != null) Color.Black else MaterialTheme.colorScheme.inverseSurface
    val window = automation.trigger as? Trigger.TimeWindow
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(window, automation.pausedUntilMillis) {
        while (window != null || (automation.pausedUntilMillis ?: 0L) > now) {
            delay(1_000)
            now = System.currentTimeMillis()
        }
    }
    val pausedUntil = automation.pausedUntilMillis?.takeIf { it > now }
    val windowProgress = remember(window, now) { window?.let { activeWindowProgress(it, now) } }
    val revertCount = plannedRestoreCount(automation.actions)
    val litDots = windowProgress?.second?.let { (it * 16).roundToInt().coerceAtLeast(1) } ?: 1
    val readout = when {
        pausedUntil != null -> "${((pausedUntil - now + 59_999L) / 60_000L).coerceAtLeast(1L)}M"
        windowProgress != null -> {
            val minutes = (windowProgress.first + 59L) / 60L
            "${minutes / 60}:${(minutes % 60).toString().padStart(2, '0')}"
        }
        else -> "LIVE"
    }

    Surface(
        color = if (picture != null) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.inverseSurface,
        shape = NothingShapes.cardLarge,
        modifier =
            modifier
                .fillMaxWidth()
                .clickable(onClick = onClick),
    ) {
        Box {
            if (picture != null) {
                Image(
                    bitmap = picture,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
                Box(
                    modifier =
                        Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to Color.Black.copy(alpha = 0.25f),
                                    0.45f to Color.Black.copy(alpha = 0.50f),
                                    1f to Color.Black.copy(alpha = 0.86f),
                                ),
                            ),
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        NothingIconCircle(
                            size = 38f,
                            backgroundColor = softPillBg,
                        ) {
                            Icon(
                                imageVector =
                                    if (automation.icon.isNotBlank()) {
                                        iconForName(automation.icon)
                                    } else {
                                        iconForTrigger(automation.trigger)
                                    },
                                contentDescription = null,
                                tint = textColor,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                NothingPulsingDot(
                                    color = if (pausedUntil != null) NothingColors.warning else NothingColors.accent,
                                    size = 6f,
                                    pulse = pausedUntil == null,
                                )
                                Text(
                                    text = if (pausedUntil != null) "PAUSED $readout" else "ACTIVE",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.9.sp),
                                    color = subColor,
                                    fontFamily = NothingFonts.mono(),
                                )
                            }
                            Text(
                                text = "P${automation.priority} - $revertCount REVERT",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                color = subColor,
                                fontFamily = NothingFonts.mono(),
                            )
                        }
                    }
                    Text(
                        text = readout,
                        style = MaterialTheme.typography.displaySmall,
                        color = textColor,
                        fontFamily = NothingFonts.doto(),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = automation.name.ifBlank { "Untitled" },
                            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 26.sp, lineHeight = 27.6.sp, letterSpacing = (-0.65).sp),
                            color = textColor,
                            fontFamily = SpaceGrotesk,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val summary =
                            automation.actions
                                .take(2)
                                .joinToString(", ") { actionDescriptionWithGate(it, units) }
                        if (summary.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = summary,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                color = subColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    NothingCircleIconButton(
                        icon = ImageVector.vectorResource(R.drawable.showcase_flow),
                        contentDescription = "Open visual flow",
                        onClick = onFlow,
                        sizeDp = 36f,
                        inverted = picture == null,
                    )
                }

                NothingLedBar(
                    total = 16,
                    filled = litDots,
                    inverted = picture == null,
                    activeColor = if (pausedUntil != null) NothingColors.warning else NothingColors.accent,
                    dotSizeDp = 6f,
                    spreadAcross = true,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        Surface(
                            color = softPillBg,
                            shape = NothingShapes.pill,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(36.dp)
                                    .clickable { if (pausedUntil != null) onResume() else pauseOpen = true },
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp),
                            ) {
                                Icon(
                                    imageVector = ImageVector.vectorResource(if (pausedUntil != null) R.drawable.showcase_play else R.drawable.showcase_pause),
                                    contentDescription = null,
                                    tint = textColor,
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (pausedUntil != null) "Resume" else "Pause",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = SpaceGrotesk, fontSize = 12.sp),
                                    color = textColor,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                if (pausedUntil == null) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = ImageVector.vectorResource(R.drawable.showcase_chev_down),
                                        contentDescription = null,
                                        tint = textColor,
                                        modifier = Modifier.size(12.dp),
                                    )
                                }
                            }
                        }
                        NothingPopover(pauseOpen, { pauseOpen = false }) {
                            NothingPopoverLabel("Pause active mode")
                            listOf("15m" to 15, "30m" to 30, "1h" to 60, "Today" to null).forEach { (label, mins) ->
                                NothingPopoverItem(
                                    label = "Pause $label",
                                    onClick = {
                                        pauseOpen = false
                                        onPause(mins)
                                    },
                                    trailingIcon = ImageVector.vectorResource(R.drawable.showcase_clock),
                                )
                            }
                        }
                    }
                    Surface(
                        color = solidPillBg,
                        shape = NothingShapes.pill,
                        modifier =
                            Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clickable(onClick = onEndNow),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp),
                        ) {
                            Icon(
                                imageVector = ImageVector.vectorResource(R.drawable.showcase_stop),
                                contentDescription = null,
                                tint = solidPillFg,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "End & Restore",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = SpaceGrotesk, fontSize = 12.sp),
                                color = solidPillFg,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }
    }
}

internal fun activeWindowProgress(trigger: Trigger.TimeWindow, nowMillis: Long): Pair<Long, Float>? =
    runCatching {
        val zone = ZoneId.of(trigger.tz)
        val now = Instant.ofEpochMilli(nowMillis).atZone(zone)
        if (!TriggerMatcher().isWindowActive(trigger, now.toLocalDateTime(), zone)) return null

        val start = LocalTime.parse(trigger.startLocal)
        val end = LocalTime.parse(trigger.endLocal)
        val overnight = end < start
        val startDate = if (overnight && now.toLocalTime() < end) now.toLocalDate().minusDays(1) else now.toLocalDate()
        val endDate = if (overnight) startDate.plusDays(1) else startDate
        val startAt = startDate.atTime(start).atZone(zone)
        val endAt = endDate.atTime(end).atZone(zone)
        val total = Duration.between(startAt, endAt).seconds.coerceAtLeast(1)
        val remaining = Duration.between(now, endAt).seconds.coerceIn(0, total)
        remaining to (1f - remaining.toFloat() / total)
    }.getOrNull()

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

/** Routine card matching showcase micro-tag rows (IF / ONLY IF / DO / ON END). */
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
    onFlow: () -> Unit = {},
    onDuplicate: () -> Unit = {},
    onDelete: () -> Unit = {},
    isPinned: Boolean = false,
    onTogglePin: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = NothingShapes.card,
        border = homeCardBorder(isActive = isActive, isSelected = isSelected),
        modifier =
            modifier
                .fillMaxWidth()
                .alpha(if (automation.enabled || isActive) 1f else 0.62f)
                .combinedClickable(
                    onClick = { if (inSelectionMode) onToggleSelection() else onClick() },
                    onLongClick = onToggleSelection,
                ),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(11.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    NothingIconCircle(size = 32f, tone = if (isActive) NothingPodTone.RED else NothingPodTone.DEFAULT) {
                        Icon(
                            imageVector =
                                if (automation.icon.isNotBlank()) {
                                    iconForName(automation.icon)
                                } else {
                                    iconForTrigger(automation.trigger)
                                },
                            contentDescription = null,
                            tint = if (isActive) NothingColors.accent else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = automation.name.ifBlank { "Untitled" },
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = SpaceGrotesk,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text =
                                if (isActive) {
                                    "ACTIVE NOW"
                                } else {
                                    "${automation.actions.size} ACT - P${automation.priority}"
                                },
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = if (isActive) NothingColors.accent else NothingColors.muted,
                            fontFamily = NothingFonts.mono(),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(4.dp))
                if (inSelectionMode) {
                    SelectionIndicator(isSelected = isSelected)
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        NothingCircleIconButton(
                            icon = ImageVector.vectorResource(R.drawable.showcase_play),
                            contentDescription = "Run ${automation.name}",
                            onClick = onRun,
                            sizeDp = 30f,
                            subtle = true,
                            iconSizeDp = 14f,
                        )
                        if (automation.trigger !is Trigger.Manual) {
                            NothingToggle(
                                checked = automation.enabled,
                                onCheckedChange = { onToggleEnabled() },
                            )
                        }
                        Box {
                            Icon(
                                imageVector = ImageVector.vectorResource(R.drawable.showcase_more),
                                contentDescription = "More options",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier =
                                    Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .clickable { menuOpen = true }
                                        .padding(4.dp),
                            )
                            NothingPopover(menuOpen, { menuOpen = false }) {
                                NothingPopoverLabel(automation.name.ifBlank { "Untitled" })
                                NothingPopoverItem("Run now", { menuOpen = false; onRun() }, ImageVector.vectorResource(R.drawable.showcase_play))
                                NothingPopoverItem(
                                    if (isPinned) "Unpin deck" else "Pin to deck",
                                    { menuOpen = false; onTogglePin() },
                                    ImageVector.vectorResource(R.drawable.showcase_deck),
                                )
                                NothingPopoverItem("Visual flow", { menuOpen = false; onFlow() }, ImageVector.vectorResource(R.drawable.showcase_flow))
                                NothingPopoverItem("Duplicate", { menuOpen = false; onDuplicate() }, ImageVector.vectorResource(R.drawable.showcase_copy))
                                NothingPopoverItem("Delete", { menuOpen = false; onDelete() }, ImageVector.vectorResource(R.drawable.showcase_trash), danger = true)
                            }
                        }
                    }
                }
            }
            val stages = timelineStages(automation)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                stages.forEach { stage ->
                    val (chipLabel, tone) =
                        when (stage.label) {
                            "If" -> "IF" to NothingBadgeTone.NEUTRAL
                            "Only if" -> "ONLY IF" to NothingBadgeTone.AMBER
                            "Then" -> "DO" to NothingBadgeTone.GREEN
                            else -> "ON END" to NothingBadgeTone.NEUTRAL
                        }
                    val summary = stage.rows.joinToString(", ") { it.second }
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        NothingMicroTag(
                            text = chipLabel,
                            tone = tone,
                            modifier = Modifier.padding(top = 1.dp),
                        )
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.bodySmall,
                            color =
                                if (chipLabel == "IF") {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Card outline for home tiles. Nothing draws a hairline on every card;
 * Cards float borderless and only state (active, selected) earns a
 * stroke.
 */
@Composable
internal fun homeCardBorder(
    isActive: Boolean,
    isSelected: Boolean,
): BorderStroke? =
    when {
        isSelected -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        isActive -> BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        else -> null
    }
