package com.tdvorak.nothingmodes.ui.util

import android.app.Activity
import android.os.Build
import androidx.core.view.WindowCompat

/**
 * Edge-to-edge setup without the deprecated Window color APIs that AndroidX
 * Activity's legacy EdgeToEdge implementation still calls on older releases.
 *
 * Android 15 draws edge-to-edge by default. On older releases the theme keeps
 * transparent system bars and this only disables decor fitting; status and
 * navigation bar icon contrast is set from the Compose theme.
 */
fun Activity.setupEdgeToEdge() {
    WindowCompat.setDecorFitsSystemWindows(window, false)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        window.isStatusBarContrastEnforced = false
        window.isNavigationBarContrastEnforced = false
    }
}
