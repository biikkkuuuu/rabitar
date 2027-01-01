package com.rabitar.app.data.repository

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.rabitar.app.BuildConfig
import com.rabitar.app.data.local.SessionManager
import com.rabitar.app.data.model.ApplicationItem
import com.rabitar.app.data.model.ChatMessage
import com.rabitar.app.data.model.Job
import com.rabitar.app.data.model.OutreachPersona
import com.rabitar.app.data.model.ReferralDraft
import com.rabitar.app.data.model.ResumeVersion
import com.rabitar.app.data.model.UserProfile
import com.rabitar.app.data.remote.AiChatService
import com.rabitar.app.data.remote.RabitarApiClient
import com.rabitar.app.data.remote.RabitarRemoteClient
import com.rabitar.app.domain.usecase.AiRequest
import com.rabitar.app.domain.usecase.AiRoutingConfig
import com.rabitar.app.domain.usecase.AiTaskType
import com.rabitar.app.domain.usecase.CvCriticUseCase
import com.rabitar.app.domain.usecase.CvCritiqueInput
import com.rabitar.app.domain.usecase.CvCritiqueReport
import com.rabitar.app.domain.usecase.HybridAiRouter
import com.rabitar.app.domain.usecase.MatchJobUseCase
import com.rabitar.app.domain.usecase.RemoteModelClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

object JobRepository {
    private var session: SessionManager? = null
    private val cvCriticUseCase = CvCriticUseCase()
    private val matchJobUseCase = MatchJobUseCase()
    internal var remoteClient: RabitarRemoteClient = RabitarApiClient()

    private var _userProfile by mutableStateOf(UserProfile())
    var userProfile: UserProfile
        get() = _userProfile
        set(value) {
            _userProfile = value
            session?.userProfile = value
        }

    private var _isOnboardingDone by mutableStateOf(false)
    val isOnboardingDone: Boolean
        get() = _isOnboardingDone
    val hasCompletedOrSkippedOnboarding: Boolean
        get() = _isOnboardingDone || (session?.hasCompletedOrSkippedOnboarding == true)

    private var _resumeUploaded by mutableStateOf(false)
    var resumeUploaded: Boolean
        get() = _resumeUploaded
        set(value) {
            _resumeUploaded = value
            session?.resumeUploaded = value
        }
    var isDarkMode by mutableStateOf(false)
        private set
    var geminiApiKey by mutableStateOf(BuildConfig.GEMINI_API_KEY)
        private set
    var isAiTyping by mutableStateOf(false)
        private set
    var isBackendConnected by mutableStateOf(false)
        private set
    var isSyncingJobs by mutableStateOf(false)
        private set
    var lastSyncMessage by mutableStateOf<String?>(null)
        private set
    var isGmailConnected by mutableStateOf(false)
    var isRecruiterVisible by mutableStateOf(true)
    var showResumeToRecruiters by mutableStateOf(true)
    var isWhatsAppConnected by mutableStateOf(false)
    var autoApplyViaEmail by mutableStateOf(true)
    var autoApplyViaForms by mutableStateOf(true)
    var notifyNewJobs by mutableStateOf(true)
    var notifyUpdates by mutableStateOf(true)
    var notifyWeeklySummary by mutableStateOf(false)
    var activeAutoApplyJobId by mutableStateOf<String?>(null)

    fun clearApplicationHistory() {
        applications.clear()
        activeAutoApplyJobId = null
        persistApplications()
    }

    fun signOutOrDeleteLocalAccount() {
        applications.clear()
        referrals.clear()
        chatMessages.clear()
        skippedJobIds.clear()
        matchedJobIds.clear()
        activeAutoApplyJobId = null
        isGmailConnected = false
        isWhatsAppConnected = false
        _userProfile = UserProfile()
        _resumeUploaded = false
        _isOnboardingDone = false
        session?.clearSession()
    }

    val chatMessages = mutableStateListOf<ChatMessage>()
    val skippedJobIds = mutableStateListOf<String>()
    val matchedJobIds = mutableStateListOf<String>()

    val jobs = mutableStateListOf(
        Job(
            id = "1",
            title = "iOS App Development Internship",
            company = "Celer Commerce",
            level = "Fresher",
            type = "Internship",
            location = "Remote, India",
            regionTag = "India",
            globalPerk = "Remote",
            countryFormat = "India",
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
            regionTag = "India",
            globalPerk = "",
            countryFormat = "India",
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
            title = "Junior Android Engineer",
            company = "NordStack GmbH",
            level = "Junior",
            type = "Full-time",
            location = "Berlin, Germany",
            regionTag = "Global",
            globalPerk = "Visa Sponsored",
            countryFormat = "EU",
            salary = "€48K - €58K / Yr",
            source = "Relocation",
            matchReason = "Matches your Kotlin skills with full EU Blue Card visa sponsorship.",
            matchScore = 89,
            isHiddenJob = false,
            isFeatured = true,
            isSaved = false,
            totalQuestions = 6
        ),
        Job(
            id = "4",
            title = "Open Source AI Fellowship",
            company = "Foundry Labs",
            level = "Fellow",
            type = "Fellowship",
            location = "London, UK",
            regionTag = "Global",
            globalPerk = "Fellowship",
            countryFormat = "UK",
            salary = "£3,200 / Mo",
            source = "Direct post",
            matchReason = "Python & backend fundamentals qualify you for the 12-week paid fellowship.",
            matchScore = 91,
            isHiddenJob = true,
            isFeatured = false,
            isSaved = false,
            totalQuestions = 5
        )
    )

    private val curatedFallbackJobs: List<Job> = jobs.toList()

    val applications = mutableStateListOf(
        ApplicationItem("a1", "1", "Web Developer", "NexUX Tech", "Interview", "20 Aug", 7, 7, "v1.1 · India"),
        ApplicationItem("a2", "3", "Junior Android Engineer", "NordStack GmbH", "Task", "12 Sep", 6, 6, "v1.2 · EU Europass")
    )

    val referrals = mutableStateListOf(
        ReferralDraft(
            id = "r1",
            company = "Celer Commerce",
            role = "iOS App Development Internship",
            recipientHint = "Engineering Team at Celer Commerce",
            messagesByPersona = mapOf(
                OutreachPersona.Recruiter to "Hi! I applied for the iOS Internship at Celer Commerce. With my Java & Python foundation, I can ramp up on Swift fast—happy to share my tailored CV.",
                OutreachPersona.HR to "Hello HR team, I'm excited about the iOS Internship opening at Celer Commerce. Attached my fresher resume tailored for your mobile stack.",
                OutreachPersona.HiringManager to "Hi! Saw your team is building mobile commerce tools. My Kotlin/Java background aligns well—would love 5 mins to discuss the iOS intern role.",
                OutreachPersona.Referral to "Hey! I noticed the iOS Internship at Celer Commerce. Would you be open to referring me if my profile looks like a fit?"
            )
        ),
        ReferralDraft(
            id = "r2",
            company = "NordStack GmbH",
            role = "Junior Android Engineer (Visa Sponsored)",
            recipientHint = "Talent Partner at NordStack Berlin",
            messagesByPersona = mapOf(
                OutreachPersona.Recruiter to "Hello! I'm an Android/Kotlin developer interested in the Berlin Junior Android role (visa-sponsored). Sharing my EU-formatted CV.",
                OutreachPersona.HR to "Hi HR Team, I'd love to be considered for the Junior Android Engineer role at NordStack with relocation support.",
                OutreachPersona.HiringManager to "Hi! I build Jetpack Compose apps in Kotlin and would love to contribute to NordStack's Android product.",
                OutreachPersona.Referral to "Hi! Reaching out regarding the Junior Android opening at NordStack Berlin—could you point me toward a referral?"
            )
        )
    )

    val resumeVersions = mutableStateListOf(
        ResumeVersion("rv1", "v1.0 · Master", "General Tech Profile", "Master CV", "India", "Today"),
        ResumeVersion("rv2", "v1.1 · Tailored", "iOS App Development Internship", "Celer Commerce", "India", "Today"),
        ResumeVersion("rv3", "v1.2 · Europass", "Junior Android Engineer", "NordStack GmbH", "EU", "Today")
    )

    val activeDeckJobs: List<Job>
        get() = jobs.filter { it.id !in skippedJobIds && it.id !in matchedJobIds }

    val activeFillingApp: ApplicationItem?
        get() = applications.firstOrNull { it.stage == "Filling" || it.stage == "Ready" }

    val activeBadgeCount: Int
        get() = applications.count { it.stage == "Filling" || it.stage == "Ready" }

    fun initSession(sessionManager: SessionManager) {
        session = null
        isDarkMode = sessionManager.isDarkMode
        val savedKey = sessionManager.geminiApiKey
        if (savedKey.isNotBlank()) {
            geminiApiKey = savedKey
        }
        _isOnboardingDone = sessionManager.hasCompletedOrSkippedOnboarding
        _resumeUploaded = sessionManager.resumeUploaded
        sessionManager.userProfile?.let { _userProfile = it }
        sessionManager.applications?.let {
            applications.clear()
            applications.addAll(it)
        }
        sessionManager.referrals?.let {
            referrals.clear()
            referrals.addAll(it)
        }
        sessionManager.resumeVersions?.let {
            resumeVersions.clear()
            resumeVersions.addAll(it)
        }
        sessionManager.skippedJobIds?.let {
            skippedJobIds.clear()
            skippedJobIds.addAll(it)
        }
        sessionManager.matchedJobIds?.let {
            matchedJobIds.clear()
            matchedJobIds.addAll(it)
        }
        session = sessionManager
    }

    private fun persistApplications() {
        session?.applications = applications.toList()
    }

    private fun persistReferrals() {
        session?.referrals = referrals.toList()
    }

    private fun persistResumeVersions() {
        session?.resumeVersions = resumeVersions.toList()
    }

    private fun persistDeckState() {
        session?.skippedJobIds = skippedJobIds.toList()
        session?.matchedJobIds = matchedJobIds.toList()
    }

    fun markOnboardingDone() {
        _isOnboardingDone = true
        session?.hasCompletedOrSkippedOnboarding = true
    }

    fun skipOnboarding() {
        _isOnboardingDone = true
        session?.hasCompletedOrSkippedOnboarding = true
    }

    fun updateDarkMode(enabled: Boolean) {
        isDarkMode = enabled
        session?.isDarkMode = enabled
    }

    fun saveGeminiApiKey(key: String) {
        val trimmed = key.trim()
        geminiApiKey = trimmed
        session?.geminiApiKey = trimmed
    }

    fun setPreferredCvFormat(format: String) {
        userProfile = userProfile.copy(preferredCvFormat = format)
    }

    fun critiqueCvForJob(job: Job): CvCritiqueReport =
        cvCriticUseCase(CvCritiqueInput(profile = userProfile, job = job))

    suspend fun refreshJobs(
        isOnline: Boolean = true,
        syncRemote: Boolean = false
    ): Boolean {
        if (!isOnline) {
            isBackendConnected = false
            lastSyncMessage = "Offline — showing saved jobs"
            return false
        }
        if (isSyncingJobs) return false

        isSyncingJobs = true
        try {
            if (syncRemote) {
                try {
                    remoteClient.syncJobs()
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Exception) {
                    // Best-effort sync; still attempt to fetch existing remote jobs.
                }
            }

            val fetchResult = remoteClient.fetchJobs(limit = 50)
            if (fetchResult.isFailure) {
                isBackendConnected = false
                lastSyncMessage = "Backend unreachable — showing local jobs"
                return false
            }

            val remoteJobs = fetchResult.getOrNull().orEmpty()
            if (remoteJobs.isEmpty()) {
                isBackendConnected = true
                lastSyncMessage = "No new remote jobs — keeping local jobs"
                return false
            }

            val savedIds = buildSet {
                jobs.forEach { if (it.isSaved) add(it.id) }
                remoteJobs.forEach { if (it.isSaved) add(it.id) }
            }
            val profileSnapshot = userProfile
            val seenIds = HashSet<String>(remoteJobs.size)
            val merged = ArrayList<Job>(remoteJobs.size)

            for (job in remoteJobs) {
                if (job.id.isBlank() || !seenIds.add(job.id)) continue
                val resolvedScore = if (job.matchScore <= 0) {
                    matchJobUseCase(profileSnapshot, job)
                } else {
                    job.matchScore
                }
                merged.add(
                    job.copy(
                        matchScore = resolvedScore,
                        isSaved = job.id in savedIds
                    )
                )
            }

            if (merged.isEmpty()) {
                isBackendConnected = true
                lastSyncMessage = "No new remote jobs — keeping local jobs"
                return false
            }

            jobs.clear()
            jobs.addAll(merged)
            isBackendConnected = true
            lastSyncMessage = "Synced ${merged.size} live jobs"
            return true
        } finally {
            isSyncingJobs = false
        }
    }

    internal fun restoreJobsForTest(snapshot: List<Job>) {
        jobs.clear()
        jobs.addAll(snapshot)
    }

    internal fun resetSyncStateForTest() {
        isBackendConnected = false
        isSyncingJobs = false
        lastSyncMessage = null
    }

    fun sendUserChat(prompt: String, scope: CoroutineScope, isOnline: Boolean = true) {
        val clean = prompt.trim()
        if (clean.isEmpty() || isAiTyping) return

        val priorHistory = chatMessages.toList()
        val apiKeySnapshot = geminiApiKey
        chatMessages.add(ChatMessage("u_${chatMessages.size}", clean, isUser = true))
        isAiTyping = true

        val taskType = if (clean.length > 80) AiTaskType.CHAT_COMPLEX else AiTaskType.CHAT_SIMPLE
        val router = HybridAiRouter(
            freeGeminiClient = RemoteModelClient { cleanPrompt, _ ->
                AiChatService.chat(
                    apiKey = apiKeySnapshot,
                    userPrompt = cleanPrompt,
                    profile = userProfile,
                    jobs = jobs.toList(),
                    history = priorHistory
                )
            }
        )

        scope.launch {
            try {
                if (apiKeySnapshot.isBlank() && isOnline && isBackendConnected) {
                    val backendReply = remoteClient.chat(clean, userProfile, priorHistory)
                        .getOrNull()
                        ?.trim()
                        .orEmpty()
                    if (backendReply.isNotEmpty()) {
                        chatMessages.add(ChatMessage("a_${chatMessages.size}", backendReply, isUser = false))
                        return@launch
                    }
                }
                val result = router.execute(
                    request = AiRequest(taskType = taskType, prompt = clean),
                    config = AiRoutingConfig(
                        isOnline = isOnline,
                        freeGeminiApiKey = apiKeySnapshot
                    ),
                    localFallback = {
                        when {
                            !isOnline -> "You're offline. Saved jobs and CV tools still work."
                            apiKeySnapshot.isBlank() -> "Add your free Gemini API key in Chat Settings to chat with live AI."
                            else -> "Couldn't reach AI right now. Try again shortly."
                        }
                    }
                )
                chatMessages.add(ChatMessage("a_${chatMessages.size}", result.text, isUser = false))
            } finally {
                isAiTyping = false
            }
        }
    }

    fun skipJob(jobId: String) {
        if (jobId !in skippedJobIds) {
            skippedJobIds.add(jobId)
            persistDeckState()
        }
    }

    fun resetDeck() {
        skippedJobIds.clear()
        matchedJobIds.clear()
        persistDeckState()
    }

    fun toggleSave(jobId: String) {
        val index = jobs.indexOfFirst { it.id == jobId }
        if (index != -1) {
            val current = jobs[index]
            jobs[index] = current.copy(isSaved = !current.isSaved)
        }
    }

    fun startAutoApply(job: Job) {
        activeAutoApplyJobId = job.id
        var deckChanged = false
        if (job.id !in matchedJobIds) {
            matchedJobIds.add(job.id)
            deckChanged = true
        }
        val versionTag = "v1.${resumeVersions.size + 1} · ${job.countryFormat}"
        val now = System.currentTimeMillis()
        var versionsChanged = false
        if (resumeVersions.none { it.company == job.company && it.targetRole == job.title }) {
            resumeVersions.add(
                0,
                ResumeVersion(
                    id = "rv_${job.id}_$now",
                    versionTag = versionTag,
                    targetRole = job.title,
                    company = job.company,
                    countryFormat = job.countryFormat,
                    createdAt = "Just now"
                )
            )
            versionsChanged = true
        }

        var applicationsChanged = false
        val existingIndex = applications.indexOfFirst { it.jobId == job.id }
        if (existingIndex == -1) {
            applications.add(
                0,
                ApplicationItem(
                    id = "a_${job.id}_$now",
                    jobId = job.id,
                    jobTitle = job.title,
                    company = job.company,
                    stage = "Filling",
                    date = "Today",
                    filledCount = 2,
                    totalQuestions = job.totalQuestions,
                    cvVersionTag = versionTag
                )
            )
            applicationsChanged = true
        }

        if (deckChanged) persistDeckState()
        if (versionsChanged) persistResumeVersions()
        if (applicationsChanged) persistApplications()
    }

    fun updateFillingProgress(jobId: String, filled: Int, total: Int) {
        val index = applications.indexOfFirst { it.jobId == jobId }
        if (index != -1) {
            val current = applications[index]
            val nextStage = if (filled >= total) "Ready" else "Filling"
            applications[index] = current.copy(
                filledCount = filled.coerceAtMost(total),
                totalQuestions = total,
                stage = nextStage
            )
            persistApplications()
        }
    }

    fun approveAndSubmit(job: Job) {
        val index = applications.indexOfFirst { it.jobId == job.id }
        if (index != -1) {
            applications[index] = applications[index].copy(
                filledCount = job.totalQuestions,
                totalQuestions = job.totalQuestions,
                stage = "Applied",
                date = "Just now"
            )
            persistApplications()
        } else {
            applyToJob(job)
        }
    }

    fun applyToJob(job: Job) {
        val existingIndex = applications.indexOfFirst { it.jobId == job.id }
        if (existingIndex == -1) {
            applications.add(
                0,
                ApplicationItem(
                    id = "a_${job.id}_${System.currentTimeMillis()}",
                    jobId = job.id,
                    jobTitle = job.title,
                    company = job.company,
                    stage = "Applied",
                    date = "Today",
                    filledCount = job.totalQuestions,
                    totalQuestions = job.totalQuestions,
                    cvVersionTag = "v1.1 · ${job.countryFormat}"
                )
            )
            persistApplications()
        }
    }

    fun markReferralSent(referralId: String) {
        val index = referrals.indexOfFirst { it.id == referralId }
        if (index != -1) {
            val current = referrals[index]
            referrals[index] = current.copy(isSent = true)
            persistReferrals()
        }
    }
}
