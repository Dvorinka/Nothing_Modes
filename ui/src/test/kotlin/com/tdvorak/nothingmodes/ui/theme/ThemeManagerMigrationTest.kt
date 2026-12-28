package com.tdvorak.nothingmodes.ui.theme

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ThemeManagerMigrationTest {
    @Test
    fun `ignores legacy CLASSIC ui_style pref without crashing`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("nothing_modes_prefs", Context.MODE_PRIVATE)
        prefs
            .edit()
            .clear()
            .putString("ui_style", "CLASSIC")
            .putString("theme_mode", "DARK")
            .commit()

        val ctor = ThemeManager::class.java.getDeclaredConstructor(Context::class.java)
        ctor.isAccessible = true
        val manager = ctor.newInstance(context)

        assertEquals(ThemeManager.ThemeMode.DARK, manager.mode.value)
        manager.setMode(ThemeManager.ThemeMode.LIGHT)
        assertEquals(ThemeManager.ThemeMode.LIGHT, manager.mode.value)
        assertEquals(ThemeManager.ThemeStyle.NOTHING, manager.style.value)
        manager.setStyle(ThemeManager.ThemeStyle.MATERIAL)
        assertEquals(ThemeManager.ThemeStyle.MATERIAL, manager.style.value)
        val reloaded = ctor.newInstance(context)
        assertEquals(ThemeManager.ThemeStyle.MATERIAL, reloaded.style.value)
        assertEquals(ThemeManager.ThemeMode.LIGHT, reloaded.mode.value)
    }
}
