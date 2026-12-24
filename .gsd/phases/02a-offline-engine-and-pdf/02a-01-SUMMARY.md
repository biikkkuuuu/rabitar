---
phase: "2A"
plan: 1
completed_at: 2026-12-24T15:40:00Z
status: complete
commits:
  - 81a6f09
  - 08f60be
  - b9db197
---

# Summary: Plan 2A.01 — Offline Resume Engine, Rubric Scoring, Country CV PDF & Local Persistence

## Results
- 3/3 tasks completed with 3 atomic commits
- 11/11 JVM unit tests passed (`MatchJobUseCaseTest`: 5/5, `ResumeParserTest`: 6/6)
- `.\gradlew.bat testDebugUnitTest assembleDebug` exited 0 (`BUILD SUCCESSFUL in 1m 31s`)
- Zero new Gradle dependencies added (`app/build.gradle.kts` unchanged)

## Tasks Completed
| Task | Description | Commit | Status |
|------|-------------|--------|--------|
| 1 | Create `ResumeParser`, upgrade `MatchJobUseCase` with 1–5 rubric & prompt-injection defense, and add JVM unit tests | `81a6f09` | ✅ |
| 2 | Implement `CvGenerator` PDF engine with `FileProvider` and wire into `AutoApplySheet` and `ProfileScreen` | `08f60be` | ✅ |
| 3 | Persist `SessionManager` & `JobRepository` state as JSON and wire `ResumeParser` into `OnboardingFlowScreen` | `b9db197` | ✅ |

## Deviations Applied
None — executed as planned.

Notes on small defensive refinements inside task scope:
- Staged only each task's files per commit (instead of `git add -A`) so pre-existing uncommitted `.gsd/ROADMAP.md` and `.gsd/phases/02a-offline-engine-and-pdf/` planning files were kept out of feature commits.
- Preserved the existing `MatchJobUseCaseTest` assertion (`score in 60..98`) alongside the 4 new test methods (5 total).
- In `ResumeParser`, matched longer catalog terms first with covered-span tracking and closed native `Inflater` buffers in `finally` to prevent zlib resource leaks; exposed `internal fun containsSkillTerm` so `MatchJobUseCase` reuses the exact same boundary-aware matcher.
- In `OnboardingFlowScreen`, set `isParsed = true` before `isParsing = false` with no intervening suspend point so `LaunchedEffect(isParsing, selectedResumeUri)` finishes cleanly without racing cancellation.

## Files Changed
- `app/src/main/java/com/rabitar/app/domain/usecase/ResumeParser.kt` (created) — Pure-Kotlin DOCX ZIP / PDF token + bounded `FlateDecode` / plain-text skill extraction (2 MB read cap, 256 KB per-stream cap, boundary-aware matching, 15-skill cap) plus `ContentResolver` `Uri` entry point with safe fallback.
- `app/src/main/java/com/rabitar/app/domain/usecase/MatchJobUseCase.kt` (modified) — Added `RubricBreakdown`, `JobMatchResult`, `sanitizeJobText` (zero-width/bidi stripping, HTML/comment/script stripping, chat-template and prompt-injection pattern neutralization), 5-dimension 1–5 weighted rubric `score()`, and backward-compatible `operator fun invoke(profile, job): Int`.
- `app/src/test/java/com/rabitar/app/ResumeParserTest.kt` (created) — 6 JVM unit tests covering plain-text dedupe, boundary precision (`java` vs `javascript`, `go` vs `good`), punctuation tokens (`C++`, `Node.js`, `Jetpack Compose`, `UI/UX`, `CI/CD`), in-memory DOCX ZIP, PDF raw ASCII bytes, and empty/garbled binary fallback.
- `app/src/test/java/com/rabitar/app/MatchJobUseCaseTest.kt` (modified) — 5 JVM unit tests covering existing range check, `sanitizeJobText` stripping, prompt-injection resistance, 1–5 rubric bounds across extreme profiles, and Android/Kotlin vs unrelated profile ranking + `invoke` parity.
- `app/src/main/java/com/rabitar/app/domain/usecase/CvGenerator.kt` (created) — Built-in `PdfDocument` generator for `India` (A4 + declaration), `US` (Letter centered ATS), `UK` (A4 + eyebrow + references line), and `EU` (A4 + dark-slate header band + labelled personal info) into `context.filesDir/cvs/` with safe slug filenames and `FileProvider` `VIEW` -> `SEND` chooser fallback.
- `app/src/main/res/xml/file_paths.xml` (created) — Exposes `files/cvs/` via `FileProvider`.
- `app/src/main/AndroidManifest.xml` (modified) — Registered `androidx.core.content.FileProvider` (`${applicationId}.fileprovider`).
- `app/src/main/java/com/rabitar/app/ui/screens/AutoApplySheet.kt` (modified) — Replaced static PDF chip with `>=48dp` tappable open chip + Share icon button running `CvGenerator.generateForJob` on `Dispatchers.IO`, with spinner and inline error text.
- `app/src/main/java/com/rabitar/app/ui/screens/ProfileScreen.kt` (modified) — Removed `.take(4)` limit on Version History, made every `ResumeVersion` row `>=48dp` clickable to generate/open `CvGenerator.generateForVersion` on `Dispatchers.IO`, with spinner and inline error feedback.
- `app/src/main/java/com/rabitar/app/data/local/SessionManager.kt` (modified) — Added `org.json` persistence for `resumeUploaded`, `userProfile` (14 fields), `applications` (9 fields), `referrals` (`messagesByPersona` with unknown-persona safety), `resumeVersions` (6 fields), `skippedJobIds`, and `matchedJobIds`, distinguishing missing keys (`!prefs.contains(key)`) from empty JSON arrays and wrapping decodes in `runCatching`.
- `app/src/main/java/com/rabitar/app/data/repository/Repositories.kt` (modified) — Added auto-persisting backing setters for `userProfile` and `resumeUploaded`, safe hydration (`session = null` while hydrating), persistence calls in all mutators, and collision-safe generated IDs.
- `app/src/main/java/com/rabitar/app/ui/screens/OnboardingFlowScreen.kt` (modified) — Replaced simulated delay with real `ResumeParser.parse` on `Dispatchers.IO`, tracked `selectedResumeUri` and `usedFallbackSkills`, persisted extracted skills and `resumeUploaded`, and updated confirmation caption for fallback cases.

## Verification
- Task 1 (`.\gradlew.bat testDebugUnitTest --tests "com.rabitar.app.ResumeParserTest" --tests "com.rabitar.app.MatchJobUseCaseTest"`): ✅ Passed (`BUILD SUCCESSFUL in 44s`, 24 actionable tasks: 5 executed, 19 up-to-date)
- Task 2 (`.\gradlew.bat assembleDebug`): ✅ Passed (`BUILD SUCCESSFUL in 52s`, 37 actionable tasks: 13 executed, 24 up-to-date)
- Task 3 & Full Suite (`.\gradlew.bat testDebugUnitTest assembleDebug`): ✅ Passed (`BUILD SUCCESSFUL in 1m 31s`, 43 actionable tasks: 8 executed, 35 up-to-date)
  - `com.rabitar.app.MatchJobUseCaseTest`: `tests="5" skipped="0" failures="0" errors="0" time="0.158"`
  - `com.rabitar.app.ResumeParserTest`: `tests="6" skipped="0" failures="0" errors="0" time="0.046"`
- Dependency audit (`git diff 81a6f09~1..HEAD -- app/build.gradle.kts`): ✅ Empty diff (zero new dependencies)
- Git commits verified via `git log -3 --oneline`:
  - `b9db197 feat(phase-2A): persist SessionManager/JobRepository JSON state and wire ResumeParser`
  - `08f60be feat(phase-2A): add CvGenerator PDF engine, FileProvider, and UI wiring`
  - `81a6f09 feat(phase-2A): add ResumeParser, rubric MatchJobUseCase, and JVM unit tests`

## Deferred / Notes
- On-device manual check recommended for `FileProvider` PDF viewing/sharing (`India`/`US`/`UK`/`EU`), real PDF/DOCX picker parsing in `OnboardingFlowScreen`, and process-death/restart persistence verification.
- `.gsd/STATE.md` and `.gsd/ROADMAP.md` were not modified during plan execution to stay strictly inside plan scope; update them at the orchestrator level if desired.
