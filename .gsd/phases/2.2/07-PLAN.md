---
phase: 2.2
plan: 07
wave: 4
depends_on: ["06"]
files_modified:
  - app/build.gradle.kts
  - app/src/androidTest/java/com/rabitar/app/OnboardingAuthFlowTest.kt
  - app/src/androidTest/java/com/rabitar/app/SwipeDeckTest.kt
  - app/src/androidTest/java/com/rabitar/app/AutoApplyPreviewTest.kt
autonomous: true
gap_closure: false
must_haves:
  truths:
    - "Compose UI test dependencies (ui-test-junit4, androidx.test.ext:junit, ui-test-manifest) are declared in app/build.gradle.kts using the existing Compose BoM."
    - "Android instrumentation tests cover Onboarding -> Auth validation + Back, Tinder SwipeableJobDeck swipe right/left/empty reset, and AutoApplySheet preview + Approve & Submit."
    - "All androidTest Kotlin sources compile cleanly via .\\gradlew.bat compileDebugAndroidTestKotlin."
  artifacts:
    - "app/build.gradle.kts"
    - "app/src/androidTest/java/com/rabitar/app/OnboardingAuthFlowTest.kt"
    - "app/src/androidTest/java/com/rabitar/app/SwipeDeckTest.kt"
    - "app/src/androidTest/java/com/rabitar/app/AutoApplyPreviewTest.kt"
  key_links:
    - "Compose BoM 2024.12.01 manages ui-test-junit4 and ui-test-manifest versions"
    - "AutoApplyPreviewTest restores JobRepository state in @After so tests stay isolated"
---

# Plan 2.2.07: Compose UI Tests (androidTest)

## Objective
Add Compose UI test dependencies and create focused instrumentation tests under `app/src/androidTest/java/com/rabitar/app/` covering Onboarding -> Auth validation & back navigation, Tinder `SwipeableJobDeck` gestures/actions, and `AutoApplySheet` preview & submission approval.

## Context
Load these files for context:
- `app/build.gradle.kts`
- `app/src/main/java/com/rabitar/app/ui/screens/OnboardingScreen.kt`
- `app/src/main/java/com/rabitar/app/ui/screens/SignUpScreen.kt`
- `app/src/main/java/com/rabitar/app/ui/components/Components.kt` (`SwipeableJobDeck`)
- `app/src/main/java/com/rabitar/app/ui/screens/AutoApplySheet.kt`
- `app/src/main/java/com/rabitar/app/data/repository/Repositories.kt`

## Tasks

<task type="auto">
  <name>Add Compose UI test dependencies to app/build.gradle.kts</name>
  <files>
    app/build.gradle.kts
  </files>
  <action>
    Add the minimal required Compose UI test libraries while letting the existing `composeBom` (`2024.12.01`) manage Compose artifact versions.

    Steps:
    1. Inside `dependencies { ... }`, add:
       - `androidTestImplementation("androidx.compose.ui:ui-test-junit4")`
       - `androidTestImplementation("androidx.test.ext:junit:1.2.1")`
       - `debugImplementation("androidx.compose.ui:ui-test-manifest")`
    2. Keep `testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"` and all existing dependencies untouched.

    AVOID: Pinning explicit versions on `ui-test-junit4` or `ui-test-manifest` (let `composeBom` manage them so versions match `ui`).
  </action>
  <verify>
    `.\gradlew.bat compileDebugAndroidTestKotlin` resolves dependencies and exits 0.
  </verify>
  <done>
    Gradle resolves Compose UI test dependencies cleanly under `composeBom` `2024.12.01`.
  </done>
</task>

<task type="auto">
  <name>Create OnboardingAuthFlowTest.kt for Onboarding, Auth validation, and step Back</name>
  <files>
    app/src/androidTest/java/com/rabitar/app/OnboardingAuthFlowTest.kt
  </files>
  <action>
    Create `OnboardingAuthFlowTest.kt` using `@RunWith(AndroidJUnit4::class)` and `createComposeRule()`.

    Test cases:
    1. `onboarding_getStarted_opensAuthGate`: Render `OnboardingScreen` inside `RabitarTheme`, click `"Get started"`, assert `onGetStarted` fires.
    2. `signUp_emailValidation_blocksEmptyAndAcceptsValidInput`: Render `SignUpScreen` inside `RabitarTheme`, click `"Continue with Email"`, assert `"Complete profile"` appears, click `"Continue"` with empty fields and assert exact errors `"Enter your full name"`, `"Enter a valid email"`, `"Enter 10-digit mobile number"`, `"Use at least 8 characters"` appear. Then enter valid values (`"Aarav Test"`, `"aarav@example.com"`, `"9876543210"`, `"strongpass1"`), click `"Continue"`, and assert `onSignUpSuccess` receives those exact values.
    3. `signUp_stepTwoBack_returnsToAuthGate`: Open `"Continue with Email"`, tap `"Back"` content description button (`AppIconTile`), assert `"Continue with Google"` and `"Continue with Phone"` are visible again and `onBack` was NOT invoked.

    AVOID: Relying on real network or Firebase Auth calls.
    AVOID: Fragile `Thread.sleep`; use Compose test assertions (`onNodeWithText`, `performScrollTo`, `performClick`).
  </action>
  <verify>
    `.\gradlew.bat compileDebugAndroidTestKotlin` exits 0 with zero errors in `OnboardingAuthFlowTest.kt`.
  </verify>
  <done>
    `OnboardingAuthFlowTest.kt` compiles cleanly and verifies Onboarding CTA, Email validation messages, valid submission, and step-2 Back navigation.
  </done>
</task>

<task type="auto">
  <name>Create SwipeDeckTest.kt and AutoApplyPreviewTest.kt</name>
  <files>
    app/src/androidTest/java/com/rabitar/app/SwipeDeckTest.kt
    app/src/androidTest/java/com/rabitar/app/AutoApplyPreviewTest.kt
  </files>
  <action>
    Create two isolated Compose UI test classes using `createComposeRule()` and `RabitarTheme`.

    `SwipeDeckTest.kt`:
    1. `swipeRight_triggersMatchCallback`: Render `SwipeableJobDeck` with 2 sample jobs, perform `onRoot()` / card `performTouchInput { swipeRight(startX = width * 0.2f, endX = width * 0.95f) }`, wait via `waitUntil(timeoutMillis = 2000)`, assert `matchedId == "j1"`.
    2. `swipeLeft_triggersSkipCallback`: Render `SwipeableJobDeck`, perform `swipeLeft(startX = width * 0.8f, endX = width * 0.05f)`, assert `skippedId == "j1"`.
    3. `autoApplyButton_triggersMatch`: Click `"Auto apply"`, assert `matchedId == "j1"`.
    4. `emptyDeck_showsAllCaughtUpAndReset`: Render with `emptyList()`, assert `"All caught up"` and `"Reset deck"`, tap `"Reset deck"`, assert callback fires.

    `AutoApplyPreviewTest.kt`:
    1. Save and restore `JobRepository.isGmailConnected`, `JobRepository.userProfile`, and `JobRepository.applications` snapshot in `@Before`/`@After` so tests do not mutate shared state.
    2. `autoApplySheet_displaysRecruiterPreview`: Render `AutoApplySheet` with a sample EU job and profile (`email = "test@example.com"`, `skills = listOf("kotlin", "compose")`), assert `"Set up Auto apply"`, `"WHAT RECRUITERS GET"`, `"test@example.com"`, `"Application for Junior Android Engineer"`, and `CvGenerator.fileNameForJob(job)` are displayed (calling `performScrollTo()` before asserting below-the-fold preview nodes inside the `verticalScroll` column).
    3. `approveAndSubmit_updatesApplicationStageAndDismisses`: Set `JobRepository.isGmailConnected = true`, scroll to and click `"Approve & Submit"`, assert `dismissed == true` and `JobRepository.applications.any { it.jobId == job.id && it.stage == "Applied" }`.

    AVOID: Hardcoding `"Approve & Submit"` without setting `JobRepository.isGmailConnected = true` (when disconnected, the button text is `"Done, auto apply"`).
  </action>
  <verify>
    `.\gradlew.bat compileDebugAndroidTestKotlin` exits 0; if an emulator/device is attached, also run `.\gradlew.bat connectedDebugAndroidTest` (otherwise explicitly note no device attached in summary — do not claim it ran).
  </verify>
  <done>
    `SwipeDeckTest.kt` and `AutoApplyPreviewTest.kt` compile cleanly with zero errors and restore shared repository state cleanly.
  </done>
</task>

## Must-Haves
After all tasks complete, verify:
- [ ] `app/build.gradle.kts` includes `ui-test-junit4`, `androidx.test.ext:junit:1.2.1`, and `ui-test-manifest`
- [ ] `OnboardingAuthFlowTest.kt`, `SwipeDeckTest.kt`, and `AutoApplyPreviewTest.kt` exist under `app/src/androidTest/java/com/rabitar/app/`
- [ ] `.\gradlew.bat compileDebugAndroidTestKotlin` passes cleanly

## Success Criteria
- [ ] All tasks verified passing
- [ ] Must-haves confirmed
- [ ] No regressions in debug build or unit tests
