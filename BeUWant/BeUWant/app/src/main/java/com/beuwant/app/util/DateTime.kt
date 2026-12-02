package com.beuwant.app.util

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow

private val dayFormatter: DateTimeFormatter by lazy { DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault()) }
private val longFormatter: DateTimeFormatter by lazy { DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.getDefault()) }
private val timeFormatter: DateTimeFormatter by lazy { DateTimeFormatter.ofPattern("HH:mm") }

fun LocalDate.short(): String = format(dayFormatter)
fun LocalDate.long(): String = format(longFormatter)
fun LocalTime.hm(): String = format(timeFormatter)

fun Long.toLocalDateTime(): LocalDateTime =
    LocalDateTime.ofInstant(Instant.ofEpochMilli(this), ZoneId.systemDefault())

fun LocalDateTime.toEpochMillis(): Long =
    atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

fun LocalDate.weekStart(): LocalDate = minusDays((dayOfWeek.value - 1).toLong())

fun greetingFor(hour: Int): String = when (hour) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    in 17..20 -> "Good evening"
    else -> "Good night"
}

fun formatDuration(totalSeconds: Int): String {
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    return if (h > 0) "${h}h ${m}m" else "${m}m"
}

/** Emits today's date and re-checks once a minute, so the UI follows midnight and timezone changes. */
fun todayFlow(): Flow<LocalDate> = flow {
    while (true) {
        emit(LocalDate.now())
        delay(60_000)
    }
}.distinctUntilChanged()
