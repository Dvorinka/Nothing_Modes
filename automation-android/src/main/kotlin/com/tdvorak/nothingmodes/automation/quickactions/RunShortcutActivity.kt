package com.tdvorak.nothingmodes.automation.quickactions

import android.app.Activity
import android.os.Bundle

/**
 * Target of a pinned "Add to home screen" shortcut (#77): runs the mode the
 * same way a widget tap does, then closes without drawing anything. Not
 * exported; the launcher starts pinned shortcuts on our behalf.
 */
class RunShortcutActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        intent.getStringExtra(EXTRA_AUTOMATION_ID)?.let { QuickActionTrigger.run(this, it) }
        finish()
    }

    companion object {
        const val ACTION_RUN = "com.tdvorak.nothingmodes.RUN_SHORTCUT"
        const val EXTRA_AUTOMATION_ID = "automation_id"
    }
}
