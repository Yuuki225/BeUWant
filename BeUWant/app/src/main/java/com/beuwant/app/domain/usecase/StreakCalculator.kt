package com.beuwant.app.domain.usecase

import java.time.LocalDate

object StreakCalculator {
    data class Result(val current: Int, val longest: Int)

    /** Called when a qualifying activity happens on [today]. Idempotent within one day. */
    fun onActivity(lastActive: LocalDate?, today: LocalDate, current: Int, longest: Int): Result {
        val next = when {
            lastActive == null -> 1
            lastActive == today -> maxOf(current, 1)
            lastActive == today.minusDays(1) -> current + 1
            lastActive.isAfter(today) -> maxOf(current, 1) // clock moved backwards: do not punish
            else -> 1
        }
        return Result(next, maxOf(longest, next))
    }

    /** The streak to display: it silently reads 0 once a whole day has been missed. */
    fun effective(lastActive: LocalDate?, today: LocalDate, current: Int): Int = when {
        lastActive == null -> 0
        lastActive == today || lastActive == today.minusDays(1) || lastActive.isAfter(today) -> current
        else -> 0
    }
}
