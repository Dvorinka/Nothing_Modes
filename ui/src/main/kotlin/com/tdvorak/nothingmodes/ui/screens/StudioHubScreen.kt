package com.tdvorak.nothingmodes.ui.screens

import com.tdvorak.nothingmodes.ui.theme.SpaceGrotesk
import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tdvorak.nothingmodes.ui.R
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingPodTone
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tdvorak.nothingmodes.automation.widget.WidgetRefreshHelper
import com.tdvorak.nothingmodes.capabilities.CapabilitiesCache
import com.tdvorak.nothingmodes.capabilities.CapabilityResolver
import com.tdvorak.nothingmodes.capabilities.DeviceCapabilities
import com.tdvorak.nothingmodes.capabilities.localizedActionDescription
import com.tdvorak.nothingmodes.strings.R as StringsR
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationType
import com.tdvorak.nothingmodes.engine.model.CapabilityRequirements
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.model.actionDescription
import com.tdvorak.nothingmodes.engine.model.isGlyphAction
import com.tdvorak.nothingmodes.engine.runtime.AutomationStore
import com.tdvorak.nothingmodes.nothing.GlyphChannels
import com.tdvorak.nothingmodes.nothing.GlyphFrameCodec
import com.tdvorak.nothingmodes.nothing.GlyphResult
import com.tdvorak.nothingmodes.nothing.GlyphToyState
import com.tdvorak.nothingmodes.nothing.GlyphToysBridge
import com.tdvorak.nothingmodes.nothing.NothingDeviceDetector
import com.tdvorak.nothingmodes.nothing.NothingDeviceIds
import com.tdvorak.nothingmodes.nothing.NothingGlyphProvider
import com.tdvorak.nothingmodes.ui.theme.NothingBadgeTone
import com.tdvorak.nothingmodes.ui.theme.NothingCard
import com.tdvorak.nothingmodes.ui.theme.NothingCardCompact
import com.tdvorak.nothingmodes.ui.theme.NothingCircleIconButton
import com.tdvorak.nothingmodes.ui.theme.NothingColors
import com.tdvorak.nothingmodes.ui.theme.NothingCompactPillButton
import com.tdvorak.nothingmodes.ui.theme.NothingDivider
import com.tdvorak.nothingmodes.ui.theme.NothingDragHandle
import com.tdvorak.nothingmodes.ui.theme.NothingEditorialHeader
import com.tdvorak.nothingmodes.ui.theme.NothingEditorialTab
import com.tdvorak.nothingmodes.ui.theme.NothingEyebrow
import com.tdvorak.nothingmodes.ui.theme.NothingFilterChip
import com.tdvorak.nothingmodes.ui.theme.NothingGhostButton
import com.tdvorak.nothingmodes.ui.theme.NothingIconCircle
import com.tdvorak.nothingmodes.ui.theme.NothingListRow
import com.tdvorak.nothingmodes.ui.theme.NothingMicroTag
import com.tdvorak.nothingmodes.ui.theme.NothingPillButton
import com.tdvorak.nothingmodes.ui.theme.NothingSearchPill
import com.tdvorak.nothingmodes.ui.theme.NothingShapes
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.TimeZone
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class StudioTab(val labelRes: Int) {
    CONTROLS(StringsR.string.studio_tab_controls),
    GLYPH(StringsR.string.studio_tab_glyph),
    TEMPLATES(StringsR.string.screen_templates),
}

private data class StripeModelOption(
    val id: String,
    val label: String,
)

private val STRIPE_MODELS =
    listOf(
        StripeModelOption(NothingDeviceIds.PHONE_1, "Phone (1)"),
        StripeModelOption(NothingDeviceIds.PHONE_2, "Phone (2)"),
        StripeModelOption(NothingDeviceIds.PHONE_2A, "Phone (2a)"),
        StripeModelOption(NothingDeviceIds.PHONE_3A, "Phone (3a)"),
        StripeModelOption(NothingDeviceIds.PHONE_4A, "Phone (4a)"),
        StripeModelOption(NothingDeviceIds.PHONE_4B, "Phone (4b)"),
    )

@HiltViewModel
class StudioHubViewModel
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val store: AutomationStore,
    ) : ViewModel() {
        private val _installedIds = MutableStateFlow<Set<String>>(emptySet())
        val installedIds: StateFlow<Set<String>> = _installedIds.asStateFlow()

        init {
            refreshInstalled()
        }

        fun refreshInstalled() {
            viewModelScope.launch {
                _installedIds.value = store.all().map { it.id.value }.toSet()
            }
        }

        fun installStarter(
            automation: Automation,
            onDone: (String) -> Unit,
        ) {
            viewModelScope.launch {
                if (store.get(automation.id) != null) {
                    refreshInstalled()
                    onDone(context.getString(StringsR.string.studio_already_installed))
                    return@launch
                }
                store.save(automation)
                _installedIds.value = _installedIds.value + automation.id.value
                WidgetRefreshHelper.refresh(context)
                onDone(context.getString(StringsR.string.studio_installed_name, automation.name))
            }
        }
    }

@Composable
fun StudioHubScreen(
    onBack: () -> Unit,
    onQuickSettings: () -> Unit,
    onGlyphEditor: (String) -> Unit,
    onGlyphPreview: () -> Unit,
    onTemplates: () -> Unit,
    onCommunityLibrary: () -> Unit,
    bottomBar: @Composable () -> Unit = {},
    cycleControls: @Composable () -> Unit = {},
    viewModel: StudioHubViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val installedIds by viewModel.installedIds.collectAsState()
    var tab by rememberSaveable { mutableStateOf(StudioTab.CONTROLS) }
    var hasGlyphHardware by remember {
        mutableStateOf(
            CapabilitiesCache
                .peek()
                ?.let { it.hasGlyphLightStripe || it.hasGlyphMatrix },
        )
    }
    LaunchedEffect(Unit) {
        val caps = runCatching { CapabilitiesCache.refresh(context) }.getOrNull()
        hasGlyphHardware = caps?.let { it.hasGlyphLightStripe || it.hasGlyphMatrix }
    }
    val showGlyphTab = hasGlyphHardware == true
    LaunchedEffect(showGlyphTab) {
        if (!showGlyphTab && tab == StudioTab.GLYPH) tab = StudioTab.CONTROLS
    }
    var glyphFrames by rememberSaveable {
        mutableStateOf(ArrayList(listOf(studioGlyphFrame("Sleep"), studioGlyphFrame("Battery"), studioGlyphFrame("Pulse"))))
    }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState, modifier = Modifier.padding(bottom = 88.dp)) },
            topBar = {
                NothingEditorialHeader {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StudioTab.entries
                            .filter { it != StudioTab.GLYPH || showGlyphTab }
                            .forEach { entry ->
                                NothingEditorialTab(stringResource(entry.labelRes), tab == entry) { tab = entry }
                            }
                    }
                }
            },
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                when (tab) {
                    StudioTab.CONTROLS ->
                        StudioControlsTab(cycleControls)
                    StudioTab.GLYPH -> {
                        if (showGlyphTab) {
                            StudioGlyphTab(
                                context = context,
                                frames = glyphFrames,
                                onFramesChanged = { glyphFrames = ArrayList(it) },
                                onGlyphEditor = onGlyphEditor,
                                onGlyphPreview = onGlyphPreview,
                                onMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                            )
                        } else {
                            StudioControlsTab(cycleControls)
                        }
                    }
                    StudioTab.TEMPLATES ->
                        StudioTemplatesTab(
                            installedIds = installedIds,
                            onInstall = { starter ->
                                viewModel.installStarter(starter.automation) { msg ->
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                }
                            },
                            onOpenCatalog = onTemplates,
                            onOpenCommunity = onCommunityLibrary,
                        )
                }
            }
        }
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
            bottomBar()
        }
    }
}

@Composable
private fun StudioControlsTab(
    cycleControls: @Composable () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item { LiveUltraDimCard() }
        item { cycleControls() }
    }
}

@Composable
private fun StudioGlyphTab(
    context: Context,
    frames: List<IntArray>,
    onFramesChanged: (List<IntArray>) -> Unit,
    onGlyphEditor: (String) -> Unit,
    onGlyphPreview: () -> Unit,
    onMessage: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val detector = remember(context) { NothingDeviceDetector(context) }
    val detectedModel = remember(context) { detector.detectModel() }
    val hardware = remember(context) { detector.detectGlyphHardware() }
    val toysBridge = remember(context) { GlyphToysBridge(context) }
    var matrixOwned by remember { mutableStateOf(false) }
    LaunchedEffect(toysBridge) {
        matrixOwned = withContext(Dispatchers.IO) { toysBridge.ownsMatrix() }
    }

    val provider = remember(context) { NothingGlyphProvider(context) }
    DisposableEffect(provider) {
        onDispose { provider.unInit() }
    }

    // Hardware gate: never render the Glyph painter or zone editor on a phone
    // without Glyph lights, even if this route is reached directly.
    if (!hardware.isMatrix && !hardware.isLightStripe) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 112.dp),
        ) {
            item {
                NothingCard {
                    Text(
                        text = stringResource(StringsR.string.studio_glyph_hidden_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontFamily = SpaceGrotesk,
                    )
                    Text(
                        text = stringResource(StringsR.string.studio_glyph_hidden_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
        return
    }

    var frameIndex by rememberSaveable { mutableIntStateOf(0) }
    var playing by remember { mutableStateOf(false) }
    var erase by rememberSaveable { mutableStateOf(false) }
    var mirror by rememberSaveable { mutableStateOf(false) }
    var preset by rememberSaveable { mutableStateOf("Sleep") }
    val currentFrames by rememberUpdatedState(frames)
    val updateFrames by rememberUpdatedState(onFramesChanged)

    LaunchedEffect(playing) {
        while (playing) {
            delay(420)
            frameIndex = (frameIndex + 1) % currentFrames.size
        }
    }

    fun replaceFrame(pixels: IntArray) {
        updateFrames(currentFrames.toMutableList().also { it[frameIndex] = pixels })
    }

    fun paint(row: Int, col: Int) {
        if (playing || !studioGlyphPixel(row, col)) return
        val pixels = currentFrames[frameIndex].copyOf()
        pixels[row * 13 + col] = if (erase) 0 else 4095
        if (mirror) pixels[row * 13 + (12 - col)] = pixels[row * 13 + col]
        preset = ""
        replaceFrame(pixels)
    }

    var selectedModelId by rememberSaveable {
        mutableStateOf(
            STRIPE_MODELS.firstOrNull { it.id == detectedModel }?.id ?: NothingDeviceIds.PHONE_2,
        )
    }
    val deviceChannels = remember(selectedModelId) { GlyphChannels.forDevice(selectedModelId) }
    var activeZones by remember(selectedModelId) { mutableStateOf(setOf("A")) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding =
            PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 12.dp,
                bottom = 112.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(NothingSpacing.md),
    ) {
        item {
            Box(
                Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.widthIn(max = 266.dp).fillMaxWidth().aspectRatio(1f)
                        .clip(CircleShape).background(MaterialTheme.colorScheme.surface).padding(20.dp),
                ) {
                    GlyphCanvas(
                        gridSize = 13,
                        pixels = frames[frameIndex],
                        circularDots = true,
                        modifier = Modifier
                            .pointerInput(Unit) {
                                detectTapGestures { point ->
                                    cellFromOffset(point, size.width.toFloat(), 13)?.let { (row, col) -> paint(row, col) }
                                }
                            }
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = { point ->
                                        cellFromOffset(point, size.width.toFloat(), 13)?.let { (row, col) -> paint(row, col) }
                                    },
                                ) { change, _ ->
                                    change.consume()
                                    cellFromOffset(change.position, size.width.toFloat(), 13)?.let { (row, col) -> paint(row, col) }
                                }
                            },
                    )
                }
            }
        }
        item {
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    frames.indices.forEach { index ->
                        NothingFilterChip(stringResource(StringsR.string.studio_frame_short, index + 1), frameIndex == index, {
                            playing = false
                            frameIndex = index
                        })
                    }
                    NothingCompactPillButton(
                        text = stringResource(if (playing) StringsR.string.studio_stop else StringsR.string.studio_play),
                        onClick = { playing = !playing },
                        active = true,
                        icon = ImageVector.vectorResource(if (playing) R.drawable.showcase_stop else R.drawable.showcase_play),
                    )
                }
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    STUDIO_GLYPH_PRESETS.keys.forEach { name ->
                        val presetLabel =
                            stringResource(
                                when (name) {
                                    "Sleep" -> StringsR.string.studio_preset_sleep
                                    "Battery" -> StringsR.string.studio_preset_battery
                                    "Check" -> StringsR.string.studio_preset_check
                                    "Pulse" -> StringsR.string.studio_preset_pulse
                                    "Bolt" -> StringsR.string.studio_preset_bolt
                                    else -> StringsR.string.studio_preset_sleep
                                },
                            )
                        NothingFilterChip(presetLabel, preset == name, {
                            playing = false
                            preset = name
                            replaceFrame(studioGlyphFrame(name))
                        })
                    }
                }
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    NothingFilterChip(stringResource(StringsR.string.studio_paint), !erase, { erase = false })
                    NothingFilterChip(stringResource(StringsR.string.studio_erase), erase, { erase = true })
                    NothingFilterChip(stringResource(StringsR.string.studio_mirror_x), mirror, { mirror = !mirror })
                    NothingFilterChip(stringResource(StringsR.string.studio_invert), false, {
                        playing = false
                        preset = ""
                        replaceFrame(IntArray(169) { i ->
                            if (studioGlyphPixel(i / 13, i % 13) && frames[frameIndex][i] == 0) 4095 else 0
                        })
                    })
                    NothingFilterChip(stringResource(StringsR.string.studio_clear), false, {
                        playing = false
                        preset = ""
                        replaceFrame(IntArray(169))
                    })
                }
            }
        }
        item {
            val isNothing = hardware.isMatrix || hardware.isLightStripe
            val owned = matrixOwned || GlyphToyState.interactiveActive
            val litLeds = frames[frameIndex].count { it > 0 }
            val ownerTone =
                when {
                    !isNothing -> NothingPodTone.DEFAULT
                    owned -> NothingPodTone.GREEN
                    else -> NothingPodTone.AMBER
                }
            val ownerColor =
                when (ownerTone) {
                    NothingPodTone.GREEN -> NothingColors.success
                    NothingPodTone.AMBER -> NothingColors.warning
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
            val ownerSubtitle =
                stringResource(
                    when {
                        !isNothing -> StringsR.string.studio_not_nothing
                        owned -> StringsR.string.studio_nm_active
                        else -> StringsR.string.studio_other_toy_tap
                    },
                )
            NothingCardCompact {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (!isNothing) onMessage(context.getString(StringsR.string.studio_glyph_needs_nothing))
                                else if (!toysBridge.openToysManager()) onMessage(context.getString(StringsR.string.studio_toys_unavailable))
                            }
                            .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    NothingIconCircle(size = 32f, tone = ownerTone) {
                        Icon(
                            imageVector = ImageVector.vectorResource(R.drawable.showcase_glyph),
                            contentDescription = null,
                            tint = ownerColor,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(stringResource(StringsR.string.studio_matrix_owner), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                        Text(ownerSubtitle, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp), color = ownerColor)
                    }
                    Text(
                        text = stringResource(StringsR.string.studio_led_count, litLeds),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = NothingFonts.mono(),
                    )
                }
                NothingDivider()
                NothingListRow(
                    title = stringResource(StringsR.string.studio_open_editor),
                    subtitle = stringResource(StringsR.string.studio_open_editor_sub),
                    onClick = { onGlyphEditor(GlyphFrameCodec.encode(frames, 13, List(frames.size) { 420 })) },
                )
                NothingDivider()
                NothingListRow(title = stringResource(StringsR.string.studio_all_glyph_tools), onClick = onGlyphPreview)
            }
        }

        // Visual Light-Stripe Zone Editor — light-stripe hardware only.
        if (hardware.isLightStripe) {
        item {
            NothingCard {
                Text(
                    text = stringResource(StringsR.string.studio_stripe_editor_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontFamily = SpaceGrotesk,
                )
                Text(
                    text = stringResource(StringsR.string.studio_stripe_editor_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp, bottom = NothingSpacing.sm),
                )

                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(NothingSpacing.xs),
                ) {
                    STRIPE_MODELS.forEach { option ->
                        NothingFilterChip(
                            text = option.label,
                            selected = selectedModelId == option.id,
                            onClick = {
                                selectedModelId = option.id
                                activeZones = setOf("A")
                            },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(NothingSpacing.md))
                val zoneKeys = deviceChannels?.zones?.keys?.toList().orEmpty()
                LightStripeChassisCanvas(
                    zones = zoneKeys,
                    activeZones = activeZones,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(176.dp),
                )

                Spacer(modifier = Modifier.height(NothingSpacing.md))
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(NothingSpacing.xs),
                ) {
                    zoneKeys.forEach { zone ->
                        val active = zone in activeZones
                        NothingFilterChip(
                            text = stringResource(StringsR.string.studio_zone_label, zone),
                            selected = active,
                            onClick = {
                                activeZones = if (active) activeZones - zone else activeZones + zone
                                if (hardware.isLightStripe) {
                                    scope.launch {
                                        val ok = provider.ensureConnected()
                                        if (!ok) {
                                            onMessage(context.getString(StringsR.string.studio_glyph_service_unavailable))
                                        } else if (zone in activeZones) {
                                            val result = provider.toggleZone(zone)
                                            if (result is GlyphResult.Failure) onMessage(result.reason)
                                        } else {
                                            provider.turnOff()
                                        }
                                    }
                                }
                            },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                ) {
                    NothingCompactPillButton(
                        text = stringResource(StringsR.string.studio_test_selected),
                        active = hardware.isLightStripe,
                        onClick = {
                            if (!hardware.isLightStripe) {
                                onMessage(
                                    context.getString(
                                        StringsR.string.studio_sim_updated,
                                        activeZones.joinToString().ifEmpty { context.getString(StringsR.string.studio_sim_none) },
                                    ),
                                )
                            } else {
                                val channels =
                                    activeZones.flatMap { z -> deviceChannels?.zones?.get(z).orEmpty() }
                                scope.launch {
                                    if (!provider.ensureConnected()) {
                                        onMessage(context.getString(StringsR.string.studio_glyph_service_unavailable))
                                    } else if (channels.isEmpty()) {
                                        provider.turnOff()
                                    } else {
                                        provider.animate(channels, periodMs = 1500, cycles = 2, intervalMs = 10)
                                    }
                                }
                            }
                        },
                    )
                    NothingGhostButton(
                        text = stringResource(StringsR.string.studio_all_off),
                        onClick = {
                            activeZones = emptySet()
                            if (hardware.isLightStripe) provider.turnOff()
                        },
                    )
                }
            }
        }
        }
    }
}

private val STUDIO_GLYPH_PRESETS =
    mapOf(
        "Sleep" to intArrayOf(32, 44, 56, 69, 82, 95, 109, 123, 137, 138, 126, 114, 112, 98, 84, 71, 58),
        "Battery" to intArrayOf(56, 57, 58, 59, 60, 69, 73, 82, 86, 95, 99, 108, 109, 110, 111, 112, 96, 97, 98, 83, 84, 85, 31, 32, 33),
        "Check" to intArrayOf(80, 94, 108, 122, 110, 98, 86, 74, 62),
        "Pulse" to intArrayOf(79, 80, 81, 56, 109, 32, 137, 73, 87, 88, 89),
        "Bolt" to intArrayOf(33, 45, 57, 69, 70, 71, 72, 73, 85, 97, 109, 121, 122),
    )

internal fun studioGlyphPixel(row: Int, col: Int): Boolean {
    val x = col - 6
    val y = row - 6
    return x * x + y * y <= 38
}

private fun studioGlyphFrame(name: String): IntArray =
    IntArray(169).also { pixels -> STUDIO_GLYPH_PRESETS.getValue(name).forEach { pixels[it] = 4095 } }

@Composable
private fun LightStripeChassisCanvas(
    zones: List<String>,
    activeZones: Set<String>,
    modifier: Modifier = Modifier,
) {
    val bodyColor = MaterialTheme.colorScheme.background
    val outlineColor = MaterialTheme.colorScheme.outline
    val litColor = MaterialTheme.colorScheme.onSurface
    val dimColor = MaterialTheme.colorScheme.outlineVariant
    val accentColor = NothingColors.accent

    Canvas(modifier = modifier) {
        val phoneW = size.height * 0.50f
        val phoneH = size.height - 8.dp.toPx()
        val left = (size.width - phoneW) / 2f
        val top = 4.dp.toPx()
        drawRoundRect(
            color = bodyColor,
            topLeft = Offset(left, top),
            size = Size(phoneW, phoneH),
            cornerRadius = CornerRadius(18.dp.toPx()),
        )
        drawRoundRect(
            color = outlineColor,
            topLeft = Offset(left, top),
            size = Size(phoneW, phoneH),
            cornerRadius = CornerRadius(18.dp.toPx()),
            style = Stroke(width = 1.5.dp.toPx()),
        )

        val strokeW = 5.dp.toPx()
        fun colorFor(z: String) =
            when {
                z !in activeZones -> dimColor
                z == "A" -> accentColor
                else -> litColor
            }

        if ("A" in zones) {
            drawRoundRect(
                color = colorFor("A"),
                topLeft = Offset(left + phoneW * 0.16f, top + phoneH * 0.10f),
                size = Size(phoneW * 0.28f, phoneH * 0.20f),
                cornerRadius = CornerRadius(12.dp.toPx()),
                style = Stroke(width = strokeW),
            )
        }
        if ("B" in zones) {
            drawLine(
                color = colorFor("B"),
                start = Offset(left + phoneW * 0.72f, top + phoneH * 0.11f),
                end = Offset(left + phoneW * 0.56f, top + phoneH * 0.27f),
                strokeWidth = strokeW,
            )
        }
        if ("C" in zones) {
            drawArc(
                color = colorFor("C"),
                startAngle = -140f,
                sweepAngle = 290f,
                useCenter = false,
                topLeft = Offset(left + phoneW * 0.22f, top + phoneH * 0.34f),
                size = Size(phoneW * 0.56f, phoneW * 0.56f),
                style = Stroke(width = strokeW),
            )
        }
        if ("D" in zones) {
            drawLine(
                color = colorFor("D"),
                start = Offset(left + phoneW * 0.50f, top + phoneH * 0.72f),
                end = Offset(left + phoneW * 0.50f, top + phoneH * 0.87f),
                strokeWidth = strokeW,
            )
        }
        if ("E" in zones) {
            drawCircle(
                color = colorFor("E"),
                radius = 4.dp.toPx(),
                center = Offset(left + phoneW * 0.50f, top + phoneH * 0.92f),
            )
        }
    }
}

private enum class StudioTemplateFilter(val labelRes: Int) {
    ALL(StringsR.string.action_all),
    BUILT_IN(StringsR.string.studio_filter_built_in),
    READY(StringsR.string.studio_filter_zero_setup),
    GLYPH(StringsR.string.studio_tab_glyph),
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun StudioTemplatesTab(
    installedIds: Set<String>,
    onInstall: (StarterMode) -> Unit,
    onOpenCatalog: () -> Unit,
    onOpenCommunity: () -> Unit,
) {
    val context = LocalContext.current
    val starters = remember(context) { starterModes(TimeZone.getDefault().id, context) }
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(StudioTemplateFilter.ALL) }
    var inspectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var caps by remember { mutableStateOf(CapabilitiesCache.peek() ?: DeviceCapabilities()) }
    LaunchedEffect(context) { caps = CapabilitiesCache.refresh(context) }
    val reports = remember(caps, starters, context) {
        val resolver = CapabilityResolver(caps, context)
        starters.map { it.automation }.associate { automation ->
            automation.id.value to resolver.resolve(
                automation.id.value,
                CapabilityRequirements.derive(automation.trigger, automation.actions, automation.conditions, endTrigger = automation.endTrigger),
            )
        }
    }
    val readyIds = starters.filter { !it.needsWifiName() && reports[it.automation.id.value]?.canRun == true }
        .map { it.automation.id.value }.toSet()
    val visible = starters.filter { starter ->
        val automation = starter.automation
        val term = query.trim()
        val matches = automation.name.contains(term, ignoreCase = true) || starter.subtitle.contains(term, ignoreCase = true)
        matches && when (filter) {
            StudioTemplateFilter.ALL, StudioTemplateFilter.BUILT_IN -> true
            StudioTemplateFilter.READY -> automation.id.value in readyIds
            StudioTemplateFilter.GLYPH -> automation.actions.any { it.isGlyphAction }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { NothingSearchPill(query, { query = it }, stringResource(StringsR.string.studio_search_templates)) }
        item {
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                StudioTemplateFilter.entries.forEach { option ->
                    if (option == StudioTemplateFilter.READY) NothingFilterChip(stringResource(StringsR.string.studio_community), false, onOpenCommunity)
                    NothingFilterChip(stringResource(option.labelRes), option == filter, { filter = option })
                }
            }
        }
        if (visible.isEmpty()) {
            item {
                NothingCard(dotGrid = true) {
                    Text(stringResource(StringsR.string.studio_no_templates_match), style = MaterialTheme.typography.titleSmall)
                    NothingCompactPillButton(stringResource(StringsR.string.studio_clear_filters), {
                        query = ""
                        filter = StudioTemplateFilter.ALL
                    })
                }
            }
        }
        items(visible, key = { it.automation.id.value }) { starter ->
            val automation = starter.automation
            val installed = automation.id.value in installedIds
            val ready = automation.id.value in readyIds
            NothingCardCompact {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NothingIconCircle(size = 32f) {
                        Icon(iconForName(automation.icon), contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        androidx.compose.foundation.layout.FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(automation.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            NothingMicroTag(stringResource(StringsR.string.studio_filter_built_in))
                        }
                        Text(starter.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    NothingCompactPillButton(
                        stringResource(if (installed) StringsR.string.studio_added else StringsR.string.studio_inspect),
                        { inspectedId = automation.id.value },
                        active = !installed,
                    )
                }
                Spacer(Modifier.height(10.dp))
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    automation.actions.take(3).forEach { action -> NothingMicroTag(localizedActionDescription(context, action).substringBefore(':')) }
                    NothingMicroTag(
                        stringResource(
                            when {
                                ready -> StringsR.string.studio_filter_zero_setup
                                starter.needsWifiName() -> StringsR.string.studio_needs_ssid
                                else -> StringsR.string.studio_needs_access
                            },
                        ),
                        tone = if (ready) NothingBadgeTone.GREEN else NothingBadgeTone.AMBER,
                    )
                }
            }
        }
        item { NothingCompactPillButton(stringResource(StringsR.string.studio_browse_full_catalog), onOpenCatalog) }
    }

    starters.firstOrNull { it.automation.id.value == inspectedId }?.let { starter ->
        val automation = starter.automation
        val installed = automation.id.value in installedIds
        val missing = reports[automation.id.value]?.missingReasons.orEmpty().values.distinct()
        val dismiss = { inspectedId = null }
        ModalBottomSheet(
            onDismissRequest = dismiss,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            shape = NothingShapes.dialog,
            containerColor = MaterialTheme.colorScheme.surface,
            scrimColor = NothingColors.sheetScrim,
            dragHandle = { NothingDragHandle() },
        ) {
            Column(
                Modifier.fillMaxWidth().navigationBarsPadding().verticalScroll(rememberScrollState())
                    .padding(start = 18.dp, end = 18.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(automation.name, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp))
                    NothingCircleIconButton(Icons.Outlined.Close, stringResource(StringsR.string.action_close), dismiss, subtle = true, sizeDp = 30f)
                }
                Text(starter.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Column(
                    Modifier.fillMaxWidth().clip(NothingShapes.cardCompact)
                        .background(MaterialTheme.colorScheme.surfaceVariant).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    NothingEyebrow(stringResource(StringsR.string.studio_preflight))
                    TemplatePreflightRow(
                        stringResource(StringsR.string.settings_permissions),
                        stringResource(if (missing.isEmpty()) StringsR.string.studio_all_ready else StringsR.string.studio_needs_access),
                        missing.isEmpty(),
                    )
                    val needsWifi = starter.needsWifiName()
                    TemplatePreflightRow(
                        stringResource(StringsR.string.studio_setup_fields),
                        stringResource(if (needsWifi) StringsR.string.studio_ssid_required else StringsR.string.studio_none),
                        !needsWifi,
                    )
                    missing.forEach {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                val destination = stringResource(if (automation.type == AutomationType.MODE) StringsR.string.screen_modes else StringsR.string.screen_routines)
                NothingPillButton(
                    if (installed) stringResource(StringsR.string.studio_added) else stringResource(StringsR.string.studio_install_to, destination),
                    {
                        dismiss()
                        onInstall(starter)
                    },
                    Modifier.fillMaxWidth(),
                    enabled = !installed,
                )
            }
        }
    }
}

private fun StarterMode.needsWifiName(): Boolean =
    (automation.trigger as? Trigger.WifiConnected)?.let { it.ssid.isNullOrBlank() } == true && !automation.enabled

@Composable
private fun TemplatePreflightRow(label: String, status: String, ready: Boolean) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
        NothingMicroTag(status, tone = if (ready) NothingBadgeTone.GREEN else NothingBadgeTone.AMBER)
    }
}
