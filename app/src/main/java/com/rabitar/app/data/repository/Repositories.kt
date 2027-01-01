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
import com.rabitar.app.data.remote.ProfileSyncFlags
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object JobRepository {
    private var session: SessionManager? = null
    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val cvCriticUseCase = CvCriticUseCase()
    private val matchJobUseCase = MatchJobUseCase()
    internal var remoteClient: RabitarRemoteClient = RabitarApiClient(
        authTokenProvider = { session?.authToken.orEmpty() }
    )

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
    var isGeneratingOutreach by mutableStateOf(false)
        private set
    var isUploadingResume by mutableStateOf(false)
        private set
    var lastSyncMessage by mutableStateOf<String?>(null)
        private set

    private var _isGmailConnected by mutableStateOf(false)
    var isGmailConnected: Boolean
        get() = _isGmailConnected
        set(value) {
            _isGmailConnected = value
            session?.isGmailConnected = value
        }

    private var _isRecruiterVisible by mutableStateOf(true)
    var isRecruiterVisible: Boolean
        get() = _isRecruiterVisible
        set(value) {
            _isRecruiterVisible = value
            session?.isRecruiterVisible = value
        }

    private var _showResumeToRecruiters by mutableStateOf(true)
    var showResumeToRecruiters: Boolean
        get() = _showResumeToRecruiters
        set(value) {
            _showResumeToRecruiters = value
            session?.showResumeToRecruiters = value
        }

    private var _isWhatsAppConnected by mutableStateOf(false)
    var isWhatsAppConnected: Boolean
        get() = _isWhatsAppConnected
        set(value) {
            _isWhatsAppConnected = value
            session?.isWhatsAppConnected = value
        }

    private var _autoApplyViaEmail by mutableStateOf(true)
    var autoApplyViaEmail: Boolean
        get() = _autoApplyViaEmail
        set(value) {
            _autoApplyViaEmail = value
            session?.autoApplyViaEmail = value
        }

    private var _autoApplyViaForms by mutableStateOf(true)
    var autoApplyViaForms: Boolean
        get() = _autoApplyViaForms
        set(value) {
            _autoApplyViaForms = value
            session?.autoApplyViaForms = value
        }

    private var _notifyNewJobs by mutableStateOf(true)
    var notifyNewJobs: Boolean
        get() = _notifyNewJobs
        set(value) {
            _notifyNewJobs = value
            session?.notifyNewJobs = value
        }

    private var _notifyUpdates by mutableStateOf(true)
    var notifyUpdates: Boolean
        get() = _notifyUpdates
        set(value) {
            _notifyUpdates = value
            session?.notifyUpdates = value
        }

    private var _notifyWeeklySummary by mutableStateOf(false)
    var notifyWeeklySummary: Boolean
        get() = _notifyWeeklySummary
        set(value) {
            _notifyWeeklySummary = value
            session?.notifyWeeklySummary = value
        }

    var activeAutoApplyJobId by mutableStateOf<String?>(null)

    private fun isMongoObjectId(id: String): Boolean =
        id.length == 24 && id.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }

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
        _isGmailConnected = sessionManager.isGmailConnected
        _isWhatsAppConnected = sessionManager.isWhatsAppConnected
        _isRecruiterVisible = sessionManager.isRecruiterVisible
        _showResumeToRecruiters = sessionManager.showResumeToRecruiters
        _autoApplyViaEmail = sessionManager.autoApplyViaEmail
        _autoApplyViaForms = sessionManager.autoApplyViaForms
        _notifyNewJobs = sessionManager.notifyNewJobs
        _notifyUpdates = sessionManager.notifyUpdates
        _notifyWeeklySummary = sessionManager.notifyWeeklySummary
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

    private fun currentFlags(): ProfileSyncFlags = ProfileSyncFlags(
        isRecruiterVisible = _isRecruiterVisible,
        showResumeToRecruiters = _showResumeToRecruiters,
        notifyNewJobs = _notifyNewJobs,
        notifyAppUpdates = _notifyUpdates,
        notifyWeeklySummary = _notifyWeeklySummary,
        isWhatsAppConnected = _isWhatsAppConnected,
        fcmToken = session?.fcmToken?.takeIf { it.isNotBlank() },
        hasCompletedOrSkippedOnboarding = hasCompletedOrSkippedOnboarding
    )

    fun updateFcmToken(token: String) {
        val clean = token.trim()
        if (clean.isEmpty()) return
        session?.fcmToken = clean
        if (session?.authToken?.isNotBlank() == true) {
            syncProfileInBackground()
        }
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
        syncProfileInBackground()
    }

    fun skipOnboarding() {
        _isOnboardingDone = true
        session?.hasCompletedOrSkippedOnboarding = true
        repoScope.launch {
            ensureDevSession()
            syncProfileToBackend()
        }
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
        syncProfileInBackground()
    }

    fun critiqueCvForJob(job: Job): CvCritiqueReport =
        cvCriticUseCase(CvCritiqueInput(profile = userProfile, job = job))

    suspend fun ensureDevSession(
        emailOverride: String? = null,
        nameOverride: String? = null,
        forceRefresh: Boolean = false
    ): Boolean {
        val sess = session ?: return false
        if (!forceRefresh && sess.authToken.isNotBlank()) {
            return true
        }
        val resolvedEmail = (emailOverride ?: userProfile.email)
            .trim()
            .takeIf { it.contains("@") && it.contains(".") }
            ?: "vikash@rabitar.app"
        val resolvedName = (nameOverride ?: userProfile.name).trim().ifBlank { "Rabitar User" }
        val result = remoteClient.devLogin(email = resolvedEmail, name = resolvedName)
        val auth = result.getOrNull() ?: return false
        sess.authToken = auth.token
        return true
    }

    suspend fun authenticateWithDevAccount(email: String, name: String): Boolean {
        val sess = session
        val cleanEmail = email.trim().takeIf { it.contains("@") && it.contains(".") } ?: "vikash@rabitar.app"
        val cleanName = name.trim().ifBlank { "Rabitar User" }
        val result = remoteClient.devLogin(email = cleanEmail, name = cleanName)
        val auth = result.getOrNull() ?: return false
        sess?.authToken = auth.token
        isBackendConnected = true
        syncProfileToBackend()
        return true
    }

    suspend fun bootstrapBackendData(
        isOnline: Boolean = true,
        region: String? = null,
        jobType: String? = null,
        perk: String? = null,
        workType: String? = null,
        query: String? = null,
        cvFormat: String? = null,
        syncRemote: Boolean = false
    ) {
        if (!isOnline) {
            isBackendConnected = false
            lastSyncMessage = "Offline — showing saved jobs"
            return
        }
        ensureDevSession()
        syncOrPullProfile()
        refreshJobs(
            isOnline = true,
            syncRemote = syncRemote,
            region = region,
            jobType = jobType,
            perk = perk,
            workType = workType,
            query = query,
            cvFormat = cvFormat,
            limit = 10
        )
        refreshApplications(isOnline = true)
        refreshReferrals(isOnline = true)
    }

    private suspend fun syncOrPullProfile() {
        val remoteSnap = remoteClient.fetchProfile().getOrNull()
        if (remoteSnap != null) {
            val local = userProfile
            val merged = local.copy(
                name = remoteSnap.profile.name.ifBlank { local.name },
                email = remoteSnap.profile.email.ifBlank { local.email },
                phone = remoteSnap.profile.phone.ifBlank { local.phone },
                location = remoteSnap.profile.location.ifBlank { local.location },
                college = remoteSnap.profile.college.ifBlank { local.college },
                workType = remoteSnap.profile.workType.ifBlank { local.workType },
                field = remoteSnap.profile.field.ifBlank { local.field },
                preferredLocation = remoteSnap.profile.preferredLocation.ifBlank { local.preferredLocation },
                stage = remoteSnap.profile.stage.ifBlank { local.stage },
                availabilityStatus = remoteSnap.profile.availabilityStatus.ifBlank { local.availabilityStatus },
                gender = remoteSnap.profile.gender.ifBlank { local.gender },
                dateOfBirth = remoteSnap.profile.dateOfBirth.ifBlank { local.dateOfBirth },
                expectedAnnualPay = remoteSnap.profile.expectedAnnualPay.ifBlank { local.expectedAnnualPay },
                expectedMonthlyStipend = remoteSnap.profile.expectedMonthlyStipend.ifBlank { local.expectedMonthlyStipend },
                openToRelocate = remoteSnap.profile.openToRelocate.ifBlank { local.openToRelocate },
                targetRoles = remoteSnap.profile.targetRoles.ifEmpty { local.targetRoles },
                targetLocations = remoteSnap.profile.targetLocations.ifEmpty { local.targetLocations },
                resumeName = remoteSnap.profile.resumeName.ifBlank { local.resumeName },
                skills = remoteSnap.profile.skills.ifEmpty { local.skills },
                experience = remoteSnap.profile.experience.ifEmpty { local.experience },
                education = remoteSnap.profile.education.ifEmpty { local.education }
            )
            _userProfile = merged
            session?.userProfile = merged
            _isRecruiterVisible = remoteSnap.isRecruiterVisible
            _showResumeToRecruiters = remoteSnap.showResumeToRecruiters
            _notifyNewJobs = remoteSnap.notifyNewJobs
            _notifyUpdates = remoteSnap.notifyAppUpdates
            _notifyWeeklySummary = remoteSnap.notifyWeeklySummary
            _isWhatsAppConnected = remoteSnap.isWhatsAppConnected
            if (remoteSnap.isGmailConnected) _isGmailConnected = true
        } else {
            syncProfileToBackend()
        }
    }

    suspend fun syncProfileToBackend(): Boolean {
        ensureDevSession()
        return remoteClient.upsertProfileWithFlags(userProfile, currentFlags()).isSuccess
    }

    fun syncProfileInBackground() {
        repoScope.launch {
            syncProfileToBackend()
        }
    }

    fun updateSkills(skills: List<String>) {
        val cleaned = skills.map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }
        userProfile = userProfile.copy(skills = cleaned)
        syncProfileInBackground()
    }

    suspend fun uploadResumeToBackend(
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): Boolean {
        isUploadingResume = true
        return try {
            ensureDevSession()
            val result = remoteClient.uploadResume(fileName, mimeType, bytes).getOrNull() ?: return false
            val updated = userProfile.copy(
                resumeName = result.resumeName.ifBlank { fileName },
                skills = result.skills.ifEmpty { userProfile.skills },
                experience = result.experience.ifEmpty { userProfile.experience },
                education = result.education.ifEmpty { userProfile.education }
            )
            userProfile = updated
            resumeUploaded = true
            true
        } finally {
            isUploadingResume = false
        }
    }

    suspend fun refreshJobs(
        isOnline: Boolean = true,
        syncRemote: Boolean = false,
        region: String? = null,
        jobType: String? = null,
        perk: String? = null,
        workType: String? = null,
        query: String? = null,
        cvFormat: String? = null,
        limit: Int = 10
    ): Boolean {
        if (!isOnline) {
            isBackendConnected = false
            lastSyncMessage = "Offline — showing saved jobs"
            return false
        }
        if (isSyncingJobs) return false

        isSyncingJobs = true
        try {
            if (session != null) {
                ensureDevSession()
            }
            if (syncRemote) {
                try {
                    remoteClient.syncJobs()
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Exception) {
                    // Best-effort sync; still attempt to fetch existing remote jobs.
                }
            }

            val hasExtendedFilters = !jobType.isNullOrBlank() ||
                !workType.isNullOrBlank() ||
                !cvFormat.isNullOrBlank()
            val fetchResult = if (hasExtendedFilters) {
                remoteClient.fetchJobsFiltered(
                    region = region,
                    jobType = jobType,
                    perk = perk,
                    workType = workType,
                    query = query,
                    cvFormat = cvFormat,
                    limit = limit
                )
            } else {
                remoteClient.fetchJobs(
                    region = region,
                    perk = perk,
                    query = query,
                    limit = limit
                )
            }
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

    suspend fun refreshApplications(isOnline: Boolean = true): Boolean {
        if (!isOnline) return false
        ensureDevSession()
        val fetched = remoteClient.fetchApplications().getOrNull() ?: return false
        applications.clear()
        applications.addAll(fetched)
        persistApplications()
        return true
    }

    suspend fun refreshReferrals(isOnline: Boolean = true, status: String? = null): Boolean {
        if (!isOnline) return false
        ensureDevSession()
        val fetched = remoteClient.fetchReferrals(status = status).getOrNull() ?: return false
        referrals.clear()
        referrals.addAll(fetched)
        persistReferrals()
        return true
    }

    fun generateOutreachForJob(job: Job, scope: CoroutineScope = repoScope, onComplete: ((Boolean) -> Unit)? = null) {
        if (isGeneratingOutreach) return
        isGeneratingOutreach = true
        scope.launch {
            try {
                ensureDevSession()
                val res = if (isMongoObjectId(job.id)) {
                    remoteClient.generateOutreach(job, userProfile)
                } else {
                    remoteClient.generateOutreachForCompany(job.company, job.title)
                }
                val draft = res.getOrNull()
                if (draft != null) {
                    val idx = referrals.indexOfFirst { it.id == draft.id }
                    if (idx != -1) {
                        referrals[idx] = draft
                    } else {
                        referrals.add(0, draft)
                    }
                    persistReferrals()
                    onComplete?.invoke(true)
                } else {
                    onComplete?.invoke(false)
                }
            } finally {
                isGeneratingOutreach = false
            }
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
                if (isOnline) {
                    ensureDevSession()
                    val backendReply = remoteClient.chat(clean, userProfile, priorHistory)
                        .getOrNull()
                        ?.trim()
                        .orEmpty()
                    if (backendReply.isNotEmpty()) {
                        isBackendConnected = true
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
                            else -> "Couldn't reach Rabitar backend right now. Check your connection and try again."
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
        if (isMongoObjectId(jobId)) {
            repoScope.launch {
                ensureDevSession()
                remoteClient.swipeJob(jobId, "skip")
            }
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

        if (isMongoObjectId(job.id)) {
            repoScope.launch {
                ensureDevSession()
                remoteClient.swipeJob(job.id, "like")
                val created = remoteClient.createApplication(job.id).getOrNull()
                if (created != null) {
                    val idx = applications.indexOfFirst { it.jobId == job.id }
                    if (idx != -1) {
                        applications[idx] = created
                    } else {
                        applications.add(0, created)
                    }
                    persistApplications()
                }
            }
        }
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
            if (isMongoObjectId(current.id)) {
                repoScope.launch {
                    ensureDevSession()
                    remoteClient.patchApplication(current.id, stage = nextStage)
                }
            }
        }
    }

    private fun resolveRecipientEmail(job: Job, explicitRecipient: String = ""): String {
        val cleanExplicit = explicitRecipient.trim()
        if (cleanExplicit.isNotEmpty()) return cleanExplicit
        val existingAppEmail = applications.firstOrNull { it.jobId == job.id }?.recipientEmail?.trim().orEmpty()
        if (existingAppEmail.isNotEmpty()) return existingAppEmail
        val hint = referrals.firstOrNull { it.company.equals(job.company, ignoreCase = true) }?.recipientHint.orEmpty()
        val emailMatch = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}").find(hint)?.value
        return emailMatch.orEmpty()
    }

    fun approveAndSubmit(job: Job, recipientEmail: String = "") {
        val resolvedRecipient = resolveRecipientEmail(job, recipientEmail)
        val index = applications.indexOfFirst { it.jobId == job.id }
        val existingApp = if (index != -1) applications[index] else null
        if (index != -1) {
            applications[index] = applications[index].copy(
                filledCount = job.totalQuestions,
                totalQuestions = job.totalQuestions,
                stage = "Applied",
                date = "Just now",
                recipientEmail = resolvedRecipient
            )
            persistApplications()
        } else {
            applyToJob(job, resolvedRecipient)
        }

        repoScope.launch {
            ensureDevSession()
            val targetId = existingApp?.id
            if (targetId != null && isMongoObjectId(targetId)) {
                val updated = remoteClient.patchApplication(
                    applicationId = targetId,
                    stage = "Applied",
                    recipientEmail = resolvedRecipient
                ).getOrNull()
                if (updated != null) {
                    val idx = applications.indexOfFirst { it.id == targetId || it.jobId == job.id }
                    if (idx != -1) {
                        applications[idx] = updated.copy(recipientEmail = resolvedRecipient)
                        persistApplications()
                    }
                }
            } else if (isMongoObjectId(job.id)) {
                val created = remoteClient.createApplication(job.id).getOrNull()
                if (created != null) {
                    val updated = remoteClient.patchApplication(
                        applicationId = created.id,
                        stage = "Applied",
                        recipientEmail = resolvedRecipient
                    ).getOrNull() ?: created.copy(stage = "Applied")
                    val idx = applications.indexOfFirst { it.jobId == job.id }
                    if (idx != -1) {
                        applications[idx] = updated.copy(recipientEmail = resolvedRecipient)
                        persistApplications()
                    }
                }
            }
        }
    }

    fun applyToJob(job: Job, recipientEmail: String = "") {
        val resolvedRecipient = resolveRecipientEmail(job, recipientEmail)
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
                    cvVersionTag = "v1.1 · ${job.countryFormat}",
                    recipientEmail = resolvedRecipient
                )
            )
            persistApplications()
        }
        if (isMongoObjectId(job.id)) {
            repoScope.launch {
                ensureDevSession()
                val created = remoteClient.createApplication(job.id).getOrNull()
                if (created != null) {
                    val updated = remoteClient.patchApplication(
                        applicationId = created.id,
                        stage = "Applied",
                        recipientEmail = resolvedRecipient
                    ).getOrNull() ?: created.copy(stage = "Applied")
                    val idx = applications.indexOfFirst { it.jobId == job.id }
                    if (idx != -1) {
                        applications[idx] = updated.copy(recipientEmail = resolvedRecipient)
                    } else {
                        applications.add(0, updated.copy(recipientEmail = resolvedRecipient))
                    }
                    persistApplications()
                }
            }
        }
    }

    fun updateReferralDraftMessage(referralId: String, persona: OutreachPersona, message: String) {
        val index = referrals.indexOfFirst { it.id == referralId }
        if (index != -1) {
            val current = referrals[index]
            val nextMap = current.messagesByPersona.toMutableMap()
            nextMap[persona] = message
            referrals[index] = current.copy(messagesByPersona = nextMap)
            persistReferrals()
        }
    }

    fun markReferralSent(
        referralId: String,
        persona: OutreachPersona? = null,
        editedMessage: String? = null
    ) {
        val index = referrals.indexOfFirst { it.id == referralId }
        if (index != -1) {
            val current = referrals[index]
            val nextMap = current.messagesByPersona.toMutableMap()
            if (persona != null && editedMessage != null) {
                nextMap[persona] = editedMessage
            }
            referrals[index] = current.copy(
                messagesByPersona = nextMap,
                isSent = true
            )
            persistReferrals()
        }
        if (isMongoObjectId(referralId)) {
            repoScope.launch {
                ensureDevSession()
                val updated = remoteClient.sendReferral(
                    referralId = referralId,
                    persona = persona,
                    messageBody = editedMessage?.takeIf { it.isNotBlank() }
                ).getOrNull()
                if (updated != null) {
                    val idx = referrals.indexOfFirst { it.id == referralId }
                    if (idx != -1) {
                        referrals[idx] = updated
                        persistReferrals()
                    }
                }
            }
        }
    }
}
