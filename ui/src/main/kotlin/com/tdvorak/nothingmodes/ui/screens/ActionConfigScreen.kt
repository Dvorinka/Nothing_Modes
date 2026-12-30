package com.tdvorak.nothingmodes.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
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
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.tdvorak.nothingmodes.capabilities.localizedActionDescription
import com.tdvorak.nothingmodes.strings.R as StringsR
import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.AodMode
import com.tdvorak.nothingmodes.engine.model.DndMode
import com.tdvorak.nothingmodes.engine.model.HttpMethod
import com.tdvorak.nothingmodes.engine.model.LocationMode
import com.tdvorak.nothingmodes.engine.model.MediaCommand
import com.tdvorak.nothingmodes.engine.model.MusicVisualizerStyles
import com.tdvorak.nothingmodes.engine.model.NightMode
import com.tdvorak.nothingmodes.engine.model.NothingFeatures
import com.tdvorak.nothingmodes.engine.model.ScreenOrientation
import com.tdvorak.nothingmodes.engine.model.actionDescription
import com.tdvorak.nothingmodes.engine.model.displayName
import com.tdvorak.nothingmodes.ui.components.BondedDevicePickerDialog
import com.tdvorak.nothingmodes.ui.components.ContactNumberPickerButton
import com.tdvorak.nothingmodes.ui.components.PermissionGate
import com.tdvorak.nothingmodes.ui.components.RefreshRateSelector
import com.tdvorak.nothingmodes.ui.components.WallpaperActionEditor
import com.tdvorak.nothingmodes.ui.components.WriteSettingSelector
import com.tdvorak.nothingmodes.ui.screens.MediaProjectionRequestActivity
import com.tdvorak.nothingmodes.ui.theme.NothingCardLarge
import com.tdvorak.nothingmodes.ui.theme.NothingEnumSelector
import com.tdvorak.nothingmodes.ui.theme.NothingTypedSelector
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingInput
import com.tdvorak.nothingmodes.ui.theme.NothingPillButton
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing
import com.tdvorak.nothingmodes.ui.theme.NothingToggle
import com.tdvorak.nothingmodes.ui.theme.NothingTopBar
import com.tdvorak.nothingmodes.ui.util.popBackStackOr
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Composable
fun ActionConfigScreen(
    actionJson: String,
    navController: NavController,
) {
    val initial =
        remember(actionJson) {
            runCatching { Json.decodeFromString<Action>(actionJson) }.getOrNull()
                ?: Action.SetWifi(true)
        }
    var action by remember { mutableStateOf(initial) }
    val context = LocalContext.current

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            NothingTopBar(
                title = stringResource(StringsR.string.cfg_action_title),
                onBack = { navController.popBackStackOr("automations") },
            )
        },
    ) { padding ->
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(NothingSpacing.md),
        ) {
            NothingCardLarge(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
            ) {
                Spacer(modifier = Modifier.height(NothingSpacing.lg))

                when (val a = action) {
                    is Action.SetWifi -> {
                        BooleanRow(
                            label = stringResource(StringsR.string.cfg_wifi_enabled),
                            checked = a.on,
                            onChange = { action = a.copy(on = it) },
                        )
                    }

                    is Action.SetBluetooth -> {
                        BooleanRow(
                            label = stringResource(StringsR.string.cfg_bt_enabled),
                            checked = a.on,
                            onChange = { action = a.copy(on = it) },
                        )
                        BooleanRow(
                            label = stringResource(StringsR.string.cfg_revert_when_ends),
                            checked = a.restore,
                            onChange = { action = a.copy(restore = it) },
                        )
                    }

                    is Action.ConnectBluetoothDevice ->
                        ConnectBluetoothDeviceConfig(a) { action = it }

                    is Action.DisconnectBluetoothDevice ->
                        DisconnectBluetoothDeviceConfig(a) { action = it }

                    is Action.ForgetBluetoothDevice ->
                        ForgetBluetoothDeviceConfig(a) { action = it }

                    is Action.SetMobileData -> {
                        BooleanRow(
                            label = stringResource(StringsR.string.cfg_mobile_data_enabled),
                            checked = a.on,
                            onChange = { action = a.copy(on = it) },
                        )
                    }

                    is Action.SetAirplaneMode -> {
                        BooleanRow(
                            label = stringResource(StringsR.string.cfg_airplane_enabled),
                            checked = a.on,
                            onChange = { action = a.copy(on = it) },
                        )
                    }

                    is Action.SetDarkMode -> {
                        BooleanRow(
                            label = stringResource(StringsR.string.cfg_dark_mode_enabled),
                            checked = a.mode == NightMode.ON,
                            onChange = { action = a.copy(mode = if (it) NightMode.ON else NightMode.OFF) },
                        )
                    }

                    is Action.SetBrightness -> {
                        // Percentage slider (0-100) mapped to 0-255 internally.
                        val percent = (a.level.toFloat() / 255f * 100f).toInt().coerceIn(0, 100)
                        Text(
                            text = stringResource(StringsR.string.cfg_brightness_upper),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = NothingFonts.mono(),
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.xs))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                        ) {
                            Text(
                                text = stringResource(StringsR.string.cfg_n_percent, percent),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontFamily = NothingFonts.mono(),
                                modifier = Modifier.width(56.dp),
                            )
                            Slider(
                                value = percent.toFloat(),
                                onValueChange = { v ->
                                    action = a.copy(level = (v / 100f * 255f).toInt().coerceIn(0, 255))
                                },
                                valueRange = 0f..100f,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    is Action.SetAutoBrightness -> {
                        BooleanRow(
                            label = stringResource(StringsR.string.cfg_auto_brightness_enabled),
                            checked = a.on,
                            onChange = { action = a.copy(on = it) },
                        )
                    }

                    is Action.SetExtraDim -> {
                        BooleanRow(
                            label = stringResource(StringsR.string.cfg_extra_dim_enabled),
                            checked = a.on,
                            onChange = { action = a.copy(on = it) },
                        )
                    }

                    is Action.SetUltraDim -> {
                        val enabled = a.percent > 0
                        val level = if (enabled) a.percent else 50
                        BooleanRow(
                            label = stringResource(StringsR.string.cfg_ultra_dim_overlay),
                            checked = enabled,
                            onChange = { on -> action = a.copy(percent = if (on) level else 0) },
                        )
                        if (enabled) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                            ) {
                                Text(
                                    text = stringResource(StringsR.string.cfg_n_percent, level),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontFamily = NothingFonts.mono(),
                                    modifier = Modifier.width(56.dp),
                                )
                                Slider(
                                    value = level.toFloat(),
                                    onValueChange = { v ->
                                        action = a.copy(percent = v.toInt().coerceIn(5, 95))
                                    },
                                    valueRange = 5f..95f,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        BooleanRow(
                            label = stringResource(StringsR.string.cfg_revert_when_ends),
                            checked = a.restore,
                            onChange = { action = a.copy(restore = it) },
                        )
                    }

                    is Action.SetScreenTimeout -> {
                        NothingInput(
                            value = a.timeoutMs.toString(),
                            onValueChange = { action = a.copy(timeoutMs = it.toIntOrNull() ?: a.timeoutMs) },
                            label = stringResource(StringsR.string.cfg_timeout_ms),
                        )
                    }

                    is Action.SetStayAwake -> {
                        BooleanRow(
                            label = stringResource(StringsR.string.cfg_stay_awake),
                            checked = a.on,
                            onChange = { action = a.copy(on = it) },
                        )
                    }

                    is Action.SetWallpaper -> {
                        WallpaperActionEditor(
                            action = a,
                            onActionChange = { action = it },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    is Action.SetAlwaysOnDisplay -> {
                        NothingTypedSelector(
                            label = stringResource(StringsR.string.cfg_aod_mode),
                            selected = a.mode,
                            options = AodMode.entries,
                            optionLabel = { localizedEnumLabel(context, it) },
                            onSelect = { action = a.copy(mode = it) },
                        )
                    }

                    is Action.SetDnd -> {
                        NothingTypedSelector(
                            label = stringResource(StringsR.string.cfg_dnd_mode),
                            selected = a.mode,
                            options = DndMode.entries,
                            optionLabel = { localizedEnumLabel(context, it) },
                            onSelect = { action = a.copy(mode = it) },
                        )
                    }

                    is Action.SetVolume -> {
                        VolumeRow(
                            action = a,
                            onChange = { action = it },
                        )
                    }

                    is Action.Vibrate -> {
                        NothingInput(
                            value = a.durationMs.toString(),
                            onValueChange = { action = a.copy(durationMs = it.toIntOrNull() ?: a.durationMs) },
                            label = stringResource(StringsR.string.cfg_duration_ms),
                        )
                    }

                    is Action.SetAutoRotate -> {
                        BooleanRow(
                            label = stringResource(StringsR.string.cfg_auto_rotate_enabled),
                            checked = a.on,
                            onChange = { action = a.copy(on = it) },
                        )
                    }

                    is Action.SetBatterySaver -> {
                        BooleanRow(
                            label = stringResource(StringsR.string.cfg_battery_saver_enabled),
                            checked = a.on,
                            onChange = { action = a.copy(on = it) },
                        )
                    }

                    is Action.SetLocationMode -> {
                        NothingTypedSelector(
                            label = stringResource(StringsR.string.cfg_location_mode),
                            selected = a.mode,
                            options = LocationMode.entries,
                            optionLabel = { localizedEnumLabel(context, it) },
                            onSelect = { action = a.copy(mode = it) },
                        )
                    }

                    is Action.OpenSettingsScreen -> AppSettingsPicker(a) { action = it }

                    is Action.SetFlashlight -> {
                        BooleanRow(
                            label = stringResource(StringsR.string.cfg_flashlight_enabled),
                            checked = a.on,
                            onChange = { action = a.copy(on = it) },
                        )
                    }

                    is Action.GlyphPreset -> {
                        val labels = GLYPH_PRESET_NAMES.map { localizedGlyphPresetLabel(context, it) }
                        NothingEnumSelector(
                            label = stringResource(StringsR.string.cfg_preset),
                            value = localizedGlyphPresetLabel(context, a.preset),
                            options = labels,
                            onSelect = { label ->
                                GLYPH_PRESET_NAMES.getOrNull(labels.indexOf(label))?.let { action = a.copy(preset = it) }
                            },
                        )
                    }

                    is Action.GlyphText -> {
                        NothingInput(
                            value = a.text,
                            onValueChange = { action = a.copy(text = it) },
                            label = stringResource(StringsR.string.cfg_text),
                        )
                    }

                    is Action.GlyphScrollingText -> {
                        NothingInput(
                            value = a.text,
                            onValueChange = { action = a.copy(text = it) },
                            label = stringResource(StringsR.string.cfg_scrolling_text),
                        )
                    }

                    is Action.GlyphIcon -> {
                        var showIconPicker by remember { mutableStateOf(false) }
                        GlyphIconField(
                            value = a.name,
                            onClick = { showIconPicker = true },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (showIconPicker) {
                            GlyphIconPickerDialog(
                                initial = a.name,
                                onSelect = {
                                    action = a.copy(name = it)
                                    showIconPicker = false
                                },
                                onDismiss = { showIconPicker = false },
                            )
                        }
                    }

                    is Action.GlyphNumber -> {
                        NothingInput(
                            value = a.number.toString(),
                            onValueChange = { action = a.copy(number = it.toIntOrNull() ?: a.number) },
                            label = stringResource(StringsR.string.cfg_number_0_99),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    is Action.GlyphCountdown -> {
                        NothingInput(
                            value = a.seconds.toString(),
                            onValueChange = { action = a.copy(seconds = it.toIntOrNull() ?: a.seconds) },
                            label = stringResource(StringsR.string.cfg_seconds_1_599),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    is Action.GlyphMusic -> {
                        val ctx = LocalContext.current
                        PermissionGate(
                            permissions = listOf(android.Manifest.permission.RECORD_AUDIO),
                            rationale = stringResource(StringsR.string.cfg_music_rationale),
                            disclosure = stringResource(StringsR.string.cfg_music_disclosure),
                        ) {
                            val hasMediaProjection = remember { MediaProjectionRequestActivity.isGranted() }
                            Text(
                                text = stringResource(StringsR.string.cfg_music_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontFamily = NothingFonts.mono(),
                            )
                            Spacer(modifier = Modifier.height(NothingSpacing.sm))
                            MusicStyleSelector(
                                style = a.style,
                                onChange = { action = a.copy(style = MusicVisualizerStyles.normalize(it)) },
                            )
                            Spacer(modifier = Modifier.height(NothingSpacing.sm))
                            NothingPillButton(
                                text = stringResource(if (hasMediaProjection) StringsR.string.cfg_audio_capture_granted else StringsR.string.cfg_grant_audio_capture),
                                onClick = { ctx.startActivity(MediaProjectionRequestActivity.intent(ctx)) },
                                enabled = !hasMediaProjection,
                            )
                        }
                    }

                    is Action.CopyText -> {
                        NothingInput(
                            value = a.text,
                            onValueChange = { action = a.copy(text = it) },
                            label = stringResource(StringsR.string.cfg_text_to_copy),
                        )
                    }

                    is Action.SetVariable -> {
                        NothingInput(
                            value = a.name,
                            onValueChange = { action = a.copy(name = it) },
                            label = stringResource(StringsR.string.cfg_variable_name),
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.sm))
                        NothingInput(
                            value = a.value,
                            onValueChange = { action = a.copy(value = it) },
                            label = stringResource(StringsR.string.cfg_value_tokens),
                        )
                    }

                    is Action.JsonExtract -> {
                        NothingInput(
                            value = a.sourceVariable,
                            onValueChange = { action = a.copy(sourceVariable = it) },
                            label = stringResource(StringsR.string.cfg_json_source),
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.sm))
                        NothingInput(
                            value = a.path,
                            onValueChange = { action = a.copy(path = it) },
                            label = stringResource(StringsR.string.cfg_json_path),
                            placeholder = "choices[0].message.content",
                            infoText = stringResource(StringsR.string.cfg_json_path_info),
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.sm))
                        NothingInput(
                            value = a.targetVariable,
                            onValueChange = { action = a.copy(targetVariable = it) },
                            label = stringResource(StringsR.string.cfg_json_target),
                        )
                    }

                    is Action.WithPolicy -> {
                        Text(
                            text = stringResource(StringsR.string.cfg_policy_wrapper, a.onError.name.lowercase(), a.delayMs),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    is Action.TextTransform -> {
                        NothingInput(
                            value = a.input,
                            onValueChange = { action = a.copy(input = it) },
                            label = stringResource(StringsR.string.cfg_text_to_transform),
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.sm))
                        NothingTypedSelector(
                            label = stringResource(StringsR.string.cfg_transform),
                            selected = a.transform,
                            options = Action.TextTransformType.entries,
                            optionLabel = { localizedEnumLabel(context, it) },
                            onSelect = { action = a.copy(transform = it) },
                        )
                    }

                    is Action.OpenUrl -> {
                        NothingInput(
                            value = a.url,
                            onValueChange = { action = a.copy(url = it) },
                            label = stringResource(StringsR.string.cfg_url),
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.sm))
                        AppPicker(
                            currentPackage = a.packageName ?: "",
                            onPkgChange = { pkg ->
                                action = a.copy(packageName = pkg.takeIf { it.isNotBlank() })
                            },
                            browserOnly = true,
                        )
                    }

                    is Action.HttpRequest -> {
                        NothingTypedSelector(
                            label = stringResource(StringsR.string.cfg_method),
                            selected = a.method,
                            options = HttpMethod.entries,
                            optionLabel = { localizedEnumLabel(context, it) },
                            onSelect = { action = a.copy(method = it) },
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.sm))
                        NothingInput(
                            value = a.url,
                            onValueChange = { action = a.copy(url = it) },
                            label = stringResource(StringsR.string.cfg_url),
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.xs))
                        Text(
                            text = stringResource(StringsR.string.cfg_http_lan_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = NothingFonts.mono(),
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.sm))
                        NothingInput(
                            value = a.headers,
                            onValueChange = { action = a.copy(headers = it) },
                            label = stringResource(StringsR.string.cfg_headers_opt),
                            placeholder = "Authorization: Bearer ...",
                            singleLine = false,
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.sm))
                        NothingInput(
                            value = a.body,
                            onValueChange = { action = a.copy(body = it) },
                            label = stringResource(StringsR.string.cfg_body_opt),
                            singleLine = false,
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.sm))
                        NothingInput(
                            value = a.responseVariable,
                            onValueChange = { action = a.copy(responseVariable = it) },
                            label = stringResource(StringsR.string.cfg_http_response_var),
                            infoText = stringResource(StringsR.string.cfg_http_response_var_info),
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.sm))
                        NothingInput(
                            value = a.statusVariable,
                            onValueChange = { action = a.copy(statusVariable = it) },
                            label = stringResource(StringsR.string.cfg_http_status_var),
                            infoText = stringResource(StringsR.string.cfg_http_status_var_info),
                        )
                    }

                    is Action.ShellCommand -> {
                        NothingInput(
                            value = a.command,
                            onValueChange = { action = a.copy(command = it) },
                            label = stringResource(StringsR.string.cfg_shell_command),
                            singleLine = false,
                        )
                    }

                    is Action.ShowToast -> {
                        NothingInput(
                            value = a.message,
                            onValueChange = { action = a.copy(message = it) },
                            label = stringResource(StringsR.string.cfg_message),
                        )
                    }

                    is Action.SpeakText -> {
                        NothingInput(
                            value = a.text,
                            onValueChange = { action = a.copy(text = it) },
                            label = stringResource(StringsR.string.cfg_text_to_speak),
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.sm))
                        SpeakTextOptionsEditor(action = a, onActionChange = { action = it })
                    }

                    is Action.RunMode -> {
                        AutomationSelector(
                            currentId = a.automationId,
                            onSelect = { action = a.copy(automationId = it) },
                        )
                    }

                    is Action.SetModeEnabled -> {
                        AutomationSelector(
                            currentId = a.automationId,
                            onSelect = { action = a.copy(automationId = it) },
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.sm))
                        BooleanRow(
                            label = stringResource(StringsR.string.state_enabled),
                            checked = a.enabled,
                            onChange = { action = a.copy(enabled = it) },
                        )
                    }

                    is Action.RejectCall -> Unit

                    is Action.SpeakerPhone -> {
                        BooleanRow(
                            label = stringResource(StringsR.string.cfg_speakerphone_on),
                            checked = a.on,
                            onChange = { action = a.copy(on = it) },
                        )
                    }

                    is Action.ForceStopApp -> {
                        AppPicker(
                            currentPackage = a.packageName,
                            forceStop = true,
                            onPkgChange = { action = a.copy(packageName = it) },
                        )
                    }

                    is Action.ExpandStatusBar -> Unit

                    is Action.SendBroadcast -> {
                        SendBroadcastEditor(action = a, onActionChange = { action = it })
                    }

                    is Action.LaunchApp -> {
                        MultiAppPicker(
                            currentPackages = a.packages,
                            onChange = { action = a.copy(packages = it) },
                        )
                    }

                    is Action.ShowNotification -> {
                        NothingInput(
                            value = a.title,
                            onValueChange = { action = a.copy(title = it) },
                            label = stringResource(StringsR.string.cfg_title),
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.sm))
                        NothingInput(
                            value = a.text,
                            onValueChange = { action = a.copy(text = it) },
                            label = stringResource(StringsR.string.cfg_body),
                            singleLine = false,
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.sm))
                        val presetNames = GLYPH_PRESET_NAMES.map { localizedGlyphPresetLabel(context, it) }
                        val presetOptions = listOf("") + presetNames
                        NothingEnumSelector(
                            label = stringResource(StringsR.string.cfg_glyph_pattern_opt),
                            value = a.glyphPreset?.let { localizedGlyphPresetLabel(context, it) }.orEmpty(),
                            options = presetOptions,
                            onSelect = { label ->
                                val index = presetOptions.indexOf(label)
                                action =
                                    if (index <= 0) {
                                        a.copy(glyphPreset = null)
                                    } else {
                                        a.copy(glyphPreset = GLYPH_PRESET_NAMES.getOrNull(index - 1))
                                    }
                            },
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.sm))
                        NothingInput(
                            value = a.glyphTimeoutMs.toString(),
                            onValueChange = { action = a.copy(glyphTimeoutMs = it.toIntOrNull()?.coerceIn(0, 60_000) ?: a.glyphTimeoutMs) },
                            label = stringResource(StringsR.string.cfg_glyph_timeout_ms),
                        )
                    }

                    is Action.Wait -> {
                        NothingInput(
                            value = a.durationMs.toString(),
                            onValueChange = { action = a.copy(durationMs = it.toLongOrNull() ?: a.durationMs) },
                            label = stringResource(StringsR.string.cfg_duration_ms),
                        )
                    }

                    is Action.SetRinger -> {
                        RingerModeSelector(
                            mode = a.mode,
                            onChange = { action = a.copy(mode = it) },
                        )
                    }

                    is Action.SetNfc ->
                        BooleanRow(
                            label = stringResource(StringsR.string.cfg_nfc_enabled),
                            checked = a.on,
                            onChange = { action = a.copy(on = it) },
                        )

                    is Action.SetNothingFeature -> {
                        NothingEnumSelector(
                            label = stringResource(StringsR.string.cfg_nothing_feature),
                            value = NothingFeatures.byKey(a.feature)?.label ?: a.feature,
                            options = NothingFeatures.ALL.map { it.label },
                            onSelect = { label ->
                                NothingFeatures.ALL.firstOrNull { it.label == label }?.let {
                                    action = a.copy(feature = it.key)
                                }
                            },
                        )
                        BooleanRow(
                            label = stringResource(StringsR.string.state_enabled),
                            checked = a.on,
                            onChange = { action = a.copy(on = it) },
                        )
                    }

                    is Action.SetDataSaver ->
                        BooleanRow(
                            label = stringResource(StringsR.string.cfg_data_saver_enabled),
                            checked = a.on,
                            onChange = { action = a.copy(on = it) },
                        )

                    is Action.SetHotspot ->
                        BooleanRow(
                            label = stringResource(StringsR.string.cfg_hotspot_enabled),
                            checked = a.on,
                            onChange = { action = a.copy(on = it) },
                        )

                    is Action.SetAutoSync ->
                        BooleanRow(
                            label = stringResource(StringsR.string.cfg_auto_sync_enabled),
                            checked = a.on,
                            onChange = { action = a.copy(on = it) },
                        )

                    is Action.SetRefreshRate ->
                        RefreshRateSelector(
                            hz = a.hz,
                            onChange = { action = a.copy(hz = it) },
                        )

                    is Action.SetScreenRotation ->
                        NothingTypedSelector(
                            label = stringResource(StringsR.string.cfg_orientation),
                            selected = a.orientation,
                            options = ScreenOrientation.entries,
                            optionLabel = { localizedEnumLabel(context, it) },
                            onSelect = { action = a.copy(orientation = it) },
                        )

                    is Action.MediaControl ->
                        NothingTypedSelector(
                            label = stringResource(StringsR.string.cfg_media_command),
                            selected = a.command,
                            options = MediaCommand.entries,
                            optionLabel = { localizedEnumLabel(context, it) },
                            onSelect = { action = a.copy(command = it) },
                        )

                    is Action.SendSms -> {
                        PermissionGate(
                            permissions = listOf(android.Manifest.permission.SEND_SMS),
                            rationale = stringResource(StringsR.string.cfg_sms_rationale),
                            disclosure = stringResource(StringsR.string.cfg_sms_disclosure),
                        ) {
                            NothingInput(
                                value = a.number,
                                onValueChange = { action = a.copy(number = it) },
                                label = stringResource(StringsR.string.cfg_number),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(modifier = Modifier.height(NothingSpacing.sm))
                            ContactNumberPickerButton(
                                onNumber = { action = a.copy(number = it) },
                                text = stringResource(StringsR.string.cfg_pick_contact),
                            )
                            Spacer(modifier = Modifier.height(NothingSpacing.sm))
                            NothingInput(
                                value = a.text,
                                onValueChange = { action = a.copy(text = it) },
                                label = stringResource(StringsR.string.cfg_message),
                                singleLine = false,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    is Action.WriteSetting -> {
                        WriteSettingSelector(
                            action = a,
                            onChange = { action = it },
                        )
                    }

                    is Action.SetGlyph -> {
                        BooleanRow(
                            label = stringResource(StringsR.string.cfg_glyph_on),
                            checked = a.on,
                            onChange = { action = a.copy(on = it) },
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.sm))
                        NothingInput(
                            value = a.channels?.joinToString(",") ?: "",
                            onValueChange = { text ->
                                val list = text.split(",").mapNotNull { it.trim().toIntOrNull() }
                                action = a.copy(channels = list.ifEmpty { null })
                            },
                            label = stringResource(StringsR.string.cfg_led_zones_csv),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    is Action.SetGlyphMatrix -> {
                        NothingInput(
                            value = a.colors?.joinToString(",") { String.format("#%06X", 0xFFFFFF and it) } ?: "",
                            onValueChange = { text ->
                                val list = text.split(",").mapNotNull { parseColorHex(it.trim()) }
                                action = a.copy(colors = list.ifEmpty { null })
                            },
                            label = stringResource(StringsR.string.cfg_colors_hex),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    is Action.GlyphProgress -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                        ) {
                            Text(
                                text = stringResource(StringsR.string.cfg_n_percent, a.progress),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontFamily = NothingFonts.mono(),
                                modifier = Modifier.width(56.dp),
                            )
                            Slider(
                                value = a.progress.toFloat(),
                                onValueChange = { action = a.copy(progress = it.toInt().coerceIn(0, 100)) },
                                valueRange = 0f..100f,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        BooleanRow(
                            label = stringResource(StringsR.string.cfg_reverse_fill),
                            checked = a.reverse,
                            onChange = { action = a.copy(reverse = it) },
                        )
                    }

                    is Action.GlyphAnimate -> {
                        NothingInput(
                            value = a.periodMs.toString(),
                            onValueChange = { action = a.copy(periodMs = it.toIntOrNull() ?: a.periodMs) },
                            label = stringResource(StringsR.string.cfg_period_ms),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.sm))
                        NothingInput(
                            value = a.cycles.toString(),
                            onValueChange = { action = a.copy(cycles = it.toIntOrNull() ?: a.cycles) },
                            label = stringResource(StringsR.string.cfg_cycles),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.sm))
                        NothingInput(
                            value = a.intervalMs.toString(),
                            onValueChange = { action = a.copy(intervalMs = it.toIntOrNull() ?: a.intervalMs) },
                            label = stringResource(StringsR.string.cfg_interval_ms),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.sm))
                        NothingInput(
                            value = a.zone ?: "",
                            onValueChange = { action = a.copy(zone = it.ifBlank { null }) },
                            label = stringResource(StringsR.string.cfg_zone_hint),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(NothingSpacing.sm))
                        NothingInput(
                            value = a.channels?.joinToString(",") ?: "",
                            onValueChange = { text ->
                                val list = text.split(",").mapNotNull { it.trim().toIntOrNull() }
                                action = a.copy(channels = list.ifEmpty { null })
                            },
                            label = stringResource(StringsR.string.cfg_led_zones_override),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    is Action.GlyphTurnOff,
                    is Action.ClearNotifications,
                    -> {
                        Text(
                            text = localizedActionDescription(context, action),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = NothingFonts.mono(),
                        )
                    }

                    is Action.LockScreen -> {
                        Column(verticalArrangement = Arrangement.spacedBy(NothingSpacing.sm)) {
                            Text(
                                text = localizedActionDescription(context, action),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontFamily = NothingFonts.mono(),
                            )
                            BooleanRow(
                                label = stringResource(StringsR.string.cfg_override_try_anyway),
                                checked = a.force,
                                onChange = { action = a.copy(force = it) },
                            )
                        }
                    }

                    is Action.TakeScreenshot -> {
                        Column(verticalArrangement = Arrangement.spacedBy(NothingSpacing.sm)) {
                            Text(
                                text = localizedActionDescription(context, action),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontFamily = NothingFonts.mono(),
                            )
                            BooleanRow(
                                label = stringResource(StringsR.string.cfg_override_try_anyway),
                                checked = a.force,
                                onChange = { action = a.copy(force = it) },
                            )
                        }
                    }

                    else -> {
                        Text(
                            text = localizedActionDescription(context, action),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = NothingFonts.mono(),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(NothingSpacing.xxxl))
                NothingPillButton(
                    text = stringResource(StringsR.string.action_done),
                    enabled = validAppTarget(action, context),
                    onClick = {
                        val result = Json.encodeToString(action)
                        navController.previousBackStackEntry?.savedStateHandle?.set("action_result", result)
                        navController.popBackStack()
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun BooleanRow(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable { onChange(!checked) }
                .padding(vertical = NothingSpacing.sm),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontFamily = NothingFonts.mono(),
        )
        NothingToggle(
            checked = checked,
            onCheckedChange = onChange,
        )
    }
}
