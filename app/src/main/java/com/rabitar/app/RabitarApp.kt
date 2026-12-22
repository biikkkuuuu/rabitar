package com.rabitar.app

import android.app.Application

class RabitarApp : Application() {
    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    companion object {
        lateinit var instance: RabitarApp
            private set
    }
}
