package com.beuwant.app.domain.usecase

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class StreakCalculatorTest {
    private val today = LocalDate.of(2026, 12, 1)

    @Test fun firstActivityStartsStreak() {
        assertEquals(StreakCalculator.Result(1, 1), StreakCalculator.onActivity(null, today, 0, 0))
    }

    @Test fun sameDayDoesNotCountTwice() {
        assertEquals(StreakCalculator.Result(3, 5), StreakCalculator.onActivity(today, today, 3, 5))
    }

    @Test fun consecutiveDayExtends() {
        assertEquals(StreakCalculator.Result(4, 4), StreakCalculator.onActivity(today.minusDays(1), today, 3, 3))
    }

    @Test fun missedDayResetsButKeepsLongest() {
        assertEquals(StreakCalculator.Result(1, 7), StreakCalculator.onActivity(today.minusDays(2), today, 7, 7))
    }

    @Test fun effectiveStreakReadsZeroAfterMissedDay() {
        assertEquals(0, StreakCalculator.effective(today.minusDays(2), today, 6))
        assertEquals(6, StreakCalculator.effective(today.minusDays(1), today, 6))
        assertEquals(6, StreakCalculator.effective(today, today, 6))
        assertEquals(0, StreakCalculator.effective(null, today, 0))
    }
}
