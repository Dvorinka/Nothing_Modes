package com.tdvorak.nothingmodes.capabilities.controllers

import android.app.NotificationManager
import android.bluetooth.BluetoothManager
import android.content.ContentResolver
import android.content.Context
import android.content.res.Configuration
import android.media.AudioManager
import android.net.wifi.WifiManager
import android.nfc.NfcManager
import android.os.Build
import android.provider.Settings
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import com.tdvorak.nothingmodes.engine.runtime.SettingReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Reads setting values using public Android APIs (no Shizuku required).
 * Used by the Engine to snapshot settings before a windowed mode starts.
 *
 * Besides real Settings.System/Secure/Global keys it understands the engine's
 * semantic keys: "dnd_mode", "night_mode", "volume_<stream>" and the state
 * toggles in the action catalog. Unknown or unreadable keys return null and
 * are simply skipped.
 */
class AndroidSettingReader(
    private val context: Context,
) : SettingReader {
    override suspend fun read(key: String): String? =
        when (key) {
            "dnd_mode" -> readDndMode()
            "night_mode" -> readNightMode()
            "wifi_enabled" -> readWifiEnabled()
            "bluetooth_enabled" -> readBluetoothEnabled()
            "mobile_data_enabled" -> readMobileDataEnabled()
            "aod_enabled" -> readAodEnabled()
            "nfc_enabled" -> readNfcEnabled()
            "hotspot_enabled" -> readHotspotEnabled()
            "location_mode" -> readLocationMode()
            "auto_sync" -> readAutoSync()
            "ringer_mode" -> readRingerMode()
            "flashlight_on" -> readFlashlightState()
            "data_saver" -> readDataSaverEnabled()
            in setOf("airplane_mode_on", "low_power") ->
                readGlobalSettingAsString(key)
            "reduce_bright_colors_activated" ->
                runCatching { Settings.Secure.getInt(context.contentResolver, key, 0).toString() }.getOrNull()
            "ultra_dim" -> UltraDimController.percent.toString()
            "wallpaper_home" -> readWallpaperSnapshot("home")
            "wallpaper_lock" -> readWallpaperSnapshot("lock")
            // Nothing OS 5.0 keeps the live Hz ceiling in the system table ("120.1");
            // the secure-table copy is a static mode id. Read system first.
            "peak_refresh_rate", "min_refresh_rate" ->
                readSystemSettingAsString(key) ?: readSecureSettingAsString(key)
            "screen_off_timeout", "screen_brightness", "screen_brightness_mode",
            "accelerometer_rotation", "user_rotation",
            -> readSystemSettingAsString(key)
            else ->
                when {
                    key.startsWith("volume_") -> readVolume(key.removePrefix("volume_"))
                    key.startsWith("glyph_") -> null
                    else -> readSettingsKey(key)
                }
        }

    private suspend fun readWallpaperSnapshot(target: String): String? =
        withContext(Dispatchers.IO) {
            WallpaperRestoreStore.captureOrFallback(context, target)
        }

    private fun readDndMode(): String? =
        runCatching {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return null
            when (nm.currentInterruptionFilter) {
                NotificationManager.INTERRUPTION_FILTER_ALL -> "OFF"
                NotificationManager.INTERRUPTION_FILTER_PRIORITY,
                NotificationManager.INTERRUPTION_FILTER_ALARMS,
                -> "PRIORITY"
                NotificationManager.INTERRUPTION_FILTER_NONE -> "TOTAL"
                else -> null
            }
        }.getOrNull()

    private fun readNightMode(): String =
        if (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES
        ) {
            "ON"
        } else {
            "OFF"
        }

    private fun readVolume(streamName: String): String? =
        runCatching {
            val stream =
                when (streamName.uppercase()) {
                    "MEDIA" -> AudioManager.STREAM_MUSIC
                    "RING" -> AudioManager.STREAM_RING
                    "ALARM" -> AudioManager.STREAM_ALARM
                    "NOTIFICATION" -> AudioManager.STREAM_NOTIFICATION
                    else -> return null
                }
            val am = context.getSystemService(AudioManager::class.java) ?: return null
            am.getStreamVolume(stream).toString()
        }.getOrNull()

    /** Real keys: probe system, then secure, then global. */
    private fun readSettingsKey(key: String): String? {
        val resolver = context.contentResolver
        return readSystemSettingAsString(key)
            ?: readSecureSettingAsString(key)
            ?: readGlobalSettingAsString(key)
    }

    private fun readSystemSettingAsString(key: String): String? = runCatching { Settings.System.getString(context.contentResolver, key) }.getOrNull()

    private fun readSecureSettingAsString(key: String): String? = runCatching { Settings.Secure.getString(context.contentResolver, key) }.getOrNull()

    private fun readGlobalSettingAsString(key: String): String? = runCatching { Settings.Global.getString(context.contentResolver, key) }.getOrNull()

    private fun readWifiEnabled(): String? =
        runCatching {
            val wm = context.getSystemService(WifiManager::class.java) ?: return null
            wm.isWifiEnabled.toString()
        }.getOrNull()

    @Suppress("MissingPermission")
    private fun readBluetoothEnabled(): String? =
        runCatching {
            val bm = context.getSystemService(BluetoothManager::class.java) ?: return null
            bm.adapter?.isEnabled.toString()
        }.getOrNull()

    /**
     * `global.mobile_data` is stale on per-subscription builds (API 26+ stores
     * `mobile_data<subId>`) — on Nothing OS 5.0 it no longer tracks the toggle
     * at all. Order: TelephonyManager.isDataEnabled (needs READ_PHONE_STATE),
     * then the live per-sub key `mobile_data<defaultDataSubId>`, then the
     * legacy bare key.
     */
    @Suppress("MissingPermission")
    private fun readMobileDataEnabled(): String? =
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.getSystemService(TelephonyManager::class.java)
                    ?.isDataEnabled?.toString()
            } else {
                legacyMobileDataRead()
            }
        }.getOrNull() ?: legacyMobileDataRead()

    private fun legacyMobileDataRead(): String? =
        runCatching {
            val subId = SubscriptionManager.getDefaultDataSubscriptionId()
            val perSub =
                runCatching {
                    Settings.Global.getInt(context.contentResolver, "mobile_data$subId")
                }.getOrNull()
            val value =
                perSub
                    ?: runCatching {
                        Settings.Global.getInt(context.contentResolver, "mobile_data", -1)
                    }.getOrNull()
            value?.let { (it == 1).toString() }
        }.getOrNull()

    private fun readAodEnabled(): String? =
        runCatching {
            val value = Settings.Secure.getInt(context.contentResolver, "doze_always_on", 0)
            (value == 1).toString()
        }.getOrNull()

    private fun readNfcEnabled(): String? =
        runCatching {
            val nfcManager = context.getSystemService(NfcManager::class.java) ?: return null
            val adapter = nfcManager.defaultAdapter
            (adapter != null && adapter.isEnabled).toString()
        }.getOrNull()

    private fun readHotspotEnabled(): String? =
        runCatching {
            val wifiManager = context.getSystemService(WifiManager::class.java) ?: return null
            val method = WifiManager::class.java.getDeclaredMethod("isWifiApEnabled")
            method.invoke(wifiManager)?.toString()
        }.getOrNull()

    private fun readLocationMode(): String? =
        runCatching {
            when (
                Settings.Secure.getInt(
                    context.contentResolver,
                    Settings.Secure.LOCATION_MODE,
                    Settings.Secure.LOCATION_MODE_OFF,
                )
            ) {
                Settings.Secure.LOCATION_MODE_OFF -> "OFF"
                Settings.Secure.LOCATION_MODE_SENSORS_ONLY -> "DEVICE_ONLY"
                Settings.Secure.LOCATION_MODE_BATTERY_SAVING -> "BATTERY_SAVING"
                Settings.Secure.LOCATION_MODE_HIGH_ACCURACY -> "HIGH_ACCURACY"
                else -> null
            }
        }.getOrNull()

    private fun readAutoSync(): String? = runCatching { ContentResolver.getMasterSyncAutomatically().toString() }.getOrNull()

    /**
     * Real source is NetworkPolicyManager's restrict-background flag;
     * `global.data_saver` is a dead key nothing reads. Needs ACCESS_NETWORK_STATE.
     */
    private fun readDataSaverEnabled(): String? =
        runCatching {
            val cm = context.getSystemService(android.net.ConnectivityManager::class.java)
                ?: return null
            (cm.restrictBackgroundStatus ==
                android.net.ConnectivityManager.RESTRICT_BACKGROUND_STATUS_ENABLED).toString()
        }.getOrNull()

    private fun readRingerMode(): String? =
        runCatching {
            when (context.getSystemService(AudioManager::class.java)?.ringerMode) {
                AudioManager.RINGER_MODE_SILENT -> "SILENT"
                AudioManager.RINGER_MODE_VIBRATE -> "VIBRATE"
                AudioManager.RINGER_MODE_NORMAL -> "NORMAL"
                else -> null
            }
        }.getOrNull()

    private fun readFlashlightState(): String? {
        // jarvis: there is no reliable public API for current torch state on all devices;
        // return null so the engine skips the snapshot for flashlight actions.
        return null
    }
}
