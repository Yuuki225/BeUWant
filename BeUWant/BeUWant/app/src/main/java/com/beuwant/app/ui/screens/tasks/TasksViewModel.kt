package com.beuwant.app.ui.screens.tasks

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beuwant.app.AppContainer
import com.beuwant.app.data.local.entity.TaskPriority
import com.beuwant.app.data.local.entity.TaskRow
import com.beuwant.app.data.local.entity.TaskStatus
import com.beuwant.app.util.todayFlow
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class DateRange(val label: String) { ALL("Any date"), TODAY("Today"), WEEK("This week"), OVERDUE("Overdue") }
enum class TaskSort(val label: String) { DEADLINE("Deadline"), PRIORITY("Priority"), NEWEST("Newest") }

@Immutable
data class TaskFilter(
    val status: TaskStatus? = null,
    val range: DateRange = DateRange.ALL,
    val sort: TaskSort = TaskSort.DEADLINE,
)

@Immutable
data class TasksState(
    val loaded: Boolean = false,
    val today: LocalDate = LocalDate.now(),
    val filter: TaskFilter = TaskFilter(),
    val tasks: List<TaskRow> = emptyList(),
    val plannedOn: Map<Long, LocalDate> = emptyMap(),
    val totalCount: Int = 0,
)

@OptIn(ExperimentalCoroutinesApi::class)
class TasksViewModel(private val c: AppContainer) : ViewModel() {
    private val filter = MutableStateFlow(TaskFilter())

    val state: StateFlow<TasksState> = todayFlow().flatMapLatest { today ->
        combine(c.tasks.observeRows(), filter, c.schedules.observeTaskLinks(today)) { rows, f, links ->
            TasksState(
                loaded = true,
                today = today,
                filter = f,
                tasks = applyFilter(rows, f, today),
                plannedOn = links.associate { it.taskId to it.nextDate },
                totalCount = rows.size,
            )
        }
    }.flowOn(Dispatchers.Default) // filtering and sorting stay off the main thread
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TasksState())

    fun setStatus(status: TaskStatus?) { filter.value = filter.value.copy(status = status) }
    fun setRange(range: DateRange) { filter.value = filter.value.copy(range = range) }
    fun setSort(sort: TaskSort) { filter.value = filter.value.copy(sort = sort) }

    fun toggle(row: TaskRow) {
        viewModelScope.launch {
            c.tasks.setStatus(row.task, if (row.task.status == TaskStatus.DONE) TaskStatus.TODO else TaskStatus.DONE)
        }
    }

    private fun applyFilter(rows: List<TaskRow>, f: TaskFilter, today: LocalDate): List<TaskRow> {
        val weekEnd = today.plusDays(6)
        val filtered = rows.filter { r ->
            val t = r.task
            (f.status == null || t.status == f.status) && when (f.range) {
                DateRange.ALL -> true
                DateRange.TODAY -> t.deadline == today
                DateRange.WEEK -> t.deadline != null && !t.deadline.isBefore(today) && !t.deadline.isAfter(weekEnd)
                DateRange.OVERDUE -> t.deadline != null && t.deadline.isBefore(today) && t.status != TaskStatus.DONE
            }
        }
        val byDeadline = compareBy<TaskRow> { it.task.deadline?.toEpochDay() ?: Long.MAX_VALUE }
        val byPriority = compareBy<TaskRow> { priorityRank(it.task.priority) }
        val comparator: Comparator<TaskRow> = when (f.sort) {
            TaskSort.DEADLINE -> byDeadline.then(byPriority)
            TaskSort.PRIORITY -> byPriority.then(byDeadline)
            TaskSort.NEWEST -> compareByDescending { it.task.createdAt }
        }
        // Finished tasks always sink to the bottom.
        return filtered.sortedWith(compareBy<TaskRow> { it.task.status == TaskStatus.DONE }.then(comparator))
    }

    private fun priorityRank(p: TaskPriority) = when (p) { TaskPriority.HIGH -> 0; TaskPriority.MEDIUM -> 1; TaskPriority.LOW -> 2 }
}
