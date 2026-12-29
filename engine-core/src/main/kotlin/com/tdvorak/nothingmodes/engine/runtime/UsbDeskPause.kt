package com.tdvorak.nothingmodes.engine.runtime

/** An override for the current USB-power connection, independent of mode configuration. */
interface UsbDeskPause {
    var paused: Boolean

    companion object {
        const val PREFS = "usb_desk_connection"
        const val KEY_PAUSED = "paused"
    }
}
