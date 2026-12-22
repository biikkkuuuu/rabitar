package com.rabitar.app.data.remote

import com.rabitar.app.data.model.Job
import com.rabitar.app.data.model.UserProfile

interface FirebaseService {
    suspend fun fetchJobs(): List<Job>
    suspend fun saveUserProfile(profile: UserProfile): Result<Unit>
    suspend fun uploadResume(fileName: String, bytes: ByteArray): Result<String>
}
