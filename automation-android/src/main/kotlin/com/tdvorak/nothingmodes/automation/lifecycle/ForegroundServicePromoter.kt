package com.tdvorak.nothingmodes.automation.lifecycle

import android.app.Notification
import android.app.Service
import android.content.pm.ServiceInfo
import android.os.Build
import android.util.Log
import androidx.core.app.ServiceCompat

/**
 * Promotes special-use foreground services.
 *
 * POST_NOTIFICATIONS controls drawer visibility, not whether a foreground
 * service may start. Android still requires the service to attach its
 * notification; otherwise startForegroundService() crashes the caller after
 * the promotion deadline.
 */
internal object ForegroundServicePromoter {
    private const val TAG = "FgsPromoter"

    fun promoteSpecialUse(
        service: Service,
        notificationId: Int,
        notification: Notification,
    ): Boolean {
        if (ForegroundServiceTracker.isForeground(service.javaClass.name)) return true
        val type =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            } else {
                0
            }
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceCompat.startForeground(service, notificationId, notification, type)
            } else {
                service.startForeground(notificationId, notification)
            }
            ForegroundServiceTracker.markForeground(service)
            true
        } catch (e: Exception) {
            Log.w(TAG, "${service.javaClass.simpleName}: foreground promotion failed", e)
            false
        }
    }
}
