package com.beuwant.app.data.repository

import androidx.room.withTransaction
import com.beuwant.app.data.local.database.AppDatabase
import com.beuwant.app.data.local.entity.SessionType
import com.beuwant.app.data.local.entity.StudySession
import com.beuwant.app.data.local.entity.XpActivityType
import com.beuwant.app.notifications.AlarmScheduler
import com.beuwant.app.util.toLocalDateTime
import java.time.LocalDateTime
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class FinishedSession(val sessionId: Long?, val mode: SessionType, val xp: Int)

/**
 * Timer state lives in DataStore as timestamps. All transitions run under one mutex so the UI,
 * the alarm receiver and app start-up can never record the same session twice.
 */
class FocusRepository(
    private val db: AppDatabase,
    private val settings: SettingsRepository,
    private val gamification: GamificationRepository,
    private val alarms: AlarmScheduler,
) {
    private val sessions = db.studySessionDao()
    private val mutex = Mutex()

    val timerState = settings.timerState
    val config = settings.focusConfig
    suspend fun setConfig(c: FocusConfig) = settings.setConfig(c)

    fun observeRecent(limit: Int) = sessions.observeRecent(limit)
    fun observeCount() = sessions.observeCount()
    fun observeTotalSeconds() = sessions.observeTotalSeconds()
    fun observeSecondsSince(since: LocalDateTime) = sessions.observeSecondsSince(since)
    fun observeCountSince(since: LocalDateTime) = sessions.observeCountSince(since)
    fun observeSecondsByDay(since: LocalDateTime) = sessions.observeSecondsByDay(since)
    suspend fun saveNotes(sessionId: Long, notes: String) = sessions.updateNotes(sessionId, notes.trim().take(500))

    suspend fun start(mode: SessionType, minutes: Int) = mutex.withLock {
        val now = System.currentTimeMillis()
        val total = minutes * 60_000L
        settings.saveTimer(TimerState(mode, TimerStatus.RUNNING, now, total, now + total, total))
        alarms.scheduleFocusEnd(now + total, mode != SessionType.FOCUS)
    }

    suspend fun pause() = mutex.withLock {
        val s = settings.timer()
        if (s.status != TimerStatus.RUNNING) return@withLock
        val remaining = (s.endAt - System.currentTimeMillis()).coerceAtLeast(0L)
        alarms.cancelFocusEnd()
        settings.saveTimer(s.copy(status = TimerStatus.PAUSED, remainingMillis = remaining))
    }

    suspend fun resume() = mutex.withLock {
        val s = settings.timer()
        if (s.status != TimerStatus.PAUSED) return@withLock
        val end = System.currentTimeMillis() + s.remainingMillis
        settings.saveTimer(s.copy(status = TimerStatus.RUNNING, endAt = end))
        alarms.scheduleFocusEnd(end, s.mode != SessionType.FOCUS)
    }

    /** Abandoning a session never awards XP and is not stored as a completed session. */
    suspend fun reset() = mutex.withLock {
        alarms.cancelFocusEnd()
        settings.saveTimer(TimerState())
    }

    /** If a running timer has passed its end time, record it exactly once. */
    suspend fun finalizeIfElapsed(): FinishedSession? = mutex.withLock {
        val s = settings.timer()
        if (s.status != TimerStatus.RUNNING || s.endAt > System.currentTimeMillis()) return@withLock null
        alarms.cancelFocusEnd()
        var id: Long? = null
        var award: XpAward? = null
        if (s.mode == SessionType.FOCUS) {
            db.withTransaction {
                val newId = sessions.insert(
                    StudySession(
                        startTime = s.startedAt.toLocalDateTime(),
                        endTime = s.endAt.toLocalDateTime(),
                        duration = (s.totalMillis / 1000).toInt(),
                        sessionType = SessionType.FOCUS,
                        completed = true,
                    ),
                )
                id = newId
                award = gamification.awardInTx(XpActivityType.FOCUS_SESSION, newId)
            }
            gamification.publish(listOf(award))
        }
        settings.saveTimer(TimerState())
        FinishedSession(id, s.mode, award?.xp ?: 0)
    }

    /** Re-arms the end alarm after a reboot or a clock change. */
    suspend fun rearm() {
        val s = settings.timer()
        if (s.status == TimerStatus.RUNNING) {
            if (s.endAt <= System.currentTimeMillis()) finalizeIfElapsed()
            else alarms.scheduleFocusEnd(s.endAt, s.mode != SessionType.FOCUS)
        }
    }
}
