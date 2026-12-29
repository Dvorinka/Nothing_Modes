package com.tdvorak.nothingmodes.widget

import com.tdvorak.nothingmodes.quicksettings.cycle.localizedFormat
import com.tdvorak.nothingmodes.quicksettings.cycle.localizedLabel
import com.tdvorak.nothingmodes.strings.R as StringsR
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.color.ColorProvider
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.tdvorak.nothingmodes.capabilities.controllers.UltraDimController
import com.tdvorak.nothingmodes.quicksettings.cycle.CycleActions
import com.tdvorak.nothingmodes.quicksettings.cycle.CycleEngine
import com.tdvorak.nothingmodes.quicksettings.cycle.CycleTilePrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val WidgetIdKey = ActionParameters.Key<Int>("app_widget_id")

/**
 * Home-screen companion to the cycle tiles: one tap applies the next step of
 * the spec chosen in [CycleWidgetConfigActivity]. Stateful actions show the
 * current value plus the next step; stateless ones (the mode runner) show
 * what the tap will run — same engine, same prefs namespace.
 */
class CycleWidget : GlanceAppWidget() {
    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        var label = context.getString(StringsR.string.widget_label_cycle)
        var main: String? = null
        var hint: String? = null
        var action: com.tdvorak.nothingmodes.quicksettings.cycle.CycleAction? = null
        runCatching {
            appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
            val key = CycleTilePrefs.widgetKey(appWidgetId)
            val spec = CycleTilePrefs.load(context, key)
            val resolvedAction = spec?.let { CycleActions.byId(it.actionId) }
            action = resolvedAction
            label = resolvedAction?.localizedLabel(context)?.uppercase() ?: context.getString(StringsR.string.widget_label_cycle)
            val ready = resolvedAction != null && resolvedAction.permissionFix(context) == null

            // Resolve display strings here — Glance content is not suspend-friendly.
            if (spec != null && resolvedAction != null && ready) {
                withContext(Dispatchers.IO) {
                    val steps = CycleEngine.steps(context, spec)
                    val current = resolvedAction.current(context) ?: CycleTilePrefs.cursor(context, key)
                    val next = CycleEngine.nextValue(current, steps)
                    if (resolvedAction.showsNext) {
                        main = next?.let { resolvedAction.describe(context, it) } ?: context.getString(StringsR.string.widget_none_armed)
                        hint = if (next != null) context.getString(StringsR.string.widget_tap_to_run) else null
                    } else {
                        main = current?.let { resolvedAction.describe(context, it) }
                        hint =
                            if (resolvedAction == CycleActions.ultraDim && UltraDimController.isTimedPauseActive) {
                                if (UltraDimController.isPausedIndefinitely) {
                                    context.getString(StringsR.string.widget_paused_until_on)
                                } else {
                                    val minutes = ((UltraDimController.pauseRemainingMillis() + 59_999L) / 60_000L).coerceAtLeast(1L)
                                    context.getString(StringsR.string.widget_paused_mins, minutes.toInt())
                                }
                            } else {
                                next?.let { context.getString(StringsR.string.widget_next, resolvedAction.describe(context, it)) }
                            }
                    }
                }
            }
        }
        val launchIntent = launchIntentFor(context)

        provideContent {
            CycleWidgetContent(
                label = label,
                main = main,
                hint = hint,
                action = action,
                appWidgetId = appWidgetId,
                launchIntent = launchIntent,
            )
        }
    }
}

@Composable
private fun CycleWidgetContent(
    label: String,
    main: String?,
    hint: String?,
    action: com.tdvorak.nothingmodes.quicksettings.cycle.CycleAction?,
    appWidgetId: Int,
    launchIntent: Intent?,
) {
    val surface = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF111114))
    val onSurface = ColorProvider(day = Color(0xFF111113), night = Color(0xFFF5F5F7))
    val onSurfaceVariant = ColorProvider(day = Color(0xFF5A5A60), night = Color(0xFF8E8E95))
    val accent = ColorProvider(day = Color(0xFFD71921), night = Color(0xFFD71921))
    val context = androidx.glance.LocalContext.current

    // Unconfigured widgets open their own config activity instead of a dead
    // tap; permission-blocked ones open the fix, configured ones run.
    val tapModifier =
        when {
            action == null ->
                if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    GlanceModifier.clickable(
                        actionStartActivity(
                            Intent(context, CycleWidgetConfigActivity::class.java)
                                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                        ),
                    )
                } else {
                    launchIntent?.let { GlanceModifier.clickable(actionStartActivity(it)) }
                        ?: GlanceModifier
                }
            else -> {
                val fix = action.permissionFix(context)
                if (fix != null) {
                    GlanceModifier.clickable(actionStartActivity(fix))
                } else {
                    GlanceModifier.clickable(
                        actionRunCallback<CycleWidgetAction>(
                            actionParametersOf(WidgetIdKey to appWidgetId),
                        ),
                    )
                }
            }
        }

    Box(
        modifier =
            GlanceModifier
                .fillMaxSize()
                .background(surface)
                .padding(8.dp)
                .then(tapModifier),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = TextStyle(color = onSurfaceVariant, fontSize = 11.sp),
            )
            Text(
                text = main ?: if (action == null) context.getString(StringsR.string.ct_tap_setup) else "-",
                style =
                    TextStyle(
                        color = if (main != null) accent else onSurface,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                modifier = GlanceModifier.padding(top = 4.dp),
                maxLines = 1,
            )
            if (hint != null) {
                Text(
                    text = hint,
                    style = TextStyle(color = onSurfaceVariant, fontSize = 10.sp),
                    modifier = GlanceModifier.padding(top = 2.dp),
                    maxLines = 1,
                )
            }
        }
    }
}

class CycleWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val appWidgetId = parameters[WidgetIdKey] ?: return
        val key = CycleTilePrefs.widgetKey(appWidgetId)
        val spec = CycleTilePrefs.load(context, key) ?: return
        withContext(Dispatchers.IO) {
            runCatching {
                if (spec.actionId == CycleActions.ultraDim.id && UltraDimController.isTimedPauseActive) {
                    UltraDimController.resumePause(context)
                } else {
                    CycleEngine.advance(context, spec, key).result
                }
            }
        }
        CycleWidget().update(context, glanceId)
    }
}

class CycleWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CycleWidget()
}
