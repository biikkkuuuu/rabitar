---
phase: 2.2
plan: 05
wave: 2
depends_on: ["01", "02", "03"]
files_modified:
  - app/src/main/java/com/rabitar/app/data/repository/Repositories.kt
  - app/src/main/java/com/rabitar/app/ui/viewmodel/MainViewModel.kt
  - app/src/test/java/com/rabitar/app/MainViewModelPaginationTest.kt
autonomous: true
gap_closure: false
must_haves:
  truths:
    - "JobRepository routes chat through HybridAiRouter and exposes a CvCriticUseCase helper for job-tailored CV critiques."
    - "Offline chat requests fail fast via HybridAiRouter LOCAL_RUBRIC without hanging on network timeout."
    - "MainViewModel exposes live isOnline StateFlow, FeedPaginationState (visibleCount / hasMore / loadMore / reset), resolveLoadState(), and refresh()."
    - "Unit tests for pagination bounds and offline/content load-state resolution pass on JVM."
  artifacts:
    - "app/src/main/java/com/rabitar/app/data/repository/Repositories.kt"
    - "app/src/main/java/com/rabitar/app/ui/viewmodel/MainViewModel.kt"
    - "app/src/test/java/com/rabitar/app/MainViewModelPaginationTest.kt"
  key_links:
    - "JobRepository adapts AiChatService into HybridAiRouter FreeModelClient"
    - "MainViewModel consumes ConnectivityObserver from NetworkMonitor"
---

# Plan 2.2.05: Repository & ViewModel Wiring (AI Router, CV Critic, Network & Pagination)

## Objective
Wire the Wave 1 domain/data modules into `JobRepository` (`Repositories.kt`) and `MainViewModel.kt`: route AI chat through `HybridAiRouter` (with fast offline fallback), expose `CvCriticUseCase` through `JobRepository`, expose live `isOnline` state + `FeedPaginationState` + `refresh()` in `MainViewModel`, and prove pagination/load-state logic with JVM unit tests.

## Context
Load these files for context:
- `app/src/main/java/com/rabitar/app/data/repository/Repositories.kt`
- `app/src/main/java/com/rabitar/app/data/remote/AiChatService.kt`
- `app/src/main/java/com/rabitar/app/data/network/NetworkMonitor.kt`
- `app/src/main/java/com/rabitar/app/domain/usecase/HybridAiRouter.kt`
- `app/src/main/java/com/rabitar/app/domain/usecase/CvCriticUseCase.kt`
- `app/src/main/java/com/rabitar/app/ui/viewmodel/MainViewModel.kt`
- `app/src/main/java/com/rabitar/app/ui/components/DesignSystem.kt` (`UiLoadState`)

## Tasks

<task type="auto">
  <name>Wire HybridAiRouter and CvCriticUseCase into JobRepository</name>
  <files>
    app/src/main/java/com/rabitar/app/data/repository/Repositories.kt
  </files>
  <action>
    Connect `HybridAiRouter` and `CvCriticUseCase` cleanly into `object JobRepository` without altering existing public job/application persistence APIs.

    Steps:
    1. Add `private val cvCriticUseCase = CvCriticUseCase()`.
    2. Add `fun critiqueCvForJob(job: Job): CvCritiqueReport = cvCriticUseCase(CvCritiqueInput(profile = userProfile, job = job))`.
    3. Update `sendUserChat(prompt: String, scope: CoroutineScope, isOnline: Boolean = true)` (default `isOnline = true` preserves existing callers):
       - Build a `HybridAiRouter` with `freeClient = RemoteModelClient { cleanPrompt, _ -> AiChatService.chat(apiKey = geminiApiKey, userPrompt = cleanPrompt, profile = userProfile, jobs = jobs.toList(), history = priorHistory) }`.
       - Pass `AiRoutingConfig(isOnline = isOnline, freeGeminiApiKey = geminiApiKey)`.
       - Set `taskType = if (clean.length > 80) AiTaskType.CHAT_COMPLEX else AiTaskType.CHAT_SIMPLE`.
       - Provide `localFallback` returning concise human copy:
         - When `!isOnline`: `"You're offline. Saved jobs and CV tools still work."`
         - When `geminiApiKey.isBlank()`: `"Add your free Gemini API key in Chat Settings to chat with live AI."`
         - Else: `"Couldn't reach AI right now. Try again shortly."`
       - Append `ChatMessage` reply from `result.text` and reset `isAiTyping = false`.
    4. Keep `saveGeminiApiKey`, `initSession`, `skipJob`, `resetDeck`, `startAutoApply`, `approveAndSubmit`, `applyToJob`, and `markReferralSent` unchanged.

    AVOID: Hanging on `HttpURLConnection` for 15 seconds when `isOnline == false`.
    AVOID: Breaking `sendUserChat(prompt, scope)` signature compatibility (always keep default `isOnline: Boolean = true`).
  </action>
  <verify>
    `.\gradlew.bat compileDebugKotlin` exits 0 with zero errors in `Repositories.kt`.
  </verify>
  <done>
    `JobRepository.sendUserChat` routes through `HybridAiRouter` with immediate offline fallback and `JobRepository.critiqueCvForJob(job)` delegates to `CvCriticUseCase`.
  </done>
</task>

<task type="auto">
  <name>Upgrade MainViewModel with ConnectivityObserver, FeedPaginationState, and refresh logic</name>
  <files>
    app/src/main/java/com/rabitar/app/ui/viewmodel/MainViewModel.kt
    app/src/test/java/com/rabitar/app/MainViewModelPaginationTest.kt
  </files>
  <action>
    Expand `MainViewModel.kt` cleanly (keeping it lightweight and JVM-testable with zero Compose/Activity references) and add focused unit tests.

    Steps:
    1. Define `data class FeedPaginationState(val pageSize: Int = DEFAULT_PAGE_SIZE, val visibleCount: Int = DEFAULT_PAGE_SIZE)`:
       - `fun hasMore(totalCount: Int): Boolean = visibleCount < totalCount`
       - `fun loadMore(totalCount: Int): FeedPaginationState` advancing `visibleCount` by `pageSize`, coerced to `totalCount.coerceAtLeast(pageSize)` when `totalCount > 0`.
       - `fun reset(): FeedPaginationState = copy(visibleCount = pageSize)`
       - `companion object { const val DEFAULT_PAGE_SIZE = 10 }`
    2. Update `class MainViewModel(private val connectivityObserver: ConnectivityObserver? = null)`:
       - Expose `val isOnline: StateFlow<Boolean>` backed by `connectivityObserver?.isOnline ?: MutableStateFlow(true).asStateFlow()`.
       - Keep existing `jobs`, `onToggleSave(jobId)`, and `onStartAutoApply(job)`.
       - Add `fun refreshConnectivity(): Boolean = connectivityObserver?.refresh() ?: true`.
       - Add `fun resolveLoadState(isOnline: Boolean, hasItems: Boolean, isLoading: Boolean = false, hasError: Boolean = false): UiLoadState`:
         - If `isLoading` -> `UiLoadState.Loading`
         - Else if `hasError` -> `if (!isOnline) UiLoadState.Offline else UiLoadState.Error`
         - Else if `!isOnline && !hasItems` -> `UiLoadState.Offline`
         - Else if `!hasItems` -> `UiLoadState.Empty`
         - Else -> `UiLoadState.Content` (preserves cached local data when offline, letting the subtle offline pill notify the user).
       - Add `var deckPagination`, `var batchPagination`, `var trackerPagination` (using `FeedPaginationState`) plus helper methods `loadMoreBatch()`, `loadMoreTracker()`, `resetPagination()`.
    3. Create `app/src/test/java/com/rabitar/app/MainViewModelPaginationTest.kt` verifying:
       - `FeedPaginationState` respects `pageSize`, reports `hasMore` accurately, clamps `loadMore` to `totalCount`, and `reset()` returns to initial `pageSize`.
       - `resolveLoadState` returns `Offline` when offline and empty, `Content` when offline with cached items, `Error` when online with error, `Offline` when offline with error, `Loading` when loading, and `Empty` when online with zero items.
       - Fake `ConnectivityObserver` updates `MainViewModel.isOnline` and `refreshConnectivity()`.

    AVOID: Wiping local cached jobs/applications on screen when offline (cached data must remain usable with `UiLoadState.Content` + offline pill).
    AVOID: Importing `androidx.compose.*` inside `MainViewModel.kt` other than reusing `UiLoadState`? Wait — `UiLoadState` currently lives in `DesignSystem.kt` (package `com.rabitar.app.ui.components`), which is safe to import in Kotlin; do NOT add `@Composable` functions inside `MainViewModel`.
  </action>
  <verify>
    `.\gradlew.bat testDebugUnitTest --tests "com.rabitar.app.MainViewModelPaginationTest"` passes all tests.
  </verify>
  <done>
    `MainViewModel` exposes live connectivity state, pagination helpers, and load-state resolution, and all unit tests in `MainViewModelPaginationTest` pass.
  </done>
</task>

## Must-Haves
After all tasks complete, verify:
- [ ] `JobRepository.sendUserChat` uses `HybridAiRouter` and fails fast when offline
- [ ] `JobRepository.critiqueCvForJob(job)` invokes `CvCriticUseCase`
- [ ] `MainViewModel` exposes `isOnline`, `FeedPaginationState`, `refreshConnectivity()`, and `resolveLoadState()`
- [ ] `MainViewModelPaginationTest` passes via `.\gradlew.bat testDebugUnitTest`

## Success Criteria
- [ ] All tasks verified passing
- [ ] Must-haves confirmed
- [ ] No regressions in existing unit tests
