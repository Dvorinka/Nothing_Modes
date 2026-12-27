package com.tdvorak.nothingmodes.capabilities

import android.app.AppOpsManager
import android.app.NotificationManager
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.tdvorak.nothingmodes.nothing.DeviceIdentity
import com.tdvorak.nothingmodes.nothing.GlyphHardware
import com.tdvorak.nothingmodes.nothing.NothingDeviceDetector
import com.tdvorak.nothingmodes.shizuku.ShizukuGateway
import com.tdvorak.nothingmodes.shizuku.ShizukuGatewayStatus

/** Detects device capabilities at runtime. */
class CapabilityDetector(
    private val context: Context,
    private val shizukuGateway: ShizukuGateway? = null,
) {
    fun detect(): DeviceCapabilities {
        val packageName = context.packageName
        synchronized(cache) {
            val now = SystemClock.elapsedRealtime()
            cache[packageName]?.let { (caps, at) ->
                if (now - at < CACHE_TTL_MS) return caps
            }
        }

        val pm = context.packageManager
        val isNothing = DeviceIdentity.isNothingFamily()
        val model = Build.MODEL ?: ""

        // Glyph detection via the single declarative device catalog.
        val detector = NothingDeviceDetector(context)
        val spec = if (isNothing) detector.detectSpec() else null
        val deviceName = spec?.displayName ?: model
        val glyphHardware = spec?.glyphHardware ?: GlyphHardware.NONE
        val hasLightStripe = glyphHardware.isLightStripe
        val hasMatrix = glyphHardware.isMatrix
        val matrixSize = glyphHardware.matrixSize
        val hasGlyphTouch = spec?.glyphTouch == true

        // Nothing SDK availability: check if GlyphManager class is loadable
        val nothingSdkAvailable =
            runCatching {
                Class.forName("com.nothing.ketchum.GlyphManager")
                true
            }.getOrDefault(false)

        // Shizuku status
        val shizukuStatus =
            when (shizukuGateway?.status()) {
                ShizukuGatewayStatus.AUTHORIZED -> ShizukuCapabilityStatus.AUTHORIZED
                ShizukuGatewayStatus.RUNNING_NOT_AUTHORIZED -> ShizukuCapabilityStatus.RUNNING_NOT_AUTHORIZED
                ShizukuGatewayStatus.INSTALLED_NOT_RUNNING -> ShizukuCapabilityStatus.INSTALLED_NOT_RUNNING
                ShizukuGatewayStatus.NOT_INSTALLED -> ShizukuCapabilityStatus.NOT_INSTALLED
                ShizukuGatewayStatus.UNSUPPORTED -> ShizukuCapabilityStatus.UNSUPPORTED
                null -> ShizukuCapabilityStatus.NOT_CHECKED
            }

        val result =
            DeviceCapabilities(
                isNothingDevice = isNothing,
                deviceModel = model,
                deviceName = deviceName,
                androidVersion = Build.VERSION.SDK_INT,
                hasFlashlight = pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH),
                hasTelephony = pm.hasSystemFeature(PackageManager.FEATURE_TELEPHONY),
                hasWifi = pm.hasSystemFeature(PackageManager.FEATURE_WIFI),
                hasBluetooth = pm.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH),
                hasLocation = pm.hasSystemFeature(PackageManager.FEATURE_LOCATION_GPS),
                hasVibrator = context.getSystemService(Context.VIBRATOR_SERVICE) != null,
                hasAccelerometer = pm.hasSystemFeature(PackageManager.FEATURE_SENSOR_ACCELEROMETER),
                // Glyph detection from NothingDeviceDetector
                hasGlyphLightStripe = hasLightStripe,
                hasGlyphMatrix = hasMatrix,
                glyphMatrixSize = matrixSize,
                hasGlyphTouch = hasGlyphTouch,
                nothingSdkAvailable = nothingSdkAvailable,
                nothingSdkConnected = false, // Updated at runtime after GlyphManager.init
                // Shizuku
                shizukuStatus = shizukuStatus,
                // Permissions
                hasNotificationPolicyAccess = checkNotificationPolicyAccess(),
                hasWriteSettings =
                    android.provider.Settings.System
                        .canWrite(context),
                hasNotificationListenerAccess = checkNotificationListenerAccess(),
                hasUsageAccess = checkUsageAccess(),
                hasLocationPermission = checkLocationPermission(),
                hasCoarseLocationPermission = checkCoarseLocationPermission(),
                hasBackgroundLocationPermission = checkBackgroundLocationPermission(),
                hasActiveDeviceAdmin = checkActiveDeviceAdmin(),
                hasReadCalendar = checkPermission(android.Manifest.permission.READ_CALENDAR),
                hasMediaImages = checkPermission(SdkCompat.readMediaImagesPermission()),
                hasReceiveSms = checkPermission(android.Manifest.permission.RECEIVE_SMS),
                hasSendSms = checkPermission(android.Manifest.permission.SEND_SMS),
                hasReadPhoneState = checkPermission(android.Manifest.permission.READ_PHONE_STATE),
                hasReadCallLog = checkPermission(android.Manifest.permission.READ_CALL_LOG),
                hasCamera = checkPermission(android.Manifest.permission.CAMERA),
                hasRecordAudio = checkPermission(android.Manifest.permission.RECORD_AUDIO),
                hasPostNotifications = checkPostNotifications(),
                hasExactAlarm = checkExactAlarm(),
                hasBluetoothConnect = checkBluetoothConnect(),
                hasBluetoothScan = checkBluetoothScan(),
                hasOverlayPermission = android.provider.Settings.canDrawOverlays(context),
            )

        synchronized(cache) {
            cache[packageName] = result to SystemClock.elapsedRealtime()
        }

        return result
    }

    private fun checkNotificationPolicyAccess(): Boolean {
        val nm = context.getSystemService(NotificationManager::class.java)
        return nm?.isNotificationPolicyAccessGranted == true
    }

    private fun checkNotificationListenerAccess(): Boolean {
        val enabledListeners =
            android.provider.Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners",
            ) ?: return false
        return enabledListeners.contains(context.packageName)
    }

    private fun checkUsageAccess(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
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

    private fun checkLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    private fun checkCoarseLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    private fun checkBackgroundLocationPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_BACKGROUND_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    private fun checkActiveDeviceAdmin(): Boolean {
        return runCatching {
            val dpm = context.getSystemService(DevicePolicyManager::class.java) ?: return@runCatching false
            val comp =
                android.content.ComponentName(
                    context.packageName,
                    "com.tdvorak.nothingmodes.automation.lifecycle.NothingDeviceAdminReceiver",
                )
            dpm.isAdminActive(comp)
        }.getOrDefault(false)
    }

    private fun checkPermission(permission: String): Boolean = ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    private fun checkPostNotifications(): Boolean = SdkCompat.hasPostNotifications(context)

    private fun checkExactAlarm(): Boolean = SdkCompat.canScheduleExactAlarms(context)

    private fun checkBluetoothConnect(): Boolean = SdkCompat.hasBluetoothConnect(context)

    private fun checkBluetoothScan(): Boolean = SdkCompat.hasBluetoothScan(context)

    companion object {
        private const val CACHE_TTL_MS = 2_000L
        private val cache = mutableMapOf<String, Pair<DeviceCapabilities, Long>>()

        /** Invalidates cached capabilities for all packages. */
        fun clearCache() = synchronized(cache) { cache.clear() }
    }
}
