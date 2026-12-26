package com.tdvorak.nothingmodes.widget

import com.tdvorak.nothingmodes.quicksettings.cycle.localizedFormat
import com.tdvorak.nothingmodes.strings.R as StringsR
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
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.tdvorak.nothingmodes.quicksettings.cycle.CycleAction
import com.tdvorak.nothingmodes.quicksettings.cycle.CycleActions
import com.tdvorak.nothingmodes.quicksettings.cycle.CycleEngine
import com.tdvorak.nothingmodes.quicksettings.cycle.CycleSpec
import com.tdvorak.nothingmodes.quicksettings.cycle.CycleTilePrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val QuickActionIdKey = ActionParameters.Key<String>("quick_cycle_action")

/**
 * Ready-made home-screen buttons for the single-setting cycle actions
 * (screen timeout, brightness). Tap advances the same spec the Quick Settings
 * tile uses; the steps can be edited in Quick settings and both surfaces pick
 * it up.
 */
open class QuickCycleWidget(
    private val actionId: String,
    private val titleRes: Int,
) : GlanceAppWidget() {
    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        var main: String? = null
        var hint: String? = null
        var permissionFix: Intent? = null
        runCatching {
            val action = CycleActions.byId(actionId) ?: return@runCatching
            permissionFix = action.permissionFix(context)
            if (permissionFix == null) {
                withContext(Dispatchers.IO) {
                    val key = CycleTilePrefs.builtinKey(actionId)
                    val spec = CycleTilePrefs.load(context, key) ?: CycleSpec(actionId, action.defaultSteps)
                    val steps = CycleEngine.steps(context, spec)
                    val current = action.current(context) ?: CycleTilePrefs.cursor(context, key)
                    val next = CycleEngine.nextValue(current, steps)
                    main = current?.let { action.localizedFormat(context, it) } ?: context.getString(StringsR.string.qs_tap)
                    hint = next?.let { context.getString(StringsR.string.widget_next, action.localizedFormat(context, it)) }
                }
            }
        }
        val launchIntent = launchIntentFor(context)
        provideContent {
            QuickCycleWidgetContent(
                title = context.getString(titleRes),
                main = main,
                hint = hint,
                permissionFix = permissionFix,
                actionId = actionId,
                launchIntent = launchIntent,
            )
        }
    }
}

@Composable
private fun QuickCycleWidgetContent(
    title: String,
    main: String?,
    hint: String?,
    permissionFix: Intent?,
    actionId: String,
    launchIntent: Intent?,
) {
    val context = androidx.glance.LocalContext.current
    val surface = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF111114))
    val onSurface = ColorProvider(day = Color(0xFF111113), night = Color(0xFFF5F5F7))
    val onSurfaceVariant = ColorProvider(day = Color(0xFF5A5A60), night = Color(0xFF8E8E95))
    val accent = ColorProvider(day = Color(0xFFD71921), night = Color(0xFFD71921))

    val tapModifier =
        when {
            permissionFix != null -> GlanceModifier.clickable(actionStartActivity(permissionFix))
            launchIntent != null && main == null -> GlanceModifier.clickable(actionStartActivity(launchIntent))
            else ->
                GlanceModifier.clickable(
                    actionRunCallback<QuickCycleWidgetAction>(
                        actionParametersOf(QuickActionIdKey to actionId),
                    ),
                )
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
                text = title,
                style = TextStyle(color = onSurfaceVariant, fontSize = 11.sp),
            )
            Text(
                text = main ?: context.getString(if (permissionFix != null) StringsR.string.widget_setup else StringsR.string.qs_tap),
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

class QuickCycleWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val actionId = parameters[QuickActionIdKey] ?: return
        val action = CycleActions.byId(actionId) ?: return
        withContext(Dispatchers.IO) {
            runCatching {
                val key = CycleTilePrefs.builtinKey(actionId)
                val spec = CycleTilePrefs.load(context, key) ?: CycleSpec(actionId, action.defaultSteps)
                CycleEngine.advance(context, spec, key)
            }
        }
        when (actionId) {
            CycleActions.screenTimeout.id -> ScreenTimeoutWidget().update(context, glanceId)
            CycleActions.brightness.id -> BrightnessWidget().update(context, glanceId)
        }
    }
}

class ScreenTimeoutWidget : QuickCycleWidget(CycleActions.screenTimeout.id, StringsR.string.qs_short_timeout)

class BrightnessWidget : QuickCycleWidget(CycleActions.brightness.id, StringsR.string.qs_short_bright)

class ScreenTimeoutWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ScreenTimeoutWidget()
}

class BrightnessWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = BrightnessWidget()
}
