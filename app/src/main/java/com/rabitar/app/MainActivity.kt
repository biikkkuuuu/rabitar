package com.rabitar.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rabitar.app.data.model.Job
import com.rabitar.app.data.repository.JobRepository
import com.rabitar.app.ui.components.MiniFillingProgressBar
import com.rabitar.app.ui.screens.*
import com.rabitar.app.ui.theme.RabitarDark
import com.rabitar.app.ui.theme.RabitarLime
import com.rabitar.app.ui.theme.RabitarTheme

private enum class RabitarTab(val icon: ImageVector, val label: String) {
    Home(Icons.Rounded.Home, "Home"),
    Applications(Icons.AutoMirrored.Rounded.Send, "Applications"),
    Referrals(Icons.Rounded.MailOutline, "Referrals"),
    Profile(Icons.Rounded.PersonOutline, "Profile")
}

private enum class EntryStage {
    Welcome,
    QuestionsAndResume,
    Main
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RabitarTheme(darkTheme = JobRepository.isDarkMode) {
                var entryStage by remember { mutableStateOf(EntryStage.Welcome) }
                var currentTab by remember { mutableStateOf(RabitarTab.Home) }
                var activeSheetJob by remember { mutableStateOf<Job?>(null) }
                var showBatchSheet by remember { mutableStateOf(false) }
                var showConnectGmail by remember { mutableStateOf(false) }

                AnimatedContent(
                    targetState = entryStage,
                    transitionSpec = {
                        (fadeIn(tween(280, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { it / 8 })
                            .togetherWith(
                                fadeOut(tween(200))
                            )
                    },
                    label = "entryStage"
                ) { stage ->
                    when (stage) {
                        EntryStage.Welcome -> {
                            OnboardingScreen(
                                onGetStarted = { entryStage = EntryStage.QuestionsAndResume }
                            )
                        }

                        EntryStage.QuestionsAndResume -> {
                            Box(modifier = Modifier.statusBarsPadding().navigationBarsPadding()) {
                                OnboardingFlowScreen(
                                    onFinished = { entryStage = EntryStage.Main }
                                )
                            }
                        }

                        EntryStage.Main -> {
                            val colors = MaterialTheme.colorScheme
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(colors.background)
                            ) {
                                Scaffold(
                                    containerColor = colors.background,
                                    bottomBar = {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.navigationBarsPadding()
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
                                                onSelectTab = { currentTab = it }
                                            )
                                        }
                                    }
                                ) { innerPadding ->
                                    AnimatedContent(
                                        targetState = currentTab,
                                        modifier = Modifier.padding(innerPadding),
                                        transitionSpec = {
                                            fadeIn(tween(220, easing = FastOutSlowInEasing))
                                                .togetherWith(fadeOut(tween(160)))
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
                                                onOpenConnectGmail = { showConnectGmail = true }
                                            )
                                            RabitarTab.Applications -> TrackerScreen(
                                                onOpenAutoApplyFirst = {
                                                    val first = JobRepository.jobs.firstOrNull()
                                                    if (first != null) {
                                                        JobRepository.startAutoApply(first)
                                                        activeSheetJob = first
                                                    }
                                                }
                                            )
                                            RabitarTab.Referrals -> ReferralsScreen()
                                            RabitarTab.Profile -> ProfileScreen(
                                                onOpenConnectGmail = { showConnectGmail = true }
                                            )
                                        }
                                    }
                                }

                                // Smooth slide-up overlays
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
                                            onDismiss = { showBatchSheet = false }
                                        )
                                    }
                                }

                                AnimatedVisibility(
                                    visible = showConnectGmail,
                                    enter = slideInVertically(tween(280, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(220)),
                                    exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(180))
                                ) {
                                    Box(modifier = Modifier.statusBarsPadding().navigationBarsPadding()) {
                                        ConnectGmailSheet(onDismiss = { showConnectGmail = false })
                                    }
                                }

                                AnimatedVisibility(
                                    visible = activeSheetJob != null,
                                    enter = slideInVertically(tween(280, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(220)),
                                    exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(180))
                                ) {
                                    activeSheetJob?.let { job ->
                                        AutoApplySheet(
                                            job = job,
                                            onDismiss = { activeSheetJob = null }
                                        )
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
    onSelectTab: (RabitarTab) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        shape = RoundedCornerShape(30.dp),
        color = colors.surface,
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, colors.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            RabitarTab.entries.forEach { tab ->
                val selected = tab == currentTab
                val showBadge = tab == RabitarTab.Applications && applicationsBadge > 0
                val pillBg by animateColorAsState(
                    targetValue = if (selected) RabitarLime else Color.Transparent,
                    animationSpec = tween(220, easing = FastOutSlowInEasing),
                    label = "pillBg"
                )
                val iconTint by animateColorAsState(
                    targetValue = if (selected) RabitarDark else colors.onSurfaceVariant,
                    animationSpec = tween(200),
                    label = "iconTint"
                )

                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelectTab(tab) }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Box {
                        Box(
                            modifier = Modifier
                                .size(width = 48.dp, height = 34.dp)
                                .clip(RoundedCornerShape(17.dp))
                                .background(pillBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = iconTint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        if (showBadge) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(17.dp)
                                    .clip(CircleShape)
                                    .background(RabitarDark),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = applicationsBadge.toString(),
                                    color = RabitarLime,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Text(
                        text = tab.label,
                        fontSize = 10.sp,
                        color = if (selected) colors.onSurface else colors.onSurfaceVariant,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }
    }
}
