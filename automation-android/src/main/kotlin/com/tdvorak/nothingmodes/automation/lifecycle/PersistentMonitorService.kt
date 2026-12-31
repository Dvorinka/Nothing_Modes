package com.tdvorak.nothingmodes.automation.lifecycle

import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.runtime.ActionResult
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.channels.Channel
import com.tdvorak.nothingmodes.engine.runtime.TriggerEvent
import com.tdvorak.nothingmodes.engine.runtime.TriggerEnvelope
import com.tdvorak.nothingmodes.engine.runtime.IntervalSchedule
import com.tdvorak.nothingmodes.engine.runtime.Engine
import com.tdvorak.nothingmodes.strings.R as StringsR
import android.annotation.SuppressLint
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.camera2.CameraManager
import android.os.SystemClock
import android.os.BatteryManager
import android.os.Build
import android.os.IBinder
import android.provider.Telephony
import android.telephony.PhoneStateListener
import android.telephony.TelephonyManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.tdvorak.nothingmodes.automation.R
import com.tdvorak.nothingmodes.capabilities.controllers.UltraDimController
import com.tdvorak.nothingmodes.capabilities.controllers.batteryChargingState
import com.tdvorak.nothingmodes.engine.model.ScreenState
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.model.allTriggers
import com.tdvorak.nothingmodes.engine.runtime.StateProvider
import com.tdvorak.nothingmodes.engine.phone.PhoneNumberFormatter
import com.tdvorak.nothingmodes.shizuku.ShizukuGateway
import com.tdvorak.nothingmodes.shizuku.ShizukuGatewayStatus
import com.tdvorak.nothingmodes.shizuku.ShizukuStatusNotifier
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.util.Locale
import javax.inject.Inject

/**
 * Persistent foreground service that keeps dynamic broadcast receivers
 * registered for continuous monitoring of battery and screen state.
 *
 * Unlike manifest-declared receivers, ACTION_BATTERY_CHANGED and
 * ACTION_SCREEN_ON/OFF require dynamic registration. This service
 * stays alive to maintain those registrations.
 *
 * Start via: context.startForegroundService(Intent(context, PersistentMonitorService::class.java))
 */
@AndroidEntryPoint
class PersistentMonitorService : Service() {
    @Inject lateinit var shizukuGateway: ShizukuGateway

    @Inject lateinit var engine: Engine

    private val intervalRefresh = Channel<Unit>(Channel.CONFLATED)

    @Inject lateinit var store: com.tdvorak.nothingmodes.engine.runtime.AutomationStore

    @Inject lateinit var stateProvider: StateProvider

    private var batteryReceiver: BroadcastReceiver? = null
    private var screenReceiver: BroadcastReceiver? = null
    private var connectivityReceiver: BroadcastReceiver? = null
    private var phoneStateReceiver: BroadcastReceiver? = null
    private var packageReceiver: BroadcastReceiver? = null
    private var intentReceiver: BroadcastReceiver? = null
    private var alarmDismissReceiver: BroadcastReceiver? = null
    private var watchedIntentActions: Set<String> = emptySet()
    private var torchCallback: android.hardware.camera2.CameraManager.TorchCallback? = null
    private var usageStatsMonitor: UsageStatsMonitor? = null
    private var mediaSessionMonitor: MediaSessionMonitor? = null
    private var sensorStateMonitor: SensorStateMonitor? = null
    private var calendarObserver: CalendarObserver? = null
    private var screenshotObserver: ScreenshotObserver? = null
    private var deviceStateMonitor: DeviceStateMonitor? = null
    private var localApiServer: LocalApiServer? = null

    // Last mode-name set rendered into the ongoing notification.
    private var lastPublishedModeNames: List<String> = emptyList()

    // Armed automations with battery-level/charging triggers. Battery
    // broadcasts arrive all day; without a consumer they must not wake the
    // foreground service and repost its notification every few minutes.
    @Volatile private var batteryEventsNeeded: Boolean = true

    // Last observed BatteryManager.EXTRA_PLUGGED value; -1 = not yet seen.
    // Used to emit charger connect/disconnect transitions from the sticky
    // ACTION_BATTERY_CHANGED stream without double-firing.
    private var lastPlugged: Int = -1

    // Receivers and monitors start only after the service is foreground —
    // while they exist, dispatches to AutomationService are always eligible,
    // and their setup work stays out of the FGS-start deadline.
    private var monitorsStarted = false

    // Watches the shared gateway for Shizuku loss — kept service-scoped so
    // the observation outlives the UI.
    private val monitorScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        // Same deadline as AutomationService: super.onCreate() injects on
        // this thread, so promote before it. onStartCommand re-asserts.
        createNotificationChannel()
        if (!promoteToForeground()) {
            Log.w(TAG, "Foreground promotion failed at create; retry in onStartCommand")
        }
        super.onCreate()
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        if (!promoteToForeground()) {
            // A genuinely failed promotion cannot satisfy the FGS deadline.
            // Stop here; the next eligible start retries the monitor.
            Log.w(TAG, "Foreground promotion failed; stopping monitor")
            stopSelf(startId)
            return START_NOT_STICKY
        }
        ensureMonitorsStarted()
        intervalRefresh.trySend(Unit)
        if (intent?.action == ACTION_REFRESH_INTENT_TRIGGERS) refreshIntentTriggers()
        if (intent?.action == ACTION_REFRESH_LOCAL_API) refreshLocalApiServer()
        return START_STICKY
    }

    // A single consumer keeps slow actions from queuing work. Refresh on startup
    // (including sticky restart) and on the store's save/delete service intent.
    private fun watchIntervals() {
        monitorScope.launch(Dispatchers.IO) {
            val schedule = IntervalSchedule()
            val reported = mutableMapOf<AutomationId, Pair<Long, List<ActionResult>>>()
            while (isActive) {
                try {
                    val wait = schedule.nextDelay(SystemClock.elapsedRealtime())
                    val refresh =
                        if (wait == null) intervalRefresh.receive()
                        else withTimeoutOrNull(wait) { intervalRefresh.receive() }
                    if (refresh != null) {
                        val armed = store.armed()
                        schedule.refresh(armed, SystemClock.elapsedRealtime())
                        reported.keys.retainAll(armed.map { it.id }.toSet())
                        continue
                    }
                    val (event, outcomes) = AutomationService.engineMutex.withLock {
                        val now = SystemClock.elapsedRealtime()
                        val tick = TriggerEvent.IntervalElapsed("interval:$now", schedule.due(now))
                        try {
                            val envelope = TriggerEnvelope(tick.eventId, tick, System.currentTimeMillis())
                            tick to engine.onTrigger(envelope)
                        } finally {
                            schedule.completed(tick.due, SystemClock.elapsedRealtime())
                        }
                    }
                    // Controls are enabled by default. Avoid rebuilding and posting
                    // the same notification twice a second for an unchanged routine.
                    val now = SystemClock.elapsedRealtime()
                    val changed = outcomes.filter { outcome ->
                        val id = outcome.automation.id
                        val last = reported[id]
                        if (outcome.isDeactivation) {
                            reported.remove(id)
                            true
                        } else if (last == null || last.second != outcome.results || now - last.first >= 60_000) {
                            reported[id] = now to outcome.results
                            true
                        } else {
                            false
                        }
                    }
                    AutomationService.reportOutcomes(this@PersistentMonitorService, event, changed)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Interval dispatch failed", e)
                    kotlinx.coroutines.delay(5_000)
                    intervalRefresh.trySend(Unit)
                }
            }
        }
    }

    private fun ensureMonitorsStarted() {
        if (monitorsStarted) return
        monitorsStarted = true
        registerReceivers()
        registerTorchCallback()
        startCalendarObserver()
        startScreenshotObserver()
        deviceStateMonitor = DeviceStateMonitor(this).also { it.start() }
        deviceStateMonitor?.let { monitor ->
            sensorStateMonitor = SensorStateMonitor(this, monitor)
        }
        watchIntervals()
        watchShizukuStatus()
        watchActiveModes()
        refreshIntentTriggers()
        refreshLocalApiServer()
        Log.i(TAG, "Persistent monitor started")
    }

    /**
     * Shizuku dies silently across OTAs and idle kills — until now the only
     * evidence was a failed action in the log. The gateway's binder-dead
     * callback refreshes this flow; a loss after access once worked gets a
     * throttled heads-up telling the user to restart Shizuku.
     */
    private fun watchShizukuStatus() {
        monitorScope.launch {
            shizukuGateway.observeStatus().collect { status ->
                if (status == ShizukuGatewayStatus.AUTHORIZED) {
                    ShizukuStatusNotifier.markAuthorized(this@PersistentMonitorService)
                    ShizukuStatusNotifier.cancel(this@PersistentMonitorService)
                } else {
                    ShizukuStatusNotifier.notifyUnavailable(this@PersistentMonitorService)
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    fun refreshLocalApiServer() {
        if (!LocalApiSettings.isEnabled(this)) {
            localApiServer?.stop()
            localApiServer = null
            return
        }
        val port = LocalApiSettings.DEFAULT_PORT
        val token = LocalApiSettings.token(this)
        val current = localApiServer
        if (current != null && current.matches(port, token)) return
        current?.stop()
        localApiServer =
            LocalApiServer(port, token) { request ->
                runBlocking {
                    routeLocalApiRequest(
                        request = request,
                        store = store,
                        stateProvider = stateProvider,
                        dispatchWebhook = { webhook ->
                            val intent =
                                Intent(this@PersistentMonitorService, AutomationService::class.java).apply {
                                    action = AutomationService.ACTION_WEBHOOK
                                    putExtra(AutomationService.EXTRA_WEBHOOK_PATH, webhook.path)
                                    putExtra(AutomationService.EXTRA_WEBHOOK_METHOD, webhook.method)
                                    putExtra(AutomationService.EXTRA_WEBHOOK_BODY, webhook.body)
                                }
                            startForegroundServiceSafely(intent)
                        },
                        dispatchManualRun = { id ->
                            val intent =
                                Intent(this@PersistentMonitorService, AutomationService::class.java).apply {
                                    action = AutomationService.ACTION_MANUAL
                                    putExtra(AutomationService.EXTRA_MANUAL_ID, id.value)
                                }
                            startForegroundServiceSafely(intent)
                        },
                    )
                }
            }.also { it.start() }
    }

    override fun onDestroy() {
        ForegroundServiceTracker.markNotForeground(this)
        localApiServer?.stop()
        localApiServer = null
        unregisterReceivers()
        unregisterTorchCallback()
        unregisterCallStateListener()
        usageStatsMonitor?.stop()
        usageStatsMonitor = null
        mediaSessionMonitor?.stop()
        mediaSessionMonitor = null
        calendarObserver?.stop()
        calendarObserver = null
        screenshotObserver?.stop()
        screenshotObserver = null
        deviceStateMonitor?.stop()
        deviceStateMonitor = null
        sensorStateMonitor?.stop()
        sensorStateMonitor = null
        monitorScope.cancel()
        Log.i(TAG, "Persistent monitor stopped")
        super.onDestroy()
    }

    private fun registerReceivers() {
        // Battery state receiver (ACTION_BATTERY_CHANGED is sticky, must be dynamic)
        batteryReceiver =
            object : BroadcastReceiver() {
                override fun onReceive(
                    context: Context,
                    intent: Intent,
                ) {
                    when (intent.action) {
                        Intent.ACTION_BATTERY_CHANGED -> {
                            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                            val percent = if (level >= 0 && scale > 0) (level * 100) / scale else -1
                            val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1)
                            val source =
                                when (plugged) {
                                    BatteryManager.BATTERY_PLUGGED_AC -> "ac"
                                    BatteryManager.BATTERY_PLUGGED_USB -> "usb"
                                    BatteryManager.BATTERY_PLUGGED_WIRELESS -> "wireless"
                                    BatteryManager.BATTERY_PLUGGED_DOCK -> "dock"
                                    else -> "unknown"
                                }
                            val temperature = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) / 10.0f

                            deviceStateMonitor?.onBatteryChanged(intent)
                            dispatchChargerTransition(context, plugged, source)

                            if (percent >= 0 && batteryEventsNeeded) {
                                val serviceIntent =
                                    Intent(context, AutomationService::class.java).apply {
                                        action = AutomationService.ACTION_BATTERY_CHANGED
                                        putExtra(AutomationService.EXTRA_BATTERY_LEVEL, percent)
                                        putExtra(AutomationService.EXTRA_BATTERY_CHARGING, intent.batteryChargingState() == true)
                                        putExtra(EXTRA_BATTERY_SOURCE, source)
                                        putExtra(EXTRA_BATTERY_TEMP, temperature)
                                    }
                                context.startForegroundServiceSafely(serviceIntent)
                            }
                        }
                    }
                }
            }
        runCatching { registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) }
            .onFailure { Log.e(TAG, "Failed to register battery receiver", it) }

        // Screen state receiver (ACTION_SCREEN_ON/OFF must be dynamic)
        screenReceiver =
            object : BroadcastReceiver() {
                override fun onReceive(
                    context: Context,
                    intent: Intent,
                ) {
                    if (intent.action == Intent.ACTION_USER_PRESENT) {
                        val unlockIntent =
                            Intent(context, AutomationService::class.java).apply {
                                action = AutomationService.ACTION_UNLOCKED
                            }
                        context.startForegroundServiceSafely(unlockIntent)
                        return
                    }
                    val state =
                        when (intent.action) {
                            Intent.ACTION_SCREEN_ON -> ScreenState.ON
                            Intent.ACTION_SCREEN_OFF -> ScreenState.OFF
                            else -> return
                        }
                    // Record the screen-off instant so "screen off for N min"
                    // conditions can evaluate without keeping the service awake.
                    // Prefs file name mirrors AndroidStateProvider.SCREEN_STATE_PREFS.
                    context
                        .getSharedPreferences("nothing_modes_state", Context.MODE_PRIVATE)
                        .edit()
                        .apply {
                            if (state == ScreenState.OFF) {
                                putLong("screen_off_since_ms", System.currentTimeMillis())
                            } else {
                                remove("screen_off_since_ms")
                            }
                            apply()
                        }
                    val serviceIntent =
                        Intent(context, AutomationService::class.java).apply {
                            action = AutomationService.ACTION_SCREEN_STATE
                            putExtra(AutomationService.EXTRA_SCREEN_STATE, state.name)
                        }
                    context.startForegroundServiceSafely(serviceIntent)
                }
            }
        val screenFilter =
            IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_USER_PRESENT)
            }
        runCatching { registerReceiver(screenReceiver, screenFilter) }
            .onFailure { Log.e(TAG, "Failed to register screen receiver", it) }

        // Connectivity (WiFi state/network, Bluetooth adapter + ACL devices).
        // These are implicit broadcasts blocked for manifest-declared receivers
        // since API 26, so they must be registered dynamically here.
        connectivityReceiver = ConnectivityReceiver()
        val connFilter =
            IntentFilter().apply {
                addAction(android.net.wifi.WifiManager.WIFI_STATE_CHANGED_ACTION)
                addAction(android.net.wifi.WifiManager.NETWORK_STATE_CHANGED_ACTION)
                addAction(android.bluetooth.BluetoothAdapter.ACTION_STATE_CHANGED)
                addAction(android.bluetooth.BluetoothDevice.ACTION_ACL_CONNECTED)
                addAction(android.bluetooth.BluetoothDevice.ACTION_ACL_DISCONNECTED)
                addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
            }
        runCatching { registerReceiver(connectivityReceiver, connFilter) }
            .onFailure { Log.e(TAG, "Failed to register connectivity receiver", it) }

        // SMS_RECEIVED is still delivered via broadcast.
        phoneStateReceiver = PhoneStateReceiver()
        val smsFilter =
            IntentFilter().apply {
                addAction(Telephony.Sms.Intents.SMS_RECEIVED_ACTION)
            }
        runCatching { registerReceiver(phoneStateReceiver, smsFilter) }
            .onFailure { Log.e(TAG, "Failed to register SMS receiver", it) }

        // Package installs/removals. Not on the implicit-broadcast ban, but a
        // manifest receiver holds no FGS-start exemption — registered here so
        // the dispatch to AutomationService always lands.
        packageReceiver =
            object : BroadcastReceiver() {
                override fun onReceive(
                    context: Context,
                    intent: Intent,
                ) {
                    val installed =
                        when (intent.action) {
                            Intent.ACTION_PACKAGE_ADDED -> true
                            Intent.ACTION_PACKAGE_REMOVED -> false
                            else -> return
                        }
                    val serviceIntent =
                        Intent(context, AutomationService::class.java).apply {
                            action = AutomationService.ACTION_PACKAGE_CHANGED
                            putExtra(AutomationService.EXTRA_PACKAGE_INSTALLED, installed)
                            intent.data?.schemeSpecificPart?.let {
                                putExtra(AutomationService.EXTRA_PACKAGE_NAME, it)
                            }
                        }
                    context.startForegroundServiceSafely(serviceIntent)
                }
            }
        val pkgFilter =
            IntentFilter().apply {
                addAction(Intent.ACTION_PACKAGE_ADDED)
                addAction(Intent.ACTION_PACKAGE_REMOVED)
                addDataScheme("package")
            }
        runCatching { registerReceiver(packageReceiver, pkgFilter) }
            .onFailure { Log.e(TAG, "Failed to register package receiver", it) }

        // Clock alarm dismissal broadcasts (best-effort across AOSP/Google/Nothing DeskClock).
        val dismissReceiver =
            object : BroadcastReceiver() {
                override fun onReceive(
                    context: Context,
                    intent: Intent,
                ) {
                    val label =
                        intent.getStringExtra("alarm_label")
                            ?: intent.getStringExtra(android.provider.AlarmClock.EXTRA_MESSAGE)
                    val serviceIntent =
                        Intent(context, AutomationService::class.java).apply {
                            action = AutomationService.ACTION_ALARM_DISMISSED
                            if (!label.isNullOrBlank()) {
                                putExtra(AutomationService.EXTRA_ALARM_LABEL, label)
                            }
                        }
                    context.startForegroundServiceSafely(serviceIntent)
                }
            }
        val alarmFilter =
            IntentFilter().apply {
                addAction("com.android.deskclock.ALARM_DISMISS")
                addAction("com.google.android.deskclock.ALARM_DISMISS")
                addAction("com.nothing.clock.ALARM_DISMISS")
                addAction("com.android.deskclock.ALARM_DONE")
            }
        runCatching {
            ContextCompat.registerReceiver(
                this,
                dismissReceiver,
                alarmFilter,
                ContextCompat.RECEIVER_EXPORTED,
            )
        }.onSuccess { alarmDismissReceiver = dismissReceiver }
            .onFailure { Log.e(TAG, "Failed to register alarm dismiss receiver", it) }

        // Call state via TelephonyCallback/PhoneStateListener — more reliable than the
        // ACTION_PHONE_STATE broadcast on modern Android.
        registerCallStateListener()

        // App-foreground polling via UsageStats (no-ops without Usage Access).
        // Besides app-opened triggers, this lets Ultra Dim get out of the way
        // of Play/permission/installer surfaces and user-shielded apps that
        // reject obscured touches, even when an accessibility host is active.
        val appLimitEnforcer = AppLimitEnforcer(this)
        usageStatsMonitor =
            UsageStatsMonitor(
                this,
                onForegroundPackage = { packageName ->
                    UltraDimController.onForegroundPackageChanged(this, packageName)
                },
                onUsageAccessLost = {
                    UltraDimController.setSecureSurfaceHidden(this, false)
                },
                onForegroundPoll = { packageName -> appLimitEnforcer.onForegroundPoll(packageName) },
            ).also { it.start() }

        // Media session (playback / now-playing) monitoring.
        mediaSessionMonitor = MediaSessionMonitor(this).also { it.start() }
    }

    private fun dispatchChargerTransition(
        context: Context,
        plugged: Int,
        source: String,
    ) {
        if (plugged < 0) return
        val previous = lastPlugged
        if (previous == plugged) return
        val serviceIntent =
            Intent(context, AutomationService::class.java).apply {
                action = AutomationService.ACTION_CHARGER
                putExtra(EXTRA_CHARGER_CONNECTED, plugged != 0)
                putExtra(EXTRA_CHARGER_SOURCE, source)
                putExtra(EXTRA_CHARGER_INITIAL, previous == -1)
            }
        if (context.startForegroundServiceSafely(serviceIntent)) lastPlugged = plugged
    }

    private fun unregisterReceivers() {
        batteryReceiver?.let { runCatching { unregisterReceiver(it) } }
        screenReceiver?.let { runCatching { unregisterReceiver(it) } }
        connectivityReceiver?.let { runCatching { unregisterReceiver(it) } }
        phoneStateReceiver?.let { runCatching { unregisterReceiver(it) } }
        packageReceiver?.let { runCatching { unregisterReceiver(it) } }
        intentReceiver?.let { runCatching { unregisterReceiver(it) } }
        alarmDismissReceiver?.let { runCatching { unregisterReceiver(it) } }
        batteryReceiver = null
        screenReceiver = null
        connectivityReceiver = null
        phoneStateReceiver = null
        packageReceiver = null
        intentReceiver = null
        alarmDismissReceiver = null
        watchedIntentActions = emptySet()
    }

    /**
     * Re-reads the armed automations and registers one dynamic receiver for
     * the union of Intent-received trigger actions. Exported: these intents
     * come from other apps (or our own Send broadcast action). An empty set
     * leaves the receiver unregistered.
     */
    private fun refreshIntentTriggers() {
        monitorScope.launch {
            val armedResult = runCatching { store.armed() }
            val armed = armedResult.getOrDefault(emptyList())
            batteryEventsNeeded =
                armedResult.fold(
                    onSuccess = { TriggerDispatch.needsBatteryEvents(it) },
                    onFailure = { true },
                )
            val triggers = armed.flatMap { it.allTriggers + listOfNotNull(it.endTrigger) }
            usageStatsMonitor?.setAutomationDispatchEnabled(
                triggers.any {
                    it is Trigger.AppOpened ||
                        it is Trigger.AppClosed ||
                        it is Trigger.AppBackgroundStarted
                },
            )
            val sensorKeys =
                triggers
                    .mapNotNull { (it as? Trigger.DeviceState)?.key }
                    .filter {
                        it == com.tdvorak.nothingmodes.engine.model.DeviceStateKeys.PROXIMITY ||
                            it == com.tdvorak.nothingmodes.engine.model.DeviceStateKeys.AMBIENT_LIGHT ||
                            it == com.tdvorak.nothingmodes.engine.model.DeviceStateKeys.PRESSURE_HPA ||
                            it == com.tdvorak.nothingmodes.engine.model.DeviceStateKeys.RELATIVE_HUMIDITY
                    }.toSet()
            sensorStateMonitor?.configure(
                sensorKeys,
                triggers.any { it is Trigger.Shake },
            )
            val actions =
                triggers
                    .mapNotNull { (it as? Trigger.IntentReceived)?.action?.trim() }
                    .filter { it.isNotEmpty() }
                    .toSet()
            if (actions == watchedIntentActions) return@launch
            watchedIntentActions = actions
            intentReceiver?.let { runCatching { unregisterReceiver(it) } }
            intentReceiver = null
            if (actions.isEmpty()) return@launch
            val receiver =
                object : BroadcastReceiver() {
                    override fun onReceive(
                        context: Context,
                        intent: Intent,
                    ) {
                        val received = intent.action ?: return
                        val serviceIntent =
                            Intent(context, AutomationService::class.java).apply {
                                action = AutomationService.ACTION_INTENT
                                putExtra(AutomationService.EXTRA_INTENT_ACTION, received)
                            }
                        context.startForegroundServiceSafely(serviceIntent)
                    }
                }
            val filter = IntentFilter()
            actions.forEach { filter.addAction(it) }
            runCatching {
                ContextCompat.registerReceiver(
                    this@PersistentMonitorService,
                    receiver,
                    filter,
                    ContextCompat.RECEIVER_EXPORTED,
                )
            }.onSuccess { intentReceiver = receiver }
                .onFailure { Log.e(TAG, "Failed to register intent-trigger receiver", it) }
        }
    }

    private val phoneStateListeners = mutableMapOf<Int, PhoneStateListener>()

    @Suppress("DEPRECATION")
    @SuppressLint("MissingPermission")
    private fun registerCallStateListener() {
        val subscriptionManager = getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as? android.telephony.SubscriptionManager
        val activeSubs =
            runCatching {
                subscriptionManager?.activeSubscriptionInfoList?.map { it.subscriptionId } ?: emptyList()
            }.getOrElse { emptyList() }

        val subIds = activeSubs.ifEmpty { listOf(-1) }

        for (subId in subIds) {
            val tm =
                if (subId != -1) {
                    (getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager)
                        ?.createForSubscriptionId(subId)
                } else {
                    getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
                } ?: continue

            val region = detectRegion(tm)
            val listener =
                object : PhoneStateListener() {
                    // IDLE arrives with a null number — carry the number that
                    // rang/went off-hook so CALL_ENDED number filters can match.
                    private var lastNumber: String? = null

                    override fun onCallStateChanged(
                        state: Int,
                        incomingNumber: String?,
                    ) {
                        when (state) {
                            TelephonyManager.CALL_STATE_RINGING -> {
                                lastNumber = incomingNumber
                                dispatchPhoneState("ringing", incomingNumber, region)
                            }
                            TelephonyManager.CALL_STATE_OFFHOOK -> {
                                if (!incomingNumber.isNullOrBlank()) lastNumber = incomingNumber
                                dispatchPhoneState("offhook", incomingNumber ?: lastNumber, region)
                            }
                            TelephonyManager.CALL_STATE_IDLE -> {
                                dispatchPhoneState("idle", lastNumber, region)
                                lastNumber = null
                            }
                        }
                    }
                }
            phoneStateListeners[subId] = listener
            runCatching {
                tm.listen(listener, PhoneStateListener.LISTEN_CALL_STATE)
            }.onFailure { Log.e(TAG, "Failed to register PhoneStateListener for sub $subId", it) }
        }
    }

    @Suppress("DEPRECATION")
    private fun unregisterCallStateListener() {
        val subscriptionManager = getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as? android.telephony.SubscriptionManager
        for ((subId, listener) in phoneStateListeners) {
            val tm =
                if (subId != -1) {
                    (getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager)
                        ?.createForSubscriptionId(subId)
                } else {
                    getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
                } ?: continue
            runCatching { tm.listen(listener, PhoneStateListener.LISTEN_NONE) }
        }
        phoneStateListeners.clear()
    }

    private fun dispatchPhoneState(
        state: String,
        number: String?,
        region: String,
    ) {
        val normalized = number?.takeIf { it.isNotBlank() }?.let { PhoneNumberFormatter.formatToE164(it, region) ?: it }
        Log.d(TAG, "Call state callback: $state number=$normalized")
        val serviceIntent =
            Intent(this, AutomationService::class.java).apply {
                action = AutomationService.ACTION_PHONE_STATE
                putExtra(PhoneStateReceiver.EXTRA_PHONE_STATE, state)
                putExtra(PhoneStateReceiver.EXTRA_PHONE_NUMBER, normalized ?: "")
            }
        startForegroundServiceSafely(serviceIntent)
    }

    private fun detectRegion(tm: TelephonyManager): String =
        tm.simCountryIso.uppercase().ifBlank {
            tm.networkCountryIso.uppercase().ifBlank {
                Locale.getDefault().country
            }
        }

    private var lastTorchState: Boolean? = null

    private fun registerTorchCallback() {
        val cm = getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return
        val cb =
            object : CameraManager.TorchCallback() {
                override fun onTorchModeChanged(
                    cameraId: String,
                    enabled: Boolean,
                ) {
                    if (lastTorchState != null && lastTorchState == enabled) return
                    lastTorchState = enabled
                    val intent =
                        Intent(this@PersistentMonitorService, AutomationService::class.java).apply {
                            action = AutomationService.ACTION_TORCH_STATE
                            putExtra(EXTRA_TORCH_STATE, enabled)
                        }
                    this@PersistentMonitorService.startForegroundServiceSafely(intent)
                }
            }
        torchCallback = cb
        runCatching { cm.registerTorchCallback(ContextCompat.getMainExecutor(this), cb) }
    }

    private fun unregisterTorchCallback() {
        val cm = getSystemService(Context.CAMERA_SERVICE) as? CameraManager
        torchCallback?.let { cb ->
            runCatching { cm?.unregisterTorchCallback(cb) }
        }
        torchCallback = null
        lastTorchState = null
    }

    private fun startCalendarObserver() {
        calendarObserver =
            CalendarObserver(this) { event ->
                val intent =
                    Intent(this, AutomationService::class.java).apply {
                        action = AutomationService.ACTION_CALENDAR_EVENT
                        putExtra(EXTRA_CAL_DIRECTION, event.direction.name)
                        putExtra(EXTRA_CAL_TITLE, event.title)
                        putExtra(EXTRA_CAL_ID, event.calendarId)
                        putExtra(EXTRA_CAL_EVENT_ID, event.calendarEventId ?: -1L)
                    }
                startForegroundServiceSafely(intent)
            }.also { it.start() }
    }

    private fun startScreenshotObserver() {
        screenshotObserver =
            ScreenshotObserver(this) {
                val intent =
                    Intent(this, AutomationService::class.java).apply {
                        action = AutomationService.ACTION_SCREENSHOT_TAKEN
                    }
                startForegroundServiceSafely(intent)
            }.also { it.start() }
    }

    private fun promoteToForeground(): Boolean =
        ForegroundServicePromoter.promoteSpecialUse(this, NOTIFICATION_ID, buildNotification())

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel =
                android.app
                    .NotificationChannel(
                        CHANNEL_ID,
                        getString(StringsR.string.svc_channel_triggers),
                        android.app.NotificationManager.IMPORTANCE_LOW,
                    ).apply {
                        description = getString(StringsR.string.svc_channel_triggers_desc)
                    }
            getSystemService(android.app.NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(activeNames: List<String> = emptyList()): android.app.Notification {
        val openApp =
            packageManager.getLaunchIntentForPackage(packageName)?.let { intent ->
                android.app.PendingIntent.getActivity(
                    this,
                    0,
                    intent,
                    android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
                )
            }
        // Active modes ride the ongoing notification — the same surface Wear
        // OS mirrors onto paired watches, the only standard wearable sync a
        // plain Android app gets (#77).
        val text =
            when {
                activeNames.isEmpty() -> getString(StringsR.string.svc_watching_triggers)
                activeNames.size == 1 -> getString(StringsR.string.svc_mode_active, activeNames.single())
                else -> getString(StringsR.string.svc_modes_active_more, activeNames.first(), activeNames.size - 1)
            }
        return NotificationCompat
            .Builder(this, CHANNEL_ID)
            .setContentTitle(getString(StringsR.string.app_name))
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_notification)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .apply { openApp?.let { setContentIntent(it) } }
            .build()
    }

    /** Follows active-mode names into the ongoing notification. */
    private fun watchActiveModes() {
        monitorScope.launch {
            com.tdvorak.nothingmodes.engine.runtime.ActiveModeState.activeNames.collect { names ->
                if (names != lastPublishedModeNames) {
                    lastPublishedModeNames = names
                    runCatching {
                        val nm = getSystemService(android.app.NotificationManager::class.java)
                        nm?.notify(NOTIFICATION_ID, buildNotification(names))
                    }
                }
            }
        }
    }

    companion object {
        private const val TAG = "PersistentMonitor"
        const val ACTION_REFRESH_INTENT_TRIGGERS = "com.tdvorak.nothingmodes.REFRESH_INTENT_TRIGGERS"
        const val ACTION_REFRESH_LOCAL_API = "com.tdvorak.nothingmodes.REFRESH_LOCAL_API"
        const val CHANNEL_ID = "persistent_monitor"
        private const val NOTIFICATION_ID = 1002
        const val EXTRA_BATTERY_SOURCE = "battery_source"
        const val EXTRA_BATTERY_TEMP = "battery_temp"
        const val EXTRA_CHARGER_CONNECTED = "charger_connected"
        const val EXTRA_CHARGER_SOURCE = "charger_source"
        const val EXTRA_CHARGER_INITIAL = "charger_initial"
        const val EXTRA_CAL_DIRECTION = "cal_direction"
        const val EXTRA_CAL_TITLE = "cal_title"
        const val EXTRA_CAL_ID = "cal_id"
        const val EXTRA_CAL_EVENT_ID = "cal_event_id"
        const val EXTRA_TORCH_STATE = "torch_state"
    }
}
