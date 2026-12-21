package com.tdvorak.nothingmodes.ui.util

import android.content.Context
import android.content.Intent
import android.provider.Settings

/**
 * Opens a system settings page without crashing on OEMs that removed the
 * specific settings activity. Falls back to the generic Settings home.
 */
fun openSystemSettings(
    context: Context,
    intent: Intent,
): Boolean {
    if (runCatching { context.startActivity(intent) }.isSuccess) return true
    if (intent.action == Settings.ACTION_SETTINGS) return false

    val fallback = Intent(Settings.ACTION_SETTINGS).addFlags(intent.flags)
    return runCatching { context.startActivity(fallback) }.isSuccess
}
