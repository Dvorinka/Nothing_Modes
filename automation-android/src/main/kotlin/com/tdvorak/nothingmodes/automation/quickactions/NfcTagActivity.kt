package com.tdvorak.nothingmodes.automation.quickactions

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import com.tdvorak.nothingmodes.automation.lifecycle.AutomationService
import com.tdvorak.nothingmodes.automation.lifecycle.startForegroundServiceSafely

/**
 * Opened by Android when a tag written by this app is tapped (#77). Forwards
 * the tag id to the engine and closes without drawing anything.
 */
class NfcTagActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tagIdOf(intent?.data)?.let { tagId ->
            startForegroundServiceSafely(
                Intent(this, AutomationService::class.java)
                    .setAction(AutomationService.ACTION_NFC_TAG)
                    .putExtra(AutomationService.EXTRA_NFC_TAG_ID, tagId),
            )
        }
        finish()
    }

    companion object {
        private const val SCHEME = "nothingmodes"
        private const val HOST = "nfc"

        /** The URI written to a tag for [tagId]. */
        fun uriFor(tagId: String): Uri = Uri.Builder().scheme(SCHEME).authority(HOST).appendPath(tagId).build()

        fun tagIdOf(uri: Uri?): String? =
            uri
                ?.takeIf { it.scheme == SCHEME && it.host == HOST }
                ?.lastPathSegment
                ?.takeIf { it.isNotBlank() && it.length <= 64 }
    }
}
