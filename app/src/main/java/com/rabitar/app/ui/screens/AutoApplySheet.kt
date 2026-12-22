package com.rabitar.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rabitar.app.data.model.Job
import com.rabitar.app.data.repository.JobRepository
import com.rabitar.app.ui.components.CircularProgressRing
import com.rabitar.app.ui.theme.RabitarGreen
import kotlinx.coroutines.delay

@Composable
fun AutoApplySheet(
    job: Job,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val profile = JobRepository.userProfile
    val total = job.totalQuestions
    var filledCount by remember(job.id) { mutableIntStateOf(0) }
    var statusText by remember(job.id) { mutableStateOf("Opening the form...") }

    LaunchedEffect(job.id) {
        delay(700)
        statusText = "Started filling ${job.company}'s form"
        delay(800)
        filledCount = 1
        statusText = "Answering: Full name"
        JobRepository.updateFillingProgress(job.id, filledCount, total)
        delay(900)
        filledCount = 2
        statusText = "Answering: Email"
        JobRepository.updateFillingProgress(job.id, filledCount, total)
        delay(900)
        statusText = "$total questions. This one takes a few minutes."
    }

    val progress = if (total > 0) filledCount.toFloat() / total else 0f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressRing(
                    progress = progress,
                    centerText = "$filledCount of $total",
                    size = 48.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = job.company,
                        color = colors.onBackground,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 18.sp
                    )
                    Text(
                        text = "${job.title} · Company form",
                        color = colors.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceVariant)
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Minimize", tint = colors.onSurface)
                }
            }

            HorizontalDivider(color = colors.outline)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (filledCount == 0) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = colors.primary
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = RabitarGreen,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = statusText,
                    color = colors.onBackground,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            if (filledCount >= 1) {
                AutoFilledFieldCard(label = "Full name", value = profile.name)
            }
            if (filledCount >= 2) {
                AutoFilledFieldCard(label = "Email", value = profile.email)
            }

            Spacer(modifier = Modifier.weight(1f))

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (filledCount >= 2) {
                        "I'll keep filling it in Applications."
                    } else {
                        "Filling it in from your resume. Nothing is sent yet."
                    },
                    color = colors.onSurfaceVariant,
                    fontSize = 13.sp
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(25.dp))
                        .background(colors.primary)
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Continue in background",
                        color = colors.onPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun AutoFilledFieldCard(label: String, value: String) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.surface)
            .border(1.dp, colors.outline, RoundedCornerShape(18.dp))
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = "Filled",
            tint = RabitarGreen,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, fontSize = 12.sp, color = colors.onSurfaceVariant)
            Text(value, fontSize = 15.sp, color = colors.onSurface, fontWeight = FontWeight.Medium)
            Box(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.surfaceVariant)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "From your resume",
                    fontSize = 11.sp,
                    color = colors.onSurfaceVariant,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
