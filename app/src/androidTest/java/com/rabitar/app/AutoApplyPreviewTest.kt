package com.rabitar.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rabitar.app.data.model.ApplicationItem
import com.rabitar.app.data.model.Job
import com.rabitar.app.data.model.UserProfile
import com.rabitar.app.data.repository.JobRepository
import com.rabitar.app.domain.usecase.CvGenerator
import com.rabitar.app.ui.screens.AutoApplySheet
import com.rabitar.app.ui.theme.RabitarTheme
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AutoApplyPreviewTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private var savedGmailConnected: Boolean = false
    private lateinit var savedProfile: UserProfile
    private var savedApplications: List<ApplicationItem> = emptyList()

    private val sampleJob = Job(
        id = "test_eu_job_1",
        title = "Junior Android Engineer",
        company = "Acme Berlin",
        level = "Junior",
        type = "Full-time",
        location = "Berlin, Germany",
        regionTag = "Global",
        globalPerk = "Relocation",
        countryFormat = "EU",
        salary = "EUR 60k",
        totalQuestions = 6
    )

    @Before
    fun setUp() {
        savedGmailConnected = JobRepository.isGmailConnected
        savedProfile = JobRepository.userProfile
        savedApplications = JobRepository.applications.toList()
    }

    @After
    fun tearDown() {
        JobRepository.isGmailConnected = savedGmailConnected
        JobRepository.userProfile = savedProfile
        JobRepository.applications.clear()
        JobRepository.applications.addAll(savedApplications)
    }

    @Test
    fun autoApplySheet_displaysRecruiterPreview() {
        JobRepository.isGmailConnected = false
        JobRepository.userProfile = UserProfile(
            name = "Test Candidate",
            email = "test@example.com",
            skills = listOf("kotlin", "compose"),
            resumeName = "test_master_cv.pdf"
        )

        composeTestRule.setContent {
            RabitarTheme {
                AutoApplySheet(
                    job = sampleJob,
                    onDismiss = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Set up Auto apply")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("WHAT RECRUITERS GET")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("test@example.com")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Application for Junior Android Engineer")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText(CvGenerator.fileNameForJob(sampleJob))
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun approveAndSubmit_updatesApplicationStageAndDismisses() {
        JobRepository.isGmailConnected = true
        JobRepository.userProfile = UserProfile(
            name = "Test Candidate",
            email = "test@example.com",
            skills = listOf("kotlin", "compose"),
            resumeName = "test_master_cv.pdf"
        )

        var dismissed = false

        composeTestRule.setContent {
            RabitarTheme {
                AutoApplySheet(
                    job = sampleJob,
                    onDismiss = { dismissed = true }
                )
            }
        }

        composeTestRule.onNodeWithText("Approve & Submit")
            .performScrollTo()
            .performClick()

        assertTrue(dismissed)
        assertTrue(
            JobRepository.applications.any { it.jobId == sampleJob.id && it.stage == "Applied" }
        )
    }
}
