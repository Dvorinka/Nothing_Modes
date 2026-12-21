package com.tdvorak.nothingmodes

import android.app.Application
import android.content.Intent
import com.tdvorak.nothingmodes.automation.lifecycle.PersistentMonitorService
import com.tdvorak.nothingmodes.automation.lifecycle.startForegroundServiceSafely
import com.tdvorak.nothingmodes.automation.scheduler.ExactAlarmSync
import com.tdvorak.nothingmodes.capabilities.controllers.UltraDimController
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

    override fun onCreate() {
        super.onCreate()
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
        // Restore a dimmer that outlived its process, including an active
        // pause deadline. The window itself never survives process death.
        UltraDimController.restorePersistedState(this)
        UltraDimNotifier.sync(this)
        // Seed automations removed — user starts with a clean slate.
        // Re-arm alarms as exact when the grant arrived after scheduling —
        // a SCHEDULE_EXACT_ALARM grant leaves previously armed alarms inexact
        // until something reschedules them.
        ExactAlarmSync.onAppAlive(this)
        // Start persistent monitor on fresh install (not just on boot)
        startForegroundServiceSafely(Intent(this, PersistentMonitorService::class.java))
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
    }
}

internal fun Automation.wallpaperUris(): List<String> =
    (actions + endActions).flatMap { it.wallpaperUris() }

private fun Action.wallpaperUris(): List<String> =
    when (this) {
        is Action.SetWallpaper -> listOf(uri)
        is Action.OcrText -> if (imageUri.isNotBlank()) listOf(imageUri) else emptyList()
        is Action.Conditional -> action.wallpaperUris()
        is Action.WithPolicy -> action.wallpaperUris()
        is Action.Group -> actions.flatMap { it.wallpaperUris() }
        else -> emptyList()
    }
