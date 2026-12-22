package com.rabitar.app.domain.usecase

import com.rabitar.app.data.model.Job
import com.rabitar.app.data.model.UserProfile

class MatchJobUseCase {
    operator fun invoke(profile: UserProfile, job: Job): Int {
        if (profile.skills.isEmpty()) return job.matchScore
        val matched = profile.skills.count { skill ->
            job.title.contains(skill, ignoreCase = true) ||
                job.matchReason.contains(skill, ignoreCase = true)
        }
        return (75 + matched * 6).coerceIn(60, 98)
    }
}
