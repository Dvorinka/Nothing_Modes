package com.tdvorak.nothingmodes.quicksettings

import com.tdvorak.nothingmodes.quicksettings.cycle.localizedFormat
import com.tdvorak.nothingmodes.quicksettings.cycle.localizedLabel
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.tdvorak.nothingmodes.strings.R as StringsR
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.tdvorak.nothingmodes.quicksettings.cycle.CycleAction
import com.tdvorak.nothingmodes.quicksettings.cycle.CycleActions
import com.tdvorak.nothingmodes.quicksettings.cycle.CycleSpec
import com.tdvorak.nothingmodes.quicksettings.cycle.CycleTilePrefs
import com.tdvorak.nothingmodes.widget.BrightnessWidgetReceiver
import com.tdvorak.nothingmodes.widget.CycleWidgetReceiver
import com.tdvorak.nothingmodes.widget.ScreenTimeoutWidgetReceiver
import com.tdvorak.nothingmodes.widget.UltraDimWidgetReceiver
import com.tdvorak.nothingmodes.ui.theme.NothingCardCompact
import com.tdvorak.nothingmodes.ui.theme.NothingCircleIconButton
import com.tdvorak.nothingmodes.ui.theme.NothingColors
import com.tdvorak.nothingmodes.ui.theme.NothingCompactPillButton
import com.tdvorak.nothingmodes.ui.theme.NothingDivider
import com.tdvorak.nothingmodes.ui.theme.NothingDragHandle
import com.tdvorak.nothingmodes.ui.theme.NothingEyebrow
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingGhostButton
import com.tdvorak.nothingmodes.ui.theme.NothingListRow
import com.tdvorak.nothingmodes.ui.theme.NothingShapes
import com.tdvorak.nothingmodes.ui.theme.NothingToggle
import java.util.concurrent.Executor

/**
 * Small menu shown when a Quick Settings tile is long-pressed (or its edit
 * action is triggered from the app). Everything the tile does is right here:
 * preview, toggle its steps, save, reset, add it to the shade, or pin a
 * matching home-screen widget. The full editor remains one tap away for
 * free-form step lists.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TileQuickEditSheet(
    title: String,
    action: CycleAction,
    key: String,
    currentSpec: CycleSpec?,
    currentValue: String?,
    onDismiss: () -> Unit,
    onSave: (CycleSpec?) -> Unit,
    onOpenFullEditor: () -> Unit,
) {
    val context = LocalContext.current
    val initialSteps = currentSpec?.steps ?: action.defaultSteps
    var enabled by remember(key, currentSpec) { mutableStateOf(initialSteps.toSet()) }
    val allowed = action.allowedValues
    val ordered =
        remember(action, initialSteps, allowed) {
            if (action.usesDynamicSteps || allowed != null) {
                emptyList()
            } else {
                if (initialSteps == action.defaultSteps.filter { it in initialSteps }) {
                    action.defaultSteps
                } else {
                    (initialSteps + action.defaultSteps).distinct()
                }
            }
        }
    val toggleChoices = allowed ?: ordered
    val preview =
        when {
            allowed != null -> allowed.firstOrNull { it in enabled }
            else -> currentValue?.takeIf { it in enabled } ?: ordered.firstOrNull { it in enabled }
        }
    val stepsNow =
        if (action.usesDynamicSteps) {
            emptyList()
        } else {
            toggleChoices.filter { it in enabled }
        }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = NothingShapes.dialog,
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = NothingColors.sheetScrim,
        dragHandle = { NothingDragHandle() },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    NothingEyebrow(title.uppercase())
                    Text(
                        text = stringResource(StringsR.string.tq_edit_tile, action.localizedLabel(context).lowercase()),
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                NothingCircleIconButton(Icons.Outlined.Close, stringResource(StringsR.string.action_close), onDismiss, subtle = true)
            }

            NothingCardCompact {
                NothingEyebrow(stringResource(StringsR.string.qs_shade_preview))
                Spacer(Modifier.height(6.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(NothingShapes.pill)
                        .background(MaterialTheme.colorScheme.inverseSurface)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(action.iconRes),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.inverseOnSurface,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text =
                            preview?.let { action.localizedFormat(context, it) }
                                ?: currentValue?.let { action.localizedFormat(context, it) }
                                ?: stringResource(StringsR.string.tq_tap_to_cycle),
                        color = MaterialTheme.colorScheme.inverseOnSurface,
                    )
                }
            }

            if (action.usesDynamicSteps) {
                Text(
                    text = stringResource(StringsR.string.cycle_editor_dynamic),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                )
            } else if (toggleChoices.isNotEmpty()) {
                Column {
                    NothingEyebrow(stringResource(StringsR.string.tq_steps))
                    toggleChoices.forEachIndexed { index, step ->
                        if (index > 0) NothingDivider()
                        NothingListRow(
                            title = action.localizedFormat(context, step),
                            onClick = {
                                enabled = if (step in enabled) enabled - step else enabled + step
                            },
                            trailing = {
                                NothingToggle(
                                    checked = step in enabled,
                                    onCheckedChange = { checked ->
                                        enabled = if (checked) enabled + step else enabled - step
                                    },
                                )
                            },
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                NothingCompactPillButton(
                    text = stringResource(StringsR.string.qs_save_tile),
                    onClick = {
                        onSave(
                            if (action.usesDynamicSteps) {
                                CycleSpec(action.id, stepsNow)
                            } else {
                                CycleSpec(action.id, toggleChoices.filter { it in enabled })
                            },
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    active = true,
                    enabled = action.usesDynamicSteps || enabled.isNotEmpty(),
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    NothingGhostButton(
                        text = stringResource(StringsR.string.tq_full_editor),
                        onClick = onOpenFullEditor,
                        modifier = Modifier.weight(1f),
                    )
                    NothingGhostButton(
                        text = stringResource(StringsR.string.tq_reset),
                        onClick = {
                            enabled = action.defaultSteps.toSet()
                            onSave(CycleSpec(action.id, action.defaultSteps))
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    NothingGhostButton(
                        text = stringResource(StringsR.string.tq_add_to_qs),
                        onClick = {
                            requestTileAdd(context, key, action)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                NothingGhostButton(
                    text = stringResource(StringsR.string.tq_pin_home_widget),
                    onClick = { pinWidgetFor(context, action) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** Component that backs [key], or null when the key is not a tile slot. */
private fun tileComponentFor(key: String): Class<*>? =
    when {
        key == CycleTilePrefs.builtinKey(CycleActions.screenTimeout.id) ->
            com.tdvorak.nothingmodes.quicksettings.cycle.ScreenTimeoutTileService::class.java
        key == CycleTilePrefs.builtinKey(CycleActions.brightness.id) ->
            com.tdvorak.nothingmodes.quicksettings.cycle.BrightnessTileService::class.java
        key == CycleTilePrefs.builtinKey(CycleActions.ultraDim.id) ->
            UltraDimTileService::class.java
        else ->
            Regex("""tile_slot_(\d+)""").matchEntire(key)?.groupValues?.get(1)?.toIntOrNull()?.let { slot ->
                CycleTilePrefs.customTileClasses().getOrNull(slot - 1)
            }
    }

/** Ask the system to add this tile to the user's Quick Settings shade (API 33+). */
fun requestTileAdd(
    context: Context,
    key: String,
    action: CycleAction,
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val cls = tileComponentFor(key) ?: return
    val sbm = context.getSystemService(android.app.StatusBarManager::class.java) ?: return
    runCatching {
        sbm.requestAddTileService(
            ComponentName(context, cls),
            action.localizedLabel(context),
            Icon.createWithResource(context, action.iconRes),
            Executor { it.run() },
        ) { /* result codes ignored — the system prompt speaks for itself */ }
    }
}

/** Pin the dedicated home widget for [action], falling back to the generic cycle widget. */
private fun pinWidgetFor(
    context: Context,
    action: CycleAction,
) {
    val awm = context.getSystemService(AppWidgetManager::class.java) ?: return
    if (!awm.isRequestPinAppWidgetSupported) return
    val receiver =
        when (action.id) {
            CycleActions.screenTimeout.id -> ScreenTimeoutWidgetReceiver::class.java
            CycleActions.brightness.id -> BrightnessWidgetReceiver::class.java
            CycleActions.ultraDim.id -> UltraDimWidgetReceiver::class.java
            else -> CycleWidgetReceiver::class.java
        }
    runCatching {
        awm.requestPinAppWidget(ComponentName(context, receiver), null, null)
    }
}
