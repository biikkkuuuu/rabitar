package com.rabitar.app

import android.app.Application
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import com.rabitar.app.data.local.SessionManager
import com.rabitar.app.data.network.NetworkMonitor
import com.rabitar.app.data.repository.JobRepository
import com.rabitar.app.service.RabitarMessagingService

class RabitarApp : Application() {
    lateinit var networkMonitor: NetworkMonitor
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        networkMonitor = NetworkMonitor(this)
        val session = SessionManager(this)
        JobRepository.initSession(session)
        RabitarMessagingService.ensureNotificationChannel(this)
        runCatching {
            if (FirebaseApp.getApps(this).isNotEmpty()) {
                FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
                    if (!token.isNullOrBlank()) {
                        JobRepository.updateFcmToken(token)
                    }
                }
            }
        }
    }

    companion object {
        lateinit var instance: RabitarApp
            private set
    }
}
