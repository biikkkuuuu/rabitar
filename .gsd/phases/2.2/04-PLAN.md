---
phase: 2.2
plan: 04
wave: 1
depends_on: []
files_modified:
  - app/src/main/java/com/rabitar/app/ui/screens/OnboardingFlowScreen.kt
  - app/src/main/java/com/rabitar/app/ui/screens/SignUpScreen.kt
  - app/src/main/java/com/rabitar/app/MainActivity.kt
  - app/src/main/java/com/rabitar/app/ui/screens/HomeScreen.kt
  - app/src/main/java/com/rabitar/app/ui/screens/TrackerScreen.kt
  - app/src/main/java/com/rabitar/app/ui/screens/ProfileScreen.kt
autonomous: true
gap_closure: false
must_haves:
  truths:
    - "Users can press system Back or tap a 48dp Back affordance from any auth step, onboarding step, modal, overlay, inline search, or non-Home tab without accidentally exiting the app."
    - "OnboardingFlowScreen steps back cleanly: step 4 -> 3 -> 2 -> 1 -> 0 -> SignUpScreen, clearing only the current step's selection."
    - "SignUpScreen steps back cleanly: step 2 -> step 1 auth gate -> Welcome."
    - "MainActivity closes overlays in LIFO order (JobDetail -> Filters -> AutoApply -> ConnectGmail -> BatchJobs), then returns non-Home tabs (Applications/Referrals/Profile) to Home."
    - "HomeScreen (notifications, chat settings, inline chat search), TrackerScreen (quick question form), and ProfileScreen (WhatsApp modal) all intercept system Back and expose >=48dp Back/Close AppIconTile controls."
  artifacts:
    - "app/src/main/java/com/rabitar/app/ui/screens/OnboardingFlowScreen.kt"
    - "app/src/main/java/com/rabitar/app/MainActivity.kt"
    - "app/src/main/java/com/rabitar/app/ui/screens/HomeScreen.kt"
    - "app/src/main/java/com/rabitar/app/ui/screens/TrackerScreen.kt"
    - "app/src/main/java/com/rabitar/app/ui/screens/ProfileScreen.kt"
  key_links:
    - "MainActivity wires OnboardingFlowScreen(onBack = { entryStage = EntryStage.SignUp })"
    - "All sub-screen Back controls reuse DesignSystem AppIconTile (48dp CircleShape) and MaterialTheme.colorScheme tokens"
---

# Plan 2.2.04: Global Back Navigation & 48dp Back Affordances

## Objective
Ensure predictable "kahi se bhi back ho sake" navigation across the entire app: system `BackHandler` coverage on every step, overlay, dialog, inline search, and non-Home tab, paired with consistent `48dp` Back/Close affordances using existing `DesignSystem.kt` tokens (`AppIconTile`, `Icons.AutoMirrored.Rounded.ArrowBack`, `MaterialTheme.colorScheme`).

## Design Token Note
Follow the live codebase's locked design system (`Theme.kt`, `Shape.kt` Phase 1.8 `CardShape = 18.dp`, `PillShape`, `Spacing.*`, `LatoFontFamily`, Light `#F5F4F0`/`#FFFFFF` & Dark `#151513`/`#1E1F1D`, `AppIconTile` `48.dp`). Never hardcode hex colors or alter `Theme.kt`/`Shape.kt`.

## Context
Load these files for context:
- `.agents/skills/ui-ux-designer/SKILL.md`
- `app/src/main/java/com/rabitar/app/ui/components/DesignSystem.kt`
- `app/src/main/java/com/rabitar/app/ui/screens/SignUpScreen.kt`
- `app/src/main/java/com/rabitar/app/ui/screens/OnboardingFlowScreen.kt`
- `app/src/main/java/com/rabitar/app/MainActivity.kt`
- `app/src/main/java/com/rabitar/app/ui/screens/HomeScreen.kt`
- `app/src/main/java/com/rabitar/app/ui/screens/TrackerScreen.kt`
- `app/src/main/java/com/rabitar/app/ui/screens/ProfileScreen.kt`

## Tasks

<task type="auto">
  <name>Add step-by-step BackHandler and 48dp Back button to OnboardingFlowScreen and verify SignUpScreen</name>
  <files>
    app/src/main/java/com/rabitar/app/ui/screens/OnboardingFlowScreen.kt
    app/src/main/java/com/rabitar/app/ui/screens/SignUpScreen.kt
  </files>
  <action>
    Add reversible step-by-step navigation to `OnboardingFlowScreen` and confirm `SignUpScreen` back behavior stays tight.

    Steps:
    1. In `OnboardingFlowScreen.kt`, add parameter `onBack: () -> Unit = {}` (default keeps existing previews/callers compiling).
    2. Add `fun handleBack()`:
       - `step >= 4`: reset `isParsing = false`, `isParsed = false`, `selectedResumeUri = null`, `pickerMessage = null`, `usedFallbackSkills = false`, `stage = ""`, `step = 3`.
       - `step == 3`: `location = ""`, `step = 2`.
       - `step == 2`: `field = ""`, `step = 1`.
       - `step == 1`: `workType = ""`, `step = 0`.
       - `step == 0`: call `onBack()`.
    3. Register `BackHandler(enabled = true) { handleBack() }` at the top of `OnboardingFlowScreen`.
    4. Render a clean top bar row above `LazyColumn` with `AppIconTile(icon = Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", onClick = ::handleBack)` on the left and `RabitarLogoHeader("Rabitar")` centered (using `Box` with `padding(horizontal = Spacing.lg, vertical = Spacing.xs)` so the 48dp back button never collides with the logo badge).
    5. In `SignUpScreen.kt`, confirm `BackHandler(enabled = selectedMethod != null)` returns cleanly to auth gate (`returnToAuthGate()`) and clears focus/errors; keep `AuthTopBar` using `48dp` `AppIconTile(Icons.AutoMirrored.Rounded.ArrowBack)`. Add `onBack` handling guard so `SignUpScreen` never triggers parent back while `selectedMethod != null` (already guaranteed when inner `BackHandler` is enabled, verify no conflicting handler).

    AVOID: Resetting all earlier answers when stepping back one step in `OnboardingFlowScreen`.
    AVOID: Adding extra text labels beside the Back icon (keep minimal craft).
  </action>
  <verify>
    `.\gradlew.bat compileDebugKotlin` exits 0 with zero errors in `OnboardingFlowScreen.kt` and `SignUpScreen.kt`.
  </verify>
  <done>
    `OnboardingFlowScreen` exposes `onBack`, handles system Back across steps 4 -> 3 -> 2 -> 1 -> 0 -> `onBack()`, and displays a `48dp` `AppIconTile` Back button; `SignUpScreen` cleanly handles step 2 -> step 1 -> `onBack`.
  </done>
</task>

<task type="auto">
  <name>Wire deterministic BackHandler precedence across MainActivity EntryStage, overlays, and tabs</name>
  <files>
    app/src/main/java/com/rabitar/app/MainActivity.kt
  </files>
  <action>
    Close every back-navigation hole in `MainActivity.kt`.

    Steps:
    1. Inside `EntryStage.QuestionsAndResume`, pass `onBack = { entryStage = EntryStage.SignUp }` to `OnboardingFlowScreen`.
    2. Inside `EntryStage.Main`, consolidate overlay/tab `BackHandler` precedence cleanly (ensuring LIFO order so opening `JobDetailScreen` from `BatchJobsSheet` closes only `JobDetailScreen` first):
       - Register `BackHandler(enabled = currentTab != RabitarTab.Home && !hasOpenOverlay)` calling `{ currentTab = RabitarTab.Home }` right inside `EntryStage.Main` `Scaffold` scope (where `hasOpenOverlay = showBatchSheet || showConnectGmail || activeSheetJob != null || showFiltersSheet || detailJob != null`).
       - Keep overlay `BackHandler`s active whenever each overlay flag is true, placed in strict visual z-order (`showBatchSheet` < `showConnectGmail` < `activeSheetJob` < `showFiltersSheet` < `detailJob != null`), moving `BackHandler(enabled = ...)` cleanly beside each `AnimatedVisibility` block so it is deterministic even during exit animations.
    3. Verify `EntryStage.SignUp` keeps `BackHandler { entryStage = EntryStage.Welcome }` and `EntryStage.Welcome` / `EntryStage.Main` on `Home` allow default system exit.

    AVOID: Closing `showBatchSheet` when dismissing `detailJob` that was opened on top of `BatchJobsSheet`.
    AVOID: Using `BackHandler` inside `AnimatedVisibility` content where exit transitions can cause fleeting wrong state.
  </action>
  <verify>
    `.\gradlew.bat compileDebugKotlin` exits 0 with zero errors in `MainActivity.kt`.
  </verify>
  <done>
    Every overlay closes in LIFO order on Back, non-Home tabs return to `RabitarTab.Home`, and `QuestionsAndResume` returns to `SignUp`.
  </done>
</task>

<task type="auto">
  <name>Add BackHandler and 48dp Back/Close affordances in HomeScreen, TrackerScreen, and ProfileScreen</name>
  <files>
    app/src/main/java/com/rabitar/app/ui/screens/HomeScreen.kt
    app/src/main/java/com/rabitar/app/ui/screens/TrackerScreen.kt
    app/src/main/java/com/rabitar/app/ui/screens/ProfileScreen.kt
  </files>
  <action>
    Close all intra-screen modal/search/sheet Back gaps (note: there is no separate `SearchScreen.kt` — chat search lives inline inside `HomeScreen.kt` as `isSearchingChat`).

    Steps:
    1. In `HomeScreen.kt`:
       - Import `androidx.activity.compose.BackHandler` and `androidx.compose.material.icons.automirrored.rounded.ArrowBack`.
       - Add `BackHandler(enabled = showNotificationsScreen || showChatSettings || isSearchingChat)` that handles the innermost active state first:
         1. If `showNotificationsScreen` -> `showNotificationsScreen = false`
         2. Else if `showChatSettings` -> `showChatSettings = false`
         3. Else if `isSearchingChat` -> `isSearchingChat = false; chatSearchQuery = ""`
       - Upgrade the Notifications screen back button (currently `44.dp` `ChevronLeft`) to `AppIconTile(icon = Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", onClick = { showNotificationsScreen = false })` (`48dp` target, consistent icon & tokens).
    2. In `TrackerScreen.kt`:
       - Add `BackHandler(enabled = showQuickQuestion) { showQuickQuestion = false }`.
       - Upgrade the Quick Question form header to include `AppIconTile(icon = Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", onClick = { showQuickQuestion = false })` and ensure the existing `"Close"` text control (if kept) has `defaultMinSize(minHeight = 48.dp)`.
    3. In `ProfileScreen.kt`:
       - Add `BackHandler(enabled = showWhatsAppModal) { showWhatsAppModal = false }`.
       - Add a top-end `AppIconTile(icon = Icons.Rounded.Close, contentDescription = "Close", onClick = { showWhatsAppModal = false })` inside the WhatsApp modal card (matching `SupportModal`, `AccountModal`, and `RecruiterVisibilityModal`).
       - Verify existing `BackHandler`s in `showResumeVersionsSheet`, `showRecruiterVisibilityModal`, `showAccountModal`, and `showSupportModal` remain intact.

    AVOID: Modifying `ProfileScreen`'s unrelated `Notifications` row click handler or changing color palette tokens.
    AVOID: Leaving any Back or Close button below `48dp` touch target.
  </action>
  <verify>
    `.\gradlew.bat compileDebugKotlin` exits 0 with zero errors across `HomeScreen.kt`, `TrackerScreen.kt`, and `ProfileScreen.kt`.
  </verify>
  <done>
    Every inline search, sub-screen, quick-question sheet, and dialog across Home, Tracker, and Profile handles system Back and provides a consistent `48dp` `AppIconTile` affordance.
  </done>
</task>

## Must-Haves
After all tasks complete, verify:
- [ ] `OnboardingFlowScreen` steps back 4 -> 3 -> 2 -> 1 -> 0 -> `SignUpScreen` via BackHandler and 48dp Back icon
- [ ] `MainActivity` closes overlays in LIFO order and returns non-Home tabs to `Home`
- [ ] `HomeScreen` handles Back for Notifications (with 48dp `AppIconTile` ArrowBack), Chat Settings, and inline chat search
- [ ] `TrackerScreen` handles Back for Quick Question with 48dp Back affordance
- [ ] `ProfileScreen` handles Back for WhatsApp modal with 48dp Close `AppIconTile`

## Success Criteria
- [ ] All tasks verified passing
- [ ] Must-haves confirmed
- [ ] No regressions in compile or unit tests
