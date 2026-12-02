package com.beuwant.app.ui.navigation

import java.time.LocalDate

object Routes {
    const val SCHEDULE_FORM = "schedule_form?id={id}&date={date}&task={task}"
    const val TASK_FORM = "task_form?id={id}"
    const val SETTINGS = "settings"

    fun scheduleForm(id: Long = -1L, date: LocalDate? = null, taskId: Long = -1L) =
        "schedule_form?id=$id&date=${date ?: ""}&task=$taskId"

    fun taskForm(id: Long = -1L) = "task_form?id=$id"
}
