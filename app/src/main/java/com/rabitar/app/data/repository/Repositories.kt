package com.rabitar.app.data.repository

import androidx.compose.runtime.mutableStateListOf
import com.rabitar.app.data.model.ApplicationItem
import com.rabitar.app.data.model.Job

object JobRepository {
    val jobs = mutableStateListOf(
        Job(
            id = "1",
            title = "Web Developer",
            company = "NexUX Tech",
            level = "Senior",
            type = "Full-time work",
            location = "Remote",
            salary = "₹10L - ₹24L / Yr",
            source = "LinkedIn",
            matchScore = 92,
            isFeatured = true,
            isSaved = true
        ),
        Job(
            id = "2",
            title = "Product Designer",
            company = "StudioCraft",
            level = "Mid-level",
            type = "Contract",
            location = "Bengaluru",
            salary = "₹8L - ₹15L / Yr",
            source = "Wellfound",
            matchScore = 84,
            isFeatured = false,
            isSaved = false
        ),
        Job(
            id = "3",
            title = "Android / Kotlin Intern",
            company = "Rabitar Labs",
            level = "Fresher",
            type = "Internship",
            location = "Remote",
            salary = "₹15K - ₹25K / Mo",
            source = "LinkedIn",
            matchScore = 95,
            isFeatured = true,
            isSaved = false
        ),
        Job(
            id = "4",
            title = "Frontend Developer",
            company = "PixelFlow",
            level = "Junior",
            type = "Full-time work",
            location = "Hybrid • Noida",
            salary = "₹5L - ₹9L / Yr",
            source = "Indeed",
            matchScore = 78,
            isFeatured = false,
            isSaved = false
        )
    )

    val applications = mutableStateListOf(
        ApplicationItem("a1", "Web Developer", "NexUX Tech", "Interview", "20 Aug"),
        ApplicationItem("a2", "Android / Kotlin Intern", "Rabitar Labs", "Task", "12 Sep")
    )

    fun toggleSave(jobId: String) {
        val index = jobs.indexOfFirst { it.id == jobId }
        if (index != -1) {
            val current = jobs[index]
            jobs[index] = current.copy(isSaved = !current.isSaved)
        }
    }

    fun applyToJob(job: Job) {
        val alreadyApplied = applications.any { it.jobTitle == job.title && it.company == job.company }
        if (!alreadyApplied) {
            applications.add(
                0,
                ApplicationItem(
                    id = "a${applications.size + 1}",
                    jobTitle = job.title,
                    company = job.company,
                    stage = "Applied",
                    date = "Today"
                )
            )
        }
    }
}
