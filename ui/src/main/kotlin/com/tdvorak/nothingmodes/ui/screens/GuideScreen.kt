package com.tdvorak.nothingmodes.ui.screens

import android.content.Context
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tdvorak.nothingmodes.engine.runtime.AutomationStore
import com.tdvorak.nothingmodes.strings.R as StringsR
import com.tdvorak.nothingmodes.ui.R
import com.tdvorak.nothingmodes.ui.theme.NothingCard
import com.tdvorak.nothingmodes.ui.theme.NothingCardCompact
import com.tdvorak.nothingmodes.ui.theme.NothingColors
import com.tdvorak.nothingmodes.ui.theme.NothingCompactPillButton
import com.tdvorak.nothingmodes.ui.theme.NothingDivider
import com.tdvorak.nothingmodes.ui.theme.NothingFilterChip
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingIconCircle
import com.tdvorak.nothingmodes.ui.theme.NothingListRow
import com.tdvorak.nothingmodes.ui.theme.NothingPodTone
import com.tdvorak.nothingmodes.ui.theme.NothingRedDot
import com.tdvorak.nothingmodes.ui.theme.NothingShapes
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing
import com.tdvorak.nothingmodes.ui.theme.NothingTag
import com.tdvorak.nothingmodes.ui.theme.NothingTopBar
import com.tdvorak.nothingmodes.ui.util.defaultTimeZone
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class GuideViewModel
    @Inject
    constructor(
        @ApplicationContext context: Context,
        private val store: AutomationStore,
    ) : ViewModel() {
        val starters: List<StarterMode> = starterModes(defaultTimeZone(), context)

        private val _installed = MutableStateFlow<Set<String>>(emptySet())
        val installed: StateFlow<Set<String>> = _installed.asStateFlow()

        init {
            viewModelScope.launch {
                _installed.value =
                    starters
                        .filter { store.get(it.automation.id) != null }
                        .map { it.automation.id.value }
                        .toSet()
            }
        }

        /** Deterministic ids - installing twice overwrites, never duplicates. */
        fun install(starterId: String) {
            val starter = starters.firstOrNull { it.automation.id.value == starterId } ?: return
            viewModelScope.launch {
                store.save(starter.automation)
                _installed.value = _installed.value + starterId
            }
        }
    }

private const val SEC_HOW = "how"
private const val SEC_TEST = "test"
private const val SEC_TYPES = "types"
private const val SEC_NOTIFS = "notifs"
private const val SEC_QS = "qs"
private const val SEC_WORKS = "works"
private const val SEC_FIRST = "first"
private const val SEC_STARTERS = "starters"
private const val SEC_WHERE = "where"

private val ALL_SECTIONS =
    setOf(SEC_HOW, SEC_TEST, SEC_TYPES, SEC_NOTIFS, SEC_QS, SEC_WORKS, SEC_FIRST, SEC_STARTERS, SEC_WHERE)

private const val TOTAL_STEPS = 20

private data class GuideFilterOption(
    val labelRes: Int,
    val sections: Set<String>?,
)

/**
 * Interactive "how to use" guide opened from Settings and onboarding.
 * Sections, info rows and steps can be opened or checked in place; the
 * filter chips narrow the guide and Refresh restores its default state.
 */
@Composable
fun GuideScreen(
    onBack: () -> Unit,
    onOpenTemplates: () -> Unit = {},
    onOpenActivity: () -> Unit = {},
    onOpenSetup: () -> Unit = {},
    onOpenQuickSettings: () -> Unit = {},
    viewModel: GuideViewModel = hiltViewModel(),
) {
    val installed by viewModel.installed.collectAsState()
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    var selectedFilter by remember { mutableStateOf<Int?>(null) }
    var expandedSections by remember { mutableStateOf(ALL_SECTIONS) }
    var expandedDetails by remember { mutableStateOf(setOf<String>()) }
    var checkedSteps by remember { mutableStateOf(setOf<String>()) }

    val filters =
        listOf(
            GuideFilterOption(StringsR.string.guide_filter_all, null),
            GuideFilterOption(StringsR.string.guide_filter_basics, setOf(SEC_HOW)),
            GuideFilterOption(StringsR.string.guide_filter_flow, setOf(SEC_TEST)),
            GuideFilterOption(StringsR.string.guide_filter_types, setOf(SEC_TYPES)),
            GuideFilterOption(StringsR.string.guide_filter_notifs, setOf(SEC_NOTIFS)),
            GuideFilterOption(StringsR.string.guide_filter_qs, setOf(SEC_QS)),
            GuideFilterOption(StringsR.string.guide_filter_support, setOf(SEC_WORKS)),
            GuideFilterOption(StringsR.string.guide_filter_first, setOf(SEC_FIRST, SEC_STARTERS)),
            GuideFilterOption(StringsR.string.guide_filter_where, setOf(SEC_WHERE)),
        )
    val selectedSections = filters.firstOrNull { it.labelRes == selectedFilter }?.sections

    fun visible(section: String): Boolean = selectedSections == null || section in selectedSections

    fun toggleSection(section: String) {
        expandedSections = if (section in expandedSections) expandedSections - section else expandedSections + section
    }

    fun toggleDetail(key: String) {
        expandedDetails = if (key in expandedDetails) expandedDetails - key else expandedDetails + key
    }

    fun toggleStep(key: String) {
        checkedSteps = if (key in checkedSteps) checkedSteps - key else checkedSteps + key
    }

    fun refreshGuide() {
        selectedFilter = null
        expandedSections = ALL_SECTIONS
        expandedDetails = emptySet()
        checkedSteps = emptySet()
        scope.launch { scrollState.animateScrollTo(0) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            NothingTopBar(
                title = stringResource(StringsR.string.settings_how_to_use),
                onBack = onBack,
                showLeadingDot = true,
            )
        },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(scrollState)
                    .padding(horizontal = NothingSpacing.md),
        ) {
            Spacer(modifier = Modifier.height(NothingSpacing.md))

            NothingCard(dotGrid = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        NothingRedDot(size = 6f)
                        Spacer(Modifier.width(NothingSpacing.xs))
                        Text(
                            text = stringResource(StringsR.string.app_name).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = NothingFonts.mono(),
                            letterSpacing = 0.8.sp,
                        )
                    }
                    NothingCompactPillButton(
                        text = stringResource(StringsR.string.guide_refresh),
                        onClick = ::refreshGuide,
                        icon = ImageVector.vectorResource(R.drawable.showcase_undo),
                    )
                }
                Spacer(Modifier.height(NothingSpacing.sm))
                val guideTitle = stringResource(StringsR.string.guide_title)
                val latinTitle = guideTitle.all { it.code <= 0x024F }
                if (latinTitle) {
                    Text(
                        text = guideTitle,
                        style =
                            MaterialTheme.typography.displaySmall.copy(
                                fontSize = if (guideTitle.length > 9) 21.sp else 26.sp,
                                lineHeight = if (guideTitle.length > 9) 24.sp else 27.sp,
                            ),
                        color = MaterialTheme.colorScheme.primary,
                        fontFamily = NothingFonts.doto(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    Text(
                        text = guideTitle,
                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 24.sp, lineHeight = 29.sp),
                        color = MaterialTheme.colorScheme.primary,
                        fontFamily = FontFamily.Default,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.height(NothingSpacing.sm))
                Text(
                    text = stringResource(StringsR.string.guide_hero_sub),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(NothingSpacing.lg))
                Text(
                    text = stringResource(StringsR.string.guide_progress, checkedSteps.size, TOTAL_STEPS),
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = NothingFonts.mono(), fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                val progress by animateFloatAsState(
                    targetValue = checkedSteps.size.toFloat() / TOTAL_STEPS,
                    label = "guide-progress",
                )
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(NothingShapes.pill)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth(progress)
                                .fillMaxHeight()
                                .background(NothingColors.accent),
                    )
                }
            }

            Spacer(modifier = Modifier.height(NothingSpacing.md))

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
            ) {
                items(filters, key = { it.labelRes }) { option ->
                    val active =
                        if (option.sections == null) {
                            selectedFilter == null
                        } else {
                            selectedFilter == option.labelRes
                        }
                    NothingFilterChip(
                        text = stringResource(option.labelRes),
                        selected = active,
                        onClick = {
                            selectedFilter = if (option.sections == null) null else option.labelRes
                            option.sections?.let { expandedSections = expandedSections + it }
                        },
                        onCard = true,
                    )
                }
            }

            Spacer(modifier = Modifier.height(NothingSpacing.sm))

            Column(verticalArrangement = Arrangement.spacedBy(NothingSpacing.sm + 2.dp)) {
                if (visible(SEC_HOW)) {
                    GuideSectionCard(
                        title = stringResource(StringsR.string.guide_sec_how),
                        iconRes = R.drawable.showcase_layers,
                        expanded = SEC_HOW in expandedSections,
                        onToggle = { toggleSection(SEC_HOW) },
                    ) {
                        GuideInfoRow(
                            iconRes = R.drawable.showcase_bolt,
                            label = stringResource(StringsR.string.guide_row_trigger),
                            description = stringResource(StringsR.string.guide_row_trigger_desc),
                            expanded = "how-trigger" in expandedDetails,
                            onToggle = { toggleDetail("how-trigger") },
                        )
                        NothingDivider()
                        GuideInfoRow(
                            iconRes = R.drawable.showcase_filter,
                            label = stringResource(StringsR.string.guide_row_cond),
                            description = stringResource(StringsR.string.guide_row_cond_desc),
                            expanded = "how-cond" in expandedDetails,
                            onToggle = { toggleDetail("how-cond") },
                        )
                        NothingDivider()
                        GuideInfoRow(
                            iconRes = R.drawable.showcase_spark,
                            label = stringResource(StringsR.string.guide_row_action),
                            description = stringResource(StringsR.string.guide_row_action_desc),
                            expanded = "how-action" in expandedDetails,
                            onToggle = { toggleDetail("how-action") },
                        )
                        NothingDivider()
                        GuideInfoRow(
                            iconRes = R.drawable.showcase_undo,
                            label = stringResource(StringsR.string.guide_row_on_end),
                            description = stringResource(StringsR.string.guide_row_on_end_desc),
                            expanded = "how-end" in expandedDetails,
                            onToggle = { toggleDetail("how-end") },
                        )
                    }
                }

                if (visible(SEC_TEST)) {
                    GuideSectionCard(
                        title = stringResource(StringsR.string.guide_sec_test),
                        iconRes = R.drawable.showcase_flow,
                        expanded = SEC_TEST in expandedSections,
                        onToggle = { toggleSection(SEC_TEST) },
                    ) {
                        GuideStepRow(
                            step = 1,
                            text = stringResource(StringsR.string.guide_test_1),
                            checked = "test-1" in checkedSteps,
                            onToggle = { toggleStep("test-1") },
                        )
                        GuideStepRow(
                            step = 2,
                            text = stringResource(StringsR.string.guide_test_2),
                            checked = "test-2" in checkedSteps,
                            onToggle = { toggleStep("test-2") },
                        )
                        GuideStepRow(
                            step = 3,
                            text = stringResource(StringsR.string.guide_test_3),
                            checked = "test-3" in checkedSteps,
                            onToggle = { toggleStep("test-3") },
                        )
                        GuideStepRow(
                            step = 4,
                            text = stringResource(StringsR.string.guide_test_4),
                            checked = "test-4" in checkedSteps,
                            onToggle = { toggleStep("test-4") },
                        )
                        GuideStepRow(
                            step = 5,
                            text = stringResource(StringsR.string.guide_test_5),
                            checked = "test-5" in checkedSteps,
                            onToggle = { toggleStep("test-5") },
                        )
                    }
                }

                if (visible(SEC_TYPES)) {
                    GuideSectionCard(
                        title = stringResource(StringsR.string.guide_sec_types),
                        iconRes = R.drawable.showcase_deck,
                        expanded = SEC_TYPES in expandedSections,
                        onToggle = { toggleSection(SEC_TYPES) },
                    ) {
                        GuideStepRow(
                            step = 1,
                            text = stringResource(StringsR.string.guide_types_1),
                            checked = "types-1" in checkedSteps,
                            onToggle = { toggleStep("types-1") },
                        )
                        GuideStepRow(
                            step = 2,
                            text = stringResource(StringsR.string.guide_types_2),
                            checked = "types-2" in checkedSteps,
                            onToggle = { toggleStep("types-2") },
                        )
                        GuideStepRow(
                            step = 3,
                            text = stringResource(StringsR.string.guide_types_3),
                            checked = "types-3" in checkedSteps,
                            onToggle = { toggleStep("types-3") },
                        )
                        GuideStepRow(
                            step = 4,
                            text = stringResource(StringsR.string.guide_types_4),
                            checked = "types-4" in checkedSteps,
                            onToggle = { toggleStep("types-4") },
                        )
                    }
                }

                if (visible(SEC_NOTIFS)) {
                    GuideSectionCard(
                        title = stringResource(StringsR.string.guide_sec_notifs),
                        iconRes = R.drawable.showcase_bell,
                        expanded = SEC_NOTIFS in expandedSections,
                        onToggle = { toggleSection(SEC_NOTIFS) },
                    ) {
                        GuideStepRow(
                            step = 1,
                            text = stringResource(StringsR.string.guide_notifs_1),
                            checked = "notifs-1" in checkedSteps,
                            onToggle = { toggleStep("notifs-1") },
                        )
                        GuideStepRow(
                            step = 2,
                            text = stringResource(StringsR.string.guide_notifs_2),
                            checked = "notifs-2" in checkedSteps,
                            onToggle = { toggleStep("notifs-2") },
                        )
                        GuideStepRow(
                            step = 3,
                            text = stringResource(StringsR.string.guide_notifs_3),
                            checked = "notifs-3" in checkedSteps,
                            onToggle = { toggleStep("notifs-3") },
                        )
                    }
                }

                if (visible(SEC_QS)) {
                    GuideSectionCard(
                        title = stringResource(StringsR.string.guide_sec_qs),
                        iconRes = R.drawable.showcase_sliders,
                        expanded = SEC_QS in expandedSections,
                        onToggle = { toggleSection(SEC_QS) },
                    ) {
                        GuideStepRow(
                            step = 1,
                            text = stringResource(StringsR.string.guide_qs_1),
                            checked = "qs-1" in checkedSteps,
                            onToggle = { toggleStep("qs-1") },
                        )
                        GuideStepRow(
                            step = 2,
                            text = stringResource(StringsR.string.guide_qs_2),
                            checked = "qs-2" in checkedSteps,
                            onToggle = { toggleStep("qs-2") },
                        )
                        GuideStepRow(
                            step = 3,
                            text = stringResource(StringsR.string.guide_qs_3),
                            checked = "qs-3" in checkedSteps,
                            onToggle = { toggleStep("qs-3") },
                        )
                        GuideStepRow(
                            step = 4,
                            text = stringResource(StringsR.string.guide_qs_4),
                            checked = "qs-4" in checkedSteps,
                            onToggle = { toggleStep("qs-4") },
                        )
                    }
                }

                if (visible(SEC_WORKS)) {
                    GuideSectionCard(
                        title = stringResource(StringsR.string.guide_sec_works),
                        iconRes = R.drawable.showcase_shield,
                        expanded = SEC_WORKS in expandedSections,
                        onToggle = { toggleSection(SEC_WORKS) },
                    ) {
                        GuideInfoRow(
                            iconRes = R.drawable.showcase_spark,
                            label = stringResource(StringsR.string.guide_works_1_title),
                            description = stringResource(StringsR.string.guide_works_1_sub),
                            expanded = "works-1" in expandedDetails,
                            onToggle = { toggleDetail("works-1") },
                        )
                        NothingDivider()
                        GuideInfoRow(
                            iconRes = R.drawable.showcase_shield,
                            label = stringResource(StringsR.string.guide_works_2_title),
                            description = stringResource(StringsR.string.guide_works_2_sub),
                            expanded = "works-2" in expandedDetails,
                            onToggle = { toggleDetail("works-2") },
                            actionLabel = stringResource(StringsR.string.settings_setup_guide),
                            onAction = onOpenSetup,
                        )
                        NothingDivider()
                        GuideInfoRow(
                            iconRes = R.drawable.showcase_code,
                            label = stringResource(StringsR.string.guide_works_3_title),
                            description = stringResource(StringsR.string.guide_works_3_sub),
                            expanded = "works-3" in expandedDetails,
                            onToggle = { toggleDetail("works-3") },
                            actionLabel = stringResource(StringsR.string.settings_setup_guide),
                            onAction = onOpenSetup,
                        )
                        NothingDivider()
                        GuideInfoRow(
                            iconRes = R.drawable.showcase_glyph,
                            label = stringResource(StringsR.string.guide_works_4_title),
                            description = stringResource(StringsR.string.guide_works_4_sub),
                            expanded = "works-4" in expandedDetails,
                            onToggle = { toggleDetail("works-4") },
                        )
                    }
                }

                if (visible(SEC_FIRST)) {
                    GuideSectionCard(
                        title = stringResource(StringsR.string.guide_sec_first),
                        iconRes = R.drawable.showcase_play,
                        expanded = SEC_FIRST in expandedSections,
                        onToggle = { toggleSection(SEC_FIRST) },
                    ) {
                        GuideStepRow(
                            step = 1,
                            text = stringResource(StringsR.string.guide_first_1),
                            checked = "first-1" in checkedSteps,
                            onToggle = { toggleStep("first-1") },
                        )
                        GuideStepRow(
                            step = 2,
                            text = stringResource(StringsR.string.guide_first_2),
                            checked = "first-2" in checkedSteps,
                            onToggle = { toggleStep("first-2") },
                        )
                        GuideStepRow(
                            step = 3,
                            text = stringResource(StringsR.string.guide_first_3),
                            checked = "first-3" in checkedSteps,
                            onToggle = { toggleStep("first-3") },
                        )
                        GuideStepRow(
                            step = 4,
                            text = stringResource(StringsR.string.guide_first_4),
                            checked = "first-4" in checkedSteps,
                            onToggle = { toggleStep("first-4") },
                        )
                    }
                }

                if (visible(SEC_STARTERS)) {
                    GuideSectionCard(
                        title = stringResource(StringsR.string.guide_sec_starters),
                        iconRes = R.drawable.showcase_spark,
                        expanded = SEC_STARTERS in expandedSections,
                        onToggle = { toggleSection(SEC_STARTERS) },
                    ) {
                        viewModel.starters.forEachIndexed { index, starter ->
                            val isInstalled = starter.automation.id.value in installed
                            val installAction = if (isInstalled) null else ({ viewModel.install(starter.automation.id.value) })
                            if (index > 0) NothingDivider()
                            NothingListRow(
                                title = starter.automation.name,
                                subtitle = starter.subtitle,
                                onClick = installAction,
                                leading = {
                                    NothingIconCircle(size = 32f) {
                                        Icon(
                                            imageVector = ImageVector.vectorResource(R.drawable.showcase_play),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                },
                                trailing = {
                                    NothingTag(
                                        text = stringResource(if (isInstalled) StringsR.string.guide_installed else StringsR.string.guide_install),
                                        active = isInstalled,
                                        onClick = installAction,
                                    )
                                },
                            )
                        }
                    }
                }

                if (visible(SEC_WHERE)) {
                    GuideSectionCard(
                        title = stringResource(StringsR.string.guide_sec_where),
                        iconRes = R.drawable.showcase_grid,
                        expanded = SEC_WHERE in expandedSections,
                        onToggle = { toggleSection(SEC_WHERE) },
                    ) {
                        GuideLinkRow(
                            title = stringResource(StringsR.string.screen_templates),
                            subtitle = stringResource(StringsR.string.guide_where_templates_sub),
                            iconRes = R.drawable.showcase_grid,
                            onClick = onOpenTemplates,
                        )
                        NothingDivider()
                        GuideLinkRow(
                            title = stringResource(StringsR.string.guide_where_activity_title),
                            subtitle = stringResource(StringsR.string.guide_where_activity_sub),
                            iconRes = R.drawable.showcase_activity,
                            onClick = onOpenActivity,
                        )
                        NothingDivider()
                        GuideLinkRow(
                            title = stringResource(StringsR.string.guide_where_setup_title),
                            subtitle = stringResource(StringsR.string.guide_where_setup_sub),
                            iconRes = R.drawable.showcase_shield,
                            onClick = onOpenSetup,
                        )
                        NothingDivider()
                        GuideLinkRow(
                            title = stringResource(StringsR.string.guide_where_qs_title),
                            subtitle = stringResource(StringsR.string.guide_where_qs_sub),
                            iconRes = R.drawable.showcase_sliders,
                            onClick = onOpenQuickSettings,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(NothingSpacing.xxxl))
        }
    }
}

@Composable
private fun GuideSectionCard(
    title: String,
    iconRes: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit,
) {
    val angle by animateFloatAsState(targetValue = if (expanded) 180f else 0f, label = "guide-section-chevron")
    NothingCardCompact(modifier = Modifier.animateContentSize()) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(NothingShapes.pill)
                    .clickable(onClick = onToggle)
                    .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            NothingIconCircle(size = 36f, accent = expanded) {
                Icon(
                    imageVector = ImageVector.vectorResource(iconRes),
                    contentDescription = null,
                    tint = if (expanded) NothingColors.accent else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = ImageVector.vectorResource(R.drawable.showcase_chev_down),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp).rotate(angle),
            )
        }
        if (expanded) {
            Spacer(Modifier.height(NothingSpacing.sm))
            NothingDivider()
            Spacer(Modifier.height(4.dp))
            content()
        }
    }
}

@Composable
private fun GuideInfoRow(
    iconRes: Int,
    label: String,
    description: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val angle by animateFloatAsState(targetValue = if (expanded) 180f else 0f, label = "guide-info-chevron")
    Column(modifier = Modifier.fillMaxWidth().animateContentSize()) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(NothingShapes.pill)
                    .clickable(onClick = onToggle)
                    .padding(vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NothingIconCircle(size = 36f, accent = expanded) {
                Icon(
                    imageVector = ImageVector.vectorResource(iconRes),
                    contentDescription = null,
                    tint = if (expanded) NothingColors.accent else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(16.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 17.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (expanded) Int.MAX_VALUE else 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (expanded && actionLabel != null && onAction != null) {
                    Spacer(Modifier.height(10.dp))
                    NothingCompactPillButton(
                        text = actionLabel,
                        onClick = onAction,
                        active = true,
                    )
                }
            }
            Icon(
                imageVector = ImageVector.vectorResource(R.drawable.showcase_chev_down),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp).rotate(angle),
            )
        }
    }
}

@Composable
private fun GuideStepRow(
    step: Int,
    text: String,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(NothingShapes.pill)
                .clickable(role = Role.Checkbox, onClick = onToggle)
                .padding(vertical = 8.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        NothingIconCircle(
            size = 32f,
            tone = if (checked) NothingPodTone.GREEN else null,
            modifier = Modifier.padding(top = 1.dp),
        ) {
            if (checked) {
                Icon(
                    imageVector = ImageVector.vectorResource(R.drawable.showcase_check),
                    contentDescription = null,
                    tint = NothingColors.success,
                    modifier = Modifier.size(14.dp),
                )
            } else {
                Text(
                    text = String.format("%02d", step),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                )
            }
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 17.sp),
            color = if (checked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f).padding(top = 5.dp),
        )
    }
}

@Composable
private fun GuideLinkRow(
    title: String,
    subtitle: String,
    iconRes: Int,
    onClick: () -> Unit,
) {
    NothingListRow(
        title = title,
        subtitle = subtitle,
        onClick = onClick,
        leading = {
            NothingIconCircle(size = 32f) {
                Icon(
                    imageVector = ImageVector.vectorResource(iconRes),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(14.dp),
                )
            }
        },
        trailing = {
            Icon(
                imageVector = ImageVector.vectorResource(R.drawable.showcase_chev),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp),
            )
        },
    )
}
