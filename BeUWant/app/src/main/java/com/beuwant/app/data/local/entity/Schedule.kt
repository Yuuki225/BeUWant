package com.beuwant.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * taskId  : optional link so a user can plan WHEN to work on a task (spec section 6C).
 * seriesId: groups the concrete rows generated for a recurring schedule.
 */
@Entity(
    tableName = "schedules",
    foreignKeys = [
        ForeignKey(
            entity = Category::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = Task::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("categoryId"), Index("taskId"), Index("date"), Index("seriesId")],
)
data class Schedule(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val categoryId: Long,
    val taskId: Long? = null,
    val date: LocalDate,
    val startTime: LocalTime,
    val endTime: LocalTime,
    val status: ScheduleStatus = ScheduleStatus.PENDING,
    val recurrenceType: RecurrenceType = RecurrenceType.NONE,
    val seriesId: String? = null,
    val createdAt: LocalDateTime = LocalDateTime.now(),
)
