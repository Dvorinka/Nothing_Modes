package com.tdvorak.nothingmodes.quicksettings

import com.tdvorak.nothingmodes.quicksettings.cycle.localizedFormat
import com.tdvorak.nothingmodes.quicksettings.cycle.localizedLabel
import androidx.compose.ui.draw.clip
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material.icons.outlined.Close
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.background
import com.tdvorak.nothingmodes.ui.theme.SpaceGrotesk
import android.app.StatusBarManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.drawable.Icon
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Icon as ComposeIcon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import com.tdvorak.nothingmodes.strings.R as StringsR
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.tdvorak.nothingmodes.R
import com.tdvorak.nothingmodes.capabilities.CapabilityDetector
import com.tdvorak.nothingmodes.capabilities.controllers.ControllerResult
import com.tdvorak.nothingmodes.quicksettings.cycle.BrightnessTileService
import com.tdvorak.nothingmodes.quicksettings.cycle.CycleAction
import com.tdvorak.nothingmodes.quicksettings.cycle.CycleActions
import com.tdvorak.nothingmodes.quicksettings.cycle.CycleEngine
import com.tdvorak.nothingmodes.quicksettings.cycle.CycleSpec
import com.tdvorak.nothingmodes.quicksettings.cycle.CycleTilePrefs
import com.tdvorak.nothingmodes.quicksettings.cycle.ScreenTimeoutTileService
import com.tdvorak.nothingmodes.ui.components.PermissionDisclosureDialog
import com.tdvorak.nothingmodes.ui.components.SpecialAccess
import com.tdvorak.nothingmodes.ui.components.specialAccessDisclosure
import com.tdvorak.nothingmodes.ui.theme.NothingCard
import com.tdvorak.nothingmodes.ui.theme.NothingCardCompact
import com.tdvorak.nothingmodes.ui.theme.NothingCircleIconButton
import com.tdvorak.nothingmodes.ui.theme.NothingColors
import com.tdvorak.nothingmodes.ui.theme.NothingCompactPillButton
import com.tdvorak.nothingmodes.ui.theme.NothingDivider
import com.tdvorak.nothingmodes.ui.theme.NothingDragHandle
import com.tdvorak.nothingmodes.ui.theme.NothingEyebrow
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingIconCircle
import com.tdvorak.nothingmodes.ui.theme.NothingListRow
import com.tdvorak.nothingmodes.ui.theme.NothingRedDot
import com.tdvorak.nothingmodes.ui.theme.NothingSectionHeader
import com.tdvorak.nothingmodes.ui.theme.NothingShapes
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing
import com.tdvorak.nothingmodes.ui.theme.NothingStatusDot
import com.tdvorak.nothingmodes.ui.theme.NothingTopBar
import com.tdvorak.nothingmodes.ui.theme.NothingToggle
import com.tdvorak.nothingmodes.widget.BrightnessWidgetReceiver
import com.tdvorak.nothingmodes.widget.CycleWidgetConfigActivity
import com.tdvorak.nothingmodes.widget.CycleWidgetReceiver
import com.tdvorak.nothingmodes.widget.NothingModesWidgetReceiver
import com.tdvorak.nothingmodes.widget.ScreenTimeoutWidgetReceiver
import com.tdvorak.nothingmodes.widget.UltraDimWidgetReceiver
import java.util.concurrent.Executor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class TileInfo(
    val label: String,
    val description: String,
    val service: Class<*>,
    val iconRes: Int,
    /** Prefs key when the tile's steps are user-editable. */
    val editKey: String? = null,
)

private data class WidgetInfo(
    val label: String,
    val description: String,
    val receiver: Class<*>,
)

/** Catalog of every surface the app offers in Quick Settings and the launcher. */
@Composable
fun QuickSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val newCustomTileTitle = stringResource(StringsR.string.qs_new_custom_tile)
    val lifecycleOwner = LocalLifecycleOwner.current
    var refreshTick by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) refreshTick++
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val tiles =
        listOf(
            TileInfo(
                stringResource(StringsR.string.tile_ultra_dim_label),
                stringResource(StringsR.string.qs_tile_ultra_desc),
                UltraDimTileService::class.java,
                R.drawable.ic_tile_ultra_dim,
                editKey = CycleTilePrefs.builtinKey(CycleActions.ultraDim.id),
            ),
            TileInfo(
                stringResource(StringsR.string.tile_screen_timeout_label),
                stringResource(StringsR.string.qs_tile_timeout_desc),
                ScreenTimeoutTileService::class.java,
                R.drawable.ic_tile_timeout,
                editKey = CycleTilePrefs.builtinKey(CycleActions.screenTimeout.id),
            ),
            TileInfo(
                stringResource(StringsR.string.tile_brightness_label),
                stringResource(StringsR.string.qs_tile_brightness_desc),
                BrightnessTileService::class.java,
                R.drawable.ic_tile_brightness,
                editKey = CycleTilePrefs.builtinKey(CycleActions.brightness.id),
            ),
        )

    val widgets =
        listOf(
            WidgetInfo(
                stringResource(StringsR.string.qs_widget_actions_label),
                stringResource(StringsR.string.qs_widget_actions_desc),
                NothingModesWidgetReceiver::class.java,
            ),
            WidgetInfo(
                stringResource(StringsR.string.widget_cycle_label),
                stringResource(StringsR.string.qs_widget_cycle_desc),
                CycleWidgetReceiver::class.java,
            ),
            WidgetInfo(
                stringResource(StringsR.string.tile_ultra_dim_label),
                stringResource(StringsR.string.qs_widget_ultradim_desc),
                UltraDimWidgetReceiver::class.java,
            ),
            WidgetInfo(
                stringResource(StringsR.string.tile_screen_timeout_label),
                stringResource(StringsR.string.qs_widget_timeout_desc),
                ScreenTimeoutWidgetReceiver::class.java,
            ),
            WidgetInfo(
                stringResource(StringsR.string.tile_brightness_label),
                stringResource(StringsR.string.qs_widget_brightness_desc),
                BrightnessWidgetReceiver::class.java,
            ),
        )

    val refreshed = refreshTick
    val widgetIds =
        remember(refreshed) {
            runCatching {
                context
                    .getSystemService(AppWidgetManager::class.java)
                    ?.getAppWidgetIds(ComponentName(context, CycleWidgetReceiver::class.java))
                    ?.toList()
            }.getOrNull().orEmpty()
        }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { NothingTopBar(title = stringResource(StringsR.string.qs_title), onBack = onBack) },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = NothingSpacing.md),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NothingRedDot(size = 6f)
                Spacer(modifier = Modifier.width(NothingSpacing.xs))
                Text(
                    text = stringResource(StringsR.string.qs_eyebrow),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                )
            }
            Spacer(modifier = Modifier.height(NothingSpacing.xs))
            Text(
                text = stringResource(StringsR.string.qs_heading),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                fontFamily = SpaceGrotesk,
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            Text(
                text = stringResource(StringsR.string.qs_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(NothingSpacing.lg))

            NothingSectionHeader(text = stringResource(StringsR.string.qs_tiles))
            NothingCard {
                tiles.forEachIndexed { index, tile ->
                    if (index > 0) NothingDivider()
                    val spec = tile.editKey?.let { CycleTilePrefs.load(context, it) }
                    val summary =
                        tile.editKey?.let { key ->
                            val action = spec?.let { CycleActions.byId(it.actionId) }
                            if (action != null && !action.usesDynamicSteps) {
                                stringResource(
                                    StringsR.string.qs_summary_steps,
                                    tile.description,
                                    spec.steps.joinToString(" -> ") { action.localizedFormat(context, it) },
                                )
                            } else {
                                tile.description
                            }
                        } ?: tile.description
                    NothingListRow(
                        title = tile.label,
                        subtitle = summary,
                        onClick =
                            tile.editKey?.let { key ->
                                { openTileEditor(context, key, tile.label, quick = true) }
                            },
                        leading = {
                            NothingIconCircle(size = 40f) {
                                ComposeIcon(
                                    painter = painterResource(tile.iconRes),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        },
                        trailing = { AddTileButton(context, tile) },
                    )
                }
            }

            NothingSectionHeader(text = stringResource(StringsR.string.qs_custom_tiles))
            NothingCard {
                val freeSlot = (1..CycleTilePrefs.SLOT_COUNT).firstOrNull { slot ->
                    CycleTilePrefs.load(context, CycleTilePrefs.tileKey(slot)) == null
                }
                NothingListRow(
                    title = newCustomTileTitle,
                    subtitle =
                        if (freeSlot != null) {
                            stringResource(StringsR.string.qs_new_custom_desc)
                        } else {
                            stringResource(StringsR.string.qs_all_slots_used, CycleTilePrefs.SLOT_COUNT)
                        },
                    onClick = {
                        val slot = freeSlot ?: 1
                        openTileEditor(
                            context,
                            CycleTilePrefs.tileKey(slot),
                            newCustomTileTitle,
                            addToShade = true,
                        )
                    },
                    trailing = {
                        NothingCompactPillButton(text = stringResource(StringsR.string.qs_new), onClick = {
                            val slot = freeSlot ?: 1
                            openTileEditor(
                                context,
                                CycleTilePrefs.tileKey(slot),
                                newCustomTileTitle,
                                addToShade = true,
                            )
                        })
                    },
                )
                for (slot in 1..CycleTilePrefs.SLOT_COUNT) {
                    NothingDivider()
                    val spec = CycleTilePrefs.load(context, CycleTilePrefs.tileKey(slot))
                    val action = spec?.let { CycleActions.byId(it.actionId) }
                    NothingListRow(
                        title = action?.localizedLabel(context) ?: stringResource(StringsR.string.qs_custom_tile_n, slot),
                        subtitle =
                            when {
                                spec == null || action == null ->
                                    stringResource(StringsR.string.qs_empty_slot)
                                action.usesDynamicSteps -> stringResource(StringsR.string.qs_dynamic_slot)
                                else ->
                                    action.localizedLabel(context) +
                                        " - " +
                                        spec.steps.joinToString(" -> ") { action.localizedFormat(context, it) }
                            },
                        onClick = {
                            openTileEditor(
                                context,
                                CycleTilePrefs.tileKey(slot),
                                resources.getString(StringsR.string.qs_custom_tile_n, slot),
                                quick = true,
                            )
                        },
                        trailing = {
                            AddTileButton(
                                context,
                                TileInfo(
                                    action?.localizedLabel(context) ?: stringResource(StringsR.string.qs_custom_tile_n, slot),
                                    "",
                                    CycleTilePrefs.customTileClasses()[slot - 1],
                                    action?.iconRes ?: R.drawable.ic_tile_cycle,
                                ),
                            )
                        },
                    )
                }
            }

            NothingSectionHeader(text = stringResource(StringsR.string.detail_home_screen))
            NothingCard {
                widgets.forEachIndexed { index, widget ->
                    if (index > 0) NothingDivider()
                    NothingListRow(
                        title = widget.label,
                        subtitle = widget.description,
                        trailing = {
                            NothingCompactPillButton(
                                text = stringResource(StringsR.string.qs_pin),
                                onClick = { pinWidget(context, widget.receiver, widget.label) },
                            )
                        },
                        onClick = { pinWidget(context, widget.receiver, widget.label) },
                    )
                }
                widgetIds.forEachIndexed { index, id ->
                    NothingDivider()
                    NothingListRow(
                        title = stringResource(StringsR.string.qs_cycle_control_n, index + 1),
                        subtitle =
                            CycleTilePrefs
                                .load(context, CycleTilePrefs.widgetKey(id))
                                ?.let { spec ->
                                    CycleActions.byId(spec.actionId)?.localizedLabel(context)
                                        ?: stringResource(StringsR.string.cfg_custom)
                                } ?: stringResource(StringsR.string.qs_not_set),
                        onClick = {
                            context.startActivity(
                                Intent(context, CycleWidgetConfigActivity::class.java)
                                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id),
                            )
                        },
                    )
                }
            }
            Spacer(modifier = Modifier.height(NothingSpacing.lg))
        }
    }
}

@Composable
internal fun ShowcaseCycleControls(
    showWidget: Boolean = false,
    onOpenQuickSettings: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val caps = remember {
        runCatching { CapabilityDetector(context.applicationContext).detect() }.getOrNull()
    }
    val hasGlyph = caps == null || caps.hasGlyphLightStripe || caps.hasGlyphMatrix
    val actions =
        remember(hasGlyph) {
            listOf(
                CycleActions.screenTimeout,
                CycleActions.brightness,
                CycleActions.ultraDim,
            ) + (if (hasGlyph) listOf(CycleActions.glyph) else emptyList()) +
                listOf(CycleActions.dnd)
        }
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            NothingEyebrow(stringResource(StringsR.string.qs_showcase_tiles))
            NothingEyebrow(stringResource(StringsR.string.qs_showcase_hint), color = NothingColors.muted)
        }
        actions.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { action -> ShowcaseCycleTile(action, Modifier.weight(1f)) }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        if (showWidget) {
            NothingCardCompact(
                modifier = if (onOpenQuickSettings != null) Modifier.clickable(onClick = onOpenQuickSettings) else Modifier,
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        NothingIconCircle(size = 32f) {
                            ComposeIcon(
                                imageVector = ImageVector.vectorResource(com.tdvorak.nothingmodes.ui.R.drawable.showcase_grid),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        Column {
                            Text(
                                text = stringResource(StringsR.string.qs_home_widgets),
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(StringsR.string.qs_home_widgets_sub),
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    NothingCompactPillButton(stringResource(StringsR.string.qs_pin), {
                        pinWidget(
                            context,
                            CycleWidgetReceiver::class.java,
                            resources.getString(StringsR.string.widget_cycle_label),
                        )
                    })
                }
            }
        }
    }
}

@Composable
private fun ShowcaseCycleTile(action: CycleAction, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val key = CycleTilePrefs.builtinKey(action.id)
    var current by remember(action) { mutableStateOf<String?>(null) }
    var running by remember(action) { mutableStateOf(false) }
    var failure by remember(action) { mutableStateOf<String?>(null) }
    var permissionFix by remember(action) { mutableStateOf<Intent?>(null) }
    var editing by remember(action) { mutableStateOf(false) }
    var steps by remember(action) { mutableStateOf(CycleTilePrefs.load(context, key)?.steps ?: action.defaultSteps) }
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    androidx.compose.runtime.DisposableEffect(lifecycle, action) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                steps = CycleTilePrefs.load(context, key)?.steps ?: action.defaultSteps
                scope.launch { current = withContext(Dispatchers.IO) { runCatching { action.current(context) }.getOrNull() } }
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    val activeIndex = steps.indexOf(current)

    val shortLabel =
        when (action.id) {
            "screen_timeout" -> stringResource(StringsR.string.qs_short_timeout)
            "brightness" -> stringResource(StringsR.string.qs_short_bright)
            "ultra_dim" -> stringResource(StringsR.string.qs_short_dim)
            "glyph" -> stringResource(StringsR.string.qs_short_glyph)
            "dnd" -> stringResource(StringsR.string.cycle_dnd)
            else -> action.localizedLabel(context).uppercase()
        }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = NothingShapes.cardCompact,
        modifier = modifier.heightIn(min = 112.dp).clickable(enabled = !running) {
            val fix = action.permissionFix(context)
            if (fix != null) {
                permissionFix = fix
            } else {
                running = true
                scope.launch {
                    try {
                        val spec = CycleTilePrefs.load(context, key) ?: CycleSpec(action.id, action.defaultSteps)
                        val result = withContext(Dispatchers.IO) { CycleEngine.advance(context, spec, key) }
                        failure = when (val outcome = result.result) {
                            is ControllerResult.Success -> {
                                current = result.applied
                                CycleTilePrefs.refreshTiles(context)
                                null
                            }
                            is ControllerResult.Failure -> outcome.reason
                            is ControllerResult.PermissionRequired -> resources.getString(StringsR.string.qs_needs_permission)
                            is ControllerResult.Unsupported -> resources.getString(StringsR.string.qs_unavailable)
                        }
                    } finally {
                        running = false
                    }
                }
            }
        },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NothingIconCircle(size = 32f) {
                    when (action.id) {
                        "screen_timeout" ->
                            ComposeIcon(
                                ImageVector.vectorResource(com.tdvorak.nothingmodes.ui.R.drawable.showcase_clock),
                                null,
                                modifier = Modifier.size(16.dp),
                            )
                        "brightness" ->
                            ComposeIcon(Icons.Outlined.WbSunny, null, modifier = Modifier.size(16.dp))
                        "glyph" ->
                            ComposeIcon(
                                ImageVector.vectorResource(com.tdvorak.nothingmodes.ui.R.drawable.showcase_glyph),
                                null,
                                modifier = Modifier.size(16.dp),
                            )
                        "dnd" ->
                            ComposeIcon(
                                ImageVector.vectorResource(com.tdvorak.nothingmodes.ui.R.drawable.showcase_bell),
                                null,
                                modifier = Modifier.size(16.dp),
                            )
                        else -> ComposeIcon(painterResource(action.iconRes), null, modifier = Modifier.size(16.dp))
                    }
                }
                Spacer(Modifier.weight(1f))
                repeat(3) { index ->
                    NothingStatusDot(
                        color = if (index <= activeIndex) MaterialTheme.colorScheme.onSurface else NothingColors.muted,
                        size = 5f,
                    )
                }
                Spacer(Modifier.width(1.dp))
                NothingCircleIconButton(
                    icon = ImageVector.vectorResource(com.tdvorak.nothingmodes.ui.R.drawable.showcase_gear),
                    contentDescription = stringResource(StringsR.string.qs_edit_steps, action.localizedLabel(context)),
                    onClick = { editing = true },
                    sizeDp = 24f,
                    subtle = true,
                    iconSizeDp = 13f,
                )
            }
            Spacer(Modifier.height(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                NothingEyebrow(shortLabel)
                Text(
                    text = failure ?: current?.let { action.localizedFormat(context, it) } ?: stringResource(StringsR.string.qs_tap),
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
                    color = if (failure == null) MaterialTheme.colorScheme.onSurface else NothingColors.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
    if (editing) {
        ShowcaseTileStepSheet(
            action = action,
            steps = steps,
            current = current,
            onDismiss = { editing = false },
            onSave = { updated ->
                CycleTilePrefs.save(context, key, CycleSpec(action.id, updated))
                steps = updated
                editing = false
            },
        )
    }
    permissionFix?.let { intent ->
        val access = if (intent.action == Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS) {
            SpecialAccess.NOTIFICATION_POLICY
        } else {
            SpecialAccess.WRITE_SETTINGS
        }
        val copy = specialAccessDisclosure(access, context)
        PermissionDisclosureDialog(
            title = copy.title,
            body = copy.body,
            onConfirm = {
                permissionFix = null
                runCatching { context.startActivity(intent) }
            },
            onDismiss = { permissionFix = null },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShowcaseTileStepSheet(
    action: CycleAction,
    steps: List<String>,
    current: String?,
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit,
) {
    val context = LocalContext.current
    val ordered = remember(action, steps) {
        if (steps == action.defaultSteps.filter { it in steps }) action.defaultSteps
        else (steps + action.defaultSteps).distinct()
    }
    var enabled by remember(steps) { mutableStateOf(steps.toSet()) }
    val preview = current?.takeIf { it in enabled } ?: ordered.firstOrNull { it in enabled }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
        shape = NothingShapes.dialog,
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = NothingColors.sheetScrim,
        dragHandle = { NothingDragHandle() },
    ) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(start = 18.dp, end = 18.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(StringsR.string.qs_edit_steps, action.localizedLabel(context).lowercase()), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                NothingCircleIconButton(Icons.Outlined.Close, stringResource(StringsR.string.action_close), onDismiss, subtle = true)
            }
            Column(
                Modifier.fillMaxWidth().clip(NothingShapes.cardCompact)
                    .background(MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                NothingEyebrow(stringResource(StringsR.string.qs_shade_preview))
                Row(
                    Modifier.fillMaxWidth().clip(NothingShapes.pill).background(MaterialTheme.colorScheme.inverseSurface)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ComposeIcon(
                        painterResource(action.iconRes), contentDescription = null,
                        tint = MaterialTheme.colorScheme.inverseOnSurface, modifier = Modifier.size(16.dp),
                    )
                    Text(preview?.let { action.localizedFormat(context, it) } ?: stringResource(StringsR.string.qs_no_steps_enabled), color = MaterialTheme.colorScheme.inverseOnSurface)
                }
            }
            Column {
                ordered.forEachIndexed { index, step ->
                    if (index > 0) NothingDivider()
                    NothingListRow(
                        title = action.localizedFormat(context, step),
                        trailing = {
                            NothingToggle(step in enabled, onCheckedChange = { checked ->
                                enabled = if (checked) enabled + step else enabled - step
                            })
                        },
                    )
                }
            }
            NothingCompactPillButton(
                stringResource(StringsR.string.qs_save_tile), { onSave(ordered.filter { it in enabled }) },
                modifier = Modifier.fillMaxWidth(), active = true, enabled = enabled.isNotEmpty(),
            )
            if (action.allowedValues == null) {
                NothingCompactPillButton(stringResource(StringsR.string.qs_custom_steps), {
                    onDismiss()
                    openTileEditor(context, CycleTilePrefs.builtinKey(action.id), action.localizedLabel(context))
                })
            }
        }
    }
}

private fun openTileEditor(
    context: Context,
    key: String,
    title: String,
    quick: Boolean = false,
    addToShade: Boolean = false,
) {
    context.startActivity(
        Intent(context, TileConfigActivity::class.java)
            .putExtra(TileConfigActivity.EXTRA_KEY, key)
            .putExtra(TileConfigActivity.EXTRA_TITLE, title)
            .putExtra(TileConfigActivity.EXTRA_QUICK, quick)
            .putExtra(TileConfigActivity.EXTRA_ADD_TO_SHADE, addToShade),
    )
}

@Composable
private fun AddTileButton(
    context: Context,
    tile: TileInfo,
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    NothingCompactPillButton(
        text = stringResource(StringsR.string.ui_add),
        onClick = {
            val sbm = context.getSystemService(StatusBarManager::class.java) ?: return@NothingCompactPillButton
            runCatching {
                sbm.requestAddTileService(
                    ComponentName(context, tile.service),
                    tile.label,
                    Icon.createWithResource(context, tile.iconRes),
                    Executor { it.run() },
                ) { /* result codes ignored - the system prompt speaks for itself */ }
            }
        },
    )
}

private fun pinWidget(
    context: Context,
    receiver: Class<*>,
    label: String,
) {
    val awm = context.getSystemService(AppWidgetManager::class.java)
    if (awm == null || !awm.isRequestPinAppWidgetSupported) {
        Toast
            .makeText(
                context,
                context.getString(StringsR.string.qs_pin_unsupported, label),
                Toast.LENGTH_LONG,
            ).show()
        return
    }
    runCatching {
        awm.requestPinAppWidget(ComponentName(context, receiver), null, null)
    }.onFailure {
        Toast.makeText(context, context.getString(StringsR.string.qs_pin_failed, label), Toast.LENGTH_SHORT).show()
    }
}
