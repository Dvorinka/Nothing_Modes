package com.tdvorak.nothingmodes.capabilities.controllers

/**
 * Home-action bridge installed by the bound accessibility service.
 *
 * App-usage-limit enforcement needs GLOBAL_ACTION_HOME to bounce the user
 * out of an over-budget app; the accessibility host is the only standard
 * path for it. Null while the service is unbound — enforcement then falls
 * back to the warning notification alone.
 */
object AccessibilityHome {
    @Volatile
    var performer: (() -> Unit)? = null
}
