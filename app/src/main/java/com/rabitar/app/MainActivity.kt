package com.rabitar.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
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
import com.rabitar.app.ui.theme.*

private enum class RabitarTab(val icon: ImageVector, val label: String) {
    Home(Icons.Rounded.Home, "Home"),
    Applications(Icons.Rounded.Send, "Applications"),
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
            RabitarTheme {
                var entryStage by remember { mutableStateOf(EntryStage.Welcome) }
                var currentTab by remember { mutableStateOf(RabitarTab.Home) }
                var activeSheetJob by remember { mutableStateOf<Job?>(null) }

                when (entryStage) {
                    EntryStage.Welcome -> {
                        OnboardingScreen(
                            onGetStarted = { entryStage = EntryStage.QuestionsAndResume }
                        )
                    }

                    EntryStage.QuestionsAndResume -> {
                        OnboardingFlowScreen(
                            onFinished = { entryStage = EntryStage.Main }
                        )
                    }

                    EntryStage.Main -> {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Scaffold(
                                containerColor = RabitarBackground,
                                bottomBar = {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.navigationBarsPadding()
                                    ) {
                                        val fillingApp = JobRepository.activeFillingApp
                                        if (fillingApp != null && activeSheetJob == null) {
                                            MiniFillingProgressBar(
                                                app = fillingApp,
                                                onClick = {
                                                    val target = JobRepository.jobs.firstOrNull {
                                                        it.id == fillingApp.jobId
                                                    }
                                                    if (target != null) {
                                                        activeSheetJob = target
                                                    }
                                                }
                                            )
                                        }
                                        RabitarBottomBar(
                                            currentTab = currentTab,
                                            applicationsBadge = JobRepository.activeBadgeCount,
                                            onSelectTab = { currentTab = it }
                                        )
                                    }
                                }
                            ) { innerPadding ->
                                Box(modifier = Modifier.padding(innerPadding)) {
                                    when (currentTab) {
                                        RabitarTab.Home -> HomeScreen(
                                            onOpenAutoApply = { job ->
                                                JobRepository.startAutoApply(job)
                                                activeSheetJob = job
                                            },
                                            onOpenReferrals = { currentTab = RabitarTab.Referrals }
                                        )
                                        RabitarTab.Applications -> TrackerScreen()
                                        RabitarTab.Referrals -> ReferralsScreen()
                                        RabitarTab.Profile -> ProfileScreen()
                                    }
                                }
                            }

                            // Live Auto-Apply Sheet Overlay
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

@Composable
private fun RabitarBottomBar(
    currentTab: RabitarTab,
    applicationsBadge: Int,
    onSelectTab: (RabitarTab) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(32.dp))
            .background(RabitarSurface)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        RabitarTab.entries.forEach { tab ->
            val selected = tab == currentTab
            val showBadge = tab == RabitarTab.Applications && applicationsBadge > 0

            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onSelectTab(tab) }
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (selected) RabitarLime else Color.Transparent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = if (selected) RabitarDark else RabitarTextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    if (showBadge) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(18.dp)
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
                    color = if (selected) RabitarDark else RabitarTextSecondary,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }
    }
}
