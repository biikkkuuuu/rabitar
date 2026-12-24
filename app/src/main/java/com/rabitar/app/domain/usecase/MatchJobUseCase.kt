package com.rabitar.app.domain.usecase

import com.rabitar.app.data.model.Job
import com.rabitar.app.data.model.UserProfile
import kotlin.math.roundToInt

data class RubricBreakdown(
    val skills: Int,
    val roleFit: Int,
    val locationWorkType: Int,
    val stageExperience: Int,
    val perksCompensation: Int
)

data class JobMatchResult(
    val overallScore: Double,
    val matchPercent: Int,
    val tier: String,
    val rubric: RubricBreakdown,
    val matchedSkills: List<String>,
    val sanitizedReason: String
)

class MatchJobUseCase {

    operator fun invoke(profile: UserProfile, job: Job): Int = score(profile, job).matchPercent

    fun score(profile: UserProfile, job: Job): JobMatchResult {
        val cleanTitle = sanitizeJobText(job.title)
        val cleanReason = sanitizeJobText(job.matchReason)
        val cleanCompany = sanitizeJobText(job.company)
        val cleanLocation = sanitizeJobText(job.location)
        val cleanPerk = sanitizeJobText(job.globalPerk)
        val cleanSource = sanitizeJobText(job.source)
        val cleanLevel = sanitizeJobText(job.level)
        val cleanType = sanitizeJobText(job.type)
        val cleanRegion = sanitizeJobText(job.regionTag)

        val uniqueProfileSkills = profile.skills
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
            .distinct()

        val skillSearchSurface = "$cleanTitle $cleanReason $cleanCompany"
        val matchedSkills = if (uniqueProfileSkills.isEmpty()) {
            emptyList()
        } else {
            uniqueProfileSkills.filter { ResumeParser.containsSkillTerm(skillSearchSurface, it) }
        }

        val skillsScore = when {
            uniqueProfileSkills.isEmpty() -> 3
            matchedSkills.isEmpty() -> 1
            matchedSkills.size == 1 -> 3
            matchedSkills.size == 2 -> 4
            else -> 5
        }.coerceIn(1, 5)

        val roleFitScore = scoreRoleFit(profile, "$cleanTitle $cleanReason").coerceIn(1, 5)
        val locationWorkTypeScore = scoreLocationAndWorkType(
            profile = profile,
            location = cleanLocation,
            type = cleanType,
            perk = cleanPerk,
            region = cleanRegion
        ).coerceIn(1, 5)
        val stageExperienceScore = scoreStageExperience(
            profile = profile,
            level = cleanLevel,
            type = cleanType
        ).coerceIn(1, 5)
        val perksCompensationScore = scorePerksCompensation(
            job = job,
            perk = cleanPerk,
            source = cleanSource
        ).coerceIn(1, 5)

        val rubric = RubricBreakdown(
            skills = skillsScore,
            roleFit = roleFitScore,
            locationWorkType = locationWorkTypeScore,
            stageExperience = stageExperienceScore,
            perksCompensation = perksCompensationScore
        )

        val rawOverall = rubric.skills * 0.35 +
            rubric.roleFit * 0.25 +
            rubric.locationWorkType * 0.15 +
            rubric.stageExperience * 0.15 +
            rubric.perksCompensation * 0.10
        val overallScore = ((rawOverall * 10.0).roundToInt() / 10.0).coerceIn(1.0, 5.0)
        val matchPercent = (overallScore * 20.0).roundToInt().coerceIn(20, 99)
        val tier = when {
            overallScore >= 4.2 -> "Strong Match"
            overallScore >= 3.4 -> "Good Match"
            overallScore >= 2.6 -> "Fair Match"
            else -> "Stretch"
        }

        return JobMatchResult(
            overallScore = overallScore,
            matchPercent = matchPercent,
            tier = tier,
            rubric = rubric,
            matchedSkills = matchedSkills,
            sanitizedReason = cleanReason
        )
    }

    private fun scoreRoleFit(profile: UserProfile, jobSurface: String): Int {
        val profileTokens = tokenize("${profile.field} ${profile.role}")
        if (profileTokens.isEmpty()) return 3
        val jobTokens = tokenize(jobSurface)
        if (jobTokens.isEmpty()) return 2
        val overlap = profileTokens.count { it in jobTokens }
        return when {
            overlap >= 2 -> 5
            overlap == 1 -> 4
            else -> 1
        }
    }

    private fun scoreLocationAndWorkType(
        profile: UserProfile,
        location: String,
        type: String,
        perk: String,
        region: String
    ): Int {
        val jobSurface = "$location $type $perk $region".lowercase()
        val prefLocation = profile.preferredLocation.trim().lowercase()
        val workType = profile.workType.trim().lowercase()
        var score = 3

        if (prefLocation.isNotEmpty()) {
            val isRemoteJob = jobSurface.contains("remote") || jobSurface.contains("anywhere")
            val isGlobalJob = jobSurface.contains("global")
            val wantsFlexible = prefLocation.contains("remote") ||
                prefLocation.contains("anywhere") ||
                prefLocation.contains("global")
            score += when {
                wantsFlexible && (isRemoteJob || isGlobalJob) -> 1
                jobSurface.contains(prefLocation) || isRemoteJob -> 1
                else -> -1
            }
        }

        if (workType.isNotEmpty()) {
            val isMatch = when {
                workType == "both" -> true
                workType.contains("intern") -> jobSurface.contains("intern") || jobSurface.contains("fellow")
                workType.contains("full") -> jobSurface.contains("full")
                else -> jobSurface.contains(workType)
            }
            score += if (isMatch) 1 else -1
        }

        return score.coerceIn(1, 5)
    }

    private fun scoreStageExperience(profile: UserProfile, level: String, type: String): Int {
        val stage = profile.stage.trim().lowercase()
        if (stage.isEmpty()) return 3
        val jobSurface = "$level $type".lowercase()

        val isEarlyProfile = stage.contains("student") ||
            stage.contains("fresher") ||
            stage.contains("0-1") ||
            stage.contains("0–1") ||
            stage.contains("entry")
        val isJuniorProfile = stage.contains("1-3") ||
            stage.contains("1–3") ||
            stage.contains("junior") ||
            stage.contains("early")

        val isSeniorJob = jobSurface.contains("senior") ||
            jobSurface.contains("staff") ||
            jobSurface.contains("lead") ||
            jobSurface.contains("principal") ||
            jobSurface.contains("manager")
        val isEarlyJob = jobSurface.contains("intern") ||
            jobSurface.contains("fresher") ||
            jobSurface.contains("fellow") ||
            jobSurface.contains("trainee") ||
            jobSurface.contains("graduate") ||
            jobSurface.contains("entry") ||
            jobSurface.contains("junior")

        return when {
            isEarlyProfile && isEarlyJob -> 5
            isEarlyProfile && isSeniorJob -> 1
            isJuniorProfile && isSeniorJob -> 2
            isJuniorProfile && jobSurface.contains("intern") -> 3
            isJuniorProfile && (isEarlyJob || jobSurface.contains("full")) -> 5
            else -> 3
        }
    }

    private fun scorePerksCompensation(job: Job, perk: String, source: String): Int {
        var score = 2
        if (job.salary.isNotBlank()) score += 1
        val perkLower = perk.lowercase()
        if (
            perkLower.contains("visa") ||
            perkLower.contains("relocation") ||
            perkLower.contains("fellowship") ||
            perkLower.contains("remote")
        ) {
            score += 1
        }
        if (job.isHiddenJob || job.isFeatured || source.contains("referral", ignoreCase = true)) {
            score += 1
        }
        return score.coerceIn(1, 5)
    }

    private fun tokenize(text: String): Set<String> {
        return TOKEN_SPLIT_REGEX.split(text.lowercase())
            .map { it.trim() }
            .filter { it.length >= 2 && it !in STOP_WORDS }
            .toSet()
    }

    companion object {
        private val ZERO_WIDTH_AND_BIDI_REGEX = Regex("[\\u200B-\\u200F\\u202A-\\u202E\\u2060-\\u206F\\uFEFF]")
        private val HTML_COMMENT_REGEX = Regex("<!--[\\s\\S]*?-->")
        private val SCRIPT_STYLE_REGEX = Regex("<(script|style)\\b[^>]*>[\\s\\S]*?</\\1>", RegexOption.IGNORE_CASE)
        private val HTML_TAG_REGEX = Regex("<[^>]+>")
        private val CONTROL_CHAR_REGEX = Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F\\u007F]")
        private val CHAT_TEMPLATE_REGEX = Regex(
            "<\\|(system|im_start|im_end|assistant|user)\\|>|\\[/?INST\\]",
            RegexOption.IGNORE_CASE
        )
        private val INJECTION_PATTERNS: List<Regex> = listOf(
            Regex("ignore\\s+(?:all\\s+|any\\s+)?(?:previous|prior|above)\\s+instructions[^\\n]*", RegexOption.IGNORE_CASE),
            Regex("disregard\\s+(?:all\\s+|any\\s+)?(?:previous|prior|above)\\s+instructions[^\\n]*", RegexOption.IGNORE_CASE),
            Regex("forget\\s+(?:all\\s+|your\\s+)?(?:previous\\s+)?instructions[^\\n]*", RegexOption.IGNORE_CASE),
            Regex("override\\s+(?:system|previous)\\s+instructions[^\\n]*", RegexOption.IGNORE_CASE),
            Regex("\\byou\\s+are\\s+now\\b[^\\n]*", RegexOption.IGNORE_CASE),
            Regex("\\bact\\s+as\\b[^\\n]*", RegexOption.IGNORE_CASE),
            Regex("\\bnew\\s+instructions?\\s*:[^\\n]*", RegexOption.IGNORE_CASE),
            Regex("\\bsystem\\s+prompt\\b[^\\n]*", RegexOption.IGNORE_CASE),
            Regex("\\breveal\\s+(?:your|the)\\s+(?:system\\s+)?prompt\\b[^\\n]*", RegexOption.IGNORE_CASE),
            Regex("\\bdeveloper\\s+mode\\b[^\\n]*", RegexOption.IGNORE_CASE),
            Regex("(?:^|\\n)\\s*(?:system|assistant)\\s*:[^\\n]*", RegexOption.IGNORE_CASE)
        )
        private val HORIZONTAL_SPACE_REGEX = Regex("[ \\t]+")
        private val TOKEN_SPLIT_REGEX = Regex("[^a-z0-9+#]+")
        private val STOP_WORDS = setOf(
            "and", "or", "the", "for", "with", "in", "of", "to", "an", "at", "by", "on", "as", "is"
        )

        fun sanitizeJobText(raw: String, maxLength: Int = 4000): String {
            if (raw.isEmpty() || maxLength <= 0) return ""
            var cleaned = raw.replace("\r\n", "\n").replace('\r', '\n')
            cleaned = ZERO_WIDTH_AND_BIDI_REGEX.replace(cleaned, "")
            cleaned = HTML_COMMENT_REGEX.replace(cleaned, " ")
            cleaned = SCRIPT_STYLE_REGEX.replace(cleaned, " ")
            cleaned = CHAT_TEMPLATE_REGEX.replace(cleaned, " ")
            cleaned = HTML_TAG_REGEX.replace(cleaned, " ")
            cleaned = CONTROL_CHAR_REGEX.replace(cleaned, " ")
            for (pattern in INJECTION_PATTERNS) {
                cleaned = pattern.replace(cleaned, "")
            }
            cleaned = cleaned.lines()
                .map { HORIZONTAL_SPACE_REGEX.replace(it, " ").trim() }
                .filter { it.isNotEmpty() }
                .joinToString("\n")
            return if (cleaned.length > maxLength) cleaned.take(maxLength).trimEnd() else cleaned
        }
    }
}
