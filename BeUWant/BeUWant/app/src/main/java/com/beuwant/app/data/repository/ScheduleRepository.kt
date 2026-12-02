package com.beuwant.app.data.repository

import androidx.room.withTransaction
import com.beuwant.app.data.local.database.AppDatabase
import com.beuwant.app.data.local.entity.RecurrenceType
import com.beuwant.app.data.local.entity.Schedule
import com.beuwant.app.data.local.entity.ScheduleStatus
import com.beuwant.app.data.local.entity.XpActivityType
import com.beuwant.app.domain.usecase.RecurrenceGenerator
import com.beuwant.app.notifications.AlarmScheduler
import com.beuwant.app.util.hm
import com.beuwant.app.util.toEpochMillis
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

class ScheduleRepository(
    private val db: AppDatabase,
    private val gamification: GamificationRepository,
    private val alarms: AlarmScheduler,
    private val events: AppEvents,
) {
    private val dao = db.scheduleDao()

    fun observeRows(start: LocalDate, end: LocalDate) = dao.observeRows(start, end)
    fun observeTaskLinks(today: LocalDate) = dao.observeTaskLinks(today)
    fun observeDayStats(start: LocalDate, end: LocalDate) = dao.observeDayStats(start, end)
    fun observeCompletedCount() = dao.observeCompletedCount()
    fun observeTopCategories() = dao.observeTopCategories()
    suspend fun get(id: Long) = dao.getById(id)

    /** Creates a single schedule, or the whole recurring series (12 weeks ahead) in one transaction. */
    suspend fun create(template: Schedule) {
        db.withTransaction {
            if (template.recurrenceType == RecurrenceType.NONE) {
                dao.insert(template.copy(seriesId = null))
            } else {
                val series = UUID.randomUUID().toString()
                val dates = RecurrenceGenerator.dates(
                    anchor = template.date, type = template.recurrenceType, daysMask = template.recurrenceDays,
                    from = template.date, until = template.date.plusDays(RecurrenceGenerator.HORIZON_DAYS),
                )
                dao.insertAll(dates.map { template.copy(id = 0, date = it, seriesId = series) })
            }
        }
        rescheduleReminders()
    }

    /** Edits one occurrence only. Recurrence settings of a series are not changed retroactively. */
    suspend fun update(schedule: Schedule) {
        dao.update(schedule)
        alarms.cancelReminder(schedule.id)
        rescheduleReminders()
    }

    /** Returns false if the schedule is still in the future and cannot be completed yet. */
    suspend fun setCompleted(schedule: Schedule, completed: Boolean): Boolean {
        val today = LocalDate.now()
        if (completed && schedule.date.isAfter(today)) {
            events.message("You can complete this schedule on ${schedule.date}.")
            return false
        }
        val awards = db.withTransaction {
            dao.update(schedule.copy(status = if (completed) ScheduleStatus.COMPLETED else ScheduleStatus.PENDING))
            if (!completed) return@withTransaction emptyList()
            val own = gamification.awardInTx(XpActivityType.SCHEDULE, schedule.id, today)
            // Bonus: once per date, when every schedule of that date is done.
            val total = dao.countOn(schedule.date)
            val done = dao.countCompletedOn(schedule.date)
            val bonus = if (total > 0 && done == total) {
                gamification.awardInTx(XpActivityType.DAILY_COMPLETE, schedule.date.toEpochDay(), today)
            } else null
            listOf(own, bonus)
        }
        alarms.cancelReminder(schedule.id)
        gamification.publish(awards)
        return true
    }

    suspend fun delete(schedule: Schedule, allFuture: Boolean) {
        val series = schedule.seriesId
        if (allFuture && series != null) {
            db.withTransaction {
                dao.idsInSeriesFrom(series, schedule.date).forEach { alarms.cancelReminder(it) }
                dao.deleteSeriesFrom(series, schedule.date)
            }
        } else {
            alarms.cancelReminder(schedule.id)
            dao.delete(schedule)
        }
    }

    /** Keeps recurring series populated ahead of today. Safe to call repeatedly (unique index). */
    suspend fun extendRecurring() {
        val today = LocalDate.now()
        val horizon = today.plusDays(RecurrenceGenerator.HORIZON_DAYS)
        db.withTransaction {
            for (t in dao.seriesTemplates()) {
                val series = t.seriesId ?: continue
                val last = dao.maxDate(series) ?: continue
                if (last.isAfter(today.plusDays(RecurrenceGenerator.EXTEND_WHEN_WITHIN))) continue
                val dates = RecurrenceGenerator.dates(
                    anchor = t.date, type = t.recurrenceType, daysMask = t.recurrenceDays,
                    from = last.plusDays(1), until = horizon,
                )
                dao.insertAll(
                    dates.map { t.copy(id = 0, date = it, status = ScheduleStatus.PENDING, createdAt = LocalDateTime.now()) },
                )
            }
        }
    }

    /** Arms alarms for the next 14 days. Re-arming an existing alarm just replaces it. */
    suspend fun rescheduleReminders() {
        val now = LocalDateTime.now()
        val today = now.toLocalDate()
        dao.remindable(today, today.plusDays(14)).forEach { s ->
            val trigger = LocalDateTime.of(s.date, s.startTime).minusMinutes(s.reminderMinutes.toLong())
            if (trigger.isAfter(now)) {
                alarms.scheduleReminder(s.id, trigger.toEpochMillis(), s.title, "Starts at ${s.startTime.hm()}")
            } else {
                alarms.cancelReminder(s.id)
            }
        }
    }
}
