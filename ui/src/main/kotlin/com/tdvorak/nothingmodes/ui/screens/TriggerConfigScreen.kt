package com.tdvorak.nothingmodes.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import com.tdvorak.nothingmodes.automation.lifecycle.DeviceStateMonitor
import com.tdvorak.nothingmodes.capabilities.CapabilitiesCache
import com.tdvorak.nothingmodes.capabilities.CapabilityResolver
import com.tdvorak.nothingmodes.capabilities.DeviceCapabilities
import com.tdvorak.nothingmodes.capabilities.SdkCompat
import com.tdvorak.nothingmodes.engine.model.BatteryDirection
import com.tdvorak.nothingmodes.engine.model.CalendarDirection
import com.tdvorak.nothingmodes.engine.model.CapabilityRequirements
import com.tdvorak.nothingmodes.engine.model.ChargerSource
import com.tdvorak.nothingmodes.engine.model.ConnMedium
import com.tdvorak.nothingmodes.engine.model.ConnState
import com.tdvorak.nothingmodes.engine.model.DayOfWeek
import com.tdvorak.nothingmodes.engine.model.DeviceStateKeys
import com.tdvorak.nothingmodes.engine.model.GateDirection
import com.tdvorak.nothingmodes.engine.model.GeofenceEndMode
import com.tdvorak.nothingmodes.engine.model.PhoneEvent
import com.tdvorak.nothingmodes.engine.model.PickedCalendarEvent
import com.tdvorak.nothingmodes.engine.model.ScreenState
import com.tdvorak.nothingmodes.engine.model.SolarEvent
import com.tdvorak.nothingmodes.engine.model.TextMatchMode
import com.tdvorak.nothingmodes.engine.model.Transition
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.phone.PhoneNumberFormatter
import com.tdvorak.nothingmodes.engine.runtime.TextMatcher
import com.tdvorak.nothingmodes.ui.components.CatalogEntry
import com.tdvorak.nothingmodes.ui.components.CatalogPickerContent
import com.tdvorak.nothingmodes.ui.components.ContactNumberPickerButton
import com.tdvorak.nothingmodes.ui.components.CustomTimePicker
import com.tdvorak.nothingmodes.ui.components.NothingDaySelector
import com.tdvorak.nothingmodes.ui.components.NothingTimeField
import com.tdvorak.nothingmodes.ui.components.BondedDevicePickerDialog
import com.tdvorak.nothingmodes.ui.components.PermissionDisclosureDialog
import com.tdvorak.nothingmodes.ui.components.PermissionGate
import com.tdvorak.nothingmodes.ui.components.combinedDisclosure
import com.tdvorak.nothingmodes.ui.components.SpecialAccess
import com.tdvorak.nothingmodes.ui.components.permissionDisclosure
import com.tdvorak.nothingmodes.ui.components.specialAccessDisclosure
import com.tdvorak.nothingmodes.ui.components.PhoneNumberField
import com.tdvorak.nothingmodes.ui.util.openSystemSettings
import com.tdvorak.nothingmodes.ui.theme.Doto
import com.tdvorak.nothingmodes.ui.theme.NothingCard
import com.tdvorak.nothingmodes.ui.theme.NothingCardLarge
import com.tdvorak.nothingmodes.ui.theme.NothingConfigCard
import com.tdvorak.nothingmodes.ui.theme.NothingCircleIconButton
import com.tdvorak.nothingmodes.ui.theme.NothingColors
import com.tdvorak.nothingmodes.ui.theme.NothingDragHandle
import com.tdvorak.nothingmodes.ui.theme.NothingEnumSelector
import com.tdvorak.nothingmodes.ui.theme.NothingTypedSelector
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingInput
import com.tdvorak.nothingmodes.ui.theme.NothingListRow
import com.tdvorak.nothingmodes.ui.theme.NothingPillButton
import com.tdvorak.nothingmodes.ui.theme.NothingShapes
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing
import com.tdvorak.nothingmodes.ui.theme.NothingToggle
import com.tdvorak.nothingmodes.ui.theme.NothingTopBar
import com.tdvorak.nothingmodes.ui.util.postTriggerResult
import com.tdvorak.nothingmodes.ui.util.DisplayUnits
import com.tdvorak.nothingmodes.ui.util.capabilityGaps
import com.tdvorak.nothingmodes.ui.util.defaultTimeZone
import com.tdvorak.nothingmodes.ui.util.isDeviceStateTriggerSupported
import com.tdvorak.nothingmodes.ui.util.isHardwareBlocked
import com.tdvorak.nothingmodes.ui.util.missingCapabilityHint
import com.tdvorak.nothingmodes.ui.util.rememberUnits
import com.tdvorak.nothingmodes.ui.util.requirementBadges
import com.tdvorak.nothingmodes.ui.util.popBackStackOr
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.tdvorak.nothingmodes.strings.R as StringsR
import com.tdvorak.nothingmodes.ui.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import java.util.Locale
import kotlin.coroutines.resume

private data class TriggerType(
    val label: String,
    val category: String,
    val icon: ImageVector,
    val trigger: Trigger,
    /** Device-state keys this row matches — volume streams share one row. */
    val stateKeys: Set<String> = emptySet(),
    /** Catalog row description override — device-state rows carry spec info. */
    val description: String? = null,
)

/** A device-state row in the trigger catalog. */
private data class DeviceStateSpec(
    val key: String,
    val category: String,
    val icon: ImageVector,
    /** value -> label pairs; null means free-form numeric input. */
    val values: List<Pair<String, String>>?,
    /** What this state is — shown as the ⓘ hint on the value selector. */
    val info: String = "",
    /** Catalog label override — defaults to deviceStateLabel(key). */
    val label: String? = null,
    /** Extra keys this row also configures (e.g. the volume streams). */
    val altKeys: List<Pair<String, String>> = emptyList(),
)

private fun boolValues(context: android.content.Context): List<Pair<String, String>> =
    listOf(
        "true" to context.getString(StringsR.string.state_on),
        "false" to context.getString(StringsR.string.state_off),
    )

/** Android thermal severity levels — PowerManager.THERMAL_STATUS_*. */
private fun thermalValues(context: android.content.Context): List<Pair<String, String>> =
    listOf(
        "0" to context.getString(StringsR.string.trig_thermal_none),
        "1" to context.getString(StringsR.string.trig_thermal_light),
        "2" to context.getString(StringsR.string.trig_thermal_moderate),
        "3" to context.getString(StringsR.string.trig_thermal_severe),
        "4" to context.getString(StringsR.string.trig_thermal_critical),
        "5" to context.getString(StringsR.string.trig_thermal_emergency),
        "6" to context.getString(StringsR.string.trig_thermal_shutdown),
    )

private fun volumeStreams(context: android.content.Context): List<Pair<String, String>> =
    listOf(
        DeviceStateKeys.VOLUME_MEDIA to context.getString(StringsR.string.trig_vol_media),
        DeviceStateKeys.VOLUME_RING to context.getString(StringsR.string.trig_vol_ring),
        DeviceStateKeys.VOLUME_ALARM to context.getString(StringsR.string.trig_vol_alarm),
    )

private fun deviceStateSpecs(context: android.content.Context): List<DeviceStateSpec> {
    val bool = boolValues(context)
    val categoryDevice = context.getString(StringsR.string.trig_cat_device)
    val categoryBattery = context.getString(StringsR.string.trig_cat_battery)
    val categoryConnections = context.getString(StringsR.string.trig_cat_connections)
    val categoryLocation = context.getString(StringsR.string.trig_cat_location)
    val categoryGlyph = context.getString(StringsR.string.trig_cat_glyph)
    return listOf(
        // Battery — charging on/off lives on the dedicated Charger trigger.
        DeviceStateSpec(DeviceStateKeys.POWER_SAVING, categoryBattery, Icons.Outlined.BatterySaver, bool,
            info = context.getString(StringsR.string.trig_ds_info_power_saving)),
        DeviceStateSpec(DeviceStateKeys.CHARGING_LIMIT, categoryBattery, Icons.Outlined.BatteryChargingFull, null,
            info = context.getString(StringsR.string.trig_ds_info_charging_limit)),
        DeviceStateSpec(DeviceStateKeys.BATTERY_SHARE, categoryBattery, Icons.Outlined.BatteryChargingFull, bool,
            info = context.getString(StringsR.string.trig_ds_info_battery_share)),
        // Device
        DeviceStateSpec(DeviceStateKeys.DND_ACTIVE, categoryDevice, Icons.Outlined.DoNotDisturbOn, bool,
            info = context.getString(StringsR.string.trig_ds_info_dnd)),
        DeviceStateSpec(DeviceStateKeys.RINGER_MODE, categoryDevice, Icons.Outlined.VolumeUp, listOf(
            "normal" to context.getString(StringsR.string.trig_ds_val_normal),
            "vibrate" to context.getString(StringsR.string.trig_ds_val_vibrate),
            "silent" to context.getString(StringsR.string.trig_ds_val_silent),
        ),
            info = context.getString(StringsR.string.trig_ds_info_ringer)),
        DeviceStateSpec(DeviceStateKeys.VOLUME_MEDIA, categoryDevice, Icons.Outlined.VolumeUp, null,
            label = context.getString(StringsR.string.trig_ds_lbl_volume),
            info = context.getString(StringsR.string.trig_ds_info_volume),
            altKeys = volumeStreams(context)),
        DeviceStateSpec(DeviceStateKeys.HEADPHONES, categoryDevice, Icons.Outlined.Headphones, bool,
            info = context.getString(StringsR.string.trig_ds_info_headphones)),
        DeviceStateSpec(DeviceStateKeys.DARK_MODE, categoryDevice, Icons.Outlined.DarkMode, bool,
            info = context.getString(StringsR.string.trig_ds_info_dark_mode)),
        DeviceStateSpec(DeviceStateKeys.ORIENTATION, categoryDevice, Icons.Outlined.Rotate90DegreesCcw, listOf(
            "portrait" to context.getString(StringsR.string.trig_ds_val_portrait),
            "landscape" to context.getString(StringsR.string.trig_ds_val_landscape),
        ),
            info = context.getString(StringsR.string.trig_ds_info_orientation)),
        DeviceStateSpec(DeviceStateKeys.PROXIMITY, categoryDevice, Icons.Outlined.NearMe, listOf(
            "near" to context.getString(StringsR.string.trig_ds_val_near),
            "far" to context.getString(StringsR.string.trig_ds_val_far),
        ),
            info = context.getString(StringsR.string.trig_ds_info_proximity)),
        DeviceStateSpec(DeviceStateKeys.AMBIENT_LIGHT, categoryDevice, Icons.Outlined.WbSunny, listOf(
            "dark" to context.getString(StringsR.string.trig_ds_val_dark),
            "dim" to context.getString(StringsR.string.trig_ds_val_dim),
            "bright" to context.getString(StringsR.string.trig_ds_val_bright),
        ),
            info = context.getString(StringsR.string.trig_ds_info_ambient_light)),
        DeviceStateSpec(DeviceStateKeys.PRESSURE_HPA, categoryDevice, Icons.Outlined.Speed, null,
            info = context.getString(StringsR.string.trig_ds_info_pressure)),
        DeviceStateSpec(DeviceStateKeys.RELATIVE_HUMIDITY, categoryDevice, Icons.Outlined.WaterDrop, null,
            info = context.getString(StringsR.string.trig_ds_info_humidity)),
        DeviceStateSpec(DeviceStateKeys.AUTO_ROTATE, categoryDevice, Icons.Outlined.ScreenRotation, bool,
            info = context.getString(StringsR.string.trig_ds_info_auto_rotate)),
        DeviceStateSpec(DeviceStateKeys.AOD, categoryDevice, Icons.Outlined.WatchLater, bool,
            info = context.getString(StringsR.string.trig_ds_info_aod)),
        DeviceStateSpec(DeviceStateKeys.DOZE_IDLE, categoryDevice, Icons.Outlined.Bedtime, bool,
            info = context.getString(StringsR.string.trig_ds_info_doze)),
        DeviceStateSpec(DeviceStateKeys.EXTERNAL_DISPLAY, categoryDevice, Icons.Outlined.Cast, bool,
            label = context.getString(StringsR.string.trig_ds_lbl_external_display),
            info = context.getString(StringsR.string.trig_ds_info_external_display)),
        DeviceStateSpec(DeviceStateKeys.THERMAL, categoryDevice, Icons.Outlined.Thermostat, thermalValues(context),
            info = context.getString(StringsR.string.trig_ds_info_thermal)),
        // Connections
        DeviceStateSpec(DeviceStateKeys.WIFI_RADIO, categoryConnections, Icons.Outlined.Wifi, bool,
            info = context.getString(StringsR.string.trig_ds_info_wifi_radio)),
        DeviceStateSpec(DeviceStateKeys.BLUETOOTH_RADIO, categoryConnections, Icons.Outlined.Bluetooth, bool,
            info = context.getString(StringsR.string.trig_ds_info_bt_radio)),
        DeviceStateSpec(DeviceStateKeys.NFC, categoryConnections, Icons.Outlined.Nfc, bool,
            info = context.getString(StringsR.string.trig_ds_info_nfc)),
        DeviceStateSpec(DeviceStateKeys.LOCATION, categoryLocation, Icons.Outlined.LocationOn, bool,
            info = context.getString(StringsR.string.trig_ds_info_location)),
        DeviceStateSpec(DeviceStateKeys.HOTSPOT, categoryConnections, Icons.Outlined.WifiTethering, bool,
            info = context.getString(StringsR.string.trig_ds_info_hotspot)),
        DeviceStateSpec(DeviceStateKeys.MOBILE_DATA, categoryConnections, Icons.Outlined.SignalCellularAlt, bool,
            info = context.getString(StringsR.string.trig_ds_info_mobile_data)),
        DeviceStateSpec(DeviceStateKeys.DATA_SAVER, categoryConnections, Icons.Outlined.DataSaverOn, bool,
            info = context.getString(StringsR.string.trig_ds_info_data_saver)),
        DeviceStateSpec(DeviceStateKeys.AIRPLANE, categoryConnections, Icons.Outlined.AirplanemodeActive, bool,
            info = context.getString(StringsR.string.trig_ds_info_airplane)),
        // Glyph
        DeviceStateSpec(DeviceStateKeys.GLYPH_INTERFACE, categoryGlyph, Icons.Outlined.Lightbulb, bool,
            info = context.getString(StringsR.string.trig_ds_info_glyph_iface)),
        DeviceStateSpec(DeviceStateKeys.GLYPH_CHARGE_LED, categoryGlyph, Icons.Outlined.FlashlightOn, bool,
            info = context.getString(StringsR.string.trig_ds_info_glyph_charge)),
    )
}

/** Default value for a new device-state trigger of the given key. */
private fun defaultDeviceStateValue(spec: DeviceStateSpec): String =
    spec.values?.firstOrNull()?.first
        ?: when (spec.key) {
            DeviceStateKeys.RINGER_MODE -> "silent"
            DeviceStateKeys.CHARGING_LIMIT -> "50"
            DeviceStateKeys.VOLUME_MEDIA,
            DeviceStateKeys.PRESSURE_HPA,
            DeviceStateKeys.RELATIVE_HUMIDITY,
            -> DeviceStateKeys.ANY_VALUE
            else -> "true"
        }

private fun triggerTypes(context: android.content.Context): List<TriggerType> {
    val catSchedule = context.getString(StringsR.string.trig_cat_schedule)
    val catBattery = context.getString(StringsR.string.trig_cat_battery)
    val catDevice = context.getString(StringsR.string.trig_cat_device)
    val catApps = context.getString(StringsR.string.trig_cat_apps)
    val catConnections = context.getString(StringsR.string.trig_cat_connections)
    val catLocation = context.getString(StringsR.string.trig_cat_location)
    val catManual = context.getString(StringsR.string.trig_cat_manual)
    fun label(id: Int): String = context.getString(id)
    return listOf(
        // Time / Day covers one-shot times AND windowed modes — toggle inside.
        TriggerType(label(StringsR.string.trig_pick_time_day), catSchedule, Icons.Outlined.Schedule, Trigger.Time(cron = "0 12 * * *", tz = defaultTimeZone())),
        TriggerType(label(StringsR.string.interval_title), catSchedule, Icons.Outlined.Timer, Trigger.Interval(60_000)),
        TriggerType(label(StringsR.string.trig_pick_sunrise_sunset), catSchedule, Icons.Outlined.WbTwilight, Trigger.Solar(SolarEvent.SUNRISE)),
        TriggerType(label(StringsR.string.trig_pick_calendar), catSchedule, Icons.Outlined.CalendarMonth, Trigger.CalendarEvent()),
        TriggerType(label(StringsR.string.trig_pick_manual), catManual, Icons.Outlined.TouchApp, Trigger.Manual),
        TriggerType(label(StringsR.string.trig_pick_boot), catDevice, Icons.Outlined.PowerSettingsNew, Trigger.Boot),
        TriggerType(label(StringsR.string.trig_pick_screenshot), catDevice, Icons.Outlined.Devices, Trigger.ScreenshotTaken),
        TriggerType(label(StringsR.string.trig_pick_nfc_tag), catDevice, Icons.Outlined.Nfc, Trigger.NfcTag()),
        TriggerType(label(StringsR.string.trig_pick_screen), catDevice, Icons.Outlined.Devices, Trigger.ScreenStateTrigger(ScreenState.ON)),
        TriggerType(label(StringsR.string.trig_pick_battery), catBattery, Icons.Outlined.BatteryFull, Trigger.BatteryLevel(20)),
        TriggerType(label(StringsR.string.trig_pick_charger), catBattery, Icons.Outlined.BatteryChargingFull, Trigger.ChargerConnected()),
        TriggerType(label(StringsR.string.trig_pick_device_unlocked), catDevice, Icons.Outlined.LockOpen, Trigger.DeviceUnlocked),
        TriggerType(label(StringsR.string.trig_pick_device_locked), catDevice, Icons.Outlined.Lock, Trigger.DeviceLocked),
        TriggerType(label(StringsR.string.trig_pick_flashlight), catDevice, Icons.Outlined.FlashlightOn, Trigger.TorchState()),
        TriggerType(label(StringsR.string.trig_pick_media_playback), catDevice, Icons.Outlined.PlayCircle, Trigger.MediaPlayback()),
        TriggerType(label(StringsR.string.trig_pick_media_track), catDevice, Icons.Outlined.SkipNext, Trigger.MediaTrackChanged()),
        TriggerType(label(StringsR.string.trig_pick_app_installed), catApps, Icons.Outlined.InstallMobile, Trigger.AppInstalledRemoved()),
        TriggerType(label(StringsR.string.trig_pick_intent_received), catApps, Icons.Outlined.Podcasts, Trigger.IntentReceived("")),
        TriggerType(label(StringsR.string.trig_pick_webhook), catApps, Icons.Outlined.Http, Trigger.Webhook()),
        TriggerType(label(StringsR.string.trig_pick_headphones), catConnections, Icons.Outlined.Headphones, Trigger.HeadphonesConnected()),
        TriggerType(label(StringsR.string.trig_pick_failed_login), catDevice, Icons.Outlined.Password, Trigger.FailedLogin),
        TriggerType(label(StringsR.string.trig_pick_shake), catDevice, Icons.Outlined.Vibration, Trigger.Shake),
        TriggerType(label(StringsR.string.trig_pick_alarm_dismissed), catSchedule, Icons.Outlined.AlarmOff, Trigger.AlarmDismissed()),
        TriggerType(label(StringsR.string.trig_pick_app_opened), catApps, Icons.Outlined.Apps, Trigger.AppOpened("")),
        TriggerType(label(StringsR.string.trig_pick_app_closed), catApps, Icons.AutoMirrored.Outlined.Logout, Trigger.AppClosed("")),
        TriggerType(label(StringsR.string.trig_pick_app_background), catApps, Icons.Outlined.Autorenew, Trigger.AppBackgroundStarted()),
        TriggerType(label(StringsR.string.trig_pick_notification), catApps, Icons.Outlined.Notifications, Trigger.Notification("")),
        TriggerType(label(StringsR.string.trig_pick_phone), catConnections, Icons.Outlined.Phone, Trigger.PhoneState(PhoneEvent.INCOMING_CALL)),
        TriggerType(label(StringsR.string.trig_pick_connectivity), catConnections, Icons.Outlined.Wifi, Trigger.Connectivity(ConnMedium.WIFI, ConnState.CONNECTED)),
        TriggerType(label(StringsR.string.trig_pick_wifi), catConnections, Icons.Outlined.Wifi, Trigger.WifiConnected()),
        TriggerType(label(StringsR.string.trig_pick_bluetooth), catConnections, Icons.Outlined.Bluetooth, Trigger.BluetoothDevice(ConnState.CONNECTED)),
        TriggerType(
            label(StringsR.string.trig_pick_geofence),
            catLocation,
            Icons.Outlined.LocationOn,
            // New geofences end on the opposite edge: a "while I'm here" mode
            // that never ends left Location and other settings on (#77).
            Trigger.Geofence(0.0, 0.0, 100.0, Transition.ENTER, endMode = GeofenceEndMode.ON_EXIT),
        ),
    ) +
        deviceStateSpecs(context).map { spec ->
            TriggerType(
                label = spec.label ?: localizedDeviceStateLabel(context, spec.key),
                category = spec.category,
                icon = spec.icon,
                trigger = Trigger.DeviceState(spec.key, defaultDeviceStateValue(spec)),
                stateKeys = (spec.altKeys.map { it.first } + spec.key).toSet(),
                description = spec.info.ifBlank { null },
            )
        }
}

/** Whether a catalog row represents the given trigger — Time/Day covers
 *  TimeWindow, and device-state rows match on their key, not the class. */
private fun matchesRow(
    row: TriggerType,
    trigger: Trigger,
): Boolean =
    when {
        row.trigger is Trigger.Time ->
            trigger is Trigger.Time || trigger is Trigger.TimeWindow
        row.trigger is Trigger.DeviceState && trigger is Trigger.DeviceState ->
            trigger.key in row.stateKeys || row.trigger.key == trigger.key
        else -> row.trigger::class == trigger::class
    }

@Composable
fun TriggerConfigScreen(
    triggerJson: String,
    navController: NavController,
    slot: Int = 0,
) {
    val context = LocalContext.current
    val initial =
        remember(triggerJson) {
            runCatching { Json.decodeFromString<Trigger>(triggerJson) }.getOrNull()
                ?: Trigger.Manual
        }
    var trigger by remember { mutableStateOf(initial) }
    var intervalValid by remember { mutableStateOf(true) }
    var showTypePicker by remember { mutableStateOf(false) }
    var caps by remember { mutableStateOf(CapabilitiesCache.peek() ?: DeviceCapabilities()) }
    val units = rememberUnits()
    LaunchedEffect(Unit) { caps = CapabilitiesCache.refresh(context) }

    // Auto-save: every edit is written back immediately, so Done and the
    // back arrow behave identically — a time-range change is never lost
    // just because the user backed out instead of tapping Done.
    fun updateTrigger(updated: Trigger) {
        trigger = updated
        navController.previousBackStackEntry
            ?.savedStateHandle
            ?.postTriggerResult(updated, slot)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            NothingTopBar(
                title = stringResource(StringsR.string.picker_configure_trigger),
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
            Column(modifier = Modifier.fillMaxSize()) {
                // Card is the whole screen: type header pinned inside it,
                // fields top-aligned below the divider, Done pinned under it.
                val currentType =
                    triggerTypes(context).firstOrNull { matchesRow(it, trigger) }
                NothingConfigCard(
                    modifier = Modifier.weight(1f),
                    header = {
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { showTypePicker = true },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(NothingSpacing.md),
                        ) {
                            Box(
                                modifier =
                                    Modifier
                                        .size(56.dp)
                                        .clip(NothingShapes.input)
                                        .background(MaterialTheme.colorScheme.surface)
                                        .border(
                                            1.dp,
                                            MaterialTheme.colorScheme.outline,
                                            NothingShapes.input,
                                        ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = currentType?.icon ?: Icons.Outlined.Bolt,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = (currentType?.label ?: localizedTriggerTypeDescription(context, trigger)).uppercase(),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontFamily = NothingFonts.sans(),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = localizedTriggerTypeDescription(context, trigger).uppercase(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    letterSpacing = 1.0.sp,
                                )
                            }
                            Text(
                                text = stringResource(StringsR.string.trig_change_upper),
                                style = MaterialTheme.typography.labelSmall,
                                color = NothingColors.accent,
                                fontFamily = NothingFonts.mono(),
                            )
                        }
                    },
                ) {
                    TriggerConfigContent(
                        trigger = trigger,
                        onUpdate = { updateTrigger(it) },
                        onIntervalValid = { intervalValid = it },
                        caps = caps,
                    )
                }

                Spacer(modifier = Modifier.height(NothingSpacing.md))
                NothingPillButton(
                    text = stringResource(StringsR.string.action_done),
                    enabled = trigger !is Trigger.Interval || intervalValid,
                    onClick = {
                        navController.previousBackStackEntry
                            ?.savedStateHandle
                            ?.postTriggerResult(trigger, slot)
                        navController.popBackStack()
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (showTypePicker) {
                TriggerTypePickerSheet(
                    selected = trigger,
                    onSelect = { updateTrigger(it) },
                    onDismiss = { showTypePicker = false },
                    caps = caps,
                )
            }
        }
    }
}

/** English fallback label for JVM tests; the UI uses the localized catalog label. */
internal fun triggerTypeLabel(
    trigger: Trigger,
    units: DisplayUnits,
): String =
    if (trigger is Trigger.TimeWindow) "Time window" else triggerDescription(trigger, units)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TriggerTypePickerSheet(
    selected: Trigger,
    onSelect: (Trigger) -> Unit,
    onDismiss: () -> Unit,
    caps: DeviceCapabilities,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val types = remember(context, caps) {
        triggerTypes(context).filter { isDeviceStateTriggerSupported(it.trigger, caps) }
    }
    val resolver = remember(caps, context) { CapabilityResolver(caps, context) }
    var pendingType by remember { mutableStateOf<TriggerType?>(null) }

    val catalogEntries =
        remember(types, caps, resources) {
            types.mapNotNull { type ->
                val required = CapabilityRequirements.derive(type.trigger, emptyList())
                val resolution = resolver.resolve(type.label, required)
                if (isHardwareBlocked(resolution.missing, caps)) return@mapNotNull null
                val badges = requirementBadges(required, resolution.canRun)
                CatalogEntry(
                    label = type.label,
                    category = type.category,
                    icon = type.icon,
                    description =
                        if (type.trigger is Trigger.Interval) {
                            resources.getString(StringsR.string.interval_hint)
                        } else if (resolution.canRun) {
                            type.description ?: localizedTriggerTypeDescription(context, type.trigger)
                        } else {
                            missingCapabilityHint(
                                resolution,
                                localizedTriggerTypeDescription(context, type.trigger),
                                context,
                            )
                        },
                    badges = badges,
                    searchAliases = if (type.trigger is Trigger.Interval) "interval repeat timer periodic ms seconds 1ms" else "",
                    ready = resolution.canRun,
                )
            }
        }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
        shape = NothingShapes.dialog,
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = NothingColors.sheetScrim,
        dragHandle = { NothingDragHandle() },
    ) {
        Column(Modifier.fillMaxHeight(0.82f).navigationBarsPadding().imePadding()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(StringsR.string.trig_choose_title),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
                )
                NothingCircleIconButton(Icons.Outlined.Close, stringResource(StringsR.string.action_close), onDismiss, subtle = true, sizeDp = 30f)
            }
            CatalogPickerContent(
                entries = catalogEntries,
                onSelect = { entry ->
                    val type = types.firstOrNull { it.label == entry.label } ?: return@CatalogPickerContent
                    if (entry.ready) {
                        onSelect(type.trigger)
                        onDismiss()
                    } else {
                        pendingType = type
                    }
                },
                searchPlaceholder = stringResource(StringsR.string.picker_find_trigger),
                categoryOrder =
                    listOf(
                        resources.getString(StringsR.string.trig_cat_schedule),
                        resources.getString(StringsR.string.trig_cat_battery),
                        resources.getString(StringsR.string.trig_cat_device),
                        resources.getString(StringsR.string.trig_cat_glyph),
                        resources.getString(StringsR.string.trig_cat_apps),
                        resources.getString(StringsR.string.trig_cat_connections),
                        resources.getString(StringsR.string.trig_cat_location),
                        resources.getString(StringsR.string.trig_cat_manual),
                    ),
                isSelected = { entry ->
                    types.firstOrNull { it.label == entry.label }?.let { matchesRow(it, selected) } == true
                },
                horizontalPadding = NothingSpacing.md,
                bottomPadding = NothingSpacing.xxl,
            )
        }
    }

    pendingType?.let { type ->
        val required = CapabilityRequirements.derive(type.trigger, emptyList())
        val resolution = resolver.resolve(type.label, required)
        CapabilityWarningDialog(
            gaps = capabilityGaps(context, resolution.missingReasons, caps),
            onDismiss = { pendingType = null },
            onConfirm = {
                onSelect(type.trigger)
                pendingType = null
                onDismiss()
            },
        )
    }
}

@Composable
private fun TriggerConfigContent(
    trigger: Trigger,
    onIntervalValid: (Boolean) -> Unit,
    onUpdate: (Trigger) -> Unit,
    caps: DeviceCapabilities,
) {
    val context = LocalContext.current
    val appLabel = rememberAppLabelResolver()
    val units = rememberUnits()
    when (val t = trigger) {
        is Trigger.Time ->
            Column {
                ExactAlarmWarning(caps)
                TimeWindowToggle(
                    checked = false,
                    onToggle = { on ->
                        if (on) onUpdate(timeToWindow(t))
                    },
                )
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                CustomTimePicker(
                    trigger = t,
                    onUpdate = onUpdate,
                )
            }

        is Trigger.Interval -> IntervalContent(t, onUpdate, onIntervalValid)

        is Trigger.Solar ->
            SolarContent(
                trigger = t,
                caps = caps,
                onUpdate = onUpdate,
            )

        is Trigger.TimeWindow ->
            Column {
                ExactAlarmWarning(caps)
                TimeWindowToggle(
                    checked = true,
                    onToggle = { on ->
                        if (!on) onUpdate(windowToTime(t))
                    },
                )
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                TimeWindowContent(
                    trigger = t,
                    onUpdate = onUpdate,
                )
            }

        is Trigger.Immediate,
        is Trigger.Manual,
        is Trigger.Boot,
        is Trigger.ScreenshotTaken,
        is Trigger.DeviceUnlocked,
        is Trigger.DeviceLocked,
        is Trigger.FailedLogin,
        is Trigger.Shake,
        -> {
            // Parameterless triggers get a plain-language explainer so the
            // config sheet isn't an empty card with one word on it.
            Text(
                text = localizedTriggerDescription(context, trigger, units, appLabel),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = NothingFonts.mono(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            HelpText(
                text =
                    stringResource(
                        when (trigger) {
                            is Trigger.Manual -> StringsR.string.trig_help_manual
                            is Trigger.Immediate -> StringsR.string.trig_help_immediate
                            is Trigger.Boot -> StringsR.string.trig_help_boot
                            is Trigger.ScreenshotTaken -> StringsR.string.trig_help_screenshot
                            is Trigger.DeviceUnlocked -> StringsR.string.trig_help_unlocked
                            is Trigger.DeviceLocked -> StringsR.string.trig_help_locked
                            is Trigger.FailedLogin -> StringsR.string.trig_help_failed_login
                            is Trigger.Shake -> StringsR.string.trig_help_shake
                            else -> StringsR.string.trig_help_default
                        },
                    ),
            )
        }

        is Trigger.TorchState ->
            TorchStateContent(
                trigger = t,
                onUpdate = onUpdate,
            )

        is Trigger.MediaPlayback ->
            MediaPlaybackContent(
                trigger = t,
                onUpdate = onUpdate,
            )

        is Trigger.MediaTrackChanged ->
            Column {
                HelpText(
                    text = stringResource(StringsR.string.trig_help_media_track),
                )
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                AppPicker(
                    currentPackage = t.packageName ?: "",
                    onPkgChange = { onUpdate(t.copy(packageName = it.takeIf { pkg -> pkg.isNotBlank() })) },
                )
            }

        is Trigger.AlarmDismissed ->
            Column {
                HelpText(
                    text = stringResource(StringsR.string.trig_help_alarm_dismissed),
                )
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                NothingInput(
                    value = t.labelMatch.orEmpty(),
                    onValueChange = { onUpdate(t.copy(labelMatch = it.takeIf { s -> s.isNotBlank() })) },
                    label = stringResource(StringsR.string.trig_alarm_label_opt),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

        is Trigger.HeadphonesConnected -> {
            val connectedLabel = stringResource(StringsR.string.state_connected)
            val disconnectedLabel = stringResource(StringsR.string.state_disconnected)
            Column {
                NothingEnumSelector(
                    label = stringResource(StringsR.string.ds_headphones),
                    value = if (t.connected) connectedLabel else disconnectedLabel,
                    options = listOf(connectedLabel, disconnectedLabel),
                    onSelect = { onUpdate(t.copy(connected = it == connectedLabel)) },
                    infoText = stringResource(StringsR.string.trig_headphones_info),
                )
            }
        }

        is Trigger.AppInstalledRemoved -> {
            val installedLabel = stringResource(StringsR.string.trig_installed)
            val removedLabel = stringResource(StringsR.string.trig_removed)
            Column {
                NothingEnumSelector(
                    label = stringResource(StringsR.string.trig_pkg_event),
                    value = if (t.installed) installedLabel else removedLabel,
                    options = listOf(installedLabel, removedLabel),
                    onSelect = { onUpdate(t.copy(installed = it == installedLabel)) },
                    infoText = stringResource(StringsR.string.trig_pkg_event_info),
                )
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                AppPicker(
                    currentPackage = t.packageName ?: "",
                    onPkgChange = { onUpdate(t.copy(packageName = it.takeIf { pkg -> pkg.isNotBlank() })) },
                )
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                HelpText(text = stringResource(StringsR.string.trig_pkg_empty_help))
            }
        }

        is Trigger.IntentReceived ->
            Column {
                NothingInput(
                    value = t.action,
                    onValueChange = { onUpdate(t.copy(action = it)) },
                    label = stringResource(StringsR.string.cfg_intent_action),
                    infoText = stringResource(StringsR.string.trig_intent_info),
                )
            }
        is Trigger.Webhook ->
            Column {
                NothingInput(
                    value = t.path,
                    onValueChange = { onUpdate(t.copy(path = it)) },
                    label = stringResource(StringsR.string.cfg_webhook_path),
                    placeholder = "hook",
                    infoText = stringResource(StringsR.string.trig_help_webhook),
                )
            }
        is Trigger.ScreenStateTrigger ->
            ScreenStateContent(
                state = t.state,
                onUpdate = { onUpdate(t.copy(state = it)) },
            )

        is Trigger.BatteryLevel ->
            BatteryLevelContent(
                trigger = t,
                onUpdate = onUpdate,
            )

        is Trigger.ChargerConnected ->
            ChargerConnectedContent(
                trigger = t,
                onUpdate = onUpdate,
            )

        is Trigger.AppOpened ->
            Column {
                HelpText(text = stringResource(StringsR.string.trig_help_app_opened))
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                MultiAppPicker(
                    currentPackages = t.packages.ifEmpty { listOf(t.pkg).filter { it.isNotBlank() } },
                    onChange = { list ->
                        onUpdate(t.copy(pkg = list.firstOrNull().orEmpty(), packages = list))
                    },
                )
            }

        is Trigger.AppClosed ->
            Column {
                HelpText(text = stringResource(StringsR.string.trig_help_app_closed))
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                MultiAppPicker(
                    currentPackages = t.packages.ifEmpty { listOf(t.pkg).filter { it.isNotBlank() } },
                    onChange = { list ->
                        onUpdate(t.copy(pkg = list.firstOrNull().orEmpty(), packages = list))
                    },
                )
            }

        is Trigger.AppBackgroundStarted ->
            Column {
                HelpText(text = stringResource(StringsR.string.trig_help_app_background))
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                MultiAppPicker(
                    currentPackages = t.packages,
                    onChange = { onUpdate(t.copy(packages = it)) },
                )
            }

        is Trigger.Notification ->
            NotificationContent(
                trigger = t,
                onUpdate = onUpdate,
            )

        is Trigger.NfcTag ->
            NfcTagContent(
                trigger = t,
                onUpdate = onUpdate,
            )

        is Trigger.PhoneState ->
            PhoneStateContent(
                trigger = t,
                onUpdate = onUpdate,
            )

        is Trigger.Connectivity ->
            ConnectivityContent(
                trigger = t,
                onUpdate = onUpdate,
            )

        is Trigger.WifiConnected ->
            WifiConnectedContent(
                trigger = t,
                onUpdate = onUpdate,
            )

        is Trigger.BluetoothDevice ->
            BluetoothDeviceContent(
                trigger = t,
                onUpdate = onUpdate,
            )

        is Trigger.Geofence ->
            GeofenceContent(
                trigger = t,
                onUpdate = onUpdate,
            )

        is Trigger.CalendarEvent ->
            CalendarEventContent(
                trigger = t,
                onUpdate = onUpdate,
            )

        is Trigger.DeviceState ->
            DeviceStateContent(
                trigger = t,
                onUpdate = onUpdate,
            )
    }
}

/** Toggle between one-shot time and a sustained window, keeping tz/days. */
@Composable
private fun TimeWindowToggle(
    checked: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    BooleanRow(
        label = stringResource(StringsR.string.trig_time_window_mode),
        checked = checked,
        onChange = onToggle,
    )
    Spacer(modifier = Modifier.height(NothingSpacing.xs))
    HelpText(
        text =
            stringResource(
                if (checked) {
                    StringsR.string.trig_time_window_on_help
                } else {
                    StringsR.string.trig_time_window_off_help
                },
            ),
    )
}

private fun timeToWindow(t: Trigger.Time): Trigger.TimeWindow {
    // Carry a simple daily "H m" cron over as the window start.
    val parts = t.cron?.split(" ")?.filter { it.isNotBlank() }
    val (h, m) =
        if (parts != null && parts.size == 5 && parts[1].toIntOrNull() != null && parts[0].toIntOrNull() != null) {
            parts[1].toInt() to parts[0].toInt()
        } else {
            22 to 0
        }
    return Trigger.TimeWindow(
        startLocal = "%02d:%02d".format(h, m),
        endLocal = "07:00",
        tz = t.tz,
        days = t.days,
    )
}

private fun windowToTime(t: Trigger.TimeWindow): Trigger.Time {
    val parts = t.startLocal.split(":")
    val h = parts.getOrNull(0)?.toIntOrNull() ?: 22
    val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
    return Trigger.Time(cron = "$m $h * * *", tz = t.tz, days = t.days)
}

@Composable
private fun TimeWindowContent(
    trigger: Trigger.TimeWindow,
    onUpdate: (Trigger.TimeWindow) -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
        ) {
            NothingTimeField(
                label = stringResource(StringsR.string.detail_history_starts),
                value = trigger.startLocal,
                onValueChange = { onUpdate(trigger.copy(startLocal = it)) },
                modifier = Modifier.weight(1f),
            )
            NothingTimeField(
                label = stringResource(StringsR.string.cond_cfg_ends),
                value = trigger.endLocal,
                onValueChange = { onUpdate(trigger.copy(endLocal = it)) },
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(modifier = Modifier.height(NothingSpacing.md))
        NothingLabel(text = stringResource(StringsR.string.trig_days_none_every))
        Spacer(modifier = Modifier.height(NothingSpacing.xs))
        NothingDaySelector(
            selected = (trigger.days ?: emptyList()).toSet(),
            onChange = { days ->
                onUpdate(
                    trigger.copy(
                        days = DayOfWeek.entries.filter { it in days }.ifEmpty { null },
                    ),
                )
            },
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        HelpText(text = stringResource(StringsR.string.trig_time_window_help))
    }
}

@Composable
private fun ScreenStateContent(
    state: ScreenState,
    onUpdate: (ScreenState) -> Unit,
) {
    val ctx = LocalContext.current
    Column {
        NothingTypedSelector(
            label = stringResource(StringsR.string.trig_pick_screen),
            selected = state,
            options = ScreenState.entries,
            optionLabel = { localizedEnumLabel(ctx, it) },
            onSelect = onUpdate,
            infoText = stringResource(StringsR.string.trig_screen_info),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        HelpText(text = stringResource(StringsR.string.trig_screen_help))
    }
}

@Composable
private fun BatteryLevelContent(
    trigger: Trigger.BatteryLevel,
    onUpdate: (Trigger.BatteryLevel) -> Unit,
) {
    // Level crossing in either direction — charging edges live on Charger.
    LaunchedEffect(Unit) {
        if (trigger.direction != null) onUpdate(trigger.copy(direction = null))
    }
    Column {
        NothingInput(
            value = trigger.level.toString(),
            onValueChange = { onUpdate(trigger.copy(level = it.toIntOrNull() ?: trigger.level)) },
            label = stringResource(StringsR.string.cond_cfg_level_pct),
            infoText = stringResource(StringsR.string.trig_battery_info),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        HelpText(text = stringResource(StringsR.string.trig_battery_help))
    }
}

@Composable
private fun ChargerConnectedContent(
    trigger: Trigger.ChargerConnected,
    onUpdate: (Trigger.ChargerConnected) -> Unit,
) {
    Column {
        val onLabel = stringResource(StringsR.string.state_on)
        val offLabel = stringResource(StringsR.string.state_off)
        NothingEnumSelector(
            label = stringResource(StringsR.string.trig_charging_onoff),
            value = if (trigger.connected) onLabel else offLabel,
            options = listOf(onLabel, offLabel),
            onSelect = { onUpdate(trigger.copy(connected = it == onLabel)) },
            infoText = stringResource(StringsR.string.trig_charging_info),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        val ctx = LocalContext.current
        val resources = LocalResources.current
        NothingTypedSelector<ChargerSource?>(
            label = stringResource(StringsR.string.trig_source_opt),
            selected = trigger.source,
            options = listOf(null) + ChargerSource.entries,
            optionLabel = { if (it == null) resources.getString(StringsR.string.state_any) else localizedEnumLabel(ctx, it) },
            onSelect = { src -> onUpdate(trigger.copy(source = src)) },
            infoText =
                stringResource(StringsR.string.trig_source_info_prefix) +
                    ChargerSource.entries.joinToString("\n\n") {
                        "${localizedEnumLabel(ctx, it)} - ${localizedChargerSourceDescription(ctx, it)}."
                    } +
                    stringResource(StringsR.string.trig_source_info_suffix),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        HelpText(text = stringResource(StringsR.string.trig_charger_help))
    }
}

@Composable
private fun DeviceStateContent(
    trigger: Trigger.DeviceState,
    onUpdate: (Trigger.DeviceState) -> Unit,
) {
    val context = LocalContext.current
    val spec = deviceStateSpecs(context).firstOrNull { trigger.key in (it.altKeys.map { a -> a.first } + it.key) }
    val label = localizedDeviceStateLabel(context, trigger.key)
    Column {
        if (spec != null && spec.altKeys.isNotEmpty()) {
            NothingEnumSelector(
                label = stringResource(StringsR.string.cond_cfg_stream),
                value = spec.altKeys.firstOrNull { it.first == trigger.key }?.second ?: label,
                options = spec.altKeys.map { it.second },
                onSelect = { selected ->
                    spec.altKeys.firstOrNull { it.second == selected }?.let {
                        onUpdate(trigger.copy(key = it.first))
                    }
                },
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
        }
        val options = spec?.values
        if (options != null) {
            val anyChange = stringResource(StringsR.string.trig_any_change)
            NothingEnumSelector(
                label = stringResource(StringsR.string.trig_state),
                value =
                    if (trigger.value == DeviceStateKeys.ANY_VALUE) {
                        anyChange
                    } else {
                        options.firstOrNull { it.first == trigger.value }?.second
                            ?: localizedDeviceStateValueLabel(context, trigger.key, trigger.value)
                    },
                options = listOf(anyChange) + options.map { it.second },
                onSelect = { selected ->
                    val value =
                        if (selected == anyChange) {
                            DeviceStateKeys.ANY_VALUE
                        } else {
                            options.firstOrNull { it.second == selected }?.first ?: trigger.value
                        }
                    onUpdate(trigger.copy(value = value))
                },
                infoText = spec.info.ifBlank { null },
            )
        } else {
            BooleanRow(
                label = stringResource(StringsR.string.trig_any_change),
                checked = trigger.value == DeviceStateKeys.ANY_VALUE,
                onChange = { any ->
                    onUpdate(
                        trigger.copy(
                            value = if (any) DeviceStateKeys.ANY_VALUE else "0",
                        ),
                    )
                },
            )
            if (trigger.value != DeviceStateKeys.ANY_VALUE) {
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                NothingInput(
                    value = trigger.value,
                    onValueChange = { onUpdate(trigger.copy(value = it)) },
                    label = stringResource(StringsR.string.ws_value),
                    infoText =
                        spec?.info?.ifBlank { null }
                            ?: stringResource(
                                if (trigger.key == DeviceStateKeys.VOLUME_MEDIA ||
                                    trigger.key == DeviceStateKeys.VOLUME_RING ||
                                    trigger.key == DeviceStateKeys.VOLUME_ALARM
                                ) {
                                    StringsR.string.trig_ds_vol_info
                                } else {
                                    StringsR.string.trig_ds_raw_info
                                },
                            ),
                )
            }
        }
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        // Live readout so the picked value can be compared to the real state.
        val now = remember(trigger.key) { DeviceStateMonitor.currentValue(context, trigger.key) }
        if (now != null) {
            Text(
                text = stringResource(StringsR.string.trig_now_value, localizedDeviceStateValueLabel(context, trigger.key, now)),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontFamily = NothingFonts.mono(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
        }
        HelpText(
            text =
                if (trigger.value == DeviceStateKeys.ANY_VALUE) {
                    stringResource(StringsR.string.trig_ds_any_help, label)
                } else {
                    stringResource(
                        StringsR.string.trig_ds_state_help,
                        label,
                        localizedDeviceStateValueLabel(context, trigger.key, trigger.value).lowercase(),
                    )
                },
        )
    }
}

@Composable
private fun TorchStateContent(
    trigger: Trigger.TorchState,
    onUpdate: (Trigger.TorchState) -> Unit,
) {
    Column {
        BooleanRow(
            label = stringResource(StringsR.string.trig_torch_when_on),
            checked = trigger.on,
            onChange = { onUpdate(trigger.copy(on = it)) },
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        Text(
            text =
                stringResource(
                    if (trigger.on) StringsR.string.trig_torch_help_on else StringsR.string.trig_torch_help_off,
                ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun MediaPlaybackContent(
    trigger: Trigger.MediaPlayback,
    onUpdate: (Trigger.MediaPlayback) -> Unit,
) {
    Column {
        val startsLabel = stringResource(StringsR.string.trig_media_starts)
        val stopsLabel = stringResource(StringsR.string.trig_media_stops)
        NothingEnumSelector(
            label = stringResource(StringsR.string.trig_media_when),
            value = if (trigger.playing) startsLabel else stopsLabel,
            options = listOf(startsLabel, stopsLabel),
            onSelect = { onUpdate(trigger.copy(playing = it == startsLabel)) },
            infoText = stringResource(StringsR.string.trig_media_info),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        AppPicker(
            currentPackage = trigger.packageName ?: "",
            onPkgChange = { onUpdate(trigger.copy(packageName = it.ifBlank { null })) },
        )
        if (trigger.packageName != null) {
            TextButton(onClick = { onUpdate(trigger.copy(packageName = null)) }) {
                Text(stringResource(StringsR.string.trig_media_match_any), fontFamily = NothingFonts.mono())
            }
        }
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        HelpText(
            text = stringResource(StringsR.string.trig_media_help),
        )
    }
}

@Composable
private fun NotificationContent(
    trigger: Trigger.Notification,
    onUpdate: (Trigger.Notification) -> Unit,
) {
    val context = LocalContext.current
    val appLabel = rememberAppLabelResolver()
    val recent by com.tdvorak.nothingmodes.engine.runtime.ActiveNotifications.snapshots
        .collectAsState(emptyList())

    Column {
        HelpText(
            text = stringResource(StringsR.string.trig_notif_help),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        var pickingApp by remember { mutableStateOf(false) }
        val oneApp = pickingApp || trigger.pkg.isNotBlank()
        val anyAppLabel = stringResource(StringsR.string.trig_notif_any_app)
        val oneAppLabel = stringResource(StringsR.string.trig_notif_one_app)
        NothingEnumSelector(
            label = stringResource(StringsR.string.trig_notif_from),
            value = if (oneApp) oneAppLabel else anyAppLabel,
            options = listOf(anyAppLabel, oneAppLabel),
            onSelect = {
                pickingApp = it == oneAppLabel
                if (!pickingApp) onUpdate(trigger.copy(pkg = ""))
            },
            infoText = stringResource(StringsR.string.trig_notif_any_info),
        )
        if (oneApp) {
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            AppPicker(
                currentPackage = trigger.pkg,
                onPkgChange = { onUpdate(trigger.copy(pkg = it)) },
            )
        }
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        NothingTypedSelector(
            label = stringResource(StringsR.string.trig_match_by),
            selected = trigger.matchMode,
            options = TextMatchMode.entries,
            optionLabel = { localizedEnumLabel(context, it) },
            onSelect = { mode -> onUpdate(trigger.copy(matchMode = mode)) },
            infoText = stringResource(StringsR.string.trig_match_info),
        )
        val verb =
            stringResource(
                when (trigger.matchMode) {
                    TextMatchMode.CONTAINS -> StringsR.string.trig_match_verb_contains
                    TextMatchMode.EXACT -> StringsR.string.trig_match_verb_is
                    TextMatchMode.REGEX -> StringsR.string.trig_match_verb_matches
                },
            )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        NothingInput(
            value = trigger.titleMatch ?: "",
            onValueChange = { onUpdate(trigger.copy(titleMatch = it.ifBlank { null })) },
            label = stringResource(StringsR.string.trig_title_match_label, verb),
            placeholder = stringResource(StringsR.string.trig_title_match_ph),
            infoText = stringResource(StringsR.string.trig_title_match_info, verb),
        )
        RegexHint(trigger.matchMode, trigger.titleMatch)
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        NothingInput(
            value = trigger.textMatch ?: "",
            onValueChange = { onUpdate(trigger.copy(textMatch = it.ifBlank { null })) },
            label = stringResource(StringsR.string.trig_text_match_label, verb),
            placeholder = stringResource(StringsR.string.trig_text_match_ph),
            infoText = stringResource(StringsR.string.trig_text_match_info, verb),
        )
        RegexHint(trigger.matchMode, trigger.textMatch)
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        NothingInput(
            value = trigger.sender ?: "",
            onValueChange = { onUpdate(trigger.copy(sender = it.ifBlank { null })) },
            label = stringResource(StringsR.string.trig_sender_opt),
            placeholder = stringResource(StringsR.string.trig_sender_ph),
            infoText = stringResource(StringsR.string.trig_sender_info),
        )

        if (recent.isNotEmpty()) {
            Spacer(modifier = Modifier.height(NothingSpacing.md))
            NothingLabel(text = stringResource(StringsR.string.trig_recent_notifs))
            Spacer(modifier = Modifier.height(NothingSpacing.xs))
            recent.take(10).forEach { notif ->
                NothingListRow(
                    title = notif.title.ifBlank { appLabel(notif.pkg) },
                    subtitle = notif.text,
                    onClick = {
                        onUpdate(
                            trigger.copy(
                                pkg = notif.pkg,
                                titleMatch = notif.title.ifBlank { null },
                                textMatch = notif.text.ifBlank { null },
                            ),
                        )
                    },
                    modifier = Modifier.padding(horizontal = NothingSpacing.md),
                )
                Spacer(modifier = Modifier.height(NothingSpacing.xs))
            }
        } else {
            Spacer(modifier = Modifier.height(NothingSpacing.md))
            HelpText(
                text = stringResource(StringsR.string.trig_no_recent_notifs),
            )
        }
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        BooleanRow(
            label = stringResource(StringsR.string.trig_group_convo),
            checked = trigger.isGroup == true,
            onChange = { onUpdate(trigger.copy(isGroup = if (it) true else null)) },
        )
        HelpText(
            text = stringResource(StringsR.string.trig_group_convo_help),
        )
    }
}

@Composable
private fun RegexHint(
    mode: TextMatchMode,
    pattern: String?,
) {
    if (mode == TextMatchMode.REGEX && pattern != null && !TextMatcher.isValidRegex(pattern)) {
        HelpText(text = stringResource(StringsR.string.trig_invalid_regex))
    }
}

@Composable
private fun PhoneStateContent(
    trigger: Trigger.PhoneState,
    onUpdate: (Trigger.PhoneState) -> Unit,
) {
    val isSms = trigger.event == PhoneEvent.SMS_RECEIVED
    val wantsCaller = !isSms && !trigger.number.isNullOrBlank()
    val gatePermission =
        if (isSms) Manifest.permission.RECEIVE_SMS else Manifest.permission.READ_PHONE_STATE
    val ctx = LocalContext.current
    val gateCopy = permissionDisclosure(gatePermission, ctx)
    Column {
        PhoneEvent.entries.forEach { event ->
            RadioOption(
                text = localizedEnumLabel(ctx, event),
                selected = trigger.event == event,
                onClick = {
                    val base = trigger.copy(event = event)
                    onUpdate(if (event == PhoneEvent.SMS_RECEIVED) base else base.copy(textMatch = null))
                },
            )
        }
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        PermissionGate(
            permissions = listOf(gatePermission),
            rationale =
                stringResource(
                    if (isSms) {
                        StringsR.string.trig_sms_rationale
                    } else {
                        StringsR.string.trig_call_rationale
                    },
                ),
            disclosure = gateCopy.body,
            disclosureTitle = gateCopy.title,
        ) {
            Column {
                PhoneNumberField(
                    value = trigger.number,
                    onValueChange = { onUpdate(trigger.copy(number = it)) },
                    label =
                        stringResource(
                            if (isSms) {
                                StringsR.string.trig_sender_number_opt
                            } else {
                                StringsR.string.trig_caller_number_opt
                            },
                        ),
                )
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                ContactNumberPickerButton(
                    onNumber = { raw ->
                        val defaultRegion = Locale.getDefault().country.ifBlank { "US" }
                        val formatted = PhoneNumberFormatter.formatToE164(raw, defaultRegion)
                        onUpdate(trigger.copy(number = formatted ?: raw))
                    },
                    text = stringResource(StringsR.string.cfg_pick_contact),
                )
                if (isSms) {
                    Spacer(modifier = Modifier.height(NothingSpacing.sm))
                    NothingInput(
                        value = trigger.textMatch ?: "",
                        onValueChange = { onUpdate(trigger.copy(textMatch = it.ifBlank { null })) },
                        label = stringResource(StringsR.string.trig_sms_text_contains),
                    )
                }
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                Text(
                    text =
                        if (isSms) {
                            stringResource(StringsR.string.trig_sms_matches)
                        } else {
                            stringResource(
                                StringsR.string.trig_call_matches,
                                localizedEnumLabel(ctx, trigger.event).lowercase(),
                            )
                        },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (wantsCaller) {
                    val caller = permissionDisclosure(Manifest.permission.READ_CALL_LOG, ctx)
                    Spacer(modifier = Modifier.height(NothingSpacing.sm))
                    PermissionGate(
                        permissions = listOf(Manifest.permission.READ_CALL_LOG),
                        rationale = stringResource(StringsR.string.trig_caller_rationale),
                        disclosure = caller.body,
                        disclosureTitle = caller.title,
                    ) {
                        HelpText(
                            text = stringResource(StringsR.string.trig_caller_match_on),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConnectivityContent(
    trigger: Trigger.Connectivity,
    onUpdate: (Trigger.Connectivity) -> Unit,
) {
    val ctx = LocalContext.current
    Column {
        NothingTypedSelector(
            label = stringResource(StringsR.string.trig_medium),
            selected = trigger.medium,
            // POWER has no connectivity producer — the Charger trigger covers it.
            options = ConnMedium.entries.filter { it != ConnMedium.POWER },
            optionLabel = { localizedEnumLabel(ctx, it) },
            onSelect = { onUpdate(trigger.copy(medium = it)) },
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        NothingTypedSelector(
            label = stringResource(StringsR.string.trig_state),
            selected = trigger.state,
            options = ConnState.entries,
            optionLabel = { localizedEnumLabel(ctx, it) },
            onSelect = { onUpdate(trigger.copy(state = it)) },
        )
        if (trigger.medium == ConnMedium.WIFI) {
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingInput(
                value = trigger.match ?: "",
                onValueChange = { onUpdate(trigger.copy(match = it.ifBlank { null })) },
                label = stringResource(StringsR.string.cond_cfg_ssid_any),
            )
        }
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        HelpText(text = stringResource(StringsR.string.trig_conn_help))
    }
}

@Composable
private fun BluetoothDeviceContent(
    trigger: Trigger.BluetoothDevice,
    onUpdate: (Trigger.BluetoothDevice) -> Unit,
) {
    val context = LocalContext.current
    var showDevicePicker by remember { mutableStateOf(false) }
    Column {
        NothingTypedSelector(
            label = stringResource(StringsR.string.trig_state),
            selected = trigger.state,
            options = ConnState.entries,
            optionLabel = { localizedEnumLabel(context, it) },
            onSelect = { onUpdate(trigger.copy(state = it)) },
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        // Paired-device picker — no system picker exists, so list bonded devices.
        // Needs BLUETOOTH_CONNECT (and SCAN for discovery-adjacent reads).
        PermissionGate(
            permissions =
                listOf(
                    android.Manifest.permission.BLUETOOTH_CONNECT,
                    android.Manifest.permission.BLUETOOTH_SCAN,
                ),
            rationale = stringResource(StringsR.string.cfg_nearby_rationale),
            disclosure =
                combinedDisclosure(
                    listOf(
                        android.Manifest.permission.BLUETOOTH_CONNECT,
                        android.Manifest.permission.BLUETOOTH_SCAN,
                    ),
                    LocalContext.current,
                ),
            disclosureTitle = stringResource(StringsR.string.cfg_nearby_devices),
        ) {
            NothingPillButton(
                text = stringResource(StringsR.string.cfg_pick_paired_device),
                onClick = { showDevicePicker = true },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        NothingInput(
            value = trigger.deviceName ?: "",
            onValueChange = { onUpdate(trigger.copy(deviceName = it.ifBlank { null })) },
            label = stringResource(StringsR.string.cond_cfg_device_name_any),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        NothingInput(
            value = trigger.deviceAddress ?: "",
            onValueChange = { onUpdate(trigger.copy(deviceAddress = it.ifBlank { null })) },
            label = stringResource(StringsR.string.trig_bt_mac_any),
            infoText = stringResource(StringsR.string.trig_bt_mac_info),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        HelpText(text = stringResource(StringsR.string.trig_bt_help))
    }
    if (showDevicePicker) {
        BondedDevicePickerDialog(
            onSelect = { name, address ->
                onUpdate(
                    trigger.copy(
                        deviceName = name,
                        deviceAddress = address,
                    ),
                )
                showDevicePicker = false
            },
            onDismiss = { showDevicePicker = false },
        )
    }
}

@Composable
private fun WifiConnectedContent(
    trigger: Trigger.WifiConnected,
    onUpdate: (Trigger.WifiConnected) -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    Column {
        // Android exposes no system Wi-Fi picker — offer the current network
        // as a one-tap fill, manual entry stays for anything else.
        NothingPillButton(
            text = stringResource(StringsR.string.trig_use_current_network),
            onClick = {
                val ssid = currentSsid(context)
                if (ssid != null) {
                    onUpdate(trigger.copy(ssid = ssid))
                } else {
                    Toast.makeText(context, resources.getString(StringsR.string.trig_no_wifi_connected), Toast.LENGTH_SHORT).show()
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        NothingInput(
            value = trigger.ssid ?: "",
            onValueChange = { onUpdate(trigger.copy(ssid = it.ifBlank { null })) },
            label = stringResource(StringsR.string.trig_ssid_network_any),
            infoText = stringResource(StringsR.string.trig_ssid_network_info),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        HelpText(text = stringResource(StringsR.string.trig_wifi_help))
    }
}

/** SSID of the connected Wi-Fi network, or null. Needs location permission. */
private fun currentSsid(context: android.content.Context): String? =
    runCatching {
        val granted =
            context.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED ||
                context.checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
        if (!granted) return null
        ssidFromConnectivity(context) ?: ssidFromWifiManager(context)
    }.getOrNull()

private fun ssidFromConnectivity(context: android.content.Context): String? {
    if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S) return null
    val cm = context.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager ?: return null
    val network = cm.activeNetwork ?: return null
    val caps = cm.getNetworkCapabilities(network) ?: return null
    val info = caps.transportInfo as? android.net.wifi.WifiInfo ?: return null
    return info.ssid?.takeUnless { it == android.net.wifi.WifiManager.UNKNOWN_SSID }?.removeSurrounding("\"")
}

@Suppress("DEPRECATION")
private fun ssidFromWifiManager(context: android.content.Context): String? {
    val wm = context.applicationContext.getSystemService(android.content.Context.WIFI_SERVICE) as? android.net.wifi.WifiManager
    return wm
        ?.connectionInfo
        ?.ssid
        ?.takeUnless { it == android.net.wifi.WifiManager.UNKNOWN_SSID }
        ?.removeSurrounding("\"")
}

@Composable
private fun SolarContent(
    trigger: Trigger.Solar,
    caps: DeviceCapabilities,
    onUpdate: (Trigger.Solar) -> Unit,
) {
    Column {
        ExactAlarmWarning(caps)
        val sunriseLabel = stringResource(StringsR.string.trig_sunrise)
        val sunsetLabel = stringResource(StringsR.string.trig_sunset)
        NothingEnumSelector(
            label = stringResource(StringsR.string.trig_solar_event),
            value = if (trigger.event == SolarEvent.SUNRISE) sunriseLabel else sunsetLabel,
            options = listOf(sunriseLabel, sunsetLabel),
            onSelect = { onUpdate(trigger.copy(event = if (it == sunriseLabel) SolarEvent.SUNRISE else SolarEvent.SUNSET)) },
            infoText = stringResource(StringsR.string.trig_solar_info),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        // Keep the raw text locally: "-" is a necessary intermediate while
        // typing a negative offset, but it is not a valid integer to save yet.
        var offsetText by remember {
            mutableStateOf(trigger.offsetMinutes.takeIf { it != 0 }?.toString() ?: "")
        }
        NothingInput(
            value = offsetText,
            onValueChange = { raw ->
                var value = raw.filterIndexed { index, c -> c.isDigit() || (c == '-' && index == 0) }.take(4)
                val parsed = value.toIntOrNull()
                if (parsed != null && parsed !in -720..720) {
                    value = parsed.coerceIn(-720, 720).toString()
                }
                offsetText = value
                when {
                    value.toIntOrNull() != null -> onUpdate(trigger.copy(offsetMinutes = value.toInt()))
                    value.isBlank() || value == "-" -> onUpdate(trigger.copy(offsetMinutes = 0))
                }
            },
            label = stringResource(StringsR.string.trig_offset_opt),
            infoText = stringResource(StringsR.string.trig_offset_info),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        val fixed = trigger.lat != null && trigger.lng != null
        BooleanRow(
            label = stringResource(StringsR.string.trig_fixed_location),
            checked = fixed,
            onChange = { enabled ->
                if (enabled) {
                    onUpdate(trigger.copy(lat = trigger.lat ?: 0.0, lng = trigger.lng ?: 0.0))
                } else {
                    onUpdate(trigger.copy(lat = null, lng = null))
                }
            },
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        if (fixed) {
            com.tdvorak.nothingmodes.ui.components.LocationMapPicker(
                lat = trigger.lat ?: 0.0,
                lng = trigger.lng ?: 0.0,
                radiusM = 1000.0,
                onPick = { lat, lng -> onUpdate(trigger.copy(lat = lat, lng = lng)) },
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            HelpText(
                text = stringResource(StringsR.string.trig_fixed_loc_help),
            )
        } else {
            val ctx = LocalContext.current
            val disclosure = permissionDisclosure(android.Manifest.permission.ACCESS_COARSE_LOCATION, ctx)
            PermissionGate(
                permissions = listOf(android.Manifest.permission.ACCESS_COARSE_LOCATION),
                rationale = stringResource(StringsR.string.trig_solar_cached_rationale),
                disclosure = disclosure.body,
                disclosureTitle = disclosure.title,
            ) {
                HelpText(
                    text = stringResource(StringsR.string.trig_solar_cached_help),
                )
            }
        }
    }
}

@Composable
private fun GeofenceContent(
    trigger: Trigger.Geofence,
    onUpdate: (Trigger.Geofence) -> Unit,
) {
    val units = rememberUnits()
    Column {
        PermissionGate(
            permissions =
                listOf(
                    android.Manifest.permission.ACCESS_FINE_LOCATION,
                    android.Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            rationale = stringResource(StringsR.string.trig_geofence_rationale),
            disclosure = stringResource(StringsR.string.trig_geofence_disclosure),
            modifier = Modifier.fillMaxWidth(),
        ) {
            com.tdvorak.nothingmodes.ui.components.LocationMapPicker(
                lat = trigger.lat,
                lng = trigger.lng,
                radiusM = trigger.radiusM,
                onPick = { lat, lng -> onUpdate(trigger.copy(lat = lat, lng = lng)) },
            )
        }

        // Foreground permission alone leaves the fence dead in the
        // background — surface the "Allow all the time" requirement here.
        BackgroundLocationGate()

        Spacer(modifier = Modifier.height(NothingSpacing.sm))

        // Show coordinates as read-only text (set by the button above or manually if needed).
        Text(
            text = stringResource(StringsR.string.trig_location_line, String.format("%.4f", trigger.lat), String.format("%.4f", trigger.lng)),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = NothingFonts.mono(),
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        NothingInput(
            value = units.distanceToInput(trigger.radiusM),
            onValueChange = {
                onUpdate(
                    trigger.copy(radiusM = units.inputToDistance(it) ?: trigger.radiusM),
                )
            },
            label = stringResource(StringsR.string.trig_radius_short, units.distanceUnitShort),
            infoText =
                stringResource(
                    if (units.miles) StringsR.string.trig_radius_geo_ft else StringsR.string.trig_radius_geo_m,
                ),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        val ctx = LocalContext.current
        NothingTypedSelector(
            label = stringResource(StringsR.string.trig_transition),
            selected = trigger.transition,
            options = Transition.entries,
            optionLabel = { localizedEnumLabel(ctx, it) },
            onSelect = { onUpdate(trigger.copy(transition = it)) },
            infoText = stringResource(StringsR.string.trig_transition_info),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        NothingInput(
            value = (trigger.loiteringDelayMs / 1000).toString(),
            onValueChange = {
                val seconds = it.toLongOrNull() ?: (trigger.loiteringDelayMs / 1000)
                onUpdate(trigger.copy(loiteringDelayMs = seconds * 1000))
            },
            label = stringResource(StringsR.string.trig_dwell_delay),
            infoText = stringResource(StringsR.string.trig_dwell_info),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))

        val leaveLabel =
            stringResource(
                if (trigger.transition == Transition.EXIT) StringsR.string.trig_end_when_arrive else StringsR.string.trig_end_when_leave,
            )
        val manualStop = stringResource(StringsR.string.trig_geofence_manual_stop)
        val gatedOnly = stringResource(StringsR.string.trig_geofence_gated_only)
        fun endLabel(mode: GeofenceEndMode): String =
            when (mode) {
                GeofenceEndMode.MANUAL -> manualStop
                GeofenceEndMode.ON_EXIT -> leaveLabel
                GeofenceEndMode.GATED -> gatedOnly
            }
        val endLabels = GeofenceEndMode.entries.associateWith { endLabel(it) }
        NothingEnumSelector(
            label = stringResource(StringsR.string.trig_deactivation),
            value = endLabel(trigger.endMode),
            options = GeofenceEndMode.entries.map { endLabels.getValue(it) },
            onSelect = { selected ->
                onUpdate(
                    trigger.copy(
                        endMode = GeofenceEndMode.entries.first { endLabels.getValue(it) == selected },
                    ),
                )
            },
            infoText = stringResource(StringsR.string.trig_deactivation_info, leaveLabel),
        )
        if (trigger.endMode == GeofenceEndMode.GATED) {
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            val ctx = LocalContext.current
            val resources = LocalResources.current
            NothingTypedSelector(
                label = stringResource(StringsR.string.trig_end_allowed_when),
                selected = trigger.gate,
                options = GateDirection.entries,
                optionLabel = {
                    resources.getString(
                        if (it == GateDirection.INSIDE) {
                            StringsR.string.enum_gate_inside_area
                        } else {
                            StringsR.string.enum_gate_outside_area
                        },
                    )
                },
                onSelect = { selected -> onUpdate(trigger.copy(gate = selected)) },
                infoText = stringResource(StringsR.string.trig_end_allowed_info),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingInput(
                value = trigger.snoozeMinutes.toString(),
                onValueChange = {
                    onUpdate(trigger.copy(snoozeMinutes = it.toIntOrNull() ?: trigger.snoozeMinutes))
                },
                label = stringResource(StringsR.string.trig_snooze_min),
                infoText = stringResource(StringsR.string.trig_snooze_info),
            )
        }

        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        HelpText(text = stringResource(StringsR.string.trig_geofence_help))
    }
}

/**
 * Foreground "while in use" location is not enough for geofences — Android
 * only delivers transitions to a backgrounded app when location is set to
 * "Allow all the time". On API 30+ that grant lives in system Settings, so
 * this card deep-links there after a disclosure. On API 29 the same
 * disclosure is shown, then the permission is requested.
 */
@Composable
private fun BackgroundLocationGate(modifier: Modifier = Modifier) {
    if (!SdkCompat.supportsBackgroundLocationGate()) return
    val context = LocalContext.current
    fun granted(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_BACKGROUND_LOCATION,
            ) == PackageManager.PERMISSION_GRANTED

    var allowed by remember { mutableStateOf(granted()) }
    var showDisclosure by remember { mutableStateOf(false) }
    val launcher =
        androidx.activity.compose.rememberLauncherForActivityResult(
            androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
        ) { allowed = granted() }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer =
            androidx.lifecycle.LifecycleEventObserver { _, event ->
                if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) allowed = granted()
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (allowed) return
    NothingCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(NothingSpacing.md),
            verticalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
        ) {
            Text(
                text = stringResource(StringsR.string.trig_bg_loc_required),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontFamily = NothingFonts.mono(),
            )
            Text(
                text = stringResource(StringsR.string.trig_bg_loc_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = NothingFonts.mono(),
            )
            NothingPillButton(
                text = stringResource(StringsR.string.trig_bg_loc_btn),
                onClick = { showDisclosure = true },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (showDisclosure) {
        val copy = permissionDisclosure(Manifest.permission.ACCESS_BACKGROUND_LOCATION, context)
        PermissionDisclosureDialog(
            title = copy.title,
            body = copy.body,
            onConfirm = {
                showDisclosure = false
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    openSystemSettings(
                        context,
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null),
                        ),
                    )
                } else {
                    launcher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                }
            },
            onDismiss = { showDisclosure = false },
        )
    }
}

/** Resolve an address/place name to coordinates via the system Geocoder (no extra deps). */
private suspend fun geocodeAddress(
    context: android.content.Context,
    query: String,
): android.location.Address? =
    withContext(Dispatchers.IO) {
        runCatching {
            val geocoder = android.location.Geocoder(context, Locale.getDefault())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocationName(query, 1) { results ->
                        cont.resume(results.firstOrNull())
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocationName(query, 1)?.firstOrNull()
            }
        }.getOrNull()
    }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalendarEventContent(
    trigger: Trigger.CalendarEvent,
    onUpdate: (Trigger) -> Unit,
) {
    var showEventPicker by remember { mutableStateOf(false) }
    var manualMode by remember { mutableStateOf(trigger.titleMatch != null) }

    val pickedEventsLabel = stringResource(StringsR.string.trig_cal_picked_events)
    val titleMatchLabel = stringResource(StringsR.string.trig_cal_title_match)
    PermissionGate(
        permissions = listOf(android.Manifest.permission.READ_CALENDAR),
        rationale = stringResource(StringsR.string.trig_cal_rationale),
        disclosure = stringResource(StringsR.string.trig_cal_disclosure),
    ) {
        Column {
            NothingEnumSelector(
                label = stringResource(StringsR.string.trig_cal_match_by),
                value = if (manualMode) titleMatchLabel else pickedEventsLabel,
                options = listOf(pickedEventsLabel, titleMatchLabel),
                onSelect = { sel ->
                    manualMode = sel == titleMatchLabel
                    // Keep the two match modes exclusive — events win silently
                    // otherwise, which reads as the title filter not working.
                    onUpdate(
                        if (manualMode) {
                            trigger.copy(events = emptyList())
                        } else {
                            trigger.copy(titleMatch = null)
                        },
                    )
                },
                infoText = stringResource(StringsR.string.trig_cal_match_info),
            )

            if (manualMode) {
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                NothingInput(
                    value = trigger.titleMatch ?: "",
                    onValueChange = { onUpdate(trigger.copy(titleMatch = it.ifBlank { null }, events = emptyList())) },
                    label = stringResource(StringsR.string.trig_cal_title_contains),
                    placeholder = stringResource(StringsR.string.trig_ph_cal_gym),
                    infoText = stringResource(StringsR.string.cond_cfg_event_info),
                )
            } else {
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                NothingPillButton(
                    text = stringResource(StringsR.string.trig_browse_events),
                    onClick = { showEventPicker = true },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (!manualMode && trigger.events.isNotEmpty()) {
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = NothingShapes.input,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(NothingSpacing.md)) {
                        Text(
                            text = stringResource(StringsR.string.trig_selected_count, trigger.events.size),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontFamily = NothingFonts.mono(),
                        )
                        trigger.events.forEach { picked ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onUpdate(
                                                trigger.copy(
                                                    events =
                                                        trigger.events.filterNot {
                                                            it.eventId == picked.eventId
                                                        },
                                                ),
                                            )
                                        },
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = picked.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontFamily = NothingFonts.mono(),
                                    )
                                    if (picked.calendarName.isNotBlank()) {
                                        Text(
                                            text = picked.calendarName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontFamily = NothingFonts.mono(),
                                        )
                                    }
                                }
                                Text(
                                    text = stringResource(StringsR.string.trig_remove_upper),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NothingColors.accent,
                                    fontFamily = NothingFonts.mono(),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            val ctx = LocalContext.current
            NothingTypedSelector(
                label = stringResource(StringsR.string.trig_cal_direction),
                selected = trigger.direction,
                options = CalendarDirection.entries,
                optionLabel = { localizedEnumLabel(ctx, it) },
                onSelect = { onUpdate(trigger.copy(direction = it)) },
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            HelpText(
                text =
                    stringResource(
                        if (manualMode) StringsR.string.trig_cal_help_manual else StringsR.string.trig_cal_help_picked,
                    ),
            )
        }
    }

    if (showEventPicker) {
        com.tdvorak.nothingmodes.ui.components.CalendarEventPickerDialog(
            initialCalendarId = trigger.calendarId,
            initialSelectedIds = trigger.events.map { it.eventId }.toSet(),
            onSelect = { picked ->
                onUpdate(
                    trigger.copy(
                        events =
                            picked.map {
                                PickedCalendarEvent(it.eventId, it.title, it.calendarName)
                            },
                        titleMatch = null,
                        calendarId = null,
                    ),
                )
                showEventPicker = false
            },
            onDismiss = { showEventPicker = false },
        )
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

@Composable
private fun NothingLabel(text: String) {
    com.tdvorak.nothingmodes.ui.theme
        .NothingLabel(text = text)
}

@Composable
internal fun HelpText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontFamily = NothingFonts.mono(),
    )
}

@Composable
private fun ExactAlarmWarning(caps: DeviceCapabilities) {
    if (!SdkCompat.supportsExactAlarmApi() || caps.hasExactAlarm) return
    val context = LocalContext.current
    var showDisclosure by remember { mutableStateOf(false) }
    Column {
        HelpText(
            text = stringResource(StringsR.string.trig_exact_alarm_hint),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        NothingPillButton(
            text = stringResource(StringsR.string.trig_grant_exact_alarm),
            onClick = { showDisclosure = true },
        )
        Spacer(modifier = Modifier.height(NothingSpacing.md))
    }
    if (showDisclosure) {
        val copy = specialAccessDisclosure(SpecialAccess.EXACT_ALARM, LocalContext.current)
        PermissionDisclosureDialog(
            title = copy.title,
            body = copy.body,
            onConfirm = {
                showDisclosure = false
                openSystemSettings(
                    context,
                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                        data = Uri.parse("package:${context.packageName}")
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    },
                )
            },
            onDismiss = { showDisclosure = false },
        )
    }
}

@Composable
private fun IntervalContent(
    trigger: Trigger.Interval,
    onUpdate: (Trigger) -> Unit,
    onValid: (Boolean) -> Unit,
) {
    var input by remember { mutableStateOf(trigger.intervalMs.toString()) }
    val valid = input.toLongOrNull()?.let { it in Trigger.Interval.RANGE_MS } == true
    LaunchedEffect(valid) { onValid(valid) }
    Column(verticalArrangement = Arrangement.spacedBy(NothingSpacing.sm)) {
        NothingTypedSelector(
            label = stringResource(StringsR.string.interval_title),
            selected = trigger.intervalMs,
            options = listOf(1L, 100L, 500L, 1_000L, 5_000L, 15_000L, 30_000L, 60_000L, 300_000L, 3_600_000L),
            optionLabel = { intervalLabel(it) },
            onSelect = {
                input = it.toString()
                onUpdate(Trigger.Interval(it))
            },
        )
        NothingInput(
            value = input,
            onValueChange = { value ->
                input = value
                value.toLongOrNull()?.takeIf { it in Trigger.Interval.RANGE_MS }?.let { onUpdate(Trigger.Interval(it)) }
            },
            label = stringResource(StringsR.string.interval_hint),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        if (!valid) {
            Text(
                stringResource(StringsR.string.interval_invalid, intervalLabel(trigger.intervalMs)),
                color = MaterialTheme.colorScheme.error,
            )
        }
        HelpText(stringResource(StringsR.string.interval_monitor))
        if (trigger.intervalMs < Trigger.Interval.RECOMMENDED_MIN_MS) {
            Text(
                stringResource(StringsR.string.interval_too_fast),
                color = NothingColors.warning,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (trigger.intervalMs < 60_000) {
            Text(
                stringResource(StringsR.string.interval_battery),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}
