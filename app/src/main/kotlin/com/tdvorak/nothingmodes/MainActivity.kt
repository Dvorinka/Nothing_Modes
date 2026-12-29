package com.tdvorak.nothingmodes
import com.tdvorak.nothingmodes.strings.AppLinks
import com.tdvorak.nothingmodes.strings.ImportLink
import com.tdvorak.nothingmodes.strings.ImportLinks

import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import android.content.Context
import android.content.Intent
import com.tdvorak.nothingmodes.strings.AppLocales
import com.tdvorak.nothingmodes.strings.R as StringsR
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.rememberNavController
import com.tdvorak.nothingmodes.automation.lifecycle.PersistentMonitorService
import com.tdvorak.nothingmodes.automation.lifecycle.startForegroundServiceSafely
import com.tdvorak.nothingmodes.automation.scheduler.ExactAlarmSync
import com.tdvorak.nothingmodes.automation.widget.WidgetRefreshHelper
import com.tdvorak.nothingmodes.data.community.CommunityApi
import com.tdvorak.nothingmodes.data.crash.CrashReporting
import com.tdvorak.nothingmodes.engine.runtime.AutomationStore
import com.tdvorak.nothingmodes.engine.runtime.ImportExportService
import com.tdvorak.nothingmodes.engine.runtime.ImportPreview
import com.tdvorak.nothingmodes.nav.NothingModesNavHost
import com.tdvorak.nothingmodes.nav.Routes
import com.tdvorak.nothingmodes.nothing.CustomGlyphStore
import com.tdvorak.nothingmodes.nothing.GlyphMuseumApi
import com.tdvorak.nothingmodes.ui.screens.AutomationListViewModel
import com.tdvorak.nothingmodes.ui.theme.NothingModesThemeDynamic
import com.tdvorak.nothingmodes.ui.util.setupEdgeToEdge
import com.tdvorak.nothingmodes.update.PlatformInAppUpdate
import com.tdvorak.nothingmodes.update.UpdateStatus
import com.tdvorak.nothingmodes.update.UpdateViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val updateViewModel: UpdateViewModel by viewModels()

    // Flavor-specific: Play builds show Google's update sheet, GitHub builds no-op.
    // Lazy: the Play impl calls getApplicationContext() on construction, which is
    // null until the activity is attached. First access is check() in onCreate,
    // still early enough for registerForActivityResult (pre-STARTED).
    private val platformInAppUpdate by lazy { PlatformInAppUpdate(this) }

    @Inject
    lateinit var automationStore: AutomationStore

    private var pendingQrImport by mutableStateOf<Pair<String, ImportPreview>?>(null)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocales.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        importDesignIntent(intent)
        platformInAppUpdate.check()
        setupEdgeToEdge()
        setContent {
            NothingModesThemeDynamic {
                val navController = rememberNavController()
                val openAutomationId =
                    remember(intent) {
                        intent?.getStringExtra(
                            com.tdvorak.nothingmodes.automation.notification.ModeNotificationHelper.EXTRA_AUTOMATION_ID,
                        )
                    }

                NothingModesNavHost(navController = navController)

                LaunchedEffect(openAutomationId) {
                    openAutomationId?.let { id ->
                        navController.navigate("automation/$id") {
                            popUpTo(Routes.AUTOMATION_LIST) { saveState = true }
                            restoreState = true
                            launchSingleTop = true
                        }
                    }
                }

                val updateInfo by updateViewModel.updateInfo.collectAsState()
                val updateStatus by updateViewModel.updateStatus.collectAsState()
                var updateDismissed by remember { mutableStateOf(false) }

                LaunchedEffect(Unit) {
                    updateViewModel.checkForUpdate()
                }

                if (updateInfo != null && !updateDismissed && updateStatus == UpdateStatus.AVAILABLE) {
                    val canInstall = updateViewModel.hasInstallPermission()
                    AlertDialog(
                        onDismissRequest = { updateDismissed = true },
                        title = { Text(stringResource(StringsR.string.update_available_title)) },
                        text = {
                            Text(
                                stringResource(StringsR.string.update_body_version, updateInfo?.displayVersion.orEmpty()) + "\n\n" +
                                    (updateInfo?.releaseNotes?.takeIf { it.isNotBlank() }?.let { "$it\n\n" } ?: "") +
                                    stringResource(
                                        if (canInstall) StringsR.string.update_kept_note else StringsR.string.settings_install_perm_req,
                                    ),
                            )
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    updateDismissed = true
                                    if (canInstall) {
                                        updateInfo?.let { updateViewModel.startDownload(it) }
                                    } else {
                                        updateViewModel.openInstallPermissionSettings()
                                    }
                                },
                            ) {
                                Text(stringResource(if (canInstall) StringsR.string.action_download else StringsR.string.action_open_settings))
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { updateDismissed = true }) {
                                Text(stringResource(StringsR.string.action_later))
                            }
                        },
                    )
                }

                // Post-crash prompt for users without auto-reporting: the queued
                // report only uploads on an explicit "Send report" tap.
                var crashPrompt by remember {
                    mutableStateOf(!CrashReporting.enabled.value && CrashReporting.pendingCount() > 0)
                }
                val crashSummary = remember(crashPrompt) { CrashReporting.pendingSummary() }
                if (crashPrompt) {
                    AlertDialog(
                        onDismissRequest = { crashPrompt = false },
                        title = { Text(stringResource(StringsR.string.crash_title)) },
                        text = {
                            Text(
                                stringResource(StringsR.string.crash_body) +
                                    (crashSummary?.let { "\n\n$it" } ?: "") +
                                    "\n\n" + stringResource(StringsR.string.crash_report_question),
                            )
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    crashPrompt = false
                                    CrashReporting.submitPending()
                                },
                            ) {
                                Text(stringResource(StringsR.string.crash_send_report))
                            }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = {
                                    crashPrompt = false
                                    CrashReporting.discardPending()
                                },
                            ) {
                                Text(stringResource(StringsR.string.crash_dont_send))
                            }
                        },
                    )
                }

                pendingQrImport?.let { (json, preview) ->
                    AlertDialog(
                        onDismissRequest = { pendingQrImport = null },
                        title = { Text(stringResource(StringsR.string.qr_import_title)) },
                        text = {
                            val names = preview.automations.joinToString(", ") { it.name }.take(160)
                            Text(
                                stringResource(StringsR.string.qr_import_body, preview.automations.size, names) +
                                    if (preview.requiresSetup) "\n\n" + stringResource(StringsR.string.qr_import_needs_setup) else "",
                            )
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    pendingQrImport = null
                                    lifecycleScope.launch {
                                        val version =
                                            runCatching {
                                                packageManager.getPackageInfo(packageName, 0).versionName
                                            }.getOrNull().orEmpty()
                                        val result = withContext(Dispatchers.IO) {
                                            ImportExportService(automationStore, version).import(json)
                                        }
                                        if (result.imported > 0) refreshAfterImport()
                                        val message =
                                            if (result.imported > 0) {
                                                resources.getQuantityString(StringsR.plurals.import_modes_count, result.imported, result.imported)
                                            } else {
                                                getString(StringsR.string.import_failed_reason, result.errors.firstOrNull() ?: getString(StringsR.string.import_unknown))
                                            }
                                        Toast.makeText(this@MainActivity, message, Toast.LENGTH_LONG).show()
                                    }
                                },
                            ) {
                                Text(stringResource(StringsR.string.qr_import_confirm))
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { pendingQrImport = null }) {
                                Text(stringResource(StringsR.string.action_cancel))
                            }
                        },
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        platformInAppUpdate.onResume()
        // Catches the grant given via the "Alarms & reminders" deep-link while
        // this process stayed alive — onCreate never re-runs on return.
        ExactAlarmSync.onAppAlive(this)
        // Application.onCreate is not a foreground-service-start exemption,
        // even when the process is about to show this activity. onResume is.
        startForegroundServiceSafely(Intent(this, PersistentMonitorService::class.java))
        // The UI reached the foreground; clear the startup-crash watchdog flag.
        CrashReporting.markLaunchComplete()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        importDesignIntent(intent)
    }

    /**
     * Handles:
     * - Glyph design JSON shared to or opened with this app (application/json).
     * - Glyph Museum post links (app.glyphmuseum.com/post/<id>) viewed or shared as text.
     * - One-tap community imports from the website (nothingmodes://import?type=...&id=...).
     */
    private fun importDesignIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND) {
            handleSend(intent)
            return
        }

        val uri: Uri? = if (intent?.action == Intent.ACTION_VIEW) intent.data else null
        uri ?: return

        ImportLinks.parseLink(uri.toString())?.let { link ->
            handleImportLink(link)
            return
        }

        GlyphMuseumApi.postIdFrom(uri)?.let { postId ->
            importMuseumPost(postId)
            return
        }

        runCatching {
            contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull()?.let { json ->
            val store = CustomGlyphStore(this)
            val name = store.import(json, uri.lastPathSegment?.substringBeforeLast('.'))
            Toast
                .makeText(
                    this,
                    if (name != null) getString(StringsR.string.import_glyph_named, name) else getString(StringsR.string.import_glyph_not_file),
                    Toast.LENGTH_LONG,
                ).show()
        }
    }

    /** ACTION_SEND: a design file via EXTRA_STREAM, or a shared link via EXTRA_TEXT. */
    private fun handleSend(intent: Intent) {
        @Suppress("DEPRECATION")
        val stream: Uri? = intent.getParcelableExtra(Intent.EXTRA_STREAM)
        if (stream != null) {
            runCatching {
                contentResolver.openInputStream(stream)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { json ->
                val store = CustomGlyphStore(this)
                val name = store.import(json, stream.lastPathSegment?.substringBeforeLast('.'))
                Toast
                    .makeText(
                        this,
                        if (name != null) getString(StringsR.string.import_glyph_named, name) else getString(StringsR.string.import_glyph_not_file),
                        Toast.LENGTH_LONG,
                    ).show()
            }
            return
        }

        val text = intent.getStringExtra(Intent.EXTRA_TEXT) ?: return

        // Shared HTTPS App Links, nothingmodes:// links and QR bundles behave like tapping a link.
        ImportLinks.findInText(text)?.let { link ->
            handleImportLink(link)
            return
        }

        GlyphMuseumApi.postIdFromText(text)?.let { postId ->
            importMuseumPost(postId)
            return
        }

        Toast.makeText(this, getString(StringsR.string.share_nothing_to_import), Toast.LENGTH_SHORT).show()
    }

    private fun importMuseumPost(postId: Long) {
        lifecycleScope.launch {
            val name = GlyphMuseumApi.importPost(this@MainActivity, postId)
            Toast
                .makeText(
                    this@MainActivity,
                    if (name != null) {
                        getString(StringsR.string.import_glyph_named, name)
                    } else {
                        getString(StringsR.string.import_glyph_museum_failed)
                    },
                    Toast.LENGTH_LONG,
                ).show()
        }
    }

    private fun handleImportLink(link: ImportLink) {
        when (link) {
            is ImportLink.Community -> importCommunityItem(link.type, link.id)
            is ImportLink.Bundle ->
                lifecycleScope.launch {
                    val version =
                        runCatching {
                            packageManager.getPackageInfo(packageName, 0).versionName
                        }.getOrNull().orEmpty()
                    val preview =
                        withContext(Dispatchers.IO) {
                            ImportExportService(automationStore, version).preview(link.json)
                        }
                    if (!preview.isSupported || preview.automations.isEmpty()) {
                        Toast.makeText(this@MainActivity, getString(StringsR.string.qr_invalid), Toast.LENGTH_LONG).show()
                    } else {
                        pendingQrImport = link.json to preview
                    }
                }
        }
    }

    private fun refreshAfterImport() {
        WidgetRefreshHelper.refresh(this)
        AutomationListViewModel.notifyDataChanged()
    }

    private fun importCommunityItem(
        type: String,
        id: String,
    ) {
        lifecycleScope.launch {
            val result =
                runCatching {
                    val payload = CommunityApi.fetchItem(id)
                    when (type) {
                        "glyph" -> {
                            val store = CustomGlyphStore(this@MainActivity)
                            val name = store.import(payload.toString(), id)
                            if (name != null) getString(StringsR.string.import_glyph_named, name) else getString(StringsR.string.import_glyph_invalid)
                        }
                        else -> {
                            val version =
                                runCatching {
                                    packageManager.getPackageInfo(packageName, 0).versionName
                                }.getOrNull().orEmpty()
                            val service = ImportExportService(automationStore, version)
                            val importResult = service.import(payload.toString(), overwrite = true)
                            if (importResult.imported > 0) {
                                refreshAfterImport()
                                resources.getQuantityString(StringsR.plurals.import_modes_count, importResult.imported, importResult.imported)
                            } else {
                                getString(StringsR.string.import_failed_reason, importResult.errors.firstOrNull() ?: getString(StringsR.string.import_unknown))
                            }
                        }
                    }
                }.getOrNull() ?: getString(StringsR.string.import_fetch_failed)

            Toast.makeText(this@MainActivity, result, Toast.LENGTH_LONG).show()
        }
    }
}
