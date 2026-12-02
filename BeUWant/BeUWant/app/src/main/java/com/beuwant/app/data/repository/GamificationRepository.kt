package com.beuwant.app.data.repository

import com.beuwant.app.data.local.dao.UserProfileDao
import com.beuwant.app.data.local.dao.XpTransactionDao
import com.beuwant.app.data.local.entity.UserProfile
import com.beuwant.app.data.local.entity.XpActivityType
import com.beuwant.app.data.local.entity.XpTransaction
import com.beuwant.app.domain.usecase.LevelCalculator
import com.beuwant.app.domain.usecase.StreakCalculator
import com.beuwant.app.domain.usecase.XpRules
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class XpAward(val xp: Int, val newLevel: Int?)

/**
 * The XP ledger is the single place XP is granted. Callers run [awardInTx] inside their own
 * database transaction so the status change and the reward commit (or fail) together.
 */
class GamificationRepository(
    private val profileDao: UserProfileDao,
    private val xpDao: XpTransactionDao,
    private val events: AppEvents,
) {
    val profile: Flow<UserProfile> = profileDao.observe().map { it ?: UserProfile() }
    fun recentXp(limit: Int) = xpDao.observeRecent(limit)

    /** Returns null when this (type, referenceId) was already rewarded: XP can never be granted twice. */
    suspend fun awardInTx(type: XpActivityType, referenceId: Long, today: LocalDate = LocalDate.now()): XpAward? {
        val amount = XpRules.xpFor(type)
        val inserted = xpDao.insert(XpTransaction(activityType = type, referenceId = referenceId, xpAmount = amount))
        if (inserted == -1L) return null

        val p = profileDao.get() ?: UserProfile()
        val newTotal = p.totalXP + amount
        val newLevel = LevelCalculator.progressFor(newTotal).level
        val streak = StreakCalculator.onActivity(p.lastActiveDate, today, p.currentStreak, p.longestStreak)
        profileDao.upsert(
            p.copy(
                totalXP = newTotal,
                currentLevel = newLevel,
                currentStreak = streak.current,
                longestStreak = streak.longest,
                lastActiveDate = today,
            ),
        )
        return XpAward(amount, newLevel.takeIf { it > p.currentLevel })
    }

    /** Call after the transaction has committed. */
    fun publish(awards: List<XpAward?>) {
        val real = awards.filterNotNull()
        if (real.isEmpty()) return
        events.emit(AppEvent.XpGained(real.sumOf { it.xp }, real.mapNotNull { it.newLevel }.maxOrNull()))
    }

    suspend fun setUsername(name: String) {
        val p = profileDao.get() ?: UserProfile()
        profileDao.upsert(p.copy(username = name.trim().ifBlank { "Learner" }.take(24)))
    }
}
