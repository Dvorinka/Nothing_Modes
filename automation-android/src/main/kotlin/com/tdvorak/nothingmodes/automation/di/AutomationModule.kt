package com.tdvorak.nothingmodes.automation.di

import android.content.Context
import com.tdvorak.nothingmodes.automation.scheduler.AutomationScheduler
import com.tdvorak.nothingmodes.capabilities.controllers.RealActionExecutor
import com.tdvorak.nothingmodes.data.NothingModesDatabase
import com.tdvorak.nothingmodes.data.RoomAuditSink
import com.tdvorak.nothingmodes.data.RoomAutomationStore
import com.tdvorak.nothingmodes.data.RoomExecutionJournal
import com.tdvorak.nothingmodes.data.RoomStateSnapshotStore
import com.tdvorak.nothingmodes.engine.runtime.ActionExecutor
import com.tdvorak.nothingmodes.engine.runtime.AuditSink
import com.tdvorak.nothingmodes.engine.runtime.AutomationStore
import com.tdvorak.nothingmodes.engine.runtime.Engine
import com.tdvorak.nothingmodes.engine.runtime.ExecutionJournal
import com.tdvorak.nothingmodes.engine.runtime.SettingReader
import com.tdvorak.nothingmodes.engine.runtime.StableExecutionIdFactory
import com.tdvorak.nothingmodes.engine.runtime.StateProvider
import com.tdvorak.nothingmodes.engine.runtime.StateSnapshotStore
import com.tdvorak.nothingmodes.engine.runtime.VariableStore
import com.tdvorak.nothingmodes.nothing.NothingGlyphMatrixProvider
import com.tdvorak.nothingmodes.nothing.NothingGlyphProvider
import com.tdvorak.nothingmodes.shizuku.PrivilegedShellFactory
import com.tdvorak.nothingmodes.shizuku.ShizukuGateway
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AutomationModule {
    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
    ): NothingModesDatabase = NothingModesDatabase.build(context)

    @Provides
    @Singleton
    fun provideAutomationStore(
        db: NothingModesDatabase,
        @ApplicationContext context: Context,
        scheduler: AutomationScheduler,
    ): AutomationStore =
        com.tdvorak.nothingmodes.automation.scheduler.SchedulingAutomationStore(
            context,
            RoomAutomationStore(db.automationDao()),
            scheduler,
        )

    @Provides
    @Singleton
    fun provideScheduledTimeAlarmDao(db: NothingModesDatabase): com.tdvorak.nothingmodes.data.dao.ScheduledTimeAlarmDao = db.scheduledTimeAlarmDao()

    @Provides
    @Singleton
    fun provideDraftDao(db: NothingModesDatabase): com.tdvorak.nothingmodes.data.dao.DraftDao = db.draftDao()

    @Provides
    @Singleton
    fun provideAuditSink(db: NothingModesDatabase): AuditSink = RoomAuditSink(db.auditDao())

    @Provides
    @Singleton
    fun provideExecutionJournal(db: NothingModesDatabase): ExecutionJournal = RoomExecutionJournal(db.executionJournalDao(), db.fireClaimDao())

    @Provides
    @Singleton
    fun provideShizukuGateway(
        @ApplicationContext context: Context,
    ): ShizukuGateway = ShizukuGateway(context)

    @Provides
    @Singleton
    fun providePrivilegedShellFactory(
        @ApplicationContext context: Context,
        gateway: ShizukuGateway,
    ): PrivilegedShellFactory = PrivilegedShellFactory(context, gateway)

    @Provides
    @Singleton
    fun provideGlyphProvider(
        @ApplicationContext context: Context,
    ): NothingGlyphProvider = NothingGlyphProvider(context).also { it.init() }

    @Provides
    @Singleton
    fun provideGlyphMatrixProvider(
        @ApplicationContext context: Context,
    ): NothingGlyphMatrixProvider = NothingGlyphMatrixProvider(context).also { it.init() }

    @Provides
    @Singleton
    fun providePendingUnlockStore(
        @ApplicationContext context: Context,
    ): com.tdvorak.nothingmodes.capabilities.PendingUnlockStore =
        com.tdvorak.nothingmodes.capabilities.PendingUnlockStore(context)

    /** Queue for setting writes issued while the keyguard was locked —
     *  Nothing OS reverts them at unlock; replayed by the unlock drain. */
    @Provides
    @Singleton
    @javax.inject.Named("locked_writes")
    fun provideLockedWriteStore(
        @ApplicationContext context: Context,
    ): com.tdvorak.nothingmodes.capabilities.PendingUnlockStore =
        com.tdvorak.nothingmodes.capabilities.PendingUnlockStore(context, "locked_write_actions")

    @Provides
    @Singleton
    fun provideVariableStore(
        @ApplicationContext context: Context,
    ): VariableStore =
        com.tdvorak.nothingmodes.capabilities
            .SharedPrefsVariableStore(context)

    @Provides
    @Singleton
    fun provideActionExecutor(
        @ApplicationContext context: Context,
        shellFactory: PrivilegedShellFactory,
        glyphProvider: NothingGlyphProvider,
        glyphMatrixProvider: NothingGlyphMatrixProvider,
        pendingUnlockStore: com.tdvorak.nothingmodes.capabilities.PendingUnlockStore,
        @javax.inject.Named("locked_writes") lockedWriteStore: com.tdvorak.nothingmodes.capabilities.PendingUnlockStore,
        store: AutomationStore,
        variableStore: VariableStore,
        stateProvider: StateProvider,
    ): ActionExecutor =
        RealActionExecutor.create(
            context = context,
            shellFactory = shellFactory,
            glyphProvider = glyphProvider,
            glyphMatrixProvider = glyphMatrixProvider,
            pendingUnlockStore = pendingUnlockStore,
            lockedWriteStore = lockedWriteStore,
            modeRunner = { id, chainDepth ->
                val target = store.get(com.tdvorak.nothingmodes.engine.model.AutomationId(id))
                when {
                    target == null ->
                        com.tdvorak.nothingmodes.engine.runtime.ActionResult.Failure("automation not found")
                    !target.enabled ->
                        com.tdvorak.nothingmodes.engine.runtime.ActionResult.Failure("automation is disabled")
                    else -> {
                        context.startService(
                            android.content.Intent(context, com.tdvorak.nothingmodes.automation.lifecycle.AutomationService::class.java).apply {
                                action = com.tdvorak.nothingmodes.automation.lifecycle.AutomationService.ACTION_MANUAL
                                putExtra(com.tdvorak.nothingmodes.automation.lifecycle.AutomationService.EXTRA_MANUAL_ID, id)
                                putExtra(com.tdvorak.nothingmodes.automation.lifecycle.AutomationService.EXTRA_CHAIN_DEPTH, chainDepth)
                            },
                        )
                        com.tdvorak.nothingmodes.engine.runtime.ActionResult.Success
                    }
                }
            },
            modeEnabler = { id, enabled ->
                val target = store.get(com.tdvorak.nothingmodes.engine.model.AutomationId(id))
                if (target == null) {
                    com.tdvorak.nothingmodes.engine.runtime.ActionResult.Failure("automation not found")
                } else {
                    store.save(target.copy(enabled = enabled))
                    com.tdvorak.nothingmodes.engine.runtime.ActionResult.Success
                }
            },
            variableStore = variableStore,
            stateProvider = stateProvider,
        )

    @Provides
    @Singleton
    fun provideModeActivationProvider(db: NothingModesDatabase): com.tdvorak.nothingmodes.engine.runtime.ModeActivationProvider =
        com.tdvorak.nothingmodes.data
            .RoomModeActivationProvider(db.modeActivationDao())

    @Provides
    @Singleton
    fun provideModeActivationSink(db: NothingModesDatabase): com.tdvorak.nothingmodes.engine.runtime.ModeActivationSink =
        com.tdvorak.nothingmodes.data
            .RoomModeActivationSink(db.modeActivationDao(), db)

    @Provides
    @Singleton
    fun provideStateProvider(
        @ApplicationContext context: Context,
        modeActivationProvider: com.tdvorak.nothingmodes.engine.runtime.ModeActivationProvider,
        variableStore: VariableStore,
    ): StateProvider =
        com.tdvorak.nothingmodes.capabilities.controllers
            .AndroidStateProvider(context, modeActivationProvider, variableStore)

    @Provides
    @Singleton
    fun provideSettingReader(
        @ApplicationContext context: Context,
    ): SettingReader =
        com.tdvorak.nothingmodes.capabilities.controllers
            .AndroidSettingReader(context)

    @Provides
    @Singleton
    fun provideSnapshotStore(db: NothingModesDatabase): StateSnapshotStore = RoomStateSnapshotStore(db.stateSnapshotDao())

    @Provides
    @Singleton
    fun provideGeofenceGate(
        @ApplicationContext context: Context,
    ): com.tdvorak.nothingmodes.engine.runtime.GeofenceGate =
        com.tdvorak.nothingmodes.automation.lifecycle.FusedGeofenceGate(context)

    @Provides
    @Singleton
    fun provideEngine(
        store: AutomationStore,
        executor: ActionExecutor,
        audit: AuditSink,
        journal: ExecutionJournal,
        stateProvider: StateProvider,
        snapshotStore: StateSnapshotStore,
        settingReader: SettingReader,
        modeActivationSink: com.tdvorak.nothingmodes.engine.runtime.ModeActivationSink,
        modeActivationProvider: com.tdvorak.nothingmodes.engine.runtime.ModeActivationProvider,
        geofenceGate: com.tdvorak.nothingmodes.engine.runtime.GeofenceGate,
        @ApplicationContext context: Context,
    ): Engine =
        Engine(
            store = store,
            executor = executor,
            audit = audit,
            journal = journal,
            stateProvider = stateProvider,
            snapshotStore = snapshotStore,
            settingReader = settingReader,
            modeActivationSink = modeActivationSink,
            modeActivationProvider = modeActivationProvider,
            executionIds = StableExecutionIdFactory,
            geofenceGate = geofenceGate,
            usbDeskPause = object : com.tdvorak.nothingmodes.engine.runtime.UsbDeskPause {
                private val prefs =
                    context.getSharedPreferences(
                        com.tdvorak.nothingmodes.engine.runtime.UsbDeskPause.PREFS,
                        Context.MODE_PRIVATE,
                    )
                override var paused: Boolean
                    get() = prefs.getBoolean(com.tdvorak.nothingmodes.engine.runtime.UsbDeskPause.KEY_PAUSED, false)
                    set(value) {
                        if (!prefs.edit().putBoolean(com.tdvorak.nothingmodes.engine.runtime.UsbDeskPause.KEY_PAUSED, value).commit()) {
                            android.util.Log.w("UsbDeskMode", "Could not persist the connection override")
                        }
                    }
            },
            restoreIssues = { automation, keys ->
                com.tdvorak.nothingmodes.automation.notification
                    .ModeNotificationHelper(context)
                    .postRestoreNeeded(automation, keys)
            },
        )

    @Provides
    @Singleton
    fun provideScheduler(
        @ApplicationContext context: Context,
    ): AutomationScheduler = AutomationScheduler(context)
}
