package com.beuwant.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.beuwant.app.data.local.entity.StudySession
import kotlinx.coroutines.flow.Flow

@Dao
interface StudySessionDao {
    @Insert
    suspend fun insert(session: StudySession): Long

    @Query("SELECT * FROM study_sessions WHERE completed = 1 ORDER BY startTime DESC")
    fun observeCompleted(): Flow<List<StudySession>>

    @Query("SELECT COALESCE(SUM(duration), 0) FROM study_sessions WHERE completed = 1 AND sessionType = 'FOCUS'")
    fun observeTotalFocusSeconds(): Flow<Int>
}
