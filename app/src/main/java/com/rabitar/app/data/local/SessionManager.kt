package com.rabitar.app.data.local

import android.content.Context
import com.rabitar.app.data.model.ApplicationItem
import com.rabitar.app.data.model.OutreachPersona
import com.rabitar.app.data.model.ReferralDraft
import com.rabitar.app.data.model.ResumeVersion
import com.rabitar.app.data.model.UserProfile
import org.json.JSONArray
import org.json.JSONObject

class SessionManager(
    context: Context,
    private val secureStorage: SecureStorage = SecureStorage(context)
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var isOnboardingDone: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING_DONE, false)
        set(value) = prefs.edit().putBoolean(KEY_ONBOARDING_DONE, value).apply()

    var hasCompletedOrSkippedOnboarding: Boolean
        get() = isOnboardingDone || prefs.getBoolean("has_completed_or_skipped_onboarding", false)
        set(value) = prefs.edit()
            .putBoolean(KEY_ONBOARDING_DONE, value)
            .putBoolean("has_completed_or_skipped_onboarding", value)
            .apply()

    var isDarkMode: Boolean
        get() = prefs.getBoolean(KEY_DARK_MODE, false)
        set(value) = prefs.edit().putBoolean(KEY_DARK_MODE, value).apply()

    var geminiApiKey: String
        get() {
            val encrypted = secureStorage.getString(KEY_GEMINI_API_KEY)
            if (!encrypted.isNullOrBlank()) {
                if (prefs.contains(KEY_GEMINI_API_KEY)) {
                    prefs.edit().remove(KEY_GEMINI_API_KEY).apply()
                }
                return encrypted
            }
            if (prefs.contains(KEY_GEMINI_API_KEY)) {
                val legacy = prefs.getString(KEY_GEMINI_API_KEY, null)?.trim().orEmpty()
                if (legacy.isNotEmpty()) {
                    secureStorage.putString(KEY_GEMINI_API_KEY, legacy)
                }
                prefs.edit().remove(KEY_GEMINI_API_KEY).apply()
                return legacy
            }
            return ""
        }
        set(value) {
            val trimmed = value.trim()
            secureStorage.putString(KEY_GEMINI_API_KEY, trimmed.ifEmpty { null })
            if (prefs.contains(KEY_GEMINI_API_KEY)) {
                prefs.edit().remove(KEY_GEMINI_API_KEY).apply()
            }
        }

    var authToken: String
        get() = secureStorage.getString(KEY_AUTH_TOKEN) ?: ""
        set(value) {
            val trimmed = value.trim()
            secureStorage.putString(KEY_AUTH_TOKEN, trimmed.ifEmpty { null })
        }

    var gmailRefreshToken: String
        get() = secureStorage.getString(KEY_GMAIL_REFRESH_TOKEN) ?: ""
        set(value) {
            val trimmed = value.trim()
            secureStorage.putString(KEY_GMAIL_REFRESH_TOKEN, trimmed.ifEmpty { null })
        }

    var isGmailConnected: Boolean
        get() = prefs.getBoolean(KEY_GMAIL_CONNECTED, false)
        set(value) = prefs.edit().putBoolean(KEY_GMAIL_CONNECTED, value).apply()

    var isWhatsAppConnected: Boolean
        get() = prefs.getBoolean(KEY_WHATSAPP_CONNECTED, false)
        set(value) = prefs.edit().putBoolean(KEY_WHATSAPP_CONNECTED, value).apply()

    var isRecruiterVisible: Boolean
        get() = prefs.getBoolean(KEY_RECRUITER_VISIBLE, true)
        set(value) = prefs.edit().putBoolean(KEY_RECRUITER_VISIBLE, value).apply()

    var showResumeToRecruiters: Boolean
        get() = prefs.getBoolean(KEY_SHOW_RESUME_TO_RECRUITERS, true)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_RESUME_TO_RECRUITERS, value).apply()

    var autoApplyViaEmail: Boolean
        get() = prefs.getBoolean(KEY_AUTO_APPLY_EMAIL, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_APPLY_EMAIL, value).apply()

    var autoApplyViaForms: Boolean
        get() = prefs.getBoolean(KEY_AUTO_APPLY_FORMS, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_APPLY_FORMS, value).apply()

    var notifyNewJobs: Boolean
        get() = prefs.getBoolean(KEY_NOTIFY_NEW_JOBS, true)
        set(value) = prefs.edit().putBoolean(KEY_NOTIFY_NEW_JOBS, value).apply()

    var notifyUpdates: Boolean
        get() = prefs.getBoolean(KEY_NOTIFY_UPDATES, true)
        set(value) = prefs.edit().putBoolean(KEY_NOTIFY_UPDATES, value).apply()

    var notifyWeeklySummary: Boolean
        get() = prefs.getBoolean(KEY_NOTIFY_WEEKLY_SUMMARY, false)
        set(value) = prefs.edit().putBoolean(KEY_NOTIFY_WEEKLY_SUMMARY, value).apply()

    var fcmToken: String
        get() = prefs.getString(KEY_FCM_TOKEN, null)?.trim().orEmpty()
        set(value) = prefs.edit().putString(KEY_FCM_TOKEN, value.trim()).apply()

    var resumeUploaded: Boolean
        get() = prefs.getBoolean(KEY_RESUME_UPLOADED, false)
        set(value) = prefs.edit().putBoolean(KEY_RESUME_UPLOADED, value).apply()

    var userProfile: UserProfile?
        get() = readJson(KEY_USER_PROFILE_JSON) { raw ->
            val obj = JSONObject(raw)
            val defaults = UserProfile()

            val storedEmail = secureStorage.getString(KEY_USER_EMAIL)
            val hasLegacyEmail = obj.has("email")
            val legacyEmail = if (hasLegacyEmail) obj.optString("email", "") else ""
            val email = if (!storedEmail.isNullOrEmpty()) {
                storedEmail
            } else if (legacyEmail.isNotEmpty()) {
                secureStorage.putString(KEY_USER_EMAIL, legacyEmail)
                legacyEmail
            } else {
                defaults.email
            }

            val storedPhone = secureStorage.getString(KEY_USER_PHONE)
            val hasLegacyPhone = obj.has("phone")
            val legacyPhone = if (hasLegacyPhone) obj.optString("phone", "") else ""
            val phone = if (!storedPhone.isNullOrEmpty()) {
                storedPhone
            } else if (legacyPhone.isNotEmpty()) {
                secureStorage.putString(KEY_USER_PHONE, legacyPhone)
                legacyPhone
            } else {
                defaults.phone
            }

            if (hasLegacyEmail || hasLegacyPhone) {
                obj.remove("email")
                obj.remove("phone")
                writeJson(KEY_USER_PROFILE_JSON, obj.toString())
            }

            UserProfile(
                name = obj.optString("name", defaults.name),
                role = obj.optString("role", defaults.role),
                phone = phone,
                location = obj.optString("location", defaults.location),
                email = email,
                college = obj.optString("college", defaults.college),
                workType = obj.optString("workType", defaults.workType),
                field = obj.optString("field", defaults.field),
                preferredLocation = obj.optString("preferredLocation", defaults.preferredLocation),
                stage = obj.optString("stage", defaults.stage),
                availabilityStatus = obj.optString("availabilityStatus", defaults.availabilityStatus),
                gender = obj.optString("gender", defaults.gender),
                dateOfBirth = obj.optString("dateOfBirth", defaults.dateOfBirth),
                expectedAnnualPay = obj.optString("expectedAnnualPay", defaults.expectedAnnualPay),
                expectedMonthlyStipend = obj.optString("expectedMonthlyStipend", defaults.expectedMonthlyStipend),
                openToRelocate = obj.optString("openToRelocate", defaults.openToRelocate),
                preferredJobSource = obj.optString("preferredJobSource", defaults.preferredJobSource),
                targetRoles = obj.optJSONArray("targetRoles")?.toStringList() ?: defaults.targetRoles,
                targetLocations = obj.optJSONArray("targetLocations")?.toStringList() ?: defaults.targetLocations,
                preferredCvFormat = obj.optString("preferredCvFormat", defaults.preferredCvFormat),
                resumeName = obj.optString("resumeName", defaults.resumeName),
                skills = obj.optJSONArray("skills")?.toStringList() ?: defaults.skills,
                experience = obj.optJSONArray("experience")?.toStringList() ?: defaults.experience,
                education = obj.optJSONArray("education")?.toStringList() ?: defaults.education
            )
        }
        set(value) {
            if (value == null) {
                secureStorage.remove(KEY_USER_EMAIL)
                secureStorage.remove(KEY_USER_PHONE)
                writeJson(KEY_USER_PROFILE_JSON, null)
                return
            }
            secureStorage.putString(KEY_USER_EMAIL, value.email.ifEmpty { null })
            secureStorage.putString(KEY_USER_PHONE, value.phone.ifEmpty { null })
            writeJson(
                KEY_USER_PROFILE_JSON,
                JSONObject().apply {
                    put("name", value.name)
                    put("role", value.role)
                    put("location", value.location)
                    put("college", value.college)
                    put("workType", value.workType)
                    put("field", value.field)
                    put("preferredLocation", value.preferredLocation)
                    put("stage", value.stage)
                    put("availabilityStatus", value.availabilityStatus)
                    put("gender", value.gender)
                    put("dateOfBirth", value.dateOfBirth)
                    put("expectedAnnualPay", value.expectedAnnualPay)
                    put("expectedMonthlyStipend", value.expectedMonthlyStipend)
                    put("openToRelocate", value.openToRelocate)
                    put("preferredJobSource", value.preferredJobSource)
                    put("targetRoles", value.targetRoles.toJsonArray())
                    put("targetLocations", value.targetLocations.toJsonArray())
                    put("preferredCvFormat", value.preferredCvFormat)
                    put("resumeName", value.resumeName)
                    put("skills", value.skills.toJsonArray())
                    put("experience", value.experience.toJsonArray())
                    put("education", value.education.toJsonArray())
                }.toString()
            )
        }

    var applications: List<ApplicationItem>?
        get() = readJson(KEY_APPLICATIONS_JSON) { raw ->
            val array = JSONArray(raw)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    add(
                        ApplicationItem(
                            id = obj.optString("id", ""),
                            jobId = obj.optString("jobId", ""),
                            jobTitle = obj.optString("jobTitle", ""),
                            company = obj.optString("company", ""),
                            stage = obj.optString("stage", "Applied"),
                            date = obj.optString("date", ""),
                            filledCount = obj.optInt("filledCount", 0),
                            totalQuestions = obj.optInt("totalQuestions", 7),
                            cvVersionTag = obj.optString("cvVersionTag", "v1.0 · Master")
                        )
                    )
                }
            }
        }
        set(value) = writeJson(KEY_APPLICATIONS_JSON, value?.let { list ->
            JSONArray().apply {
                list.forEach { item ->
                    put(
                        JSONObject().apply {
                            put("id", item.id)
                            put("jobId", item.jobId)
                            put("jobTitle", item.jobTitle)
                            put("company", item.company)
                            put("stage", item.stage)
                            put("date", item.date)
                            put("filledCount", item.filledCount)
                            put("totalQuestions", item.totalQuestions)
                            put("cvVersionTag", item.cvVersionTag)
                        }
                    )
                }
            }.toString()
        })

    var referrals: List<ReferralDraft>?
        get() = readJson(KEY_REFERRALS_JSON) { raw ->
            val array = JSONArray(raw)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val messagesObj = obj.optJSONObject("messagesByPersona")
                    val messages = mutableMapOf<OutreachPersona, String>()
                    if (messagesObj != null) {
                        val keys = messagesObj.keys()
                        while (keys.hasNext()) {
                            val personaName = keys.next()
                            val persona = runCatching { OutreachPersona.valueOf(personaName) }.getOrNull()
                                ?: continue
                            messages[persona] = messagesObj.optString(personaName, "")
                        }
                    }
                    add(
                        ReferralDraft(
                            id = obj.optString("id", ""),
                            company = obj.optString("company", ""),
                            role = obj.optString("role", ""),
                            recipientHint = obj.optString("recipientHint", ""),
                            messagesByPersona = messages,
                            isSent = obj.optBoolean("isSent", false),
                            contactSource = obj.optString("contactSource", ""),
                            contactConfidence = obj.optString("contactConfidence", ""),
                            warning = obj.optString("warning", ""),
                            linkedinUrl = obj.optString("linkedinUrl", "")
                        )
                    )
                }
            }
        }
        set(value) = writeJson(KEY_REFERRALS_JSON, value?.let { list ->
            JSONArray().apply {
                list.forEach { draft ->
                    val messagesObj = JSONObject().apply {
                        draft.messagesByPersona.forEach { (persona, text) ->
                            put(persona.name, text)
                        }
                    }
                    put(
                        JSONObject().apply {
                            put("id", draft.id)
                            put("company", draft.company)
                            put("role", draft.role)
                            put("recipientHint", draft.recipientHint)
                            put("isSent", draft.isSent)
                            put("contactSource", draft.contactSource)
                            put("contactConfidence", draft.contactConfidence)
                            put("warning", draft.warning)
                            put("linkedinUrl", draft.linkedinUrl)
                            put("messagesByPersona", messagesObj)
                        }
                    )
                }
            }.toString()
        })

    var resumeVersions: List<ResumeVersion>?
        get() = readJson(KEY_RESUME_VERSIONS_JSON) { raw ->
            val array = JSONArray(raw)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    add(
                        ResumeVersion(
                            id = obj.optString("id", ""),
                            versionTag = obj.optString("versionTag", ""),
                            targetRole = obj.optString("targetRole", ""),
                            company = obj.optString("company", ""),
                            countryFormat = obj.optString("countryFormat", "India"),
                            createdAt = obj.optString("createdAt", "")
                        )
                    )
                }
            }
        }
        set(value) = writeJson(KEY_RESUME_VERSIONS_JSON, value?.let { list ->
            JSONArray().apply {
                list.forEach { version ->
                    put(
                        JSONObject().apply {
                            put("id", version.id)
                            put("versionTag", version.versionTag)
                            put("targetRole", version.targetRole)
                            put("company", version.company)
                            put("countryFormat", version.countryFormat)
                            put("createdAt", version.createdAt)
                        }
                    )
                }
            }.toString()
        })

    var skippedJobIds: List<String>?
        get() = readJson(KEY_SKIPPED_JOB_IDS_JSON) { raw -> JSONArray(raw).toStringList() }
        set(value) = writeJson(KEY_SKIPPED_JOB_IDS_JSON, value?.toJsonArray()?.toString())

    var matchedJobIds: List<String>?
        get() = readJson(KEY_MATCHED_JOB_IDS_JSON) { raw -> JSONArray(raw).toStringList() }
        set(value) = writeJson(KEY_MATCHED_JOB_IDS_JSON, value?.toJsonArray()?.toString())

    fun clearSession() {
        secureStorage.remove(KEY_GEMINI_API_KEY)
        secureStorage.remove(KEY_AUTH_TOKEN)
        secureStorage.remove(KEY_GMAIL_REFRESH_TOKEN)
        secureStorage.remove(KEY_USER_EMAIL)
        secureStorage.remove(KEY_USER_PHONE)
        prefs.edit().clear().apply()
    }

    private fun <T> readJson(key: String, decode: (String) -> T): T? {
        if (!prefs.contains(key)) return null
        val raw = prefs.getString(key, null) ?: return null
        return runCatching { decode(raw) }.getOrNull()
    }

    private fun writeJson(key: String, json: String?) {
        val editor = prefs.edit()
        if (json == null) {
            editor.remove(key)
        } else {
            editor.putString(key, json)
        }
        editor.apply()
    }

    private fun List<String>.toJsonArray(): JSONArray {
        return JSONArray().apply {
            forEach { put(it) }
        }
    }

    private fun JSONArray.toStringList(): List<String> {
        return buildList(length()) {
            for (i in 0 until length()) {
                val value = optString(i, "")
                if (value.isNotEmpty() || !isNull(i)) {
                    add(value)
                }
            }
        }
    }

    companion object {
        private const val PREFS_NAME = "rabitar_session"
        private const val KEY_ONBOARDING_DONE = "onboarding_done"
        private const val KEY_DARK_MODE = "dark_mode"
        private const val KEY_GEMINI_API_KEY = "gemini_api_key"
        private const val KEY_AUTH_TOKEN = "auth_token"
        private const val KEY_GMAIL_REFRESH_TOKEN = "gmail_refresh_token"
        private const val KEY_USER_EMAIL = "user_email"
        private const val KEY_USER_PHONE = "user_phone"
        private const val KEY_RESUME_UPLOADED = "resume_uploaded"
        private const val KEY_USER_PROFILE_JSON = "user_profile_json"
        private const val KEY_APPLICATIONS_JSON = "applications_json"
        private const val KEY_REFERRALS_JSON = "referrals_json"
        private const val KEY_RESUME_VERSIONS_JSON = "resume_versions_json"
        private const val KEY_SKIPPED_JOB_IDS_JSON = "skipped_job_ids_json"
        private const val KEY_MATCHED_JOB_IDS_JSON = "matched_job_ids_json"
        private const val KEY_GMAIL_CONNECTED = "gmail_connected"
        private const val KEY_WHATSAPP_CONNECTED = "whatsapp_connected"
        private const val KEY_RECRUITER_VISIBLE = "recruiter_visible"
        private const val KEY_SHOW_RESUME_TO_RECRUITERS = "show_resume_to_recruiters"
        private const val KEY_AUTO_APPLY_EMAIL = "auto_apply_email"
        private const val KEY_AUTO_APPLY_FORMS = "auto_apply_forms"
        private const val KEY_NOTIFY_NEW_JOBS = "notify_new_jobs"
        private const val KEY_NOTIFY_UPDATES = "notify_updates"
        private const val KEY_NOTIFY_WEEKLY_SUMMARY = "notify_weekly_summary"
        private const val KEY_FCM_TOKEN = "fcm_token"
    }
}
