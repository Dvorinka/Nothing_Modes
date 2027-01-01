package com.tdvorak.nothingmodes.capabilities.controllers

import android.accessibilityservice.AccessibilityServiceInfo
import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Point
import android.graphics.Rect
import android.hardware.display.DisplayManager
import android.hardware.input.InputManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.Display
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityManager
import com.tdvorak.nothingmodes.capabilities.SdkCompat

/**
 * Ultra-dim overlay: a black, untouchable window over the whole screen so the
 * display can go darker than the hardware minimum.
 *
 * Two window hosts, picked per attach:
 *  - [DimOverlayAccessibilityService] (preferred): TYPE_ACCESSIBILITY_OVERLAY
 *    is a trusted overlay — touches pass through unflagged, so secure UIs
 *    (sign-in sheets, permission dialogs, account pickers) keep working at any
 *    intensity.
 *  - Fallback: TYPE_APPLICATION_OVERLAY — needs "display over other apps".
 *    This host is untrusted by Android's input protections. Android's
 *    compositor dim layer cannot be used here: it is a separate system-owned
 *    occluding window and blocks input outright, so the fallback dims the
 *    overlay window directly. Since Android 12, untrusted pass-through
 *    overlays are capped at the maximum obscuring opacity (normally 80%);
 *    touches then pass, but secure UIs may still treat them as obscured. The
 *    accessibility host is the only tap-safe full-intensity path.
 *
 * The window is sized to the real display bounds (not MATCH_PARENT, which can
 * stop short of nav-bar/cutout regions) and re-sized on display rotation.
 * Window ops must run on a thread with a Looper — everything is marshalled to
 * main. [percent] reflects the last requested level so callers stay sync.
 */
// StaticFieldLeak: views are only ever built on applicationContext or the
// bound accessibility service — applyShow is invoked with those exclusively.
@SuppressLint("StaticFieldLeak")
object UltraDimController {
    private const val TAG = "UltraDim"
    private const val PREFS = "ultra_dim_controller"
    private const val KEY_PERCENT = "percent"
    private const val KEY_BASELINE_PERCENT = "baseline_percent"
    private const val KEY_PAUSE_ENDS_AT = "pause_ends_at"
    private const val KEY_PAUSE_INDEFINITE = "pause_indefinite"
    private const val KEY_SECURE_SURFACE_HIDDEN = "secure_surface_hidden"
    private const val KEY_SHIELD_APPS = "shield_apps"
    private const val KEY_BRIGHTNESS_FALLBACK = "brightness_fallback"
    private const val KEY_BRIGHTNESS_ACTIVE = "brightness_fallback_active"
    private const val KEY_BRIGHTNESS_ORIGINAL = "brightness_original"
    private const val KEY_BRIGHTNESS_MODE_ORIGINAL = "brightness_mode_original"
    private const val KEY_BRIGHTNESS_APPLIED = "brightness_applied"
    private val TRANSIENT_WINDOW_PACKAGES =
        setOf(
            "com.google.android.inputmethod.latin",
            "com.samsung.android.honeyboard",
            "com.android.inputmethod.latin",
        )
    private val mainHandler = Handler(Looper.getMainLooper())

    /** Test clock — production always uses the wall clock. */
    internal var nowMillis: () -> Long = { System.currentTimeMillis() }

    /** Percent 0 = off, 1-100 = overlay opacity. */
    @Volatile
    var percent: Int = 0
        private set

    /**
     * The level set by the last deliberate show() (mode action, QS tile).
     * [adjustTo] changes [percent] without touching this, so a temporary dip
     * can snap back to the mode-configured level.
     */
    @Volatile
    var baselinePercent: Int = 0
        private set

    val isActive: Boolean
        get() = percent > 0

    /** True while the configured dim level is intentionally hidden for interaction. */
    val isInteractionPaused: Boolean
        get() = secureSurfaceHidden || timedPauseHidden

    /** True while a user-requested pause (timed or indefinite) is active. */
    val isTimedPauseActive: Boolean
        get() = timedPauseHidden && (pauseIndefinite || (timedPauseEndsAt ?: 0L) > nowMillis())

    /** True while the dimmer stays paused until the user resumes it. */
    val isPausedIndefinitely: Boolean
        get() = timedPauseHidden && pauseIndefinite

    /** Wall-clock end of the active timed pause, or null when unpaused or indefinite. */
    val timedPauseEndsAtMillis: Long?
        get() = timedPauseEndsAt?.takeIf { timedPauseHidden && !pauseIndefinite }

    /** Remaining pause time in milliseconds, clamped at zero. */
    fun pauseRemainingMillis(now: Long = nowMillis()): Long {
        if (pauseIndefinite) return 0L
        return ((timedPauseEndsAt ?: 0L) - now).coerceAtLeast(0L)
    }

    /** Fired when the pause deadline changes; null means the pause ended/cleared. */
    @Volatile
    var onPauseDeadlineChanged: ((Long?) -> Unit)? = null

    /** Trusted accessibility windows do not need secure-surface pausing. */
    val hasTrustedHost: Boolean
        get() = trustedHost != null

    /** Fired on the main thread after every effective intensity change (0 = off). */
    @Volatile
    var onChanged: ((Int) -> Unit)? = null

    /** Last non-self foreground app, used by the "Hide in this app" action. */
    @Volatile
    var lastForegroundPackage: String? = null
        private set

    /** Fired when the shield/foreground package changes; refreshes notification actions. */
    @Volatile
    var onForegroundChangeCallback: ((String?) -> Unit)? = null

    /** Test seam for Settings.System.canWrite in Robolectric. */
    internal var canWriteSystemSettings: (Context) -> Boolean = { Settings.System.canWrite(it) }

    /** Test seam for Usage Access detection. */
    internal var hasUsageAccess: (Context) -> Boolean = { SdkCompat.hasUsageAccess(it) }

    @Volatile
    private var brightnessFallbackActive = false

    fun canDrawOverlays(context: Context): Boolean = Settings.canDrawOverlays(context)

    /** True when any window path is usable right now. */
    fun canDim(context: Context): Boolean = canDrawOverlays(context) || trustedHost != null

    /**
     * True when the dim accessibility service is declared in this build —
     * the Play manifest strips it, so the trusted-host fix can't be offered
     * there regardless of settings state.
     */
    fun serviceDeclared(context: Context): Boolean =
        runCatching {
            context.packageManager.getServiceInfo(
                ComponentName(context, DimOverlayAccessibilityService::class.java),
                0,
            )
            true
        }.getOrDefault(false)

    /** True when the user enabled the dim accessibility service in system settings. */
    fun accessibilityServiceEnabled(context: Context): Boolean {
        val am = context.getSystemService(AccessibilityManager::class.java) ?: return false
        val expected = ComponentName(context, DimOverlayAccessibilityService::class.java)
        return runCatching {
            am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK).any {
                val info = it.resolveInfo.serviceInfo
                info.packageName == expected.packageName && info.name == expected.className
            }
        }.getOrDefault(false)
    }

    /** Returns true when the window was actually requested. */
    fun show(
        context: Context,
        percent: Int,
    ): Boolean {
        val clamped = percent.coerceIn(1, 100)
        baselinePercent = clamped
        clearTimedPause(context)
        return apply(context, clamped)
    }

    /**
     * Temporary intensity change (notification buttons, adjust panel). Does
     * not move [baselinePercent]; 0 hides the overlay.
     */
    fun adjustTo(
        context: Context,
        percent: Int,
    ) {
        val clamped = percent.coerceIn(0, 100)
        if (clamped <= 0) {
            hide(context)
            return
        }
        apply(context, clamped)
    }

    /** Snap back to the last deliberate level after a temporary [adjustTo]. */
    fun resetToBaseline(context: Context) {
        val baseline = baselinePercent
        clearTimedPause(context)
        if (baseline > 0) apply(context, baseline) else hide(context)
    }

    /**
     * Temporarily remove the window without forgetting the active level.
     * Used when Android's secure surfaces reject touches underneath an
     * untrusted overlay, and exposed as a manual escape hatch.
     */
    fun pauseFor(
        context: Context,
        durationMs: Long,
    ): Boolean {
        if (!isActive || durationMs <= 0) return false
        val appContext = context.applicationContext
        val now = nowMillis()
        // Repeated presses stack: extend the existing deadline instead of
        // silently replacing whatever pause time was still left.
        val base = timedPauseEndsAt?.takeIf { it > now } ?: now
        armTimedPause(appContext, base + durationMs)
        postRefresh(appContext)
        return true
    }

    /**
     * Hide the dimmer without a deadline until the user resumes it or turns
     * it off. Already-active timed pauses can be promoted to indefinite.
     */
    fun pauseIndefinitely(context: Context): Boolean {
        if (!isActive) return false
        val appContext = context.applicationContext
        timedPauseGeneration++
        timedPauseHidden = true
        pauseIndefinite = true
        timedPauseEndsAt = null
        persistState(appContext)
        notifyPauseDeadlineChanged(null)
        postRefresh(appContext)
        return true
    }

    /**
     * Move the active pause deadline. Negative deltas shorten it; crossing
     * the present resumes immediately. Positive deltas work from an unpaused
     * state too, so one code path backs every "+N minutes" control.
     */
    fun adjustPauseBy(
        context: Context,
        deltaMs: Long,
    ): Boolean {
        if (!isActive || deltaMs == 0L) return false
        if (!timedPauseHidden || pauseIndefinite) return deltaMs > 0 && pauseFor(context, deltaMs)
        val current = timedPauseEndsAt ?: return false
        val updated = current + deltaMs
        if (updated <= nowMillis()) return resumePause(context)
        val appContext = context.applicationContext
        armTimedPause(appContext, updated)
        postRefresh(appContext)
        return true
    }

    /** End a timed pause now and restore the configured dim level. */
    fun resumePause(context: Context): Boolean {
        if (!timedPauseHidden) return false
        val appContext = context.applicationContext
        clearTimedPause(appContext)
        postRefresh(appContext)
        return true
    }

    /**
     * Rehydrate the desired dim/pause state after process death. The overlay
     * window itself always dies with its process; this is what lets the pause
     * expiry alarm or the next app start put it back honestly.
     */
    fun restorePersistedState(context: Context): Boolean {
        val prefs = prefs(context)
        val appContext = context.applicationContext
        // A process killed while brightness fallback was active must never
        // leave the system brightness stuck low; restore before re-evaluating.
        releaseBrightnessFallback(appContext)
        val storedPercent = prefs.getInt(KEY_PERCENT, 0).coerceIn(0, 100)
        if (storedPercent <= 0) return false
        percent = storedPercent
        baselinePercent = prefs.getInt(KEY_BASELINE_PERCENT, storedPercent).coerceIn(0, 100)
        // Without a foreground observer (Usage Access or the accessibility
        // host), a persisted shield state can never be cleared automatically;
        // fail open so the overlay cannot stay hidden forever after restart.
        val canObserveForeground = hasUsageAccess(context) || hasTrustedHost
        secureSurfaceHidden = prefs.getBoolean(KEY_SECURE_SURFACE_HIDDEN, false) && canObserveForeground
        val pauseEndsAt = prefs.getLong(KEY_PAUSE_ENDS_AT, 0L)
        val pauseIndefiniteStored = prefs.getBoolean(KEY_PAUSE_INDEFINITE, false)
        if (pauseIndefiniteStored) {
            timedPauseGeneration++
            timedPauseHidden = true
            pauseIndefinite = true
            timedPauseEndsAt = null
            notifyPauseDeadlineChanged(null)
            postRefresh(appContext)
        } else if (pauseEndsAt > nowMillis()) {
            armTimedPause(appContext, pauseEndsAt)
            postRefresh(appContext)
        } else {
            timedPauseGeneration++
            timedPauseHidden = false
            pauseIndefinite = false
            timedPauseEndsAt = null
            notifyPauseDeadlineChanged(null)
            apply(appContext, storedPercent)
        }
        return true
    }

    /** Hide or restore the live window while a secure package is foregrounded. */
    fun setSecureSurfaceHidden(
        context: Context,
        hidden: Boolean,
    ) {
        if (secureSurfaceHidden == hidden) return
        secureSurfaceHidden = hidden
        val appContext = context.applicationContext
        persistState(appContext)
        postRefresh(appContext)
    }

    /** Package exceptions managed by the user from the Ultra Dim panel/notification. */
    fun shieldPackages(context: Context): Set<String> =
        prefs(context)
            .getStringSet(KEY_SHIELD_APPS, emptySet())
            .orEmpty()
            .mapNotNull { it?.trim() }
            .filter { it.isNotEmpty() }
            .toSet()

    fun isShieldedPackage(
        context: Context,
        packageName: String?,
    ): Boolean = SecureSurfacePolicy.isShielded(packageName, shieldPackages(context))

    fun addShieldPackage(
        context: Context,
        packageName: String,
    ): Boolean {
        val appContext = context.applicationContext
        val pkg = packageName.trim()
        if (pkg.isEmpty() || pkg == appContext.packageName) return false
        // Built-in security surfaces are always shielded; no need to duplicate
        // them in the user-managed exception list.
        if (SecureSurfacePolicy.isSecureSurface(pkg)) return false
        val current = shieldPackages(appContext).toMutableSet()
        if (!current.add(pkg)) return false
        prefs(appContext).edit().putStringSet(KEY_SHIELD_APPS, current).commit()
        if (lastForegroundPackage == pkg) setSecureSurfaceHidden(appContext, true)
        return true
    }

    fun removeShieldPackage(
        context: Context,
        packageName: String,
    ): Boolean {
        val appContext = context.applicationContext
        val pkg = packageName.trim()
        val current = shieldPackages(appContext).toMutableSet()
        if (!current.remove(pkg)) return false
        prefs(appContext).edit().putStringSet(KEY_SHIELD_APPS, current).commit()
        if (lastForegroundPackage == pkg) {
            setSecureSurfaceHidden(appContext, SecureSurfacePolicy.isShielded(pkg, current))
        }
        return true
    }

    /**
     * Adds the last non-self foreground app to the shield list. Used by the
     * notification action while the user is stuck in an overlay-blocking app.
     */
    fun shieldCurrentForegroundApp(context: Context): String? {
        val appContext = context.applicationContext
        val pkg = lastForegroundPackage ?: return null
        addShieldPackage(appContext, pkg)
        if (SecureSurfacePolicy.isShielded(pkg, shieldPackages(appContext))) {
            setSecureSurfaceHidden(appContext, true)
        }
        return pkg
    }

    /**
     * Central foreground-package hook for UsageStats and the accessibility
     * host. Shielded packages hide the overlay regardless of whether the
     * accessibility host is available, because apps can reject even trusted
     * overlays via their own obscure-touch or hide-overlay flags.
     */
    fun onForegroundPackageChanged(
        context: Context,
        packageName: String?,
    ) {
        val appContext = context.applicationContext
        val pkg = packageName?.trim().takeUnless { it.isNullOrEmpty() } ?: return
        if (pkg in TRANSIENT_WINDOW_PACKAGES ||
            pkg.contains("inputmethod", ignoreCase = true) ||
            pkg.contains("keyboard", ignoreCase = true)
        ) return
        if (pkg == appContext.packageName) {
            setSecureSurfaceHidden(appContext, false)
            return
        }
        // SystemUI windows are transient (shade, dialogs); the accessibility
        // host skips them too, otherwise the overlay would blink off whenever
        // a system window briefly reports foreground.
        if (pkg == "com.android.systemui") return
        val changed = lastForegroundPackage != pkg
        lastForegroundPackage = pkg
        setSecureSurfaceHidden(appContext, SecureSurfacePolicy.isShielded(pkg, shieldPackages(appContext)))
        if (changed) {
            runCatching { onForegroundChangeCallback?.invoke(pkg) }
                .onFailure { Log.w(TAG, "onForegroundChangeCallback failed", it) }
        }
    }

    /** Optional brightness-only fallback while shielded apps block the overlay. */
    fun brightnessFallbackEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_BRIGHTNESS_FALLBACK, true)

    fun setBrightnessFallbackEnabled(
        context: Context,
        enabled: Boolean,
    ) {
        val appContext = context.applicationContext
        prefs(appContext).edit().putBoolean(KEY_BRIGHTNESS_FALLBACK, enabled).commit()
        postRefresh(appContext)
    }

    fun canWriteSystemBrightness(context: Context): Boolean = canWriteSystemSettings(context)

    fun writeSettingsPermissionIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_MANAGE_WRITE_SETTINGS,
            Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    private fun clearTimedPause(context: Context? = null) {
        timedPauseGeneration++
        timedPauseHidden = false
        pauseIndefinite = false
        timedPauseEndsAt = null
        context?.let {
            persistState(it)
            notifyPauseDeadlineChanged(null)
        }
    }

    private fun armTimedPause(
        context: Context,
        untilMillis: Long,
    ) {
        timedPauseHidden = true
        pauseIndefinite = false
        timedPauseEndsAt = untilMillis
        val generation = ++timedPauseGeneration
        val delay = (untilMillis - nowMillis()).coerceAtLeast(0L)
        mainHandler.postDelayed({ finishTimedPause(context, generation) }, delay)
        persistState(context)
        notifyPauseDeadlineChanged(untilMillis)
    }

    private fun finishTimedPause(
        context: Context,
        generation: Int,
    ) {
        if (generation != timedPauseGeneration) return
        val until = timedPauseEndsAt ?: return
        if (until > nowMillis()) return
        timedPauseHidden = false
        timedPauseEndsAt = null
        persistState(context)
        notifyPauseDeadlineChanged(null)
        postRefresh(context)
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun persistState(context: Context) {
        prefs(context)
            .edit()
            .putInt(KEY_PERCENT, percent)
            .putInt(KEY_BASELINE_PERCENT, baselinePercent)
            .putLong(KEY_PAUSE_ENDS_AT, timedPauseEndsAt ?: 0L)
            .putBoolean(KEY_PAUSE_INDEFINITE, pauseIndefinite)
            .putBoolean(KEY_SECURE_SURFACE_HIDDEN, secureSurfaceHidden)
            // Durability beats async-write convenience here: Android often
            // reclaims the process precisely while the dimmer is paused.
            .commit()
    }

    private fun notifyPauseDeadlineChanged(untilMillis: Long?) {
        runCatching { onPauseDeadlineChanged?.invoke(untilMillis) }
            .onFailure { Log.w(TAG, "onPauseDeadlineChanged failed", it) }
    }

    private fun apply(
        context: Context,
        percent: Int,
    ): Boolean {
        this.percent = percent
        val appContext = context.applicationContext
        persistState(appContext)
        postRefresh(appContext)
        return true
    }

    fun hide(context: Context) {
        percent = 0
        baselinePercent = 0
        secureSurfaceHidden = false
        val appContext = context.applicationContext
        clearTimedPause(appContext)
        postRefresh(appContext)
    }

    /** Called by [DimOverlayAccessibilityService] when it binds. */
    fun attachTrustedHost(service: DimOverlayAccessibilityService) {
        val wm = service.getSystemService(WindowManager::class.java) ?: return
        mainHandler.post {
            trustedHost = Host(service, wm, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY)
            // Migrate a live fallback window onto the trusted host.
            postRefresh(service.applicationContext)
        }
    }

    /** Called when the accessibility service unbinds or dies. */
    fun detachTrustedHost(service: DimOverlayAccessibilityService) {
        mainHandler.post {
            if (trustedHost?.context !== service) return@post
            trustedHost = null
            val appContext = service.applicationContext
            if (percent > 0 && !canDrawOverlays(service)) {
                percent = 0
                baselinePercent = 0
                secureSurfaceHidden = false
            }
            // The system already tore the accessibility window down; drop our
            // refs and re-add through the fallback path when possible.
            persistState(appContext)
            postRefresh(appContext)
        }
    }

    /** Opens the system page where the user grants the overlay permission. */
    fun permissionIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    /** Opens system accessibility settings so the user can enable the trusted host. */
    fun accessibilitySettingsIntent(): Intent =
        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    /** A live window target: context for the view plus its WindowManager. */
    private class Host(
        val context: Context,
        val windowManager: WindowManager,
        val windowType: Int,
    )

    @Volatile
    private var trustedHost: Host? = null

    @Volatile
    private var overlayView: View? = null

    @Volatile
    private var secureSurfaceHidden = false

    @Volatile
    private var timedPauseHidden = false

    @Volatile
    private var pauseIndefinite = false

    @Volatile
    private var timedPauseEndsAt: Long? = null

    @Volatile
    private var timedPauseGeneration = 0

    @Volatile
    private var attachedHost: Host? = null
    private var appliedWidth = 0
    private var appliedHeight = 0
    private var appliedAlpha = -1f
    private var displayListener: DisplayManager.DisplayListener? = null
    private var displayManager: DisplayManager? = null

    private fun fallbackHost(context: Context): Host? {
        if (!canDrawOverlays(context)) return null
        val wm = context.getSystemService(WindowManager::class.java) ?: return null
        return Host(
            context.applicationContext,
            wm,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        )
    }

    /** Apply both dimming hosts from the current state; always safe on main. */
    private fun postRefresh(context: Context) {
        val appContext = context.applicationContext
        mainHandler.post {
            if (percent > 0 && !isInteractionPaused) {
                applyShow(appContext)
            } else {
                removeView(appContext)
            }
            syncBrightnessFallback(appContext)
            notifyChanged()
        }
    }

    /** Lowers real system brightness while a shielded app hides the overlay. */
    private fun syncBrightnessFallback(context: Context) {
        val wanted =
            percent > 0 &&
                secureSurfaceHidden &&
                !timedPauseHidden &&
                brightnessFallbackEnabled(context) &&
                canWriteSystemSettings(context)
        if (wanted) {
            engageBrightnessFallback(context, percent)
        } else {
            releaseBrightnessFallback(context)
        }
    }

    private fun engageBrightnessFallback(
        context: Context,
        percent: Int,
    ) {
        val resolver = context.contentResolver
        val prefs = prefs(context)
        if (!brightnessFallbackActive) {
            val originalBrightness =
                runCatching {
                    Settings.System.getInt(resolver, Settings.System.SCREEN_BRIGHTNESS)
                }.getOrNull() ?: return
            val originalMode =
                runCatching {
                    Settings.System.getInt(resolver, Settings.System.SCREEN_BRIGHTNESS_MODE)
                }.getOrDefault(-1)
            prefs
                .edit()
                .putInt(KEY_BRIGHTNESS_ORIGINAL, originalBrightness)
                .putInt(KEY_BRIGHTNESS_MODE_ORIGINAL, originalMode)
                .putBoolean(KEY_BRIGHTNESS_ACTIVE, true)
                .commit()
            brightnessFallbackActive = true
        }
        val originalBrightness = prefs.getInt(KEY_BRIGHTNESS_ORIGINAL, -1)
        if (originalBrightness < 0) return
        val originalMode = prefs.getInt(KEY_BRIGHTNESS_MODE_ORIGINAL, -1)
        val clamped = percent.coerceIn(1, 100)
        val target =
            if (originalBrightness <= 1) {
                originalBrightness.coerceAtLeast(0)
            } else {
                (originalBrightness * (100 - clamped) / 100).coerceAtLeast(1).coerceAtMost(255)
            }
        runCatching {
            if (originalMode == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC) {
                Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
            }
            Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS, target)
            prefs.edit().putInt(KEY_BRIGHTNESS_APPLIED, target).commit()
        }.onFailure { Log.w(TAG, "brightness fallback write failed", it) }
    }

    private fun releaseBrightnessFallback(context: Context) {
        val prefs = prefs(context)
        val persistedActive = prefs.getBoolean(KEY_BRIGHTNESS_ACTIVE, false)
        if (!brightnessFallbackActive && !persistedActive) return
        val originalBrightness = prefs.getInt(KEY_BRIGHTNESS_ORIGINAL, -1)
        val originalMode = prefs.getInt(KEY_BRIGHTNESS_MODE_ORIGINAL, -1)
        val appliedBrightness = prefs.getInt(KEY_BRIGHTNESS_APPLIED, -1)
        brightnessFallbackActive = false
        if (canWriteSystemSettings(context)) {
            val resolver = context.contentResolver
            runCatching {
                if (originalBrightness >= 0) {
                    val current = Settings.System.getInt(resolver, Settings.System.SCREEN_BRIGHTNESS)
                    if (appliedBrightness < 0 || current == appliedBrightness) {
                        Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS, originalBrightness)
                    }
                }
                if (originalMode >= 0) {
                    Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS_MODE, originalMode)
                }
            }.onFailure { Log.w(TAG, "brightness fallback restore failed", it) }
        }
        prefs
            .edit()
            .putBoolean(KEY_BRIGHTNESS_ACTIVE, false)
            .remove(KEY_BRIGHTNESS_ORIGINAL)
            .remove(KEY_BRIGHTNESS_MODE_ORIGINAL)
            .remove(KEY_BRIGHTNESS_APPLIED)
            .commit()
    }

    private fun applyShow(context: Context) {
        // A newer hide() may have raced ahead — only draw when still wanted.
        if (percent <= 0 || isInteractionPaused) {
            removeView(context)
            return
        }
        val host =
            trustedHost
                ?: fallbackHost(context)
                ?: run {
                    Log.w(TAG, "no overlay path: accessibility host down, SAW not granted")
                    return
                }
        val view = overlayView
        if (view != null && attachedHost?.windowType == host.windowType) {
            val lp = layoutParams(host)
            if (lp.width != appliedWidth || lp.height != appliedHeight || lp.alpha != appliedAlpha) {
                updateWindow(view, host, lp)
            }
        } else {
            removeView(context)
            // A refused accessibility window must not kill the dimmer — drop
            // to the SAW host so the overlay still draws (touch caveats apply).
            if (!tryAddView(host) &&
                host.windowType == WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
            ) {
                fallbackHost(context)?.let { tryAddView(it) }
            }
        }
    }

    private fun updateWindow(
        view: View,
        host: Host,
        lp: WindowManager.LayoutParams,
    ) {
        runCatching { host.windowManager.updateViewLayout(view, lp) }
            .onSuccess {
                appliedWidth = lp.width
                appliedHeight = lp.height
                appliedAlpha = lp.alpha
            }
            .onFailure { Log.w(TAG, "updateViewLayout failed", it) }
    }

    /** Builds and attaches the dim view on [host]; true when WindowManager accepted it. */
    private fun tryAddView(host: Host): Boolean {
        val newView =
            View(host.context).apply {
                setBackgroundColor(Color.BLACK)
            }
        val lp = layoutParams(host)
        return runCatching {
            host.windowManager.addView(newView, lp)
            overlayView = newView
            attachedHost = host
            appliedWidth = lp.width
            appliedHeight = lp.height
            appliedAlpha = lp.alpha
            watchDisplay(host)
        }.onFailure { Log.w(TAG, "addView failed on type ${host.windowType}", it) }
            .isSuccess
    }

    private fun removeView(context: Context) {
        unwatchDisplay()
        overlayView?.let { view ->
            overlayView = null
            val wm = attachedHost?.windowManager ?: context.getSystemService(WindowManager::class.java)
            attachedHost = null
            runCatching { wm?.removeView(view) }
                .onFailure { Log.w(TAG, "removeView failed", it) }
        }
        attachedHost = null
        appliedWidth = 0
        appliedHeight = 0
        appliedAlpha = -1f
    }

    /** Re-size the window when the display rotates or its real bounds change. */
    private fun watchDisplay(host: Host) {
        val dm = host.context.getSystemService(DisplayManager::class.java) ?: return
        val listener =
            object : DisplayManager.DisplayListener {
                override fun onDisplayAdded(displayId: Int) = Unit

                override fun onDisplayRemoved(displayId: Int) = Unit

                override fun onDisplayChanged(displayId: Int) {
                    if (displayId != Display.DEFAULT_DISPLAY) return
                    // Fires for brightness, refresh-rate and other display
                    // property changes too, not just rotation — only touch
                    // the window when the screen bounds actually changed.
                    val bounds = displayBounds(host)
                    if (bounds.width() == appliedWidth && bounds.height() == appliedHeight) return
                    val view = overlayView ?: return
                    updateWindow(view, host, layoutParams(host))
                }
            }
        dm.registerDisplayListener(listener, mainHandler)
        displayListener = listener
        displayManager = dm
    }

    private fun unwatchDisplay() {
        displayListener?.let { runCatching { displayManager?.unregisterDisplayListener(it) } }
        displayListener = null
        displayManager = null
    }

    private fun displayBounds(host: Host): Rect {
        // Read the logical display directly: currentWindowMetrics derives from
        // the host context's configuration, which still reflects the previous
        // orientation when DisplayListener fires, leaving the overlay at
        // portrait size after rotating to landscape.
        val point = Point()
        host.context
            .getSystemService(DisplayManager::class.java)
            ?.getDisplay(Display.DEFAULT_DISPLAY)
            ?.getRealSize(point)
        if (point.x > 0 && point.y > 0) return Rect(0, 0, point.x, point.y)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            host.windowManager.currentWindowMetrics.bounds
        } else {
            Rect()
        }
    }

    private fun layoutParams(host: Host): WindowManager.LayoutParams {
        val bounds = displayBounds(host)
        return WindowManager.LayoutParams(
            bounds.width(),
            bounds.height(),
            host.windowType,
            // Not touchable, not focusable — pure dimming layer.
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 0
            y = 0
            alpha = opacity(host)
            dimAmount = 0f
            // Android 11+ extends into every cutout edge. Older releases use
            // the non-deprecated default mode; a narrow landscape cutout can
            // stay undimmed there until minSdk reaches 30.
            layoutInDisplayCutoutMode =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                } else {
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT
                }
        }
    }

    private fun opacity(host: Host): Float {
        val requested = percent / 100f
        if (host.windowType != WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY ||
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S
        ) {
            return requested
        }
        val maximum =
            runCatching {
                host.context.getSystemService(InputManager::class.java)
                    ?.maximumObscuringOpacityForTouch
            }.getOrNull() ?: 0.8f
        return requested.coerceAtMost(maximum)
    }

    private fun notifyChanged() {
        runCatching { onChanged?.invoke(percent) }
            .onFailure { Log.w(TAG, "onChanged failed", it) }
    }
}
