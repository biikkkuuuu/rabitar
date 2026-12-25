---
phase: 2.3
plan: 01
completed_at: 2026-12-25T12:39:30Z
duration_minutes: 5
---

# Summary: Phase 2.3.01 — UI Polish Fixes (Auth Positioning, Header Cleanup & Borderless Back Arrows)

## Results
- 3/3 tasks completed
- 2 atomic code commits landed and verified via `git log -1 --oneline` (`80e13d2`, `9274f0b`)
- Task 3 audit/verification required zero source edits (no empty commit created)
- `.\gradlew.bat testDebugUnitTest compileDebugAndroidTestKotlin assembleDebug`: `BUILD SUCCESSFUL in 2m 24s` (38/38 JVM unit tests passing, 0 failures, 0 errors, 0 skipped)

## Tasks Completed
| Task | Description | Commit | Status |
|------|-------------|--------|--------|
| 1 | Add borderless `BackNavButton` in `DesignSystem.kt`, remove `RabitarLogoHeader` from `Components.kt`, strip `"R"`/`"Rabitar ›"` header badge from `HomeScreen.kt` & `OnboardingFlowScreen.kt`, and switch their `ArrowBack` buttons to `BackNavButton` | `80e13d2` | ✅ |
| 2 | Balance `SignUpScreen.kt` Provider step with `BoxWithConstraints` + `heightIn(min = maxHeight)` + `Arrangement.SpaceBetween` (keeping `AuthTopBar` inside `verticalScroll`) and switch `SignUpScreen`, `AutoApplySheet`, `TrackerScreen`, and `JobDetailScreen` back buttons to `BackNavButton` | `9274f0b` | ✅ |
| 3 | Audit remaining screens (`FiltersScreen`, `BatchJobsSheet`, `ConnectGmailSheet`, `ProfileScreen`) and run `testDebugUnitTest compileDebugAndroidTestKotlin assembleDebug` | N/A (audit & verify only; 0 source edits) | ✅ |

## Deviations Applied
None — executed as planned.

## Deferred / Notes
- **Optical alignment note on `SignUpScreen.kt`:** `AuthTopBar` keeps the outer `padding(horizontal = Spacing.xl)` as specified in the plan, leaving the `24.dp` arrow glyph inset `12.dp` from the `24.dp` CTA edge (inside its `48.dp` touch target). If desired in a future polish pass, `AuthTopBar` could use `start = Spacing.md` outside the `Spacing.xl` body wrapper.
- **Formatting note on `AutoApplySheet.kt`:** Body content lines below the top bar were wrapped inside a horizontal-padded `Column` without re-indenting the inner ~185 lines, keeping the git diff minimal; indentation can be normalized on the next edit to that file.
- **Visual / device proof:** Build, JVM unit tests, and `androidTest` Kotlin compilation passed. Live device/emulator screenshot verification and `connectedDebugAndroidTest` execution (including `OnboardingAuthFlowTest.signUp_stepTwoBack_returnsToAuthGate`) were outside this plan's automated commands and remain pending on a connected Android device/emulator.
- **GSD state update:** `.gsd/STATE.md` was left untouched for the orchestrator/verifier closeout, matching Phase 2.2's commit convention (`6759275` followed by `df7a587`).

## Files Changed
- `app/src/main/java/com/rabitar/app/ui/components/DesignSystem.kt` - Added borderless `48.dp` `BackNavButton` (`IconButton` with `24.dp` `Icons.AutoMirrored.Rounded.ArrowBack` tinted `MaterialTheme.colorScheme.onBackground`); kept `AppIconTile` unchanged.
- `app/src/main/java/com/rabitar/app/ui/components/Components.kt` - Deleted `RabitarLogoHeader`.
- `app/src/main/java/com/rabitar/app/ui/screens/HomeScreen.kt` - Removed center `"R"`/`"Rabitar ›"` header badge (keeping `Search` and `Tune` `AppIconTile`s), switched Notifications sub-screen `ArrowBack` to `BackNavButton` with `start = Spacing.sm, end = 20.dp` optical alignment (`spacedBy(Spacing.xs)`), moved `20.dp` horizontal padding onto body cards/label, and removed unused `ArrowBack` and `PillShape` imports.
- `app/src/main/java/com/rabitar/app/ui/screens/OnboardingFlowScreen.kt` - Removed `RabitarLogoHeader("Rabitar")`, replaced header `Box` with compact `Row` (`padding(horizontal = Spacing.md, vertical = Spacing.xs)`) hosting `BackNavButton(onClick = ::handleBack)`, and removed unused `AppIconTile`, `RabitarLogoHeader`, and `ArrowBack` imports.
- `app/src/main/java/com/rabitar/app/ui/screens/SignUpScreen.kt` - Replaced `AppIconTile(ArrowBack)` in `AuthTopBar` with `BackNavButton`; wrapped `method == null` branch in `BoxWithConstraints` + `verticalScroll(rememberScrollState()).heightIn(min = maxHeight)` + `Arrangement.SpaceBetween` with middle hero `padding(vertical = Spacing.xxl)` and bottom button group `padding(bottom = Spacing.lg)` (no `Modifier.weight` in `verticalScroll`, `AuthTopBar` remains scroll-accessible); removed unused `AppIconTile` and `ArrowBack` imports.
- `app/src/main/java/com/rabitar/app/ui/screens/AutoApplySheet.kt` - Replaced top bar `AppIconTile(ArrowBack)` with `BackNavButton(onClick = onDismiss)`, adjusted top bar padding to `start = Spacing.sm, end = 20.dp` with `spacedBy(Spacing.xs)`, wrapped body content in `padding(horizontal = 20.dp)` inside the same `verticalScroll` container, preserved `Description`/`MailOutline` checklist `AppIconTile`s, and removed unused `ArrowBack` import.
- `app/src/main/java/com/rabitar/app/ui/screens/TrackerScreen.kt` - Replaced Quick Question `AppIconTile(ArrowBack)` with `BackNavButton(onClick = { showQuickQuestion = false })`, moved `20.dp` horizontal padding off the outer `Box` onto the top bar (`start = Spacing.sm, end = 20.dp`, `spacedBy(Spacing.xs)`) and a `Modifier.fillMaxWidth().weight(1f).padding(horizontal = 20.dp)` body `Column`, and removed unused `AppIconTile` and `ArrowBack` imports.
- `app/src/main/java/com/rabitar/app/ui/screens/JobDetailScreen.kt` - Replaced left `AppIconTile(ArrowBack)` with `BackNavButton(onClick = onBack)`, updated top bar padding to `start = Spacing.md, end = Spacing.lg, top = Spacing.md, bottom = Spacing.md`, preserved right `Bookmark` `AppIconTile`, and removed unused `ArrowBack` import.

## Verification
- `git grep -n "RabitarLogoHeader\|Rabitar ›" app/src/`: ✅ 0 matches (exit code 1, empty output).
- `git grep -n "ArrowBack" app/src/main/`: ✅ Only `DesignSystem.kt` lines 26 and 752 (`BackNavButton`).
- `git grep -n -A 4 "AppIconTile(" app/src/main/`: ✅ Only non-navigation utility/modal/checklist/preference icons remain (`AutoApplySheet` `Description`/`MailOutline`, `BatchJobsSheet` `Close`, `ConnectGmailSheet` `Close`, `FiltersScreen` `Close`, `HomeScreen` `Search`/`Tune`, `JobDetailScreen` `Bookmark`/`BookmarkBorder`, `ProfileScreen` 5× `Close` + `PreferenceRow`).
- `git grep -n "BoxWithConstraints\|heightIn(min = maxHeight)\|SpaceBetween\|BackNavButton\|Modifier\.weight(" app/src/main/java/com/rabitar/app/ui/screens/SignUpScreen.kt`: ✅ Confirmed `BoxWithConstraints` (line 196), `heightIn(min = maxHeight)` (line 206), `Arrangement.SpaceBetween` (line 208), `BackNavButton` (line 453), and `Modifier.weight(1f)` only inside the horizontal `"or"` divider `Row` (lines 247, 257).
- `.\gradlew.bat testDebugUnitTest compileDebugAndroidTestKotlin assembleDebug`: ✅ `BUILD SUCCESSFUL in 2m 24s` (52 actionable tasks: 9 executed, 43 up-to-date).
- JVM unit test XML results (`app/build/test-results/testDebugUnitTest/`): ✅ 38/38 passed (`CvCriticUseCaseTest`: 5, `HybridAiRouterTest`: 7, `MainViewModelPaginationTest`: 10, `MatchJobUseCaseTest`: 5, `ResumeParserTest`: 6, `SecureStorageTest`: 5; 0 failures, 0 errors, 0 skipped).

## Must-Haves Check
- [x] `SignUpScreen` Provider step balances hero + auth buttons via `BoxWithConstraints` + `heightIn(min = maxHeight)` + `Arrangement.SpaceBetween` with `AuthTopBar` inside `verticalScroll` and no `Modifier.weight` inside `verticalScroll`.
- [x] `"R"` + `"Rabitar ›"` top center header badge removed from `OnboardingFlowScreen.kt`, `HomeScreen.kt`, and `Components.kt` (`RabitarLogoHeader` deleted), leaving `AnimatedSplashScreen`, `OnboardingScreen`, `ConnectGmailSheet`, and `ProfileScreen` branding untouched.
- [x] All 6 `ArrowBack` navigation buttons (`SignUpScreen`, `OnboardingFlowScreen`, `AutoApplySheet`, `TrackerScreen`, `HomeScreen` Notifications, `JobDetailScreen`) use borderless `48.dp` `BackNavButton` (`24.dp` icon, `onBackground` tint).
- [x] Non-navigation `AppIconTile` usages remain intact.
- [x] `.\gradlew.bat testDebugUnitTest compileDebugAndroidTestKotlin assembleDebug` exits 0 (`BUILD SUCCESSFUL`).
