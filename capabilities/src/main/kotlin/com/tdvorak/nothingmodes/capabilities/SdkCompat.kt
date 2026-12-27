package com.tdvorak.nothingmodes.capabilities

import android.app.AlarmManager
import android.app.AppOpsManager
import android.content.Context
import android.os.Build
import androidx.core.content.ContextCompat

/** Small API-level gateway so permission checks do not repeat raw SDK comparisons everywhere. */
object SdkCompat {
    fun supportsNotificationPermission(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    fun supportsExactAlarmApi(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    fun supportsBluetoothRuntimePermissions(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    fun supportsBackgroundLocationGate(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

    fun supportsUsageStatsApi(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

    fun supportsPerAppLocale(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    fun supportsReadMediaImages(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    fun hasPermission(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == android.content.pm.PackageManager.PERMISSION_GRANTED

    /** An idle phone can have no usage events even when access is granted. */
    fun hasUsageAccess(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode =
            if (supportsUsageStatsApi()) {
                appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    android.os.Process.myUid(),
                    context.packageName,
                )
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    android.os.Process.myUid(),
                    context.packageName,
                )
            }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun hasPostNotifications(context: Context): Boolean =
        if (supportsNotificationPermission()) {
            hasPermission(context, android.Manifest.permission.POST_NOTIFICATIONS)
        } else {
            true
        }

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (!supportsExactAlarmApi()) return true
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        return alarmManager.canScheduleExactAlarms()
    }

    fun hasBluetoothConnect(context: Context): Boolean =
        if (supportsBluetoothRuntimePermissions()) {
            hasPermission(context, android.Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            hasPermission(context, android.Manifest.permission.BLUETOOTH)
        }

    fun hasBluetoothScan(context: Context): Boolean =
        if (supportsBluetoothRuntimePermissions()) {
            hasPermission(context, android.Manifest.permission.BLUETOOTH_SCAN)
        } else {
            hasPermission(context, android.Manifest.permission.BLUETOOTH)
        }

    fun canInstallUnknownApps(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }

    fun readMediaImagesPermission(): String =
        if (supportsReadMediaImages()) {
            android.Manifest.permission.READ_MEDIA_IMAGES
        } else {
            android.Manifest.permission.READ_EXTERNAL_STORAGE
        }
}
