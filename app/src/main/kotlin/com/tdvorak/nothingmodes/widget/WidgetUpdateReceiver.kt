package com.tdvorak.nothingmodes.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.updateAll
import com.tdvorak.nothingmodes.automation.widget.WidgetRefreshHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

class WidgetUpdateReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent?,
    ) {
        if (intent?.action != WidgetRefreshHelper.ACTION_UPDATE_WIDGET) return
        // Without goAsync the process is fair game the moment onReceive
        // returns — a culled process silently skips the widget refresh.
        val pending = goAsync()
        scope.launch {
            try {
                runCatching { NothingModesWidget().updateAll(context) }
                runCatching { SingleAutomationWidget().updateAll(context) }
                runCatching { CycleWidget().updateAll(context) }
                runCatching { UltraDimWidget().updateAll(context) }
                runCatching { ScreenTimeoutWidget().updateAll(context) }
                runCatching { BrightnessWidget().updateAll(context) }
            } finally {
                pending.finish()
            }
        }
    }
}
