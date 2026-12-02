package com.beuwant.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.beuwant.app.data.local.entity.DayCount
import com.beuwant.app.data.local.entity.Task
import com.beuwant.app.data.local.entity.TaskRow
import com.beuwant.app.data.local.entity.TaskTitle
import kotlinx.coroutines.flow.Flow
import java.time.LocalDateTime

@Dao
interface TaskDao {
    @Query(
        "SELECT t.*, c.name AS categoryName, c.color AS categoryColor FROM tasks t " +
            "JOIN categories c ON c.id = t.categoryId",
    )
    fun observeRows(): Flow<List<TaskRow>>

    @Query(
        "SELECT t.*, c.name AS categoryName, c.color AS categoryColor FROM tasks t " +
            "JOIN categories c ON c.id = t.categoryId WHERE t.status != 'DONE' " +
            "ORDER BY t.deadline IS NULL, t.deadline, " +
            "CASE t.priority WHEN 'HIGH' THEN 0 WHEN 'MEDIUM' THEN 1 ELSE 2 END LIMIT :limit",
    )
    fun observeOpenRows(limit: Int): Flow<List<TaskRow>>

    @Query("SELECT id AS id, title AS title FROM tasks WHERE status != 'DONE' ORDER BY title")
    fun observeOpenTitles(): Flow<List<TaskTitle>>

    @Query("SELECT COUNT(*) FROM tasks WHERE status = 'DONE'")
    fun observeDoneCount(): Flow<Int>

    @Query(
        "SELECT substr(completedAt, 1, 10) AS day, COUNT(*) AS cnt FROM tasks " +
            "WHERE status = 'DONE' AND completedAt >= :since GROUP BY day",
    )
    fun observeDoneByDay(since: LocalDateTime): Flow<List<DayCount>>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getById(id: Long): Task?

    @Insert
    suspend fun insert(task: Task): Long

    @Update
    suspend fun update(task: Task)

    @Delete
    suspend fun delete(task: Task)
}
