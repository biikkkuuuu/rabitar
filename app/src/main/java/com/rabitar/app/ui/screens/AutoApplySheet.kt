package com.rabitar.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rabitar.app.data.model.Job
import com.rabitar.app.data.repository.JobRepository
import com.rabitar.app.ui.theme.RabitarGreen

@Composable
fun AutoApplySheet(
    job: Job,
    onConnectGmail: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val profile = JobRepository.userProfile
    val gmailConnected = JobRepository.isGmailConnected
    val tailoredCvName = "${job.company.lowercase().replace(" ", "_")}_${job.countryFormat.lowercase()}_cv.pdf"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Bar (< Back + Set up Auto apply)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceVariant)
                    .clickable { onDismiss() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = colors.onSurface
                )
            }
            Text(
                text = "Set up Auto apply",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.onBackground
            )
        }

        Text(
            text = "Two things and Rabitar can apply to ${job.company} for you. It writes the email, you read it, and it goes from your Gmail with your resume.",
            color = colors.onSurfaceVariant,
            fontSize = 14.sp,
            lineHeight = 20.sp
        )

        // Checklist Card (Your resume + Your Gmail)
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Description, contentDescription = null, tint = colors.onSurface, modifier = Modifier.size(20.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Your resume", color = colors.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text("${profile.resumeName} · on file", color = colors.onSurfaceVariant, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Ready", tint = RabitarGreen, modifier = Modifier.size(22.dp))
                }

                HorizontalDivider(color = colors.outline)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.MailOutline, contentDescription = null, tint = Color(0xFFEA4335), modifier = Modifier.size(20.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Your Gmail", color = colors.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text(
                            text = if (gmailConnected) "Connected · ${profile.email}" else "To send from. Replies reach you.",
                            color = colors.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                    }
                    if (gmailConnected) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Connected", tint = RabitarGreen, modifier = Modifier.size(22.dp))
                    } else {
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 40.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(colors.primary)
                                .clickable { onConnectGmail() }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Connect", color = colors.onPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        Text(
            text = "Rabitar only sends emails you have read and said yes to. You can disconnect Gmail any time.",
            color = colors.onSurfaceVariant,
            fontSize = 12.sp,
            lineHeight = 18.sp
        )

        // Primary Submit CTA
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(if (gmailConnected) colors.primary else colors.surfaceVariant)
                .clickable {
                    JobRepository.approveAndSubmit(job)
                    onDismiss()
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (gmailConnected) "Approve & Submit" else "Done, auto apply",
                color = if (gmailConnected) colors.onPrimary else colors.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            )
        }

        // WHAT RECRUITERS GET preview card
        Text(
            text = "WHAT RECRUITERS GET",
            color = colors.onSurfaceVariant,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp
        )

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("From", color = colors.onSurfaceVariant, fontSize = 13.sp, modifier = Modifier.width(52.dp))
                    Text(profile.email, color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Subject", color = colors.onSurfaceVariant, fontSize = 13.sp, modifier = Modifier.width(52.dp))
                    Text(
                        text = "Application for ${job.title}",
                        color = colors.onSurface,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                HorizontalDivider(color = colors.outline)
                Text(
                    text = "Hi Hiring Team,\n\nI came across the ${job.title} role at ${job.company} and would love to be considered. My ${profile.skills.take(3).joinToString(", ")} background aligns closely with this role. Attached is my ${job.countryFormat}-formatted CV.",
                    color = colors.onSurface,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surfaceVariant)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Description, contentDescription = null, tint = colors.onSurface, modifier = Modifier.size(14.dp))
                    Text(tailoredCvName, color = colors.onSurface, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}
