package com.beuwant.app.data.local.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.beuwant.app.data.local.dao.CategoryDao
import com.beuwant.app.data.local.dao.ScheduleDao
import com.beuwant.app.data.local.dao.StudySessionDao
import com.beuwant.app.data.local.dao.TaskDao
import com.beuwant.app.data.local.dao.UserProfileDao
import com.beuwant.app.data.local.dao.XpTransactionDao
import com.beuwant.app.data.local.entity.Category
import com.beuwant.app.data.local.entity.Schedule
import com.beuwant.app.data.local.entity.StudySession
import com.beuwant.app.data.local.entity.Task
import com.beuwant.app.data.local.entity.UserProfile
import com.beuwant.app.data.local.entity.XpTransaction

@Database(
    entities = [
        UserProfile::class, Category::class, Schedule::class,
        Task::class, StudySession::class, XpTransaction::class,
    ],
    version = 2,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun categoryDao(): CategoryDao
    abstract fun scheduleDao(): ScheduleDao
    abstract fun taskDao(): TaskDao
    abstract fun studySessionDao(): StudySessionDao
    abstract fun xpTransactionDao(): XpTransactionDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "be_u_want.db",
            )
                .addMigrations(MIGRATION_1_2)
                .addCallback(SeedCallback)
                .build().also { instance = it }
        }

        /** Seeds the profile row and the six default categories on first creation. */
        private object SeedCallback : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "INSERT INTO user_profile (id, username, avatar, currentLevel, totalXP, currentStreak, longestStreak, lastActiveDate) " +
                        "VALUES (1, 'Learner', 'default', 1, 0, 0, 0, NULL)",
                )
                val defaults = listOf(
                    Triple("Academic", "#78BCE8", "school"),
                    Triple("Reading", "#F2B84B", "book"),
                    Triple("Programming", "#147D64", "code"),
                    Triple("Language Learning", "#F07845", "language"),
                    Triple("Personal Development", "#80D6BD", "growth"),
                    Triple("Other", "#78827D", "other"),
                )
                defaults.forEach { (name, color, icon) ->
                    db.execSQL(
                        "INSERT INTO categories (name, color, icon, isDefault) VALUES ('$name', '$color', '$icon', 1)",
                    )
                }
            }
        }
    }
}
