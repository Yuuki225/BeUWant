package com.beuwant.app

import android.app.Application
import com.beuwant.app.data.local.database.AppDatabase

class BeUWantApplication : Application() {
    val database: AppDatabase by lazy { AppDatabase.get(this) }
}
