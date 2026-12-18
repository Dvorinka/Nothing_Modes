package com.tdvorak.nothingmodes.data

import androidx.room.withTransaction
import com.tdvorak.nothingmodes.data.dao.ModeActivationDao
import com.tdvorak.nothingmodes.data.entities.ModeActivationEntity
import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.EngineJson
import com.tdvorak.nothingmodes.engine.runtime.ModeActivationSink
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.encodeToString

class RoomModeActivationSink(
    private val dao: ModeActivationDao,
    private val db: androidx.room.RoomDatabase,
) : ModeActivationSink {
    override suspend fun activate(
        automationId: AutomationId,
        atMillis: Long,
    ) = activateWithActions(automationId, atMillis, emptyList())

    override suspend fun activateWithActions(
        automationId: AutomationId,
        atMillis: Long,
        effectiveActions: List<Action>,
    ) {
        guardedAppend(
            prune = {
                dao.pruneBefore(System.currentTimeMillis() - LOG_RETENTION_MILLIS)
            },
        ) {
            db.withTransaction {
                dao.deactivate(automationId.value, atMillis)
                dao.insert(
                    ModeActivationEntity(
                        modeId = automationId.value,
                        activatedAtMillis = atMillis,
                        status = "ACTIVE",
                        effectiveActionsJson =
                            EngineJson.json.encodeToString(
                                ListSerializer(Action.serializer()),
                                effectiveActions,
                            ),
                    ),
                )
            }
        }
    }

    override suspend fun deactivate(
        automationId: AutomationId,
        atMillis: Long,
    ) {
        dao.deactivate(automationId.value, atMillis)
    }
}
