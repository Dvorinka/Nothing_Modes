package com.tdvorak.nothingmodes.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import org.junit.Assert.assertEquals
import org.junit.Test

class TimelineRowsTest {
    @Test
    fun `overflow replaces the last visible row instead of exceeding the cap`() {
        val rows = (1..5).map { Icons.Outlined.History to "row $it" }

        val capped = capTimelineRows(rows)

        assertEquals(4, capped.size)
        assertEquals(listOf("row 1", "row 2", "row 3", "+2 more"), capped.map { it.second })
    }

    @Test
    fun `rows at the cap stay unchanged`() {
        val rows = (1..4).map { Icons.Outlined.History to "row $it" }

        assertEquals(rows, capTimelineRows(rows))
    }
}
