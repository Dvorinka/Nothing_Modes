package com.tdvorak.nothingmodes.engine.model

import kotlinx.serialization.Serializable

/**
 * Optional attribution metadata for exported/shared routines.
 * All fields are optional so old exports and anonymous shares keep working.
 *
 * Community items use one license for everything: GPL-3.0. The legacy [license]
 * field stays serialized for compatibility, but sanitization always pins it to
 * [DEFAULT_LICENSE] and the app no longer offers a license picker or a profile
 * description.
 */
@Serializable
data class CreatorProfile(
    val displayName: String = "",
    val handle: String = "",
    val email: String = "",
    val github: String = "",
    val license: String = DEFAULT_LICENSE,
) {
    companion object {
        const val DEFAULT_LICENSE = "GPL-3.0"
    }

    val isAnonymous: Boolean get() = displayName.isBlank() && handle.isBlank() && email.isBlank()

    /** Sanitizes values that should not be exported and pins the single community license. */
    fun sanitized(): CreatorProfile =
        copy(
            displayName = displayName.trim().take(120),
            handle = handle.trim().take(120),
            email = email.trim().take(320),
            github = github.trim().take(200),
            license = DEFAULT_LICENSE,
        )
}
