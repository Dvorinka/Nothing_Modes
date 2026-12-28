package com.tdvorak.nothingmodes.data

import com.tdvorak.nothingmodes.data.dao.AuditDao
import com.tdvorak.nothingmodes.data.entities.AuditEntity
import com.tdvorak.nothingmodes.engine.runtime.AuditEvent
import com.tdvorak.nothingmodes.engine.runtime.AuditSink

class RoomAuditSink(
    private val dao: AuditDao,
) : AuditSink {
    // A 500 ms rule would otherwise append over five million rows per month.
    // Keep distinct failures and transitions visible, sampling identical outcomes.
    private val intervalSamples = object : LinkedHashMap<String, AuditEvent>() {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, AuditEvent>): Boolean = size > 256
    }

    override suspend fun record(event: AuditEvent) {
        if (event.eventId.startsWith("interval:")) {
            val key = "${event.automationId.value}:${event.kind}"
            synchronized(intervalSamples) {
                val previous = intervalSamples[key]
                if (previous != null && previous.detail == event.detail && event.atMillis - previous.atMillis in 0L..<60_000L) return
                intervalSamples[key] = event
            }
        }
        guardedAppend(
            prune = {
                dao.pruneBefore(System.currentTimeMillis() - LOG_RETENTION_MILLIS)
            },
        ) {
            dao.insert(
                AuditEntity(
                    automationId = event.automationId.value,
                    kind = event.kind.name,
                    atMillis = event.atMillis,
                    detail = event.detail,
                    eventId = event.eventId,
                    executionId = event.executionId,
                    latencyMillis = event.latencyMillis,
                ),
            )
        }
    }
}
