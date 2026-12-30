package com.tdvorak.nothingmodes.ui.screens

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.tdvorak.nothingmodes.capabilities.CapabilitiesCache
import com.tdvorak.nothingmodes.capabilities.DeviceCapabilities
import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.CmpOp
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.Condition
import com.tdvorak.nothingmodes.engine.model.EngineJson
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.model.allTriggers
import com.tdvorak.nothingmodes.engine.model.affectedSettings
import com.tdvorak.nothingmodes.engine.model.supportsRestore
import com.tdvorak.nothingmodes.engine.model.conditionGate
import com.tdvorak.nothingmodes.engine.model.ungatedSelf
import com.tdvorak.nothingmodes.engine.runtime.AutomationDiagnostics
import com.tdvorak.nothingmodes.engine.runtime.AutomationStore
import com.tdvorak.nothingmodes.engine.runtime.DeviceState
import com.tdvorak.nothingmodes.engine.runtime.Engine
import com.tdvorak.nothingmodes.engine.runtime.PlannedActionDisposition
import com.tdvorak.nothingmodes.engine.runtime.PrivacyScrubber
import com.tdvorak.nothingmodes.engine.runtime.StateProvider
import com.tdvorak.nothingmodes.strings.R as StringsR
import com.tdvorak.nothingmodes.ui.theme.NothingBadgeTone
import com.tdvorak.nothingmodes.ui.theme.NothingCard
import com.tdvorak.nothingmodes.ui.theme.NothingCardCompact
import com.tdvorak.nothingmodes.ui.theme.NothingColors
import com.tdvorak.nothingmodes.ui.theme.NothingCompactPillButton
import com.tdvorak.nothingmodes.ui.theme.NothingEyebrow
import com.tdvorak.nothingmodes.ui.theme.LocalNothingDark
import com.tdvorak.nothingmodes.ui.theme.NothingFilterChip
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingMicroTag
import com.tdvorak.nothingmodes.ui.theme.NothingShapes
import com.tdvorak.nothingmodes.ui.theme.NothingStatusDot
import com.tdvorak.nothingmodes.ui.theme.NothingTopBar
import com.tdvorak.nothingmodes.ui.theme.TopBarAction
import com.tdvorak.nothingmodes.ui.theme.nothingDotMatrixBg
import com.tdvorak.nothingmodes.ui.R
import com.tdvorak.nothingmodes.ui.util.BuilderResults
import com.tdvorak.nothingmodes.ui.util.DisplayUnits
import com.tdvorak.nothingmodes.ui.util.collectBuilderResult
import com.tdvorak.nothingmodes.ui.util.rememberUnits
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString

/**
 * Node-graph view of an automation: WHEN → ONLY IF → THEN → ON END lanes,
 * pannable and zoomable. Nodes are editable - tap opens the same config
 * sheets the builder uses; long-press deletes; "+" adds.
 */
@HiltViewModel
class AutomationGraphViewModel
    @Inject
    constructor(
        private val store: AutomationStore,
        private val stateProvider: StateProvider,
        private val engine: Engine,
    ) : ViewModel() {
        private val _automation = MutableStateFlow<Automation?>(null)
        val automation = _automation.asStateFlow()

        private val _diagnostics = MutableStateFlow<AutomationDiagnostics?>(null)
        val diagnostics = _diagnostics.asStateFlow()

        private val _liveScenario = MutableStateFlow(CircuitScenario(wifi = false, lowBattery = false, charging = false))
        val liveScenario = _liveScenario.asStateFlow()

        fun load(id: String) {
            viewModelScope.launch {
                _automation.value = store.get(AutomationId(id))
                if (_automation.value != null) simulate()
            }
        }

        private var simulationJob: Job? = null

        internal fun simulate(scenario: CircuitScenario = CircuitScenario()) {
            val current = _automation.value ?: return
            simulationJob?.cancel()
            simulationJob = viewModelScope.launch {
                runCatching {
                    val state = withContext(Dispatchers.IO) { stateProvider.read() }
                    _liveScenario.value =
                        CircuitScenario(
                            wifi = state.wifiConnected,
                            lowBattery = state.batteryLevel in 0..29,
                            charging = state.isCharging,
                        )
                    val all = withContext(Dispatchers.IO) { store.all() }
                    engine.evaluateDiagnostics(current, scenario.applyTo(state, current), all)
                }.onSuccess { _diagnostics.value = it }
            }
        }


        fun update(transform: (Automation) -> Automation) {
            val current = _automation.value ?: return
            val next = transform(current)
            _automation.value = next
            viewModelScope.launch {
                store.save(next)
                simulate()
            }
        }
    }

private enum class Lane(val labelRes: Int) {
    WHEN(StringsR.string.graph_lane_when),
    ONLY_IF(StringsR.string.graph_lane_only_if),
    THEN(StringsR.string.graph_lane_then),
    ON_END(StringsR.string.graph_lane_on_end),
}

private sealed interface NodeKind {
    data object Trigger : NodeKind

    data class ConditionNode(val path: List<Int>) : NodeKind

    data class ActionNode(val index: Int, val end: Boolean) : NodeKind

    data class Add(val lane: Lane) : NodeKind
}

private data class GNode(
    val id: String,
    val lane: Lane,
    val row: Int,
    val indent: Int = 0,
    val title: String,
    val subtitle: String = "",
    val icon: ImageVector,
    val kind: NodeKind,
    val needsSetup: Boolean = false,
)

private data class GEdge(
    val from: String,
    val to: String,
    val dashed: Boolean = false,
)

private val NODE_W = 176.dp
private val NODE_H = 68.dp
private val LANE_W = 232.dp
private val ROW_H = 92.dp
private val INDENT = 24.dp
private const val HEADER_Y = 4f
private const val CONTENT_TOP = 36f

private data class Graph(
    val nodes: List<GNode>,
    val edges: List<GEdge>,
)

private fun buildGraph(
    context: Context,
    automation: Automation,
    units: DisplayUnits,
    appLabel: (String) -> String,
): Graph {
    val nodes = mutableListOf<GNode>()
    val edges = mutableListOf<GEdge>()

    nodes +=
        GNode(
            id = "trigger",
            lane = Lane.WHEN,
            row = 0,
            title = context.getString(StringsR.string.graph_lane_when),
            subtitle = localizedAutomationTriggerDescription(context, automation, units, appLabel),
            icon = iconForTrigger(automation.trigger),
            kind = NodeKind.Trigger,
            needsSetup = automation.allTriggers.any { PrivacyScrubber.missingFields(it).isNotEmpty() },
        )
    nodes += addNode("add_when", Lane.WHEN, 1)

    // ONLY IF - flatten the condition tree; combinators get their own nodes.
    val condNodes = mutableListOf<Pair<List<Int>, Condition>>()
    automation.conditions?.let { flattenCondition(it, emptyList(), condNodes) }
    condNodes.forEachIndexed { i, (path, cond) ->
        nodes +=
            GNode(
                id = "cond_$i",
                lane = Lane.ONLY_IF,
                row = i,
                indent = path.size,
                title =
                    when (cond) {
                        is Condition.And -> context.getString(StringsR.string.graph_node_all_of)
                        is Condition.Or -> context.getString(StringsR.string.graph_node_any_of)
                        is Condition.Not -> context.getString(StringsR.string.graph_node_not)
                        else -> context.getString(StringsR.string.graph_node_if)
                    },
                subtitle =
                    if (cond is Condition.And || cond is Condition.Or || cond is Condition.Not) {
                        ""
                    } else {
                        localizedConditionDescription(context, cond, units)
                    },
                icon = iconForCondition(cond),
                kind = NodeKind.ConditionNode(path),
                needsSetup = PrivacyScrubber.missingFields(cond).isNotEmpty(),
            )
        // Combinator → child edge inside the lane.
        if (path.isNotEmpty()) {
            val parentIndex = condNodes.indexOfFirst { it.first == path.dropLast(1) }
            if (parentIndex >= 0) edges += GEdge("cond_$parentIndex", "cond_$i")
        }
    }
    nodes += addNode("add_onlyif", Lane.ONLY_IF, condNodes.size)

    automation.actions.forEachIndexed { i, action ->
        nodes +=
            GNode(
                id = "act_$i",
                lane = Lane.THEN,
                row = i,
                title = (action.ungatedSelf() as? Action.Group)?.name?.uppercase() ?: context.getString(StringsR.string.graph_lane_then),
                subtitle = localizedActionDescriptionWithGate(context, action, units),
                icon = iconForAction(action),
                kind = NodeKind.ActionNode(i, end = false),
                needsSetup = PrivacyScrubber.missingFields(action).isNotEmpty(),
            )
        if (i > 0) edges += GEdge("act_${i - 1}", "act_$i")
    }
    nodes += addNode("add_then", Lane.THEN, automation.actions.size)

    automation.endActions.forEachIndexed { i, action ->
        nodes +=
            GNode(
                id = "end_$i",
                lane = Lane.ON_END,
                row = i,
                title = context.getString(StringsR.string.graph_lane_on_end),
                subtitle = localizedActionDescriptionWithGate(context, action, units),
                icon = iconForAction(action),
                kind = NodeKind.ActionNode(i, end = true),
                needsSetup = PrivacyScrubber.missingFields(action).isNotEmpty(),
            )
        if (i > 0) edges += GEdge("end_${i - 1}", "end_$i")
    }
    nodes += addNode("add_end", Lane.ON_END, automation.endActions.size)

    // Lane chaining: WHEN → ONLY IF → THEN → ON END, skipping empty lanes.
    val firstCond = condNodes.indices.firstOrNull()?.let { "cond_$it" }
    val firstAction = automation.actions.indices.firstOrNull()?.let { "act_$it" }
    val firstEnd = automation.endActions.indices.firstOrNull()?.let { "end_$it" }
    var prev = "trigger"
    for (next in listOfNotNull(firstCond, firstAction, firstEnd)) {
        edges += GEdge(prev, next, dashed = next == firstEnd)
        prev = next
    }

    return Graph(nodes, edges)
}

private fun addNode(
    id: String,
    lane: Lane,
    row: Int,
) = GNode(id = id, lane = lane, row = row, title = "", icon = Icons.Outlined.Add, kind = NodeKind.Add(lane))

private fun flattenCondition(
    condition: Condition,
    path: List<Int>,
    out: MutableList<Pair<List<Int>, Condition>>,
) {
    out += path to condition
    when (condition) {
        is Condition.And -> condition.all.forEachIndexed { i, c -> flattenCondition(c, path + i, out) }
        is Condition.Or -> condition.any.forEachIndexed { i, c -> flattenCondition(c, path + i, out) }
        is Condition.Not -> flattenCondition(condition.cond, path + 0, out)
        else -> Unit
    }
}

private fun conditionAt(
    root: Condition?,
    path: List<Int>,
): Condition? {
    var current = root ?: return null
    for (i in path) {
        current =
            when (current) {
                is Condition.And -> current.all.getOrNull(i) ?: return null
                is Condition.Or -> current.any.getOrNull(i) ?: return null
                is Condition.Not -> if (i == 0) current.cond else return null
                else -> return null
            }
    }
    return current
}

private fun replaceConditionAt(
    root: Condition,
    path: List<Int>,
    new: Condition,
): Condition {
    if (path.isEmpty()) return new
    val head = path.first()
    val rest = path.drop(1)
    return when (root) {
        is Condition.And ->
            root.copy(all = root.all.mapIndexed { i, c -> if (i == head) replaceConditionAt(c, rest, new) else c })
        is Condition.Or ->
            root.copy(any = root.any.mapIndexed { i, c -> if (i == head) replaceConditionAt(c, rest, new) else c })
        is Condition.Not -> root.copy(cond = replaceConditionAt(root.cond, rest, new))
        else -> root
    }
}

private fun deleteConditionAt(
    root: Condition,
    path: List<Int>,
): Condition? {
    if (path.isEmpty()) return null
    val head = path.first()
    val rest = path.drop(1)
    return when (root) {
        is Condition.And -> {
            val kept = root.all.mapIndexedNotNull { i, c -> if (i == head) deleteConditionAt(c, rest) else c }
            when {
                kept.isEmpty() -> null
                kept.size == 1 -> kept[0] // collapse single-child AND
                else -> root.copy(all = kept)
            }
        }
        is Condition.Or -> {
            val kept = root.any.mapIndexedNotNull { i, c -> if (i == head) deleteConditionAt(c, rest) else c }
            when {
                kept.isEmpty() -> null
                kept.size == 1 -> kept[0]
                else -> root.copy(any = kept)
            }
        }
        is Condition.Not -> root.copy(cond = deleteConditionAt(root.cond, rest) ?: root.cond)
        else -> root
    }
}

@Composable
fun AutomationGraphScreen(
    automationId: String,
    onBack: () -> Unit,
    navController: NavController? = null,
    onConfigureTrigger: (String) -> Unit = {},
    onAddCondition: () -> Unit = {},
    onAddAction: () -> Unit = {},
    onEdit: () -> Unit = {},
    viewModel: AutomationGraphViewModel = hiltViewModel(),
) {
    LaunchedEffect(automationId) { viewModel.load(automationId) }
    val automation by viewModel.automation.collectAsState()
    val units = rememberUnits()
    val appLabel = rememberAppLabelResolver()
    val context = LocalContext.current
    var caps by remember { mutableStateOf(CapabilitiesCache.peek() ?: DeviceCapabilities()) }
    LaunchedEffect(Unit) { caps = CapabilitiesCache.refresh(context) }

    var userScale by remember { mutableFloatStateOf(0f) } // 0 = fit-to-width
    var pan by remember { mutableStateOf(Offset(24f, 12f)) }
    val scope = rememberCoroutineScope()
    val decay = rememberSplineBasedDecay<Offset>()
    var flingJob by remember { mutableStateOf<Job?>(null) }
    val panDeltas = remember { ArrayDeque<Offset>() }
    var editingAction by remember { mutableStateOf<Pair<NodeKind.ActionNode, Action>?>(null) }
    var editingCondition by remember { mutableStateOf<Pair<List<Int>, Condition>?>(null) }
    var pendingDelete by remember { mutableStateOf<GNode?>(null) }
    var pendingEndActions by remember { mutableStateOf(false) }

    // Results arriving back from config/catalog screens - same typed
    // contract the simple builder uses (see BuilderResults).
    val backStackEntry by navController?.currentBackStackEntryAsState()
        ?: remember { mutableStateOf<NavBackStackEntry?>(null) }

    backStackEntry.collectBuilderResult<Trigger>(BuilderResults.TRIGGER) { trigger ->
        viewModel.update { a -> a.copy(trigger = trigger) }
    }

    backStackEntry.collectBuilderResult<List<Condition>>(BuilderResults.CONDITIONS) { list ->
        viewModel.update { a ->
            val merged =
                list.fold(a.conditions) { acc, c ->
                    if (acc == null) c else Condition.And(listOf(acc, c))
                }
            a.copy(conditions = merged)
        }
    }

    backStackEntry.collectBuilderResult<List<Action>>(BuilderResults.ACTIONS) { list ->
        val toEnd = pendingEndActions
        pendingEndActions = false
        viewModel.update { a ->
            if (toEnd) a.copy(endActions = a.endActions + list) else a.copy(actions = a.actions + list)
        }
    }

    var showEditor by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = showEditor) { showEditor = false }
    val data = automation
    val diagnostics by viewModel.diagnostics.collectAsState()
    val liveScenario by viewModel.liveScenario.collectAsState()
    val graph = remember(data, units, context) { data?.let { buildGraph(context, it, units, appLabel) } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            NothingTopBar(
                title = data?.let { stringResource(StringsR.string.graph_title_named, it.name) } ?: stringResource(StringsR.string.detail_flow),
                centerTitle = true,
                onBack = { if (showEditor) showEditor = false else onBack() },
                actions = if (showEditor) {
                    listOf(TopBarAction(stringResource(StringsR.string.graph_simulate)) { viewModel.simulate() })
                } else {
                    listOf(TopBarAction(stringResource(StringsR.string.detail_edit), onClick = onEdit))
                },
            )
        },
    ) { padding ->
        if (data == null || graph == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text(
                    stringResource(StringsR.string.detail_loading),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                )
            }
            return@Scaffold
        }

        if (!showEditor) {
            Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
            ) {
                AutomationCircuit(
                    automation = data,
                    diagnostics = diagnostics,
                    liveScenario = liveScenario,
                    simulating = false,
                    onSimulate = viewModel::simulate,
                    onEdit = onEdit,
                    onEditNodes = { showEditor = true },
                    includeSimulationState = true,
                )
            }
            return@Scaffold
        }

        val lineColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
        val accentColor = NothingColors.accent
        val contentW = LANE_W * Lane.entries.size

        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().padding(padding),
        ) {
            val fitScale =
                (maxWidth.value / (contentW.value + 16f)).coerceIn(0.25f, 1f)
            val scale = if (userScale > 0f) userScale else fitScale

            // Gesture layer is an ancestor so it sees drags that start on nodes;
            // clicks still pass to the nodes' combinedClickable.
            //
            // Zoom anchors at the pinch centroid (fingers stay over the same
            // graph point). On release the pan keeps moving with decay fling.
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            while (true) {
                                panDeltas.clear()
                                detectTransformGestures { centroid, panDelta, zoom, _ ->
                                    flingJob?.cancel()
                                    val base = if (userScale > 0f) userScale else fitScale
                                    val newScale = (base * zoom).coerceIn(0.25f, 2.5f)
                                    val factor = newScale / base
                                    pan = centroid - (centroid - pan) * factor + panDelta
                                    userScale = newScale
                                    panDeltas.addLast(panDelta)
                                    if (panDeltas.size > 6) panDeltas.removeFirst()
                                }
                                // Released - fling: average the trailing per-frame
                                // deltas into a px/s velocity and decay to rest.
                                if (panDeltas.isNotEmpty()) {
                                    var vx = 0f
                                    var vy = 0f
                                    panDeltas.forEach { vx += it.x; vy += it.y }
                                    val velocity = Offset(vx, vy) * 60f
                                    if (velocity.getDistance() > 120f) {
                                        flingJob =
                                            scope.launch {
                                                Animatable(pan, Offset.VectorConverter)
                                                    .animateDecay(velocity, decay) { pan = value }
                                            }
                                    }
                                }
                            }
                        },
            ) {
                // Content canvas in unscaled dp-space; graphicsLayer applies pan/zoom.
                // Children are offset-positioned and draw beyond the box bounds -
                // nothing clips them. (requiredSize centers oversized content -
                // don't use it here.)
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = pan.x,
                                translationY = pan.y,
                                transformOrigin = TransformOrigin(0f, 0f),
                            ),
                ) {
                val nodePos =
                    graph.nodes.associateBy({ it.id }) { node ->
                        Offset(
                            x = node.lane.ordinal * LANE_W.value + node.indent * INDENT.value,
                            y = CONTENT_TOP + node.row * ROW_H.value,
                        )
                    }

                Canvas(modifier = Modifier.fillMaxSize()) {
                    graph.edges.forEach { edge ->
                        val a = nodePos[edge.from] ?: return@forEach
                        val b = nodePos[edge.to] ?: return@forEach
                        val start = Offset((a.x + NODE_W.value).dp.toPx(), (a.y + NODE_H.value / 2).dp.toPx())
                        val end = Offset(b.x.dp.toPx(), (b.y + NODE_H.value / 2).dp.toPx())
                        val color = if (edge.dashed) accentColor else lineColor
                        val crossLane = kotlin.math.abs(b.x - a.x) > NODE_W.value
                        if (crossLane) {
                            // Bezier for lane-to-lane links - reads as a flow
                            // rather than a hard diagonal.
                            val dx = kotlin.math.abs(end.x - start.x) / 2f
                            drawPath(
                                path =
                                    Path().apply {
                                        moveTo(start.x, start.y)
                                        cubicTo(start.x + dx, start.y, end.x - dx, end.y, end.x, end.y)
                                    },
                                color = color,
                                style =
                                    Stroke(
                                        width = 2.dp.toPx(),
                                        pathEffect =
                                            if (edge.dashed) {
                                                PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
                                            } else {
                                                null
                                            },
                                    ),
                            )
                        } else {
                            drawLine(
                                color = color,
                                start = start,
                                end = end,
                                strokeWidth = 2.dp.toPx(),
                                pathEffect =
                                    if (edge.dashed) {
                                        PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
                                    } else {
                                        null
                                    },
                            )
                        }
                        drawCircle(color = color, radius = 3.dp.toPx(), center = end)
                    }
                }

                Lane.entries.forEach { lane ->
                    Text(
                        text = stringResource(lane.labelRes),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = NothingFonts.mono(),
                        modifier =
                            Modifier.offset(
                                x = (lane.ordinal * LANE_W.value).dp,
                                y = HEADER_Y.dp,
                            ),
                    )
                }

                graph.nodes.forEach { node ->
                    val pos = nodePos[node.id] ?: return@forEach
                    val simColor =
                        diagnostics?.let { diag ->
                            when (val k = node.kind) {
                                is NodeKind.ActionNode -> {
                                    if (!k.end) {
                                        when (diag.actions.getOrNull(k.index)?.disposition) {
                                            PlannedActionDisposition.APPLY -> NothingColors.success
                                            PlannedActionDisposition.SKIPPED_GATE -> NothingColors.warning
                                            null -> null
                                        }
                                    } else {
                                        null
                                    }
                                }
                                is NodeKind.ConditionNode -> {
                                    if (diag.allConditionsMet) NothingColors.success else NothingColors.accent
                                }
                                else -> null
                            }
                        }
                    GraphNodeBox(
                        node = node,
                        simStatusColor = simColor,
                        modifier = Modifier.offset(x = pos.x.dp, y = pos.y.dp),
                        onClick = {
                            when (val k = node.kind) {
                                is NodeKind.Trigger ->
                                    onConfigureTrigger(EngineJson.json.encodeToString(data.trigger))
                                is NodeKind.ConditionNode ->
                                    conditionAt(data.conditions, k.path)?.let { editingCondition = k.path to it }
                                is NodeKind.ActionNode -> {
                                    val list = if (k.end) data.endActions else data.actions
                                    list.getOrNull(k.index)?.let { editingAction = k to it }
                                }
                                is NodeKind.Add ->
                                    when (k.lane) {
                                        Lane.WHEN ->
                                            onConfigureTrigger(EngineJson.json.encodeToString(data.trigger))
                                        Lane.ONLY_IF -> onAddCondition()
                                        Lane.THEN -> {
                                            pendingEndActions = false
                                            onAddAction()
                                        }
                                        Lane.ON_END -> {
                                            pendingEndActions = true
                                            onAddAction()
                                        }
                                    }
                            }
                        },
                        onLongClick = {
                            if (node.kind is NodeKind.ActionNode || node.kind is NodeKind.ConditionNode) {
                                pendingDelete = node
                            }
                        },
                    )
                }
                }
            }
        }
    }

    editingAction?.let { (kind, action) ->
        ActionConfigSheet(
            action = action,
            onDone = { updated ->
                viewModel.update { a ->
                    val list = if (kind.end) a.endActions else a.actions
                    val next = list.toMutableList().also { it[kind.index] = updated }
                    if (kind.end) a.copy(endActions = next) else a.copy(actions = next)
                }
                editingAction = null
            },
            onDismiss = { editingAction = null },
            caps = caps,
            endAction = kind.end,
        )
    }

    editingCondition?.let { (path, cond) ->
        ConditionConfigSheet(
            condition = cond,
            onDone = { updated ->
                viewModel.update { a ->
                    a.conditions?.let { a.copy(conditions = replaceConditionAt(it, path, updated)) } ?: a
                }
                editingCondition = null
            },
            onDismiss = { editingCondition = null },
        )
    }

    pendingDelete?.let { node ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        when (val k = node.kind) {
                            is NodeKind.ActionNode ->
                                viewModel.update { a ->
                                    if (k.end) {
                                        a.copy(endActions = a.endActions.filterIndexed { i, _ -> i != k.index })
                                    } else {
                                        a.copy(actions = a.actions.filterIndexed { i, _ -> i != k.index })
                                    }
                                }
                            is NodeKind.ConditionNode ->
                                viewModel.update { a ->
                                    a.copy(conditions = a.conditions?.let { deleteConditionAt(it, k.path) })
                                }
                            else -> Unit
                        }
                        pendingDelete = null
                    },
                ) { Text(stringResource(StringsR.string.action_delete)) }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text(stringResource(StringsR.string.action_cancel)) } },
            icon = { Icon(Icons.Outlined.Delete, contentDescription = null) },
            title = { Text(stringResource(StringsR.string.graph_remove_node_title)) },
            text = { Text(node.subtitle.ifBlank { node.title }) },
        )
    }
}

data class CircuitScenario(
    val wifi: Boolean? = null,
    val lowBattery: Boolean? = null,
    val charging: Boolean? = null,
    /** Simulated local time-of-day in minutes (0..1439); null = live clock. */
    val timeMinutes: Int? = null,
) {
    fun applyTo(state: DeviceState, automation: Automation): DeviceState {
        val wifiSsid = sequenceOf(automation.conditions)
            .plus(automation.actions.asSequence().map { it.conditionGate })
            .flatMap { circuitConditions(it) }
            .filterIsInstance<Condition.WifiConnected>()
            .firstNotNullOfOrNull { it.ssid }
        return state.copy(
            wifiConnected = wifi ?: state.wifiConnected,
            wifiSsid = when (wifi) {
                false -> null
                true -> wifiSsid ?: state.wifiSsid
                null -> state.wifiSsid
            },
            batteryLevel = when (lowBattery) {
                true -> 22
                false -> 74
                null -> state.batteryLevel
            },
            isCharging = charging ?: state.isCharging,
            now = simulatedNowMillis(timeMinutes) ?: state.now,
        )
    }
}

/** Epoch millis for a simulated local wall-clock minute today, or null for live time. */
internal fun simulatedNowMillis(timeMinutes: Int?): Long? {
    if (timeMinutes == null) return null
    val zone = java.time.ZoneId.systemDefault()
    val day = java.time.LocalDate.now(zone)
    val hour = (timeMinutes / 60).coerceIn(0, 23)
    val minute = (timeMinutes % 60).coerceIn(0, 59)
    return java.time.ZonedDateTime.of(day, java.time.LocalTime.of(hour, minute), zone)
        .toInstant()
        .toEpochMilli()
}

internal fun currentLocalMinutes(zone: java.time.ZoneId = java.time.ZoneId.systemDefault()): Int {
    val now = java.time.LocalTime.now(zone)
    return now.hour * 60 + now.minute
}

internal fun simulatedLocalDateTime(timeMinutes: Int?): java.time.LocalDateTime {
    val zone = java.time.ZoneId.systemDefault()
    val day = java.time.LocalDate.now(zone)
    return if (timeMinutes == null) {
        java.time.LocalDateTime.now(zone)
    } else {
        day.atTime((timeMinutes / 60).coerceIn(0, 23), (timeMinutes % 60).coerceIn(0, 59))
    }
}

private fun parseMinutesOfDay(text: String): Int? =
    runCatching {
        val t = java.time.LocalTime.parse(text.padStart(5, '0'), java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
        t.hour * 60 + t.minute
    }.getOrNull()

private fun timeWindowContainsMinutes(
    startText: String,
    endText: String,
    nowMinutes: Int,
): Boolean? {
    val start = parseMinutesOfDay(startText) ?: return null
    val end = parseMinutesOfDay(endText) ?: return null
    return if (start <= end) nowMinutes >= start && nowMinutes < end else nowMinutes >= start || nowMinutes < end
}

internal fun formatMinutesOfDay(minutes: Int): String =
    "%02d:%02d".format(((minutes % 1440) + 1440) % 1440 / 60, ((minutes % 1440) + 1440) % 1440 % 60)

/** Simulated minute inside the window (used for the "test in window" chip). */
internal fun windowInsideMinutes(startText: String, endText: String): Int? {
    val start = parseMinutesOfDay(startText) ?: return null
    val end = parseMinutesOfDay(endText) ?: return null
    val length = if (start <= end) end - start else (1440 - start) + end
    if (length <= 1) return null
    return (start + (length / 2).coerceAtLeast(1)) % 1440
}

/** Simulated minute outside the window (used for the "test outside" chip). */
internal fun windowOutsideMinutes(startText: String, endText: String): Int? {
    val start = parseMinutesOfDay(startText) ?: return null
    val end = parseMinutesOfDay(endText) ?: return null
    for (offset in 1..1440) {
        val candidate = (end + offset) % 1440
        if (timeWindowContainsMinutes(startText, endText, candidate) == false) return candidate
    }
    return null
}

data class CircuitTimeWindow(
    val startLocal: String,
    val endLocal: String,
    val source: String,
)

/** First time window the simulation can jump into, from trigger or conditions. */
internal fun circuitTimeWindowOf(automation: Automation): CircuitTimeWindow? {
    automation.allTriggers.filterIsInstance<Trigger.TimeWindow>().firstOrNull()?.let {
        return CircuitTimeWindow(it.startLocal, it.endLocal, "trigger")
    }
    return firstTimeWindowCondition(automation.conditions)?.let {
        CircuitTimeWindow(it.startLocal, it.endLocal, "condition")
    }
}

private fun firstTimeWindowCondition(condition: Condition?): Condition.TimeWindow? =
    when (condition) {
        is Condition.TimeWindow -> condition
        is Condition.And -> condition.all.firstNotNullOfOrNull(::firstTimeWindowCondition)
        is Condition.Or -> condition.any.firstNotNullOfOrNull(::firstTimeWindowCondition)
        is Condition.Not -> firstTimeWindowCondition(condition.cond)
        else -> null
    }

/**
 * Whether the trigger is satisfied by the simulated state right now. Pure
 * state/time triggers get a real true/false verdict; event triggers that the
 * simulator cannot observe return null (unknown) so they never paint a false
 * red. Time windows use the exact engine matcher, including overnight wrap.
 */
internal fun circuitTriggerPass(
    trigger: Trigger,
    scenario: CircuitScenario,
    live: CircuitScenario,
): Boolean? {
    val minutes = scenario.timeMinutes ?: live.timeMinutes
    return when (trigger) {
        is Trigger.TimeWindow -> {
            val now =
                if (minutes != null) {
                    simulatedLocalDateTime(minutes)
                } else {
                    java.time.LocalDateTime.now(
                        runCatching { java.time.ZoneId.of(trigger.tz) }.getOrDefault(java.time.ZoneId.systemDefault()),
                    )
                }
            runCatching {
                com.tdvorak.nothingmodes.engine.runtime.TriggerMatcher().isWindowActive(
                    trigger,
                    now,
                    runCatching { java.time.ZoneId.of(trigger.tz) }.getOrDefault(java.time.ZoneId.systemDefault()),
                )
            }.getOrNull()
        }
        is Trigger.Time -> {
            // Only verdictable when the user explicitly simulates a clock;
            // live "now" is almost never exactly on the scheduled minute.
            val simulated = scenario.timeMinutes ?: return null
            val scheduled = trigger.at?.let(::parseMinutesOfDay) ?: return null
            scheduled == simulated
        }
        Trigger.Manual, Trigger.Immediate -> true
        is Trigger.WifiConnected -> {
            val wifi = scenario.wifi ?: live.wifi ?: return null
            when {
                !wifi -> false
                trigger.ssid.isNullOrBlank() -> true
                else -> null
            }
        }
        is Trigger.ChargerConnected -> (scenario.charging ?: live.charging)?.let { it == trigger.connected }
        else -> null
    }
}

private fun circuitConditions(condition: Condition?): Sequence<Condition> =
    when (condition) {
        null -> emptySequence()
        is Condition.And -> condition.all.asSequence().flatMap(::circuitConditions)
        is Condition.Or -> condition.any.asSequence().flatMap(::circuitConditions)
        is Condition.Not -> circuitConditions(condition.cond)
        else -> sequenceOf(condition)
    }


private fun compareCircuitValue(
    actual: Double,
    op: CmpOp,
    expected: Double,
): Boolean =
    when (op) {
        CmpOp.EQ -> actual == expected
        CmpOp.NEQ -> actual != expected
        CmpOp.GT -> actual > expected
        CmpOp.LT -> actual < expected
        CmpOp.GTE -> actual >= expected
        CmpOp.LTE -> actual <= expected
        CmpOp.CONTAINS -> false
    }

/** Evaluates only the device-state leaves the circuit simulator can control. */
internal fun circuitConditionPass(
    condition: Condition?,
    scenario: CircuitScenario,
    live: CircuitScenario,
): Boolean? {
    if (condition == null) return null
    val wifi = scenario.wifi ?: live.wifi
    val batteryLevel =
        when (scenario.lowBattery ?: live.lowBattery) {
            true -> 22.0
            false -> 74.0
            null -> null
        }
    val charging = scenario.charging ?: live.charging
    return when (condition) {
        is Condition.WifiConnected -> wifi
        is Condition.BatteryLevel -> batteryLevel?.let { compareCircuitValue(it, condition.op, condition.level.toDouble()) }
        is Condition.Charging -> charging?.let { it == condition.isCharging }
        is Condition.TimeWindow -> {
            val nowMinutes =
                scenario.timeMinutes
                    ?: live.timeMinutes
                    ?: runCatching {
                        currentLocalMinutes(java.time.ZoneId.of(condition.tz))
                    }.getOrNull()
            nowMinutes?.let { timeWindowContainsMinutes(condition.startLocal, condition.endLocal, it) }
        }
        is Condition.DayOfWeekCondition -> {
            val day =
                (
                    if (scenario.timeMinutes != null || live.timeMinutes != null) {
                        simulatedLocalDateTime(scenario.timeMinutes ?: live.timeMinutes)
                    } else {
                        java.time.ZonedDateTime.now(java.time.ZoneId.systemDefault()).toLocalDateTime()
                    }
                ).dayOfWeek
            engineDayOfWeek(day)?.let { it in condition.days }
        }
        is Condition.And -> {
            val parts = condition.all.map { circuitConditionPass(it, scenario, live) }
            when {
                false in parts -> false
                parts.isNotEmpty() && parts.all { it == true } -> true
                else -> null
            }
        }
        is Condition.Or -> {
            val parts = condition.any.map { circuitConditionPass(it, scenario, live) }
            when {
                true in parts -> true
                parts.isNotEmpty() && parts.all { it == false } -> false
                else -> null
            }
        }
        is Condition.Not -> circuitConditionPass(condition.cond, scenario, live)?.let { !it }
        else -> null
    }
}


private fun engineDayOfWeek(day: java.time.DayOfWeek): com.tdvorak.nothingmodes.engine.model.DayOfWeek? =
    when (day) {
        java.time.DayOfWeek.MONDAY -> com.tdvorak.nothingmodes.engine.model.DayOfWeek.MONDAY
        java.time.DayOfWeek.TUESDAY -> com.tdvorak.nothingmodes.engine.model.DayOfWeek.TUESDAY
        java.time.DayOfWeek.WEDNESDAY -> com.tdvorak.nothingmodes.engine.model.DayOfWeek.WEDNESDAY
        java.time.DayOfWeek.THURSDAY -> com.tdvorak.nothingmodes.engine.model.DayOfWeek.THURSDAY
        java.time.DayOfWeek.FRIDAY -> com.tdvorak.nothingmodes.engine.model.DayOfWeek.FRIDAY
        java.time.DayOfWeek.SATURDAY -> com.tdvorak.nothingmodes.engine.model.DayOfWeek.SATURDAY
        java.time.DayOfWeek.SUNDAY -> com.tdvorak.nothingmodes.engine.model.DayOfWeek.SUNDAY
        else -> null
    }

private enum class CircuitToggleKind { WIFI, BATTERY, CHARGING }

private fun circuitToggleKind(condition: Condition?): CircuitToggleKind? {
    val leaves = circuitConditions(condition).toList()
    return when {
        leaves.any { it is Condition.WifiConnected } -> CircuitToggleKind.WIFI
        leaves.any { it is Condition.BatteryLevel } -> CircuitToggleKind.BATTERY
        leaves.any { it is Condition.Charging } -> CircuitToggleKind.CHARGING
        else -> null
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CircuitScenarioChips(
    scenario: CircuitScenario,
    live: CircuitScenario = CircuitScenario(wifi = false, lowBattery = false, charging = false),
    onChange: (CircuitScenario) -> Unit,
) {
    fun effective(value: Boolean?, liveValue: Boolean?): Boolean = value ?: liveValue ?: false
    val wifi = effective(scenario.wifi, live.wifi)
    val lowBattery = effective(scenario.lowBattery, live.lowBattery)
    val charging = effective(scenario.charging, live.charging)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        NothingFilterChip(
            text = stringResource(if (wifi) StringsR.string.graph_chip_wifi_home_on else StringsR.string.graph_chip_wifi_home_off),
            selected = false,
            onClick = { onChange(scenario.copy(wifi = !wifi)) },
            onCard = true,
            tone = if (wifi) NothingBadgeTone.GREEN else NothingBadgeTone.RED,
        )
        NothingFilterChip(
            text = stringResource(if (lowBattery) StringsR.string.graph_chip_battery_low_yes else StringsR.string.graph_chip_battery_low_no),
            selected = false,
            onClick = { onChange(scenario.copy(lowBattery = !lowBattery)) },
            onCard = true,
            tone = if (lowBattery) NothingBadgeTone.AMBER else NothingBadgeTone.NEUTRAL,
        )
        NothingFilterChip(
            text = stringResource(if (charging) StringsR.string.graph_chip_charging_yes else StringsR.string.graph_chip_charging_no),
            selected = false,
            onClick = { onChange(scenario.copy(charging = !charging)) },
            onCard = true,
            tone = if (charging) NothingBadgeTone.GREEN else NothingBadgeTone.NEUTRAL,
        )
    }
}

internal fun plannedRestoreCount(actions: List<Action>): Int =
    actions.filter { it.supportsRestore }.flatMap { it.affectedSettings }.toSet().size

private enum class CircuitStage(val label: String) {
    TRIGGER("Trigger"),
    GATE("Only if"),
    APPLY("Apply"),
    BRANCH("Branch gate"),
    RESTORE("Restore loop"),
}

internal fun conditionModeLabel(
    condition: Condition?,
    context: Context? = null,
): String =
    when {
        condition is Condition.Or -> context?.getString(StringsR.string.graph_mode_any) ?: "ANY"
        condition is Condition.Not && condition.cond is Condition.Or -> context?.getString(StringsR.string.graph_mode_none) ?: "NONE"
        else -> context?.getString(StringsR.string.graph_mode_all) ?: "ALL"
    }

private fun circuitConditionTitle(
    context: Context,
    condition: Condition,
    units: DisplayUnits,
): String =
    when (condition) {
        is Condition.WifiConnected ->
            condition.ssid?.let { context.getString(StringsR.string.graph_wifi_ssid_connected, it) }
                ?: localizedConditionDescription(context, condition, units)
        else -> localizedConditionDescription(context, condition, units)
    }

/** Short type name used inside circuit nodes and the inspector. */
internal fun circuitActionDisplayName(
    action: Action,
    units: DisplayUnits,
    context: Context? = null,
): String =
    when (val unwrapped = action.ungatedSelf()) {
        is Action.SetDnd -> context?.getString(StringsR.string.graph_act_dnd) ?: "DND"
        is Action.SetBrightness -> context?.getString(StringsR.string.graph_act_brightness) ?: "Brightness"
        is Action.SetUltraDim -> context?.getString(StringsR.string.graph_act_ultra_dim) ?: "Ultra Dim"
        is Action.SetBatterySaver -> context?.getString(StringsR.string.graph_act_battery_saver) ?: "Battery Saver"
        is Action.Group -> unwrapped.name.ifBlank { context?.getString(StringsR.string.graph_act_group) ?: "Group" }
        else ->
            (if (context != null) localizedActionDescriptionWithGate(context, unwrapped, units) else actionDescriptionWithGate(unwrapped, units))
                .substringBefore(':')
    }

/** Compact value-forward label used when several actions share one circuit tile. */
internal fun circuitActionNodeLabel(
    action: Action,
    units: DisplayUnits,
    context: Context? = null,
): String =
    when (val unwrapped = action.ungatedSelf()) {
        is Action.SetDnd -> context?.getString(StringsR.string.graph_act_dnd) ?: "DND"
        is Action.SetBrightness -> "${((unwrapped.level * 100 + 127) / 255).coerceIn(0, 100)}%"
        is Action.SetUltraDim ->
            if (unwrapped.percent <= 0) {
                context?.getString(StringsR.string.graph_dim_off) ?: "Dim off"
            } else {
                context?.getString(StringsR.string.graph_dim_percent, unwrapped.percent) ?: "Dim ${unwrapped.percent}%"
            }
        else -> circuitActionDisplayName(unwrapped, units, context)
    }

/** Showcase-style rail title: type first, values carried by diff and gate pills. */
internal fun actionRailTitle(
    action: Action,
    units: DisplayUnits,
    context: Context? = null,
): String =
    when (val unwrapped = action.ungatedSelf()) {
        is Action.SetDnd -> context?.getString(StringsR.string.graph_act_dnd_full) ?: "Do Not Disturb"
        is Action.SetBrightness -> context?.getString(StringsR.string.graph_act_brightness) ?: "Brightness"
        is Action.SetUltraDim -> context?.getString(StringsR.string.graph_act_ultra_dim) ?: "Ultra Dim"
        is Action.SetBatterySaver -> context?.getString(StringsR.string.graph_act_battery_saver) ?: "Battery Saver"
        else ->
            (if (context != null) localizedActionDescriptionWithGate(context, unwrapped, units) else actionDescriptionWithGate(unwrapped, units))
                .substringBefore(':')
    }

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AutomationCircuit(
    automation: Automation,
    diagnostics: AutomationDiagnostics?,
    liveScenario: CircuitScenario,
    simulating: Boolean,
    onSimulate: (CircuitScenario) -> Unit,
    onEdit: () -> Unit,
    onEditNodes: () -> Unit,
    includeSimulationState: Boolean = false,
) {
    val context = LocalContext.current
    val units = rememberUnits()
    val appLabel = rememberAppLabelResolver()
    val gatedActions = automation.actions.filter { it.conditionGate != null }
    val gateOpen = diagnostics?.allConditionsMet
    val willApply = diagnostics?.actions.orEmpty().count { it.disposition == PlannedActionDisposition.APPLY }
    val willSkip = diagnostics?.actions.orEmpty().count { it.disposition == PlannedActionDisposition.SKIPPED_GATE }
    val restoreCount = diagnostics?.restoredKeys?.size ?: plannedRestoreCount(automation.actions)
    val trigger = localizedAutomationTriggerDescription(context, automation, units, appLabel)
    val condition = automation.conditions?.let { localizedConditionDescription(context, it, units) } ?: stringResource(StringsR.string.graph_always)
    val primaryActions = automation.actions.filter { it.conditionGate == null }
    val applyTitle = when (primaryActions.size) {
        0 -> stringResource(StringsR.string.graph_no_unconditional_steps)
        1 -> localizedActionDescriptionWithGate(context, primaryActions.first(), units)
        else -> stringResource(StringsR.string.graph_n_unconditional_steps, primaryActions.size)
    }
    val branchTitle = when (gatedActions.size) {
        0 -> stringResource(StringsR.string.graph_no_gated_steps)
        1 -> circuitActionDisplayName(gatedActions.first().ungatedSelf(), units, context)
        else -> stringResource(StringsR.string.graph_n_gated_steps, gatedActions.size)
    }
    val restoreTitle = pluralStringResource(StringsR.plurals.graph_restore_n_settings, restoreCount, restoreCount)
    val restoreNodeTitle = pluralStringResource(StringsR.plurals.graph_readback_n_settings, restoreCount, restoreCount)
    val applyNodeTitle =
        when (primaryActions.size) {
            0 -> stringResource(StringsR.string.graph_no_unconditional_steps)
            1 -> circuitActionNodeLabel(primaryActions.first(), units, context)
            else -> primaryActions.joinToString(" + ") { circuitActionNodeLabel(it, units, context) }
        }
    val firstGate = gatedActions.firstNotNullOfOrNull { it.conditionGate }
    val globalCondition = automation.conditions
    val branchGateMicro =
        firstGate?.let {
            val description = localizedConditionDescription(context, it, units).uppercase()
            if (it is Condition.BatteryLevel) description.replace("BATTERY", "BAT") else description
        }
    var scenario by remember(automation.id.value) { mutableStateOf(CircuitScenario()) }
    var showConflicts by remember { mutableStateOf(false) }
    var stage by rememberSaveable(automation.id.value) {
        mutableStateOf(if (gatedActions.isNotEmpty()) CircuitStage.BRANCH else CircuitStage.TRIGGER)
    }
    var flowStep by rememberSaveable(automation.id.value) { mutableIntStateOf(-1) }
    var flowRunning by remember(automation.id.value) { mutableStateOf(false) }
    var flowGeneration by remember(automation.id.value) { mutableIntStateOf(0) }
    val gatePassVisual =
        circuitConditionPass(globalCondition, scenario, liveScenario)
            ?: diagnostics?.allConditionsMet
            ?: true
    val branchPassVisual = firstGate?.let { circuitConditionPass(it, scenario, liveScenario) }
    val gateToggleKind = circuitToggleKind(globalCondition)
    val branchToggleKind = circuitToggleKind(firstGate)
    val simulationOn = flowStep >= 0
    val triggerPass = automation.allTriggers.any { circuitTriggerPass(it, scenario, liveScenario) == true }
    val triggerBlocked = triggerPass == false
    val triggerLit = simulationOn && flowStep >= 0 && !triggerBlocked
    val conditionLit = simulationOn && flowStep >= 1 && !triggerBlocked
    val applyLit = simulationOn && flowStep >= 2 && !triggerBlocked && gatePassVisual && branchPassVisual != false
    val branchLit = simulationOn && flowStep >= 3 && !triggerBlocked && gatePassVisual && branchPassVisual != false
    val branchSkipped = simulationOn && flowStep >= 3 && !triggerBlocked && gatePassVisual && branchPassVisual == false
    val restoreLit = simulationOn && flowStep >= 4 && !triggerBlocked && gatePassVisual && branchPassVisual != false

    fun resetFlowSimulation() {
        flowRunning = false
        flowStep = -1
        flowGeneration += 1
    }

    fun startFlowSimulation() {
        flowStep = 0
        flowRunning = true
        flowGeneration += 1
        onSimulate(scenario)
    }

    LaunchedEffect(flowGeneration) {
        if (!flowRunning) return@LaunchedEffect
        // A failed trigger stops the flow right there — never let the green
        // trace run past a red trigger and pretend the actions will apply.
        if (automation.allTriggers.none { circuitTriggerPass(it, scenario, liveScenario) == true }) {
            delay(420)
            flowStep = 1
            flowRunning = false
            return@LaunchedEffect
        }
        repeat(5) {
            delay(360)
            flowStep += 1
        }
        flowRunning = false
    }

    val simTimeText = formatMinutesOfDay(scenario.timeMinutes ?: liveScenario.timeMinutes ?: currentLocalMinutes())
    val verdict =
        when {
            triggerPass == false -> stringResource(StringsR.string.graph_verdict_trigger_not_met, simTimeText)
            !gatePassVisual -> stringResource(StringsR.string.graph_verdict_gate_failed, simTimeText)
            branchPassVisual == false -> stringResource(StringsR.string.graph_verdict_branch_skipped, simTimeText)
            triggerPass == true -> stringResource(StringsR.string.graph_verdict_ready, simTimeText)
            else -> stringResource(StringsR.string.graph_verdict_event_live)
        }
    val verdictColor =
        when {
            triggerPass == false || !gatePassVisual -> NothingColors.accent
            triggerPass == null -> MaterialTheme.colorScheme.onSurfaceVariant
            else -> NothingColors.success
        }
    val inspectorK = when (stage) {
        CircuitStage.TRIGGER -> stringResource(StringsR.string.graph_insp_k_trigger)
        CircuitStage.GATE -> stringResource(StringsR.string.graph_insp_k_gate, conditionModeLabel(globalCondition, context))
        CircuitStage.APPLY -> stringResource(StringsR.string.graph_node_action_n, primaryActions.size.coerceAtLeast(1).toString().padStart(2, '0'))
        CircuitStage.BRANCH -> stringResource(StringsR.string.graph_insp_k_branch)
        CircuitStage.RESTORE -> stringResource(StringsR.string.graph_insp_k_restore)
    }
    val inspectorTitle = when (stage) {
        CircuitStage.TRIGGER -> trigger
        CircuitStage.GATE -> globalCondition?.let { circuitConditionTitle(context, it, units) } ?: condition
        CircuitStage.APPLY -> primaryActions.joinToString { circuitActionDisplayName(it, units, context) }.ifBlank { applyTitle }
        CircuitStage.BRANCH -> firstGate?.let { stringResource(StringsR.string.graph_insp_branch_title, localizedConditionDescription(context, it, units)) } ?: branchTitle
        CircuitStage.RESTORE -> stringResource(StringsR.string.graph_insp_restore_title, restoreCount)
    }
    val inspectorDesc = when (stage) {
        CircuitStage.TRIGGER -> stringResource(StringsR.string.graph_insp_desc_trigger, restoreCount)
        CircuitStage.GATE -> stringResource(StringsR.string.graph_insp_desc_gate)
        CircuitStage.APPLY -> stringResource(StringsR.string.graph_insp_desc_apply)
        CircuitStage.BRANCH -> stringResource(StringsR.string.graph_insp_desc_branch)
        CircuitStage.RESTORE -> stringResource(StringsR.string.graph_insp_desc_restore)
    }

    fun toggleCircuitState(kind: CircuitToggleKind) {
        scenario =
            when (kind) {
                CircuitToggleKind.WIFI -> {
                    val current = scenario.wifi ?: liveScenario.wifi ?: false
                    scenario.copy(wifi = !current)
                }
                CircuitToggleKind.BATTERY -> {
                    val current = scenario.lowBattery ?: liveScenario.lowBattery ?: false
                    scenario.copy(lowBattery = !current)
                }
                CircuitToggleKind.CHARGING -> {
                    val current = scenario.charging ?: liveScenario.charging ?: false
                    scenario.copy(charging = !current)
                }
            }
        resetFlowSimulation()
        onSimulate(scenario)
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NothingEyebrow(stringResource(StringsR.string.graph_tap_led_hint), Modifier.weight(1f), showRedDot = true)
            NothingCompactPillButton(
                text = stringResource(if (flowRunning) StringsR.string.graph_running else StringsR.string.graph_simulate_flow),
                onClick = { startFlowSimulation() },
                active = true,
                enabled = !flowRunning && !simulating,
                icon = if (flowRunning) null else ImageVector.vectorResource(R.drawable.showcase_play),
            )
        }
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = NothingShapes.card,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(Modifier.fillMaxWidth().nothingDotMatrixBg().padding(10.dp)) {
            val idleWire = if (LocalNothingDark.current) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.22f)
            val liveWire = NothingColors.accent
            val skipWire = NothingColors.warning
            fun traceColor(active: Boolean, skipped: Boolean): Color =
                when {
                    skipped -> skipWire
                    active -> liveWire
                    else -> idleWire
                }
            val failWire = NothingColors.accent
            val triggerWire =
                when {
                    triggerBlocked -> failWire
                    triggerLit -> liveWire
                    else -> idleWire
                }
            val gateWire =
                when {
                    conditionLit && !gatePassVisual -> failWire
                    conditionLit && gatePassVisual -> liveWire
                    else -> idleWire
                }
            val branchWire =
                when {
                    branchSkipped -> skipWire
                    branchLit -> liveWire
                    else -> idleWire
                }
            val restoreWire =
                when {
                    restoreLit -> liveWire
                    else -> idleWire
                }

            BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(330f / 336f)) {
                val xScale = maxWidth.value / 330f
                Canvas(Modifier.fillMaxSize()) {
                    fun trace(points: List<Pair<Int, Int>>, color: Color, dashed: Boolean = false, width: Float = 2f, dashGap: Float = 4f) {
                        val path = Path()
                        points.forEachIndexed { index, (x, y) ->
                            val xPx = (x * xScale).dp.toPx()
                            val yPx = (y * xScale).dp.toPx()
                            if (index == 0) path.moveTo(xPx, yPx) else path.lineTo(xPx, yPx)
                        }
                        drawPath(
                            path, color,
                            style = Stroke(
                                width = width.dp.toPx(),
                                pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), dashGap.dp.toPx())) else null,
                            ),
                        )
                    }
                    trace(listOf(110 to 54, 110 to 80), triggerWire)
                    trace(listOf(110 to 132, 110 to 160), gateWire)
                    if (gatedActions.isNotEmpty()) {
                        trace(listOf(180 to 186, 206 to 186), branchWire)
                        trace(listOf(262 to 214, 262 to 268, 212 to 268), branchWire, dashed = branchPassVisual == false, width = 1.8f, dashGap = 3f)
                    }
                    trace(listOf(110 to 214, 110 to 260), restoreWire)
                    trace(listOf(40 to 286, 18 to 286, 18 to 28, 36 to 28), restoreWire, dashed = true, width = 1.4f)
                }
                CircuitNode(
                    stringResource(StringsR.string.graph_node_trigger), trigger, stage == CircuitStage.TRIGGER,
                    signal =
                        when {
                            triggerPass == false -> NothingColors.accent
                            triggerPass == true -> NothingColors.success
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    borderColor =
                        when {
                            triggerBlocked -> NothingColors.accent
                            triggerLit -> NothingColors.success
                            triggerPass == false -> NothingColors.accent
                            else -> Color.Transparent
                        },
                    subline =
                        when (triggerPass) {
                            false -> stringResource(StringsR.string.graph_node_not_met)
                            true -> stringResource(StringsR.string.graph_node_met)
                            null -> null
                        },
                    sublineColor = if (triggerBlocked) NothingColors.accent else NothingColors.success,
                    modifier = Modifier.offset((36 * xScale).dp, (8 * xScale).dp).size((148 * xScale).dp, (46 * xScale).dp),
                ) { stage = CircuitStage.TRIGGER }
                CircuitNode(
                    stringResource(if (gatePassVisual) StringsR.string.graph_node_only_if_true else StringsR.string.graph_node_only_if_false), condition, stage == CircuitStage.GATE,
                    signal = if (gatePassVisual) NothingColors.success else NothingColors.accent,
                    borderColor =
                        when {
                            conditionLit && gatePassVisual -> NothingColors.success
                            conditionLit && !gatePassVisual -> NothingColors.accent
                            !triggerBlocked && !gatePassVisual -> NothingColors.accent
                            else -> Color.Transparent
                        },
                    modifier = Modifier.offset((26 * xScale).dp, (80 * xScale).dp).size((168 * xScale).dp, (52 * xScale).dp),
                ) {
                    stage = CircuitStage.GATE
                    gateToggleKind?.let { kind -> toggleCircuitState(kind) }
                }
                CircuitNode(
                    stringResource(StringsR.string.graph_node_apply_n, primaryActions.size.coerceAtLeast(1).toString().padStart(2, '0')), applyNodeTitle, stage == CircuitStage.APPLY,
                    signal = restoreWire,
                    borderColor = if (applyLit) NothingColors.success else Color.Transparent,
                    subline =
                        when {
                            restoreCount > 0 && primaryActions.any { it.ungatedSelf() is Action.SetUltraDim } -> stringResource(StringsR.string.graph_sub_swipe_revert)
                            restoreCount > 0 -> stringResource(StringsR.string.graph_sub_revert_readback)
                            else -> stringResource(StringsR.string.graph_sub_one_way)
                        },
                    sublineColor = NothingColors.success,
                    showDot = false,
                    modifier = Modifier.offset((26 * xScale).dp, (160 * xScale).dp).size((154 * xScale).dp, (54 * xScale).dp),
                ) { stage = CircuitStage.APPLY }
                if (gatedActions.isNotEmpty()) {
                    CircuitNode(
                        stringResource(if (branchPassVisual == false) StringsR.string.graph_node_skip_no else StringsR.string.graph_node_yes_branch), branchTitle, stage == CircuitStage.BRANCH,
                        signal = if (branchPassVisual == false) NothingColors.warning else NothingColors.success,
                        borderColor =
                            when {
                                branchSkipped -> NothingColors.warning
                                branchLit -> NothingColors.success
                                else -> Color.Transparent
                            },
                        subline = branchGateMicro?.let { stringResource(StringsR.string.detail_if_prefix, it) },
                        titleSize = 10.5f,
                        modifier = Modifier.offset((206 * xScale).dp, (156 * xScale).dp).size((114 * xScale).dp, (58 * xScale).dp),
                    ) {
                        stage = CircuitStage.BRANCH
                        branchToggleKind?.let { kind -> toggleCircuitState(kind) }
                    }
                }
                CircuitNode(
                    stringResource(StringsR.string.graph_node_restore_loop), restoreNodeTitle, stage == CircuitStage.RESTORE,
                    signal = NothingColors.success,
                    borderColor = if (restoreLit) NothingColors.success else Color.Transparent,
                    labelColor = NothingColors.success,
                    showDot = false,
                    modifier = Modifier.offset((40 * xScale).dp, (260 * xScale).dp).size((172 * xScale).dp, (52 * xScale).dp),
                ) { stage = CircuitStage.RESTORE }
            }
            }
        }
        NothingCardCompact {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NothingEyebrow(inspectorK)
                val rawApply =
                    if (diagnostics != null) {
                        willApply
                    } else {
                        primaryActions.size + if (branchPassVisual == false) 0 else gatedActions.size
                    }
                val rawSkip =
                    if (diagnostics != null) {
                        willSkip
                    } else {
                        if (branchPassVisual == false) gatedActions.size else 0
                    }
                val predictedApply = if (triggerBlocked) 0 else rawApply
                val predictedSkip =
                    if (triggerBlocked) {
                        automation.actions.size
                    } else if (branchPassVisual == false && diagnostics == null) {
                        rawSkip
                    } else {
                        rawSkip
                    }
                NothingMicroTag(
                    when {
                        triggerBlocked -> stringResource(StringsR.string.graph_tag_blocked_trigger)
                        predictedSkip == 0 -> stringResource(StringsR.string.graph_tag_steps_active, predictedApply)
                        else -> stringResource(StringsR.string.graph_tag_active_skip, predictedApply, predictedSkip)
                    },
                    tone =
                        when {
                            triggerBlocked -> NothingBadgeTone.RED
                            predictedSkip > 0 -> NothingBadgeTone.AMBER
                            else -> NothingBadgeTone.GREEN
                        },
                )
            }
            Text(
                verdict,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = verdictColor,
                fontFamily = NothingFonts.mono(),
                modifier = Modifier.padding(bottom = 4.dp),
            )
            Text(
                inspectorTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold),
            )
            Text(
                inspectorDesc,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.8.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                when (stage) {
                    CircuitStage.GATE -> {
                        if (gateToggleKind != null && globalCondition != null) {
                            NothingCompactPillButton(
                                stringResource(StringsR.string.graph_btn_toggle, circuitConditionTitle(context, globalCondition, units)),
                                onClick = { toggleCircuitState(gateToggleKind) },
                                active = true,
                            )
                        } else {
                            NothingCompactPillButton(stringResource(StringsR.string.graph_btn_configure_gate), onEditNodes, active = true)
                        }
                    }
                    CircuitStage.BRANCH -> {
                        if (branchToggleKind != null && firstGate != null) {
                            NothingCompactPillButton(
                                stringResource(StringsR.string.graph_btn_toggle, localizedConditionDescription(context, firstGate, units)),
                                onClick = { toggleCircuitState(branchToggleKind) },
                                active = true,
                            )
                        } else {
                            NothingCompactPillButton(stringResource(StringsR.string.graph_btn_configure_branch), onEditNodes, active = true)
                        }
                    }
                    CircuitStage.TRIGGER -> NothingCompactPillButton(stringResource(StringsR.string.graph_btn_edit_trigger), onEditNodes, active = true)
                    CircuitStage.APPLY -> NothingCompactPillButton(stringResource(StringsR.string.graph_btn_configure_step), onEditNodes, active = true)
                    CircuitStage.RESTORE -> NothingCompactPillButton(stringResource(StringsR.string.graph_btn_view_conflicts), { showConflicts = true }, active = true)
                }
                NothingCompactPillButton(stringResource(StringsR.string.graph_btn_open_builder), onEdit)
            }
        }
        if (showConflicts) {
            ConflictInspectorSheet(
                automation = automation,
                conflicts = diagnostics?.conflicts.orEmpty(),
                onDismiss = { showConflicts = false },
            )
        }
        if (includeSimulationState) {
            val timeWindow = remember(automation.id.value, automation.trigger, automation.conditions) {
                circuitTimeWindowOf(automation)
            }
            val insideMinutes = timeWindow?.let { windowInsideMinutes(it.startLocal, it.endLocal) }
            val outsideMinutes = timeWindow?.let { windowOutsideMinutes(it.startLocal, it.endLocal) }
            NothingCardCompact {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NothingEyebrow(stringResource(StringsR.string.graph_sim_state))
                    NothingMicroTag(
                        text = stringResource(StringsR.string.graph_sim_time_tag, formatMinutesOfDay(scenario.timeMinutes ?: liveScenario.timeMinutes ?: currentLocalMinutes())),
                        tone = if (scenario.timeMinutes != null) NothingBadgeTone.AMBER else NothingBadgeTone.NEUTRAL,
                    )
                }
                Spacer(Modifier.height(6.dp))
                val wifi = scenario.wifi ?: liveScenario.wifi ?: false
                val lowBattery = scenario.lowBattery ?: liveScenario.lowBattery ?: false
                val charging = scenario.charging ?: liveScenario.charging ?: false
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    NothingFilterChip(
                        text = stringResource(if (wifi) StringsR.string.graph_sim_wifi_home else StringsR.string.graph_sim_wifi_away),
                        selected = false,
                        onClick = {
                            scenario = scenario.copy(wifi = !wifi)
                            resetFlowSimulation()
                            onSimulate(scenario)
                        },
                        onCard = true,
                        tone = if (wifi) NothingBadgeTone.GREEN else NothingBadgeTone.RED,
                    )
                    NothingFilterChip(
                        text = stringResource(if (lowBattery) StringsR.string.graph_sim_battery_low else StringsR.string.graph_sim_battery_high),
                        selected = false,
                        onClick = {
                            scenario = scenario.copy(lowBattery = !lowBattery)
                            resetFlowSimulation()
                            onSimulate(scenario)
                        },
                        onCard = true,
                        tone = if (lowBattery) NothingBadgeTone.AMBER else NothingBadgeTone.NEUTRAL,
                    )
                    NothingFilterChip(
                        text = stringResource(if (charging) StringsR.string.graph_chip_charging_yes else StringsR.string.graph_chip_charging_no),
                        selected = false,
                        onClick = {
                            scenario = scenario.copy(charging = !charging)
                            resetFlowSimulation()
                            onSimulate(scenario)
                        },
                        onCard = true,
                        tone = if (charging) NothingBadgeTone.GREEN else NothingBadgeTone.NEUTRAL,
                    )
                }
                if (timeWindow != null) {
                    Spacer(Modifier.height(8.dp))
                    val sourceLabel =
                        stringResource(
                            if (timeWindow.source == "trigger") {
                                StringsR.string.graph_sim_source_trigger
                            } else {
                                StringsR.string.graph_sim_source_condition
                            },
                        )
                    NothingEyebrow(stringResource(StringsR.string.graph_sim_time_source, sourceLabel))
                    Spacer(Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        NothingFilterChip(
                            text = stringResource(StringsR.string.graph_sim_now),
                            selected = scenario.timeMinutes == null,
                            onClick = {
                                scenario = scenario.copy(timeMinutes = null)
                                resetFlowSimulation()
                                onSimulate(scenario)
                            },
                            onCard = true,
                        )
                        insideMinutes?.let { minutes ->
                            val inWindow =
                                timeWindowContainsMinutes(timeWindow.startLocal, timeWindow.endLocal, minutes) == true
                            NothingFilterChip(
                                text = stringResource(StringsR.string.graph_sim_test_inside, formatMinutesOfDay(minutes)),
                                selected = scenario.timeMinutes == minutes,
                                onClick = {
                                    scenario = scenario.copy(timeMinutes = minutes)
                                    resetFlowSimulation()
                                    onSimulate(scenario)
                                },
                                onCard = true,
                                tone = if (inWindow) NothingBadgeTone.GREEN else NothingBadgeTone.NEUTRAL,
                            )
                        }
                        outsideMinutes?.let { minutes ->
                            NothingFilterChip(
                                text = stringResource(StringsR.string.graph_sim_test_outside, formatMinutesOfDay(minutes)),
                                selected = scenario.timeMinutes == minutes,
                                onClick = {
                                    scenario = scenario.copy(timeMinutes = minutes)
                                    resetFlowSimulation()
                                    onSimulate(scenario)
                                },
                                onCard = true,
                                tone = if (scenario.timeMinutes == minutes) NothingBadgeTone.RED else NothingBadgeTone.NEUTRAL,
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text =
                            stringResource(
                                StringsR.string.graph_sim_window_status,
                                timeWindow.startLocal,
                                timeWindow.endLocal,
                                stringResource(
                                    if (triggerPass == false) {
                                        StringsR.string.graph_sim_outside_not_met
                                    } else {
                                        StringsR.string.graph_sim_met
                                    },
                                ),
                            ),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = if (triggerPass == false) NothingColors.accent else NothingColors.success,
                        fontFamily = NothingFonts.mono(),
                    )
                } else if (triggerPass == false) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(StringsR.string.graph_sim_trigger_not_met),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = NothingColors.accent,
                        fontFamily = NothingFonts.mono(),
                    )
                }
            }
        }

    }
}

@Composable
private fun CircuitNode(
    label: String,
    title: String,
    selected: Boolean,
    signal: Color,
    borderColor: Color,
    modifier: Modifier,
    subline: String? = null,
    sublineColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    labelColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    titleSize: Float = 11f,
    showDot: Boolean = true,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        color = if (LocalNothingDark.current) Color(0xFF16161B) else MaterialTheme.colorScheme.surface,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
        border =
            when {
                selected -> BorderStroke(1.8.dp, MaterialTheme.colorScheme.onSurface)
                borderColor != Color.Transparent -> BorderStroke(1.8.dp, borderColor)
                else -> null
            },
    ) {
        Column(
            Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                if (showDot) NothingStatusDot(signal, size = 6.4f)
                Text(
                    label.uppercase(),
                    style =
                        MaterialTheme.typography.labelSmall.copy(
                            fontSize = 8.sp,
                            lineHeight = 9.5.sp,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    color = labelColor,
                    maxLines = 1,
                )
            }
            Text(
                title,
                style =
                    MaterialTheme.typography.bodySmall.copy(
                        fontSize = titleSize.sp,
                        lineHeight = (titleSize + 1.5f).sp,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                fontWeight = FontWeight.SemiBold,
                maxLines = if (subline == null) 2 else 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subline != null) {
                Text(
                    subline.uppercase(),
                    style =
                        MaterialTheme.typography.labelSmall.copy(
                            fontSize = 7.5.sp,
                            lineHeight = 9.sp,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    color = sublineColor,
                    fontFamily = NothingFonts.mono(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GraphNodeBox(
    node: GNode,
    modifier: Modifier = Modifier,
    simStatusColor: androidx.compose.ui.graphics.Color? = null,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val isAdd = node.kind is NodeKind.Add
    Surface(
        shape = NothingShapes.card,
        color =
            if (isAdd) {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surface
            },
        border =
            when {
                simStatusColor != null -> BorderStroke(1.5.dp, simStatusColor)
                node.needsSetup -> BorderStroke(1.dp, NothingColors.accent)
                else -> null
            },
        modifier =
            modifier
                .size(NODE_W, NODE_H)
                .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        if (isAdd) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    Icons.Outlined.Add,
                    contentDescription = stringResource(StringsR.string.graph_add),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    node.icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = node.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = NothingFonts.mono(),
                            maxLines = 1,
                        )
                        if (node.needsSetup) {
                            Text(
                                text = stringResource(StringsR.string.graph_setup_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = NothingColors.accent,
                                fontFamily = NothingFonts.mono(),
                                maxLines = 1,
                            )
                        }
                    }
                    if (node.subtitle.isNotBlank()) {
                        Text(
                            text = node.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontFamily = NothingFonts.mono(),
                            maxLines = 2,
                        )
                    }
                }
            }
        }
    }
}
