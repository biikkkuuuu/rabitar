package com.rabitar.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rabitar.app.data.model.Job
import com.rabitar.app.data.repository.JobRepository
import com.rabitar.app.ui.components.ChatBubble
import com.rabitar.app.ui.components.DashedCard
import com.rabitar.app.ui.components.RabitarJobCard
import com.rabitar.app.ui.components.RabitarLogoHeader
import com.rabitar.app.ui.theme.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    onOpenAutoApply: (Job) -> Unit,
    onOpenReferrals: () -> Unit
) {
    val jobs = JobRepository.jobs
    val activeFilling = JobRepository.activeFillingApp

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(RabitarBackground)
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 6.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            RabitarLogoHeader("Rabitar")
        }

        // Resume summary card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(RabitarSurface)
                    .padding(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(RabitarLime),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Parsed",
                            tint = RabitarDark,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Column {
                        Text(
                            text = JobRepository.userProfile.resumeName,
                            color = RabitarDark,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "Read it. Here's what stood out:",
                            color = RabitarTextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        // Skills dashed box
        item {
            DashedCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "What stood out on your resume",
                        color = RabitarTextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        JobRepository.userProfile.skills.forEach { skill ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(RabitarSurfaceMuted)
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = skill,
                                    color = RabitarDark,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }

        // Intro bubble
        item {
            ChatBubble("Let's start with jobs that fit your resume.")
        }

        // Job cards (including Hidden job)
        items(jobs, key = { it.id }) { job ->
            val isFilling = activeFilling?.jobId == job.id
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (job.isHiddenJob) {
                    ChatBubble("Meanwhile, here's a hidden job.\n${job.company} posted this directly — it isn't on any job board.")
                }
                RabitarJobCard(
                    job = job,
                    isFilling = isFilling,
                    onAutoApply = { onOpenAutoApply(job) },
                    onShowLink = { /* Opens external link once backend is connected */ },
                    onReferral = onOpenReferrals
                )
            }
        }
    }
}
