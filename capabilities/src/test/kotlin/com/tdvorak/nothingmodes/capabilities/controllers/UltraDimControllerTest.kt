package com.tdvorak.nothingmodes.capabilities.controllers

import android.content.Context
import android.view.WindowManager
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
        UltraDimController.nowMillis = { System.currentTimeMillis() }
        UltraDimController.onPauseDeadlineChanged = null
        UltraDimController.hide(context)
        resetRuntimeState()
        context
            .getSharedPreferences("ultra_dim_controller", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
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

    @Test
    fun `timed pauses stack instead of replacing the remaining time`() {
        var now = 1_000_000L
        UltraDimController.nowMillis = { now }
        setPercent(60)

        UltraDimController.pauseFor(context, 5 * 60_000L)
        val firstDeadline = UltraDimController.timedPauseEndsAtMillis
        UltraDimController.pauseFor(context, 5 * 60_000L)

        assertEquals(now + 5 * 60_000L, firstDeadline)
        assertEquals(now + 10 * 60_000L, UltraDimController.timedPauseEndsAtMillis)
        assertEquals(10 * 60_000L, UltraDimController.pauseRemainingMillis(now))
    }

    @Test
    fun `reducing a pause below now resumes it`() {
        var now = 1_000_000L
        UltraDimController.nowMillis = { now }
        setPercent(60)
        UltraDimController.pauseFor(context, 5 * 60_000L)

        UltraDimController.adjustPauseBy(context, -2 * 60_000L)
        assertEquals(now + 3 * 60_000L, UltraDimController.timedPauseEndsAtMillis)

        assertTrue(UltraDimController.adjustPauseBy(context, -4 * 60_000L))
        assertFalse(UltraDimController.isInteractionPaused)
        assertNull(UltraDimController.timedPauseEndsAtMillis)
    }

    @Test
    fun `resume clears the pause deadline and cancellation alarm callback`() {
        val deadlines = mutableListOf<Long?>()
        UltraDimController.onPauseDeadlineChanged = { deadlines.add(it) }
        setPercent(60)
        UltraDimController.pauseFor(context, 5 * 60_000L)

        assertTrue(UltraDimController.resumePause(context))

        assertFalse(UltraDimController.isInteractionPaused)
        assertNull(UltraDimController.timedPauseEndsAtMillis)
        assertEquals(null, deadlines.last())
    }

    @Test
    fun `persisted active pause survives process death`() {
        var now = 1_000_000L
        UltraDimController.nowMillis = { now }
        setPercent(55)
        UltraDimController.pauseFor(context, 5 * 60_000L)
        val deadline = UltraDimController.timedPauseEndsAtMillis
        resetRuntimeState()

        assertTrue(UltraDimController.restorePersistedState(context))

        assertTrue(UltraDimController.isActive)
        assertTrue(UltraDimController.isTimedPauseActive)
        assertEquals(deadline, UltraDimController.timedPauseEndsAtMillis)
    }

    @Test
    fun `expired persisted pause restores as active dimming`() {
        var now = 1_000_000L
        UltraDimController.nowMillis = { now }
        setPercent(55)
        UltraDimController.pauseFor(context, 5 * 60_000L)
        now += 10 * 60_000L
        resetRuntimeState()

        assertTrue(UltraDimController.restorePersistedState(context))

        assertTrue(UltraDimController.isActive)
        assertFalse(UltraDimController.isTimedPauseActive)
        assertFalse(UltraDimController.isInteractionPaused)
        assertNull(UltraDimController.timedPauseEndsAtMillis)
    }

    @Test
    fun `hide clears persisted pause state`() {
        setPercent(55)
        UltraDimController.pauseFor(context, 5 * 60_000L)

        UltraDimController.hide(context)
        resetRuntimeState()

        assertFalse(UltraDimController.restorePersistedState(context))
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

    private fun resetRuntimeState() {
        setPercent(0)
        setField("baselinePercent", 0)
        setField("secureSurfaceHidden", false)
        setField("timedPauseHidden", false)
        setField("timedPauseEndsAt", null)
    }

    private fun setField(
        name: String,
        value: Any?,
    ) {
        val field = UltraDimController::class.java.getDeclaredField(name)
        field.isAccessible = true
        field.set(UltraDimController, value)
    }
}
