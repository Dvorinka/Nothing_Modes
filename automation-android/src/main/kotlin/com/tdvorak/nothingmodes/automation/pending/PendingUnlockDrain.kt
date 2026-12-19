package com.tdvorak.nothingmodes.automation.pending

import com.tdvorak.nothingmodes.capabilities.PendingUnlockStore
import com.tdvorak.nothingmodes.engine.model.actionDescription
import com.tdvorak.nothingmodes.engine.runtime.ActionExecutor
import com.tdvorak.nothingmodes.engine.runtime.ActionResult
import com.tdvorak.nothingmodes.engine.runtime.AuditEvent
import com.tdvorak.nothingmodes.engine.runtime.AuditKind
import com.tdvorak.nothingmodes.engine.runtime.AuditSink
import com.tdvorak.nothingmodes.engine.runtime.FireContext
import com.tdvorak.nothingmodes.engine.runtime.NoopAuditSink
import com.tdvorak.nothingmodes.engine.runtime.failureLabel
import kotlinx.coroutines.CancellationException

/** Replays queued UI actions after unlock — shared by the service's direct
 *  drain and the notification-tap broadcast. Also used for the locked-write
 *  queue: settings written under the keyguard are reverted by the platform
 *  at unlock, so they are replayed here to win the race. Returns entries that
 *  finished processing, excluding actions still deferred behind the keyguard. */
object PendingUnlockDrain {
    suspend fun run(
        store: PendingUnlockStore,
        executor: ActionExecutor,
        audit: AuditSink = NoopAuditSink,
    ): List<PendingUnlockStore.PendingAction> {
        val replayed = mutableListOf<PendingUnlockStore.PendingAction>()
        store.drain().forEach { entry ->
            val ctx =
                FireContext(
                    eventId = "unlock:${System.currentTimeMillis()}",
                    executionId = "unlock:${entry.automationId.value}:${entry.queuedAtMillis}",
                    automationId = entry.automationId,
                    actionIndex = -1,
                    priority = 0,
                )
            val result =
                try {
                    executor.execute(entry.action, ctx)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    ActionResult.Failure(e::class.simpleName ?: "drain_exception")
                }
            // If the keyguard is still up the executor re-queues the action;
            // that is still pending work, not a completed replay.
            if (result == ActionResult.DeferredUntilUnlock) return@forEach
            replayed.add(entry)
            val failure = result.failureLabel(entry.action)
            runCatching {
                audit.record(
                    AuditEvent(
                        automationId = entry.automationId,
                        kind = if (failure != null) AuditKind.ACTION_FAILED else AuditKind.ACTION_REPLAYED,
                        atMillis = System.currentTimeMillis(),
                        detail =
                            if (failure != null) {
                                "unlock replay: $failure"
                            } else {
                                "unlock replay: ${actionDescription(entry.action)}"
                            },
                        eventId = ctx.eventId,
                        executionId = ctx.executionId,
                    ),
                )
            }
        }
        return replayed
    }
}
