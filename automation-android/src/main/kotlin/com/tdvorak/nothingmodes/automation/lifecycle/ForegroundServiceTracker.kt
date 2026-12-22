package com.tdvorak.nothingmodes.automation.lifecycle

import android.app.Service
import android.content.Context
import android.os.Build
import android.os.PowerManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import java.util.concurrent.ConcurrentHashMap

/**
 * Process-local record of services that have completed foreground promotion.
 * Android lets a process in that state start another foreground service;
 * cached processes woken by a notification listener do not have the same
 * exemption.
 */
internal object ForegroundServiceTracker {
    private val foregroundServices = ConcurrentHashMap.newKeySet<String>()

    val isAnyForeground: Boolean
        get() = foregroundServices.isNotEmpty()

    fun isForeground(className: String): Boolean = foregroundServices.contains(className)

    fun markForeground(service: Service) {
        foregroundServices.add(service.javaClass.name)
    }

    fun markNotForeground(service: Service) {
        foregroundServices.remove(service.javaClass.name)
    }

    /** True when the process itself is eligible to redispatch to another FGS. */
    fun canRedispatchFromCurrentProcess(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        if (isAnyForeground) return true
        val powerManager = context.getSystemService(PowerManager::class.java)
        if (powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true) return true
        return ProcessLifecycleOwner.get().lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
    }
}
