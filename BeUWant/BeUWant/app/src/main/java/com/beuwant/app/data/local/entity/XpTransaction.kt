package com.beuwant.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDateTime

/**
 * The UNIQUE index on (activityType, referenceId) makes XP awards idempotent:
 * complete -> un-complete -> complete can never insert a second reward.
 * For DAILY_COMPLETE the referenceId is the LocalDate epoch day.
 */
@Entity(
    tableName = "xp_transactions",
    indices = [Index(value = ["activityType", "referenceId"], unique = true)],
)
data class XpTransaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val activityType: XpActivityType,
    val referenceId: Long,
    val xpAmount: Int,
    val createdAt: LocalDateTime = LocalDateTime.now(),
)
