package com.tdvorak.nothingmodes.automation.lifecycle

import android.app.Notification
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import android.util.Log
import androidx.core.app.ServiceCompat

/** Promotes special-use foreground services only while their notification can be posted. */
internal object ForegroundServicePromoter {
    private const val TAG = "FgsPromoter"

    fun promoteSpecialUse(
        service: Service,
        notificationId: Int,
        notification: Notification,
        channelId: String,
    ): Boolean {
        if (!canPostNotification(service, channelId)) {
            Log.w(TAG, "${service.javaClass.simpleName}: notifications are blocked; skipping foreground promotion")
            return false
        }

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
            true
        } catch (e: Exception) {
            Log.w(TAG, "${service.javaClass.simpleName}: foreground promotion failed", e)
            false
        }
    }

    fun canPostNotification(
        context: Context,
        channelId: String,
    ): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        if (!manager.areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = manager.getNotificationChannel(channelId)
            if (channel != null && channel.importance == NotificationManager.IMPORTANCE_NONE) return false
        }
        return true
    }
}
