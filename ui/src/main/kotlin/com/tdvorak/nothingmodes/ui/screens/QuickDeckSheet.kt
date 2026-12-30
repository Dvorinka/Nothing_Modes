package com.tdvorak.nothingmodes.ui.screens

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import com.tdvorak.nothingmodes.strings.R as StringsR
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tdvorak.nothingmodes.capabilities.controllers.UltraDimController
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.model.allTriggers
import com.tdvorak.nothingmodes.ui.R
import com.tdvorak.nothingmodes.ui.components.PermissionDisclosureDialog
import com.tdvorak.nothingmodes.ui.components.SpecialAccess
import com.tdvorak.nothingmodes.ui.components.specialAccessDisclosure
import com.tdvorak.nothingmodes.ui.theme.NothingCardCompact
import com.tdvorak.nothingmodes.ui.theme.NothingCircleIconButton
import com.tdvorak.nothingmodes.ui.theme.NothingColors
import com.tdvorak.nothingmodes.ui.theme.NothingCompactPillButton
import com.tdvorak.nothingmodes.ui.theme.NothingDragHandle
import com.tdvorak.nothingmodes.ui.theme.NothingEyebrow
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingIconCircle
import com.tdvorak.nothingmodes.ui.theme.NothingPulsingDot
import com.tdvorak.nothingmodes.ui.theme.NothingShapes
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing
import com.tdvorak.nothingmodes.ui.theme.SpaceGrotesk
import com.tdvorak.nothingmodes.ui.theme.UltraDimRulerCard

/** Persistent pinned launcher IDs for the universal Quick Deck sheet. */
object QuickDeckPrefs {
    private const val PREFS = "quick_deck_prefs"
    private const val KEY_PINNED = "pinned_automation_ids"

    fun getPinned(context: Context): Set<String> =
        context
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(KEY_PINNED, emptySet())
            ?.toSet()
            .orEmpty()

    fun isPinned(
        context: Context,
        id: String,
    ): Boolean = id in getPinned(context)

    fun togglePin(
        context: Context,
        id: String,
    ): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val next = getPinned(context).toMutableSet()
        val pinned =
            if (id in next) {
                next.remove(id)
                false
            } else {
                next.add(id)
                true
            }
        prefs.edit().putStringSet(KEY_PINNED, next).apply()
        return pinned
    }
}

/** Compact floating live-mode pill shown above the dock on non-Home tabs. */
@Composable
fun LiveModeFloatingPill(
    activeCount: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    dimPercent: Int = 0,
    paused: Boolean = false,
) {
    if (activeCount <= 0 && dimPercent <= 0) return
    Surface(
        color = NothingColors.dockBg,
        border = BorderStroke(1.dp, NothingColors.lineStrong),
        shape = NothingShapes.pill,
        modifier = modifier.clickable(onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            NothingPulsingDot(
                color = if (paused) NothingColors.warning else NothingColors.accent,
                size = 6f,
                pulse = !paused,
            )
            Text(
                text =
                    (
                        when {
                            activeCount <= 0 -> stringResource(StringsR.string.qd_dim_only)
                            activeCount == 1 -> label
                            else -> pluralStringResource(StringsR.plurals.qd_modes_active, activeCount, activeCount)
                        }
                    ).uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.45.sp),
                color = MaterialTheme.colorScheme.onSurface,
                fontFamily = NothingFonts.mono(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (dimPercent > 0) {
                Text(
                    text = stringResource(StringsR.string.qd_dim_badge, dimPercent),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.45.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                )
            }
        }
    }
}

/** Universal live-control overlay: active modes, Ultra Dim ruler, and pinned launchers. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickDeckSheet(
    automations: List<Automation>,
    activeIds: Set<String>,
    onRunNow: (Automation) -> Unit,
    onEndNow: (Automation) -> Unit,
    onPause: (Automation, Int?) -> Unit,
    onOpenDetail: (String) -> Unit,
    onOpenQuickSettings: () -> Unit,
    cycleControls: @Composable () -> Unit = {},
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val pinnedIds = remember { QuickDeckPrefs.getPinned(context) }
    val activeAutomations = automations.filter { it.id.value in activeIds }
    val pinnedAutomations =
        remember(automations, pinnedIds) {
            if (pinnedIds.isNotEmpty()) {
                automations.filter { it.id.value in pinnedIds }
            } else {
                automations.filter { it.allTriggers.any { t -> t is Trigger.Manual } || it.quickAction }.take(4)
            }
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
            modifier = Modifier.fillMaxWidth().navigationBarsPadding()
                .verticalScroll(rememberScrollState()).padding(start = 18.dp, end = 18.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    NothingEyebrow(stringResource(StringsR.string.qd_eyebrow), showRedDot = true)
                    Text(stringResource(StringsR.string.qd_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                }
                NothingCircleIconButton(
                    icon = ImageVector.vectorResource(R.drawable.showcase_close),
                    contentDescription = stringResource(StringsR.string.action_close),
                    onClick = onDismiss,
                    subtle = true,
                )
            }
            if (activeAutomations.isEmpty()) {
                NothingCardCompact {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            stringResource(StringsR.string.qd_none_active),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        pinnedAutomations.firstOrNull()?.let { automation ->
                            NothingCompactPillButton(stringResource(StringsR.string.qd_start_mode, automation.name), { onRunNow(automation) }, active = true)
                        }
                    }
                }
            } else {
                val now = System.currentTimeMillis()
                activeAutomations.forEach { automation ->
                    val pausedUntil = automation.pausedUntilMillis?.takeIf { it > now }
                    val window = automation.allTriggers.filterIsInstance<Trigger.TimeWindow>().firstOrNull()
                    val remaining = window?.let { activeWindowProgress(it, now)?.first }
                    val meta =
                        when {
                            pausedUntil != null ->
                                stringResource(
                                    StringsR.string.qd_paused_mins,
                                    ((pausedUntil - now + 59_999L) / 60_000L).coerceAtLeast(1L).toInt(),
                                )
                            remaining != null -> {
                                val mins = (remaining + 59L) / 60L
                                val clock = "${mins / 60}:${(mins % 60).toString().padStart(2, '0')}"
                                stringResource(StringsR.string.qd_time_left, clock, automation.priority)
                            }
                            else -> stringResource(StringsR.string.qd_live, automation.priority)
                        }
                    Surface(color = MaterialTheme.colorScheme.inverseSurface, shape = NothingShapes.cardCompact) {
                        Column(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                NothingIconCircle(size = 36f, backgroundColor = NothingColors.invPill) {
                                    Icon(
                                        imageVector =
                                            if (automation.icon.isNotBlank()) iconForName(automation.icon)
                                            else iconForTrigger(automation.trigger),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.inverseOnSurface,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Column(
                                    Modifier.weight(1f).clickable {
                                        onDismiss()
                                        onOpenDetail(automation.id.value)
                                    },
                                ) {
                                    Text(
                                        automation.name,
                                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.inverseOnSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        meta,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        fontFamily = NothingFonts.mono(),
                                        color = NothingColors.invSub,
                                    )
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.inverseOnSurface,
                                    shape = NothingShapes.pill,
                                    modifier = Modifier.clickable { onEndNow(automation) },
                                ) {
                                    Text(
                                        stringResource(StringsR.string.qd_end),
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, fontFamily = SpaceGrotesk),
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.inverseSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    )
                                }
                            }
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                listOf(
                                    stringResource(StringsR.string.qd_15m) to 15,
                                    stringResource(StringsR.string.qd_30m) to 30,
                                    stringResource(StringsR.string.qd_1h) to 60,
                                    stringResource(StringsR.string.qd_today) to null,
                                ).forEach { (label, mins) ->
                                    Surface(
                                        color = NothingColors.invPill,
                                        shape = NothingShapes.pill,
                                        modifier = Modifier.weight(1f).clickable { onPause(automation, mins) },
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp, fontFamily = SpaceGrotesk),
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.inverseOnSurface,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            LiveUltraDimCard()
            cycleControls()
            if (pinnedAutomations.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    NothingEyebrow(stringResource(if (pinnedIds.isEmpty()) StringsR.string.qd_suggested_launch else StringsR.string.qd_pinned_launch))
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        pinnedAutomations.forEach { automation ->
                            val active = automation.id.value in activeIds
                            NothingCompactPillButton(
                                text = automation.name.ifBlank { stringResource(StringsR.string.state_untitled) },
                                active = active,
                                icon =
                                    if (automation.icon.isNotBlank()) iconForName(automation.icon)
                                    else iconForTrigger(automation.trigger),
                                onClick = { if (active) onEndNow(automation) else onRunNow(automation) },
                            )
                        }
                    }
                }
            }
            NothingCompactPillButton(stringResource(StringsR.string.qd_manage_qs), {
                onDismiss()
                onOpenQuickSettings()
            })
        }
    }
}

@Composable
internal fun LiveUltraDimCard() {
    val context = LocalContext.current
    var percent by remember { mutableIntStateOf(UltraDimController.percent) }
    var paused by remember { mutableStateOf(UltraDimController.isTimedPauseActive) }
    var showOverlayDisclosure by remember { mutableStateOf(false) }

    fun pause(minutes: Long) {
        if (percent > 0) {
            UltraDimController.pauseFor(context, minutes * 60_000L)
            paused = UltraDimController.isTimedPauseActive
        }
    }

    UltraDimRulerCard(
        dimPercent = percent,
        dimPaused = paused,
        onDimChange = { value ->
            if (value > 0 && !UltraDimController.canDim(context)) {
                showOverlayDisclosure = true
            } else {
                if (value > 0 && UltraDimController.percent == 0) UltraDimController.show(context, value)
                else UltraDimController.adjustTo(context, value)
                percent = UltraDimController.percent
                paused = UltraDimController.isTimedPauseActive
            }
        },
        onPause5m = { pause(5L) },
        onPause15m = { pause(15L) },
        onPauseIndefinite = {
            UltraDimController.pauseIndefinitely(context)
            paused = UltraDimController.isTimedPauseActive
        },
        onResume = {
            UltraDimController.resumePause(context)
            paused = UltraDimController.isTimedPauseActive
        },
    )
    if (showOverlayDisclosure) {
        val copy = specialAccessDisclosure(SpecialAccess.OVERLAY, context)
        PermissionDisclosureDialog(
            title = copy.title,
            body = copy.body,
            onConfirm = {
                showOverlayDisclosure = false
                runCatching { context.startActivity(UltraDimController.permissionIntent(context)) }
            },
            onDismiss = { showOverlayDisclosure = false },
        )
    }
}
