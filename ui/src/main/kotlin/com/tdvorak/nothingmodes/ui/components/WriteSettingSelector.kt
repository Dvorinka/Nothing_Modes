package com.tdvorak.nothingmodes.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.SettingNamespace
import com.tdvorak.nothingmodes.engine.model.WriteSettingPolicy
import com.tdvorak.nothingmodes.ui.screens.enumByLabel
import com.tdvorak.nothingmodes.ui.screens.enumLabel
import com.tdvorak.nothingmodes.ui.screens.enumLabelList
import com.tdvorak.nothingmodes.ui.theme.NothingColors
import com.tdvorak.nothingmodes.ui.theme.NothingEnumSelector
import com.tdvorak.nothingmodes.ui.theme.NothingFilterChip
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingInput
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing

internal val writeSettingPresets =
    listOf(
        "Custom" to null,
        "Animation scale 0.5x" to Action.WriteSetting(SettingNamespace.GLOBAL, "animator_duration_scale", "0.5"),
        "Animation scale 1x" to Action.WriteSetting(SettingNamespace.GLOBAL, "animator_duration_scale", "1.0"),
        "Font scale 1.0" to Action.WriteSetting(SettingNamespace.GLOBAL, "font_scale", "1.0"),
        "Font scale 1.25" to Action.WriteSetting(SettingNamespace.GLOBAL, "font_scale", "1.25"),
        "Show taps" to Action.WriteSetting(SettingNamespace.SYSTEM, "show_touches", "1"),
        "Hide taps" to Action.WriteSetting(SettingNamespace.SYSTEM, "show_touches", "0"),
    )

@Composable
fun WriteSettingSelector(
    action: Action.WriteSetting,
    onChange: (Action.WriteSetting) -> Unit,
    modifier: Modifier = Modifier,
) {
    val customLabel = "Custom"
    // "Custom" maps to null in the preset list - remember the explicit choice so
    // the raw editors can be reached even when the action currently matches one.
    var forceCustom by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(false)
    }
    val presetMatch = writeSettingPresets.firstOrNull { it.second == action }?.first
    val selected = if (forceCustom) customLabel else presetMatch ?: customLabel
    val suggestions =
        androidx.compose.runtime.remember(action.key, action.namespace) {
            val q = action.key.trim()
            WriteSettingPolicy.verifiedCatalog
                .filter {
                    q.isEmpty() ||
                        it.key.contains(q, ignoreCase = true) ||
                        it.label.contains(q, ignoreCase = true)
                }.take(8)
        }
    val validationWarning =
        androidx.compose.runtime.remember(action.namespace, action.key, action.value) {
            if (action.key.isBlank() && action.value.isBlank()) {
                null
            } else {
                WriteSettingPolicy.validateAgainstCatalog(action.namespace, action.key, action.value)
            }
        }
    Column(modifier = modifier) {
        NothingEnumSelector(
            label = "Preset",
            value = selected,
            options = writeSettingPresets.map { it.first },
            onSelect = { label ->
                if (label == customLabel) {
                    forceCustom = true
                } else {
                    forceCustom = false
                    writeSettingPresets.firstOrNull { it.first == label }?.second?.let { onChange(it) }
                }
            },
        )
        if (selected == customLabel) {
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            Text(
                text = "Verified Nothing OS / Android keys (tap to fill):",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(NothingSpacing.xs))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(NothingSpacing.xs),
            ) {
                suggestions.forEach { spec ->
                    NothingFilterChip(
                        text = spec.label,
                        selected = action.key == spec.key && action.namespace == spec.namespace,
                        onClick = {
                            onChange(
                                action.copy(
                                    namespace = spec.namespace,
                                    key = spec.key,
                                    value = spec.allowedValues.firstOrNull() ?: action.value.ifBlank { "1" },
                                ),
                            )
                        },
                    )
                }
            }
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            Text(
                text = "Custom key/value. Global/secure writes need Shizuku; system writes need Write Settings permission.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = NothingFonts.mono(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingEnumSelector(
                label = "Namespace",
                value = action.namespace.name.enumLabel(),
                options = enumLabelList<SettingNamespace>(),
                onSelect = { onChange(action.copy(namespace = enumByLabel<SettingNamespace>(it))) },
                infoText = "System = per-user settings. Secure/Global = device-wide - these need Shizuku.",
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingInput(
                value = action.key,
                onValueChange = { onChange(action.copy(key = it)) },
                label = "Key",
                infoText = "The Android settings key to write, e.g. animator_duration_scale or peak_refresh_rate.",
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingInput(
                value = action.value,
                onValueChange = { onChange(action.copy(value = it)) },
                label = "Value",
                infoText = "The value to write - usually a number or 0/1 for on/off.",
                modifier = Modifier.fillMaxWidth(),
            )
            validationWarning?.let { warning ->
                Spacer(modifier = Modifier.height(NothingSpacing.xs))
                Text(
                    text = warning,
                    style = MaterialTheme.typography.labelSmall,
                    color = NothingColors.accent,
                    fontFamily = NothingFonts.mono(),
                )
            }
        }
    }
}
