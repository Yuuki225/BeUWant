package com.beuwant.app.ui.screens.schedule

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.beuwant.app.ui.appViewModel
import com.beuwant.app.ui.components.*
import com.beuwant.app.ui.theme.PrimaryTeal
import com.beuwant.app.ui.theme.TextSecondary
import com.beuwant.app.util.short
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun ScheduleScreen(onAdd: (LocalDate) -> Unit, onEdit: (Long) -> Unit) {
    val vm = appViewModel { ScheduleViewModel(it) }
    val state by vm.state.collectAsStateWithLifecycle()
    val pickers = rememberPickers()
    val today = remember { LocalDate.now() }

    if (!state.loaded) {
        LoadingBox(Modifier.fillMaxSize())
        return
    }

    val weekDays = remember(state.weekStart) { List(7) { state.weekStart.plusDays(it.toLong()) } }
    val dayRows = state.byDay[state.selected].orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "title") {
            ScreenTitle("Schedule", subtitle = state.selected.short()) {
                IconButton(onClick = { onAdd(state.selected) }) { Icon(Icons.Rounded.Add, contentDescription = "Add schedule") }
            }
        }

        item(key = "week-strip") {
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { vm.shiftWeek(-1) }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous week") }
                    Text(
                        "${state.weekStart.short()} – ${state.weekStart.plusDays(6).short()}",
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f).clickable { pickers.date(state.selected) { vm.select(it) } },
                    )
                    IconButton(onClick = { vm.shiftWeek(1) }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next week") }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    weekDays.forEach { day ->
                        DayCell(
                            day = day,
                            selected = day == state.selected,
                            isToday = day == today,
                            hasItems = state.byDay[day]?.isNotEmpty() == true,
                            onClick = { vm.select(day) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                TextButton(onClick = vm::goToday, modifier = Modifier.align(Alignment.End)) { Text("Today") }
            }
        }

        item(key = "mode") {
            ChipRow(
                options = listOf(false, true),
                selected = state.weekMode,
                label = { if (it) "Week" else "Day" },
                onSelect = vm::setWeekMode,
            )
        }

        if (!state.weekMode) {
            if (dayRows.isEmpty()) {
                item(key = "empty-day") {
                    AppCard {
                        EmptyState(
                            "Free day",
                            "Nothing planned for ${state.selected.short()}.",
                            actionText = "Add schedule",
                            onAction = { onAdd(state.selected) },
                        )
                    }
                }
            } else {
                items(dayRows, key = { it.schedule.id }) { row ->
                    ScheduleItemCard(row = row, onToggle = { vm.toggle(row) }, onClick = { onEdit(row.schedule.id) })
                }
            }
        } else {
            weekDays.forEach { day ->
                val rows = state.byDay[day].orEmpty()
                item(key = "head-$day") {
                    Text(
                        day.short(),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (day == today) PrimaryTeal else MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                if (rows.isEmpty()) {
                    item(key = "none-$day") {
                        Text("No activities", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                } else {
                    items(rows, key = { it.schedule.id }) { row ->
                        ScheduleItemCard(row = row, onToggle = { vm.toggle(row) }, onClick = { onEdit(row.schedule.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(day: LocalDate, selected: Boolean, isToday: Boolean, hasItems: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(14.dp)
    val bg = if (selected) PrimaryTeal else androidx.compose.ui.graphics.Color.Transparent
    val fg = if (selected) androidx.compose.ui.graphics.Color.White else MaterialTheme.colorScheme.onSurface
    Column(
        modifier.clip(shape).background(bg).clickable(onClick = onClick).padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(3),
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) fg else TextSecondary,
        )
        Text(
            "${day.dayOfMonth}",
            style = MaterialTheme.typography.titleMedium,
            color = if (isToday && !selected) PrimaryTeal else fg,
        )
        Box(
            Modifier.size(5.dp).clip(RoundedCornerShape(50))
                .background(if (hasItems) (if (selected) fg else com.beuwant.app.ui.theme.SecondaryTangerine) else androidx.compose.ui.graphics.Color.Transparent),
        )
    }
}
