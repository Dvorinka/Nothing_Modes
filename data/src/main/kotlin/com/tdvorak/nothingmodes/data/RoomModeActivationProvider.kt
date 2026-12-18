package com.tdvorak.nothingmodes.data

import com.tdvorak.nothingmodes.data.dao.ModeActivationDao
import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.EngineJson
import com.tdvorak.nothingmodes.engine.runtime.ModeActivationProvider
import kotlinx.serialization.builtins.ListSerializer

class RoomModeActivationProvider(
    private val dao: ModeActivationDao,
) : ModeActivationProvider {
    override suspend fun activeModeIds(): List<String> = dao.activeModeIds()

    override suspend fun activeEffectiveActions(): Map<String, List<Action>> =
        dao.activeRows()
            .filter { it.effectiveActionsJson.isNotBlank() }
            .distinctBy { it.modeId }
            .mapNotNull { row ->
                runCatching {
                    row.modeId to
                        EngineJson.json.decodeFromString(
                            ListSerializer(Action.serializer()),
                            row.effectiveActionsJson,
                        )
                }.getOrNull()
            }.toMap()
}
