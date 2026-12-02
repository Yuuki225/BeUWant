package com.beuwant.app.data.local.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** v1 -> v2: weekday recurrence, reminders, and unique occurrences per series. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE schedules ADD COLUMN recurrenceDays INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE schedules ADD COLUMN reminderMinutes INTEGER NOT NULL DEFAULT -1")
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_schedules_seriesId_date` " +
                "ON `schedules` (`seriesId`, `date`)",
        )
    }
}
