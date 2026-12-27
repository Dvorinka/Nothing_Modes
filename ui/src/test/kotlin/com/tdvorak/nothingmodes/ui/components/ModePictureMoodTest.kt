package com.tdvorak.nothingmodes.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class ModePictureMoodTest {
    @Test
    fun `active outranks every other state`() {
        assertEquals(
            ModePictureMood.LIVE,
            modePictureMood(isActive = true, isPaused = true, needsSetup = true, isFiringSoon = true, enabled = false),
        )
    }

    @Test
    fun `paused outranks setup, off and scheduled`() {
        assertEquals(
            ModePictureMood.PAUSED,
            modePictureMood(isActive = false, isPaused = true, needsSetup = true, isFiringSoon = true, enabled = false),
        )
    }

    @Test
    fun `needs setup outranks off and scheduled`() {
        assertEquals(
            ModePictureMood.ATTENTION,
            modePictureMood(isActive = false, isPaused = false, needsSetup = true, isFiringSoon = true, enabled = false),
        )
    }

    @Test
    fun `disabled outranks scheduled`() {
        assertEquals(
            ModePictureMood.OFF,
            modePictureMood(isActive = false, isPaused = false, needsSetup = false, isFiringSoon = true, enabled = false),
        )
    }

    @Test
    fun `firing soon outranks plain armed`() {
        assertEquals(
            ModePictureMood.SCHEDULED,
            modePictureMood(isActive = false, isPaused = false, needsSetup = false, isFiringSoon = true, enabled = true),
        )
    }

    @Test
    fun `idle enabled mode falls back to armed`() {
        assertEquals(
            ModePictureMood.ARMED,
            modePictureMood(isActive = false, isPaused = false, needsSetup = false, isFiringSoon = false, enabled = true),
        )
    }
}
