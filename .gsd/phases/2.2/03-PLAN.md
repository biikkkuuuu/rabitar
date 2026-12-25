---
phase: 2.2
plan: 03
wave: 1
depends_on: []
files_modified:
  - app/src/main/java/com/rabitar/app/domain/usecase/HybridAiRouter.kt
  - app/src/main/java/com/rabitar/app/domain/usecase/CvCriticUseCase.kt
  - app/src/test/java/com/rabitar/app/HybridAiRouterTest.kt
  - app/src/test/java/com/rabitar/app/CvCriticUseCaseTest.kt
autonomous: true
gap_closure: false
must_haves:
  truths:
    - "HybridAiRouter routes deterministically across LOCAL_RUBRIC, FREE_GEMINI_FLASH, and optional PAID_FALLBACK based on task type, connectivity, keys, and user opt-in."
    - "Untrusted job text passed through HybridAiRouter and CvCriticUseCase is sanitized using MatchJobUseCase.sanitizeJobText."
    - "CvCriticUseCase executes a 3-stage critic pipeline (ATS compliance, role-fit rubric, bullet impact) and returns a weighted 0..100 score, verdict, stage reports, and concise action items."
    - "Unit tests for both HybridAiRouter and CvCriticUseCase pass on JVM without requiring network access or extra Gradle test dependencies."
  artifacts:
    - "app/src/main/java/com/rabitar/app/domain/usecase/HybridAiRouter.kt"
    - "app/src/main/java/com/rabitar/app/domain/usecase/CvCriticUseCase.kt"
    - "app/src/test/java/com/rabitar/app/HybridAiRouterTest.kt"
    - "app/src/test/java/com/rabitar/app/CvCriticUseCaseTest.kt"
  key_links:
    - "CvCriticUseCase reuses MatchJobUseCase for prompt-injection defense and 1-5 rubric role-fit scoring"
    - "HybridAiRouter sanitizes job descriptions before dispatching to any remote model client"
---

# Plan 2.2.03: Hybrid AI Router & Multi-Agent CV Critic Pipeline

## Objective
Implement pure-Kotlin domain scaffolding for Rabitar's hybrid AI routing (`career-ops` cost-aware tiered pattern: local deterministic rubric + free Gemini Flash + optional paid fallback) and multi-agent CV critic loop (`ai-job-search` pattern: ATS check, role-fit rubric, bullet impact critic), protected by prompt-injection sanitization and covered by JVM unit tests.

## Context
Load these files for context:
- `.gsd/SPEC.md`
- `.gsd/ROADMAP.md` (Phase 3 references: `career-ops-hq/career-ops` & `ai-job-search-dev/ai-job-search`)
- `app/src/main/java/com/rabitar/app/domain/usecase/MatchJobUseCase.kt`
- `app/src/main/java/com/rabitar/app/data/model/Models.kt`
- `app/src/test/java/com/rabitar/app/MatchJobUseCaseTest.kt`

## Tasks

<task type="auto">
  <name>Create pure-Kotlin HybridAiRouter domain scaffolding</name>
  <files>
    app/src/main/java/com/rabitar/app/domain/usecase/HybridAiRouter.kt
  </files>
  <action>
    Create `app/src/main/java/com/rabitar/app/domain/usecase/HybridAiRouter.kt` (`package com.rabitar.app.domain.usecase`) with zero Android SDK imports so it is 100% JVM-testable.

    Steps:
    1. Define enums and data classes:
       - `enum class AiProviderTier { LOCAL_RUBRIC, FREE_GEMINI_FLASH, PAID_FALLBACK }`
       - `enum class AiTaskType { JOB_MATCH_SCORE, CHAT_SIMPLE, CHAT_COMPLEX, CV_CRITIQUE, OUTREACH_DRAFT }`
       - `data class AiRoutingConfig(val isOnline: Boolean, val freeGeminiApiKey: String, val paidFallbackApiKey: String = "", val preferLocal: Boolean = false, val allowPaidFallback: Boolean = false)`
       - `data class AiRouteDecision(val primaryTier: AiProviderTier, val fallbackOrder: List<AiProviderTier>, val reason: String)`
       - `data class AiRequest(val taskType: AiTaskType, val prompt: String, val untrustedJobContext: String = "")`
       - `data class AiRouterResult(val text: String, val providerUsed: AiProviderTier, val usedFallback: Boolean, val attempts: List<AiProviderTier>, val sanitizedContext: String)`
    2. Define `fun interface RemoteModelClient { suspend fun generate(prompt: String, sanitizedContext: String): Result<String> }` and a default `NoOpPaidModelClient` returning `Result.failure(IllegalStateException("PAID_PROVIDER_NOT_CONFIGURED"))`.
    3. Implement `decideRoute(taskType: AiTaskType, config: AiRoutingConfig): AiRouteDecision`:
       - `JOB_MATCH_SCORE`: always `LOCAL_RUBRIC` primary (zero latency/cost, deterministic `MatchJobUseCase` rubric).
       - `!config.isOnline` or `config.preferLocal`: `LOCAL_RUBRIC` only (reason: `"offline"` or `"prefer_local"`).
       - Online with `freeGeminiApiKey.isNotBlank()`: `FREE_GEMINI_FLASH` primary; if `allowPaidFallback && paidFallbackApiKey.isNotBlank() && taskType in setOf(CHAT_COMPLEX, CV_CRITIQUE, OUTREACH_DRAFT)` add `PAID_FALLBACK`; always end fallback chain with `LOCAL_RUBRIC`.
       - Online with no free key but `allowPaidFallback && paidFallbackApiKey.isNotBlank()`: `PAID_FALLBACK` -> `LOCAL_RUBRIC`.
       - Otherwise: `LOCAL_RUBRIC` only (reason: `"api_key_missing"`).
    4. Implement `suspend fun execute(request: AiRequest, config: AiRoutingConfig, localFallback: () -> String): AiRouterResult`:
       - Sanitize `request.untrustedJobContext` via `MatchJobUseCase.sanitizeJobText(request.untrustedJobContext)` and `request.prompt.trim()`.
       - Walk `listOf(decision.primaryTier) + decision.fallbackOrder` in order without duplicates, recording `attempts`.
       - On `FREE_GEMINI_FLASH` / `PAID_FALLBACK`, call client; if `isSuccess` and non-blank text, return `AiRouterResult` with `usedFallback = attempts.size > 1`.
       - On `LOCAL_RUBRIC` or if remote tiers fail, return `localFallback()` with `providerUsed = LOCAL_RUBRIC`.

    AVOID: Calling `HttpURLConnection` directly inside `HybridAiRouter` (keep network transport injected via `RemoteModelClient`).
    AVOID: Sending paid requests unless both `allowPaidFallback == true` and `paidFallbackApiKey.isNotBlank()`.
  </action>
  <verify>
    `.\gradlew.bat compileDebugKotlin` exits 0 with zero errors in `HybridAiRouter.kt`.
  </verify>
  <done>
    `HybridAiRouter.kt` compiles as pure Kotlin, sanitizes untrusted context via `MatchJobUseCase.sanitizeJobText`, and supports tiered routing with deterministic fallback.
  </done>
</task>

<task type="auto">
  <name>Create multi-agent CvCriticUseCase pipeline</name>
  <files>
    app/src/main/java/com/rabitar/app/domain/usecase/CvCriticUseCase.kt
  </files>
  <action>
    Create `app/src/main/java/com/rabitar/app/domain/usecase/CvCriticUseCase.kt` (`package com.rabitar.app.domain.usecase`) implementing a 3-agent deterministic CV critic pipeline inspired by `ai-job-search`.

    Steps:
    1. Define models:
       - `data class CvCritiqueInput(val profile: UserProfile, val job: Job, val bullets: List<String> = profile.experience, val countryFormat: String = job.countryFormat)`
       - `data class CriticStageReport(val agentName: String, val score: Int, val summary: String, val issues: List<String>, val suggestions: List<String>)`
       - `data class CvCritiqueReport(val overallScore: Int, val verdict: String, val atsReport: CriticStageReport, val roleFitReport: CriticStageReport, val bulletImpactReport: CriticStageReport, val actionItems: List<String>, val sanitizedJobContext: String)`
    2. Implement `class CvCriticUseCase(private val matchJobUseCase: MatchJobUseCase = MatchJobUseCase())` with `operator fun invoke(input: CvCritiqueInput): CvCritiqueReport`:
       - Sanitize job title/company/reason/perk via `MatchJobUseCase.sanitizeJobText`.
       - Stage 1 — `AtsComplianceCritic`: score `0..100` checking name/email/phone completeness, valid country format (`India`, `US`, `UK`, `EU`), skills count (`>=3`), education presence, and experience/bullet presence. Flag exact missing elements as concise `issues` and `suggestions`.
       - Stage 2 — `RoleFitRubricCritic`: call `matchJobUseCase.score(input.profile, sanitizedJob)` (using sanitized job fields), map `matchPercent` (`0..100`), summarize matched skills and `rubric` strengths/weaknesses (`skills`, `roleFit`, `locationWorkType`, `stageExperience`), suggest targeted improvements for any dimension `<= 2`.
       - Stage 3 — `BulletImpactCritic`: evaluate `input.bullets.map { it.trim() }.filter { it.isNotEmpty() }`. If empty, score `35` with suggestion to add 2-4 quantified project/experience bullets. Otherwise score each bullet for:
         - strong action verb prefix (`built`, `designed`, `shipped`, `implemented`, `reduced`, `improved`, `led`, `automated`, `created`, `launched`, `optimized`, `developed`)
         - quantifiable metric (`Regex("\\d+|%|\\$|₹|€|£|\\bx\\b", IGNORE_CASE)`)
         - ideal brevity (`8..28` words)
         - penalty for weak openers (`"responsible for"`, `"worked on"`, `"helped with"`, `"assisted in"`)
       - Aggregate: `overallScore = (ats.score * 0.30 + roleFit.score * 0.40 + bullets.score * 0.30).roundToInt().coerceIn(0, 100)`.
       - Verdict: `>= 80` -> `"Strong"`, `>= 60` -> `"Ready to refine"`, else `"Needs work"`.
       - `actionItems`: deduplicated top 5 suggestions ordered from lowest-scoring critic stage first.

    AVOID: Android framework imports (`android.*`) so `CvCriticUseCase` runs cleanly on JVM unit tests.
    AVOID: Allowing prompt-injection strings in `job.matchReason` to leak into `sanitizedJobContext` or inflate scores.
  </action>
  <verify>
    `.\gradlew.bat compileDebugKotlin` exits 0 with zero errors in `CvCriticUseCase.kt`.
  </verify>
  <done>
    `CvCriticUseCase.kt` executes all 3 critic stages deterministically, reuses `MatchJobUseCase`, and clamps scores strictly within `0..100`.
  </done>
</task>

<task type="auto">
  <name>Add JVM unit tests for HybridAiRouter and CvCriticUseCase</name>
  <files>
    app/src/test/java/com/rabitar/app/HybridAiRouterTest.kt
    app/src/test/java/com/rabitar/app/CvCriticUseCaseTest.kt
  </files>
  <action>
    Write JUnit 4 unit tests using `kotlinx.coroutines.runBlocking` (no extra Gradle dependencies required).

    `HybridAiRouterTest.kt`:
    1. `JOB_MATCH_SCORE` always routes to `LOCAL_RUBRIC` even when online with both free and paid keys.
    2. Offline mode routes directly to `LOCAL_RUBRIC` without invoking remote clients.
    3. Online with free Gemini key calls `FREE_GEMINI_FLASH` first and does not touch paid client on success.
    4. When free Gemini fails and `allowPaidFallback = false`, falls back to `LOCAL_RUBRIC` (paid client never invoked).
    5. When free Gemini fails on `CV_CRITIQUE` and `allowPaidFallback = true` with paid key, falls back to `PAID_FALLBACK` with `usedFallback == true` and `attempts == [FREE_GEMINI_FLASH, PAID_FALLBACK]`.
    6. Prompt-injection text in `untrustedJobContext` is stripped before reaching `RemoteModelClient`.

    `CvCriticUseCaseTest.kt`:
    1. Complete Android profile + strong quantified bullets + matching job yields `overallScore >= 80` and verdict `"Strong"`.
    2. Incomplete profile (blank email/phone, no bullets, unrelated skills) scores significantly lower and produces actionable `actionItems` (<= 5 items).
    3. Weak bullet phrasing (`"Responsible for working on stuff"`) is flagged by `BulletImpactCritic`.
    4. Prompt injection inside `job.matchReason` is stripped from `sanitizedJobContext` and does not inflate `roleFitReport.score`.
    5. All stage and aggregate scores stay clamped in `0..100`.
  </action>
  <verify>
    `.\gradlew.bat testDebugUnitTest --tests "com.rabitar.app.HybridAiRouterTest" --tests "com.rabitar.app.CvCriticUseCaseTest"` passes all tests.
  </verify>
  <done>
    All unit tests in `HybridAiRouterTest` and `CvCriticUseCaseTest` pass on JVM.
  </done>
</task>

## Must-Haves
After all tasks complete, verify:
- [ ] `HybridAiRouter.kt` sanitizes job context and enforces local/free/opt-in-paid fallback order
- [ ] `CvCriticUseCase.kt` runs ATS, role-fit rubric, and bullet impact stages reusing `MatchJobUseCase`
- [ ] `HybridAiRouterTest` and `CvCriticUseCaseTest` pass via `.\gradlew.bat testDebugUnitTest`

## Success Criteria
- [ ] All tasks verified passing
- [ ] Must-haves confirmed
- [ ] No regressions in `MatchJobUseCaseTest`
