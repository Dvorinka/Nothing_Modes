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
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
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
import com.tdvorak.nothingmodes.quicksettings.cycle.CycleSpec
import com.tdvorak.nothingmodes.quicksettings.cycle.CycleTilePrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Dedicated ultra-dim button: tap cycles the dimmer through its default
 * steps (25% → 50% → 75% → off). Unlike the generic cycle widget it needs
 * no configuration — the dim level is readable live.
 */
class UltraDimWidget : GlanceAppWidget() {
    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        var main: String? = null
        var hint: String? = null
        var permissionFix: Intent? = null
        runCatching {
            val action = CycleActions.ultraDim
            permissionFix = action.permissionFix(context)
            if (permissionFix == null) {
                withContext(Dispatchers.IO) {
                    val key = CycleTilePrefs.builtinKey(action.id)
                    val spec = CycleTilePrefs.load(context, key) ?: CycleSpec(action.id, action.defaultSteps)
                    val current = action.current(context)
                    val next = CycleEngine.nextValue(current, spec.steps)
                    main = current?.let { action.localizedFormat(context, it) }
                    hint =
                        if (UltraDimController.isTimedPauseActive) {
                            if (UltraDimController.isPausedIndefinitely) {
                                context.getString(StringsR.string.widget_paused_until_on)
                            } else {
                                val minutes = ((UltraDimController.pauseRemainingMillis() + 59_999L) / 60_000L).coerceAtLeast(1L)
                                context.getString(StringsR.string.widget_paused_mins, minutes.toInt())
                            }
                        } else {
                            next?.let { context.getString(StringsR.string.widget_next, action.localizedFormat(context, it)) }
                        }
                }
            }
        }

        provideContent {
            UltraDimWidgetContent(
                main = main,
                hint = hint,
                permissionFix = permissionFix,
            )
        }
    }
}

@Composable
private fun UltraDimWidgetContent(
    main: String?,
    hint: String?,
    permissionFix: Intent?,
) {
    val context = androidx.glance.LocalContext.current
    val offLabel = context.getString(StringsR.string.state_off)
    val surface = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF111114))
    val onSurface = ColorProvider(day = Color(0xFF111113), night = Color(0xFFF5F5F7))
    val onSurfaceVariant = ColorProvider(day = Color(0xFF5A5A60), night = Color(0xFF8E8E95))
    val accent = ColorProvider(day = Color(0xFFD71921), night = Color(0xFFD71921))

    val tapModifier =
        if (permissionFix != null) {
            GlanceModifier.clickable(actionStartActivity(permissionFix))
        } else {
            GlanceModifier.clickable(actionRunCallback<UltraDimWidgetAction>())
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
                text = context.getString(StringsR.string.qs_short_dim),
                style = TextStyle(color = onSurfaceVariant, fontSize = 11.sp),
            )
            Text(
                text = main ?: context.getString(if (permissionFix != null) StringsR.string.widget_setup else StringsR.string.qs_tap),
                style =
                    TextStyle(
                        color = if (main != null && main != offLabel) accent else onSurface,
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

class UltraDimWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val action = CycleActions.ultraDim
        withContext(Dispatchers.IO) {
            runCatching {
                if (UltraDimController.isTimedPauseActive) {
                    UltraDimController.resumePause(context)
                } else {
                    val key = CycleTilePrefs.builtinKey(action.id)
                    val spec = CycleTilePrefs.load(context, key) ?: CycleSpec(action.id, action.defaultSteps)
                    CycleEngine.advance(context, spec, key)
                }
            }
        }
        UltraDimWidget().update(context, glanceId)
    }
}

class UltraDimWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = UltraDimWidget()
}
