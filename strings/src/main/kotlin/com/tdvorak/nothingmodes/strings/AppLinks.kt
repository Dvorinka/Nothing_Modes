package com.tdvorak.nothingmodes.strings

/**
 * Single source for external URLs, package identifiers and deep-link hosts used across modules.
 * Keep flavor-specific store entries as helper functions so UI and services never duplicate literals.
 */
object AppLinks {
    // Project and community services
    const val GITHUB_OWNER = "Dvorinka"
    const val GITHUB_REPO = "Nothing_Modes"
    const val GITHUB_REPO_URL = "https://github.com/$GITHUB_OWNER/$GITHUB_REPO"
    const val GITHUB_LICENSE_URL = "$GITHUB_REPO_URL/blob/main/LICENSE"
    const val GITHUB_RELEASES_API = "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"

    const val COMMUNITY_BASE = "https://nothing-modes-infos-team.tdvorak.dev"
    const val COMMUNITY_LIBRARY_URL = "$COMMUNITY_BASE/library"
    const val FEEDBACK_ENDPOINT = "$COMMUNITY_BASE/api/feedback"
    const val CRASH_ENDPOINT = "$COMMUNITY_BASE/api/crash"
    const val RUSTRAK_DSN =
        "https://d5bd67a36a4944e39a58199b6c7046de@rustrak.tdvorak.dev/5"

    // Glyph Museum integration
    const val GLYPH_MUSEUM_WEB = "https://app.glyphmuseum.com"
    const val GLYPH_MUSEUM_POST_BASE = "$GLYPH_MUSEUM_WEB/post/"
    val GLYPH_MUSEUM_HOSTS = setOf("app.glyphmuseum.com", "glyphmuseum.com", "www.glyphmuseum.com")
    const val GLYPH_MUSEUM_ANDROID_PACKAGE = "com.pauwma.glyphmuseum"

    // Community import deep link
    const val IMPORT_SCHEME = "nothingmodes"
    const val IMPORT_HOST = "import"

    // Shizuku companion app
    const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
    const val SHIZUKU_DOWNLOAD_URL = "https://shizuku.rikka.app/download"
    const val SHIZUKU_RELEASES_URL = "https://github.com/RikkaApps/Shizuku/releases"

    fun marketUri(packageName: String): String = "market://details?id=$packageName"

    fun playStoreUrl(packageName: String): String =
        "https://play.google.com/store/apps/details?id=$packageName"
}
