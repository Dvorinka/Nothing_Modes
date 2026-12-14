package com.tdvorak.nothingmodes.automation.lifecycle

import com.tdvorak.nothingmodes.engine.model.Action
import com.tdvorak.nothingmodes.engine.model.Automation
import com.tdvorak.nothingmodes.engine.model.AutomationId
import com.tdvorak.nothingmodes.engine.model.AutomationStatus
import com.tdvorak.nothingmodes.engine.model.AutomationType
import com.tdvorak.nothingmodes.engine.model.CreatedBy
import com.tdvorak.nothingmodes.engine.model.DndMode
import com.tdvorak.nothingmodes.engine.model.NotifyRule
import com.tdvorak.nothingmodes.engine.model.Trigger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/** Pins the controls-notification math: pause deadlines, snooze
 *  parsing, and the repost filters that rebuild shade cards. */
class ModeControlMathTest {
    private val utc = ZoneId.of("UTC")
    private val now: Long = Instant.parse("2026-12-01T15:30:00Z").toEpochMilli()

    private fun automation(
        id: String,
        pausedUntil: Long? = null,
    ) = Automation(
        id = AutomationId(id),
        name = id,
        type = AutomationType.ROUTINE,
        createdBy = CreatedBy.USER,
        status = AutomationStatus.ARMED,
        trigger = Trigger.Boot,
        actions = listOf(Action.SetDnd(DndMode.OFF)),
        pausedUntilMillis = pausedUntil,
    )

    @Test
    fun `positive pause minutes pause relative to now`() {
        assertEquals(
            now + 45 * 60_000L,
            ModeControlMath.pauseUntilMillis(45, now, utc),
        )
    }

    @Test
    fun `no valid minutes pauses until next local midnight`() {
        val until = ModeControlMath.pauseUntilMillis(-1, now, utc)
        assertEquals(
            LocalDate.of(2026, 12, 2).atStartOfDay(utc).toInstant().toEpochMilli(),
            until,
        )
        assertTrue(until > now)
    }

    @Test
    fun `zero minutes also means rest of today`() {
        val until = ModeControlMath.pauseUntilMillis(0, now, utc)
        assertTrue(until > now)
        assertEquals(
            LocalDate.of(2026, 12, 2).atStartOfDay(utc).toInstant().toEpochMilli(),
            until,
        )
    }

    @Test
    fun `rest of today honors the local zone not utc`() {
        val ny = ZoneId.of("America/New_York")
        // 23:30 UTC = 18:30 in New York — still Dec 1 locally, so the
        // deadline is Dec 2 00:00 New York time, not UTC.
        val until = ModeControlMath.pauseUntilMillis(-1, now, ny)
        assertEquals(
            LocalDate.of(2026, 12, 2).atStartOfDay(ny).toInstant().toEpochMilli(),
            until,
        )
    }

    @Test
    fun `pause just before midnight still ends at the coming midnight`() {
        val beforeMidnight: Long =
            ZonedDateTime.of(2026, 12, 1, 23, 59, 0, 0, utc).toInstant().toEpochMilli()
        assertEquals(
            LocalDate.of(2026, 12, 2).atStartOfDay(utc).toInstant().toEpochMilli(),
            ModeControlMath.pauseUntilMillis(-1, beforeMidnight, utc),
        )
    }

    @Test
    fun `pause minutes parsing`() {
        assertEquals(30, ModeControlMath.parsePauseMinutes("30"))
        assertEquals(15, ModeControlMath.parsePauseMinutes("  15  "))
        assertEquals(null, ModeControlMath.parsePauseMinutes(null))
        assertEquals(null, ModeControlMath.parsePauseMinutes(""))
        assertEquals(null, ModeControlMath.parsePauseMinutes("   "))
        assertEquals(null, ModeControlMath.parsePauseMinutes("abc"))
        assertEquals(null, ModeControlMath.parsePauseMinutes("1.5"))
        assertEquals(-5, ModeControlMath.parsePauseMinutes("-5"))
        assertEquals(0, ModeControlMath.parsePauseMinutes("0"))
    }

    @Test
    fun `positive input stacks onto the remaining pause`() {
        val current = now + 4 * 60_000L
        assertEquals(
            current + 5 * 60_000L,
            ModeControlMath.pauseInputUntilMillis(5, current, now, utc),
        )
    }

    @Test
    fun `positive input starts from now when unpaused`() {
        assertEquals(
            now + 5 * 60_000L,
            ModeControlMath.pauseInputUntilMillis(5, null, now, utc),
        )
    }

    @Test
    fun `negative input shortens an existing pause`() {
        val current = now + 9 * 60_000L
        assertEquals(
            now + 4 * 60_000L,
            ModeControlMath.pauseInputUntilMillis(-5, current, now, utc),
        )
    }

    @Test
    fun `negative input crossing the present clears the pause`() {
        val current = now + 4 * 60_000L
        assertEquals(null, ModeControlMath.pauseInputUntilMillis(-5, current, now, utc))
        assertEquals(null, ModeControlMath.adjustPauseUntilMillis(current, -5, now))
    }

    @Test
    fun `negative input without an active pause is ignored`() {
        assertEquals(null, ModeControlMath.pauseInputUntilMillis(-5, null, now, utc))
    }

    @Test
    fun `quick adjustment stacks positive time onto the remaining pause`() {
        val current = now + 2 * 60_000L
        assertEquals(
            current + 5 * 60_000L,
            ModeControlMath.adjustPauseUntilMillis(current, 5, now),
        )
    }

    @Test
    fun `blank input still means rest of today even while paused`() {
        val current = now + 2 * 60_000L
        assertEquals(
            LocalDate.of(2026, 12, 2).atStartOfDay(utc).toInstant().toEpochMilli(),
            ModeControlMath.pauseInputUntilMillis(null, current, now, utc),
        )
    }

    @Test
    fun `snooze parsing clamps into range and defaults`() {
        assertEquals(5, ModeControlMath.parseSnoozeMinutes("5"))
        assertEquals(1, ModeControlMath.parseSnoozeMinutes("0"))
        assertEquals(1, ModeControlMath.parseSnoozeMinutes("-30"))
        assertEquals(24 * 60, ModeControlMath.parseSnoozeMinutes("9999"))
        assertEquals(ModeControlMath.DEFAULT_SNOOZE_MINUTES, ModeControlMath.parseSnoozeMinutes(null))
        assertEquals(ModeControlMath.DEFAULT_SNOOZE_MINUTES, ModeControlMath.parseSnoozeMinutes("abc"))
    }

    @Test
    fun `controls repost requires active and the controls rule`() {
        val a = automation("a1")
        val withControls = listOf(NotifyRule.Controls)
        val withoutControls = listOf(NotifyRule.OnTrigger)

        assertTrue(ModeControlMath.shouldRepostControls(a, setOf("a1"), withControls))
        assertFalse(ModeControlMath.shouldRepostControls(a, setOf("other"), withControls))
        assertFalse(ModeControlMath.shouldRepostControls(a, setOf("a1"), withoutControls))
        assertFalse(ModeControlMath.shouldRepostControls(a, emptySet(), withControls))
    }

    @Test
    fun `paused repost only while the pause is in the future`() {
        assertTrue(ModeControlMath.shouldRepostPaused(automation("a", pausedUntil = now + 1), now))
        assertFalse(ModeControlMath.shouldRepostPaused(automation("a", pausedUntil = now), now))
        assertFalse(ModeControlMath.shouldRepostPaused(automation("a", pausedUntil = now - 1), now))
        assertFalse(ModeControlMath.shouldRepostPaused(automation("a", pausedUntil = null), now))
    }
}
