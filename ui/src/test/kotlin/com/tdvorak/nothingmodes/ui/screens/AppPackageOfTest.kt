package com.tdvorak.nothingmodes.ui.screens

import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.ActionErrorPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppPackageOfTest {
    @Test
    fun `wrapped launch action exposes its app package for the detail icon`() {
        val action = Action.WithPolicy(Action.LaunchApp(packages = listOf("com.spotify.music")), ActionErrorPolicy.RETRY_ONCE, 1_000L)
        assertEquals("com.spotify.music", appPackageOf(action))
    }

    @Test
    fun `non-app action has no app package`() {
        assertNull(appPackageOf(Action.Wait(5_000L)))
    }
}
