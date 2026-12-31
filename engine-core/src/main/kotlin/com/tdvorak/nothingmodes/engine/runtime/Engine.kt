package com.tdvorak.nothingmodes.engine.runtime

import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.ActionErrorPolicy
import com.tdvorak.nothingmodes.engine.model.AodMode
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.AutomationStatus
import com.tdvorak.nothingmodes.engine.model.ChargerSource
import com.tdvorak.nothingmodes.engine.model.allTriggers
import com.tdvorak.nothingmodes.engine.model.GateDirection
import com.tdvorak.nothingmodes.engine.model.GeofenceEndMode
import com.tdvorak.nothingmodes.engine.model.Transition
import com.tdvorak.nothingmodes.engine.model.Trigger
import com.tdvorak.nothingmodes.engine.model.WallpaperEndMode
import com.tdvorak.nothingmodes.engine.model.actionDescription
import com.tdvorak.nothingmodes.engine.model.affectedSettings
import com.tdvorak.nothingmodes.engine.model.conditionGate
import com.tdvorak.nothingmodes.engine.model.effectiveEndMode
import com.tdvorak.nothingmodes.engine.model.hasConditionGates
import com.tdvorak.nothingmodes.engine.model.isGlyphAction
import com.tdvorak.nothingmodes.engine.model.isLifecycle
import com.tdvorak.nothingmodes.engine.model.isOneShot
import com.tdvorak.nothingmodes.engine.model.isUsbDeskMode
import com.tdvorak.nothingmodes.engine.model.supportsRestore
import kotlinx.coroutines.CancellationException
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/** Core engine: matches triggers, evaluates conditions, executes actions. */
class Engine(
    private val store: AutomationStore,
    private val executor: ActionExecutor,
    private val evaluator: ConditionEvaluator = ConditionEvaluator(),
    private val matcher: TriggerMatcher = TriggerMatcher(),
    private val firePolicy: FirePolicy = FirePolicy(),
    private val audit: AuditSink = NoopAuditSink,
    private val journal: ExecutionJournal = NoopExecutionJournal,
    private val stateProvider: StateProvider = NoopStateProvider,
    private val snapshotStore: StateSnapshotStore = NoopStateSnapshotStore,
    private val settingReader: SettingReader = NoopSettingReader,
    private val modeActivationSink: ModeActivationSink = NoopModeActivationSink,
    private val modeActivationProvider: ModeActivationProvider = NoopModeActivationProvider,
    private val executionIds: ExecutionIdFactory = StableExecutionIdFactory,
    private val geofenceGate: GeofenceGate = NoopGeofenceGate,
    private val restoreIssues: RestoreIssueSink = NoopRestoreIssueSink,
    private val now: () -> Long = System::currentTimeMillis,
    private val usbDeskPause: UsbDeskPause = object : UsbDeskPause {
        override var paused = false
    },
) {
    suspend fun onTrigger(envelope: TriggerEnvelope): List<FireOutcome> {
        val event = envelope.event
        // Window-start position check for a geofence mode with a time
        // condition: GMS only reports boundary crossings, so a device that
        // was already inside when the window opened never got an ENTER edge.
        // A live fix confirming "inside" runs through the normal ENTER path.
        if (event is TriggerEvent.GeofenceWindowCheck) {
            val automation = store.get(event.automationId) ?: return emptyList()
            val trigger =
                event.triggerIndex
                    ?.let { automation.allTriggers.getOrNull(it) as? Trigger.Geofence }
                    ?.takeIf { it.transition == Transition.ENTER }
                    ?: automation.allTriggers.filterIsInstance<Trigger.Geofence>()
                        .firstOrNull { it.transition == Transition.ENTER }
                    ?: return emptyList()
            if (isLifecycleActive(automation)) {
                return emptyList()
            }
            // Position unknown (null) stays silent — no fix, no fire.
            if (geofenceGate.isInside(trigger.lat, trigger.lng, trigger.radiusM) != true) {
                return emptyList()
            }
            return onTrigger(
                envelope.copy(
                    id = "${envelope.id}:inside",
                    event =
                        TriggerEvent.GeofenceTriggered(
                            eventId = event.eventId,
                            lat = trigger.lat,
                            lng = trigger.lng,
                            transition = Transition.ENTER,
                            geofenceId = automation.id.value,
                            triggerIndex = automation.allTriggers.indexOf(trigger),
                        ),
                ),
            )
        }
        val charger = event as? TriggerEvent.ChargerConnectedChanged
        // The override belongs to one USB-power connection. Disconnect or
        // moving to another power source rearms it on the next USB connection.
        if (charger != null &&
            (!charger.connected || charger.source != ChargerSource.USB) &&
            usbDeskPause.paused
        ) {
            usbDeskPause.paused = false
        }
        val candidates =
            when (event) {
                is TriggerEvent.Registered -> listOfNotNull(store.get(event.automationId))
                is TriggerEvent.IntervalElapsed -> event.due.keys.mapNotNull { store.get(it) }
                is TriggerEvent.TimeFired -> listOfNotNull(store.get(event.automationId))
                is TriggerEvent.ModeWindowStart -> listOfNotNull(store.get(event.automationId))
                is TriggerEvent.ModeWindowEnd -> listOfNotNull(store.get(event.automationId))
                // Geofence events carry the registering automation's ID, so only that
                // automation is a candidate instead of every armed geofence automation.
                is TriggerEvent.GeofenceTriggered ->
                    event.geofenceId
                        ?.substringBefore('#')
                        ?.let { listOfNotNull(store.get(AutomationId(it))) }
                        ?: store.armed()
                // A snooze re-check targets the automation that deferred its end.
                is TriggerEvent.GeofenceRecheck -> listOfNotNull(store.get(event.automationId))
                is TriggerEvent.ChargerConnectedChanged ->
                    if (event.initialObservation || !event.connected || event.source != ChargerSource.USB) {
                        store.all().filter { it.isUsbDeskMode || !event.initialObservation }
                    } else {
                        store.armed()
                    }
                else -> store.armed()
            }.filter {
                (it.status == AutomationStatus.ARMED && it.enabled) ||
                    (charger != null && it.isUsbDeskMode)
            }
                .sortedWith(compareByDescending<Automation> { it.priority }.thenBy { it.id.value })

        val batchNow = now()
        val outcomes = mutableListOf<FireOutcome>()
        val claimedSettings = mutableSetOf<String>()
        var cachedDeviceState: DeviceState? = null

        suspend fun deviceState(): DeviceState {
            cachedDeviceState?.let { return it }
            val state = runCatching { stateProvider.read() }.getOrDefault(DeviceState(now = batchNow))
            cachedDeviceState = state
            return state
        }

        for (automation in candidates) {
            // State is consistent within one automation's apply plan, but not
            // across candidates: an earlier automation may have changed the
            // device state a later automation's conditions must observe.
            cachedDeviceState = null
            val executionId = executionIds.create(automation.id, envelope.id)
            val actionResults = mutableListOf<ActionResult>()
            val startedAtNano = System.nanoTime()

            try {
                if (event is TriggerEvent.ManualFired && event.automationId != automation.id) continue

                // An explicit Run targets one automation and skips the trigger
                // match, day filter, and cooldown — the user asked for it now.
                // ONLY IF conditions still gate it.
                val forcedRun = event is TriggerEvent.ManualFired

                // A trigger with a natural end (window, charger, app open, ...)
                // always ends and reverts — a Samsung-style routine has a
                // "when routine ends" too (#77). The MODE type adds the
                // manual-profile case: a one-shot trigger that stays on until
                // the user ends it. The type otherwise only picks the tab.
                val triggers = automation.allTriggers
                val isWindowed = triggers.any { it is Trigger.TimeWindow }
                val modeLike = automation.isLifecycle
                val usbDeskMode = automation.isUsbDeskMode

                if (usbDeskMode && charger != null) {
                    val hasUsbPower = charger.connected && charger.source == ChargerSource.USB
                    val ready = automation.status == AutomationStatus.ARMED && automation.enabled
                    if (!hasUsbPower) {
                        if (isLifecycleActive(automation)) {
                            outcomes += endLifecycleMode(automation, envelope.id, executionId, batchNow)
                        }
                        continue
                    }
                    if (charger.initialObservation) {
                        // A monitor restart while still attached cannot prove the
                        // overlay or settings survived process death. Restore the
                        // display and hold the override until re-plug.
                        if (isLifecycleActive(automation)) {
                            usbDeskPause.paused = true
                            outcomes += endLifecycleMode(automation, envelope.id, executionId, batchNow)
                            continue
                        }
                        if (!ready || usbDeskPause.paused) continue
                    } else if (!ready || usbDeskPause.paused) {
                        continue
                    }
                }
                if (usbDeskMode && (usbDeskPause.paused ||
                        (forcedRun && deviceState().values["charging_source"] != "usb"))
                ) continue
                val indexedTrigger =
                    when (val index = eventTriggerIndex(event)) {
                        null -> null
                        else -> triggers.getOrNull(index)
                    }
                val triggersToMatch = if (indexedTrigger != null) listOf(indexedTrigger) else triggers

                // A snooze alarm re-evaluates a deferred gated geofence end.
                // Only GATED triggers qualify — a mode re-armed as MANUAL must
                // not be ended by a stale recheck alarm still in flight.
                if (event is TriggerEvent.GeofenceRecheck) {
                    val trigger = triggers.filterIsInstance<Trigger.Geofence>().firstOrNull { it.endMode == GeofenceEndMode.GATED }
                    if (modeLike &&
                        trigger != null &&
                        isLifecycleActive(automation)
                    ) {
                        outcomes += gatedEndOrDefer(automation, envelope.id, executionId, batchNow, trigger)
                    }
                    continue
                }

                val startMatched = triggersToMatch.any { matcher.matches(it, event, automation.id) }
                if (!forcedRun && !startMatched) {
                    // Explicit "Until" trigger ends an active lifecycle mode.
                    val matchedEndTrigger =
                        modeLike &&
                            automation.endTrigger != null &&
                            matcher.matches(automation.endTrigger, event, automation.id) &&
                            isLifecycleActive(automation)
                    // Inverse edge of a state-lifecycle trigger: the state the
                    // mode is bound to ended — restore and deactivate without
                    // re-running actions, cooldown, or condition gates.
                    val inverseTrigger = triggersToMatch.firstOrNull { matcher.isInverseEdge(it, event) }
                    if (matchedEndTrigger || (modeLike && inverseTrigger != null && isLifecycleActive(automation))) {
                        outcomes += gatedEndOrDefer(automation, envelope.id, executionId, batchNow, inverseTrigger)
                    }
                    continue
                }

                // If an explicit endTrigger overlaps the start trigger while active,
                // honor the stop edge before duplicate-edge suppression.
                if (!forcedRun &&
                    modeLike &&
                    event !is TriggerEvent.ModeWindowEnd &&
                    automation.endTrigger != null &&
                    matcher.matches(automation.endTrigger, event, automation.id) &&
                    isLifecycleActive(automation)
                ) {
                    outcomes += gatedEndOrDefer(automation, envelope.id, executionId, batchNow)
                    continue
                }

                // An already-active lifecycle mode ignores duplicate state edges.
                // Recurring clock/solar alarms are different: each occurrence is
                // a deliberate re-application of the mode, not a duplicate edge.
                val recurringScheduledFire =
                    event is TriggerEvent.TimeFired &&
                        triggersToMatch.any {
                            (it as? Trigger.Time)?.let { time -> !time.isOneShot() } == true ||
                                it is Trigger.Solar
                        }
                if (modeLike && event !is TriggerEvent.ModeWindowEnd && isLifecycleActive(automation) && !recurringScheduledFire) {
                    audit.record(
                        AuditEvent(
                            automationId = automation.id,
                            kind = AuditKind.SUPPRESSED_DUPLICATE,
                            atMillis = batchNow,
                            detail = "already_active",
                            eventId = envelope.id,
                        ),
                    )
                    continue
                }

                // A user-paused automation stays dark until the pause expires.
                // Manual runs are explicit intent and window ends must never
                // be blocked — a swallowed end strands the mode active.
                if (!forcedRun && event !is TriggerEvent.ModeWindowEnd) {
                    val pausedUntil = automation.pausedUntilMillis ?: 0L
                    if (pausedUntil > batchNow) continue
                }

                // Check day-of-week filter for the matching time-based trigger(s)
                val matchedTriggers = triggersToMatch.filter { matcher.matches(it, event, automation.id) }
                if (!forcedRun && !shouldFireOnDay(matchedTriggers, event, batchNow)) continue

                // Window ends must always run — blocking them strands the mode
                // ACTIVE and never restores settings.
                if (event !is TriggerEvent.ModeWindowEnd && !forcedRun) {
                    when (val decision = firePolicy.evaluate(automation, event, batchNow)) {
                        FirePolicy.Decision.Allow -> Unit
                        is FirePolicy.Decision.Block -> {
                            audit.record(
                                AuditEvent(
                                    automationId = automation.id,
                                    kind = AuditKind.SUPPRESSED_COOLDOWN,
                                    atMillis = batchNow,
                                    detail = decision.code,
                                    eventId = envelope.id,
                                ),
                            )
                            continue
                        }
                    }
                }

                // Window ends bypass the condition gate too — an unmet ONLY IF
                // at end-time would otherwise strand the mode ACTIVE with its
                // settings still applied. A user-confirmed "run anyway" manual
                // fire bypasses it as well.
                val bypassed = event is TriggerEvent.ManualFired && event.bypassConditions
                if (automation.conditions != null && event !is TriggerEvent.ModeWindowEnd && !bypassed) {
                    val state = deviceState()
                    when (evaluator.result(automation.conditions, state)) {
                        ConditionEvaluator.Result.MET -> Unit
                        ConditionEvaluator.Result.NOT_MET,
                        ConditionEvaluator.Result.STATE_UNAVAILABLE,
                        -> {
                            audit.record(
                                AuditEvent(
                                    automationId = automation.id,
                                    kind = AuditKind.CONDITIONS_NOT_MET,
                                    atMillis = batchNow,
                                    detail = evaluator.explainFailure(automation.conditions, state),
                                    eventId = envelope.id,
                                ),
                            )
                            continue
                        }
                    }
                }

                // Per-action ONLY IF gates are part of the apply plan: false or
                // unavailable gates remove their branch before conflict detection,
                // snapshot capture, and execution. An explicit "run anyway" manual
                // fire bypasses them exactly like the automation-level gate.
                val gatedSkips = mutableListOf<Action>()
                val plannedActions =
                    if (event is TriggerEvent.ModeWindowEnd || automation.actions.none { it.hasConditionGates }) {
                        automation.actions.map { PlannedAction(it, it) }
                    } else {
                        planGatedActions(
                            automation.actions,
                            deviceState(),
                            gatedSkips,
                            bypassGates = bypassed,
                        )
                    }

                val effectiveActions = plannedActions.mapNotNull { it.effective }
                // A mode may delegate its steps to a routine through RunMode.
                // Resolve those references before conflict checks, snapshots,
                // and activation plans so the caller still snapshots, restores,
                // and reapplies the nested settings it actually changes.
                val resolvedActions =
                    if (event is TriggerEvent.ModeWindowEnd) {
                        effectiveActions
                    } else {
                        expandRunModes(effectiveActions, seen = setOf(automation.id.value))
                    }

                // Priority conflict resolution: a higher-priority candidate that
                // already fired and claimed a setting blocks lower-priority
                // candidates that would overwrite the same setting.
                val affected =
                    if (event is TriggerEvent.ModeWindowEnd) {
                        emptySet()
                    } else {
                        resolvedActions.flatMap { it.affectedSettings }.toSet()
                    }
                val overlap = affected intersect claimedSettings
                if (overlap.isNotEmpty()) {
                    audit.record(
                        AuditEvent(
                            automationId = automation.id,
                            kind = AuditKind.SUPPRESSED_CONFLICT,
                            atMillis = batchNow,
                            detail = overlap.joinToString(","),
                            eventId = envelope.id,
                        ),
                    )
                    continue
                }

                // Committed to firing — consume the cooldown only now, so a
                // condition- or conflict-blocked candidate doesn't eat it.
                // Manual runs and window ends don't consume it either.
                if (event !is TriggerEvent.ModeWindowEnd && !forcedRun) {
                    firePolicy.markFired(automation.id, batchNow)
                }

                // Mode-end: restore snapshots and stop — the action list must
                // NOT run again or it would instantly undo the restore.
                var restoredSettingCount = 0
                if (event is TriggerEvent.ModeWindowEnd && isWindowed) {
                    restoredSettingCount = endModeSideEffects(automation, batchNow).size
                }

                // Snapshot affected settings before executing any mode-like
                // automation — windowed modes on start, edge modes on their
                // activation edge.
                val captured =
                    if (modeLike && event !is TriggerEvent.ModeWindowEnd) {
                        snapshotSettings(automation, resolvedActions, batchNow)
                    } else {
                        emptySet()
                    }

                var stoppedEarly = false
                if (event !is TriggerEvent.ModeWindowEnd) {
                    for ((index, planned) in plannedActions.withIndex()) {
                        val action = planned.effective
                        if (usbDeskMode && action != null && !captured.containsAll(action.affectedSettings intersect USB_DESK_DISPLAY_KEYS)) {
                            actionResults += ActionResult.Failure("could not save the previous display setting")
                            stoppedEarly = true
                            break
                        }
                        if (usbDeskMode && action != null && "ultra_dim" in action.affectedSettings &&
                            (affected.any { it.startsWith("screen_brightness") } || settingReader.read("ultra_dim") != "0")
                        ) {
                            actionResults += ActionResult.Failure("use Ultra Dim on its own and turn off any existing Ultra Dim session first")
                            stoppedEarly = true
                            break
                        }
                        val context =
                            FireContext(
                                eventId = envelope.id,
                                executionId = executionId,
                                automationId = automation.id,
                                actionIndex = index,
                                priority = automation.priority,
                                chainDepth = (event as? TriggerEvent.ManualFired)?.chainDepth ?: 0,
                                notificationTitle =
                                    when (event) {
                                        is TriggerEvent.NotificationPosted -> event.title
                                        else -> null
                                    },
                                notificationText =
                                    when (event) {
                                        is TriggerEvent.NotificationPosted -> event.text
                                        is TriggerEvent.PhoneStateChanged -> event.smsText
                                        else -> null
                                    },
                                notificationSender =
                                    when (event) {
                                        is TriggerEvent.NotificationPosted -> event.sender
                                        is TriggerEvent.PhoneStateChanged -> event.number
                                        else -> null
                                    },
                                notificationPackage =
                                    when (event) {
                                        is TriggerEvent.NotificationPosted -> event.pkg
                                        else -> null
                                    },
                            )
                        val result =
                            if (action == null) {
                                ActionResult.Skipped
                            } else {
                                try {
                                    executor.execute(action, context)
                                } catch (_: CancellationException) {
                                    throw CancellationException()
                                } catch (_: Exception) {
                                    ActionResult.Failure("executor_exception")
                                }
                            }
                        actionResults += result
                        if ((usbDeskMode || (action as? Action.WithPolicy)?.onError == ActionErrorPolicy.STOP) && result.isFailure()) {
                            stoppedEarly = true
                            break
                        }
                    }

                    auditSkipped(automation.id, batchNow, gatedSkips, envelope.id, executionId)

                    // Surface concrete per-action failure reasons — the audit
                    // trail feeds the execution log and the detail screen.
                    val failures =
                        automation.actions
                            .zip(actionResults)
                            .mapNotNull { (a, r) -> r.failureLabel(a) }
                            .let { list -> if (stoppedEarly) list + "stopped on error" else list }
                    if (failures.isNotEmpty()) {
                        audit.record(
                            AuditEvent(
                                automationId = automation.id,
                                kind = AuditKind.ACTION_FAILED,
                                atMillis = batchNow,
                                detail =
                                    failures.take(3).joinToString("; ") +
                                        if (failures.size > 3) "; +${failures.size - 3} more" else "",
                                eventId = envelope.id,
                                executionId = executionId,
                            ),
                        )
                    }
                }

                val usbDeskApplyFailed = usbDeskMode && stoppedEarly
                if (usbDeskApplyFailed) {
                    usbDeskPause.paused = true
                    restoreSnapshots(automation, batchNow, emptySet())
                } else {
                    claimedSettings += affected
                }

                val completedAt = now()
                val latencyMillis = (System.nanoTime() - startedAtNano) / 1_000_000

                journal.finish(
                    ExecutionCompletion(
                        executionId = executionId,
                        automationId = automation.id,
                        atMillis = completedAt,
                        status =
                            if (actionResults.all {
                                    it is ActionResult.Success ||
                                        it is ActionResult.NeedsUserAction ||
                                        it is ActionResult.DeferredUntilUnlock ||
                                        it is ActionResult.Skipped
                                }
                            ) {
                                ExecutionStatus.COMPLETED
                            } else {
                                ExecutionStatus.FAILED
                            },
                        actionCount = actionResults.size,
                    ),
                )

                val isModeActivation = modeLike && !usbDeskApplyFailed && event !is TriggerEvent.ModeWindowEnd
                val isModeDeactivation = event is TriggerEvent.ModeWindowEnd && modeLike

                if (isModeActivation) {
                    modeActivationSink.activateWithActions(
                        automation.id,
                        batchNow,
                        resolvedActions,
                    )
                    refreshNotificationSuppression()
                } else if (isModeDeactivation) {
                    modeActivationSink.deactivate(automation.id, batchNow)
                    refreshNotificationSuppression()
                }

                audit.record(
                    AuditEvent(
                        automationId = automation.id,
                        kind =
                            if (isModeDeactivation) {
                                AuditKind.MODE_DEACTIVATED
                            } else if (isModeActivation) {
                                AuditKind.MODE_ACTIVATED
                            } else {
                                AuditKind.FIRED
                            },
                        atMillis = completedAt,
                        eventId = envelope.id,
                        executionId = executionId,
                        latencyMillis = latencyMillis,
                    ),
                )

                outcomes +=
                    FireOutcome(
                        automation,
                        automation.actions,
                        actionResults.toList(),
                        envelope.id,
                        executionId,
                        isDeactivation = isModeDeactivation,
                        restoredSettingCount = restoredSettingCount,
                        isNestedRun = event is TriggerEvent.ManualFired && event.chainDepth > 0,
                    )
            } catch (e: CancellationException) {
                journal.finish(
                    ExecutionCompletion(
                        executionId = executionId,
                        automationId = automation.id,
                        atMillis = batchNow,
                        status = ExecutionStatus.CANCELLED,
                        actionCount = actionResults.size,
                    ),
                )
                throw e
            } catch (e: Exception) {
                journal.finish(
                    ExecutionCompletion(
                        executionId = executionId,
                        automationId = automation.id,
                        atMillis = batchNow,
                        status = ExecutionStatus.FAILED,
                        actionCount = actionResults.size,
                    ),
                )
                audit.record(
                    AuditEvent(
                        automationId = automation.id,
                        kind = AuditKind.ERROR,
                        atMillis = batchNow,
                        detail = e::class.simpleName ?: "error",
                        eventId = envelope.id,
                        executionId = executionId,
                    ),
                )
            } catch (e: StackOverflowError) {
                journal.finish(
                    ExecutionCompletion(
                        executionId = executionId,
                        automationId = automation.id,
                        atMillis = batchNow,
                        status = ExecutionStatus.FAILED,
                        actionCount = actionResults.size,
                    ),
                )
                audit.record(
                    AuditEvent(
                        automationId = automation.id,
                        kind = AuditKind.ERROR,
                        atMillis = batchNow,
                        detail = "stack_overflow: condition nesting too deep",
                        eventId = envelope.id,
                        executionId = executionId,
                    ),
                )
            }
        }
        return outcomes
    }

    /** Expands RunMode actions into the target's actions for lifecycle planning. */
    private suspend fun expandRunModes(
        actions: List<Action>,
        depth: Int = 0,
        seen: Set<String> = emptySet(),
    ): List<Action> {
        if (depth >= MAX_RUN_MODE_DEPTH || actions.none { it.containsRunMode() }) return actions
        return actions.flatMap { action ->
            when (action) {
                is Action.RunMode -> {
                    val id = action.automationId
                    if (id.isBlank() || id in seen) {
                        listOf(action)
                    } else {
                        val target = store.get(AutomationId(id))
                        if (target != null && target.enabled) {
                            expandRunModes(target.actions, depth + 1, seen + id)
                        } else {
                            listOf(action)
                        }
                    }
                }
                is Action.Group ->
                    listOf(action.copy(actions = expandRunModes(action.actions, depth, seen)))
                else -> listOf(action)
            }
        }
    }

    private fun expandRunModes(
        actions: List<Action>,
        automations: Map<AutomationId, Automation>,
        depth: Int = 0,
        seen: Set<String> = emptySet(),
    ): List<Action> {
        if (depth >= MAX_RUN_MODE_DEPTH || actions.none { it.containsRunMode() }) return actions
        return actions.flatMap { action ->
            when (action) {
                is Action.RunMode -> {
                    val id = action.automationId
                    val target = if (id.isBlank() || id in seen) null else automations[AutomationId(id)]
                    if (target != null && target.enabled) {
                        expandRunModes(target.actions, automations, depth + 1, seen + id)
                    } else {
                        listOf(action)
                    }
                }
                is Action.Group ->
                    listOf(action.copy(actions = expandRunModes(action.actions, automations, depth, seen)))
                else -> listOf(action)
            }
        }
    }

    private fun Action.containsRunMode(): Boolean =
        when (this) {
            is Action.RunMode -> true
            is Action.Group -> actions.any { it.containsRunMode() }
            else -> false
        }

    private suspend fun snapshotSettings(
        automation: Automation,
        actions: List<Action>,
        batchNow: Long,
    ): Set<String> {
        // Don't overwrite existing keys — if the mode is already active,
        // re-capturing them would store the mode's own values and break restore.
        // Keys newly introduced by a later conditional run are still captured.
        val existingKeys = snapshotStore.forAutomation(automation.id).map { it.settingKey }.toMutableSet()
        val pending =
            actions
                .filter { it.supportsRestore }
                .flatMap { action -> action.affectedSettings.map { key -> action to key } }
        for ((action, key) in pending) {
            if (key in existingKeys) continue
            val value =
                if (action is Action.SetWallpaper && key.startsWith("wallpaper_")) {
                    when (action.effectiveEndMode) {
                        WallpaperEndMode.SPECIFIC -> action.fallbackUri.takeIf { it.isNotBlank() }
                        WallpaperEndMode.PREVIOUS ->
                            runCatching { settingReader.read(key) }.getOrNull()?.takeIf { it.isNotBlank() }
                                ?: action.fallbackUri.takeIf { it.isNotBlank() }
                        else -> null
                    }
                } else {
                    runCatching { settingReader.read(key) }.getOrNull()?.takeIf { it.isNotBlank() }
                }
            if (value == null) continue
            existingKeys += key
            snapshotStore.save(
                StateSnapshot(
                    automationId = automation.id,
                    settingKey = key,
                    previousValue = value,
                    capturedAtMillis = batchNow,
                    namespace = namespaceForKey(key),
                ),
            )
        }
        return existingKeys
    }

    /**
     * Whether a lifecycle mode is currently active — the mode row says so, or
     * snapshots captured at activation are still pending restore.
     */
    /**
     * Recomputes inverted DND exceptions and app-usage limits from the
     * currently active modes. Runs on activation edges only; the listener
     * applies the suppression set to every new shade post and the usage
     * enforcer reads the budgets on every foreground poll (#77).
     */
    private suspend fun refreshNotificationSuppression() {
        runCatching {
            val activeIds = modeActivationProvider.activeModeIds().toSet()
            if (activeIds.isEmpty()) {
                NotificationSuppression.configure(requested = false, allowed = emptySet())
                AppLimits.reset()
                ActiveModeState.publish(emptyList())
                return
            }
            val effectivePlans = modeActivationProvider.activeEffectiveActions()
            val activeAutomations =
                store.armed().filter { it.id.value in activeIds }
            val controlAutomations =
                activeAutomations.map { automation ->
                    effectivePlans[automation.id.value]
                        ?.let { effective -> automation.copy(actions = effective) }
                        ?: automation
                }
            val (requested, allowed) = exceptionPackages(controlAutomations)
            NotificationSuppression.configure(requested = requested, allowed = allowed)
            AppLimits.configure(limitPackages(controlAutomations))
            val ownership = ActiveModeState.ownership(controlAutomations, effectivePlans, store)
            ActiveModeState.publish(
                activeAutomations.map { it.name },
                ownership.routineIds,
                ownership.ultraDimOwned,
            )
        }
    }

    private suspend fun isLifecycleActive(automation: Automation): Boolean =
        modeActivationProvider.activeModeIds().contains(automation.id.value) ||
            snapshotStore.forAutomation(automation.id).isNotEmpty()

    /** Restore snapshots and clear glyph output — shared by every mode-end path. */
    private suspend fun endModeSideEffects(
        automation: Automation,
        batchNow: Long,
    ): Set<String> {
        val endSkips = mutableListOf<Action>()
        val endState =
            if (automation.endActions.any { it.hasConditionGates }) {
                runCatching { stateProvider.read() }.getOrDefault(DeviceState(now = batchNow))
            } else {
                null
            }
        val plannedEndActions =
            if (endState == null) {
                automation.endActions.map { PlannedAction(it, it) }
            } else {
                planGatedActions(automation.endActions, endState, endSkips)
            }
        val effectiveEndActions = plannedEndActions.mapNotNull { it.effective }
        val endKeys = effectiveEndActions.flatMap { it.affectedSettings }.toSet()
        val restoredKeys = restoreSnapshots(automation, batchNow, endKeys)
        val failures = mutableListOf<String>()
        auditSkipped(automation.id, batchNow, endSkips, detailPrefix = "end: ")
        // Custom end values run AFTER snapshot restore so an explicit
        // "set volume to X" wins over "revert to previous" for that setting.
        plannedEndActions.forEachIndexed { index, planned ->
            val action = planned.effective ?: return@forEachIndexed
            val result =
                runSideEffect(
                    action,
                    FireContext(
                        eventId = "end:${automation.id.value}",
                        executionId = "end:${automation.id.value}:$batchNow",
                        automationId = automation.id,
                        actionIndex = -10 - index,
                        priority = 100,
                    ),
                )
            result.failureLabel(planned.original)?.let(failures::add)
        }
        // Glyph output isn't a settings key — clear it explicitly so
        // text/matrix/stripes never linger after the mode ends.
        if (expandRunModes(automation.actions, seen = setOf(automation.id.value)).any { it.isGlyphAction }) {
            val result =
                runSideEffect(
                    Action.GlyphTurnOff,
                    FireContext(
                        eventId = "restore:${automation.id.value}",
                        executionId = "restore:${automation.id.value}:$batchNow",
                        automationId = automation.id,
                        actionIndex = -2,
                        priority = 100,
                    ),
                )
            result.failureLabel(Action.GlyphTurnOff)?.let(failures::add)
        }
        if (failures.isNotEmpty()) {
            audit.record(
                AuditEvent(
                    automationId = automation.id,
                    kind = AuditKind.ACTION_FAILED,
                    atMillis = batchNow,
                    detail = "end: " + failures.joinToString("; "),
                ),
            )
        }
        // Another still-active mode may own a setting this end just restored
        // or overrode (e.g. Car ends while School is active) — re-apply its
        // settings last so its activation isn't silently undone. Its own
        // deactivation is recorded by the caller after this returns.
        val touchedKeys = restoredKeys + endKeys
        reapplyActiveModes(touchedKeys, automation.id, batchNow)
        return restoredKeys
    }

    /**
     * Re-executes the settings actions of every still-active mode, highest
     * priority first. Used after a mode ends (restricted to the keys the end
     * touched) and after the unlock drain, whose queued locked-writes and
     * restores may have overwritten an active mode's settings since they
     * were queued. Non-settings actions (launch, toast, panels) are skipped
     * via the empty affectedSettings of those actions.
     */
    suspend fun reapplyActiveModes(
        onlyKeys: Set<String>? = null,
        excludeId: AutomationId? = null,
    ) {
        reapplyActiveModes(onlyKeys, excludeId, now())
    }

    private suspend fun reapplyActiveModes(
        onlyKeys: Set<String>?,
        excludeId: AutomationId?,
        batchNow: Long,
    ) {
        if (onlyKeys != null && onlyKeys.isEmpty()) return
        val owners =
            modeActivationProvider
                .activeModeIds()
                .filter { AutomationId(it) != excludeId }
                .mapNotNull { store.get(AutomationId(it)) }
                .filter { it.isLifecycle }
                .sortedWith(compareByDescending<Automation> { it.priority }.thenBy { it.id.value })
        val failures = mutableListOf<String>()
        val effectivePlans = modeActivationProvider.activeEffectiveActions()
        for (owner in owners) {
            // Re-apply is a safety replay of the activation that already ran,
            // not a new condition evaluation. A gate false at fire time must
            // stay false for that activation; a true gate remains replayable.
            val planned =
                (effectivePlans[owner.id.value] ?: owner.actions).map { PlannedAction(it, it) }
            val toApply =
                planned.filter { plannedAction ->
                    val action = plannedAction.effective ?: return@filter false
                    action.affectedSettings.isNotEmpty() &&
                        (onlyKeys == null || action.affectedSettings.any { key -> key in onlyKeys })
                }
            // Capture any key that could not be read at activation before the
            // replay writes it, without overwriting values already snapshotted.
            snapshotSettings(owner, toApply.mapNotNull { it.effective }, batchNow)
            toApply
                .forEachIndexed { index, plannedAction ->
                    val action = plannedAction.effective ?: return@forEachIndexed
                    val context =
                        FireContext(
                            eventId = "reapply:${owner.id.value}",
                            executionId = "reapply:${owner.id.value}:$batchNow",
                            automationId = owner.id,
                            actionIndex = index,
                            priority = owner.priority,
                        )
                    runSideEffect(action, context).failureLabel(plannedAction.original)?.let(failures::add)
                }
        }
        if (failures.isNotEmpty()) {
            audit.record(
                AuditEvent(
                    automationId = owners.firstOrNull()?.id ?: excludeId ?: AutomationId(""),
                    kind = AuditKind.ACTION_FAILED,
                    atMillis = batchNow,
                    detail = "reapply: " + failures.joinToString("; "),
                ),
            )
        }
    }

    /**
     * Automatic mode end with the geofence position gate applied. GATED ends
     * verify live position: unsatisfied gates defer the end — the caller
     * schedules the snooze re-check and posts the override notification.
     * Manual stops bypass this entirely via [endAutomation].
     */
    private suspend fun gatedEndOrDefer(
        automation: Automation,
        envelopeId: String,
        executionId: String,
        batchNow: Long,
        eventTrigger: Trigger? = null,
    ): FireOutcome {
        val trigger =
            eventTrigger as? Trigger.Geofence
                ?: automation.allTriggers.filterIsInstance<Trigger.Geofence>().firstOrNull { it.endMode == GeofenceEndMode.GATED }
        if (trigger != null &&
            trigger.endMode == GeofenceEndMode.GATED &&
            !gateSatisfied(trigger)
        ) {
            audit.record(
                AuditEvent(
                    automationId = automation.id,
                    kind = AuditKind.END_DEFERRED,
                    atMillis = batchNow,
                    detail = "gate_${trigger.gate.name.lowercase()}",
                    eventId = envelopeId,
                    executionId = executionId,
                ),
            )
            return FireOutcome(
                automation,
                emptyList(),
                emptyList(),
                envelopeId,
                executionId,
                endDeferred = true,
            )
        }
        return endLifecycleMode(automation, envelopeId, executionId, batchNow)
    }

    /** Position unknown (null) never satisfies the gate — defer, don't end. */
    private suspend fun gateSatisfied(trigger: Trigger.Geofence): Boolean {
        val inside = geofenceGate.isInside(trigger.lat, trigger.lng, trigger.radiusM)
        return when (trigger.gate) {
            GateDirection.INSIDE -> inside == true
            GateDirection.OUTSIDE -> inside == false
        }
    }

    /**
     * Inverse-edge mode end: the bound state finished (charger unplugged,
     * torch off, ...). Restores, deactivates, audits — returns the outcome.
     */
    private suspend fun endLifecycleMode(
        automation: Automation,
        envelopeId: String,
        executionId: String,
        batchNow: Long,
    ): FireOutcome {
        val restoredKeys = endModeSideEffects(automation, batchNow)
        modeActivationSink.deactivate(automation.id, batchNow)
        refreshNotificationSuppression()
        journal.finish(
            ExecutionCompletion(
                executionId = executionId,
                automationId = automation.id,
                atMillis = batchNow,
                status = ExecutionStatus.COMPLETED,
                actionCount = 0,
            ),
        )
        audit.record(
            AuditEvent(
                automationId = automation.id,
                kind = AuditKind.MODE_DEACTIVATED,
                atMillis = batchNow,
                eventId = envelopeId,
                executionId = executionId,
            ),
        )
        return FireOutcome(
            automation,
            emptyList(),
            emptyList(),
            envelopeId,
            executionId,
            isDeactivation = true,
            restoredSettingCount = restoredKeys.size,
        )
    }

    /** Side-effect-free simulation of conditions, per-action gates, restore keys, and conflicts. */
    fun evaluateDiagnostics(
        automation: Automation,
        state: DeviceState,
        allAutomations: List<Automation> = emptyList(),
    ): AutomationDiagnostics {
        val condChecks =
            automation.conditions?.let { evaluator.evaluateLeaves(it, state) }.orEmpty()
        val allMet =
            automation.conditions?.let { evaluator.result(it, state) == ConditionEvaluator.Result.MET } ?: true
        val actionChecks =
            automation.actions.mapIndexed { index, action ->
                val gate = action.conditionGate
                if (gate != null && evaluator.result(gate, state) != ConditionEvaluator.Result.MET) {
                    PlannedActionCheck(
                        index = index,
                        action = action,
                        description = actionDescription(action),
                        disposition = PlannedActionDisposition.SKIPPED_GATE,
                        reason = evaluator.explainFailure(gate, state),
                    )
                } else {
                    PlannedActionCheck(
                        index = index,
                        action = action,
                        description = actionDescription(action),
                        disposition = PlannedActionDisposition.APPLY,
                    )
                }
            }
        val activeActions = actionChecks.filter { it.disposition == PlannedActionDisposition.APPLY }.map { it.action }
        val expandedActions =
            expandRunModes(
                activeActions,
                allAutomations.associateBy { it.id },
                seen = setOf(automation.id.value),
            )
        val affected = expandedActions.flatMap { it.affectedSettings }.toSet()
        val restored = expandedActions.filter { it.supportsRestore }.flatMap { it.affectedSettings }.toSet()
        val conflicts = ConflictResolver.findConflicts(automation, allAutomations)
        return AutomationDiagnostics(
            conditions = condChecks,
            allConditionsMet = allMet,
            actions = actionChecks,
            affectedKeys = affected,
            restoredKeys = restored,
            conflicts = conflicts,
        )
    }

    /**
     * Ends a mode outside the trigger path — delete, disable, import replace.
     * Restores snapshots, clears glyph output, deactivates. No-op when the
     * mode isn't lifecycle-active.
     */
    suspend fun endAutomation(automation: Automation) {
        if (!isLifecycleActive(automation)) return
        val batchNow = now()
        endModeSideEffects(automation, batchNow)
        modeActivationSink.deactivate(automation.id, batchNow)
        audit.record(
            AuditEvent(
                automationId = automation.id,
                kind = AuditKind.MODE_DEACTIVATED,
                atMillis = batchNow,
            ),
        )
        refreshNotificationSuppression()
    }

    suspend fun endAutomationManually(automation: Automation): Boolean {
        if (!isLifecycleActive(automation)) return true
        if (automation.isUsbDeskMode) {
            // Fail safe: if power state cannot be read, keep the override until
            // the next unplug/replug instead of risking a restart on USB power.
            val source = runCatching { stateProvider.read().values["charging_source"] }.getOrNull()
            if (source == null || source == "usb") usbDeskPause.paused = true
        }
        endAutomation(automation)
        return snapshotStore.forAutomation(automation.id).isEmpty()
    }

    /** Restores snapshots; returns the setting keys actually written. */
    private suspend fun restoreSnapshots(
        automation: Automation,
        batchNow: Long,
        endKeys: Set<String>,
    ): Set<String> {
        val id = automation.id
        val snapshots = snapshotStore.forAutomation(id)
        // Deduplicate by setting key, keeping the newest snapshot per key
        val latestByKey = snapshots.associateBy { it.settingKey }
        val failures = mutableListOf<String>()
        val restoredKeys = mutableSetOf<String>()
        val deskFailures = mutableSetOf<String>()
        val usbDeskMode = automation.isUsbDeskMode
        val ordered = if (usbDeskMode) {
            // Restore the overlay before brightness and adaptive brightness last.
            latestByKey.values.sortedBy { USB_DESK_DISPLAY_KEYS.indexOf(it.settingKey) }
        } else {
            latestByKey.values
        }
        for (snapshot in ordered) {
            val key = snapshot.settingKey
            val deskDisplay = usbDeskMode && key in USB_DESK_DISPLAY_KEYS
            if (deskDisplay && settingReader.read(key) == snapshot.previousValue) continue
            val restoreAction =
                if (deskDisplay) {
                    when (key) {
                        "screen_brightness" -> snapshot.previousValue.toIntOrNull()?.let { Action.SetBrightness(it) }
                        "screen_brightness_mode" -> Action.SetAutoBrightness(snapshot.previousValue == "1", restore = false)
                        "reduce_bright_colors_activated" -> Action.SetExtraDim(snapshot.previousValue == "1")
                        else -> restoreActionFor(snapshot)
                    }
                } else {
                    restoreActionFor(snapshot)
                }
            if (restoreAction == null) {
                if (deskDisplay) deskFailures += key
                continue
            }
            val context =
                FireContext(
                    eventId = "restore:${id.value}",
                    executionId = "restore:${id.value}:$batchNow",
                    automationId = id,
                    actionIndex = -1,
                    priority = 100,
                )
            val result = runSideEffect(restoreAction, context)
            result.failureLabel(restoreAction)?.let(failures::add)
            if (deskDisplay && (result != ActionResult.Success || settingReader.read(key) != snapshot.previousValue)) {
                deskFailures += key
            } else {
                restoredKeys += key
            }
        }
        if (deskFailures.isEmpty()) snapshotStore.deleteForAutomation(id)
        if (failures.isNotEmpty()) {
            audit.record(
                AuditEvent(
                    automationId = id,
                    kind = AuditKind.ACTION_FAILED,
                    atMillis = batchNow,
                    detail = "restore: " + failures.joinToString("; "),
                ),
            )
        }
        // Read back what the restore claimed to write. An explicit end value
        // for the same key is intentional, so it is not a missed restore.
        // Only toggles Android can silently refuse are checked: values the
        // system moves on its own (adaptive brightness, volume keys) would
        // raise false alarms.
        val expected =
            latestByKey.values
                .filter { it.settingKey in VERIFIED_RESTORE_KEYS && it.settingKey in restoredKeys && it.settingKey !in endKeys }
                .associate { it.settingKey to it.previousValue }
        val unrestored = unrestoredAfterReadBack(expected) + deskFailures
        if (unrestored.isNotEmpty()) {
            audit.record(
                AuditEvent(
                    automationId = id,
                    kind = AuditKind.ACTION_FAILED,
                    atMillis = batchNow,
                    detail = "not restored: " + unrestored.sorted().joinToString(", "),
                ),
            )
            restoreIssues.unrestored(automation, unrestored)
        }
        return restoredKeys
    }

    /** Radios settle asynchronously (Bluetooth takes a second or two), so a
     *  mismatch is re-read a few times before it counts. Unreadable keys
     *  (null) are never reported — there is nothing to compare. */
    private suspend fun unrestoredAfterReadBack(expected: Map<String, String>): Set<String> {
        var pending = expected
        repeat(READ_BACK_ATTEMPTS) { attempt ->
            pending =
                pending.filter { (key, want) ->
                    val got = runCatching { settingReader.read(key) }.getOrNull()
                    got != null && got != want
                }
            if (pending.isEmpty()) return emptySet()
            if (attempt < READ_BACK_ATTEMPTS - 1) kotlinx.coroutines.delay(READ_BACK_INTERVAL_MS)
        }
        return pending.keys
    }

    /** Executes one end/restore action — converts executor exceptions into
     *  results while letting cancellation propagate. */
    private suspend fun runSideEffect(
        action: Action,
        context: FireContext,
    ): ActionResult =
        try {
            executor.execute(action, context)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ActionResult.Failure(e::class.simpleName ?: "executor_exception")
        }

    private data class PlannedAction(
        val original: Action,
        val effective: Action?,
    )

    /**
     * Removes false conditional branches before execution. The returned list
     * stays aligned with the input by top-level index; a null effective action
     * is the visible Skipped result instead of a missing result.
     */
    private fun planGatedActions(
        actions: List<Action>,
        state: DeviceState,
        skipped: MutableList<Action>,
        bypassGates: Boolean = false,
    ): List<PlannedAction> =
        actions.map { original ->
            val planned = planGatedAction(original, state, skipped, bypassGates)
            val effective =
                if (planned is Action.Group && planned.actions.isEmpty() && actionLeafCount(original) > 0) {
                    null
                } else {
                    planned
                }
            PlannedAction(original, effective)
        }

    private fun planGatedAction(
        action: Action,
        state: DeviceState,
        skipped: MutableList<Action>,
        bypassGates: Boolean,
    ): Action? =
        when (action) {
            is Action.Conditional -> {
                val met = bypassGates || evaluator.result(action.condition, state) == ConditionEvaluator.Result.MET
                if (met) {
                    planGatedAction(action.action, state, skipped, bypassGates)
                } else {
                    skipped += action
                    null
                }
            }
            is Action.WithPolicy -> {
                val inner = planGatedAction(action.action, state, skipped, bypassGates)
                inner?.let { action.copy(action = it) }
            }
            is Action.Group ->
                action.copy(
                    actions = action.actions.mapNotNull { planGatedAction(it, state, skipped, bypassGates) },
                )
            else -> action
        }

    private fun actionLeafCount(action: Action): Int =
        when (action) {
            is Action.Conditional -> actionLeafCount(action.action).coerceAtLeast(1)
            is Action.WithPolicy -> actionLeafCount(action.action).coerceAtLeast(1)
            is Action.Group -> action.actions.sumOf { actionLeafCount(it) }
            else -> 1
        }

    private suspend fun auditSkipped(
        automationId: AutomationId,
        atMillis: Long,
        skipped: List<Action>,
        eventId: String = "",
        executionId: String? = null,
        detailPrefix: String = "",
    ) {
        if (skipped.isEmpty()) return
        audit.record(
            AuditEvent(
                automationId = automationId,
                kind = AuditKind.ACTION_SKIPPED,
                atMillis = atMillis,
                detail =
                    detailPrefix +
                        skipped.take(3).joinToString("; ") { actionDescription(it) } +
                        if (skipped.size > 3) "; +${skipped.size - 3} more" else "",
                eventId = eventId,
                executionId = executionId,
            ),
        )
    }

    /**
     * Maps a snapshotted key back to a real action. Semantic keys (dnd_mode,
     * night_mode, volume_*) restore through their proper controllers; plain
     * settings keys go through WriteSetting. Glyph keys are cleared separately.
     */
    private fun restoreActionFor(snapshot: StateSnapshot): Action? {
        val value = snapshot.previousValue
        return when {
            snapshot.settingKey == "dnd_mode" ->
                Action.SetDnd(
                    mode =
                        runCatching {
                            com.tdvorak.nothingmodes.engine.model.DndMode
                                .valueOf(value)
                        }.getOrDefault(com.tdvorak.nothingmodes.engine.model.DndMode.OFF),
                    restore = false,
                )
            snapshot.settingKey == "night_mode" ->
                Action.SetDarkMode(
                    mode =
                        runCatching {
                            com.tdvorak.nothingmodes.engine.model.NightMode
                                .valueOf(value)
                        }.getOrDefault(com.tdvorak.nothingmodes.engine.model.NightMode.OFF),
                    restore = false,
                )
            snapshot.settingKey == "wifi_enabled" ->
                value.toBooleanStrictOrNull()?.let { Action.SetWifi(on = it, restore = false) }
            snapshot.settingKey == "bluetooth_enabled" ->
                value.toBooleanStrictOrNull()?.let { Action.SetBluetooth(on = it, restore = false) }
            snapshot.settingKey == "mobile_data_enabled" ->
                value.toBooleanStrictOrNull()?.let { Action.SetMobileData(on = it, restore = false) }
            snapshot.settingKey == "flashlight_on" ->
                value.toBooleanStrictOrNull()?.let { Action.SetFlashlight(on = it, restore = false) }
            snapshot.settingKey == "aod_enabled" ->
                value.toBooleanStrictOrNull()?.let {
                    Action.SetAlwaysOnDisplay(
                        mode = if (it) AodMode.ALWAYS_ON else AodMode.OFF,
                        restore = false,
                    )
                }
            snapshot.settingKey == "nfc_enabled" ->
                value.toBooleanStrictOrNull()?.let { Action.SetNfc(on = it, restore = false) }
            snapshot.settingKey == "hotspot_enabled" ->
                value.toBooleanStrictOrNull()?.let { Action.SetHotspot(on = it, restore = false) }
            snapshot.settingKey == "location_mode" ->
                runCatching {
                    Action.SetLocationMode(
                        mode =
                            com.tdvorak.nothingmodes.engine.model.LocationMode
                                .valueOf(value),
                        restore = false,
                    )
                }.getOrNull()
            snapshot.settingKey == "auto_sync" ->
                value.toBooleanStrictOrNull()?.let { Action.SetAutoSync(on = it, restore = false) }
            snapshot.settingKey == "data_saver" ->
                value.toBooleanStrictOrNull()?.let { Action.SetDataSaver(on = it, restore = false) }
            // Writing airplane_mode_on alone leaves the radios unchanged —
            // restore must go through the real toggle (cmd connectivity).
            snapshot.settingKey == "airplane_mode_on" ->
                value.toBooleanStrictOrNull()?.let { Action.SetAirplaneMode(on = it, restore = false) }
            snapshot.settingKey == "ringer_mode" ->
                Action.SetRinger(mode = value, restore = false)
            snapshot.settingKey == "ultra_dim" ->
                value.toIntOrNull()?.let { Action.SetUltraDim(percent = it, restore = false) }
            snapshot.settingKey == "wallpaper_home" || snapshot.settingKey == "wallpaper_lock" ->
                value.takeIf { it.isNotBlank() }?.let {
                    Action.SetWallpaper(
                        uri = it,
                        which = if (snapshot.settingKey == "wallpaper_lock") "lock" else "home",
                        restore = false,
                        endMode = WallpaperEndMode.KEEP,
                    )
                }
            snapshot.settingKey.matches(volumeKeyRegex) -> {
                val stream =
                    runCatching {
                        com.tdvorak.nothingmodes.engine.model.VolumeStream
                            .valueOf(snapshot.settingKey.removePrefix("volume_").uppercase())
                    }.getOrNull() ?: return null
                val level = value.toIntOrNull() ?: return null
                Action.SetVolume(volumes = mapOf(stream to level), restore = false)
            }
            snapshot.settingKey in setOf("glyph_state", "glyph_matrix_state") -> null
            else ->
                Action.WriteSetting(
                    namespace =
                        when (snapshot.namespace) {
                            "secure" ->
                                com.tdvorak.nothingmodes.engine.model.SettingNamespace.SECURE
                            "global" ->
                                com.tdvorak.nothingmodes.engine.model.SettingNamespace.GLOBAL
                            else ->
                                com.tdvorak.nothingmodes.engine.model.SettingNamespace.SYSTEM
                        },
                    key = snapshot.settingKey,
                    value = value,
                )
        }
    }

    private val volumeKeyRegex = Regex("^volume_.*$")

    /** Maps a setting key to its Android Settings namespace. */
    private fun namespaceForKey(key: String): String =
        when (key) {
            "reduce_bright_colors_activated", "aod_enabled", "location_mode",
            "night_display_activated", "night_display_color_temperature",
            "accessibility_display_inversion_enabled", "accessibility_display_daltonizer_enabled",
            "one_handed_mode_enabled" -> "secure"
            "airplane_mode_on", "low_power", "data_saver", "mobile_data_enabled", "led_effect_enable", "stay_on_while_plugged_in" -> "global"
            else -> "system"
        }

    /** Checks if the matching time-based trigger(s) should fire on the relevant day. */
    private fun shouldFireOnDay(
        triggers: List<Trigger>,
        event: TriggerEvent,
        nowMillis: Long,
    ): Boolean {
        if (triggers.isEmpty()) return true
        return triggers.any { shouldFireOnDay(it, event, nowMillis) }
    }

    private fun shouldFireOnDay(
        trigger: Trigger,
        event: TriggerEvent,
        nowMillis: Long,
    ): Boolean {
        val days =
            when (trigger) {
                is Trigger.Time -> trigger.days
                is Trigger.TimeWindow -> trigger.days
                else -> return true
            } ?: return true
        if (days.isEmpty()) return true
        val tz =
            when (trigger) {
                is Trigger.Time -> trigger.tz
                is Trigger.TimeWindow -> trigger.tz
                else -> return true
            }
        val zone = runCatching { ZoneId.of(tz) }.getOrNull() ?: return true
        var zdt = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nowMillis), zone)
        // The end of an overnight window fires the next morning but belongs to
        // the day the window started — same rule as TriggerMatcher.isWindowActive.
        if (event is TriggerEvent.ModeWindowEnd && trigger is Trigger.TimeWindow && isOvernight(trigger)) {
            zdt = zdt.minusDays(1)
        }
        val javaDay = zdt.dayOfWeek
        val engineDay =
            when (javaDay) {
                java.time.DayOfWeek.MONDAY -> com.tdvorak.nothingmodes.engine.model.DayOfWeek.MONDAY
                java.time.DayOfWeek.TUESDAY -> com.tdvorak.nothingmodes.engine.model.DayOfWeek.TUESDAY
                java.time.DayOfWeek.WEDNESDAY -> com.tdvorak.nothingmodes.engine.model.DayOfWeek.WEDNESDAY
                java.time.DayOfWeek.THURSDAY -> com.tdvorak.nothingmodes.engine.model.DayOfWeek.THURSDAY
                java.time.DayOfWeek.FRIDAY -> com.tdvorak.nothingmodes.engine.model.DayOfWeek.FRIDAY
                java.time.DayOfWeek.SATURDAY -> com.tdvorak.nothingmodes.engine.model.DayOfWeek.SATURDAY
                java.time.DayOfWeek.SUNDAY -> com.tdvorak.nothingmodes.engine.model.DayOfWeek.SUNDAY
            }
        return engineDay in days
    }

    private fun eventTriggerIndex(event: TriggerEvent): Int? =
        when (event) {
            is TriggerEvent.TimeFired -> event.triggerIndex
            is TriggerEvent.ModeWindowStart -> event.triggerIndex
            is TriggerEvent.ModeWindowEnd -> event.triggerIndex
            is TriggerEvent.GeofenceTriggered -> event.triggerIndex
            else -> null
        }

    /** True when the window crosses midnight (e.g. 22:00 → 07:00). */
    private fun isOvernight(trigger: Trigger.TimeWindow): Boolean =
        runCatching {
            val fmt = java.time.format.DateTimeFormatter.ofPattern("HH:mm")
            LocalTime.parse(trigger.startLocal, fmt) > LocalTime.parse(trigger.endLocal, fmt)
        }.getOrDefault(false)
}

private const val READ_BACK_ATTEMPTS = 5
private const val READ_BACK_INTERVAL_MS = 600L
private const val MAX_RUN_MODE_DEPTH = 8
private val USB_DESK_DISPLAY_KEYS =
    listOf("ultra_dim", "reduce_bright_colors_activated", "screen_brightness", "screen_brightness_mode")

/** Settings a normal app can be silently blocked from writing back. */
private val VERIFIED_RESTORE_KEYS =
    setOf(
        "location_mode",
        "bluetooth_enabled",
        "wifi_enabled",
        "mobile_data_enabled",
        "nfc_enabled",
        "hotspot_enabled",
        "airplane_mode_on",
        "dnd_mode",
        "auto_sync",
        "data_saver",
    )
