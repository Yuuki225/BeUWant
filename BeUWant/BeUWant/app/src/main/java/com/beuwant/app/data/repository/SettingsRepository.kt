package com.beuwant.app.data.repository

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.beuwant.app.data.local.entity.SessionType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

data class FocusConfig(val focusMin: Int = 25, val shortMin: Int = 5, val longMin: Int = 15) {
    fun minutesFor(mode: SessionType): Int = when (mode) {
        SessionType.FOCUS -> focusMin
        SessionType.SHORT_BREAK -> shortMin
        SessionType.LONG_BREAK -> longMin
    }
}

enum class TimerStatus { IDLE, RUNNING, PAUSED }

/**
 * The timer is stored as timestamps, never as a ticking counter:
 *  RUNNING -> remaining = endAt - now ; PAUSED -> remaining = remainingMillis.
 */
data class TimerState(
    val mode: SessionType = SessionType.FOCUS,
    val status: TimerStatus = TimerStatus.IDLE,
    val startedAt: Long = 0L,
    val totalMillis: Long = 0L,
    val endAt: Long = 0L,
    val remainingMillis: Long = 0L,
)

class SettingsRepository(context: Context) {
    private val store = context.applicationContext.dataStore

    val focusConfig: Flow<FocusConfig> = store.data.map {
        FocusConfig(it[FOCUS] ?: 25, it[SHORT] ?: 5, it[LONG] ?: 15)
    }.distinctUntilChanged()

    val timerState: Flow<TimerState> = store.data.map { it.toTimer() }.distinctUntilChanged()

    suspend fun timer(): TimerState = timerState.first()

    suspend fun setConfig(config: FocusConfig) {
        store.edit {
            it[FOCUS] = config.focusMin.coerceIn(1, 180)
            it[SHORT] = config.shortMin.coerceIn(1, 60)
            it[LONG] = config.longMin.coerceIn(1, 120)
        }
    }

    suspend fun saveTimer(state: TimerState) {
        store.edit {
            it[MODE] = state.mode.name
            it[STATUS] = state.status.name
            it[STARTED] = state.startedAt
            it[TOTAL] = state.totalMillis
            it[END] = state.endAt
            it[REMAINING] = state.remainingMillis
        }
    }

    private fun Preferences.toTimer() = TimerState(
        mode = runCatching { SessionType.valueOf(this[MODE] ?: "") }.getOrDefault(SessionType.FOCUS),
        status = runCatching { TimerStatus.valueOf(this[STATUS] ?: "") }.getOrDefault(TimerStatus.IDLE),
        startedAt = this[STARTED] ?: 0L,
        totalMillis = this[TOTAL] ?: 0L,
        endAt = this[END] ?: 0L,
        remainingMillis = this[REMAINING] ?: 0L,
    )

    private companion object {
        val FOCUS = intPreferencesKey("focus_min")
        val SHORT = intPreferencesKey("short_min")
        val LONG = intPreferencesKey("long_min")
        val MODE = stringPreferencesKey("timer_mode")
        val STATUS = stringPreferencesKey("timer_status")
        val STARTED = longPreferencesKey("timer_started")
        val TOTAL = longPreferencesKey("timer_total")
        val END = longPreferencesKey("timer_end")
        val REMAINING = longPreferencesKey("timer_remaining")
    }
}
