package com.rabitar.app.domain.usecase

import com.rabitar.app.data.model.Job
import com.rabitar.app.data.model.UserProfile
import kotlin.math.roundToInt

data class CvCritiqueInput(
    val profile: UserProfile,
    val job: Job,
    val bullets: List<String> = profile.experience,
    val countryFormat: String = job.countryFormat
)

data class CriticStageReport(
    val agentName: String,
    val score: Int,
    val summary: String,
    val issues: List<String>,
    val suggestions: List<String>
)

data class CvCritiqueReport(
    val overallScore: Int,
    val verdict: String,
    val atsReport: CriticStageReport,
    val roleFitReport: CriticStageReport,
    val bulletImpactReport: CriticStageReport,
    val actionItems: List<String>,
    val sanitizedJobContext: String
)

class CvCriticUseCase(
    private val matchJobUseCase: MatchJobUseCase = MatchJobUseCase()
) {

    operator fun invoke(input: CvCritiqueInput): CvCritiqueReport {
        val cleanTitle = MatchJobUseCase.sanitizeJobText(input.job.title)
        val cleanCompany = MatchJobUseCase.sanitizeJobText(input.job.company)
        val cleanReason = MatchJobUseCase.sanitizeJobText(input.job.matchReason)
        val cleanPerk = MatchJobUseCase.sanitizeJobText(input.job.globalPerk)

        val sanitizedJob = input.job.copy(
            title = cleanTitle,
            company = cleanCompany,
            matchReason = cleanReason,
            globalPerk = cleanPerk
        )

        val sanitizedJobContext = buildList {
            if (cleanTitle.isNotEmpty()) add("Title: $cleanTitle")
            if (cleanCompany.isNotEmpty()) add("Company: $cleanCompany")
            if (cleanPerk.isNotEmpty()) add("Perk: $cleanPerk")
            if (cleanReason.isNotEmpty()) add("Summary: $cleanReason")
        }.joinToString("\n")

        val normalizedBullets = input.bullets.map { it.trim() }.filter { it.isNotEmpty() }

        val atsReport = runAtsComplianceCritic(
            profile = input.profile,
            bullets = normalizedBullets,
            countryFormat = input.countryFormat
        )
        val roleFitReport = runRoleFitRubricCritic(
            profile = input.profile,
            sanitizedJob = sanitizedJob
        )
        val bulletImpactReport = runBulletImpactCritic(normalizedBullets)

        val overallScore = (
            atsReport.score * 0.30 +
                roleFitReport.score * 0.40 +
                bulletImpactReport.score * 0.30
            ).roundToInt().coerceIn(0, 100)

        val verdict = when {
            overallScore >= 80 -> "Strong"
            overallScore >= 60 -> "Ready to refine"
            else -> "Needs work"
        }

        val actionItems = listOf(atsReport, roleFitReport, bulletImpactReport)
            .sortedBy { it.score }
            .flatMap { it.suggestions }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(5)

        return CvCritiqueReport(
            overallScore = overallScore,
            verdict = verdict,
            atsReport = atsReport,
            roleFitReport = roleFitReport,
            bulletImpactReport = bulletImpactReport,
            actionItems = actionItems,
            sanitizedJobContext = sanitizedJobContext
        )
    }

    private fun runAtsComplianceCritic(
        profile: UserProfile,
        bullets: List<String>,
        countryFormat: String
    ): CriticStageReport {
        var score = 0
        val issues = mutableListOf<String>()
        val suggestions = mutableListOf<String>()

        if (profile.name.isNotBlank()) {
            score += 15
        } else {
            issues.add("Missing candidate name.")
            suggestions.add("Add your full name to the CV header for ATS parsing.")
        }

        val trimmedEmail = profile.email.trim()
        when {
            trimmedEmail.isNotEmpty() && EMAIL_REGEX.matches(trimmedEmail) -> score += 15
            trimmedEmail.isNotEmpty() -> {
                score += 5
                issues.add("Email format appears invalid.")
                suggestions.add("Use a valid contact email address in your CV header.")
            }
            else -> {
                issues.add("Missing email address.")
                suggestions.add("Add a reachable email address to your CV header.")
            }
        }

        val phoneDigits = profile.phone.filter { it.isDigit() }
        when {
            phoneDigits.length >= 7 -> score += 15
            profile.phone.isNotBlank() -> {
                score += 5
                issues.add("Phone number looks incomplete.")
                suggestions.add("Include a full contact phone number with country code.")
            }
            else -> {
                issues.add("Missing phone number.")
                suggestions.add("Add a contact phone number for recruiter follow-up.")
            }
        }

        val normalizedFormat = countryFormat.trim().uppercase()
        if (normalizedFormat in VALID_COUNTRY_FORMATS) {
            score += 15
        } else {
            issues.add("Unsupported country CV format: '${countryFormat.trim()}'.")
            suggestions.add("Select a supported CV format (India, US, UK, or EU).")
        }

        val distinctSkills = profile.skills
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
            .distinct()
        when {
            distinctSkills.size >= 3 -> score += 15
            distinctSkills.isNotEmpty() -> {
                score += 8
                issues.add("Only ${distinctSkills.size} skill(s) listed; ATS matching favors at least 3.")
                suggestions.add("List at least 3 relevant technical or domain skills.")
            }
            else -> {
                issues.add("Missing skills section.")
                suggestions.add("Add a dedicated skills section with at least 3 role-relevant skills.")
            }
        }

        if (profile.education.any { it.isNotBlank() }) {
            score += 10
        } else {
            issues.add("Missing education entry.")
            suggestions.add("Add your degree, institution, and graduation year.")
        }

        if (bullets.isNotEmpty()) {
            score += 15
        } else {
            issues.add("Missing experience or project bullets.")
            suggestions.add("Include at least 2 experience or project bullets for ATS indexing.")
        }

        val clampedScore = score.coerceIn(0, 100)
        val summary = if (issues.isEmpty()) {
            "ATS-ready ($clampedScore/100): contact header, ${normalizedFormat} format, skills, education, and bullets complete."
        } else {
            "ATS check found ${issues.size} gap(s) ($clampedScore/100)."
        }

        return CriticStageReport(
            agentName = "AtsComplianceCritic",
            score = clampedScore,
            summary = summary,
            issues = issues,
            suggestions = suggestions
        )
    }

    private fun runRoleFitRubricCritic(
        profile: UserProfile,
        sanitizedJob: Job
    ): CriticStageReport {
        val result = matchJobUseCase.score(profile, sanitizedJob)
        val score = result.matchPercent.coerceIn(0, 100)
        val rubric = result.rubric

        val dimensions = listOf(
            "skills" to rubric.skills,
            "roleFit" to rubric.roleFit,
            "locationWorkType" to rubric.locationWorkType,
            "stageExperience" to rubric.stageExperience
        )
        val strengths = dimensions.filter { it.second >= 4 }.map { it.first }
        val weaknesses = dimensions.filter { it.second <= 2 }.map { it.first }

        val issues = mutableListOf<String>()
        val suggestions = mutableListOf<String>()

        if (rubric.skills <= 2) {
            issues.add("Low skill overlap with the target role (${rubric.skills}/5).")
            suggestions.add("Mirror core skills required for ${sanitizedJob.title.ifEmpty { "this role" }} in your CV.")
        }
        if (rubric.roleFit <= 2) {
            issues.add("Weak role-title and field alignment (${rubric.roleFit}/5).")
            suggestions.add("Align your CV headline and summary with ${sanitizedJob.title.ifEmpty { "the target role" }}.")
        }
        if (rubric.locationWorkType <= 2) {
            issues.add("Location or work-type preference mismatches this job (${rubric.locationWorkType}/5).")
            suggestions.add("Clarify remote, relocation, or work-type availability in your CV header.")
        }
        if (rubric.stageExperience <= 2) {
            issues.add("Experience stage mismatches the role level (${rubric.stageExperience}/5).")
            suggestions.add("Highlight ownership, projects, or internships that match the role level.")
        }

        val matchedLabel = if (result.matchedSkills.isEmpty()) {
            "none"
        } else {
            result.matchedSkills.joinToString(", ")
        }
        val strengthsLabel = if (strengths.isEmpty()) "none" else strengths.joinToString(", ")
        val weaknessesLabel = if (weaknesses.isEmpty()) "none" else weaknesses.joinToString(", ")

        val summary = "${result.tier} ($score%): matched skills=[$matchedLabel]; strengths=[$strengthsLabel]; gaps=[$weaknessesLabel]."

        return CriticStageReport(
            agentName = "RoleFitRubricCritic",
            score = score,
            summary = summary,
            issues = issues,
            suggestions = suggestions
        )
    }

    private fun runBulletImpactCritic(bullets: List<String>): CriticStageReport {
        if (bullets.isEmpty()) {
            return CriticStageReport(
                agentName = "BulletImpactCritic",
                score = 35,
                summary = "No bullets provided to evaluate impact.",
                issues = listOf("No experience or project bullets found."),
                suggestions = listOf("Add 2-4 quantified project or experience bullets starting with strong action verbs.")
            )
        }

        val issues = mutableListOf<String>()
        val suggestions = mutableListOf<String>()
        var totalScore = 0

        bullets.forEachIndexed { index, rawBullet ->
            val cleaned = LEADING_MARKER_REGEX.replace(rawBullet.trim(), "").trim()
            val lower = cleaned.lowercase()
            val words = cleaned.split(WHITESPACE_REGEX).filter { it.isNotEmpty() }
            val firstWord = words.firstOrNull()?.lowercase()?.trim { !it.isLetterOrDigit() }.orEmpty()

            var bulletScore = 40

            val weakOpener = WEAK_OPENERS.firstOrNull { lower.startsWith(it) }
            if (weakOpener != null) {
                bulletScore -= 25
                issues.add("Bullet ${index + 1} opens with weak phrasing ('$weakOpener').")
                suggestions.add("Replace weak openers like '$weakOpener' with strong action verbs (Built, Shipped, Reduced).")
            }

            if (firstWord in STRONG_ACTION_VERBS) {
                bulletScore += 25
            } else if (weakOpener == null) {
                issues.add("Bullet ${index + 1} does not start with a strong action verb.")
                suggestions.add("Start bullets with a strong action verb such as Built, Designed, Optimized, or Led.")
            }

            if (METRIC_REGEX.containsMatchIn(cleaned)) {
                bulletScore += 25
            } else {
                issues.add("Bullet ${index + 1} lacks a quantifiable metric.")
                suggestions.add("Add measurable impact (%, count, latency, or revenue) to your experience bullets.")
            }

            if (words.size in 8..28) {
                bulletScore += 10
            } else if (words.size < 8) {
                issues.add("Bullet ${index + 1} is too brief (${words.size} words).")
                suggestions.add("Expand brief bullets to 8-28 words covering action, tool, and outcome.")
            } else {
                issues.add("Bullet ${index + 1} is too long (${words.size} words).")
                suggestions.add("Trim lengthy bullets to 8-28 words for quick recruiter scanning.")
            }

            totalScore += bulletScore.coerceIn(0, 100)
        }

        val averageScore = (totalScore.toDouble() / bullets.size).roundToInt().coerceIn(0, 100)
        val distinctIssues = issues.distinct()
        val distinctSuggestions = suggestions.distinct()
        val summary = if (distinctIssues.isEmpty()) {
            "All ${bullets.size} bullet(s) use strong verbs, metrics, and crisp length ($averageScore/100)."
        } else {
            "Evaluated ${bullets.size} bullet(s) ($averageScore/100) with ${distinctIssues.size} improvement flag(s)."
        }

        return CriticStageReport(
            agentName = "BulletImpactCritic",
            score = averageScore,
            summary = summary,
            issues = distinctIssues,
            suggestions = distinctSuggestions
        )
    }

    companion object {
        private val VALID_COUNTRY_FORMATS = setOf("INDIA", "US", "UK", "EU")
        private val EMAIL_REGEX = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
        private val LEADING_MARKER_REGEX = Regex("^(?:[•\\-*]+|\\d+[.)])\\s*")
        private val WHITESPACE_REGEX = Regex("\\s+")
        private val METRIC_REGEX = Regex("\\d+|%|\\$|₹|€|£|\\bx\\b", RegexOption.IGNORE_CASE)

        private val STRONG_ACTION_VERBS = setOf(
            "built",
            "designed",
            "shipped",
            "implemented",
            "reduced",
            "improved",
            "led",
            "automated",
            "created",
            "launched",
            "optimized",
            "developed"
        )

        private val WEAK_OPENERS = listOf(
            "responsible for",
            "worked on",
            "helped with",
            "assisted in"
        )
    }
}
