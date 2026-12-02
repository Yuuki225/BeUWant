package com.beuwant.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import com.beuwant.app.ui.BeUWantApp
import com.beuwant.app.ui.theme.BeUWantTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val container get() = (application as BeUWantApplication).container

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { BeUWantTheme { BeUWantApp() } }

        // Housekeeping once per launch: top up recurring series and re-arm reminders.
        lifecycleScope.launch {
            runCatching {
                container.schedules.extendRecurring()
                container.schedules.rescheduleReminders()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // If a timer finished while the app was closed, record it exactly once.
        lifecycleScope.launch { runCatching { container.focus.finalizeIfElapsed() } }
    }
}
