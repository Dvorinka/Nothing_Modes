package com.tdvorak.nothingmodes.capabilities.controllers

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ForceStopCheckTest {
    @Test
    fun exactPackageAndProfileRequired() {
        val packages = "package:org.app.extra uid:10432\npackage:org.app uid:1000"
        assertFalse(ForceStopCheck.allowedUid(packages, "org.app", 0))
        assertFalse(ForceStopCheck.allowedUid(packages, "org.app.extra", 10))
        assertTrue(ForceStopCheck.allowedUid(packages, "org.app.extra", 0))
        assertTrue(ForceStopCheck.allowedUid("package:org.app uid:1010432", "org.app", 10))
    }

    @Test
    fun readbackMustConfirmStoppedForRequestedUser() {
        val output = "  User 0: installed=true stopped=false\n  User 10: installed=true stopped=true enabled=0"
        assertTrue(ForceStopCheck.stopped(output, 10))
        assertFalse(ForceStopCheck.stopped(output, 0))
        assertFalse(ForceStopCheck.stopped(null, 0))
    }
}
