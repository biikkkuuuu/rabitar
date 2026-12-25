---
phase: "2.2"
plan: "05"
completed_at: "2026-12-25T11:48:00Z"
duration_minutes: 7
---

# Summary: Plan 2.2.05 — Repository & ViewModel Wiring (AI Router, CV Critic, Network & Pagination)

## Results
- 2/2 tasks completed and committed atomically
- `.\gradlew.bat compileDebugKotlin`: `BUILD SUCCESSFUL`
- `.\gradlew.bat testDebugUnitTest --tests "com.rabitar.app.MainViewModelPaginationTest"`: `BUILD SUCCESSFUL` (10/10 passed)
- Full `.\gradlew.bat testDebugUnitTest` regression suite: `BUILD SUCCESSFUL` (38/38 passed across 6 test classes, 0 failures, 0 errors, 0 skipped)

## Tasks Completed
| Task | Description | Commit | Status |
|------|-------------|--------|--------|
| 1 | Wire `HybridAiRouter` and `CvCriticUseCase` into `JobRepository` | `dafaab3` | ✅ |
| 2 | Upgrade `MainViewModel` with `ConnectivityObserver`, `FeedPaginationState`, `resolveLoadState`, and `MainViewModelPaginationTest` | `f776d5d` | ✅ |

## Deviations Applied
- [Rule 1 - Bug] Used `HybridAiRouter(freeGeminiClient = ...)` to match the actual constructor parameter name in `HybridAiRouter.kt` (plan prose referred to `freeClient`).
- [Rule 2 - Missing Critical] Wrapped `router.execute(...)` in `try/finally` inside `JobRepository.sendUserChat` so `isAiTyping` is always reset to `false` on coroutine cancellation or unexpected failure, and captured `apiKeySnapshot` so the fallback message stays consistent with the dispatched request.
- [Rule 2 - Missing Critical] Added `coerceAtLeast(1)` guard on `pageSize` and explicit `totalCount <= 0` handling inside `FeedPaginationState.loadMore(...)`, plus default `totalCount` parameters on `MainViewModel.loadMoreBatch(totalCount = jobs.size)` and `loadMoreTracker(totalCount = JobRepository.applications.size)` so both zero-arg UI callers and explicit-count tests work cleanly.
- [Scope Hygiene] Staged only each task's files rather than `git add -A` because the working tree contained pre-existing uncommitted Wave 1 / parallel plan edits.

## Deferred
- `app/src/main/java/com/rabitar/app/ui/screens/HomeScreen.kt` still calls `JobRepository.sendUserChat(inputText, scope)` without passing live `isOnline` (kept signature-compatible via default `isOnline: Boolean = true`; UI wiring belongs to the Phase 2.2 UI integration plan).

## Files Changed
- `app/src/main/java/com/rabitar/app/data/repository/Repositories.kt` — Added `cvCriticUseCase` and `critiqueCvForJob(job)`; updated `sendUserChat(prompt, scope, isOnline = true)` to route through `HybridAiRouter` with `AiTaskType.CHAT_COMPLEX` / `CHAT_SIMPLE` and fast offline/missing-key/network `localFallback` copy. Existing persistence APIs unchanged.
- `app/src/main/java/com/rabitar/app/ui/viewmodel/MainViewModel.kt` — Added `FeedPaginationState` (`DEFAULT_PAGE_SIZE = 10`, `hasMore`, `loadMore`, `reset`), optional `ConnectivityObserver? = null` constructor dependency, `isOnline: StateFlow<Boolean>`, `refreshConnectivity()`, `resolveLoadState(...)`, `deckPagination`/`batchPagination`/`trackerPagination`, and `loadMoreBatch()`/`loadMoreTracker()`/`resetPagination()`.
- `app/src/test/java/com/rabitar/app/MainViewModelPaginationTest.kt` — Added 10 JVM unit tests covering `FeedPaginationState` bounds/reset/zero-total behavior, all `resolveLoadState` branches (including preserving `Content` when offline with cached items), fake `ConnectivityObserver` flow + `refreshConnectivity()`, null-observer online default, and `MainViewModel` pagination helpers.

## Must-Haves Check
- [x] `JobRepository.sendUserChat` uses `HybridAiRouter` and fails fast when offline (`!config.isOnline` -> `AiProviderTier.LOCAL_RUBRIC` with no network call)
- [x] `JobRepository.critiqueCvForJob(job)` invokes `CvCriticUseCase`
- [x] `MainViewModel` exposes `isOnline`, `FeedPaginationState`, `refreshConnectivity()`, and `resolveLoadState()`
- [x] `MainViewModelPaginationTest` passes via `.\gradlew.bat testDebugUnitTest`

## Verification
- `.\gradlew.bat compileDebugKotlin`: ✅ `BUILD SUCCESSFUL in 1m 51s` (exit code 0)
- `.\gradlew.bat testDebugUnitTest --tests "com.rabitar.app.MainViewModelPaginationTest"`: ✅ `BUILD SUCCESSFUL in 1m 23s` (exit code 0)
- `.\gradlew.bat testDebugUnitTest`: ✅ `BUILD SUCCESSFUL in 40s` (exit code 0)
  - `com.rabitar.app.CvCriticUseCaseTest`: tests=5, failures=0, errors=0, skipped=0
  - `com.rabitar.app.HybridAiRouterTest`: tests=7, failures=0, errors=0, skipped=0
  - `com.rabitar.app.MainViewModelPaginationTest`: tests=10, failures=0, errors=0, skipped=0
  - `com.rabitar.app.MatchJobUseCaseTest`: tests=5, failures=0, errors=0, skipped=0
  - `com.rabitar.app.ResumeParserTest`: tests=6, failures=0, errors=0, skipped=0
  - `com.rabitar.app.SecureStorageTest`: tests=5, failures=0, errors=0, skipped=0
- Commit verification:
  - `dafaab3 feat(phase-2.2): wire HybridAiRouter and CvCriticUseCase into JobRepository`
  - `f776d5d feat(phase-2.2): add connectivity, pagination, and load-state resolution to MainViewModel`
