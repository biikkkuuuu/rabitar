package com.rabitar.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rabitar.app.data.repository.JobRepository
import com.rabitar.app.navigation.RabitarRoutes
import com.rabitar.app.ui.components.SegmentedPillBar
import com.rabitar.app.ui.components.SettingsIconBox
import com.rabitar.app.ui.theme.CardShape
import com.rabitar.app.ui.theme.PillShape
import com.rabitar.app.ui.theme.RabitarLightSectionHeader
import com.rabitar.app.ui.theme.RabitarSectionHeader
import com.rabitar.app.ui.theme.Spacing

@Composable
fun ProfileScreen(
    onNavigateToSetting: (String) -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    val profile = JobRepository.userProfile
    val sentCount = JobRepository.applications.count { it.stage == "Applied" || it.stage == "Offer" }
    val fillingCount = JobRepository.applications.count { it.stage == "Filling" }
    val isRecruiterVisible = JobRepository.isRecruiterVisible
    val isWhatsAppConnected = JobRepository.isWhatsAppConnected
    val sectionColor = if (JobRepository.isDarkMode) RabitarSectionHeader else RabitarLightSectionHeader

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = Spacing.lg),
        contentPadding = PaddingValues(top = 18.dp, bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Text(
                text = "Profile",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.onBackground
            )
        }

        // Clean compact Profile Header Card (avatar/initials, Name, role badge, edit action)
        item {
            val displayName = profile.name.trim().ifBlank { "Rabitar member" }
            val initials = displayName
                .split(" ")
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString("") { it.first().uppercaseChar().toString() }
                .ifBlank { "R" }
            val roleLabel = profile.field.ifBlank { profile.role }.ifBlank { "Candidate" }

            Surface(
                shape = CardShape,
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.lg),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceVariant)
                            .border(1.dp, colors.outline, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                    ) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Box(
                            modifier = Modifier
                                .clip(PillShape)
                                .background(colors.surfaceVariant)
                                .border(1.dp, colors.outline, PillShape)
                                .padding(horizontal = Spacing.md, vertical = Spacing.xs)
                        ) {
                            Text(
                                text = roleLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(
                        onClick = { onNavigateToSetting(RabitarRoutes.SETTINGS_PROFILE) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Edit profile",
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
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
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onBackground
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard(sentCount.toString(), "Applications\nsent by you", Icons.AutoMirrored.Outlined.Send, Modifier.weight(1f))
                    StatCard(fillingCount.toString(), "Sent by\nAuto apply", Icons.Outlined.AutoAwesome, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard("0.0", "Applications/day\n(last 30 days)", Icons.Outlined.CalendarToday, Modifier.weight(1f))
                    StatCard("1", "Active days\nthis month", Icons.Outlined.Bolt, Modifier.weight(1f))
                }
            }
        }

        // LOOK -> Appearance Light | Dark
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "LOOK",
                    style = MaterialTheme.typography.labelSmall,
                    color = sectionColor
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CardShape)
                        .background(colors.surface)
                        .border(1.dp, colors.outline, CardShape)
                        .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Appearance", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                    Box(modifier = Modifier.width(148.dp)) {
                        SegmentedPillBar(
                            labels = listOf("Light", "Dark"),
                            selectedIndex = if (JobRepository.isDarkMode) 1 else 0,
                            onSelect = { JobRepository.updateDarkMode(it == 1) }
                        )
                    }
                }
            }
        }

        // PREFERENCES -> Full-screen navigation routes
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "PREFERENCES",
                    style = MaterialTheme.typography.labelSmall,
                    color = sectionColor
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CardShape)
                        .background(colors.surface)
                        .border(1.dp, colors.outline, CardShape)
                ) {
                    PreferenceRow(
                        icon = Icons.Outlined.PersonOutline,
                        title = "Profile & Preferences",
                        subtitle = "${profile.preferredCvFormat} CV · ${JobRepository.resumeVersions.size} versions",
                        onClick = { onNavigateToSetting(RabitarRoutes.SETTINGS_PROFILE) }
                    )
                    HorizontalDivider(color = colors.outline)
                    PreferenceRow(
                        icon = Icons.Outlined.Visibility,
                        title = "Recruiter Visibility",
                        subtitle = if (isRecruiterVisible) "Public" else "Hidden",
                        onClick = { onNavigateToSetting(RabitarRoutes.SETTINGS_VISIBILITY) }
                    )
                    HorizontalDivider(color = colors.outline)
                    PreferenceRow(
                        icon = Icons.Outlined.MailOutline,
                        title = "Auto apply",
                        subtitle = if (JobRepository.isGmailConnected) "Gmail connected" else "Gmail not connected",
                        onClick = { onNavigateToSetting(RabitarRoutes.SETTINGS_AUTO_APPLY) }
                    )
                    HorizontalDivider(color = colors.outline)
                    PreferenceRow(
                        icon = Icons.Outlined.ChatBubbleOutline,
                        title = "WhatsApp",
                        subtitle = if (isWhatsAppConnected) "Connected" else "Not connected",
                        onClick = { onNavigateToSetting(RabitarRoutes.SETTINGS_WHATSAPP) }
                    )
                    HorizontalDivider(color = colors.outline)
                    PreferenceRow(
                        icon = Icons.Outlined.Notifications,
                        title = "Notifications",
                        subtitle = if (JobRepository.notifyNewJobs) "On" else "Off",
                        onClick = { onNavigateToSetting(RabitarRoutes.SETTINGS_NOTIFICATIONS) }
                    )
                }
            }
        }

        // MORE -> Full-screen navigation routes
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "MORE",
                    style = MaterialTheme.typography.labelSmall,
                    color = sectionColor
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CardShape)
                        .background(colors.surface)
                        .border(1.dp, colors.outline, CardShape)
                ) {
                    PreferenceRow(
                        icon = Icons.AutoMirrored.Outlined.HelpOutline,
                        title = "Support",
                        subtitle = "Help & feedback",
                        onClick = { onNavigateToSetting(RabitarRoutes.SETTINGS_SUPPORT) }
                    )
                    HorizontalDivider(color = colors.outline)
                    PreferenceRow(
                        icon = Icons.Outlined.Shield,
                        title = "Account",
                        subtitle = "Privacy & legal",
                        onClick = { onNavigateToSetting(RabitarRoutes.SETTINGS_ACCOUNT) }
                    )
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
            .height(124.dp)
            .clip(CardShape)
            .background(colors.surface)
            .border(1.dp, colors.outline, CardShape)
            .padding(Spacing.lg),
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
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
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
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = Spacing.xs)
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }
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
            .defaultMinSize(minHeight = 48.dp)
            .clickable { onClick() }
            .padding(horizontal = Spacing.lg, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SettingsIconBox(
            icon = icon,
            contentDescription = title
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}
