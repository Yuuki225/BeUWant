package com.beuwant.app.ui.screens.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.beuwant.app.data.local.entity.XpActivityType
import com.beuwant.app.ui.appViewModel
import com.beuwant.app.ui.components.*
import com.beuwant.app.ui.theme.PrimaryTeal
import com.beuwant.app.ui.theme.SecondaryTangerine
import com.beuwant.app.ui.theme.SoftBlue
import com.beuwant.app.ui.theme.SoftOrange
import com.beuwant.app.ui.theme.SoftTeal
import com.beuwant.app.ui.theme.SoftYellow
import com.beuwant.app.ui.theme.SunshineYellow
import com.beuwant.app.util.formatDuration
import com.beuwant.app.util.short
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun ProgressScreen() {
    val vm = appViewModel { ProgressViewModel(it) }
    val s by vm.state.collectAsStateWithLifecycle()
    val today = remember { LocalDate.now() }

    if (!s.loaded) {
        LoadingBox(Modifier.fillMaxSize())
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "title") { ScreenTitle("Progress", subtitle = "Your consistency, measured") }

        item(key = "level") {
            AppCard(containerColor = SoftYellow) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Level ${s.level}", style = MaterialTheme.typography.headlineMedium)
                        Text("${s.totalXp} XP total", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("${s.xpInto} / ${s.xpForNext}", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { s.xpInto.toFloat() / s.xpForNext },
                    modifier = Modifier.fillMaxWidth().height(10.dp),
                    color = SunshineYellow,
                    trackColor = MaterialTheme.colorScheme.surface,
                    strokeCap = androidx.compose.ui.graphics.StrokeCap.Round,
                )
                Text(
                    "${s.xpForNext - s.xpInto} XP to level ${s.level + 1}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }

        item(key = "tiles-1") {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile("Streak", "${s.streak}d", "best ${s.longestStreak}d", SoftOrange, SecondaryTangerine, Modifier.weight(1f))
                StatTile("Focus time", formatDuration(s.totalFocusSeconds), "${s.sessions} sessions", SoftTeal, PrimaryTeal, Modifier.weight(1f))
            }
        }
        item(key = "tiles-2") {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile("Tasks done", "${s.tasksDone}", "all time", SoftBlue, PrimaryTeal, Modifier.weight(1f))
                StatTile("Schedules done", "${s.schedulesDone}", "all time", SoftBlue, PrimaryTeal, Modifier.weight(1f))
            }
        }

        item(key = "week-focus") {
            AppCard {
                Text("This week · focus minutes", style = MaterialTheme.typography.titleMedium)
                Text("${s.weekFocusMinutes} min total", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                BarChart(s.week.map { it.focusMinutes }, s.week.map { it.date }, today, PrimaryTeal)
            }
        }
        item(key = "week-done") {
            AppCard {
                Text("This week · activities completed", style = MaterialTheme.typography.titleMedium)
                Text(
                    s.weekRatePercent?.let { "$it% of scheduled activities done" } ?: "No scheduled activities this week",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                BarChart(s.week.map { it.completed }, s.week.map { it.date }, today, SecondaryTangerine)
            }
        }

        item(key = "categories") {
            AppCard {
                Text("Most studied categories", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                if (s.topCategories.isEmpty()) {
                    Text("Complete a few schedules to see this.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    val max = s.topCategories.maxOf { it.cnt }.coerceAtLeast(1)
                    s.topCategories.forEach { cat ->
                        Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            ColorDot(rememberHexColor(cat.color))
                            Text(cat.name, Modifier.padding(start = 8.dp).weight(1f), style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                            Text("${cat.cnt}", style = MaterialTheme.typography.titleMedium)
                        }
                        LinearProgressIndicator(
                            progress = { cat.cnt.toFloat() / max },
                            modifier = Modifier.fillMaxWidth().height(6.dp),
                            color = rememberHexColor(cat.color),
                            trackColor = SoftTeal,
                            strokeCap = androidx.compose.ui.graphics.StrokeCap.Round,
                        )
                    }
                }
            }
        }

        item(key = "xp-title") { SectionHeader("Recent XP") }
        if (s.recentXp.isEmpty()) {
            item(key = "xp-empty") { AppCard { EmptyState("No XP yet", "Complete a schedule, task or focus session to earn XP.") } }
        } else {
            items(s.recentXp, key = { it.id }) { tx ->
                AppCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(xpLabel(tx.activityType), style = MaterialTheme.typography.titleMedium)
                            Text(tx.createdAt.toLocalDate().short(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("+${tx.xpAmount} XP", style = MaterialTheme.typography.titleMedium, color = PrimaryTeal)
                    }
                }
            }
        }
    }
}

private fun xpLabel(t: XpActivityType) = when (t) {
    XpActivityType.SCHEDULE -> "Schedule completed"
    XpActivityType.TASK -> "Task completed"
    XpActivityType.FOCUS_SESSION -> "Focus session"
    XpActivityType.DAILY_COMPLETE -> "Whole day completed"
}

@Composable
private fun StatTile(label: String, value: String, caption: String, container: Color, accent: Color, modifier: Modifier) {
    AppCard(modifier, containerColor = container) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.headlineMedium, color = accent, maxLines = 1)
        Text(caption, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** A dependency-free bar chart built from plain layouts (no Canvas, no chart library). */
@Composable
private fun BarChart(values: List<Int>, dates: List<LocalDate>, today: LocalDate, color: Color) {
    val max = (values.maxOrNull() ?: 0).coerceAtLeast(1)
    Row(Modifier.fillMaxWidth().height(110.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
        values.forEachIndexed { i, v ->
            Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                Text("$v", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Box(
                    Modifier.fillMaxWidth().fillMaxHeight(((v.toFloat() / max) * 0.6f).coerceAtLeast(0.02f))
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (dates[i] == today) color else color.copy(alpha = 0.45f)),
                )
                Text(
                    dates[i].dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
