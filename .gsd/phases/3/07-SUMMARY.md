---
phase: 3
plan: 07
completed_at: 2026-12-31T11:54:00Z
duration_minutes: 5
status: complete
commits: none (deferred per parent instruction while parallel Wave 3 executors run)
---

# Summary: Plan 3.07 — Wire `RabitarApiClient` into `JobRepository`, `MainActivity` & Verify Build

## Results
- 3/3 tasks completed
- All verifications passed (`BUILD SUCCESSFUL` for `:app:compileDebugKotlin`, `testDebugUnitTest`, and `assembleDebug`)
- 53/53 JVM unit tests passing across 8 suites (0 failures, 0 errors, 0 skipped), including 9 `RabitarApiClientTest` tests and 6 new `JobRepositorySyncTest` tests
- `app/build/outputs/apk/debug/app-debug.apk` built cleanly (23,801,535 bytes)
- Git commit/push intentionally skipped per orchestrator instruction while parallel Wave 3 executors share the working tree

## Tasks Completed
| Task | Description | Commit | Status |
|------|-------------|--------|--------|
| 1 | Add `refreshJobs` live sync with offline fallback, state flags, injectable `remoteClient`, and blank-key backend chat fallback in `JobRepository` | deferred (parallel Wave 3) | ✅ |
| 2 | Wire `JobRepository.refreshJobs` into `MainActivity.handleRefresh()` and silent `LaunchedEffect(isOnline)` on `EntryStage.Main` | deferred (parallel Wave 3) | ✅ |
| 3 | Add `JobRepositorySyncTest.kt` and run full `.\gradlew.bat testDebugUnitTest assembleDebug` | deferred (parallel Wave 3) | ✅ |

## Deviations Applied
- [Rule 2 - Missing Critical] Wrapped `handleRefresh()` body in `try { ... } finally { isRefreshing = false }` in `MainActivity.kt` so `isRefreshing` always resets if the coroutine is cancelled or throws.
- [Rule 2 - Missing Critical] In `JobRepository.refreshJobs()`, merged `isSaved` from both existing local jobs and any duplicate entries in the remote payload, guarded against all-blank remote IDs wiping `jobs`, and wrapped best-effort `remoteClient.syncJobs()` to ignore non-cancellation exceptions while still rethrowing `CancellationException`.
- [Rule 2 - Missing Critical] Added `internal fun restoreJobsForTest(...)` and `internal fun resetSyncStateForTest()` helpers in `JobRepository` so `JobRepositorySyncTest` leaves zero side effects across suites.
- [Rule 3 - Extra Test Coverage] Added a 6th test (`refreshJobs_syncRemoteFailure_stillFetchesJobsBestEffort`) beyond the 5 named tests to verify best-effort `/jobs/sync` tolerance.
- [Orchestrator Constraint] Skipped `git commit` / `git push` and `.gsd/STATE.md` edits while parallel Wave 3 executors run.

## Files Changed
- `app/src/main/java/com/rabitar/app/data/repository/Repositories.kt` — Added `curatedFallbackJobs`, `matchJobUseCase`, injectable `internal var remoteClient: RabitarRemoteClient`, observable `isBackendConnected` / `isSyncingJobs` / `lastSyncMessage`, `suspend fun refreshJobs(isOnline, syncRemote)`, test-reset helpers, and blank-`geminiApiKey` backend chat fallback in `sendUserChat()`.
- `app/src/main/java/com/rabitar/app/MainActivity.kt` — Updated `handleRefresh()` to call `JobRepository.refreshJobs(isOnline = true, syncRemote = false)` when `mainViewModel.refreshConnectivity()` returns `true` (with `delay(250L)` and `finally` reset), and added a non-blocking `LaunchedEffect(isOnline)` inside `EntryStage.Main`.
- `app/src/test/java/com/rabitar/app/data/repository/JobRepositorySyncTest.kt` — Created 6 JVM unit tests covering offline short-circuit, backend failure clearing `isBackendConnected`, empty-response non-destructive preservation, deduplicated merge preserving `isSaved`, fallback `MatchJobUseCase` scoring for `matchScore <= 0`, and best-effort `syncRemote` tolerance.

## Verification
- Task 1 `.\gradlew.bat :app:compileDebugKotlin`: ✅ `BUILD SUCCESSFUL in 39s`
- Task 2 `.\gradlew.bat :app:compileDebugKotlin`: ✅ `BUILD SUCCESSFUL in 1m 4s`
- Task 3 `.\gradlew.bat testDebugUnitTest assembleDebug`: ✅ `BUILD SUCCESSFUL in 1m 30s` (43 actionable tasks: 9 executed, 34 up-to-date)
- JUnit XML summary (`app/build/test-results/testDebugUnitTest/*.xml`):
  - `CvCriticUseCaseTest`: 5 passed, 0 failed, 0 errors, 0 skipped
  - `RabitarApiClientTest`: 9 passed, 0 failed, 0 errors, 0 skipped
  - `JobRepositorySyncTest`: 6 passed, 0 failed, 0 errors, 0 skipped
  - `HybridAiRouterTest`: 7 passed, 0 failed, 0 errors, 0 skipped
  - `MainViewModelPaginationTest`: 10 passed, 0 failed, 0 errors, 0 skipped
  - `MatchJobUseCaseTest`: 5 passed, 0 failed, 0 errors, 0 skipped
  - `ResumeParserTest`: 6 passed, 0 failed, 0 errors, 0 skipped
  - `SecureStorageTest`: 5 passed, 0 failed, 0 errors, 0 skipped
  - **Total: 53 passed, 0 failed, 0 errors, 0 skipped**
- APK check: `app/build/outputs/apk/debug/app-debug.apk` — 23,801,535 bytes (`31-12-2026 17:22:58`)

## Must-Haves Confirmed
- [x] `JobRepository.refreshJobs()` syncs live jobs online and safely falls back to local curated jobs offline/on error/on empty response
- [x] `isSaved` state is preserved across sync updates (and fallback rubric scoring runs when `matchScore <= 0`)
- [x] `MainActivity.kt` invokes `refreshJobs()` on pull-to-refresh and `EntryStage.Main` load without blocking startup or showing offline error spam
- [x] `.\gradlew.bat testDebugUnitTest assembleDebug` exits 0 with all 53 unit tests passing

## Deferred / Notes
- Note: `private val curatedFallbackJobs` in `JobRepository` is captured right after `jobs` per plan spec; it is available if a future explicit "restore defaults" action is added.
- Wave 3 orchestrator should stage and commit all Wave 3 changes once parallel backend executors finish.
