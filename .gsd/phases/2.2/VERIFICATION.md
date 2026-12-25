---
phase: 2.2
verified: 2026-12-25T12:20:00Z
status: passed
score: 30/30 must-haves verified
is_re_verification: false
---

# Phase 2.2 Verification — Production Hardening Part A + Global Back Navigation

Verified independently against `.gsd/phases/2.2/01-PLAN.md` through `08-PLAN.md`, `.gsd/SPEC.md`, and `.gsd/ROADMAP.md` using direct source inspection and executed Gradle/PowerShell verification commands.

## Summary Verdict

**PASS (`30/30` must-haves verified; zero blockers).**  
All 8 Phase 2.2 plans pass existence, substantiveness, wiring, anti-pattern, unit test, androidTest compilation, debug APK, and R8/ProGuard release build checks. Four non-blocking follow-up warnings and on-device runtime checks (`connectedDebugAndroidTest`, visual overlap check of `OfflineStatusPill`, and Keystore hardware smoke test) are documented below.

---

## 1. Empirical Check Areas

### 1.1 Global `BackHandler` Precedence & `48dp` Back/Close Affordances
- **Verified files:** `OnboardingFlowScreen.kt`, `SignUpScreen.kt`, `MainActivity.kt`, `HomeScreen.kt`, `TrackerScreen.kt`, `ProfileScreen.kt`, `DesignSystem.kt`.
- **Recursive `BackHandler` inventory** (`Get-ChildItem -Path "app\src\main\java" -Recurse -Filter "*.kt" | Select-String -Pattern "BackHandler"`):
  - `MainActivity.kt:151` — `EntryStage.SignUp`: `BackHandler { entryStage = EntryStage.Welcome }`
  - `MainActivity.kt:255` — `EntryStage.Main`: `BackHandler(enabled = currentTab != RabitarTab.Home && !hasOpenOverlay) { currentTab = RabitarTab.Home }` (composed *before* `AnimatedContent` so intra-screen `BackHandler`s take precedence)
  - `MainActivity.kt:322, 354, 365, 380, 407` — overlay `BackHandler`s declared outside `AnimatedVisibility` in strict LIFO order matching Plan 04: `showBatchSheet` < `showConnectGmail` < `activeSheetJob != null` < `showFiltersSheet` < `detailJob != null`
  - `OnboardingFlowScreen.kt:148` — `BackHandler(enabled = true) { handleBack() }` steps `4 -> 3 -> 2 -> 1 -> 0 -> onBack()`, resetting only the current step's selection; left-aligned `48.dp` `AppIconTile(Icons.AutoMirrored.Rounded.ArrowBack, "Back")` at lines 201–206; wired to `entryStage = EntryStage.SignUp` in `MainActivity.kt:183`
  - `SignUpScreen.kt:166` — `BackHandler(enabled = selectedMethod != null) { returnToAuthGate() }`; step-1 `AuthTopBar` guarded with `if (selectedMethod == null) onBack()` (line 206); `48.dp` `AppIconTile` ArrowBack
  - `HomeScreen.kt:125` — `BackHandler(enabled = showNotificationsScreen || showChatSettings || isSearchingChat)` dismisses Notifications first, then Chat Settings, then inline chat search (clearing `chatSearchQuery`); Notifications screen back button upgraded to `48.dp` `AppIconTile(Icons.AutoMirrored.Rounded.ArrowBack, "Back")` (line 632); inline search close button is `48.dp` (line 169)
  - `TrackerScreen.kt:268` — `BackHandler(enabled = showQuickQuestion) { showQuickQuestion = false }`; Quick Question header includes `48.dp` `AppIconTile(Icons.AutoMirrored.Rounded.ArrowBack, "Back")` (lines 294–298) and `defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)` `"Close"` target (lines 315–325)
  - `ProfileScreen.kt:311` — `BackHandler { showWhatsAppModal = false }` with top-end `48.dp` `AppIconTile(Icons.Rounded.Close, "Close")` (lines 336–341); existing `BackHandler`s intact on `showResumeVersionsSheet` (408), `showRecruiterVisibilityModal` (596), `showAccountModal` (705), and `SupportModal` (890)
- `AppIconTile` in `DesignSystem.kt` confirmed at `Modifier.size(48.dp)` `CircleShape`.

### 1.2 `SecureStorage.kt` + `SessionManager.kt` + Backup Exclusions
- `SecureStorage.kt` (lines 1–192): API 24+ Android Keystore (`rabitar_secure_key_v1`, AES-256 `AES/GCM/NoPadding`, `setRandomizedEncryptionRequired(true)`, 128-bit tag, 12-byte randomized IV, no hardcoded IV), pure-Kotlin hex `"v1:<iv>:<ciphertext>"` envelope, `SharedPreferences("rabitar_secure_prefs", MODE_PRIVATE)`, internal `KeyValueStore` testable constructor, synchronized key creation, safe `null` return + entry removal on corrupted/non-`v1:` values. Zero `java.util.Base64`, `android.util.Base64`, `security-crypto`, or `setUserAuthenticationRequired` references.
- `SessionManager.kt` (lines 1–339): default parameter `secureStorage: SecureStorage = SecureStorage(context)` preserves `SessionManager(context)` call site in `RabitarApp.kt:16`. Encrypts `geminiApiKey`, `authToken`, `gmailRefreshToken`, `UserProfile.email`, and `UserProfile.phone` via `SecureStorage`. Transparently migrates legacy plaintext `gemini_api_key` and JSON `email`/`phone` on read and immediately strips them from `rabitar_session`. Cleans up email/phone on `userProfile = null`.
- `app/src/main/res/xml/backup_rules.xml`: excludes `rabitar_session.xml` and `rabitar_secure_prefs.xml`.
- `app/src/main/res/xml/data_extraction_rules.xml`: excludes `rabitar_session.xml` and `rabitar_secure_prefs.xml` in both `<cloud-backup>` and `<device-transfer>`.
- `SecureStorageTest`: `tests=5 failures=0 errors=0 skipped=0 time=0.069s`.

### 1.3 `NetworkMonitor.kt` + `ACCESS_NETWORK_STATE` + `OfflineStatusPill`
- `AndroidManifest.xml:5` declares `<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />`; confirmed in merged manifest `app/build/intermediates/merged_manifests/debug/processDebugManifest/AndroidManifest.xml:12`.
- `strings.xml` defines `status_offline` (`"Offline"`, line 16) and `action_load_more` (`"Load more"`, line 17), preserving `state_offline` (line 15).
- `NetworkMonitor.kt` (lines 1–79): implements `ConnectivityObserver` (`isOnline: StateFlow<Boolean>`, `refresh(): Boolean`), uses `context.applicationContext`, evaluates `NET_CAPABILITY_INTERNET && NET_CAPABILITY_VALIDATED`, calls `refresh()` across `onAvailable`, `onCapabilitiesChanged`, `onLost`, and `onUnavailable` (no blind `false` on `onLost`), guards registration/unregistration with `AtomicBoolean` and `runCatching`. Zero deprecated `activeNetworkInfo` / `isConnected` calls.
- `RabitarApp.kt:9–15`: initializes singleton `networkMonitor = NetworkMonitor(this)` in `onCreate()`.
- `DesignSystem.kt:786–858`: `OfflineStatusPill` uses token-only `MaterialTheme.colorScheme` colors, `PillShape`, `Icons.Rounded.CloudOff`, `LiveRegionMode.Polite`, `Role.Button`, and `>=48.dp` Retry touch target.
- `MainActivity.kt:91–92, 433–444`: collects `mainViewModel.isOnline` and renders animated non-blocking `OfflineStatusPill` when `!isOnline`.

### 1.4 `HybridAiRouter.kt` + `CvCriticUseCase.kt` + `JobRepository` Wiring
- Pure-Kotlin hygiene scan across `HybridAiRouter.kt`, `CvCriticUseCase.kt`, and `MainViewModel.kt` returned **0** matches for `android\.|HttpURLConnection|androidx\.compose\.runtime|@Composable`.
- `HybridAiRouter.kt` (lines 1–214): enforces `JOB_MATCH_SCORE` -> `LOCAL_RUBRIC`, offline / `preferLocal` -> `LOCAL_RUBRIC`, free Gemini primary -> opt-in `PAID_FALLBACK` (only for `CHAT_COMPLEX`, `CV_CRITIQUE`, `OUTREACH_DRAFT` when both `allowPaidFallback` and `paidFallbackApiKey` are set) -> `LOCAL_RUBRIC`. Sanitizes `untrustedJobContext` via `MatchJobUseCase.sanitizeJobText` before remote calls. Rethrows `CancellationException` and wraps non-cancellation throwables in `Result.failure`.
- `CvCriticUseCase.kt` (lines 1–359): runs 3 deterministic stages (`AtsComplianceCritic`, `RoleFitRubricCritic` reusing `MatchJobUseCase.score`, `BulletImpactCritic`), sanitizes job fields via `MatchJobUseCase.sanitizeJobText`, weights `0.30/0.40/0.30`, clamps scores in `0..100`, returns verdict and top 5 deduplicated action items ordered from lowest-scoring stage first.
- `Repositories.kt:242–292`: exposes `critiqueCvForJob(job)` delegating to `cvCriticUseCase` and routes `sendUserChat(prompt, scope, isOnline = true)` through `HybridAiRouter` with fast offline/missing-key/network fallback copy and `try/finally` resetting `isAiTyping = false`.
- `HomeScreen.kt:421, 437`: passes live `isOnline` to both `JobRepository.sendUserChat(inputText, scope, isOnline)` call sites (IME Send + button click).
- `HybridAiRouterTest`: `tests=7 failures=0 errors=0 skipped=0 time=0.228s`; `CvCriticUseCaseTest`: `tests=5 failures=0 errors=0 skipped=0 time=0.297s`.

### 1.5 `PullToRefreshBox` + `PaginationFooter` + `MainViewModel`
- `MainViewModel.kt` (lines 1–84): defines `FeedPaginationState` (`DEFAULT_PAGE_SIZE = 10`, `hasMore`, `loadMore`, `reset`), `isOnline: StateFlow<Boolean>`, `refreshConnectivity()`, `resolveLoadState(...)` (preserving `UiLoadState.Content` when offline with cached items), and `loadMoreBatch` / `loadMoreTracker` / `resetPagination`.
- `DesignSystem.kt:860–871`: `PaginationFooter` renders nothing when `!hasMore` and delegates to `SecondaryButton` (`>=48.dp`, `PillShape`) when `hasMore`.
- `HomeScreen.kt`: M3 `PullToRefreshBox` (line 231), `visibleDeckCount` / `visibleDeckJobs` / auto-bump `LaunchedEffect` (lines 84–86, 110–114), and `PaginationFooter` (line 331).
- `BatchJobsSheet.kt`: M3 `PullToRefreshBox` (line 118), `visibleCount` / `visibleJobs` / `hasMore` (lines 67–69), `snapshotFlow` auto-load (lines 72–84), `DataStateView(loadingStyle = SkeletonStyle.ListRow)` (line 132), `PaginationFooter` (line 237), `contentPadding = PaddingValues(bottom = 140.dp)` clearing sticky bottom CTAs.
- `TrackerScreen.kt`: M3 `PullToRefreshBox` (line 91), `visibleCount` reset on `selectedSegment` changes (line 72), `snapshotFlow` auto-load (lines 77–89), `PaginationFooter` (line 256), `showQuickQuestion` overlay kept outside `PullToRefreshBox` (lines 273–378).
- Hardcoded hex scan across Phase 2.2 UI commits (`git show --unified=0 e271461 68bc2b5 31c6d20 23e78c6 | Select-String -Pattern "^\+.*Color\(0x"`): **0 matches**.
- `MainViewModelPaginationTest`: `tests=10 failures=0 errors=0 skipped=0 time=0.03s`.

### 1.6 Compose UI Tests (`androidTest`)
- `app/build.gradle.kts:84–87`: declares `androidTestImplementation("androidx.compose.ui:ui-test-junit4")`, `androidTestImplementation("androidx.test.ext:junit:1.2.1")`, and `debugImplementation("androidx.compose.ui:ui-test-manifest")` managed by `compose-bom:2024.12.01`.
- All 3 test files exist and match real UI text/semantics:
  - `OnboardingAuthFlowTest.kt` (3 tests: `onboarding_getStarted_opensAuthGate`, `signUp_emailValidation_blocksEmptyAndAcceptsValidInput`, `signUp_stepTwoBack_returnsToAuthGate`)
  - `SwipeDeckTest.kt` (4 tests: `swipeRight_triggersMatchCallback`, `swipeLeft_triggersSkipCallback`, `autoApplyButton_triggersMatch`, `emptyDeck_showsAllCaughtUpAndReset`)
  - `AutoApplyPreviewTest.kt` (2 tests: `autoApplySheet_displaysRecruiterPreview`, `approveAndSubmit_updatesApplicationStageAndDismisses`; saves/restores `JobRepository` state in `@Before`/`@After`)
- Compiled `.class` artifacts verified under `app/build/tmp/kotlin-classes/debugAndroidTest/com/rabitar/app/` for all 3 test classes.
- `adb devices` output: `List of devices attached` (empty) — runtime `connectedDebugAndroidTest` could not be executed in this environment (listed under Human Verification Needed).

### 1.7 R8/ProGuard & Full Gradle Pipeline
- `app/proguard-rules.pro` (lines 1–25): keeps `*Annotation*,Signature,InnerClasses,EnclosingMethod,SourceFile,LineNumberTable`, `com.rabitar.app.data.model.**`, `androidx.annotation.Keep`, `@PropertyName`, `@SerializedName`, `MainDispatcherFactory`, `CoroutineExceptionHandler`, and `-dontwarn` for optional Gson/Coroutines. Zero `dontobfuscate` or broad `-keep class com.rabitar.app.**`.
- `app/build.gradle.kts:35–39`: `isMinifyEnabled = true`, `isShrinkResources = true`, `"proguard-rules.pro"`.
- Executed command: `.\gradlew.bat testDebugUnitTest compileDebugAndroidTestKotlin assembleDebug assembleRelease`
  - **Result:** `BUILD SUCCESSFUL in 44s` (`102 actionable tasks: 3 executed, 99 up-to-date`, exit code `0`, including `:app:testDebugUnitTest`, `:app:compileDebugAndroidTestKotlin`, `:app:assembleDebug`, `:app:minifyReleaseWithR8`, `:app:lintVitalRelease`, `:app:packageRelease`, `:app:assembleRelease`).
- **Unit test XML results (`app/build/test-results/testDebugUnitTest/*.xml`) — 38/38 passed, 0 failures, 0 errors, 0 skipped:**
  - `com.rabitar.app.CvCriticUseCaseTest`: `tests=5 failures=0 errors=0 skipped=0 time=0.297s`
  - `com.rabitar.app.HybridAiRouterTest`: `tests=7 failures=0 errors=0 skipped=0 time=0.228s`
  - `com.rabitar.app.MainViewModelPaginationTest`: `tests=10 failures=0 errors=0 skipped=0 time=0.03s`
  - `com.rabitar.app.MatchJobUseCaseTest`: `tests=5 failures=0 errors=0 skipped=0 time=0.021s`
  - `com.rabitar.app.ResumeParserTest`: `tests=6 failures=0 errors=0 skipped=0 time=0.038s`
  - `com.rabitar.app.SecureStorageTest`: `tests=5 failures=0 errors=0 skipped=0 time=0.069s`
- **APK artifacts confirmed (`Get-Item`):**
  - `app/build/outputs/apk/debug/app-debug.apk`: `23,801,362` bytes
  - `app/build/outputs/apk/release/app-release-unsigned.apk`: `3,083,965` bytes (~87.0% size reduction under R8/resource shrinking; unsigned expected until Phase 2B/4 keystore setup)
- **Git status:** clean working tree (`git status --short` returned empty); latest commit `6759275`.

---

## 2. Must-Haves Matrix (Plans 01–08)

### Truths (`30/30` verified)

| Plan | Must-Have Truth | Status | Evidence |
|------|-----------------|--------|----------|
| 01 | Sensitive values encrypted with AES/GCM/NoPadding via Android Keystore (API 24+), never plaintext in SharedPreferences | ✓ VERIFIED | `SecureStorage.kt` + `SessionManager.kt` |
| 01 | Existing plaintext `gemini_api_key`, `email`, `phone` migrated transparently and stripped | ✓ VERIFIED | `SessionManager.kt:27–112` |
| 01 | Fresh random 12-byte GCM IV per write; corrupted/tampered ciphertext returns `null` safely | ✓ VERIFIED | `SecureStorage.kt:94–129`, `SecureStorageTest` (5/5) |
| 01 | `rabitar_secure_prefs.xml` excluded from Auto Backup & data extraction | ✓ VERIFIED | `backup_rules.xml`, `data_extraction_rules.xml` |
| 02 | `AndroidManifest.xml` declares `ACCESS_NETWORK_STATE` | ✓ VERIFIED | Source line 5 & merged manifest line 12 |
| 02 | `NetworkMonitor` uses `ConnectivityManager.NetworkCallback` (API 24+) exposing `StateFlow<Boolean>` | ✓ VERIFIED | `NetworkMonitor.kt:13–79` |
| 02 | Wi-Fi/cellular handover re-evaluates `activeNetwork` before marking offline | ✓ VERIFIED | `NetworkMonitor.kt:39–41, 72–78` |
| 02 | `RabitarApp` initializes application-scoped `NetworkMonitor` without leaking Activity context | ✓ VERIFIED | `RabitarApp.kt:9–15`, `NetworkMonitor.kt:20` |
| 03 | `HybridAiRouter` routes deterministically across `LOCAL_RUBRIC`, `FREE_GEMINI_FLASH`, optional `PAID_FALLBACK` | ✓ VERIFIED | `HybridAiRouter.kt`, `HybridAiRouterTest` (7/7) |
| 03 | Untrusted job text sanitized via `MatchJobUseCase.sanitizeJobText` | ✓ VERIFIED | `HybridAiRouter.kt:129`, `CvCriticUseCase.kt:37–40` |
| 03 | `CvCriticUseCase` runs 3-stage critic returning 0..100 score, verdict, stage reports, action items | ✓ VERIFIED | `CvCriticUseCase.kt`, `CvCriticUseCaseTest` (5/5) |
| 03 | Both router and critic tests pass on JVM without network or extra test deps | ✓ VERIFIED | 12/12 tests passed, pure-Kotlin scan 0 hits |
| 04 | System Back / 48dp Back affordance from auth, onboarding, modal, overlay, inline search, non-Home tabs | ✓ VERIFIED | `BackHandler` scan + `AppIconTile` (`48.dp`) |
| 04 | `OnboardingFlowScreen` steps `4 -> 3 -> 2 -> 1 -> 0 -> SignUpScreen`, clearing only current step | ✓ VERIFIED | `OnboardingFlowScreen.kt:121–150` |
| 04 | `SignUpScreen` steps `step 2 -> auth gate -> Welcome` | ✓ VERIFIED | `SignUpScreen.kt:166, 206` |
| 04 | `MainActivity` closes overlays in Plan 04 LIFO order and returns non-Home tabs to `Home` | ✓ VERIFIED | `MainActivity.kt:255, 322, 354, 365, 380, 407` (see Warning W1) |
| 04 | `HomeScreen`, `TrackerScreen`, `ProfileScreen` intercept Back and expose `>=48dp` Back/Close controls | ✓ VERIFIED | `HomeScreen.kt:125,632`, `TrackerScreen.kt:268,294,315`, `ProfileScreen.kt:311,336` |
| 05 | `JobRepository` routes chat via `HybridAiRouter` and exposes `CvCriticUseCase` helper | ✓ VERIFIED | `Repositories.kt:242–292` |
| 05 | Offline chat fails fast via `LOCAL_RUBRIC` without hanging on network timeout | ✓ VERIFIED | `Repositories.kt:267–286`, `HybridAiRouterTest` |
| 05 | `MainViewModel` exposes `isOnline`, `FeedPaginationState`, `resolveLoadState()`, `refreshConnectivity()` | ✓ VERIFIED | `MainViewModel.kt:11–84` |
| 05 | Pagination bounds & load-state unit tests pass on JVM | ✓ VERIFIED | `MainViewModelPaginationTest` (10/10) |
| 06 | `OfflineStatusPill` appears automatically when offline; `DataStateView` switches empty/failed to `Offline` without wiping cache | ✓ VERIFIED | `MainActivity.kt:190–205, 433–444` (see Warning W2) |
| 06 | `HomeScreen`, `BatchJobsSheet`, `TrackerScreen` support M3 `PullToRefreshBox` | ✓ VERIFIED | Lines 231, 118, 91 respectively |
| 06 | `BatchJobsSheet`, `TrackerScreen`, `HomeScreen` implement incremental pagination + `>=48dp` Load more footer | ✓ VERIFIED | `PaginationFooter` + `snapshotFlow` / auto-bump |
| 06 | New UI follows `DesignSystem.kt` tokens with zero hardcoded hex colors | ✓ VERIFIED | `git show ... \| Select-String "Color\(0x"` -> 0 hits |
| 07 | Compose UI test deps declared using existing Compose BoM | ✓ VERIFIED | `app/build.gradle.kts:60, 84–87` |
| 07 | Instrumentation tests cover Onboarding/Auth, SwipeDeck, AutoApplyPreview | ✓ VERIFIED | 3 files present, 9 tests, state restored in `@After` |
| 07 | `compileDebugAndroidTestKotlin` passes cleanly | ✓ VERIFIED | Exit 0 + compiled `.class` artifacts verified |
| 08 | `proguard-rules.pro` preserves models, annotations, `@PropertyName`, `@SerializedName`, Coroutines | ✓ VERIFIED | All 5 patterns matched, no `dontobfuscate` |
| 08 | Full pipeline (`testDebugUnitTest`, `compileDebugAndroidTestKotlin`, `assembleDebug`, `assembleRelease`) passes with R8 minify & shrink enabled | ✓ VERIFIED | Exit 0 (`44s`), both APKs exist, `3.08 MB` release |

---

## 3. Anti-Patterns Found

- 🛑 **Blockers:** None.
- ⚠️ **Warnings (non-blocking follow-ups):**
  - **W1 — `ConnectGmailSheet` visual z-order behind `AutoApplySheet` (`MainActivity.kt:354–376`):** `AutoApplySheet` invokes `onConnectGmail = { showConnectGmail = true }`, but `ConnectGmailSheet` is composed earlier (behind `AutoApplySheet`). Matches Plan 04's explicit z-order task, so not a contract failure, but in a follow-up overlay polish pass `ConnectGmailSheet` + its `BackHandler` should move *above* `AutoApplySheet`.
  - **W2 — `OfflineStatusPill` top-center overlap (`MainActivity.kt:433–444`):** When offline on `HomeScreen`, `OfflineStatusPill` is aligned `Alignment.TopCenter` right over the top `"R"` logo area. Verify spacing/placement visually on device or offset/replace header indicator cleanly in follow-up polish.
  - **W3 — Pre-existing inert `"Show link"` button (`BatchJobsSheet.kt:213–229`):** Row has no `.clickable` handler (tapping the card opens `JobDetailScreen`, which works). Out of Phase 2.2 scope.
  - **W4 — Minor touch-target / close-button polish (pre-existing):** `HomeScreen.kt` Chat Settings modal has no top-end Close `AppIconTile` (dismissible via scrim tap & Back), `HomeScreen.kt` scroll-to-bottom FAB is `40.dp`, `"Save AI Key"` CTA is `42.dp`, and `ProfileScreen.kt` WhatsApp `"Maybe later"` text link lacks `minHeight = 48.dp` (now accompanied by `48.dp` Close `AppIconTile`).

---

## 4. Human Verification Needed

### 1. Execute Compose UI Instrumentation Tests
**Test:** Connect an Android device or start an emulator (`minSdk 24+`), then run `.\gradlew.bat connectedDebugAndroidTest`.  
**Expected:** All 9 tests in `OnboardingAuthFlowTest`, `SwipeDeckTest`, and `AutoApplyPreviewTest` pass at runtime.  
**Why human:** `adb devices` reported no attached device/emulator in this environment.

### 2. On-Device Visual, Offline Pill & Back Walkthrough
**Test:** Install `app-debug.apk` and `app-release-unsigned.apk` (or signed build on device), toggle Airplane Mode on/off in Light and Dark modes, pull-to-refresh `HomeScreen`/`BatchJobsSheet`/`TrackerScreen`, and press system Back across every Auth step, Onboarding step, inline chat search, Chat Settings, Notifications, Quick Question, WhatsApp modal, and stacked overlays.  
**Expected:** Zero crashes under R8, `OfflineStatusPill` appears/disappears cleanly without blocking interaction (confirm whether top `"R"` overlap needs adjustment), `SecureStorage` encrypts/decrypts across app restart via Android Keystore, and Back behaves predictably everywhere.  
**Why human:** Visual layout, animation feel, hardware Android Keystore round-trip, and gesture physics require a real device or emulator.
