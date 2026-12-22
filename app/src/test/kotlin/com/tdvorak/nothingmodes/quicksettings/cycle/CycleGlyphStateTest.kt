package com.tdvorak.nothingmodes.quicksettings.cycle

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CycleGlyphStateTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `unread glyph hardware starts at off so the first tap selects bedside`() = runBlocking {
        val current = CycleActions.glyph.current(context)

        assertEquals("off", current)
        assertEquals("bedside", CycleEngine.nextValue(current, CycleActions.glyph.defaultSteps))
    }
}
