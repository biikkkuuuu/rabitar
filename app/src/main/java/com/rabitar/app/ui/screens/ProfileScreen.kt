package com.rabitar.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rabitar.app.R
import com.rabitar.app.data.repository.JobRepository
import com.rabitar.app.navigation.RabitarRoutes
import com.rabitar.app.ui.components.SegmentedPillBar
import com.rabitar.app.ui.components.SettingsIconBox
import com.rabitar.app.ui.components.TonalDivider
import com.rabitar.app.ui.components.TonalGroupedCard
import com.rabitar.app.ui.theme.CardShape
import com.rabitar.app.ui.theme.RabitarTokens
import com.rabitar.app.ui.theme.Spacing
import java.util.Locale

@Composable
fun ProfileScreen(
    isDarkTheme: Boolean = JobRepository.isDarkMode,
    onThemeChange: (Boolean) -> Unit = { JobRepository.updateDarkMode(it) },
    onOpenApplications: () -> Unit = {},
    onNavigateToSetting: (String) -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    val profile = JobRepository.userProfile
    val apps = JobRepository.applications
    val sentCount = apps.count { it.stage == "Applied" || it.stage == "Offer" }
    val fillingCount = apps.count { it.stage == "Filling" || it.stage == "Ready" }
    val appsPerDayText = String.format(Locale.US, "%.1f", apps.size / 30.0)
    val activeDaysCount = (
        apps.map { it.date.trim() }.filter { it.isNotEmpty() }.toSet().size +
            if (JobRepository.referrals.any { it.isSent }) 1 else 0
        ).coerceAtLeast(if (apps.isNotEmpty() || JobRepository.hasCompletedOrSkippedOnboarding) 1 else 0)
    val isRecruiterVisible = JobRepository.isRecruiterVisible
    val isWhatsAppConnected = JobRepository.isWhatsAppConnected
    val sectionColor = RabitarTokens.sectionHeaderColor

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = Spacing.lg),
        contentPadding = PaddingValues(top = 18.dp, bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
            ) {
                Text(
                    text = "Profile",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.onBackground,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }

        // Borderless Editorial Hero Card matching Hopin reference
        item {
            val displayName = profile.name.trim().ifBlank { "Rabitar member" }
            val roleLabel = profile.field.ifBlank { profile.role }.ifBlank { "Software Engineering" }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable { onNavigateToSetting(RabitarRoutes.SETTINGS_PROFILE) }
            ) {
                Image(
                    painter = painterResource(R.drawable.office_3),
                    contentDescription = "Profile hero background",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color(0xD9141414)
                                )
                            )
                        )
                )
                // Top-right Rabitar icon + wordmark
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0x33F2F2ED)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "R",
                            color = Color(0xFFF2F2ED),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp
                        )
                    }
                    Text(
                        text = "rabitar",
                        color = Color(0xFFF2F2ED),
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp,
                        letterSpacing = 0.2.sp
                    )
                }

                // Bottom row: Left Name, Right Primary Role/Domain
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = displayName,
                        color = Color(0xFFF2F2ED),
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    )
                    Text(
                        text = roleLabel,
                        color = Color(0xFFD6D6D0),
                        fontWeight = FontWeight.Normal,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Your stats 2x2 Grid (borderless tonal cards)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Your stats",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onBackground
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard(
                        value = sentCount.toString(),
                        label = "Applications\nsent by you",
                        icon = Icons.AutoMirrored.Outlined.Send,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenApplications
                    )
                    StatCard(
                        value = fillingCount.toString(),
                        label = "Queued by\nAuto apply",
                        icon = Icons.Outlined.AutoAwesome,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateToSetting(RabitarRoutes.SETTINGS_AUTO_APPLY) }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard(
                        value = appsPerDayText,
                        label = "Applications/day\n(last 30 days)",
                        icon = Icons.Outlined.CalendarToday,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenApplications
                    )
                    StatCard(
                        value = activeDaysCount.toString(),
                        label = "Active days\nthis month",
                        icon = Icons.Outlined.Bolt,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateToSetting(RabitarRoutes.SETTINGS_PROFILE) }
                    )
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
                TonalGroupedCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Appearance", style = MaterialTheme.typography.bodyLarge, color = colors.onSurface)
                        Box(modifier = Modifier.width(148.dp)) {
                            SegmentedPillBar(
                                labels = listOf("Light", "Dark"),
                                selectedIndex = if (isDarkTheme) 1 else 0,
                                onSelect = { onThemeChange(it == 1) }
                            )
                        }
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
                TonalGroupedCard {
                    PreferenceRow(
                        icon = Icons.Outlined.PersonOutline,
                        title = "Profile & Preferences",
                        subtitle = "${profile.preferredCvFormat} CV · ${JobRepository.resumeVersions.size} versions",
                        onClick = { onNavigateToSetting(RabitarRoutes.SETTINGS_PROFILE) }
                    )
                    TonalDivider()
                    PreferenceRow(
                        icon = Icons.Outlined.Visibility,
                        title = "Recruiter Visibility",
                        subtitle = if (isRecruiterVisible) "Public" else "Hidden",
                        onClick = { onNavigateToSetting(RabitarRoutes.SETTINGS_VISIBILITY) }
                    )
                    TonalDivider()
                    PreferenceRow(
                        icon = Icons.Outlined.MailOutline,
                        title = "Auto apply",
                        subtitle = if (JobRepository.isGmailConnected) "Gmail connected" else "Gmail not connected",
                        onClick = { onNavigateToSetting(RabitarRoutes.SETTINGS_AUTO_APPLY) }
                    )
                    TonalDivider()
                    PreferenceRow(
                        icon = Icons.Outlined.ChatBubbleOutline,
                        title = "WhatsApp",
                        subtitle = if (isWhatsAppConnected) "Connected" else "Not connected",
                        onClick = { onNavigateToSetting(RabitarRoutes.SETTINGS_WHATSAPP) }
                    )
                    TonalDivider()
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
                TonalGroupedCard {
                    PreferenceRow(
                        icon = Icons.AutoMirrored.Outlined.HelpOutline,
                        title = "Support",
                        subtitle = "Help & feedback",
                        onClick = { onNavigateToSetting(RabitarRoutes.SETTINGS_SUPPORT) }
                    )
                    TonalDivider()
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
private fun StatCard(
    value: String,
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .height(124.dp)
            .clip(CardShape)
            .background(colors.surface)
            .clickable { onClick() }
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
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = Spacing.xs)
            )
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
            }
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
            Text(title, style = MaterialTheme.typography.bodyLarge, color = colors.onSurface)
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
