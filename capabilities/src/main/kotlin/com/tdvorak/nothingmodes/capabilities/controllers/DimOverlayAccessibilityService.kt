package com.tdvorak.nothingmodes.capabilities.controllers

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent

/**
 * Exists only to host the ultra-dim window as TYPE_ACCESSIBILITY_OVERLAY.
 * That window type is a trusted overlay: touches pass through unflagged, so
 * secure UIs (Google sign-in, permission dialogs, APK install prompts) keep
 * working while the screen is dimmed, and the API-31 obscured-opacity touch
 * cutoff does not apply. No accessibility events are consumed — the service
 * just stays bound so its WindowManager can create trusted windows.
 */
class DimOverlayAccessibilityService : AccessibilityService() {
    override fun onServiceConnected() {
        UltraDimController.attachTrustedHost(this)
        AccessibilityHome.performer = { performGlobalAction(GLOBAL_ACTION_HOME) }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        // Window changes identify the foreground app cheaply. This keeps the
        // shield list responsive even when Usage Access is not granted; no
        // window content is read (canRetrieveWindowContent=false). SystemUI is
        // skipped because transient shade windows do not reliably report back
        // to the underlying activity.
        val pkg = event.packageName?.toString()?.takeIf { it.isNotBlank() } ?: return
        if (pkg == "com.android.systemui" || pkg == packageName) return
        UltraDimController.onForegroundPackageChanged(applicationContext, pkg)
    }

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        UltraDimController.detachTrustedHost(this)
        AccessibilityHome.performer = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        UltraDimController.detachTrustedHost(this)
        AccessibilityHome.performer = null
        super.onDestroy()
    }
}
