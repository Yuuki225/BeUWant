package com.beuwant.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDateTime

@Entity(tableName = "study_sessions", indices = [Index("startTime")])
data class StudySession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startTime: LocalDateTime,
    val endTime: LocalDateTime,
    /** Actual focused duration in seconds. */
    val duration: Int,
    val sessionType: SessionType = SessionType.FOCUS,
    val notes: String = "",
    val completed: Boolean,
)
