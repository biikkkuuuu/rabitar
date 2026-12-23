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
import androidx.compose.material.icons.rounded.Description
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
    var readyForApproval by remember(job.id) { mutableStateOf(false) }

    LaunchedEffect(job.id) {
        delay(550)
        statusText = "Tailoring ${job.countryFormat}-format CV from Master Resume..."
        delay(650)
        filledCount = (total / 2).coerceAtLeast(2)
        statusText = "Filling name, email & tailored CV"
        JobRepository.updateFillingProgress(job.id, filledCount, total)
        delay(750)
        filledCount = total
        statusText = "Preview ready — awaiting your approval"
        readyForApproval = true
        JobRepository.updateFillingProgress(job.id, total, total)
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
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
                        text = "${job.title} · ${job.countryFormat} format",
                        color = colors.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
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
                if (!readyForApproval) {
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
                AutoFilledFieldCard(label = "Full name", value = profile.name, tag = "From your master CV")
            }
            if (filledCount >= 2) {
                AutoFilledFieldCard(label = "Email", value = profile.email, tag = "From your master CV")
            }
            if (readyForApproval) {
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
                        imageVector = Icons.Rounded.Description,
                        contentDescription = "Tailored CV",
                        tint = colors.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Customized CV Preview", fontSize = 12.sp, color = colors.onSurfaceVariant)
                        Text(
                            text = "${job.company.lowercase().replace(" ", "_")}_${job.countryFormat.lowercase()}_cv.pdf",
                            fontSize = 14.sp,
                            color = colors.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Formatted for ${job.countryFormat} employers · Highlights ${profile.skills.take(3).joinToString(", ")}",
                            fontSize = 12.sp,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (readyForApproval) {
                        "Preview complete. Nothing is sent until you approve."
                    } else {
                        "Preparing preview from your master resume..."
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
                        .clickable {
                            if (readyForApproval) {
                                JobRepository.approveAndSubmit(job)
                            }
                            onDismiss()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (readyForApproval) "Approve & Submit" else "Continue in background",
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
private fun AutoFilledFieldCard(label: String, value: String, tag: String) {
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
                    text = tag,
                    fontSize = 11.sp,
                    color = colors.onSurfaceVariant,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
