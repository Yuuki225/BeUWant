package com.beuwant.app.ui.screens.focus

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.beuwant.app.data.local.entity.SessionType
import com.beuwant.app.data.repository.TimerStatus
import com.beuwant.app.ui.appViewModel
import com.beuwant.app.ui.components.*
import com.beuwant.app.ui.theme.PrimaryTeal
import com.beuwant.app.ui.theme.SecondaryTangerine
import com.beuwant.app.ui.theme.SoftTeal
import com.beuwant.app.util.formatDuration
import com.beuwant.app.util.hm
import com.beuwant.app.util.short

@Composable
fun FocusScreen() {
    val vm = appViewModel { FocusViewModel(it) }
    val state by vm.state.collectAsStateWithLifecycle()
    val gate = rememberNotificationGate()
    var confirmReset by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }

    if (!state.loaded) {
        LoadingBox(Modifier.fillMaxSize())
        return
    }

    val status = state.timer.status
    val isBreak = state.mode != SessionType.FOCUS

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item(key = "title") { ScreenTitle("Focus", subtitle = "Today: ${formatDuration(state.todaySeconds)} focused") }

        item(key = "modes") {
            ChipRow(
                options = SessionType.entries,
                selected = state.mode,
                label = { when (it) { SessionType.FOCUS -> "Focus"; SessionType.SHORT_BREAK -> "Short break"; SessionType.LONG_BREAK -> "Long break" } },
                onSelect = { if (status == TimerStatus.IDLE) vm.selectMode(it) },
            )
        }

        item(key = "timer") {
            TimerDial(remainingMillis = state.remainingMillis, totalMillis = state.totalMillis, isBreak = isBreak, paused = status == TimerStatus.PAUSED)
        }

        item(key = "controls") {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                when (status) {
                    TimerStatus.IDLE -> Button(
                        onClick = { gate.ask { vm.start() } },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.width(200.dp).height(52.dp),
                    ) { Text("Start", style = MaterialTheme.typography.titleMedium) }

                    TimerStatus.RUNNING -> {
                        Button(onClick = vm::pause, shape = RoundedCornerShape(16.dp), modifier = Modifier.width(140.dp).height(52.dp)) { Text("Pause") }
                        OutlinedButton(onClick = { confirmReset = true }, shape = RoundedCornerShape(16.dp), modifier = Modifier.height(52.dp)) { Text("Reset") }
                    }

                    TimerStatus.PAUSED -> {
                        Button(onClick = vm::resume, shape = RoundedCornerShape(16.dp), modifier = Modifier.width(140.dp).height(52.dp)) { Text("Resume") }
                        OutlinedButton(onClick = { confirmReset = true }, shape = RoundedCornerShape(16.dp), modifier = Modifier.height(52.dp)) { Text("Reset") }
                    }
                }
            }
        }

        state.justFinished?.let { fin ->
            item(key = "finished") {
                AppCard(containerColor = SoftTeal) {
                    Text("Session complete!", style = MaterialTheme.typography.titleMedium, color = PrimaryTeal)
                    Text(
                        if (fin.xp > 0) "+${fin.xp} XP earned" else "Saved to your history",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    AppTextField(note, { note = it.take(500) }, "What did you work on? (optional)")
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { note = ""; vm.dismissFinished() }) { Text("Skip") }
                        TextButton(onClick = { vm.saveNote(note); note = "" }) { Text("Save note") }
                    }
                }
            }
        }

        item(key = "history-title") {
            SectionHeader("Recent sessions", Modifier.fillMaxWidth())
        }
        if (state.recent.isEmpty()) {
            item(key = "history-empty") {
                AppCard(Modifier.fillMaxWidth()) { EmptyState("No sessions yet", "Finish a focus session to see it here.") }
            }
        } else {
            items(state.recent, key = { it.id }) { s ->
                AppCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${s.startTime.toLocalDate().short()} · ${s.startTime.toLocalTime().hm()}", style = MaterialTheme.typography.titleMedium)
                            if (s.notes.isNotBlank()) {
                                Text(s.notes, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                            }
                        }
                        Text(formatDuration(s.duration), style = MaterialTheme.typography.titleMedium, color = PrimaryTeal)
                    }
                }
            }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset timer?") },
            text = { Text("The current session will be abandoned and no XP will be earned.") },
            confirmButton = { TextButton(onClick = { confirmReset = false; vm.reset() }) { Text("Reset", color = SecondaryTangerine) } },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Keep going") }},
        )
    }
}

@Composable
private fun TimerDial(remainingMillis: Long, totalMillis: Long, isBreak: Boolean, paused: Boolean) {
    val fraction = if (totalMillis <= 0L) 1f else (remainingMillis.toFloat() / totalMillis).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "focus-timer-progress",
    )
    val seconds = ((remainingMillis + 999L) / 1000L).toInt()
    val label = "%02d:%02d".format(seconds / 60, seconds % 60)
    val track = SoftTeal
    val progress = if (isBreak) SecondaryTangerine else PrimaryTeal
    Box(Modifier.size(260.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 18.dp.toPx()
            val inset = stroke / 2
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            drawArc(progress, -90f, 360f * animatedFraction, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.headlineLarge.copy(fontSize = 56.sp))
            Text(
                if (paused) "Paused" else if (isBreak) "Break" else "Focus",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
