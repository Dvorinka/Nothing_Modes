package com.tdvorak.nothingmodes.ui.screens

import com.tdvorak.nothingmodes.ui.theme.SpaceGrotesk
import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings as AndroidSettings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Downloading
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DataObject
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.Downloading
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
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
import com.tdvorak.nothingmodes.capabilities.ShizukuCapabilityStatus
import com.tdvorak.nothingmodes.data.crash.CrashReporting
import com.tdvorak.nothingmodes.data.prefs.NotificationPreferences
import com.tdvorak.nothingmodes.engine.model.CreatorProfile
import com.tdvorak.nothingmodes.engine.runtime.AutomationStore
import com.tdvorak.nothingmodes.engine.runtime.EncryptedBackupCodec
import com.tdvorak.nothingmodes.engine.runtime.FeatureFlags
import com.tdvorak.nothingmodes.engine.runtime.ImportExportService
import com.tdvorak.nothingmodes.engine.runtime.ImportResult
import com.tdvorak.nothingmodes.engine.runtime.VariableStore
import com.tdvorak.nothingmodes.shizuku.ShizukuGateway
import com.tdvorak.nothingmodes.shizuku.ShizukuGatewayStatus
import com.tdvorak.nothingmodes.shizuku.ShizukuPermissionResult
import com.tdvorak.nothingmodes.ui.R
import com.tdvorak.nothingmodes.ui.components.NotifyRulesEditor
import com.tdvorak.nothingmodes.ui.components.PermissionDisclosureDialog
import com.tdvorak.nothingmodes.ui.components.SpecialAccess
import com.tdvorak.nothingmodes.ui.components.permissionDisclosure
import com.tdvorak.nothingmodes.ui.components.specialAccessDisclosure
import com.tdvorak.nothingmodes.ui.prefs.CreatorPreferences
import com.tdvorak.nothingmodes.ui.theme.LocalNothingDark
import com.tdvorak.nothingmodes.ui.theme.NothingBadgeTone
import com.tdvorak.nothingmodes.ui.theme.NothingCard
import com.tdvorak.nothingmodes.ui.theme.NothingCardCompact
import com.tdvorak.nothingmodes.ui.theme.NothingCardLarge
import com.tdvorak.nothingmodes.ui.theme.NothingColors
import com.tdvorak.nothingmodes.ui.theme.NothingCircleIconButton
import com.tdvorak.nothingmodes.ui.theme.NothingCompactPillButton
import com.tdvorak.nothingmodes.ui.theme.NothingDestructiveButton
import com.tdvorak.nothingmodes.ui.theme.NothingDivider
import com.tdvorak.nothingmodes.ui.theme.NothingDragHandle
import com.tdvorak.nothingmodes.ui.theme.NothingEditorialHeader
import com.tdvorak.nothingmodes.ui.theme.NothingEditorialTab
import com.tdvorak.nothingmodes.ui.theme.NothingEnumSelector
import com.tdvorak.nothingmodes.ui.theme.NothingEyebrow
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingGhostButton
import com.tdvorak.nothingmodes.ui.theme.NothingIconCircle
import com.tdvorak.nothingmodes.ui.theme.NothingInfoRow
import com.tdvorak.nothingmodes.ui.theme.NothingInput
import com.tdvorak.nothingmodes.ui.theme.NothingLabel
import com.tdvorak.nothingmodes.ui.theme.NothingListRow
import com.tdvorak.nothingmodes.ui.theme.NothingMicroTag
import com.tdvorak.nothingmodes.ui.theme.NothingPillButton
import com.tdvorak.nothingmodes.ui.theme.NothingPopover
import com.tdvorak.nothingmodes.ui.theme.NothingPopoverItem
import com.tdvorak.nothingmodes.ui.theme.NothingRedDot
import com.tdvorak.nothingmodes.ui.theme.NothingSecondaryButton
import com.tdvorak.nothingmodes.ui.theme.NothingSectionHeader
import com.tdvorak.nothingmodes.ui.theme.NothingSegmentedBar
import com.tdvorak.nothingmodes.ui.theme.NothingShapes
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing
import com.tdvorak.nothingmodes.ui.theme.NothingStatusDot
import com.tdvorak.nothingmodes.ui.theme.NothingToggle
import com.tdvorak.nothingmodes.ui.theme.ThemeManager
import com.tdvorak.nothingmodes.ui.util.UnitSystem
import com.tdvorak.nothingmodes.ui.util.UnitsManager
import com.tdvorak.nothingmodes.ui.util.openAppPermissionPage
import com.tdvorak.nothingmodes.ui.util.openSystemSettings
import com.tdvorak.nothingmodes.ui.util.permissionHealth
import com.tdvorak.nothingmodes.update.UpdateInfo
import com.tdvorak.nothingmodes.update.UpdateStatus
import com.tdvorak.nothingmodes.update.UpdateViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@HiltViewModel
class SettingsViewModel
    @Inject
    constructor(
        @ApplicationContext private val context: android.content.Context,
        private val shizukuGateway: ShizukuGateway,
        private val store: AutomationStore,
        private val variableStore: VariableStore,
    ) : ViewModel() {
        private val importExportService =
            ImportExportService(
                store,
                appVersion =
                    runCatching {
                        context.packageManager.getPackageInfo(context.packageName, 0).versionName
                    }.getOrNull().orEmpty(),
                variableStore = variableStore,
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

        private val _pendingEncryptedImport = MutableStateFlow<String?>(null)
        val pendingEncryptedImport: StateFlow<String?> = _pendingEncryptedImport.asStateFlow()

        private val _variables = MutableStateFlow<Map<String, String>>(variableStore.all())
        val variables: StateFlow<Map<String, String>> = _variables.asStateFlow()

        private val _healthSummary = MutableStateFlow(0 to 0)
        val healthSummary: StateFlow<Pair<Int, Int>> = _healthSummary.asStateFlow()

        fun detect(context: android.content.Context) {
            // Show the cached snapshot instantly, then refresh in the background.
            CapabilitiesCache.peek()?.let { _capabilities.value = it }
            viewModelScope.launch {
                val caps = CapabilitiesCache.refresh(context)
                val status = withContext(Dispatchers.IO) { shizukuGateway.status() }
                val rows = permissionHealth(context, caps, store.all())
                _capabilities.value = caps
                _shizukuStatus.value = status
                _healthSummary.value = rows.count { it.granted } to rows.size
                _variables.value = variableStore.all()
            }
        }

        fun refreshVariables() {
            _variables.value = variableStore.all()
        }

        fun setVariable(
            name: String,
            value: String,
        ) {
            variableStore.set(name, value)
            refreshVariables()
        }

        fun removeVariable(name: String) {
            variableStore.remove(name)
            refreshVariables()
        }

        fun clearVariables() {
            variableStore.clear()
            refreshVariables()
        }

        fun requestShizukuPermission() {
            viewModelScope.launch {
                _permissionResult.value = shizukuGateway.requestPermission(rationaleShown = true)
                _shizukuStatus.value = shizukuGateway.status()
            }
        }

        fun export(passphrase: String? = null) {
            viewModelScope.launch {
                // Local backup path - keep every field, nothing is scrubbed.
                val payload =
                    withContext(Dispatchers.IO) {
                        val raw = importExportService.exportBackup().json
                        if (!passphrase.isNullOrEmpty()) {
                            EncryptedBackupCodec.encrypt(raw, passphrase)
                        } else {
                            raw
                        }
                    }
                _exportReady.value = payload
            }
        }

        fun import(json: String) {
            viewModelScope.launch {
                _importResult.value = withContext(Dispatchers.IO) { importExportService.import(json) }
                refreshVariables()
            }
        }

        fun decryptAndImport(passphrase: String) {
            val payload = _pendingEncryptedImport.value ?: return
            _pendingEncryptedImport.value = null
            viewModelScope.launch {
                val result =
                    withContext(Dispatchers.IO) {
                        runCatching { EncryptedBackupCodec.decrypt(payload, passphrase) }
                            .fold(
                                onSuccess = { decrypted -> importExportService.import(decrypted) },
                                onFailure = { err ->
                                    ImportResult(
                                        imported = 0,
                                        skipped = 0,
                                        errors = listOf("Decrypt failed: ${err.message ?: "wrong passphrase"}"),
                                    )
                                },
                            )
                    }
                _importResult.value = result
                refreshVariables()
            }
        }

        fun dismissPendingEncryptedImport() {
            _pendingEncryptedImport.value = null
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
                val raw =
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            input.readBytes().toString(Charsets.UTF_8)
                        }
                    } ?: return@launch
                if (EncryptedBackupCodec.isEncrypted(raw)) {
                    _pendingEncryptedImport.value = raw
                } else {
                    import(raw)
                }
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
    val pendingEncryptedImport by viewModel.pendingEncryptedImport.collectAsState()
    val variables by viewModel.variables.collectAsState()
    val healthSummary by viewModel.healthSummary.collectAsState()
    val updateInfo by updateViewModel.updateInfo.collectAsState()
    val updateStatus by updateViewModel.updateStatus.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current
    var showVariablesSheet by remember { mutableStateOf(false) }
    var showEncryptExportDialog by remember { mutableStateOf(false) }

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

    // One launcher serves every runtime permission row - the contract takes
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

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                NothingEditorialHeader {
                    NothingEditorialTab(stringResource(R.string.screen_settings))
                }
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
                            .padding(horizontal = 20.dp)
                            .padding(bottom = 112.dp),
                ) {
                    Spacer(modifier = Modifier.height(12.dp))

                    caps?.let { capabilities ->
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

                        DevicePassportCard(capabilities)
                        Spacer(Modifier.height(14.dp))
                        var showGrants by rememberSaveable { mutableStateOf(false) }
                        NothingCardCompact {
                            val (granted, total) = healthSummary
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                NothingEyebrow("Permissions")
                                Text(
                                    "$granted/$total",
                                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 24.sp),
                                    fontFamily = NothingFonts.doto(),
                                    color = if (granted < total) NothingColors.accent else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            if (total > 0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    repeat(total) { index ->
                                        Box(
                                            Modifier.weight(1f).height(7.dp).clip(NothingShapes.pill)
                                                .background(if (index < granted) NothingColors.success else NothingColors.accent),
                                        )
                                    }
                                }
                            }
                            Text(
                                text = if (showGrants) "Hide grant details" else "Inspect $total grants",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
                                color = NothingColors.accent,
                                modifier = Modifier.clickable { showGrants = !showGrants }.padding(vertical = 2.dp),
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        NothingCardCompact {
                            ThemeSection()
                            val unitsManager = remember { UnitsManager.get(context) }
                            val unitSystem by unitsManager.system.collectAsState()
                            var unitsMenuOpen by remember { mutableStateOf(false) }
                            Row(
                                Modifier.fillMaxWidth().padding(top = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Measurement units", style = MaterialTheme.typography.bodySmall)
                                Box {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = NothingShapes.pill,
                                        modifier = Modifier.clickable { unitsMenuOpen = true },
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        ) {
                                            Text(
                                                text = unitSystem.label,
                                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, fontFamily = SpaceGrotesk),
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Icon(
                                                imageVector = ImageVector.vectorResource(R.drawable.showcase_chev_down),
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(12.dp),
                                            )
                                        }
                                    }
                                    NothingPopover(unitsMenuOpen, { unitsMenuOpen = false }) {
                                        UnitSystem.entries.forEach { entry ->
                                            NothingPopoverItem(
                                                label = entry.label,
                                                checked = entry == unitSystem,
                                                onClick = {
                                                    unitsManager.set(entry)
                                                    unitsMenuOpen = false
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        val crashEnabled by CrashReporting.enabled.collectAsState()
                        NothingCardCompact {
                            NothingListRow(
                                title = "Variables & Backup",
                                subtitle = "${variables.size} live tokens + JSON export",
                                leading = {
                                    NothingIconCircle(size = 32f) {
                                        Icon(
                                            imageVector = ImageVector.vectorResource(R.drawable.showcase_code),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                },
                                trailing = {
                                    Icon(
                                        imageVector = ImageVector.vectorResource(R.drawable.showcase_chev),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp),
                                    )
                                },
                                onClick = {
                                    viewModel.refreshVariables()
                                    showVariablesSheet = true
                                },
                            )
                            NothingDivider()
                            NothingListRow(
                                title = "Silence monitor channel",
                                subtitle = "Keep FGS alive, quiet shade banner",
                                leading = {
                                    NothingIconCircle(size = 32f) {
                                        Icon(
                                            imageVector = ImageVector.vectorResource(R.drawable.showcase_bell),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                },
                                trailing = {
                                    Icon(
                                        imageVector = ImageVector.vectorResource(R.drawable.showcase_chev),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp),
                                    )
                                },
                                onClick = { openMonitorChannelSettings(context) },
                            )
                            NothingDivider()
                            NothingListRow(
                                title = "Crash reports (opt-in)",
                                subtitle = if (crashEnabled) "Anonymous reports enabled" else "Disabled by default",
                                leading = {
                                    NothingIconCircle(size = 32f) {
                                        Icon(
                                            imageVector = ImageVector.vectorResource(R.drawable.showcase_archive),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                },
                                trailing = {
                                    NothingToggle(
                                        checked = crashEnabled,
                                        onCheckedChange = { CrashReporting.setEnabled(it) },
                                    )
                                },
                            )
                            NothingDivider()
                            NothingListRow(
                                title = "Guide, privacy & about",
                                subtitle = "Nothing Modes v$versionName",
                                leading = {
                                    NothingIconCircle(size = 32f) {
                                        Icon(
                                            imageVector = ImageVector.vectorResource(R.drawable.showcase_help),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                },
                                trailing = {
                                    Icon(
                                        imageVector = ImageVector.vectorResource(R.drawable.showcase_chev),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp),
                                    )
                                },
                                onClick = onGuide,
                            )
                        }
                        Spacer(Modifier.height(14.dp))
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
                    Spacer(modifier = Modifier.height(14.dp))
                }


                    if (showGrants) {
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
                    // restricted settings - showing the sideload steps there is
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
                                    "things Android normally blocks - dark mode, airplane mode, " +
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
                                    ShizukuPermissionResult.GRANTED -> "Granted"
                                    ShizukuPermissionResult.DENIED -> "Denied"
                                    ShizukuPermissionResult.RATIONALE_REQUIRED -> "Rationale required"
                                    ShizukuPermissionResult.UNAVAILABLE -> "Unavailable"
                                }
                            val resultTone =
                                when (result) {
                                    ShizukuPermissionResult.GRANTED -> NothingBadgeTone.GREEN
                                    else -> NothingBadgeTone.RED
                                }
                            NothingMicroTag(
                                text = resultText,
                                tone = resultTone,
                                modifier = Modifier.padding(top = NothingSpacing.xs),
                            )
                        }
                    }

                    // ── Device Admin ──────────────────────────────────────────
                    // Play flavor strips the admin receiver - hide the dead section.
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

                    }

                    // Collapsible container for secondary settings & about so the main view stays 1:1 with showcase.
                    var showMoreSettings by rememberSaveable { mutableStateOf(false) }
                    var showFeedback by remember { mutableStateOf(false) }
                    NothingCardCompact {
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { showMoreSettings = !showMoreSettings }.padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            NothingEyebrow("More settings & about")
                            Icon(
                                imageVector = ImageVector.vectorResource(if (showMoreSettings) R.drawable.showcase_up else R.drawable.showcase_chev_down),
                                contentDescription = if (showMoreSettings) "Collapse" else "Expand",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }

                    if (showMoreSettings) {
                    // ── Notifications ─────────────────────────────────────────
                    NothingSectionHeader(text = "Default notifications")
                    NothingCardLarge {
                        val notificationPrefs = remember { NotificationPreferences(context) }
                        var defaultRules by remember { mutableStateOf(notificationPrefs.getDefaultRules()) }

                        Text(
                            text = "Quick controls are on by default — a quiet card in the shade to pause, stop or end a mode. No 'mode ran' pop-up. Add extra heads-ups below only if you want them, or remove Controls to silence everything.",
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

                    // ── Quick settings tiles & widgets ────────────────────────
                    NothingSectionHeader(text = "Quick settings")
                    NothingCard {
                        NothingListRow(
                            title = "Tiles & cycle controls",
                            subtitle =
                                "Ultra dim, screen timeout, brightness and custom " +
                                    "tap-to-cycle tiles for the shade - plus the cycle widget.",
                            onClick = onQuickSettings,
                        )
                    }

                    importResult?.let { result ->
                        Spacer(modifier = Modifier.height(NothingSpacing.sm))
                        NothingCardCompact {
                            Text(
                                text = "Imported: ${result.imported} - Skipped: ${result.skipped}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontFamily = NothingFonts.mono(),
                            )
                            result.errors.forEach { error ->
                                NothingMicroTag(error, tone = NothingBadgeTone.RED, modifier = Modifier.padding(top = 4.dp))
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
                                placeholder = "@handle - shown publicly",
                            )
                            NothingInput(
                                value = profile.email,
                                onValueChange = { profile = profile.copy(email = it) },
                                label = "Email",
                                placeholder = "Private - decision notice only",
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

                    // ── Feedback ──────────────────────────────────────────────
                    NothingSectionHeader(text = "Feedback")
                    NothingCard {
                        NothingListRow(
                            title = "Send feedback",
                            subtitle = "Bug report or idea - goes straight to the developer's inbox.",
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
                        val glyphCaps = caps
                        if (glyphCaps?.hasGlyphLightStripe == true || glyphCaps?.hasGlyphMatrix == true) {
                            NothingDivider()
                            NothingListRow(
                                title = "Glyph Preview",
                                onClick = onGlyphPreview,
                            )
                        }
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
                    }

                    Spacer(modifier = Modifier.height(NothingSpacing.lg))

                    if (showFeedback) {
                        FeedbackDialog(onDismiss = { showFeedback = false })
                    }
                }
            }
        }
        }
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
            bottomBar()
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

    if (showVariablesSheet) {
        VariablesInspectorSheet(
            variables = variables,
            importResult = importResult,
            onSet = viewModel::setVariable,
            onRemove = viewModel::removeVariable,
            onClear = viewModel::clearVariables,
            onExportPlain = {
                viewModel.export(null)
                exportLauncher.launch("nothing-modes-export.json")
            },
            onExportEncrypted = {
                showVariablesSheet = false
                showEncryptExportDialog = true
            },
            onImportBackup = { importLauncher.launch(arrayOf("*/*")) },
            onDismissImportResult = { viewModel.clearImportResult() },
            onDismiss = { showVariablesSheet = false },
        )
    }

    if (showEncryptExportDialog) {
        PassphraseDialog(
            title = "Encrypt backup",
            subtitle = "Protect this backup with AES-256-GCM. Save the passphrase - lost passphrases cannot be recovered.",
            confirmLabel = "Encrypt",
            onConfirm = { passphrase ->
                showEncryptExportDialog = false
                viewModel.export(passphrase)
                exportLauncher.launch("nothing-modes-backup.nmenc")
            },
            onDismiss = { showEncryptExportDialog = false },
        )
    }

    if (pendingEncryptedImport != null) {
        PassphraseDialog(
            title = "Unlock encrypted backup",
            subtitle = "Enter the passphrase used when this backup was exported.",
            confirmLabel = "Decrypt",
            onConfirm = { passphrase -> viewModel.decryptAndImport(passphrase) },
            onDismiss = { viewModel.dismissPendingEncryptedImport() },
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

/** The monitor alert can't be removed while the service runs - the channel page is where it can be silenced. */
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
                    style = MaterialTheme.typography.labelSmall,
                    color = if (granted) MaterialTheme.colorScheme.onSurfaceVariant else NothingColors.accent,
                    fontFamily = NothingFonts.mono(),
                )
                Text(
                    text =
                        if (granted) {
                            "MANAGE"
                        } else if (isRuntime) {
                            "GRANT"
                        } else {
                            "FIX"
                        },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (granted) MaterialTheme.colorScheme.onSurfaceVariant else NothingColors.accent,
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
    val manager = ThemeManager.instance
    val mode by manager.mode.collectAsState()
    val isDark = LocalNothingDark.current

    NothingEyebrow("Appearance (pure Nothing)")
    Spacer(Modifier.height(12.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(ThemeManager.ThemeMode.DARK, ThemeManager.ThemeMode.LIGHT).forEach { entry ->
            val dark = entry == ThemeManager.ThemeMode.DARK
            val selected =
                if (mode == ThemeManager.ThemeMode.SYSTEM) dark == isDark
                else entry == mode
            val previewBg = if (dark) Color.Black else Color(0xFFF3F3EF)
            val previewInk = if (dark) Color.White else Color(0xFF111114)
            val previewSurface = if (dark) Color(0xFF111114) else Color.White
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(NothingShapes.railCard)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(1.5.dp, if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent, NothingShapes.railCard)
                    .clickable { manager.setMode(entry) }
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(
                    Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(10.dp)).background(previewBg).padding(8.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Box(Modifier.fillMaxWidth(0.45f).height(6.dp).clip(NothingShapes.pill).background(previewInk))
                    Box(Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(6.dp)).background(previewSurface))
                }
                Text(if (dark) "OLED Dark" else "Warm Paper", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            }
        }
    }
    Row(
        Modifier.fillMaxWidth().padding(top = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Follow system", style = MaterialTheme.typography.bodySmall)
        val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
        NothingToggle(
            checked = mode == ThemeManager.ThemeMode.SYSTEM,
            onCheckedChange = { checked ->
                manager.setMode(
                    if (checked) ThemeManager.ThemeMode.SYSTEM
                    else if (systemDark) ThemeManager.ThemeMode.DARK else ThemeManager.ThemeMode.LIGHT,
                )
            },
            showLabels = false,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DevicePassportCard(capabilities: DeviceCapabilities) {
    val context = LocalContext.current
    val ink = MaterialTheme.colorScheme.onSurface
    NothingCardCompact {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Canvas(Modifier.size(width = 38.dp, height = 58.dp)) {
                drawRoundRect(
                    ink, Offset(3.dp.toPx(), 2.dp.toPx()), Size(32.dp.toPx(), 54.dp.toPx()),
                    CornerRadius(8.dp.toPx()), style = Stroke(1.35.dp.toPx()),
                )
                if (capabilities.isNothingDevice) {
                    listOf(12 to 12, 20 to 12, 12 to 20).forEach { (x, y) ->
                        drawCircle(ink, 2.8.dp.toPx(), Offset(x.dp.toPx(), y.dp.toPx()), style = Stroke(1.35.dp.toPx()))
                    }
                    drawCircle(ink, 4.5.dp.toPx(), Offset(27.dp.toPx(), 13.dp.toPx()), style = Stroke(1.35.dp.toPx()))
                    drawRoundRect(
                        ink.copy(alpha = 0.45f), Offset(8.dp.toPx(), 34.dp.toPx()), Size(22.dp.toPx(), 14.dp.toPx()),
                        CornerRadius(4.dp.toPx()), style = Stroke(1.35.dp.toPx()),
                    )
                    drawCircle(NothingColors.accent, 1.3.dp.toPx(), Offset(28.dp.toPx(), 44.dp.toPx()))
                } else {
                    drawCircle(ink, 1.7.dp.toPx(), Offset(19.dp.toPx(), 8.dp.toPx()))
                    drawRoundRect(
                        ink.copy(alpha = 0.45f), Offset(13.dp.toPx(), 49.dp.toPx()), Size(12.dp.toPx(), 2.dp.toPx()),
                        CornerRadius(1.dp.toPx()), style = Stroke(1.1.dp.toPx()),
                    )
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                val titleText = capabilities.deviceName.ifEmpty { capabilities.deviceModel.ifEmpty { "Android device" } }
                val modelPart =
                    if (capabilities.deviceModel.isNotEmpty() && capabilities.deviceModel != titleText) {
                        capabilities.deviceModel
                    } else {
                        android.os.Build.MANUFACTURER.replaceFirstChar { it.uppercase() }.takeIf { it.isNotBlank() }
                    }
                val subtitleText =
                    listOfNotNull(
                        modelPart,
                        androidVersionName(capabilities.androidVersion),
                        context.distributionFlavor().replaceFirstChar { it.uppercase() },
                    ).joinToString(" - ")
                Text(
                    titleText,
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp),
                )
                Text(
                    subtitleText,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (capabilities.isNothingDevice) NothingMicroTag("Nothing device")
                    NothingMicroTag(
                        "Shizuku",
                        tone =
                            when (capabilities.shizukuStatus) {
                                ShizukuCapabilityStatus.AUTHORIZED -> NothingBadgeTone.GREEN
                                ShizukuCapabilityStatus.RUNNING_NOT_AUTHORIZED,
                                ShizukuCapabilityStatus.INSTALLED_NOT_RUNNING,
                                -> NothingBadgeTone.AMBER
                                else -> NothingBadgeTone.NEUTRAL
                            },
                    )
                    if (capabilities.hasGlyphMatrix && capabilities.glyphMatrixSize > 0) {
                        NothingMicroTag("${capabilities.glyphMatrixSize}x${capabilities.glyphMatrixSize} matrix", tone = NothingBadgeTone.GREEN)
                    }
                    if (capabilities.hasGlyphLightStripe) NothingMicroTag("Light stripe", tone = NothingBadgeTone.GREEN)
                    NothingMicroTag("FGS", tone = NothingBadgeTone.GREEN)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VariablesInspectorSheet(
    variables: Map<String, String>,
    importResult: ImportResult?,
    onSet: (String, String) -> Unit,
    onRemove: (String) -> Unit,
    onClear: () -> Unit,
    onExportPlain: () -> Unit,
    onExportEncrypted: () -> Unit,
    onImportBackup: () -> Unit,
    onDismissImportResult: () -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var value by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf(false) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
        shape = NothingShapes.dialog,
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = NothingColors.sheetScrim,
        dragHandle = { NothingDragHandle() },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Variables & Backup",
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                NothingCircleIconButton(ImageVector.vectorResource(R.drawable.showcase_close), "Close", onDismiss, subtle = true, sizeDp = 30f)
            }
            Text(
                text = "Use {var_<name>} tokens in templates and conditions.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (variables.isEmpty()) {
                Text("No variables stored.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Column {
                    variables.entries.sortedBy { it.key }.forEachIndexed { index, (key, stored) ->
                        if (index > 0) NothingDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                name = key
                                value = stored
                                editing = true
                            }.padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                key,
                                Modifier.weight(1f),
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = NothingFonts.mono(),
                            )
                            Text(
                                stored,
                                Modifier.weight(1f),
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = NothingFonts.mono(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            NothingCircleIconButton(
                                ImageVector.vectorResource(R.drawable.showcase_trash),
                                "Delete $key",
                                { onRemove(key) },
                                sizeDp = 26f,
                                tint = NothingColors.accent,
                            )
                        }
                    }
                }
            }
            if (editing) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NothingInput(name, { name = it }, "Name", Modifier.weight(1f), placeholder = "mode_flag")
                    NothingInput(value, { value = it }, "Value", Modifier.weight(1f), placeholder = "on")
                }
                NothingPillButton(
                    text = "Save variable",
                    enabled = name.isNotBlank(),
                    onClick = {
                        onSet(name.trim(), value)
                        editing = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                NothingCompactPillButton("+ Add variable", {
                    name = ""
                    value = ""
                    editing = true
                }, active = true)
            }
            if (variables.isNotEmpty()) {
                NothingDestructiveButton("Clear all variables", onClear, Modifier.fillMaxWidth())
            }
            NothingDivider()
            NothingEyebrow("Backup & restore")
            Text(
                text = "Export modes as plain JSON or encrypted with a passphrase (AES-256-GCM).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                NothingSecondaryButton("Export JSON", onExportPlain, modifier = Modifier.weight(1f))
                NothingSecondaryButton("Encrypted", onExportEncrypted, modifier = Modifier.weight(1f))
            }
            NothingSecondaryButton("Import backup", onImportBackup, modifier = Modifier.fillMaxWidth())
            importResult?.let { result ->
                Text(
                    text = "Imported: ${result.imported} - Skipped: ${result.skipped}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontFamily = NothingFonts.mono(),
                )
                result.errors.forEach { error ->
                    NothingMicroTag(error, tone = NothingBadgeTone.RED)
                }
                NothingGhostButton("Dismiss", onDismissImportResult)
            }
        }
    }
}

@Composable
private fun PassphraseDialog(
    title: String,
    subtitle: String,
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var passphrase by remember { mutableStateOf("") }
    BasicAlertDialog(
        onDismissRequest = onDismiss,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = NothingSpacing.md),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = NothingShapes.dialog,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(NothingSpacing.lg)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = NothingColors.accent,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(NothingSpacing.xs))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontFamily = SpaceGrotesk,
                    )
                }
                Spacer(modifier = Modifier.height(NothingSpacing.xs))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(NothingSpacing.md))
                NothingInput(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    label = "Passphrase",
                    visualTransformation = PasswordVisualTransformation(),
                )
                Spacer(modifier = Modifier.height(NothingSpacing.lg))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                ) {
                    NothingGhostButton(
                        text = "Cancel",
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                    )
                    NothingPillButton(
                        text = confirmLabel,
                        enabled = passphrase.isNotEmpty(),
                        onClick = { onConfirm(passphrase) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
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
    val version =
        when (sdk) {
            37 -> "17"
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
    return if (version != null) "Android $version (API $sdk)" else "Android API $sdk"
}
