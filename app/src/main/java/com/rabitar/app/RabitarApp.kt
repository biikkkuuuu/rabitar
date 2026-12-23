package com.rabitar.app

import android.app.Application
import com.rabitar.app.data.local.SessionManager
import com.rabitar.app.data.repository.JobRepository

class RabitarApp : Application() {
    override fun onCreate() {
        super.onCreate()
        instance = this
        val session = SessionManager(this)
        JobRepository.initSession(session)
    }

    companion object {
        lateinit var instance: RabitarApp
            private set
    }
}
