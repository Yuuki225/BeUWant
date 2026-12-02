package com.beuwant.app.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Uses inexact, doze-friendly alarms on purpose: no exact-alarm permission is needed and battery
 * impact stays low. Android may deliver them a little late; the app never promises to-the-second timing.
 */
class AlarmScheduler(context: Context) {
    private val app = context.applicationContext
    private val alarmManager = app.getSystemService(AlarmManager::class.java)

    fun scheduleReminder(scheduleId: Long, triggerAtMillis: Long, title: String, text: String) {
        val pi = reminderIntent(scheduleId, title, text, create = true) ?: return
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
    }

    fun cancelReminder(scheduleId: Long) {
        reminderIntent(scheduleId, "", "", create = false)?.let { alarmManager.cancel(it); it.cancel() }
    }

    fun scheduleFocusEnd(triggerAtMillis: Long, isBreak: Boolean) {
        val pi = focusIntent(isBreak, create = true) ?: return
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
    }

    fun cancelFocusEnd() {
        focusIntent(false, create = false)?.let { alarmManager.cancel(it); it.cancel() }
    }

    private fun reminderIntent(id: Long, title: String, text: String, create: Boolean): PendingIntent? {
        val intent = Intent(app, AlarmReceiver::class.java)
            .setAction(AlarmReceiver.ACTION_REMINDER)
            .setData(Uri.parse("beuwant://schedule/$id"))
            .putExtra(AlarmReceiver.EXTRA_ID, id)
            .putExtra(AlarmReceiver.EXTRA_TITLE, title)
            .putExtra(AlarmReceiver.EXTRA_TEXT, text)
        return pending(id.toInt(), intent, create)
    }

    private fun focusIntent(isBreak: Boolean, create: Boolean): PendingIntent? {
        val intent = Intent(app, AlarmReceiver::class.java)
            .setAction(AlarmReceiver.ACTION_FOCUS_END)
            .setData(Uri.parse("beuwant://focus"))
            .putExtra(AlarmReceiver.EXTRA_IS_BREAK, isBreak)
        return pending(-1, intent, create)
    }

    private fun pending(requestCode: Int, intent: Intent, create: Boolean): PendingIntent? {
        val flags = PendingIntent.FLAG_IMMUTABLE or
            if (create) PendingIntent.FLAG_UPDATE_CURRENT else PendingIntent.FLAG_NO_CREATE
        return PendingIntent.getBroadcast(app, requestCode, intent, flags)
    }
}
