package com.tdvorak.nothingmodes.engine

import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.actionDescription
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ActionDescriptionTest {
    @Test
    fun `brightness description uses user-facing percent`() {
        assertEquals("Brightness: 15%", actionDescription(Action.SetBrightness(38)))
    }
}
