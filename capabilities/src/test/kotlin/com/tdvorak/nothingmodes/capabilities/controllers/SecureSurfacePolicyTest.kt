package com.tdvorak.nothingmodes.capabilities.controllers

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SecureSurfacePolicyTest {
    @Test
    fun `play store and installer surfaces are protected`() {
        assertTrue(SecureSurfacePolicy.isSecureSurface("com.android.vending"))
        assertTrue(SecureSurfacePolicy.isSecureSurface("com.google.android.packageinstaller"))
        assertTrue(SecureSurfacePolicy.isSecureSurface("com.android.permissioncontroller"))
    }

    @Test
    fun `ordinary apps are not treated as secure surfaces`() {
        assertFalse(SecureSurfacePolicy.isSecureSurface("com.spotify.music"))
        assertFalse(SecureSurfacePolicy.isSecureSurface("com.whatsapp"))
        assertFalse(SecureSurfacePolicy.isSecureSurface(null))
    }
}
