package com.tdvorak.nothingmodes.quicksettings

import com.tdvorak.nothingmodes.strings.R as StringsR
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.tdvorak.nothingmodes.capabilities.controllers.UltraDimController
import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.widget.WidgetEntryPoint
import dagger.hilt.EntryPoints
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Persistent, low-priority notification for the ultra-dim overlay.
 *
 * While the overlay is on it carries pause, app-shield and off actions and
 * opens [DimAdjustActivity]. While it is off but a still-active mode contains
 * a SetUltraDim action, a quiet "Turn on" entry stays posted — the mode keeps
 * its system-level handle even when the user temporarily removes the dim.
 * The notification shade is a trusted system surface, so these actions keep
 * working even on the fallback overlay path at high intensity where Android
 * drops touches to app windows.
 */
object UltraDimNotifier {
    private const val CHANNEL_ID = "ultra_dim"
    private const val NOTIFICATION_ID = 4100

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val handler = Handler(Looper.getMainLooper())

    /** Sync notification state with the current overlay intensity. */
    fun sync(context: Context) = sync(context, allowRecheck = true)

    private fun sync(
        context: Context,
        allowRecheck: Boolean,
    ) {
        val appContext = context.applicationContext
        val nm = appContext.getSystemService(NotificationManager::class.java) ?: return
        // An active mode's own card already carries Ultra Dim context and the
        // global pill/Quick Deck expose its controls; a second ongoing card is
        // noise. Manual/tile dimming still gets the standalone notification.
        if (com.tdvorak.nothingmodes.engine.runtime.ActiveModeState.isUltraDimOwned()) {
            nm.cancel(NOTIFICATION_ID)
            return
        }
        if (UltraDimController.isActive) {
            if (!NotificationManagerCompat.from(appContext).areNotificationsEnabled()) return
            ensureChannel(appContext, nm)
            val notification =
                if (UltraDimController.isTimedPauseActive) {
                    buildPaused(appContext)
                } else {
                    buildOn(appContext)
                }
            nm.notify(NOTIFICATION_ID, notification)
            return
        }
        // Overlay off. A live mode may still own the dimmer — check before
        // dropping the notification so the user keeps a way to re-enable it.
        scope.launch {
            val engaged = engagedPercent(appContext)
            if (engaged == null) {
                nm.cancel(NOTIFICATION_ID)
                return@launch
            }
            if (NotificationManagerCompat.from(appContext).areNotificationsEnabled()) {
                ensureChannel(appContext, nm)
                nm.notify(NOTIFICATION_ID, buildOff(appContext, engaged))
            }
            // Mode-end restores hide the overlay a beat before the activation
            // row flips to DEACTIVATED — re-verify once so a stale "off" entry
            // does not linger after the mode actually ended.
            if (allowRecheck) {
                handler.postDelayed({ sync(appContext, allowRecheck = false) }, 1_500)
            }
        }
    }

    /**
     * The dim level a currently active mode wants, or null when no active
     * mode contains a SetUltraDim action. Drives both the off-state
     * notification and "Turn on".
     */
    internal suspend fun engagedPercent(context: Context): Int? =
        withContext(Dispatchers.IO) {
            val entryPoint =
                runCatching {
                    EntryPoints.get(context.applicationContext, WidgetEntryPoint::class.java)
                }.getOrNull() ?: return@withContext null
            val provider = entryPoint.modeActivationProvider()
            val ids =
                runCatching { provider.activeModeIds() }
                    .getOrDefault(emptyList())
            val effective =
                runCatching { provider.activeEffectiveActions() }
                    .getOrDefault(emptyMap())
            val store = entryPoint.automationStore()
            suspend fun nestedPercent(
                actions: List<Action>,
                depth: Int,
                seen: Set<String>,
            ): Int? {
                actions
                    .filterIsInstance<Action.SetUltraDim>()
                    .firstOrNull { it.percent > 0 }
                    ?.let { return it.percent }
                if (depth >= 8) return null
                for (action in actions) {
                    if (action is Action.RunMode && action.automationId !in seen) {
                        val target = store.get(AutomationId(action.automationId)) ?: continue
                        nestedPercent(target.actions, depth + 1, seen + action.automationId)
                            ?.let { return it }
                    }
                }
                return null
            }
            for (id in ids) {
                val actions =
                    effective[id]
                        ?: store.get(AutomationId(id))?.actions
                        ?: continue
                nestedPercent(actions, 0, setOf(id))?.let { return@withContext it }
            }
            null
        }

    private fun pendingAction(
        context: Context,
        name: String,
    ): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            name.hashCode(),
            Intent(context, UltraDimControlReceiver::class.java).setAction(name),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    private fun adjustIntent(
        context: Context,
        suggestedPercent: Int,
    ): PendingIntent =
        PendingIntent.getActivity(
            context,
            0,
            Intent(context, DimAdjustActivity::class.java)
                .putExtra(DimAdjustActivity.EXTRA_SUGGESTED_PERCENT, suggestedPercent),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    private fun baseBuilder(context: Context) =
        NotificationCompat
            .Builder(context, CHANNEL_ID)
            .setSmallIcon(com.tdvorak.nothingmodes.automation.R.drawable.ic_notification)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setDeleteIntent(pendingAction(context, UltraDimControlReceiver.ACTION_DIM_DISMISSED))

    private fun buildOn(context: Context): Notification {
        val percent = UltraDimController.percent
        return baseBuilder(context)
            .setContentTitle(context.getString(StringsR.string.ud_title_on, percent))
            .setContentText(context.getString(StringsR.string.ud_text_on))
            .setContentIntent(adjustIntent(context, percent))
            .addAction(0, context.getString(StringsR.string.ud_action_pause5), pendingAction(context, UltraDimControlReceiver.ACTION_DIM_PAUSE))
            .addAction(0, context.getString(StringsR.string.ud_action_shield), pendingAction(context, UltraDimControlReceiver.ACTION_DIM_SHIELD_FOREGROUND))
            .addAction(0, context.getString(StringsR.string.dim_turn_off), pendingAction(context, UltraDimControlReceiver.ACTION_DIM_OFF))
            .setOngoing(true)
            .build()
    }

    /** Paused state: live countdown plus stackable duration controls. */
    private fun buildPaused(context: Context): Notification {
        val percent = UltraDimController.percent
        if (UltraDimController.isPausedIndefinitely) {
            return baseBuilder(context)
                .setContentTitle(context.getString(StringsR.string.ud_title_paused))
                .setContentText(context.getString(StringsR.string.ud_text_paused_until_on, percent))
                .setContentIntent(adjustIntent(context, percent))
                .addAction(0, context.getString(StringsR.string.ui_resume), pendingAction(context, UltraDimControlReceiver.ACTION_DIM_RESUME))
                .addAction(0, context.getString(StringsR.string.dim_turn_off), pendingAction(context, UltraDimControlReceiver.ACTION_DIM_OFF))
                .setOngoing(true)
                .build()
        }
        val deadline = UltraDimController.timedPauseEndsAtMillis ?: System.currentTimeMillis()
        return baseBuilder(context)
            .setContentTitle(context.getString(StringsR.string.ud_title_paused))
            .setContentText(context.getString(StringsR.string.ud_text_paused, formatPauseEnd(context, deadline), percent))
            .setContentIntent(adjustIntent(context, percent))
            .setWhen(deadline)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .addAction(0, context.getString(StringsR.string.ud_action_plus5), pendingAction(context, UltraDimControlReceiver.ACTION_DIM_PAUSE))
            .addAction(0, context.getString(StringsR.string.ui_resume), pendingAction(context, UltraDimControlReceiver.ACTION_DIM_RESUME))
            .addAction(0, context.getString(StringsR.string.dim_turn_off), pendingAction(context, UltraDimControlReceiver.ACTION_DIM_OFF))
            .setOngoing(true)
            .build()
    }

    private fun formatPauseEnd(context: Context, untilMillis: Long): String {
        val zone = java.time.ZoneId.systemDefault()
        val time = java.time.ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(untilMillis), zone)
        val now = java.time.ZonedDateTime.now(zone)
        val hm = java.time.format.DateTimeFormatter.ofPattern("HH:mm").format(time)
        return hm + if (time.toLocalDate() != now.toLocalDate()) context.getString(StringsR.string.notif_tomorrow) else ""
    }

    /** Off-but-engaged entry: a quiet handle that re-arms the mode's dim level. */
    private fun buildOff(
        context: Context,
        engagedPercent: Int,
    ): Notification =
        baseBuilder(context)
            .setContentTitle(context.getString(StringsR.string.ud_title_off))
            .setContentText(context.getString(StringsR.string.ud_text_off))
            .setContentIntent(adjustIntent(context, engagedPercent))
            .addAction(0, context.getString(StringsR.string.dim_turn_on, engagedPercent), pendingAction(context, UltraDimControlReceiver.ACTION_DIM_ON))
            // Swipeable on purpose — if the mode ended in the same instant the
            // recheck missed, the user can still dismiss a stale entry.
            .setOngoing(false)
            .setAutoCancel(false)
            .build()

    private fun ensureChannel(context: Context, nm: NotificationManager) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        if (nm.getNotificationChannel(CHANNEL_ID) != null) return
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(StringsR.string.tile_ultra_dim_label),
                NotificationManager.IMPORTANCE_LOW,
            ).apply { description = context.getString(StringsR.string.ud_channel_desc) },
        )
    }
}
