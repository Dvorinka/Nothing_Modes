package com.tdvorak.nothingmodes.capabilities.controllers

/**
 * Packages whose flows Android commonly protects against obscured touches.
 * Ultra Dim is hidden while one is foregrounded on the untrusted-overlay path.
 */
object SecureSurfacePolicy {
    private val exactPackages =
        setOf(
            "com.android.vending",
            "com.android.packageinstaller",
            "com.google.android.packageinstaller",
            "com.android.permissioncontroller",
            "com.google.android.permissioncontroller",
            "com.android.settings",
            "com.android.systemui",
            "com.google.android.gms",
        )

    fun isSecureSurface(packageName: String?): Boolean = packageName in exactPackages
}
