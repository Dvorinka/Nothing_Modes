package com.tdvorak.nothingmodes.nothing

import android.content.Context
import android.os.Build

/** Detects Nothing device model and Glyph hardware via [NothingDeviceCatalog]. */
class NothingDeviceDetector(
    @Suppress("unused") private val context: Context,
) {
    /** Returns the declarative catalog entry for [Build.MODEL], if this is a Nothing-family device. */
    fun detectSpec(): NothingDeviceSpec? {
        if (!isNothingDevice()) return null
        return NothingDeviceCatalog.detect(Build.MODEL)
    }

    /** Canonical Nothing device id used by Glyph SDK and channel tables. */
    fun detectModel(): String? = detectSpec()?.modelId

    /** Human-readable marketing name from the same catalog row. */
    fun displayName(): String? = detectSpec()?.displayName

    /** Detects Glyph hardware type from the catalog; unknown SKUs safely report NONE. */
    fun detectGlyphHardware(): GlyphHardware = detectSpec()?.glyphHardware ?: GlyphHardware.NONE

    /** Whether this device has Glyph Touch. */
    fun hasGlyphTouch(): Boolean = detectSpec()?.glyphTouch == true

    /** Whether this is a Nothing-family device at all. */
    fun isNothingDevice(): Boolean = DeviceIdentity.isNothingFamily()

    companion object {
        @JvmStatic
        val NONE = GlyphHardware.NONE
    }
}
