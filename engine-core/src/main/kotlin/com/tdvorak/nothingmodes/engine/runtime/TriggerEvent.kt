package com.tdvorak.nothingmodes.engine.runtime

import com.tdvorak.nothingmodes.engine.model.AutomationId

/** Event delivered to the engine when a trigger fires. */
sealed interface TriggerEvent {
    val eventId: String

    data class Registered(
        override val eventId: String,
        val automationId: com.tdvorak.nothingmodes.engine.model.AutomationId,
        val approvalFingerprint: String? = null,
    ) : TriggerEvent

    /** All deadlines reached in one pass compete in the same priority batch. */
    data class IntervalElapsed(
        override val eventId: String,
        val due: Map<AutomationId, Set<Long>>,
    ) : TriggerEvent

    data class TimeFired(
        override val eventId: String,
        val automationId: com.tdvorak.nothingmodes.engine.model.AutomationId,
        val atMillis: Long,
        /** Slot in [com.tdvorak.nothingmodes.engine.model.Automation.allTriggers]; null matches any. */
        val triggerIndex: Int? = null,
    ) : TriggerEvent

    data class ModeWindowStart(
        override val eventId: String,
        val automationId: com.tdvorak.nothingmodes.engine.model.AutomationId,
        val atMillis: Long,
        val triggerIndex: Int? = null,
    ) : TriggerEvent

    data class ModeWindowEnd(
        override val eventId: String,
        val automationId: com.tdvorak.nothingmodes.engine.model.AutomationId,
        val atMillis: Long,
        val triggerIndex: Int? = null,
    ) : TriggerEvent

    data class NotificationPosted(
        override val eventId: String,
        val pkg: String,
        val title: String?,
        val text: String?,
        val sender: String?,
        val isGroup: Boolean? = null,
        val conversationId: String? = null,
        /** Ongoing (media, download, foreground service) notification. */
        val ongoing: Boolean = false,
        /** Posted by this app — never feeds an "any app" trigger. */
        val fromSelf: Boolean = false,
    ) : TriggerEvent

    data class PhoneStateChanged(
        override val eventId: String,
        val event: com.tdvorak.nothingmodes.engine.model.PhoneEvent,
        val number: String?,
        val smsText: String?,
    ) : TriggerEvent

    data class ConnectivityChanged(
        override val eventId: String,
        val medium: com.tdvorak.nothingmodes.engine.model.ConnMedium,
        val state: com.tdvorak.nothingmodes.engine.model.ConnState,
        val match: String?,
    ) : TriggerEvent

    data class BootCompleted(
        override val eventId: String,
    ) : TriggerEvent

    data class BatteryLevelChanged(
        override val eventId: String,
        val level: Int,
        val isCharging: Boolean,
        /** Last observed level, or null on first reading — enables threshold
         *  crossing detection when a broadcast was missed. */
        val previousLevel: Int? = null,
    ) : TriggerEvent

    data class ScreenStateChanged(
        override val eventId: String,
        val state: com.tdvorak.nothingmodes.engine.model.ScreenState,
    ) : TriggerEvent

    data class AppForegroundChanged(
        override val eventId: String,
        val pkg: String,
        val inForeground: Boolean,
    ) : TriggerEvent

    /** An app started a foreground service or activity while not visible. */
    data class AppBackgroundStarted(
        override val eventId: String,
        val pkg: String,
    ) : TriggerEvent

    data class GeofenceTriggered(
        override val eventId: String,
        val lat: Double,
        val lng: Double,
        val transition: com.tdvorak.nothingmodes.engine.model.Transition,
        /** The geofence registration ID — the automation ID that registered it. */
        val geofenceId: String? = null,
        val triggerIndex: Int? = null,
    ) : TriggerEvent

    /**
     * Alarm fired at a time-window condition start for a geofence mode.
     * GMS only reports boundary crossings — a device already inside the
     * fence when the window opens never gets an ENTER edge, so the engine
     * checks live position and treats "inside" as the missing edge.
     */
    data class GeofenceWindowCheck(
        override val eventId: String,
        val automationId: com.tdvorak.nothingmodes.engine.model.AutomationId,
        val triggerIndex: Int? = null,
    ) : TriggerEvent

    /** Snooze-alarm re-check for a deferred gated geofence end. */
    data class GeofenceRecheck(
        override val eventId: String,
        val automationId: com.tdvorak.nothingmodes.engine.model.AutomationId,
    ) : TriggerEvent

    data class ManualFired(
        override val eventId: String,
        val automationId: com.tdvorak.nothingmodes.engine.model.AutomationId,
        /** Set after the user confirmed "run anyway" on a blocked manual run —
         *  skips the ONLY-IF condition gate for this fire. */
        val bypassConditions: Boolean = false,
        /** Nested Run-automation depth; circular chains are capped before they can loop forever. */
        val chainDepth: Int = 0,
    ) : TriggerEvent

    data class BluetoothDeviceChanged(
        override val eventId: String,
        val state: com.tdvorak.nothingmodes.engine.model.ConnState,
        val deviceName: String?,
        val deviceAddress: String?,
    ) : TriggerEvent

    data class WifiConnectedChanged(
        override val eventId: String,
        val ssid: String?,
    ) : TriggerEvent

    data class CalendarEventChanged(
        override val eventId: String,
        val direction: com.tdvorak.nothingmodes.engine.model.CalendarDirection,
        val title: String?,
        val calendarId: String?,
        /** Provider `Events._ID` of the calendar event, when known. */
        val calendarEventId: Long? = null,
    ) : TriggerEvent

    data class ScreenshotTaken(
        override val eventId: String,
    ) : TriggerEvent

    data class NfcTagScanned(
        override val eventId: String,
        val tagId: String,
    ) : TriggerEvent

    data class ChargerConnectedChanged(
        override val eventId: String,
        val connected: Boolean,
        val source: com.tdvorak.nothingmodes.engine.model.ChargerSource?,
        val initialObservation: Boolean = false,
    ) : TriggerEvent

    data class DeviceUnlockedEvent(
        override val eventId: String,
    ) : TriggerEvent

    data class DeviceLockedEvent(
        override val eventId: String,
    ) : TriggerEvent

    data class TorchStateChanged(
        override val eventId: String,
        val on: Boolean,
    ) : TriggerEvent

    data class MediaPlaybackChanged(
        override val eventId: String,
        val playing: Boolean,
        val packageName: String?,
        val artist: String?,
        val title: String?,
    ) : TriggerEvent

    /** The now-playing track changed on an active media session. */
    data class MediaTrackChanged(
        override val eventId: String,
        val packageName: String?,
        val artist: String?,
        val title: String?,
    ) : TriggerEvent

    /** A package was installed or removed; [pkg] is null when unreadable. */
    data class AppPackageChanged(
        override val eventId: String,
        val installed: Boolean,
        val pkg: String?,
    ) : TriggerEvent

    /** A broadcast intent with the given action arrived. */
    data class IntentReceived(
        override val eventId: String,
        val action: String,
    ) : TriggerEvent

    /** An authenticated request hit the local API server. */
    data class WebhookReceived(
        override val eventId: String,
        val path: String,
        val method: String,
        val body: String,
    ) : TriggerEvent

    /** A lock-screen unlock attempt failed (device-admin broadcast). */
    data class LoginFailed(
        override val eventId: String,
    ) : TriggerEvent

    /** The user shook the phone (accelerometer spike pattern). */
    data class Shake(
        override val eventId: String,
    ) : TriggerEvent

    /** A clock alarm was dismissed. */
    data class AlarmDismissed(
        override val eventId: String,
        val label: String? = null,
    ) : TriggerEvent

    /**
     * A named device-state value changed. Emitted by the monitor service for
     * settings toggles and radios that have no dedicated event type.
     * [previous] is the last observed value, or null on first observation.
     */
    data class DeviceStateChanged(
        override val eventId: String,
        val key: String,
        val value: String,
        val previous: String?,
    ) : TriggerEvent
}

/** Envelope wrapping a trigger event with metadata. */
data class TriggerEnvelope(
    val id: String,
    val event: TriggerEvent,
    val receivedAtMillis: Long,
)
