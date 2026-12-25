package com.tdvorak.nothingmodes.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import android.content.Context
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tdvorak.nothingmodes.engine.runtime.AutomationStore
import com.tdvorak.nothingmodes.strings.R as StringsR
import com.tdvorak.nothingmodes.ui.theme.NothingCard
import com.tdvorak.nothingmodes.ui.theme.NothingCardLarge
import com.tdvorak.nothingmodes.ui.theme.NothingColors
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingIconCircle
import com.tdvorak.nothingmodes.ui.theme.NothingListRow
import com.tdvorak.nothingmodes.ui.theme.NothingSectionHeader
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

/**
 * First-run "how to use" guide. Covers the flow simulator, Mode/Routine
 * auto-detection and smart split, quick-controls notifications, the Quick
 * Settings + widget surfaces, and hardware-aware Glyph/Light-Stripe editors.
 */
@Composable
fun GuideScreen(
    onBack: () -> Unit,
    viewModel: GuideViewModel = hiltViewModel(),
) {
    val installed by viewModel.installed.collectAsState()
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            NothingTopBar(
                title = stringResource(StringsR.string.guide_title),
                onBack = onBack,
            )
        },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = NothingSpacing.md),
        ) {
            Spacer(modifier = Modifier.height(NothingSpacing.xl))

            NothingSectionHeader(text = stringResource(StringsR.string.guide_sec_how))
            NothingCardLarge {
                GuideRow(
                    label = stringResource(StringsR.string.guide_row_trigger),
                    description = stringResource(StringsR.string.guide_row_trigger_desc),
                )
                GuideRow(
                    label = stringResource(StringsR.string.guide_row_cond),
                    description = stringResource(StringsR.string.guide_row_cond_desc),
                )
                GuideRow(
                    label = stringResource(StringsR.string.guide_row_action),
                    description = stringResource(StringsR.string.guide_row_action_desc),
                )
                GuideRow(
                    label = stringResource(StringsR.string.guide_row_on_end),
                    description = stringResource(StringsR.string.guide_row_on_end_desc),
                )
            }

            Spacer(modifier = Modifier.height(NothingSpacing.xxl))

            NothingSectionHeader(text = stringResource(StringsR.string.guide_sec_test))
            NothingCardLarge {
                GuideStep(step = 1, text = stringResource(StringsR.string.guide_test_1))
                GuideStep(step = 2, text = stringResource(StringsR.string.guide_test_2))
                GuideStep(step = 3, text = stringResource(StringsR.string.guide_test_3))
                GuideStep(step = 4, text = stringResource(StringsR.string.guide_test_4))
                GuideStep(step = 5, text = stringResource(StringsR.string.guide_test_5))
            }

            Spacer(modifier = Modifier.height(NothingSpacing.xxl))

            NothingSectionHeader(text = stringResource(StringsR.string.guide_sec_types))
            NothingCardLarge {
                GuideStep(step = 1, text = stringResource(StringsR.string.guide_types_1))
                GuideStep(step = 2, text = stringResource(StringsR.string.guide_types_2))
                GuideStep(step = 3, text = stringResource(StringsR.string.guide_types_3))
                GuideStep(step = 4, text = stringResource(StringsR.string.guide_types_4))
            }

            Spacer(modifier = Modifier.height(NothingSpacing.xxl))

            NothingSectionHeader(text = stringResource(StringsR.string.guide_sec_notifs))
            NothingCardLarge {
                GuideStep(step = 1, text = stringResource(StringsR.string.guide_notifs_1))
                GuideStep(step = 2, text = stringResource(StringsR.string.guide_notifs_2))
                GuideStep(step = 3, text = stringResource(StringsR.string.guide_notifs_3))
            }

            Spacer(modifier = Modifier.height(NothingSpacing.xxl))

            NothingSectionHeader(text = stringResource(StringsR.string.guide_sec_qs))
            NothingCardLarge {
                GuideStep(step = 1, text = stringResource(StringsR.string.guide_qs_1))
                GuideStep(step = 2, text = stringResource(StringsR.string.guide_qs_2))
                GuideStep(step = 3, text = stringResource(StringsR.string.guide_qs_3))
                GuideStep(step = 4, text = stringResource(StringsR.string.guide_qs_4))
            }

            Spacer(modifier = Modifier.height(NothingSpacing.xxl))

            NothingSectionHeader(text = stringResource(StringsR.string.guide_sec_works))
            NothingCard {
                NothingListRow(
                    title = stringResource(StringsR.string.guide_works_1_title),
                    subtitle = stringResource(StringsR.string.guide_works_1_sub),
                )
                NothingListRow(
                    title = stringResource(StringsR.string.guide_works_2_title),
                    subtitle = stringResource(StringsR.string.guide_works_2_sub),
                )
                NothingListRow(
                    title = stringResource(StringsR.string.guide_works_3_title),
                    subtitle = stringResource(StringsR.string.guide_works_3_sub),
                )
                NothingListRow(
                    title = stringResource(StringsR.string.guide_works_4_title),
                    subtitle = stringResource(StringsR.string.guide_works_4_sub),
                )
            }

            Spacer(modifier = Modifier.height(NothingSpacing.xxl))

            NothingSectionHeader(text = stringResource(StringsR.string.guide_sec_first))
            NothingCardLarge {
                GuideStep(step = 1, text = stringResource(StringsR.string.guide_first_1))
                GuideStep(step = 2, text = stringResource(StringsR.string.guide_first_2))
                GuideStep(step = 3, text = stringResource(StringsR.string.guide_first_3))
                GuideStep(step = 4, text = stringResource(StringsR.string.guide_first_4))
            }

            Spacer(modifier = Modifier.height(NothingSpacing.xxl))

            NothingSectionHeader(text = stringResource(StringsR.string.guide_sec_starters))
            NothingCard {
                viewModel.starters.forEach { starter ->
                    val isInstalled = starter.automation.id.value in installed
                    NothingListRow(
                        title = starter.automation.name,
                        subtitle = starter.subtitle,
                        onClick = if (isInstalled) null else ({ viewModel.install(starter.automation.id.value) }),
                        trailing = {
                            NothingTag(
                                text = stringResource(if (isInstalled) StringsR.string.guide_installed else StringsR.string.guide_install),
                                active = isInstalled,
                            )
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(NothingSpacing.xxl))

            NothingSectionHeader(text = stringResource(StringsR.string.guide_sec_where))
            NothingCard {
                NothingListRow(
                    title = stringResource(StringsR.string.screen_templates),
                    subtitle = stringResource(StringsR.string.guide_where_templates_sub),
                )
                NothingListRow(
                    title = stringResource(StringsR.string.guide_where_activity_title),
                    subtitle = stringResource(StringsR.string.guide_where_activity_sub),
                )
                NothingListRow(
                    title = stringResource(StringsR.string.guide_where_setup_title),
                    subtitle = stringResource(StringsR.string.guide_where_setup_sub),
                )
                NothingListRow(
                    title = stringResource(StringsR.string.guide_where_qs_title),
                    subtitle = stringResource(StringsR.string.guide_where_qs_sub),
                )
            }

            Spacer(modifier = Modifier.height(NothingSpacing.xxxl))
        }
    }
}

@Composable
private fun GuideRow(
    label: String,
    description: String,
) {
    NothingListRow(
        title = label,
        subtitle = description,
        leading = {
            NothingIconCircle(size = 40f, accent = true) {
                Text(
                    text = label.take(1),
                    style = MaterialTheme.typography.labelMedium,
                    color = NothingColors.accent,
                    fontFamily = NothingFonts.mono(),
                )
            }
        },
    )
}

@Composable
private fun GuideStep(
    step: Int,
    text: String,
) {
    NothingListRow(
        title = text,
        leading = {
            NothingIconCircle(size = 40f) {
                Text(
                    text = String.format("%02d", step),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                )
            }
        },
    )
}
