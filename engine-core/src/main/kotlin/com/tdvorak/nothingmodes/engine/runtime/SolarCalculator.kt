package com.tdvorak.nothingmodes.engine.runtime

import com.tdvorak.nothingmodes.engine.model.SolarEvent
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

/**
 * NOAA sunrise/sunset approximation. Accuracy is normally within a few
 * minutes for inhabited latitudes; polar day/night returns null.
 *
 * The calculation is deliberately dependency-free. Automation triggers only
 * need minute-level accuracy and must keep working without a network.
 */
object SolarCalculator {
    private const val ZENITH_DEGREES = 90.833

    fun eventTime(
        event: SolarEvent,
        date: LocalDate,
        lat: Double,
        lng: Double,
        zone: ZoneId,
    ): ZonedDateTime? {
        if (lat !in -90.0..90.0 || lng !in -180.0..180.0) return null
        val utcHour = solarUtcHours(event, date.dayOfYear, lat, lng) ?: return null
        val wholeHours = floor(utcHour).toInt()
        val minutesFloat = (utcHour - wholeHours) * 60.0
        val wholeMinutes = floor(minutesFloat).toInt()
        val seconds = ((minutesFloat - wholeMinutes) * 60.0).toInt()
        val utc =
            ZonedDateTime.of(date, java.time.LocalTime.MIDNIGHT, ZoneId.of("UTC"))
                .plusHours(wholeHours.toLong())
                .plusMinutes(wholeMinutes.toLong())
                .plusSeconds(seconds.toLong())
        return utc.withZoneSameInstant(zone)
    }

    private fun solarUtcHours(
        event: SolarEvent,
        dayOfYear: Int,
        lat: Double,
        lng: Double,
    ): Double? {
        val lngHour = lng / 15.0
        val anchorHour = if (event == SolarEvent.SUNRISE) 6.0 else 18.0
        val t = dayOfYear + (anchorHour - lngHour) / 24.0
        val meanAnomaly = 0.9856 * t - 3.289
        val trueLongitude =
            normalize360(
                meanAnomaly +
                    1.916 * sinDeg(meanAnomaly) +
                    0.020 * sinDeg(2.0 * meanAnomaly) +
                    282.634,
            )

        var rightAscension = atanDeg(0.91764 * tanDeg(trueLongitude))
        rightAscension = normalize360(rightAscension)
        rightAscension += floor(trueLongitude / 90.0) * 90.0 - floor(rightAscension / 90.0) * 90.0
        rightAscension /= 15.0

        val sinDeclination = 0.39782 * sinDeg(trueLongitude)
        val cosDeclination = cos(asin(sinDeclination))
        val cosHour =
            (cosDeg(ZENITH_DEGREES) - sinDeclination * sinDeg(lat)) /
                (cosDeclination * cosDeg(lat))
        if (cosHour > 1.0 || cosHour < -1.0) return null

        var hourAngle = acosDeg(cosHour)
        if (event == SolarEvent.SUNRISE) hourAngle = 360.0 - hourAngle
        hourAngle /= 15.0

        val localMeanTime = hourAngle + rightAscension - 0.06571 * t - 6.622
        return normalize24(localMeanTime - lngHour)
    }

    private fun normalize360(value: Double): Double = ((value % 360.0) + 360.0) % 360.0

    private fun normalize24(value: Double): Double = ((value % 24.0) + 24.0) % 24.0

    private fun sinDeg(degrees: Double): Double = sin(degrees.toRadians())

    private fun cosDeg(degrees: Double): Double = cos(degrees.toRadians())

    private fun tanDeg(degrees: Double): Double = tan(degrees.toRadians())

    private fun acosDeg(value: Double): Double = acos(value).toDegrees()

    private fun atanDeg(value: Double): Double = atan(value).toDegrees()

    private fun Double.toRadians(): Double = this * PI / 180.0

    private fun Double.toDegrees(): Double = this * 180.0 / PI
}
