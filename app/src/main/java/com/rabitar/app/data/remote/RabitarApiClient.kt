package com.rabitar.app.data.remote

import com.rabitar.app.core.network.NetworkConfig
import com.rabitar.app.data.model.ApplicationItem
import com.rabitar.app.data.model.ChatMessage
import com.rabitar.app.data.model.Job
import com.rabitar.app.data.model.OutreachPersona
import com.rabitar.app.data.model.ReferralDraft
import com.rabitar.app.data.model.UserProfile
import com.rabitar.app.domain.usecase.MatchJobUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.ProtocolException
import java.net.URL
import java.net.URLEncoder
import kotlin.math.roundToInt

data class AuthSessionResult(
    val token: String,
    val userId: String,
    val email: String,
    val name: String,
    val hasCompletedOrSkippedOnboarding: Boolean
)

data class ProfileSyncFlags(
    val isRecruiterVisible: Boolean? = null,
    val showResumeToRecruiters: Boolean? = null,
    val notifyNewJobs: Boolean? = null,
    val notifyAppUpdates: Boolean? = null,
    val notifyWeeklySummary: Boolean? = null,
    val isWhatsAppConnected: Boolean? = null,
    val fcmToken: String? = null,
    val hasCompletedOrSkippedOnboarding: Boolean? = null
)

data class ProfileRemoteSnapshot(
    val profile: UserProfile,
    val isRecruiterVisible: Boolean = true,
    val showResumeToRecruiters: Boolean = true,
    val notifyNewJobs: Boolean = true,
    val notifyAppUpdates: Boolean = true,
    val notifyWeeklySummary: Boolean = false,
    val isWhatsAppConnected: Boolean = false,
    val isGmailConnected: Boolean = false,
    val hasCompletedOrSkippedOnboarding: Boolean = false
)

data class ResumeUploadResult(
    val resumeName: String,
    val resumeUrl: String,
    val skills: List<String>,
    val experience: List<String>,
    val education: List<String>
)

interface RabitarRemoteClient {
    suspend fun checkHealth(): Result<Boolean>

    suspend fun devLogin(
        email: String,
        name: String? = null
    ): Result<AuthSessionResult> = Result.failure(UnsupportedOperationException("Not implemented"))

    suspend fun googleLogin(
        idToken: String
    ): Result<AuthSessionResult> = Result.failure(UnsupportedOperationException("Not implemented"))

    suspend fun fetchJobs(
        region: String? = null,
        perk: String? = null,
        query: String? = null,
        limit: Int = 50,
        offset: Int = 0
    ): Result<List<Job>>

    suspend fun fetchJobsFiltered(
        region: String? = null,
        jobType: String? = null,
        perk: String? = null,
        workType: String? = null,
        query: String? = null,
        cvFormat: String? = null,
        limit: Int = 50,
        offset: Int = 0
    ): Result<List<Job>> = fetchJobs(
        region = region,
        perk = perk,
        query = query,
        limit = limit,
        offset = offset
    )

    suspend fun syncJobs(
        maxPerSource: Int = 25,
        useSeedFallback: Boolean = true
    ): Result<Int>

    suspend fun swipeJob(
        jobId: String,
        action: String
    ): Result<Boolean> = Result.failure(UnsupportedOperationException("Not implemented"))

    suspend fun chat(
        prompt: String,
        profile: UserProfile,
        history: List<ChatMessage>
    ): Result<String>

    suspend fun generateOutreach(
        job: Job,
        profile: UserProfile
    ): Result<ReferralDraft>

    suspend fun generateOutreachForCompany(
        company: String,
        role: String
    ): Result<ReferralDraft> = Result.failure(UnsupportedOperationException("Not implemented"))

    suspend fun fetchReferrals(
        status: String? = null
    ): Result<List<ReferralDraft>> = Result.failure(UnsupportedOperationException("Not implemented"))

    suspend fun sendReferral(
        referralId: String,
        persona: OutreachPersona? = null,
        subject: String? = null,
        messageBody: String? = null
    ): Result<ReferralDraft> = Result.failure(UnsupportedOperationException("Not implemented"))

    suspend fun fetchApplications(): Result<List<ApplicationItem>>

    suspend fun createApplication(
        jobId: String,
        persona: String = "Recruiter",
        sentVia: String = "gmail"
    ): Result<ApplicationItem> = Result.failure(UnsupportedOperationException("Not implemented"))

    suspend fun patchApplication(
        applicationId: String,
        stage: String? = null,
        emailSubject: String? = null,
        emailDraft: String? = null,
        recipientEmail: String? = null,
        sentVia: String? = null
    ): Result<ApplicationItem> = Result.failure(UnsupportedOperationException("Not implemented"))

    suspend fun fetchProfile(): Result<ProfileRemoteSnapshot> =
        Result.failure(UnsupportedOperationException("Not implemented"))

    suspend fun upsertProfile(profile: UserProfile): Result<UserProfile>

    suspend fun upsertProfileWithFlags(
        profile: UserProfile,
        flags: ProfileSyncFlags
    ): Result<ProfileRemoteSnapshot> = upsertProfile(profile).map { ProfileRemoteSnapshot(it) }

    suspend fun uploadResume(
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): Result<ResumeUploadResult> = Result.failure(UnsupportedOperationException("Not implemented"))
}

class RabitarApiClient(
    private val baseUrlProvider: () -> String = { NetworkConfig.DEFAULT_API_BASE_URL },
    private val authTokenProvider: () -> String = { "" },
    private val connectTimeoutMs: Int = NetworkConfig.CONNECT_TIMEOUT_MS,
    private val readTimeoutMs: Int = NetworkConfig.READ_TIMEOUT_MS
) : RabitarRemoteClient {

    override suspend fun devLogin(
        email: String,
        name: String?
    ): Result<AuthSessionResult> {
        val payload = linkedMapOf<String, Any?>(
            "email" to email.trim().lowercase()
        )
        if (!name.isNullOrBlank()) {
            payload["name"] = name.trim()
        }
        return executeJson(
            method = "POST",
            path = NetworkConfig.ENDPOINT_AUTH_DEV_LOGIN,
            body = payload
        ) { parsed ->
            parseAuthSession(parsed.asJsonObject("dev-login response"))
        }
    }

    override suspend fun googleLogin(idToken: String): Result<AuthSessionResult> {
        return executeJson(
            method = "POST",
            path = NetworkConfig.ENDPOINT_AUTH_GOOGLE,
            body = mapOf("idToken" to idToken.trim())
        ) { parsed ->
            parseAuthSession(parsed.asJsonObject("google auth response"))
        }
    }

    override suspend fun checkHealth(): Result<Boolean> = executeJson(
        method = "GET",
        path = NetworkConfig.ENDPOINT_HEALTH
    ) { parsed ->
        val obj = parsed.asJsonObject("health response")
        val status = obj.stringOrNull("status")
            ?: throw IllegalStateException("Health response missing 'status'")
        status.equals("ok", ignoreCase = true)
    }

    override suspend fun fetchJobs(
        region: String?,
        perk: String?,
        query: String?,
        limit: Int,
        offset: Int
    ): Result<List<Job>> = fetchJobsFiltered(
        region = region,
        jobType = null,
        perk = perk,
        workType = null,
        query = query,
        cvFormat = null,
        limit = limit,
        offset = offset
    )

    override suspend fun fetchJobsFiltered(
        region: String?,
        jobType: String?,
        perk: String?,
        workType: String?,
        query: String?,
        cvFormat: String?,
        limit: Int,
        offset: Int
    ): Result<List<Job>> {
        val params = buildList {
            if (!region.isNullOrBlank()) add("region" to region.trim())
            if (!jobType.isNullOrBlank()) add("jobType" to jobType.trim())
            if (!perk.isNullOrBlank()) add("perk" to perk.trim())
            if (!workType.isNullOrBlank()) add("workType" to workType.trim())
            if (!query.isNullOrBlank()) add("q" to query.trim())
            if (!cvFormat.isNullOrBlank()) add("cvFormat" to cvFormat.trim())
            add("limit" to limit.coerceIn(1, 100).toString())
            add("offset" to offset.coerceAtLeast(0).toString())
        }.joinToString("&") { (key, value) ->
            "${URLEncoder.encode(key, UTF_8)}=${URLEncoder.encode(value, UTF_8)}"
        }

        return executeJson(
            method = "GET",
            path = "${NetworkConfig.ENDPOINT_JOBS}?$params"
        ) { parsed ->
            val obj = parsed.asJsonObject("jobs response")
            val items = obj.arrayOrNull("items")
                ?: throw IllegalStateException("Jobs response missing 'items' array")
            items.mapNotNull { entry ->
                val map = entry.asObjectOrNull() ?: return@mapNotNull null
                parseJob(map)
            }
        }
    }

    override suspend fun syncJobs(
        maxPerSource: Int,
        useSeedFallback: Boolean
    ): Result<Int> {
        val payload = linkedMapOf<String, Any?>(
            "maxPerSource" to maxPerSource.coerceIn(1, 100),
            "useSeedFallback" to useSeedFallback
        )
        return executeJson(
            method = "POST",
            path = NetworkConfig.ENDPOINT_JOBS_SYNC,
            body = payload
        ) { parsed ->
            val obj = parsed.asJsonObject("sync response")
            obj.intOrNull("totalJobs")
                ?: throw IllegalStateException("Sync response missing 'totalJobs'")
        }
    }

    override suspend fun swipeJob(
        jobId: String,
        action: String
    ): Result<Boolean> {
        val cleanId = jobId.trim()
        if (cleanId.isEmpty()) {
            return Result.failure(IllegalArgumentException("jobId must not be blank"))
        }
        return executeJson(
            method = "POST",
            path = NetworkConfig.jobSwipeEndpoint(cleanId),
            body = mapOf("action" to action)
        ) { parsed ->
            val obj = parsed.asJsonObject("swipe response")
            obj.stringOrNull("status")?.equals("ok", ignoreCase = true) ?: true
        }
    }

    override suspend fun chat(
        prompt: String,
        profile: UserProfile,
        history: List<ChatMessage>
    ): Result<String> {
        val trimmedPrompt = prompt.trim()
        if (trimmedPrompt.isEmpty()) {
            return Result.failure(IllegalArgumentException("Prompt must not be blank"))
        }

        val payload = linkedMapOf<String, Any?>(
            "prompt" to trimmedPrompt,
            "history" to history.takeLast(MAX_CHAT_HISTORY).map { msg ->
                linkedMapOf<String, Any?>(
                    "text" to msg.text,
                    "isUser" to msg.isUser
                )
            },
            "profile" to serializeProfile(profile)
        )
        return executeJson(
            method = "POST",
            path = NetworkConfig.ENDPOINT_AI_CHAT,
            body = payload
        ) { parsed ->
            val obj = parsed.asJsonObject("chat response")
            val reply = obj.stringOrNull("reply")?.trim()
            if (reply.isNullOrEmpty()) {
                throw IllegalStateException("Chat response missing 'reply'")
            }
            reply
        }
    }

    override suspend fun generateOutreach(
        job: Job,
        profile: UserProfile
    ): Result<ReferralDraft> {
        val payload = linkedMapOf<String, Any?>(
            "jobId" to job.id,
            "company" to job.company,
            "role" to job.title,
            "countryFormat" to job.countryFormat,
            "globalPerk" to job.globalPerk,
            "profile" to serializeProfile(profile)
        )
        return executeJson(
            method = "POST",
            path = NetworkConfig.ENDPOINT_OUTREACH_GENERATE,
            body = payload
        ) { parsed ->
            parseReferralDraft(
                parsed.asJsonObject("outreach response"),
                fallbackId = "draft_${job.id}",
                fallbackCompany = job.company,
                fallbackRole = job.title
            )
        }
    }

    override suspend fun generateOutreachForCompany(
        company: String,
        role: String
    ): Result<ReferralDraft> {
        return executeJson(
            method = "POST",
            path = NetworkConfig.ENDPOINT_OUTREACH_GENERATE,
            body = mapOf(
                "company" to company.trim(),
                "role" to role.trim()
            )
        ) { parsed ->
            parseReferralDraft(
                parsed.asJsonObject("outreach response"),
                fallbackId = "draft_${System.currentTimeMillis()}",
                fallbackCompany = company.trim(),
                fallbackRole = role.trim()
            )
        }
    }

    override suspend fun fetchReferrals(status: String?): Result<List<ReferralDraft>> {
        val query = if (!status.isNullOrBlank()) {
            "?status=${URLEncoder.encode(status.trim(), UTF_8)}"
        } else {
            ""
        }
        return executeJson(
            method = "GET",
            path = "${NetworkConfig.ENDPOINT_REFERRALS}$query"
        ) { parsed ->
            val obj = parsed.asJsonObject("referrals response")
            val items = obj.arrayOrNull("items")
                ?: throw IllegalStateException("Referrals response missing 'items'")
            items.mapNotNull { entry ->
                val map = entry.asObjectOrNull() ?: return@mapNotNull null
                runCatching { parseReferralDraft(map) }.getOrNull()
            }
        }
    }

    override suspend fun sendReferral(
        referralId: String,
        persona: OutreachPersona?,
        subject: String?,
        messageBody: String?
    ): Result<ReferralDraft> {
        val payload = linkedMapOf<String, Any?>()
        if (persona != null) {
            payload["persona"] = personaToBackendName(persona)
        }
        if (!subject.isNullOrBlank()) {
            payload["subject"] = subject.trim()
        }
        if (!messageBody.isNullOrBlank()) {
            payload["messageBody"] = messageBody.trim()
        }
        return executeJson(
            method = "POST",
            path = NetworkConfig.referralSendEndpoint(referralId.trim()),
            body = payload
        ) { parsed ->
            parseReferralDraft(parsed.asJsonObject("send referral response"))
        }
    }

    override suspend fun fetchApplications(): Result<List<ApplicationItem>> = executeJson(
        method = "GET",
        path = NetworkConfig.ENDPOINT_APPLICATIONS
    ) { parsed ->
        val rawItems = when (parsed) {
            is List<*> -> parsed
            is Map<*, *> -> {
                @Suppress("UNCHECKED_CAST")
                val obj = parsed as Map<String, Any?>
                obj.arrayOrNull("items")
                    ?: throw IllegalStateException("Applications response missing array or 'items'")
            }
            else -> throw IllegalStateException("Applications response must be a JSON array")
        }
        rawItems.mapNotNull { entry ->
            val map = entry.asObjectOrNull() ?: return@mapNotNull null
            parseApplication(map)
        }
    }

    override suspend fun createApplication(
        jobId: String,
        persona: String,
        sentVia: String
    ): Result<ApplicationItem> = executeJson(
        method = "POST",
        path = NetworkConfig.ENDPOINT_APPLICATIONS,
        body = linkedMapOf(
            "jobId" to jobId.trim(),
            "persona" to persona,
            "sentVia" to sentVia
        )
    ) { parsed ->
        val obj = parsed.asJsonObject("create application response")
        parseApplication(obj) ?: throw IllegalStateException("Invalid application payload")
    }

    override suspend fun patchApplication(
        applicationId: String,
        stage: String?,
        emailSubject: String?,
        emailDraft: String?,
        recipientEmail: String?,
        sentVia: String?
    ): Result<ApplicationItem> {
        val payload = linkedMapOf<String, Any?>()
        if (!stage.isNullOrBlank()) payload["stage"] = stage.trim()
        if (emailSubject != null) payload["emailSubject"] = emailSubject.trim()
        if (emailDraft != null) payload["emailDraft"] = emailDraft.trim()
        if (recipientEmail != null) payload["recipientEmail"] = recipientEmail.trim()
        if (!sentVia.isNullOrBlank()) payload["sentVia"] = sentVia.trim()
        return executeJson(
            method = "PATCH",
            path = NetworkConfig.applicationPatchEndpoint(applicationId.trim()),
            body = payload
        ) { parsed ->
            val obj = parsed.asJsonObject("patch application response")
            parseApplication(obj) ?: throw IllegalStateException("Invalid updated application payload")
        }
    }

    override suspend fun fetchProfile(): Result<ProfileRemoteSnapshot> = executeJson(
        method = "GET",
        path = NetworkConfig.ENDPOINT_PROFILE
    ) { parsed ->
        parseProfileSnapshot(parsed.asJsonObject("profile response"))
    }

    override suspend fun upsertProfile(profile: UserProfile): Result<UserProfile> = executeJson(
        method = "PUT",
        path = NetworkConfig.ENDPOINT_PROFILE,
        body = serializeProfile(profile)
    ) { parsed ->
        parseProfileSnapshot(parsed.asJsonObject("profile response"), fallback = profile).profile
    }

    override suspend fun upsertProfileWithFlags(
        profile: UserProfile,
        flags: ProfileSyncFlags
    ): Result<ProfileRemoteSnapshot> {
        val payload = serializeProfile(profile).toMutableMap()
        flags.isRecruiterVisible?.let { payload["isRecruiterVisible"] = it }
        flags.showResumeToRecruiters?.let { payload["showResumeToRecruiters"] = it }
        flags.notifyNewJobs?.let { payload["notifyNewJobs"] = it }
        flags.notifyAppUpdates?.let { payload["notifyAppUpdates"] = it }
        flags.notifyWeeklySummary?.let { payload["notifyWeeklySummary"] = it }
        flags.isWhatsAppConnected?.let { payload["isWhatsAppConnected"] = it }
        flags.fcmToken?.takeIf { it.isNotBlank() }?.let { payload["fcmToken"] = it }
        flags.hasCompletedOrSkippedOnboarding?.let { payload["hasCompletedOrSkippedOnboarding"] = it }

        return executeJson(
            method = "PUT",
            path = NetworkConfig.ENDPOINT_PROFILE,
            body = payload
        ) { parsed ->
            parseProfileSnapshot(parsed.asJsonObject("profile response"), fallback = profile)
        }
    }

    override suspend fun uploadResume(
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): Result<ResumeUploadResult> = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            val boundary = "----RabitarResumeBoundary${System.currentTimeMillis()}"
            val safeFileName = fileName.replace("\"", "").ifBlank { "resume.pdf" }
            val safeMime = mimeType.ifBlank { "application/pdf" }
            val url = buildUrl(NetworkConfig.ENDPOINT_RESUME_UPLOAD)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                useCaches = false
                doOutput = true
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
                val token = authTokenProvider().trim()
                if (token.isNotEmpty()) {
                    setRequestProperty("Authorization", "Bearer $token")
                }
            }

            DataOutputStream(conn.outputStream).use { out ->
                out.writeBytes("--$boundary\r\n")
                out.writeBytes("Content-Disposition: form-data; name=\"resume\"; filename=\"$safeFileName\"\r\n")
                out.writeBytes("Content-Type: $safeMime\r\n\r\n")
                out.write(bytes)
                out.writeBytes("\r\n--$boundary--\r\n")
                out.flush()
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val responseText = stream?.use { readUtf8Bounded(it, MAX_RESPONSE_BYTES) }.orEmpty()

            if (code !in 200..299) {
                return@withContext Result.failure(IOException(extractErrorMessage(code, responseText)))
            }

            val obj = SimpleJson.parse(responseText).asJsonObject("resume upload response")
            val expStrings = obj.stringList("experienceSummaries")
                ?: obj.stringList("experience")
                ?: obj.arrayOrNull("experience")?.mapNotNull { entry ->
                    val m = entry.asObjectOrNull() ?: return@mapNotNull null
                    listOfNotNull(
                        m.stringOrNull("role")?.takeIf { it.isNotBlank() },
                        m.stringOrNull("company")?.takeIf { it.isNotBlank() }?.let { "@ $it" },
                        m.stringOrNull("duration")?.takeIf { it.isNotBlank() }?.let { "($it)" }
                    ).joinToString(" ").trim().takeIf { it.isNotEmpty() }
                }
                ?: emptyList()
            val eduStrings = obj.stringList("educationSummaries")
                ?: obj.stringList("education")
                ?: obj.arrayOrNull("education")?.mapNotNull { entry ->
                    val m = entry.asObjectOrNull() ?: return@mapNotNull null
                    listOfNotNull(
                        m.stringOrNull("degree")?.takeIf { it.isNotBlank() },
                        m.stringOrNull("institution")?.takeIf { it.isNotBlank() },
                        m.stringOrNull("year")?.takeIf { it.isNotBlank() }
                    ).joinToString(" · ").trim().takeIf { it.isNotEmpty() }
                }
                ?: emptyList()

            Result.success(
                ResumeUploadResult(
                    resumeName = sanitize(obj.stringOrNull("resumeName"), 240).ifBlank { safeFileName },
                    resumeUrl = sanitize(obj.stringOrNull("resumeUrl"), 500),
                    skills = obj.stringList("skills")?.map { sanitize(it, 60) }?.filter { it.isNotEmpty() }.orEmpty(),
                    experience = expStrings.map { sanitize(it, 500) }.filter { it.isNotEmpty() },
                    education = eduStrings.map { sanitize(it, 500) }.filter { it.isNotEmpty() }
                )
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }

    private suspend fun <T> executeJson(
        method: String,
        path: String,
        body: Any? = null,
        parser: (Any?) -> T
    ): Result<T> = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            val url = buildUrl(path)
            conn = (url.openConnection() as HttpURLConnection).apply {
                try {
                    requestMethod = method
                } catch (_: ProtocolException) {
                    requestMethod = "POST"
                    setRequestProperty("X-HTTP-Method-Override", method)
                }
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                useCaches = false
                setRequestProperty("Accept", "application/json")
                val token = authTokenProvider().trim()
                if (token.isNotEmpty()) {
                    setRequestProperty("Authorization", "Bearer $token")
                }
                if (body != null) {
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                }
            }

            if (body != null) {
                val jsonBytes = SimpleJson.stringify(body).toByteArray(Charsets.UTF_8)
                conn.outputStream.use { out ->
                    out.write(jsonBytes)
                }
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val responseText = stream?.use { readUtf8Bounded(it, MAX_RESPONSE_BYTES) }.orEmpty()

            if (code !in 200..299) {
                val errMsg = extractErrorMessage(code, responseText)
                return@withContext Result.failure(IOException(errMsg))
            }

            if (responseText.isBlank()) {
                return@withContext Result.failure(IllegalStateException("Empty response body ($code)"))
            }

            val parsed = SimpleJson.parse(responseText)
            Result.success(parser(parsed))
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }

    private fun buildUrl(path: String): URL {
        val baseUrl = NetworkConfig.normalizeBaseUrl(baseUrlProvider())
        require(baseUrl.isNotEmpty()) { "API base URL must not be blank" }
        val url = URL("$baseUrl$path")
        val protocol = url.protocol.lowercase()
        require(protocol == "http" || protocol == "https") {
            "Unsupported API URL scheme: $protocol"
        }
        return url
    }

    private fun parseAuthSession(obj: Map<String, Any?>): AuthSessionResult {
        val token = obj.stringOrNull("token")?.trim().orEmpty()
        if (token.isEmpty()) {
            throw IllegalStateException("Auth response missing 'token'")
        }
        val userObj = obj.objectOrNull("user").orEmpty()
        return AuthSessionResult(
            token = token,
            userId = userObj.stringOrNull("id")?.trim().orEmpty(),
            email = sanitize(userObj.stringOrNull("email"), 160),
            name = sanitize(userObj.stringOrNull("name"), 160),
            hasCompletedOrSkippedOnboarding = userObj.boolOrNull("hasCompletedOrSkippedOnboarding") ?: false
        )
    }

    private fun parseJob(obj: Map<String, Any?>): Job? {
        val id = obj.stringOrNull("id")?.trim().orEmpty()
        val title = sanitize(obj.stringOrNull("title"), 240)
        if (id.isBlank() || title.isBlank()) return null

        val matchScore = (obj.intOrNull("matchScore") ?: 75).coerceIn(20, 99)
        val totalQuestions = (obj.intOrNull("totalQuestions") ?: 7).coerceAtLeast(1)

        return Job(
            id = id,
            title = title,
            company = sanitize(obj.stringOrNull("company"), 240),
            level = sanitize(obj.stringOrNull("level"), 120).ifBlank { "Fresher" },
            type = sanitize(obj.stringOrNull("type"), 120).ifBlank { "Full-time" },
            location = sanitize(obj.stringOrNull("location"), 240),
            regionTag = sanitize(obj.stringOrNull("regionTag"), 60).ifBlank { "India" },
            globalPerk = sanitize(obj.stringOrNull("globalPerk"), 120),
            countryFormat = sanitize(obj.stringOrNull("countryFormat"), 60).ifBlank { "India" },
            salary = sanitize(obj.stringOrNull("salary"), 120).ifBlank { "Not disclosed" },
            source = sanitize(obj.stringOrNull("source"), 120).ifBlank { "Backend" },
            matchReason = sanitize(obj.stringOrNull("matchReason"), 1000),
            matchScore = matchScore,
            isHiddenJob = obj.boolOrNull("isHiddenJob") ?: false,
            isFeatured = obj.boolOrNull("isFeatured") ?: false,
            isSaved = obj.boolOrNull("isSaved") ?: false,
            totalQuestions = totalQuestions,
            sourceUrl = sanitize(obj.stringOrNull("sourceUrl"), 500)
        )
    }

    private fun parseApplication(obj: Map<String, Any?>): ApplicationItem? {
        val id = obj.stringOrNull("id")?.trim().orEmpty()
        val jobTitle = sanitize(obj.stringOrNull("jobTitle") ?: obj.stringOrNull("title"), 240)
        if (id.isBlank() || jobTitle.isBlank()) return null

        return ApplicationItem(
            id = id,
            jobId = obj.stringOrNull("jobId")?.trim().orEmpty(),
            jobTitle = jobTitle,
            company = sanitize(obj.stringOrNull("company"), 240),
            stage = sanitize(obj.stringOrNull("stage"), 80).ifBlank { "Filling" },
            date = sanitize(obj.stringOrNull("date"), 64),
            filledCount = (obj.intOrNull("filledCount") ?: 0).coerceAtLeast(0),
            totalQuestions = (obj.intOrNull("totalQuestions") ?: 7).coerceAtLeast(1),
            cvVersionTag = sanitize(obj.stringOrNull("cvVersionTag"), 120)
                .ifBlank { "v1.0 · Master" },
            emailSubject = sanitize(obj.stringOrNull("emailSubject"), 240),
            emailDraft = sanitize(obj.stringOrNull("emailDraft"), 4000)
        )
    }

    private fun parseReferralDraft(
        obj: Map<String, Any?>,
        fallbackId: String = "",
        fallbackCompany: String = "",
        fallbackRole: String = ""
    ): ReferralDraft {
        val rawMessages = obj.objectOrNull("messagesByPersona")
        val messages = linkedMapOf<OutreachPersona, String>()
        if (rawMessages != null) {
            for ((rawKey, rawValue) in rawMessages) {
                val persona = parsePersona(rawKey) ?: continue
                val text = (rawValue as? String)?.trim().orEmpty()
                if (text.isNotEmpty()) {
                    messages[persona] = MatchJobUseCase.sanitizeJobText(text, maxLength = 2000)
                }
            }
        }
        if (messages.isEmpty()) {
            val singleBody = obj.stringOrNull("messageBody")?.trim().orEmpty()
            if (singleBody.isNotEmpty()) {
                val p = obj.stringOrNull("persona")?.let(::parsePersona) ?: OutreachPersona.Recruiter
                messages[p] = MatchJobUseCase.sanitizeJobText(singleBody, maxLength = 2000)
            }
        }
        if (messages.isEmpty()) {
            throw IllegalStateException("Outreach response contained no valid persona messages")
        }

        return ReferralDraft(
            id = obj.stringOrNull("id")?.takeIf { it.isNotBlank() } ?: fallbackId,
            company = sanitize(obj.stringOrNull("company"), 240).ifBlank { fallbackCompany },
            role = sanitize(obj.stringOrNull("role"), 240).ifBlank { fallbackRole },
            recipientHint = sanitize(obj.stringOrNull("recipientHint"), 240),
            messagesByPersona = messages,
            isSent = obj.boolOrNull("isSent") ?: false,
            contactSource = sanitize(obj.stringOrNull("contactSource"), 60),
            contactConfidence = sanitize(obj.stringOrNull("contactConfidence"), 40),
            warning = sanitize(obj.stringOrNull("warning"), 320),
            linkedinUrl = sanitize(obj.stringOrNull("linkedinUrl"), 500)
        )
    }

    private fun parseProfileSnapshot(
        obj: Map<String, Any?>,
        fallback: UserProfile = UserProfile()
    ): ProfileRemoteSnapshot {
        val openCities = obj.stringList("openCities")?.map { sanitize(it, 80) }?.filter { it.isNotEmpty() }
            ?: obj.stringList("targetLocations")?.map { sanitize(it, 80) }?.filter { it.isNotEmpty() }
            ?: fallback.targetLocations
        val targetRoles = obj.stringList("targetRoles")?.map { sanitize(it, 80) }?.filter { it.isNotEmpty() }
            ?: fallback.targetRoles
        val rawWorkType = sanitize(obj.stringOrNull("workType"), 80)
        val profile = UserProfile(
            name = sanitize(obj.stringOrNull("name"), 160),
            role = sanitize(obj.stringOrNull("role"), 160).ifBlank { fallback.role },
            phone = sanitize(obj.stringOrNull("phone"), 64),
            location = sanitize(obj.stringOrNull("location"), 160),
            email = sanitize(obj.stringOrNull("email"), 160),
            college = sanitize(obj.stringOrNull("college"), 160),
            workType = rawWorkType.ifBlank { fallback.workType },
            field = sanitize(obj.stringOrNull("field"), 160),
            preferredLocation = sanitize(obj.stringOrNull("preferredLocation"), 160)
                .ifBlank { openCities.joinToString(", ") },
            stage = sanitize(obj.stringOrNull("stage"), 80),
            availabilityStatus = sanitize(obj.stringOrNull("availabilityStatus"), 80)
                .ifBlank { fallback.availabilityStatus },
            gender = sanitize(obj.stringOrNull("gender"), 40),
            dateOfBirth = sanitize(obj.stringOrNull("dateOfBirth"), 40),
            expectedAnnualPay = sanitize(obj.stringOrNull("expectedAnnualPay"), 80),
            expectedMonthlyStipend = sanitize(obj.stringOrNull("expectedMonthlyStipend"), 80),
            openToRelocate = sanitize(obj.stringOrNull("openToRelocate"), 20),
            preferredJobSource = fallback.preferredJobSource,
            targetRoles = targetRoles.ifEmpty { fallback.targetRoles },
            targetLocations = openCities.ifEmpty { fallback.targetLocations },
            preferredCvFormat = sanitize(obj.stringOrNull("preferredCvFormat"), 40)
                .ifBlank { fallback.preferredCvFormat },
            resumeName = sanitize(obj.stringOrNull("resumeName"), 240)
                .ifBlank { fallback.resumeName },
            skills = obj.stringList("skills")?.map { sanitize(it, 60) }?.filter { it.isNotEmpty() }
                ?: fallback.skills,
            experience = obj.stringList("experience")?.map { sanitize(it, 500) }?.filter { it.isNotEmpty() }
                ?: fallback.experience,
            education = obj.stringList("education")?.map { sanitize(it, 500) }?.filter { it.isNotEmpty() }
                ?: fallback.education
        )
        return ProfileRemoteSnapshot(
            profile = profile,
            isRecruiterVisible = obj.boolOrNull("isRecruiterVisible") ?: true,
            showResumeToRecruiters = obj.boolOrNull("showResumeToRecruiters") ?: true,
            notifyNewJobs = obj.boolOrNull("notifyNewJobs") ?: true,
            notifyAppUpdates = obj.boolOrNull("notifyAppUpdates") ?: true,
            notifyWeeklySummary = obj.boolOrNull("notifyWeeklySummary") ?: false,
            isWhatsAppConnected = obj.boolOrNull("isWhatsAppConnected") ?: false,
            isGmailConnected = obj.boolOrNull("isGmailConnected") ?: false,
            hasCompletedOrSkippedOnboarding = obj.boolOrNull("hasCompletedOrSkippedOnboarding") ?: false
        )
    }

    private fun normalizeWorkTypeForBackend(raw: String): String = when (raw.trim().lowercase()) {
        "internship", "internships" -> "Internships"
        "full time", "full-time", "fulltime" -> "Full time"
        "both" -> "Both"
        else -> ""
    }

    private fun serializeProfile(profile: UserProfile): Map<String, Any?> {
        val map = linkedMapOf<String, Any?>(
            "name" to profile.name,
            "role" to profile.role,
            "phone" to profile.phone,
            "location" to profile.location,
            "workType" to normalizeWorkTypeForBackend(profile.workType),
            "field" to profile.field,
            "preferredLocation" to profile.preferredLocation,
            "openCities" to profile.targetLocations,
            "targetRoles" to profile.targetRoles,
            "stage" to profile.stage,
            "preferredCvFormat" to profile.preferredCvFormat,
            "resumeName" to profile.resumeName,
            "skills" to profile.skills,
            "experience" to profile.experience,
            "education" to profile.education,
            "gender" to profile.gender,
            "dateOfBirth" to profile.dateOfBirth,
            "expectedAnnualPay" to profile.expectedAnnualPay,
            "expectedMonthlyStipend" to profile.expectedMonthlyStipend,
            "openToRelocate" to profile.openToRelocate,
            "college" to profile.college,
            "availabilityStatus" to profile.availabilityStatus
        )
        val trimmedEmail = profile.email.trim()
        if (trimmedEmail.contains("@") && trimmedEmail.contains(".")) {
            map["email"] = trimmedEmail
        }
        return map
    }

    private fun personaToBackendName(persona: OutreachPersona): String = when (persona) {
        OutreachPersona.Recruiter, OutreachPersona.HR -> "Recruiter"
        OutreachPersona.HiringManager -> "Hiring Manager"
        OutreachPersona.Referral -> "Peer"
    }

    private fun parsePersona(rawKey: String): OutreachPersona? {
        OutreachPersona.entries.firstOrNull { it.name.equals(rawKey.trim(), ignoreCase = true) }
            ?.let { return it }
        val normalized = rawKey.lowercase().replace("_", "").replace("-", "").replace(" ", "")
        if (normalized == "peer") return OutreachPersona.Referral
        return OutreachPersona.entries.firstOrNull {
            it.name.lowercase() == normalized || it.label.lowercase().replace(" ", "") == normalized
        }
    }

    private fun sanitize(raw: String?, maxLength: Int): String =
        if (raw.isNullOrEmpty()) "" else MatchJobUseCase.sanitizeJobText(raw, maxLength)

    private fun extractErrorMessage(code: Int, body: String): String {
        if (body.isNotBlank()) {
            val detail = runCatching {
                val obj = SimpleJson.parse(body).asObjectOrNull() ?: return@runCatching null
                obj.stringOrNull("detail")
                    ?: obj.stringOrNull("message")
                    ?: obj.objectOrNull("error")?.stringOrNull("message")
                    ?: obj.stringOrNull("error")
            }.getOrNull()
            if (!detail.isNullOrBlank()) {
                return "HTTP $code: ${sanitize(detail, 240)}"
            }
        }
        return "HTTP $code"
    }

    private fun readUtf8Bounded(stream: InputStream, maxBytes: Int): String {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(4096)
        var total = 0
        while (true) {
            val read = stream.read(buffer)
            if (read == -1) break
            total += read
            if (total > maxBytes) {
                throw IOException("Response body exceeded ${maxBytes} bytes")
            }
            output.write(buffer, 0, read)
        }
        return output.toString(UTF_8)
    }

    private companion object {
        const val UTF_8 = "UTF-8"
        const val MAX_CHAT_HISTORY = 20
        const val MAX_RESPONSE_BYTES = 2 * 1024 * 1024
    }
}

private fun Any?.asObjectOrNull(): Map<String, Any?>? {
    @Suppress("UNCHECKED_CAST")
    return this as? Map<String, Any?>
}

private fun Any?.asJsonObject(label: String): Map<String, Any?> =
    this.asObjectOrNull() ?: throw IllegalStateException("Expected JSON object for $label")

private fun Map<String, Any?>.stringOrNull(key: String): String? = this[key] as? String

private fun Map<String, Any?>.boolOrNull(key: String): Boolean? = this[key] as? Boolean

private fun Map<String, Any?>.intOrNull(key: String): Int? {
    val num = this[key] as? Number ?: return null
    val asDouble = num.toDouble()
    if (!asDouble.isFinite()) return null
    return asDouble.roundToInt()
}

private fun Map<String, Any?>.objectOrNull(key: String): Map<String, Any?>? =
    this[key].asObjectOrNull()

private fun Map<String, Any?>.arrayOrNull(key: String): List<Any?>? {
    @Suppress("UNCHECKED_CAST")
    return this[key] as? List<Any?>
}

private fun Map<String, Any?>.stringList(key: String): List<String>? {
    val list = arrayOrNull(key) ?: return null
    return list.mapNotNull { it as? String }
}

/**
 * Compact RFC-8259 JSON parser/serializer in pure Kotlin so RabitarApiClient
 * works identically on Android runtime and plain JVM unit tests without org.json stubs
 * or extra Gradle dependencies.
 */
private object SimpleJson {
    private const val MAX_DEPTH = 64

    fun parse(input: String): Any? {
        val parser = Parser(input)
        val value = parser.parseValue(0)
        parser.skipWhitespace()
        if (!parser.isAtEnd()) {
            throw IllegalArgumentException("Unexpected trailing JSON content at index ${parser.index}")
        }
        return value
    }

    fun stringify(value: Any?): String {
        val sb = StringBuilder()
        writeValue(sb, value)
        return sb.toString()
    }

    private fun writeValue(sb: StringBuilder, value: Any?) {
        when (value) {
            null -> sb.append("null")
            is Boolean -> sb.append(if (value) "true" else "false")
            is Number -> {
                val asDouble = value.toDouble()
                require(asDouble.isFinite()) { "Non-finite JSON number: $value" }
                sb.append(value.toString())
            }
            is String -> writeString(sb, value)
            is Map<*, *> -> {
                sb.append('{')
                var first = true
                for ((k, v) in value) {
                    if (!first) sb.append(',')
                    first = false
                    writeString(sb, k?.toString() ?: "null")
                    sb.append(':')
                    writeValue(sb, v)
                }
                sb.append('}')
            }
            is Iterable<*> -> {
                sb.append('[')
                var first = true
                for (item in value) {
                    if (!first) sb.append(',')
                    first = false
                    writeValue(sb, item)
                }
                sb.append(']')
            }
            else -> throw IllegalArgumentException("Unsupported JSON value type: ${value::class.java.name}")
        }
    }

    private fun writeString(sb: StringBuilder, value: String) {
        sb.append('"')
        for (ch in value) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> if (ch.code < 0x20) {
                    sb.append("\\u")
                    sb.append(ch.code.toString(16).padStart(4, '0'))
                } else {
                    sb.append(ch)
                }
            }
        }
        sb.append('"')
    }

    private class Parser(private val src: String) {
        var index: Int = 0
            private set

        fun isAtEnd(): Boolean = index >= src.length

        fun skipWhitespace() {
            while (index < src.length) {
                when (src[index]) {
                    ' ', '\t', '\n', '\r' -> index++
                    else -> return
                }
            }
        }

        fun parseValue(depth: Int): Any? {
            if (depth > MAX_DEPTH) {
                throw IllegalArgumentException("JSON nesting depth exceeded $MAX_DEPTH")
            }
            skipWhitespace()
            if (isAtEnd()) throw IllegalArgumentException("Unexpected end of JSON input")
            return when (val ch = src[index]) {
                '{' -> parseObject(depth + 1)
                '[' -> parseArray(depth + 1)
                '"' -> parseString()
                't' -> parseLiteral("true", true)
                'f' -> parseLiteral("false", false)
                'n' -> parseLiteral("null", null)
                '-', in '0'..'9' -> parseNumber()
                else -> throw IllegalArgumentException("Unexpected JSON char '$ch' at index $index")
            }
        }

        private fun parseObject(depth: Int): Map<String, Any?> {
            expect('{')
            skipWhitespace()
            val map = LinkedHashMap<String, Any?>()
            if (peek() == '}') {
                index++
                return map
            }
            while (true) {
                skipWhitespace()
                if (peek() != '"') {
                    throw IllegalArgumentException("Expected object key string at index $index")
                }
                val key = parseString()
                skipWhitespace()
                expect(':')
                val value = parseValue(depth)
                map[key] = value
                skipWhitespace()
                when (val sep = peek()) {
                    ',' -> index++
                    '}' -> {
                        index++
                        return map
                    }
                    else -> throw IllegalArgumentException("Expected ',' or '}' at index $index, found '$sep'")
                }
            }
        }

        private fun parseArray(depth: Int): List<Any?> {
            expect('[')
            skipWhitespace()
            val list = ArrayList<Any?>()
            if (peek() == ']') {
                index++
                return list
            }
            while (true) {
                list.add(parseValue(depth))
                skipWhitespace()
                when (val sep = peek()) {
                    ',' -> index++
                    ']' -> {
                        index++
                        return list
                    }
                    else -> throw IllegalArgumentException("Expected ',' or ']' at index $index, found '$sep'")
                }
            }
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (index < src.length) {
                val ch = src[index++]
                when {
                    ch == '"' -> return sb.toString()
                    ch == '\\' -> {
                        if (isAtEnd()) throw IllegalArgumentException("Unterminated escape sequence")
                        when (val esc = src[index++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> sb.append(parseUnicodeEscape())
                            else -> throw IllegalArgumentException("Invalid escape '\\$esc' at index ${index - 1}")
                        }
                    }
                    ch.code < 0x20 -> throw IllegalArgumentException("Unescaped control char at index ${index - 1}")
                    else -> sb.append(ch)
                }
            }
            throw IllegalArgumentException("Unterminated JSON string")
        }

        private fun parseUnicodeEscape(): Char {
            if (index + 4 > src.length) {
                throw IllegalArgumentException("Incomplete unicode escape at index $index")
            }
            val hex = src.substring(index, index + 4)
            index += 4
            val codePoint = hex.toIntOrNull(16)
                ?: throw IllegalArgumentException("Invalid unicode escape '\\u$hex'")
            return codePoint.toChar()
        }

        private fun parseNumber(): Number {
            val start = index
            if (peek() == '-') index++
            if (isAtEnd()) throw IllegalArgumentException("Invalid JSON number at index $start")
            when (src[index]) {
                '0' -> index++
                in '1'..'9' -> while (!isAtEnd() && src[index] in '0'..'9') index++
                else -> throw IllegalArgumentException("Invalid JSON number at index $index")
            }
            var isFloating = false
            if (!isAtEnd() && src[index] == '.') {
                isFloating = true
                index++
                if (isAtEnd() || src[index] !in '0'..'9') {
                    throw IllegalArgumentException("Invalid fraction in JSON number at index $index")
                }
                while (!isAtEnd() && src[index] in '0'..'9') index++
            }
            if (!isAtEnd() && (src[index] == 'e' || src[index] == 'E')) {
                isFloating = true
                index++
                if (!isAtEnd() && (src[index] == '+' || src[index] == '-')) index++
                if (isAtEnd() || src[index] !in '0'..'9') {
                    throw IllegalArgumentException("Invalid exponent in JSON number at index $index")
                }
                while (!isAtEnd() && src[index] in '0'..'9') index++
            }
            val raw = src.substring(start, index)
            return if (isFloating) {
                val parsed = raw.toDoubleOrNull()
                    ?: throw IllegalArgumentException("Invalid floating number '$raw'")
                if (!parsed.isFinite()) {
                    throw IllegalArgumentException("Non-finite JSON number '$raw'")
                }
                parsed
            } else {
                raw.toLongOrNull() ?: raw.toDoubleOrNull()
                    ?: throw IllegalArgumentException("Invalid integer number '$raw'")
            }
        }

        private fun parseLiteral(expected: String, result: Any?): Any? {
            if (!src.startsWith(expected, index)) {
                throw IllegalArgumentException("Invalid JSON literal at index $index")
            }
            index += expected.length
            return result
        }

        private fun expect(ch: Char) {
            if (isAtEnd() || src[index] != ch) {
                throw IllegalArgumentException("Expected '$ch' at index $index")
            }
            index++
        }

        private fun peek(): Char? = if (isAtEnd()) null else src[index]
    }
}
