package com.beuwant.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.beuwant.app.data.local.entity.ScheduleRow
import com.beuwant.app.data.local.entity.ScheduleStatus
import com.beuwant.app.data.local.entity.TaskPriority
import com.beuwant.app.data.local.entity.TaskRow
import com.beuwant.app.data.local.entity.TaskStatus
import com.beuwant.app.ui.theme.PrimaryTeal
import com.beuwant.app.ui.theme.SecondaryTangerine
import com.beuwant.app.ui.theme.SoftBlue
import com.beuwant.app.ui.theme.SoftOrange
import com.beuwant.app.ui.theme.SoftTeal
import com.beuwant.app.ui.theme.SoftYellow
import com.beuwant.app.ui.theme.TextPrimary
import com.beuwant.app.util.hm
import com.beuwant.app.util.short
import java.time.LocalDate

@Composable
fun ScheduleItemCard(
    row: ScheduleRow,
    onToggle: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
) {
    val s = row.schedule
    val accent = rememberHexColor(row.categoryColor)
    val done = s.status == ScheduleStatus.COMPLETED
    val targetColor = if (done) SoftTeal else if (highlight) MaterialTheme.colorScheme.primaryContainer else rememberSoftTint(accent)
    val cardColor by animateColorAsState(targetColor, tween(220), label = "schedule-card-color")
    AppCard(
        modifier = modifier.animateContentSize(tween(180)),
        onClick = onClick,
        containerColor = cardColor,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "${s.startTime.hm()} – ${s.endTime.hm()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    s.title,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (done) TextDecoration.LineThrough else null,
                    maxLines = 2,
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ColorDot(accent, 8.dp)
                    Text(row.categoryName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (s.seriesId != null) Text("· repeats", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Checkbox(
                checked = done,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(checkedColor = PrimaryTeal),
            )
        }
    }
}

@Composable
fun PriorityPill(priority: TaskPriority) {
    when (priority) {
        TaskPriority.HIGH -> Pill("High", SoftOrange, SecondaryTangerine)
        TaskPriority.MEDIUM -> Pill("Medium", SoftYellow, TextPrimary)
        TaskPriority.LOW -> Pill("Low", SoftBlue, PrimaryTeal)
    }
}

@Composable
fun TaskItemCard(
    row: TaskRow,
    today: LocalDate,
    plannedOn: LocalDate?,
    onToggle: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val t = row.task
    val done = t.status == TaskStatus.DONE
    val overdue = !done && t.deadline != null && t.deadline.isBefore(today)
    val cardColor by animateColorAsState(
        if (done) SoftTeal else MaterialTheme.colorScheme.surface,
        tween(220),
        label = "task-card-color",
    )
    AppCard(modifier = modifier.animateContentSize(tween(180)), onClick = onClick, containerColor = cardColor) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = done,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(checkedColor = PrimaryTeal),
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    t.title,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (done) TextDecoration.LineThrough else null,
                    maxLines = 2,
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PriorityPill(t.priority)
                    if (t.status == TaskStatus.IN_PROGRESS) Pill("In progress", SoftBlue, PrimaryTeal)
                    if (t.deadline != null) {
                        Text(
                            (if (overdue) "Overdue · " else "Due ") + t.deadline.short(),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (overdue) SecondaryTangerine else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ColorDot(rememberHexColor(row.categoryColor), 8.dp)
                    Text(row.categoryName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (plannedOn != null) {
                        Text("· planned ${plannedOn.short()}", style = MaterialTheme.typography.labelMedium, color = PrimaryTeal)
                    }
                }
            }
        }
    }
}
