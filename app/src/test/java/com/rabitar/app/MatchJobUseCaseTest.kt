package com.rabitar.app

import com.rabitar.app.data.model.Job
import com.rabitar.app.data.model.UserProfile
import com.rabitar.app.domain.usecase.MatchJobUseCase
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchJobUseCaseTest {
    @Test
    fun `match score stays within valid range`() {
        val useCase = MatchJobUseCase()
        val profile = UserProfile(skills = listOf("kotlin", "java"))
        val job = Job(
            id = "1",
            title = "Kotlin Android Intern",
            company = "Rabitar",
            level = "Fresher",
            type = "Internship",
            location = "Remote",
            salary = "₹20K / Mo"
        )
        val score = useCase(profile, job)
        assertTrue(score in 60..98)
    }
}
