package com.tdvorak.nothingmodes.capabilities.controllers

import android.content.Context
import android.content.Intent
import android.location.LocationManager
import android.os.BatteryManager
import android.provider.Settings

fun Intent.batteryChargingState(): Boolean? =
    when (getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)) {
        BatteryManager.BATTERY_STATUS_CHARGING, BatteryManager.BATTERY_STATUS_FULL -> true
        BatteryManager.BATTERY_STATUS_DISCHARGING, BatteryManager.BATTERY_STATUS_NOT_CHARGING -> false
        else -> null
    }

@Suppress("DEPRECATION")
fun Context.readLocationEnabled(): Boolean? =
    runCatching { getSystemService(LocationManager::class.java)?.isLocationEnabled }.getOrNull()
        ?: runCatching {
            Settings.Secure.getInt(contentResolver, Settings.Secure.LOCATION_MODE) != Settings.Secure.LOCATION_MODE_OFF
        }.getOrNull()
