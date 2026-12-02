package com.beuwant.app.domain.usecase

import com.beuwant.app.data.local.entity.XpActivityType

object XpRules {
    fun xpFor(type: XpActivityType): Int = when (type) {
        XpActivityType.SCHEDULE -> 20
        XpActivityType.TASK -> 25
        XpActivityType.FOCUS_SESSION -> 15
        XpActivityType.DAILY_COMPLETE -> 50
    }
}
