package com.tdvorak.nothingmodes.engine

import com.tdvorak.nothingmodes.engine.model.SolarEvent
import com.tdvorak.nothingmodes.engine.runtime.SolarCalculator
import java.time.LocalDate
import java.time.ZoneId
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SolarCalculatorTest {
    private val prague = ZoneId.of("Europe/Prague")

    @Test
    fun `prague summer sunrise and sunset are close to reference times`() {
        val date = LocalDate.of(2026, 6, 1)
        val sunrise = SolarCalculator.eventTime(SolarEvent.SUNRISE, date, 50.0755, 14.4378, prague)
        val sunset = SolarCalculator.eventTime(SolarEvent.SUNSET, date, 50.0755, 14.4378, prague)

        assertNotNull(sunrise)
        assertNotNull(sunset)
        assertEquals(4, sunrise!!.hour)
        assertInRange(sunrise.minute, 45, 70)
        assertEquals(21, sunset!!.hour)
        assertInRange(sunset.minute, 0, 30)
    }

    @Test
    fun `london winter sunrise and sunset stay in local clock time`() {
        val zone = ZoneId.of("Europe/London")
        val date = LocalDate.of(2026, 1, 1)
        val sunrise = SolarCalculator.eventTime(SolarEvent.SUNRISE, date, 51.5072, -0.1276, zone)
        val sunset = SolarCalculator.eventTime(SolarEvent.SUNSET, date, 51.5072, -0.1276, zone)

        assertNotNull(sunrise)
        assertNotNull(sunset)
        assertInRange(sunrise!!.hour * 60 + sunrise.minute, 7 * 60 + 50, 8 * 60 + 25)
        assertInRange(sunset!!.hour * 60 + sunset.minute, 15 * 60 + 50, 16 * 60 + 20)
    }

    @Test
    fun `polar night returns null rather than a false trigger time`() {
        val result = SolarCalculator.eventTime(SolarEvent.SUNRISE, LocalDate.of(2026, 1, 1), 78.2232, 15.6267, ZoneId.of("UTC"))
        assertNull(result)
    }

    @Test
    fun `invalid coordinates return null`() {
        assertNull(SolarCalculator.eventTime(SolarEvent.SUNRISE, LocalDate.of(2026, 1, 1), 91.0, 0.0, ZoneId.of("UTC")))
    }

    private fun assertInRange(
        value: Int,
        min: Int,
        max: Int,
    ) {
        assertTrue(value in min..max, "expected $value in $min..$max")
    }
}
