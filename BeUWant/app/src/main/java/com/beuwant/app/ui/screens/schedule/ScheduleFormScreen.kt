package com.beuwant.app.ui.screens.schedule

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.beuwant.app.data.local.entity.Category
import com.beuwant.app.data.local.entity.RecurrenceType
import com.beuwant.app.domain.usecase.RecurrenceGenerator
import com.beuwant.app.ui.appViewModel
import com.beuwant.app.ui.components.*
import com.beuwant.app.ui.theme.PrimaryTeal
import com.beuwant.app.ui.theme.SecondaryTangerine
import com.beuwant.app.util.hm
import com.beuwant.app.util.long
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun ScheduleFormScreen(id: Long, date: LocalDate?, taskId: Long, onBack: () -> Unit) {
    val vm = appViewModel(key = "schedule-form-$id-$date-$taskId") { ScheduleFormViewModel(it, id, date, taskId) }
    val categories by vm.categories.collectAsStateWithLifecycle()
    val openTasks by vm.openTasks.collectAsStateWithLifecycle()
    val pickers = rememberPickers()
    val gate = rememberNotificationGate()
    var confirmDelete by remember { mutableStateOf(false) }
    val f = vm.form

    LaunchedEffect(vm.finished) { if (vm.finished) onBack() }

    Column(Modifier.fillMaxSize().imePadding()) {
        BackHeader(
            title = if (vm.isEdit) "Edit schedule" else "New schedule",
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
            CategorySelector(categories, f.categoryId, onSelect = { id -> vm.update { copy(categoryId = id) } }, onAdd = vm::addCategory)

            FormLabel("When")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { pickers.date(f.date) { d -> vm.update { copy(date = d) } } }, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(2f)) {
                    Text(f.date.long().substringBeforeLast(' '), maxLines = 1)
                }
                OutlinedButton(onClick = { pickers.time(f.start) { t -> vm.update { copy(start = t) } } }, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f)) { Text(f.start.hm()) }
                OutlinedButton(onClick = { pickers.time(f.end) { t -> vm.update { copy(end = t) } } }, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f)) { Text(f.end.hm()) }
            }

            if (!vm.isEdit) {
                FormLabel("Repeat")
                ChipRow(
                    options = RecurrenceType.entries,
                    selected = f.recurrence,
                    label = { when (it) { RecurrenceType.NONE -> "Never"; RecurrenceType.DAILY -> "Daily"; RecurrenceType.WEEKLY -> "Weekly"; RecurrenceType.DAYS -> "Specific days" } },
                    onSelect = { r -> vm.update { copy(recurrence = r) } },
                )
                if (f.recurrence == RecurrenceType.DAYS) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DayOfWeek.entries.forEach { day ->
                            val on = RecurrenceGenerator.hasDay(f.days, day)
                            Box(
                                Modifier.weight(1f).clip(CircleShape)
                                    .background(if (on) PrimaryTeal else MaterialTheme.colorScheme.primaryContainer)
                                    .clickable { vm.update { copy(days = days xor RecurrenceGenerator.bit(day)) } }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    day.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                                    color = if (on) Color.White else PrimaryTeal,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                }
                if (f.recurrence != RecurrenceType.NONE) {
                    Text(
                        "Occurrences are created for the next 12 weeks and extended automatically.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else if (vm.isSeries) {
                Text(
                    "This is part of a repeating schedule. Changes apply to this occurrence only.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            FormLabel("Reminder")
            ChipRow(
                options = listOf(-1, 0, 5, 15, 30, 60),
                selected = f.reminderMinutes,
                label = { when (it) { -1 -> "None"; 0 -> "At start"; else -> "$it min before" } },
                onSelect = { m -> vm.update { copy(reminderMinutes = m) } },
            )

            if (openTasks.isNotEmpty() || f.taskId != null) {
                FormLabel("Linked task (optional)")
                ChipRow(
                    options = listOf<Long?>(null) + openTasks.map { it.id },
                    selected = f.taskId,
                    label = { id -> if (id == null) "None" else openTasks.firstOrNull { it.id == id }?.title?.take(24) ?: "Linked task" },
                    onSelect = { id -> vm.update { copy(taskId = id) } },
                )
            }

            vm.error?.let { Text(it, color = SecondaryTangerine, style = MaterialTheme.typography.bodyMedium) }
            Spacer(Modifier.height(4.dp))
        }

        Button(
            onClick = { if (f.reminderMinutes >= 0) gate.ask { vm.save() } else vm.save() },
            modifier = Modifier.fillMaxWidth().padding(ScreenPadding).height(52.dp),
            shape = RoundedCornerShape(16.dp),
        ) { Text(if (vm.isEdit) "Save changes" else "Create schedule", style = MaterialTheme.typography.titleMedium) }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete schedule?") },
            text = { Text(if (vm.isSeries) "This schedule repeats. Delete only this one, or this and all following?" else "This cannot be undone.") },
            confirmButton = {
                if (vm.isSeries) {
                    TextButton(onClick = { confirmDelete = false; vm.delete(allFuture = true) }) { Text("This & following", color = SecondaryTangerine) }
                } else {
                    TextButton(onClick = { confirmDelete = false; vm.delete(allFuture = false) }) { Text("Delete", color = SecondaryTangerine) }
                }
            },
            dismissButton = {
                Row {
                    if (vm.isSeries) TextButton(onClick = { confirmDelete = false; vm.delete(allFuture = false) }) { Text("Only this") }
                    TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
                }
            },
        )
    }
}

private val categoryPalette = listOf("#147D64", "#F07845", "#F2B84B", "#80D6BD", "#78BCE8", "#9B8AE6")

/** Category chips plus a "New" chip that opens a small name + colour dialog. */
@Composable
fun CategorySelector(categories: List<Category>, selectedId: Long?, onSelect: (Long) -> Unit, onAdd: (String, String) -> Unit) {
    var showDialog by remember { mutableStateOf(false) }
    ChipRow(
        options = categories.map { it.id } + (-1L),
        selected = selectedId,
        label = { id -> if (id == -1L) "+ New" else categories.firstOrNull { it.id == id }?.name ?: "" },
        onSelect = { id -> if (id == -1L) showDialog = true else onSelect(id) },
    )
    if (showDialog) {
        var name by remember { mutableStateOf("") }
        var color by remember { mutableStateOf(categoryPalette.first()) }
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("New category") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AppTextField(name, { name = it.take(24) }, "Name")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        categoryPalette.forEach { hex ->
                            Box(
                                Modifier.size(if (hex == color) 36.dp else 30.dp).clip(CircleShape)
                                    .background(rememberHexColor(hex)).clickable { color = hex },
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(enabled = name.isNotBlank(), onClick = { onAdd(name, color); showDialog = false }) { Text("Add") } },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } },
        )
    }
}
