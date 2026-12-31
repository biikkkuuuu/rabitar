# ROADMAP.md — Rabitar

**Last updated:** 2026-12-23

## Phase 1: Design System & Core UI — COMPLETED
- Design System (`Spacing.kt`, `Shape.kt`, `Type.kt`, `DesignSystem.kt`, `DesignSystemPreviews.kt`)
- Onboarding (`OnboardingScreen`, `OnboardingFlowScreen`)
- Home Chat + Tinder Swipe Deck + `BatchJobsSheet` + `ConnectGmailSheet`
- Approval-First `AutoApplySheet` (`WHAT RECRUITERS GET` preview)
- `TrackerScreen` (`1 of 1` quick question), `ReferralsScreen` (4 outreach personas), `ProfileScreen` (Stats, Light/Dark toggle, WhatsApp modal, Country CV & Version History)

## Phase 1.5: Frontend Completion & Verification — COMPLETED
- [x] Unified `OnboardingFlowScreen` onto `DesignSystem.kt` (`CardShape`, `PillShape`, `Spacing`)
- [x] Added `SignUpScreen` (4-field validation + error messages + `AppTextField` + `PrimaryButton`)
- [x] Added `FiltersScreen` & `JobDetailScreen` (`DesignSystem.kt` + 3 `@Preview`s each)
- [x] Added `UiLoadState` & `DataStateView` (Loading, Empty, Error, Offline) on data screens
- [x] Verified by `gsd-verifier` (`7/7` must-haves passed)

## Phase 1.7: Real Resume File Picker & Support Sheet — COMPLETED
- [x] Added `ActivityResultContracts.OpenDocument` (PDF/DOCX/DOC) file picker in `OnboardingFlowScreen` with real filename display & cancel-safe state
- [x] Added `Support` (`Bug` / `Feedback` / `Other`) modal in `ProfileScreen` using `DesignSystem.kt` (`CardShape`, `AppTextField`, `PrimaryButton`, `Spacing`)
- [x] Verified by `gsd-verifier` (`5/5` must-haves passed)

## Phase 1.8: Zero White Flash, 18dp Sleek Cards & Clean Auth — COMPLETED
- [x] Eliminated white flash on `EntryStage` transitions in `MainActivity.kt` (root background container + clean `fadeIn`/`fadeOut`)
- [x] Updated `CardShape` in `Shape.kt` from `28.dp` to sleek `18.dp` across the entire app and switched `AppTextField` to `14.dp`
- [x] Redesigned `SignUpScreen.kt` (cardless form on background, centered Rabitar badge, clean Register/Sign In) and polished `AutoApplySheet` (`CircleShape` `AppIconTile`s + `Spacing.lg` top padding)
- [x] Verified by `gsd-verifier` (`6/6` must-haves passed)

## Phase 1.9: Auth-First Gate & Editable Profile Setup — COMPLETED
- [x] Replaced upfront 4-field form with 2-step Auth-First Gate (`Continue with Google`, `Continue with Phone`, `Continue with Email`) + `Complete Profile` (always-editable `Full name`, 10-digit mobile, conditional Password/OTP)
- [x] Made `Full name` editable in `ProfileScreen` (`Profile & Preferences` modal) with live ID banner sync
- [x] Verified by `gsd-verifier` (`7/7` must-haves passed)

## Phase 1.6: Smooth Tinder Swipe & Final UI Polish — COMPLETED
- [x] Upgraded `SwipeableJobDeck` in `Components.kt` to 1:1 `Animatable` + `VelocityTracker` physics (zero finger lag during drag, spring snap-back, velocity fly-off, `MATCH · APPLY` AA contrast fix)
- [x] Wired `Show link` on `HomeScreen` to `JobDetailScreen` and added `Recruiter Visibility` & `Account` sheets in `ProfileScreen`
- [x] Verified by `gsd-verifier` (`7/7` must-haves passed)

## Phase 1.7: Real Resume File Picker & Support Sheet — COMPLETED
- [x] Added `ActivityResultContracts.OpenDocument` (PDF/DOCX/DOC) file picker in `OnboardingFlowScreen` with real filename display & cancel-safe state
- [x] Added `Support` (`Bug` / `Feedback` / `Other`) modal in `ProfileScreen` using `DesignSystem.kt` (`CardShape`, `AppTextField`, `PrimaryButton`, `Spacing`)
- [x] Verified by `gsd-verifier` (`5/5` must-haves passed)

## Phase 1.8: Zero White Flash, 18dp Sleek Cards & Clean Auth — COMPLETED
- [x] Eliminated white flash on `EntryStage` transitions in `MainActivity.kt` (root background container + clean `fadeIn`/`fadeOut`)
- [x] Updated `CardShape` in `Shape.kt` from `28.dp` to sleek `18.dp` across the entire app and switched `AppTextField` to `14.dp`
- [x] Redesigned `SignUpScreen.kt` (cardless form on background, centered Rabitar badge, clean Register/Sign In) and polished `AutoApplySheet` (`CircleShape` `AppIconTile`s + `Spacing.lg` top padding)
- [x] Verified by `gsd-verifier` (`6/6` must-haves passed)

## Phase 1.9: Auth-First Gate & Editable Profile Setup — COMPLETED
- [x] Replaced upfront 4-field form with 2-step Auth-First Gate (`Continue with Google`, `Continue with Phone`, `Continue with Email`) + `Complete Profile` (always-editable `Full name`, 10-digit mobile, conditional Password/OTP)
- [x] Made `Full name` editable in `ProfileScreen` (`Profile & Preferences` modal) with live ID banner sync
- [x] Verified by `gsd-verifier` (`7/7` must-haves passed)

## Phase 2A: Resume Parser, Hybrid Scoring, Country CV PDF & Local Persistence (No Auth Needed) — COMPLETED
- [x] Real `ResumeParser` reading selected file content (`ContentResolver`) to extract real skills (`PDF`/`DOCX`/`UTF-8`)
- [x] `MatchJobUseCase` upgraded with 1–5 rubric scoring + `sanitizeJobText` prompt-injection defense (`11/11` JVM unit tests passing)
- [x] Real Android `PdfDocument` generator (`CvGenerator`) creating openable/shareable Country-Specific CVs (`India`, `US`, `UK`, `EU`) via `FileProvider` in `AutoApplySheet` & `ProfileScreen`
- [x] Full local JSON persistence in `SessionManager` + `JobRepository` across app restarts
- [x] Verified by `gsd-verifier` (`8/8` must-haves passed)

## Phase 2.1: Animated Splash, Skeleton Shimmer, Clean Auth & Tactile Polish — COMPLETED
- [x] Added animated `SplashScreen` (`EntryStage.Splash` with smooth logo scale + fade-in before transitioning to `Welcome` or `Main`)
- [x] Removed all pre-filled default personal data in `Models.kt` & `SignUpScreen.kt` (neutral placeholders, `"or"` divider, directional step transition)
- [x] Added shimmer `JobCardSkeleton` & `ListRowSkeleton` in `DesignSystem.kt` wired into `DataStateView`
- [x] Added subtle tactile press scale (`0.97f`) to `PrimaryButton` & `SecondaryButton`
- [x] Verified by `gsd-verifier` (`6/6` must-haves passed)

## Phase 2.2: Production Hardening (Part A) & Global Back Navigation — COMPLETED
- [x] Global `BackHandler` precedence & 48dp Back/Close affordances across Onboarding, SignUp, MainActivity/tabs, Home, Tracker, and Profile
- [x] API 24+ `SecureStorage` (Android Keystore `AES/GCM/NoPadding`), `SessionManager` migration, and backup exclusions
- [x] API 24+ `NetworkMonitor` (`ConnectivityManager.NetworkCallback`) + `OfflineStatusPill` & offline-safe `DataStateView`
- [x] Pure-Kotlin `HybridAiRouter` + 3-stage `CvCriticUseCase` wired into `JobRepository`
- [x] Material 3 `PullToRefreshBox` + incremental pagination (`PaginationFooter`) on `HomeScreen`, `BatchJobsSheet`, and `TrackerScreen`
- [x] Compose UI tests (`OnboardingAuthFlowTest`, `SwipeDeckTest`, `AutoApplyPreviewTest`) in `app/src/androidTest/`
- [x] R8/ProGuard hardening (`proguard-rules.pro`) + full `testDebugUnitTest compileDebugAndroidTestKotlin assembleDebug assembleRelease` (38/38 unit tests passing)
- [x] Verified by `gsd-verifier` (`30/30` must-haves passed)

## Phase 2B: Firebase Auth, Firestore & Encrypted Cloud Storage — PENDING (Requires User Firebase Console Setup)
- Add `google-services.json`, Firebase Auth, Firestore rules, encrypted Master CV storage

## Phase 3: FastAPI Backend, Live Scrapers, Hybrid AI Router & Android Integration — COMPLETED
- [x] Python FastAPI backend (`backend/`) with SQLAlchemy 2.0 (SQLite/Postgres-ready) & Pydantic v2 camelCase schemas
- [x] Async `httpx` live job scrapers (`Remotive`, `Arbeitnow`, `RemoteOK`, `Greenhouse`, `Lever`) with deduplication, skill/visa/remote tagging, and prompt-injection sanitization
- [x] Hybrid AI Router (1–5 scoring rubric + optional Gemini Flash HTTP) + 3-stage CV Critic (`ATS`, `Role-Fit`, `Bullet Impact`) + 4-persona Outreach Generator (`Recruiter`, `HR`, `Hiring Manager`, `Referral`)
- [x] FastAPI v1 endpoints (`/health`, `/api/v1/jobs`, `/api/v1/jobs/sync`, `/api/v1/ai/chat`, `/api/v1/ai/cv-critic`, approval-first `/api/v1/applications`, `/api/v1/outreach/generate`, `/api/v1/profile`, hardened `/api/v1/resumes/upload`, `/api/v1/telegram/webhook`)
- [x] Android `RabitarApiClient` (`network_security_config.xml`, `?q=` param alignment) wired into `JobRepository` & `MainActivity` with automatic offline fallback & `isSaved` preservation
- [x] Verified: `26/26` backend `pytest` passing, `54/54` Android JVM unit tests passing, `assembleDebug` passing, `gsd-verifier` `18/18` must-haves passed

## Phase 4: Outreach Submission, Telegram Bot & Play Store Launch — PENDING
- Gmail OAuth submission, Telegram bot alerts, Play Console `.aab` release
