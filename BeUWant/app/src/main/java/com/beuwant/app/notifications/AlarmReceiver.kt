package com.beuwant.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.beuwant.app.BeUWantApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val container = (context.applicationContext as BeUWantApplication).container
        when (intent.action) {
            ACTION_REMINDER -> Notifier.show(
                context, Notifier.CHANNEL_REMINDERS,
                id = intent.getLongExtra(EXTRA_ID, 0L).toInt(),
                title = intent.getStringExtra(EXTRA_TITLE).orEmpty(),
                text = intent.getStringExtra(EXTRA_TEXT).orEmpty(),
            )

            ACTION_FOCUS_END -> {
                val isBreak = intent.getBooleanExtra(EXTRA_IS_BREAK, false)
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        // Record the finished session now so history and XP are right even if the app stays closed.
                        container.focus.finalizeIfElapsed()
                        Notifier.show(
                            context, Notifier.CHANNEL_FOCUS, FOCUS_NOTIFICATION_ID,
                            title = if (isBreak) "Break is over" else "Focus session complete",
                            text = if (isBreak) "Ready for the next round?" else "Nice work. Time for a break.",
                        )
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_REMINDER = "com.beuwant.app.REMINDER"
        const val ACTION_FOCUS_END = "com.beuwant.app.FOCUS_END"
        const val EXTRA_ID = "id"
        const val EXTRA_TITLE = "title"
        const val EXTRA_TEXT = "text"
        const val EXTRA_IS_BREAK = "is_break"
        const val FOCUS_NOTIFICATION_ID = 1
    }
}
