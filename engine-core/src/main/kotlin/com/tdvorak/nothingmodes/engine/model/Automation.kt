@file:OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)

package com.tdvorak.nothingmodes.engine.model

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.Serializable

@JvmInline @Serializable
value class AutomationId(
    val value: String,
)

enum class CreatedBy { LLM, USER, IMPORT }

enum class AutomationStatus { PENDING_APPROVAL, ARMED, DISABLED, NEEDS_REVIEW }

enum class AutomationType { MODE, ROUTINE }

const val AUTOMATION_SCHEMA_VERSION_V1 = 1

object AutomationSchema {
    val supportedVersions: Set<Int> = setOf(AUTOMATION_SCHEMA_VERSION_V1)

    fun isSupportedVersion(version: Int): Boolean = version in supportedVersions
}

@Serializable
data class Automation(
    val id: AutomationId,
    val name: String,
    val type: AutomationType,
    val createdBy: CreatedBy,
    val status: AutomationStatus,
    val trigger: Trigger,
    val actions: List<Action>,
    /** Actions executed when a state-lifecycle mode ends — after snapshot
     *  restore, so an explicit end value wins over "revert to previous". */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val endActions: List<Action> = emptyList(),
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val conditions: Condition? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val notifyRules: List<NotifyRule> = emptyList(),
    val enabled: Boolean = true,
    /** Allow this automation to appear in quick-action surfaces (widget, Quick Settings tile). */
    val quickAction: Boolean = true,
    /** Higher priority wins in conflict. Same priority: last-activated wins. */
    val priority: Int = 0,
    val cooldownMs: Long = 0,
    val schemaVersion: Int = AUTOMATION_SCHEMA_VERSION_V1,
    val approvalFingerprint: String? = null,
    /** Display icon name from the Material icon set. */
    val icon: String = "",
    /** Background color as a hex string. */
    val iconBackground: String = "",
    /** Icon tint color as a hex string. */
    val iconTint: String = "",
    /** User-picked image URI displayed as the mode picture instead of the icon. */
    val pictureUri: String = "",
    /** User-paused until this epoch-millis ("pause today" from the controls
     *  notification). Automatic fires are skipped while it lies in the
     *  future; explicit manual runs and window ends are not. */
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val pausedUntilMillis: Long? = null,
)

/**
 * Whether this automation has a lifecycle (activate, stay active, end and
 * revert). True for any trigger with a natural end, whichever tab the user
 * put it in, and for a MODE with a one-shot trigger, which stays on until
 * the user ends it (#77).
 */
val Automation.isLifecycle: Boolean
    get() = type == AutomationType.MODE || trigger.hasStateLifecycle

@Serializable
data class AutomationDraft(
    val name: String,
    val type: AutomationType,
    val trigger: Trigger,
    val actions: List<Action>,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val conditions: Condition? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val notifyRules: List<NotifyRule> = emptyList(),
    val rationale: String = "",
    val cooldownMs: Long = 0,
)
