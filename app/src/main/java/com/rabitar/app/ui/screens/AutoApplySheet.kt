package com.rabitar.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rabitar.app.data.model.Job
import com.rabitar.app.data.repository.JobRepository
import com.rabitar.app.domain.usecase.CvGenerator
import com.rabitar.app.ui.components.AppIconTile
import com.rabitar.app.ui.components.BackNavButton
import com.rabitar.app.ui.components.InlineActionButton
import com.rabitar.app.ui.components.PrimaryButton
import com.rabitar.app.ui.theme.CardShape
import com.rabitar.app.ui.theme.RabitarGreen
import com.rabitar.app.ui.theme.Spacing
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AutoApplySheet(
    job: Job,
    onConnectGmail: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val profile = JobRepository.userProfile
    val gmailConnected = JobRepository.isGmailConnected
    val tailoredCvName = CvGenerator.fileNameForJob(job)
    val syncedApp = JobRepository.applications.firstOrNull { it.jobId == job.id }
    val matchedReferralEmail = remember(job.company, JobRepository.referrals.size) {
        val hint = JobRepository.referrals.firstOrNull { it.company.equals(job.company, ignoreCase = true) }?.recipientHint.orEmpty()
        Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}").find(hint)?.value.orEmpty()
    }
    var recipientEmail by remember(job.id, syncedApp?.recipientEmail, matchedReferralEmail) {
        mutableStateOf(syncedApp?.recipientEmail?.ifBlank { matchedReferralEmail } ?: matchedReferralEmail)
    }
    var isGeneratingPdf by remember { mutableStateOf(false) }
    var pdfError by remember { mutableStateOf<String?>(null) }

    fun handlePdfAction(share: Boolean) {
        if (isGeneratingPdf) return
        pdfError = null
        isGeneratingPdf = true
        scope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    CvGenerator.generateForJob(context, profile, job)
                }
                CvGenerator.openOrShareCv(context, file, share = share).onFailure {
                    pdfError = "Couldn't open PDF on this device."
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                pdfError = "Couldn't generate PDF right now."
            } finally {
                isGeneratingPdf = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(top = Spacing.lg, bottom = Spacing.xl),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Bar (< Back + Set up Auto apply)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Spacing.sm, end = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {
            BackNavButton(onClick = onDismiss)
            Text(
                text = "Set up Auto apply",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.onBackground
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Review before sending from your Gmail.",
                color = colors.onSurfaceVariant,
                fontSize = 14.sp
            )

        // Checklist Card (borderless tonal)
        Surface(
            shape = CardShape,
            color = colors.surface
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AppIconTile(
                        icon = Icons.Rounded.Description,
                        contentDescription = null
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Your resume", color = colors.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text("${profile.resumeName} · on file", color = colors.onSurfaceVariant, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Ready", tint = RabitarGreen, modifier = Modifier.size(22.dp))
                }

                HorizontalDivider(color = colors.outline, thickness = 0.5.dp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AppIconTile(
                        icon = Icons.Rounded.MailOutline,
                        contentDescription = null
                    )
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
                        InlineActionButton(
                            text = "Connect",
                            onClick = onConnectGmail
                        )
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

        // Primary Submit CTA (Design System PrimaryButton)
        PrimaryButton(
            text = if (gmailConnected) "Approve & Submit" else "Done, auto apply",
            onClick = {
                JobRepository.approveAndSubmit(job, recipientEmail = recipientEmail.trim())
                onDismiss()
            }
        )

        // WHAT RECRUITERS GET preview card
        Text(
            text = "WHAT RECRUITERS GET",
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant
        )

        Surface(
            shape = CardShape,
            color = colors.surface
        ) {
            val previewSubject = syncedApp?.emailSubject?.takeIf { it.isNotBlank() }
                ?: "Application for ${job.title}"
            val previewBody = syncedApp?.emailDraft?.takeIf { it.isNotBlank() }
                ?: "Hi Hiring Team,\n\nI came across the ${job.title} role at ${job.company} and would love to be considered. My ${profile.skills.take(3).joinToString(", ")} background aligns closely with this role. Attached is my ${job.countryFormat}-formatted CV."
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("From", color = colors.onSurfaceVariant, fontSize = 13.sp, modifier = Modifier.width(52.dp))
                    Text(profile.email.ifBlank { "vikash@rabitar.app" }, color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
                if (recipientEmail.isNotBlank()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("To", color = colors.onSurfaceVariant, fontSize = 13.sp, modifier = Modifier.width(52.dp))
                        Text(recipientEmail, color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Subject", color = colors.onSurfaceVariant, fontSize = 13.sp, modifier = Modifier.width(52.dp))
                    Text(
                        text = previewSubject,
                        color = colors.onSurface,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                HorizontalDivider(color = colors.outline, thickness = 0.5.dp)
                Text(
                    text = previewBody,
                    color = colors.onSurface,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.surfaceVariant)
                            .clickable(enabled = !isGeneratingPdf) { handlePdfAction(share = false) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isGeneratingPdf) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = colors.primary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Description,
                                contentDescription = "Open CV PDF",
                                tint = colors.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = tailoredCvName,
                            color = colors.onSurface,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.surfaceVariant)
                            .clickable(enabled = !isGeneratingPdf) { handlePdfAction(share = true) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Share CV PDF",
                            tint = colors.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                val errorText = pdfError
                if (!errorText.isNullOrBlank()) {
                    Text(
                        text = errorText,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.error
                    )
                }
            }
        }
        }
    }
}
