package com.tdvorak.nothingmodes.capabilities.controllers

/**
 * Packages whose flows Android or the app itself protect against obscured
 * touches. Ultra Dim hides its overlay while one of these is foregrounded and
 * can lower system brightness instead when the overlay is hidden.
 *
 * Android exposes no package-manager flag for "blocks overlays": apps use
 * per-view `filterTouchesWhenObscured`, `FLAG_SECURE` or
 * `setHideOverlayWindows` at runtime. This seed list therefore covers system
 * security surfaces and known overlay-hostile apps; users can add any further
 * app from the Ultra Dim panel or notification.
 */
object SecureSurfacePolicy {
    private val exactPackages =
        setOf(
            // Google / AOSP distribution, permission and security surfaces.
            "com.android.vending",
            "com.android.packageinstaller",
            "com.google.android.packageinstaller",
            "com.android.permissioncontroller",
            "com.google.android.permissioncontroller",
            "com.android.settings",
            "com.android.systemui",
            "com.google.android.gms",
            "com.google.android.gsf",
            "com.android.certinstaller",
            "com.android.keychain",
            "com.android.credentialmanager",
            "com.google.android.apps.authenticator2",
            // Samsung / One UI equivalents seen on retail devices.
            "com.samsung.android.permissioncontroller",
            "com.samsung.android.packageinstaller",
            "com.samsung.android.authfw",
            // Common OEM permission managers and security centers.
            "com.lbe.security.miui",
            "com.miui.securitycenter",
            "com.coloros.securitypermission",
            "com.oplus.securitypermission",
            "com.vivo.permissionmanager",
            "com.huawei.systemmanager",
            "com.hihonor.systemmanager",
            // Known third-party apps that reject obscured touches.
            "com.github.android",
        )

    fun isSecureSurface(packageName: String?): Boolean = packageName in exactPackages

    /** Built-in secure surfaces plus user-selected app exceptions. */
    fun isShielded(
        packageName: String?,
        userExceptions: Set<String>,
    ): Boolean = packageName != null && (isSecureSurface(packageName) || packageName in userExceptions)
}
