---
phase: "2A"
verified: 2026-12-24T15:46:00Z
status: passed
score: 8/8 must-haves verified
is_re_verification: false
gaps: []
---

# Phase 2A Verification — Offline Resume Engine, Rubric Scoring, Country CV PDF & Local Persistence

## Must-Haves

### Truths
| Truth | Status | Evidence |
|-------|--------|----------|
| `ResumeParser.kt` extracts real skills from `ContentResolver` `Uri` bytes/text (DOCX ZIP, PDF token/bounded FlateDecode, plain text) with safe fallback on unreadable/empty/image-only files. | ✓ VERIFIED | `ResumeParser.kt:20-427` — `parse(context, uri, ...)` opens `contentResolver.openInputStream(uri)` (handles `null` stream), reads bounded `MAX_READ_BYTES = 2 MB` via `readBounded`, closes with `.use`, and catches `SecurityException`, `IOException`, `IllegalArgumentException` without swallowing `CancellationException`. `extractSkillsFromBytes` detects DOCX (`PK\u0003\u0004` / `.docx` -> `ZipInputStream` reading `word/document.xml`, `word/header*.xml`, `word/footer*.xml` with `2 MB` cap + XML strip/entity unescape), PDF (`%PDF` / `.pdf` -> printable ASCII runs + bounded `InflaterInputStream` with `256 KB`/stream cap, `2 MB` total cap, `inflater.end()` in `finally`, `runCatching`), and UTF-8 plain text. `extractSkillsFromText` uses delimiter-aware `findSkillStart` (`isTokenChar` includes letter/digit/`+`/`#`/`_`), longer-term-first span coverage, 15-skill cap, and `DEFAULT_FALLBACK_SKILLS` with `usedFallback = true` when empty or unreadable. |
| `MatchJobUseCase.kt` provides `sanitizeJobText` prompt-injection defense + 1–5 rubric scoring (`RubricBreakdown`, `JobMatchResult`) while preserving `operator fun invoke(profile, job): Int`. | ✓ VERIFIED | `MatchJobUseCase.kt:7-272` — `sanitizeJobText` strips zero-width/bidi Unicode (`\u200B-\u200F`, `\u202A-\u202E`, `\u2060-\u206F`, `\uFEFF`), HTML comments, `<script>`/`<style>`, chat-template tokens (`<\|system\|>`, `<\|im_start\|>`, `<\|im_end\|>`, `<\|assistant\|>`, `<\|user\|>`, `[INST]`, `[/INST]`), HTML tags, ASCII control chars (except `\n`, `\t`), and 11 prompt-injection regexes before collapsing whitespace and capping length. `score(profile, job)` sanitizes `title`, `matchReason`, `company`, `location`, `globalPerk`, `source`, `level`, `type`, `regionTag`; reuses `ResumeParser.containsSkillTerm`; clamps all 5 `RubricBreakdown` dimensions to `1..5`; computes weighted `overallScore` (`0.35/0.25/0.15/0.15/0.10`, `1.0..5.0`), `matchPercent` (`20..99`), and `tier`; preserves `operator fun invoke(profile, job): Int = score(profile, job).matchPercent`. Pure Kotlin (zero Android imports). |
| `ResumeParserTest.kt` and `MatchJobUseCaseTest.kt` pass under `.\gradlew.bat testDebugUnitTest` without Robolectric or new dependencies. | ✓ VERIFIED | Executed `.\gradlew.bat testDebugUnitTest --tests "com.rabitar.app.ResumeParserTest" --tests "com.rabitar.app.MatchJobUseCaseTest"` -> exit `0`, `BUILD SUCCESSFUL in 44s`. Fresh JUnit XML results: `TEST-com.rabitar.app.MatchJobUseCaseTest.xml` (`tests="5" skipped="0" failures="0" errors="0" time="0.202"`, `2026-12-24T15:44:33`), `TEST-com.rabitar.app.ResumeParserTest.xml` (`tests="6" skipped="0" failures="0" errors="0" time="0.055"`, `2026-12-24T15:44:34`). Pure JUnit 4 only. |
| `CvGenerator.kt` renders real `India`, `US`, `UK`, and `EU` PDFs via `android.graphics.pdf.PdfDocument` into `context.filesDir/cvs/` and opens/shares via `FileProvider` (`res/xml/file_paths.xml` + `AndroidManifest.xml`). | ✓ VERIFIED | `CvGenerator.kt:19-625` — `normalizeFormat` maps to `India`, `US`, `UK`, `EU`; slug sanitizer strips path separators and non-`[a-z0-9_]` chars; writes into `File(context.filesDir, "cvs")`; uses `PdfDocument` (`595x842` A4 for India/UK/EU, `612x792` Letter for US) with word wrap, pagination, distinct layouts (`DECLARATION` for India, centered ATS for US, `CURRICULUM VITAE` + references line for UK, `#2E3338` header band + `PERSONAL INFORMATION` table for EU), graceful blank-field fallbacks, and `document.close()` in `finally`. `file_paths.xml:1-4` exposes `<files-path name="cvs" path="cvs/" />`. `AndroidManifest.xml:36-44` registers `androidx.core.content.FileProvider` (`${applicationId}.fileprovider`, `exported="false"`, `grantUriPermissions="true"`). `openOrShareCv` resolves URI with `"${context.packageName}.fileprovider"`, sets `ClipData.newRawUri` and read-URI flags, and falls back from `ACTION_VIEW` to `ACTION_SEND` chooser on `ActivityNotFoundException`. Zero `file://` URIs found. |
| `AutoApplySheet.kt` PDF chip (open + share) and `ProfileScreen.kt` Version History rows generate and open/share real PDFs on `Dispatchers.IO` with `>=48dp` touch targets. | ✓ VERIFIED | `AutoApplySheet.kt:50-74,231-293` — chip shows `CvGenerator.fileNameForJob(job)`, `defaultMinSize(minHeight = 48.dp)`, spinner while generating, duplicate-tap guard (`enabled = !isGeneratingPdf`), adjacent `Share` button (`defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)`, `contentDescription = "Share CV PDF"`), runs `CvGenerator.generateForJob` in `withContext(Dispatchers.IO)`, rethrows `CancellationException`, and shows inline `pdfError` (`colors.error`). `ProfileScreen.kt:377-385,492-578` — removed `.take(4)` limit so all `JobRepository.resumeVersions` render; each row has `defaultMinSize(minHeight = 48.dp)`, spinner while `generatingVersionId == version.id`, runs `CvGenerator.generateForVersion` in `withContext(Dispatchers.IO)`, rethrows `CancellationException`, shows inline `cvFeedback`, and uses `MaterialTheme.colorScheme` colors throughout. |
| `SessionManager.kt` + `JobRepository` persist `UserProfile`, `applications`, `referrals`, `resumeVersions`, `skippedJobIds`, `matchedJobIds`, and `resumeUploaded` as JSON in `SharedPreferences` across restarts (distinguishing missing keys from empty arrays). | ✓ VERIFIED | `SessionManager.kt:12-255` — persists `resume_uploaded` plus JSON for all 14 `UserProfile` fields, all 9 `ApplicationItem` fields, all 6 `ReferralDraft` fields (ignoring unknown `OutreachPersona` keys safely), all 6 `ResumeVersion` fields, `skippedJobIds`, and `matchedJobIds`. `readJson` returns `null` only when `!prefs.contains(key)` so saved `"[]"` restores as empty list instead of defaults; decodes wrapped in `runCatching { decode(raw) }.getOrNull()`; writes use `.apply()` and remove key on `null`. `Repositories.kt:21-399` — auto-persisting custom setters for `userProfile` and `resumeUploaded`; `initSession` nulls `session` while hydrating all slices then assigns `session = sessionManager`; persists in `skipJob`, `resetDeck`, `startAutoApply`, `updateFillingProgress`, `approveAndSubmit`, `applyToJob`, `markReferralSent`, `updateDarkMode`, `saveGeminiApiKey`, and `setPreferredCvFormat`; uses collision-safe timestamp IDs. `RabitarApp.kt:11-12` calls `JobRepository.initSession(SessionManager(this))`. |
| `OnboardingFlowScreen.kt` calls `ResumeParser.parse(...)` on `Dispatchers.IO` instead of simulated-only parsing. | ✓ VERIFIED | `OnboardingFlowScreen.kt:98-154,393-397` — tracks `selectedResumeUri` and `usedFallbackSkills`; `resumePickerLauncher` stores URI and resolved filename (cancel message preserved when `uri == null`); `LaunchedEffect(isParsing, selectedResumeUri)` runs `ResumeParser.parse(context, uri, fileName)` in `withContext(Dispatchers.IO)`, updates `usedFallbackSkills`, writes `workType`/`field`/`preferredLocation`/`stage`/`skills` to `JobRepository.userProfile` (auto-persists), sets `JobRepository.resumeUploaded = true` (auto-persists), sets `isParsed = true` then `isParsing = false`, and switches confirmation caption between `"Read it. Here's what stood out:"` and `"Couldn't read text — starter skills added:"`. Upload `DashedCard` has `defaultMinSize(minHeight = 48.dp)`. |
| `.\gradlew.bat testDebugUnitTest assembleDebug` passes with zero new dependencies added to `app/build.gradle.kts`. | ✓ VERIFIED | `git diff 81a6f09~1..HEAD -- app/build.gradle.kts` and `git diff 81a6f09~1..HEAD -- "*.gradle*" "*versions.toml"` both returned empty output (exit `0`). `.\gradlew.bat testDebugUnitTest --tests "com.rabitar.app.ResumeParserTest" --tests "com.rabitar.app.MatchJobUseCaseTest"` exited `0` (`BUILD SUCCESSFUL in 44s`, 11/11 tests passed). `.\gradlew.bat assembleDebug` exited `0` (`BUILD SUCCESSFUL in 29s`, `37 actionable tasks: 37 up-to-date`). `app/build/outputs/apk/debug/app-debug.apk` exists (`23,800,400` bytes). |

### Artifacts
| Path | Exists | Substantive | Wired |
|------|--------|-------------|-------|
| `app/src/main/java/com/rabitar/app/domain/usecase/ResumeParser.kt` | ✓ | ✓ (427 lines, DOCX/PDF/UTF-8 + bounded IO + fallback) | ✓ (`OnboardingFlowScreen.kt:131`, `MatchJobUseCase.kt:48`) |
| `app/src/main/java/com/rabitar/app/domain/usecase/MatchJobUseCase.kt` | ✓ | ✓ (272 lines, `sanitizeJobText` + 1–5 rubric + `invoke`) | ✓ (`MatchJobUseCaseTest.kt`; UI/live scoring deferred to Phase 3 per plan) |
| `app/src/test/java/com/rabitar/app/ResumeParserTest.kt` | ✓ | ✓ (107 lines, 6 JVM tests) | ✓ (passes in `testDebugUnitTest`) |
| `app/src/test/java/com/rabitar/app/MatchJobUseCaseTest.kt` | ✓ | ✓ (160 lines, 5 JVM tests) | ✓ (passes in `testDebugUnitTest`) |
| `app/src/main/java/com/rabitar/app/domain/usecase/CvGenerator.kt` | ✓ | ✓ (625 lines, 4 PDF layouts + `FileProvider` open/share) | ✓ (`AutoApplySheet.kt:50,61,63`, `ProfileScreen.kt:506,508`) |
| `app/src/main/res/xml/file_paths.xml` | ✓ | ✓ (`<files-path name="cvs" path="cvs/" />`) | ✓ (`AndroidManifest.xml:43`) |
| `app/src/main/AndroidManifest.xml` | ✓ | ✓ (`FileProvider` configured with `${applicationId}.fileprovider`) | ✓ (matches `CvGenerator.kt:155`) |
| `app/src/main/java/com/rabitar/app/data/local/SessionManager.kt` | ✓ | ✓ (255 lines, JSON persistence + corrupt/empty handling) | ✓ (`RabitarApp.kt:11`, `Repositories.kt:21,179-208`) |
| `app/src/main/java/com/rabitar/app/data/repository/Repositories.kt` | ✓ | ✓ (400 lines, auto-persist setters + hydration + mutators) | ✓ (used across app screens & `RabitarApp`) |
| `app/src/main/java/com/rabitar/app/ui/screens/AutoApplySheet.kt` | ✓ | ✓ (297 lines, tappable open chip + share button + IO render) | ✓ (`MainActivity.kt`) |
| `app/src/main/java/com/rabitar/app/ui/screens/ProfileScreen.kt` | ✓ | ✓ (1135 lines, full clickable Version History rows + IO render) | ✓ (`MainActivity.kt`) |
| `app/src/main/java/com/rabitar/app/ui/screens/OnboardingFlowScreen.kt` | ✓ | ✓ (465 lines, real `ResumeParser.parse` + fallback caption) | ✓ (`MainActivity.kt`) |

### Key Links
| From | To | Via | Status |
|------|-----|-----|--------|
| `OnboardingFlowScreen.kt` | `ResumeParser.parse` | `withContext(Dispatchers.IO)` inside `LaunchedEffect(isParsing, selectedResumeUri)` | ✓ WIRED (`OnboardingFlowScreen.kt:124-138`) |
| `MatchJobUseCase.score` | `ResumeParser.containsSkillTerm` | boundary-aware skill match on sanitized surface | ✓ WIRED (`MatchJobUseCase.kt:48`) |
| `AutoApplySheet.kt` | `CvGenerator` & `FileProvider` | `generateForJob` (`Dispatchers.IO`) + `openOrShareCv(share = false/true)` | ✓ WIRED (`AutoApplySheet.kt:50,60-65`) |
| `ProfileScreen.kt` | `CvGenerator` & `FileProvider` | `generateForVersion` (`Dispatchers.IO`) + `openOrShareCv(share = false)` | ✓ WIRED (`ProfileScreen.kt:505-510`) |
| `CvGenerator.openOrShareCv` | `AndroidManifest.xml` / `file_paths.xml` | `"${context.packageName}.fileprovider"` <-> `${applicationId}.fileprovider` <-> `path="cvs/"` | ✓ WIRED (`CvGenerator.kt:153-157`, `AndroidManifest.xml:36-44`, `file_paths.xml:3`) |
| `RabitarApp.onCreate` | `JobRepository` <-> `SessionManager` | `initSession(SessionManager(this))` + custom setters & mutator `persist*()` helpers | ✓ WIRED (`RabitarApp.kt:11-12`, `Repositories.kt:23-37,179-226,271-398`) |

## Commands & Checks Executed
1. `Get-ChildItem ".gsd/phases/02a-offline-engine-and-pdf/"` — confirmed initial verification (no prior `VERIFICATION.md`).
2. `git log -5 --stat`, `git status --short`, `git diff 06cb187..HEAD --stat` — confirmed 3 atomic commits (`81a6f09`, `08f60be`, `b9db197`) touched exactly the 12 planned files (2,078 insertions, 49 deletions); only `.gsd/ROADMAP.md` and `.gsd/phases/02a-offline-engine-and-pdf/` remain uncommitted.
3. `git diff 81a6f09~1..HEAD -- app/build.gradle.kts` and `git diff 81a6f09~1..HEAD -- "*.gradle*" "*versions.toml"` — empty diffs (zero new Gradle dependencies).
4. `Select-String` anti-pattern scan across all 8 modified/created production files for `TODO|FIXME|XXX|HACK|stub|coming soon|file://` — zero matches (exit `0`).
5. Recursive `Get-ChildItem ... | Select-String` wiring audit for `MatchJobUseCase|ResumeParser|CvGenerator|SessionManager|fileprovider` — confirmed all expected wiring links.
6. `Get-ChildItem -Path "app/src/test" -Recurse -File` — confirmed test suite contains `MatchJobUseCaseTest.kt` and `ResumeParserTest.kt`.
7. `.\gradlew.bat testDebugUnitTest --tests "com.rabitar.app.ResumeParserTest" --tests "com.rabitar.app.MatchJobUseCaseTest"` — exit `0`, `BUILD SUCCESSFUL in 44s` (`24 actionable tasks: 1 executed, 23 up-to-date`).
8. Read fresh XML reports:
   - `TEST-com.rabitar.app.MatchJobUseCaseTest.xml`: `tests="5" skipped="0" failures="0" errors="0" timestamp="2026-12-24T15:44:33" time="0.202"`
   - `TEST-com.rabitar.app.ResumeParserTest.xml`: `tests="6" skipped="0" failures="0" errors="0" timestamp="2026-12-24T15:44:34" time="0.055"`
9. `.\gradlew.bat assembleDebug` — exit `0`, `BUILD SUCCESSFUL in 29s` (`37 actionable tasks: 37 up-to-date`).
10. `Get-Item "app/build/outputs/apk/debug/app-debug.apk"` — confirmed `23,800,400` bytes (`24-12-2026 21:09:42`).

## Anti-Patterns Found
No blockers found.

- ⚠️ **Warning — `CvGenerator.kt:331-354` (`renderEuLayout`):** Header slate band height is fixed at `92f`; very long `displayName` + `subtitle` strings wrapping to 3+ lines could draw light-colored text below the dark band onto white paper. Also `value.take(70)` in `PERSONAL INFORMATION` rows truncates instead of wrapping.
- ℹ️ **Info — `ResumeParser.kt:308-323` (`extractPdfText`):** If a malformed or prose-heavy PDF contains the literal word `"stream"` immediately before a newline ahead of a real `stream...endstream` block, `indexOfBytes(bytes, ENDSTREAM_MARKER, dataStart)` could skip past the real stream; `runCatching` prevents crashes.
- ℹ️ **Info — `ResumeParser.kt:356-360` (`unescapeXmlEntities`):** Numeric/hex entity conversion uses `.toChar()`, which truncates supplementary Unicode code points `> 0xFFFF` (harmless for ASCII skill catalog terms).
- ℹ️ **Info — `ResumeParser.kt:329-342` (`extractPdfText`):** Uses `extractPrintableAsciiRuns` (non-ASCII bytes become spaces); all `SKILL_CATALOG` entries are ASCII, so extraction is unaffected.
- ℹ️ **Info — `ResumeParserTest.kt`:** Tests raw ASCII `%PDF-1.4` bytes without a zlib-compressed `FlateDecode` `stream...endstream` test case (not required by plan step 3; good follow-up).
- ℹ️ **Info — `MatchJobUseCase.kt`:** Upgraded and unit-tested with backward-compatible `invoke`, not yet called by `HomeScreen` / `JobRepository` (live scoring integration belongs to Phase 3).
- ℹ️ **Info — `Repositories.kt:284-290`:** `toggleSave` does not persist `Job.isSaved` (not requested in Phase 2A must-haves).
- ℹ️ **Info — `SessionManager.kt`:** Persistence code is not directly unit-tested on JVM because `SharedPreferences` and `org.json` are Android SDK classes.

## Human Verification Needed
### 1. Real Resume File Picking & Parsing (`OnboardingFlowScreen`)
**Test:** Install `app-debug.apk` on a device/emulator and pick (a) a real text-based PDF, (b) a real DOCX file, and (c) an image-only/scanned PDF.
**Expected:** Text PDF and DOCX extract actual skills with `"Read it. Here's what stood out:"`; image-only PDF falls back safely with `"Couldn't read text — starter skills added:"`.
**Why human:** Needs Android `ACTION_OPEN_DOCUMENT` URI permissions and real-world PDF/DOCX fixtures.

### 2. Country CV PDF Rendering & `FileProvider` Open/Share
**Test:** Open `AutoApplySheet` (tap PDF chip and Share icon) and `ProfileScreen` → `Profile & Preferences` → tap each Version History row (`India`, `US`, `UK`, `EU`, including a long job title on `EU`). Verify both Light and Dark modes.
**Expected:** PDFs generate off the main thread with a brief spinner, open in a PDF viewer (or fall back to the Share chooser if no viewer is installed), and render distinct readable layouts for `India`, `US`, `UK`, and `EU` without clipping or white-on-white text in the EU header.
**Why human:** `PdfDocument` output, `FileProvider` intent handoff, and visual layout require on-device inspection.

### 3. Local JSON Persistence Across Process Death
**Test:** Complete onboarding, edit name and CV format, swipe left (`Skip`) and right (`Match`), call `resetDeck()`, force-stop the app, and relaunch.
**Expected:** `userProfile`, `resumeUploaded`, `applications`, `referrals`, `resumeVersions`, `skippedJobIds`, and `matchedJobIds` (including an empty deck-state after `resetDeck()`) survive restart intact.
**Why human:** Verifies real Android `SharedPreferences` lifecycle across process death.

## Verdict
**PASSED (`8/8` must-haves verified).** All code audits, wiring checks, dependency audits, JVM unit tests (`11/11` passed), and `assembleDebug` passed cleanly with zero blockers and zero new Gradle dependencies. No gap-closure plans are required; manual on-device checks and one minor EU PDF header layout warning are recorded above.
