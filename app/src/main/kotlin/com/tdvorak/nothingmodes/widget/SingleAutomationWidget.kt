package com.tdvorak.nothingmodes.widget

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
import com.tdvorak.nothingmodes.automation.quickactions.QuickActionTrigger
import com.tdvorak.nothingmodes.engine.model.Automation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val AutomationIdKey = ActionParameters.Key<String>("automation_id")

class SingleAutomationWidget : GlanceAppWidget() {
    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        var automation: Automation? = null
        var launchIntent: Intent? = null
        runCatching {
            // Read the configured automation ID from SharedPreferences.
            // The config activity keys entries by the integer appWidgetId, so
            // resolve it from the GlanceId — the GlanceId's toString() does not
            // match and would never find the configured automation.
            val prefs = context.getSharedPreferences("single_widget_prefs", Context.MODE_PRIVATE)
            val appWidgetId =
                runCatching {
                    GlanceAppWidgetManager(context).getAppWidgetId(id)
                }.getOrDefault(AppWidgetManager.INVALID_APPWIDGET_ID)
            val automationId = runCatching { prefs.getString("widget_$appWidgetId", null) }.getOrNull()

            automation =
                withContext(Dispatchers.IO) {
                    runCatching {
                        automationId?.let {
                            widgetEntryPoint(context)?.automationStore()?.get(
                                com.tdvorak.nothingmodes.engine.model
                                    .AutomationId(it),
                            )
                        }
                    }.getOrNull()
                }
            launchIntent = launchIntentFor(context)
        }

        // Always reach provideContent, even if prefs/Hilt fail above — the
        // widget renders its tap-to-open fallback instead of hanging on loading.
        provideContent {
            SingleAutomationWidgetContent(automation, launchIntent)
        }
    }
}

@Composable
private fun SingleAutomationWidgetContent(
    automation: Automation?,
    launchIntent: Intent?,
) {
    val context = androidx.glance.LocalContext.current
    val surface = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF111114))
    val onSurface = ColorProvider(day = Color(0xFF111113), night = Color(0xFFF5F5F7))
    val onSurfaceVariant = ColorProvider(day = Color(0xFF5A5A60), night = Color(0xFF8E8E95))

    if (automation == null) {
        val openAppModifier =
            if (launchIntent != null) {
                GlanceModifier.clickable(actionStartActivity(launchIntent))
            } else {
                GlanceModifier
            }
        Box(
            modifier =
                GlanceModifier
                    .fillMaxSize()
                    .background(surface)
                    .padding(8.dp)
                    .then(openAppModifier),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = context.getString(StringsR.string.widget_tap_open),
                style = TextStyle(color = onSurfaceVariant, fontSize = 11.sp),
            )
        }
        return
    }

    Column(
        modifier =
            GlanceModifier
                .fillMaxSize()
                .background(surface)
                .padding(8.dp)
                .clickable(
                    actionRunCallback<RunSingleAutomationAction>(
                        actionParametersOf(AutomationIdKey to automation.id.value),
                    ),
                ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Icon circle: use 1-char glyph if present, otherwise first letter of the name (never print raw slug IDs).
        val badgeText =
            automation.icon
                .trim()
                .takeIf { it.isNotEmpty() && it.codePointCount(0, it.length) == 1 }
                ?: automation.name
                    .firstOrNull()
                    ?.uppercaseChar()
                    ?.toString()
                ?: "?"
        Text(
            text = badgeText,
            style =
                TextStyle(
                    color = onSurface,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                ),
        )
        Text(
            text = automation.name.ifBlank { context.getString(StringsR.string.notif_untitled) },
            style = TextStyle(color = onSurface, fontSize = 11.sp),
            modifier = GlanceModifier.padding(top = 4.dp),
        )
    }
}

class RunSingleAutomationAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val id = parameters[AutomationIdKey] ?: return
        QuickActionTrigger.run(context, id)
    }
}

class SingleAutomationWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SingleAutomationWidget()
}
