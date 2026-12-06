package com.tdvorak.nothingmodes.capabilities.controllers

import android.content.Context
import android.view.WindowManager
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UltraDimControllerTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @After
    fun resetPercent() {
        UltraDimController.hide(context)
        setPercent(0)
    }

    @Test
    fun `application overlay uses direct alpha without a system dim layer`() {
        val params = layoutParams(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)

        assertEquals(0.5f, params.alpha, 0.0001f)
        assertEquals(0f, params.dimAmount, 0.0001f)
        assertEquals(0, params.flags and WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        assertEquals(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE, params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE)
    }

    @Test
    fun `application overlay caps alpha at the maximum obscuring opacity`() {
        val params = layoutParams(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, percent = 90)

        assertEquals(0.8f, params.alpha, 0.0001f)
    }

    @Test
    fun `accessibility overlay keeps direct alpha`() {
        val params = layoutParams(WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY)

        assertEquals(0.5f, params.alpha, 0.0001f)
        assertEquals(0, params.flags and WindowManager.LayoutParams.FLAG_DIM_BEHIND)
    }

    @Test
    fun `secure surface pause preserves active percent and hide clears it`() {
        setPercent(70)

        UltraDimController.setSecureSurfaceHidden(context, true)

        assertTrue(UltraDimController.isInteractionPaused)
        assertEquals(70, UltraDimController.percent)

        UltraDimController.hide(context)

        assertFalse(UltraDimController.isInteractionPaused)
        assertEquals(0, UltraDimController.percent)
    }

    @Test
    fun `timed pause preserves the active level`() {
        setPercent(60)

        val paused = UltraDimController.pauseFor(context, 60_000)

        assertTrue(paused)
        assertTrue(UltraDimController.isInteractionPaused)
        assertEquals(60, UltraDimController.percent)
    }

    private fun layoutParams(
        windowType: Int,
        percent: Int = 50,
    ): WindowManager.LayoutParams {
        setPercent(percent)
        val hostClass = Class.forName("com.tdvorak.nothingmodes.capabilities.controllers.UltraDimController\$Host")
        val constructor =
            hostClass.getDeclaredConstructor(
                Context::class.java,
                WindowManager::class.java,
                Int::class.javaPrimitiveType,
            )
        constructor.isAccessible = true
        val host =
            constructor.newInstance(
                context,
                context.getSystemService(WindowManager::class.java),
                windowType,
            )
        val method = UltraDimController::class.java.getDeclaredMethod("layoutParams", hostClass)
        method.isAccessible = true
        return method.invoke(UltraDimController, host) as WindowManager.LayoutParams
    }

    private fun setPercent(value: Int) {
        val field = UltraDimController::class.java.getDeclaredField("percent")
        field.isAccessible = true
        field.setInt(UltraDimController, value)
    }
}
