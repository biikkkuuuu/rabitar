---
phase: 2.3
plan: 01
wave: 1
gap_closure: false
depends_on: []
files_modified:
  - app/src/main/java/com/rabitar/app/ui/components/DesignSystem.kt
  - app/src/main/java/com/rabitar/app/ui/components/Components.kt
  - app/src/main/java/com/rabitar/app/ui/screens/HomeScreen.kt
  - app/src/main/java/com/rabitar/app/ui/screens/OnboardingFlowScreen.kt
  - app/src/main/java/com/rabitar/app/ui/screens/SignUpScreen.kt
  - app/src/main/java/com/rabitar/app/ui/screens/AutoApplySheet.kt
  - app/src/main/java/com/rabitar/app/ui/screens/TrackerScreen.kt
  - app/src/main/java/com/rabitar/app/ui/screens/JobDetailScreen.kt
autonomous: true
must_haves:
  truths:
    - "SignUpScreen Provider step balances content cleanly across the viewport with the hero badge + 'Get started' centered and auth provider buttons anchored comfortably toward the thumb zone on tall phones while still scrolling cleanly on small phones and 1.5x font scale."
    - "No top header 'R' circle or 'Rabitar ›' pill badge renders in OnboardingFlowScreen, HomeScreen, or via RabitarLogoHeader anywhere in the app (SplashScreen animated logo, OnboardingScreen welcome card, ConnectGmailSheet connector illustration, and ProfileScreen ID card watermark remain intact)."
    - "Every navigation ArrowBack button across SignUpScreen, OnboardingFlowScreen, AutoApplySheet, TrackerScreen, HomeScreen (Notifications), and JobDetailScreen renders as a borderless 48dp IconButton with a crisp 24dp ArrowBack icon tinted onBackground and zero pill/circle background."
    - "Existing automated tests and builds (testDebugUnitTest, compileDebugAndroidTestKotlin, assembleDebug) pass with zero regressions, including OnboardingAuthFlowTest.signUp_stepTwoBack_returnsToAuthGate."
  artifacts:
    - "BackNavButton composable exists in app/src/main/java/com/rabitar/app/ui/components/DesignSystem.kt"
    - "RabitarLogoHeader is removed from app/src/main/java/com/rabitar/app/ui/components/Components.kt"
    - "Zero occurrences of RabitarLogoHeader or 'Rabitar ›' remain in app/src/"
  key_links:
    - "SignUpScreen, OnboardingFlowScreen, AutoApplySheet, TrackerScreen, HomeScreen, and JobDetailScreen all call BackNavButton from DesignSystem.kt for ArrowBack navigation"
    - "SignUpScreen keeps AuthTopBar inside verticalScroll(rememberScrollState()) so OnboardingAuthFlowTest performScrollTo() on contentDescription 'Back' stays valid"
---

# Plan 2.3.01: UI Polish Fixes — Auth Positioning, Header Cleanup & Borderless Back Arrows

## Objective
Resolve the three UI polish issues reported from user screenshots and feedback in a single atomic wave: (1) eliminate the top-clustered layout and empty lower half on `SignUpScreen`'s Provider step with a balanced, thumb-friendly, scroll-safe layout; (2) remove the `"R"` + `"Rabitar ›"` top center header pill from `OnboardingFlowScreen`, `HomeScreen`, and `Components.kt`; and (3) replace every circular/pill-backed `AppIconTile` used for `Icons.AutoMirrored.Rounded.ArrowBack` with a clean, borderless `48.dp` `BackNavButton` (`IconButton`) while preserving `48.dp` touch targets, optical M3 alignment, and existing utility/modal icon tiles.

## Context
Load these files for context:
- `.gsd/SPEC.md`
- `app/src/main/java/com/rabitar/app/ui/theme/Spacing.kt`
- `app/src/main/java/com/rabitar/app/ui/components/DesignSystem.kt`
- `app/src/main/java/com/rabitar/app/ui/components/Components.kt`
- `app/src/main/java/com/rabitar/app/ui/screens/HomeScreen.kt`
- `app/src/main/java/com/rabitar/app/ui/screens/OnboardingFlowScreen.kt`
- `app/src/main/java/com/rabitar/app/ui/screens/SignUpScreen.kt`
- `app/src/main/java/com/rabitar/app/ui/screens/AutoApplySheet.kt`
- `app/src/main/java/com/rabitar/app/ui/screens/TrackerScreen.kt`
- `app/src/main/java/com/rabitar/app/ui/screens/JobDetailScreen.kt`
- `app/src/androidTest/java/com/rabitar/app/OnboardingAuthFlowTest.kt`

## Tasks

<task type="auto">
  <name>Add borderless BackNavButton and remove "Rabitar ›" top header badge</name>
  <files>
    app/src/main/java/com/rabitar/app/ui/components/DesignSystem.kt
    app/src/main/java/com/rabitar/app/ui/components/Components.kt
    app/src/main/java/com/rabitar/app/ui/screens/HomeScreen.kt
    app/src/main/java/com/rabitar/app/ui/screens/OnboardingFlowScreen.kt
  </files>
  <action>
    Implement the shared borderless back button and strip all `"R"` + `"Rabitar ›"` top center header pills.

    Steps:
    1. In `DesignSystem.kt`, add `import androidx.compose.material.icons.automirrored.rounded.ArrowBack` and define `BackNavButton` right after `AppIconTile`:
       ```kotlin
       @Composable
       fun BackNavButton(
           onClick: () -> Unit,
           modifier: Modifier = Modifier,
           contentDescription: String = "Back"
       ) {
           IconButton(
               onClick = onClick,
               modifier = modifier.size(48.dp)
           ) {
               Icon(
                   imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                   contentDescription = contentDescription,
                   tint = MaterialTheme.colorScheme.onBackground,
                   modifier = Modifier.size(24.dp)
               )
           }
       }
       ```
       Leave `AppIconTile` unchanged because Search, Tune, Bookmark, Close, checklist, and PreferenceRow tiles still intentionally use it.
    2. Run `git grep -n "RabitarLogoHeader\|Rabitar ›" app/src/` to confirm no unexpected references outside `Components.kt`, `OnboardingFlowScreen.kt`, and `HomeScreen.kt` (if any other hit appears, remove it too). Delete `RabitarLogoHeader` from `Components.kt` (lines 51–86).
    3. In `HomeScreen.kt`:
       - Remove the centered `"R"` circle + `"Rabitar ›"` pill `Column` (lines 203–223) inside the top header `Row`, keeping the left `Search` `AppIconTile` and right `Tune` `AppIconTile` separated by `Arrangement.SpaceBetween`.
       - In the Notifications sub-screen (lines 636–656), replace `AppIconTile(ArrowBack)` with `BackNavButton(onClick = { showNotificationsScreen = false })`. Move horizontal `20.dp` padding off the outer `Column` onto the body cards/header label, giving the top header `Row` `Modifier.fillMaxWidth().padding(start = Spacing.sm, end = 20.dp)` and `horizontalArrangement = Arrangement.spacedBy(Spacing.xs)` so the `24.dp` arrow glyph aligns optically at `20.dp` (`8.dp + 12.dp` internal `IconButton` pad) with a `16.dp` gap to `"Notifications"`.
       - Remove unused `Icons.AutoMirrored.Rounded.ArrowBack` and `PillShape` imports if no longer referenced in `HomeScreen.kt`.
    4. In `OnboardingFlowScreen.kt`:
       - Remove `RabitarLogoHeader("Rabitar")` and its import.
       - Replace the top header `Box` (lines 195–207) with a compact `Row(modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.md, vertical = Spacing.xs), verticalAlignment = Alignment.CenterVertically)` containing only `BackNavButton(onClick = ::handleBack)` so the `24.dp` arrow glyph aligns cleanly with the `Spacing.xl` (`24.dp`) `LazyColumn` content margin (`12.dp + 12.dp = 24.dp`).
       - Remove unused `AppIconTile` and `Icons.AutoMirrored.Rounded.ArrowBack` imports.

    AVOID: Modifying `AnimatedSplashScreen.kt`, `OnboardingScreen.kt`, `ConnectGmailSheet.kt`'s `R ••• Gmail` connector visual, or `ProfileScreen.kt`'s Membership ID card `"R rabitar"` watermark because those are brand identity visuals, not the unwanted center top header pill.
    AVOID: Using negative `offset(x = (-12).dp)` on `IconButton` because negative offsets distort layout bounds; use `Spacing.sm` / `Spacing.md` outer bar padding instead.
    USE: `IconButton` with `Modifier.size(48.dp)` and `24.dp` `Icons.AutoMirrored.Rounded.ArrowBack` tinted `MaterialTheme.colorScheme.onBackground` for native ripple, high Light/Dark contrast, and >=48dp accessibility targets.
  </action>
  <verify>
    Run:
    - `git grep -n "RabitarLogoHeader" app/src/`
    - `git grep -n "Rabitar ›" app/src/`
    Both must return zero matches. Also inspect `HomeScreen.kt` and `OnboardingFlowScreen.kt` diffs to confirm `Search`/`Tune` remain intact and `ArrowBack` uses `BackNavButton`.
  </verify>
  <done>
    `BackNavButton` is defined in `DesignSystem.kt`, `RabitarLogoHeader` is deleted from `Components.kt`, zero `"Rabitar ›"` header badges exist in `app/src/`, and both `HomeScreen.kt` (Notifications) and `OnboardingFlowScreen.kt` render borderless `48.dp` `ArrowBack` navigation buttons.
  </done>
</task>

<task type="auto">
  <name>Balance SignUpScreen Provider step and replace remaining ArrowBack AppIconTiles</name>
  <files>
    app/src/main/java/com/rabitar/app/ui/screens/SignUpScreen.kt
    app/src/main/java/com/rabitar/app/ui/screens/AutoApplySheet.kt
    app/src/main/java/com/rabitar/app/ui/screens/TrackerScreen.kt
    app/src/main/java/com/rabitar/app/ui/screens/JobDetailScreen.kt
  </files>
  <action>
    Fix the top-heavy layout on `SignUpScreen`'s Provider step and convert all remaining `AppIconTile(ArrowBack)` buttons to `BackNavButton`.

    Steps:
    1. In `SignUpScreen.kt`:
       - Replace `AppIconTile(icon = Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", onClick = onBack)` inside `AuthTopBar` with `BackNavButton(onClick = onBack)`. Remove unused `AppIconTile` and `Icons.AutoMirrored.Rounded.ArrowBack` imports.
       - In the `method == null` (Provider step) branch, wrap the scrollable `Column` in `BoxWithConstraints(modifier = Modifier.fillMaxSize().background(colors.background).imePadding())` and set the inner `Column` to:
         - `modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight).padding(horizontal = Spacing.xl, vertical = Spacing.lg)`
         - `verticalArrangement = Arrangement.SpaceBetween`
         - Three direct children:
           1. `AuthTopBar(onBack = { if (selectedMethod == null) onBack() }, onSkip = handleSkip)`
           2. Middle hero `Column` (`Modifier.fillMaxWidth().padding(vertical = Spacing.xxl)`, `horizontalAlignment = Alignment.CenterHorizontally`, `verticalArrangement = Arrangement.spacedBy(Spacing.md)`) containing `RabitarBadge()` (icon-only `WorkOutline` circle — no `"R"` / `"Rabitar ›"` text) and `"Get started"`.
           3. Bottom provider button `Column` (`Modifier.fillMaxWidth().padding(bottom = Spacing.lg)`, `verticalArrangement = Arrangement.spacedBy(Spacing.md)`) containing `PrimaryButton("Continue with Google")`, the `"or"` divider row, `SecondaryButton("Continue with Phone")`, and `SecondaryButton("Continue with Email")`.
       - Leave the `method != null` (Complete profile) form top-anchored inside `verticalScroll(rememberScrollState())` with `AuthTopBar` still inside the scrollable `Column`.
    2. In `AutoApplySheet.kt`:
       - Replace the top bar `AppIconTile(ArrowBack)` with `BackNavButton(onClick = onDismiss)`.
       - Keep `AppIconTile` for the `Description` and `MailOutline` checklist icons (non-navigation).
       - Move `start = 20.dp, end = 20.dp` from the outer scrollable `Column` onto a content `Column` below the top bar (`padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)`), and give the top bar `Row` `Modifier.fillMaxWidth().padding(start = Spacing.sm, end = 20.dp)` with `horizontalArrangement = Arrangement.spacedBy(Spacing.xs)` so the `24.dp` arrow aligns cleanly with the content edge at `20.dp` while keeping all elements inside the same `verticalScroll` container for `AutoApplyPreviewTest`.
       - Remove unused `Icons.AutoMirrored.Rounded.ArrowBack` import.
    3. In `TrackerScreen.kt`:
       - In the 1-of-1 Quick Question sheet (lines 274–369), replace `AppIconTile(ArrowBack)` with `BackNavButton(onClick = { showQuickQuestion = false })`.
       - Keep `padding(vertical = 18.dp)` on the outer `Column`, give the top bar `Row` `padding(start = Spacing.sm, end = 20.dp)` (and `spacedBy(Spacing.xs)` on the left inner `Row`), and wrap the remaining siblings (`LinearProgressIndicator` through the bottom helper text) in `Column(modifier = Modifier.weight(1f).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(18.dp))` so `Spacer(modifier = Modifier.weight(1f))` keeps working cleanly and the arrow aligns flush at `20.dp`.
       - Remove unused `AppIconTile` and `Icons.AutoMirrored.Rounded.ArrowBack` imports.
    4. In `JobDetailScreen.kt`:
       - Replace the left `AppIconTile(ArrowBack)` with `BackNavButton(onClick = onBack)`. Keep the right `Bookmark` `AppIconTile`.
       - Adjust the top bar `Row` padding to `padding(start = Spacing.md, end = Spacing.lg, top = Spacing.md, bottom = Spacing.md)` so the `24.dp` arrow glyph aligns with the `Spacing.xl` (`24.dp`) card margin (`12.dp + 12.dp = 24.dp`).
       - Remove unused `Icons.AutoMirrored.Rounded.ArrowBack` import.

    AVOID: Placing `Spacer(Modifier.weight(1f))` inside a `verticalScroll` `Column` because `verticalScroll` provides `Constraints.Infinity` maxHeight and weighted children collapse to `0.dp`. Use `BoxWithConstraints` + `heightIn(min = maxHeight)` + `Arrangement.SpaceBetween` instead.
    AVOID: Moving `AuthTopBar` outside `verticalScroll` in `SignUpScreen.kt` because `OnboardingAuthFlowTest.signUp_stepTwoBack_returnsToAuthGate` calls `onNodeWithContentDescription("Back").performScrollTo().performClick()`, which crashes if the node lacks a scrollable ancestor.
    AVOID: Changing `Close` buttons or utility tiles in `FiltersScreen.kt`, `BatchJobsSheet.kt`, `ConnectGmailSheet.kt`, or `ProfileScreen.kt` — they have no `ArrowBack` buttons.
  </action>
  <verify>
    Run:
    - `git grep -n "ArrowBack" app/src/main/`
    Confirm only `DesignSystem.kt` defines/uses `Icons.AutoMirrored.Rounded.ArrowBack` (inside `BackNavButton`).
    - Check `SignUpScreen.kt` contains `BoxWithConstraints`, `heightIn(min = maxHeight)`, `Arrangement.SpaceBetween`, and `BackNavButton`, with zero `Modifier.weight(` inside the `verticalScroll` column.
  </verify>
  <done>
    `SignUpScreen` Provider step is visually balanced across small/large/1.5x font sizes with `AuthTopBar` remaining scroll-accessible, and `SignUpScreen`, `AutoApplySheet`, `TrackerScreen`, and `JobDetailScreen` all use borderless `48.dp` `BackNavButton` for back navigation while preserving utility/modal `AppIconTile`s.
  </done>
</task>

<task type="auto">
  <name>Audit remaining screens and run full unit, androidTest-compile, and debug build verification</name>
  <files>
    app/src/main/java/com/rabitar/app/ui/screens/FiltersScreen.kt
    app/src/main/java/com/rabitar/app/ui/screens/BatchJobsSheet.kt
    app/src/main/java/com/rabitar/app/ui/screens/ConnectGmailSheet.kt
    app/src/main/java/com/rabitar/app/ui/screens/ProfileScreen.kt
    app/src/androidTest/java/com/rabitar/app/OnboardingAuthFlowTest.kt
  </files>
  <action>
    Confirm zero missed `ArrowBack` pills or `"Rabitar ›"` header badges remain anywhere in the app, verify tests are compatible without unnecessary edits, and run the full build/test suite.

    Steps:
    1. Run `git grep -n "ArrowBack" app/src/main/` and confirm `DesignSystem.kt` (`BackNavButton`) is the sole usage; confirm `FiltersScreen.kt`, `BatchJobsSheet.kt`, `ConnectGmailSheet.kt`, and `ProfileScreen.kt` contain no `ArrowBack` usages or `"Rabitar ›"` pills.
    2. Run `git grep -n "RabitarLogoHeader\|Rabitar ›" app/src/` and confirm zero matches.
    3. Run `.\gradlew.bat testDebugUnitTest compileDebugAndroidTestKotlin assembleDebug`.
    4. If any compilation issue, unused-import warning caused by these edits, or test mismatch occurs (e.g., `OnboardingAuthFlowTest.kt`), fix only the minimal root cause and re-run `.\gradlew.bat testDebugUnitTest compileDebugAndroidTestKotlin assembleDebug`.

    AVOID: Weakening or deleting assertions in `OnboardingAuthFlowTest.kt`, `AutoApplyPreviewTest.kt`, or `SwipeDeckTest.kt`.
    USE: Exact Gradle wrapper invocation `.\gradlew.bat` on Windows.
  </action>
  <verify>
    `.\gradlew.bat testDebugUnitTest compileDebugAndroidTestKotlin assembleDebug` exits with code 0 and reports `BUILD SUCCESSFUL`.
  </verify>
  <done>
    All JVM unit tests pass, `androidTest` Kotlin sources compile cleanly, `assembleDebug` succeeds, `RabitarLogoHeader` / `"Rabitar ›"` have 0 matches in `app/src/`, and `ArrowBack` appears only in `DesignSystem.kt` (`BackNavButton`).
  </done>
</task>

## Must-Haves
After all tasks complete, verify:
- [ ] `SignUpScreen` Provider step centers `RabitarBadge` + `"Get started"` and anchors provider buttons comfortably in the thumb zone via `BoxWithConstraints` + `heightIn(min = maxHeight)` + `Arrangement.SpaceBetween` (no `Modifier.weight` inside `verticalScroll`, `AuthTopBar` still inside `verticalScroll`).
- [ ] `"R"` + `"Rabitar ›"` top center header badge is completely gone from `OnboardingFlowScreen.kt`, `HomeScreen.kt`, and `Components.kt` (`RabitarLogoHeader` removed), while `SplashScreen`, `OnboardingScreen`, `ConnectGmailSheet` connector illustration, and `ProfileScreen` ID card watermark stay intact.
- [ ] All 6 `ArrowBack` navigation buttons (`SignUpScreen`, `OnboardingFlowScreen`, `AutoApplySheet`, `TrackerScreen`, `HomeScreen` Notifications, `JobDetailScreen`) use borderless `48.dp` `BackNavButton` (`24.dp` icon, `onBackground` tint, zero pill/circle fill).
- [ ] Non-navigation `AppIconTile` usages (`Search`, `Tune`, `Bookmark`, `Close`, checklist icons, `PreferenceRow` icons) remain intact.
- [ ] `.\gradlew.bat testDebugUnitTest compileDebugAndroidTestKotlin assembleDebug` passes cleanly with zero errors.

## Success Criteria
- [ ] All 3 tasks verified passing
- [ ] All 5 must-haves confirmed
- [ ] Zero regressions in unit tests, `androidTest` compilation, or debug APK build
