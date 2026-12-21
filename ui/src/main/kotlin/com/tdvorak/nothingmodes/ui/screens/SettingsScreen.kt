package com.tdvorak.nothingmodes.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Downloading
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.Downloading
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewModelScope
import com.tdvorak.nothingmodes.automation.lifecycle.PersistentMonitorService
import com.tdvorak.nothingmodes.capabilities.CapabilitiesCache
import com.tdvorak.nothingmodes.capabilities.DeviceCapabilities
import com.tdvorak.nothingmodes.data.crash.CrashReporting
import com.tdvorak.nothingmodes.data.prefs.NotificationPreferences
import com.tdvorak.nothingmodes.engine.model.CreatorProfile
import com.tdvorak.nothingmodes.engine.runtime.AutomationStore
import com.tdvorak.nothingmodes.engine.runtime.FeatureFlags
import com.tdvorak.nothingmodes.engine.runtime.ImportExportService
import com.tdvorak.nothingmodes.engine.runtime.ImportResult
import com.tdvorak.nothingmodes.shizuku.ShizukuGateway
import com.tdvorak.nothingmodes.shizuku.ShizukuGatewayStatus
import com.tdvorak.nothingmodes.shizuku.ShizukuPermissionResult
import com.tdvorak.nothingmodes.ui.components.NotifyRulesEditor
import com.tdvorak.nothingmodes.ui.components.PermissionDisclosureDialog
import com.tdvorak.nothingmodes.ui.components.SpecialAccess
import com.tdvorak.nothingmodes.ui.components.permissionDisclosure
import com.tdvorak.nothingmodes.ui.components.specialAccessDisclosure
import com.tdvorak.nothingmodes.ui.prefs.CreatorPreferences
import com.tdvorak.nothingmodes.ui.util.openSystemSettings
import com.tdvorak.nothingmodes.ui.util.UnitSystem
import com.tdvorak.nothingmodes.ui.util.UnitsManager
import com.tdvorak.nothingmodes.ui.theme.NothingCard
import com.tdvorak.nothingmodes.ui.theme.NothingCardLarge
import com.tdvorak.nothingmodes.ui.theme.NothingColors
import com.tdvorak.nothingmodes.ui.theme.NothingDivider
import com.tdvorak.nothingmodes.ui.theme.NothingEnumSelector
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingGhostButton
import com.tdvorak.nothingmodes.ui.theme.NothingInfoRow
import com.tdvorak.nothingmodes.ui.theme.NothingInput
import com.tdvorak.nothingmodes.ui.theme.NothingLabel
import com.tdvorak.nothingmodes.ui.theme.NothingListRow
import com.tdvorak.nothingmodes.ui.theme.NothingPillButton
import com.tdvorak.nothingmodes.ui.theme.NothingRedDot
import com.tdvorak.nothingmodes.ui.theme.NothingSecondaryButton
import com.tdvorak.nothingmodes.ui.theme.NothingSectionHeader
import com.tdvorak.nothingmodes.ui.theme.NothingSegmentedBar
import com.tdvorak.nothingmodes.ui.theme.NothingSegmentedControl
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing
import com.tdvorak.nothingmodes.ui.theme.NothingStatusDot
import com.tdvorak.nothingmodes.ui.theme.NothingToggle
import com.tdvorak.nothingmodes.ui.util.openAppPermissionPage
import com.tdvorak.nothingmodes.ui.theme.NothingTopBar
import com.tdvorak.nothingmodes.ui.theme.ThemeManager
import com.tdvorak.nothingmodes.update.UpdateInfo
import com.tdvorak.nothingmodes.update.UpdateStatus
import com.tdvorak.nothingmodes.update.UpdateViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.tdvorak.nothingmodes.ui.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import android.provider.Settings as AndroidSettings

@HiltViewModel
class SettingsViewModel
    @Inject
    constructor(
        @ApplicationContext private val context: android.content.Context,
        private val shizukuGateway: ShizukuGateway,
        private val store: AutomationStore,
    ) : ViewModel() {
        private val importExportService =
            ImportExportService(
                store,
                appVersion =
                    runCatching {
                        context.packageManager.getPackageInfo(context.packageName, 0).versionName
                    }.getOrNull().orEmpty(),
            )

        private val _capabilities = MutableStateFlow<DeviceCapabilities?>(null)
        val capabilities: StateFlow<DeviceCapabilities?> = _capabilities.asStateFlow()

        private val _shizukuStatus = MutableStateFlow(ShizukuGatewayStatus.NOT_INSTALLED)
        val shizukuStatus: StateFlow<ShizukuGatewayStatus> = _shizukuStatus.asStateFlow()

        private val _permissionResult = MutableStateFlow<ShizukuPermissionResult?>(null)
        val permissionResult: StateFlow<ShizukuPermissionResult?> = _permissionResult.asStateFlow()

        private val _importResult = MutableStateFlow<ImportResult?>(null)
        val importResult: StateFlow<ImportResult?> = _importResult.asStateFlow()

        private val _exportReady = MutableStateFlow<String?>(null)
        val exportReady: StateFlow<String?> = _exportReady.asStateFlow()

        fun detect(context: android.content.Context) {
            // Show the cached snapshot instantly, then refresh in the background.
            CapabilitiesCache.peek()?.let { _capabilities.value = it }
            viewModelScope.launch {
                val caps = CapabilitiesCache.refresh(context)
                val status = withContext(Dispatchers.IO) { shizukuGateway.status() }
                _capabilities.value = caps
                _shizukuStatus.value = status
            }
        }

        fun requestShizukuPermission() {
            viewModelScope.launch {
                _permissionResult.value = shizukuGateway.requestPermission(rationaleShown = true)
                _shizukuStatus.value = shizukuGateway.status()
            }
        }

        fun export() {
            viewModelScope.launch {
                // Local backup path — keep every field, nothing is scrubbed.
                val result = withContext(Dispatchers.IO) { importExportService.exportBackup() }
                _exportReady.value = result.json
            }
        }

        fun import(json: String) {
            viewModelScope.launch {
                _importResult.value = withContext(Dispatchers.IO) { importExportService.import(json) }
            }
        }

        fun clearExportReady() {
            _exportReady.value = null
        }

        fun clearImportResult() {
            _importResult.value = null
        }

        fun writeExportToFile(uri: Uri) {
            viewModelScope.launch {
                val json = _exportReady.value ?: return@launch
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { output ->
                        output.write(json.toByteArray(Charsets.UTF_8))
                    }
                }
                clearExportReady()
            }
        }

        fun readImportFromFile(uri: Uri) {
            viewModelScope.launch {
                val json =
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            input.readBytes().toString(Charsets.UTF_8)
                        }
                    }
                if (json != null) import(json)
            }
        }
    }

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    bottomBar: @Composable () -> Unit = {},
    onOnboarding: () -> Unit = {},
    onGuide: () -> Unit = {},
    onGlyphPreview: () -> Unit = {},
    onNotificationLog: () -> Unit = {},
    onQuickSettings: () -> Unit = {},
    onPermissionHealth: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
    updateViewModel: UpdateViewModel =
        hiltViewModel(
            viewModelStoreOwner = LocalContext.current as ViewModelStoreOwner,
        ),
) {
    val context = LocalContext.current
    val caps by viewModel.capabilities.collectAsState()
    val shizukuStatus by viewModel.shizukuStatus.collectAsState()
    val permissionResult by viewModel.permissionResult.collectAsState()
    val importResult by viewModel.importResult.collectAsState()
    val exportReady by viewModel.exportReady.collectAsState()
    val updateInfo by updateViewModel.updateInfo.collectAsState()
    val updateStatus by updateViewModel.updateStatus.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current

    // Re-detect on resume so permission grants in system settings are reflected.
    DisposableEffect(lifecycleOwner) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    viewModel.detect(context)
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // One launcher serves every runtime permission row — the contract takes
    // the permission string at launch() time. If the system dialog can no
    // longer be shown (permanently denied), send the user to that
    // permission's page instead of doing nothing.
    var pendingPermission by remember { mutableStateOf<String?>(null) }
    var disclosurePermission by remember { mutableStateOf<String?>(null) }
    val permissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission(),
        ) { granted ->
            val permission = pendingPermission
            pendingPermission = null
            viewModel.detect(context)
            if (!granted && permission != null) {
                val canAskAgain =
                    (context as? android.app.Activity)?.let {
                        ActivityCompat.shouldShowRequestPermissionRationale(it, permission)
                    } ?: false
                if (!canAskAgain) openAppPermissionPage(context, permission)
            }
        }

    fun requestRuntime(permission: String) {
        pendingPermission = permission
        disclosurePermission = permission
    }

    var specialPrompt by remember { mutableStateOf<SpecialAccess?>(null) }
    var specialAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    fun askSpecial(
        access: SpecialAccess,
        alreadyGranted: Boolean,
        action: () -> Unit,
    ) {
        if (alreadyGranted) {
            action()
        } else {
            specialPrompt = access
            specialAction = action
        }
    }

    val exportLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("application/json"),
        ) { uri: Uri? ->
            if (uri != null) viewModel.writeExportToFile(uri)
        }

    val importLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument(),
        ) { uri: Uri? ->
            if (uri != null) viewModel.readImportFromFile(uri)
        }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = bottomBar,
        topBar = {
            NothingTopBar(
                title = stringResource(R.string.screen_settings),
                onBack = onBack,
            )
        },
    ) { padding ->
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding),
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = NothingSpacing.md),
            ) {
                Spacer(modifier = Modifier.height(NothingSpacing.md))

                val prefs = remember { context.getSharedPreferences("nothing_modes", android.content.Context.MODE_PRIVATE) }
                val isPlay = remember { context.distributionFlavor() == "play" }
                var playBannerDismissed by remember {
                    mutableStateOf(prefs.getBoolean("play_build_banner_dismissed", false))
                }
                if (isPlay && !playBannerDismissed) {
                    PlayBuildBanner(
                        onDismiss = {
                            playBannerDismissed = true
                            prefs.edit().putBoolean("play_build_banner_dismissed", true).apply()
                        },
                    )
                    Spacer(modifier = Modifier.height(NothingSpacing.lg))
                }

                caps?.let { capabilities ->
                    // ── Device ────────────────────────────────────────────────
                    NothingSectionHeader(text = "Device")
                    NothingCard {
                        NothingInfoRow(label = "Name", value = capabilities.deviceName.ifEmpty { "Unknown" })
                        NothingDivider()
                        NothingInfoRow(label = "Model", value = capabilities.deviceModel)
                        NothingDivider()
                        NothingInfoRow(
                            label = "Android",
                            value = androidVersionName(capabilities.androidVersion),
                        )
                        NothingDivider()
                        NothingInfoRow(
                            label = "Nothing Device",
                            value = if (capabilities.isNothingDevice) "Yes" else "No",
                            valueColor =
                                if (capabilities.isNothingDevice) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                        )
                    }

                    // ── Permissions ───────────────────────────────────────────
                    val restrictedMissing =
                        android.os.Build.VERSION.SDK_INT >= 33 &&
                            (
                                !capabilities.hasWriteSettings ||
                                    !capabilities.hasNotificationPolicyAccess ||
                                    !capabilities.hasNotificationListenerAccess ||
                                    !capabilities.hasUsageAccess
                            )

                    // Play-distribution installs are exempt from Android 13+
                    // restricted settings — showing the sideload steps there is
                    // the confusing case reported by testers.
                    val playInstall = remember { context.distributionFlavor() == "play" }
                    if (restrictedMissing && !playInstall) {
                        RestrictedSettingsGuide(context, capabilities)
                    }

                    NothingSectionHeader(text = "Permissions")
                    NothingCard {
                        NothingListRow(
                            title = "Health check",
                            subtitle = "Which modes break per missing grant",
                            onClick = onPermissionHealth,
                        )
                        NothingDivider()
                        PermissionRow(
                            label = "Write Settings",
                            infoText = "Lets modes change system settings like brightness, dark mode, screen timeout, and other Write-Settings-gated actions.",
                            granted = capabilities.hasWriteSettings,
                            onOpenSettings = {
                                askSpecial(SpecialAccess.WRITE_SETTINGS, capabilities.hasWriteSettings) {
                                    context.startActivity(
                                        Intent(AndroidSettings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                                            data = Uri.parse("package:${context.packageName}")
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        },
                                    )
                                }
                            },
                            onOpenAppInfo = {
                                context.startActivity(
                                    Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    },
                                )
                            },
                        )
                        NothingDivider()
                        PermissionRow(
                            label = "Notification Policy",
                            infoText = "Lets modes change Do-Not-Disturb. Needed for the DND action and for silencing the phone automatically.",
                            granted = capabilities.hasNotificationPolicyAccess,
                            onOpenSettings = {
                                askSpecial(SpecialAccess.NOTIFICATION_POLICY, capabilities.hasNotificationPolicyAccess) {
                                    context.startActivity(
                                        Intent(AndroidSettings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        },
                                    )
                                }
                            },
                            onOpenAppInfo = {
                                context.startActivity(
                                    Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    },
                                )
                            },
                        )
                        NothingDivider()
                        PermissionRow(
                            label = "Notification Listener",
                            infoText = "Reads posted notifications so modes can trigger or check on the app, title, or text of an alert.",
                            granted = capabilities.hasNotificationListenerAccess,
                            onOpenSettings = {
                                askSpecial(
                                    SpecialAccess.NOTIFICATION_LISTENER,
                                    capabilities.hasNotificationListenerAccess,
                                ) {
                                    context.startActivity(
                                        Intent(AndroidSettings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        },
                                    )
                                }
                            },
                            onOpenAppInfo = {
                                context.startActivity(
                                    Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    },
                                )
                            },
                        )
                        NothingDivider()
                        PermissionRow(
                            label = "Usage Access",
                            infoText = "Detects which app is in the foreground. Used by app-opened triggers and app-in-foreground conditions.",
                            granted = capabilities.hasUsageAccess,
                            onOpenSettings = {
                                askSpecial(SpecialAccess.USAGE_ACCESS, capabilities.hasUsageAccess) {
                                    context.startActivity(
                                        Intent(AndroidSettings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        },
                                    )
                                }
                            },
                            onOpenAppInfo = {
                                context.startActivity(
                                    Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    },
                                )
                            },
                        )
                        NothingDivider()
                        PermissionRow(
                            label = "Location",
                            infoText = "Runs geofence triggers and at-location conditions in the background. Location stays on your device.",
                            granted = capabilities.hasLocationPermission,
                            isRuntime = true,
                            onGrant = { requestRuntime(Manifest.permission.ACCESS_FINE_LOCATION) },
                            onOpenSettings = { openAppPermissionPage(context, Manifest.permission.ACCESS_FINE_LOCATION) },
                        )
                        NothingDivider()
                        PermissionRow(
                            label = "Calendar",
                            infoText = "Reads upcoming events so modes can fire when a calendar event starts or ends, or check if one is active.",
                            granted = capabilities.hasReadCalendar,
                            isRuntime = true,
                            onGrant = { requestRuntime(Manifest.permission.READ_CALENDAR) },
                            onOpenSettings = { openAppPermissionPage(context, Manifest.permission.READ_CALENDAR) },
                        )
                        NothingDivider()
                        PermissionRow(
                            label = "Send SMS",
                            infoText = "Sends the text you write in a Send SMS action. Not used for anything else.",
                            granted = capabilities.hasSendSms,
                            isRuntime = true,
                            onGrant = { requestRuntime(Manifest.permission.SEND_SMS) },
                            onOpenSettings = { openAppPermissionPage(context, Manifest.permission.SEND_SMS) },
                        )
                        NothingDivider()
                        PermissionRow(
                            label = "Receive SMS",
                            infoText = "Detects incoming texts for an SMS-received trigger, including an optional sender or text match.",
                            granted = capabilities.hasReceiveSms,
                            isRuntime = true,
                            onGrant = { requestRuntime(Manifest.permission.RECEIVE_SMS) },
                            onOpenSettings = { openAppPermissionPage(context, Manifest.permission.RECEIVE_SMS) },
                        )
                        NothingDivider()
                        PermissionRow(
                            label = "Phone state",
                            infoText = "Detects ringing, active, and ended calls. Does not read the caller's number.",
                            granted = capabilities.hasReadPhoneState,
                            isRuntime = true,
                            onGrant = { requestRuntime(Manifest.permission.READ_PHONE_STATE) },
                            onOpenSettings = { openAppPermissionPage(context, Manifest.permission.READ_PHONE_STATE) },
                        )
                        NothingDivider()
                        PermissionRow(
                            label = "Call log",
                            infoText = "Reads the caller number only when a phone trigger filters by number. The app does not browse call history.",
                            granted = capabilities.hasReadCallLog,
                            isRuntime = true,
                            onGrant = { requestRuntime(Manifest.permission.READ_CALL_LOG) },
                            onOpenSettings = { openAppPermissionPage(context, Manifest.permission.READ_CALL_LOG) },
                        )
                        NothingDivider()
                        PermissionRow(
                            label = "Microphone",
                            infoText = "Feeds the Glyph music visualizer with playback audio. Audio is analysed on-device and never stored or sent.",
                            granted = capabilities.hasRecordAudio,
                            isRuntime = true,
                            onGrant = { requestRuntime(Manifest.permission.RECORD_AUDIO) },
                            onOpenSettings = { openAppPermissionPage(context, Manifest.permission.RECORD_AUDIO) },
                        )
                        NothingDivider()
                        PermissionRow(
                            label = "Post notifications",
                            infoText = "Shows the foreground-service notification that keeps modes running, plus output from Show notification actions.",
                            granted = capabilities.hasPostNotifications,
                            isRuntime = true,
                            onGrant = {
                                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                                    requestRuntime(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    openAppInfo(context)
                                }
                            },
                            onOpenSettings = { openAppPermissionPage(context, Manifest.permission.POST_NOTIFICATIONS) },
                        )
                        NothingDivider()
                        PermissionRow(
                            label = "Exact alarm",
                            infoText = "Lets time-based triggers fire at the exact minute instead of being delayed by doze batching.",
                            granted = capabilities.hasExactAlarm,
                            onOpenSettings = {
                                askSpecial(SpecialAccess.EXACT_ALARM, capabilities.hasExactAlarm) {
                                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                                        openSystemSettings(
                                            context,
                                            Intent(AndroidSettings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                                data = Uri.parse("package:${context.packageName}")
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            },
                                        )
                                    } else {
                                        openAppInfo(context)
                                    }
                                }
                            },
                            onOpenAppInfo = { openAppInfo(context) },
                        )
                        NothingDivider()
                        PermissionRow(
                            label = "Bluetooth connect",
                            infoText = "Reads connected Bluetooth devices for connection triggers and conditions.",
                            granted = capabilities.hasBluetoothConnect,
                            isRuntime = true,
                            onGrant = {
                                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                                    requestRuntime(Manifest.permission.BLUETOOTH_CONNECT)
                                } else {
                                    openAppInfo(context)
                                }
                            },
                            onOpenSettings = { openAppPermissionPage(context, Manifest.permission.BLUETOOTH_CONNECT) },
                        )
                        NothingDivider()
                        PermissionRow(
                            label = "Bluetooth scan",
                            infoText = "Finds nearby Bluetooth devices for proximity-based triggers.",
                            granted = capabilities.hasBluetoothScan,
                            isRuntime = true,
                            onGrant = {
                                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                                    requestRuntime(Manifest.permission.BLUETOOTH_SCAN)
                                } else {
                                    openAppInfo(context)
                                }
                            },
                            onOpenSettings = { openAppPermissionPage(context, Manifest.permission.BLUETOOTH_SCAN) },
                        )
                    }

                    // ── Shizuku ───────────────────────────────────────────────
                    NothingSectionHeader(text = "Shizuku")
                    NothingCard {
                        Text(
                            text =
                                "Shizuku is a free companion app that lets Nothing Modes change " +
                                    "things Android normally blocks — dark mode, airplane mode, " +
                                    "mobile data and more. Optional: everything that doesn't need " +
                                    "it keeps working without it.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = NothingFonts.mono(),
                            modifier = Modifier.padding(bottom = NothingSpacing.sm),
                        )
                        val shizukuStatusText =
                            when (shizukuStatus) {
                                ShizukuGatewayStatus.NOT_INSTALLED -> "Not Installed"
                                ShizukuGatewayStatus.INSTALLED_NOT_RUNNING -> "Not Running"
                                ShizukuGatewayStatus.RUNNING_NOT_AUTHORIZED -> "Not Authorized"
                                ShizukuGatewayStatus.AUTHORIZED -> "Authorized"
                                ShizukuGatewayStatus.UNSUPPORTED -> "Unsupported"
                            }
                        val shizukuColor =
                            when (shizukuStatus) {
                                ShizukuGatewayStatus.AUTHORIZED -> MaterialTheme.colorScheme.primary
                                ShizukuGatewayStatus.RUNNING_NOT_AUTHORIZED -> NothingColors.accent
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = NothingSpacing.md),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            NothingLabel(text = "Status")
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                NothingStatusDot(color = shizukuColor, size = 6f)
                                Spacer(modifier = Modifier.padding(end = 6.dp))
                                Text(
                                    text = shizukuStatusText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = shizukuColor,
                                    fontFamily = NothingFonts.mono(),
                                )
                            }
                        }
                        when (shizukuStatus) {
                            ShizukuGatewayStatus.NOT_INSTALLED -> {
                                Text(
                                    text = "1. Install Shizuku. 2. Open it and start the service. 3. Authorize Nothing Modes.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = NothingSpacing.sm),
                                )
                                NothingPillButton(
                                    text = "Get Shizuku from Play Store",
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=moe.shizuku.privileged.api"))
                                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                            )
                                        }.onFailure {
                                            context.startActivity(
                                                Intent(
                                                    Intent.ACTION_VIEW,
                                                    Uri.parse("https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api"),
                                                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                            )
                                        }
                                    },
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = NothingSpacing.sm),
                                )
                                NothingGhostButton(
                                    text = "Download APK instead (GitHub)",
                                    onClick = {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/RikkaApps/Shizuku/releases"))
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                        )
                                    },
                                )
                            }
                            ShizukuGatewayStatus.INSTALLED_NOT_RUNNING -> {
                                Text(
                                    text = "Shizuku is installed but not running. Open it and start the service, then return here and authorize.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = NothingSpacing.sm),
                                )
                                NothingPillButton(
                                    text = "Open Shizuku",
                                    onClick = { openShizuku(context) },
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = NothingSpacing.sm),
                                )
                            }
                            ShizukuGatewayStatus.RUNNING_NOT_AUTHORIZED -> {
                                Text(
                                    text = "Shizuku is running. Allow Nothing Modes to use it.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = NothingSpacing.sm),
                                )
                                NothingPillButton(
                                    text = "Authorize",
                                    onClick = { viewModel.requestShizukuPermission() },
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = NothingSpacing.sm),
                                )
                            }
                            ShizukuGatewayStatus.AUTHORIZED -> {
                                Text(
                                    text = "Shizuku is active and authorized.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = NothingSpacing.sm),
                                )
                                NothingGhostButton(
                                    text = "Open Shizuku",
                                    onClick = { openShizuku(context) },
                                )
                            }
                            ShizukuGatewayStatus.UNSUPPORTED -> {
                                Text(
                                    text = "Installed Shizuku is too old (pre-v11). Update Shizuku and try again.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NothingColors.accent,
                                    modifier = Modifier.padding(vertical = NothingSpacing.sm),
                                )
                            }
                        }
                        permissionResult?.let { result ->
                            val resultText =
                                when (result) {
                                    ShizukuPermissionResult.GRANTED -> "[ GRANTED ]"
                                    ShizukuPermissionResult.DENIED -> "[ DENIED ]"
                                    ShizukuPermissionResult.RATIONALE_REQUIRED -> "[ RATIONALE REQUIRED ]"
                                    ShizukuPermissionResult.UNAVAILABLE -> "[ UNAVAILABLE ]"
                                }
                            val resultColor =
                                when (result) {
                                    ShizukuPermissionResult.GRANTED -> MaterialTheme.colorScheme.primary
                                    else -> NothingColors.accent
                                }
                            Text(
                                text = resultText,
                                style = MaterialTheme.typography.labelSmall,
                                color = resultColor,
                                fontFamily = NothingFonts.mono(),
                                modifier = Modifier.padding(top = NothingSpacing.xs),
                            )
                        }
                    }

                    // ── Device Admin ──────────────────────────────────────────
                    // Play flavor strips the admin receiver — hide the dead section.
                    if (FeatureFlags.enableLockScreen) {
                        NothingSectionHeader(text = "Device Admin")
                        NothingCard {
                            DeviceAdminSection(context)
                        }
                    }

                    // ── Capabilities ──────────────────────────────────────────
                    NothingSectionHeader(text = "Capabilities")
                    NothingCard {
                        NothingInfoRow(
                            label = "Flashlight",
                            value = if (capabilities.hasFlashlight) "Yes" else "No",
                            valueColor =
                                if (capabilities.hasFlashlight) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                        )
                        NothingDivider()
                        NothingInfoRow(
                            label = "Vibration",
                            value = if (capabilities.hasVibrator) "Yes" else "No",
                            valueColor =
                                if (capabilities.hasVibrator) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                        )
                        NothingDivider()
                        NothingInfoRow(
                            label = "Glyph Stripe",
                            value = if (capabilities.hasGlyphLightStripe) "Yes" else "No",
                            valueColor =
                                if (capabilities.hasGlyphLightStripe) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                        )
                        NothingDivider()
                        NothingInfoRow(
                            label = "Glyph Matrix",
                            value = if (capabilities.hasGlyphMatrix) "Yes" else "No",
                            valueColor =
                                if (capabilities.hasGlyphMatrix) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                        )
                    }

                    // ── Notifications ─────────────────────────────────────────
                    NothingSectionHeader(text = "Notifications")
                    NothingCardLarge {
                        val notificationPrefs = remember { NotificationPreferences(context) }
                        var defaultRules by remember { mutableStateOf(notificationPrefs.getDefaultRules()) }

                        Text(
                            text = "When a mode should notify you — the default for modes that haven't set their own timing.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = NothingFonts.mono(),
                            modifier = Modifier.padding(bottom = NothingSpacing.sm),
                        )
                        NotifyRulesEditor(
                            rules = defaultRules,
                            onChange = {
                                defaultRules = it
                                notificationPrefs.setDefaultRules(it)
                            },
                        )
                    }
                    NothingCard {
                        NothingListRow(
                            title = "Silence monitoring alert",
                            subtitle =
                                "\"Watching your saved triggers\" is required while triggers run. " +
                                    "Open channel settings to hide it — modes keep firing.",
                            onClick = { openMonitorChannelSettings(context) },
                        )
                    }

                    // ── Quick settings tiles & widgets ────────────────────────
                    NothingSectionHeader(text = "Quick settings")
                    NothingCard {
                        NothingListRow(
                            title = "Tiles & cycle controls",
                            subtitle =
                                "Ultra dim, screen timeout, brightness and custom " +
                                    "tap-to-cycle tiles for the shade — plus the cycle widget.",
                            onClick = onQuickSettings,
                        )
                    }

                    // ── Theme ─────────────────────────────────────────────────
                    NothingSectionHeader(text = "Theme")
                    NothingCard {
                        ThemeSection()
                    }

                    // ── Units ─────────────────────────────────────────────────
                    NothingSectionHeader(text = "Units")
                    NothingCard {
                        val unitsManager = remember { UnitsManager.get(context) }
                        val unitSystem by unitsManager.system.collectAsState()
                        NothingEnumSelector(
                            label = "Measurement system",
                            value = unitSystem.label,
                            options = UnitSystem.entries.map { it.label },
                            onSelect = { label ->
                                UnitSystem.entries.firstOrNull { it.label == label }
                                    ?.let { unitsManager.set(it) }
                            },
                            infoText =
                                "Freedom units: miles, feet, Fahrenheit, and the 12-hour clock. " +
                                    "Metric: meters, Celsius, and 24-hour time. " +
                                    "System default follows your device locale.",
                        )
                    }

                    // ── Backup ────────────────────────────────────────────────
                    NothingSectionHeader(text = "Backup")
                    NothingCard {
                        Text(
                            text = "Export modes to JSON or import from backup.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = NothingSpacing.md),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                        ) {
                            NothingSecondaryButton(
                                text = "Export",
                                onClick = {
                                    viewModel.export()
                                    exportLauncher.launch("nothing-modes-export.json")
                                },
                                modifier = Modifier.weight(1f),
                            )
                            NothingSecondaryButton(
                                text = "Import",
                                onClick = { importLauncher.launch(arrayOf("application/json")) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        importResult?.let { result ->
                            Spacer(modifier = Modifier.height(NothingSpacing.sm))
                            Text(
                                text = "Imported: ${result.imported}  Skipped: ${result.skipped}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontFamily = NothingFonts.mono(),
                            )
                            result.errors.forEach { error ->
                                Text(
                                    text = "[ ERROR: $error ]",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NothingColors.accent,
                                    fontFamily = NothingFonts.mono(),
                                )
                            }
                            NothingGhostButton(
                                text = "Dismiss",
                                onClick = { viewModel.clearImportResult() },
                            )
                        }
                    }

                    // ── Creator profile ───────────────────────────────────────
                    val creatorPrefs = remember { CreatorPreferences(context) }
                    var profile by remember { mutableStateOf(creatorPrefs.get()) }

                    NothingSectionHeader(text = "Creator Profile")
                    NothingCard {
                        Column(
                            modifier =
                                Modifier
                                    .padding(vertical = NothingSpacing.sm),
                            verticalArrangement = Arrangement.spacedBy(NothingSpacing.md),
                        ) {
                            NothingInput(
                                value = profile.displayName,
                                onValueChange = { profile = profile.copy(displayName = it) },
                                label = "Display name",
                                placeholder = "Your name or alias",
                            )
                            NothingInput(
                                value = profile.handle,
                                onValueChange = { profile = profile.copy(handle = it) },
                                label = "Handle",
                                placeholder = "@handle — shown publicly",
                            )
                            NothingInput(
                                value = profile.email,
                                onValueChange = { profile = profile.copy(email = it) },
                                label = "Email",
                                placeholder = "Private — decision notice only",
                            )
                            NothingInput(
                                value = profile.github,
                                onValueChange = { profile = profile.copy(github = it) },
                                label = "GitHub",
                                placeholder = "username or URL",
                            )
                            NothingInput(
                                value = profile.note,
                                onValueChange = { profile = profile.copy(note = it) },
                                label = "Description",
                                placeholder = "Short note about your modes",
                                singleLine = false,
                            )
                            NothingEnumSelector(
                                label = "License",
                                value = profile.license,
                                options = CreatorProfile.COMMON_LICENSES,
                                onSelect = { profile = profile.copy(license = it) },
                            )
                            NothingSecondaryButton(
                                text = "Save Profile",
                                onClick = {
                                    val saved = profile.sanitized()
                                    creatorPrefs.save(saved)
                                    profile = saved
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    // ── Privacy ───────────────────────────────────────────────
                    NothingSectionHeader(text = "Privacy")
                    NothingCard {
                        val crashEnabled by CrashReporting.enabled.collectAsState()
                        NothingListRow(
                            title = "Crash & error reports",
                            subtitle =
                                "Off by default. Sends anonymous crash reports to the developer's own server — no third-party SDKs.",
                            trailing = {
                                NothingToggle(
                                    checked = crashEnabled,
                                    onCheckedChange = { CrashReporting.setEnabled(it) },
                                )
                            },
                        )
                    }

                    // ── Feedback ──────────────────────────────────────────────
                    var showFeedback by remember { mutableStateOf(false) }
                    NothingSectionHeader(text = "Feedback")
                    NothingCard {
                        NothingListRow(
                            title = "Send feedback",
                            subtitle = "Bug report or idea — goes straight to the developer's inbox.",
                            onClick = { showFeedback = true },
                        )
                    }

                    // ── Misc ──────────────────────────────────────────────────
                    NothingSectionHeader(text = "More")
                    NothingCard {
                        NothingListRow(
                            title = "How to Use",
                            onClick = onGuide,
                        )
                        NothingDivider()
                        NothingListRow(
                            title = "Setup Guide",
                            onClick = onOnboarding,
                        )
                        NothingDivider()
                        NothingListRow(
                            title = "Glyph Preview",
                            onClick = onGlyphPreview,
                        )
                        NothingDivider()
                        NothingListRow(
                            title = "Notification Log",
                            onClick = onNotificationLog,
                        )
                    }

                    // ── Update ────────────────────────────────────────────────
                    if (FeatureFlags.enableInAppUpdates) {
                        NothingSectionHeader(text = "Update")
                        val downloadProgress by updateViewModel.downloadProgress.collectAsState()
                        NothingCard {
                            UpdateSection(
                                currentVersion = updateViewModel.currentVersionName(),
                                updateInfo = updateInfo,
                                updateStatus = updateStatus,
                                downloadProgress = downloadProgress,
                                onCheck = { updateViewModel.checkForUpdate() },
                                onDownload = { info -> updateViewModel.startDownload(info) },
                                onInstall = { updateViewModel.installIfReady() },
                                onGrantPermission = { updateViewModel.openInstallPermissionSettings() },
                                onDismiss = { updateViewModel.clearUpdate() },
                            )
                        }
                    }

                    // ── About ─────────────────────────────────────────────────
                    val packageInfo =
                        remember {
                            runCatching {
                                context.packageManager.getPackageInfo(context.packageName, 0)
                            }.getOrNull()
                        }
                    val versionName = packageInfo?.versionName ?: "unknown"
                    val versionCode =
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                            packageInfo?.longVersionCode?.toString() ?: "?"
                        } else {
                            @Suppress("DEPRECATION")
                            packageInfo?.versionCode?.toString() ?: "?"
                        }
                    NothingSectionHeader(text = "About")
                    NothingCardLarge {
                        NothingInfoRow(label = "Version", value = versionName)
                        NothingDivider()
                        NothingInfoRow(label = "Build", value = versionCode)
                        NothingDivider()
                        NothingInfoRow(label = "Application ID", value = context.packageName)
                        NothingDivider()
                        NothingListRow(
                            title = "GitHub repository",
                            subtitle = "View source, report issues, or contribute",
                            onClick = {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/Dvorinka/Nothing_Modes")).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    },
                                )
                            },
                            trailing = {
                                Text(
                                    text = "OPEN",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NothingColors.accent,
                                    fontFamily = NothingFonts.mono(),
                                )
                            },
                        )
                        NothingDivider()
                        Text(
                            text = "Nothing Modes is open-source software released under GPL-3.0. Built for the Nothing community.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = NothingSpacing.md),
                        )
                        NothingPillButton(
                            text = "Open source license",
                            onClick = {
                                context.startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://github.com/Dvorinka/Nothing_Modes/blob/main/LICENSE"),
                                    ).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    },
                                )
                            },
                        )
                    }

                    Spacer(modifier = Modifier.height(NothingSpacing.xxxl))

                    if (showFeedback) {
                        FeedbackDialog(onDismiss = { showFeedback = false })
                    }
                }
            }
        }
    }

    specialPrompt?.let { access ->
        val copy = specialAccessDisclosure(access)
        PermissionDisclosureDialog(
            title = copy.title,
            body = copy.body,
            onConfirm = {
                val action = specialAction
                specialPrompt = null
                specialAction = null
                action?.invoke()
            },
            onDismiss = {
                specialPrompt = null
                specialAction = null
            },
        )
    }

    disclosurePermission?.let { permission ->
        val copy = permissionDisclosure(permission)
        PermissionDisclosureDialog(
            title = copy.title,
            body = copy.body,
            onConfirm = {
                disclosurePermission = null
                permissionLauncher.launch(permission)
            },
            onDismiss = {
                disclosurePermission = null
                pendingPermission = null
            },
        )
    }
}

@Composable
private fun UpdateSection(
    currentVersion: String,
    updateInfo: UpdateInfo?,
    updateStatus: UpdateStatus,
    downloadProgress: Float,
    onCheck: () -> Unit,
    onDownload: (UpdateInfo) -> Unit,
    onInstall: () -> Unit,
    onGrantPermission: () -> Unit,
    onDismiss: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(NothingSpacing.md),
        verticalArrangement = Arrangement.spacedBy(NothingSpacing.md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.SystemUpdate,
                    contentDescription = null,
                    modifier = Modifier.padding(end = NothingSpacing.sm),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
                NothingLabel(text = "Nothing Modes")
            }
            Text(
                text = currentVersion.ifBlank { "unknown" },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontFamily = NothingFonts.mono(),
            )
        }

        when (updateStatus) {
            UpdateStatus.IDLE,
            UpdateStatus.UP_TO_DATE,
            -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (updateStatus == UpdateStatus.UP_TO_DATE) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = NothingColors.accent,
                        )
                        Text(
                            text = "Up to date",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NothingColors.accent,
                            fontFamily = NothingFonts.mono(),
                        )
                    }
                    NothingPillButton(
                        text = if (updateStatus == UpdateStatus.UP_TO_DATE) "Check again" else "Check for updates",
                        onClick = onCheck,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            UpdateStatus.CHECKING -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.width(20.dp).height(20.dp),
                        color = NothingColors.accent,
                        strokeWidth = 2.dp,
                    )
                    Text(
                        text = "Checking GitHub...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = NothingFonts.mono(),
                    )
                }
            }
            UpdateStatus.AVAILABLE -> {
                updateInfo?.let { info ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NewReleases,
                            contentDescription = null,
                            modifier = Modifier.padding(end = NothingSpacing.sm),
                            tint = NothingColors.accent,
                        )
                        Column {
                            Text(
                                text = "Update available",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontFamily = NothingFonts.mono(),
                            )
                            Text(
                                text = info.displayVersion,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontFamily = NothingFonts.mono(),
                            )
                        }
                    }
                    if (info.releaseNotes.isNotBlank()) {
                        Text(
                            text = info.releaseNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = NothingFonts.mono(),
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(64.dp)
                                    .verticalScroll(rememberScrollState()),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                    ) {
                        NothingPillButton(
                            text = "Download",
                            onClick = { onDownload(info) },
                            modifier = Modifier.weight(1f),
                        )
                        NothingGhostButton(
                            text = "Dismiss",
                            onClick = onDismiss,
                        )
                    }
                }
            }
            UpdateStatus.DOWNLOADING -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Downloading,
                        contentDescription = null,
                        modifier = Modifier.padding(end = NothingSpacing.sm),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                    Column {
                        Text(
                            text = "Downloading ${updateInfo?.displayVersion ?: ""}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontFamily = NothingFonts.mono(),
                        )
                        Text(
                            text = "${(downloadProgress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = NothingFonts.mono(),
                        )
                    }
                }
                NothingSegmentedBar(
                    total = 20,
                    filled = (downloadProgress * 20).toInt().coerceIn(0, 20),
                    height = 6f,
                    fillColor = NothingColors.accent,
                )
            }
            UpdateStatus.DOWNLOADED -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DownloadForOffline,
                        contentDescription = null,
                        modifier = Modifier.padding(end = NothingSpacing.sm),
                        tint = NothingColors.accent,
                    )
                    Text(
                        text = "Ready to install",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontFamily = NothingFonts.mono(),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                ) {
                    NothingPillButton(
                        text = "Install update",
                        onClick = onInstall,
                        modifier = Modifier.weight(1f),
                    )
                    NothingGhostButton(
                        text = "Dismiss",
                        onClick = onDismiss,
                    )
                }
            }
            UpdateStatus.NEEDS_PERMISSION -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Security,
                        contentDescription = null,
                        modifier = Modifier.padding(end = NothingSpacing.sm),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Install permission required to update.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontFamily = NothingFonts.mono(),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                ) {
                    NothingSecondaryButton(
                        text = "Open settings",
                        onClick = onGrantPermission,
                        modifier = Modifier.weight(1f),
                    )
                    NothingGhostButton(
                        text = "Dismiss",
                        onClick = onDismiss,
                    )
                }
            }
        }
    }
}

private fun openAppInfo(context: android.content.Context) {
    openSystemSettings(
        context,
        Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        },
    )
}

/** The monitor alert can't be removed while the service runs — the channel page is where it can be silenced. */
private fun openMonitorChannelSettings(context: android.content.Context) {
    runCatching {
        context.startActivity(
            Intent(AndroidSettings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
                putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName)
                putExtra(AndroidSettings.EXTRA_CHANNEL_ID, PersistentMonitorService.CHANNEL_ID)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
    }.onFailure {
        runCatching {
            context.startActivity(
                Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                },
            )
        }
    }
}

/** Launch the Shizuku manager app so the user can start or manage it. */
private fun openShizuku(context: android.content.Context) {
    val intent =
        context.packageManager
            .getLaunchIntentForPackage("moe.shizuku.privileged.api")
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (intent != null) {
        context.startActivity(intent)
    } else {
        // Manager missing or hidden: send the user to its store listing instead.
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=moe.shizuku.privileged.api"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }
}

@Composable
private fun RestrictedSettingsGuide(
    context: android.content.Context,
    capabilities: DeviceCapabilities,
) {
    NothingCardLarge(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = NothingSpacing.sm),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            NothingRedDot(size = 8f)
            Spacer(modifier = Modifier.width(NothingSpacing.sm))
            NothingLabel(text = "Restricted settings required")
        }
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        Text(
            text = "Android 13+ blocks special permissions for sideloaded apps. Enable them first, then grant each permission below.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        Column(
            verticalArrangement = Arrangement.spacedBy(NothingSpacing.xs),
        ) {
            listOf(
                "Open App Info",
                "Tap the ⋮ menu",
                "Choose \"Allow restricted settings\"",
                "Return here and tap each permission's Manage button",
            ).forEachIndexed { i, step ->
                Row {
                    Text(
                        text = "${i + 1}.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = NothingFonts.mono(),
                    )
                    Spacer(modifier = Modifier.width(NothingSpacing.sm))
                    Text(
                        text = step,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontFamily = NothingFonts.mono(),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(NothingSpacing.md))
        NothingPillButton(
            text = "Open App Info",
            onClick = {
                context.startActivity(
                    Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.parse("package:${context.packageName}")
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    },
                )
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun PermissionRow(
    label: String,
    granted: Boolean,
    isRuntime: Boolean = false,
    onOpenSettings: (() -> Unit)? = null,
    onOpenAppInfo: (() -> Unit)? = null,
    onGrant: (() -> Unit)? = null,
    infoText: String? = null,
) {
    NothingListRow(
        title = label,
        selected = false,
        infoText = infoText,
        onClick = {
            when {
                isRuntime && !granted -> onGrant?.invoke()
                onOpenSettings != null -> onOpenSettings()
                else -> onOpenAppInfo?.invoke()
            }
        },
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NothingStatusDot(
                    color = if (granted) MaterialTheme.colorScheme.primary else NothingColors.accent,
                    size = 6f,
                )
                Spacer(modifier = Modifier.padding(end = 6.dp))
                Text(
                    text = if (granted) "GRANTED" else "NOT GRANTED",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                )
                Text(
                    text =
                        if (granted) {
                            "MANAGE"
                        } else if (isRuntime) {
                            "GRANT"
                        } else {
                            "MANAGE"
                        },
                    style = MaterialTheme.typography.labelSmall,
                    color = NothingColors.accent,
                    modifier =
                        Modifier
                            .clickable {
                                when {
                                    isRuntime && !granted -> onGrant?.invoke()
                                    onOpenSettings != null -> onOpenSettings()
                                    else -> onOpenAppInfo?.invoke()
                                }
                            }.padding(start = NothingSpacing.sm),
                )
            }
        },
    )
}

@Composable
private fun ThemeSection() {
    val themeManager = ThemeManager.instance
    val mode by themeManager.mode.collectAsState()
    val uiStyle by themeManager.uiStyle.collectAsState()
    val modes = ThemeManager.ThemeMode.entries.toList()
    val labels = modes.map { it.name.lowercase().replaceFirstChar { c -> c.uppercase() } }
    val selectedIndex = modes.indexOf(mode)

    NothingSegmentedControl(
        segments = labels,
        selectedIndex = selectedIndex,
        onSelected = { index -> themeManager.setMode(modes[index]) },
        modifier = Modifier.padding(vertical = NothingSpacing.sm),
    )

    val styles = ThemeManager.UiStyle.entries.toList()
    val styleLabels =
        styles.map {
            when (it) {
                ThemeManager.UiStyle.AUTO -> "Auto"
                ThemeManager.UiStyle.NOTHING -> "Nothing"
                ThemeManager.UiStyle.CLASSIC -> "Classic"
            }
        }
    Text(
        text = "Interface style",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = NothingSpacing.sm),
    )
    NothingSegmentedControl(
        segments = styleLabels,
        selectedIndex = styles.indexOf(uiStyle),
        onSelected = { index -> themeManager.setUiStyle(styles[index]) },
        modifier = Modifier.padding(vertical = NothingSpacing.sm),
    )
    Text(
        text = "Nothing = dot-matrix look. Classic = standard Android. Auto = match your phone.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun DeviceAdminSection(context: android.content.Context) {
    val dm = remember { context.getSystemService(android.app.admin.DevicePolicyManager::class.java) }
    val comp =
        remember {
            android.content.ComponentName(
                context.packageName,
                "com.tdvorak.nothingmodes.automation.lifecycle.NothingDeviceAdminReceiver",
            )
        }
    var isActive by remember { mutableStateOf(dm.isAdminActive(comp)) }

    NothingListRow(
        title = "Device Admin",
        subtitle = "Required for Lock Screen action",
        onClick = {},
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NothingStatusDot(
                    color = if (isActive) MaterialTheme.colorScheme.primary else NothingColors.accent,
                    size = 6f,
                )
                Spacer(modifier = Modifier.padding(end = 6.dp))
                Text(
                    text = if (isActive) "ACTIVE" else "NOT ACTIVE",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = NothingFonts.mono(),
                )
            }
        },
    )

    val launcher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.StartActivityForResult(),
        ) {
            isActive = dm.isAdminActive(comp)
        }

    if (isActive) {
        NothingSecondaryButton(
            text = "Revoke",
            onClick = {
                dm.removeActiveAdmin(comp)
                isActive = false
            },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = NothingSpacing.sm),
        )
    } else {
        NothingSecondaryButton(
            text = "Activate",
            onClick = {
                val intent =
                    Intent(android.app.admin.DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                        putExtra(android.app.admin.DevicePolicyManager.EXTRA_DEVICE_ADMIN, comp)
                        putExtra(
                            android.app.admin.DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                            "Nothing Modes needs device admin to lock the screen via automation.",
                        )
                    }
                launcher.launch(intent)
            },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = NothingSpacing.sm),
        )
    }
}

private fun android.content.Context.distributionFlavor(): String {
    val info = packageManager.getApplicationInfo(packageName, android.content.pm.PackageManager.GET_META_DATA)
    return info.metaData?.getString("com.tdvorak.nothingmodes.distribution") ?: "github"
}

@Composable
private fun PlayBuildBanner(onDismiss: () -> Unit) {
    NothingCard {
        Row(
            modifier = Modifier.fillMaxWidth().padding(NothingSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Play build",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Lock screen and in-app updates are not in this version.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = "DISMISS",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontFamily = NothingFonts.mono(),
                modifier = Modifier.clickable(onClick = onDismiss).padding(NothingSpacing.sm),
            )
        }
    }
}

/** SDK int → "Android 16 (API 36)" style label for the About card. */
private fun androidVersionName(sdk: Int): String {
    val name =
        when (sdk) {
            36 -> "16"
            35 -> "15"
            34 -> "14"
            33 -> "13"
            32 -> "12.1"
            31 -> "12"
            30 -> "11"
            29 -> "10"
            else -> null
        }
    return if (name != null) "$name (API $sdk)" else "API $sdk"
}
