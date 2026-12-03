package com.beuwant.app.ui.screens.tasks

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.beuwant.app.data.local.entity.TaskPriority
import com.beuwant.app.data.local.entity.TaskStatus
import com.beuwant.app.ui.appViewModel
import com.beuwant.app.ui.components.*
import com.beuwant.app.ui.screens.schedule.CategorySelector
import com.beuwant.app.ui.theme.SecondaryTangerine
import com.beuwant.app.util.long
import java.time.LocalDate

@Composable
fun TaskFormScreen(id: Long, onBack: () -> Unit, onPlan: (Long) -> Unit) {
    val vm = appViewModel(key = "task-form-$id") { TaskFormViewModel(it, id) }
    val categories by vm.categories.collectAsStateWithLifecycle()
    val pickers = rememberPickers()
    var confirmDelete by remember { mutableStateOf(false) }
    val f = vm.form

    LaunchedEffect(vm.finished) { if (vm.finished) onBack() }

    Column(Modifier.fillMaxSize().imePadding()) {
        BackHeader(
            title = if (vm.isEdit) "Edit task" else "New task",
            onBack = onBack,
            trailing = { if (vm.isEdit) TextButton(onClick = { confirmDelete = true }) { Text("Delete", color = SecondaryTangerine) } },
        )
        if (vm.loading) { LoadingBox(); return@Column }

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            AppTextField(f.title, { v -> vm.update { copy(title = v.take(80)) } }, "Title", isError = vm.error != null && f.title.isBlank())
            AppTextField(f.description, { v -> vm.update { copy(description = v.take(500)) } }, "Description (optional)", singleLine = false, minLines = 2)

            FormLabel("Category")
            CategorySelector(categories, f.categoryId, onSelect = { cid -> vm.update { copy(categoryId = cid) } }, onAdd = vm::addCategory)

            FormLabel("Priority")
            ChipRow(
                options = TaskPriority.entries, selected = f.priority,
                label = { it.name.lowercase().replaceFirstChar(Char::uppercase) },
                onSelect = { p -> vm.update { copy(priority = p) } },
            )

            if (vm.isEdit) {
                FormLabel("Status")
                ChipRow(
                    options = TaskStatus.entries, selected = f.status,
                    label = { when (it) { TaskStatus.TODO -> "To do"; TaskStatus.IN_PROGRESS -> "In progress"; TaskStatus.DONE -> "Done" } },
                    onSelect = { s -> vm.update { copy(status = s) } },
                )
            }

            FormLabel("Deadline")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { pickers.date(f.deadline ?: LocalDate.now()) { d -> vm.update { copy(deadline = d) } } },
                    shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f),
                ) { Text(f.deadline?.long() ?: "No deadline", maxLines = 1) }
                if (f.deadline != null) TextButton(onClick = { vm.update { copy(deadline = null) } }) { Text("Clear") }
            }

            if (vm.isEdit) {
                OutlinedButton(onClick = { onPlan(id) }, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("Plan this task in the schedule")
                }
            }

            vm.error?.let { Text(it, color = SecondaryTangerine, style = MaterialTheme.typography.bodyMedium) }
            Spacer(Modifier.height(4.dp))
        }

        Button(
            onClick = vm::save,
            enabled = !vm.saving && !vm.loading,
            modifier = Modifier.fillMaxWidth().padding(ScreenPadding).height(52.dp),
            shape = RoundedCornerShape(16.dp),
        ) {
            Text(
                when {
                    vm.saving -> "Saving..."
                    vm.isEdit -> "Save changes"
                    else -> "Create task"
                },
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete task?") },
            text = { Text("Linked schedules stay, but lose the link. This cannot be undone.") },
            confirmButton = { TextButton(onClick = { confirmDelete = false; vm.delete() }) { Text("Delete", color = SecondaryTangerine) } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}
