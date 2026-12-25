---
phase: 2.2
plan: 04
completed_at: 2026-12-25T11:37:00Z
commit_mode: deferred (parallel Wave 1 executors active — no git commit/push executed)
---

# Summary: Plan 2.2.04 — Global Back Navigation & 48dp Back Affordances

## Results
- 3/3 tasks completed across 6 files (`+150 / -41` lines).
- `.\gradlew.bat compileDebugKotlin` succeeded (`BUILD SUCCESSFUL in 3m 30s`, exit code `0`) after one transient Windows `R.jar` lock collision from a concurrent Gradle daemon.
- No `git commit` or `git push` performed per Wave 1 parallel-execution instruction.
- Design system tokens preserved (`AppIconTile` `48.dp` `CircleShape`, `Icons.AutoMirrored.Rounded.ArrowBack`, `Icons.Rounded.Close`, `PillShape`, `Spacing.*`, `MaterialTheme.colorScheme`).

## Tasks Completed
| Task | Description | Commit | Status |
|------|-------------|--------|--------|
| 1 | Add step-by-step `BackHandler` and `48dp` Back `AppIconTile` to `OnboardingFlowScreen`; guard `SignUpScreen` step-1 Back | Uncommitted (parallel Wave 1) | ✅ |
| 2 | Wire deterministic LIFO `BackHandler` precedence across `MainActivity` `EntryStage`, overlays, and non-Home tabs | Uncommitted (parallel Wave 1) | ✅ |
| 3 | Add `BackHandler` and `48dp` Back/Close affordances in `HomeScreen`, `TrackerScreen`, and `ProfileScreen` | Uncommitted (parallel Wave 1) | ✅ |

## Files Changed
- `app/src/main/java/com/rabitar/app/ui/screens/OnboardingFlowScreen.kt` (+49/-2)
  - Added `onBack: () -> Unit = {}` parameter.
  - Added `handleBack()` stepping `4 -> 3 -> 2 -> 1 -> 0 -> onBack()`, resetting only the current step's selection (`isParsing`, `isParsed`, `selectedResumeUri`, `pickerMessage`, `usedFallbackSkills`, `stage` at `step >= 4`; `location` at `step == 3`; `field` at `step == 2`; `workType` at `step == 1`).
  - Registered `BackHandler(enabled = true) { handleBack() }`.
  - Wrapped `RabitarLogoHeader("Rabitar")` in a `Box(Modifier.fillMaxWidth().padding(horizontal = Spacing.lg, vertical = Spacing.xs))` with a left-aligned `48dp` `AppIconTile(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", onClick = ::handleBack)`.
- `app/src/main/java/com/rabitar/app/ui/screens/SignUpScreen.kt` (+4/-1)
  - Confirmed `BackHandler(enabled = selectedMethod != null) { returnToAuthGate() }` clears focus and validation errors and returns to the auth gate.
  - Confirmed `AuthTopBar` uses `48dp` `AppIconTile(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", onClick = onBack)`.
  - Guarded step-1 `AuthTopBar` with `onBack = { if (selectedMethod == null) onBack() }` to prevent parent back firing during the `AnimatedContent` transition while `selectedMethod != null`.
- `app/src/main/java/com/rabitar/app/MainActivity.kt` (+20/-17)
  - Wired `OnboardingFlowScreen(..., onBack = { entryStage = EntryStage.SignUp })` in `EntryStage.QuestionsAndResume`.
  - Defined `hasOpenOverlay = showBatchSheet || showConnectGmail || activeSheetJob != null || showFiltersSheet || detailJob != null` in `EntryStage.Main`.
  - Registered `BackHandler(enabled = currentTab != RabitarTab.Home && !hasOpenOverlay) { currentTab = RabitarTab.Home }` inside `Scaffold` scope (before overlays and after screen-level composition so intra-screen BackHandlers still take precedence over tab-to-Home).
  - Moved all 5 overlay `BackHandler(enabled = ...)` declarations outside their `AnimatedVisibility` blocks in strict visual z-order: `showBatchSheet` < `showConnectGmail` < `activeSheetJob != null` < `showFiltersSheet` < `detailJob != null`.
  - Confirmed `EntryStage.SignUp` retains `BackHandler { entryStage = EntryStage.Welcome }`, and `EntryStage.Welcome` / `EntryStage.Main` on `Home` allow default system exit.
- `app/src/main/java/com/rabitar/app/ui/screens/HomeScreen.kt` (+18/-10)
  - Imported `BackHandler` and `Icons.AutoMirrored.Rounded.ArrowBack`.
  - Added `BackHandler(enabled = showNotificationsScreen || showChatSettings || isSearchingChat)` dismissing `showNotificationsScreen` first, then `showChatSettings`, then `isSearchingChat` (also clearing `chatSearchQuery`).
  - Upgraded the Notifications screen back button from `44.dp` `ChevronLeft` to `48dp` `AppIconTile(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", onClick = { showNotificationsScreen = false })`.
- `app/src/main/java/com/rabitar/app/ui/screens/TrackerScreen.kt` (+47/-9)
  - Imported `BackHandler`, `Icons.AutoMirrored.Rounded.ArrowBack`, `TextOverflow`, and `AppIconTile`.
  - Added `BackHandler(enabled = showQuickQuestion) { showQuickQuestion = false }`.
  - Upgraded the Quick Question form header with a `48dp` `AppIconTile(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", onClick = { showQuickQuestion = false })`, ellipsized `weight(1f)` title to prevent overflow on narrow screens, and a `defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)` centered `PillShape` `"Close"` touch target.
- `app/src/main/java/com/rabitar/app/ui/screens/ProfileScreen.kt` (+18/-8)
  - Added `BackHandler { showWhatsAppModal = false }` inside `if (showWhatsAppModal)`.
  - Added top-end `48dp` `AppIconTile(Icons.Rounded.Close, contentDescription = "Close", onClick = { showWhatsAppModal = false })` in a header `Box` keeping the `56dp` chat icon badge centered.
  - Confirmed existing `BackHandler`s in `showResumeVersionsSheet`, `showRecruiterVisibilityModal`, `showAccountModal`, and `showSupportModal` remain intact.

## Deviations Applied
- None in code scope — all edits strictly match Plan 2.2.04.
- Execution protocol note: skipped `git commit`/`git push` and did not edit `.gsd/STATE.md` because parallel Wave 1 executors were active in the same repository.

## Deferred (Out of Scope)
- **Visual z-order of `ConnectGmailSheet` vs `AutoApplySheet`**: In `MainActivity.kt`, `AutoApplySheet` exposes `onConnectGmail = { showConnectGmail = true }`, while `ConnectGmailSheet`'s `AnimatedVisibility` layer is declared earlier (behind `AutoApplySheet`). Plan 2.2.04 explicitly locked `BackHandler` order to current visual z-order (`showBatchSheet` < `showConnectGmail` < `activeSheetJob` < `showFiltersSheet` < `detailJob`). Consider moving `ConnectGmailSheet` above `AutoApplySheet` in a follow-up overlay polish pass if Gmail connection is launched directly from `AutoApplySheet`.
- **Chat Settings modal Close button (`HomeScreen.kt`)**: Dismissible via scrim tap and system Back (`BackHandler`), without a top-end `Close` icon tile (not requested in Plan 2.2.04).
- **WhatsApp modal `"Maybe later"` text link (`ProfileScreen.kt`)**: Now complemented by a `48dp` top-end `Close` `AppIconTile` and system Back; `"Maybe later"` text link minHeight was left unchanged to keep the diff minimal.
- **Unit tests & device/screenshot verification**: `.\gradlew.bat test` and on-device Back/touch-target screenshots were not executed during parallel Wave 1 to avoid fighting concurrent Gradle daemons and because no emulator/screenshot step was requested in this plan.

## Verification
- Attempt 1 — `.\gradlew.bat compileDebugKotlin`: failed transiently on `:app:processDebugResources` (`R.jar: The process cannot access the file because it is being used by another process`) while another Gradle daemon was active.
- Attempt 2 — `.\gradlew.bat compileDebugKotlin`: **PASSED** (`exit code 0`, `BUILD SUCCESSFUL in 3m 30s`, `15 actionable tasks: 1 executed, 14 up-to-date`, zero compile errors or warnings in modified files).
- `git diff --stat -- <6 target files>`: confirmed `6 files changed, 150 insertions(+), 41 deletions(-)`.

## Must-Haves Check
- [x] `OnboardingFlowScreen` steps back 4 -> 3 -> 2 -> 1 -> 0 -> `SignUpScreen` via `BackHandler` and `48dp` Back icon
- [x] `MainActivity` closes overlays in LIFO order and returns non-Home tabs to `Home`
- [x] `HomeScreen` handles Back for Notifications (with `48dp` `AppIconTile` ArrowBack), Chat Settings, and inline chat search
- [x] `TrackerScreen` handles Back for Quick Question with `48dp` Back affordance
- [x] `ProfileScreen` handles Back for WhatsApp modal with `48dp` Close `AppIconTile`
