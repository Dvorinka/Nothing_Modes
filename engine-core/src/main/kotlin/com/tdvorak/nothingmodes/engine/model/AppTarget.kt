package com.tdvorak.nothingmodes.engine.model

/** Shared by the picker and execution boundary, including imported automations. */
object AppTarget {
    private val packageName = Regex("[A-Za-z][A-Za-z0-9_]*(?:[.][A-Za-z][A-Za-z0-9_]*)+")
    private val protectedPackages = setOf(
        "android", "com.android.systemui", "com.android.settings", "com.android.phone",
        "com.android.shell", "com.android.providers.settings", "com.android.providers.telephony",
        "com.android.permissioncontroller", "com.google.android.permissioncontroller",
        "com.android.packageinstaller", "com.google.android.packageinstaller",
        "com.android.networkstack", "com.google.android.gms", "com.google.android.gsf",
        "moe.shizuku.privileged.api", "com.tdvorak.nothingmodes", "com.tdvorak.nothingmodes.debug",
    )

    fun valid(pkg: String): Boolean = pkg == "android" || (pkg.length <= 255 && packageName.matches(pkg))

    fun canForceStop(pkg: String, self: String): Boolean = valid(pkg) && pkg != self && pkg !in protectedPackages
}
