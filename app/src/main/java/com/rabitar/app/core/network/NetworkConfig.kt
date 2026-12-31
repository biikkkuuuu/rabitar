package com.rabitar.app.core.network

object NetworkConfig {
    // Firestore / Storage constants
    const val COLLECTION_USERS = "users"
    const val COLLECTION_JOBS = "jobs"
    const val COLLECTION_APPLICATIONS = "applications"
    const val COLLECTION_REFERRALS = "referrals"
    const val STORAGE_RESUMES_PATH = "resumes"

    // FastAPI backend defaults
    const val DEFAULT_API_BASE_URL = "http://10.0.2.2:8000"
    const val CONNECT_TIMEOUT_MS = 8_000
    const val READ_TIMEOUT_MS = 12_000

    // Backend API routes
    const val ENDPOINT_HEALTH = "/health"
    const val ENDPOINT_JOBS = "/api/v1/jobs"
    const val ENDPOINT_JOBS_SYNC = "/api/v1/jobs/sync"
    const val ENDPOINT_AI_CHAT = "/api/v1/ai/chat"
    const val ENDPOINT_AI_CV_CRITIC = "/api/v1/ai/cv-critic"
    const val ENDPOINT_APPLICATIONS = "/api/v1/applications"
    const val ENDPOINT_OUTREACH_GENERATE = "/api/v1/outreach/generate"
    const val ENDPOINT_PROFILE = "/api/v1/profile"
    const val ENDPOINT_RESUME_UPLOAD = "/api/v1/resumes/upload"

    fun normalizeBaseUrl(raw: String): String =
        raw.trim().trimEnd('/')
}
