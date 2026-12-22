package com.tdvorak.nothingmodes.automation.lifecycle

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat

/**
 * Starts a foreground service while catching synchronous platform/OEM
 * rejections. This does not make a background start legal: on current
 * Android the rejection can instead surface inside the service's
 * startForeground() call, so callers still need a real FGS-start exemption
 * (visible activity, boot/time receiver, exact alarm, notification action,
 * or an already foreground process). Application.onCreate is not one.
 *
 * Returns true when the platform accepted the start call, so callers that
 * persist side effects can gate them on real delivery.
 */
fun Context.startForegroundServiceSafely(intent: Intent): Boolean {
    val targetClass = intent.component?.className
    val alreadyForeground = targetClass?.let(ForegroundServiceTracker::isForeground) == true
    return runCatching {
        if (alreadyForeground) {
            startService(intent)
        } else {
            ContextCompat.startForegroundService(this, intent)
        }
    }
        .onFailure { Log.w(TAG, "FGS start rejected for ${intent.action}", it) }
        .isSuccess
}

private const val TAG = "FgsStart"
