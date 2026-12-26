package com.tdvorak.nothingmodes.quicksettings.cycle

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import com.tdvorak.nothingmodes.strings.R as StringsR
import com.tdvorak.nothingmodes.capabilities.CapabilityDetector
import com.tdvorak.nothingmodes.ui.theme.NothingCard
import com.tdvorak.nothingmodes.ui.theme.NothingCheckbox
import com.tdvorak.nothingmodes.ui.theme.NothingDivider
import com.tdvorak.nothingmodes.ui.theme.NothingEnumSelector
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingGhostButton
import com.tdvorak.nothingmodes.ui.theme.NothingInput
import com.tdvorak.nothingmodes.ui.theme.NothingLabel
import com.tdvorak.nothingmodes.ui.theme.NothingModesThemeDynamic
import com.tdvorak.nothingmodes.ui.theme.NothingPrimaryButton
import com.tdvorak.nothingmodes.ui.theme.NothingSectionHeader
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing
import com.tdvorak.nothingmodes.ui.theme.NothingTopBar

/**
 * Shared editor for a tap-to-cycle spec: pick an action, then its ordered
 * steps. Enum actions render checkboxes; numeric actions take a
 * comma-separated shorthand list. Used by [TileConfigActivity] for custom
 * Quick Settings slots and by the cycle-widget config activity.
 */
@Composable
fun CycleSpecEditorScreen(
    title: String,
    initial: CycleSpec?,
    onSave: (CycleSpec?) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    // Hardware-gated: the Glyph cycle action is only offered on phones whose
    // lights actually exist. Other actions with missing permissions remain
    // visible — the tile opens the permission fix when tapped.
    val availableActions =
        remember(context) {
            val caps = runCatching { CapabilityDetector(context.applicationContext).detect() }.getOrNull()
            val hasGlyph = caps == null || caps.hasGlyphLightStripe || caps.hasGlyphMatrix
            CycleActions.all.filter { hasGlyph || it.id != CycleActions.glyph.id }
        }
    var actionId by remember {
        mutableStateOf(
            initial?.actionId?.takeIf { id -> availableActions.any { it.id == id } }
                ?: availableActions.first().id,
        )
    }
    val action = availableActions.firstOrNull { it.id == actionId } ?: availableActions.first()
    var selected by remember { mutableStateOf(initial?.steps?.toSet() ?: action.defaultSteps.toSet()) }
    var stepsText by remember {
        mutableStateOf(initial?.steps?.joinToString(", ") { action.format(it) } ?: "")
    }
    var error by remember { mutableStateOf<String?>(null) }

    NothingModesThemeDynamic {
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxSize(),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                NothingTopBar(title = title, onBack = onBack)
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(NothingSpacing.md),
                ) {
                    val actionLabels = availableActions.map { it.localizedLabel(context) }
                    NothingEnumSelector(
                        label = stringResource(StringsR.string.cycle_editor_action),
                        value = action.localizedLabel(context),
                        options = actionLabels,
                        onSelect = { label ->
                            availableActions.firstOrNull { it.localizedLabel(context) == label }?.let { picked ->
                                actionId = picked.id
                                selected = picked.defaultSteps.toSet()
                                stepsText = ""
                                error = null
                            }
                        },
                        infoText = stringResource(StringsR.string.cycle_editor_info),
                    )
                    Spacer(modifier = Modifier.height(NothingSpacing.md))

                    NothingCard {
                        val allowed = action.allowedValues
                        if (action.usesDynamicSteps) {
                            Text(
                                text = stringResource(StringsR.string.cycle_editor_dynamic),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontFamily = NothingFonts.mono(),
                            )
                        } else if (allowed != null) {
                            NothingLabel(text = stringResource(StringsR.string.cycle_editor_steps_in_order))
                            Spacer(modifier = Modifier.height(NothingSpacing.xs))
                            allowed.forEachIndexed { index, value ->
                                if (index > 0) NothingDivider()
                                Row(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = NothingSpacing.sm),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = action.localizedFormat(context, value),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontFamily = NothingFonts.mono(),
                                    )
                                    NothingCheckbox(
                                        checked = value in selected,
                                        onCheckedChange = { on ->
                                            selected =
                                                if (on) selected + value else selected - value
                                        },
                                    )
                                }
                            }
                        } else {
                            NothingInput(
                                value = stepsText,
                                onValueChange = {
                                    stepsText = it
                                    error = null
                                },
                                label = stringResource(StringsR.string.cycle_editor_steps),
                                placeholder = action.localizedStepsHint(context),
                                infoText = stringResource(StringsR.string.cycle_editor_steps_info),
                            )
                        }
                    }

                    val resolvedSteps =
                        if (action.usesDynamicSteps) {
                            emptyList()
                        } else {
                            action.allowedValues?.filter { it in selected }
                                ?: stepsText.takeIf { it.isNotBlank() }?.let { action.parseSteps(it) }
                        }

                    Spacer(modifier = Modifier.height(NothingSpacing.sm))
                    Text(
                        text =
                            if (action.usesDynamicSteps) {
                                stringResource(StringsR.string.cycle_editor_dynamic_short)
                            } else if (resolvedSteps.isNullOrEmpty()) {
                                stringResource(StringsR.string.cycle_editor_add_step)
                            } else {
                                stringResource(
                                    StringsR.string.cycle_editor_cycles_prefix,
                                    resolvedSteps.joinToString(" → ") { action.localizedFormat(context, it) },
                                )
                            },
                        style = MaterialTheme.typography.bodySmall,
                        color =
                            if (resolvedSteps.isNullOrEmpty() && !action.usesDynamicSteps) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                        fontFamily = NothingFonts.mono(),
                    )
                    error?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            fontFamily = NothingFonts.mono(),
                        )
                    }

                    Spacer(modifier = Modifier.height(NothingSpacing.lg))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        NothingPrimaryButton(
                            text = stringResource(StringsR.string.action_save),
                            onClick = {
                                val steps = resolvedSteps
                                if (steps.isNullOrEmpty() && !action.usesDynamicSteps) {
                                    error = resources.getString(StringsR.string.cycle_editor_parse_error)
                                    return@NothingPrimaryButton
                                }
                                onSave(CycleSpec(actionId, steps ?: emptyList()))
                            },
                        )
                        if (initial != null) {
                            NothingGhostButton(text = stringResource(StringsR.string.action_clear), onClick = { onSave(null) })
                        }
                    }
                }
            }
        }
    }
}
