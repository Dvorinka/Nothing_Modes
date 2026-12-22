package com.tdvorak.nothingmodes.quicksettings

import com.tdvorak.nothingmodes.ui.theme.NothingToggle
import com.tdvorak.nothingmodes.ui.theme.NothingShapes
import com.tdvorak.nothingmodes.ui.theme.NothingDragHandle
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
import android.graphics.drawable.Icon
import android.os.Build
import android.provider.Settings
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
import androidx.compose.material.icons.outlined.Settings as SettingsIcon
import androidx.compose.material3.Icon as ComposeIcon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tdvorak.nothingmodes.R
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
import com.tdvorak.nothingmodes.ui.theme.NothingEyebrow
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingIconCircle
import com.tdvorak.nothingmodes.ui.theme.NothingListRow
import com.tdvorak.nothingmodes.ui.theme.NothingRedDot
import com.tdvorak.nothingmodes.ui.theme.NothingSectionHeader
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing
import com.tdvorak.nothingmodes.ui.theme.NothingStatusDot
import com.tdvorak.nothingmodes.ui.theme.NothingTopBar
import com.tdvorak.nothingmodes.widget.CycleWidgetConfigActivity
import com.tdvorak.nothingmodes.widget.CycleWidgetReceiver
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

/** Catalog of every surface the app offers in Quick Settings and the launcher. */
@Composable
fun QuickSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current

    val tiles =
        listOf(
            TileInfo(
                "Ultra dim",
                "Dims below the hardware minimum. Taps cycle 25% -> 50% -> 75% -> off. A persistent notification follows while a mode owns it.",
                UltraDimTileService::class.java,
                R.drawable.ic_tile_ultra_dim,
            ),
            TileInfo(
                "Screen timeout",
                "Cycles 30s -> 1m -> 5m. Tap to change the steps. Needs Write settings.",
                ScreenTimeoutTileService::class.java,
                R.drawable.ic_tile_timeout,
                editKey = CycleTilePrefs.builtinKey(CycleActions.screenTimeout.id),
            ),
            TileInfo(
                "Brightness",
                "Cycles 25% -> 50% -> 100%. Tap to change the steps. Needs Write settings.",
                BrightnessTileService::class.java,
                R.drawable.ic_tile_brightness,
                editKey = CycleTilePrefs.builtinKey(CycleActions.brightness.id),
            ),
        )

    val widgetIds =
        runCatching {
            context
                .getSystemService(AppWidgetManager::class.java)
                ?.getAppWidgetIds(ComponentName(context, CycleWidgetReceiver::class.java))
                ?.toList()
        }.getOrNull().orEmpty()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { NothingTopBar(title = "Quick settings", onBack = onBack) },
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
                    text = "SYSTEM SHADE & LAUNCHER",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                )
            }
            Spacer(modifier = Modifier.height(NothingSpacing.xs))
            Text(
                text = "Quick settings & widgets",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                fontFamily = SpaceGrotesk,
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            Text(
                text =
                    "Tiles live in the system shade: pull down twice, tap the edit " +
                        "(pencil) icon and drag a tile up. Each tap on a cycle tile " +
                        "applies the next step, then wraps around.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(NothingSpacing.lg))

            NothingSectionHeader(text = "Tiles")
            NothingCard {
                tiles.forEachIndexed { index, tile ->
                    if (index > 0) NothingDivider()
                    NothingListRow(
                        title = tile.label,
                        subtitle = tile.description,
                        onClick =
                            tile.editKey?.let { key ->
                                { openTileEditor(context, key, tile.label) }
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

            NothingSectionHeader(text = "Custom tiles")
            NothingCard {
                for (slot in 1..CycleTilePrefs.SLOT_COUNT) {
                    if (slot > 1) NothingDivider()
                    val spec = CycleTilePrefs.load(context, CycleTilePrefs.tileKey(slot))
                    val action = spec?.let { CycleActions.byId(it.actionId) }
                    NothingListRow(
                        title = "Custom tile $slot",
                        subtitle =
                            when {
                                spec == null || action == null ->
                                    "Not set. Tap to pick an action and steps."
                                action.usesDynamicSteps -> action.label
                                else ->
                                    action.label +
                                        " - " +
                                        spec.steps.joinToString(" -> ") { action.format(it) }
                            },
                        onClick = {
                            openTileEditor(
                                context,
                                CycleTilePrefs.tileKey(slot),
                                "Custom tile $slot",
                            )
                        },
                        trailing = {
                            AddTileButton(
                                context,
                                TileInfo(
                                    "Custom tile $slot",
                                    "",
                                    CycleTilePrefs.customTileClasses()[slot - 1],
                                    R.drawable.ic_tile_cycle,
                                ),
                            )
                        },
                    )
                }
            }

            NothingSectionHeader(text = "Home screen")
            NothingCard {
                NothingListRow(
                    title = "Cycle widget",
                    subtitle =
                        "Same tap-to-cycle engine on your home screen. Pin it, " +
                            "then pick the action and steps.",
                    trailing = { PinWidgetButton(context) },
                    onClick = { pinCycleWidget(context) },
                )
                widgetIds.forEachIndexed { index, id ->
                    NothingDivider()
                    NothingListRow(
                        title = "Cycle widget ${index + 1}",
                        subtitle =
                            CycleTilePrefs
                                .load(context, CycleTilePrefs.widgetKey(id))
                                ?.let { spec ->
                                    CycleActions.byId(spec.actionId)?.label ?: "Custom"
                                } ?: "Not set. Tap to configure.",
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
    val actions = remember { listOf(CycleActions.screenTimeout, CycleActions.brightness, CycleActions.glyph, CycleActions.dnd) }
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            NothingEyebrow("Quick Settings tiles")
            NothingEyebrow("Tap cycle - gear edit", color = NothingColors.muted)
        }
        actions.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { action -> ShowcaseCycleTile(action, Modifier.weight(1f)) }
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
                                text = "Home widget preview",
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Glance 2x2: live controls + Ultra Dim",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    NothingCompactPillButton("Pin", { pinCycleWidget(context) })
                }
            }
        }
    }
}

@Composable
private fun ShowcaseCycleTile(action: CycleAction, modifier: Modifier = Modifier) {
    val context = LocalContext.current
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
                scope.launch { current = withContext(Dispatchers.IO) { action.current(context) } }
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    val activeIndex = steps.indexOf(current)

    val shortLabel =
        when (action.id) {
            "screen_timeout" -> "TIMEOUT"
            "brightness" -> "BRIGHT"
            "glyph" -> "GLYPH"
            "dnd" -> "DND"
            else -> action.label.uppercase()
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
                            is ControllerResult.PermissionRequired -> "Needs permission"
                            is ControllerResult.Unsupported -> "Unavailable"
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
                    contentDescription = "Edit ${action.label} steps",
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
                    text = failure ?: current?.let(action::format) ?: "Tap",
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
        val copy = specialAccessDisclosure(access)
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
                Text("Edit ${action.label.lowercase()} steps", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                NothingCircleIconButton(Icons.Outlined.Close, "Close", onDismiss, subtle = true)
            }
            Column(
                Modifier.fillMaxWidth().clip(NothingShapes.cardCompact)
                    .background(MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                NothingEyebrow("Shade preview")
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
                    Text(preview?.let(action::format) ?: "No steps enabled", color = MaterialTheme.colorScheme.inverseOnSurface)
                }
            }
            Column {
                ordered.forEachIndexed { index, step ->
                    if (index > 0) NothingDivider()
                    NothingListRow(
                        title = action.format(step),
                        trailing = {
                            NothingToggle(step in enabled, onCheckedChange = { checked ->
                                enabled = if (checked) enabled + step else enabled - step
                            })
                        },
                    )
                }
            }
            NothingCompactPillButton(
                "Save tile", { onSave(ordered.filter { it in enabled }) },
                modifier = Modifier.fillMaxWidth(), active = true, enabled = enabled.isNotEmpty(),
            )
            if (action.allowedValues == null) {
                NothingCompactPillButton("Custom steps", {
                    onDismiss()
                    openTileEditor(context, CycleTilePrefs.builtinKey(action.id), action.label)
                })
            }
        }
    }
}

private fun openTileEditor(
    context: Context,
    key: String,
    title: String,
) {
    context.startActivity(
        Intent(context, TileConfigActivity::class.java)
            .putExtra(TileConfigActivity.EXTRA_KEY, key)
            .putExtra(TileConfigActivity.EXTRA_TITLE, title),
    )
}

@Composable
private fun AddTileButton(
    context: Context,
    tile: TileInfo,
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    NothingCompactPillButton(
        text = "Add",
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

@Composable
private fun PinWidgetButton(context: Context) {
    NothingCompactPillButton(text = "Pin", onClick = { pinCycleWidget(context) })
}

private fun pinCycleWidget(context: Context) {
    val awm = context.getSystemService(AppWidgetManager::class.java) ?: return
    if (!awm.isRequestPinAppWidgetSupported) return
    runCatching {
        awm.requestPinAppWidget(
            ComponentName(context, CycleWidgetReceiver::class.java),
            null,
            null,
        )
    }
}
