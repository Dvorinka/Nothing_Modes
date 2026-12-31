package com.tdvorak.nothingmodes.capabilities.controllers

import com.tdvorak.nothingmodes.strings.R as StringsR
import android.annotation.SuppressLint
import android.app.ActivityManager
import android.app.KeyguardManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.bluetooth.BluetoothDevice
import android.media.AudioAttributes
import android.media.AudioManager
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.VibratorManager
import android.provider.AlarmClock
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.tdvorak.nothingmodes.capabilities.CapabilityDetector
import com.tdvorak.nothingmodes.capabilities.PendingUnlockStore
import com.tdvorak.nothingmodes.device.DeviceTools
import com.tdvorak.nothingmodes.engine.model.targetsApp
import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.ActionErrorPolicy
import com.tdvorak.nothingmodes.engine.model.AodMode
import com.tdvorak.nothingmodes.engine.model.AodSchedule
import com.tdvorak.nothingmodes.engine.model.AppTarget
import com.tdvorak.nothingmodes.engine.model.ClockSection
import com.tdvorak.nothingmodes.engine.model.HttpMethod
import com.tdvorak.nothingmodes.engine.model.IntentExtraType
import com.tdvorak.nothingmodes.engine.model.IntentTarget
import com.tdvorak.nothingmodes.engine.model.MediaCommand
import com.tdvorak.nothingmodes.engine.model.NothingFeatures
import com.tdvorak.nothingmodes.engine.model.PrivacySensor
import com.tdvorak.nothingmodes.engine.model.ScreenOrientation
import com.tdvorak.nothingmodes.engine.model.SettingNamespace
import com.tdvorak.nothingmodes.engine.model.SpeechStream
import com.tdvorak.nothingmodes.engine.model.affectedSettings
import com.tdvorak.nothingmodes.engine.model.SettingsScreen
import com.tdvorak.nothingmodes.engine.model.isGlyphAction
import com.tdvorak.nothingmodes.engine.runtime.ActionExecutor
import com.tdvorak.nothingmodes.engine.runtime.ActionResult
import com.tdvorak.nothingmodes.engine.runtime.ActiveNotifications
import com.tdvorak.nothingmodes.engine.runtime.FeatureFlags
import com.tdvorak.nothingmodes.engine.runtime.FireContext
import com.tdvorak.nothingmodes.engine.runtime.StateProvider
import com.tdvorak.nothingmodes.engine.runtime.TemplateSubstitutor
import com.tdvorak.nothingmodes.engine.runtime.VariableStore
import com.tdvorak.nothingmodes.engine.runtime.JsonPath
import com.tdvorak.nothingmodes.engine.runtime.isFailure
import com.tdvorak.nothingmodes.engine.runtime.substitutePayload
import com.tdvorak.nothingmodes.nothing.GlyphPreflight
import com.tdvorak.nothingmodes.nothing.GlyphPresets
import com.tdvorak.nothingmodes.nothing.NothingGlyphMatrixProvider
import com.tdvorak.nothingmodes.nothing.NothingGlyphProvider
import com.tdvorak.nothingmodes.shizuku.PrivilegedShell
import com.tdvorak.nothingmodes.shizuku.PrivilegedShellFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/**
 * Runs a privileged shell command, retrying once when Shizuku's inner job
 * reports a transient cancellation while the caller is still active. A real
 * cancellation of the calling coroutine propagates immediately.
 */
internal suspend fun executeShellWithRetry(
    shell: PrivilegedShell,
    command: List<String>,
    onTransportFailure: () -> Unit,
): ActionResult {
    var retried = false
    while (true) {
        try {
            val result = shell.run(command, priority = 0, timeoutMillis = 10_000)
            return if (result.successful) {
                ActionResult.Success
            } else {
                ActionResult.Failure("exit=${result.exitCode} stderr=${result.stderrText.take(200)}")
            }
        } catch (e: CancellationException) {
            currentCoroutineContext().ensureActive()
            if (!retried) {
                retried = true
                continue
            }
            onTransportFailure()
            return ActionResult.Failure(e.message ?: "shell command failed")
        } catch (e: Exception) {
            if (!retried && e.message == "Job was cancelled") {
                retried = true
                continue
            }
            onTransportFailure()
            return ActionResult.Failure(e.message ?: "shell command failed")
        }
    }
}

/**
 * Real ActionExecutor that maps typed actions to Android API controllers.
 * Shizuku-required actions (WiFi, Bluetooth, MobileData, WriteSetting) are
 * delegated to PrivilegedShell when available.
 * Glyph actions use NothingGlyphProvider / NothingGlyphMatrixProvider.
 */
class RealActionExecutor(
    private val context: Context,
    private val brightness: BrightnessController,
    private val extraDim: ExtraDimController,
    private val dnd: DndController,
    private val volume: VolumeController,
    private val screenTimeout: ScreenTimeoutController,
    private val wallpaper: WallpaperController,
    private val darkMode: DarkModeController,
    private val ringer: RingerController,
    private val shellFactory: PrivilegedShellFactory? = null,
    private val glyphProvider: NothingGlyphProvider? = null,
    private val glyphMatrixProvider: NothingGlyphMatrixProvider? = null,
    private val pendingUnlockStore: PendingUnlockStore? = null,
    private val lockedWriteStore: PendingUnlockStore? = null,
    /** Fires a manual run of another automation by id — injected from
     *  automation-android where the engine/service is visible. */
    private val modeRunner: (suspend (String, Int) -> ActionResult)? = null,
    /** Enables/disables another automation by id. */
    private val modeEnabler: (suspend (String, Boolean) -> ActionResult)? = null,
    private val variableStore: VariableStore? = null,
    private val stateProvider: StateProvider? = null,
    private val platform: PlatformAdapter = PlatformAdapters.current(),
) : ActionExecutor {
    override suspend fun execute(
        action: Action,
        context: FireContext,
    ): ActionResult {
        // Glyph pre-flight: when the lights can't be driven (no hardware, or
        // another toy owns them), fail honestly and remind the user once —
        // never pretend a glyph action landed.
        if (action.isGlyphAction || action is Action.GlyphTurnOff) {
            val problem = GlyphPreflight.check(this.context)
            if (problem != null) {
                GlyphPreflight.notifyIfNeeded(this.context, problem)
                return ActionResult.Failure("glyph: ${GlyphPreflight.message(problem)}")
            }
            if (!ensureForAction(action)) {
                return ActionResult.Failure("glyph service not connected")
            }
        }
        val result = dispatch(action, context)
        fenceLockedWrite(action, context, result)
        return result
    }

    private suspend fun dispatch(
        action: Action,
        context: FireContext,
    ): ActionResult =
        when (action) {
            is Action.SetDnd -> dnd.setDnd(action.mode).toActionResult()
            is Action.SetDarkMode -> darkMode.setDarkMode(action.mode).toActionResult()
            is Action.SetBrightness -> brightness.setBrightness(action.level).toActionResult()
            is Action.SetAutoBrightness -> brightness.setAutoBrightness(action.on).toActionResult()
            is Action.SetExtraDim -> setExtraDim(action.on)
            is Action.SetUltraDim -> setUltraDim(action.percent)
            is Action.SetScreenTimeout -> screenTimeout.setScreenTimeout(action.timeoutMs).toActionResult()
            is Action.SetWallpaper -> wallpaper.setWallpaper(action.uri, action.which).toActionResult()
            is Action.SetVolume -> {
                val results =
                    action.volumes.map { (stream, level) ->
                        volume.setVolume(stream, level)
                    }
                when {
                    results.all { it == ControllerResult.Success } -> ActionResult.Success
                    else ->
                        results
                            .filterIsInstance<ControllerResult.Failure>()
                            .firstOrNull()
                            ?.let { ActionResult.Failure(it.reason) }
                            ?: ActionResult.Failure("volume failed")
                }
            }
            is Action.SetRinger -> ringer.setRinger(action.mode).toActionResult()
            is Action.Vibrate -> vibrate(action.durationMs)
            is Action.CopyText -> copyText(expandTemplates(action.text, context))
            is Action.TextTransform -> textTransform(expandTemplates(action.input, context), action.transform)
            is Action.AppPair -> appPair(action.firstPackage, action.secondPackage, action.restore)
            is Action.HomeShortcut -> homeShortcut()
            is Action.QsTile -> qsTile()
            is Action.DndExceptions -> dndExceptions()
            is Action.AppUsageLimits -> appUsageLimits()
            is Action.PeriodicCleanup -> periodicCleanup(action)
            is Action.OcrText -> ocrText()
            is Action.SetVariable -> {
                val store = variableStore
                val name = action.name.trim()
                when {
                    store == null -> ActionResult.Unsupported
                    name.isEmpty() -> ActionResult.Failure("variable name is empty")
                    else -> {
                        store.set(name, expandTemplates(action.value, context))
                        ActionResult.Success
                    }
                }
            }
            is Action.JsonExtract -> jsonExtract(action, context)
            is Action.WithPolicy -> {
                val waitMs = action.delayMs.coerceIn(0, 300_000)
                if (waitMs > 0) delay(waitMs)
                var result = execute(action.action, context)
                if (action.onError == ActionErrorPolicy.RETRY_ONCE && result.isFailure()) {
                    delay(300)
                    result = execute(action.action, context)
                }
                result
            }
            is Action.LaunchApp -> {
                val results = action.packages.map { launchApp(it, action, context) }
                when {
                    results.isEmpty() -> ActionResult.Success
                    results.all { it == ActionResult.Success } -> ActionResult.Success
                    results.none { it is ActionResult.Failure } &&
                        results.any { it is ActionResult.DeferredUntilUnlock } -> ActionResult.DeferredUntilUnlock
                    else ->
                        results.filterIsInstance<ActionResult.Failure>().firstOrNull()
                            ?: ActionResult.Failure("launch app failed")
                }
            }
            is Action.OpenUrl -> openUrl(action, context)
            is Action.OpenSettingsScreen -> openSettings(action.screen, action.pkg, action, context)
            is Action.ShowNotification ->
                showNotification(
                    action.copy(
                        title = expandTemplates(action.title, context),
                        text = expandTemplates(action.text, context),
                    ),
                )
            is Action.Wait -> {
                val capped = action.durationMs.coerceIn(0, 300_000)
                if (capped <= 0) {
                    ActionResult.Success
                } else {
                    delay(capped)
                    ActionResult.Success
                }
            }
            // Shizuku-required actions (with public-API fallbacks where possible)
            is Action.SetWifi -> setWifi(action.on, action, context)
            is Action.SetBluetooth -> setBluetooth(action.on, action, context)
            is Action.ConnectBluetoothDevice -> connectBluetoothDevice(action)
            is Action.DisconnectBluetoothDevice -> disconnectBluetoothDevice(action)
            is Action.ForgetBluetoothDevice -> forgetBluetoothDevice(action)
            is Action.SetMobileData ->
                shellOrPanel(
                    mobileDataCommand(action.on),
                    connectivityPanel(),
                    action,
                    context,
                    verify = { verifyMobileData(action.on) },
                    legacyCommand = legacyMobileDataCommand(action.on),
                )
            is Action.WriteSetting -> writeSetting(action)

            // Flashlight
            is Action.SetFlashlight -> setFlashlight(action.on)

            // Glyph light stripe
            is Action.SetGlyph -> setGlyph(action.on, action.channels)

            // Glyph Matrix
            is Action.SetGlyphMatrix -> setGlyphMatrix(action.colors?.toIntArray(), action.restore)

            // Advanced Glyph actions
            is Action.GlyphAnimate -> glyphAnimate(action)
            is Action.GlyphProgress -> glyphProgress(action.progress, action.reverse)
            is Action.GlyphText -> glyphText(action.copy(text = expandTemplates(action.text, context)))
            is Action.GlyphScrollingText -> glyphScrollingText(action.copy(text = expandTemplates(action.text, context)))
            is Action.GlyphPreset -> runGlyphPreset(action.preset)
            is Action.GlyphIcon -> glyphIcon(action.name)
            is Action.GlyphNumber -> glyphNumber(action.number)
            is Action.GlyphCountdown -> glyphCountdown(action.seconds)
            is Action.GlyphMusic -> glyphMusic(action.style)
            is Action.GlyphTurnOff -> glyphTurnOff()
            is Action.SetGlyphInterface -> setGlyphInterface(action.on)

            // System settings toggles (Phase 4)
            is Action.SetAutoRotate -> setAutoRotate(action.on)
            is Action.SetBatterySaver ->
                shellOrPanel(
                    batterySaverCommand(action.on),
                    Settings.ACTION_BATTERY_SAVER_SETTINGS,
                    action,
                    context,
                    verify = {
                        verifySettingIs("global", "low_power", if (action.on) "1" else "0")
                    },
                )
            is Action.SetAirplaneMode -> setAirplaneMode(action.on, action, context)
            is Action.SetDataSaver ->
                shellOrPanel(
                    dataSaverCommand(action.on),
                    // Not a public Settings constant; resolves on most skins.
                    "android.settings.DATA_SAVER_SETTINGS",
                    action,
                    context,
                    verify = {
                        verifyShell(listOf("cmd", "netpolicy", "get", "restrict-background")) {
                            it.contains("enabled") == action.on
                        }
                    },
                )
            is Action.SetHotspot -> setHotspot(action.on, action, context)
            is Action.SetNfc -> {
                // `svc nfc` is killed outright on Nothing OS — and it exits 0
                // anyway, so Success alone proves nothing. Verify the adapter
                // state; anything that didn't land falls through to the panel.
                val r = executeShell(nfcCommand(action.on))
                val applied =
                    r is ActionResult.Success &&
                        AndroidSettingReader(this.context).read("nfc_enabled") == action.on.toString()
                if (applied) r else openPanel(Settings.ACTION_NFC_SETTINGS, action, context)
            }
            is Action.SetRefreshRate -> setRefreshRate(action.hz, action, context)
            is Action.SetScreenRotation -> setScreenRotation(action.orientation)
            is Action.MediaControl -> mediaControl(action.command)

            // Extended actions (Phase 5)
            is Action.SendSms -> sendSms(action.number, expandTemplates(context.substitutePayload(action.text), context))
            is Action.LockScreen -> if (action.force) lockScreen() else ActionResult.Failure("Detected: may not work on this device")
            is Action.SetLocationMode -> setLocationMode(action.mode, action, context)
            is Action.SetAutoSync -> setAutoSync(action.on, action, context)
            is Action.ClearNotifications -> clearNotifications()
            is Action.SetAlwaysOnDisplay ->
                shellAllOrPanel(
                    aodCommands(action),
                    Settings.ACTION_DISPLAY_SETTINGS,
                    action,
                    context,
                )
            is Action.SetStayAwake ->
                shellOrPanel(
                    stayAwakeCommand(action.on),
                    Settings.ACTION_DISPLAY_SETTINGS,
                    action,
                    context,
                )
            is Action.TakeScreenshot -> if (action.force) takeScreenshot() else ActionResult.Failure("Detected: may not work on this device")

            // Settings & clock batch
            is Action.SetFontScale -> setFontScale(action.scale)
            is Action.SetNightLight -> setNightLight(action, context)
            is Action.SetColorInversion ->
                shellOrPanel(
                    secureToggleCommand("accessibility_display_inversion_enabled", action.on),
                    Settings.ACTION_ACCESSIBILITY_SETTINGS,
                    action,
                    context,
                )
            is Action.SetDaltonizer ->
                shellOrPanel(
                    secureToggleCommand("accessibility_display_daltonizer_enabled", action.on),
                    Settings.ACTION_ACCESSIBILITY_SETTINGS,
                    action,
                    context,
                )
            is Action.SetSensorPrivacy -> setSensorPrivacy(action, context)
            is Action.SetOneHandedMode ->
                shellOrPanel(
                    secureToggleCommand("one_handed_mode_enabled", action.on),
                    Settings.ACTION_DISPLAY_SETTINGS,
                    action,
                    context,
                )
            is Action.SetNothingFeature -> setNothingFeature(action, context)
            is Action.SetAlarm -> setAlarm(action, context)
            is Action.SetTimer -> setTimerAction(action, context)
            is Action.OpenClock -> openClock(action, context)
            is Action.HttpRequest ->
                httpRequest(
                    action.copy(
                        url = expandTemplates(action.url, context),
                        body = expandTemplates(action.body, context),
                        headers = expandTemplates(action.headers, context),
                    ),
                )
            is Action.ShellCommand -> executeShell(listOf("sh", "-c", action.command))
            is Action.ShowToast -> showToast(expandTemplates(context.substitutePayload(action.message), context))
            is Action.SpeakText -> speakText(expandTemplates(context.substitutePayload(action.text), context), action)
            is Action.RunMode ->
                when {
                    action.automationId == context.automationId.value -> ActionResult.Failure("an automation cannot run itself")
                    action.automationId.isBlank() -> ActionResult.Failure("no automation selected")
                    context.chainDepth >= MAX_AUTOMATION_CHAIN_DEPTH -> ActionResult.Failure("automation chain depth limit reached")
                    else ->
                        modeRunner?.invoke(action.automationId, context.chainDepth + 1)
                            ?: ActionResult.Failure("automation runner unavailable")
                }
            is Action.SetModeEnabled ->
                if (action.automationId.isBlank()) {
                    ActionResult.Failure("no automation selected")
                } else {
                    modeEnabler?.invoke(action.automationId, action.enabled) ?: ActionResult.Failure("automation control unavailable")
                }
            is Action.RejectCall -> executeShell(listOf("input", "keyevent", "6"))
            is Action.SpeakerPhone -> speakerPhone(action.on)
            is Action.ForceStopApp -> forceStop(action.packageName)
            is Action.ExpandStatusBar -> executeShell(listOf("cmd", "statusbar", "expand-notifications"))
            is Action.SendBroadcast -> sendBroadcastIntent(action, context)
            is Action.Conditional ->
                // The engine evaluates and unwraps gates before dispatch. If a
                // wrapper reaches the executor directly there is no trusted state
                // here to evaluate it against, so fail closed rather than apply.
                ActionResult.Skipped
            is Action.Group -> {
                val results = mutableListOf<ActionResult>()
                val passes = action.repeat.coerceIn(1, 20)
                // The engine holds its lock while actions run, so all pauses
                // together get the same 5-minute budget as one Wait.
                val gap = action.repeatIntervalMs.coerceIn(0, 300_000L / (passes - 1).coerceAtLeast(1))
                for (pass in 0 until passes) {
                    if (pass > 0) delay(gap)
                    action.actions.mapTo(results) { execute(it, context) }
                }
                when {
                    results.isEmpty() -> ActionResult.Success
                    results.all { it is ActionResult.Success } -> ActionResult.Success
                    results.none { it is ActionResult.Failure } &&
                        results.any { it is ActionResult.DeferredUntilUnlock } -> ActionResult.DeferredUntilUnlock
                    else ->
                        results.filterIsInstance<ActionResult.Failure>().firstOrNull()
                            ?: ActionResult.Failure("group failed")
                }
            }
        }

    // --- Shizuku shell actions ---

    private suspend fun forceStop(pkg: String): ActionResult {
        if (!AppTarget.canForceStop(pkg, context.packageName)) return ActionResult.Failure("Invalid or protected app")
        if (shellFactory?.resolve() == null) return ActionResult.ShizukuRequired
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val launcher = context.packageManager.resolveActivity(home, android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)
        val keyboard = android.provider.Settings.Secure.getString(
            context.contentResolver,
            android.provider.Settings.Secure.DEFAULT_INPUT_METHOD,
        )?.substringBefore('/')
        val dialer = context.getSystemService(android.telecom.TelecomManager::class.java)?.defaultDialerPackage
        if (pkg == launcher?.activityInfo?.packageName || pkg == keyboard || pkg == dialer) {
            return ActionResult.Failure("Protected default app")
        }

        // The app may be invisible to PackageManager. Check the exact package as
        // shell, constrain the user, and reject reserved Android and shared core UIDs.
        val user = android.os.Process.myUid() / 100_000
        val packages = executeShellRead(listOf("pm", "list", "packages", "-U", "--user", user.toString(), pkg))
            ?: return ActionResult.Failure("Could not check installed package")
        if (!ForceStopCheck.allowedUid(packages, pkg, user)) {
            return ActionResult.Failure("Package missing or protected")
        }
        val result = executeShell(listOf("am", "force-stop", "--user", user.toString(), pkg))
        if (result != ActionResult.Success) return result
        // am may exit zero when Android refuses to stop a protected app.
        val state = executeShellRead(listOf("dumpsys", "package", pkg))
        return if (ForceStopCheck.stopped(state, user)) ActionResult.Success
        else ActionResult.Failure("Android did not confirm the stopped state")
    }

    private suspend fun executeShell(command: List<String>): ActionResult {
        val sh = shellFactory?.resolve() ?: return ActionResult.ShizukuRequired
        return executeShellWithRetry(sh, command) {
            // Transport-level failure (UserService died, bind timed out,
            // grant lost) — Shizuku is authorized-but-broken, which
            // resolve() can't see. Surface it; throttled internally.
            com.tdvorak.nothingmodes.shizuku.ShizukuStatusNotifier.notifyUnavailable(this.context)
        }
    }

    /** Trimmed stdout of a shell read; null when the shell or command fails. */
    private suspend fun executeShellRead(command: List<String>): String? {
        val sh = shellFactory?.resolve() ?: return null
        return try {
            val result = sh.run(command, priority = 0, timeoutMillis = 10_000)
            if (result.successful) result.stdoutText.trim() else null
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Post-write read-back: polls the shell until the read matches or the
     * attempts run out. Returns true = confirmed applied, false = confirmed
     * NOT applied, null = never got a readable answer (trust the write).
     *
     * Nothing OS 5.0 drops shell commands in a way that still exits 0 while
     * changing nothing (`svc data` does exactly this) — exit codes alone lie.
     */
    private suspend fun verifyShell(
        readCommand: List<String>,
        matches: (String) -> Boolean,
    ): Boolean? {
        var readable = false
        repeat(VERIFY_ATTEMPTS) {
            delay(VERIFY_SETTLE_MS)
            val out = executeShellRead(readCommand)
            if (out != null) {
                readable = true
                if (matches(out)) return true
            }
        }
        return if (readable) false else null
    }

    private suspend fun verifySettingIs(
        namespace: String,
        key: String,
        expected: String,
    ): Boolean? =
        verifyShell(listOf("settings", "get", namespace, key)) { it == expected }

    /**
     * Nothing OS 5.0 decoupled `global.mobile_data` from the real switch —
     * it stayed 1 while `cmd phone data disable` dropped the radio. The
     * authoritative read is TelephonyRegistry's per-sub `mIsDataEnabled`:
     * enable is confirmed when any sub reports true, disable when none do.
     * No parseable lines → null → trust the write.
     */
    private suspend fun verifyMobileData(on: Boolean): Boolean? {
        val state = Regex("mIsDataEnabled=(\\w+)")
        var sawAny = false
        repeat(VERIFY_ATTEMPTS) {
            delay(VERIFY_SETTLE_MS)
            val out = executeShellRead(listOf("dumpsys", "telephony.registry"))
            if (out != null) {
                val states =
                    state.findAll(out).map { it.groupValues[1] == "true" }.toList()
                if (states.isNotEmpty()) {
                    sawAny = true
                    if (if (on) states.any { it } else states.none { it }) return true
                }
            }
        }
        return if (sawAny) false else null
    }

    /**
     * Radio state from `cmd wifi status` — the authoritative read. Nothing OS
     * 5.0 can decouple `global.wifi_on` the same way it did `mobile_data`,
     * so the settings key is only the fallback when status is unreadable.
     * Saw state but never the wanted one → false → panel.
     */
    private suspend fun verifyWifiIs(on: Boolean): Boolean? {
        var sawState = false
        repeat(VERIFY_ATTEMPTS) {
            delay(VERIFY_SETTLE_MS)
            val out = executeShellRead(listOf("cmd", "wifi", "status"))
            val state = out?.let { WIFI_STATUS_RE.find(it)?.groupValues?.get(1) }
            if (state != null) {
                sawState = true
                if (state.equals("enabled", ignoreCase = true) == on) return true
            }
        }
        if (sawState) return false
        return verifySettingIs("global", "wifi_on", if (on) "1" else "0")
    }

    /**
     * Try the privileged shell first; when Shizuku isn't available, open the
     * relevant system panel/settings page so the user can finish the toggle.
     * Beats a dead "Shizuku required" on unprivileged phones.
     *
     * [verify] is a post-write read-back: when it confirms the state did NOT
     * change (vendor silently dropped the command), degrade to the panel
     * instead of reporting a fake Success.
     */
    private suspend fun shellOrPanel(
        command: List<String>,
        panelAction: String,
        source: Action,
        ctx: FireContext,
        verify: (suspend () -> Boolean?)? = null,
        legacyCommand: List<String>? = null,
    ): ActionResult {
        var shellResult = executeShell(command)
        if (shellResult is ActionResult.ShizukuRequired) {
            return openPanel(panelAction, source, ctx)
        }
        // Pre-5.0 fallback: on Nothing OS 4.1 the `svc` family was the working
        // path, so if the `cmd` replacement errors out, try the legacy command
        // before giving up. Verification still applies — a legacy command that
        // exits 0 without applying (e.g. `svc data` on 5.0) lands on the panel.
        if (shellResult is ActionResult.Failure && legacyCommand != null) {
            shellResult = executeShell(legacyCommand)
        }
        if (shellResult is ActionResult.Success && verify?.invoke() == false) {
            // A write that exits 0 but didn't apply gets one legacy shot
            // before the panel — `cmd wifi` could go the way of `svc data`.
            if (legacyCommand != null) {
                val legacyResult = executeShell(legacyCommand)
                if (legacyResult is ActionResult.Success && verify.invoke() != false) {
                    return legacyResult
                }
            }
            return openPanel(panelAction, source, ctx)
        }
        return shellResult
    }

    private suspend fun shellAllOrPanel(
        commands: List<List<String>>,
        panelAction: String,
        source: Action,
        ctx: FireContext,
    ): ActionResult {
        val results = commands.map { executeShell(it) }
        if (results.all { it == ActionResult.Success }) return ActionResult.Success
        if (results.any { it is ActionResult.ShizukuRequired }) return openPanel(panelAction, source, ctx)
        return results.firstOrNull { it is ActionResult.Failure }
            ?: ActionResult.Failure("shell command failed")
    }

    /**
     * Queue the action for re-execution on unlock when the screen can't show
     * UI right now. Returns null when launching is possible — the caller then
     * proceeds with the normal startActivity path.
     *
     * Activities launched from a background service on a locked screen are
     * silently dropped by background-activity-launch restrictions; deferring
     * makes sure the action still runs once the user unlocks the device.
     */
    private fun deferIfLocked(
        source: Action,
        ctx: FireContext,
    ): ActionResult? {
        if (canShowUi()) return null
        // Periodic UI actions retry on the next tick. Never replay a queue of
        // launches after unlock, especially if the rule has since been deleted.
        if (ctx.eventId.startsWith("interval:")) return ActionResult.Skipped
        val store = pendingUnlockStore ?: return null
        store.enqueue(ctx.automationId, source)
        return ActionResult.DeferredUntilUnlock
    }

    /**
     * True when an activity we launch would actually be seen: the keyguard is
     * open, or one of our activities is already visible in front of it.
     */
    private fun canShowUi(): Boolean {
        val km = context.getSystemService(KeyguardManager::class.java)
        if (km?.isDeviceLocked != true) return true
        return appInForeground()
    }

    /** Own-process foreground check — our foreground services don't count. */
    private fun appInForeground(): Boolean {
        val am = context.getSystemService(ActivityManager::class.java) ?: return false
        val processes = runCatching { am.runningAppProcesses }.getOrNull() ?: return false
        return processes.any {
            it.processName == context.packageName &&
                it.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
        }
    }

    /** Open a system settings page/panel; returns NeedsUserAction on success. */
    private fun openPanel(
        action: String,
        source: Action,
        ctx: FireContext,
    ): ActionResult {
        deferIfLocked(source, ctx)?.let { return it }
        return try {
            context.startActivity(
                Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            ActionResult.NeedsUserAction
        } catch (e: Exception) {
            ActionResult.ShizukuRequired
        }
    }

    /** Internet connectivity panel (API 29+); falls back to Wi-Fi settings. */
    private fun connectivityPanel(): String =
        if (Build.VERSION.SDK_INT >= 29) {
            Settings.Panel.ACTION_INTERNET_CONNECTIVITY
        } else {
            Settings.ACTION_WIFI_SETTINGS
        }

    private fun wifiCommand(on: Boolean) = platform.wifiCommand(on)

    /**
     * Hotspot via the Shizuku user service (uid 2000), which invokes
     * WifiManager.startTetheredHotspot(null)/stopSoftAp on the device's persisted
     * AP config. `settings put global wifi_ap_state` is a legacy state mirror —
     * writing it returns exit 0 but never touches the AP. Without Shizuku the
     * tether settings panel is opened for manual toggling.
     */
    private suspend fun setHotspot(
        on: Boolean,
        source: Action,
        ctx: FireContext,
    ): ActionResult {
        val sh = shellFactory?.resolve()
            ?: return openPanel("android.settings.TETHER_SETTINGS", source, ctx)
        val result =
            try {
                sh.setWifiTethered(on)
            } catch (e: Exception) {
                return ActionResult.Failure(e.message ?: "hotspot toggle failed")
            }
        return if (result.successful) {
            ActionResult.Success
        } else {
            ActionResult.Failure(
                result.stderrText.ifBlank { result.errorCode ?: "hotspot toggle failed" }.take(200),
            )
        }
    }

    private fun bluetoothCommand(on: Boolean) = platform.bluetoothCommand(on)

    /**
     * Enable the radio if asked, then page [action]'s device until a profile
     * reports it connected or the budget runs out.
     *
     * BLE first: connectGatt(autoConnect = true) keeps paging in the background
     * and needs only BLUETOOTH_CONNECT. Classic profiles are the fallback, via
     * the hidden BluetoothDevice.connect() inside the Shizuku shell. Without it
     * a non-BLE device fails honestly at the budget instead of pretending a
     * settings panel fixed the problem.
     */
    @SuppressLint("MissingPermission")
    private suspend fun connectBluetoothDevice(action: Action.ConnectBluetoothDevice): ActionResult {
        if (!MAC_ADDRESS.matches(action.address)) {
            return ActionResult.Failure("no device selected")
        }
        val granted =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                ContextCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_CONNECT) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
        if (!granted) return ActionResult.PermissionRequired

        val manager = context.getSystemService(BluetoothManager::class.java)
            ?: return ActionResult.Unsupported
        val adapter = manager.adapter ?: return ActionResult.Unsupported

        if (action.enableRadio && !adapter.isEnabled) {
            val enabled = setBluetooth(true, Action.SetBluetooth(on = true, restore = false), fireContext())
            if (enabled !is ActionResult.Success) return enabled
            val up = awaitRadio(adapter)
            if (!up) return ActionResult.Failure("bluetooth radio did not come up")
        }
        if (!adapter.isEnabled) return ActionResult.Failure("bluetooth is off")

        val device =
            runCatching { adapter.getRemoteDevice(action.address) }.getOrNull()
                ?: return ActionResult.Failure("unknown device ${action.address}")

        val deadline = System.currentTimeMillis() +
            action.retryBudgetMs.coerceIn(0, Action.ConnectBluetoothDevice.MAX_RETRY_BUDGET_MS)
        if (deviceConnected(manager, device)) return ActionResult.Success

        // Public path. autoConnect keeps the stack paging the device; the loop
        // below only decides when to give up.
        val gatt = openGatt(device)
        try {
            var attempt = 0
            while (System.currentTimeMillis() < deadline) {
                if (deviceConnected(manager, device)) return ActionResult.Success
                pageClassic(device)
                delay(backoff(attempt))
                attempt++
            }
        } finally {
            runCatching { gatt?.close() }
        }
        return if (deviceConnected(manager, device)) {
            ActionResult.Success
        } else {
            ActionResult.Failure("couldn't reach ${action.deviceName ?: action.address}")
        }
    }

    /** Context for the nested radio-enable call. Its fields are not read by setBluetooth. */
    private fun fireContext() =
        FireContext(
            eventId = "",
            executionId = "",
            automationId = com.tdvorak.nothingmodes.engine.model.AutomationId(""),
            actionIndex = 0,
            priority = 0,
        )

    @SuppressLint("MissingPermission")
    private suspend fun awaitRadio(adapter: android.bluetooth.BluetoothAdapter): Boolean {
        repeat(RADIO_WAIT_STEPS) {
            if (adapter.isEnabled) return true
            delay(RADIO_WAIT_STEP_MS)
        }
        return adapter.isEnabled
    }

    /** True when any profile we can see already holds the device. */
    @SuppressLint("MissingPermission")
    private fun deviceConnected(
        manager: BluetoothManager,
        device: BluetoothDevice,
    ): Boolean =
        connectionProfiles().any { profile ->
            runCatching { manager.getConnectedDevices(profile) }.getOrDefault(emptyList())
                .any { it.address.equals(device.address, ignoreCase = true) }
        }

    private fun connectionProfiles(): List<Int> =
        buildList {
            add(BluetoothProfile.HEADSET)
            add(BluetoothProfile.A2DP)
            add(BluetoothProfile.GATT)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(BluetoothProfile.LE_AUDIO)
        }

    /** GATT connection with autoConnect so the stack retries while the device is away. */
    @SuppressLint("MissingPermission")
    private suspend fun openGatt(device: BluetoothDevice): BluetoothGatt? {
        val opened = CompletableDeferred<BluetoothGatt?>()
        val callback =
            object : BluetoothGattCallback() {
                override fun onConnectionStateChange(
                    gatt: BluetoothGatt,
                    status: Int,
                    newState: Int,
                ) {
                    if (!opened.isCompleted) opened.complete(gatt)
                }
            }
        val gatt =
            runCatching { device.connectGatt(context, true, callback, BluetoothDevice.TRANSPORT_LE) }
                .getOrNull() ?: return null
        // The callback may never fire if the device is out of range — don't block the budget on it.
        withTimeoutOrNull(GATT_OPEN_WAIT_MS) { opened.await() }
        return gatt
    }

    /**
     * Classic-profile connect through the Shizuku shell. No-op without it:
     * the BLE path is still running, and a non-BLE device fails honestly at
     * the budget rather than pretending a settings panel fixed it.
     */
    private suspend fun pageClassic(device: BluetoothDevice) {
        val shell = shellFactory?.resolve() ?: return
        runCatching { shell.connectBluetoothDevice(device.address) }
    }

    /**
     * Disconnects a paired device. Android exposes nothing public — the hidden
     * disconnect() runs inside the Shizuku shell, which holds
     * BLUETOOTH_PRIVILEGED. No Shizuku means the action honestly can't run.
     */
    private suspend fun disconnectBluetoothDevice(action: Action.DisconnectBluetoothDevice): ActionResult =
        bluetoothHiddenAction(action.address, "disconnect") { manager, device -> !deviceConnected(manager, device) }

    /** Forgets a bond. Hidden removeBond() inside the Shizuku shell. */
    @SuppressLint("MissingPermission") // verify lambda runs only after bluetoothHiddenAction's BLUETOOTH_CONNECT check
    private suspend fun forgetBluetoothDevice(action: Action.ForgetBluetoothDevice): ActionResult =
        bluetoothHiddenAction(action.address, "removeBond") { manager, device ->
            runCatching {
                manager.adapter?.bondedDevices?.none { it.address.equals(device.address, ignoreCase = true) } ?: true
            }.getOrDefault(true)
        }

    /** Hidden BluetoothDevice calls (disconnect / removeBond) via the shell service. */
    private suspend fun bluetoothHiddenAction(
        address: String,
        method: String,
        verify: (BluetoothManager, BluetoothDevice) -> Boolean,
    ): ActionResult {
        if (!MAC_ADDRESS.matches(address)) return ActionResult.Failure("no device selected")
        val granted =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                ContextCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_CONNECT) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
        if (!granted) return ActionResult.PermissionRequired

        val shell = shellFactory?.resolve() ?: return ActionResult.ShizukuRequired
        val result =
            try {
                if (method == "removeBond") {
                    shell.removeBluetoothDeviceBond(address)
                } else {
                    shell.disconnectBluetoothDevice(address)
                }
            } catch (e: Exception) {
                return ActionResult.Failure(e.message ?: "bluetooth shell call failed")
            }
        if (result.errorCode == "unsupported") return ActionResult.ShizukuRequired
        if (!result.successful) {
            return ActionResult.Failure(result.stderrText.ifBlank { result.errorCode ?: "bluetooth shell call rejected" }.take(200))
        }

        val manager = context.getSystemService(BluetoothManager::class.java) ?: return ActionResult.Success
        val device =
            runCatching { manager.adapter?.getRemoteDevice(address) }.getOrNull()
                ?: return ActionResult.Success
        // Hidden calls only start the change; poll briefly for it to actually apply.
        repeat(6) {
            if (verify(manager, device)) return ActionResult.Success
            delay(500)
        }
        return if (verify(manager, device)) {
            ActionResult.Success
        } else {
            ActionResult.Failure("Android did not apply the change to $address")
        }
    }

    /** 2s, 4s, 8s, then 15s. Short enough to notice, long enough not to hammer the radio. */
    private fun backoff(attempt: Int): Long = minOf(2_000L shl attempt.coerceAtMost(3), 15_000L)

    private fun mobileDataCommand(on: Boolean) = platform.mobileDataCommand(on)

    private fun legacyMobileDataCommand(on: Boolean) = platform.legacyMobileDataCommand(on)

    /**
     * Master auto-sync via ContentResolver inside the Shizuku user service —
     * `settings put global auto_sync` writes a dead key; the real flag lives in
     * SyncStorageEngine behind WRITE_SYNC_SETTINGS (signature-level, shell holds it).
     */
    private suspend fun setAutoSync(
        on: Boolean,
        source: Action,
        ctx: FireContext,
    ): ActionResult {
        val sh = shellFactory?.resolve()
            ?: return openPanel(Settings.ACTION_SYNC_SETTINGS, source, ctx)
        val result =
            try {
                sh.setMasterSyncAutomatically(on)
            } catch (e: Exception) {
                return ActionResult.Failure(e.message ?: "auto-sync toggle failed")
            }
        return if (result.successful) {
            ActionResult.Success
        } else {
            ActionResult.Failure(
                result.stderrText.ifBlank { result.errorCode ?: "auto-sync toggle failed" }.take(200),
            )
        }
    }

    private fun aodCommands(action: Action.SetAlwaysOnDisplay): List<List<String>> {
        val base = listOf("settings", "put", "secure")
        return when (action.mode) {
            AodMode.OFF ->
                listOf(
                    base + listOf("doze_always_on", "0"),
                    base + listOf("doze_tap_gesture", "0"),
                )
            AodMode.TAP_TO_SHOW ->
                listOf(
                    base + listOf("doze_always_on", "0"),
                    base + listOf("doze_tap_gesture", "1"),
                )
            AodMode.ALWAYS_ON ->
                listOf(
                    base + listOf("doze_always_on", "1"),
                    base + listOf("doze_tap_gesture", "0"),
                )
            AodMode.SCHEDULE -> {
                val s = action.schedule ?: AodSchedule()
                listOf(
                    base + listOf("doze_always_on", "0"),
                    base + listOf("doze_tap_gesture", "0"),
                    base + listOf("doze_start_hour", s.startHour.toString()),
                    base + listOf("doze_start_minute", s.startMinute.toString()),
                    base + listOf("doze_end_hour", s.endHour.toString()),
                    base + listOf("doze_end_minute", s.endMinute.toString()),
                )
            }
        }
    }

    private fun writeSettingCommand(action: Action.WriteSetting): List<String> {
        val namespace =
            when (action.namespace) {
                SettingNamespace.SYSTEM -> "system"
                SettingNamespace.SECURE -> "secure"
                SettingNamespace.GLOBAL -> "global"
            }
        return listOf("settings", "put", namespace, action.key, action.value)
    }

    // --- Flashlight via CameraManager ---

    private var torchCameraId: String? = null

    private suspend fun setFlashlight(on: Boolean): ActionResult {
        return try {
            val cm = context.getSystemService(CameraManager::class.java)
            val cameraId =
                torchCameraId ?: cm.cameraIdList.firstOrNull { id ->
                    val chars = cm.getCameraCharacteristics(id)
                    chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                }
            if (cameraId == null) return ActionResult.Unsupported
            torchCameraId = cameraId
            cm.setTorchMode(cameraId, on)
            ActionResult.Success
        } catch (e: Exception) {
            ActionResult.Failure(e.message ?: "flashlight failed")
        }
    }

    // --- Glyph light stripe ---

    private suspend fun setGlyph(
        on: Boolean,
        channels: List<Int>?,
    ): ActionResult {
        val provider = glyphProvider?.takeIf { it.isAvailable() }
        if (provider == null) {
            // No light stripe (matrix-only devices) — a full frame stands in
            // for "all channels on".
            val matrix =
                glyphMatrixProvider?.takeIf { it.isAvailable() }
                    ?: return ActionResult.Unsupported
            return try {
                glyphResultToActionResult(
                    if (on) matrix.displayPercentFill(100) else matrix.turnOff(),
                )
            } catch (e: Exception) {
                ActionResult.Failure(e.message ?: "glyph failed")
            }
        }
        return try {
            val result = if (on) provider.toggle(channels) else provider.turnOff()
            glyphResultToActionResult(result)
        } catch (e: Exception) {
            ActionResult.Failure(e.message ?: "glyph failed")
        }
    }

    // --- Extra Dim with Shizuku fallback ---

    private suspend fun setExtraDim(on: Boolean): ActionResult {
        val result = extraDim.setExtraDim(on).toActionResult()
        if (result !is ActionResult.PermissionRequired) return result
        return executeShell(
            listOf(
                "settings",
                "put",
                "secure",
                "reduce_bright_colors_activated",
                if (on) "1" else "0",
            ),
        )
    }

    private fun setUltraDim(percent: Int): ActionResult {
        if (percent > 0 && !UltraDimController.canDim(context)) {
            return ActionResult.Failure("overlay: grant 'Display over other apps' or enable the dim accessibility service in system settings")
        }
        return runCatching {
            if (percent <= 0) UltraDimController.hide(context) else UltraDimController.show(context, percent)
            ActionResult.Success
        }.getOrElse { ActionResult.Failure("overlay: ${it.message ?: "failed to draw dim layer"}") }
    }

    // --- Glyph Matrix ---

    private suspend fun setGlyphMatrix(
        colors: IntArray?,
        restore: Boolean,
    ): ActionResult {
        val provider =
            glyphMatrixProvider
                ?: return ActionResult.Unsupported
        if (!provider.isAvailable()) return ActionResult.Unsupported
        return try {
            val result =
                when {
                    restore -> provider.closeFrame()
                    colors != null && colors.isNotEmpty() -> provider.setFrame(colors)
                    else -> provider.turnOff()
                }
            glyphResultToActionResult(result)
        } catch (e: Exception) {
            ActionResult.Failure(e.message ?: "glyph matrix failed")
        }
    }

    // --- Advanced Glyph actions ---

    private suspend fun glyphAnimate(action: Action.GlyphAnimate): ActionResult {
        val provider = glyphProvider?.takeIf { it.isAvailable() }
        if (provider == null) {
            // Matrix-only devices: degrade the zone animation to a full-frame
            // blink — on/off per cycle at roughly the requested period.
            val matrix =
                glyphMatrixProvider?.takeIf { it.isAvailable() }
                    ?: return ActionResult.Unsupported
            return try {
                val half = (action.periodMs / 2L).coerceAtLeast(200L)
                repeat(action.cycles.coerceIn(1, 10)) {
                    glyphResultToActionResult(matrix.displayPercentFill(100))
                    delay(half)
                    glyphResultToActionResult(matrix.turnOff())
                    delay(half)
                }
                ActionResult.Success
            } catch (e: Exception) {
                ActionResult.Failure(e.message ?: "glyph animate failed")
            }
        }
        return try {
            val zone = action.zone
            val result =
                if (zone != null) {
                    provider.animateZone(zone, action.periodMs, action.cycles, action.intervalMs)
                } else {
                    provider.animate(action.channels ?: emptyList(), action.periodMs, action.cycles, action.intervalMs)
                }
            glyphResultToActionResult(result)
        } catch (e: Exception) {
            ActionResult.Failure(e.message ?: "glyph animate failed")
        }
    }

    private suspend fun glyphProgress(
        progress: Int,
        reverse: Boolean,
    ): ActionResult {
        val provider = glyphProvider?.takeIf { it.isConnected() }
        if (provider == null) {
            // Matrix-only devices (e.g. Phone 3): use the circular arc —
            // the same renderer Nothing's own progress toys use.
            val matrix =
                glyphMatrixProvider?.takeIf { it.isConnected() }
                    ?: return ActionResult.Unsupported
            return try {
                glyphResultToActionResult(matrix.displayProgressArc(progress, label = progress.toString()))
            } catch (e: Exception) {
                ActionResult.Failure(e.message ?: "glyph progress failed")
            }
        }
        return try {
            val result = provider.displayProgress(progress, reverse)
            glyphResultToActionResult(result)
        } catch (e: Exception) {
            ActionResult.Failure(e.message ?: "glyph progress failed")
        }
    }

    private suspend fun glyphText(action: Action.GlyphText): ActionResult {
        val provider =
            glyphMatrixProvider
                ?: return ActionResult.Unsupported
        if (!provider.isAvailable()) return ActionResult.Unsupported
        return try {
            val result = provider.displayText(action.text, action.x, action.y, action.scale, action.brightness)
            glyphResultToActionResult(result)
        } catch (e: Exception) {
            ActionResult.Failure(e.message ?: "glyph text failed")
        }
    }

    private suspend fun glyphScrollingText(action: Action.GlyphScrollingText): ActionResult {
        val provider =
            glyphMatrixProvider
                ?: return ActionResult.Unsupported
        if (!provider.isAvailable()) return ActionResult.Unsupported
        return try {
            val result = provider.displayScrollingText(action.text, action.intervalMs, action.stepPx)
            glyphResultToActionResult(result)
        } catch (e: Exception) {
            ActionResult.Failure(e.message ?: "glyph scrolling text failed")
        }
    }

    private suspend fun runGlyphPreset(preset: String): ActionResult {
        val visual = presetFor(preset) ?: return ActionResult.Failure("Unknown preset: $preset")
        return renderGlyphVisual(visual)
    }

    private suspend fun glyphIcon(name: String): ActionResult {
        val provider =
            glyphMatrixProvider
                ?: return ActionResult.Unsupported
        if (!provider.isAvailable()) return ActionResult.Unsupported
        return try {
            glyphResultToActionResult(provider.displayIcon(name))
        } catch (e: Exception) {
            ActionResult.Failure(e.message ?: "glyph icon failed")
        }
    }

    private suspend fun glyphNumber(number: Int): ActionResult {
        val provider =
            glyphMatrixProvider
                ?: return ActionResult.Unsupported
        if (!provider.isAvailable()) return ActionResult.Unsupported
        return try {
            glyphResultToActionResult(provider.displayNumber(number))
        } catch (e: Exception) {
            ActionResult.Failure(e.message ?: "glyph number failed")
        }
    }

    private suspend fun glyphCountdown(seconds: Int): ActionResult {
        val provider =
            glyphMatrixProvider
                ?: return ActionResult.Unsupported
        if (!provider.isAvailable()) return ActionResult.Unsupported
        return try {
            glyphResultToActionResult(provider.displayCountdown(seconds))
        } catch (e: Exception) {
            ActionResult.Failure(e.message ?: "glyph countdown failed")
        }
    }

    private suspend fun glyphMusic(style: String): ActionResult {
        val provider =
            glyphMatrixProvider
                ?: return ActionResult.Unsupported
        if (!provider.isAvailable()) return ActionResult.Unsupported

        if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.RECORD_AUDIO) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            return ActionResult.Failure("RECORD_AUDIO permission required for live music visualizer")
        }

        return try {
            glyphResultToActionResult(provider.startMusicVisualizer(style))
        } catch (e: Exception) {
            ActionResult.Failure(e.message ?: "glyph music visualizer failed")
        }
    }

    private suspend fun glyphTurnOff(): ActionResult {
        val stripeResult = glyphProvider?.takeIf { it.isAvailable() }?.turnOff()
        val matrixResult = glyphMatrixProvider?.takeIf { it.isAvailable() }?.turnOff()
        return when {
            stripeResult != null -> glyphResultToActionResult(stripeResult)
            matrixResult != null -> glyphResultToActionResult(matrixResult)
            else -> ActionResult.Unsupported
        }
    }

    private fun presetFor(name: String): GlyphPresets.GlyphVisual? =
        when (name.lowercase()) {
            "sleep", "sleep_mode" -> GlyphPresets.sleepMode
            "morning" -> GlyphPresets.morning
            "work", "work_focus" -> GlyphPresets.workFocus
            "dnd", "dnd_active" -> GlyphPresets.dndActive
            "dnd_off" -> GlyphPresets.dndOff
            "automation_fired", "fired" -> GlyphPresets.automationFired
            "error" -> GlyphPresets.error
            "success" -> GlyphPresets.success
            "charging", "charging_start" -> GlyphPresets.chargingStart
            "charging_complete" -> GlyphPresets.chargingComplete
            "incoming_call", "call" -> GlyphPresets.incomingCall
            "sms", "sms_received" -> GlyphPresets.smsReceived
            "timer", "timer_fired" -> GlyphPresets.timerFired
            "timer_done" -> GlyphPresets.timerDone
            "alarm", "alarm_ringing" -> GlyphPresets.alarmRinging
            "notification_low", "notif_low" -> GlyphPresets.notificationLow
            "notification_high", "notif_high" -> GlyphPresets.notificationHigh
            "notification_critical", "notif_critical" -> GlyphPresets.notificationCritical
            "wifi", "wifi_connected" -> GlyphPresets.wifiConnected
            "wifi_disconnected" -> GlyphPresets.wifiDisconnected
            "bluetooth", "bluetooth_connected" -> GlyphPresets.bluetoothConnected
            "bluetooth_disconnected" -> GlyphPresets.bluetoothDisconnected
            "airplane", "airplane_on" -> GlyphPresets.airplaneOn
            "airplane_off" -> GlyphPresets.airplaneOff
            "off" -> GlyphPresets.off
            "now_playing", "nowplaying" -> {
                val info = com.tdvorak.nothingmodes.engine.runtime.ActiveMedia.info.value
                if (info != null && (info.artist != null || info.title != null)) {
                    GlyphPresets.nowPlaying(info.artist ?: "", info.title ?: "")
                } else {
                    GlyphPresets.notificationLow
                }
            }
            else ->
                Regex("^volume_(\\d+)$")
                    .matchEntire(name.lowercase())
                    ?.let { GlyphPresets.volumeLevel(it.groupValues[1].toInt()) }
                    ?: Regex("^brightness_(\\d+)$")
                        .matchEntire(name.lowercase())
                        ?.let { GlyphPresets.brightnessLevel(it.groupValues[1].toInt()) }
        }

    private suspend fun renderGlyphVisual(visual: GlyphPresets.GlyphVisual): ActionResult {
        return when (visual) {
            is GlyphPresets.GlyphVisual.Stripe -> {
                val provider = glyphProvider?.takeIf { it.isAvailable() }
                if (provider == null) {
                    // No light stripe on this device (matrix-only, e.g. Phone 3):
                    // degrade — progress presets become a percent fill, pulse
                    // presets become a full-frame flash.
                    val matrix =
                        glyphMatrixProvider?.takeIf { it.isAvailable() }
                            ?: return ActionResult.Unsupported
                    return try {
                        glyphResultToActionResult(
                            matrix.displayPercentFill(visual.progress ?: 100),
                        )
                    } catch (e: Exception) {
                        ActionResult.Failure(e.message ?: "glyph matrix fallback failed")
                    }
                }
                val progress = visual.progress
                val zone = visual.zone
                val channels = visual.channels
                val result =
                    when {
                        progress != null -> provider.displayProgress(progress)
                        visual.periodMs > 0 || visual.cycles > 0 -> {
                            if (zone != null) {
                                provider.animateZone(zone, visual.periodMs, visual.cycles, visual.intervalMs)
                            } else {
                                provider.animate(channels ?: emptyList(), visual.periodMs, visual.cycles, visual.intervalMs)
                            }
                        }
                        zone != null -> provider.toggleZone(zone)
                        else -> provider.toggle(channels)
                    }
                glyphResultToActionResult(result)
            }
            is GlyphPresets.GlyphVisual.Matrix -> {
                val provider = glyphMatrixProvider ?: return ActionResult.Unsupported
                if (!provider.isAvailable()) return ActionResult.Unsupported
                val color = visual.color
                val text = visual.text
                val scrollingText = visual.scrollingText
                val percentFill = visual.percentFill
                val number = visual.number
                val result =
                    when {
                        color != null -> provider.fillMatrix(color)
                        text != null -> provider.displayText(text)
                        scrollingText != null -> provider.displayScrollingText(scrollingText)
                        percentFill != null -> provider.displayPercentFill(percentFill, visual.fillColor)
                        number != null -> provider.displayNumber(number)
                        else -> provider.turnOff()
                    }
                glyphResultToActionResult(result)
            }
            GlyphPresets.GlyphVisual.Off -> glyphTurnOff()
        }
    }

    private fun glyphResultToActionResult(result: com.tdvorak.nothingmodes.nothing.GlyphResult): ActionResult =
        when (result) {
            com.tdvorak.nothingmodes.nothing.GlyphResult.Success -> ActionResult.Success
            is com.tdvorak.nothingmodes.nothing.GlyphResult.Failure -> ActionResult.Failure(result.reason)
            com.tdvorak.nothingmodes.nothing.GlyphResult.Unsupported -> ActionResult.Unsupported
            com.tdvorak.nothingmodes.nothing.GlyphResult.PermissionRequired -> ActionResult.PermissionRequired
            com.tdvorak.nothingmodes.nothing.GlyphResult.ServiceUnavailable -> ActionResult.Failure("glyph service unavailable")
        }

    // --- Local actions ---

    @SuppressLint("MissingPermission")
    private fun vibrate(durationMs: Int): ActionResult {
        return try {
            if (durationMs <= 0) return ActionResult.Success
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(VibratorManager::class.java)
                vm.defaultVibrator.vibrate(VibrationEffect.createOneShot(durationMs.toLong(), VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as android.os.Vibrator
                vibrator.vibrate(VibrationEffect.createOneShot(durationMs.toLong(), VibrationEffect.DEFAULT_AMPLITUDE))
            }
            ActionResult.Success
        } catch (e: Exception) {
            ActionResult.Failure(e.message ?: "vibrate failed")
        }
    }

    private fun copyText(text: String): ActionResult =
        try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("Nothing Modes", text))
            ActionResult.Success
        } catch (e: Exception) {
            ActionResult.Failure(e.message ?: "copyText failed")
        }

    private fun textTransform(input: String, transform: Action.TextTransformType): ActionResult =
        try {
            val result = when (transform) {
                Action.TextTransformType.UPPERCASE -> input.uppercase()
                Action.TextTransformType.LOWERCASE -> input.lowercase()
                Action.TextTransformType.TRIM -> input.trim()
                Action.TextTransformType.CAPITALIZE -> {
                    if (input.isEmpty()) input else input.substring(0, 1).uppercase() + input.substring(1)
                }
            }
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("Nothing Modes", result))
            ActionResult.Success
        } catch (e: Exception) {
            ActionResult.Failure(e.message ?: "textTransform failed")
        }

    private fun appPair(firstPackage: String, secondPackage: String, restore: Boolean): ActionResult {
        val pkgs = listOf(firstPackage, secondPackage).filter { it.isNotBlank() }
        if (pkgs.isEmpty()) return ActionResult.Failure("no packages")
        val results = pkgs.mapIndexed { index, pkg ->
            try {
                val intent = context.packageManager.getLaunchIntentForPackage(pkg)
                    ?: return@mapIndexed ActionResult.Failure("No launch intent for $pkg")
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                // The second app asks for split screen beside the first; where
                // the launcher or device can't split, it simply opens on top.
                if (index == 1) {
                    intent.addFlags(Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
                }
                context.startActivity(intent)
                ActionResult.Success
            } catch (e: Exception) {
                ActionResult.Failure(e.message ?: "launch $pkg failed")
            }
        }
        when {
            results.all { it == ActionResult.Success } -> return ActionResult.Success
            else -> return results.filterIsInstance<ActionResult.Failure>().firstOrNull()
                ?: ActionResult.Failure("app pair failed")
        }
    }

    // The actions below arrived with #77 but Android gives normal apps no API
    // for them. They stay in the model so saved and imported automations
    // still load, and fail with the real reason instead of a fake success.

    private fun homeShortcut(): ActionResult =
        ActionResult.Failure("use Add to home screen on the mode instead")

    private fun qsTile(): ActionResult =
        ActionResult.Failure("Android only lets you add Quick Settings tiles from the tile editor")

    private fun dndExceptions(): ActionResult =
        // Nothing to apply at fire time: while the automation stays active the
        // notification listener silences everything outside the exception
        // list, recomputed from activation state on every mode edge (#77).
        ActionResult.Success

    private fun appUsageLimits(): ActionResult =
        // Nothing to apply at fire time: while the automation stays active the
        // foreground watcher bounces the user out of the limited app once its
        // system-tracked daily budget is spent (#77).
        ActionResult.Success

    private suspend fun periodicCleanup(action: Action.PeriodicCleanup): ActionResult {
        var didWork = false
        var notificationsMissing = false
        if (action.reviewStorage) {
            postStorageReviewIfUseful()
            didWork = true
        }
        if (action.clearNotifications) {
            val clearAll = ActiveNotifications.clearAll
            if (clearAll != null) {
                clearAll()
                didWork = true
            } else {
                notificationsMissing = true
            }
        }
        if (action.clearCache) {
            // Only our own cache is clearable on stock Android; wiping it is
            // safe because cache is disposable by contract. Already-empty is
            // the desired end state, not a failure.
            listOfNotNull(context.cacheDir, context.externalCacheDir).forEach { dir ->
                dir.listFiles()?.forEach { it.deleteRecursively() }
            }
            didWork = true
        }
        if (didWork) return ActionResult.Success
        return if (notificationsMissing) {
            ActionResult.Failure("notification access is off — grant it to clear the shade")
        } else {
            ActionResult.Failure("nothing to do")
        }
    }

    /**
     * Scans for unused apps and stale downloads, posting a review notification
     * only when there is something worth acting on (#77). The notification
     * opens the review sheet through an implicit intent — capabilities cannot
     * reference the app module's activity, so the manifest owns the binding.
     */
    private suspend fun postStorageReviewIfUseful() {
        val findings =
            runCatching { CleanupScanner(context).scan() }.getOrNull() ?: return
        if (findings.isEmpty) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val channel =
            NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                context.getString(StringsR.string.cleanup_notif_channel),
                NotificationManager.IMPORTANCE_DEFAULT,
            )
        nm.createNotificationChannel(channel)
        val open =
            Intent("com.tdvorak.nothingmodes.action.CLEANUP_REVIEW")
                .setPackage(context.packageName)
        val pendingIntent =
            android.app.PendingIntent.getActivity(
                context,
                0,
                open,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
            )
        val apps = findings.unusedApps.size
        val files = findings.oldDownloads.size
        val parts =
            buildList {
                if (apps > 0) add(context.resources.getQuantityString(StringsR.plurals.cleanup_unused_apps, apps, apps))
                if (files > 0) add(context.resources.getQuantityString(StringsR.plurals.cleanup_stale_downloads, files, files))
            }
        val smallIcon =
            context.resources
                .getIdentifier("ic_notification", "drawable", context.packageName)
                .takeIf { it != 0 }
                ?: android.R.drawable.ic_dialog_info
        val notification =
            androidx.core.app.NotificationCompat
                .Builder(context, NOTIFICATION_CHANNEL_ID)
                .setContentTitle(context.getString(StringsR.string.cleanup_notif_title))
                .setContentText(context.getString(StringsR.string.cleanup_notif_text, parts.joinToString(" · ")))
                .setSmallIcon(smallIcon)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()
        nm.notify(NOTIFICATION_ID_BASE + NOTIFICATION_ID_CLEANUP_OFFSET, notification)
    }

    private fun ocrText(): ActionResult =
        ActionResult.Failure("text recognition is not available in this build")

    private suspend fun httpRequest(action: Action.HttpRequest): ActionResult {
        if (action.url.isBlank()) return ActionResult.Failure("no URL")
        return withContext(Dispatchers.IO) {
            try {
                val conn = URL(action.url).openConnection() as HttpURLConnection
                try {
                    conn.requestMethod = action.method.name
                    conn.connectTimeout = 10_000
                    conn.readTimeout = 10_000
                    val headerError = applyHttpHeaders(conn, action.headers)
                    if (headerError != null) return@withContext ActionResult.Failure(headerError)
                    if (action.body.isNotEmpty() && action.method != HttpMethod.GET) {
                        conn.doOutput = true
                        conn.outputStream.use { it.write(action.body.toByteArray()) }
                    }
                    val code = conn.responseCode
                    action.statusVariable.trim().takeIf { it.isNotEmpty() }?.let { name ->
                        variableStore?.set(name, code.toString())
                    }
                    // Read a bounded prefix — disconnect() follows, so extra
                    // draining buys nothing, and an unbounded readBytes() can
                    // OOM the process on a huge response body.
                    val captured = java.io.ByteArrayOutputStream()
                    (if (code < 400) conn.inputStream else conn.errorStream)?.use { stream ->
                        val buf = ByteArray(8192)
                        var remaining = MAX_DRAIN_BYTES
                        while (remaining > 0) {
                            val n = stream.read(buf, 0, minOf(buf.size, remaining))
                            if (n < 0) break
                            captured.write(buf, 0, n)
                            remaining -= n
                        }
                    }
                    action.responseVariable.trim().takeIf { it.isNotEmpty() }?.let { name ->
                        variableStore?.set(name, captured.toByteArray().toString(Charsets.UTF_8))
                    }
                    if (code in 200..299) {
                        ActionResult.Success
                    } else {
                        ActionResult.Failure("HTTP $code")
                    }
                } finally {
                    conn.disconnect()
                }
            } catch (e: Exception) {
                ActionResult.Failure(e.message ?: "request failed")
            }
        }
    }

    private suspend fun jsonExtract(
        action: Action.JsonExtract,
        fire: FireContext,
    ): ActionResult {
        val store = variableStore ?: return ActionResult.Unsupported
        val source = action.sourceVariable.trim()
        val target = action.targetVariable.trim()
        if (source.isEmpty()) return ActionResult.Failure("source variable is empty")
        if (target.isEmpty()) return ActionResult.Failure("target variable is empty")
        val raw = store.get(source) ?: return ActionResult.Failure("variable not set: $source")
        val path = expandTemplates(action.path, fire)
        return when (val result = JsonPath.extract(raw, path)) {
            is JsonPath.Result.Found -> {
                store.set(target, result.value)
                ActionResult.Success
            }
            is JsonPath.Result.Failure -> ActionResult.Failure(result.reason)
        }
    }

    /** Applies newline-separated `Name: value` headers. Returns a readable
     *  error instead of letting a malformed line become a platform exception. */
    private fun applyHttpHeaders(
        conn: HttpURLConnection,
        rawHeaders: String,
    ): String? {
        rawHeaders.lines().forEachIndexed { index, line ->
            if (line.isBlank()) return@forEachIndexed
            val separator = line.indexOf(':')
            val name = if (separator > 0) line.substring(0, separator).trim() else ""
            val value = if (separator > 0) line.substring(separator + 1).trim() else ""
            if (!HTTP_HEADER_NAME.matches(name) || value.any { it == '\r' || it == '\n' || it == '\u0000' }) {
                return "invalid header on line ${index + 1}"
            }
            conn.setRequestProperty(name, value)
        }
        return null
    }

    private fun speakerPhone(on: Boolean): ActionResult =
        try {
            (context.getSystemService(Context.AUDIO_SERVICE) as AudioManager).isSpeakerphoneOn = on
            ActionResult.Success
        } catch (e: Exception) {
            ActionResult.Failure(e.message ?: "speakerphone failed")
        }

    private suspend fun sendBroadcastIntent(
        action: Action.SendBroadcast,
        fire: FireContext,
    ): ActionResult {
        val intentAction = expandTemplates(action.action, fire).trim()
        val packageName = action.packageName.trim()
        val className = expandTemplates(action.className, fire).trim()
        if (intentAction.isBlank() && (packageName.isBlank() || className.isBlank())) {
            return ActionResult.Failure("empty intent action")
        }
        if (className.isNotBlank() && packageName.isBlank()) {
            return ActionResult.Failure("class name requires a package")
        }
        val extras = mutableListOf<Pair<String, Any>>()
        for (extra in action.extras) {
            val name = extra.name.trim()
            if (name.isEmpty()) continue
            val raw = expandTemplates(extra.value, fire)
            val parsed =
                when (extra.type) {
                    IntentExtraType.STRING -> raw
                    IntentExtraType.INT ->
                        raw.trim().toIntOrNull() ?: return ActionResult.Failure("invalid int extra: $name")
                    IntentExtraType.LONG ->
                        raw.trim().toLongOrNull() ?: return ActionResult.Failure("invalid long extra: $name")
                    IntentExtraType.FLOAT ->
                        raw.trim().toFloatOrNull() ?: return ActionResult.Failure("invalid float extra: $name")
                    IntentExtraType.DOUBLE ->
                        raw.trim().toDoubleOrNull() ?: return ActionResult.Failure("invalid double extra: $name")
                    IntentExtraType.BOOLEAN ->
                        when (raw.trim().lowercase()) {
                            "true" -> true
                            "false" -> false
                            else -> return ActionResult.Failure("invalid boolean extra: $name")
                        }
                }
            extras += name to parsed
        }
        return try {
            val intent = if (intentAction.isBlank()) Intent() else Intent(intentAction)
            if (packageName.isNotBlank()) {
                if (className.isNotBlank()) setClassName(intent, packageName, className) else intent.setPackage(packageName)
            }
            val data = expandTemplates(action.data, fire).trim()
            val mimeType = action.mimeType.trim()
            when {
                data.isNotBlank() && mimeType.isNotBlank() -> intent.setDataAndType(Uri.parse(data), mimeType)
                data.isNotBlank() -> intent.data = Uri.parse(data)
                mimeType.isNotBlank() -> intent.type = mimeType
            }
            action.categories.map { it.trim() }.filter { it.isNotEmpty() }.forEach(intent::addCategory)
            if (action.flags != 0) intent.addFlags(action.flags)
            extras.forEach { (name, value) ->
                when (value) {
                    is String -> intent.putExtra(name, value)
                    is Int -> intent.putExtra(name, value)
                    is Long -> intent.putExtra(name, value)
                    is Float -> intent.putExtra(name, value)
                    is Double -> intent.putExtra(name, value)
                    is Boolean -> intent.putExtra(name, value)
                }
            }
            when (action.target) {
                IntentTarget.BROADCAST -> context.sendBroadcast(intent)
                IntentTarget.ACTIVITY -> {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                }
                IntentTarget.SERVICE -> context.startService(intent)
            }
            ActionResult.Success
        } catch (e: Exception) {
            ActionResult.Failure(e.message ?: "broadcast failed")
        }
    }

    private fun setClassName(
        intent: Intent,
        packageName: String,
        className: String,
    ) {
        intent.setClassName(packageName, className)
    }

    private suspend fun showToast(message: String): ActionResult {
        if (message.isBlank()) return ActionResult.Failure("empty message")
        return try {
            withContext(Dispatchers.Main) {
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            }
            ActionResult.Success
        } catch (e: Exception) {
            ActionResult.Failure(e.message ?: "toast failed")
        }
    }

    private val ttsLock = Mutex()
    private var ttsEngine: TextToSpeech? = null

    private suspend fun speakText(
        text: String,
        action: Action.SpeakText,
    ): ActionResult {
        if (text.isBlank()) return ActionResult.Failure("empty text")
        return ttsLock.withLock {
            val engine = ensureTtsEngine() ?: return@withLock ActionResult.Failure("TTS init failed")
            configureTts(engine, action)?.let { failure ->
                releaseTts()
                return@withLock failure
            }
            val result =
                withTimeoutOrNull(30_000) { speakAndAwait(engine, text) }
                    ?: ActionResult.Failure("TTS timed out")
            // Keep a healthy engine bound for the next action: tearing down
            // and rebinding on every fire is what made quick triggers silent.
            if (result !is ActionResult.Success) releaseTts()
            result
        }
    }

    private suspend fun ensureTtsEngine(): TextToSpeech? {
        ttsEngine?.let { return it }
        repeat(2) {
            val initialized = CompletableDeferred<Int>()
            val engine = runCatching { TextToSpeech(context) { initialized.complete(it) } }.getOrNull()
            if (engine != null) {
                val status = withTimeoutOrNull(15_000) { initialized.await() }
                if (status == TextToSpeech.SUCCESS) {
                    ttsEngine = engine
                    return engine
                }
                runCatching { engine.shutdown() }
            }
        }
        return null
    }

    private fun releaseTts() {
        val engine = ttsEngine
        ttsEngine = null
        runCatching { engine?.shutdown() }
    }

    private fun configureTts(
        engine: TextToSpeech,
        action: Action.SpeakText,
    ): ActionResult? {
        val attributes =
            AudioAttributes
                .Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .setUsage(speechUsage(action.stream))
                .build()
        runCatching { engine.setAudioAttributes(attributes) }
        val tag = action.language.trim()
        if (tag.isNotEmpty()) {
            val locale = Locale.forLanguageTag(tag)
            if (locale.language.isBlank()) return ActionResult.Failure("TTS invalid language: $tag")
            val languageResult =
                runCatching { engine.setLanguage(locale) }.getOrNull()
                    ?: return ActionResult.Failure("TTS could not set language: $tag")
            if (languageResult == TextToSpeech.LANG_MISSING_DATA || languageResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                return ActionResult.Failure("TTS language unavailable: $tag")
            }
        } else {
            // Reset a language left behind by an earlier rule so blank means
            // "engine default", not whatever spoke last.
            val defaultLocale =
                runCatching { engine.defaultLanguage }.getOrNull()?.takeIf { it.language.isNotBlank() }
                    ?: Locale.getDefault()
            runCatching { engine.setLanguage(defaultLocale) }
        }
        return null
    }

    private fun speechUsage(stream: SpeechStream): Int =
        when (stream) {
            SpeechStream.MEDIA -> AudioAttributes.USAGE_MEDIA
            SpeechStream.ALARM -> AudioAttributes.USAGE_ALARM
            SpeechStream.NOTIFICATION -> AudioAttributes.USAGE_NOTIFICATION
            SpeechStream.RINGTONE -> AudioAttributes.USAGE_NOTIFICATION_RINGTONE
            SpeechStream.CALL -> AudioAttributes.USAGE_VOICE_COMMUNICATION
            SpeechStream.SYSTEM -> AudioAttributes.USAGE_ASSISTANCE_SONIFICATION
            SpeechStream.ACCESSIBILITY -> AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY
        }

    private suspend fun speakAndAwait(
        engine: TextToSpeech,
        text: String,
    ): ActionResult {
        val result = CompletableDeferred<ActionResult>()
        val listener =
            object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit

                override fun onDone(utteranceId: String?) {
                    result.complete(ActionResult.Success)
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    result.complete(ActionResult.Failure("TTS error $errorCode"))
                }

                @Deprecated("Deprecated in API 21")
                override fun onError(utteranceId: String?) {
                    result.complete(ActionResult.Failure("TTS error"))
                }

                override fun onStop(utteranceId: String?, interrupted: Boolean) {
                    result.complete(ActionResult.Failure("TTS stopped"))
                }
            }
        if (engine.setOnUtteranceProgressListener(listener) != TextToSpeech.SUCCESS) {
            return ActionResult.Failure("TTS could not register listener")
        }
        if (engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "nm-speak-${System.nanoTime()}") != TextToSpeech.SUCCESS) {
            return ActionResult.Failure("TTS could not queue speech")
        }
        return result.await()
    }

    private fun launchApp(
        pkg: String,
        source: Action,
        ctx: FireContext,
    ): ActionResult {
        deferIfLocked(source, ctx)?.let { return it }
        return try {
            // Validate package name format to prevent intent injection
            if (!pkg.matches(Regex("^[A-Za-z0-9][A-Za-z0-9_.]*$"))) {
                return ActionResult.Failure("Invalid package name: $pkg")
            }
            val intent =
                context.packageManager.getLaunchIntentForPackage(pkg)
                    ?: return ActionResult.Failure("No launch intent for $pkg")
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            ActionResult.Success
        } catch (e: Exception) {
            ActionResult.Failure(e.message ?: "launchApp failed")
        }
    }

    private fun openUrl(
        action: Action.OpenUrl,
        ctx: FireContext,
    ): ActionResult {
        deferIfLocked(source = action, ctx = ctx)?.let { return it }
        return try {
            val uri = Uri.parse(action.url)
            val scheme = uri.scheme?.lowercase()
            // Restrict to http/https to prevent arbitrary deep-link/intent injection
            if (scheme != "http" && scheme != "https") {
                return ActionResult.Failure("Only http/https URLs are allowed")
            }
            val intent =
                Intent(Intent.ACTION_VIEW, uri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    action.packageName?.let { setPackage(it) }
                }
            context.startActivity(intent)
            ActionResult.Success
        } catch (e: Exception) {
            ActionResult.Failure(e.message ?: "openUrl failed")
        }
    }

    private suspend fun openSettings(
        screen: SettingsScreen,
        pkg: String?,
        source: Action,
        ctx: FireContext,
    ): ActionResult {
        deferIfLocked(source, ctx)?.let { return it }
        return try {
            val action =
                when (screen) {
                    SettingsScreen.WIFI -> android.provider.Settings.ACTION_WIFI_SETTINGS
                    SettingsScreen.BLUETOOTH -> android.provider.Settings.ACTION_BLUETOOTH_SETTINGS
                    SettingsScreen.DISPLAY -> android.provider.Settings.ACTION_DISPLAY_SETTINGS
                    SettingsScreen.SOUND -> android.provider.Settings.ACTION_SOUND_SETTINGS
                    SettingsScreen.LOCATION -> android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS
                    SettingsScreen.BATTERY -> Intent.ACTION_POWER_USAGE_SUMMARY
                    SettingsScreen.DATE -> android.provider.Settings.ACTION_DATE_SETTINGS
                    SettingsScreen.APP_NOTIFICATIONS -> android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS
                    SettingsScreen.APP_DETAILS -> android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                    SettingsScreen.STORAGE -> android.provider.Settings.ACTION_INTERNAL_STORAGE_SETTINGS
                    SettingsScreen.SECURITY -> android.provider.Settings.ACTION_SECURITY_SETTINGS
                    SettingsScreen.ACCESSIBILITY -> android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS
                    SettingsScreen.NOTIFICATION -> android.provider.Settings.ACTION_ALL_APPS_NOTIFICATION_SETTINGS
                    SettingsScreen.APPS -> android.provider.Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS
                    SettingsScreen.NETWORK -> android.provider.Settings.ACTION_WIRELESS_SETTINGS
                    SettingsScreen.ACCOUNTS -> android.provider.Settings.ACTION_SYNC_SETTINGS
                    SettingsScreen.SETTINGS -> android.provider.Settings.ACTION_SETTINGS
                }
            val intent = Intent(action).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            if (screen.targetsApp) {
                if (!AppTarget.valid(pkg.orEmpty())) return ActionResult.Failure("Invalid package name")
                if (screen == SettingsScreen.APP_DETAILS) {
                    intent.data = Uri.fromParts("package", pkg, null)
                } else {
                    intent.putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, pkg)
                }
                // Android can silently drop background activity launches. Give
                // the user a direct, immutable shortcut instead of claiming success.
                if (!appInForeground()) {
                    val target = pkg.orEmpty()
                    val shortcut = android.app.PendingIntent.getActivity(
                        context,
                        target.hashCode(),
                        intent,
                        android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
                    )
                    val title = com.tdvorak.nothingmodes.capabilities.localizedSettingsScreen(context, screen)
                    return showNotification(Action.ShowNotification(title, target), shortcut)
                }
            }
            context.startActivity(intent)
            if (screen.targetsApp) ActionResult.NeedsUserAction else ActionResult.Success
        } catch (e: Exception) {
            ActionResult.Failure(e.message ?: "openSettings failed")
        }
    }

    private suspend fun showNotification(
        action: Action.ShowNotification,
        shortcut: android.app.PendingIntent? = null,
    ): ActionResult {
        val title = action.title
        val text = action.text
        return try {
            val nm = context.getSystemService(NotificationManager::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
                    android.content.pm.PackageManager.PERMISSION_GRANTED
                ) {
                    return ActionResult.PermissionRequired
                }
            }
            val channel =
                NotificationChannel(
                    NOTIFICATION_CHANNEL_ID,
                    context.getString(StringsR.string.cleanup_notif_channel),
                    NotificationManager.IMPORTANCE_DEFAULT,
                )
            nm.createNotificationChannel(channel)
            if (shortcut != null) {
                val blocked = nm.getNotificationChannel(NOTIFICATION_CHANNEL_ID)?.importance == NotificationManager.IMPORTANCE_NONE
                if (blocked || !nm.areNotificationsEnabled()) return ActionResult.PermissionRequired
            }
            val smallIcon =
                context.resources
                    .getIdentifier("ic_notification", "drawable", context.packageName)
                    .takeIf { it != 0 }
                    ?: android.R.drawable.ic_dialog_info
            val largeIcon =
                runCatching {
                    val id = context.resources.getIdentifier("ic_launcher", "mipmap", context.packageName)
                    if (id != 0) BitmapFactory.decodeResource(context.resources, id) else null
                }.getOrNull()
            val notification =
                androidx.core.app.NotificationCompat
                    .Builder(context, NOTIFICATION_CHANNEL_ID)
                    .setContentTitle(title)
                    .setContentText(text)
                    .setContentIntent(shortcut)
                    .setOnlyAlertOnce(shortcut != null)
                    .setSmallIcon(smallIcon)
                    .setLargeIcon(largeIcon)
                    .setAutoCancel(true)
                    .build()
            if (shortcut != null) {
                nm.notify(text, NOTIFICATION_ID_BASE + (title.hashCode() and 0xFFF), notification)
                return ActionResult.NeedsUserAction
            }
            nm.notify(NOTIFICATION_ID_BASE + (title.hashCode() and 0xFFF), notification)

            // Optional Glyph pattern for the notification.
            if (!action.glyphPreset.isNullOrBlank()) {
                runGlyphPreset(action.glyphPreset!!)
                if (action.glyphTimeoutMs > 0) {
                    coroutineScope {
                        launch {
                            delay(action.glyphTimeoutMs.toLong())
                            glyphTurnOff()
                        }
                    }
                }
            }

            ActionResult.Success
        } catch (e: Exception) {
            ActionResult.Failure(e.message ?: "showNotification failed")
        }
    }

    // --- System settings toggles (Phase 4) ---

    private fun setAutoRotate(on: Boolean): ActionResult {
        return try {
            if (!Settings.System.canWrite(context)) return ActionResult.PermissionRequired
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.ACCELEROMETER_ROTATION,
                if (on) 1 else 0,
            )
            ActionResult.Success
        } catch (e: Exception) {
            ActionResult.Failure(e.message ?: "setAutoRotate failed")
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun setBluetooth(
        on: Boolean,
        source: Action,
        ctx: FireContext,
    ): ActionResult {
        // Try public API first (deprecated on API 33+ but functional on most Nothing OS builds)
        return try {
            val bm = context.getSystemService(BluetoothManager::class.java)
            val adapter =
                bm.adapter
                    ?: return executeShell(bluetoothCommand(on))
            val enabled = if (on) adapter.enable() else adapter.disable()
            if (enabled) {
                ActionResult.Success
            } else {
                shellOrPanel(
                    bluetoothCommand(on),
                    Settings.ACTION_BLUETOOTH_SETTINGS,
                    source,
                    ctx,
                    verify = { verifySettingIs("global", "bluetooth_on", if (on) "1" else "0") },
                    legacyCommand = listOf("svc", "bluetooth", if (on) "enable" else "disable"),
                )
            }
        } catch (_: SecurityException) {
            shellOrPanel(
                bluetoothCommand(on),
                Settings.ACTION_BLUETOOTH_SETTINGS,
                source,
                ctx,
                verify = { verifySettingIs("global", "bluetooth_on", if (on) "1" else "0") },
            )
        } catch (e: Exception) {
            // Public API failed — Shizuku, else the Bluetooth settings page
            shellOrPanel(
                bluetoothCommand(on),
                Settings.ACTION_BLUETOOTH_SETTINGS,
                source,
                ctx,
                verify = { verifySettingIs("global", "bluetooth_on", if (on) "1" else "0") },
            )
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun setWifi(
        on: Boolean,
        source: Action,
        ctx: FireContext,
    ): ActionResult {
        // WifiManager.setWifiEnabled() works on API <29. On API 29+ it throws or returns false.
        // Try public API first, fall back to Shizuku shell command.
        return try {
            val wm = context.getSystemService(android.net.wifi.WifiManager::class.java)

            @Suppress("DEPRECATION")
            val enabled = wm.setWifiEnabled(on)
            if (enabled) {
                ActionResult.Success
            } else {
                shellOrPanel(
                    wifiCommand(on),
                    connectivityPanel(),
                    source,
                    ctx,
                    verify = { verifyWifiIs(on) },
                    legacyCommand = platform.legacyWifiCommand(on),
                )
            }
        } catch (_: SecurityException) {
            shellOrPanel(
                wifiCommand(on),
                connectivityPanel(),
                source,
                ctx,
                verify = { verifyWifiIs(on) },
                legacyCommand = platform.legacyWifiCommand(on),
            )
        } catch (_: NoSuchMethodError) {
            // Method removed on newer API levels — Shizuku or the panel
            shellOrPanel(
                wifiCommand(on),
                connectivityPanel(),
                source,
                ctx,
                verify = { verifyWifiIs(on) },
                legacyCommand = platform.legacyWifiCommand(on),
            )
        } catch (e: Exception) {
            shellOrPanel(
                wifiCommand(on),
                connectivityPanel(),
                source,
                ctx,
                verify = { verifyWifiIs(on) },
                legacyCommand = platform.legacyWifiCommand(on),
            )
        }
    }

    private suspend fun writeSetting(action: Action.WriteSetting): ActionResult {
        // Validate key/value form before any write path (shell or public API)
        com.tdvorak.nothingmodes.engine.model.WriteSettingPolicy
            .validationError(action)
            ?.let { return ActionResult.Failure("$it (rejected by policy)") }
        // System namespace can use public Settings API with WRITE_SETTINGS permission
        if (action.namespace == SettingNamespace.SYSTEM) {
            return try {
                if (!Settings.System.canWrite(context)) return ActionResult.PermissionRequired
                val put =
                    runCatching {
                        Settings.System.putString(
                            context.contentResolver,
                            action.key,
                            action.value,
                        )
                    }.getOrDefault(false)
                if (put) {
                    ActionResult.Success
                } else {
                    executeShell(writeSettingCommand(action))
                }
            } catch (_: Exception) {
                executeShell(writeSettingCommand(action))
            }
        }
        return executeShell(writeSettingCommand(action))
    }

    private suspend fun setAirplaneMode(
        on: Boolean,
        source: Action,
        ctx: FireContext,
    ): ActionResult {
        // `cmd connectivity airplane-mode` toggles the radio and updates the
        // setting atomically (Android 12+); the AIRPLANE_MODE broadcast is
        // protected even for shell, so it is not usable.
        return shellOrPanel(
            platform.airplaneModeCommand(on),
            Settings.ACTION_AIRPLANE_MODE_SETTINGS,
            source,
            ctx,
            verify = {
                verifySettingIs("global", "airplane_mode_on", if (on) "1" else "0")
            },
        )
    }

    /**
     * Nothing OS feature flags (`nt_*`/`led_*`). Writes every namespace the
     * spec declares — some keys live in two tables and consumers read either —
     * then verifies the canonical one. Unknown keys fail; they can't be
     * trusted to exist.
     */
    private suspend fun setNothingFeature(
        action: Action.SetNothingFeature,
        ctx: FireContext,
    ): ActionResult {
        val spec =
            NothingFeatures.byKey(action.feature)
                ?: return ActionResult.Failure("unknown Nothing feature: ${action.feature}")
        val value = if (action.on) "1" else "0"
        val result =
            shellOrPanel(
                listOf("settings", "put", spec.namespaces.first(), spec.key, value),
                Settings.ACTION_SETTINGS,
                action,
                ctx,
                verify = { verifySettingIs(spec.namespaces.first(), spec.key, value) },
            )
        if (result is ActionResult.Success) {
            spec.namespaces.drop(1).forEach { ns ->
                executeShell(listOf("settings", "put", ns, spec.key, value))
            }
        }
        return result
    }

    private fun batterySaverCommand(on: Boolean) = platform.batterySaverCommand(on)

    // `settings put global data_saver` writes a dead key — Data Saver is the
    // NetworkPolicyManagerService restrict-background flag, reachable via shell.
    private fun dataSaverCommand(on: Boolean) = platform.dataSaverCommand(on)

    /**
     * Nothing OS master Glyph switch (`led_effect_enable`, Global). Off darkens
     * every Glyph feature device-wide — needs Shizuku, no panel fallback.
     */
    private suspend fun setGlyphInterface(on: Boolean): ActionResult =
        executeShell(
            listOf(
                "settings",
                "put",
                "global",
                "led_effect_enable",
                if (on) "1" else "0",
            ),
        )

    // stay_on_while_plugged_in is a bitmask (AC=1, USB=2, WIRELESS=4); the
    // platform "Stay awake" dev option writes 7. "2" alone would leave AC
    // wall charging out.
    private fun stayAwakeCommand(on: Boolean) =
        listOf(
            "settings",
            "put",
            "global",
            "stay_on_while_plugged_in",
            if (on) "7" else "0",
        )

    private fun nfcCommand(on: Boolean) =
        listOf(
            "svc",
            "nfc",
            if (on) "enable" else "disable",
        )

    private suspend fun setRefreshRate(hz: Int, action: Action, ctx: FireContext): ActionResult {
        // Nothing OS 5.0: the effective ceiling lives in system.peak_refresh_rate as a
        // float ("120.1"); the secure-table keys only carry a static mode id there, so
        // writes to them exit 0 while changing nothing. Write system first and verify,
        // keep the secure write for older builds, public write last.
        val hzValue = "$hz.1"
        val peak =
            executeShell(listOf("settings", "put", "system", "peak_refresh_rate", hzValue))
        if (peak is ActionResult.Success) {
            executeShell(listOf("settings", "put", "system", "min_refresh_rate", hzValue))
            if (verifySettingIs("system", "peak_refresh_rate", hzValue) != false) {
                return ActionResult.Success
            }
        }
        if (peak is ActionResult.ShizukuRequired) {
            return openPanel(Settings.ACTION_DISPLAY_SETTINGS, action, ctx)
        }
        val legacy =
            executeShell(listOf("settings", "put", "secure", "peak_refresh_rate", hz.toString()))
        if (legacy is ActionResult.Success) {
            executeShell(listOf("settings", "put", "secure", "min_refresh_rate", hz.toString()))
            return ActionResult.Success
        }
        return try {
            if (!Settings.System.canWrite(context)) return ActionResult.PermissionRequired
            Settings.System.putInt(context.contentResolver, "peak_refresh_rate", hz)
            Settings.System.putInt(context.contentResolver, "min_refresh_rate", hz)
            ActionResult.Success
        } catch (e: Exception) {
            ActionResult.Failure(e.message ?: "setRefreshRate failed")
        }
    }

    private fun setScreenRotation(orientation: ScreenOrientation): ActionResult {
        return try {
            if (!Settings.System.canWrite(context)) return ActionResult.PermissionRequired
            when (orientation) {
                ScreenOrientation.AUTO -> {
                    Settings.System.putInt(
                        context.contentResolver,
                        Settings.System.ACCELEROMETER_ROTATION,
                        1,
                    )
                }
                ScreenOrientation.PORTRAIT -> {
                    Settings.System.putInt(
                        context.contentResolver,
                        Settings.System.ACCELEROMETER_ROTATION,
                        0,
                    )
                    Settings.System.putInt(
                        context.contentResolver,
                        Settings.System.USER_ROTATION,
                        0, // PORTRAIT
                    )
                }
                ScreenOrientation.LANDSCAPE -> {
                    Settings.System.putInt(
                        context.contentResolver,
                        Settings.System.ACCELEROMETER_ROTATION,
                        0,
                    )
                    Settings.System.putInt(
                        context.contentResolver,
                        Settings.System.USER_ROTATION,
                        1, // LANDSCAPE
                    )
                }
            }
            ActionResult.Success
        } catch (e: Exception) {
            ActionResult.Failure(e.message ?: "setScreenRotation failed")
        }
    }

    private fun mediaControl(command: MediaCommand): ActionResult =
        try {
            val keyCode =
                when (command) {
                    MediaCommand.PLAY_PAUSE -> android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
                    MediaCommand.NEXT -> android.view.KeyEvent.KEYCODE_MEDIA_NEXT
                    MediaCommand.PREVIOUS -> android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS
                    MediaCommand.STOP -> android.view.KeyEvent.KEYCODE_MEDIA_STOP
                }
            val audioManager = context.getSystemService(android.media.AudioManager::class.java)
            // Try dispatchMediaKeyEvent first (works if app is media session owner)
            try {
                audioManager.dispatchMediaKeyEvent(
                    android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, keyCode),
                )
                audioManager.dispatchMediaKeyEvent(
                    android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, keyCode),
                )
                ActionResult.Success
            } catch (_: Exception) {
                // Fallback: send media button broadcast intent
                val intent =
                    Intent(Intent.ACTION_MEDIA_BUTTON).apply {
                        putExtra(
                            Intent.EXTRA_KEY_EVENT,
                            android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, keyCode),
                        )
                    }
                context.sendOrderedBroadcast(intent, null)
                intent.putExtra(
                    Intent.EXTRA_KEY_EVENT,
                    android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, keyCode),
                )
                context.sendOrderedBroadcast(intent, null)
                ActionResult.Success
            }
        } catch (e: Exception) {
            ActionResult.Failure(e.message ?: "mediaControl failed")
        }

    // --- Extended actions (Phase 5) ---

    @SuppressLint("MissingPermission")
    private suspend fun sendSms(
        number: String,
        text: String,
    ): ActionResult =
        try {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val smsManager = context.getSystemService(android.telephony.SmsManager::class.java)
                smsManager.sendTextMessage(number, null, text, null, null)
            }
            ActionResult.Success
        } catch (e: SecurityException) {
            ActionResult.PermissionRequired
        } catch (e: Exception) {
            ActionResult.Failure(e.message ?: "sendSms failed")
        }

    private suspend fun takeScreenshot(): ActionResult {
        val sh = shellFactory?.resolve() ?: return ActionResult.ShizukuRequired
        return try {
            val bytes = DeviceTools(context, sh).capture()
            val file = File(context.cacheDir, "nothingmodes_screenshot.png")
            file.writeBytes(bytes)
            ActionResult.Success
        } catch (e: Exception) {
            ActionResult.Failure(e.message ?: "screenshot failed")
        }
    }

    private fun lockScreen(): ActionResult {
        if (!FeatureFlags.enableLockScreen) {
            return ActionResult.Unsupported
        }
        return try {
            val dm = context.getSystemService(android.app.admin.DevicePolicyManager::class.java)
            val comp = CapabilityDetector.deviceAdminComponent(context)
            if (dm.isAdminActive(comp)) {
                dm.lockNow()
                ActionResult.Success
            } else {
                ActionResult.PermissionRequired
            }
        } catch (e: Exception) {
            ActionResult.Failure(e.message ?: "lockScreen failed")
        }
    }

    private suspend fun setLocationMode(
        mode: com.tdvorak.nothingmodes.engine.model.LocationMode,
        source: Action,
        ctx: FireContext,
    ): ActionResult {
        val value =
            when (mode) {
                com.tdvorak.nothingmodes.engine.model.LocationMode.HIGH_ACCURACY -> 3
                com.tdvorak.nothingmodes.engine.model.LocationMode.BATTERY_SAVING -> 2
                com.tdvorak.nothingmodes.engine.model.LocationMode.DEVICE_ONLY -> 1
                com.tdvorak.nothingmodes.engine.model.LocationMode.OFF -> 0
            }
        // LOCATION_MODE lives in Settings.Secure — privileged shell first.
        val shell =
            executeShell(
                listOf("settings", "put", "secure", Settings.Secure.LOCATION_MODE, value.toString()),
            )
        if (shell !is ActionResult.ShizukuRequired) return shell
        return try {
            Settings.Secure.putInt(context.contentResolver, Settings.Secure.LOCATION_MODE, value)
            ActionResult.Success
        } catch (e: SecurityException) {
            openPanel(Settings.ACTION_LOCATION_SOURCE_SETTINGS, source, ctx)
        } catch (e: Exception) {
            ActionResult.Failure(e.message ?: "setLocationMode failed")
        }
    }

    // --- Settings & clock batch ---

    private fun secureToggleCommand(
        key: String,
        on: Boolean,
    ) = listOf("settings", "put", "secure", key, if (on) "1" else "0")

    private suspend fun setFontScale(scale: Float): ActionResult {
        val clamped = scale.coerceIn(0.85f, 1.3f)
        // Public path first (WRITE_SETTINGS); privileged shell as fallback.
        val written =
            try {
                Settings.System.canWrite(context) &&
                    Settings.System.putFloat(
                        context.contentResolver,
                        Settings.System.FONT_SCALE,
                        clamped,
                    )
            } catch (_: Exception) {
                false
            }
        if (written) return ActionResult.Success
        val shell =
            executeShell(listOf("settings", "put", "system", "font_scale", clamped.toString()))
        return if (shell is ActionResult.ShizukuRequired) ActionResult.PermissionRequired else shell
    }

    private suspend fun setNightLight(
        action: Action.SetNightLight,
        ctx: FireContext,
    ): ActionResult {
        // night_display_* lives in Settings.Secure — shell first, Night Light
        // panel as the unprivileged fallback.
        val commands =
            buildList {
                if (action.on && action.temperature != null) {
                    add(
                        listOf(
                            "settings", "put", "secure",
                            "night_display_color_temperature", action.temperature.toString(),
                        ),
                    )
                }
                add(
                    listOf(
                        "settings", "put", "secure",
                        "night_display_activated", if (action.on) "1" else "0",
                    ),
                )
            }
        return shellAllOrPanel(commands, Settings.ACTION_NIGHT_DISPLAY_SETTINGS, action, ctx)
    }

    private suspend fun setSensorPrivacy(
        action: Action.SetSensorPrivacy,
        ctx: FireContext,
    ): ActionResult {
        // `cmd sensor_privacy enable|disable USER_ID SENSOR` — enable blocks
        // the sensor. Android 16+ takes a name ("microphone"/"camera"); older
        // builds take the SensorPrivacyManager int id (1 = mic, 2 = camera).
        val (name, id) =
            when (action.sensor) {
                PrivacySensor.MIC -> "microphone" to 1
                PrivacySensor.CAMERA -> "camera" to 2
            }
        val verb = if (action.blocked) "enable" else "disable"
        // `cmd` can fail under a bare Shizuku exec; `sh -c` gives it a real shell.
        var result =
            executeShell(listOf("sh", "-c", "cmd sensor_privacy $verb 0 $name"))
        if (result is ActionResult.Failure) {
            result = executeShell(listOf("cmd", "sensor_privacy", verb, "0", name))
        }
        if (result is ActionResult.Failure) {
            result = executeShell(listOf("cmd", "sensor_privacy", verb, "0", id.toString()))
        }
        if (result !is ActionResult.ShizukuRequired) return result
        return openPanel(Settings.ACTION_PRIVACY_SETTINGS, action, ctx)
    }

    private fun setAlarm(
        action: Action.SetAlarm,
        ctx: FireContext,
    ): ActionResult {
        deferIfLocked(action, ctx)?.let { return it }
        return try {
            val intent =
                Intent(AlarmClock.ACTION_SET_ALARM).apply {
                    putExtra(AlarmClock.EXTRA_HOUR, action.hour.coerceIn(0, 23))
                    putExtra(AlarmClock.EXTRA_MINUTES, action.minute.coerceIn(0, 59))
                    if (action.label.isNotBlank()) putExtra(AlarmClock.EXTRA_MESSAGE, action.label)
                    putExtra(AlarmClock.EXTRA_SKIP_UI, action.skipUi)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            context.startActivity(intent)
            if (action.skipUi) ActionResult.Success else ActionResult.NeedsUserAction
        } catch (e: ActivityNotFoundException) {
            ActionResult.Unsupported
        } catch (e: Exception) {
            ActionResult.Failure(e.message ?: "setAlarm failed")
        }
    }

    private fun setTimerAction(
        action: Action.SetTimer,
        ctx: FireContext,
    ): ActionResult {
        deferIfLocked(action, ctx)?.let { return it }
        return try {
            val intent =
                Intent(AlarmClock.ACTION_SET_TIMER).apply {
                    putExtra(AlarmClock.EXTRA_LENGTH, action.seconds.coerceAtLeast(1).toString())
                    if (action.label.isNotBlank()) putExtra(AlarmClock.EXTRA_MESSAGE, action.label)
                    putExtra(AlarmClock.EXTRA_SKIP_UI, action.skipUi)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            context.startActivity(intent)
            if (action.skipUi) ActionResult.Success else ActionResult.NeedsUserAction
        } catch (e: ActivityNotFoundException) {
            ActionResult.Unsupported
        } catch (e: Exception) {
            ActionResult.Failure(e.message ?: "setTimer failed")
        }
    }

    private fun openClock(
        action: Action.OpenClock,
        ctx: FireContext,
    ): ActionResult {
        deferIfLocked(action, ctx)?.let { return it }
        val intentAction =
            when (action.section) {
                ClockSection.ALARMS -> AlarmClock.ACTION_SHOW_ALARMS
                ClockSection.TIMERS -> AlarmClock.ACTION_SHOW_TIMERS
            }
        return try {
            context.startActivity(Intent(intentAction).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            ActionResult.NeedsUserAction
        } catch (e: ActivityNotFoundException) {
            ActionResult.Unsupported
        } catch (e: Exception) {
            ActionResult.Failure(e.message ?: "openClock failed")
        }
    }

    // NotificationManager.cancelAll only cancels our own posts — clearing the
    // shade requires the bound NotificationListenerService. Absent hook means
    // the user never granted (or the system hasn't bound) notification access.
    private fun clearNotifications(): ActionResult {
        val clearAll = ActiveNotifications.clearAll ?: return ActionResult.PermissionRequired
        return try {
            clearAll()
            ActionResult.Success
        } catch (e: Exception) {
            ActionResult.Failure(e.message ?: "clearNotifications failed")
        }
    }

    /**
     * Connect the relevant Glyph provider before a glyph action runs. The DI
     * singleton may have been un-inited by another component or by the system.
     */
    private suspend fun expandTemplates(
        raw: String,
        context: FireContext,
    ): String {
        if (!raw.contains('{')) return raw
        val state = runCatching { stateProvider?.read() }.getOrNull()
        val vars = variableStore?.all().orEmpty()
        return TemplateSubstitutor.expand(raw, state = state, context = context, userVars = vars)
    }

    private suspend fun ensureForAction(action: Action): Boolean =
        when (action) {
            is Action.WithPolicy -> ensureForAction(action.action)
            is Action.Conditional -> ensureForAction(action.action)
            is Action.SetGlyph,
            is Action.GlyphAnimate,
            -> ensureStripe()
            is Action.GlyphProgress -> ensureStripeOrMatrix()
            is Action.SetGlyphMatrix,
            is Action.GlyphText,
            is Action.GlyphScrollingText,
            is Action.GlyphPreset,
            is Action.GlyphIcon,
            is Action.GlyphNumber,
            is Action.GlyphCountdown,
            is Action.GlyphMusic,
            -> ensureMatrix()
            is Action.GlyphTurnOff -> ensureStripeOrMatrix()
            else -> true
        }

    private suspend fun ensureStripe(): Boolean = glyphProvider?.ensureConnected() ?: false

    private suspend fun ensureMatrix(): Boolean = glyphMatrixProvider?.ensureConnected() ?: false

    private suspend fun ensureStripeOrMatrix(): Boolean =
        coroutineScope {
            val s = async { glyphProvider?.ensureConnected() ?: false }
            val m = async { glyphMatrixProvider?.ensureConnected() ?: false }
            s.await() || m.await()
        }

    /**
     * Nothing OS reverts settings written while the keyguard is locked —
     * e.g. `reduce_bright_colors_activated` springs back to the pre-lock
     * value the instant the user unlocks. Successful writes are queued and
     * replayed by the unlock drain so the mode's final state wins.
     * Replayed actions re-enqueue harmlessly if the device is still locked.
     */
    private fun fenceLockedWrite(
        action: Action,
        ctx: FireContext,
        result: ActionResult,
    ) {
        if (result != ActionResult.Success) return
        if (action.isGlyphAction || action is Action.GlyphTurnOff) return
        if (action.affectedSettings.isEmpty()) return
        if (ctx.eventId.startsWith("interval:")) return
        val store = lockedWriteStore ?: return
        val km = context.getSystemService(KeyguardManager::class.java) ?: return
        if (!km.isDeviceLocked) return
        store.enqueue(ctx.automationId, action)
    }

    companion object {
        private val MAC_ADDRESS = Regex("^[0-9A-Fa-f]{2}(:[0-9A-Fa-f]{2}){5}$")
        private const val RADIO_WAIT_STEPS = 10
        private const val RADIO_WAIT_STEP_MS = 500L
        private const val GATT_OPEN_WAIT_MS = 1_500L
        private const val NOTIFICATION_CHANNEL_ID = "automation_notifications"
        private const val NOTIFICATION_ID_BASE = 2000
        private const val NOTIFICATION_ID_CLEANUP_OFFSET = 0x1001
        private const val VERIFY_ATTEMPTS = 4
        private const val VERIFY_SETTLE_MS = 700L
        // `cmd wifi status` prints "Wi-Fi is enabled|disabled" (AOSP) —
        // OEM builds sometimes drop the hyphen.
        // Line-anchored: `cmd wifi status` also prints "Wifi scanning is only
        // available when wifi is enabled" — a decoy match when unanchored.
        private val WIFI_STATUS_RE =
            Regex("^Wi-?Fi is (enabled|disabled)", setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE))
        private const val MAX_DRAIN_BYTES = 256 * 1024
        private val HTTP_HEADER_NAME = Regex("""[!#$%&'*+.^_`|~A-Za-z0-9-]+""")
        private const val MAX_AUTOMATION_CHAIN_DEPTH = 8

        /** Factory: creates a RealActionExecutor with all Android controllers. */
        fun create(
            context: Context,
            shellFactory: PrivilegedShellFactory? = null,
            glyphProvider: NothingGlyphProvider? = null,
            glyphMatrixProvider: NothingGlyphMatrixProvider? = null,
            pendingUnlockStore: PendingUnlockStore? = null,
            lockedWriteStore: PendingUnlockStore? = null,
            modeRunner: (suspend (String, Int) -> ActionResult)? = null,
            modeEnabler: (suspend (String, Boolean) -> ActionResult)? = null,
            variableStore: VariableStore? = null,
            stateProvider: StateProvider? = null,
        ): RealActionExecutor =
            RealActionExecutor(
                context = context.applicationContext,
                brightness = AndroidBrightnessController(context),
                extraDim = AndroidExtraDimController(context),
                dnd = AndroidDndController(context),
                volume = AndroidVolumeController(context),
                screenTimeout = AndroidScreenTimeoutController(context),
                wallpaper = AndroidWallpaperController(context),
                darkMode = AndroidDarkModeController(context),
                ringer = AndroidRingerController(context),
                shellFactory = shellFactory,
                glyphProvider = glyphProvider,
                glyphMatrixProvider = glyphMatrixProvider,
                pendingUnlockStore = pendingUnlockStore,
                lockedWriteStore = lockedWriteStore,
                modeRunner = modeRunner,
                modeEnabler = modeEnabler,
                variableStore = variableStore,
                stateProvider = stateProvider,
            )
    }
}

/** Maps ControllerResult to ActionResult. */
fun ControllerResult.toActionResult(): ActionResult =
    when (this) {
        is ControllerResult.Success -> ActionResult.Success
        is ControllerResult.Failure -> ActionResult.Failure(reason)
        is ControllerResult.Unsupported -> ActionResult.Unsupported
        is ControllerResult.PermissionRequired -> ActionResult.PermissionRequired
    }
