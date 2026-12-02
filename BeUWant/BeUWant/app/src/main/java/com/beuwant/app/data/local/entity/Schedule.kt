package com.beuwant.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Recurring schedules are materialised as one row per occurrence, grouped by [seriesId],
 * so every occurrence has its own completion status. The unique (seriesId, date) index
 * guarantees an occurrence can never be generated twice.
 *
 * recurrenceDays : bitmask, bit0 = Monday ... bit6 = Sunday (used when recurrenceType == DAYS).
 * reminderMinutes: minutes before start; -1 means no reminder.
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
    indices = [
        Index("categoryId"),
        Index("taskId"),
        Index("date"),
        Index("seriesId"),
        Index(value = ["seriesId", "date"], unique = true),
    ],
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
    @ColumnInfo(defaultValue = "0") val recurrenceDays: Int = 0,
    @ColumnInfo(defaultValue = "-1") val reminderMinutes: Int = -1,
)
