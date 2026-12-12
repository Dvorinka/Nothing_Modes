package com.tdvorak.nothingmodes.automation.lifecycle

import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.NotifyRule
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

/** Pure decisions behind the controls-notification actions — kept
 *  Android-free so unit tests can pin the math. */
object ModeControlMath {
    const val DEFAULT_SNOOZE_MINUTES = 15
    private const val MAX_SNOOZE_MINUTES = 24 * 60

    /** RemoteInput text → pause minutes; blank or unparsable means the
     *  legacy rest-of-today fallback. Negative values are meaningful input:
     *  they shorten an existing pause. */
    fun parsePauseMinutes(raw: CharSequence?): Int? =
        raw?.toString()?.trim()?.toIntOrNull()

    /** Gate snooze minutes clamped to a sane range; unparseable input
     *  falls back to the default. */
    fun parseSnoozeMinutes(raw: String?): Int =
        raw?.toIntOrNull()?.coerceIn(1, MAX_SNOOZE_MINUTES) ?: DEFAULT_SNOOZE_MINUTES

    /** Pause deadline: positive minutes pause relative to now; anything
     *  else pauses until the next local midnight. */
    fun pauseUntilMillis(
        minutes: Int,
        nowMillis: Long,
        zone: ZoneId,
    ): Long =
        if (minutes > 0) {
            nowMillis + minutes * 60_000L
        } else {
            ZonedDateTime
                .ofInstant(Instant.ofEpochMilli(nowMillis), zone)
                .plusDays(1)
                .toLocalDate()
                .atStartOfDay(zone)
                .toInstant()
                .toEpochMilli()
        }

    /**
     * Move a pause deadline by [deltaMinutes]. Positive additions stack on
     * the remaining time; negative deltas shorten it and return null once the
     * pause has been reduced back to the present.
     */
    fun adjustPauseUntilMillis(
        currentUntilMillis: Long?,
        deltaMinutes: Int,
        nowMillis: Long,
    ): Long? {
        if (deltaMinutes == 0) return currentUntilMillis?.takeIf { it > nowMillis }
        val base =
            if (deltaMinutes > 0) {
                maxOf(currentUntilMillis ?: 0L, nowMillis)
            } else {
                currentUntilMillis ?: return null
            }
        val updated = base + deltaMinutes * 60_000L
        return updated.takeIf { it > nowMillis }
    }

    /**
     * Resolve typed pause input. Positive values stack on any active pause,
     * negative values subtract from it, and blank/invalid input preserves the
     * established "rest of today" behavior.
     */
    fun pauseInputUntilMillis(
        inputMinutes: Int?,
        currentUntilMillis: Long?,
        nowMillis: Long,
        zone: ZoneId,
    ): Long? =
        when {
            inputMinutes == null || inputMinutes == 0 ->
                pauseUntilMillis(0, nowMillis, zone)
            inputMinutes > 0 ->
                adjustPauseUntilMillis(currentUntilMillis, inputMinutes, nowMillis)
            currentUntilMillis == null -> null
            else ->
                adjustPauseUntilMillis(currentUntilMillis, inputMinutes, nowMillis)
        }

    /** Controls repost after process death: armed + engine-active +
     *  the Controls notify rule. */
    fun shouldRepostControls(
        automation: Automation,
        activeModeIds: Set<String>,
        rules: List<NotifyRule>,
    ): Boolean = automation.id.value in activeModeIds && NotifyRule.Controls in rules

    /** Paused cards are visual state too — repost while the pause is
     *  still in the future. */
    fun shouldRepostPaused(
        automation: Automation,
        nowMillis: Long,
    ): Boolean = (automation.pausedUntilMillis ?: 0L) > nowMillis
}
