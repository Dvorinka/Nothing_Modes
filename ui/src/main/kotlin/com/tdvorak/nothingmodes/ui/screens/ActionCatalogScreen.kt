package com.tdvorak.nothingmodes.ui.screens

import androidx.compose.ui.platform.LocalResources
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.tdvorak.nothingmodes.ui.theme.NothingShapes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.navigation.NavController
import com.tdvorak.nothingmodes.capabilities.CapabilitiesCache
import com.tdvorak.nothingmodes.capabilities.CapabilityResolver
import com.tdvorak.nothingmodes.capabilities.DeviceCapabilities
import com.tdvorak.nothingmodes.capabilities.localizedActionDescription
import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.AodMode
import com.tdvorak.nothingmodes.engine.model.CapabilityRequirements
import com.tdvorak.nothingmodes.engine.model.DndMode
import com.tdvorak.nothingmodes.engine.model.LocationMode
import com.tdvorak.nothingmodes.engine.model.MediaCommand
import com.tdvorak.nothingmodes.engine.model.NightMode
import com.tdvorak.nothingmodes.engine.model.NothingFeatures
import com.tdvorak.nothingmodes.engine.model.PrivacySensor
import com.tdvorak.nothingmodes.engine.model.ScreenOrientation
import com.tdvorak.nothingmodes.engine.model.SettingNamespace
import com.tdvorak.nothingmodes.engine.model.SettingsScreen
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.model.VolumeStream
import com.tdvorak.nothingmodes.engine.model.actionDescription
import com.tdvorak.nothingmodes.engine.model.canRestore
import com.tdvorak.nothingmodes.engine.model.targetsApp
import com.tdvorak.nothingmodes.engine.model.ungatedSelf
import com.tdvorak.nothingmodes.engine.runtime.FeatureFlags
import com.tdvorak.nothingmodes.strings.R as StringsR
import com.tdvorak.nothingmodes.ui.R
import com.tdvorak.nothingmodes.ui.components.CatalogEntry
import com.tdvorak.nothingmodes.ui.components.CatalogFilter
import com.tdvorak.nothingmodes.ui.components.CatalogPickerContent
import com.tdvorak.nothingmodes.ui.components.UnsavedChangesDialog
import com.tdvorak.nothingmodes.ui.theme.NothingBottomActionBar
import com.tdvorak.nothingmodes.ui.theme.NothingCard
import com.tdvorak.nothingmodes.ui.theme.NothingColors
import com.tdvorak.nothingmodes.ui.theme.NothingDivider
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingIconCircle
import com.tdvorak.nothingmodes.ui.theme.NothingListRow
import com.tdvorak.nothingmodes.ui.theme.NothingSectionHeader
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing
import com.tdvorak.nothingmodes.ui.theme.NothingTopBar
import com.tdvorak.nothingmodes.ui.util.capabilityGaps
import com.tdvorak.nothingmodes.ui.util.isHardwareBlocked
import com.tdvorak.nothingmodes.ui.util.missingCapabilityHint
import com.tdvorak.nothingmodes.ui.util.popBackStackOr
import com.tdvorak.nothingmodes.ui.util.postActionResults
import com.tdvorak.nothingmodes.ui.util.postEndActionResults
import com.tdvorak.nothingmodes.ui.util.requirementBadges

private data class ActionItem(
    val label: String,
    val category: String,
    val icon: ImageVector,
    val action: Action?,
    val desc: String? = null,
    val searchAliases: String = "",
)

private fun ActionItem.matches(configured: Action): Boolean {
    val target = configured.ungatedSelf()
    if (action is Action.OpenSettingsScreen && target is Action.OpenSettingsScreen) {
        return if (action.screen.targetsApp) action.screen == target.screen else !target.screen.targetsApp
    }
    return action != null && action::class == target::class
}

/** Combined add-action screen. Every action type is available in one place,
 *  organized by category and searchable. Tapping a row opens its config sheet;
 *  the bottom bar adds the whole configured selection at once. */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun ActionCatalogScreen(navController: NavController, endActions: Boolean = false) {
    val context = LocalContext.current
    val resources = LocalResources.current
    var caps by remember { mutableStateOf(CapabilitiesCache.peek() ?: DeviceCapabilities()) }
    LaunchedEffect(Unit) { caps = CapabilitiesCache.refresh(context) }
    // Actions the user has configured and wants to add.
    var selected by remember { mutableStateOf<List<Action>>(emptyList()) }
    // Index of the selected action currently being edited, or null for a new action.
    var editingIndex by remember { mutableStateOf<Int?>(null) }
    // The action currently shown in the configuration sheet.
    var configAction by remember { mutableStateOf<Action?>(null) }
    // Action waiting for a capability-warning confirmation.
    var pendingAction by remember { mutableStateOf<Action?>(null) }
    // Back with a pending selection asks to commit instead of silently dropping it.
    var showLeavePrompt by remember { mutableStateOf(false) }

    fun commitSelection() {
        if (selected.isNotEmpty()) {
            val handle = navController.previousBackStackEntry?.savedStateHandle
            if (endActions) handle?.postEndActionResults(selected) else handle?.postActionResults(selected)
        }
        navController.popBackStack()
    }

    fun tryLeave() {
        if (selected.isNotEmpty()) showLeavePrompt = true else navController.popBackStackOr("automations")
    }

    androidx.activity.compose.BackHandler { tryLeave() }

    val catConn = stringResource(StringsR.string.cat_connections)
    val catDisplay = stringResource(StringsR.string.cat_display)
    val catSound = stringResource(StringsR.string.cat_sound)
    val catSystem = stringResource(StringsR.string.cat_system)
    val catApps = stringResource(StringsR.string.cat_apps)
    val catAdvanced = stringResource(StringsR.string.cat_advanced)
    val catGlyph = stringResource(StringsR.string.cat_glyph)
    val catVars = stringResource(StringsR.string.cat_variables)
    val labelDnd = stringResource(StringsR.string.act_label_dnd)
    val labelBrightness = stringResource(StringsR.string.act_label_brightness)
    val labelWait = stringResource(StringsR.string.act_label_wait)
    val labelSetVar = stringResource(StringsR.string.act_label_set_variable)

    val items =
        remember(context, resources) {
            fun s(res: Int) = resources.getString(res)
            listOf(
                ActionItem(s(StringsR.string.act_label_wifi), catConn, Icons.Outlined.Wifi, Action.SetWifi(true), searchAliases = "wifi wi-fi wireless network"),
                ActionItem(s(StringsR.string.act_label_bluetooth), catConn, Icons.Outlined.Bluetooth, Action.SetBluetooth(true), searchAliases = "bluetooth bt"),
                ActionItem(
                    s(StringsR.string.act_label_bt_connect),
                    catConn,
                    Icons.Outlined.BluetoothSearching,
                    Action.ConnectBluetoothDevice(""),
                    desc = s(StringsR.string.act_desc_cat_bt_connect),
                    searchAliases = "connect bluetooth device headphones earbuds pair",
                ),
                ActionItem(
                    s(StringsR.string.act_label_bt_disconnect),
                    catConn,
                    Icons.Outlined.LinkOff,
                    Action.DisconnectBluetoothDevice(""),
                    desc = s(StringsR.string.act_desc_cat_bt_disconnect),
                    searchAliases = "disconnect bluetooth device shizuku",
                ),
                ActionItem(
                    s(StringsR.string.act_label_bt_forget),
                    catConn,
                    Icons.Outlined.RemoveCircleOutline,
                    Action.ForgetBluetoothDevice(""),
                    desc = s(StringsR.string.act_desc_cat_bt_forget),
                    searchAliases = "forget unpair bluetooth device shizuku",
                ),
                ActionItem(s(StringsR.string.act_label_mobile_data), catConn, Icons.Outlined.SignalCellular4Bar, Action.SetMobileData(true), searchAliases = "mobile data cellular 5g 4g lte"),
                ActionItem(s(StringsR.string.act_label_hotspot), catConn, Icons.Outlined.Wifi, Action.SetHotspot(true), searchAliases = "mobile hotspot tether tethering"),
                ActionItem(s(StringsR.string.act_label_airplane), catConn, Icons.Outlined.Flight, Action.SetAirplaneMode(true), searchAliases = "airplane flight mode"),
                ActionItem(s(StringsR.string.act_label_dark_mode), catDisplay, Icons.Outlined.DarkMode, Action.SetDarkMode(NightMode.OFF), searchAliases = "dark mode night theme"),
                ActionItem(s(StringsR.string.act_label_brightness), catDisplay, Icons.Outlined.Brightness6, Action.SetBrightness(128, restore = true), searchAliases = "brightness display screen light"),
                ActionItem(s(StringsR.string.act_label_auto_brightness), catDisplay, Icons.Outlined.Lightbulb, Action.SetAutoBrightness(true), searchAliases = "auto adaptive brightness"),
                ActionItem(s(StringsR.string.act_label_extra_dim), catDisplay, Icons.Outlined.Brightness6, Action.SetExtraDim(true, restore = true), searchAliases = "extra dim display low"),
                ActionItem(s(StringsR.string.act_label_ultra_dim), catDisplay, Icons.Outlined.Brightness2, Action.SetUltraDim(50), desc = s(StringsR.string.act_desc_cat_ultra_dim), searchAliases = "ultra dim overlay night dark screen"),
                ActionItem(s(StringsR.string.act_label_screen_timeout), catDisplay, Icons.Outlined.Timer, Action.SetScreenTimeout(30_000), searchAliases = "screen timeout sleep display"),
                ActionItem(s(StringsR.string.act_label_stay_awake), catDisplay, Icons.Outlined.Bedtime, Action.SetStayAwake(true), searchAliases = "stay awake charging screen on"),
                ActionItem(s(StringsR.string.act_label_wallpaper), catDisplay, Icons.Outlined.Wallpaper, Action.SetWallpaper(""), searchAliases = "wallpaper background home lock screen"),
                ActionItem(s(StringsR.string.act_label_aod), catDisplay, Icons.Outlined.PhoneAndroid, Action.SetAlwaysOnDisplay(AodMode.OFF), searchAliases = "always on display aod"),
                ActionItem(s(StringsR.string.act_label_night_light), catDisplay, Icons.Outlined.WbTwilight, Action.SetNightLight(true), searchAliases = "night light blue filter warm"),
                ActionItem(s(StringsR.string.act_label_font_scale), catDisplay, Icons.Outlined.FormatSize, Action.SetFontScale(1.0f), searchAliases = "font scale text size"),
                ActionItem(s(StringsR.string.act_label_color_inversion), catDisplay, Icons.Outlined.InvertColors, Action.SetColorInversion(true), searchAliases = "color inversion invert accessibility"),
                ActionItem(s(StringsR.string.act_label_color_correction), catDisplay, Icons.Outlined.Palette, Action.SetDaltonizer(true), searchAliases = "color correction daltonizer grayscale"),
                ActionItem(s(StringsR.string.act_label_dnd), catSound, Icons.Outlined.Notifications, Action.SetDnd(DndMode.OFF), searchAliases = "dnd do not disturb silence priority"),
                ActionItem(
                    s(StringsR.string.act_label_silence_notifs),
                    catSound,
                    Icons.Outlined.DoNotDisturbOn,
                    Action.DndExceptions(),
                    desc = s(StringsR.string.act_desc_cat_silence_notifs),
                    searchAliases = "silence notifications focus dnd exceptions",
                ),
                ActionItem(
                    s(StringsR.string.act_label_app_usage_limit),
                    catSystem,
                    Icons.Outlined.HourglassEmpty,
                    Action.AppUsageLimits(dailyMinutes = 30),
                    desc = s(StringsR.string.act_desc_cat_app_usage_limit),
                    searchAliases = "app usage limit focus block timer",
                ),
                ActionItem(
                    s(StringsR.string.act_label_cleanup),
                    catSystem,
                    Icons.Outlined.CleaningServices,
                    Action.PeriodicCleanup(reviewStorage = true),
                    desc = s(StringsR.string.act_desc_cat_cleanup),
                    searchAliases = "cleanup storage cache downloads notifications",
                ),
                ActionItem(s(StringsR.string.act_label_volume), catSound, Icons.AutoMirrored.Outlined.VolumeUp, Action.SetVolume(mapOf(VolumeStream.MEDIA to 8)), searchAliases = "volume sound media ring alarm"),
                ActionItem(s(StringsR.string.act_label_vibrate), catSound, Icons.Outlined.Vibration, Action.Vibrate(500), searchAliases = "vibrate vibration haptic"),
                ActionItem(s(StringsR.string.act_label_ringer), catSound, Icons.AutoMirrored.Outlined.VolumeUp, Action.SetRinger("normal"), searchAliases = "ringer silent vibrate normal sound"),
                ActionItem(s(StringsR.string.act_label_flashlight), catSound, Icons.Outlined.FlashlightOn, Action.SetFlashlight(true), searchAliases = "flashlight torch light"),
                ActionItem(s(StringsR.string.act_label_auto_rotate), catSystem, Icons.Outlined.ScreenRotation, Action.SetAutoRotate(true), searchAliases = "auto rotate orientation"),
                ActionItem(s(StringsR.string.act_label_screen_rotation), catSystem, Icons.Outlined.ScreenRotation, Action.SetScreenRotation(ScreenOrientation.AUTO), searchAliases = "screen rotation portrait landscape"),
                ActionItem(s(StringsR.string.act_label_battery_saver), catSystem, Icons.Outlined.PowerSettingsNew, Action.SetBatterySaver(true), searchAliases = "battery saver power saving"),
                ActionItem(s(StringsR.string.act_label_data_saver), catSystem, Icons.Outlined.SignalCellular4Bar, Action.SetDataSaver(true), searchAliases = "data saver mobile"),
                ActionItem(s(StringsR.string.act_label_nfc), catSystem, Icons.Outlined.Nfc, Action.SetNfc(true), searchAliases = "nfc contactless"),
                ActionItem(
                    s(StringsR.string.act_label_nothing_feature),
                    catSystem,
                    Icons.Outlined.Tune,
                    Action.SetNothingFeature(NothingFeatures.ALL.first().key, true),
                    searchAliases = "nothing feature os essential key glyph",
                ),
                ActionItem(s(StringsR.string.act_label_location_mode), catSystem, Icons.Outlined.LocationOn, Action.SetLocationMode(LocationMode.HIGH_ACCURACY), searchAliases = "location gps mode"),
                ActionItem(s(StringsR.string.act_label_refresh_rate), catSystem, Icons.Outlined.Settings, Action.SetRefreshRate(60), searchAliases = "refresh rate hz 60 90 120 144"),
                ActionItem(s(StringsR.string.act_label_auto_sync), catSystem, Icons.Outlined.Snooze, Action.SetAutoSync(true), searchAliases = "auto sync accounts"),
                ActionItem(s(StringsR.string.act_label_lock_screen), catSystem, Icons.Outlined.Lock, Action.LockScreen(), searchAliases = "lock screen device admin"),
                ActionItem(s(StringsR.string.act_label_screenshot), catSystem, Icons.AutoMirrored.Outlined.MobileScreenShare, Action.TakeScreenshot(), searchAliases = "screenshot capture screen"),
                ActionItem(s(StringsR.string.act_label_clear_notifs), catSystem, Icons.Outlined.Notifications, Action.ClearNotifications, searchAliases = "clear notifications dismiss shade"),
                ActionItem(s(StringsR.string.act_label_one_handed), catSystem, Icons.Outlined.PhoneAndroid, Action.SetOneHandedMode(true), searchAliases = "one handed mode reachability"),
                ActionItem(s(StringsR.string.act_label_sensor_privacy), catSystem, Icons.Outlined.MicOff, Action.SetSensorPrivacy(PrivacySensor.MIC, blocked = true), searchAliases = "sensor privacy mic camera block"),
                ActionItem(s(StringsR.string.act_label_show_notif), catApps, Icons.Outlined.Campaign, Action.ShowNotification("", ""), searchAliases = "show notification alert message"),
                ActionItem(s(StringsR.string.act_label_open_url), catApps, Icons.Outlined.Link, Action.OpenUrl(""), searchAliases = "open url link browser website"),
                ActionItem(s(StringsR.string.act_label_launch_app), catApps, Icons.Outlined.OpenInBrowser, Action.LaunchApp(emptyList()), searchAliases = "launch open app start"),
                ActionItem(s(StringsR.string.enum_settings_app_details), catApps, Icons.Outlined.Info, Action.OpenSettingsScreen(SettingsScreen.APP_DETAILS), searchAliases = "app info details system package permissions storage battery"),
                ActionItem(s(StringsR.string.app_notifications), catApps, Icons.Outlined.Notifications, Action.OpenSettingsScreen(SettingsScreen.APP_NOTIFICATIONS), searchAliases = "app notification settings system package channels alerts"),
                ActionItem(s(StringsR.string.act_label_open_settings), catApps, Icons.Outlined.Settings, Action.OpenSettingsScreen(SettingsScreen.SETTINGS, null), searchAliases = "open settings screen android"),
                ActionItem(s(StringsR.string.act_label_media_control), catApps, Icons.AutoMirrored.Outlined.VolumeUp, Action.MediaControl(MediaCommand.PLAY_PAUSE), searchAliases = "media control play pause next previous stop music"),
                ActionItem(s(StringsR.string.act_label_wait), catApps, Icons.Outlined.Snooze, Action.Wait(1000), searchAliases = "wait delay sleep pause seconds"),
                ActionItem(s(StringsR.string.act_label_send_sms), catApps, Icons.Outlined.Sms, Action.SendSms("", ""), searchAliases = "send sms text message"),
                ActionItem(s(StringsR.string.act_label_copy_text), catApps, Icons.Outlined.ContentCopy, Action.CopyText(""), desc = s(StringsR.string.act_desc_cat_copy_text), searchAliases = "copy text clipboard"),
                ActionItem(s(StringsR.string.act_label_set_alarm), catApps, Icons.Outlined.Alarm, Action.SetAlarm(7, 0), searchAliases = "set alarm clock wake"),
                ActionItem(s(StringsR.string.act_label_set_timer), catApps, Icons.Outlined.Timer, Action.SetTimer(300), searchAliases = "set timer countdown clock"),
                ActionItem(s(StringsR.string.act_label_open_clock), catApps, Icons.Outlined.AccessTime, Action.OpenClock(), searchAliases = "open clock alarms timers"),
                ActionItem(s(StringsR.string.act_label_http_request), catApps, Icons.Outlined.Http, Action.HttpRequest(), desc = s(StringsR.string.act_desc_cat_http_request), searchAliases = "http request webhook api home assistant ifttt"),
                ActionItem(s(StringsR.string.act_label_show_toast), catApps, Icons.Outlined.Message, Action.ShowToast(""), desc = s(StringsR.string.act_desc_cat_show_toast), searchAliases = "show toast popup message"),
                ActionItem(s(StringsR.string.act_label_speak_text), catApps, Icons.Outlined.RecordVoiceOver, Action.SpeakText(""), desc = s(StringsR.string.act_desc_cat_speak_text), searchAliases = "speak text tts voice read aloud"),
                ActionItem(s(StringsR.string.act_label_shell_command), catAdvanced, Icons.Outlined.Terminal, Action.ShellCommand(""), desc = s(StringsR.string.act_desc_cat_shell_command), searchAliases = "shell command adb shizuku terminal"),
                ActionItem(s(StringsR.string.act_label_run_mode), catAdvanced, Icons.Outlined.PlayCircle, Action.RunMode(""), desc = s(StringsR.string.act_desc_cat_run_mode), searchAliases = "run automation mode routine trigger"),
                ActionItem(s(StringsR.string.act_label_enable_mode), catAdvanced, Icons.Outlined.ToggleOn, Action.SetModeEnabled("", true), desc = s(StringsR.string.act_desc_cat_enable_mode), searchAliases = "enable disable automation mode routine"),
                ActionItem(s(StringsR.string.act_label_reject_call), catAdvanced, Icons.Outlined.CallEnd, Action.RejectCall, desc = s(StringsR.string.act_desc_cat_reject_call), searchAliases = "reject end call phone shizuku"),
                ActionItem(s(StringsR.string.act_label_speakerphone), catSound, Icons.AutoMirrored.Outlined.VolumeUp, Action.SpeakerPhone(true), desc = s(StringsR.string.act_desc_cat_speakerphone), searchAliases = "speakerphone loudspeaker call audio"),
                ActionItem(s(StringsR.string.act_label_force_stop), catAdvanced, Icons.Outlined.Block, Action.ForceStopApp(""), desc = s(StringsR.string.act_desc_cat_force_stop), searchAliases = "force stop kill close app shizuku system package adb"),
                ActionItem(s(StringsR.string.act_label_expand_status_bar), catAdvanced, Icons.Outlined.UnfoldMore, Action.ExpandStatusBar, desc = s(StringsR.string.act_desc_cat_expand_status_bar), searchAliases = "expand status bar notification shade shizuku"),
                ActionItem(s(StringsR.string.act_label_send_broadcast), catAdvanced, Icons.Outlined.Send, Action.SendBroadcast(""), desc = s(StringsR.string.act_desc_cat_send_broadcast), searchAliases = "send broadcast intent"),
                ActionItem(
                    s(StringsR.string.act_label_glyph),
                    catGlyph,
                    Icons.Outlined.WbTwilight,
                    action = Action.GlyphIcon("check"),
                    desc = s(StringsR.string.act_desc_cat_glyph),
                    searchAliases = "glyph matrix light animation preset text countdown music",
                ),
                ActionItem(
                    s(StringsR.string.act_label_glyph_toggle),
                    catGlyph,
                    Icons.Outlined.Lightbulb,
                    action = Action.SetGlyph(true),
                    desc = s(StringsR.string.act_desc_cat_glyph_stripe_toggle),
                    searchAliases = "glyph on off light strip",
                ),
                ActionItem(
                    s(StringsR.string.act_label_glyph_toggle),
                    catGlyph,
                    Icons.Outlined.Lightbulb,
                    action = Action.SetGlyphMatrix(colors = List(625) { 0xFFFFFF.toInt() }),
                    desc = s(StringsR.string.act_desc_cat_glyph_matrix_toggle),
                    searchAliases = "glyph matrix on off light",
                ),
                ActionItem(
                    s(StringsR.string.act_label_glyph_flashlight),
                    catGlyph,
                    Icons.Outlined.FlashlightOn,
                    action =
                        Action.Group(
                            name = s(StringsR.string.act_label_glyph_flashlight),
                            actions =
                                listOf(
                                    Action.SetFlashlight(true),
                                    Action.SetGlyphMatrix(colors = List(625) { 0xFFFFFF.toInt() }),
                                ),
                        ),
                    desc = s(StringsR.string.act_desc_cat_glyph_flashlight),
                    searchAliases = "glyph flashlight torch bright",
                ),
                ActionItem(
                    s(StringsR.string.act_label_glyph_flashlight),
                    catGlyph,
                    Icons.Outlined.FlashlightOn,
                    action =
                        Action.Group(
                            name = s(StringsR.string.act_label_glyph_flashlight),
                            actions =
                                listOf(
                                    Action.SetFlashlight(true),
                                    Action.SetGlyph(true),
                                ),
                        ),
                    desc = s(StringsR.string.act_desc_cat_glyph_flashlight),
                    searchAliases = "glyph flashlight torch bright",
                ),
                ActionItem(
                    s(StringsR.string.act_label_glyph_interface),
                    catSystem,
                    Icons.Outlined.ToggleOn,
                    action = Action.SetGlyphInterface(true),
                    desc = s(StringsR.string.act_desc_cat_glyph_interface),
                    searchAliases = "glyph interface master switch nothing shizuku",
                ),
                ActionItem(s(StringsR.string.act_label_write_setting), catAdvanced, Icons.Outlined.Settings, Action.WriteSetting(SettingNamespace.GLOBAL, "animator_duration_scale", "1.0"), searchAliases = "write setting secure global system shizuku"),
                ActionItem(
                    s(StringsR.string.act_label_set_variable),
                    catAdvanced,
                    Icons.Outlined.DataObject,
                    action = Action.SetVariable(name = "state", value = "on"),
                    desc = s(StringsR.string.act_desc_cat_set_variable),
                    searchAliases = "set variable token state",
                ),
                ActionItem(
                    s(StringsR.string.act_label_json_extract),
                    catAdvanced,
                    Icons.Outlined.DataObject,
                    action = Action.JsonExtract(sourceVariable = "response", path = "choices[0].message.content", targetVariable = "reply"),
                    desc = s(StringsR.string.act_desc_cat_json_extract),
                    searchAliases = "json extract path parse response webhook api variable",
                ),
            ).filter { it.action !is Action.LockScreen || FeatureFlags.enableLockScreen }
        }

    val iconForAction =
        remember(items) {
            { action: Action ->
                items.firstOrNull { it.matches(action) }?.icon
                    ?: if (action is Action.Group) Icons.Outlined.FlashlightOn else Icons.Outlined.Settings
            }
        }

    val resolver = remember(caps, context) { CapabilityResolver(caps, context) }

    val catalogEntries =
        remember(items, caps, context) {
            items.mapNotNull { item ->
                val metaAction = item.action ?: return@mapNotNull null
                val meta = actionCatalogMeta(context, metaAction, caps, resolver)
                if (meta.blocked) {
                    null
                } else {
                    CatalogEntry(
                        label = item.label,
                        category = if (metaAction is Action.SetVariable) catVars else item.category,
                        icon = item.icon,
                        description = item.desc ?: meta.subtitle,
                        badges = meta.badges,
                        ready = meta.ready,
                        newEngine = metaAction is Action.SetVariable,
                        playSafe = metaAction !is Action.LockScreen,
                        accent = item.category == catGlyph,
                        reversible = metaAction.canRestore,
                        searchAliases = item.searchAliases,
                    )
                }
            }
        }

    val readinessGroup = stringResource(StringsR.string.act_cat_filter_group_readiness)
    val filterReady = stringResource(StringsR.string.act_cat_filter_ready)
    val filterShizuku = stringResource(StringsR.string.act_cat_filter_shizuku)
    val filterNewEngine = stringResource(StringsR.string.act_cat_filter_new_engine)
    val filterReversible = stringResource(StringsR.string.act_cat_filter_reversible)
    val filterPlaySafe = stringResource(StringsR.string.act_cat_filter_play_safe)
    val actionFilters =
        remember(readinessGroup, filterReady, filterShizuku, filterNewEngine, filterReversible, filterPlaySafe) {
            listOf(
                CatalogFilter(filterReady, readinessGroup) { it.ready },
                CatalogFilter(filterShizuku, readinessGroup) { "SHIZUKU" in it.badges },
                CatalogFilter(filterNewEngine, readinessGroup) { it.newEngine },
                CatalogFilter(filterReversible) { it.reversible },
                CatalogFilter(filterPlaySafe) { it.playSafe },
            )
        }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.navigationBars,
    ) { padding ->
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding),
        ) {
            fun selectedIndex(entry: CatalogEntry): Int = selected.indexOfLast { configured ->
                items.any { item -> item.label == entry.label && item.matches(configured) }
            }

            CatalogPickerContent(
                entries = catalogEntries,
                onSelect = { entry ->
                    // Hardware-blocked rows never become catalog entries, so a
                    // label alone can point at the wrong twin (e.g. "Glyph light"
                    // stripe vs matrix) - pick the first non-blocked match.
                    val actionItem =
                        items.firstOrNull {
                            it.label == entry.label && it.action != null &&
                                !isHardwareBlocked(CapabilityRequirements.derive(Trigger.Immediate, listOf(it.action)), caps)
                        } ?: return@CatalogPickerContent
                    val action = actionItem.action ?: return@CatalogPickerContent
                    editingIndex = null
                    if (entry.ready) {
                        configAction = action
                    } else {
                        pendingAction = action
                    }
                },
                searchPlaceholder = stringResource(StringsR.string.act_cat_search_placeholder),
                categoryOrder = listOf(catConn, catDisplay, catSound, catGlyph, catVars, catSystem, catApps, catAdvanced),
                extraFilters = actionFilters,
                horizontalPadding = 20.dp,
                bottomPadding = 96.dp,
                quickLabels = listOf(labelDnd, labelBrightness, labelWait, labelSetVar),
                flatRows = true,
                header = { filter ->
                    NothingTopBar(title = stringResource(StringsR.string.act_cat_title), onBack = { tryLeave() }, trailing = filter)
                },
                isSelected = { selectedIndex(it) >= 0 },
                onDeselect = { entry ->
                    val index = selectedIndex(entry)
                    if (index >= 0) selected = selected.filterIndexed { selectedPosition, _ -> selectedPosition != index }
                },
                selectedTray = {
                    if (selected.isNotEmpty()) {
                        NothingSectionHeader(text = stringResource(StringsR.string.picker_selected))
                        NothingCard {
                            selected.forEachIndexed { index, action ->
                                if (index > 0) NothingDivider()
                                NothingListRow(
                                    title =
                                        items.firstOrNull { it.matches(action) }?.label
                                            ?: (action as? Action.Group)?.name
                                            ?: stringResource(StringsR.string.act_cat_action_fallback),
                                    subtitle = localizedActionDescription(context, action),
                                    onClick = {
                                        editingIndex = index
                                        configAction = action
                                    },
                                    leading = {
                                        val icon = iconForAction(action)
                                        NothingIconCircle(size = 44f) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(24.dp),
                                            )
                                        }
                                    },
                                    trailing = {
                                        Icon(
                                            imageVector = ImageVector.vectorResource(R.drawable.showcase_close),
                                            contentDescription = stringResource(StringsR.string.act_cat_remove),
                                            tint = NothingColors.accent,
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clickableNoRipple { selected = selected.filterIndexed { i, _ -> i != index } },
                                        )
                                    },
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(NothingSpacing.lg))
                    }
                },
            )

            // Showcase .sticky-cta: gradient fade + full-width solid primary pill button.
            val bg = MaterialTheme.colorScheme.background
            Box(
                modifier =
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Transparent,
                                0.28f to bg.copy(alpha = 0.94f),
                                0.55f to bg,
                            ),
                        ).navigationBarsPadding()
                        .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 18.dp)
                        .zIndex(1f),
            ) {
                val enabled = selected.isNotEmpty()
                androidx.compose.material3.Surface(
                    color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    shape = NothingShapes.pill,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .clickable(enabled = enabled) { commitSelection() },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text =
                                if (selected.isEmpty()) {
                                    stringResource(StringsR.string.act_cat_cta_empty)
                                } else {
                                    pluralStringResource(StringsR.plurals.act_cat_cta_add_n, selected.size, selected.size)
                                },
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                            color = if (enabled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    pendingAction?.let { action ->
        val required = CapabilityRequirements.derive(Trigger.Immediate, listOf(action))
        val resolution = resolver.resolve(action::class.simpleName ?: "", required)
        CapabilityWarningDialog(
            gaps = capabilityGaps(context, resolution.missingReasons, caps),
            onDismiss = { pendingAction = null },
            onConfirm = {
                configAction = action
                pendingAction = null
            },
        )
    }

    configAction?.let { action ->
        ActionConfigSheet(
            action = action,
            caps = caps,
            onOpenGlyphStudio = { navController.navigate("glyph_editor") },
            onOpenGlyphMuseum = { navController.navigate("glyph_museum") },
            onDone = { updated ->
                if (editingIndex != null) {
                    selected = selected.toMutableList().also { it[editingIndex!!] = updated }
                } else {
                    selected = selected + updated
                }
                configAction = null
                editingIndex = null
            },
            onDismiss = {
                configAction = null
                editingIndex = null
            },
        )
    }

    if (showLeavePrompt) {
        UnsavedChangesDialog(
            title = stringResource(StringsR.string.act_cat_leave_title),
            body = pluralStringResource(StringsR.plurals.act_cat_leave_body, selected.size, selected.size),
            confirmText = stringResource(StringsR.string.act_cat_add_n, selected.size),
            onConfirm = {
                showLeavePrompt = false
                commitSelection()
            },
            onDiscard = {
                showLeavePrompt = false
                navController.popBackStack()
            },
            onCancel = { showLeavePrompt = false },
        )
    }
}

private data class ActionCatalogMeta(
    val subtitle: String,
    val badges: List<String>,
    val blocked: Boolean,
    val ready: Boolean,
)

private fun actionCatalogMeta(
    context: android.content.Context,
    action: Action,
    caps: DeviceCapabilities,
    resolver: CapabilityResolver,
): ActionCatalogMeta {
    val required = CapabilityRequirements.derive(Trigger.Immediate, listOf(action))
    val resolution = resolver.resolve("", required)
    val badges = requirementBadges(required, resolution.canRun)
    val hint = localizedActionRequirementHint(context, action)
    val rawHint = actionRequirementHint(action)
    val static =
        if (resolution.canRun && rawHint != null && (rawHint.startsWith("Needs") || rawHint.startsWith("Detected"))) {
            localizedActionFeatureDescription(context, action) ?: localizedActionDescription(context, action)
        } else {
            hint ?: localizedActionDescription(context, action)
        }
    val subtitle =
        if (!resolution.canRun) {
            missingCapabilityHint(resolution, static, context)
        } else {
            static
        }
    return ActionCatalogMeta(subtitle, badges, isHardwareBlocked(resolution.missing, caps), resolution.canRun)
}

private fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier =
    this.then(
        Modifier.clickable(
            interactionSource = MutableInteractionSource(),
            indication = null,
            onClick = onClick,
        ),
    )
