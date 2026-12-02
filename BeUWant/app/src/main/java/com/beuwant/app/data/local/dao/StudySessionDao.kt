package com.beuwant.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.beuwant.app.data.local.entity.DayCount
import com.beuwant.app.data.local.entity.StudySession
import kotlinx.coroutines.flow.Flow
import java.time.LocalDateTime

@Dao
interface StudySessionDao {
    @Insert
    suspend fun insert(session: StudySession): Long

    @Query("UPDATE study_sessions SET notes = :notes WHERE id = :id")
    suspend fun updateNotes(id: Long, notes: String)

    @Query(
        "SELECT * FROM study_sessions WHERE completed = 1 AND sessionType = 'FOCUS' " +
            "ORDER BY startTime DESC LIMIT :limit",
    )
    fun observeRecent(limit: Int): Flow<List<StudySession>>

    @Query("SELECT COUNT(*) FROM study_sessions WHERE completed = 1 AND sessionType = 'FOCUS'")
    fun observeCount(): Flow<Int>

    @Query(
        "SELECT COALESCE(SUM(duration), 0) FROM study_sessions " +
            "WHERE completed = 1 AND sessionType = 'FOCUS'",
    )
    fun observeTotalSeconds(): Flow<Int>

    @Query(
        "SELECT COALESCE(SUM(duration), 0) FROM study_sessions " +
            "WHERE completed = 1 AND sessionType = 'FOCUS' AND startTime >= :since",
    )
    fun observeSecondsSince(since: LocalDateTime): Flow<Int>

    @Query(
        "SELECT COUNT(*) FROM study_sessions " +
            "WHERE completed = 1 AND sessionType = 'FOCUS' AND startTime >= :since",
    )
    fun observeCountSince(since: LocalDateTime): Flow<Int>

    @Query(
        "SELECT substr(startTime, 1, 10) AS day, SUM(duration) AS cnt FROM study_sessions " +
            "WHERE completed = 1 AND sessionType = 'FOCUS' AND startTime >= :since GROUP BY day",
    )
    fun observeSecondsByDay(since: LocalDateTime): Flow<List<DayCount>>
}
