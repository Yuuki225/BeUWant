package com.beuwant.app.ui.screens.tasks

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beuwant.app.AppContainer
import com.beuwant.app.data.local.entity.Category
import com.beuwant.app.data.local.entity.Task
import com.beuwant.app.data.local.entity.TaskPriority
import com.beuwant.app.data.local.entity.TaskStatus
import java.time.LocalDate
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TaskForm(
    val title: String = "",
    val description: String = "",
    val categoryId: Long? = null,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val status: TaskStatus = TaskStatus.TODO,
    val deadline: LocalDate? = null,
)

class TaskFormViewModel(private val c: AppContainer, private val id: Long) : ViewModel() {
    var form by mutableStateOf(TaskForm())
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var finished by mutableStateOf(false)
        private set
    var loading by mutableStateOf(id > 0)
        private set

    val isEdit = id > 0
    private var original: Task? = null

    val categories: StateFlow<List<Category>> =
        c.categories.categories.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            if (id > 0) {
                val t = c.tasks.get(id)
                if (t == null) { finished = true; return@launch }
                original = t
                form = TaskForm(t.title, t.description, t.categoryId, t.priority, t.status, t.deadline)
                loading = false
            } else {
                form = form.copy(categoryId = c.categories.categories.first().firstOrNull()?.id)
            }
        }
    }

    fun update(block: TaskForm.() -> TaskForm) { form = form.block(); error = null }

    fun addCategory(name: String, colorHex: String) {
        if (name.isBlank()) return
        viewModelScope.launch { form = form.copy(categoryId = c.categories.addCustom(name, colorHex)) }
    }

    fun save() {
        val f = form
        val categoryId = f.categoryId
        if (f.title.isBlank()) { error = "Please enter a title."; return }
        if (categoryId == null) { error = "Pick a category."; return }
        viewModelScope.launch {
            runCatching {
                val base = original
                if (base == null) {
                    c.tasks.create(
                        Task(
                            title = f.title.trim(), description = f.description.trim(), categoryId = categoryId,
                            deadline = f.deadline, priority = f.priority, status = TaskStatus.TODO,
                        ),
                    )
                } else {
                    c.tasks.update(
                        base.copy(
                            title = f.title.trim(), description = f.description.trim(), categoryId = categoryId,
                            deadline = f.deadline, priority = f.priority,
                        ),
                    )
                    // Status goes through the ledger-aware path so XP is granted exactly once.
                    if (f.status != base.status) c.tasks.setStatus(base.copy(title = f.title.trim()), f.status)
                }
            }.onSuccess { finished = true }
                .onFailure { error = "Could not save. Please try again." }
        }
    }

    fun delete() {
        val t = original ?: return
        viewModelScope.launch {
            runCatching { c.tasks.delete(t) }
                .onSuccess { finished = true }
                .onFailure { error = "Could not delete. Please try again." }
        }
    }
}
