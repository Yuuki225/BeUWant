package com.beuwant.app.domain.usecase

import com.beuwant.app.data.local.entity.XpActivityType
import org.junit.Assert.assertEquals
import org.junit.Test

class XpRulesTest {
    @Test fun rewardsMatchSpec() {
        assertEquals(20, XpRules.xpFor(XpActivityType.SCHEDULE))
        assertEquals(25, XpRules.xpFor(XpActivityType.TASK))
        assertEquals(15, XpRules.xpFor(XpActivityType.FOCUS_SESSION))
        assertEquals(50, XpRules.xpFor(XpActivityType.DAILY_COMPLETE))
    }
}
