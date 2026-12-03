package com.beuwant.app.ui.screens.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beuwant.app.AppContainer
import com.beuwant.app.data.repository.FocusConfig
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class SettingsViewModel(private val c: AppContainer) : ViewModel() {
    var name by mutableStateOf("")
        private set
    var config by mutableStateOf(FocusConfig())
        private set
    var loaded by mutableStateOf(false)
        private set

    init {
        viewModelScope.launch {
            name = c.gamification.profile.first().username
            config = c.focus.config.first()
            loaded = true
        }
    }

    fun updateName(value: String) { name = value.take(24) }

    fun adjust(focus: Int = 0, short: Int = 0, long: Int = 0) {
        val next = FocusConfig(
            (config.focusMin + focus).coerceIn(1, 180),
            (config.shortMin + short).coerceIn(1, 60),
            (config.longMin + long).coerceIn(1, 120),
        )
        config = next
        viewModelScope.launch { c.focus.setConfig(next) }
    }

    fun saveName() { viewModelScope.launch { c.gamification.setUsername(name) } }
}
