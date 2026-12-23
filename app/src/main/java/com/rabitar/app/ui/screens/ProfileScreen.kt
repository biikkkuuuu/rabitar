package com.rabitar.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rabitar.app.data.repository.JobRepository
import com.rabitar.app.ui.theme.RabitarDark
import com.rabitar.app.ui.theme.RabitarLime
import com.rabitar.app.ui.theme.RabitarLimeSoft

@Composable
fun ProfileScreen(onOpenConnectGmail: () -> Unit = {}) {
    val colors = MaterialTheme.colorScheme
    val profile = JobRepository.userProfile
    val sentCount = JobRepository.applications.count { it.stage == "Applied" || it.stage == "Offer" }
    val fillingCount = JobRepository.applications.count { it.stage == "Filling" }
    var showWhatsAppModal by remember { mutableStateOf(false) }
    var showResumeVersionsSheet by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 18.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Text(
                text = "Profile",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.onBackground
            )
        }

        // Membership ID Card Banner (Sleek Frosted Architectural Style)
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(152.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    androidx.compose.ui.graphics.Color(0xFF5A5B54),
                                    androidx.compose.ui.graphics.Color(0xFF343531),
                                    androidx.compose.ui.graphics.Color(0xFF232421)
                                )
                            )
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("R", color = androidx.compose.ui.graphics.Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                        Text("rabitar", color = androidx.compose.ui.graphics.Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.28f))
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = profile.name.substringBefore(" "),
                            color = androidx.compose.ui.graphics.Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 20.sp
                        )
                        Text(
                            text = profile.field.ifBlank { profile.role },
                            color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.8f),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            }
        }

        // Your stats 2x2 Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Your stats",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.onBackground
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard(sentCount.toString(), "Applications\nsent by you", Icons.AutoMirrored.Rounded.Send, Modifier.weight(1f))
                    StatCard(fillingCount.toString(), "Sent by\nAuto apply", Icons.Rounded.AutoAwesome, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard("0.0", "Applications/day\n(last 30 days)", Icons.Rounded.CalendarToday, Modifier.weight(1f))
                    StatCard("1", "Active days\nthis month", Icons.Rounded.Bolt, Modifier.weight(1f))
                }
            }
        }

        // LOOK -> Appearance Light | Dark
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "LOOK",
                    color = colors.onSurfaceVariant,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.outline, RoundedCornerShape(20.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Appearance", color = colors.onSurface, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (JobRepository.isDarkMode) androidx.compose.ui.graphics.Color(0xFF151513) else colors.surfaceVariant)
                            .border(1.dp, colors.outline, RoundedCornerShape(16.dp))
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val isDark = JobRepository.isDarkMode
                        AppearancePill("Light", !isDark) { JobRepository.updateDarkMode(false) }
                        AppearancePill("Dark", isDark) { JobRepository.updateDarkMode(true) }
                    }
                }
            }
        }

        // PREFERENCES (clean, uncluttered like reference video)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "PREFERENCES",
                    color = colors.onSurfaceVariant,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.outline, RoundedCornerShape(22.dp))
                ) {
                    PreferenceRow(
                        Icons.Rounded.PersonOutline,
                        "Profile & Preferences",
                        "Basic info, ${profile.preferredCvFormat} CV, ${JobRepository.resumeVersions.size} versions"
                    ) { showResumeVersionsSheet = true }
                    HorizontalDivider(color = colors.outline)
                    PreferenceRow(Icons.Rounded.Visibility, "Recruiter Visibility", "Control who can find you") {}
                    HorizontalDivider(color = colors.outline)
                    PreferenceRow(
                        Icons.Rounded.MailOutline,
                        "Auto apply",
                        if (JobRepository.isGmailConnected) "Resume, Gmail connected" else "Resume, Gmail, review before sending",
                        onClick = onOpenConnectGmail
                    )
                    HorizontalDivider(color = colors.outline)
                    PreferenceRow(Icons.Rounded.ChatBubbleOutline, "WhatsApp", "Not connected") {
                        showWhatsAppModal = true
                    }
                    HorizontalDivider(color = colors.outline)
                    PreferenceRow(Icons.Rounded.NotificationsNone, "Notifications", if (JobRepository.notifyNewJobs) "On" else "Off") {}
                }
            }
        }

        // MORE
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "MORE",
                    color = colors.onSurfaceVariant,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.outline, RoundedCornerShape(22.dp))
                ) {
                    PreferenceRow(Icons.Rounded.SupportAgent, "Support", "Help, bug report, feedback, contact") {}
                    HorizontalDivider(color = colors.outline)
                    PreferenceRow(Icons.Rounded.Security, "Account", "Privacy, data & legal") {}
                }
            }
        }
    }

    // "Get urgent matches on WhatsApp" modal (from video 00:06)
    if (showWhatsAppModal) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(RabitarDark.copy(alpha = 0.55f))
                .clickable { showWhatsAppModal = false },
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.outline, RoundedCornerShape(28.dp))
                    .clickable(enabled = false) {}
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = null, tint = colors.onSurface, modifier = Modifier.size(26.dp))
                }
                Text(
                    text = "Get urgent matches on WhatsApp",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Text(
                    text = "When a job that closely matches your resume goes live, I'll message you on WhatsApp so you can apply before others do.",
                    color = colors.onSurfaceVariant,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(colors.primary)
                        .clickable { showWhatsAppModal = false },
                    contentAlignment = Alignment.Center
                ) {
                    Text("Connect WhatsApp", color = colors.onPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }
                Text(
                    text = "Maybe later",
                    color = colors.onSurfaceVariant,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable { showWhatsAppModal = false }
                )
            }
        }
    }

    // Resume Intelligence & Version History modal
    if (showResumeVersionsSheet) {
        val cvFormats = listOf("India", "US", "UK", "EU")
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(RabitarDark.copy(alpha = 0.55f))
                .clickable { showResumeVersionsSheet = false },
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.outline, RoundedCornerShape(26.dp))
                    .clickable(enabled = false) {}
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Country CV & Version History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.onSurface)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(cvFormats) { fmt ->
                        val selected = profile.preferredCvFormat == fmt
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) colors.primary else colors.surfaceVariant)
                                .clickable { JobRepository.setPreferredCvFormat(fmt) }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Text(fmt, color = if (selected) colors.onPrimary else colors.onSurface, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
                HorizontalDivider(color = colors.outline)
                JobRepository.resumeVersions.take(4).forEach { version ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(version.targetRole, color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            Text("${version.company} · ${version.createdAt}", color = colors.onSurfaceVariant, fontSize = 11.sp)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.surfaceVariant)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(version.versionTag, color = colors.onSurface, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(value: String, label: String, icon: ImageVector, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .height(128.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surface)
            .border(1.dp, colors.outline, RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = value,
                color = colors.onSurface,
                fontWeight = FontWeight.SemiBold,
                fontSize = 24.sp,
                style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum")
            )
            Icon(icon, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(18.dp))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = label,
                color = colors.onSurfaceVariant,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun AppearancePill(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val activeBg = if (JobRepository.isDarkMode) androidx.compose.ui.graphics.Color(0xFF333531) else colors.surface
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(13.dp))
            .background(if (selected) activeBg else androidx.compose.ui.graphics.Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = if (selected) colors.onSurface else colors.onSurfaceVariant,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
private fun PreferenceRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(colors.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = colors.onSurface, modifier = Modifier.size(19.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = colors.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(subtitle, color = colors.onSurfaceVariant, fontSize = 12.sp)
        }
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.onSurfaceVariant
        )
    }
}
