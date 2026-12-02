package com.beuwant.app.ui.screens.focus

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beuwant.app.AppContainer
import com.beuwant.app.data.local.entity.SessionType
import com.beuwant.app.data.local.entity.StudySession
import com.beuwant.app.data.repository.FinishedSession
import com.beuwant.app.data.repository.FocusConfig
import com.beuwant.app.data.repository.TimerState
import com.beuwant.app.data.repository.TimerStatus
import com.beuwant.app.util.todayFlow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class FocusUiState(
    val loaded: Boolean = false,
    val timer: TimerState = TimerState(),
    val config: FocusConfig = FocusConfig(),
    val mode: SessionType = SessionType.FOCUS,
    val remainingMillis: Long = 0L,
    val totalMillis: Long = 0L,
    val recent: List<StudySession> = emptyList(),
    val todaySeconds: Int = 0,
    val justFinished: FinishedSession? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class FocusViewModel(private val c: AppContainer) : ViewModel() {
    private val selectedMode = MutableStateFlow(SessionType.FOCUS)
    private val finished = MutableStateFlow<FinishedSession?>(null)

    /** Ticks only while the timer is RUNNING and this screen is on screen; nothing runs in the background. */
    private val clock: Flow<Pair<TimerState, Long>> = c.focus.timerState.flatMapLatest { st ->
        when (st.status) {
            TimerStatus.RUNNING -> flow {
                while (true) {
                    val left = st.endAt - System.currentTimeMillis()
                    if (left <= 0L) { emit(st to 0L); break }
                    emit(st to left)
                    delay((left % 1000L).coerceAtLeast(50L))
                }
            }
            TimerStatus.PAUSED -> flowOf(st to st.remainingMillis)
            TimerStatus.IDLE -> flowOf(st to 0L)
        }
    }.onEach { (st, left) ->
        if (st.status == TimerStatus.RUNNING && left <= 0L) {
            viewModelScope.launch {
                c.focus.finalizeIfElapsed()?.let { if (it.mode == SessionType.FOCUS) finished.value = it }
            }
        }
    }

    private val base = combine(clock, selectedMode, c.focus.config) { (timer, left), mode, config ->
        val active = timer.status != TimerStatus.IDLE
        val shownMode = if (active) timer.mode else mode
        FocusUiState(
            loaded = true,
            timer = timer,
            config = config,
            mode = shownMode,
            remainingMillis = if (active) left else config.minutesFor(shownMode) * 60_000L,
            totalMillis = if (active) timer.totalMillis else config.minutesFor(shownMode) * 60_000L,
        )
    }

    private val extras = combine(
        c.focus.observeRecent(10),
        todayFlow().flatMapLatest { c.focus.observeSecondsSince(it.atStartOfDay()) },
        finished,
    ) { recent, seconds, fin -> Triple(recent, seconds, fin) }

    val state: StateFlow<FocusUiState> = combine(base, extras) { b, (recent, seconds, fin) ->
        b.copy(recent = recent, todaySeconds = seconds, justFinished = fin)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FocusUiState())

    fun selectMode(mode: SessionType) { selectedMode.value = mode }

    fun start() {
        val s = state.value
        finished.value = null
        viewModelScope.launch { c.focus.start(s.mode, s.config.minutesFor(s.mode)) }
    }
    fun pause() { viewModelScope.launch { c.focus.pause() } }
    fun resume() { viewModelScope.launch { c.focus.resume() } }
    fun reset() { viewModelScope.launch { c.focus.reset() } }

    fun saveNote(text: String) {
        val id = finished.value?.sessionId ?: return
        viewModelScope.launch { c.focus.saveNotes(id, text); finished.value = null }
    }

    fun dismissFinished() { finished.value = null }
}
