package com.beuwant.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.beuwant.app.data.local.entity.Schedule
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface ScheduleDao {
    @Query("SELECT * FROM schedules WHERE date = :date ORDER BY startTime")
    fun observeByDate(date: LocalDate): Flow<List<Schedule>>

    @Query("SELECT * FROM schedules WHERE date BETWEEN :start AND :end ORDER BY date, startTime")
    fun observeRange(start: LocalDate, end: LocalDate): Flow<List<Schedule>>

    @Query("SELECT * FROM schedules WHERE id = :id")
    suspend fun getById(id: Long): Schedule?

    @Insert
    suspend fun insert(schedule: Schedule): Long

    @Insert
    suspend fun insertAll(schedules: List<Schedule>)

    @Update
    suspend fun update(schedule: Schedule)

    @Delete
    suspend fun delete(schedule: Schedule)
}
