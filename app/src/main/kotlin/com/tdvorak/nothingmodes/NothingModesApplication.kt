package com.tdvorak.nothingmodes

import android.app.Application
import android.content.Context
import com.tdvorak.nothingmodes.capabilities.controllers.UltraDimController
import com.tdvorak.nothingmodes.strings.AppLocales
import com.tdvorak.nothingmodes.data.crash.CrashReporting
import com.tdvorak.nothingmodes.data.dao.DraftDao
import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.runtime.AutomationStore
import com.tdvorak.nothingmodes.wallpaper.WallpaperOrphanSweep
import com.tdvorak.nothingmodes.engine.runtime.FeatureFlags
import com.tdvorak.nothingmodes.quicksettings.UltraDimNotifier
import com.tdvorak.nothingmodes.quicksettings.UltraDimPauseScheduler
import com.tdvorak.nothingmodes.ui.theme.ThemeManager
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class NothingModesApplication : Application() {
    @Inject lateinit var store: AutomationStore

    @Inject lateinit var draftDao: DraftDao

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocales.wrapContext(newBase))
        // Install the local crash queue before Hilt injection / onCreate can
        // fail, so even a broken startup leaves a report and recovery flag.
        runCatching { CrashReporting.installEarly(this) }
    }

    override fun onCreate() {
        try {
            super.onCreate()
        } catch (error: Throwable) {
            runCatching { CrashReporting.recordBootFailure(this, error) }
            return
        }
        try {
            ThemeManager.init(this)
            FeatureFlags.distribution = BuildConfig.DISTRIBUTION
            FeatureFlags.enableInAppUpdates = BuildConfig.ENABLE_IN_APP_UPDATES
            FeatureFlags.enableLockScreen = BuildConfig.ENABLE_LOCK_SCREEN
            CrashReporting.init(this)
            // Live ultra-dim control: persistent notification tracks every
            // intensity change; also clears a stale notification left by a dead
            // process whose overlay died with it.
            UltraDimController.onPauseDeadlineChanged = { deadline ->
                UltraDimPauseScheduler.sync(this, deadline)
            }
            UltraDimController.onChanged = { UltraDimNotifier.sync(this) }
            UltraDimController.onForegroundChangeCallback = {
                if (UltraDimController.isActive) UltraDimNotifier.sync(this)
            }
            // Restore a dimmer that outlived its process, including an active
            // pause deadline. The window itself never survives process death.
            UltraDimController.restorePersistedState(this)
            UltraDimNotifier.sync(this)
            // Re-sync on every active-mode edge: a mode that engages the dimmer
            // posts the quiet "Turn on" entry, and the mode that just ended must
            // drop it again.
            appScope.launch {
                com.tdvorak.nothingmodes.engine.runtime.ActiveModeState.activeNames.collect {
                    UltraDimNotifier.sync(this@NothingModesApplication)
                }
            }
            // Seed automations removed — user starts with a clean slate.
            // Reap cropped wallpapers orphaned by deleted automations, replaced
            // crops, or edits abandoned before the first save.
            appScope.launch {
                runCatching {
                    val automations = store.all()
                    val uris = automations.flatMap { it.wallpaperUris() }
                    val drafts = draftDao.all().map { it.draftJson }
                    WallpaperOrphanSweep.sweep(filesDir, WallpaperOrphanSweep.referencedNames(uris, drafts))
                }
            }
        } catch (error: Throwable) {
            // Keep the process alive with just enough framework for the
            // Hilt-free recovery screen to offer sending the report.
            runCatching { CrashReporting.recordBootFailure(this, error) }
        }
    }
}

internal fun Automation.wallpaperUris(): List<String> =
    (actions + endActions).flatMap { it.wallpaperUris() }

private fun Action.wallpaperUris(): List<String> =
    when (this) {
        is Action.SetWallpaper ->
            listOfNotNull(uri.takeIf { it.isNotBlank() }, fallbackUri.takeIf { it.isNotBlank() })
        is Action.OcrText -> if (imageUri.isNotBlank()) listOf(imageUri) else emptyList()
        is Action.Conditional -> action.wallpaperUris()
        is Action.WithPolicy -> action.wallpaperUris()
        is Action.Group -> actions.flatMap { it.wallpaperUris() }
        else -> emptyList()
    }
