package com.beuwant.app.ui.screens.tasks

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.beuwant.app.data.local.entity.TaskStatus
import com.beuwant.app.ui.appViewModel
import com.beuwant.app.ui.components.*

@Composable
fun TasksScreen(onAdd: () -> Unit, onEdit: (Long) -> Unit) {
    val vm = appViewModel { TasksViewModel(it) }
    val state by vm.state.collectAsStateWithLifecycle()
    var sortMenu by remember { mutableStateOf(false) }

    if (!state.loaded) {
        LoadingBox(Modifier.fillMaxSize())
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "title") {
            ScreenTitle("Tasks", subtitle = "${state.tasks.size} shown") {
                Box {
                    TextButton(onClick = { sortMenu = true }) { Text("Sort: ${state.filter.sort.label}") }
                    DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                        TaskSort.entries.forEach { s ->
                            DropdownMenuItem(text = { Text(s.label) }, onClick = { sortMenu = false; vm.setSort(s) })
                        }
                    }
                }
                IconButton(onClick = onAdd) { Icon(Icons.Rounded.Add, contentDescription = "Add task") }
            }
        }
        item(key = "status-filter") {
            ChipRow(
                options = listOf<TaskStatus?>(null) + TaskStatus.entries,
                selected = state.filter.status,
                label = { when (it) { null -> "All"; TaskStatus.TODO -> "To do"; TaskStatus.IN_PROGRESS -> "In progress"; TaskStatus.DONE -> "Done" } },
                onSelect = vm::setStatus,
            )
        }
        item(key = "date-filter") {
            ChipRow(options = DateRange.entries, selected = state.filter.range, label = { it.label }, onSelect = vm::setRange)
        }

        if (state.tasks.isEmpty()) {
            item(key = "empty") {
                AppCard {
                    if (state.totalCount == 0) {
                        EmptyState("No tasks yet", "Add assignments and goals, then tick them off for XP.", actionText = "Add task", onAction = onAdd)
                    } else {
                        EmptyState("Nothing matches", "Try a different filter.")
                    }
                }
            }
        } else {
            items(state.tasks, key = { it.task.id }) { row ->
                TaskItemCard(
                    row = row,
                    today = state.today,
                    plannedOn = state.plannedOn[row.task.id],
                    onToggle = { vm.toggle(row) },
                    onClick = { onEdit(row.task.id) },
                )
            }
        }
    }
}
