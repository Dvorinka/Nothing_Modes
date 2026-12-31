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
 *  finished processing, excluding actions still deferred behind the keyguard.
 *
 *  [groupByAutomation] collapses locked-write replays into one re-asserted
 *  audit row per automation (with all action names kept in the detail) so a
 *  single unlock cannot flood the execution log with individual replays. */
object PendingUnlockDrain {
    private const val REASSERT_PREFIX = "reassert: "

    private class Group {
        val successes = mutableListOf<String>()
        val failures = mutableListOf<String>()
        var eventId: String = ""
        var executionId: String? = null
        var atMillis: Long = 0L
    }

    suspend fun run(
        store: PendingUnlockStore,
        executor: ActionExecutor,
        audit: AuditSink = NoopAuditSink,
        groupByAutomation: Boolean = false,
    ): List<PendingUnlockStore.PendingAction> {
        val replayed = mutableListOf<PendingUnlockStore.PendingAction>()
        val groups = linkedMapOf<com.tdvorak.nothingmodes.engine.model.AutomationId, Group>()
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
            if (groupByAutomation) {
                val group = groups.getOrPut(entry.automationId) { Group() }
                if (group.eventId.isEmpty()) {
                    group.eventId = ctx.eventId
                    group.executionId = ctx.executionId
                    group.atMillis = System.currentTimeMillis()
                }
                val description = actionDescription(entry.action)
                if (failure != null) {
                    group.failures.add("$description: $failure")
                } else {
                    group.successes.add(description)
                }
            } else {
                record(
                    audit = audit,
                    entry = entry,
                    ctx = ctx,
                    failure = failure,
                )
            }
        }
        if (groupByAutomation) {
            groups.forEach { (automationId, group) ->
                if (group.successes.isNotEmpty()) {
                    runCatching {
                        audit.record(
                            AuditEvent(
                                automationId = automationId,
                                kind = AuditKind.ACTION_REPLAYED,
                                atMillis = group.atMillis,
                                detail = REASSERT_PREFIX + group.successes.joinToString("; "),
                                eventId = group.eventId,
                                executionId = group.executionId,
                            ),
                        )
                    }
                }
                if (group.failures.isNotEmpty()) {
                    runCatching {
                        audit.record(
                            AuditEvent(
                                automationId = automationId,
                                kind = AuditKind.ACTION_FAILED,
                                atMillis = group.atMillis,
                                detail = REASSERT_PREFIX + group.failures.joinToString("; "),
                                eventId = group.eventId,
                                executionId = group.executionId,
                            ),
                        )
                    }
                }
            }
        }
        return replayed
    }

    private suspend fun record(
        audit: AuditSink,
        entry: PendingUnlockStore.PendingAction,
        ctx: FireContext,
        failure: String?,
    ) {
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
}
