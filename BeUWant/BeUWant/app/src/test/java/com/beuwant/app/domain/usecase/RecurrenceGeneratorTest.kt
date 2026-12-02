package com.beuwant.app.domain.usecase

import com.beuwant.app.data.local.entity.RecurrenceType
import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecurrenceGeneratorTest {
    private val monday = LocalDate.of(2026, 11, 30) // a Monday

    @Test fun noneProducesNothing() {
        assertTrue(RecurrenceGenerator.dates(monday, RecurrenceType.NONE, 0, monday, monday.plusDays(30)).isEmpty())
    }

    @Test fun dailyIncludesEveryDayInclusive() {
        val d = RecurrenceGenerator.dates(monday, RecurrenceType.DAILY, 0, monday, monday.plusDays(6))
        assertEquals(7, d.size)
        assertEquals(monday, d.first())
    }

    @Test fun weeklyRepeatsOnAnchorWeekday() {
        val d = RecurrenceGenerator.dates(monday, RecurrenceType.WEEKLY, 0, monday, monday.plusDays(27))
        assertEquals(4, d.size)
        assertTrue(d.all { it.dayOfWeek == DayOfWeek.MONDAY })
    }

    @Test fun specificDaysUseMask() {
        val mask = RecurrenceGenerator.bit(DayOfWeek.TUESDAY) or RecurrenceGenerator.bit(DayOfWeek.FRIDAY)
        val d = RecurrenceGenerator.dates(monday, RecurrenceType.DAYS, mask, monday, monday.plusDays(13))
        assertEquals(4, d.size)
        assertTrue(d.all { it.dayOfWeek == DayOfWeek.TUESDAY || it.dayOfWeek == DayOfWeek.FRIDAY })
    }

    @Test fun extendingFromAfterLastDateNeverOverlaps() {
        val first = RecurrenceGenerator.dates(monday, RecurrenceType.DAILY, 0, monday, monday.plusDays(10))
        val more = RecurrenceGenerator.dates(monday, RecurrenceType.DAILY, 0, first.last().plusDays(1), monday.plusDays(20))
        assertTrue((first + more).toSet().size == (first + more).size)
    }

    @Test fun emptyWhenRangeIsReversed() {
        assertTrue(RecurrenceGenerator.dates(monday, RecurrenceType.DAILY, 0, monday.plusDays(2), monday).isEmpty())
    }
}
