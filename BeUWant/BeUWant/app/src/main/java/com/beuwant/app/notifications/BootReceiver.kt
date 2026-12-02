package com.beuwant.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.beuwant.app.BeUWantApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Alarms are lost on reboot and shift on clock/timezone changes, so they are re-armed from the database. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val container = (context.applicationContext as BeUWantApplication).container
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                container.schedules.rescheduleReminders()
                container.focus.rearm()
            } finally {
                pending.finish()
            }
        }
    }
}
