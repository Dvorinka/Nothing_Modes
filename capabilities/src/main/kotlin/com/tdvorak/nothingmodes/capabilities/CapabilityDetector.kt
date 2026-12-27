package com.tdvorak.nothingmodes.capabilities

import android.app.NotificationManager
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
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
        val cacheKey = context.packageName to (shizukuGateway != null)
        synchronized(cache) {
            val now = SystemClock.elapsedRealtime()
            cache[cacheKey]?.let { (caps, at) ->
                if (now - at < CACHE_TTL_MS) return caps
            }
        }

        val pm = context.packageManager
        val model = Build.MODEL ?: ""

        // Glyph detection via the single declarative device catalog.
        val detector = NothingDeviceDetector(context)
        val spec = detector.detectSpec()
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
                isNothingDevice = detector.isNothingDevice(),
                deviceModel = model,
                deviceName = deviceName,
                androidVersion = Build.VERSION.SDK_INT,
                hasFlashlight = pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH),
                hasTelephony = pm.hasSystemFeature(PackageManager.FEATURE_TELEPHONY),
                hasWifi = pm.hasSystemFeature(PackageManager.FEATURE_WIFI),
                hasBluetooth = pm.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH),
                hasLocation = pm.hasSystemFeature(PackageManager.FEATURE_LOCATION_GPS),
                hasVibrator = context.getSystemService(android.os.Vibrator::class.java)?.hasVibrator() == true,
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
                hasUsageAccess = SdkCompat.hasUsageAccess(context),
                hasLocationPermission = checkPermission(android.Manifest.permission.ACCESS_FINE_LOCATION),
                hasCoarseLocationPermission = checkPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION),
                hasBackgroundLocationPermission =
                    !SdkCompat.supportsBackgroundLocationGate() || checkPermission(android.Manifest.permission.ACCESS_BACKGROUND_LOCATION),
                hasActiveDeviceAdmin = checkActiveDeviceAdmin(),
                hasReadCalendar = checkPermission(android.Manifest.permission.READ_CALENDAR),
                hasMediaImages = checkPermission(SdkCompat.readMediaImagesPermission()),
                hasReceiveSms = checkPermission(android.Manifest.permission.RECEIVE_SMS),
                hasSendSms = checkPermission(android.Manifest.permission.SEND_SMS),
                hasReadPhoneState = checkPermission(android.Manifest.permission.READ_PHONE_STATE),
                hasReadCallLog = checkPermission(android.Manifest.permission.READ_CALL_LOG),
                hasCamera = checkPermission(android.Manifest.permission.CAMERA),
                hasRecordAudio = checkPermission(android.Manifest.permission.RECORD_AUDIO),
                hasPostNotifications = SdkCompat.hasPostNotifications(context),
                hasExactAlarm = SdkCompat.canScheduleExactAlarms(context),
                hasBluetoothConnect = SdkCompat.hasBluetoothConnect(context),
                hasBluetoothScan = SdkCompat.hasBluetoothScan(context),
                hasOverlayPermission = android.provider.Settings.canDrawOverlays(context),
            )

        synchronized(cache) {
            cache[cacheKey] = result to SystemClock.elapsedRealtime()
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
        return enabledListeners.splitToSequence(':').any {
            ComponentName.unflattenFromString(it)?.packageName == context.packageName
        }
    }

    private fun checkActiveDeviceAdmin(): Boolean {
        return runCatching {
            val dpm = context.getSystemService(DevicePolicyManager::class.java) ?: return@runCatching false
            dpm.isAdminActive(deviceAdminComponent(context))
        }.getOrDefault(false)
    }

    private fun checkPermission(permission: String): Boolean = SdkCompat.hasPermission(context, permission)

    companion object {
        private const val CACHE_TTL_MS = 2_000L
        private val cache = mutableMapOf<Pair<String, Boolean>, Pair<DeviceCapabilities, Long>>()

        fun deviceAdminComponent(context: Context) =
            ComponentName(context.packageName, "com.tdvorak.nothingmodes.automation.lifecycle.NothingDeviceAdminReceiver")

        /** Invalidates cached capabilities for all packages. */
        fun clearCache() = synchronized(cache) { cache.clear() }
    }
}
