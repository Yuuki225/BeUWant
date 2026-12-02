package com.beuwant.app.ui.screens.schedule

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beuwant.app.AppContainer
import com.beuwant.app.data.local.entity.ScheduleRow
import com.beuwant.app.data.local.entity.ScheduleStatus
import com.beuwant.app.util.weekStart
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class ScheduleState(
    val loaded: Boolean = false,
    val selected: LocalDate = LocalDate.now(),
    val weekStart: LocalDate = LocalDate.now().weekStart(),
    val weekMode: Boolean = false,
    val byDay: Map<LocalDate, List<ScheduleRow>> = emptyMap(),
)

@OptIn(ExperimentalCoroutinesApi::class)
class ScheduleViewModel(private val c: AppContainer) : ViewModel() {
    private val selected = MutableStateFlow(LocalDate.now())
    private val weekMode = MutableStateFlow(false)

    // One query per visible week. Moving between days of the same week never hits the database again.
    private val weekRows = selected.map { it.weekStart() }.distinctUntilChanged().flatMapLatest { ws ->
        c.schedules.observeRows(ws, ws.plusDays(6)).map { rows -> ws to rows.groupBy { it.schedule.date } }
    }

    val state: StateFlow<ScheduleState> = combine(selected, weekMode, weekRows) { sel, mode, (ws, byDay) ->
        ScheduleState(loaded = true, selected = sel, weekStart = ws, weekMode = mode, byDay = byDay)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ScheduleState())

    fun select(date: LocalDate) { selected.value = date }
    fun shiftWeek(weeks: Long) { selected.value = selected.value.plusWeeks(weeks) }
    fun goToday() { selected.value = LocalDate.now() }
    fun setWeekMode(enabled: Boolean) { weekMode.value = enabled }

    fun toggle(row: ScheduleRow) {
        viewModelScope.launch {
            c.schedules.setCompleted(row.schedule, row.schedule.status != ScheduleStatus.COMPLETED)
        }
    }
}
