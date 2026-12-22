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
import androidx.compose.ui.platform.LocalContext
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
import com.tdvorak.nothingmodes.ui.util.isHardwareBlocked
import com.tdvorak.nothingmodes.ui.util.missingCapabilityHint
import com.tdvorak.nothingmodes.ui.util.rememberUnits
import com.tdvorak.nothingmodes.ui.util.requirementBadges
import com.tdvorak.nothingmodes.ui.util.popBackStackOr
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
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

private val BOOL_VALUES = listOf("true" to "On", "false" to "Off")

/** Android thermal severity levels — PowerManager.THERMAL_STATUS_*. */
private val THERMAL_VALUES =
    listOf(
        "0" to "None",
        "1" to "Light",
        "2" to "Moderate",
        "3" to "Severe",
        "4" to "Critical",
        "5" to "Emergency",
        "6" to "Shutdown",
    )

private val VOLUME_STREAMS =
    listOf(
        DeviceStateKeys.VOLUME_MEDIA to "Media",
        DeviceStateKeys.VOLUME_RING to "Ring",
        DeviceStateKeys.VOLUME_ALARM to "Alarm",
    )

private fun deviceStateSpecs(): List<DeviceStateSpec> =
    listOf(
        // Battery — charging on/off lives on the dedicated Charger trigger.
        DeviceStateSpec(DeviceStateKeys.POWER_SAVING, "Battery", Icons.Outlined.BatterySaver, BOOL_VALUES,
            info = "Fires when the system battery saver turns on or off."),
        DeviceStateSpec(DeviceStateKeys.CHARGING_LIMIT, "Battery", Icons.Outlined.BatteryChargingFull, null,
            info = "Nothing OS charge limit percent (battery protection). Fires when the limit value changes."),
        DeviceStateSpec(DeviceStateKeys.BATTERY_SHARE, "Battery", Icons.Outlined.BatteryChargingFull, BOOL_VALUES,
            info = "Nothing OS reverse wireless charging (battery share). Fires when it turns on or off."),
        // Device
        DeviceStateSpec(DeviceStateKeys.DND_ACTIVE, "Device", Icons.Outlined.DoNotDisturbOn, BOOL_VALUES,
            info = "Fires when Do Not Disturb turns on or off."),
        DeviceStateSpec(DeviceStateKeys.RINGER_MODE, "Device", Icons.Outlined.VolumeUp, listOf("normal" to "Normal", "vibrate" to "Vibrate", "silent" to "Silent"),
            info = "Fires when the ringer switches between normal, vibrate, and silent."),
        DeviceStateSpec(DeviceStateKeys.VOLUME_MEDIA, "Device", Icons.Outlined.VolumeUp, null,
            label = "Volume",
            info = "Fires when the picked volume stream changes — or reaches a level.",
            altKeys = VOLUME_STREAMS),
        DeviceStateSpec(DeviceStateKeys.HEADPHONES, "Device", Icons.Outlined.Headphones, BOOL_VALUES,
            info = "Fires when headphones connect or disconnect — wired, Bluetooth, BLE, and USB headsets all count."),
        DeviceStateSpec(DeviceStateKeys.DARK_MODE, "Device", Icons.Outlined.DarkMode, BOOL_VALUES,
            info = "Fires when the system dark theme turns on or off."),
        DeviceStateSpec(DeviceStateKeys.ORIENTATION, "Device", Icons.Outlined.Rotate90DegreesCcw, listOf("portrait" to "Portrait", "landscape" to "Landscape"),
            info = "Fires when the phone rotates between portrait and landscape. Auto-rotate must be on for the sensor to drive this."),
        DeviceStateSpec(DeviceStateKeys.PROXIMITY, "Device", Icons.Outlined.NearMe, listOf("near" to "Near (covered)", "far" to "Far (uncovered)"),
            info = "Fires when the phone is covered (pocket, face-down, a hand over it) or uncovered. Great for pocket-on/off automations."),
        DeviceStateSpec(DeviceStateKeys.AMBIENT_LIGHT, "Device", Icons.Outlined.WbSunny, listOf("dark" to "Dark", "dim" to "Dim", "bright" to "Bright"),
            info = "Fires when ambient light crosses coarse buckets: under 1 lux is dark, 1–39 lux dim, 40+ lux bright."),
        DeviceStateSpec(DeviceStateKeys.PRESSURE_HPA, "Device", Icons.Outlined.Speed, null,
            info = "Fires when barometric pressure changes by at least 1 hPa. No events are produced on devices without a pressure sensor."),
        DeviceStateSpec(DeviceStateKeys.RELATIVE_HUMIDITY, "Device", Icons.Outlined.WaterDrop, null,
            info = "Fires when relative humidity changes by at least 1 percent. No events are produced on devices without a humidity sensor."),
        DeviceStateSpec(DeviceStateKeys.AUTO_ROTATE, "Device", Icons.Outlined.ScreenRotation, BOOL_VALUES,
            info = "Fires when auto-rotate turns on or off."),
        DeviceStateSpec(DeviceStateKeys.AOD, "Device", Icons.Outlined.WatchLater, BOOL_VALUES,
            info = "Fires when Always-on Display turns on or off."),
        DeviceStateSpec(DeviceStateKeys.DOZE_IDLE, "Device", Icons.Outlined.Bedtime, BOOL_VALUES,
            info = "Fires when Android enters or leaves deep Doze idle mode. Use it to react when background work is being deferred."),
        DeviceStateSpec(DeviceStateKeys.EXTERNAL_DISPLAY, "Device", Icons.Outlined.Cast, BOOL_VALUES,
            label = "External display / casting",
            info = "Fires when a TV, monitor or screen-mirroring target connects or disconnects. Sending one video to a Chromecast does not count; mirroring the screen does."),
        DeviceStateSpec(DeviceStateKeys.THERMAL, "Device", Icons.Outlined.Thermostat, THERMAL_VALUES,
            info = "Android thermal severity level (0–6), reported by the system — not a temperature. " +
                "0 none, 1 light, 2 moderate, 3 severe, 4 critical, 5 emergency, 6 shutdown."),
        // Connections
        DeviceStateSpec(DeviceStateKeys.WIFI_RADIO, "Connections", Icons.Outlined.Wifi, BOOL_VALUES,
            info = "Fires when the Wi-Fi radio turns on or off."),
        DeviceStateSpec(DeviceStateKeys.BLUETOOTH_RADIO, "Connections", Icons.Outlined.Bluetooth, BOOL_VALUES,
            info = "Fires when the Bluetooth radio turns on or off."),
        DeviceStateSpec(DeviceStateKeys.NFC, "Connections", Icons.Outlined.Nfc, BOOL_VALUES,
            info = "Fires when NFC turns on or off."),
        DeviceStateSpec(DeviceStateKeys.LOCATION, "Location", Icons.Outlined.LocationOn, BOOL_VALUES,
            info = "Fires when location services turn on or off."),
        DeviceStateSpec(DeviceStateKeys.HOTSPOT, "Connections", Icons.Outlined.WifiTethering, BOOL_VALUES,
            info = "Fires when the mobile hotspot turns on or off."),
        DeviceStateSpec(DeviceStateKeys.MOBILE_DATA, "Connections", Icons.Outlined.SignalCellularAlt, BOOL_VALUES,
            info = "Fires when mobile data turns on or off."),
        DeviceStateSpec(DeviceStateKeys.DATA_SAVER, "Connections", Icons.Outlined.DataSaverOn, BOOL_VALUES,
            info = "Fires when data saver turns on or off."),
        DeviceStateSpec(DeviceStateKeys.AIRPLANE, "Connections", Icons.Outlined.AirplanemodeActive, BOOL_VALUES,
            info = "Fires when airplane mode turns on or off."),
        // Glyph
        DeviceStateSpec(DeviceStateKeys.GLYPH_INTERFACE, "Glyph", Icons.Outlined.Lightbulb, BOOL_VALUES,
            info = "Fires when the Nothing Glyph interface (the rear LED lights master switch) turns on or off."),
        DeviceStateSpec(DeviceStateKeys.GLYPH_CHARGE_LED, "Glyph", Icons.Outlined.FlashlightOn, BOOL_VALUES,
            info = "Fires when the Glyph charging indicator LED turns on or off."),
    )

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

private fun triggerTypes(): List<TriggerType> =
    listOf(
        // Time / Day covers one-shot times AND windowed modes — toggle inside.
        TriggerType("Time / Day", "Schedule", Icons.Outlined.Schedule, Trigger.Time(cron = "0 12 * * *", tz = defaultTimeZone())),
        TriggerType("Sunrise / sunset", "Schedule", Icons.Outlined.WbTwilight, Trigger.Solar(SolarEvent.SUNRISE)),
        TriggerType("Calendar", "Schedule", Icons.Outlined.CalendarMonth, Trigger.CalendarEvent()),
        TriggerType("Manual", "Manual", Icons.Outlined.TouchApp, Trigger.Manual),
        TriggerType("Boot", "Device", Icons.Outlined.PowerSettingsNew, Trigger.Boot),
        TriggerType("Screenshot", "Device", Icons.Outlined.Devices, Trigger.ScreenshotTaken),
        TriggerType("NFC tag", "Device", Icons.Outlined.Nfc, Trigger.NfcTag()),
        TriggerType("Screen", "Device", Icons.Outlined.Devices, Trigger.ScreenStateTrigger(ScreenState.ON)),
        TriggerType("Battery", "Battery", Icons.Outlined.BatteryFull, Trigger.BatteryLevel(20)),
        TriggerType("Charger", "Battery", Icons.Outlined.BatteryChargingFull, Trigger.ChargerConnected()),
        TriggerType("Device unlocked", "Device", Icons.Outlined.LockOpen, Trigger.DeviceUnlocked),
        TriggerType("Device locked", "Device", Icons.Outlined.Lock, Trigger.DeviceLocked),
        TriggerType("Flashlight", "Device", Icons.Outlined.FlashlightOn, Trigger.TorchState()),
        TriggerType("Media playback", "Device", Icons.Outlined.PlayCircle, Trigger.MediaPlayback()),
        TriggerType("Media track", "Device", Icons.Outlined.SkipNext, Trigger.MediaTrackChanged()),
        TriggerType("App installed", "Apps", Icons.Outlined.InstallMobile, Trigger.AppInstalledRemoved()),
        TriggerType("Intent received", "Apps", Icons.Outlined.Podcasts, Trigger.IntentReceived("")),
        TriggerType("Headphones", "Connections", Icons.Outlined.Headphones, Trigger.HeadphonesConnected()),
        TriggerType("Failed login", "Device", Icons.Outlined.Password, Trigger.FailedLogin),
        TriggerType("Shake", "Device", Icons.Outlined.Vibration, Trigger.Shake),
        TriggerType("Alarm dismissed", "Time", Icons.Outlined.AlarmOff, Trigger.AlarmDismissed()),
        TriggerType("App opened", "Apps", Icons.Outlined.Apps, Trigger.AppOpened("")),
        TriggerType("App closed", "Apps", Icons.AutoMirrored.Outlined.Logout, Trigger.AppClosed("")),
        TriggerType("Notification", "Apps", Icons.Outlined.Notifications, Trigger.Notification("")),
        TriggerType("Phone", "Connections", Icons.Outlined.Phone, Trigger.PhoneState(PhoneEvent.INCOMING_CALL)),
        TriggerType("Connectivity", "Connections", Icons.Outlined.Wifi, Trigger.Connectivity(ConnMedium.WIFI, ConnState.CONNECTED)),
        TriggerType("Wi-Fi", "Connections", Icons.Outlined.Wifi, Trigger.WifiConnected()),
        TriggerType("Bluetooth", "Connections", Icons.Outlined.Bluetooth, Trigger.BluetoothDevice(ConnState.CONNECTED)),
        TriggerType(
            "Geofence",
            "Location",
            Icons.Outlined.LocationOn,
            // New geofences end on the opposite edge: a "while I'm here" mode
            // that never ends left Location and other settings on (#77).
            Trigger.Geofence(0.0, 0.0, 100.0, Transition.ENTER, endMode = GeofenceEndMode.ON_EXIT),
        ),
    ) +
        deviceStateSpecs().map { spec ->
            TriggerType(
                label = spec.label ?: deviceStateLabel(spec.key),
                category = spec.category,
                icon = spec.icon,
                trigger = Trigger.DeviceState(spec.key, defaultDeviceStateValue(spec)),
                stateKeys = (spec.altKeys.map { it.first } + spec.key).toSet(),
                description = spec.info.ifBlank { null },
            )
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
) {
    val context = LocalContext.current
    val initial =
        remember(triggerJson) {
            runCatching { Json.decodeFromString<Trigger>(triggerJson) }.getOrNull()
                ?: Trigger.Manual
        }
    var trigger by remember { mutableStateOf(initial) }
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
            ?.postTriggerResult(updated)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            NothingTopBar(
                title = stringResource(R.string.picker_configure_trigger),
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
                    triggerTypes().firstOrNull { matchesRow(it, trigger) }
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
                                    text = (currentType?.label ?: triggerTypeLabel(trigger, units)).uppercase(),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontFamily = NothingFonts.sans(),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = triggerTypeDescription(trigger).uppercase(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    letterSpacing = 1.0.sp,
                                )
                            }
                            Text(
                                text = "CHANGE",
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
                        caps = caps,
                    )
                }

                Spacer(modifier = Modifier.height(NothingSpacing.md))
                NothingPillButton(
                    text = "Done",
                    onClick = {
                        navController.previousBackStackEntry
                            ?.savedStateHandle
                            ?.postTriggerResult(trigger)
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

/** Short label for the currently selected trigger type. */
internal fun triggerTypeLabel(
    trigger: Trigger,
    units: DisplayUnits,
): String {
    if (trigger is Trigger.TimeWindow) return "Time window"
    return triggerTypes().firstOrNull { it.trigger::class == trigger::class }?.label
        ?: triggerDescription(trigger, units)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TriggerTypePickerSheet(
    selected: Trigger,
    onSelect: (Trigger) -> Unit,
    onDismiss: () -> Unit,
    caps: DeviceCapabilities,
) {
    val types = remember { triggerTypes() }
    val resolver = remember { CapabilityResolver(caps) }
    var pendingType by remember { mutableStateOf<TriggerType?>(null) }

    val catalogEntries =
        remember(types, caps) {
            types.mapNotNull { type ->
                val required = CapabilityRequirements.derive(type.trigger, emptyList())
                val resolution = resolver.resolve(type.label, required)
                if (isHardwareBlocked(resolution.missing, caps)) return@mapNotNull null
                val badges = requirementBadges(required)
                CatalogEntry(
                    label = type.label,
                    category = type.category,
                    icon = type.icon,
                    description =
                        if (resolution.canRun) {
                            type.description ?: triggerTypeDescription(type.trigger)
                        } else {
                            missingCapabilityHint(
                                badges,
                                resolution.missingReasons.values.firstOrNull() ?: triggerTypeDescription(type.trigger),
                            )
                        },
                    badges = badges,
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
                    "Choose trigger",
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
                )
                NothingCircleIconButton(Icons.Outlined.Close, "Close", onDismiss, subtle = true, sizeDp = 30f)
            }
            CatalogPickerContent(
                entries = catalogEntries,
                onSelect = { entry ->
                    val type = types.firstOrNull { it.label == entry.label } ?: return@CatalogPickerContent
                    val required = CapabilityRequirements.derive(type.trigger, emptyList())
                    if (resolver.resolve(type.label, required).canRun) {
                        onSelect(type.trigger)
                        onDismiss()
                    } else {
                        pendingType = type
                    }
                },
                searchPlaceholder = stringResource(R.string.picker_find_trigger),
                categoryOrder = listOf("Schedule", "Battery", "Device", "Glyph", "Apps", "Connections", "Location", "Manual"),
                isSelected = { entry ->
                    types.firstOrNull { it.label == entry.label }?.let { matchesRow(it, selected) } == true
                },
                horizontalPadding = NothingSpacing.md,
                bottomPadding = NothingSpacing.xxl,
            )
        }
    }

    val context = LocalContext.current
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
    onUpdate: (Trigger) -> Unit,
    caps: DeviceCapabilities,
) {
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
            // Parameterless triggers get a plain-English explainer so the
            // config sheet isn't an empty card with one word on it.
            Text(
                text = triggerDescription(trigger, units, appLabel),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = NothingFonts.mono(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            HelpText(
                text =
                    when (trigger) {
                        is Trigger.Manual ->
                            "This mode has no automatic trigger. It only runs " +
                                "when you press Run on its detail page."
                        is Trigger.Immediate ->
                            "Fires the moment the mode is armed — useful for " +
                                "one-shot setups you trigger once."
                        is Trigger.Boot ->
                            "Fires after the phone finishes starting up. " +
                                "The mode must be armed when the phone reboots."
                        is Trigger.ScreenshotTaken ->
                            "Fires whenever a new screenshot is saved to the media store. " +
                                "Photos permission is required."
                        is Trigger.DeviceUnlocked ->
                            "Fires when you unlock the phone with your PIN, " +
                                "fingerprint, or face."
                        is Trigger.DeviceLocked ->
                            "Fires when the screen turns off and the lock " +
                                "engages — not just any screen-off."
                        is Trigger.FailedLogin ->
                            "Fires when someone tries to unlock the phone and " +
                                "fails. Device admin must be active — the system " +
                                "only reports lock failures to admin receivers."
                        is Trigger.Shake ->
                            "Fires when you give the phone a quick double-jerk " +
                                "shake — a wrist flip fires it, slow movement does " +
                                "not. There is a short cooldown between fires."
                        else -> "Nothing to set up — this trigger works as soon as the mode is armed."
                    },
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
                    text = "Fires whenever the now-playing artist or title changes on an active media session. " +
                        "Notification access is required. Leave the app filter empty to react to any player.",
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
                    text = "Fires when a clock alarm is dismissed. Leave the label blank to match any alarm.",
                )
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                NothingInput(
                    value = t.labelMatch.orEmpty(),
                    onValueChange = { onUpdate(t.copy(labelMatch = it.takeIf { s -> s.isNotBlank() })) },
                    label = "Alarm label contains (optional)",
                    modifier = Modifier.fillMaxWidth(),
                )
            }

        is Trigger.HeadphonesConnected ->
            Column {
                NothingEnumSelector(
                    label = "Headphones",
                    value = if (t.connected) "Connected" else "Disconnected",
                    options = listOf("Connected", "Disconnected"),
                    onSelect = { onUpdate(t.copy(connected = it == "Connected")) },
                    infoText =
                        "Connected fires when wired, USB, Bluetooth or BLE " +
                            "headphones attach; Disconnected fires when they leave. " +
                            "A mode using this stays active while headphones hold the state.",
                )
            }

        is Trigger.AppInstalledRemoved ->
            Column {
                NothingEnumSelector(
                    label = "Package event",
                    value = if (t.installed) "Installed" else "Removed",
                    options = listOf("Installed", "Removed"),
                    onSelect = { onUpdate(t.copy(installed = it == "Installed")) },
                    infoText = "Installed fires when any app is installed (including sideloads and Play installs); Removed fires when one is uninstalled.",
                )
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                AppPicker(
                    currentPackage = t.packageName ?: "",
                    onPkgChange = { onUpdate(t.copy(packageName = it.takeIf { pkg -> pkg.isNotBlank() })) },
                )
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                HelpText(text = "Leave the app filter empty for every app — include sideloads and Play installs.")
            }

        is Trigger.IntentReceived ->
            Column {
                NothingInput(
                    value = t.action,
                    onValueChange = { onUpdate(t.copy(action = it)) },
                    label = "Intent action",
                    infoText = "Exact broadcast action to listen for, e.g. com.example.EVENT. Fires when that broadcast arrives from any app or from a Send broadcast action.",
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
                HelpText(text = "Fires when this app moves to the foreground. Usage access may be required to detect foreground changes.")
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                AppPicker(
                    currentPackage = t.pkg,
                    onPkgChange = { onUpdate(t.copy(pkg = it)) },
                )
            }

        is Trigger.AppClosed ->
            Column {
                HelpText(text = "Fires when this app leaves the foreground (closed or switched away). Usage access may be required to detect foreground changes.")
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                AppPicker(
                    currentPackage = t.pkg,
                    onPkgChange = { onUpdate(t.copy(pkg = it)) },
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
        label = "Time window (mode)",
        checked = checked,
        onChange = onToggle,
    )
    Spacer(modifier = Modifier.height(NothingSpacing.xs))
    HelpText(
        text =
            if (checked) {
                "Mode stays active between the two times and restores settings when it ends. Turn off for a single scheduled run."
            } else {
                "Runs once per schedule. Turn on to keep the mode active between a start and end time instead."
            },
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
                label = "Starts",
                value = trigger.startLocal,
                onValueChange = { onUpdate(trigger.copy(startLocal = it)) },
                modifier = Modifier.weight(1f),
            )
            NothingTimeField(
                label = "Ends",
                value = trigger.endLocal,
                onValueChange = { onUpdate(trigger.copy(endLocal = it)) },
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(modifier = Modifier.height(NothingSpacing.md))
        NothingLabel(text = "Days (none selected = every day)")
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
        HelpText(text = "Fires at the start and end times. Leave days empty for every day.")
    }
}

@Composable
private fun ScreenStateContent(
    state: ScreenState,
    onUpdate: (ScreenState) -> Unit,
) {
    Column {
        NothingEnumSelector(
            label = "Screen",
            value = state.name.enumLabel(),
            options = enumLabelList<ScreenState>(),
            onSelect = { onUpdate(enumByLabel(it)) },
            infoText = "On fires when the screen turns on; Off when it turns off. A mode using this stays active while the state holds and restores when it flips.",
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        HelpText(text = "Fires when the screen turns on or off.")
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
            label = "Level (%)",
            infoText = "Fires when the battery crosses this percent, charging or not.",
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        HelpText(text = "For charging start/stop and power sources use the Charger trigger. Power saving, charge limit and battery share are under Battery in the trigger list.")
    }
}

@Composable
private fun ChargerConnectedContent(
    trigger: Trigger.ChargerConnected,
    onUpdate: (Trigger.ChargerConnected) -> Unit,
) {
    Column {
        NothingEnumSelector(
            label = "Charging On/Off",
            value = if (trigger.connected) "On" else "Off",
            options = listOf("On", "Off"),
            onSelect = { onUpdate(trigger.copy(connected = it == "On")) },
            infoText = "On fires when charging starts; Off when it stops. A mode using this stays active while the state holds and restores when it flips.",
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        NothingEnumSelector(
            label = "Source (optional)",
            value = trigger.source?.name?.enumLabel() ?: "ANY",
            options = listOf("ANY") + enumLabelList<ChargerSource>(),
            onSelect = { src ->
                onUpdate(
                    trigger.copy(
                        source = if (src == "ANY") null else enumByLabel<ChargerSource>(src),
                    ),
                )
            },
            infoText =
                "Restricts the trigger to one kind of power source:\n\n" +
                    ChargerSource.entries.joinToString("\n\n") {
                        "${it.name.enumLabel()} — ${chargerSourceDescription(it)}."
                    } +
                    "\n\nANY (default) fires for every source.",
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        HelpText(text = "Fires when the device starts or stops charging. Source is optional — tap ⓘ for what each source means.")
    }
}

@Composable
private fun DeviceStateContent(
    trigger: Trigger.DeviceState,
    onUpdate: (Trigger.DeviceState) -> Unit,
) {
    val context = LocalContext.current
    val spec = deviceStateSpecs().firstOrNull { trigger.key in (it.altKeys.map { a -> a.first } + it.key) }
    val label = deviceStateLabel(trigger.key)
    Column {
        if (spec != null && spec.altKeys.isNotEmpty()) {
            NothingEnumSelector(
                label = "Stream",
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
            NothingEnumSelector(
                label = "State",
                value =
                    if (trigger.value == DeviceStateKeys.ANY_VALUE) {
                        "Any change"
                    } else {
                        options.firstOrNull { it.first == trigger.value }?.second
                            ?: deviceStateValueLabel(trigger.key, trigger.value)
                    },
                options = listOf("Any change") + options.map { it.second },
                onSelect = { selected ->
                    val value =
                        if (selected == "Any change") {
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
                label = "Any change",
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
                    label = "Value",
                    infoText =
                        spec?.info?.ifBlank { null }
                            ?: when (trigger.key) {
                                DeviceStateKeys.VOLUME_MEDIA, DeviceStateKeys.VOLUME_RING, DeviceStateKeys.VOLUME_ALARM ->
                                    "Stream volume level, 0 to max."
                                else -> "Raw value the monitor reports for this key."
                            },
                )
            }
        }
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        // Live readout so the picked value can be compared to the real state.
        val now = remember(trigger.key) { DeviceStateMonitor.currentValue(context, trigger.key) }
        if (now != null) {
            Text(
                text = "Now: ${deviceStateValueLabel(trigger.key, now)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontFamily = NothingFonts.mono(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
        }
        HelpText(
            text =
                if (trigger.value == DeviceStateKeys.ANY_VALUE) {
                    "Fires on every change of $label."
                } else {
                    "Mode runs while $label is ${deviceStateValueLabel(trigger.key, trigger.value).lowercase()}, and ends — restoring settings — when it changes."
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
            label = "When flashlight turns on",
            checked = trigger.on,
            onChange = { onUpdate(trigger.copy(on = it)) },
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        Text(
            text = "Fires when the camera flashlight turns ${if (trigger.on) "on" else "off"}. No camera permission is needed to read the state.",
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
        NothingEnumSelector(
            label = "When media",
            value = if (trigger.playing) "Starts playing" else "Stops playing",
            options = listOf("Starts playing", "Stops playing"),
            onSelect = { onUpdate(trigger.copy(playing = it == "Starts playing")) },
            infoText = "Starts playing fires when playback begins; Stops playing fires when it pauses or ends. A mode using this stays active while the state holds.",
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        AppPicker(
            currentPackage = trigger.packageName ?: "",
            onPkgChange = { onUpdate(trigger.copy(packageName = it.ifBlank { null })) },
        )
        if (trigger.packageName != null) {
            TextButton(onClick = { onUpdate(trigger.copy(packageName = null)) }) {
                Text("Match any app", fontFamily = NothingFonts.mono())
            }
        }
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        HelpText(
            text = "Fires when a media session starts or stops playing. Pick an app to limit it to one player, or leave unselected to match every media app.",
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
            text = "Trigger when an app posts a notification. The listener reads title and text so you can match by content. Notification listener access must be granted in system settings.",
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        var pickingApp by remember { mutableStateOf(false) }
        val oneApp = pickingApp || trigger.pkg.isNotBlank()
        NothingEnumSelector(
            label = "From",
            value = if (oneApp) "One app" else "Any app",
            options = listOf("Any app", "One app"),
            onSelect = {
                pickingApp = it == "One app"
                if (!pickingApp) onUpdate(trigger.copy(pkg = ""))
            },
            infoText = "Any app skips ongoing notifications (music, navigation, downloads) and this app's own.",
        )
        if (oneApp) {
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            AppPicker(
                currentPackage = trigger.pkg,
                onPkgChange = { onUpdate(trigger.copy(pkg = it)) },
            )
        }
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        NothingEnumSelector(
            label = "Match text by",
            value = trigger.matchMode.name.enumLabel(),
            options = TextMatchMode.entries.map { it.name.enumLabel() },
            onSelect = { label -> onUpdate(trigger.copy(matchMode = TextMatchMode.entries.first { it.name.enumLabel() == label })) },
            infoText = "Contains: the text appears anywhere. Exact: the whole text equals it. Regex: a regular expression, e.g. \\b\\d{6}\\b for a 6-digit code. All ignore case.",
        )
        val verb =
            when (trigger.matchMode) {
                TextMatchMode.CONTAINS -> "contains"
                TextMatchMode.EXACT -> "is"
                TextMatchMode.REGEX -> "matches"
            }
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        NothingInput(
            value = trigger.titleMatch ?: "",
            onValueChange = { onUpdate(trigger.copy(titleMatch = it.ifBlank { null })) },
            label = "Title $verb",
            placeholder = "e.g. New message",
            infoText = "Only fires when the notification's title $verb this. Leave empty to ignore the title.",
        )
        RegexHint(trigger.matchMode, trigger.titleMatch)
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        NothingInput(
            value = trigger.textMatch ?: "",
            onValueChange = { onUpdate(trigger.copy(textMatch = it.ifBlank { null })) },
            label = "Text $verb",
            placeholder = "e.g. arrived",
            infoText = "Only fires when the notification's body text $verb this. Leave empty to match any content.",
        )
        RegexHint(trigger.matchMode, trigger.textMatch)
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        NothingInput(
            value = trigger.sender ?: "",
            onValueChange = { onUpdate(trigger.copy(sender = it.ifBlank { null })) },
            label = "Sender (optional)",
            placeholder = "e.g. John",
            infoText = "Matches the person or conversation name shown on messaging notifications — the contact or chat name in WhatsApp, Telegram, Messages, etc.",
        )

        if (recent.isNotEmpty()) {
            Spacer(modifier = Modifier.height(NothingSpacing.md))
            NothingLabel(text = "Recent notifications (tap to use)")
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
                text = "No recent notifications captured yet. Enable the notification listener and wait for one to arrive; it will appear here.",
            )
        }
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        BooleanRow(
            label = "Group conversation",
            checked = trigger.isGroup == true,
            onChange = { onUpdate(trigger.copy(isGroup = if (it) true else null)) },
        )
        HelpText(
            text = "On: only fires for notifications from group conversations — chats with more than two participants (Android marks them as group conversations). Off: matches all notifications.",
        )
    }
}

@Composable
private fun RegexHint(
    mode: TextMatchMode,
    pattern: String?,
) {
    if (mode == TextMatchMode.REGEX && pattern != null && !TextMatcher.isValidRegex(pattern)) {
        HelpText(text = "Not a valid pattern (or over 256 characters); it will never match.")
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
    val gateCopy = permissionDisclosure(gatePermission)
    Column {
        PhoneEvent.entries.forEach { event ->
            RadioOption(
                text = event.name.enumLabel(),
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
                if (isSms) {
                    "An SMS trigger needs receive-SMS access to notice incoming texts."
                } else {
                    "A call trigger needs phone-state access to notice ringing, in-call, and idle."
                },
            disclosure = gateCopy.body,
            disclosureTitle = gateCopy.title,
        ) {
            Column {
                PhoneNumberField(
                    value = trigger.number,
                    onValueChange = { onUpdate(trigger.copy(number = it)) },
                    label = if (isSms) "Sender number (optional)" else "Caller number (optional)",
                )
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                ContactNumberPickerButton(
                    onNumber = { raw ->
                        val defaultRegion = Locale.getDefault().country.ifBlank { "US" }
                        val formatted = PhoneNumberFormatter.formatToE164(raw, defaultRegion)
                        onUpdate(trigger.copy(number = formatted ?: raw))
                    },
                    text = "Pick contact",
                )
                if (isSms) {
                    Spacer(modifier = Modifier.height(NothingSpacing.sm))
                    NothingInput(
                        value = trigger.textMatch ?: "",
                        onValueChange = { onUpdate(trigger.copy(textMatch = it.ifBlank { null })) },
                        label = "SMS text contains",
                    )
                }
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                Text(
                    text =
                        if (isSms) {
                            "Matches when an SMS arrives with the given sender and text. Leave both empty to match every SMS."
                        } else {
                            "Matches when a call changes to ${trigger.event.name.enumLabel().lowercase()}. Leave number empty to match any caller."
                        },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (wantsCaller) {
                    val caller = permissionDisclosure(Manifest.permission.READ_CALL_LOG)
                    Spacer(modifier = Modifier.height(NothingSpacing.sm))
                    PermissionGate(
                        permissions = listOf(Manifest.permission.READ_CALL_LOG),
                        rationale =
                            "Matching a caller number needs call-log access. Android leaves that number blank without it.",
                        disclosure = caller.body,
                        disclosureTitle = caller.title,
                    ) {
                        HelpText(
                            text = "Caller matching is on. The number above is compared when a call rings or ends.",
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
    Column {
        NothingEnumSelector(
            label = "Medium",
            value = trigger.medium.name.enumLabel(),
            // POWER has no connectivity producer — the Charger trigger covers it.
            options = enumLabelList<ConnMedium>().filter { it != ConnMedium.POWER.name.enumLabel() },
            onSelect = { onUpdate(trigger.copy(medium = enumByLabel(it))) },
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        NothingEnumSelector(
            label = "State",
            value = trigger.state.name.enumLabel(),
            options = enumLabelList<ConnState>(),
            onSelect = { onUpdate(trigger.copy(state = enumByLabel(it))) },
        )
        if (trigger.medium == ConnMedium.WIFI) {
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingInput(
                value = trigger.match ?: "",
                onValueChange = { onUpdate(trigger.copy(match = it.ifBlank { null })) },
                label = "SSID (blank = any)",
            )
        }
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        HelpText(text = "Fires when Wi-Fi, mobile data, or Bluetooth connects or disconnects.")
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
        NothingEnumSelector(
            label = "State",
            value = trigger.state.name.enumLabel(),
            options = enumLabelList<ConnState>(),
            onSelect = { onUpdate(trigger.copy(state = enumByLabel(it))) },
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
            rationale = "Listing your paired Bluetooth devices needs the nearby-devices permission.",
            disclosure =
                combinedDisclosure(
                    listOf(
                        android.Manifest.permission.BLUETOOTH_CONNECT,
                        android.Manifest.permission.BLUETOOTH_SCAN,
                    ),
                ),
            disclosureTitle = "Nearby devices",
        ) {
            NothingPillButton(
                text = "Pick paired device",
                onClick = { showDevicePicker = true },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        NothingInput(
            value = trigger.deviceName ?: "",
            onValueChange = { onUpdate(trigger.copy(deviceName = it.ifBlank { null })) },
            label = "Device name (blank = any)",
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        NothingInput(
            value = trigger.deviceAddress ?: "",
            onValueChange = { onUpdate(trigger.copy(deviceAddress = it.ifBlank { null })) },
            label = "MAC address (blank = any)",
            infoText = "The device's Bluetooth MAC — filled automatically when you pick a paired device above. Name alone is usually enough.",
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        HelpText(text = "Fires when a paired Bluetooth device connects or disconnects. Leave blank to match any device.")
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
    Column {
        // Android exposes no system Wi-Fi picker — offer the current network
        // as a one-tap fill, manual entry stays for anything else.
        NothingPillButton(
            text = "Use current network",
            onClick = {
                val ssid = currentSsid(context)
                if (ssid != null) {
                    onUpdate(trigger.copy(ssid = ssid))
                } else {
                    Toast.makeText(context, "No Wi-Fi network connected", Toast.LENGTH_SHORT).show()
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        NothingInput(
            value = trigger.ssid ?: "",
            onValueChange = { onUpdate(trigger.copy(ssid = it.ifBlank { null })) },
            label = "Network name / SSID (blank = any)",
            infoText = "The exact Wi-Fi name as shown in system settings. Use the button above to autofill the connected network.",
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        HelpText(text = "Fires when the device connects to this Wi-Fi network. Blank matches any network.")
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
        NothingEnumSelector(
            label = "Solar event",
            value = if (trigger.event == SolarEvent.SUNRISE) "Sunrise" else "Sunset",
            options = listOf("Sunrise", "Sunset"),
            onSelect = { onUpdate(trigger.copy(event = if (it == "Sunrise") SolarEvent.SUNRISE else SolarEvent.SUNSET)) },
            infoText = "Calculated on-device for the trigger location. It repeats every day and reschedules itself after each fire.",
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
            label = "Offset minutes (optional)",
            infoText = "Negative fires before the event. Example: -30 fires half an hour before sunset. Limited to ±12 hours.",
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        val fixed = trigger.lat != null && trigger.lng != null
        BooleanRow(
            label = "Fixed location",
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
                text = "Fixed coordinates are approximate enough for sunrise and sunset. They stay inside this mode and remove the location-permission requirement.",
            )
        } else {
            PermissionGate(
                permissions = listOf(android.Manifest.permission.ACCESS_COARSE_LOCATION),
                rationale = "Sunrise and sunset are calculated from the device's newest cached location. Nothing Modes does not need continuous tracking for this trigger.",
                disclosure = permissionDisclosure(android.Manifest.permission.ACCESS_COARSE_LOCATION).body,
                disclosureTitle = permissionDisclosure(android.Manifest.permission.ACCESS_COARSE_LOCATION).title,
            ) {
                HelpText(
                    text = "Uses the newest cached device location each day. No continuous tracking is started; if no cached fix exists, the trigger waits rather than guessing.",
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
            rationale = "Geofence triggers need location access to place the fence and use your current location.",
            disclosure =
                "Nothing Modes uses your location to run geofence automations when you enter or leave an area you define. " +
                    "This works in the background so your rules fire even when the app is closed. " +
                    "Your location is processed on your device and is never sold, shared, or transmitted.",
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
            text = "Location: ${String.format("%.4f", trigger.lat)}, ${String.format("%.4f", trigger.lng)}",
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
            label = "Radius (${units.distanceUnitShort})",
            infoText =
                if (units.miles) {
                    "How far from the pin the fence reaches. 300 ft is a good start — " +
                        "below ~150 ft GPS jitter can fire it accidentally, especially indoors."
                } else {
                    "How far from the pin the fence reaches. 100 m is a good start — " +
                        "below ~50 m GPS jitter can fire it accidentally, especially indoors."
                },
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        NothingEnumSelector(
            label = "Transition",
            value = trigger.transition.name.enumLabel(),
            options = enumLabelList<Transition>(),
            onSelect = { onUpdate(trigger.copy(transition = enumByLabel(it))) },
            infoText =
                "When the mode should fire. Enter = arriving inside the area, " +
                    "Exit = leaving it, Dwell = staying inside for the dwell delay below.",
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        NothingInput(
            value = (trigger.loiteringDelayMs / 1000).toString(),
            onValueChange = {
                val seconds = it.toLongOrNull() ?: (trigger.loiteringDelayMs / 1000)
                onUpdate(trigger.copy(loiteringDelayMs = seconds * 1000))
            },
            label = "Dwell delay (seconds)",
            infoText =
                "Only used with Dwell — how long you must stay inside before it " +
                    "fires. 0 fires instantly. Use e.g. 300 (5 minutes) so driving " +
                    "past the area does not trigger the mode.",
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))

        val leaveLabel = if (trigger.transition == Transition.EXIT) "End when I arrive" else "End when I leave"
        NothingEnumSelector(
            label = "Deactivation",
            value = geofenceEndModeLabel(trigger.endMode, leaveLabel),
            options = GeofenceEndMode.entries.map { geofenceEndModeLabel(it, leaveLabel) },
            onSelect = { selected ->
                onUpdate(
                    trigger.copy(
                        endMode =
                            GeofenceEndMode.entries.first {
                                geofenceEndModeLabel(it, leaveLabel) == selected
                            },
                    ),
                )
            },
            infoText =
                "How the mode ends. Manual = stays on until you stop it. " +
                    "$leaveLabel = ends on the opposite edge automatically. " +
                    "Gated = the end waits until the position requirement holds — " +
                    "otherwise it retries on the snooze below and asks you.",
        )
        if (trigger.endMode == GeofenceEndMode.GATED) {
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingEnumSelector(
                label = "End allowed when",
                value = trigger.gate.name.enumLabel() + " the area",
                options = GateDirection.entries.map { it.name.enumLabel() + " the area" },
                onSelect = { selected ->
                    onUpdate(
                        trigger.copy(
                            gate =
                                GateDirection.entries.first {
                                    it.name.enumLabel() + " the area" == selected
                                },
                        ),
                    )
                },
                infoText =
                    "Outside = the end waits until you leave; still inside at a " +
                        "retry just re-snoozes. Inside = the reverse — e.g. a mode " +
                        "started on Exit that ends once you're back inside.",
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            NothingInput(
                value = trigger.snoozeMinutes.toString(),
                onValueChange = {
                    onUpdate(trigger.copy(snoozeMinutes = it.toIntOrNull() ?: trigger.snoozeMinutes))
                },
                label = "Snooze (minutes)",
                infoText =
                    "How long between position re-checks while the end is pending. " +
                        "The heads-up notification also accepts a custom interval " +
                        "or an immediate \"End now\".",
            )
        }

        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        HelpText(text = "Fires when you enter or leave the circular area. Tap the map to move the pin. Location access is required.")
    }
}

private fun geofenceEndModeLabel(
    mode: GeofenceEndMode,
    leaveLabel: String,
): String =
    when (mode) {
        GeofenceEndMode.MANUAL -> "Manual stop"
        GeofenceEndMode.ON_EXIT -> leaveLabel
        GeofenceEndMode.GATED -> "Only when position allows"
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
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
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
                text = "BACKGROUND LOCATION REQUIRED",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontFamily = NothingFonts.mono(),
            )
            Text(
                text =
                    "Without \"Allow all the time\" this geofence fires only " +
                        "while the app is open — it stays silent in the background.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = NothingFonts.mono(),
            )
            NothingPillButton(
                text = "Enable background location",
                onClick = { showDisclosure = true },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (showDisclosure) {
        val copy = permissionDisclosure(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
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

    PermissionGate(
        permissions = listOf(android.Manifest.permission.READ_CALENDAR),
        rationale = "Calendar triggers need read access to your calendars.",
        disclosure =
            "Nothing Modes reads your calendar to trigger automations when events start or end. " +
                "It only accesses the event title, start time, and calendar name that you choose. " +
                "Calendar data is processed on your device and is never uploaded, sold, or shared.",
    ) {
        Column {
            NothingEnumSelector(
                label = "Match by",
                value = if (manualMode) "Title match" else "Picked events",
                options = listOf("Picked events", "Title match"),
                onSelect = { sel ->
                    manualMode = sel == "Title match"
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
                infoText = "Picked events: choose exact upcoming events from your calendar. " +
                    "Title match: fires on any event whose title contains the text — no need to pick events in advance.",
            )

            if (manualMode) {
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                NothingInput(
                    value = trigger.titleMatch ?: "",
                    onValueChange = { onUpdate(trigger.copy(titleMatch = it.ifBlank { null }, events = emptyList())) },
                    label = "Event title contains",
                    placeholder = "e.g. Gym",
                    infoText = "Fires on any event whose title contains this text. Case-insensitive. Empty matches every event.",
                )
            } else {
                Spacer(modifier = Modifier.height(NothingSpacing.sm))
                NothingPillButton(
                    text = "Browse upcoming events",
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
                            text = "Selected · ${trigger.events.size}",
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
                                    text = "REMOVE",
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
            NothingEnumSelector(
                label = "Direction",
                value = trigger.direction.name.enumLabel(),
                options = enumLabelList<CalendarDirection>(),
                onSelect = { onUpdate(trigger.copy(direction = enumByLabel(it))) },
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            HelpText(
                text =
                    if (manualMode) {
                        "The mode fires when an event with a matching title starts or ends."
                    } else {
                        "The mode fires when a picked event starts or ends. Tap a selected " +
                            "event to remove it. With nothing picked, any calendar event matches."
                    },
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
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || caps.hasExactAlarm) return
    val context = LocalContext.current
    var showDisclosure by remember { mutableStateOf(false) }
    Column {
        HelpText(
            text = "Exact alarm is not granted. Time triggers may be delayed by a few minutes; grant it for punctual triggers.",
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        NothingPillButton(
            text = "Grant exact alarm",
            onClick = { showDisclosure = true },
        )
        Spacer(modifier = Modifier.height(NothingSpacing.md))
    }
    if (showDisclosure) {
        val copy = specialAccessDisclosure(SpecialAccess.EXACT_ALARM)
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
