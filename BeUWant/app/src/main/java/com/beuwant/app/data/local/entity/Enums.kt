package com.beuwant.app.data.local.entity

enum class ScheduleStatus { PENDING, COMPLETED }
enum class TaskStatus { TODO, IN_PROGRESS, DONE }
enum class TaskPriority { LOW, MEDIUM, HIGH }
enum class RecurrenceType { NONE, DAILY, WEEKLY }
enum class SessionType { FOCUS, SHORT_BREAK, LONG_BREAK }
enum class XpActivityType { SCHEDULE, TASK, FOCUS_SESSION, DAILY_COMPLETE }
