package com.tdvorak.nothingmodes.ui.screens

import androidx.compose.ui.platform.LocalResources
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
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
import com.tdvorak.nothingmodes.engine.model.allTriggers
import com.tdvorak.nothingmodes.engine.model.affectedSettings
import com.tdvorak.nothingmodes.engine.model.isLifecycle
import com.tdvorak.nothingmodes.engine.model.supportsRestore
import com.tdvorak.nothingmodes.engine.runtime.TriggerMatcher
import com.tdvorak.nothingmodes.ui.R
import com.tdvorak.nothingmodes.ui.theme.LocalThemeStyle
import com.tdvorak.nothingmodes.ui.theme.NothingBadgeTone
import com.tdvorak.nothingmodes.ui.theme.NothingCircleIconButton
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.tdvorak.nothingmodes.strings.R as StringsR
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
import com.tdvorak.nothingmodes.ui.theme.ThemeManager
import com.tdvorak.nothingmodes.ui.theme.themeCardShape
import com.tdvorak.nothingmodes.ui.theme.nothingCardTonalElevation
import com.tdvorak.nothingmodes.ui.theme.nothingDotMatrixBg
import com.tdvorak.nothingmodes.ui.util.DisplayUnits
import com.tdvorak.nothingmodes.ui.components.ModePictureBackdrop
import com.tdvorak.nothingmodes.ui.components.ModePictureMood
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
    val material = LocalThemeStyle.current == ThemeManager.ThemeStyle.MATERIAL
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
            border = if (material) null else BorderStroke(1.dp, NothingColors.line),
            shadowElevation = if (material) 6.dp else 0.dp,
            tonalElevation = if (material) 2.dp else 0.dp,
            modifier = Modifier.fillMaxWidth().height(54.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(5.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BarTab(
                    label = stringResource(StringsR.string.nav_home),
                    icon = Icons.Rounded.Dashboard,
                    selected = selected == PrimaryDestination.HOME,
                    showDot = modesActive || routinesActive,
                    onClick = { onSelect(PrimaryDestination.HOME) },
                    modifier = Modifier.weight(1f),
                )
                BarTab(
                    label = stringResource(StringsR.string.nav_studio),
                    icon = Icons.Rounded.AutoAwesome,
                    selected = selected == PrimaryDestination.STUDIO,
                    showDot = dimActive,
                    onClick = { onSelect(PrimaryDestination.STUDIO) },
                    modifier = Modifier.weight(1f),
                )
                BarTab(
                    label = stringResource(StringsR.string.nav_activity),
                    icon = Icons.Rounded.History,
                    selected = selected == PrimaryDestination.ACTIVITY,
                    showDot = false,
                    onClick = { onSelect(PrimaryDestination.ACTIVITY) },
                    modifier = Modifier.weight(1f),
                )
                BarTab(
                    label = stringResource(StringsR.string.nav_system),
                    icon = Icons.Rounded.Settings,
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
    val material = LocalThemeStyle.current == ThemeManager.ThemeStyle.MATERIAL
    val iconColor =
        when {
            selected && material -> MaterialTheme.colorScheme.onSecondaryContainer
            selected -> MaterialTheme.colorScheme.onSurface
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        }
    val selectedBackground =
        if (material) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant
    Box(
        modifier =
            modifier
                .fillMaxHeight()
                .padding(vertical = if (material) 5.dp else 0.dp)
                .clip(NothingShapes.pill)
                .background(if (selected) selectedBackground else Color.Transparent)
                .semantics { contentDescription = label }
                .selectable(selected = selected, onClick = onClick, role = Role.Tab),
        contentAlignment = Alignment.Center,
    ) {
        Box {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(20.dp),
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
        tonalElevation = nothingCardTonalElevation(),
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
                            tint = NothingColors.cardIconTint,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Column {
                        NothingEyebrow(stringResource(StringsR.string.hc_next_up), showRedDot = true)
                        Text(
                            text = automation.name.ifBlank { stringResource(StringsR.string.state_untitled) },
                            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp, lineHeight = 24.sp),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(StringsR.string.hc_scheduled_in, countdown),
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
                text = stringResource(StringsR.string.hc_start_now_cd, automation.name.ifBlank { stringResource(StringsR.string.split_noun_mode) }),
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
    automationLabel: (String) -> String? = { null },
    modifier: Modifier = Modifier,
) {
    val units = rememberUnits()
    val context = LocalContext.current
    val resources = LocalResources.current
    val material = LocalThemeStyle.current == ThemeManager.ThemeStyle.MATERIAL
    val picture = rememberModePicture(automation.pictureUri, maxDim = 1080)
    var pauseOpen by remember { mutableStateOf(false) }
    val textColor =
        when {
            picture != null -> Color.White
            material -> MaterialTheme.colorScheme.onPrimaryContainer
            else -> MaterialTheme.colorScheme.inverseOnSurface
        }
    val subColor =
        when {
            picture != null -> Color.White.copy(alpha = 0.72f)
            material -> MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.74f)
            else -> NothingColors.invSub
        }
    val softPillBg =
        when {
            picture != null -> Color.Black.copy(alpha = 0.42f)
            material -> MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.10f)
            else -> NothingColors.invPill
        }
    val solidPillBg =
        when {
            picture != null -> Color.White
            material -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.inverseOnSurface
        }
    val solidPillFg =
        when {
            picture != null -> Color.Black
            material -> MaterialTheme.colorScheme.onPrimary
            else -> MaterialTheme.colorScheme.inverseSurface
        }
    val window = automation.allTriggers.filterIsInstance<Trigger.TimeWindow>().firstOrNull()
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
        else -> resources.getString(StringsR.string.hc_live)
    }

    Surface(
        color =
            when {
                picture != null -> MaterialTheme.colorScheme.surface
                material -> MaterialTheme.colorScheme.primaryContainer
                else -> MaterialTheme.colorScheme.inverseSurface
            },
        shape = if (material) themeCardShape(large = true) else NothingShapes.cardLarge,
        tonalElevation = if (picture != null || material) nothingCardTonalElevation() else 0.dp,
        modifier =
            modifier
                .fillMaxWidth()
                .clickable(onClick = onClick),
    ) {
        Box {
            if (picture != null) {
                ModePictureBackdrop(
                    picture = picture,
                    modifier = Modifier.matchParentSize(),
                    mood = if (pausedUntil != null) ModePictureMood.PAUSED else ModePictureMood.LIVE,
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
                                modifier = Modifier.size(20.dp),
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
                                    text = if (pausedUntil != null) stringResource(StringsR.string.hc_paused_readout, readout) else stringResource(StringsR.string.hc_active),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.9.sp),
                                    color = subColor,
                                    fontFamily = NothingFonts.mono(),
                                )
                            }
                            Text(
                                text = stringResource(StringsR.string.hc_priority_revert, automation.priority, revertCount),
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
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = automation.name.ifBlank { stringResource(StringsR.string.state_untitled) },
                            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 26.sp, lineHeight = 27.6.sp, letterSpacing = (-0.65).sp),
                            color = textColor,
                            fontFamily = NothingFonts.sans(),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val summary =
                            automation.actions
                                .take(2)
                                .joinToString(", ") { localizedActionDescriptionWithGate(context, it, units, automationLabel) }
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
                        contentDescription = stringResource(StringsR.string.hc_open_flow),
                        onClick = onFlow,
                        sizeDp = 36f,
                        inverted = picture == null && !material,
                    )
                }

                NothingLedBar(
                    total = 16,
                    filled = litDots,
                    inverted = picture == null && !material,
                    activeColor = if (pausedUntil != null) NothingColors.warning else NothingColors.accent,
                    dotSizeDp = 6f,
                    spreadAcross = true,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.wrapContentWidth()) {
                        Surface(
                            color = softPillBg,
                            shape = NothingShapes.pill,
                            modifier =
                                Modifier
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
                                    text = stringResource(if (pausedUntil != null) StringsR.string.hc_resume else StringsR.string.hc_pause),
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = NothingFonts.sans(), fontSize = 12.sp),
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
                            NothingPopoverLabel(stringResource(StringsR.string.hc_pause_active_mode))
                            listOf(
                                stringResource(StringsR.string.qd_15m) to 15,
                                stringResource(StringsR.string.qd_30m) to 30,
                                stringResource(StringsR.string.qd_1h) to 60,
                                stringResource(StringsR.string.qd_today) to null,
                            ).forEach { (label, mins) ->
                                NothingPopoverItem(
                                    label = stringResource(StringsR.string.hc_pause_label, label),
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
                                text = stringResource(StringsR.string.list_end_and_restore),
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = NothingFonts.sans(), fontSize = 12.sp),
                                color = solidPillFg,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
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
private fun timelineStages(
    automation: Automation,
    automationLabel: (String) -> String?,
): List<TimelineStage> {
    val context = LocalContext.current
    val resources = LocalResources.current
    val units = rememberUnits()
    val appLabel = rememberAppLabelResolver()
    val stages = mutableListOf<TimelineStage>()
    stages +=
        TimelineStage(
            "If",
            listOf(iconForTrigger(automation.trigger) to localizedAutomationTriggerDescription(context, automation, units, appLabel)),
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
                            resources.getString(StringsR.string.hc_within_saved_place, units.formatDistance(condition.radiusM))
                        } else {
                            localizedConditionDescription(context, condition, units)
                        }
                },
            )
    }
    val moreLabel: (Int) -> String = { resources.getString(StringsR.string.common_n_more, it) }
    stages += TimelineStage("Then", automation.actions.toRows(context, units, moreLabel, automationLabel))
    if (automation.isLifecycle) {
        // An explicit end value for a setting replaces its revert.
        val endKeys = automation.endActions.flatMap { it.affectedSettings }.toSet()
        val reverts =
            automation.actions
                .filter { it.supportsRestore && it.affectedSettings.none { key -> key in endKeys } }
                .map { iconForAction(it) to resources.getString(StringsR.string.hc_restore_prefix, localizedActionTitle(context, it)) }
        val rows = capTimelineRows(reverts + automation.endActions.toActionRows(context, units, automationLabel), moreLabel)
        if (rows.isNotEmpty()) {
            val label = stringResource(if (automation.type == AutomationType.ROUTINE) StringsR.string.hc_when_routine_ends else StringsR.string.hc_when_mode_ends)
            stages += TimelineStage(label, rows)
        }
    }
    return stages
}

private const val MAX_ROWS = 4

private fun List<Action>.toRows(
    context: android.content.Context,
    units: DisplayUnits,
    moreLabel: (Int) -> String,
    automationLabel: (String) -> String?,
): List<Pair<ImageVector, String>> = capTimelineRows(toActionRows(context, units, automationLabel), moreLabel)

private fun List<Action>.toActionRows(
    context: android.content.Context,
    units: DisplayUnits,
    automationLabel: (String) -> String?,
): List<Pair<ImageVector, String>> =
    map { iconForAction(it) to localizedActionDescriptionWithGate(context, it, units, automationLabel) }

internal fun capTimelineRows(
    rows: List<Pair<ImageVector, String>>,
    moreLabel: (Int) -> String = { "+$it more" },
): List<Pair<ImageVector, String>> {
    if (rows.size <= MAX_ROWS) return rows
    return rows.take(MAX_ROWS - 1) + (rows[MAX_ROWS - 1].first to moreLabel(rows.size - (MAX_ROWS - 1)))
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
    automationLabel: (String) -> String? = { null },
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = NothingShapes.card,
        tonalElevation = nothingCardTonalElevation(),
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
                    NothingIconCircle(size = 38f, tone = if (isActive) NothingPodTone.RED else NothingPodTone.DEFAULT) {
                        Icon(
                            imageVector =
                                if (automation.icon.isNotBlank()) {
                                    iconForName(automation.icon)
                                } else {
                                    iconForTrigger(automation.trigger)
                                },
                            contentDescription = null,
                            tint = if (isActive) NothingColors.accent else NothingColors.cardIconTint,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = automation.name.ifBlank { stringResource(StringsR.string.state_untitled) },
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = NothingFonts.sans(),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text =
                                if (isActive) {
                                    stringResource(StringsR.string.hc_active_now)
                                } else {
                                    stringResource(StringsR.string.list_actions_priority, automation.actions.size, automation.priority).uppercase()
                                },
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = if (isActive) NothingColors.accent else MaterialTheme.colorScheme.onSurfaceVariant,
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
                            contentDescription = stringResource(StringsR.string.hc_run_cd, automation.name),
                            onClick = onRun,
                            sizeDp = 30f,
                            subtle = true,
                            iconSizeDp = 14f,
                        )
                        if (automation.allTriggers.none { it is Trigger.Manual }) {
                            NothingToggle(
                                checked = automation.enabled,
                                onCheckedChange = { onToggleEnabled() },
                            )
                        }
                        Box {
                            Icon(
                                imageVector = ImageVector.vectorResource(R.drawable.showcase_more),
                                contentDescription = stringResource(StringsR.string.hc_more_options),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier =
                                    Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .clickable { menuOpen = true }
                                        .padding(4.dp),
                            )
                            NothingPopover(menuOpen, { menuOpen = false }) {
                                NothingPopoverLabel(automation.name.ifBlank { stringResource(StringsR.string.state_untitled) })
                                NothingPopoverItem(stringResource(StringsR.string.hc_run_now), { menuOpen = false; onRun() }, ImageVector.vectorResource(R.drawable.showcase_play))
                                NothingPopoverItem(
                                    stringResource(if (isPinned) StringsR.string.list_unpin_deck else StringsR.string.list_pin_deck),
                                    { menuOpen = false; onTogglePin() },
                                    ImageVector.vectorResource(R.drawable.showcase_deck),
                                )
                                NothingPopoverItem(stringResource(StringsR.string.list_visual_flow), { menuOpen = false; onFlow() }, ImageVector.vectorResource(R.drawable.showcase_flow))
                                NothingPopoverItem(stringResource(StringsR.string.list_duplicate), { menuOpen = false; onDuplicate() }, ImageVector.vectorResource(R.drawable.showcase_copy))
                                NothingPopoverItem(stringResource(StringsR.string.action_delete), { menuOpen = false; onDelete() }, ImageVector.vectorResource(R.drawable.showcase_trash), danger = true)
                            }
                        }
                    }
                }
            }
            val stages = timelineStages(automation, automationLabel)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                stages.forEach { stage ->
                    val (chipLabel, tone) =
                        when (stage.label) {
                            "If" -> stringResource(StringsR.string.builder_if).uppercase() to NothingBadgeTone.NEUTRAL
                            "Only if" -> stringResource(StringsR.string.builder_only_if).uppercase() to NothingBadgeTone.AMBER
                            "Then" -> stringResource(StringsR.string.hc_stage_do) to NothingBadgeTone.GREEN
                            else -> stringResource(StringsR.string.hc_stage_on_end) to NothingBadgeTone.NEUTRAL
                        }
                    val ifLabel = stringResource(StringsR.string.builder_if).uppercase()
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
                                if (chipLabel == ifLabel) {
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
