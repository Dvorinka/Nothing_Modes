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
        assertTrue(SecureSurfacePolicy.isSecureSurface("com.samsung.android.permissioncontroller"))
        assertTrue(SecureSurfacePolicy.isSecureSurface("com.lbe.security.miui"))
    }

    @Test
    fun `github mobile and authentication surfaces are protected`() {
        assertTrue(SecureSurfacePolicy.isSecureSurface("com.github.android"))
        assertTrue(SecureSurfacePolicy.isSecureSurface("com.google.android.apps.authenticator2"))
        assertTrue(SecureSurfacePolicy.isSecureSurface("com.samsung.android.authfw"))
    }

    @Test
    fun `ordinary apps are not treated as secure surfaces`() {
        assertFalse(SecureSurfacePolicy.isSecureSurface("com.spotify.music"))
        assertFalse(SecureSurfacePolicy.isSecureSurface("com.whatsapp"))
        assertFalse(SecureSurfacePolicy.isSecureSurface(null))
    }

    @Test
    fun `user exceptions extend the built-in policy`() {
        assertFalse(SecureSurfacePolicy.isShielded("com.example.bank", emptySet()))
        assertTrue(SecureSurfacePolicy.isShielded("com.example.bank", setOf("com.example.bank")))
        assertTrue(SecureSurfacePolicy.isShielded("com.github.android", emptySet()))
        assertFalse(SecureSurfacePolicy.isShielded(null, setOf("com.example.bank")))
    }
}
