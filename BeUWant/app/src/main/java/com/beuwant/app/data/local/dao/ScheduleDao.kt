package com.beuwant.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.beuwant.app.data.local.entity.CategoryCount
import com.beuwant.app.data.local.entity.DayStat
import com.beuwant.app.data.local.entity.Schedule
import com.beuwant.app.data.local.entity.ScheduleRow
import com.beuwant.app.data.local.entity.TaskLink
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface ScheduleDao {
    @Query(
        "SELECT s.*, c.name AS categoryName, c.color AS categoryColor FROM schedules s " +
            "JOIN categories c ON c.id = s.categoryId " +
            "WHERE s.date BETWEEN :start AND :end ORDER BY s.date, s.startTime, s.id",
    )
    fun observeRows(start: LocalDate, end: LocalDate): Flow<List<ScheduleRow>>

    @Query("SELECT * FROM schedules WHERE id = :id")
    suspend fun getById(id: Long): Schedule?

    @Query("SELECT COUNT(*) FROM schedules WHERE date = :date")
    suspend fun countOn(date: LocalDate): Int

    @Query("SELECT COUNT(*) FROM schedules WHERE date = :date AND status = 'COMPLETED'")
    suspend fun countCompletedOn(date: LocalDate): Int

    /** The latest occurrence of every recurring series; used as the template when extending. */
    @Query(
        "SELECT * FROM schedules WHERE seriesId IS NOT NULL AND id IN " +
            "(SELECT MAX(id) FROM schedules WHERE seriesId IS NOT NULL GROUP BY seriesId)",
    )
    suspend fun seriesTemplates(): List<Schedule>

    @Query("SELECT MAX(date) FROM schedules WHERE seriesId = :seriesId")
    suspend fun maxDate(seriesId: String): LocalDate?

    @Query("SELECT id FROM schedules WHERE seriesId = :seriesId AND date >= :from")
    suspend fun idsInSeriesFrom(seriesId: String, from: LocalDate): List<Long>

    @Query("DELETE FROM schedules WHERE seriesId = :seriesId AND date >= :from")
    suspend fun deleteSeriesFrom(seriesId: String, from: LocalDate)

    @Query(
        "SELECT * FROM schedules WHERE reminderMinutes >= 0 AND status = 'PENDING' " +
            "AND date BETWEEN :start AND :end",
    )
    suspend fun remindable(start: LocalDate, end: LocalDate): List<Schedule>

    @Query(
        "SELECT taskId AS taskId, MIN(date) AS nextDate FROM schedules " +
            "WHERE taskId IS NOT NULL AND status = 'PENDING' AND date >= :today GROUP BY taskId",
    )
    fun observeTaskLinks(today: LocalDate): Flow<List<TaskLink>>

    @Query(
        "SELECT date AS date, COUNT(*) AS total, " +
            "SUM(CASE WHEN status = 'COMPLETED' THEN 1 ELSE 0 END) AS done " +
            "FROM schedules WHERE date BETWEEN :start AND :end GROUP BY date",
    )
    fun observeDayStats(start: LocalDate, end: LocalDate): Flow<List<DayStat>>

    @Query("SELECT COUNT(*) FROM schedules WHERE status = 'COMPLETED'")
    fun observeCompletedCount(): Flow<Int>

    @Query(
        "SELECT c.name AS name, c.color AS color, COUNT(*) AS cnt FROM schedules s " +
            "JOIN categories c ON c.id = s.categoryId WHERE s.status = 'COMPLETED' " +
            "GROUP BY s.categoryId ORDER BY cnt DESC LIMIT 4",
    )
    fun observeTopCategories(): Flow<List<CategoryCount>>

    @Insert
    suspend fun insert(schedule: Schedule): Long

    /** IGNORE + the unique (seriesId, date) index makes duplicate occurrences impossible. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(schedules: List<Schedule>): List<Long>

    @Update
    suspend fun update(schedule: Schedule)

    @Delete
    suspend fun delete(schedule: Schedule)
}
