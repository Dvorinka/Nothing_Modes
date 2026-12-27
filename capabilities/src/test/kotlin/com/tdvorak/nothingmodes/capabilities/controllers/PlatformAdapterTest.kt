package com.tdvorak.nothingmodes.capabilities.controllers

import org.junit.Assert.assertEquals
import org.junit.Test

class PlatformAdapterTest {
    @Test
    fun `nothing os adapter keeps verified shell command order`() {
        val adapter = NothingOsPlatformAdapter
        assertEquals(listOf("cmd", "phone", "data", "enable"), adapter.mobileDataCommand(true))
        assertEquals(listOf("svc", "data", "disable"), adapter.legacyMobileDataCommand(false))
        assertEquals(listOf("cmd", "wifi", "set-wifi-enabled", "disabled"), adapter.wifiCommand(false))
        assertEquals(listOf("cmd", "bluetooth_manager", "enable"), adapter.bluetoothCommand(true))
        assertEquals(listOf("cmd", "connectivity", "airplane-mode", "enable"), adapter.airplaneModeCommand(true))
    }

    @Test
    fun `aosp adapter shares safe defaults`() {
        assertEquals(PlatformFamily.AOSP, AospPlatformAdapter.family)
        assertEquals(AospPlatformAdapter.wifiCommand(true), NothingOsPlatformAdapter.wifiCommand(true))
        assertEquals(PlatformFamily.NOTHING_OS, NothingOsPlatformAdapter.family)
    }
}
