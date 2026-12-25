---
phase: 2.2
plan: 07
completed_at: 2026-12-25T12:07:24Z
duration_minutes: 9
---

# Summary: Compose UI Tests (androidTest)

## Results
- 3 tasks completed (3 atomic commits landed and confirmed via `git log -1 --oneline`)
- All `compileDebugAndroidTestKotlin` checks and `testDebugUnitTest` passed
- `connectedDebugAndroidTest` was **not run** because `adb devices` reported no attached device or emulator

## Tasks Completed
| Task | Description | Commit | Status |
|------|-------------|--------|--------|
| 1 | Add Compose UI test dependencies to `app/build.gradle.kts` | `b78dd92` | ✅ |
| 2 | Create `OnboardingAuthFlowTest.kt` for Onboarding, Auth validation, and step Back | `3df4c65` | ✅ |
| 3 | Create `SwipeDeckTest.kt` and `AutoApplyPreviewTest.kt` | `0a0383e` | ✅ |

## Deviations Applied
None — executed as planned.

Implementation details worth noting:
- In `OnboardingAuthFlowTest.kt`, `performTextInput` targets the `OutlinedTextField` placeholder texts (`"Your full name"`, `"name@email.com"`, `"10-digit number"`, `"Minimum 8 characters"`) because `AppTextField` renders its `label` as a sibling `Text` above the `OutlinedTextField`.
- In `SwipeDeckTest.autoApplyButton_triggersMatch`, `onAllNodesWithText("Auto apply").onLast()` is used because `SwipeableJobDeck` composes the peeking `nextJob` card before the top draggable `topJob` card, so two `"Auto apply"` nodes exist in the semantics tree.
- Staged only task-owned paths (`git add <file>`) instead of `git add -A` because pre-existing unrelated modified/untracked files were present in the working tree.

## Files Changed
- `app/build.gradle.kts` — Added `androidTestImplementation("androidx.compose.ui:ui-test-junit4")`, `androidTestImplementation("androidx.test.ext:junit:1.2.1")`, and `debugImplementation("androidx.compose.ui:ui-test-manifest")` managed by the existing `compose-bom:2024.12.01`.
- `app/src/androidTest/java/com/rabitar/app/OnboardingAuthFlowTest.kt` — Added 3 Compose UI tests covering `OnboardingScreen` CTA, `SignUpScreen` Email validation + valid submission, and step-2 Back navigation returning to the auth gate without invoking `onBack`.
- `app/src/androidTest/java/com/rabitar/app/SwipeDeckTest.kt` — Added 4 Compose UI tests covering swipe right match, swipe left skip, `"Auto apply"` button match, and empty deck `"All caught up"` / `"Reset deck"`.
- `app/src/androidTest/java/com/rabitar/app/AutoApplyPreviewTest.kt` — Added 2 Compose UI tests verifying recruiter preview fields (including `CvGenerator.fileNameForJob(job)`) and `"Approve & Submit"` updating `JobRepository.applications` stage to `"Applied"` and dismissing, while saving/restoring `isGmailConnected`, `userProfile`, and `applications` in `@Before`/`@After`.

## Verification
- Task 1 — `.\gradlew.bat compileDebugAndroidTestKotlin`: ✅ `BUILD SUCCESSFUL in 1m 42s` (exit 0; dependencies resolved under `compose-bom:2024.12.01`; `compileDebugAndroidTestKotlin NO-SOURCE`).
- Task 2 — `.\gradlew.bat compileDebugAndroidTestKotlin`: ✅ `BUILD SUCCESSFUL in 1m 2s` (exit 0; `:app:compileDebugAndroidTestKotlin` compiled `OnboardingAuthFlowTest.kt`).
- Task 3 — `.\gradlew.bat compileDebugAndroidTestKotlin`: ✅ `BUILD SUCCESSFUL in 58s` (exit 0; `:app:compileDebugAndroidTestKotlin` compiled `SwipeDeckTest.kt` and `AutoApplyPreviewTest.kt`).
- Device check — `adb devices`: exit 0, output `List of devices attached` (empty). No device or emulator attached, so `connectedDebugAndroidTest` was **not** executed.
- Regression check — `.\gradlew.bat testDebugUnitTest`: ✅ `BUILD SUCCESSFUL in 51s` (exit 0; `:app:testDebugUnitTest` passed).

## Must-Haves
- [x] `app/build.gradle.kts` includes `ui-test-junit4`, `androidx.test.ext:junit:1.2.1`, and `ui-test-manifest`
- [x] `OnboardingAuthFlowTest.kt`, `SwipeDeckTest.kt`, and `AutoApplyPreviewTest.kt` exist under `app/src/androidTest/java/com/rabitar/app/`
- [x] `.\gradlew.bat compileDebugAndroidTestKotlin` passes cleanly

## Deferred
- Run `.\gradlew.bat connectedDebugAndroidTest` once an Android device or emulator is attached to verify the Compose UI assertions at runtime.
- Pre-existing unrelated working tree changes (outside Plan 2.2.07 scope) were left untouched.
