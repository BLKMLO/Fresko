package com.fresko.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class FormatTest {
    private val paris = ZoneId.of("Europe/Paris")
    private val now = at(2026, 12, 26, 9, 0)

    private fun at(y: Int, m: Int, d: Int, h: Int, min: Int) =
        ZonedDateTime.of(y, m, d, h, min, 0, 0, paris).toInstant().toEpochMilli()

    private fun days(millis: Long) = daysSince(millis, now, paris)

    @Test fun `compte en jours de calendrier`() {
        assertEquals("aujourd'hui", days(at(2026, 12, 26, 1, 0)))
        assertEquals("1 j", days(at(2026, 12, 25, 23, 0)))
    }

    @Test fun `reste en jours au-delà d'une semaine`() {
        assertEquals("8 j", days(at(2026, 12, 18, 12, 0)))
        assertEquals("365 j", days(at(2025, 12, 26, 12, 0)))
    }

    @Test fun `date au jour près, sans décalage de fuseau`() {
        val newYork = ZoneId.of("America/New_York")
        val day = LocalDate.of(2026, 12, 24).toEpochDay() * 24 * 3600 * 1000L
        assertEquals("2 j", days(day))
        assertEquals("2 j", daysSince(day, now + 6 * 3600 * 1000L, newYork))
    }

    @Test fun `date future ramenée à aujourd'hui`() {
        assertEquals("aujourd'hui", days(at(2026, 12, 27, 12, 0)))
    }
}
