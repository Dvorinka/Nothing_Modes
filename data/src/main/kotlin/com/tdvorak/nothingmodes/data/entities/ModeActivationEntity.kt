package com.tdvorak.nothingmodes.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Mode activation/deactivation lifecycle tracking. */
@Entity(tableName = "mode_activations")
data class ModeActivationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val modeId: String,
    val activatedAtMillis: Long,
    val deactivatedAtMillis: Long? = null,
    val status: String, // ACTIVE, DEACTIVATED, EXPIRED
    /** Serialized fire-time action plan; blank only for rows from before schema v4. */
    val effectiveActionsJson: String = "",
)
