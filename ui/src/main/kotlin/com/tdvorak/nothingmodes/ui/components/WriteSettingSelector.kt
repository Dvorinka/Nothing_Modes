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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.SettingNamespace
import com.tdvorak.nothingmodes.engine.model.WriteSettingPolicy
import com.tdvorak.nothingmodes.strings.R as StringsR
import com.tdvorak.nothingmodes.ui.screens.localizedEnumLabel
import com.tdvorak.nothingmodes.ui.theme.NothingColors
import com.tdvorak.nothingmodes.ui.theme.NothingFilterChip
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingInput
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing
import com.tdvorak.nothingmodes.ui.theme.NothingTypedSelector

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
    val context = LocalContext.current
    val localizedPresets =
        listOf(
            stringResource(StringsR.string.ws_custom) to null,
            stringResource(StringsR.string.ws_anim_05) to Action.WriteSetting(SettingNamespace.GLOBAL, "animator_duration_scale", "0.5"),
            stringResource(StringsR.string.ws_anim_10) to Action.WriteSetting(SettingNamespace.GLOBAL, "animator_duration_scale", "1.0"),
            stringResource(StringsR.string.ws_font_10) to Action.WriteSetting(SettingNamespace.GLOBAL, "font_scale", "1.0"),
            stringResource(StringsR.string.ws_font_125) to Action.WriteSetting(SettingNamespace.GLOBAL, "font_scale", "1.25"),
            stringResource(StringsR.string.ws_show_taps) to Action.WriteSetting(SettingNamespace.SYSTEM, "show_touches", "1"),
            stringResource(StringsR.string.ws_hide_taps) to Action.WriteSetting(SettingNamespace.SYSTEM, "show_touches", "0"),
        )
    // "Custom" maps to null in the preset list - remember the explicit choice so
    // the raw editors can be reached even when the action currently matches one.
    var forceCustom by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(false)
    }
    val presetMatch = localizedPresets.firstOrNull { it.second == action }
    val selected = if (forceCustom) localizedPresets.first() else presetMatch ?: localizedPresets.first()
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
        NothingTypedSelector(
            label = stringResource(StringsR.string.ws_preset),
            selected = selected,
            options = localizedPresets,
            optionLabel = { it.first },
            onSelect = { pair ->
                if (pair.second == null) {
                    forceCustom = true
                } else {
                    forceCustom = false
                    onChange(pair.second!!)
                }
            },
        )
        if (selected.second == null) {
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            Text(
                text = stringResource(StringsR.string.ws_verified_keys_hint),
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
                text = stringResource(StringsR.string.ws_custom_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = NothingFonts.mono(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingTypedSelector(
                label = stringResource(StringsR.string.ws_namespace),
                selected = action.namespace,
                options = SettingNamespace.entries,
                optionLabel = { localizedEnumLabel(context, it) },
                onSelect = { onChange(action.copy(namespace = it)) },
                infoText = stringResource(StringsR.string.ws_namespace_info),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingInput(
                value = action.key,
                onValueChange = { onChange(action.copy(key = it)) },
                label = stringResource(StringsR.string.ws_key),
                infoText = stringResource(StringsR.string.ws_key_info),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingInput(
                value = action.value,
                onValueChange = { onChange(action.copy(value = it)) },
                label = stringResource(StringsR.string.ws_value),
                infoText = stringResource(StringsR.string.ws_value_info),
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
