package com.rabitar.app

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.annotation.DrawableRes
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.rabitar.app.data.model.Job
import com.rabitar.app.data.repository.JobRepository
import com.rabitar.app.navigation.RabitarRoutes
import com.rabitar.app.ui.components.MiniFillingProgressBar
import com.rabitar.app.ui.components.OfflineStatusPill
import com.rabitar.app.ui.components.UiLoadState
import com.rabitar.app.ui.screens.*
import com.rabitar.app.ui.theme.RabitarDark
import com.rabitar.app.ui.theme.RabitarLime
import com.rabitar.app.ui.theme.RabitarTheme
import com.rabitar.app.ui.theme.RabitarTokens
import com.rabitar.app.ui.theme.Spacing
import com.rabitar.app.ui.viewmodel.MainViewModel
import com.rabitar.app.ui.viewmodel.ThemeViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class RabitarTab(@DrawableRes val iconRes: Int, val label: String) {
    Home(R.drawable.ic_nav_home, "Home"),
    Applications(R.drawable.ic_nav_applications, "Applications"),
    Referrals(R.drawable.ic_nav_referrals, "Referrals"),
    Profile(R.drawable.ic_nav_profile, "Profile")
}

private enum class EntryStage {
    Splash,
    Welcome,
    SignUp,
    QuestionsAndResume,
    Main
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val themeViewModel = remember { ThemeViewModel() }
            val isDark by themeViewModel.isDarkTheme.collectAsState()
            val mainViewModel = remember { MainViewModel(RabitarApp.instance.networkMonitor) }
            val isOnline by mainViewModel.isOnline.collectAsState()
            var isRefreshing by remember { mutableStateOf(false) }
            val scope = rememberCoroutineScope()
            var entryStage by remember { mutableStateOf(EntryStage.Splash) }

            DisposableEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    }
                )
                onDispose {}
            }
            RabitarTheme(darkTheme = isDark) {
                var currentTab by remember { mutableStateOf(RabitarTab.Home) }
                var activeSheetJob by remember { mutableStateOf<Job?>(null) }
                var showBatchSheet by remember { mutableStateOf(false) }
                var showConnectGmail by remember { mutableStateOf(false) }
                var jobFilters by remember { mutableStateOf(JobFilters()) }
                var showFiltersSheet by remember { mutableStateOf(false) }
                var detailJobId by remember { mutableStateOf<String?>(null) }
                val detailJob = detailJobId?.let { id -> JobRepository.jobs.firstOrNull { it.id == id } }

                data class BackendFilterParams(
                    val region: String?,
                    val jobType: String?,
                    val perk: String?,
                    val workType: String?,
                    val query: String?,
                    val cvFormat: String?
                )

                fun resolveFilterParams(f: JobFilters) = BackendFilterParams(
                    region = f.region.takeIf { it != "All" },
                    jobType = f.jobType.takeIf { it != "All" },
                    perk = f.perk.takeIf { it != "All" },
                    workType = JobRepository.userProfile.workType.takeIf {
                        it.isNotBlank() && it != "Both"
                    },
                    query = f.search.trim().takeIf { it.isNotEmpty() },
                    cvFormat = f.cvFormat.takeIf { it != "All" }
                )

                fun handleRefresh() {
                    if (isRefreshing) return
                    scope.launch {
                        isRefreshing = true
                        try {
                            val onlineNow = mainViewModel.refreshConnectivity()
                            if (onlineNow) {
                                val fp = resolveFilterParams(jobFilters)
                                JobRepository.bootstrapBackendData(
                                    isOnline = true,
                                    region = fp.region,
                                    jobType = fp.jobType,
                                    perk = fp.perk,
                                    workType = fp.workType,
                                    query = fp.query,
                                    cvFormat = fp.cvFormat,
                                    syncRemote = false
                                )
                            }
                            delay(250L)
                        } finally {
                            isRefreshing = false
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    AnimatedContent(
                        targetState = entryStage,
                        transitionSpec = {
                            fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                        },
                        label = "entryStage"
                    ) { stage ->
                        when (stage) {
                            EntryStage.Splash -> {
                                AnimatedSplashScreen(
                                    onFinished = {
                                        entryStage = if (JobRepository.hasCompletedOrSkippedOnboarding) {
                                            EntryStage.Main
                                        } else {
                                            EntryStage.SignUp
                                        }
                                    }
                                )
                            }

                            EntryStage.Welcome -> {
                                SignUpScreen(
                                    onBack = {},
                                    onSignUpSuccess = { fullName, email, phone ->
                                        if (fullName.isNotBlank() || email.isNotBlank() || phone.isNotBlank()) {
                                            JobRepository.userProfile = JobRepository.userProfile.copy(
                                                name = fullName.ifBlank { JobRepository.userProfile.name },
                                                email = email.ifBlank { JobRepository.userProfile.email },
                                                phone = phone.ifBlank { JobRepository.userProfile.phone }
                                            )
                                        }
                                        scope.launch {
                                            JobRepository.authenticateWithDevAccount(
                                                email = JobRepository.userProfile.email,
                                                name = JobRepository.userProfile.name
                                            )
                                        }
                                        entryStage = EntryStage.QuestionsAndResume
                                    },
                                    onSkip = {
                                        JobRepository.skipOnboarding()
                                        entryStage = EntryStage.Main
                                    }
                                )
                            }

                            EntryStage.SignUp -> {
                                SignUpScreen(
                                    onBack = {},
                                    onSignUpSuccess = { fullName, email, phone ->
                                        if (fullName.isNotBlank() || email.isNotBlank() || phone.isNotBlank()) {
                                            JobRepository.userProfile = JobRepository.userProfile.copy(
                                                name = fullName.ifBlank { JobRepository.userProfile.name },
                                                email = email.ifBlank { JobRepository.userProfile.email },
                                                phone = phone.ifBlank { JobRepository.userProfile.phone }
                                            )
                                        }
                                        scope.launch {
                                            JobRepository.authenticateWithDevAccount(
                                                email = JobRepository.userProfile.email,
                                                name = JobRepository.userProfile.name
                                            )
                                        }
                                        entryStage = EntryStage.QuestionsAndResume
                                    },
                                    onSkip = {
                                        JobRepository.skipOnboarding()
                                        entryStage = EntryStage.Main
                                    }
                                )
                            }

                            EntryStage.QuestionsAndResume -> {
                                OnboardingFlowScreen(
                                    onFinished = {
                                        JobRepository.markOnboardingDone()
                                        entryStage = EntryStage.Main
                                    },
                                    onBack = { entryStage = EntryStage.SignUp },
                                    onSkip = {
                                        JobRepository.skipOnboarding()
                                        entryStage = EntryStage.Main
                                    }
                                )
                            }

                            EntryStage.Main -> {
                                val fp = resolveFilterParams(jobFilters)
                                LaunchedEffect(isOnline, jobFilters) {
                                    if (isOnline) {
                                        JobRepository.bootstrapBackendData(
                                            isOnline = true,
                                            region = fp.region,
                                            jobType = fp.jobType,
                                            perk = fp.perk,
                                            workType = fp.workType,
                                            query = fp.query,
                                            cvFormat = fp.cvFormat,
                                            syncRemote = false
                                        )
                                    }
                                }
                                val colors = MaterialTheme.colorScheme
                                val homeLoadState = mainViewModel.resolveLoadState(
                                    isOnline = isOnline,
                                    hasItems = JobRepository.jobs.isNotEmpty(),
                                    isLoading = JobRepository.isSyncingJobs && JobRepository.jobs.isEmpty()
                                )
                                val trackerLoadState = UiLoadState.Content
                                val referralsLoadState = UiLoadState.Content
                                val batchLoadState = mainViewModel.resolveLoadState(
                                    isOnline = isOnline,
                                    hasItems = JobRepository.jobs.isNotEmpty(),
                                    isLoading = JobRepository.isSyncingJobs && JobRepository.jobs.isEmpty()
                                )
                                val hasOpenOverlay = showBatchSheet ||
                                    showConnectGmail ||
                                    activeSheetJob != null ||
                                    showFiltersSheet ||
                                    detailJob != null
                                val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
                                val navController = rememberNavController()
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(colors.background)
                                ) {
                                    NavHost(
                                        navController = navController,
                                        startDestination = RabitarRoutes.MAIN_TABS,
                                        modifier = Modifier.fillMaxSize(),
                                        enterTransition = {
                                            slideInHorizontally(
                                                animationSpec = tween(260, easing = FastOutSlowInEasing),
                                                initialOffsetX = { it }
                                            ) + fadeIn(tween(200))
                                        },
                                        exitTransition = {
                                            slideOutHorizontally(
                                                animationSpec = tween(240, easing = FastOutSlowInEasing),
                                                targetOffsetX = { -it / 4 }
                                            ) + fadeOut(tween(180))
                                        },
                                        popEnterTransition = {
                                            slideInHorizontally(
                                                animationSpec = tween(240, easing = FastOutSlowInEasing),
                                                initialOffsetX = { -it / 4 }
                                            ) + fadeIn(tween(200))
                                        },
                                        popExitTransition = {
                                            slideOutHorizontally(
                                                animationSpec = tween(260, easing = FastOutSlowInEasing),
                                                targetOffsetX = { it }
                                            ) + fadeOut(tween(180))
                                        }
                                    ) {
                                        composable(RabitarRoutes.MAIN_TABS) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(colors.background)
                                            ) {
                                                BackHandler(enabled = currentTab != RabitarTab.Home && !hasOpenOverlay) {
                                                    currentTab = RabitarTab.Home
                                                }
                                                AnimatedContent(
                                                    targetState = currentTab,
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .statusBarsPadding(),
                                                    transitionSpec = {
                                                        val forward = targetState.ordinal > initialState.ordinal
                                                        val enterOffset = { fullWidth: Int -> if (forward) fullWidth / 4 else -fullWidth / 4 }
                                                        val exitOffset = { fullWidth: Int -> if (forward) -fullWidth / 5 else fullWidth / 5 }
                                                        (slideInHorizontally(
                                                            animationSpec = tween(260, easing = FastOutSlowInEasing),
                                                            initialOffsetX = enterOffset
                                                        ) + fadeIn(tween(220)))
                                                            .togetherWith(
                                                                slideOutHorizontally(
                                                                    animationSpec = tween(220, easing = FastOutSlowInEasing),
                                                                    targetOffsetX = exitOffset
                                                                ) + fadeOut(tween(160))
                                                            )
                                                    },
                                                    label = "tabContent"
                                                ) { tab ->
                                                    when (tab) {
                                                        RabitarTab.Home -> HomeScreen(
                                                            onOpenAutoApply = { job ->
                                                                JobRepository.startAutoApply(job)
                                                                activeSheetJob = job
                                                            },
                                                            onOpenReferrals = { currentTab = RabitarTab.Referrals },
                                                            onOpenBatchJobs = { showBatchSheet = true },
                                                            onOpenJobDetail = { job -> detailJobId = job.id },
                                                            onOpenConnectGmail = { showConnectGmail = true },
                                                            onOpenChatSettings = {
                                                                navController.navigate(RabitarRoutes.SETTINGS_CHAT) {
                                                                    launchSingleTop = true
                                                                }
                                                            },
                                                            filters = jobFilters,
                                                            onFiltersChange = { jobFilters = it },
                                                            onOpenFilters = { showFiltersSheet = true },
                                                            isOnline = isOnline,
                                                            isRefreshing = isRefreshing,
                                                            onRefresh = ::handleRefresh,
                                                            uiLoadState = homeLoadState,
                                                            onRetry = ::handleRefresh
                                                        )
                                                        RabitarTab.Applications -> TrackerScreen(
                                                            onOpenAutoApplyFirst = {
                                                                val first = JobRepository.jobs.firstOrNull()
                                                                if (first != null) {
                                                                    JobRepository.startAutoApply(first)
                                                                    activeSheetJob = first
                                                                }
                                                            },
                                                            onOpenApplication = { appId ->
                                                                navController.navigate(RabitarRoutes.applicationDetail(appId)) {
                                                                    launchSingleTop = true
                                                                }
                                                            },
                                                            isRefreshing = isRefreshing,
                                                            onRefresh = ::handleRefresh,
                                                            uiLoadState = trackerLoadState,
                                                            onRetry = ::handleRefresh
                                                        )
                                                        RabitarTab.Referrals -> ReferralsScreen(
                                                            onBrowseJobs = { currentTab = RabitarTab.Home },
                                                            uiLoadState = referralsLoadState,
                                                            onRetry = ::handleRefresh
                                                        )
                                                        RabitarTab.Profile -> ProfileScreen(
                                                            isDarkTheme = isDark,
                                                            onThemeChange = { themeViewModel.setDarkMode(it) },
                                                            onOpenApplications = { currentTab = RabitarTab.Applications },
                                                            onNavigateToSetting = { route ->
                                                                navController.navigate(route) {
                                                                    launchSingleTop = true
                                                                }
                                                            }
                                                        )
                                                    }
                                                }

                                                // Floating Bottom Navigation (visible ONLY on main/tabs, completely hidden on settings/* routes)
                                                AnimatedVisibility(
                                                    visible = !isImeVisible,
                                                    enter = fadeIn(tween(180)) + slideInVertically { it / 2 },
                                                    exit = fadeOut(tween(140)) + slideOutVertically { it / 2 },
                                                    modifier = Modifier.align(Alignment.BottomCenter)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .background(
                                                                Brush.verticalGradient(
                                                                    colors = listOf(
                                                                        Color.Transparent,
                                                                        colors.background.copy(alpha = 0.88f),
                                                                        colors.background
                                                                    )
                                                                )
                                                            )
                                                            .navigationBarsPadding()
                                                            .padding(top = 14.dp)
                                                    ) {
                                                        Column(
                                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                                            modifier = Modifier.fillMaxWidth()
                                                        ) {
                                                            val fillingApp = JobRepository.activeFillingApp
                                                            AnimatedVisibility(
                                                                visible = fillingApp != null && activeSheetJob == null,
                                                                enter = fadeIn(tween(220)) + slideInVertically { it / 2 },
                                                                exit = fadeOut(tween(180)) + slideOutVertically { it / 2 }
                                                            ) {
                                                                fillingApp?.let { app ->
                                                                    MiniFillingProgressBar(
                                                                        app = app,
                                                                        onClick = {
                                                                            val target = JobRepository.jobs.firstOrNull {
                                                                                it.id == app.jobId
                                                                            }
                                                                            if (target != null) {
                                                                                activeSheetJob = target
                                                                            }
                                                                        }
                                                                    )
                                                                }
                                                            }
                                                            RabitarBottomBar(
                                                                currentTab = currentTab,
                                                                applicationsBadge = JobRepository.activeBadgeCount,
                                                                referralsBadge = JobRepository.referrals.count { !it.isSent },
                                                                onSelectTab = { currentTab = it }
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        composable(RabitarRoutes.SETTINGS_PROFILE) {
                                            ProfilePreferencesScreen(
                                                onBack = { navController.popBackStack() },
                                                onNavigateTo = { route ->
                                                    navController.navigate(route) { launchSingleTop = true }
                                                }
                                            )
                                        }
                                        composable(RabitarRoutes.SETTINGS_VISIBILITY) {
                                            RecruiterVisibilityScreen(onBack = { navController.popBackStack() })
                                        }
                                        composable(RabitarRoutes.SETTINGS_AUTO_APPLY) {
                                            AutoApplySettingsScreen(
                                                onBack = { navController.popBackStack() },
                                                onNavigateTo = { route ->
                                                    navController.navigate(route) { launchSingleTop = true }
                                                }
                                            )
                                        }
                                        composable(RabitarRoutes.SETTINGS_WHATSAPP) {
                                            WhatsAppSettingsScreen(onBack = { navController.popBackStack() })
                                        }
                                        composable(RabitarRoutes.SETTINGS_NOTIFICATIONS) {
                                            NotificationsSettingsScreen(onBack = { navController.popBackStack() })
                                        }
                                        composable(RabitarRoutes.SETTINGS_CHAT) {
                                            ChatSettingsScreen(
                                                onBack = { navController.popBackStack() },
                                                onOpenNotifications = {
                                                    navController.navigate(RabitarRoutes.SETTINGS_NOTIFICATIONS) {
                                                        launchSingleTop = true
                                                    }
                                                }
                                            )
                                        }
                                        composable(RabitarRoutes.APPLICATION_DETAIL) { backStackEntry ->
                                            val appId = backStackEntry.arguments?.getString("appId").orEmpty()
                                            ApplicationDetailScreen(
                                                applicationId = appId,
                                                onBack = { navController.popBackStack() },
                                                onOpenAutoApply = { targetJobId ->
                                                    val targetJob = JobRepository.jobs.firstOrNull { it.id == targetJobId }
                                                    if (targetJob != null) {
                                                        navController.popBackStack()
                                                        activeSheetJob = targetJob
                                                    }
                                                }
                                            )
                                        }
                                        composable(RabitarRoutes.SETTINGS_SUPPORT) {
                                            SupportSettingsScreen(
                                                onBack = { navController.popBackStack() },
                                                onNavigateTo = { route ->
                                                    navController.navigate(route) { launchSingleTop = true }
                                                }
                                            )
                                        }
                                        composable(RabitarRoutes.SETTINGS_SUPPORT_BUG) {
                                            ReportBugScreen(onBack = { navController.popBackStack() })
                                        }
                                        composable(RabitarRoutes.SETTINGS_SUPPORT_FEEDBACK) {
                                            FeedbackScreen(onBack = { navController.popBackStack() })
                                        }
                                        composable(RabitarRoutes.SETTINGS_ACCOUNT) {
                                            AccountSettingsScreen(
                                                onBack = { navController.popBackStack() },
                                                onSignedOut = {
                                                    themeViewModel.syncFromRepository()
                                                    currentTab = RabitarTab.Home
                                                    entryStage = EntryStage.SignUp
                                                }
                                            )
                                        }
                                    }

                                    // Smooth slide-up overlays (BackHandlers registered in strict LIFO z-order)
                                    BackHandler(enabled = showBatchSheet) { showBatchSheet = false }
                                    AnimatedVisibility(
                                        visible = showBatchSheet,
                                        enter = slideInVertically(tween(280, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(220)),
                                        exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(180))
                                    ) {
                                        Box(modifier = Modifier.statusBarsPadding().navigationBarsPadding()) {
                                            BatchJobsSheet(
                                                onAutoApplyJob = { job ->
                                                    showBatchSheet = false
                                                    JobRepository.startAutoApply(job)
                                                    activeSheetJob = job
                                                },
                                                onAutoApplyAll = {
                                                    JobRepository.jobs.forEach { JobRepository.applyToJob(it) }
                                                    showBatchSheet = false
                                                    currentTab = RabitarTab.Applications
                                                },
                                                onGetReferrals = {
                                                    showBatchSheet = false
                                                    currentTab = RabitarTab.Referrals
                                                },
                                                onDismiss = { showBatchSheet = false },
                                                onOpenJobDetail = { job -> detailJobId = job.id },
                                                isRefreshing = isRefreshing,
                                                onRefresh = ::handleRefresh,
                                                uiLoadState = batchLoadState,
                                                onRetry = ::handleRefresh
                                            )
                                        }
                                    }

                                    BackHandler(enabled = showConnectGmail) { showConnectGmail = false }
                                    AnimatedVisibility(
                                        visible = showConnectGmail,
                                        enter = slideInVertically(tween(280, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(220)),
                                        exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(180))
                                    ) {
                                        Box(modifier = Modifier.statusBarsPadding().navigationBarsPadding()) {
                                            ConnectGmailSheet(onDismiss = { showConnectGmail = false })
                                        }
                                    }

                                    BackHandler(enabled = activeSheetJob != null) { activeSheetJob = null }
                                    AnimatedVisibility(
                                        visible = activeSheetJob != null,
                                        enter = slideInVertically(tween(280, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(220)),
                                        exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(180))
                                    ) {
                                        activeSheetJob?.let { job ->
                                            AutoApplySheet(
                                                job = job,
                                                onConnectGmail = { showConnectGmail = true },
                                                onDismiss = { activeSheetJob = null }
                                            )
                                        }
                                    }

                                    BackHandler(enabled = showFiltersSheet) { showFiltersSheet = false }
                                    AnimatedVisibility(
                                        visible = showFiltersSheet,
                                        enter = slideInVertically(tween(280, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(220)),
                                        exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(180))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(colors.background)
                                                .statusBarsPadding()
                                                .navigationBarsPadding()
                                        ) {
                                            FiltersScreen(
                                                initialFilters = jobFilters,
                                                countMatching = { draft ->
                                                    JobRepository.activeDeckJobs.count { draft.matches(it) }
                                                },
                                                onApply = { applied ->
                                                    jobFilters = applied
                                                    showFiltersSheet = false
                                                },
                                                onDismiss = { showFiltersSheet = false }
                                            )
                                        }
                                    }

                                    BackHandler(enabled = detailJob != null) { detailJobId = null }
                                    AnimatedVisibility(
                                        visible = detailJob != null,
                                        enter = slideInVertically(tween(280, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(220)),
                                        exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(180))
                                    ) {
                                        detailJob?.let { job ->
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(colors.background)
                                                    .statusBarsPadding()
                                                    .navigationBarsPadding()
                                            ) {
                                                JobDetailScreen(
                                                    job = job,
                                                    onBack = { detailJobId = null },
                                                    onAutoApply = { selected ->
                                                        detailJobId = null
                                                        showBatchSheet = false
                                                        JobRepository.startAutoApply(selected)
                                                        activeSheetJob = selected
                                                    },
                                                    onToggleSave = { id -> JobRepository.toggleSave(id) },
                                                    onReferral = {
                                                        detailJobId = null
                                                        showBatchSheet = false
                                                        JobRepository.generateOutreachForJob(job, scope)
                                                        currentTab = RabitarTab.Referrals
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    // Non-blocking live offline indicator
                                    AnimatedVisibility(
                                        visible = !isOnline,
                                        enter = fadeIn(tween(200)) + slideInVertically { -it },
                                        exit = fadeOut(tween(180)) + slideOutVertically { -it },
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .statusBarsPadding()
                                            .padding(horizontal = Spacing.lg, vertical = Spacing.xs)
                                    ) {
                                        OfflineStatusPill(onRetry = ::handleRefresh)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RabitarBottomBar(
    currentTab: RabitarTab,
    applicationsBadge: Int,
    referralsBadge: Int,
    onSelectTab: (RabitarTab) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val pillBg = RabitarTokens.segmentedActivePillBg

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        shape = RoundedCornerShape(30.dp),
        color = colors.surface,
        shadowElevation = 0.dp
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(5.dp)
        ) {
            val tabCount = RabitarTab.entries.size
            val slotWidth = maxWidth / tabCount
            val indicatorOffset by animateDpAsState(
                targetValue = slotWidth * currentTab.ordinal,
                animationSpec = spring(
                    dampingRatio = 0.85f,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "navPillSlide"
            )

            // Borderless sliding tonal pill
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(slotWidth)
                    .height(54.dp)
                    .clip(RoundedCornerShape(25.dp))
                    .background(pillBg)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RabitarTab.entries.forEach { tab ->
                    val selected = tab == currentTab
                    val badgeCount = when (tab) {
                        RabitarTab.Applications -> applicationsBadge
                        RabitarTab.Referrals -> referralsBadge
                        else -> 0
                    }
                    val showBadge = badgeCount > 0
                    val contentTint by animateColorAsState(
                        targetValue = if (selected) colors.onSurface else colors.onSurfaceVariant,
                        animationSpec = tween(160),
                        label = "contentTint"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(29.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onSelectTab(tab) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(tab.iconRes),
                                contentDescription = tab.label,
                                tint = contentTint,
                                modifier = Modifier.size(20.dp)
                            )
                            if (showBadge) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 8.dp, y = (-5).dp)
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(colors.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = badgeCount.toString(),
                                        color = colors.onPrimary,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            fontSize = 10.sp,
                            color = contentTint,
                            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
