package com.beuwant.app.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Test

class LevelCalculatorTest {
    @Test fun requirementFormulaMatchesSpec() {
        assertEquals(100, LevelCalculator.xpRequiredForNextLevel(1))
        assertEquals(150, LevelCalculator.xpRequiredForNextLevel(2))
        assertEquals(300, LevelCalculator.xpRequiredForNextLevel(5))
    }

    @Test fun zeroXpIsLevelOne() {
        assertEquals(LevelCalculator.Progress(1, 0, 100), LevelCalculator.progressFor(0))
    }

    @Test fun exactly100XpReachesLevelTwo() {
        assertEquals(LevelCalculator.Progress(2, 0, 150), LevelCalculator.progressFor(100))
    }

    @Test fun xp249IsStillLevelTwo() {
        assertEquals(LevelCalculator.Progress(2, 149, 150), LevelCalculator.progressFor(249))
    }

    @Test fun xp250ReachesLevelThree() {
        assertEquals(LevelCalculator.Progress(3, 0, 200), LevelCalculator.progressFor(250))
    }
}
