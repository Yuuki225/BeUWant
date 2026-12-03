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
import kotlinx.coroutines.CancellationException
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
    var saving by mutableStateOf(false)
        private set

    val isEdit = id > 0
    private var original: Task? = null

    val categories: StateFlow<List<Category>> =
        c.categories.categories.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            try {
                if (id > 0) {
                    val task = c.tasks.get(id)
                    if (task == null) {
                        finished = true
                        return@launch
                    }
                    original = task
                    form = TaskForm(
                        title = task.title,
                        description = task.description,
                        categoryId = task.categoryId,
                        priority = task.priority,
                        status = task.status,
                        deadline = task.deadline,
                    )
                } else {
                    // Read the current Room value, not the StateFlow's temporary empty initial value.
                    val availableCategories = c.categories.categories.first()
                    form = form.copy(categoryId = availableCategories.firstOrNull()?.id)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                error = "Could not load task data. Please try again."
            } finally {
                loading = false
            }
        }
    }

    fun update(block: TaskForm.() -> TaskForm) {
        if (saving || finished) return
        form = form.block()
        error = null
    }

    fun addCategory(name: String, colorHex: String) {
        if (name.isBlank() || saving || finished) return
        viewModelScope.launch {
            try {
                val newCategoryId = c.categories.addCustom(name, colorHex)
                form = form.copy(categoryId = newCategoryId)
                error = null
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                error = "Could not add category. Please try again."
            }
        }
    }

    fun save() {
        if (saving || finished || loading) return

        val snapshot = form
        val categoryId = snapshot.categoryId
        val title = snapshot.title.trim()

        if (title.isBlank()) {
            error = "Please enter a title."
            return
        }
        if (categoryId == null) {
            error = "Pick a category."
            return
        }

        saving = true
        error = null
        viewModelScope.launch {
            try {
                val base = original
                if (base == null) {
                    c.tasks.create(
                        Task(
                            title = title,
                            description = snapshot.description.trim(),
                            categoryId = categoryId,
                            deadline = snapshot.deadline,
                            priority = snapshot.priority,
                            status = TaskStatus.TODO,
                        ),
                    )
                } else {
                    // Reuse the same fully updated entity for both writes. This prevents a
                    // status change from overwriting edited description/category/deadline.
                    val updatedTask = base.copy(
                        title = title,
                        description = snapshot.description.trim(),
                        categoryId = categoryId,
                        deadline = snapshot.deadline,
                        priority = snapshot.priority,
                    )
                    c.tasks.update(updatedTask)
                    // Status changes use the ledger-aware path; ordinary edits never grant XP.
                    if (snapshot.status != base.status) {
                        c.tasks.setStatus(updatedTask, snapshot.status)
                    }
                }
                finished = true
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                error = "Could not save. Please try again."
            } finally {
                saving = false
            }
        }
    }

    fun delete() {
        if (saving || finished || !isEdit) return
        val task = original ?: return

        saving = true
        error = null
        viewModelScope.launch {
            try {
                c.tasks.delete(task)
                finished = true
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                error = "Could not delete. Please try again."
            } finally {
                saving = false
            }
        }
    }
}
