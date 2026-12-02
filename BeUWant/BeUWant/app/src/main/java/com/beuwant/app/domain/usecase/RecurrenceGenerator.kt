package com.beuwant.app.domain.usecase

import com.beuwant.app.data.local.entity.RecurrenceType
import java.time.DayOfWeek
import java.time.LocalDate

object RecurrenceGenerator {
    const val HORIZON_DAYS = 84L        // occurrences are generated 12 weeks ahead
    const val EXTEND_WHEN_WITHIN = 28L  // top up once the last occurrence is < 4 weeks away

    fun bit(day: DayOfWeek): Int = 1 shl (day.value - 1)
    fun hasDay(mask: Int, day: DayOfWeek): Boolean = mask and bit(day) != 0

    /**
     * Dates in [from, until] (inclusive) on which the series occurs.
     * [anchor] is the series' first date; WEEKLY repeats on the anchor's weekday.
     */
    fun dates(
        anchor: LocalDate,
        type: RecurrenceType,
        daysMask: Int,
        from: LocalDate,
        until: LocalDate,
    ): List<LocalDate> {
        if (type == RecurrenceType.NONE || until.isBefore(from)) return emptyList()
        val out = ArrayList<LocalDate>()
        var d = from
        while (!d.isAfter(until)) {
            val hit = when (type) {
                RecurrenceType.DAILY -> true
                RecurrenceType.WEEKLY -> d.dayOfWeek == anchor.dayOfWeek
                RecurrenceType.DAYS -> hasDay(daysMask, d.dayOfWeek)
                RecurrenceType.NONE -> false
            }
            if (hit) out.add(d)
            d = d.plusDays(1)
        }
        return out
    }
}
