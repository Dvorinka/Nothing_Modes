package com.tdvorak.nothingmodes.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.IntentExtra
import com.tdvorak.nothingmodes.engine.model.IntentExtraType
import com.tdvorak.nothingmodes.engine.model.IntentTarget
import com.tdvorak.nothingmodes.engine.model.SpeechStream
import com.tdvorak.nothingmodes.strings.R as StringsR
import com.tdvorak.nothingmodes.ui.theme.NothingCircleIconButton
import com.tdvorak.nothingmodes.ui.theme.NothingColors
import com.tdvorak.nothingmodes.ui.theme.NothingEnumSelector
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingInput
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing

/** Language and audio usage controls shared by both Speak text editors. */
@Composable
internal fun SpeakTextOptionsEditor(
    action: Action.SpeakText,
    onActionChange: (Action.SpeakText) -> Unit,
) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(NothingSpacing.sm)) {
        NothingInput(
            value = action.language,
            onValueChange = { onActionChange(action.copy(language = it)) },
            label = stringResource(StringsR.string.cfg_tts_language),
            placeholder = "en-US",
            infoText = stringResource(StringsR.string.cfg_tts_language_info),
            modifier = Modifier.fillMaxWidth(),
        )
        val labels = remember(context) { SpeechStream.entries.associateWith { localizedEnumLabel(context, it) } }
        NothingEnumSelector(
            label = stringResource(StringsR.string.cfg_tts_stream),
            value = labels[action.stream] ?: "",
            options = SpeechStream.entries.map { labels.getValue(it) },
            onSelect = { selected ->
                SpeechStream.entries.firstOrNull { labels[it] == selected }?.let {
                    onActionChange(action.copy(stream = it))
                }
            },
            infoText = stringResource(StringsR.string.cfg_tts_stream_info),
        )
    }
}

/** Complete intent builder: action, target component, data, extras, categories and flags. */
@Composable
internal fun SendBroadcastEditor(
    action: Action.SendBroadcast,
    onActionChange: (Action.SendBroadcast) -> Unit,
) {
    val context = LocalContext.current
    var categoriesText by remember { mutableStateOf(action.categories.joinToString(", ")) }
    var flagsText by remember { mutableStateOf(if (action.flags == 0) "" else action.flags.toString()) }
    val extraTypeLabels =
        remember(context) { IntentExtraType.entries.associateWith { localizedEnumLabel(context, it) } }
    val targetLabels = remember(context) { IntentTarget.entries.associateWith { localizedEnumLabel(context, it) } }
    Column(verticalArrangement = Arrangement.spacedBy(NothingSpacing.sm)) {
        NothingInput(
            value = action.action,
            onValueChange = { onActionChange(action.copy(action = it)) },
            label = stringResource(StringsR.string.cfg_intent_action),
            infoText = stringResource(StringsR.string.cfg_intent_action_info),
            modifier = Modifier.fillMaxWidth(),
        )
        NothingEnumSelector(
            label = stringResource(StringsR.string.cfg_intent_target),
            value = targetLabels[action.target] ?: "",
            options = IntentTarget.entries.map { targetLabels.getValue(it) },
            onSelect = { selected ->
                IntentTarget.entries.firstOrNull { targetLabels[it] == selected }?.let {
                    onActionChange(action.copy(target = it))
                }
            },
        )
        AppPicker(
            currentPackage = action.packageName,
            onPkgChange = { onActionChange(action.copy(packageName = it.takeIf { pkg -> pkg.isNotBlank() } ?: "")) },
        )
        NothingInput(
            value = action.className,
            onValueChange = { onActionChange(action.copy(className = it)) },
            label = stringResource(StringsR.string.cfg_intent_class),
            placeholder = "com.example.MyReceiver",
            infoText = stringResource(StringsR.string.cfg_intent_class_info),
            modifier = Modifier.fillMaxWidth(),
        )
        NothingInput(
            value = action.data,
            onValueChange = { onActionChange(action.copy(data = it)) },
            label = stringResource(StringsR.string.cfg_intent_data),
            placeholder = "https://example.com/item/1",
            modifier = Modifier.fillMaxWidth(),
        )
        NothingInput(
            value = action.mimeType,
            onValueChange = { onActionChange(action.copy(mimeType = it)) },
            label = stringResource(StringsR.string.cfg_intent_mime),
            placeholder = "text/plain",
            modifier = Modifier.fillMaxWidth(),
        )
        NothingInput(
            value = categoriesText,
            onValueChange = { value ->
                categoriesText = value
                onActionChange(
                    action.copy(
                        categories =
                            value.split(',').map { it.trim() }.filter { it.isNotEmpty() },
                    ),
                )
            },
            label = stringResource(StringsR.string.cfg_intent_categories),
            placeholder = "android.intent.category.DEFAULT",
            modifier = Modifier.fillMaxWidth(),
        )
        NothingInput(
            value = flagsText,
            onValueChange = { value ->
                flagsText = value
                onActionChange(action.copy(flags = value.trim().toIntOrNull() ?: 0))
            },
            label = stringResource(StringsR.string.cfg_intent_flags),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = stringResource(StringsR.string.cfg_intent_extras),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        action.extras.forEachIndexed { index, extra ->
            IntentExtraRow(
                extra = extra,
                typeLabels = extraTypeLabels,
                onChange = { updated ->
                    onActionChange(
                        action.copy(
                            extras = action.extras.toMutableList().also { it[index] = updated },
                        ),
                    )
                },
                onRemove = {
                    onActionChange(action.copy(extras = action.extras.filterIndexed { i, _ -> i != index }))
                },
            )
        }
        Text(
            text = stringResource(StringsR.string.cfg_intent_add_extra),
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
            color = NothingColors.accent,
            fontFamily = NothingFonts.sans(),
            modifier =
                Modifier
                    .clickable { onActionChange(action.copy(extras = action.extras + IntentExtra())) }
                    .padding(vertical = 6.dp),
        )
        HelpText(text = stringResource(StringsR.string.cfg_intent_scope_help))
    }
}

@Composable
private fun IntentExtraRow(
    extra: IntentExtra,
    typeLabels: Map<IntentExtraType, String>,
    onChange: (IntentExtra) -> Unit,
    onRemove: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(NothingSpacing.xs)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NothingSpacing.xs),
        ) {
            NothingInput(
                value = extra.name,
                onValueChange = { onChange(extra.copy(name = it)) },
                label = stringResource(StringsR.string.cfg_intent_extra_name),
                modifier = Modifier.weight(1f),
            )
            NothingCircleIconButton(
                icon = Icons.Outlined.Delete,
                contentDescription = stringResource(StringsR.string.action_remove),
                onClick = onRemove,
                subtle = true,
                sizeDp = 28f,
            )
        }
        NothingInput(
            value = extra.value,
            onValueChange = { onChange(extra.copy(value = it)) },
            label = stringResource(StringsR.string.cfg_intent_extra_value),
            modifier = Modifier.fillMaxWidth(),
        )
        NothingEnumSelector(
            label = stringResource(StringsR.string.cfg_intent_extra_type),
            value = typeLabels[extra.type] ?: "",
            options = IntentExtraType.entries.map { typeLabels.getValue(it) },
            onSelect = { selected ->
                IntentExtraType.entries.firstOrNull { typeLabels[it] == selected }?.let {
                    onChange(extra.copy(type = it))
                }
            },
        )
    }
}
