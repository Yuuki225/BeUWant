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

    /** Plain edits do not grant XP. */
    suspend fun update(task: Task) { dao.update(task) }

    /**
     * Persists edited fields and status as one transaction. A task earns XP only on a
     * transition into DONE; editing an already completed task never awards XP again.
     */
    suspend fun updateWithStatus(task: Task, status: TaskStatus) {
        val awards = db.withTransaction {
            val wasDone = task.status == TaskStatus.DONE
            val isDone = status == TaskStatus.DONE
            val updated = task.copy(
                status = status,
                completedAt = when {
                    !isDone -> null
                    wasDone -> task.completedAt
                    else -> LocalDateTime.now()
                },
            )
            dao.update(updated)
            if (isDone && !wasDone) {
                listOf(gamification.awardInTx(XpActivityType.TASK, task.id))
            } else {
                emptyList()
            }
        }
        gamification.publish(awards)
    }

    suspend fun delete(task: Task) = dao.delete(task)

    suspend fun setStatus(task: Task, status: TaskStatus) {
        val awards = db.withTransaction {
            val wasDone = task.status == TaskStatus.DONE
            val isDone = status == TaskStatus.DONE
            dao.update(
                task.copy(
                    status = status,
                    completedAt = when {
                        !isDone -> null
                        wasDone -> task.completedAt
                        else -> LocalDateTime.now()
                    },
                ),
            )
            if (isDone && !wasDone) listOf(gamification.awardInTx(XpActivityType.TASK, task.id)) else emptyList()
        }
        gamification.publish(awards)
    }
}
