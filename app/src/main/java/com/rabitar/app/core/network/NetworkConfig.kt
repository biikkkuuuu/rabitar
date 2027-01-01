package com.rabitar.app.core.network

import com.rabitar.app.BuildConfig

object NetworkConfig {
    // Firestore / Storage constants
    const val COLLECTION_USERS = "users"
    const val COLLECTION_JOBS = "jobs"
    const val COLLECTION_APPLICATIONS = "applications"
    const val COLLECTION_REFERRALS = "referrals"
    const val STORAGE_RESUMES_PATH = "resumes"

    // Node.js / Express backend defaults (configurable via local.properties RABITAR_API_BASE_URL)
    val DEFAULT_API_BASE_URL: String = normalizeBaseUrl(BuildConfig.RABITAR_API_BASE_URL)
    val BASE_URL_V1: String = "${DEFAULT_API_BASE_URL}/api/v1/"
    const val CONNECT_TIMEOUT_MS = 8_000
    const val READ_TIMEOUT_MS = 20_000

    // Backend API routes
    const val ENDPOINT_HEALTH = "/health"
    const val ENDPOINT_AUTH_GOOGLE = "/api/v1/auth/google"
    const val ENDPOINT_AUTH_DEV_LOGIN = "/api/v1/auth/dev-login"
    const val ENDPOINT_JOBS = "/api/v1/jobs"
    const val ENDPOINT_JOBS_SYNC = "/api/v1/jobs/sync"
    const val ENDPOINT_AI_CHAT = "/api/v1/ai/chat"
    const val ENDPOINT_AI_CV_CRITIC = "/api/v1/ai/cv-critic"
    const val ENDPOINT_APPLICATIONS = "/api/v1/applications"
    const val ENDPOINT_OUTREACH_GENERATE = "/api/v1/outreach/generate"
    const val ENDPOINT_REFERRALS = "/api/v1/referrals"
    const val ENDPOINT_PROFILE = "/api/v1/profile"
    const val ENDPOINT_RESUME_UPLOAD = "/api/v1/resumes/upload"

    fun jobSwipeEndpoint(jobId: String): String = "/api/v1/jobs/$jobId/swipe"

    fun applicationPatchEndpoint(applicationId: String): String =
        "/api/v1/applications/$applicationId"

    fun referralSendEndpoint(referralId: String): String =
        "/api/v1/referrals/$referralId/send"

    fun normalizeBaseUrl(raw: String): String =
        raw.trim().trimEnd('/')
}
