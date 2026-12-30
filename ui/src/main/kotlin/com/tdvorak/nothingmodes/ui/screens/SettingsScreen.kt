package com.tdvorak.nothingmodes.ui.screens
import com.tdvorak.nothingmodes.strings.AppLinks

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextOverflow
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
import com.tdvorak.nothingmodes.automation.lifecycle.LocalApiSettings
import com.tdvorak.nothingmodes.automation.lifecycle.PersistentMonitorService
import com.tdvorak.nothingmodes.automation.lifecycle.startForegroundServiceSafely
import com.tdvorak.nothingmodes.capabilities.CapabilitiesCache
import com.tdvorak.nothingmodes.capabilities.CapabilityDetector
import com.tdvorak.nothingmodes.capabilities.DeviceCapabilities
import com.tdvorak.nothingmodes.capabilities.SdkCompat
import com.tdvorak.nothingmodes.capabilities.ShizukuCapabilityStatus
import com.tdvorak.nothingmodes.data.crash.CrashReporting
import com.tdvorak.nothingmodes.data.prefs.NotificationPreferences
import com.tdvorak.nothingmodes.engine.runtime.AutomationStore
import com.tdvorak.nothingmodes.engine.runtime.EncryptedBackupCodec
import com.tdvorak.nothingmodes.engine.runtime.FeatureFlags
import com.tdvorak.nothingmodes.engine.runtime.ImportExportService
import com.tdvorak.nothingmodes.engine.runtime.ImportResult
import com.tdvorak.nothingmodes.engine.runtime.VariableStore
import com.tdvorak.nothingmodes.shizuku.ShizukuGateway
import com.tdvorak.nothingmodes.shizuku.ShizukuGatewayStatus
import com.tdvorak.nothingmodes.shizuku.ShizukuPermissionResult
import com.tdvorak.nothingmodes.strings.AppLocale
import com.tdvorak.nothingmodes.strings.AppLocales
import com.tdvorak.nothingmodes.strings.R as StringsR
import com.tdvorak.nothingmodes.ui.R
import com.tdvorak.nothingmodes.ui.components.NotifyRulesEditor
import com.tdvorak.nothingmodes.ui.components.PermissionDisclosureDialog
import com.tdvorak.nothingmodes.ui.components.SpecialAccess
import com.tdvorak.nothingmodes.ui.components.permissionDisclosure
import com.tdvorak.nothingmodes.ui.components.specialAccessDisclosure
import com.tdvorak.nothingmodes.ui.theme.LocalNothingDark
import com.tdvorak.nothingmodes.ui.theme.LocalThemeStyle
import com.tdvorak.nothingmodes.ui.theme.MaterialPalette
import com.tdvorak.nothingmodes.ui.theme.MaterialPalettes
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
import com.tdvorak.nothingmodes.ui.theme.ThemeManager.ThemeStyle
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
            secret: Boolean = false,
        ) {
            if (secret) variableStore.setSecret(name, value) else variableStore.set(name, value)
            refreshVariables()
        }

        fun secretNames(): Set<String> = variableStore.secretNames()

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
                                        errors = listOf(context.getString(StringsR.string.settings_decrypt_failed, err.message ?: context.getString(StringsR.string.settings_wrong_passphrase))),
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    bottomBar: @Composable () -> Unit = {},
    onOnboarding: () -> Unit = {},
    onGuide: () -> Unit = {},
    onGlyphPreview: () -> Unit = {},
    onNotificationLog: () -> Unit = {},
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
    var localApiEnabled by remember { mutableStateOf(LocalApiSettings.isEnabled(context)) }
    var localApiToken by remember { mutableStateOf(LocalApiSettings.token(context)) }
    var showLocalApiDialog by remember { mutableStateOf(false) }
    fun refreshLocalApiServer() {
        context.startForegroundServiceSafely(
            Intent(context, PersistentMonitorService::class.java).apply {
                action = PersistentMonitorService.ACTION_REFRESH_LOCAL_API
            },
        )
    }
    var showEncryptExportDialog by remember { mutableStateOf(false) }
    var showChannelSwitch by remember { mutableStateOf(false) }
    var channelBackupSaved by remember { mutableStateOf(false) }
    var pendingExportName by remember { mutableStateOf<String?>(null) }
    var pendingExportIsChannel by remember { mutableStateOf(false) }
    var lastExportWasChannel by remember { mutableStateOf(false) }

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
            if (lastExportWasChannel && uri != null) channelBackupSaved = true
        }

    val importLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument(),
        ) { uri: Uri? ->
            if (uri != null) viewModel.readImportFromFile(uri)
        }

    // Wait for the async backup payload before opening the document saver.
    // The old flow launched the picker before exportReady was populated.
    LaunchedEffect(exportReady, pendingExportName) {
        val ready = exportReady
        val name = pendingExportName
        if (ready != null && name != null) {
            lastExportWasChannel = pendingExportIsChannel
            pendingExportName = null
            exportLauncher.launch(name)
        }
    }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                NothingEditorialHeader {
                    NothingEditorialTab(stringResource(StringsR.string.screen_settings))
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
                        val versionName = packageInfo?.versionName ?: stringResource(StringsR.string.state_unknown)
                        val versionCode = packageInfo?.longVersionCode?.toString() ?: "?"

                        DevicePassportCard(capabilities)
                        Spacer(Modifier.height(14.dp))
                        GuideSpotlightCard(onOpen = onGuide)
                        Spacer(Modifier.height(14.dp))
                        var showGrants by rememberSaveable { mutableStateOf(false) }
                        NothingCardCompact {
                            val (granted, total) = healthSummary
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                NothingEyebrow(stringResource(StringsR.string.settings_permissions))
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
                                text = if (showGrants) stringResource(StringsR.string.settings_hide_grants) else stringResource(StringsR.string.settings_inspect_grants, total),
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
                                Text(stringResource(StringsR.string.units_setting_label), style = MaterialTheme.typography.bodySmall)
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
                                                text = unitSystem.localizedLabel(context),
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
                                                label = entry.localizedLabel(context),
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
                            val currentLocale = remember(context) { AppLocales.current(context) }
                            var languageMenuOpen by remember { mutableStateOf(false) }
                            Row(
                                Modifier.fillMaxWidth().padding(top = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(stringResource(StringsR.string.settings_language), style = MaterialTheme.typography.bodySmall)
                                Box {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = NothingShapes.pill,
                                        modifier = Modifier.clickable { languageMenuOpen = true },
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        ) {
                                            Text(
                                                text = AppLocales.displayLabel(context, currentLocale),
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
                                    NothingPopover(languageMenuOpen, { languageMenuOpen = false }) {
                                        AppLocale.selectable.forEach { entry ->
                                            NothingPopoverItem(
                                                label = AppLocales.displayLabel(context, entry),
                                                checked = entry == currentLocale,
                                                onClick = {
                                                    languageMenuOpen = false
                                                    if (entry != currentLocale) {
                                                        AppLocales.set(context, entry)
                                                    }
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
                                title = stringResource(StringsR.string.settings_variables_backup),
                                subtitle = stringResource(StringsR.string.settings_variables_backup_sub, variables.size),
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
                                title = stringResource(StringsR.string.settings_silence_monitor),
                                subtitle = stringResource(StringsR.string.settings_silence_monitor_sub),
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
                                title = stringResource(StringsR.string.settings_crash_reports),
                                subtitle = stringResource(if (crashEnabled) StringsR.string.settings_crash_enabled else StringsR.string.settings_crash_disabled),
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
                                title = stringResource(StringsR.string.settings_local_api),
                                subtitle =
                                    if (localApiEnabled) {
                                        stringResource(StringsR.string.settings_local_api_on, LocalApiSettings.DEFAULT_PORT)
                                    } else {
                                        stringResource(StringsR.string.settings_local_api_off)
                                    },
                                leading = {
                                    NothingIconCircle(size = 32f) {
                                        Icon(
                                            imageVector = ImageVector.vectorResource(R.drawable.showcase_flow),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                },
                                trailing = {
                                    NothingToggle(
                                        checked = localApiEnabled,
                                        onCheckedChange = { enabled ->
                                            if (enabled) localApiToken = LocalApiSettings.token(context)
                                            LocalApiSettings.setEnabled(context, enabled)
                                            localApiEnabled = enabled
                                            refreshLocalApiServer()
                                        },
                                    )
                                },
                                onClick = {
                                    if (!localApiEnabled) {
                                        localApiToken = LocalApiSettings.token(context)
                                        LocalApiSettings.setEnabled(context, true)
                                        localApiEnabled = true
                                        refreshLocalApiServer()
                                    }
                                    showLocalApiDialog = true
                                },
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

                    NothingSectionHeader(text = stringResource(StringsR.string.settings_permissions))
                    NothingCard {
                        NothingListRow(
                            title = stringResource(StringsR.string.settings_health_check),
                            subtitle = stringResource(StringsR.string.settings_health_check_sub),
                            onClick = onPermissionHealth,
                        )
                        NothingDivider()
                        PermissionRow(
                            label = stringResource(StringsR.string.settings_perm_write_settings),
                            infoText = stringResource(StringsR.string.settings_perm_write_settings_info),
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
                            label = stringResource(StringsR.string.settings_perm_notif_policy),
                            infoText = stringResource(StringsR.string.settings_perm_notif_policy_info),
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
                            label = stringResource(StringsR.string.settings_perm_notif_listener),
                            infoText = stringResource(StringsR.string.settings_perm_notif_listener_info),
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
                            label = stringResource(StringsR.string.settings_perm_usage_access),
                            infoText = stringResource(StringsR.string.settings_perm_usage_access_info),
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
                            label = stringResource(StringsR.string.settings_perm_location),
                            infoText = stringResource(StringsR.string.settings_perm_location_info),
                            granted = capabilities.hasLocationPermission,
                            isRuntime = true,
                            onGrant = { requestRuntime(Manifest.permission.ACCESS_FINE_LOCATION) },
                            onOpenSettings = { openAppPermissionPage(context, Manifest.permission.ACCESS_FINE_LOCATION) },
                        )
                        NothingDivider()
                        PermissionRow(
                            label = stringResource(StringsR.string.settings_perm_calendar),
                            infoText = stringResource(StringsR.string.settings_perm_calendar_info),
                            granted = capabilities.hasReadCalendar,
                            isRuntime = true,
                            onGrant = { requestRuntime(Manifest.permission.READ_CALENDAR) },
                            onOpenSettings = { openAppPermissionPage(context, Manifest.permission.READ_CALENDAR) },
                        )
                        NothingDivider()
                        PermissionRow(
                            label = stringResource(StringsR.string.settings_perm_send_sms),
                            infoText = stringResource(StringsR.string.settings_perm_send_sms_info),
                            granted = capabilities.hasSendSms,
                            isRuntime = true,
                            onGrant = { requestRuntime(Manifest.permission.SEND_SMS) },
                            onOpenSettings = { openAppPermissionPage(context, Manifest.permission.SEND_SMS) },
                        )
                        NothingDivider()
                        PermissionRow(
                            label = stringResource(StringsR.string.settings_perm_receive_sms),
                            infoText = stringResource(StringsR.string.settings_perm_receive_sms_info),
                            granted = capabilities.hasReceiveSms,
                            isRuntime = true,
                            onGrant = { requestRuntime(Manifest.permission.RECEIVE_SMS) },
                            onOpenSettings = { openAppPermissionPage(context, Manifest.permission.RECEIVE_SMS) },
                        )
                        NothingDivider()
                        PermissionRow(
                            label = stringResource(StringsR.string.settings_perm_phone_state),
                            infoText = stringResource(StringsR.string.settings_perm_phone_state_info),
                            granted = capabilities.hasReadPhoneState,
                            isRuntime = true,
                            onGrant = { requestRuntime(Manifest.permission.READ_PHONE_STATE) },
                            onOpenSettings = { openAppPermissionPage(context, Manifest.permission.READ_PHONE_STATE) },
                        )
                        NothingDivider()
                        PermissionRow(
                            label = stringResource(StringsR.string.settings_perm_call_log),
                            infoText = stringResource(StringsR.string.settings_perm_call_log_info),
                            granted = capabilities.hasReadCallLog,
                            isRuntime = true,
                            onGrant = { requestRuntime(Manifest.permission.READ_CALL_LOG) },
                            onOpenSettings = { openAppPermissionPage(context, Manifest.permission.READ_CALL_LOG) },
                        )
                        NothingDivider()
                        PermissionRow(
                            label = stringResource(StringsR.string.settings_perm_microphone),
                            infoText = stringResource(StringsR.string.settings_perm_microphone_info),
                            granted = capabilities.hasRecordAudio,
                            isRuntime = true,
                            onGrant = { requestRuntime(Manifest.permission.RECORD_AUDIO) },
                            onOpenSettings = { openAppPermissionPage(context, Manifest.permission.RECORD_AUDIO) },
                        )
                        NothingDivider()
                        PermissionRow(
                            label = stringResource(StringsR.string.settings_perm_post_notifs),
                            infoText = stringResource(StringsR.string.settings_perm_post_notifs_info),
                            granted = capabilities.hasPostNotifications,
                            isRuntime = true,
                            onGrant = {
                                if (SdkCompat.supportsNotificationPermission()) {
                                    requestRuntime(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    openAppInfo(context)
                                }
                            },
                            onOpenSettings = { openAppPermissionPage(context, Manifest.permission.POST_NOTIFICATIONS) },
                        )
                        NothingDivider()
                        PermissionRow(
                            label = stringResource(StringsR.string.settings_perm_exact_alarm),
                            infoText = stringResource(StringsR.string.settings_perm_exact_alarm_info),
                            granted = capabilities.hasExactAlarm,
                            onOpenSettings = {
                                askSpecial(SpecialAccess.EXACT_ALARM, capabilities.hasExactAlarm) {
                                    if (SdkCompat.supportsExactAlarmApi()) {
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
                            label = stringResource(StringsR.string.settings_perm_bt_connect),
                            infoText = stringResource(StringsR.string.settings_perm_bt_connect_info),
                            granted = capabilities.hasBluetoothConnect,
                            isRuntime = true,
                            onGrant = {
                                if (SdkCompat.supportsBluetoothRuntimePermissions()) {
                                    requestRuntime(Manifest.permission.BLUETOOTH_CONNECT)
                                } else {
                                    openAppInfo(context)
                                }
                            },
                            onOpenSettings = { openAppPermissionPage(context, Manifest.permission.BLUETOOTH_CONNECT) },
                        )
                        NothingDivider()
                        PermissionRow(
                            label = stringResource(StringsR.string.settings_perm_bt_scan),
                            infoText = stringResource(StringsR.string.settings_perm_bt_scan_info),
                            granted = capabilities.hasBluetoothScan,
                            isRuntime = true,
                            onGrant = {
                                if (SdkCompat.supportsBluetoothRuntimePermissions()) {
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
                            text = stringResource(StringsR.string.settings_shizuku_intro),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = NothingFonts.mono(),
                            modifier = Modifier.padding(bottom = NothingSpacing.sm),
                        )
                        val shizukuStatusText =
                            stringResource(
                                when (shizukuStatus) {
                                    ShizukuGatewayStatus.NOT_INSTALLED -> StringsR.string.settings_shizuku_not_installed
                                    ShizukuGatewayStatus.INSTALLED_NOT_RUNNING -> StringsR.string.settings_shizuku_not_running
                                    ShizukuGatewayStatus.RUNNING_NOT_AUTHORIZED -> StringsR.string.settings_shizuku_not_authorized
                                    ShizukuGatewayStatus.AUTHORIZED -> StringsR.string.settings_shizuku_authorized
                                    ShizukuGatewayStatus.UNSUPPORTED -> StringsR.string.settings_shizuku_unsupported
                                },
                            )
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
                            NothingLabel(text = stringResource(StringsR.string.settings_status))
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
                                    text = stringResource(StringsR.string.settings_shizuku_step_install),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = NothingSpacing.sm),
                                )
                                NothingPillButton(
                                    text = stringResource(StringsR.string.settings_shizuku_get_play),
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(AppLinks.marketUri(AppLinks.SHIZUKU_PACKAGE)))
                                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                            )
                                        }.onFailure {
                                            context.startActivity(
                                                Intent(
                                                    Intent.ACTION_VIEW,
                                                    Uri.parse(AppLinks.playStoreUrl(AppLinks.SHIZUKU_PACKAGE)),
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
                                    text = stringResource(StringsR.string.settings_shizuku_download_apk),
                                    onClick = {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(AppLinks.SHIZUKU_RELEASES_URL))
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                        )
                                    },
                                )
                            }
                            ShizukuGatewayStatus.INSTALLED_NOT_RUNNING -> {
                                Text(
                                    text = stringResource(StringsR.string.settings_shizuku_installed_not_running),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = NothingSpacing.sm),
                                )
                                NothingPillButton(
                                    text = stringResource(StringsR.string.settings_shizuku_open),
                                    onClick = { openShizuku(context) },
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = NothingSpacing.sm),
                                )
                            }
                            ShizukuGatewayStatus.RUNNING_NOT_AUTHORIZED -> {
                                Text(
                                    text = stringResource(StringsR.string.settings_shizuku_running_not_auth),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = NothingSpacing.sm),
                                )
                                NothingPillButton(
                                    text = stringResource(StringsR.string.settings_shizuku_authorize),
                                    onClick = { viewModel.requestShizukuPermission() },
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = NothingSpacing.sm),
                                )
                            }
                            ShizukuGatewayStatus.AUTHORIZED -> {
                                Text(
                                    text = stringResource(StringsR.string.settings_shizuku_active),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = NothingSpacing.sm),
                                )
                                NothingGhostButton(
                                    text = stringResource(StringsR.string.settings_shizuku_open),
                                    onClick = { openShizuku(context) },
                                )
                            }
                            ShizukuGatewayStatus.UNSUPPORTED -> {
                                Text(
                                    text = stringResource(StringsR.string.settings_shizuku_too_old),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NothingColors.accent,
                                    modifier = Modifier.padding(vertical = NothingSpacing.sm),
                                )
                            }
                        }
                        permissionResult?.let { result ->
                            val resultText =
                                stringResource(
                                    when (result) {
                                        ShizukuPermissionResult.GRANTED -> StringsR.string.settings_shizuku_granted
                                        ShizukuPermissionResult.DENIED -> StringsR.string.settings_shizuku_denied
                                        ShizukuPermissionResult.RATIONALE_REQUIRED -> StringsR.string.settings_shizuku_rationale
                                        ShizukuPermissionResult.UNAVAILABLE -> StringsR.string.settings_shizuku_unavailable
                                    },
                                )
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
                        NothingSectionHeader(text = stringResource(StringsR.string.settings_device_admin))
                        NothingCard {
                            DeviceAdminSection(context)
                        }
                    }

                    // ── Capabilities ──────────────────────────────────────────
                    NothingSectionHeader(text = stringResource(StringsR.string.settings_capabilities))
                    val yesText = stringResource(StringsR.string.settings_yes)
                    val noText = stringResource(StringsR.string.settings_no)
                    NothingCard {
                        NothingInfoRow(
                            label = stringResource(StringsR.string.settings_flashlight),
                            value = if (capabilities.hasFlashlight) yesText else noText,
                            valueColor =
                                if (capabilities.hasFlashlight) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                        )
                        NothingDivider()
                        NothingInfoRow(
                            label = stringResource(StringsR.string.settings_vibration),
                            value = if (capabilities.hasVibrator) yesText else noText,
                            valueColor =
                                if (capabilities.hasVibrator) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                        )
                        NothingDivider()
                        NothingInfoRow(
                            label = stringResource(StringsR.string.settings_glyph_stripe),
                            value = if (capabilities.hasGlyphLightStripe) yesText else noText,
                            valueColor =
                                if (capabilities.hasGlyphLightStripe) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                        )
                        NothingDivider()
                        NothingInfoRow(
                            label = stringResource(StringsR.string.settings_glyph_matrix),
                            value = if (capabilities.hasGlyphMatrix) yesText else noText,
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
                            NothingEyebrow(stringResource(StringsR.string.settings_more_about))
                            Icon(
                                imageVector = ImageVector.vectorResource(if (showMoreSettings) R.drawable.showcase_up else R.drawable.showcase_chev_down),
                                contentDescription = stringResource(if (showMoreSettings) StringsR.string.builder_collapse else StringsR.string.builder_expand),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }

                    if (showMoreSettings) {
                    // ── Notifications ─────────────────────────────────────────
                    NothingSectionHeader(text = stringResource(StringsR.string.settings_default_notifications))
                    NothingCardLarge {
                        val notificationPrefs = remember { NotificationPreferences(context) }
                        var defaultRules by remember { mutableStateOf(notificationPrefs.getDefaultRules()) }

                        Text(
                            text = stringResource(StringsR.string.settings_default_notifications_note),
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

                    importResult?.let { result ->
                        Spacer(modifier = Modifier.height(NothingSpacing.sm))
                        NothingCardCompact {
                            Text(
                                text = stringResource(StringsR.string.list_imported_skipped, result.imported, result.skipped),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontFamily = NothingFonts.mono(),
                            )
                            result.errors.forEach { error ->
                                NothingMicroTag(error, tone = NothingBadgeTone.RED, modifier = Modifier.padding(top = 4.dp))
                            }
                            NothingGhostButton(
                                text = stringResource(StringsR.string.list_dismiss),
                                onClick = { viewModel.clearImportResult() },
                            )
                        }
                    }

                    // ── Feedback ──────────────────────────────────────────────
                    NothingSectionHeader(text = stringResource(StringsR.string.settings_feedback))
                    NothingCard {
                        NothingListRow(
                            title = stringResource(StringsR.string.settings_send_feedback),
                            subtitle = stringResource(StringsR.string.settings_send_feedback_sub),
                            onClick = { showFeedback = true },
                        )
                    }

                    // ── Misc ──────────────────────────────────────────────────
                    NothingSectionHeader(text = stringResource(StringsR.string.settings_more))
                    NothingCard {
                        NothingListRow(
                            title = stringResource(StringsR.string.settings_setup_guide),
                            onClick = onOnboarding,
                        )
                        val glyphCaps = caps
                        if (glyphCaps?.hasGlyphLightStripe == true || glyphCaps?.hasGlyphMatrix == true) {
                            NothingDivider()
                            NothingListRow(
                                title = stringResource(StringsR.string.settings_glyph_preview),
                                onClick = onGlyphPreview,
                            )
                        }
                        NothingDivider()
                        NothingListRow(
                            title = stringResource(StringsR.string.settings_notification_log),
                            onClick = onNotificationLog,
                        )
                    }

                    // ── Update ────────────────────────────────────────────────
                    if (FeatureFlags.enableInAppUpdates) {
                        NothingSectionHeader(text = stringResource(StringsR.string.settings_update))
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
                    NothingSectionHeader(text = stringResource(StringsR.string.settings_about))
                    NothingCardLarge {
                        NothingInfoRow(label = stringResource(StringsR.string.settings_version), value = versionName)
                        NothingDivider()
                        NothingInfoRow(label = stringResource(StringsR.string.settings_build), value = versionCode)
                        NothingDivider()
                        NothingInfoRow(label = stringResource(StringsR.string.settings_app_id), value = context.packageName)
                        NothingDivider()
                        NothingListRow(
                            title = stringResource(StringsR.string.settings_github_repo),
                            subtitle = stringResource(StringsR.string.settings_github_repo_sub),
                            onClick = {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(AppLinks.GITHUB_REPO_URL)).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    },
                                )
                            },
                            trailing = {
                                Text(
                                    text = stringResource(StringsR.string.action_open).uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NothingColors.accent,
                                    fontFamily = NothingFonts.mono(),
                                )
                            },
                        )
                        NothingDivider()
                        NothingListRow(
                            title = stringResource(StringsR.string.channel_switch_title),
                            subtitle = stringResource(StringsR.string.settings_channel_switch_sub),
                            onClick = { showChannelSwitch = true },
                        )
                        NothingDivider()
                        NothingListRow(
                            title = stringResource(StringsR.string.settings_open_source_license),
                            subtitle = stringResource(StringsR.string.settings_license_gpl_sub),
                            onClick = {
                                context.startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse(AppLinks.GITHUB_LICENSE_URL),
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
        val copy = specialAccessDisclosure(access, context)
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
        val copy = permissionDisclosure(permission, context)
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
            secretNames = viewModel.secretNames(),
            importResult = importResult,
            onSet = viewModel::setVariable,
            onRemove = viewModel::removeVariable,
            onClear = viewModel::clearVariables,
            onExportPlain = {
                pendingExportName = "nothing-modes-export.json"
                pendingExportIsChannel = false
                viewModel.export(null)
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

    if (showLocalApiDialog) {
        LocalApiDialog(
            enabled = localApiEnabled,
            url = LocalApiSettings.localUrl(context),
            token = localApiToken,
            onRotate = {
                localApiToken = LocalApiSettings.rotateToken(context)
                refreshLocalApiServer()
            },
            onDismiss = { showLocalApiDialog = false },
        )
    }

    if (showEncryptExportDialog) {
        PassphraseDialog(
            title = stringResource(StringsR.string.settings_encrypt_backup),
            subtitle = stringResource(StringsR.string.settings_encrypt_backup_sub),
            confirmLabel = stringResource(StringsR.string.settings_encrypt),
            onConfirm = { passphrase ->
                showEncryptExportDialog = false
                pendingExportName = "nothing-modes-backup.nmenc"
                pendingExportIsChannel = false
                viewModel.export(passphrase)
            },
            onDismiss = { showEncryptExportDialog = false },
        )
    }

    if (pendingEncryptedImport != null) {
        PassphraseDialog(
            title = stringResource(StringsR.string.settings_unlock_backup),
            subtitle = stringResource(StringsR.string.settings_unlock_backup_sub),
            confirmLabel = stringResource(StringsR.string.settings_decrypt),
            onConfirm = { passphrase -> viewModel.decryptAndImport(passphrase) },
            onDismiss = { viewModel.dismissPendingEncryptedImport() },
        )
    }

    if (showChannelSwitch) {
        ModalBottomSheet(
            onDismissRequest = { showChannelSwitch = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = NothingShapes.sheet,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 0.dp,
            dragHandle = { NothingDragHandle() },
        ) {
            ChannelSwitchSheet(
                currentChannel = context.distributionFlavor(),
                backupSaved = channelBackupSaved,
                onExportBackup = {
                    channelBackupSaved = false
                    pendingExportName = "nothing-modes-channel-backup.json"
                    pendingExportIsChannel = true
                    viewModel.export(null)
                },
                onOpenAppSettings = {
                    runCatching {
                        context.startActivity(
                            Intent(
                                AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:${context.packageName}"),
                            ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) },
                        )
                    }
                },
                onOpenChannel = { channel ->
                    val url =
                        when (channel) {
                            "play" -> AppLinks.playStoreUrl(context.packageName)
                            "fdroid" -> "${AppLinks.COMMUNITY_BASE}/fdroid/"
                            else -> "${AppLinks.GITHUB_REPO_URL}/releases/latest"
                        }
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            },
                        )
                    }
                },
                onImportBackup = {
                    showChannelSwitch = false
                    importLauncher.launch(arrayOf("*/*"))
                },
                onDismiss = { showChannelSwitch = false },
            )
        }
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
                NothingLabel(text = stringResource(StringsR.string.app_name))
            }
            Text(
                text = currentVersion.ifBlank { stringResource(StringsR.string.state_unknown) },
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
                            text = stringResource(StringsR.string.settings_up_to_date),
                            style = MaterialTheme.typography.bodyMedium,
                            color = NothingColors.accent,
                            fontFamily = NothingFonts.mono(),
                        )
                    }
                    NothingPillButton(
                        text = stringResource(if (updateStatus == UpdateStatus.UP_TO_DATE) StringsR.string.settings_check_again else StringsR.string.settings_check_updates),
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
                        text = stringResource(StringsR.string.settings_checking_github),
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
                                text = stringResource(StringsR.string.settings_update_available),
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
                            text = stringResource(StringsR.string.action_download),
                            onClick = { onDownload(info) },
                            modifier = Modifier.weight(1f),
                        )
                        NothingGhostButton(
                            text = stringResource(StringsR.string.list_dismiss),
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
                            text = stringResource(StringsR.string.settings_downloading, updateInfo?.displayVersion.orEmpty()),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontFamily = NothingFonts.mono(),
                        )
                        Text(
                            text = stringResource(StringsR.string.cfg_n_percent, (downloadProgress * 100).toInt()),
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
                        text = stringResource(StringsR.string.settings_ready_to_install),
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
                        text = stringResource(StringsR.string.settings_install_update),
                        onClick = onInstall,
                        modifier = Modifier.weight(1f),
                    )
                    NothingGhostButton(
                        text = stringResource(StringsR.string.list_dismiss),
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
                        text = stringResource(StringsR.string.settings_install_perm_req),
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
                        text = stringResource(StringsR.string.action_open_settings),
                        onClick = onGrantPermission,
                        modifier = Modifier.weight(1f),
                    )
                    NothingGhostButton(
                        text = stringResource(StringsR.string.list_dismiss),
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
            .getLaunchIntentForPackage(AppLinks.SHIZUKU_PACKAGE)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (intent != null) {
        context.startActivity(intent)
    } else {
        // Manager missing or hidden: send the user to its store listing instead.
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(AppLinks.marketUri(AppLinks.SHIZUKU_PACKAGE)))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }
}

@Composable
private fun GuideSpotlightCard(onOpen: () -> Unit) {
    NothingCardCompact(
        modifier = Modifier.clip(NothingShapes.cardCompact).clickable(onClick = onOpen),
        dotGrid = true,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            NothingIconCircle(size = 40f, accent = true) {
                Icon(
                    imageVector = ImageVector.vectorResource(R.drawable.showcase_help),
                    contentDescription = null,
                    tint = NothingColors.accent,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                NothingEyebrow(
                    text = stringResource(StringsR.string.guide_title),
                    showRedDot = true,
                    color = NothingColors.accent,
                )
                Text(
                    text = stringResource(StringsR.string.settings_how_to_use),
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(StringsR.string.settings_how_to_use_sub),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 16.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            NothingCompactPillButton(
                text = stringResource(StringsR.string.action_open),
                onClick = onOpen,
                active = true,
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
            NothingLabel(text = stringResource(StringsR.string.settings_restricted_title))
        }
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        Text(
            text = stringResource(StringsR.string.settings_restricted_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(NothingSpacing.sm))
        Column(
            verticalArrangement = Arrangement.spacedBy(NothingSpacing.xs),
        ) {
            listOf(
                stringResource(StringsR.string.settings_restricted_step_1),
                stringResource(StringsR.string.settings_restricted_step_2),
                stringResource(StringsR.string.settings_restricted_step_3),
                stringResource(StringsR.string.settings_restricted_step_4),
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
            text = stringResource(StringsR.string.settings_restricted_step_1),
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
                    text = stringResource(if (granted) StringsR.string.settings_perm_granted else StringsR.string.settings_perm_not_granted),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (granted) MaterialTheme.colorScheme.onSurfaceVariant else NothingColors.accent,
                    fontFamily = NothingFonts.mono(),
                )
                Text(
                    text =
                        stringResource(
                            if (granted) {
                                StringsR.string.settings_perm_manage
                            } else if (isRuntime) {
                                StringsR.string.settings_perm_grant
                            } else {
                                StringsR.string.settings_perm_fix
                            },
                        ),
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
    val style by manager.style.collectAsState()
    val palette by manager.materialPalette.collectAsState()
    val isDark = LocalNothingDark.current
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    val context = LocalContext.current
    val materialScheme =
        remember(palette, isDark, context) {
            MaterialPalettes.scheme(context, palette, isDark)
        }
    val lightMaterialScheme =
        remember(palette, style, context) {
            if (style == ThemeStyle.MATERIAL) MaterialPalettes.scheme(context, palette, false) else null
        }

    NothingEyebrow(stringResource(StringsR.string.settings_theme_style))
    Spacer(Modifier.height(10.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ThemeStyle.entries.forEach { entry ->
            val material = entry == ThemeStyle.MATERIAL
            val selected = style == entry
            val previewBg =
                if (material) materialScheme.background else if (isDark) Color.Black else Color(0xFFF3F3EF)
            val previewInk =
                if (material) materialScheme.onSurface else if (isDark) Color.White else Color(0xFF1D1B20)
            val previewSurface =
                if (material) materialScheme.surface else if (isDark) Color(0xFF111114) else Color.White
            val previewAccent = if (material) materialScheme.primary else Color(0xFFD71921)
            val previewShape = if (material) RoundedCornerShape(16.dp) else NothingShapes.railCard
            val selectedBorder =
                when {
                    selected && material -> materialScheme.primary
                    selected -> MaterialTheme.colorScheme.onSurface
                    else -> Color.Transparent
                }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(previewShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(1.5.dp, selectedBorder, previewShape)
                    .clickable { manager.setStyle(entry) }
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(RoundedCornerShape(if (material) 12.dp else 10.dp))
                        .background(previewBg)
                        .padding(8.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .size(14.dp)
                                .clip(if (material) CircleShape else NothingShapes.technical)
                                .background(previewAccent),
                        )
                        Box(
                            Modifier
                                .width(18.dp)
                                .height(4.dp)
                                .clip(NothingShapes.pill)
                                .background(previewInk.copy(alpha = 0.55f)),
                        )
                    }
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(RoundedCornerShape(if (material) 8.dp else 6.dp))
                            .background(previewSurface),
                    )
                }
                Text(
                    text = stringResource(if (material) StringsR.string.theme_style_material else StringsR.string.theme_style_nothing),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    Text(
        text =
            stringResource(
                if (style == ThemeStyle.MATERIAL) StringsR.string.theme_style_material_desc else StringsR.string.theme_style_nothing_desc,
            ),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    if (style == ThemeStyle.MATERIAL) {
        Spacer(Modifier.height(14.dp))
        NothingEyebrow(stringResource(StringsR.string.settings_material_palette))
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(StringsR.string.settings_material_palette_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        val wallpaperAvailable = MaterialPalettes.wallpaperAvailable()
        val palettes = MaterialPalette.entries.filter { it != MaterialPalette.WALLPAPER || wallpaperAvailable }
        palettes.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { entry ->
                    MaterialPaletteCard(
                        palette = entry,
                        selected = palette == entry,
                        isDark = isDark,
                        modifier = Modifier.weight(1f),
                        onClick = { manager.setMaterialPalette(entry) },
                    )
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
        }
    }
    Spacer(Modifier.height(14.dp))

    NothingEyebrow(stringResource(StringsR.string.settings_appearance))
    Spacer(Modifier.height(12.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(ThemeManager.ThemeMode.DARK, ThemeManager.ThemeMode.LIGHT).forEach { entry ->
            val dark = entry == ThemeManager.ThemeMode.DARK
            val selected =
                if (mode == ThemeManager.ThemeMode.SYSTEM) dark == isDark
                else entry == mode
            val material = style == ThemeStyle.MATERIAL
            val lightScheme = lightMaterialScheme ?: materialScheme
            val previewBg =
                if (material) {
                    if (dark) materialScheme.background else lightScheme.background
                } else {
                    if (dark) Color.Black else Color(0xFFF3F3EF)
                }
            val previewInk =
                if (material) {
                    if (dark) materialScheme.onSurface else lightScheme.onSurface
                } else {
                    if (dark) Color.White else Color(0xFF111114)
                }
            val previewSurface =
                if (material) {
                    if (dark) materialScheme.surface else lightScheme.surface
                } else {
                    if (dark) Color(0xFF111114) else Color.White
                }
            val cardShape = if (material) RoundedCornerShape(16.dp) else NothingShapes.railCard
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(cardShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(1.5.dp, if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent, cardShape)
                    .clickable { manager.setMode(entry) }
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(
                    Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(if (material) 12.dp else 10.dp)).background(previewBg).padding(8.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Box(Modifier.fillMaxWidth(0.45f).height(6.dp).clip(NothingShapes.pill).background(previewInk))
                    Box(Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(6.dp)).background(previewSurface))
                }
                Text(stringResource(if (dark) StringsR.string.settings_oled_dark else StringsR.string.settings_warm_paper), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            }
        }
    }
    Row(
        Modifier.fillMaxWidth().padding(top = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(StringsR.string.settings_follow_system), style = MaterialTheme.typography.bodySmall)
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

@Composable
private fun MaterialPaletteCard(
    palette: MaterialPalette,
    selected: Boolean,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val scheme = remember(palette, isDark, context) {
        MaterialPalettes.scheme(context, palette, isDark)
    }
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                shape = shape,
            )
            .clickable { onClick() }
            .padding(9.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(scheme.background)
                .padding(horizontal = 8.dp, vertical = 6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(13.dp).clip(CircleShape).background(scheme.primary))
                    Box(Modifier.size(9.dp).clip(CircleShape).background(scheme.tertiary))
                    Box(Modifier.size(9.dp).clip(CircleShape).background(scheme.secondary))
                }
                Box(Modifier.width(26.dp).height(10.dp).clip(RoundedCornerShape(5.dp)).background(scheme.surface))
            }
        }
        Text(
            text = stringResource(paletteLabelRes(palette)),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun paletteLabelRes(palette: MaterialPalette): Int =
    when (palette) {
        MaterialPalette.WALLPAPER -> StringsR.string.material_palette_wallpaper
        MaterialPalette.CRIMSON -> StringsR.string.material_palette_crimson
        MaterialPalette.OCEAN -> StringsR.string.material_palette_ocean
        MaterialPalette.FOREST -> StringsR.string.material_palette_forest
        MaterialPalette.AMBER -> StringsR.string.material_palette_amber
        MaterialPalette.VIOLET -> StringsR.string.material_palette_violet
        MaterialPalette.ROSE -> StringsR.string.material_palette_rose
        MaterialPalette.GRAPHITE -> StringsR.string.material_palette_graphite
    }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DevicePassportCard(capabilities: DeviceCapabilities) {
    val context = LocalContext.current
    val ink = MaterialTheme.colorScheme.onSurface
    val accentColor = NothingColors.accent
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
                    drawCircle(accentColor, 1.3.dp.toPx(), Offset(28.dp.toPx(), 44.dp.toPx()))
                } else {
                    drawCircle(ink, 1.7.dp.toPx(), Offset(19.dp.toPx(), 8.dp.toPx()))
                    drawRoundRect(
                        ink.copy(alpha = 0.45f), Offset(13.dp.toPx(), 49.dp.toPx()), Size(12.dp.toPx(), 2.dp.toPx()),
                        CornerRadius(1.dp.toPx()), style = Stroke(1.1.dp.toPx()),
                    )
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                val titleText = capabilities.deviceName.ifEmpty { capabilities.deviceModel.ifEmpty { stringResource(StringsR.string.settings_android_device) } }
                val modelPart =
                    if (capabilities.deviceModel.isNotEmpty() && capabilities.deviceModel != titleText) {
                        capabilities.deviceModel
                    } else {
                        android.os.Build.MANUFACTURER.replaceFirstChar { it.uppercase() }.takeIf { it.isNotBlank() }
                    }
                val subtitleText =
                    listOfNotNull(
                        modelPart,
                        androidVersionName(context, capabilities.androidVersion),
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
                    if (capabilities.isNothingDevice) NothingMicroTag(stringResource(StringsR.string.settings_nothing_device))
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
                        NothingMicroTag(
                            stringResource(StringsR.string.settings_matrix_size, capabilities.glyphMatrixSize, capabilities.glyphMatrixSize),
                            tone = NothingBadgeTone.GREEN,
                        )
                    }
                    if (capabilities.hasGlyphLightStripe) NothingMicroTag(stringResource(StringsR.string.settings_light_stripe), tone = NothingBadgeTone.GREEN)
                    NothingMicroTag(stringResource(StringsR.string.settings_fgs), tone = NothingBadgeTone.GREEN)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VariablesInspectorSheet(
    variables: Map<String, String>,
    secretNames: Set<String>,
    importResult: ImportResult?,
    onSet: (String, String, Boolean) -> Unit,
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
    var secret by remember { mutableStateOf(false) }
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
                    text = stringResource(StringsR.string.settings_variables_backup),
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                NothingCircleIconButton(ImageVector.vectorResource(R.drawable.showcase_close), stringResource(StringsR.string.action_close), onDismiss, subtle = true, sizeDp = 30f)
            }
            Text(
                text = stringResource(StringsR.string.settings_var_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (variables.isEmpty()) {
                Text(stringResource(StringsR.string.settings_no_vars), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Column {
                    variables.entries.sortedBy { it.key }.forEachIndexed { index, (key, stored) ->
                        if (index > 0) NothingDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                name = key
                                value = stored
                                secret = key in secretNames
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
                                if (key in secretNames) stringResource(StringsR.string.settings_var_secret_mask) else stored,
                                Modifier.weight(1f),
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = NothingFonts.mono(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            NothingCircleIconButton(
                                ImageVector.vectorResource(R.drawable.showcase_trash),
                                stringResource(StringsR.string.settings_delete_var, key),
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
                    NothingInput(name, { name = it }, stringResource(StringsR.string.settings_var_name), Modifier.weight(1f), placeholder = "mode_flag")
                    NothingInput(
                        value = value,
                        onValueChange = { value = it },
                        label = stringResource(StringsR.string.settings_var_value),
                        modifier = Modifier.weight(1f),
                        placeholder = "on",
                        visualTransformation =
                            if (secret) {
                                PasswordVisualTransformation()
                            } else {
                                androidx.compose.ui.text.input.VisualTransformation.None
                            },
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(StringsR.string.settings_var_secret),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    NothingToggle(checked = secret, onCheckedChange = { secret = it })
                }
                Text(
                    stringResource(StringsR.string.settings_var_secret_info),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                NothingPillButton(
                    text = stringResource(StringsR.string.settings_save_var),
                    enabled = name.isNotBlank(),
                    onClick = {
                        onSet(name.trim(), value, secret)
                        editing = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                NothingCompactPillButton(stringResource(StringsR.string.settings_add_var), {
                    name = ""
                    value = ""
                    secret = false
                    editing = true
                }, active = true)
            }
            if (variables.isNotEmpty()) {
                NothingDestructiveButton(stringResource(StringsR.string.settings_clear_vars), onClear, Modifier.fillMaxWidth())
            }
            NothingDivider()
            NothingEyebrow(stringResource(StringsR.string.settings_backup_restore))
            Text(
                text = stringResource(StringsR.string.settings_backup_restore_sub),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                NothingSecondaryButton(stringResource(StringsR.string.settings_export_json), onExportPlain, modifier = Modifier.weight(1f))
                NothingSecondaryButton(stringResource(StringsR.string.settings_encrypted), onExportEncrypted, modifier = Modifier.weight(1f))
            }
            NothingSecondaryButton(stringResource(StringsR.string.settings_import_backup), onImportBackup, modifier = Modifier.fillMaxWidth())
            importResult?.let { result ->
                Text(
                    text = stringResource(StringsR.string.list_imported_skipped, result.imported, result.skipped),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontFamily = NothingFonts.mono(),
                )
                result.errors.forEach { error ->
                    NothingMicroTag(error, tone = NothingBadgeTone.RED)
                }
                NothingGhostButton(stringResource(StringsR.string.list_dismiss), onDismissImportResult)
            }
        }
    }
}

@Composable
private fun LocalApiDialog(
    enabled: Boolean,
    url: String,
    token: String,
    onRotate: () -> Unit,
    onDismiss: () -> Unit,
) {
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
                Text(
                    text = stringResource(StringsR.string.settings_local_api),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontFamily = SpaceGrotesk,
                )
                Spacer(modifier = Modifier.height(NothingSpacing.xs))
                Text(
                    text = stringResource(if (enabled) StringsR.string.settings_local_api_dialog_body else StringsR.string.settings_local_api_off),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (enabled) {
                    Spacer(modifier = Modifier.height(NothingSpacing.md))
                    Text(
                        text = stringResource(StringsR.string.settings_local_api_url),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    SelectionContainer {
                        Text(
                            text = url,
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = NothingFonts.mono(),
                            color = NothingColors.accent,
                        )
                    }
                    Spacer(modifier = Modifier.height(NothingSpacing.sm))
                    Text(
                        text = stringResource(StringsR.string.settings_local_api_key),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    SelectionContainer {
                        Text(
                            text = token,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = NothingFonts.mono(),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(NothingSpacing.lg))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                ) {
                    if (enabled) {
                        NothingGhostButton(
                            text = stringResource(StringsR.string.settings_local_api_rotate),
                            onClick = onRotate,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    NothingPillButton(
                        text = stringResource(StringsR.string.action_close),
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                    )
                }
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
                    label = stringResource(StringsR.string.settings_passphrase),
                    visualTransformation = PasswordVisualTransformation(),
                )
                Spacer(modifier = Modifier.height(NothingSpacing.lg))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                ) {
                    NothingGhostButton(
                        text = stringResource(StringsR.string.action_cancel),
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
    val comp = remember(context) { CapabilityDetector.deviceAdminComponent(context) }
    var isActive by remember { mutableStateOf(dm.isAdminActive(comp)) }

    NothingListRow(
        title = stringResource(StringsR.string.settings_device_admin),
        subtitle = stringResource(StringsR.string.settings_device_admin_sub),
        onClick = {},
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NothingStatusDot(
                    color = if (isActive) MaterialTheme.colorScheme.primary else NothingColors.accent,
                    size = 6f,
                )
                Spacer(modifier = Modifier.padding(end = 6.dp))
                Text(
                    text = stringResource(if (isActive) StringsR.string.settings_active else StringsR.string.settings_not_active),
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
            text = stringResource(StringsR.string.settings_revoke),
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
            text = stringResource(StringsR.string.settings_activate),
            onClick = {
                val intent =
                    Intent(android.app.admin.DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                        putExtra(android.app.admin.DevicePolicyManager.EXTRA_DEVICE_ADMIN, comp)
                        putExtra(
                            android.app.admin.DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                            context.getString(StringsR.string.settings_device_admin_explanation),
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
                    text = stringResource(StringsR.string.settings_play_build),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(StringsR.string.settings_play_build_sub),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = stringResource(StringsR.string.settings_dismiss_upper),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontFamily = NothingFonts.mono(),
                modifier = Modifier.clickable(onClick = onDismiss).padding(NothingSpacing.sm),
            )
        }
    }
}

/** SDK int → "Android 16 (API 36)" style label for the About card. */
private fun androidVersionName(
    context: android.content.Context,
    sdk: Int,
): String {
    val version = android.os.Build.VERSION.RELEASE?.takeIf { it.isNotBlank() }
    return if (version != null) {
        context.getString(StringsR.string.settings_android_version_api, version, sdk)
    } else {
        context.getString(StringsR.string.settings_android_api_only, sdk)
    }
}
