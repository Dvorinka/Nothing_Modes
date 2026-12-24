package com.tdvorak.nothingmodes.widget

import android.content.Context
import android.content.Intent
import dagger.hilt.EntryPoints

/**
 * Resolve the Hilt graph without throwing. Widget renders happen outside an
 * Activity, sometimes before the graph is warm; a throw here used to abort
 * `provideGlance` before `provideContent`, leaving the Glance loading layout
 * on screen forever.
 */
internal fun widgetEntryPoint(context: Context): WidgetEntryPoint? =
    runCatching {
        EntryPoints.get(context.applicationContext, WidgetEntryPoint::class.java)
    }.getOrNull()

internal fun launchIntentFor(context: Context): Intent? =
    runCatching { context.packageManager.getLaunchIntentForPackage(context.packageName) }.getOrNull()
