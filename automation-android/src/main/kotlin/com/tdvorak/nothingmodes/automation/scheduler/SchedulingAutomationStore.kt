package com.tdvorak.nothingmodes.automation.scheduler

import android.content.Context
import android.content.Intent
import android.util.Log
import com.tdvorak.nothingmodes.automation.lifecycle.AutomationService
import com.tdvorak.nothingmodes.automation.lifecycle.PersistentMonitorService
import com.tdvorak.nothingmodes.automation.lifecycle.startForegroundServiceSafely
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.AutomationStatus
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.model.allTriggers
import com.tdvorak.nothingmodes.engine.model.EngineJson
import com.tdvorak.nothingmodes.engine.runtime.AutomationStore

/**
 * AutomationStore decorator that keeps the platform-side scheduling
 * (alarms, geofences) in sync with store mutations.
 *
 * Without this, saving or deleting an automation only touched the database:
 * new time triggers were never armed, deleted automations kept their alarms
 * and geofences, and disabling an automation left stale registrations.
 */
class SchedulingAutomationStore(
    private val context: Context,
    private val delegate: AutomationStore,
    private val scheduler: AutomationScheduler,
) : AutomationStore {
    override suspend fun get(id: AutomationId): Automation? = delegate.get(id)

    override suspend fun armed(): List<Automation> = delegate.armed()

    override suspend fun all(): List<Automation> = delegate.all()

    override suspend fun save(automation: Automation) {
        delegate.save(automation)
        runCatching {
            scheduler.cancel(automation.id)
            if (automation.enabled && automation.status == AutomationStatus.ARMED) {
                scheduler.schedule(automation)
                if (automation.allTriggers.any { it is Trigger.Immediate }) {
                    dispatchRegistered(automation.id)
                }
            } else {
                // Disabled/held modes may still be lifecycle-active — restore
                // their snapshots before they go dark.
                dispatchRemoved(automation)
            }
        }.onFailure { Log.w(TAG, "Failed to reschedule ${automation.id.value}", it) }
        refreshIntentTriggers()
    }

    override suspend fun delete(id: AutomationId) {
        val existing = runCatching { delegate.get(id) }.getOrNull()
        delegate.delete(id)
        runCatching { scheduler.cancel(id) }
            .onFailure { Log.w(TAG, "Failed to cancel schedules for ${id.value}", it) }
        existing?.let { dispatchRemoved(it) }
        refreshIntentTriggers()
    }

    /**
     * Asks the persistent monitor to re-read the armed automations for the
     * dynamic receivers and interval deadlines. Existing deadlines keep their phase.
     */
    private fun refreshIntentTriggers() {
        runCatching {
            context.startForegroundServiceSafely(
                Intent(context, PersistentMonitorService::class.java).apply {
                    action = PersistentMonitorService.ACTION_REFRESH_INTENT_TRIGGERS
                },
            )
        }.onFailure { Log.w(TAG, "Failed to request intent-trigger refresh", it) }
    }

    /**
     * Asks the engine to tear down a live mode (restore snapshots, glyph off,
     * deactivate) after it was deleted or disabled — the trigger path never
     * sees these removals, so without this the settings stay stuck.
     */
    private fun dispatchRemoved(automation: Automation) {
        runCatching {
            val json = EngineJson.json.encodeToString(Automation.serializer(), automation)
            val intent =
                Intent(context, AutomationService::class.java).apply {
                    action = AutomationService.ACTION_AUTOMATION_REMOVED
                    putExtra(AutomationService.EXTRA_AUTOMATION_JSON, json)
                }
            context.startForegroundServiceSafely(intent)
        }.onFailure { Log.w(TAG, "Failed to dispatch removal for ${automation.id.value}", it) }
    }

    private fun dispatchRegistered(id: AutomationId) {
        runCatching {
            val intent =
                Intent(context, AutomationService::class.java).apply {
                    action = AutomationService.ACTION_REGISTERED
                    putExtra(AutomationAlarmReceiver.EXTRA_AUTOMATION_ID, id.value)
                }
            context.startForegroundServiceSafely(intent)
        }.onFailure { Log.w(TAG, "Failed to dispatch registration for ${id.value}", it) }
    }

    private companion object {
        const val TAG = "SchedulingStore"
    }
}
