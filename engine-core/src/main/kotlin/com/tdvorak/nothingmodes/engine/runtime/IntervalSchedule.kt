package com.tdvorak.nothingmodes.engine.runtime

import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.AutomationStatus
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.model.allTriggers

/** Single owner. All times are elapsed milliseconds, independent of wall-clock changes. */
class IntervalSchedule {
    private data class Key(val id: AutomationId, val period: Long)

    private val deadlines = mutableMapOf<Key, Long>()

    fun refresh(rules: List<Automation>, now: Long) {
        val active = buildSet {
            for (rule in rules) {
                if (!rule.enabled || rule.status != AutomationStatus.ARMED) continue
                for (trigger in rule.allTriggers + listOfNotNull(rule.endTrigger)) {
                    if (trigger is Trigger.Interval) add(Key(rule.id, trigger.intervalMs))
                }
            }
        }
        deadlines.keys.retainAll(active)
        for (key in active) deadlines.putIfAbsent(key, now + key.period)
    }

    fun nextDelay(now: Long): Long? = deadlines.values.minOrNull()?.let { (it - now).coerceAtLeast(0) }

    fun due(now: Long): Map<AutomationId, Set<Long>> =
        deadlines.filterValues { it <= now }.keys.groupBy { it.id }
            .mapValues { (_, keys) -> keys.mapTo(mutableSetOf()) { it.period } }

    /** Advance from the original phase, skipping ticks missed during sleep or execution. */
    fun completed(batch: Map<AutomationId, Set<Long>>, now: Long) {
        for ((key, deadline) in deadlines) {
            if (key.period in batch[key.id].orEmpty()) {
                deadlines[key] = now + key.period - (now - deadline) % key.period
            }
        }
    }
}
