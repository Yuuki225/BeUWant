package com.beuwant.app.domain.usecase

/**
 * Pure, side-effect-free level math (easy to unit test).
 * XP needed to advance from level L to L+1 is 100 + (L - 1) * 50, counted per level.
 */
object LevelCalculator {
    data class Progress(val level: Int, val xpIntoLevel: Int, val xpForNextLevel: Int)

    fun xpRequiredForNextLevel(level: Int): Int {
        require(level >= 1) { "Level must be >= 1" }
        return 100 + (level - 1) * 50
    }

    fun progressFor(totalXp: Int): Progress {
        require(totalXp >= 0) { "XP cannot be negative" }
        var level = 1
        var remaining = totalXp
        while (remaining >= xpRequiredForNextLevel(level)) {
            remaining -= xpRequiredForNextLevel(level)
            level++
        }
        return Progress(level, remaining, xpRequiredForNextLevel(level))
    }
}
