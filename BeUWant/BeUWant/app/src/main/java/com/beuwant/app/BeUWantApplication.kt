package com.beuwant.app

import android.app.Application
import com.beuwant.app.notifications.Notifier

class BeUWantApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        Notifier.createChannels(this)
    }
}
