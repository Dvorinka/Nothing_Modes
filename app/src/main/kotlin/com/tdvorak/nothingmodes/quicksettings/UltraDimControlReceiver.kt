package com.tdvorak.nothingmodes.quicksettings

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.tdvorak.nothingmodes.capabilities.controllers.UltraDimController
import com.tdvorak.nothingmodes.strings.R as StringsR
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Notification action target for the ultra-dim overlay. Steps are temporary
 * adjustments — they move the live intensity, never the mode's stored value.
 * Non-exported: only our own notification PendingIntents may fire it.
 */
class UltraDimControlReceiver : BroadcastReceiver() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        when (intent.action) {
            ACTION_DIM_LESS -> UltraDimController.adjustTo(context, UltraDimController.percent - STEP)
            ACTION_DIM_MORE -> UltraDimController.adjustTo(context, UltraDimController.percent + STEP)
            ACTION_DIM_OFF -> UltraDimController.hide(context)
            ACTION_DIM_PAUSE -> UltraDimController.pauseFor(context, PAUSE_MS)
            ACTION_DIM_PAUSE_REDUCE -> UltraDimController.adjustPauseBy(context, -PAUSE_MS)
            ACTION_DIM_RESUME -> UltraDimController.resumePause(context)
            ACTION_DIM_SHIELD_FOREGROUND -> {
                val pkg = UltraDimController.shieldCurrentForegroundApp(context)
                val appContext = context.applicationContext
                if (pkg == null) {
                    Toast.makeText(appContext, appContext.getString(StringsR.string.ud_shield_none), Toast.LENGTH_SHORT).show()
                } else {
                    val label =
                        runCatching {
                            val pm = appContext.packageManager
                            pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
                        }.getOrDefault(pkg)
                    Toast.makeText(appContext, appContext.getString(StringsR.string.ud_shielded_app, label), Toast.LENGTH_SHORT).show()
                    UltraDimNotifier.sync(context)
                }
            }
            ACTION_DIM_DISMISSED -> {
                UltraDimNotifier.sync(context)
                val pending = goAsync()
                scope.launch {
                    try {
                        delay(DISMISSED_RETRY_MS)
                        UltraDimNotifier.sync(context)
                    } finally {
                        pending.finish()
                    }
                }
            }
            ACTION_DIM_ON -> {
                // Re-arm at the level the still-active mode configured.
                val pending = goAsync()
                scope.launch {
                    try {
                        val percent = UltraDimNotifier.engagedPercent(context) ?: DEFAULT_ON
                        UltraDimController.show(context, percent)
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_DIM_LESS = "com.tdvorak.nothingmodes.ULTRA_DIM_LESS"
        const val ACTION_DIM_MORE = "com.tdvorak.nothingmodes.ULTRA_DIM_MORE"
        const val ACTION_DIM_OFF = "com.tdvorak.nothingmodes.ULTRA_DIM_OFF"
        const val ACTION_DIM_ON = "com.tdvorak.nothingmodes.ULTRA_DIM_ON"
        const val ACTION_DIM_PAUSE = "com.tdvorak.nothingmodes.ULTRA_DIM_PAUSE"
        const val ACTION_DIM_PAUSE_REDUCE = "com.tdvorak.nothingmodes.ULTRA_DIM_PAUSE_REDUCE"
        const val ACTION_DIM_RESUME = "com.tdvorak.nothingmodes.ULTRA_DIM_RESUME"
        const val ACTION_DIM_SHIELD_FOREGROUND = "com.tdvorak.nothingmodes.ULTRA_DIM_SHIELD_FOREGROUND"
        const val ACTION_DIM_DISMISSED = "com.tdvorak.nothingmodes.ULTRA_DIM_DISMISSED"
        private const val STEP = 10
        private const val PAUSE_MS = 5 * 60 * 1000L
        private const val DISMISSED_RETRY_MS = 1_000L
        private const val DEFAULT_ON = 50
    }
}
