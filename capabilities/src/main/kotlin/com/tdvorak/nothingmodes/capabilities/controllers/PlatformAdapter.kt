package com.tdvorak.nothingmodes.capabilities.controllers

import com.tdvorak.nothingmodes.nothing.DeviceIdentity

enum class PlatformFamily {
    NOTHING_OS,
    AOSP,
    OTHER,
}

/**
 * Per-OEM shell command policy. Keep command fallback order here so adding a new Android
 * OEM profile does not add branches to RealActionExecutor. The current implementations use
 * the same verified commands; Nothing OS is tracked separately for future OS-specific paths.
 */
interface PlatformAdapter {
    val family: PlatformFamily
    val displayName: String

    fun wifiCommand(on: Boolean): List<String>

    fun legacyWifiCommand(on: Boolean): List<String>

    fun bluetoothCommand(on: Boolean): List<String>

    fun mobileDataCommand(on: Boolean): List<String>

    fun legacyMobileDataCommand(on: Boolean): List<String>

    fun airplaneModeCommand(on: Boolean): List<String>

    fun batterySaverCommand(on: Boolean): List<String>

    fun dataSaverCommand(on: Boolean): List<String>
}

object AospPlatformAdapter : PlatformAdapter {
    override val family: PlatformFamily = PlatformFamily.AOSP
    override val displayName: String = "AOSP Android"

    override fun wifiCommand(on: Boolean): List<String> =
        listOf("cmd", "wifi", "set-wifi-enabled", if (on) "enabled" else "disabled")

    override fun legacyWifiCommand(on: Boolean): List<String> =
        listOf("svc", "wifi", if (on) "enable" else "disable")

    override fun bluetoothCommand(on: Boolean): List<String> =
        listOf("cmd", "bluetooth_manager", if (on) "enable" else "disable")

    override fun mobileDataCommand(on: Boolean): List<String> =
        listOf("cmd", "phone", "data", if (on) "enable" else "disable")

    override fun legacyMobileDataCommand(on: Boolean): List<String> =
        listOf("svc", "data", if (on) "enable" else "disable")

    override fun airplaneModeCommand(on: Boolean): List<String> =
        listOf("cmd", "connectivity", "airplane-mode", if (on) "enable" else "disable")

    override fun batterySaverCommand(on: Boolean): List<String> =
        listOf("settings", "put", "global", "low_power", if (on) "1" else "0")

    override fun dataSaverCommand(on: Boolean): List<String> =
        listOf("cmd", "netpolicy", "set", "restrict-background", if (on) "true" else "false")
}

object NothingOsPlatformAdapter : PlatformAdapter by AospPlatformAdapter {
    override val family: PlatformFamily = PlatformFamily.NOTHING_OS
    override val displayName: String = "Nothing OS"
}

object PlatformAdapters {
    fun current(): PlatformAdapter =
        if (DeviceIdentity.isNothingFamily()) NothingOsPlatformAdapter else AospPlatformAdapter
}
