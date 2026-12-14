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
    private const val KEY_SECURE_SURFACE_HIDDEN = "secure_surface_hidden"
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

    /** True while a user-requested timed pause is active. */
    val isTimedPauseActive: Boolean
        get() = timedPauseHidden && (timedPauseEndsAt ?: 0L) > nowMillis()

    /** Wall-clock end of the active timed pause, or null when unpaused. */
    val timedPauseEndsAtMillis: Long?
        get() = timedPauseEndsAt?.takeIf { timedPauseHidden }

    /** Remaining pause time in milliseconds, clamped at zero. */
    fun pauseRemainingMillis(now: Long = nowMillis()): Long =
        ((timedPauseEndsAt ?: 0L) - now).coerceAtLeast(0L)

    /** Fired when the pause deadline changes; null means the pause ended/cleared. */
    @Volatile
    var onPauseDeadlineChanged: ((Long?) -> Unit)? = null

    /** Trusted accessibility windows do not need secure-surface pausing. */
    val hasTrustedHost: Boolean
        get() = trustedHost != null

    /** Fired on the main thread after every effective intensity change (0 = off). */
    @Volatile
    var onChanged: ((Int) -> Unit)? = null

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
        mainHandler.post {
            removeView(appContext)
            notifyChanged()
        }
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
        if (!timedPauseHidden) return deltaMs > 0 && pauseFor(context, deltaMs)
        val current = timedPauseEndsAt ?: return false
        val updated = current + deltaMs
        if (updated <= nowMillis()) return resumePause(context)
        val appContext = context.applicationContext
        armTimedPause(appContext, updated)
        mainHandler.post {
            removeView(appContext)
            notifyChanged()
        }
        return true
    }

    /** End a timed pause now and restore the configured dim level. */
    fun resumePause(context: Context): Boolean {
        if (!timedPauseHidden) return false
        val appContext = context.applicationContext
        clearTimedPause(appContext)
        mainHandler.post {
            if (percent > 0 && !secureSurfaceHidden) applyShow(appContext) else notifyChanged()
        }
        return true
    }

    /**
     * Rehydrate the desired dim/pause state after process death. The overlay
     * window itself always dies with its process; this is what lets the pause
     * expiry alarm or the next app start put it back honestly.
     */
    fun restorePersistedState(context: Context): Boolean {
        val prefs = prefs(context)
        val storedPercent = prefs.getInt(KEY_PERCENT, 0).coerceIn(0, 100)
        if (storedPercent <= 0) return false
        val appContext = context.applicationContext
        percent = storedPercent
        baselinePercent = prefs.getInt(KEY_BASELINE_PERCENT, storedPercent).coerceIn(0, 100)
        secureSurfaceHidden = prefs.getBoolean(KEY_SECURE_SURFACE_HIDDEN, false)
        val pauseEndsAt = prefs.getLong(KEY_PAUSE_ENDS_AT, 0L)
        if (pauseEndsAt > nowMillis()) {
            armTimedPause(appContext, pauseEndsAt)
            mainHandler.post {
                removeView(appContext)
                notifyChanged()
            }
        } else {
            timedPauseGeneration++
            timedPauseHidden = false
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
        mainHandler.post {
            if (hidden) {
                removeView(appContext)
                notifyChanged()
            } else if (percent > 0 && !timedPauseHidden) {
                applyShow(appContext)
            } else {
                notifyChanged()
            }
        }
    }

    private fun clearTimedPause(context: Context? = null) {
        timedPauseGeneration++
        timedPauseHidden = false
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
        if (percent > 0 && !secureSurfaceHidden) applyShow(context) else notifyChanged()
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun persistState(context: Context) {
        prefs(context)
            .edit()
            .putInt(KEY_PERCENT, percent)
            .putInt(KEY_BASELINE_PERCENT, baselinePercent)
            .putLong(KEY_PAUSE_ENDS_AT, timedPauseEndsAt ?: 0L)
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
        mainHandler.post { applyShow(appContext) }
        return true
    }

    fun hide(context: Context) {
        percent = 0
        baselinePercent = 0
        secureSurfaceHidden = false
        val appContext = context.applicationContext
        clearTimedPause(appContext)
        mainHandler.post {
            removeView(appContext)
            notifyChanged()
        }
    }

    /** Called by [DimOverlayAccessibilityService] when it binds. */
    fun attachTrustedHost(service: DimOverlayAccessibilityService) {
        val wm = service.getSystemService(WindowManager::class.java) ?: return
        mainHandler.post {
            trustedHost = Host(service, wm, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY)
            // Migrate a live fallback window onto the trusted host.
            if (percent > 0) applyShow(service.applicationContext)
        }
    }

    /** Called when the accessibility service unbinds or dies. */
    fun detachTrustedHost(service: DimOverlayAccessibilityService) {
        mainHandler.post {
            if (trustedHost?.context !== service) return@post
            trustedHost = null
            if (percent > 0) {
                // The system already tore the accessibility window down; drop
                // our refs and re-add through the fallback path when possible.
                removeView(service.applicationContext)
                if (canDrawOverlays(service)) {
                    applyShow(service.applicationContext)
                } else {
                    percent = 0
                    baselinePercent = 0
                }
            }
            persistState(service.applicationContext)
            notifyChanged()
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
    private var timedPauseEndsAt: Long? = null

    @Volatile
    private var timedPauseGeneration = 0

    @Volatile
    private var attachedHost: Host? = null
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

    private fun applyShow(context: Context) {
        // A newer hide() may have raced ahead — only draw when still wanted.
        if (percent <= 0 || isInteractionPaused) {
            notifyChanged()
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
            view.layoutParams = lp
            runCatching { host.windowManager.updateViewLayout(view, lp) }
                .onFailure { Log.w(TAG, "updateViewLayout failed", it) }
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
        notifyChanged()
    }

    /** Builds and attaches the dim view on [host]; true when WindowManager accepted it. */
    private fun tryAddView(host: Host): Boolean {
        val newView =
            View(host.context).apply {
                setBackgroundColor(Color.BLACK)
            }
        return runCatching {
            host.windowManager.addView(newView, layoutParams(host))
            overlayView = newView
            attachedHost = host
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
                    overlayView?.let { view ->
                        val lp = layoutParams(host)
                        view.layoutParams = lp
                        runCatching { host.windowManager.updateViewLayout(view, lp) }
                            .onFailure { Log.w(TAG, "rotation relayout failed", it) }
                    }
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

    private fun displayBounds(host: Host): Rect =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            host.windowManager.currentWindowMetrics.bounds
        } else {
            // API 28-29: real size includes status/nav bars — MATCH_PARENT did not.
            val point = Point()
            @Suppress("DEPRECATION")
            host.context
                .getSystemService(DisplayManager::class.java)
                ?.getDisplay(Display.DEFAULT_DISPLAY)
                ?.getRealSize(point)
            Rect(0, 0, point.x, point.y)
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
            // jarvis: SHORT_EDGES is the best available below API 30 — a
            // landscape (long-edge) cutout can stay undimmed there; upgrade if
            // minSdk rises to 30.
            layoutInDisplayCutoutMode =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                } else {
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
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
