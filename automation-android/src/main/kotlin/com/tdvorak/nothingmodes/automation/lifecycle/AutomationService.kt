package com.tdvorak.nothingmodes.automation.lifecycle

import com.tdvorak.nothingmodes.strings.R as StringsR
import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.tdvorak.nothingmodes.automation.R
import com.tdvorak.nothingmodes.automation.notification.ModeNotificationHelper
import com.tdvorak.nothingmodes.automation.pending.PendingUnlockDrain
import com.tdvorak.nothingmodes.automation.pending.UnlockNotifier
import com.tdvorak.nothingmodes.automation.scheduler.AutomationAlarmReceiver
import com.tdvorak.nothingmodes.automation.scheduler.AutomationScheduler
import com.tdvorak.nothingmodes.capabilities.PendingUnlockStore
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.AutomationStatus
import com.tdvorak.nothingmodes.engine.model.ChargerSource
import com.tdvorak.nothingmodes.engine.model.isUsbDeskMode
import com.tdvorak.nothingmodes.engine.model.ConnMedium
import com.tdvorak.nothingmodes.engine.model.ConnState
import com.tdvorak.nothingmodes.engine.model.PhoneEvent
import com.tdvorak.nothingmodes.engine.model.ScreenState
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.model.allTriggers
import com.tdvorak.nothingmodes.engine.model.affectedSettings
import com.tdvorak.nothingmodes.engine.model.isOneShot
import com.tdvorak.nothingmodes.engine.model.EngineJson
import com.tdvorak.nothingmodes.engine.model.NotifyRule
import com.tdvorak.nothingmodes.engine.model.isLifecycle
import com.tdvorak.nothingmodes.engine.runtime.ActionResult
import com.tdvorak.nothingmodes.engine.runtime.Engine
import com.tdvorak.nothingmodes.engine.runtime.FireOutcome
import com.tdvorak.nothingmodes.engine.runtime.TriggerEnvelope
import com.tdvorak.nothingmodes.engine.runtime.TriggerEvent
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

/**
 * Foreground service that processes trigger events.
 * Receives alarm broadcasts, loads the automation, runs the engine.
 */
@AndroidEntryPoint
class AutomationService : Service() {
    @Inject lateinit var engine: Engine

    @Inject lateinit var scheduler: AutomationScheduler

    @Inject lateinit var store: com.tdvorak.nothingmodes.engine.runtime.AutomationStore

    @Inject lateinit var pendingUnlockStore: PendingUnlockStore

    @Inject @field:javax.inject.Named("locked_writes")
    lateinit var lockedWriteStore: PendingUnlockStore

    @Inject lateinit var actionExecutor: com.tdvorak.nothingmodes.engine.runtime.ActionExecutor

    @Inject lateinit var auditSink: com.tdvorak.nothingmodes.engine.runtime.AuditSink

    @Inject lateinit var stateProvider: com.tdvorak.nothingmodes.engine.runtime.StateProvider

    @Inject lateinit var modeActivationProvider: com.tdvorak.nothingmodes.engine.runtime.ModeActivationProvider

    // Every trigger flows through coroutines on this scope — without a
    // handler, one controller throw reaches the default handler and kills
    // the process mid-automation.
    private val handler =
        CoroutineExceptionHandler { _, e -> android.util.Log.w("AutomationService", "trigger work failed", e) }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO + handler)
    private val activeJobs = mutableSetOf<Job>()

    // onStartCommand bodies currently dispatching, guarded by the activeJobs
    // lock — maybeStop must treat a mid-dispatch command as live work or an
    // IO-thread completion can stopSelf before its job registers.
    private var inFlightCommands = 0
    private val progressHandler = Handler(Looper.getMainLooper())
    private val pendingProgress = mutableSetOf<Runnable>()

    // Last observed battery level — lets the matcher detect threshold
    // crossings when a broadcast is missed (doze, process restart).
    @Volatile private var lastBatteryLevel: Int? = null

    // Consecutive deferrals per gated geofence end — bounds the retry loop.
    // ponytail: in-memory only; process death resets the counter, not the alarm.
    private val gateRetries = java.util.concurrent.ConcurrentHashMap<String, Int>()

    @Volatile private var lastStartId = 0

    override fun onCreate() {
        // Deadline runs from startForegroundService(), and super.onCreate()
        // is Hilt injection on this thread. Promote first. Doing it after
        // injection is what still produced
        // ForegroundServiceDidNotStartInTimeException on a cold start.
        // onStartCommand also promotes if the first attempt was rejected.
        createNotificationChannel()
        if (!promoteToForeground()) {
            android.util.Log.w("AutomationService", "Foreground promotion failed at create; retry in onStartCommand")
        }
        super.onCreate()
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        if (!promoteToForeground()) {
            // A genuinely failed promotion cannot satisfy the FGS-start
            // deadline. Drop this dispatch; the next trigger retries.
            android.util.Log.w("AutomationService", "Foreground promotion failed; dropping dispatch")
            stopSelf(startId)
            return START_NOT_STICKY
        }
        lastStartId = startId
        synchronized(activeJobs) { inFlightCommands++ }
        try {
            when (intent?.action) {
                ACTION_RESCHEDULE -> handleReschedule()
                ACTION_BOOT -> handleBoot()
                ACTION_REGISTERED -> handleRegistered(intent)
                AutomationAlarmReceiver.ACTION_TIME_FIRED -> handleTimeFired(intent)
                AutomationAlarmReceiver.ACTION_WINDOW_START -> handleWindowStart(intent)
                AutomationAlarmReceiver.ACTION_WINDOW_END -> handleWindowEnd(intent)
                AutomationAlarmReceiver.ACTION_NOTIFY_BEFORE -> handleNotifyBefore(intent)
                AutomationAlarmReceiver.ACTION_GEOFENCE_RECHECK -> handleGeofenceRecheck(intent)
                AutomationAlarmReceiver.ACTION_GEOFENCE_CHECK -> handleGeofenceCheck(intent)
                AutomationAlarmReceiver.ACTION_SOLAR_RETRY -> handleSolarRetry(intent)
                ACTION_GATE_FORCE_END -> handleGateForceEnd(intent)
                ACTION_GATE_SNOOZE -> handleGateSnooze(intent)
                ACTION_BATTERY_CHANGED -> handleBatteryChanged(intent)
                ACTION_CHARGER -> handleCharger(intent)
                ACTION_UNLOCKED -> handleUnlocked()
                ACTION_SCREEN_STATE -> handleScreenState(intent)
                ACTION_NOTIFICATION -> handleNotification(intent)
                ACTION_PHONE_STATE -> handlePhoneState(intent)
                ACTION_SMS -> handleSms(intent)
                ACTION_CONNECTIVITY -> handleConnectivity(intent)
                ACTION_APP_FOREGROUND -> handleAppForeground(intent)
                ACTION_APP_BACKGROUND -> handleAppBackground(intent)
                ACTION_GEOFENCE -> handleGeofence(intent)
                ACTION_BT_DEVICE -> handleBtDevice(intent)
                ACTION_WIFI_CONNECTED -> handleWifiConnected(intent)
                ACTION_TORCH_STATE -> handleTorchState(intent)
                ACTION_MEDIA_PLAYBACK -> handleMediaPlayback(intent)
                ACTION_MEDIA_TRACK -> handleMediaTrack(intent)
                ACTION_PACKAGE_CHANGED -> handlePackageChanged(intent)
                ACTION_INTENT -> handleIntentReceived(intent)
                ACTION_WEBHOOK -> handleWebhook(intent)
                ACTION_LOGIN_FAILED -> handleLoginFailed()
                ACTION_SHAKE -> handleShake()
                ACTION_ALARM_DISMISSED -> handleAlarmDismissed(intent)
                ACTION_MANUAL -> handleManual(intent)
                ACTION_MODE_END_NOW -> handleModeEndNow(intent)
                ACTION_MODE_PAUSE -> handleModePause(intent)
                ACTION_MODE_PAUSE_ADJUST -> handleModePauseAdjust(intent)
                ACTION_MODE_PAUSE_SET -> handleModePauseSet(intent)
                ACTION_MODE_STOP -> handleModeStop(intent)
                ACTION_MODE_RESUME -> handleModeResume(intent)
                ACTION_CALENDAR_EVENT -> handleCalendarEvent(intent)
                ACTION_SCREENSHOT_TAKEN -> handleScreenshotTaken()
                ACTION_NFC_TAG -> handleNfcTag(intent)
                ACTION_DEVICE_STATE -> handleDeviceState(intent)
                ACTION_AUTOMATION_REMOVED -> handleAutomationRemoved(intent)
            }
        } finally {
            // A job completing on Dispatchers.IO during this dispatch would
            // otherwise see an empty activeJobs and stopSelf a service whose
            // newest intent hadn't registered its job yet.
            synchronized(activeJobs) { inFlightCommands-- }
            // Stop only when all in-flight jobs are done
            maybeStop()
        }
        return START_NOT_STICKY
    }

    private fun maybeStop() {
        // Run on the main looper with onStartCommand. The start ID leaves
        // the service foreground if Android has queued a newer dispatch.
        val idle =
            synchronized(activeJobs) {
                inFlightCommands == 0 && activeJobs.isEmpty()
            }
        if (idle && stopSelfResult(lastStartId)) {
            ForegroundServiceTracker.markNotForeground(this)
        }
    }

    private fun handleRegistered(intent: Intent) {
        val automationId = intent.getStringExtra(AutomationAlarmReceiver.EXTRA_AUTOMATION_ID) ?: return
        dispatchEvent(
            TriggerEvent.Registered(
                eventId = "registered:${System.currentTimeMillis()}",
                automationId = AutomationId(automationId),
            ),
        )
    }

    private fun handleReschedule() {
        trackJob(
            scope.launch {
                store.armed().forEach { automation ->
                    rescheduleOne(automation)
                }
                repostActiveControls()
            },
        )
    }

    private fun handleBoot() {
        trackJob(
            scope.launch {
                store.armed().forEach { automation ->
                    rescheduleOne(automation)
                }
                repostActiveControls()
                dispatchEvent(
                    TriggerEvent.BootCompleted(
                        eventId = "boot:${System.currentTimeMillis()}",
                    ),
                )
            },
        )
    }

    /** Rebuilds the ongoing controls notifications after process death —
     *  the modes outlive their notifications. */
    private suspend fun repostActiveControls() {
        runCatching {
            val helper = ModeNotificationHelper(this@AutomationService)
            val armed = store.armed()
            val now = System.currentTimeMillis()
            val activeIds = modeActivationProvider.activeModeIds().toSet()
            // Suppression state is in-memory only — rebuild it after process
            // death so inverted DND exceptions survive a restart (#77).
            val activeAutomations = armed.filter { it.id.value in activeIds }
            val effectivePlans =
                runCatching { modeActivationProvider.activeEffectiveActions() }
                    .getOrDefault(emptyMap())
            val (requested, allowed) =
                com.tdvorak.nothingmodes.engine.runtime.exceptionPackages(activeAutomations)
            com.tdvorak.nothingmodes.engine.runtime.NotificationSuppression.configure(requested, allowed)
            com.tdvorak.nothingmodes.engine.runtime.AppLimits.configure(
                com.tdvorak.nothingmodes.engine.runtime.limitPackages(activeAutomations),
            )
            val ownership =
                com.tdvorak.nothingmodes.engine.runtime.ActiveModeState.ownership(
                    activeAutomations,
                    effectivePlans,
                    store,
                )
            com.tdvorak.nothingmodes.engine.runtime.ActiveModeState.publish(
                activeAutomations.map { it.name },
                ownership.routineIds,
                ownership.ultraDimOwned,
            )
            armed
                .filter { ModeControlMath.shouldRepostControls(it, activeIds, helper.effectiveRules(it)) }
                .forEach { helper.postControls(it, ongoing = true) }
            // Paused cards are visual state too — rebuild them while the
            // pause is still in the future.
            armed
                .filter { ModeControlMath.shouldRepostPaused(it, now) }
                .forEach { helper.postPaused(it, it.pausedUntilMillis!!) }
        }.onFailure { android.util.Log.w("AutomationService", "repostActiveControls failed", it) }
    }

    // One broken automation (e.g. an invalid geofence) must not abort the
    // whole reschedule — isolate each schedule call.
    private fun rescheduleOne(automation: Automation) {
        runCatching { scheduler.schedule(automation) }
            .onFailure { android.util.Log.w("AutomationService", "Reschedule failed for ${automation.id.value}", it) }
    }

    private fun handleTimeFired(intent: Intent) {
        val automationId = intent.getStringExtra(AutomationAlarmReceiver.EXTRA_AUTOMATION_ID) ?: return
        val triggerIndex = intent.getIntExtra(AutomationAlarmReceiver.EXTRA_TRIGGER_INDEX, -1).takeIf { it >= 0 }
        val id = AutomationId(automationId)
        dispatchEvent(
            TriggerEvent.TimeFired(
                eventId = "time:${System.currentTimeMillis()}",
                automationId = id,
                atMillis = System.currentTimeMillis(),
                triggerIndex = triggerIndex,
            ),
        )
        // Re-schedule next cron occurrence for recurring time triggers only
        trackJob(
            scope.launch {
                store.get(id)?.let { automation ->
                    val recurring =
                        automation.allTriggers.any {
                            (it is Trigger.Time && !it.isOneShot()) || it is Trigger.Solar
                        }
                    if (recurring) scheduler.schedule(automation)
                }
            },
        )
    }

    private fun handleWindowStart(intent: Intent) {
        val automationId = intent.getStringExtra(AutomationAlarmReceiver.EXTRA_AUTOMATION_ID) ?: return
        val triggerIndex = intent.getIntExtra(AutomationAlarmReceiver.EXTRA_TRIGGER_INDEX, -1).takeIf { it >= 0 }
        dispatchEvent(
            TriggerEvent.ModeWindowStart(
                eventId = "window_start:${System.currentTimeMillis()}",
                automationId = AutomationId(automationId),
                atMillis = System.currentTimeMillis(),
                triggerIndex = triggerIndex,
            ),
        )
    }

    /**
     * Window-start position check for a geofence mode with a time condition.
     * The engine asks the geofence gate for a live fix and treats "inside"
     * as the ENTER edge GMS never reported. Re-arms the schedule so the
     * next day's window start is checked too.
     */
    private fun handleGeofenceCheck(intent: Intent) {
        val automationId = intent.getStringExtra(AutomationAlarmReceiver.EXTRA_AUTOMATION_ID) ?: return
        val triggerIndex = intent.getIntExtra(AutomationAlarmReceiver.EXTRA_TRIGGER_INDEX, -1).takeIf { it >= 0 }
        val id = AutomationId(automationId)
        dispatchEvent(
            TriggerEvent.GeofenceWindowCheck(
                eventId = "geofence_check:${System.currentTimeMillis()}",
                automationId = id,
                triggerIndex = triggerIndex,
            ),
        )
        // Re-arm only the window checks — a full schedule() would see the
        // still-open window and fire the check again in a loop.
        trackJob(
            scope.launch {
                store.get(id)?.let { scheduler.rearmGeofenceChecks(it) }
            },
        )
    }

    /** Retries a solar schedule after permission or a cached location fix
     *  becomes available. This alarm is internal and must never fire the mode. */
    private fun handleSolarRetry(intent: Intent) {
        val automationId = intent.getStringExtra(AutomationAlarmReceiver.EXTRA_AUTOMATION_ID) ?: return
        trackJob(
            scope.launch {
                store.get(AutomationId(automationId))?.let { automation ->
                    if (automation.enabled &&
                        automation.status == AutomationStatus.ARMED &&
                        automation.allTriggers.any { it is Trigger.Solar }
                    ) {
                        rescheduleOne(automation)
                    }
                }
            },
        )
    }

    private fun handleNotifyBefore(intent: Intent) {
        val automationId = intent.getStringExtra(AutomationAlarmReceiver.EXTRA_AUTOMATION_ID) ?: return
        val minutes = intent.getIntExtra(AutomationAlarmReceiver.EXTRA_LEAD_MINUTES, 0)
        trackJob(
            scope.launch {
                val automation = store.get(AutomationId(automationId)) ?: return@launch
                // Alarms outlive edits — a BEFORE rule removed since scheduling
                // would still post a stale notification. Re-check the rule.
                val stillWanted =
                    automation.enabled &&
                        automation.notifyRules.any { it is NotifyRule.Before && it.minutes == minutes }
                if (stillWanted) {
                    ModeNotificationHelper(this@AutomationService).postBefore(automation, minutes)
                }
            },
        )
    }

    private fun handleWindowEnd(intent: Intent) {
        val automationId = intent.getStringExtra(AutomationAlarmReceiver.EXTRA_AUTOMATION_ID) ?: return
        val triggerIndex = intent.getIntExtra(AutomationAlarmReceiver.EXTRA_TRIGGER_INDEX, -1).takeIf { it >= 0 }
        val id = AutomationId(automationId)
        dispatchEvent(
            TriggerEvent.ModeWindowEnd(
                eventId = "window_end:${System.currentTimeMillis()}",
                automationId = id,
                atMillis = System.currentTimeMillis(),
                triggerIndex = triggerIndex,
            ),
        )
        // Re-schedule next window for recurring time-window triggers
        trackJob(
            scope.launch {
                store.get(id)?.let { scheduler.schedule(it) }
            },
        )
    }

    private fun handleBatteryChanged(intent: Intent) {
        val level = intent.getIntExtra(EXTRA_BATTERY_LEVEL, -1)
        if (level < 0) return
        val isCharging = intent.getBooleanExtra(EXTRA_BATTERY_CHARGING, false)
        val previousLevel = lastBatteryLevel
        lastBatteryLevel = level
        dispatchEvent(
            TriggerEvent.BatteryLevelChanged(
                eventId = "battery:${System.currentTimeMillis()}",
                level = level,
                isCharging = isCharging,
                previousLevel = previousLevel,
            ),
        )
    }

    private fun handleCharger(intent: Intent) {
        val connected = intent.getBooleanExtra(PersistentMonitorService.EXTRA_CHARGER_CONNECTED, false)
        val sourceName = intent.getStringExtra(PersistentMonitorService.EXTRA_CHARGER_SOURCE)
        val source =
            when (sourceName) {
                "ac" -> ChargerSource.AC
                "usb" -> ChargerSource.USB
                "wireless" -> ChargerSource.WIRELESS
                "dock" -> ChargerSource.DOCK
                else -> null
            }
        dispatchEvent(
            TriggerEvent.ChargerConnectedChanged(
                eventId = "charger:${android.os.SystemClock.elapsedRealtimeNanos()}",
                connected = connected,
                source = if (connected) source else null,
                initialObservation = intent.getBooleanExtra(PersistentMonitorService.EXTRA_CHARGER_INITIAL, false),
            ),
        )
    }

    private fun handleUnlocked() {
        dispatchEvent(TriggerEvent.DeviceUnlockedEvent(eventId = "unlock:${System.currentTimeMillis()}"))
        // Drains and the active-mode re-apply run sequentially in one job:
        // queued locked-writes/restores can be stale by unlock time (their
        // mode may have ended or been superseded while locked), so still-
        // active modes re-apply settings touched by those writes last and win.
        trackJob(
            scope.launch { processUnlockQueuesAndReapply() },
        )
    }

    internal suspend fun processUnlockQueuesAndReapply() {
        // Only locked writes count: pending UI actions have not applied their
        // setting yet, so they must not trigger enforcement over the user.
        val replayedKeys = drainLockedWrites()
        drainPendingAfterUnlock()
        if (replayedKeys.isNotEmpty()) {
            engineMutex.withLock { engine.reapplyActiveModes(onlyKeys = replayedKeys) }
        }
    }

    /**
     * Settings written while the keyguard was locked are reverted by the
     * platform the moment the user unlocks (observed: Extra Dim re-asserts
     * at keyguard dismissal). Replay the queued writes now — the drain lands
     * after the platform's reassert, so the mode's final state wins.
     */
    private suspend fun drainLockedWrites(): Set<String> {
        if (!lockedWriteStore.hasPending()) return emptySet()
        return PendingUnlockDrain
            .run(lockedWriteStore, actionExecutor, auditSink, groupByAutomation = true)
            .flatMap { it.action.affectedSettings }
            .toSet()
    }

    /**
     * Replay actions queued behind the keyguard. With an overlay grant the
     * system exempts us from background-activity-launch limits, so the drain
     * runs right here. Without it, only a notification can surface the work —
     * post a heads-up the user can tap to run the queue.
     */
    private suspend fun drainPendingAfterUnlock() {
        if (!pendingUnlockStore.hasPending()) return
        if (android.provider.Settings.canDrawOverlays(this)) {
            UnlockNotifier.cancel(this)
            PendingUnlockDrain.run(pendingUnlockStore, actionExecutor, auditSink)
        } else {
            UnlockNotifier.notifyPending(this, null, pendingUnlockStore.pending().size)
        }
    }

    private fun handleScreenState(intent: Intent) {
        val stateName = intent.getStringExtra(EXTRA_SCREEN_STATE) ?: return
        val state = runCatching { ScreenState.valueOf(stateName) }.getOrNull() ?: return
        dispatchEvent(
            TriggerEvent.ScreenStateChanged(
                eventId = "screen:${System.currentTimeMillis()}",
                state = state,
            ),
        )
        if (state == ScreenState.OFF) pollDeviceLocked()
    }

    /**
     * The keyguard engages a beat after the screen goes dark — poll briefly
     * and fire DeviceLockedEvent only when a lock actually engages.
     */
    private fun pollDeviceLocked() {
        val km = getSystemService(KeyguardManager::class.java) ?: return
        trackJob(
            scope.launch {
                // ~10 s window — some devices engage the keyguard a few
                // seconds after the screen goes dark (power-off animations,
                // double-tap).
                repeat(20) {
                    if (km.isDeviceLocked) {
                        dispatchEvent(
                            TriggerEvent.DeviceLockedEvent(
                                eventId = "lock:${System.currentTimeMillis()}",
                            ),
                        )
                        return@launch
                    }
                    kotlinx.coroutines.delay(500)
                }
            },
        )
    }

    private fun handleNotification(intent: Intent) {
        val pkg = intent.getStringExtra(AutomationNotificationListener.EXTRA_PACKAGE) ?: return
        val title = intent.getStringExtra(AutomationNotificationListener.EXTRA_TITLE) ?: ""
        val text = intent.getStringExtra(AutomationNotificationListener.EXTRA_TEXT) ?: ""
        val sender = intent.getStringExtra(AutomationNotificationListener.EXTRA_SENDER)
        dispatchEvent(
            TriggerEvent.NotificationPosted(
                eventId = "notif:${System.currentTimeMillis()}",
                pkg = pkg,
                title = title,
                text = text,
                sender = sender,
                isGroup =
                    if (intent.hasExtra(AutomationNotificationListener.EXTRA_IS_GROUP)) {
                        intent.getBooleanExtra(AutomationNotificationListener.EXTRA_IS_GROUP, false)
                    } else {
                        null
                    },
                conversationId =
                    intent.getStringExtra(AutomationNotificationListener.EXTRA_CONVERSATION_ID),
                ongoing = intent.getBooleanExtra(AutomationNotificationListener.EXTRA_ONGOING, false),
                fromSelf = pkg == packageName,
            ),
        )
    }

    private fun handlePhoneState(intent: Intent) {
        val stateStr = intent.getStringExtra(PhoneStateReceiver.EXTRA_PHONE_STATE) ?: return
        val number = intent.getStringExtra(PhoneStateReceiver.EXTRA_PHONE_NUMBER) ?: ""
        val phoneEvent =
            when (stateStr) {
                "ringing" -> PhoneEvent.INCOMING_CALL
                "idle" -> PhoneEvent.CALL_ENDED
                else -> return
            }
        dispatchEvent(
            TriggerEvent.PhoneStateChanged(
                eventId = "phone:${System.currentTimeMillis()}",
                event = phoneEvent,
                number = number,
                smsText = null,
            ),
        )
    }

    private fun handleSms(intent: Intent) {
        val sender = intent.getStringExtra(PhoneStateReceiver.EXTRA_SMS_SENDER)
        val body = intent.getStringExtra(PhoneStateReceiver.EXTRA_SMS_BODY)
        dispatchEvent(
            TriggerEvent.PhoneStateChanged(
                eventId = "sms:${System.currentTimeMillis()}",
                event = PhoneEvent.SMS_RECEIVED,
                number = sender,
                smsText = body,
            ),
        )
    }

    private fun handleConnectivity(intent: Intent) {
        val type = intent.getStringExtra(ConnectivityReceiver.EXTRA_CONNECTIVITY_TYPE) ?: return
        val stateStr = intent.getStringExtra(ConnectivityReceiver.EXTRA_CONNECTIVITY_STATE) ?: return
        val medium =
            when (type) {
                "wifi" -> ConnMedium.WIFI
                "bluetooth" -> ConnMedium.BT
                "airplane" -> ConnMedium.AIRPLANE
                else -> return
            }
        val state =
            when (stateStr) {
                "wifi_enabled", "bt_enabled", "airplane_enabled" -> ConnState.CONNECTED
                "wifi_disabled", "bt_disabled", "airplane_disabled" -> ConnState.DISCONNECTED
                else -> return
            }
        dispatchEvent(
            TriggerEvent.ConnectivityChanged(
                eventId = "conn:${System.currentTimeMillis()}",
                medium = medium,
                state = state,
                match = intent.getStringExtra(ConnectivityReceiver.EXTRA_CONNECTIVITY_MATCH),
            ),
        )
    }

    private fun handleAppForeground(intent: Intent) {
        val pkg = intent.getStringExtra(UsageStatsMonitor.EXTRA_PACKAGE) ?: return
        dispatchEvent(
            TriggerEvent.AppForegroundChanged(
                eventId = "app:${System.currentTimeMillis()}",
                pkg = pkg,
                inForeground =
                    intent.getBooleanExtra(
                        UsageStatsMonitor.EXTRA_IN_FOREGROUND,
                        true,
                    ),
            ),
        )
    }

    private fun handleAppBackground(intent: Intent) {
        val pkg = intent.getStringExtra(UsageStatsMonitor.EXTRA_PACKAGE) ?: return
        dispatchEvent(
            TriggerEvent.AppBackgroundStarted(
                eventId = "app_bg:${System.currentTimeMillis()}",
                pkg = pkg,
            ),
        )
    }

    private fun handleGeofence(intent: Intent) {
        // NaN default matches the receiver's "no triggeringLocation" path.
        val lat = intent.getDoubleExtra(GeofenceReceiver.EXTRA_LAT, Double.NaN)
        val lng = intent.getDoubleExtra(GeofenceReceiver.EXTRA_LNG, Double.NaN)
        val transitionStr = intent.getStringExtra(GeofenceReceiver.EXTRA_TRANSITION) ?: return
        val transition =
            runCatching {
                com.tdvorak.nothingmodes.engine.model.Transition
                    .valueOf(transitionStr)
            }.getOrNull() ?: return
        val rawGeofenceId = intent.getStringExtra(GeofenceReceiver.EXTRA_GEOFENCE_ID)
        val geofenceId = rawGeofenceId?.substringBefore('#')
        val triggerIndex = rawGeofenceId?.substringAfter('#', "")?.toIntOrNull()
        dispatchEvent(
            TriggerEvent.GeofenceTriggered(
                eventId = "geo:${System.currentTimeMillis()}",
                lat = lat,
                lng = lng,
                transition = transition,
                geofenceId = geofenceId,
                triggerIndex = triggerIndex,
            ),
        )
    }

    /** Snooze alarm for a deferred gated geofence end — re-evaluates the gate. */
    private fun handleGeofenceRecheck(intent: Intent) {
        val automationId = intent.getStringExtra(AutomationAlarmReceiver.EXTRA_AUTOMATION_ID) ?: return
        dispatchEvent(
            TriggerEvent.GeofenceRecheck(
                eventId = "geo_recheck:${System.currentTimeMillis()}",
                automationId = AutomationId(automationId),
            ),
        )
    }

    /** "End now" on the gate notification — manual always wins over the gate. */
    private fun handleGateForceEnd(intent: Intent) {
        val automationId =
            intent.getStringExtra(AutomationAlarmReceiver.EXTRA_AUTOMATION_ID)?.let(::AutomationId)
                ?: return
        clearGateState(automationId)
        trackJob(
            scope.launch {
                store.get(automationId)?.let { automation ->
                    engineMutex.withLock { engine.endAutomation(automation) }
                }
            },
        )
    }

    /** User-typed snooze from the gate notification (RemoteInput minutes). */
    private fun handleGateSnooze(intent: Intent) {
        val automationId =
            intent.getStringExtra(AutomationAlarmReceiver.EXTRA_AUTOMATION_ID)?.let(::AutomationId)
                ?: return
        val minutes =
            ModeControlMath.parseSnoozeMinutes(intent.getStringExtra(EXTRA_SNOOZE_MINUTES))
        ModeNotificationHelper(this).cancelGate(automationId)
        scheduler.scheduleGeofenceRecheck(automationId, minutes * 60_000L)
    }

    /** "End now" on the controls notification — tear down, stay armed. */
    private fun handleModeEndNow(intent: Intent) {
        val automationId =
            intent.getStringExtra(EXTRA_MANUAL_ID)?.let(::AutomationId) ?: return
        trackJob(
            scope.launch(Dispatchers.Main.immediate) {
                endModeManually(automationId)
            },
        )
    }

    private suspend fun endModeManually(automationId: AutomationId) {
        val restored = engineMutex.withLock {
            kotlinx.coroutines.withContext(Dispatchers.IO) {
                store.get(automationId)?.let { engine.endAutomationManually(it) } ?: true
            }
        }
        ModeNotificationHelper(this@AutomationService).apply {
            cancelControls(automationId)
            cancelPaused(automationId)
            if (restored) cancelRestoreNeeded(automationId)
        }
    }

    /** "Pause" — suppress automatic fires without tearing down a live run.
     *  Positive input stacks on the active pause, negative input shortens it,
     *  and blank or invalid input preserves the legacy rest-of-today behavior. */
    private fun handleModePause(intent: Intent) {
        val automationId =
            intent.getStringExtra(EXTRA_MANUAL_ID)?.let(::AutomationId) ?: return
        val inputMinutes = ModeControlMath.parsePauseMinutes(intent.getStringExtra(EXTRA_PAUSE_INPUT))
        trackJob(
            scope.launch {
                val existing = store.get(automationId)
                // A USB desk mode pauses for the whole connection, not a clock
                // deadline: the same button restores the display and arms the
                // override until unplug/replug.
                if (existing?.isUsbDeskMode == true) {
                    endModeManually(automationId)
                    return@launch
                }
                val now = System.currentTimeMillis()
                val result =
                    engineMutex.withLock {
                        store.get(automationId)?.let { automation ->
                            val until =
                                ModeControlMath.pauseInputUntilMillis(
                                    inputMinutes,
                                    automation.pausedUntilMillis,
                                    now,
                                    java.time.ZoneId.systemDefault(),
                                )
                            // Keep the read-adjust-write serialized so fast
                            // repeated +5/-5 taps stack from the newest deadline
                            // instead of racing each other through the store.
                            val wasActive =
                                modeActivationProvider.activeModeIds().contains(automation.id.value)
                            store.save(automation.copy(pausedUntilMillis = until))
                            automation.copy(pausedUntilMillis = until) to wasActive
                        }
                    }
                val helper = ModeNotificationHelper(this@AutomationService)
                if (result == null) {
                    helper.cancelControls(automationId)
                    return@launch
                }
                if (!result.second) {
                    helper.cancelControls(automationId)
                }
                val until = result.first.pausedUntilMillis
                if (until == null) {
                    helper.cancelPaused(automationId)
                } else {
                    helper.postPaused(result.first, until)
                }
            },
        )
    }

    /** +/- quick actions on the paused card. Extending stacks onto the
     *  remaining time; reducing past zero clears the pause. */
    private fun handleModePauseAdjust(intent: Intent) {
        val automationId =
            intent.getStringExtra(EXTRA_MANUAL_ID)?.let(::AutomationId) ?: return
        val deltaMinutes = intent.getIntExtra(EXTRA_PAUSE_DELTA_MINUTES, 0)
        if (deltaMinutes == 0) return
        trackJob(
            scope.launch {
                val helper = ModeNotificationHelper(this@AutomationService)
                val result =
                    engineMutex.withLock {
                        store.get(automationId)?.let { automation ->
                            val updated =
                                ModeControlMath.adjustPauseUntilMillis(
                                    automation.pausedUntilMillis,
                                    deltaMinutes,
                                    System.currentTimeMillis(),
                                )
                            store.save(automation.copy(pausedUntilMillis = updated))
                            automation.copy(pausedUntilMillis = updated)
                        }
                    }
                if (result == null) {
                    helper.cancelPaused(automationId)
                } else {
                    val until = result.pausedUntilMillis
                    if (until == null) {
                        helper.cancelPaused(automationId)
                    } else {
                        helper.postPaused(result, until)
                    }
                }
            },
        )
    }

    /** Set an exact pause deadline without touching a currently active run.
     *  Used by detail-screen "skip next". */
    private fun handleModePauseSet(intent: Intent) {
        val automationId =
            intent.getStringExtra(EXTRA_MANUAL_ID)?.let(::AutomationId) ?: return
        val until = intent.getLongExtra(EXTRA_PAUSE_UNTIL, 0L)
        if (until <= System.currentTimeMillis()) return
        trackJob(
            scope.launch {
                val result =
                    engineMutex.withLock {
                        store.get(automationId)?.let { automation ->
                            val paused = automation.copy(pausedUntilMillis = until)
                            store.save(paused)
                            paused
                        }
                    }
                if (result != null) {
                    ModeNotificationHelper(this@AutomationService).postPaused(result, until)
                }
            },
        )
    }

    /** "Resume" on the paused confirmation card — clear the pause early. */
    private fun handleModeResume(intent: Intent) {
        val automationId =
            intent.getStringExtra(EXTRA_MANUAL_ID)?.let(::AutomationId) ?: return
        trackJob(
            scope.launch {
                engineMutex.withLock {
                    store.get(automationId)?.let { automation ->
                        if (automation.pausedUntilMillis != null) {
                            store.save(automation.copy(pausedUntilMillis = null))
                        }
                    }
                }
                ModeNotificationHelper(this@AutomationService).cancelPaused(automationId)
            },
        )
    }

    /** "Stop" — tear down and disable; the user re-enables it manually. */
    private fun handleModeStop(intent: Intent) {
        val automationId =
            intent.getStringExtra(EXTRA_MANUAL_ID)?.let(::AutomationId) ?: return
        trackJob(
            scope.launch {
                store.get(automationId)?.let { automation ->
                    engineMutex.withLock { engine.endAutomation(automation) }
                    store.save(automation.copy(enabled = false))
                }
                ModeNotificationHelper(this@AutomationService).apply {
                    cancelControls(automationId)
                    cancelPaused(automationId)
                }
            },
        )
    }

    /** Defers a gated geofence end: snooze alarm + override notification. */
    private fun deferGateEnd(automation: Automation) {
        val trigger =
            automation.allTriggers.filterIsInstance<Trigger.Geofence>()
                .firstOrNull { it.endMode == com.tdvorak.nothingmodes.engine.model.GeofenceEndMode.GATED }
                ?: return
        val attempts = (gateRetries[automation.id.value] ?: 0) + 1
        gateRetries[automation.id.value] = attempts
        if (attempts > MAX_GATE_RETRIES) {
            // Bounded: endless snoozing turns a dead GPS into a permanent
            // retry loop — stop rescheduling; the notification stays as the
            // user's manual way out.
            android.util.Log.w("AutomationService", "Gate retries exhausted for ${automation.id.value}")
            return
        }
        val snooze = trigger.snoozeMinutes.coerceAtLeast(1).toLong()
        scheduler.scheduleGeofenceRecheck(automation.id, snooze * 60_000L)
        ModeNotificationHelper(this).postGateDeferred(automation, trigger)
    }

    private fun clearGateState(automationId: AutomationId) {
        gateRetries.remove(automationId.value)
        scheduler.cancelGeofenceRecheck(automationId)
        ModeNotificationHelper(this).cancelGate(automationId)
    }

    private fun handleBtDevice(intent: Intent) {
        val stateStr = intent.getStringExtra(ConnectivityReceiver.EXTRA_BT_DEVICE_STATE) ?: return
        val state =
            when (stateStr) {
                "connected" -> ConnState.CONNECTED
                "disconnected" -> ConnState.DISCONNECTED
                else -> return
            }
        dispatchEvent(
            TriggerEvent.BluetoothDeviceChanged(
                eventId = "bt_dev:${System.currentTimeMillis()}",
                state = state,
                deviceName = intent.getStringExtra(ConnectivityReceiver.EXTRA_BT_DEVICE_NAME),
                deviceAddress = intent.getStringExtra(ConnectivityReceiver.EXTRA_BT_DEVICE_ADDRESS),
            ),
        )
    }

    private fun handleWifiConnected(intent: Intent) {
        // Absent extra = the Wi-Fi link dropped (or radio off) — that null is
        // the inverse edge "while on Wi-Fi" modes wait for.
        val ssid = intent.getStringExtra(ConnectivityReceiver.EXTRA_WIFI_SSID)
        dispatchEvent(
            TriggerEvent.WifiConnectedChanged(
                eventId = "wifi_conn:${System.currentTimeMillis()}",
                ssid = ssid,
            ),
        )
        // The validated association is the only place the SSID is reliably
        // known — radio-on arrives too early. Connectivity triggers with a
        // network-name filter match here.
        if (ssid != null) {
            dispatchEvent(
                TriggerEvent.ConnectivityChanged(
                    eventId = "conn:${System.currentTimeMillis()}",
                    medium = ConnMedium.WIFI,
                    state = ConnState.CONNECTED,
                    match = ssid,
                ),
            )
        }
    }

    private fun handleAutomationRemoved(intent: Intent) {
        val json = intent.getStringExtra(EXTRA_AUTOMATION_JSON) ?: return
        val automation =
            runCatching {
                EngineJson.json.decodeFromString(Automation.serializer(), json)
            }.getOrNull() ?: return
        clearGateState(automation.id)
        ModeNotificationHelper(this).apply {
            cancelControls(automation.id)
            cancelPaused(automation.id)
        }
        trackJob(scope.launch { engineMutex.withLock { engine.endAutomation(automation) } })
    }

    private fun handleTorchState(intent: Intent) {
        val on = intent.getBooleanExtra(PersistentMonitorService.EXTRA_TORCH_STATE, false)
        dispatchEvent(
            TriggerEvent.TorchStateChanged(
                eventId = "torch:${System.currentTimeMillis()}",
                on = on,
            ),
        )
    }

    private fun handleMediaPlayback(intent: Intent) {
        val playing = intent.getBooleanExtra(EXTRA_MEDIA_PLAYING, false)
        dispatchEvent(
            TriggerEvent.MediaPlaybackChanged(
                eventId = "media:${System.currentTimeMillis()}",
                playing = playing,
                packageName = intent.getStringExtra(EXTRA_MEDIA_PACKAGE),
                artist = intent.getStringExtra(EXTRA_MEDIA_ARTIST),
                title = intent.getStringExtra(EXTRA_MEDIA_TITLE),
            ),
        )
    }

    private fun handleMediaTrack(intent: Intent) {
        dispatchEvent(
            TriggerEvent.MediaTrackChanged(
                eventId = "track:${System.currentTimeMillis()}",
                packageName = intent.getStringExtra(EXTRA_MEDIA_PACKAGE),
                artist = intent.getStringExtra(EXTRA_MEDIA_ARTIST),
                title = intent.getStringExtra(EXTRA_MEDIA_TITLE),
            ),
        )
    }

    private fun handlePackageChanged(intent: Intent) {
        dispatchEvent(
            TriggerEvent.AppPackageChanged(
                eventId = "pkg:${System.currentTimeMillis()}",
                installed = intent.getBooleanExtra(EXTRA_PACKAGE_INSTALLED, true),
                pkg = intent.getStringExtra(EXTRA_PACKAGE_NAME),
            ),
        )
    }

    private fun handleIntentReceived(intent: Intent) {
        val action = intent.getStringExtra(EXTRA_INTENT_ACTION) ?: return
        dispatchEvent(
            TriggerEvent.IntentReceived(
                eventId = "intent:$action:${System.currentTimeMillis()}",
                action = action,
            ),
        )
    }

    private fun handleWebhook(intent: Intent) {
        val path = intent.getStringExtra(EXTRA_WEBHOOK_PATH) ?: return
        dispatchEvent(
            TriggerEvent.WebhookReceived(
                eventId = "webhook:$path:${System.currentTimeMillis()}",
                path = path,
                method = intent.getStringExtra(EXTRA_WEBHOOK_METHOD) ?: "POST",
                body = intent.getStringExtra(EXTRA_WEBHOOK_BODY).orEmpty(),
            ),
        )
    }

    private fun handleLoginFailed() {
        dispatchEvent(TriggerEvent.LoginFailed(eventId = "login_failed:${System.currentTimeMillis()}"))
    }

    private fun handleShake() {
        dispatchEvent(TriggerEvent.Shake(eventId = "shake:${System.currentTimeMillis()}"))
    }

    private fun handleAlarmDismissed(intent: Intent) {
        val label = intent.getStringExtra(EXTRA_ALARM_LABEL)
        dispatchEvent(
            TriggerEvent.AlarmDismissed(
                eventId = "alarm_dismissed:${System.currentTimeMillis()}",
                label = label,
            ),
        )
    }

    private fun handleManual(intent: Intent) {
        val idStr = intent.getStringExtra(EXTRA_MANUAL_ID) ?: return
        val automationId = AutomationId(idStr)
        val bypass = intent.getBooleanExtra(EXTRA_MANUAL_BYPASS, false)
        val chainDepth = intent.getIntExtra(EXTRA_CHAIN_DEPTH, 0)
        if (bypass) {
            // Confirmed "run anyway" — skip the pre-check and the engine's
            // ONLY-IF gate entirely.
            dispatchEvent(
                TriggerEvent.ManualFired(
                    eventId = "manual:${System.currentTimeMillis()}",
                    automationId = automationId,
                    bypassConditions = true,
                    chainDepth = chainDepth,
                ),
            )
            return
        }
        // Pre-check the ONLY-IF conditions so a blocked manual run asks the
        // user to confirm instead of silently skipping.
        val job =
            scope.launch {
                val automation = store.get(automationId) ?: return@launch
                val conditions = automation.conditions
                val met =
                    if (conditions == null) {
                        true
                    } else {
                        val state = runCatching { stateProvider.read() }.getOrNull()
                        state != null &&
                            com.tdvorak.nothingmodes.engine.runtime.ConditionEvaluator()
                                .result(conditions, state) ==
                            com.tdvorak.nothingmodes.engine.runtime.ConditionEvaluator.Result.MET
                    }
                if (met) {
                    dispatchEvent(
                        TriggerEvent.ManualFired(
                            eventId = "manual:${System.currentTimeMillis()}",
                            automationId = automationId,
                            chainDepth = chainDepth,
                        ),
                    )
                } else {
                    ModeNotificationHelper(this@AutomationService).postRunBlocked(automation)
                }
            }
        trackJob(job)
    }

    private fun handleDeviceState(intent: Intent) {
        val key = intent.getStringExtra(DeviceStateMonitor.EXTRA_STATE_KEY) ?: return
        val value = intent.getStringExtra(DeviceStateMonitor.EXTRA_STATE_VALUE) ?: return
        dispatchEvent(
            TriggerEvent.DeviceStateChanged(
                eventId = "dstate:$key:${System.currentTimeMillis()}",
                key = key,
                value = value,
                previous = intent.getStringExtra(DeviceStateMonitor.EXTRA_STATE_PREVIOUS),
            ),
        )
    }

    private fun handleScreenshotTaken() {
        dispatchEvent(
            TriggerEvent.ScreenshotTaken(
                eventId = "screenshot:${System.currentTimeMillis()}",
            ),
        )
    }

    private fun handleNfcTag(intent: Intent) {
        val tagId = intent.getStringExtra(EXTRA_NFC_TAG_ID)?.takeIf { it.isNotBlank() } ?: return
        dispatchEvent(
            TriggerEvent.NfcTagScanned(
                eventId = "nfc:$tagId:${System.currentTimeMillis()}",
                tagId = tagId,
            ),
        )
    }

    private fun handleCalendarEvent(intent: Intent) {
        val directionStr = intent.getStringExtra(PersistentMonitorService.EXTRA_CAL_DIRECTION) ?: return
        val direction =
            runCatching {
                com.tdvorak.nothingmodes.engine.model.CalendarDirection
                    .valueOf(directionStr)
            }.getOrNull() ?: return
        dispatchEvent(
            TriggerEvent.CalendarEventChanged(
                eventId = "cal:${System.currentTimeMillis()}",
                direction = direction,
                title = intent.getStringExtra(PersistentMonitorService.EXTRA_CAL_TITLE),
                calendarId = intent.getStringExtra(PersistentMonitorService.EXTRA_CAL_ID),
                calendarEventId =
                    intent
                        .getLongExtra(PersistentMonitorService.EXTRA_CAL_EVENT_ID, -1L)
                        .takeIf { it >= 0 },
            ),
        )
    }

    private fun dispatchEvent(event: TriggerEvent) {
        // Queue charger edges in service delivery order before switching to IO.
        val dispatcher = if (event is TriggerEvent.ChargerConnectedChanged) Dispatchers.Main.immediate else Dispatchers.IO
        val job =
            scope.launch(dispatcher) {
                val progress = scheduleProgressNotification()
                try {
                    val envelope =
                        TriggerEnvelope(
                            id = event.eventId,
                            event = event,
                            receivedAtMillis = System.currentTimeMillis(),
                        )
                    val outcomes = engineMutex.withLock {
                        kotlinx.coroutines.withContext(Dispatchers.IO) { engine.onTrigger(envelope) }
                    }
                    reportOutcomes(this@AutomationService, event, outcomes)
                } finally {
                    cancelProgressNotification(progress)
                }
            }
        trackJob(job)
    }

    /** Registers [job] so the service stays alive until all in-flight work finishes. */
    private fun trackJob(job: Job) {
        synchronized(activeJobs) {
            activeJobs.add(job)
        }
        job.invokeOnCompletion {
            synchronized(activeJobs) {
                activeJobs.remove(job)
            }
            progressHandler.post { maybeStop() }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        ForegroundServiceTracker.markNotForeground(this)
        scope.cancel()
        super.onDestroy()
    }

    private fun promoteToForeground(): Boolean =
        ForegroundServicePromoter.promoteSpecialUse(this, NOTIFICATION_ID, buildNotification())

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel =
                NotificationChannel(
                    CHANNEL_ID,
                    getString(StringsR.string.svc_channel_modes),
                    NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    description = getString(StringsR.string.svc_channel_modes_desc)
                }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification =
        NotificationCompat
            .Builder(this, CHANNEL_ID)
            .setContentTitle(getString(StringsR.string.app_name))
            .setContentText(getString(StringsR.string.svc_running_mode))
            .setSmallIcon(R.drawable.ic_notification)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

    private fun buildProgressNotification(): Notification =
        NotificationCompat
            .Builder(this, CHANNEL_ID)
            .setContentTitle(getString(StringsR.string.app_name))
            .setContentText(getString(StringsR.string.svc_running_mode))
            .setSmallIcon(R.drawable.ic_notification)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setProgress(0, 0, true)
            .setOngoing(true)
            .build()

    private fun scheduleProgressNotification(): Runnable {
        val runnable =
            Runnable {
                scope.launch {
                    val notification = buildProgressNotification()
                    getSystemService(NotificationManager::class.java)?.notify(NOTIFICATION_ID, notification)
                }
            }
        synchronized(pendingProgress) {
            pendingProgress.add(runnable)
        }
        progressHandler.postDelayed(runnable, 300)
        return runnable
    }

    private fun cancelProgressNotification(runnable: Runnable) {
        progressHandler.removeCallbacks(runnable)
        synchronized(pendingProgress) {
            pendingProgress.remove(runnable)
        }
    }

    companion object {
        // Foreground services and the debug quick-control receiver share the
        // singleton engine and its lifecycle snapshots.
        val engineMutex = Mutex()

        fun reportOutcomes(
            context: Context,
            event: TriggerEvent,
            outcomes: List<FireOutcome>,
        ) {
            if (outcomes.isEmpty()) return
            val service = context as? AutomationService
            val isEnd = event is TriggerEvent.ModeWindowEnd
            val helper = ModeNotificationHelper(context)
            outcomes.forEach { outcome ->
                when {
                    // A gated geofence end postponed itself — arm the
                    // snooze re-check and surface the override.
                    outcome.endDeferred -> service?.deferGateEnd(outcome.automation)
                    isEnd || outcome.isDeactivation -> {
                        service?.clearGateState(outcome.automation.id)
                        helper.cancelControls(outcome.automation.id)
                        helper.postOnEnd(outcome.automation, outcome.restoredSettingCount)
                    }
                    // Manual runs always confirm — the user tapped
                    // Run and expects to see what happened.
                    else -> {
                        // A routine referenced by an active mode is already
                        // represented by that mode's card; firing it top-level
                        // must not post a second controls/confirm notification.
                        val ownedRoutine =
                            !outcome.automation.isLifecycle &&
                                com.tdvorak.nothingmodes.engine.runtime.ActiveModeState.isRoutineOwned(
                                    outcome.automation.id.value,
                                )
                        if (!outcome.isNestedRun && !ownedRoutine) {
                            helper.postOnTrigger(
                                outcome.automation,
                                outcome.results,
                                force = event is TriggerEvent.ManualFired,
                            )
                        }
                        // Quick-controls surface for automations that
                        // opted in — ongoing while a mode is active,
                        // a dismissible card after a routine fire. A nested
                        // routine is just the caller's steps; the caller
                        // already owns the single control notification.
                        val suppressControls =
                            ownedRoutine || (outcome.isNestedRun && !outcome.automation.isLifecycle)
                        if (!suppressControls &&
                            helper.effectiveRules(outcome.automation).contains(com.tdvorak.nothingmodes.engine.model.NotifyRule.Controls)
                        ) {
                            val ran =
                                outcome.results.any {
                                    it is ActionResult.Success ||
                                        it is ActionResult.NeedsUserAction ||
                                        it is ActionResult.DeferredUntilUnlock ||
                                        (outcome.automation.isLifecycle && it is ActionResult.Skipped)
                                }
                            if (ran && (!outcome.automation.isUsbDeskMode || outcome.results.all {
                                    it == ActionResult.Success || it == ActionResult.Skipped
                                })
                            ) {
                                helper.postControls(
                                    outcome.automation,
                                    ongoing = outcome.automation.isLifecycle,
                                )
                            }
                        }
                    }
                }
            }
            val deferred =
                outcomes.sumOf { outcome ->
                    outcome.results.count { it is ActionResult.DeferredUntilUnlock }
                }
            if (deferred > 0) {
                val name =
                    outcomes
                        .firstOrNull { o ->
                            o.results.any { it is ActionResult.DeferredUntilUnlock }
                        }?.automation
                        ?.name
                UnlockNotifier.notifyPending(context, name, deferred)
            }
        }

        const val ACTION_RESCHEDULE = "com.tdvorak.nothingmodes.RESCHEDULE"
        const val ACTION_REGISTERED = "com.tdvorak.nothingmodes.REGISTERED"
        const val ACTION_BOOT = "com.tdvorak.nothingmodes.BOOT"
        const val ACTION_BATTERY_CHANGED = "com.tdvorak.nothingmodes.BATTERY_CHANGED"
        const val ACTION_CHARGER = "com.tdvorak.nothingmodes.CHARGER"
        const val ACTION_UNLOCKED = "com.tdvorak.nothingmodes.UNLOCKED"
        const val ACTION_SCREEN_STATE = "com.tdvorak.nothingmodes.SCREEN_STATE"
        const val ACTION_NOTIFICATION = "com.tdvorak.nothingmodes.NOTIFICATION"
        const val ACTION_PHONE_STATE = "com.tdvorak.nothingmodes.PHONE_STATE"
        const val ACTION_SMS = "com.tdvorak.nothingmodes.SMS"
        const val ACTION_CONNECTIVITY = "com.tdvorak.nothingmodes.CONNECTIVITY"
        const val ACTION_APP_FOREGROUND = "com.tdvorak.nothingmodes.APP_FOREGROUND"
        const val ACTION_APP_BACKGROUND = "com.tdvorak.nothingmodes.APP_BACKGROUND"
        const val ACTION_GEOFENCE = "com.tdvorak.nothingmodes.GEOFENCE"
        const val ACTION_BT_DEVICE = "com.tdvorak.nothingmodes.BT_DEVICE"
        const val ACTION_WIFI_CONNECTED = "com.tdvorak.nothingmodes.WIFI_CONNECTED"
        const val ACTION_TORCH_STATE = "com.tdvorak.nothingmodes.TORCH_STATE"
        const val ACTION_MANUAL = "com.tdvorak.nothingmodes.MANUAL"
        const val ACTION_CALENDAR_EVENT = "com.tdvorak.nothingmodes.CALENDAR_EVENT"
        const val ACTION_SCREENSHOT_TAKEN = "com.tdvorak.nothingmodes.SCREENSHOT_TAKEN"
        const val ACTION_NFC_TAG = "com.tdvorak.nothingmodes.NFC_TAG"
        const val EXTRA_NFC_TAG_ID = "nfc_tag_id"
        const val ACTION_MEDIA_PLAYBACK = "com.tdvorak.nothingmodes.MEDIA_PLAYBACK"
        const val ACTION_MEDIA_TRACK = "com.tdvorak.nothingmodes.MEDIA_TRACK"
        const val ACTION_PACKAGE_CHANGED = "com.tdvorak.nothingmodes.PACKAGE_CHANGED"
        const val ACTION_INTENT = "com.tdvorak.nothingmodes.INTENT_RECEIVED"
        const val ACTION_WEBHOOK = "com.tdvorak.nothingmodes.WEBHOOK_RECEIVED"
        const val EXTRA_WEBHOOK_PATH = "webhook_path"
        const val EXTRA_WEBHOOK_METHOD = "webhook_method"
        const val EXTRA_WEBHOOK_BODY = "webhook_body"
        const val ACTION_LOGIN_FAILED = "com.tdvorak.nothingmodes.LOGIN_FAILED"
        const val ACTION_SHAKE = "com.tdvorak.nothingmodes.SHAKE"
        const val ACTION_ALARM_DISMISSED = "com.tdvorak.nothingmodes.ALARM_DISMISSED"
        const val EXTRA_ALARM_LABEL = "alarm_label"
        const val ACTION_DEVICE_STATE = "com.tdvorak.nothingmodes.DEVICE_STATE"
        const val ACTION_AUTOMATION_REMOVED = "com.tdvorak.nothingmodes.AUTOMATION_REMOVED"
        const val ACTION_GATE_FORCE_END = "com.tdvorak.nothingmodes.GATE_FORCE_END"
        const val ACTION_GATE_SNOOZE = "com.tdvorak.nothingmodes.GATE_SNOOZE_SERVICE"
        const val EXTRA_SNOOZE_MINUTES = "snooze_minutes"
        const val EXTRA_AUTOMATION_JSON = "automation_json"
        const val EXTRA_MEDIA_PLAYING = "media_playing"
        const val EXTRA_MEDIA_PACKAGE = "media_pkg"
        const val EXTRA_MEDIA_ARTIST = "media_artist"
        const val EXTRA_MEDIA_TITLE = "media_title"
        const val EXTRA_MANUAL_ID = "manual_automation_id"
        const val EXTRA_MANUAL_BYPASS = "manual_bypass_conditions"
        const val EXTRA_CHAIN_DEPTH = "manual_chain_depth"
        const val ACTION_MODE_END_NOW = "com.tdvorak.nothingmodes.MODE_END_NOW"
        const val ACTION_MODE_PAUSE = "com.tdvorak.nothingmodes.MODE_PAUSE"
        const val ACTION_MODE_PAUSE_ADJUST = "com.tdvorak.nothingmodes.MODE_PAUSE_ADJUST"
        const val ACTION_MODE_PAUSE_SET = "com.tdvorak.nothingmodes.MODE_PAUSE_SET"
        const val ACTION_MODE_STOP = "com.tdvorak.nothingmodes.MODE_STOP"
        const val ACTION_MODE_RESUME = "com.tdvorak.nothingmodes.MODE_RESUME"
        const val EXTRA_PAUSE_INPUT = "pause_input"
        const val EXTRA_PAUSE_DELTA_MINUTES = "pause_delta_minutes"
        const val EXTRA_PAUSE_UNTIL = "pause_until"
        const val EXTRA_PACKAGE_INSTALLED = "package_installed"
        const val EXTRA_PACKAGE_NAME = "package_name"
        const val EXTRA_INTENT_ACTION = "intent_action"
        const val EXTRA_BATTERY_LEVEL = "battery_level"
        const val EXTRA_BATTERY_CHARGING = "battery_charging"
        const val EXTRA_SCREEN_STATE = "screen_state"
        private const val CHANNEL_ID = "automation_engine"
        private const val NOTIFICATION_ID = 1001
        private const val MAX_GATE_RETRIES = 48
    }
}
