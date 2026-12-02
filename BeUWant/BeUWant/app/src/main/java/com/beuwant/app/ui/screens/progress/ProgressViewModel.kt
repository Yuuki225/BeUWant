package com.beuwant.app.ui.screens.progress

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beuwant.app.AppContainer
import com.beuwant.app.data.local.entity.CategoryCount
import com.beuwant.app.data.local.entity.DayCount
import com.beuwant.app.data.local.entity.DayStat
import com.beuwant.app.data.local.entity.XpTransaction
import com.beuwant.app.domain.usecase.LevelCalculator
import com.beuwant.app.domain.usecase.StreakCalculator
import com.beuwant.app.util.todayFlow
import com.beuwant.app.util.weekStart
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

@Immutable
data class DayBar(val date: LocalDate, val focusMinutes: Int, val completed: Int)

@Immutable
data class ProgressState(
    val loaded: Boolean = false,
    val level: Int = 1,
    val xpInto: Int = 0,
    val xpForNext: Int = 100,
    val totalXp: Int = 0,
    val streak: Int = 0,
    val longestStreak: Int = 0,
    val tasksDone: Int = 0,
    val schedulesDone: Int = 0,
    val sessions: Int = 0,
    val totalFocusSeconds: Int = 0,
    val week: List<DayBar> = emptyList(),
    val weekFocusMinutes: Int = 0,
    val weekRatePercent: Int? = null,
    val topCategories: List<CategoryCount> = emptyList(),
    val recentXp: List<XpTransaction> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
class ProgressViewModel(c: AppContainer) : ViewModel() {

    val state: StateFlow<ProgressState> = todayFlow().flatMapLatest { today ->
        val ws = today.weekStart()
        val we = ws.plusDays(6)
        val since = ws.atStartOfDay()

        val profileAndXp = combine(c.gamification.profile, c.gamification.recentXp(8)) { p, xp -> p to xp }
        val totals = combine(
            c.tasks.observeDoneCount(), c.schedules.observeCompletedCount(),
            c.focus.observeCount(), c.focus.observeTotalSeconds(),
        ) { t, s, n, secs -> listOf(t, s, n, secs) }
        val weekly = combine(
            c.focus.observeSecondsByDay(since), c.schedules.observeDayStats(ws, we),
            c.tasks.observeDoneByDay(since), c.schedules.observeTopCategories(),
        ) { focus, stats, tasks, cats -> WeekData(focus, stats, tasks, cats) }

        combine(profileAndXp, totals, weekly) { (profile, xp), t, w ->
            val progress = LevelCalculator.progressFor(profile.totalXP)
            val focusByDay = w.focus.associate { it.day to it.cnt }
            val statsByDay = w.stats.associateBy { it.date }
            val tasksByDay = w.tasks.associate { it.day to it.cnt }
            val bars = List(7) { i ->
                val d = ws.plusDays(i.toLong())
                val key = d.toString()
                DayBar(
                    date = d,
                    focusMinutes = (focusByDay[key] ?: 0) / 60,
                    completed = (statsByDay[d]?.done ?: 0) + (tasksByDay[key] ?: 0),
                )
            }
            val planned = w.stats.sumOf { it.total }
            val done = w.stats.sumOf { it.done }
            ProgressState(
                loaded = true,
                level = progress.level, xpInto = progress.xpIntoLevel, xpForNext = progress.xpForNextLevel,
                totalXp = profile.totalXP,
                streak = StreakCalculator.effective(profile.lastActiveDate, today, profile.currentStreak),
                longestStreak = profile.longestStreak,
                tasksDone = t[0], schedulesDone = t[1], sessions = t[2], totalFocusSeconds = t[3],
                week = bars,
                weekFocusMinutes = bars.sumOf { it.focusMinutes },
                weekRatePercent = if (planned == 0) null else done * 100 / planned,
                topCategories = w.cats,
                recentXp = xp,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProgressState())

    private class WeekData(
        val focus: List<DayCount>,
        val stats: List<DayStat>,
        val tasks: List<DayCount>,
        val cats: List<CategoryCount>,
    )
}
