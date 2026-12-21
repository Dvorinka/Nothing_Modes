package com.tdvorak.nothingmodes.engine.runtime

import com.tdvorak.nothingmodes.engine.model.Action

/** Result of a single action execution. */
sealed interface ActionResult {
    data object Success : ActionResult

    data class Failure(
        val reason: String,
    ) : ActionResult

    data object Unsupported : ActionResult

    data object PermissionRequired : ActionResult

    data object ShizukuRequired : ActionResult

    /** The system can't toggle silently — a panel/settings page was opened for the user. */
    data object NeedsUserAction : ActionResult

    /**
     * The action needs to show UI but the keyguard is locked, so it was queued
     * and will be re-executed the moment the user unlocks the device.
     */
    data object DeferredUntilUnlock : ActionResult

    /** The action's own only-if gate was false or unavailable at apply time. */
    data object Skipped : ActionResult
}

fun ActionResult.isFailure(): Boolean =
    this is ActionResult.Failure ||
        this === ActionResult.PermissionRequired ||
        this === ActionResult.ShizukuRequired ||
        this === ActionResult.Unsupported

/**
 * Human-readable reason an action didn't complete — used for audit entries,
 * notifications, and detail screens. Null for successful results.
 */
fun ActionResult.failureLabel(action: Action): String? {
    val name = com.tdvorak.nothingmodes.engine.model.actionDescription(action)
    return when (this) {
        is ActionResult.Failure -> "$name: ${reason.ifBlank { "failed" }}"
        ActionResult.PermissionRequired -> "$name: missing permission"
        ActionResult.ShizukuRequired -> "$name: needs Shizuku"
        ActionResult.Unsupported -> "$name: not supported on this device"
        else -> null
    }
}

/**
 * Context passed to action executors at fire time.
 *
 * Notification payload fields carry the firing notification (or SMS) so
 * text actions can bind it via `%title`/`%text`/`%sender`/`%package`
 * placeholders (#77). Null for every non-notification fire.
 */
data class FireContext(
    val eventId: String,
    val executionId: String,
    val automationId: com.tdvorak.nothingmodes.engine.model.AutomationId,
    val actionIndex: Int,
    val priority: Int,
    /** Nested Run-automation depth; user-initiated runs start at zero. */
    val chainDepth: Int = 0,
    val notificationTitle: String? = null,
    val notificationText: String? = null,
    val notificationSender: String? = null,
    val notificationPackage: String? = null,
)

/** Substitutes notification placeholders in [template]; missing values become empty. */
fun FireContext.substitutePayload(template: String): String =
    template
        .replace("%title", notificationTitle.orEmpty())
        .replace("%text", notificationText.orEmpty())
        .replace("%sender", notificationSender.orEmpty())
        .replace("%package", notificationPackage.orEmpty())

/** Executes a single action. Implemented by the Android runtime. */
fun interface ActionExecutor {
    suspend fun execute(
        action: Action,
        context: FireContext,
    ): ActionResult
}

/** No-op executor for testing. */
object NoopActionExecutor : ActionExecutor {
    override suspend fun execute(
        action: Action,
        context: FireContext,
    ): ActionResult = ActionResult.Success
}
