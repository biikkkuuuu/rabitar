package com.rabitar.app.data.local

import android.content.Context
import com.rabitar.app.data.model.ApplicationItem
import com.rabitar.app.data.model.OutreachPersona
import com.rabitar.app.data.model.ReferralDraft
import com.rabitar.app.data.model.ResumeVersion
import com.rabitar.app.data.model.UserProfile
import org.json.JSONArray
import org.json.JSONObject

class SessionManager(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var isOnboardingDone: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING_DONE, false)
        set(value) = prefs.edit().putBoolean(KEY_ONBOARDING_DONE, value).apply()

    var isDarkMode: Boolean
        get() = prefs.getBoolean(KEY_DARK_MODE, false)
        set(value) = prefs.edit().putBoolean(KEY_DARK_MODE, value).apply()

    var geminiApiKey: String
        get() = prefs.getString(KEY_GEMINI_API_KEY, "") ?: ""
        set(value) = prefs.edit().putString(KEY_GEMINI_API_KEY, value.trim()).apply()

    var resumeUploaded: Boolean
        get() = prefs.getBoolean(KEY_RESUME_UPLOADED, false)
        set(value) = prefs.edit().putBoolean(KEY_RESUME_UPLOADED, value).apply()

    var userProfile: UserProfile?
        get() = readJson(KEY_USER_PROFILE_JSON) { raw ->
            val obj = JSONObject(raw)
            val defaults = UserProfile()
            UserProfile(
                name = obj.optString("name", defaults.name),
                role = obj.optString("role", defaults.role),
                phone = obj.optString("phone", defaults.phone),
                location = obj.optString("location", defaults.location),
                email = obj.optString("email", defaults.email),
                workType = obj.optString("workType", defaults.workType),
                field = obj.optString("field", defaults.field),
                preferredLocation = obj.optString("preferredLocation", defaults.preferredLocation),
                stage = obj.optString("stage", defaults.stage),
                preferredCvFormat = obj.optString("preferredCvFormat", defaults.preferredCvFormat),
                resumeName = obj.optString("resumeName", defaults.resumeName),
                skills = obj.optJSONArray("skills")?.toStringList() ?: defaults.skills,
                experience = obj.optJSONArray("experience")?.toStringList() ?: defaults.experience,
                education = obj.optJSONArray("education")?.toStringList() ?: defaults.education
            )
        }
        set(value) = writeJson(KEY_USER_PROFILE_JSON, value?.let { profile ->
            JSONObject().apply {
                put("name", profile.name)
                put("role", profile.role)
                put("phone", profile.phone)
                put("location", profile.location)
                put("email", profile.email)
                put("workType", profile.workType)
                put("field", profile.field)
                put("preferredLocation", profile.preferredLocation)
                put("stage", profile.stage)
                put("preferredCvFormat", profile.preferredCvFormat)
                put("resumeName", profile.resumeName)
                put("skills", profile.skills.toJsonArray())
                put("experience", profile.experience.toJsonArray())
                put("education", profile.education.toJsonArray())
            }.toString()
        })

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
                            isSent = obj.optBoolean("isSent", false)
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
        private const val KEY_RESUME_UPLOADED = "resume_uploaded"
        private const val KEY_USER_PROFILE_JSON = "user_profile_json"
        private const val KEY_APPLICATIONS_JSON = "applications_json"
        private const val KEY_REFERRALS_JSON = "referrals_json"
        private const val KEY_RESUME_VERSIONS_JSON = "resume_versions_json"
        private const val KEY_SKIPPED_JOB_IDS_JSON = "skipped_job_ids_json"
        private const val KEY_MATCHED_JOB_IDS_JSON = "matched_job_ids_json"
    }
}
