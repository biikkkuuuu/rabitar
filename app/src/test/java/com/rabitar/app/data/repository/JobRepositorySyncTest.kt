package com.rabitar.app.data.repository

import com.rabitar.app.data.model.ApplicationItem
import com.rabitar.app.data.model.ChatMessage
import com.rabitar.app.data.model.Job
import com.rabitar.app.data.model.ReferralDraft
import com.rabitar.app.data.model.UserProfile
import com.rabitar.app.data.remote.RabitarRemoteClient
import com.rabitar.app.domain.usecase.MatchJobUseCase
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

class JobRepositorySyncTest {

    private lateinit var originalRemoteClient: RabitarRemoteClient
    private lateinit var originalJobs: List<Job>
    private lateinit var originalProfile: UserProfile
    private lateinit var fakeClient: FakeRabitarRemoteClient

    @Before
    fun setUp() {
        originalRemoteClient = JobRepository.remoteClient
        originalJobs = JobRepository.jobs.toList()
        originalProfile = JobRepository.userProfile
        fakeClient = FakeRabitarRemoteClient()
        JobRepository.remoteClient = fakeClient
        JobRepository.resetSyncStateForTest()
    }

    @After
    fun tearDown() {
        JobRepository.remoteClient = originalRemoteClient
        JobRepository.restoreJobsForTest(originalJobs)
        JobRepository.userProfile = originalProfile
        JobRepository.resetSyncStateForTest()
    }

    @Test
    fun refreshJobs_offline_returnsFalseAndPreservesCuratedJobs() = runBlocking {
        fakeClient.fetchJobsResult = Result.success(listOf(sampleJob(id = "remote-1")))

        val updated = JobRepository.refreshJobs(isOnline = false)

        assertFalse(updated)
        assertEquals(0, fakeClient.fetchJobsCalls)
        assertFalse(JobRepository.isBackendConnected)
        assertFalse(JobRepository.isSyncingJobs)
        assertEquals("Offline — showing saved jobs", JobRepository.lastSyncMessage)
        assertEquals(originalJobs, JobRepository.jobs.toList())
    }

    @Test
    fun refreshJobs_backendFailure_returnsFalseAndPreservesLocalJobsAndClearsConnected() = runBlocking {
        // First mark backend connected via an empty 200 response.
        fakeClient.fetchJobsResult = Result.success(emptyList())
        JobRepository.refreshJobs(isOnline = true)
        assertTrue(JobRepository.isBackendConnected)

        fakeClient.fetchJobsResult = Result.failure(IOException("Connection refused"))

        val updated = JobRepository.refreshJobs(isOnline = true)

        assertFalse(updated)
        assertFalse(JobRepository.isBackendConnected)
        assertFalse(JobRepository.isSyncingJobs)
        assertEquals("Backend unreachable — showing local jobs", JobRepository.lastSyncMessage)
        assertEquals(originalJobs, JobRepository.jobs.toList())
    }

    @Test
    fun refreshJobs_emptyBackendResponse_doesNotWipeLocalJobs() = runBlocking {
        fakeClient.fetchJobsResult = Result.success(emptyList())

        val updated = JobRepository.refreshJobs(isOnline = true)

        assertFalse(updated)
        assertTrue(JobRepository.isBackendConnected)
        assertFalse(JobRepository.isSyncingJobs)
        assertEquals("No new remote jobs — keeping local jobs", JobRepository.lastSyncMessage)
        assertEquals(originalJobs, JobRepository.jobs.toList())
    }

    @Test
    fun refreshJobs_success_mergesJobsPreservesIsSavedAndSetsConnected() = runBlocking {
        val savedOriginal = originalJobs.first { it.isSaved }
        val remoteSavedOverlap = sampleJob(
            id = savedOriginal.id,
            title = "Updated iOS Internship",
            matchScore = 88,
            isSaved = false
        )
        val duplicateOverlap = sampleJob(
            id = savedOriginal.id,
            title = "Duplicate Should Be Ignored",
            matchScore = 70,
            isSaved = false
        )
        val newRemoteJob = sampleJob(
            id = "remote-99",
            title = "Kotlin Backend Intern",
            matchScore = 84,
            isSaved = false
        )
        fakeClient.fetchJobsResult = Result.success(
            listOf(remoteSavedOverlap, duplicateOverlap, newRemoteJob)
        )

        val updated = JobRepository.refreshJobs(isOnline = true, syncRemote = false)

        assertTrue(updated)
        assertTrue(JobRepository.isBackendConnected)
        assertFalse(JobRepository.isSyncingJobs)
        assertEquals("Synced 2 live jobs", JobRepository.lastSyncMessage)
        assertEquals(listOf(savedOriginal.id, "remote-99"), JobRepository.jobs.map { it.id })

        val mergedSaved = JobRepository.jobs.first { it.id == savedOriginal.id }
        assertTrue(mergedSaved.isSaved)
        assertEquals("Updated iOS Internship", mergedSaved.title)
        assertEquals(88, mergedSaved.matchScore)

        val mergedNew = JobRepository.jobs.first { it.id == "remote-99" }
        assertFalse(mergedNew.isSaved)
        assertEquals(84, mergedNew.matchScore)
    }

    @Test
    fun refreshJobs_successWithZeroMatchScore_computesFallbackRubricScore() = runBlocking {
        val profile = UserProfile(
            name = "Aarav",
            role = "Android Engineer",
            field = "Android",
            workType = "Internship",
            preferredLocation = "Remote",
            stage = "Fresher",
            skills = listOf("kotlin", "compose", "android")
        )
        JobRepository.userProfile = profile

        val unscoredJob = sampleJob(
            id = "remote-zero-score",
            title = "Junior Android Engineer",
            matchReason = "Uses Kotlin and Compose for Android apps.",
            location = "Remote",
            regionTag = "Global",
            globalPerk = "Remote",
            matchScore = 0,
            type = "Internship",
            level = "Fresher"
        )
        fakeClient.fetchJobsResult = Result.success(listOf(unscoredJob))

        val expectedScore = MatchJobUseCase()(profile, unscoredJob)
        val updated = JobRepository.refreshJobs(isOnline = true)

        assertTrue(updated)
        assertEquals(1, JobRepository.jobs.size)
        val stored = JobRepository.jobs.single()
        assertEquals(expectedScore, stored.matchScore)
        assertTrue(stored.matchScore in 20..99)
    }

    @Test
    fun refreshJobs_syncRemoteFailure_stillFetchesJobsBestEffort() = runBlocking {
        fakeClient.syncJobsResult = Result.failure(IOException("sync timed out"))
        fakeClient.fetchJobsResult = Result.success(listOf(sampleJob(id = "remote-42", matchScore = 90)))

        val updated = JobRepository.refreshJobs(isOnline = true, syncRemote = true)

        assertTrue(updated)
        assertEquals(1, fakeClient.syncJobsCalls)
        assertEquals(1, fakeClient.fetchJobsCalls)
        assertTrue(JobRepository.isBackendConnected)
        assertEquals(listOf("remote-42"), JobRepository.jobs.map { it.id })
    }

    private fun sampleJob(
        id: String,
        title: String = "Android Intern",
        company: String = "Rabitar Labs",
        level: String = "Fresher",
        type: String = "Internship",
        location: String = "Remote, India",
        regionTag: String = "India",
        globalPerk: String = "Remote",
        matchReason: String = "Strong Kotlin alignment.",
        matchScore: Int = 85,
        isSaved: Boolean = false
    ): Job = Job(
        id = id,
        title = title,
        company = company,
        level = level,
        type = type,
        location = location,
        regionTag = regionTag,
        globalPerk = globalPerk,
        salary = "₹25K / Mo",
        matchReason = matchReason,
        matchScore = matchScore,
        isSaved = isSaved
    )

    private class FakeRabitarRemoteClient : RabitarRemoteClient {
        var fetchJobsCalls: Int = 0
        var syncJobsCalls: Int = 0
        var fetchJobsResult: Result<List<Job>> = Result.success(emptyList())
        var syncJobsResult: Result<Int> = Result.success(0)

        override suspend fun checkHealth(): Result<Boolean> = Result.success(true)

        override suspend fun fetchJobs(
            region: String?,
            perk: String?,
            query: String?,
            limit: Int,
            offset: Int
        ): Result<List<Job>> {
            fetchJobsCalls++
            return fetchJobsResult
        }

        override suspend fun syncJobs(
            maxPerSource: Int,
            useSeedFallback: Boolean
        ): Result<Int> {
            syncJobsCalls++
            return syncJobsResult
        }

        override suspend fun chat(
            prompt: String,
            profile: UserProfile,
            history: List<ChatMessage>
        ): Result<String> = Result.success("ok")

        override suspend fun generateOutreach(
            job: Job,
            profile: UserProfile
        ): Result<ReferralDraft> = Result.failure(UnsupportedOperationException())

        override suspend fun fetchApplications(): Result<List<ApplicationItem>> =
            Result.success(emptyList())

        override suspend fun upsertProfile(profile: UserProfile): Result<UserProfile> =
            Result.success(profile)
    }
}
