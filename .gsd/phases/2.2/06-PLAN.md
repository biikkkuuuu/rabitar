---
phase: 2.2
plan: 06
wave: 3
depends_on: ["04", "05"]
files_modified:
  - app/src/main/java/com/rabitar/app/ui/components/DesignSystem.kt
  - app/src/main/java/com/rabitar/app/MainActivity.kt
  - app/src/main/java/com/rabitar/app/ui/screens/HomeScreen.kt
  - app/src/main/java/com/rabitar/app/ui/screens/BatchJobsSheet.kt
  - app/src/main/java/com/rabitar/app/ui/screens/TrackerScreen.kt
autonomous: true
gap_closure: false
must_haves:
  truths:
    - "When connectivity drops, a subtle OfflineStatusPill appears automatically in MainActivity and DataStateView transitions empty/failed feeds to UiLoadState.Offline without wiping cached local jobs."
    - "HomeScreen, BatchJobsSheet, and TrackerScreen all support Material 3 PullToRefreshBox pull-to-refresh wired to network connectivity refresh."
    - "BatchJobsSheet, TrackerScreen, and HomeScreen feed implement incremental pagination (visibleCount / loadMore()) with accessible >=48dp Load more footer controls."
    - "All new UI elements strictly follow DesignSystem.kt tokens (MaterialTheme.colorScheme, PillShape, CardShape, Spacing, >=48dp touch targets) with zero hardcoded hex colors."
  artifacts:
    - "app/src/main/java/com/rabitar/app/ui/components/DesignSystem.kt"
    - "app/src/main/java/com/rabitar/app/MainActivity.kt"
    - "app/src/main/java/com/rabitar/app/ui/screens/HomeScreen.kt"
    - "app/src/main/java/com/rabitar/app/ui/screens/BatchJobsSheet.kt"
    - "app/src/main/java/com/rabitar/app/ui/screens/TrackerScreen.kt"
  key_links:
    - "MainActivity collects MainViewModel.isOnline and passes it to HomeScreen (including AI chat), TrackerScreen, ReferralsScreen, and OfflineStatusPill"
    - "BatchJobsSheet and TrackerScreen reuse PaginationFooter and PullToRefreshBox"
---

# Plan 2.2.06: Offline Status Pill, Pull-to-Refresh & List Pagination UI

## Objective
Surface live network status with a minimal `OfflineStatusPill` and automatic `UiLoadState.Offline` wiring, and add Material 3 `PullToRefreshBox` plus incremental pagination (`visibleCount` / `loadMore()`) on `HomeScreen`, `BatchJobsSheet`, and `TrackerScreen`, strictly reusing `DesignSystem.kt` tokens.

## Design Token Note
Follow the live codebase's locked design system (`Theme.kt`, `Shape.kt` `CardShape = 18.dp`, `PillShape`, `Spacing.*`, `LatoFontFamily`, Light `#F5F4F0`/`#FFFFFF` & Dark `#151513`/`#1E1F1D`). Zero hardcoded hex colors, `>=48dp` interactive targets, minimal copy.

## Context
Load these files for context:
- `.agents/skills/ui-ux-designer/SKILL.md`
- `app/src/main/java/com/rabitar/app/ui/components/DesignSystem.kt`
- `app/src/main/java/com/rabitar/app/ui/viewmodel/MainViewModel.kt`
- `app/src/main/java/com/rabitar/app/MainActivity.kt`
- `app/src/main/java/com/rabitar/app/ui/screens/HomeScreen.kt`
- `app/src/main/java/com/rabitar/app/ui/screens/BatchJobsSheet.kt`
- `app/src/main/java/com/rabitar/app/ui/screens/TrackerScreen.kt`

## Tasks

<task type="auto">
  <name>Add OfflineStatusPill and PaginationFooter to DesignSystem.kt</name>
  <files>
    app/src/main/java/com/rabitar/app/ui/components/DesignSystem.kt
  </files>
  <action>
    Add two minimal, token-compliant reusable composables to `DesignSystem.kt`.

    Steps:
    1. `OfflineStatusPill(onRetry: (() -> Unit)? = null, modifier: Modifier = Modifier)`:
       - Uses `Surface(shape = PillShape, color = colors.surfaceVariant, border = BorderStroke(1.dp, colors.outline))`.
       - Inside: `Row` with `Icons.Rounded.CloudOff` (`16.dp`, `tint = colors.onSurfaceVariant`), `Text(stringResource(R.string.status_offline), style = MaterialTheme.typography.labelMedium, color = colors.onSurface)`, and if `onRetry != null`, concise `"Retry"` label (`color = colors.onSurface`) with `clickable { onRetry() }` and `defaultMinSize(minHeight = 48.dp)` (padding `horizontal = Spacing.lg, vertical = Spacing.xs`).
       - Add semantic `contentDescription` / clear spacing (`Spacing.sm`).
    2. `PaginationFooter(hasMore: Boolean, onLoadMore: () -> Unit, modifier: Modifier = Modifier)`:
       - Renders nothing when `!hasMore`.
       - When `hasMore`: renders `SecondaryButton(text = stringResource(R.string.action_load_more), onClick = onLoadMore, modifier = modifier)` (`>=48dp` height, `PillShape`).
    3. Keep existing `PrimaryButton`, `SecondaryButton`, `AppTextField`, `RabitarFilterChip`, `JobCard`, `BottomBar`, `JobCardSkeleton`, `ListRowSkeleton`, and `DataStateView` unchanged.

    AVOID: Hardcoding hex colors (always use `MaterialTheme.colorScheme`).
    AVOID: Verbose offline warning paragraphs or red alarm banners.
  </action>
  <verify>
    `.\gradlew.bat compileDebugKotlin` exits 0 with zero errors in `DesignSystem.kt`.
  </verify>
  <done>
    `OfflineStatusPill` and `PaginationFooter` exist in `DesignSystem.kt`, follow all spacing/shape/color tokens, and meet `>=48dp` touch target rules.
  </done>
</task>

<task type="auto">
  <name>Wire live isOnline pill, PullToRefreshBox, and pagination into MainActivity and HomeScreen</name>
  <files>
    app/src/main/java/com/rabitar/app/MainActivity.kt
    app/src/main/java/com/rabitar/app/ui/screens/HomeScreen.kt
  </files>
  <action>
    Connect `MainViewModel` + `NetworkMonitor` to `MainActivity` and add pull-to-refresh + deck pagination in `HomeScreen`.

    Steps:
    1. In `MainActivity.kt`:
       - Create `val mainViewModel = remember { MainViewModel(RabitarApp.instance.networkMonitor) }` and collect `val isOnline by mainViewModel.isOnline.collectAsState()`.
       - Add `var isRefreshing by remember { mutableStateOf(false) }` and `val scope = rememberCoroutineScope()`, with `fun handleRefresh()`: sets `isRefreshing = true`, calls `mainViewModel.refreshConnectivity()`, brief `delay(350L)` for smooth indicator settle, sets `isRefreshing = false`.
       - Inside `EntryStage.Main`, compute load states via `mainViewModel.resolveLoadState(isOnline = isOnline, hasItems = ...)`:
         - `HomeScreen`: `hasItems = JobRepository.jobs.isNotEmpty()`, pass `isOnline`, `isRefreshing`, `onRefresh = ::handleRefresh`, `uiLoadState`, `onRetry = ::handleRefresh`.
         - `TrackerScreen`: `hasItems = JobRepository.applications.isNotEmpty()`, pass `isRefreshing`, `onRefresh = ::handleRefresh`, `uiLoadState`, `onRetry = ::handleRefresh`.
         - `ReferralsScreen`: `hasItems = JobRepository.referrals.isNotEmpty()`, pass `uiLoadState`, `onRetry = ::handleRefresh`.
         - `BatchJobsSheet`: pass `isRefreshing`, `onRefresh = ::handleRefresh`, `uiLoadState = mainViewModel.resolveLoadState(isOnline, JobRepository.jobs.isNotEmpty())`, `onRetry = ::handleRefresh`.
       - Show a subtle animated `OfflineStatusPill(onRetry = ::handleRefresh)` centered below status bar inside `EntryStage.Main` using `AnimatedVisibility(visible = !isOnline, enter = fadeIn() + slideInVertically { -it }, exit = fadeOut() + slideOutVertically { -it })` with `statusBarsPadding().padding(top = Spacing.xs)` (non-blocking, above content without shifting bottom bar).
    2. In `HomeScreen.kt`:
       - Add optional parameters (with safe defaults so previews/tests compile without boilerplate):
         - `isOnline: Boolean = true`
         - `isRefreshing: Boolean = false`
         - `onRefresh: () -> Unit = {}`
         - `pageSize: Int = MainViewModel.DEFAULT_PAGE_SIZE`
       - Wrap the `LazyColumn` inside `@OptIn(ExperimentalMaterial3Api::class)` Material 3 `PullToRefreshBox(isRefreshing = isRefreshing, onRefresh = onRefresh, modifier = Modifier.weight(1f))`.
       - Add incremental pagination state for the active deck slice: `var visibleDeckCount by remember(pageSize) { mutableIntStateOf(pageSize) }`, `val visibleDeckJobs = jobs.take(visibleDeckCount)`. Automatically bump `visibleDeckCount += pageSize` in a `LaunchedEffect(jobs.size, visibleDeckJobs.size)` when `visibleDeckJobs.size <= 2 && jobs.size > visibleDeckCount`.
       - Pass `isOnline` into both `JobRepository.sendUserChat(inputText, scope, isOnline)` call sites (keyboard `onSend` and Send icon click).

    AVOID: Using deprecated Material 2 `pullRefresh` (Compose BoM `2024.12.01` includes stable Material 3 `PullToRefreshBox`).
    AVOID: Replacing existing cached job deck with `UiLoadState.Offline` while offline (keep cached jobs visible and show `OfflineStatusPill`).
  </action>
  <verify>
    `.\gradlew.bat compileDebugKotlin` exits 0 with zero errors in `MainActivity.kt` and `HomeScreen.kt`.
  </verify>
  <done>
    `MainActivity` shows `OfflineStatusPill` automatically when offline, routes `isOnline` + `UiLoadState` into all tabs, and `HomeScreen` supports `PullToRefreshBox`, deck pagination, and offline-aware AI chat.
  </done>
</task>

<task type="auto">
  <name>Add PullToRefreshBox and incremental pagination to BatchJobsSheet and TrackerScreen</name>
  <files>
    app/src/main/java/com/rabitar/app/ui/screens/BatchJobsSheet.kt
    app/src/main/java/com/rabitar/app/ui/screens/TrackerScreen.kt
  </files>
  <action>
    Add Material 3 pull-to-refresh and incremental pagination (`visibleCount` / `loadMore()`) to both list screens.

    Steps:
    1. In `BatchJobsSheet.kt`:
       - Add optional params with defaults: `isRefreshing: Boolean = false`, `onRefresh: () -> Unit = {}`, `uiLoadState: UiLoadState = UiLoadState.Content`, `onRetry: () -> Unit = {}`, `pageSize: Int = MainViewModel.DEFAULT_PAGE_SIZE`.
       - Track `var visibleCount by remember(pageSize) { mutableIntStateOf(pageSize) }`, `val visibleJobs = jobs.take(visibleCount)`, `val hasMore = visibleCount < jobs.size`.
       - Wrap `LazyColumn` in Material 3 `PullToRefreshBox(isRefreshing = isRefreshing, onRefresh = onRefresh, modifier = Modifier.weight(1f))`.
       - Use `rememberLazyListState()` and a `LaunchedEffect(listState, jobs.size, visibleCount)` with `snapshotFlow` to auto-load the next page (`visibleCount = (visibleCount + pageSize).coerceAtMost(jobs.size)`) when scrolled near the bottom.
       - Show `DataStateView(state = uiLoadState, onRetry = onRetry, loadingStyle = SkeletonStyle.ListRow)` when `uiLoadState != UiLoadState.Content`, else render `items(visibleJobs, key = { it.id })` plus `item { PaginationFooter(hasMore = hasMore, onLoadMore = { visibleCount = (visibleCount + pageSize).coerceAtMost(jobs.size) }) }`.
    2. In `TrackerScreen.kt`:
       - Add optional params with defaults: `isRefreshing: Boolean = false`, `onRefresh: () -> Unit = {}`, `pageSize: Int = MainViewModel.DEFAULT_PAGE_SIZE`.
       - Track `var visibleCount by remember(selectedSegment, pageSize) { mutableIntStateOf(pageSize) }`, `val pagedApps = visibleApps.take(visibleCount)`, `val hasMore = visibleCount < visibleApps.size`.
       - Wrap `LazyColumn` in Material 3 `PullToRefreshBox(isRefreshing = isRefreshing, onRefresh = onRefresh, modifier = Modifier.fillMaxSize())`.
       - Auto-increment via `snapshotFlow` near bottom AND render `item { PaginationFooter(hasMore = hasMore, onLoadMore = { visibleCount = (visibleCount + pageSize).coerceAtMost(visibleApps.size) }) }` after the list items.

    AVOID: Forgetting to reset `visibleCount` when switching `selectedSegment` in `TrackerScreen`.
    AVOID: Putting `TrackerScreen`'s `showQuickQuestion` overlay inside `PullToRefreshBox` (keep it outside so pulling in the form doesn't trigger refresh).
    AVOID: Removing the sticky bottom dual CTA bar in `BatchJobsSheet` (keep `contentPadding = PaddingValues(bottom = 140.dp)` so footer button clears it cleanly).
  </action>
  <verify>
    `.\gradlew.bat compileDebugKotlin` exits 0 with zero errors in `BatchJobsSheet.kt` and `TrackerScreen.kt`.
  </verify>
  <done>
    Both `BatchJobsSheet` and `TrackerScreen` support `PullToRefreshBox` and incremental pagination (`visibleCount`, auto-load on scroll, and `PaginationFooter` button) using `DesignSystem.kt` tokens.
  </done>
</task>

## Must-Haves
After all tasks complete, verify:
- [ ] `OfflineStatusPill` and `PaginationFooter` exist in `DesignSystem.kt` with zero hardcoded hex colors
- [ ] `MainActivity` collects `NetworkMonitor.isOnline` and displays `OfflineStatusPill` automatically when offline
- [ ] `HomeScreen`, `BatchJobsSheet`, and `TrackerScreen` use Material 3 `PullToRefreshBox` and incremental pagination (`visibleCount` / `loadMore`)
- [ ] `.\gradlew.bat assembleDebug` compiles and packages cleanly

## Success Criteria
- [ ] All tasks verified passing
- [ ] Must-haves confirmed
- [ ] No regressions in unit tests
