package com.rabitar.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rabitar.app.data.repository.JobRepository
import com.rabitar.app.ui.theme.RabitarDark
import com.rabitar.app.ui.theme.RabitarLime

@Composable
fun TrackerScreen(onOpenAutoApplyFirst: () -> Unit = {}) {
    val colors = MaterialTheme.colorScheme
    var selectedSegment by remember { mutableIntStateOf(1) } // 0=Ready, 1=In progress, 2=Sent
    var showQuickQuestion by remember { mutableStateOf(false) }
    var mobileInput by remember { mutableStateOf(JobRepository.userProfile.phone) }

    val apps = JobRepository.applications
    val readyApps = apps.filter { it.stage == "Ready" }
    val inProgressApps = apps.filter { it.stage == "Filling" || it.stage == "Interview" || it.stage == "Task" }
    val sentApps = apps.filter { it.stage == "Applied" || it.stage == "Offer" }

    val visibleApps = when (selectedSegment) {
        0 -> readyApps
        1 -> inProgressApps
        else -> sentApps
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 18.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header: Applications  Inbox
        item {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Applications",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.onBackground
                )
                Text(
                    text = "Inbox",
                    color = colors.onSurfaceVariant,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
        }

        // Hero "Needs you" card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline)
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(72.dp)
                            .background(if (JobRepository.isDarkMode) androidx.compose.ui.graphics.Color(0xFF262724) else androidx.compose.ui.graphics.Color(0xFFE6E7E2))
                            .padding(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surface)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("Needs you", color = colors.onSurface, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "1 question for you",
                            color = colors.onSurface,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                        Text(
                            text = "Answer once and Rabitar sends the application that is waiting on it.",
                            color = colors.onSurfaceVariant,
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Celer Commerce",
                                color = colors.onSurface,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(colors.primary)
                                    .clickable { showQuickQuestion = true }
                                    .padding(horizontal = 20.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    text = "Answer",
                                    color = colors.onPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Segmented tabs
        item {
            val segments = listOf(
                "Ready to send ${readyApps.size}",
                "In progress ${inProgressApps.size}",
                "Sent ${sentApps.size}"
            )
            val isDark = JobRepository.isDarkMode
            val trackBg = if (isDark) colors.surface else colors.surfaceVariant
            val activePillBg = if (isDark) androidx.compose.ui.graphics.Color(0xFF333531) else colors.surface
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(trackBg)
                    .border(1.dp, colors.outline, RoundedCornerShape(18.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                segments.forEachIndexed { index, label ->
                    val selected = selectedSegment == index
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) activePillBg else androidx.compose.ui.graphics.Color.Transparent)
                            .clickable { selectedSegment = index }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (selected) colors.onSurface else colors.onSurfaceVariant,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        if (visibleApps.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.outline, RoundedCornerShape(20.dp))
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Nothing ready to send",
                        color = colors.onSurface,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "Emails land here when Rabitar finishes preparing them.",
                        color = colors.onSurfaceVariant,
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            items(visibleApps, key = { it.id }) { app ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.outline, RoundedCornerShape(18.dp))
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(app.jobTitle, color = colors.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        Text("${app.company} · ${app.date} · ${app.cvVersionTag}", color = colors.onSurfaceVariant, fontSize = 12.sp)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (app.stage == "Filling") RabitarLime else colors.surfaceVariant)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = if (app.stage == "Filling") "${app.filledCount}/${app.totalQuestions}" else app.stage,
                            color = if (app.stage == "Filling") RabitarDark else colors.onSurface,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    // 1-of-1 Quick Question form sheet (from video 00:20)
    if (showQuickQuestion) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Celer Commerce's form", color = colors.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("1 of 1", color = colors.onSurfaceVariant, fontSize = 12.sp)
                        Text(
                            text = "Close",
                            color = colors.onSurface,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            modifier = Modifier.clickable { showQuickQuestion = false }
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { 1f },
                    modifier = Modifier.fillMaxWidth(),
                    color = colors.primary,
                    trackColor = colors.surfaceVariant
                )
                Text(
                    text = "Your mobile number",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.onBackground
                )
                OutlinedTextField(
                    value = mobileInput,
                    onValueChange = { mobileInput = it },
                    singleLine = true,
                    placeholder = { Text("For example 98765 43210") },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(25.dp))
                        .background(if (mobileInput.isNotBlank()) colors.primary else colors.surfaceVariant)
                        .clickable(enabled = mobileInput.isNotBlank()) {
                            JobRepository.userProfile = JobRepository.userProfile.copy(phone = mobileInput.trim())
                            showQuickQuestion = false
                            onOpenAutoApplyFirst()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Done",
                        color = if (mobileInput.isNotBlank()) colors.onPrimary else colors.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "Saved for your next applications.",
                    color = colors.onSurfaceVariant,
                    fontSize = 12.sp,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        }
    }
}
