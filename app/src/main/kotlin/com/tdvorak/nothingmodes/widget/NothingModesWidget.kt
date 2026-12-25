package com.tdvorak.nothingmodes.widget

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
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.color.ColorProvider
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider as GlanceColorProvider
import com.tdvorak.nothingmodes.automation.quickactions.QuickActionTrigger
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val AutomationIdKey = ActionParameters.Key<String>("automation_id")

class NothingModesWidget : GlanceAppWidget() {
    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        // Every step is defensive: a throw before provideContent leaves the
        // launcher stuck on the Glance loading layout forever.
        val automations =
            withContext(Dispatchers.IO) {
                runCatching {
                    val store = widgetEntryPoint(context)?.automationStore() ?: return@runCatching emptyList()
                    store
                        .all()
                        .filter {
                            it.enabled && it.status == AutomationStatus.ARMED
                        }.sortedBy { it.priority }
                        .take(4)
                }.getOrDefault(emptyList())
            }

        val launchIntent = launchIntentFor(context)

        provideContent {
            NothingModesWidgetContent(automations, launchIntent)
        }
    }
}

@Composable
private fun NothingModesWidgetContent(
    automations: List<Automation>,
    launchIntent: Intent?,
) {
    val context = androidx.glance.LocalContext.current
    val accent = ColorProvider(day = Color(0xFFD71921), night = Color(0xFFD71921))
    val surface = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF111114))
    val surfaceRaised = ColorProvider(day = Color(0xFFEBEAE4), night = Color(0xFF1B1B20))
    val onSurface = ColorProvider(day = Color(0xFF111113), night = Color(0xFFF5F5F7))
    val onSurfaceVariant = ColorProvider(day = Color(0xFF5A5A60), night = Color(0xFF8E8E95))

    // Outer Box: clicking blank space or the title opens the app.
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
                .padding(12.dp)
                .then(openAppModifier),
    ) {
        Column(
            modifier = GlanceModifier.fillMaxWidth(),
        ) {
            Text(
                text = context.getString(StringsR.string.glyph_prev_owner_nm),
                style =
                    TextStyle(
                        color = accent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                modifier = GlanceModifier.padding(bottom = 8.dp),
            )

            if (automations.isEmpty()) {
                Text(
                    text = context.getString(StringsR.string.widget_no_automations),
                    style =
                        TextStyle(
                            color = onSurfaceVariant,
                            fontSize = 12.sp,
                        ),
                    modifier = GlanceModifier.padding(top = 8.dp),
                )
            } else {
                LazyColumn {
                    items(
                        items = automations,
                        itemId = {
                            it.id.value
                                .hashCode()
                                .toLong()
                        },
                    ) { automation ->
                        QuickActionItem(
                            automation = automation,
                            accent = accent,
                            surfaceRaised = surfaceRaised,
                            onSurface = onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionItem(
    automation: Automation,
    accent: GlanceColorProvider,
    surfaceRaised: GlanceColorProvider,
    onSurface: GlanceColorProvider,
) {
    val context = androidx.glance.LocalContext.current
    Row(
        modifier =
            GlanceModifier
                .fillMaxWidth()
                .background(surfaceRaised)
                .padding(12.dp)
                .clickable(
                    actionRunCallback<RunAutomationAction>(
                        actionParametersOf(AutomationIdKey to automation.id.value),
                    ),
                ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = automation.name.ifBlank { context.getString(StringsR.string.notif_untitled) },
                style = TextStyle(color = onSurface, fontSize = 13.sp),
            )
        }
        Text(
            text = context.getString(StringsR.string.widget_run),
            style = TextStyle(color = accent, fontSize = 11.sp, fontWeight = FontWeight.Medium),
        )
    }
    Spacer(modifier = GlanceModifier.height(6.dp))
}

class RunAutomationAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val id = parameters[AutomationIdKey] ?: return
        QuickActionTrigger.run(context, id)
    }
}

class NothingModesWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NothingModesWidget()
}
