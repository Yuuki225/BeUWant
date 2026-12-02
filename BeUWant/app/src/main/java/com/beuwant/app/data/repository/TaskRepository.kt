package com.beuwant.app.data.repository

import androidx.room.withTransaction
import com.beuwant.app.data.local.database.AppDatabase
import com.beuwant.app.data.local.entity.Task
import com.beuwant.app.data.local.entity.TaskStatus
import com.beuwant.app.data.local.entity.XpActivityType
import java.time.LocalDateTime

class TaskRepository(
    private val db: AppDatabase,
    private val gamification: GamificationRepository,
) {
    private val dao = db.taskDao()

    fun observeRows() = dao.observeRows()
    fun observeOpenRows(limit: Int) = dao.observeOpenRows(limit)
    fun observeOpenTitles() = dao.observeOpenTitles()
    fun observeDoneCount() = dao.observeDoneCount()
    fun observeDoneByDay(since: LocalDateTime) = dao.observeDoneByDay(since)
    suspend fun get(id: Long) = dao.getById(id)

    suspend fun create(task: Task) { dao.insert(task) }

    /** Editing never grants XP; status changes go through [setStatus]. */
    suspend fun update(task: Task) { dao.update(task) }

    suspend fun delete(task: Task) = dao.delete(task)

    suspend fun setStatus(task: Task, status: TaskStatus) {
        val awards = db.withTransaction {
            val done = status == TaskStatus.DONE
            dao.update(task.copy(status = status, completedAt = if (done) LocalDateTime.now() else null))
            if (done) listOf(gamification.awardInTx(XpActivityType.TASK, task.id)) else emptyList()
        }
        gamification.publish(awards)
    }
}
