package com.tdvorak.nothingmodes

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import com.tdvorak.nothingmodes.data.crash.CrashReporting

/**
 * Lightweight launcher entry point. It is not Hilt-injected so it can still
 * open the standalone recovery screen when Application.onCreate failed before
 * the main dependency graph was ready. Normal launches are forwarded straight
 * to [MainActivity].
 */
class LauncherRouterActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val target =
            if (CrashReporting.hasBootCrash()) {
                Intent(this, CrashRecoveryActivity::class.java)
            } else {
                CrashReporting.beginLaunch()
                Intent(this, MainActivity::class.java)
            }
        startActivity(target)
        finish()
    }
}
