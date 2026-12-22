package com.rabitar.app.data.repository

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.rabitar.app.data.model.ApplicationItem
import com.rabitar.app.data.model.ChatMessage
import com.rabitar.app.data.model.Job
import com.rabitar.app.data.model.ReferralDraft
import com.rabitar.app.data.model.UserProfile

object JobRepository {
    var userProfile by mutableStateOf(UserProfile())
    var resumeUploaded by mutableStateOf(false)
    var isDarkMode by mutableStateOf(false)
    var isGmailConnected by mutableStateOf(false)
    var notifyNewJobs by mutableStateOf(true)
    var notifyUpdates by mutableStateOf(true)
    var activeAutoApplyJobId by mutableStateOf<String?>(null)

    val chatMessages = mutableStateListOf<ChatMessage>()

    fun sendUserChat(prompt: String) {
        val clean = prompt.trim()
        if (clean.isEmpty()) return
        chatMessages.add(ChatMessage("u_${chatMessages.size}", clean, isUser = true))

        val lower = clean.lowercase()
        val reply = when {
            "hidden" in lower -> "Found 1 hidden direct-post role at Jstack (Bhopal) matching your Java/Python skills. Tap Auto apply on the card above!"
            "remote" in lower || "intern" in lower -> "I found ${jobs.count { it.location.contains("Remote", true) }} remote roles matching your ${userProfile.skills.take(3).joinToString(", ")} stack. Tap '10 jobs for you' to batch-apply."
            "resume" in lower || "skill" in lower -> "Your resume (${userProfile.resumeName}) highlights ${userProfile.skills.joinToString(", ")}. Match score is 92%+ on Android & Full-Stack internships."
            "referral" in lower -> "You have ${referrals.size} referral drafts ready in the Referrals tab. Want me to customize one?"
            else -> "Got it! I'm scanning LinkedIn, Internshala, and direct founder posts for \"$clean\". I'll ping you as soon as a 90%+ match drops."
        }
        chatMessages.add(ChatMessage("a_${chatMessages.size}", reply, isUser = false))
    }

    val jobs = mutableStateListOf(
        Job(
            id = "1",
            title = "iOS App Development Internship",
            company = "Celer Commerce",
            level = "Fresher",
            type = "Internship",
            location = "Remote",
            salary = "₹15K - ₹25K / Mo",
            source = "On Internshala",
            matchReason = "Your Java/Python basics will help you pick up Swift quickly in this internship.",
            matchScore = 92,
            isHiddenJob = false,
            isFeatured = true,
            isSaved = true,
            totalQuestions = 7
        ),
        Job(
            id = "2",
            title = "Full Stack Developer Intern",
            company = "Jstack",
            level = "Fresher",
            type = "Internship",
            location = "Bhopal, India",
            salary = "₹12K - ₹20K / Mo",
            source = "Direct post",
            matchReason = "Your knowledge of Java, Python and HTML/CSS aligns with the full-stack tasks.",
            matchScore = 95,
            isHiddenJob = true,
            isFeatured = false,
            isSaved = false,
            totalQuestions = 5
        ),
        Job(
            id = "3",
            title = "Android / Kotlin Developer",
            company = "Rabitar Labs",
            level = "Junior",
            type = "Full-time",
            location = "Remote",
            salary = "₹6L - ₹10L / Yr",
            source = "On LinkedIn",
            matchReason = "Strong match with your Jetpack Compose and Firebase experience.",
            matchScore = 94,
            isHiddenJob = false,
            isFeatured = true,
            isSaved = false,
            totalQuestions = 6
        )
    )

    val applications = mutableStateListOf(
        ApplicationItem("a1", "1", "Web Developer", "NexUX Tech", "Interview", "20 Aug", 7, 7),
        ApplicationItem("a2", "3", "Android / Kotlin Intern", "Rabitar Labs", "Task", "12 Sep", 5, 5)
    )

    val referrals = mutableStateListOf(
        ReferralDraft(
            id = "r1",
            company = "Celer Commerce",
            role = "iOS App Development Internship",
            recipientHint = "Software Engineer at Celer Commerce",
            messagePreview = "Hi! I saw the iOS Internship opening and my Java/Python foundation matches well. Would you be open to referring me?"
        ),
        ReferralDraft(
            id = "r2",
            company = "Jstack",
            role = "Full Stack Developer Intern",
            recipientHint = "Founder at Jstack",
            messagePreview = "Hello! I loved your direct post for the Full Stack Intern role in Bhopal. Sharing my resume—would love to connect."
        )
    )

    val activeFillingApp: ApplicationItem?
        get() = applications.firstOrNull { it.stage == "Filling" }

    val activeBadgeCount: Int
        get() = applications.count { it.stage == "Filling" }

    fun toggleSave(jobId: String) {
        val index = jobs.indexOfFirst { it.id == jobId }
        if (index != -1) {
            val current = jobs[index]
            jobs[index] = current.copy(isSaved = !current.isSaved)
        }
    }

    fun startAutoApply(job: Job) {
        activeAutoApplyJobId = job.id
        val existingIndex = applications.indexOfFirst { it.jobId == job.id }
        if (existingIndex == -1) {
            applications.add(
                0,
                ApplicationItem(
                    id = "a${applications.size + 1}",
                    jobId = job.id,
                    jobTitle = job.title,
                    company = job.company,
                    stage = "Filling",
                    date = "Today",
                    filledCount = 2,
                    totalQuestions = job.totalQuestions
                )
            )
        }
    }

    fun updateFillingProgress(jobId: String, filled: Int, total: Int) {
        val index = applications.indexOfFirst { it.jobId == jobId }
        if (index != -1) {
            val current = applications[index]
            val nextStage = if (filled >= total) "Applied" else "Filling"
            applications[index] = current.copy(
                filledCount = filled.coerceAtMost(total),
                totalQuestions = total,
                stage = nextStage
            )
        }
    }

    fun applyToJob(job: Job) {
        val existingIndex = applications.indexOfFirst { it.jobId == job.id }
        if (existingIndex == -1) {
            applications.add(
                0,
                ApplicationItem(
                    id = "a${applications.size + 1}",
                    jobId = job.id,
                    jobTitle = job.title,
                    company = job.company,
                    stage = "Applied",
                    date = "Today",
                    filledCount = job.totalQuestions,
                    totalQuestions = job.totalQuestions
                )
            )
        }
    }

    fun markReferralSent(referralId: String) {
        val index = referrals.indexOfFirst { it.id == referralId }
        if (index != -1) {
            val current = referrals[index]
            referrals[index] = current.copy(isSent = true)
        }
    }
}
