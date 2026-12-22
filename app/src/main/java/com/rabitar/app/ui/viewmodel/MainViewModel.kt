package com.rabitar.app.ui.viewmodel

import com.rabitar.app.data.model.Job
import com.rabitar.app.data.repository.JobRepository

class MainViewModel {
    val jobs: List<Job> get() = JobRepository.jobs

    fun onToggleSave(jobId: String) {
        JobRepository.toggleSave(jobId)
    }

    fun onStartAutoApply(job: Job) {
        JobRepository.startAutoApply(job)
    }
}
