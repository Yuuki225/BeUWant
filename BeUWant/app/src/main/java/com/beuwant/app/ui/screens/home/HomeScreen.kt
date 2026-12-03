package com.beuwant.app.ui.screens.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.beuwant.app.ui.appViewModel
import com.beuwant.app.ui.components.*
import com.beuwant.app.ui.navigation.Destination
import com.beuwant.app.ui.theme.PrimaryTeal
import com.beuwant.app.ui.theme.SecondaryTangerine
import com.beuwant.app.ui.theme.SoftOrange
import com.beuwant.app.ui.theme.SoftYellow
import com.beuwant.app.ui.theme.SunshineYellow
import com.beuwant.app.util.formatDuration
import com.beuwant.app.util.greetingFor
import com.beuwant.app.util.long
import java.time.LocalTime

@Composable
fun HomeScreen(
    onAddSchedule: () -> Unit,
    onAddTask: () -> Unit,
    onEditSchedule: (Long) -> Unit,
    onEditTask: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTab: (Destination) -> Unit,
) {
    val vm = appViewModel { HomeViewModel(it) }
    val state by vm.state.collectAsStateWithLifecycle()
    // Computed once per composition entry; midnight is handled by state.today.
    val greeting = remember(state.today) { greetingFor(LocalTime.now().hour) }
    var menuOpen by remember { mutableStateOf(false) }

    if (!state.loaded) {
        LoadingBox(Modifier.fillMaxSize())
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            ScreenTitle(
                title = "$greeting, ${state.username}",
                subtitle = state.today.long(),
            ) {
                Box {
                    IconButton(onClick = { menuOpen = true }) { Icon(Icons.Rounded.Add, contentDescription = "Quick add") }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(text = { Text("New schedule") }, onClick = { menuOpen = false; onAddSchedule() })
                        DropdownMenuItem(text = { Text("New task") }, onClick = { menuOpen = false; onAddTask() })
                    }
                }
                IconButton(onClick = onOpenSettings) { Icon(Icons.Rounded.Settings, contentDescription = "Settings") }
            }
        }

        item(key = "progress") {
            val total = state.schedules.size
            val fraction = if (total == 0) 0f else state.doneCount.toFloat() / total
            AppCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Box(Modifier.size(76.dp), contentAlignment = Alignment.Center) {
                        ProgressRing(
                            progress = fraction,
                            modifier = Modifier.fillMaxSize(),
                            strokeWidth = 8.dp,
                        )
                        Text(
                            "${(fraction * 100).toInt()}%",
                            style = MaterialTheme.typography.titleMedium,
                            color = PrimaryTeal,
                        )
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Today's progress", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (total == 0) "No activities planned" else "${state.doneCount} of $total activities done",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            when {
                                total == 0 -> "Start with one small plan."
                                fraction >= 1f -> "Everything planned is complete!"
                                else -> "A little progress adds up."
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = PrimaryTeal,
                        )
                    }
                }
            }
        }

        item(key = "gamification") {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AppCard(Modifier.weight(1.4f), containerColor = SoftYellow) {
                    Text("Level ${state.level}", style = MaterialTheme.typography.titleMedium)
                    Text("${state.xpInto} / ${state.xpForNext} XP", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { state.xpInto.toFloat() / state.xpForNext },
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                        color = SunshineYellow,
                        trackColor = MaterialTheme.colorScheme.surface,
                        strokeCap = androidx.compose.ui.graphics.StrokeCap.Round,
                    )
                }
                AppCard(Modifier.weight(1f), containerColor = SoftOrange) {
                    Text("${state.streak}", style = MaterialTheme.typography.headlineMedium, color = SecondaryTangerine)
                    Text(if (state.streak == 1) "day streak" else "day streak", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item(key = "schedule-header") {
            SectionHeader("Today's schedule", actionText = "See all") { onOpenTab(Destination.Schedule) }
        }
        if (state.schedules.isEmpty()) {
            item(key = "schedule-empty") {
                AppCard {
                    EmptyState(
                        "Nothing scheduled today",
                        "Plan your day to start earning XP.",
                        actionText = "Add schedule",
                        onAction = onAddSchedule,
                    )
                }
            }
        } else {
            items(state.schedules.take(4), key = { it.schedule.id }) { row ->
                ScheduleItemCard(
                    row = row,
                    highlight = row.schedule.id == state.nextScheduleId,
                    onToggle = { vm.toggleSchedule(row) },
                    onClick = { onEditSchedule(row.schedule.id) },
                )
            }
        }

        item(key = "tasks-header") {
            SectionHeader("Tasks to do", actionText = "See all") { onOpenTab(Destination.Tasks) }
        }
        if (state.tasks.isEmpty()) {
            item(key = "tasks-empty") {
                AppCard {
                    EmptyState("All clear", "No open tasks. Add one when you need it.", actionText = "Add task", onAction = onAddTask)
                }
            }
        } else {
            items(state.tasks, key = { it.task.id }) { row ->
                TaskItemCard(
                    row = row,
                    today = state.today,
                    plannedOn = null,
                    onToggle = { vm.toggleTask(row) },
                    onClick = { onEditTask(row.task.id) },
                )
            }
        }

        item(key = "focus") {
            AppCard(onClick = { onOpenTab(Destination.Focus) }) {
                Text("Focus today", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    if (state.focusSessions == 0) "No sessions yet. Start a 25-minute focus session."
                    else "${state.focusSessions} session${if (state.focusSessions == 1) "" else "s"} · ${formatDuration(state.focusSeconds)} focused",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item(key = "quick-nav") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(Destination.Schedule, Destination.Tasks, Destination.Focus, Destination.Progress).forEach { d ->
                    OutlinedButton(
                        onClick = { onOpenTab(d) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp),
                    ) { Text(d.label, maxLines = 1, style = MaterialTheme.typography.labelMedium) }
                }
            }
        }
    }
}
