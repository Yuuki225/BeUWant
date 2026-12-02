package com.beuwant.app.data.local.entity

import androidx.room.Embedded
import java.time.LocalDate

/** Query result shapes (not tables). */
data class ScheduleRow(
    @Embedded val schedule: Schedule,
    val categoryName: String,
    val categoryColor: String,
)

data class TaskRow(
    @Embedded val task: Task,
    val categoryName: String,
    val categoryColor: String,
)

data class TaskTitle(val id: Long, val title: String)
data class TaskLink(val taskId: Long, val nextDate: LocalDate)
data class DayStat(val date: LocalDate, val total: Int, val done: Int)
data class DayCount(val day: String, val cnt: Int)
data class CategoryCount(val name: String, val color: String, val cnt: Int)
