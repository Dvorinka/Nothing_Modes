package com.tdvorak.nothingmodes.ui.prefs

import android.content.Context
import android.content.SharedPreferences
import com.tdvorak.nothingmodes.engine.model.CreatorProfile

/** Lightweight local store for the user's sharing attribution. Saved automatically from share sheets. */
class CreatorPreferences(
    context: Context,
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun get(): CreatorProfile =
        CreatorProfile(
            displayName = prefs.getString(KEY_DISPLAY_NAME, "") ?: "",
            handle = prefs.getString(KEY_HANDLE, "") ?: "",
            email = prefs.getString(KEY_EMAIL, "") ?: "",
            github = prefs.getString(KEY_GITHUB, "") ?: "",
            license = CreatorProfile.DEFAULT_LICENSE,
        )

    fun save(profile: CreatorProfile) {
        val sanitized = profile.sanitized()
        prefs
            .edit()
            .putString(KEY_DISPLAY_NAME, sanitized.displayName)
            .putString(KEY_HANDLE, sanitized.handle)
            .putString(KEY_EMAIL, sanitized.email)
            .putString(KEY_GITHUB, sanitized.github)
            // Remove legacy fields that are no longer collected or shown.
            .remove(KEY_LEGACY_NOTE)
            .remove(KEY_LEGACY_LICENSE)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "creator_profile"
        private const val KEY_DISPLAY_NAME = "display_name"
        private const val KEY_HANDLE = "handle"
        private const val KEY_EMAIL = "email"
        private const val KEY_GITHUB = "github"
        private const val KEY_LEGACY_NOTE = "note"
        private const val KEY_LEGACY_LICENSE = "license"
    }
}
