package com.leclaude.tableurplus.ui.format

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class DatesTest {

    private fun style(date: String, now: String) = Dates.style(LocalDateTime.parse(date), LocalDateTime.parse(now))

    @Test
    fun `the calendar day counts, not the number of hours`() {
        assertEquals(DateStyle.TODAY, style("2026-12-26T00:01", "2026-12-26T23:59"))
        assertEquals(DateStyle.YESTERDAY, style("2026-12-25T23:59", "2026-12-26T00:01"))
    }

    @Test
    fun `the weekday is enough for less than seven days, even across a new year`() {
        assertEquals(DateStyle.WEEKDAY, style("2026-12-24T12:00", "2026-12-26T08:00"))
        assertEquals(DateStyle.WEEKDAY, style("2026-12-20T12:00", "2026-12-26T08:00"))
        assertEquals(DateStyle.WEEKDAY, style("2026-12-30T12:00", "2027-01-02T08:00"))
    }

    @Test
    fun `older dates give the day, with the year when it is not the current one`() {
        assertEquals(DateStyle.DAY, style("2026-12-19T12:00", "2026-12-26T08:00"))
        assertEquals(DateStyle.DAY_AND_YEAR, style("2026-12-26T12:00", "2027-01-02T08:00"))
    }

    @Test
    fun `a date in the future is given in full`() {
        assertEquals(DateStyle.DAY, style("2026-12-28T12:00", "2026-12-26T08:00"))
    }

    @Test
    fun `the year starts at midnight on the phone's clock`() {
        val paris = TimeZoneContext.System.get("Europe/Paris")
        // 31 décembre 2025 à 23 h 30 UTC : déjà 2026 à Paris.
        val newYear = Instant.parse("2025-12-31T23:30:00Z").toEpochMilliseconds()
        assertEquals("2026-01-01T00:00", Dates.local(Dates.startOfYear(newYear, paris), paris).toString())
        assertEquals("2025-01-01T00:00", Dates.local(Dates.startOfYear(newYear, TimeZone.UTC), TimeZone.UTC).toString())
        assertEquals(Instant.parse("2025-12-31T23:00:00Z").toEpochMilliseconds(), Dates.startOfYear(newYear, paris))
    }

    @Test
    fun `the time is the one of the phone`() {
        assertEquals("2025-12-20T03:06:40", Dates.local(1_766_200_000_000, TimeZone.UTC).toString())
    }
}
