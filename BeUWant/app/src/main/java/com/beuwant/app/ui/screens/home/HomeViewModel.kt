package com.beuwant.app.ui.screens.home

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beuwant.app.AppContainer
import com.beuwant.app.data.local.entity.ScheduleRow
import com.beuwant.app.data.local.entity.ScheduleStatus
import com.beuwant.app.data.local.entity.TaskRow
import com.beuwant.app.data.local.entity.TaskStatus
import com.beuwant.app.domain.usecase.LevelCalculator
import com.beuwant.app.domain.usecase.StreakCalculator
import com.beuwant.app.util.todayFlow
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class HomeState(
    val loaded: Boolean = false,
    val today: LocalDate = LocalDate.now(),
    val username: String = "",
    val level: Int = 1,
    val xpInto: Int = 0,
    val xpForNext: Int = 100,
    val totalXp: Int = 0,
    val streak: Int = 0,
    val schedules: List<ScheduleRow> = emptyList(),
    val doneCount: Int = 0,
    val nextScheduleId: Long? = null,
    val tasks: List<TaskRow> = emptyList(),
    val focusSeconds: Int = 0,
    val focusSessions: Int = 0,
)

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(private val c: AppContainer) : ViewModel() {

    val state: StateFlow<HomeState> = todayFlow().flatMapLatest { day ->
        val since = day.atStartOfDay()
        combine(
            c.gamification.profile,
            c.schedules.observeRows(day, day),
            c.tasks.observeOpenRows(5),
            c.focus.observeSecondsSince(since),
            c.focus.observeCountSince(since),
        ) { profile, schedules, tasks, seconds, sessions ->
            val progress = LevelCalculator.progressFor(profile.totalXP)
            val nowTime = LocalTime.now()
            HomeState(
                loaded = true,
                today = day,
                username = profile.username,
                level = progress.level,
                xpInto = progress.xpIntoLevel,
                xpForNext = progress.xpForNextLevel,
                totalXp = profile.totalXP,
                streak = StreakCalculator.effective(profile.lastActiveDate, day, profile.currentStreak),
                schedules = schedules,
                doneCount = schedules.count { it.schedule.status == ScheduleStatus.COMPLETED },
                nextScheduleId = schedules.firstOrNull {
                    it.schedule.status == ScheduleStatus.PENDING && it.schedule.endTime.isAfter(nowTime)
                }?.schedule?.id,
                tasks = tasks,
                focusSeconds = seconds,
                focusSessions = sessions,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeState())

    fun toggleSchedule(row: ScheduleRow) {
        viewModelScope.launch {
            c.schedules.setCompleted(row.schedule, row.schedule.status != ScheduleStatus.COMPLETED)
        }
    }

    fun toggleTask(row: TaskRow) {
        viewModelScope.launch {
            c.tasks.setStatus(row.task, if (row.task.status == TaskStatus.DONE) TaskStatus.TODO else TaskStatus.DONE)
        }
    }
}
