---
phase: 3
plan: 07
wave: 3
depends_on:
  - "06"
files_modified:
  - app/src/main/java/com/rabitar/app/data/repository/Repositories.kt
  - app/src/main/java/com/rabitar/app/MainActivity.kt
  - app/src/test/java/com/rabitar/app/data/repository/JobRepositorySyncTest.kt
autonomous: true
gap_closure: false
must_haves:
  truths:
    - "JobRepository.refreshJobs(isOnline, syncRemote) fetches live jobs from RabitarRemoteClient when online and preserves curated local jobs when offline, unreachable, failing, or empty"
    - "Merging live remote jobs preserves existing isSaved flags for matching job IDs and computes fallback matchScore via MatchJobUseCase if missing"
    - "MainActivity pull-to-refresh and initial EntryStage.Main entry trigger non-blocking refreshJobs() without blocking or breaking offline UX"
    - "Full Android verification (.\gradlew.bat testDebugUnitTest assembleDebug) passes with zero regressions"
  artifacts:
    - "app/src/main/java/com/rabitar/app/data/repository/Repositories.kt exposes refreshJobs(), isBackendConnected, isSyncingJobs, lastSyncMessage, and injectable remoteClient"
    - "app/src/main/java/com/rabitar/app/MainActivity.kt invokes JobRepository.refreshJobs() in handleRefresh() and LaunchedEffect"
    - "app/src/test/java/com/rabitar/app/data/repository/JobRepositorySyncTest.kt created and passing"
  key_links:
    - "Repositories.kt calls RabitarRemoteClient (default RabitarApiClient) created in Plan 3.06"
    - "MainActivity.kt calls JobRepository.refreshJobs(isOnline = isOnline)"
---

# Plan 3.07: Wire `RabitarApiClient` into `JobRepository`, `MainActivity` & Verify Build

## Objective
Wire `RabitarApiClient` into `JobRepository` (`refreshJobs` live sync with seamless offline fallback to curated local jobs and `isSaved` preservation) and `MainActivity` (pull-to-refresh + non-blocking initial load), add `JobRepositorySyncTest.kt`, and run the full Android unit-test + debug APK build verification.

## Context
Load these files for context:
- `.gsd/phases/3/06-PLAN.md`
- `app/src/main/java/com/rabitar/app/data/repository/Repositories.kt`
- `app/src/main/java/com/rabitar/app/data/remote/RabitarApiClient.kt`
- `app/src/main/java/com/rabitar/app/MainActivity.kt`
- `app/src/main/java/com/rabitar/app/domain/usecase/MatchJobUseCase.kt`

## Tasks

<task type="auto">
  <name>Add refreshJobs live sync with offline fallback to JobRepository</name>
  <files>
    app/src/main/java/com/rabitar/app/data/repository/Repositories.kt
  </files>
  <action>
    Extend `JobRepository` cleanly without breaking any existing property, Compose state observation, or test behavior.

    Steps:
    1. Keep the curated initial `jobs` list intact as local fallback cache.
    2. Capture `private val curatedFallbackJobs: List<Job> = jobs.toList()` right after `val jobs = mutableStateListOf(...)`.
    3. Add injectable `internal var remoteClient: RabitarRemoteClient = RabitarApiClient()` and `private val matchJobUseCase = MatchJobUseCase()`.
    4. Add Compose-observable state properties:
       - `var isBackendConnected by mutableStateOf(false) private set`
       - `var isSyncingJobs by mutableStateOf(false) private set`
       - `var lastSyncMessage by mutableStateOf<String?>(null) private set`
    5. Implement `suspend fun refreshJobs(isOnline: Boolean = true, syncRemote: Boolean = false): Boolean`:
       - If `!isOnline`: set `isBackendConnected = false`, `lastSyncMessage = "Offline — showing saved jobs"`, return `false` immediately without touching `jobs`.
       - If `isSyncingJobs`: return `false` to prevent duplicate overlapping syncs.
       - Set `isSyncingJobs = true`; wrap body in `try { ... } finally { isSyncingJobs = false }`.
       - If `syncRemote`, call `remoteClient.syncJobs()` best-effort (do not fail `refreshJobs` solely because `/jobs/sync` timed out; proceed to `fetchJobs()`).
       - Call `remoteClient.fetchJobs(limit = 50)`.
       - On failure: set `isBackendConnected = false`, `lastSyncMessage = "Backend unreachable — showing local jobs"`, keep existing `jobs` unchanged, return `false`.
       - On success with empty list: set `isBackendConnected = true`, `lastSyncMessage = "No new remote jobs — keeping local jobs"`, do NOT wipe `jobs`, return `false`.
       - On success with non-empty remote list:
         - Capture `savedIds = jobs.filter { it.isSaved }.map { it.id }.toSet()`.
         - Score any job whose `matchScore <= 0` using `matchJobUseCase(userProfile, job)`.
         - Deduplicate incoming list by `id` while preserving `isSaved = it.isSaved || it.id in savedIds`.
         - Update `jobs.clear()` and `jobs.addAll(merged)` atomically on caller coroutine (remember Compose `SnapshotStateList` mutations should happen on Main thread when called from UI — `RabitarApiClient` already switches to `Dispatchers.IO`, so mutating `jobs` after returning in `refreshJobs` stays on Main when invoked from `rememberCoroutineScope` / `LaunchedEffect`!).
         - Set `isBackendConnected = true`, `lastSyncMessage = "Synced ${merged.size} live jobs"`, return `true`.
    6. In `sendUserChat()`, keep existing `geminiApiKey` / `HybridAiRouter` flow unchanged when `geminiApiKey.isNotBlank()`; when `geminiApiKey.isBlank() && isOnline && isBackendConnected`, try `remoteClient.chat(clean, userProfile, priorHistory)` before falling back to the local message (so backend-powered Gemini works even with no client-side API key!).

    AVOID: Wiping `jobs` on empty/error response, mutating `jobs` inside `Dispatchers.IO`, or breaking existing `sendUserChat` behavior when a local `geminiApiKey` is set.
    USE: `RabitarRemoteClient` injection for unit testing, `isSaved` preservation, and non-destructive fallback to local curated jobs.
  </action>
  <verify>
    Run `.\gradlew.bat :app:compileDebugKotlin` from workspace root.
  </verify>
  <done>
    `JobRepository` compiles cleanly with `refreshJobs()`, `isBackendConnected`, `isSyncingJobs`, `lastSyncMessage`, and backend chat fallback when `geminiApiKey` is blank.
  </done>
</task>

<task type="auto">
  <name>Wire JobRepository.refreshJobs into MainActivity pull-to-refresh and initial entry</name>
  <files>
    app/src/main/java/com/rabitar/app/MainActivity.kt
  </files>
  <action>
    Connect `MainActivity.kt` refresh gestures and initial main-screen load to `JobRepository.refreshJobs`.

    Steps:
    1. In `MainActivity.kt` `handleRefresh()`:
       ```kotlin
       fun handleRefresh() {
           if (isRefreshing) return
           scope.launch {
               isRefreshing = true
               val onlineNow = mainViewModel.refreshConnectivity()
               if (onlineNow) {
                   JobRepository.refreshJobs(isOnline = true, syncRemote = false)
               }
               delay(250L)
               isRefreshing = false
           }
       }
       ```
    2. Inside the `EntryStage.Main` branch (not during `Splash`, `Welcome`, or `SignUp`!), add a lightweight `LaunchedEffect(isOnline)` that calls `if (isOnline && !JobRepository.isBackendConnected) { JobRepository.refreshJobs(isOnline = true, syncRemote = false) }` silently in the background.
    3. Make sure NO overlay, toast spam, or blocking error dialog appears when the local backend server is not running — the app remains 100% smooth and functional with its curated local jobs.

    AVOID: Triggering network sync during `Splash` (delays cold start) or showing aggressive error popups when running standalone without the backend.
    USE: Silent non-blocking `LaunchedEffect` in `EntryStage.Main` and existing `PullToRefreshBox` `handleRefresh()`.
  </action>
  <verify>
    Run `.\gradlew.bat :app:compileDebugKotlin` from workspace root.
  </verify>
  <done>
    `MainActivity.kt` triggers live sync on pull-to-refresh and entering `EntryStage.Main` while online, with zero cold-start delay or offline error noise.
  </done>
</task>

<task type="auto">
  <name>Add JobRepositorySyncTest and run full Android testDebugUnitTest + assembleDebug verification</name>
  <files>
    app/src/test/java/com/rabitar/app/data/repository/JobRepositorySyncTest.kt
  </files>
  <action>
    Write unit tests for `JobRepository.refreshJobs` using a fake `RabitarRemoteClient`, restoring `JobRepository.remoteClient` and original curated `jobs` in `@After` so tests leave zero side effects on other unit tests.

    Tests to include:
    1. `refreshJobs_offline_returnsFalseAndPreservesCuratedJobs`
    2. `refreshJobs_backendFailure_returnsFalseAndPreservesLocalJobsAndClearsConnected`
    3. `refreshJobs_emptyBackendResponse_doesNotWipeLocalJobs`
    4. `refreshJobs_success_mergesJobsPreservesIsSavedAndSetsConnected`
    5. `refreshJobs_successWithZeroMatchScore_computesFallbackRubricScore`

    Then run the full Android verification command:
    `.\gradlew.bat testDebugUnitTest assembleDebug`

    AVOID: Leaving fake `remoteClient` or mutated `jobs` active after tests finish.
    USE: Snapshot & restore in `@Before`/`@After`.
  </action>
  <verify>
    Run from workspace root: `.\gradlew.bat testDebugUnitTest assembleDebug`
  </verify>
  <done>
    All existing + new JVM unit tests (including `RabitarApiClientTest` and `JobRepositorySyncTest`) pass and `assembleDebug` builds cleanly with zero errors.
  </done>
</task>

## Must-Haves
- [ ] `JobRepository.refreshJobs()` syncs live jobs online and safely falls back to local curated jobs offline/on error/on empty response
- [ ] `isSaved` state is preserved across sync updates
- [ ] `MainActivity.kt` invokes `refreshJobs()` on pull-to-refresh and `EntryStage.Main` load without blocking startup
- [ ] `.\gradlew.bat testDebugUnitTest assembleDebug` exits 0 with all unit tests passing

## Verification
- [ ] Run `.\gradlew.bat testDebugUnitTest assembleDebug` from workspace root and confirm `BUILD SUCCESSFUL`

## Success Criteria
- [ ] All tasks verified passing
- [ ] Must-haves confirmed
- [ ] Zero regressions in existing 38+ JVM unit tests or debug APK build
