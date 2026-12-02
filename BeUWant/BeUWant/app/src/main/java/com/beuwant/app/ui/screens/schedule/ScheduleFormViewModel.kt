package com.beuwant.app.ui.screens.schedule

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beuwant.app.AppContainer
import com.beuwant.app.data.local.entity.Category
import com.beuwant.app.data.local.entity.RecurrenceType
import com.beuwant.app.data.local.entity.Schedule
import com.beuwant.app.data.local.entity.TaskTitle
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

data class ScheduleForm(
    val title: String = "",
    val description: String = "",
    val categoryId: Long? = null,
    val taskId: Long? = null,
    val date: LocalDate = LocalDate.now(),
    val start: LocalTime = LocalTime.now().plusHours(1).withMinute(0).withSecond(0).withNano(0),
    val end: LocalTime = LocalTime.now().plusHours(2).withMinute(0).withSecond(0).withNano(0),
    val recurrence: RecurrenceType = RecurrenceType.NONE,
    val days: Int = 0,
    val reminderMinutes: Int = -1,
)

class ScheduleFormViewModel(
    private val c: AppContainer,
    private val id: Long,
    initialDate: LocalDate?,
    presetTaskId: Long,
) : ViewModel() {

    var form by mutableStateOf(
        ScheduleForm(date = initialDate ?: LocalDate.now(), taskId = presetTaskId.takeIf { it > 0 }),
    )
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var finished by mutableStateOf(false)
        private set
    var loading by mutableStateOf(id > 0)
        private set

    val isEdit = id > 0
    private var original: Schedule? = null
    val isSeries: Boolean get() = original?.seriesId != null

    val categories: StateFlow<List<Category>> =
        c.categories.categories.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val openTasks: StateFlow<List<TaskTitle>> =
        c.tasks.observeOpenTitles().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            if (id > 0) {
                val s = c.schedules.get(id)
                if (s == null) { finished = true; return@launch }
                original = s
                form = ScheduleForm(
                    title = s.title, description = s.description, categoryId = s.categoryId, taskId = s.taskId,
                    date = s.date, start = s.startTime, end = s.endTime,
                    recurrence = s.recurrenceType, days = s.recurrenceDays, reminderMinutes = s.reminderMinutes,
                )
                loading = false
            } else if (form.categoryId == null) {
                form = form.copy(categoryId = c.categories.categories.first().firstOrNull()?.id)
            }
        }
    }

    fun update(block: ScheduleForm.() -> ScheduleForm) { form = form.block(); error = null }

    fun addCategory(name: String, colorHex: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val newId = c.categories.addCustom(name, colorHex)
            form = form.copy(categoryId = newId)
        }
    }

    fun save() {
        val f = form
        val categoryId = f.categoryId
        when {
            f.title.isBlank() -> { error = "Please enter a title."; return }
            !f.end.isAfter(f.start) -> { error = "End time must be after the start time."; return }
            f.recurrence == RecurrenceType.DAYS && f.days == 0 -> { error = "Pick at least one weekday."; return }
            categoryId == null -> { error = "Pick a category."; return }
        }
        viewModelScope.launch {
            runCatching {
                val base = original
                if (base == null) {
                    c.schedules.create(
                        Schedule(
                            title = f.title.trim(), description = f.description.trim(), categoryId = categoryId!!,
                            taskId = f.taskId, date = f.date, startTime = f.start, endTime = f.end,
                            recurrenceType = f.recurrence, recurrenceDays = f.days, reminderMinutes = f.reminderMinutes,
                            createdAt = LocalDateTime.now(),
                        ),
                    )
                } else {
                    c.schedules.update(
                        base.copy(
                            title = f.title.trim(), description = f.description.trim(), categoryId = categoryId!!,
                            taskId = f.taskId, date = f.date, startTime = f.start, endTime = f.end,
                            reminderMinutes = f.reminderMinutes,
                        ),
                    )
                }
            }.onSuccess { finished = true }
                .onFailure { error = "Could not save. Please try again." }
        }
    }

    fun delete(allFuture: Boolean) {
        val s = original ?: return
        viewModelScope.launch {
            runCatching { c.schedules.delete(s, allFuture) }
                .onSuccess { finished = true }
                .onFailure { error = "Could not delete. Please try again." }
        }
    }
}
