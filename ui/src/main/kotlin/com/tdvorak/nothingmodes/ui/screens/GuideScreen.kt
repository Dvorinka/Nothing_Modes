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
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tdvorak.nothingmodes.engine.runtime.AutomationStore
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
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class GuideViewModel
    @Inject
    constructor(
        private val store: AutomationStore,
    ) : ViewModel() {
        val starters: List<StarterMode> = starterModes(defaultTimeZone())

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
                title = "Guide",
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

            NothingSectionHeader(text = "How modes work")
            NothingCardLarge {
                GuideRow(
                    label = "TRIGGER",
                    description = "What starts it - time, a time window, Wi-Fi, Bluetooth, charging, a notification, an app opening, or Manual. A mode with a state or time-window trigger can end itself; a routine fires once.",
                )
                GuideRow(
                    label = "CONDITION",
                    description = "Optional extra checks. The mode runs only when the trigger fires AND every condition agrees.",
                )
                GuideRow(
                    label = "ACTION",
                    description = "What happens - DND, ringer, brightness, screen timeout, flashlight, open an app, Glyph animation, and more.",
                )
                GuideRow(
                    label = "ON END",
                    description = "For lifecycle modes: restore the settings that were changed, or run extra end steps. Routines don't keep state, so they show no restore loop.",
                )
            }

            Spacer(modifier = Modifier.height(NothingSpacing.xxl))

            NothingSectionHeader(text = "Test the flow before it runs")
            NothingCardLarge {
                GuideStep(
                    step = 1,
                    text = "Open any mode or routine and go to Visual Flow (or open the Flow screen). The Tap LED nodes card shows the simulated state.",
                )
                GuideStep(
                    step = 2,
                    text = "Flip Wi-Fi, Battery or Charging chips to test device conditions. Every node turns green when it passes and red when it fails.",
                )
                GuideStep(
                    step = 3,
                    text = "For a time-window trigger or condition, the Simulated time chips jump inside the window or outside it. A 22:00-06:50 trigger is red outside that window, and the flow trace stops at the red trigger instead of pretending the steps will apply.",
                )
                GuideStep(
                    step = 4,
                    text = "Tap Simulate Flow to watch the trace move through Trigger, Only-if gate, Apply, Branch and Restore. The verdict line says exactly what is blocking it right now.",
                )
                GuideStep(
                    step = 5,
                    text = "Dry run in the builder shows the same check while editing: TRIGGER MET or NOT MET, then PASS/FAIL for each condition and RUN/SKIP for each step.",
                )
            }

            Spacer(modifier = Modifier.height(NothingSpacing.xxl))

            NothingSectionHeader(text = "Modes vs Routines - Auto and Smart split")
            NothingCardLarge {
                GuideStep(
                    step = 1,
                    text = "The type row has Auto, Mode and Routine. Auto follows the shape: a state/window trigger or end actions become a Mode; a one-shot event becomes a Routine. Pick Mode or Routine to override it.",
                )
                GuideStep(
                    step = 2,
                    text = "When the shape changes, Auto re-detects and explains the choice under the chips.",
                )
                GuideStep(
                    step = 3,
                    text = "Smart split looks for reusable steps in modes or longer routines and offers Split into routine. It saves the steps as a Routine and replaces them here with one Run routine step, so every other mode can call it.",
                )
                GuideStep(
                    step = 4,
                    text = "The same Smart split card appears on a saved automation's Overview so existing modes can be split without opening the builder.",
                )
            }

            Spacer(modifier = Modifier.height(NothingSpacing.xxl))

            NothingSectionHeader(text = "Notifications - quick controls, not noise")
            NothingCardLarge {
                GuideStep(
                    step = 1,
                    text = "By default a run posts only quick controls: a quiet card with Pause, Stop and End now. There is no 'Mode ran' pop-up to dismiss.",
                )
                GuideStep(
                    step = 2,
                    text = "While a mode is active, the card stays ongoing with a timer; Pause on the card lets you enter minutes or leave blank for the rest of today.",
                )
                GuideStep(
                    step = 3,
                    text = "Want more? Open Settings > Default notifications, or a mode's notification editor, and add Early, On start or On end. Adding a rule to a mode overrides the default; remove Controls to silence it completely.",
                )
            }

            Spacer(modifier = Modifier.height(NothingSpacing.xxl))

            NothingSectionHeader(text = "Quick Settings & home widgets")
            NothingCardLarge {
                GuideStep(
                    step = 1,
                    text = "Quick settings screen: add built-in tiles (Ultra dim, Screen timeout, Brightness) or create a custom tile for any cycle action - DND, Scene, Media volume, Glyph (on Glyph phones), or a mode runner.",
                )
                GuideStep(
                    step = 2,
                    text = "Hold any tile in the system shade to open its small edit menu. Toggle steps, Save, Reset, open the full editor, Add to Quick Settings or pin a matching home widget right there.",
                )
                GuideStep(
                    step = 3,
                    text = "Home widgets: Quick actions (run armed modes), Cycle control (pick any action and steps), Ultra dim, Screen timeout and Brightness. Each shows the current value and what the next tap does.",
                )
                GuideStep(
                    step = 4,
                    text = "Pin from Quick settings > Home screen. If your launcher doesn't support one-tap pinning, the app tells you to add the widget from the home screen widget picker.",
                )
            }

            Spacer(modifier = Modifier.height(NothingSpacing.xxl))

            NothingSectionHeader(text = "What works on your phone")
            NothingCard {
                NothingListRow(
                    title = "Never needs setup",
                    subtitle = "Modes you run by hand and Quick Settings tiles. Flip the toggle, done.",
                )
                NothingListRow(
                    title = "Needs a one-time permission",
                    subtitle = "DND, brightness, screen timeout, ringer volume. Granted in Settings > Setup Guide.",
                )
                NothingListRow(
                    title = "Needs Shizuku (optional)",
                    subtitle = "Dark mode, mobile data, Wi-Fi and Bluetooth toggles - things Android blocks for normal apps. Shizuku is a free companion app; skip it if you don't need those.",
                )
                NothingListRow(
                    title = "Glyph & Light-Stripe - hardware-gated",
                    subtitle = "The Glyph tab, Glyph Preview, Glyph cycle action and the Light-Stripe Zone Editor only appear on phones with those lights. The zone editor is hidden unless the phone has a light stripe; matrix phones get the matrix controls instead.",
                )
            }

            Spacer(modifier = Modifier.height(NothingSpacing.xxl))

            NothingSectionHeader(text = "Your first mode in 4 steps")
            NothingCardLarge {
                GuideStep(
                    step = 1,
                    text = "A fresh install already includes Try it now. You can also install it from the list below.",
                )
                GuideStep(
                    step = 2,
                    text = "Open it. The trigger is Manual, so it runs only when you tap Run.",
                )
                GuideStep(
                    step = 3,
                    text = "It shows a toast and vibrates. No Shizuku, location, SMS, or accessibility.",
                )
                GuideStep(
                    step = 4,
                    text = "On the home screen, tap Run on the Try it now card.",
                )
            }

            Spacer(modifier = Modifier.height(NothingSpacing.xxl))

            NothingSectionHeader(text = "Starter modes - tap to install")
            NothingCard {
                viewModel.starters.forEach { starter ->
                    val isInstalled = starter.automation.id.value in installed
                    NothingListRow(
                        title = starter.automation.name,
                        subtitle = starter.subtitle,
                        onClick = if (isInstalled) null else ({ viewModel.install(starter.automation.id.value) }),
                        trailing = {
                            NothingTag(
                                text = if (isInstalled) "Installed" else "Install",
                                active = isInstalled,
                            )
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(NothingSpacing.xxl))

            NothingSectionHeader(text = "Where things live")
            NothingCard {
                NothingListRow(
                    title = "Templates",
                    subtitle = "Prebuilt modes to install with one tap - Studio > Templates.",
                )
                NothingListRow(
                    title = "Activity log",
                    subtitle = "Execution history and notification events - Activity tab in the bottom dock.",
                )
                NothingListRow(
                    title = "Setup Guide",
                    subtitle = "Permissions and Shizuku status - Settings > Setup Guide.",
                )
                NothingListRow(
                    title = "Quick settings",
                    subtitle = "Tiles, the long-press edit menu and home widgets - Settings > Quick settings.",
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
