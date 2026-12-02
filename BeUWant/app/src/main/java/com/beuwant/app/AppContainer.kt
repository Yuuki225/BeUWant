package com.beuwant.app

import android.content.Context
import com.beuwant.app.data.local.database.AppDatabase
import com.beuwant.app.data.repository.AppEvents
import com.beuwant.app.data.repository.CategoryRepository
import com.beuwant.app.data.repository.FocusRepository
import com.beuwant.app.data.repository.GamificationRepository
import com.beuwant.app.data.repository.ScheduleRepository
import com.beuwant.app.data.repository.SettingsRepository
import com.beuwant.app.data.repository.TaskRepository
import com.beuwant.app.notifications.AlarmScheduler

/** Manual dependency graph. Holds only the application context, so nothing here can leak an Activity. */
class AppContainer(context: Context) {
    private val app = context.applicationContext
    val database: AppDatabase by lazy { AppDatabase.get(app) }
    val events = AppEvents()
    private val alarms by lazy { AlarmScheduler(app) }
    val settings by lazy { SettingsRepository(app) }

    val gamification by lazy { GamificationRepository(database.userProfileDao(), database.xpTransactionDao(), events) }
    val categories by lazy { CategoryRepository(database.categoryDao()) }
    val schedules by lazy { ScheduleRepository(database, gamification, alarms, events) }
    val tasks by lazy { TaskRepository(database, gamification) }
    val focus by lazy { FocusRepository(database, settings, gamification, alarms) }
}
