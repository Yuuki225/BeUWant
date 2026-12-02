package com.beuwant.app.data.repository

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

sealed interface AppEvent {
    data class XpGained(val xp: Int, val newLevel: Int?) : AppEvent
    data class Message(val text: String) : AppEvent
}

/** One-shot UI events (XP toast, level-up dialog, short messages). Nothing is replayed. */
class AppEvents {
    private val _events = MutableSharedFlow<AppEvent>(extraBufferCapacity = 8, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val events: SharedFlow<AppEvent> = _events.asSharedFlow()

    fun emit(event: AppEvent) { _events.tryEmit(event) }
    fun message(text: String) = emit(AppEvent.Message(text))
}
