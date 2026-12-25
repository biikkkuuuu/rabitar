package com.rabitar.app

import android.app.Application
import com.rabitar.app.data.local.SessionManager
import com.rabitar.app.data.network.NetworkMonitor
import com.rabitar.app.data.repository.JobRepository

class RabitarApp : Application() {
    lateinit var networkMonitor: NetworkMonitor
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        networkMonitor = NetworkMonitor(this)
        val session = SessionManager(this)
        JobRepository.initSession(session)
    }

    companion object {
        lateinit var instance: RabitarApp
            private set
    }
}
