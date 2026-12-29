package com.tdvorak.nothingmodes.agent

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.tdvorak.nothingmodes.BuildConfig
import com.tdvorak.nothingmodes.automation.lifecycle.AutomationService
import com.tdvorak.nothingmodes.automation.notification.ModeNotificationHelper
import com.tdvorak.nothingmodes.capabilities.CapabilityDetector
import com.tdvorak.nothingmodes.capabilities.CapabilityResolver
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.CapabilityRequirements
import com.tdvorak.nothingmodes.engine.model.EngineJson
import com.tdvorak.nothingmodes.engine.runtime.AutomationStore
import com.tdvorak.nothingmodes.engine.runtime.Engine
import com.tdvorak.nothingmodes.engine.runtime.ModeActivationProvider
import com.tdvorak.nothingmodes.engine.runtime.QuickControlBlock
import com.tdvorak.nothingmodes.engine.runtime.QuickControlPolicy
import com.tdvorak.nothingmodes.engine.runtime.StateProvider
import com.tdvorak.nothingmodes.engine.runtime.StateSnapshotStore
import com.tdvorak.nothingmodes.engine.runtime.TriggerEnvelope
import com.tdvorak.nothingmodes.engine.runtime.TriggerEvent
import com.tdvorak.nothingmodes.engine.runtime.UsbDeskPause
import com.tdvorak.nothingmodes.shizuku.ShizukuGateway
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import java.io.File
import javax.inject.Inject


@Serializable
data class QuickControlDeviceState(
    val usbPower: Boolean,
    val connectionPaused: Boolean,
    val chargingSource: String,
)

@Serializable
data class QuickControlCapabilityStatus(
    val required: List<String> = emptyList(),
    val missing: Map<String, String> = emptyMap(),
)

@Serializable
data class QuickControlMode(
    val id: String,
    val name: String,
    val type: String,
    val enabled: Boolean,
    val status: String,
    val active: Boolean,
    val snapshotsPending: Boolean,
    val usbPower: Boolean,
    val connectionPaused: Boolean,
    val requiredCapabilities: List<String> = emptyList(),
    val missingCapabilities: Map<String, String> = emptyMap(),
    val capabilityReady: Boolean = false,
    val allowedActions: List<String> = emptyList(),
)

@Serializable
data class QuickControlResponse(
    val ok: Boolean,
    val code: String,
    val message: String,
    val requestId: String = "",
    val state: QuickControlDeviceState? = null,
    val mode: QuickControlMode? = null,
    val modes: List<QuickControlMode>? = null,
)

/**
 * Narrow, debug-only quick-control surface for approved USB desk modes.
 *
 * Security boundary:
 *  - Debug build only (not compiled into release APKs).
 *  - Explicit broadcast component, protected by `android.permission.DUMP`,
 *    which is held by adb shell/system, not by ordinary apps.
 *  - No authentication token travels in the Intent. Authorization comes from
 *    the host already being trusted for USB debugging plus the DUMP permission.
 *  - Only modes matching [QuickControlPolicy.isApproved] may be started or
 *    restored; there is no arbitrary mode-id, shell, settings, or file command.
 *  - Responses contain only app mode metadata and device state, never secrets.
 */
@AndroidEntryPoint
class QuickControlReceiver : BroadcastReceiver() {
    @Inject lateinit var store: AutomationStore

    @Inject lateinit var engine: Engine

    @Inject lateinit var stateProvider: StateProvider

    @Inject lateinit var modeActivationProvider: ModeActivationProvider

    @Inject lateinit var snapshotStore: StateSnapshotStore

    @Inject
    @ApplicationContext
    lateinit var appContext: Context

    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        if (!BuildConfig.DEBUG) return
        val requestId = intent.getStringExtra(EXTRA_REQUEST_ID).orEmpty().take(80)
        val pending = goAsync()
        val scope = kotlinx.coroutines.CoroutineScope(Dispatchers.IO + kotlinx.coroutines.SupervisorJob())
        scope.launch {
            try {
                val response =
                    try {
                        handle(context, intent.getStringExtra(EXTRA_COMMAND).orEmpty(), intent.getStringExtra(EXTRA_MODE_ID).orEmpty())
                            .copy(requestId = requestId)
                    } catch (e: Exception) {
                        QuickControlResponse(
                            ok = false,
                            code = "INTERNAL_ERROR",
                            message = e.message ?: e::class.simpleName ?: "internal error",
                            requestId = requestId,
                        )
                    }
                writeResponse(context, response)
                Log.i(TAG, "quick control ${response.code}")
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun handle(
        context: Context,
        command: String,
        modeId: String,
    ): QuickControlResponse =
        when (command) {
            "discover" -> discover(context)
            "state" -> state(context)
            "start" -> start(context, modeId)
            "end" -> restore(context, modeId, request = "end")
            "restore_display" -> restore(context, modeId, request = "restore_display")
            else -> error("UNKNOWN_COMMAND", "Use discover, state, start, end or restore_display.")
        }

    private suspend fun discover(context: Context): QuickControlResponse {
        val modes = approvedModes().map { describeMode(context, it) }
        return QuickControlResponse(
            ok = true,
            code = "DISCOVERED",
            message = "approved quick controls",
            modes = modes,
            state = readDeviceState(),
        )
    }

    private suspend fun state(context: Context): QuickControlResponse {
        val modes = approvedModes().map { describeMode(context, it) }
        return QuickControlResponse(
            ok = true,
            code = "STATE",
            message = "current quick-control state",
            modes = modes,
            state = readDeviceState(),
        )
    }

    private suspend fun start(
        context: Context,
        modeId: String,
    ): QuickControlResponse {
        val automation = approvedMode(modeId) ?: return error("MODE_NOT_APPROVED", "Only approved USB desk modes can be controlled.")
        val capabilities = capabilityStatus(context, automation)
        val device = readDeviceState()
        val active = automation.id.value in modeActivationProvider.activeModeIds()
        val pendingSnapshots = snapshotStore.forAutomation(automation.id).isNotEmpty()
        val described = describeMode(context, automation, device, capabilities)
        val policyState =
            QuickControlPolicy.state(
                automation = automation,
                active = active,
                snapshotsPending = pendingSnapshots,
                usbPower = device.usbPower,
                connectionPaused = device.connectionPaused,
                capabilityReady = capabilities.missing.isEmpty(),
            )
        when (QuickControlPolicy.startBlocker(policyState)) {
            null -> Unit
            QuickControlBlock.ALREADY_ACTIVE ->
                return QuickControlResponse(ok = true, code = "ALREADY_ACTIVE", message = "Mode is already active.", mode = described, state = device)
            QuickControlBlock.MODE_NOT_APPROVED ->
                return error("MODE_NOT_APPROVED", "Only approved USB desk modes can be controlled.", automation, device, capabilities, described)
            QuickControlBlock.MODE_DISABLED ->
                return error("MODE_DISABLED", "Mode is not enabled and armed.", automation, device, capabilities, described)
            QuickControlBlock.RESTORE_REQUIRED ->
                return error("RESTORE_REQUIRED", "A previous run left display snapshots pending. Restore first.", automation, device, capabilities, described)
            QuickControlBlock.USB_POWER_REQUIRED ->
                return error("USB_POWER_REQUIRED", "USB power is not connected.", automation, device, capabilities, described)
            QuickControlBlock.CONNECTION_PAUSED ->
                return error("CONNECTION_PAUSED", "This connection was manually paused. Reconnect USB power to rearm.", automation, device, capabilities, described)
            QuickControlBlock.CAPABILITY_MISSING ->
                return error(
                    "CAPABILITY_MISSING",
                    "Required capability unavailable: ${capabilities.missing.keys.joinToString()}",
                    automation,
                    device,
                    capabilities,
                    described,
                )
        }

        // Run the same engine path as a user tap. Starting AutomationService
        // from a background broadcast is blocked by Android 12+ FGS rules;
        // the shared mutex keeps lifecycle snapshots and activation rows safe.
        val event = TriggerEvent.ManualFired(eventId = "quick:${automation.id.value}:${System.nanoTime()}", automationId = automation.id)
        val outcomes =
            AutomationService.engineMutex.withLock {
                engine.onTrigger(TriggerEnvelope(event.eventId, event, System.currentTimeMillis()))
            }
        AutomationService.reportOutcomes(context, event, outcomes)
        val outcome = outcomes.firstOrNull { it.automation.id == automation.id }
        val after = readDeviceState()
        val describedAfter = describeMode(context, automation, after, capabilities)
        val activeNow = automation.id.value in modeActivationProvider.activeModeIds()
        val succeeded =
            outcome != null && activeNow && outcome.results.all {
                it == com.tdvorak.nothingmodes.engine.runtime.ActionResult.Success ||
                    it == com.tdvorak.nothingmodes.engine.runtime.ActionResult.Skipped
            }
        return if (succeeded) {
            QuickControlResponse(
                ok = true,
                code = "STARTED",
                message = "Mode started.",
                mode = describedAfter,
                state = after,
            )
        } else {
            // A failed apply restores its snapshots and sets the connection pause.
            error(
                if (after.connectionPaused) "START_FAILED_PAUSED" else "START_NOT_CONFIRMED",
                if (after.connectionPaused) {
                    "Mode did not stay active; applied changes were rolled back and this connection is paused."
                } else {
                    "Mode did not start; USB power or the connection override may have changed."
                },
                automation,
                after,
                capabilities,
                describedAfter,
            )
        }
    }

    private suspend fun restore(
        context: Context,
        modeId: String,
        request: String,
    ): QuickControlResponse {
        val automation = approvedMode(modeId) ?: return error("MODE_NOT_APPROVED", "Only approved USB desk modes can be controlled.")
        val capabilities = capabilityStatus(context, automation)
        val device = readDeviceState()
        val active = automation.id.value in modeActivationProvider.activeModeIds()
        val pendingSnapshots = snapshotStore.forAutomation(automation.id).isNotEmpty()
        if (!active && !pendingSnapshots) {
            return QuickControlResponse(
                ok = true,
                code = "ALREADY_RESTORED",
                message = "Display is already restored.",
                mode = describeMode(context, automation, device, capabilities),
                state = device,
            )
        }
        val restored =
            AutomationService.engineMutex.withLock {
                engine.endAutomationManually(automation)
            }
        ModeNotificationHelper(context).apply {
            cancelControls(automation.id)
            cancelPaused(automation.id)
            if (restored) cancelRestoreNeeded(automation.id)
        }
        val after = readDeviceState()
        val describedAfter = describeMode(context, automation, after, capabilities)
        val stillActive = automation.id.value in modeActivationProvider.activeModeIds()
        val snapshotsLeft = snapshotStore.forAutomation(automation.id).isNotEmpty()
        return when {
            restored && !stillActive && !snapshotsLeft ->
                QuickControlResponse(
                    ok = true,
                    code = if (request == "end") "ENDED" else "RESTORED",
                    message = "Mode ended and display restored.",
                    mode = describedAfter,
                    state = after,
                )
            stillActive -> error("RESTORE_TIMEOUT", "Mode is still active after the restore request.", automation, after, capabilities, describedAfter)
            snapshotsLeft -> error("RESTORE_FAILED", "Snapshot remains pending; retry restore or use the restore notification.", automation, after, capabilities, describedAfter)
            else -> error("RESTORE_NOT_CONFIRMED", "Restore result was not confirmed.", automation, after, capabilities, describedAfter)
        }
    }

    private suspend fun approvedModes(): List<Automation> =
        store.all().filter { QuickControlPolicy.isApproved(it) }.sortedBy { it.id.value }

    private suspend fun approvedMode(id: String): Automation? =
        if (id.isBlank()) null else store.get(AutomationId(id))?.takeIf { QuickControlPolicy.isApproved(it) }

    private suspend fun describeMode(
        context: Context,
        automation: Automation,
        knownDevice: QuickControlDeviceState? = null,
        knownCapabilities: QuickControlCapabilityStatus? = null,
    ): QuickControlMode {
        val device = knownDevice ?: readDeviceState()
        val capabilities = knownCapabilities ?: capabilityStatus(context, automation)
        val active = automation.id.value in modeActivationProvider.activeModeIds()
        val pending = snapshotStore.forAutomation(automation.id).isNotEmpty()
        val allowed =
            QuickControlPolicy.allowedActions(
                QuickControlPolicy.state(
                    automation = automation,
                    active = active,
                    snapshotsPending = pending,
                    usbPower = device.usbPower,
                    connectionPaused = device.connectionPaused,
                    capabilityReady = capabilities.missing.isEmpty(),
                ),
            ).map { it.wire }
        return QuickControlMode(
            id = automation.id.value,
            name = automation.name,
            type = automation.type.name,
            enabled = automation.enabled,
            status = automation.status.name,
            active = active,
            snapshotsPending = pending,
            usbPower = device.usbPower,
            connectionPaused = device.connectionPaused,
            requiredCapabilities = capabilities.required,
            missingCapabilities = capabilities.missing,
            capabilityReady = capabilities.missing.isEmpty(),
            allowedActions = allowed,
        )
    }

    private suspend fun capabilityStatus(
        context: Context,
        automation: Automation,
    ): QuickControlCapabilityStatus {
        val required = CapabilityRequirements.derive(automation.trigger, automation.actions, automation.conditions)
        val caps = ShizukuGateway(context).use { CapabilityDetector(context, it).detect() }
        val resolution = CapabilityResolver(caps).resolve(automation.id.value, required)
        return QuickControlCapabilityStatus(
            required = required.toList().sorted(),
            missing = resolution.missing.associateWith { resolution.missingReasons[it] ?: "unavailable" },
        )
    }

    private suspend fun readDeviceState(): QuickControlDeviceState {
        val charging =
            runCatching { stateProvider.read().values["charging_source"] }.getOrNull()
        return QuickControlDeviceState(
            usbPower = charging == "usb",
            connectionPaused = currentConnectionPaused(),
            chargingSource = charging ?: "unknown",
        )
    }

    private fun currentConnectionPaused(): Boolean =
        appContext
            .getSharedPreferences(UsbDeskPause.PREFS, Context.MODE_PRIVATE)
            .getBoolean(UsbDeskPause.KEY_PAUSED, false)

    private fun error(
        code: String,
        message: String,
        automation: Automation? = null,
        state: QuickControlDeviceState? = null,
        capabilities: QuickControlCapabilityStatus? = null,
        knownMode: QuickControlMode? = null,
    ): QuickControlResponse =
        QuickControlResponse(
            ok = false,
            code = code,
            message = message,
            mode =
                knownMode ?: automation?.let {
                    QuickControlMode(
                        id = it.id.value,
                        name = it.name,
                        type = it.type.name,
                        enabled = it.enabled,
                        status = it.status.name,
                        active = false,
                        snapshotsPending = false,
                        usbPower = state?.usbPower ?: false,
                        connectionPaused = state?.connectionPaused ?: false,
                        requiredCapabilities = capabilities?.required.orEmpty(),
                        missingCapabilities = capabilities?.missing.orEmpty(),
                        capabilityReady = capabilities?.missing?.isEmpty() ?: false,
                        allowedActions = emptyList(),
                    )
                },
            state = state,
        )

    private fun writeResponse(
        context: Context,
        response: QuickControlResponse,
    ) {
        runCatching {
            val target = File(context.cacheDir, RESPONSE_FILE)
            val temp = File(context.cacheDir, "$RESPONSE_FILE.tmp")
            temp.writeText(EngineJson.json.encodeToString(response))
            if (!temp.renameTo(target)) {
                target.writeText(EngineJson.json.encodeToString(response))
                temp.delete()
            }
        }.onFailure { Log.w(TAG, "failed to write response", it) }
    }

    private companion object {
        const val TAG = "NmQuickControl"
        const val ACTION = "com.tdvorak.nothingmodes.QUICK_CONTROL"
        const val EXTRA_COMMAND = "command"
        const val EXTRA_MODE_ID = "mode_id"
        const val EXTRA_REQUEST_ID = "request_id"
        const val RESPONSE_FILE = "quick-control-response.json"
    }
}
