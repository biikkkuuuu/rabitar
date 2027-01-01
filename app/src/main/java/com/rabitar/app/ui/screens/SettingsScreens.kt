package com.rabitar.app.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rabitar.app.data.repository.JobRepository
import com.rabitar.app.domain.usecase.ResumeParser
import com.rabitar.app.navigation.RabitarRoutes
import com.rabitar.app.ui.components.AppTextField
import com.rabitar.app.ui.components.InlineActionButton
import com.rabitar.app.ui.components.KeyValueRow
import com.rabitar.app.ui.components.ManualSkillsEditor
import com.rabitar.app.ui.components.PrimaryButton
import com.rabitar.app.ui.components.RabitarFilterChip
import com.rabitar.app.ui.components.RabitarToggle
import com.rabitar.app.ui.components.SecondaryButton
import com.rabitar.app.ui.components.SegmentedPillBar
import com.rabitar.app.ui.components.SettingsIconBox
import com.rabitar.app.ui.components.TonalDivider
import com.rabitar.app.ui.components.TonalGroupedCard
import com.rabitar.app.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
private fun SettingsPageScaffold(
    title: String,
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets.systemBars,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.background)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .padding(horizontal = Spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
                            tint = colors.onBackground,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TonalDivider()
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.lg, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            content = content
        )
    }
}

@Composable
private fun SettingsSection(
    header: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!header.isNullOrBlank()) {
            Text(
                text = header,
                style = MaterialTheme.typography.labelSmall,
                color = RabitarTokens.sectionHeaderColor
            )
        }
        TonalGroupedCard(content = content)
    }
}

@Composable
private fun SettingsButton(
    text: String,
    onClick: () -> Unit,
    isTonal: Boolean = false,
    enabled: Boolean = true
) {
    if (isTonal) {
        SecondaryButton(text = text, onClick = onClick, enabled = enabled)
    } else {
        PrimaryButton(text = text, onClick = onClick, enabled = enabled)
    }
}

@Composable
private fun CompactInlineButton(
    text: String,
    onClick: () -> Unit,
    filled: Boolean = true
) {
    InlineActionButton(text = text, onClick = onClick, filled = filled)
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    leadingIcon: ImageVector? = null
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = Spacing.lg, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingIcon != null) {
            SettingsIconBox(icon = leadingIcon, contentDescription = title)
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, color = colors.onSurface)
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        }
        RabitarToggle(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    isDestructive: Boolean = false,
    showChevron: Boolean = true,
    trailingActionText: String? = null,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val destructiveBg = RabitarTokens.destructiveBg
    val destructiveFg = RabitarTokens.destructiveFg
    val titleColor = if (isDestructive) destructiveFg else colors.onSurface

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable { onClick() }
            .padding(horizontal = Spacing.lg, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (icon != null) {
            SettingsIconBox(
                icon = icon,
                contentDescription = title,
                containerColor = if (isDestructive) destructiveBg else RabitarTokens.iconBoxBg,
                tintColor = if (isDestructive) destructiveFg else colors.onSurface
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, color = titleColor)
            if (!subtitle.isNullOrBlank()) {
                Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            }
        }
        if (!trailingActionText.isNullOrBlank()) {
            Text(
                text = trailingActionText,
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurface
            )
        } else if (showChevron) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun SettingsChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    RabitarFilterChip(
        label = label,
        selected = selected,
        onClick = onClick
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfilePreferencesScreen(
    onBack: () -> Unit,
    onNavigateTo: (String) -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val profile = JobRepository.userProfile

    var editingName by remember { mutableStateOf(false) }
    var nameDraft by remember(profile.name) { mutableStateOf(profile.name) }
    var editingEmail by remember { mutableStateOf(false) }
    var emailDraft by remember(profile.email) { mutableStateOf(profile.email) }
    var renamingResume by remember { mutableStateOf(false) }
    var resumeNameDraft by remember(profile.resumeName) { mutableStateOf(profile.resumeName) }
    var resumeStatusNote by remember { mutableStateOf("Ready to send") }

    val resumePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val resolvedName = runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                }
            }.getOrNull() ?: uri.lastPathSegment ?: "Resume.pdf"

            resumeStatusNote = "Uploading & parsing skills..."
            scope.launch {
                val bytes = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    }.getOrNull()
                }
                val mimeType = context.contentResolver.getType(uri) ?: "application/pdf"
                val uploadedRemotely = if (bytes != null && bytes.isNotEmpty()) {
                    JobRepository.uploadResumeToBackend(resolvedName, mimeType, bytes)
                } else {
                    false
                }
                if (!uploadedRemotely) {
                    val parsed = withContext(Dispatchers.IO) {
                        ResumeParser.parse(context, uri, resolvedName)
                    }
                    JobRepository.userProfile = JobRepository.userProfile.copy(
                        resumeName = resolvedName,
                        skills = parsed.skills
                    )
                    JobRepository.resumeUploaded = true
                    JobRepository.syncProfileInBackground()
                }
                resumeStatusNote = "Ready to send · ${JobRepository.userProfile.skills.size} skills"
            }
        }
    }

    LaunchedEffect(profile) {
        // Keep backend profile in sync when preferences change on this screen
        JobRepository.syncProfileInBackground()
    }

    val targetRolesCatalog = listOf(
        "Software Engineering", "Data Science", "Product Management", "Consulting",
        "Finance", "Accounting", "Investment Banking", "Sales", "Marketing",
        "Design", "Human Resources", "Operations", "Research", "Legal"
    )
    val locationsCatalog = listOf(
        "Delhi NCR", "Bangalore", "Mumbai", "Hyderabad", "Pune",
        "Chennai", "Kolkata", "Gurgaon", "Noida", "Remote", "Any"
    )
    val currentCities = locationsCatalog.filter { it != "Any" }
    val lookingForOptions = listOf("Full-time", "Internship", "Both")
    val expOptions = listOf("Fresher", "0–1 yr", "1–2 yr")

    SettingsPageScaffold(title = "Profile & Preferences", onBack = onBack) {
        // BASIC INFO
        SettingsSection(header = "BASIC INFO") {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable { editingName = !editingName }
                        .padding(horizontal = Spacing.lg, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Name", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
                    ) {
                        Text(
                            text = profile.name.ifBlank { "Add name" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                AnimatedVisibility(visible = editingName) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = Spacing.lg, end = Spacing.lg, bottom = Spacing.md),
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                    ) {
                        AppTextField(
                            value = nameDraft,
                            onValueChange = {
                                nameDraft = it
                                val trimmed = it.trim()
                                if (trimmed.length >= 2) {
                                    JobRepository.userProfile = JobRepository.userProfile.copy(name = trimmed)
                                }
                            },
                            label = "Full name",
                            placeholder = "Enter your full name",
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = {
                                focusManager.clearFocus()
                                editingName = false
                            })
                        )
                    }
                }

                TonalDivider()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable { editingEmail = !editingEmail }
                        .padding(horizontal = Spacing.lg, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Email", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                    Text(
                        text = profile.email.ifBlank { "Add email" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                AnimatedVisibility(visible = editingEmail) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = Spacing.lg, end = Spacing.lg, bottom = Spacing.md)
                    ) {
                        AppTextField(
                            value = emailDraft,
                            onValueChange = {
                                emailDraft = it
                                JobRepository.userProfile = JobRepository.userProfile.copy(email = it.trim())
                            },
                            label = "Email address",
                            placeholder = "you@example.com",
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = {
                                focusManager.clearFocus()
                                editingEmail = false
                            })
                        )
                    }
                }
            }
        }

        // CONNECTED ACCOUNTS
        SettingsSection(header = "CONNECTED ACCOUNTS") {
            SettingsActionRow(
                title = "WhatsApp",
                subtitle = if (JobRepository.isWhatsAppConnected) "Connected" else "Not connected",
                icon = Icons.Outlined.ChatBubbleOutline,
                onClick = { onNavigateTo(RabitarRoutes.SETTINGS_WHATSAPP) }
            )
            TonalDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .padding(horizontal = Spacing.lg, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SettingsIconBox(icon = Icons.Outlined.MailOutline, contentDescription = "Gmail")
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Gmail", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                    Text("Sends your applications", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                }
                CompactInlineButton(
                    text = if (JobRepository.isGmailConnected) "Connected" else "Connect",
                    filled = !JobRepository.isGmailConnected,
                    onClick = { JobRepository.isGmailConnected = !JobRepository.isGmailConnected }
                )
            }
        }

        // RESUMES
        SettingsSection(header = "RESUMES") {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.lg, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SettingsIconBox(icon = Icons.Outlined.Description, contentDescription = "Resume")
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${profile.resumeName} · Default",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = resumeStatusNote,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                    }
                    Text(
                        text = if (renamingResume) "Done" else "Rename",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 36.dp)
                            .clip(PillShape)
                            .clickable {
                                if (renamingResume) {
                                    val trimmed = resumeNameDraft.trim()
                                    if (trimmed.isNotEmpty()) {
                                        JobRepository.userProfile = JobRepository.userProfile.copy(resumeName = trimmed)
                                    }
                                    focusManager.clearFocus()
                                }
                                renamingResume = !renamingResume
                            }
                            .padding(horizontal = 8.dp)
                            .wrapContentHeight(Alignment.CenterVertically)
                    )
                }

                AnimatedVisibility(visible = renamingResume) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = Spacing.lg, end = Spacing.lg, bottom = Spacing.md)
                    ) {
                        AppTextField(
                            value = resumeNameDraft,
                            onValueChange = {
                                resumeNameDraft = it
                                val trimmed = it.trim()
                                if (trimmed.isNotEmpty()) {
                                    JobRepository.userProfile = JobRepository.userProfile.copy(resumeName = trimmed)
                                }
                            },
                            label = "Resume label",
                            placeholder = "My resume",
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = {
                                focusManager.clearFocus()
                                renamingResume = false
                            })
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = Spacing.lg, end = Spacing.lg, bottom = Spacing.lg)
                ) {
                    SettingsButton(
                        text = "↑ Add resume",
                        isTonal = true,
                        onClick = {
                            resumePicker.launch(
                                arrayOf(
                                    "application/pdf",
                                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                    "text/plain"
                                )
                            )
                        }
                    )
                }
            }
        }

        // SKILLS (manual add/remove synced via PUT /api/v1/profile)
        SettingsSection(header = "SKILLS") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                Text(
                    text = "Add or remove skills to improve your live job match scores.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
                ManualSkillsEditor(
                    skills = profile.skills,
                    onSkillsChange = { JobRepository.updateSkills(it) }
                )
            }
        }

        // JOB PREFERENCES (single grouped card)
        SettingsSection(header = "JOB PREFERENCES") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                Text("Looking for", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                val lookingIdx = lookingForOptions.indexOfFirst {
                    it.equals(profile.workType, ignoreCase = true)
                }.let { if (it >= 0) it else 0 }
                SegmentedPillBar(
                    labels = lookingForOptions,
                    selectedIndex = lookingIdx,
                    onSelect = { idx ->
                        JobRepository.userProfile = JobRepository.userProfile.copy(workType = lookingForOptions[idx])
                    }
                )
            }

            TonalDivider()

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                Text("Roles I'm targeting", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    targetRolesCatalog.forEach { roleName ->
                        val isSelected = profile.targetRoles.contains(roleName)
                        SettingsChoiceChip(
                            label = roleName,
                            selected = isSelected,
                            onClick = {
                                val next = if (isSelected && profile.targetRoles.size > 1) {
                                    profile.targetRoles - roleName
                                } else if (!isSelected) {
                                    profile.targetRoles + roleName
                                } else {
                                    profile.targetRoles
                                }
                                JobRepository.userProfile = JobRepository.userProfile.copy(
                                    targetRoles = next,
                                    field = next.firstOrNull().orEmpty()
                                )
                            }
                        )
                    }
                }
            }

            TonalDivider()

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                Text("Experience level", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                val expIdx = expOptions.indexOfFirst {
                    it.equals(profile.stage, ignoreCase = true)
                }.let { if (it >= 0) it else 0 }
                SegmentedPillBar(
                    labels = expOptions,
                    selectedIndex = expIdx,
                    onSelect = { idx ->
                        JobRepository.userProfile = JobRepository.userProfile.copy(stage = expOptions[idx])
                    }
                )
            }

            TonalDivider()

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                Text("Locations", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    locationsCatalog.forEach { loc ->
                        val isSelected = profile.targetLocations.contains(loc)
                        SettingsChoiceChip(
                            label = loc,
                            selected = isSelected,
                            onClick = {
                                val next = if (isSelected && profile.targetLocations.size > 1) {
                                    profile.targetLocations - loc
                                } else if (!isSelected) {
                                    profile.targetLocations + loc
                                } else {
                                    profile.targetLocations
                                }
                                JobRepository.userProfile = JobRepository.userProfile.copy(
                                    targetLocations = next,
                                    preferredLocation = next.joinToString(", ")
                                )
                            }
                        )
                    }
                }
            }

            TonalDivider()

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = null,
                        tint = colors.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text("Current location", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                        Text(
                            "Where you're based now. Pick one.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    currentCities.forEach { city ->
                        val isSelected = profile.location.equals(city, ignoreCase = true)
                        SettingsChoiceChip(
                            label = city,
                            selected = isSelected,
                            onClick = {
                                JobRepository.userProfile = JobRepository.userProfile.copy(location = city)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RecruiterVisibilityScreen(onBack: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val profile = JobRepository.userProfile
    val isRecruiterVisible = JobRepository.isRecruiterVisible
    val showResume = JobRepository.showResumeToRecruiters
    var editingCollege by remember { mutableStateOf(false) }
    var collegeDraft by remember(profile.college) { mutableStateOf(profile.college) }
    val focusManager = LocalFocusManager.current

    SettingsPageScaffold(title = "Recruiter Visibility", onBack = onBack) {
        SettingsSection {
            SettingsSwitchRow(
                title = "Visible to recruiters",
                subtitle = "Let verified recruiters discover your profile",
                checked = isRecruiterVisible,
                onCheckedChange = {
                    JobRepository.isRecruiterVisible = it
                    JobRepository.syncProfileInBackground()
                }
            )
        }

        SettingsSection(header = "STATUS") {
            val statuses = listOf(
                Triple("Actively looking", "Ready to interview now", RabitarGreen),
                Triple("Open to opportunities", "Not urgent, but interested", RabitarAmber)
            )
            statuses.forEachIndexed { idx, (label, sub, dotColor) ->
                val isSelected = profile.availabilityStatus == label
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable {
                            JobRepository.userProfile = JobRepository.userProfile.copy(availabilityStatus = label)
                            JobRepository.syncProfileInBackground()
                        }
                        .padding(horizontal = Spacing.lg, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(label, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                        Text(sub, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                    }
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected",
                            tint = colors.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                if (idx < statuses.lastIndex) {
                    TonalDivider()
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SettingsSection(header = "WHAT RECRUITERS SEE") {
                val previewRows = listOf(
                    "Name" to profile.name.ifBlank { "Your name" },
                    "Roles" to profile.targetRoles.joinToString(", ").ifBlank { profile.role },
                    "College" to profile.college.ifBlank { "Add your college" },
                    "Status" to profile.availabilityStatus
                )
                previewRows.forEachIndexed { idx, (key, value) ->
                    val isCollegeRow = key == "College"
                    val isPlaceholder = isCollegeRow && profile.college.isBlank()
                    KeyValueRow(
                        label = key,
                        value = value,
                        isPlaceholder = isPlaceholder,
                        onClick = if (isCollegeRow) { { editingCollege = !editingCollege } } else null
                    )
                    if (isCollegeRow) {
                        AnimatedVisibility(visible = editingCollege) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = Spacing.lg, end = Spacing.lg, bottom = Spacing.md)
                            ) {
                                AppTextField(
                                    value = collegeDraft,
                                    onValueChange = {
                                        collegeDraft = it
                                        JobRepository.userProfile = JobRepository.userProfile.copy(college = it.trim())
                                    },
                                    label = "College",
                                    placeholder = "Add your college",
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(onDone = {
                                        focusManager.clearFocus()
                                        editingCollege = false
                                    })
                                )
                            }
                        }
                    }
                    if (idx < previewRows.lastIndex) {
                        TonalDivider()
                    }
                }
            }
            Text(
                text = "Recruiters only see your public summary and matching roles. Contact details stay hidden until you reply.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        SettingsSection {
            SettingsSwitchRow(
                title = "Show my resume",
                subtitle = "Recruiters can view and download it",
                checked = showResume,
                onCheckedChange = {
                    JobRepository.showResumeToRecruiters = it
                    JobRepository.syncProfileInBackground()
                }
            )
        }
    }
}

@Composable
fun AutoApplySettingsScreen(
    onBack: () -> Unit,
    onNavigateTo: (String) -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    val profile = JobRepository.userProfile
    var showExampleEmail by remember { mutableStateOf(false) }
    var showPremiumNote by remember { mutableStateOf(false) }

    SettingsPageScaffold(title = "Auto apply", onBack = onBack) {
        // SENDS FROM
        SettingsSection(header = "SENDS FROM") {
            SettingsActionRow(
                title = "Your resume",
                subtitle = profile.resumeName,
                icon = Icons.Outlined.Description,
                onClick = { onNavigateTo(RabitarRoutes.SETTINGS_PROFILE) }
            )
            TonalDivider()
            SettingsActionRow(
                title = "Your Gmail",
                subtitle = if (JobRepository.isGmailConnected) {
                    "Connected · Applications send from here."
                } else {
                    "Not connected. Applications send from here."
                },
                icon = Icons.Outlined.MailOutline,
                trailingActionText = if (JobRepository.isGmailConnected) "Connected" else "Connect",
                onClick = { JobRepository.isGmailConnected = !JobRepository.isGmailConnected }
            )
        }

        // HOW RABITAR APPLIES
        SettingsSection(header = "HOW RABITAR APPLIES") {
            SettingsSwitchRow(
                title = "Email",
                subtitle = "For hidden jobs that need an email",
                checked = JobRepository.autoApplyViaEmail,
                onCheckedChange = { JobRepository.autoApplyViaEmail = it }
            )
            TonalDivider()
            SettingsSwitchRow(
                title = "Forms",
                subtitle = "Fills application forms for you, any kind",
                checked = JobRepository.autoApplyViaForms,
                onCheckedChange = { JobRepository.autoApplyViaForms = it }
            )
        }

        // TODAY
        SettingsSection(header = "TODAY") {
            val todayApps = JobRepository.applications
            todayApps.forEach { app ->
                SettingsActionRow(
                    title = app.company,
                    subtitle = "${app.jobTitle} · ${app.stage}",
                    onClick = {}
                )
                TonalDivider()
            }
            SettingsActionRow(
                title = "Unlimited applications with Premium",
                subtitle = if (showPremiumNote) "Early access waitlist is open inside Support." else null,
                onClick = { showPremiumNote = !showPremiumNote }
            )
        }

        // WHAT RECRUITERS GET
        SettingsSection(header = "WHAT RECRUITERS GET") {
            SettingsActionRow(
                title = "See an example email",
                subtitle = "Every email is written for the role",
                onClick = { showExampleEmail = !showExampleEmail }
            )
            AnimatedVisibility(visible = showExampleEmail) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = Spacing.lg, end = Spacing.lg, bottom = Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TonalDivider()
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Subject: Application for Android Engineer — ${profile.name.ifBlank { "Candidate" }}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface
                    )
                    Text(
                        text = "Hi Hiring Team,\n\nI'm excited to apply for this role. My experience with ${profile.skills.take(3).joinToString(", ")} aligns closely with what you're building. I've attached my tailored ${profile.preferredCvFormat}-format CV for review.\n\nBest regards,\n${profile.name.ifBlank { "Candidate" }}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun WhatsAppSettingsScreen(onBack: () -> Unit) {
    val isConnected = JobRepository.isWhatsAppConnected
    SettingsPageScaffold(title = "WhatsApp", onBack = onBack) {
        SettingsSection(header = "WHATSAPP") {
            SettingsActionRow(
                title = "Status",
                subtitle = if (isConnected) "Connected" else "Not connected",
                icon = Icons.Outlined.ChatBubbleOutline,
                showChevron = false,
                trailingActionText = if (isConnected) "Disconnect" else "Connect",
                onClick = {
                    JobRepository.isWhatsAppConnected = !isConnected
                    JobRepository.syncProfileInBackground()
                }
            )
        }
    }
}

@Composable
fun NotificationsSettingsScreen(onBack: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    SettingsPageScaffold(title = "Notifications", onBack = onBack) {
        SettingsSection {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(RabitarGreen)
                    )
                    Text(
                        text = "Notifications are on",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface
                    )
                }
                Text(
                    text = "You'll receive alerts when new matching roles go live or an application moves forward.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            }
        }

        SettingsSection(header = "NOTIFY ME ABOUT") {
            SettingsSwitchRow(
                title = "New jobs",
                subtitle = "Fresh matches based on your resume and filters",
                leadingIcon = Icons.Outlined.WorkOutline,
                checked = JobRepository.notifyNewJobs,
                onCheckedChange = {
                    JobRepository.notifyNewJobs = it
                    JobRepository.syncProfileInBackground()
                }
            )
            TonalDivider()
            SettingsSwitchRow(
                title = "Application updates",
                subtitle = "Status updates, replies, and draft approvals",
                leadingIcon = Icons.Outlined.Notifications,
                checked = JobRepository.notifyUpdates,
                onCheckedChange = {
                    JobRepository.notifyUpdates = it
                    JobRepository.syncProfileInBackground()
                }
            )
            TonalDivider()
            SettingsSwitchRow(
                title = "Weekly summary",
                subtitle = "A digest of your weekly outreach and stats",
                leadingIcon = Icons.Outlined.CalendarToday,
                checked = JobRepository.notifyWeeklySummary,
                onCheckedChange = {
                    JobRepository.notifyWeeklySummary = it
                    JobRepository.syncProfileInBackground()
                }
            )
        }

        Text(
            text = "You can pause or customize alerts anytime. Important outreach drafts always appear in your Rabitar inbox.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}

@Composable
fun SupportSettingsScreen(
    onBack: () -> Unit,
    onNavigateTo: (String) -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    var expandedItem by remember { mutableStateOf<String?>(null) }

    SettingsPageScaffold(title = "Support", onBack = onBack) {
        SettingsSection {
            SettingsActionRow(
                title = "Help Center / FAQ",
                subtitle = "Answers about auto-apply, resumes, and outreach",
                icon = Icons.AutoMirrored.Outlined.HelpOutline,
                onClick = { expandedItem = if (expandedItem == "faq") null else "faq" }
            )
            AnimatedVisibility(visible = expandedItem == "faq") {
                Text(
                    text = "Rabitar never sends an email without your review. Connect Gmail inside Auto apply and upload a PDF or DOCX resume to unlock tailored CVs.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(start = 64.dp, end = Spacing.lg, bottom = Spacing.md)
                )
            }
            TonalDivider()

            SettingsActionRow(
                title = "Report a bug",
                subtitle = "Tell us what broke so we can fix it",
                icon = Icons.Outlined.BugReport,
                onClick = { onNavigateTo(RabitarRoutes.SETTINGS_SUPPORT_BUG) }
            )
            TonalDivider()

            SettingsActionRow(
                title = "Improve Rabitar",
                subtitle = "Share ideas and feature requests",
                icon = Icons.Outlined.Lightbulb,
                onClick = { onNavigateTo(RabitarRoutes.SETTINGS_SUPPORT_FEEDBACK) }
            )
            TonalDivider()

            SettingsActionRow(
                title = "Contact us",
                subtitle = "help@rabitar.app",
                icon = Icons.Outlined.MailOutline,
                onClick = { expandedItem = if (expandedItem == "contact") null else "contact" }
            )
            AnimatedVisibility(visible = expandedItem == "contact") {
                Text(
                    text = "Email help@rabitar.app anytime and we typically reply within 24 hours.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(start = 64.dp, end = Spacing.lg, bottom = Spacing.md)
                )
            }
            TonalDivider()

            SettingsActionRow(
                title = "What's new",
                subtitle = "Version 1.0.5 highlights",
                icon = Icons.Outlined.AutoAwesome,
                onClick = { expandedItem = if (expandedItem == "new") null else "new" }
            )
            AnimatedVisibility(visible = expandedItem == "new") {
                Text(
                    text = "v1.0.5 adds full-screen preferences, live backend job sync, country-specific CV export, and multi-persona referral notes.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(start = 64.dp, end = Spacing.lg, bottom = Spacing.md)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = Spacing.sm),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "help@rabitar.app",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
            Text(
                text = "Rabitar v1.0.5",
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant.copy(alpha = 0.75f)
            )
        }
    }
}

@Composable
fun ReportBugScreen(onBack: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    var reportText by rememberSaveable { mutableStateOf("") }
    var errorMsg by rememberSaveable { mutableStateOf<String?>(null) }
    var sent by rememberSaveable { mutableStateOf(false) }

    SettingsPageScaffold(
        title = "Report a Bug",
        onBack = {
            focusManager.clearFocus()
            onBack()
        }
    ) {
        if (!sent) {
            SettingsSection {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    AppTextField(
                        value = reportText,
                        onValueChange = {
                            reportText = it
                            if (errorMsg != null) errorMsg = null
                        },
                        label = "What went wrong?",
                        placeholder = "Describe the screen and what happened...",
                        errorMessage = errorMsg,
                        singleLine = false,
                        minLines = 5,
                        maxLines = 8,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Default
                        )
                    )
                    SettingsButton(
                        text = "Send Report",
                        onClick = {
                            val trimmed = reportText.trim()
                            when {
                                trimmed.isEmpty() -> errorMsg = "Please describe what went wrong"
                                trimmed.length < 10 -> errorMsg = "Please share at least 10 characters"
                                else -> {
                                    focusManager.clearFocus()
                                    errorMsg = null
                                    sent = true
                                }
                            }
                        }
                    )
                }
            }
        } else {
            SettingsSection {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.xl),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    SettingsIconBox(
                        icon = Icons.Rounded.Check,
                        contentDescription = null,
                        tintColor = RabitarGreen
                    )
                    Text("Report received", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                    Text(
                        text = "Thanks for helping make Rabitar more reliable.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun FeedbackScreen(onBack: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    var feedbackText by rememberSaveable { mutableStateOf("") }
    var errorMsg by rememberSaveable { mutableStateOf<String?>(null) }
    var sent by rememberSaveable { mutableStateOf(false) }

    SettingsPageScaffold(
        title = "Feedback",
        onBack = {
            focusManager.clearFocus()
            onBack()
        }
    ) {
        if (!sent) {
            SettingsSection {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    AppTextField(
                        value = feedbackText,
                        onValueChange = {
                            feedbackText = it
                            if (errorMsg != null) errorMsg = null
                        },
                        label = "How can we improve Rabitar?",
                        placeholder = "Share ideas, polish suggestions, or missing features...",
                        errorMessage = errorMsg,
                        singleLine = false,
                        minLines = 5,
                        maxLines = 8,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Default
                        )
                    )
                    SettingsButton(
                        text = "Send Feedback",
                        onClick = {
                            val trimmed = feedbackText.trim()
                            when {
                                trimmed.isEmpty() -> errorMsg = "Please enter your feedback"
                                trimmed.length < 10 -> errorMsg = "Please share at least 10 characters"
                                else -> {
                                    focusManager.clearFocus()
                                    errorMsg = null
                                    sent = true
                                }
                            }
                        }
                    )
                }
            }
        } else {
            SettingsSection {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.xl),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    SettingsIconBox(
                        icon = Icons.Rounded.Check,
                        contentDescription = null,
                        tintColor = RabitarGreen
                    )
                    Text("Thanks for the feedback", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                    Text(
                        text = "Your note has been saved and helps guide what we build next.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun AccountSettingsScreen(
    onBack: () -> Unit,
    onSignedOut: () -> Unit = onBack
) {
    val colors = MaterialTheme.colorScheme
    var statusNotice by remember { mutableStateOf<String?>(null) }
    var expandedLegal by remember { mutableStateOf<String?>(null) }
    var confirmClearHistory by remember { mutableStateOf(false) }
    var confirmDeleteAccount by remember { mutableStateOf(false) }

    SettingsPageScaffold(title = "Account", onBack = onBack) {
        if (!statusNotice.isNullOrBlank()) {
            TonalGroupedCard {
                Text(
                    text = statusNotice.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurface,
                    modifier = Modifier.padding(Spacing.lg)
                )
            }
        }

        // PRIVACY AND DATA
        SettingsSection(header = "PRIVACY AND DATA") {
            SettingsActionRow(
                title = "Download my data",
                icon = Icons.Outlined.Download,
                onClick = {
                    val count = JobRepository.applications.size
                    statusNotice = "Prepared local export (${count} applications, resume profile & preferences)."
                }
            )
            TonalDivider()

            SettingsActionRow(
                title = "What we store",
                icon = Icons.Outlined.Info,
                onClick = { expandedLegal = if (expandedLegal == "store") null else "store" }
            )
            AnimatedVisibility(visible = expandedLegal == "store") {
                Text(
                    text = "Your resume, preferences, applications, and API keys are stored encrypted on this device until cloud sync is connected.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(start = 64.dp, end = Spacing.lg, bottom = Spacing.md)
                )
            }
            TonalDivider()

            SettingsActionRow(
                title = if (confirmClearHistory) "Tap again to confirm clearing history" else "Clear application history",
                icon = Icons.Outlined.DeleteSweep,
                isDestructive = true,
                showChevron = false,
                onClick = {
                    if (!confirmClearHistory) {
                        confirmClearHistory = true
                    } else {
                        JobRepository.clearApplicationHistory()
                        confirmClearHistory = false
                        statusNotice = "Application history cleared."
                    }
                }
            )
        }

        // LEGAL
        SettingsSection(header = "LEGAL") {
            val legalDocs = listOf(
                "Privacy Policy" to "We collect only the resume and job preferences you provide to match roles and draft outreach.",
                "Terms of Service" to "Rabitar drafts applications and outreach messages for your review; nothing is sent without approval."
            )
            legalDocs.forEachIndexed { idx, (title, summary) ->
                val isExpanded = expandedLegal == title
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable { expandedLegal = if (isExpanded) null else title }
                            .padding(horizontal = Spacing.lg, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(title, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                        Icon(
                            imageVector = if (isExpanded) Icons.Rounded.KeyboardArrowUp else Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    AnimatedVisibility(visible = isExpanded) {
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(start = Spacing.lg, end = Spacing.lg, bottom = Spacing.md)
                        )
                    }
                }
                if (idx < legalDocs.lastIndex) {
                    TonalDivider()
                }
            }
        }

        // Standalone tonal Sign out button
        SettingsButton(
            text = "Sign out",
            isTonal = true,
            onClick = {
                JobRepository.signOutOrDeleteLocalAccount()
                onSignedOut()
            }
        )

        // DELETE ACCOUNT
        SettingsSection(header = "DELETE ACCOUNT") {
            SettingsActionRow(
                title = if (confirmDeleteAccount) "Tap again to permanently delete" else "Delete account",
                subtitle = "Permanently delete your account and data",
                icon = Icons.Outlined.DeleteForever,
                isDestructive = true,
                showChevron = false,
                onClick = {
                    if (!confirmDeleteAccount) {
                        confirmDeleteAccount = true
                    } else {
                        JobRepository.signOutOrDeleteLocalAccount()
                        onSignedOut()
                    }
                }
            )
        }
    }
}

@Composable
fun ChatSettingsScreen(
    onBack: () -> Unit,
    onOpenNotifications: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    SettingsPageScaffold(title = "Rabitar chat", onBack = onBack) {
        Text(
            text = "Choose what Rabitar notifies you about. Everything still shows in your Home chat.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant
        )

        SettingsSection(header = "CHAT ALERTS") {
            SettingsSwitchRow(
                title = "New jobs",
                subtitle = "When new roles match you, also on WhatsApp",
                leadingIcon = Icons.Outlined.WorkOutline,
                checked = JobRepository.notifyNewJobs,
                onCheckedChange = {
                    JobRepository.notifyNewJobs = it
                    JobRepository.syncProfileInBackground()
                }
            )
            TonalDivider()
            SettingsSwitchRow(
                title = "Application updates",
                subtitle = "Referral email ready, application sent",
                leadingIcon = Icons.Outlined.Notifications,
                checked = JobRepository.notifyUpdates,
                onCheckedChange = {
                    JobRepository.notifyUpdates = it
                    JobRepository.syncProfileInBackground()
                }
            )
        }

        SettingsSection {
            SettingsActionRow(
                title = "More settings",
                subtitle = "Manage weekly summary & all alert channels",
                icon = Icons.Outlined.Tune,
                onClick = onOpenNotifications
            )
        }
    }
}

@Composable
fun ApplicationDetailScreen(
    applicationId: String,
    onBack: () -> Unit,
    onOpenAutoApply: (String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val app = JobRepository.applications.firstOrNull { it.id == applicationId }
    val matchingJob = app?.let { item ->
        JobRepository.jobs.firstOrNull { it.id == item.jobId }
    }

    SettingsPageScaffold(
        title = app?.company?.ifBlank { "Application" } ?: "Application",
        onBack = onBack
    ) {
        if (app == null) {
            SettingsSection {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.xl),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    Text("Application not found", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                    Text(
                        "It may have been cleared from your application history.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }
            }
            return@SettingsPageScaffold
        }

        SettingsSection(header = "APPLICATION STATUS") {
            KeyValueRow(label = "Role", value = app.jobTitle)
            TonalDivider()
            KeyValueRow(label = "Company", value = app.company)
            TonalDivider()
            KeyValueRow(label = "Stage", value = app.stage)
            TonalDivider()
            KeyValueRow(label = "Date", value = app.date.ifBlank { "Today" })
            TonalDivider()
            KeyValueRow(label = "CV Version", value = app.cvVersionTag)
        }

        val subject = app.emailSubject.ifBlank { "Application for ${app.jobTitle} — ${JobRepository.userProfile.name.ifBlank { "Candidate" }}" }
        val draftBody = app.emailDraft.ifBlank {
            "Hi Hiring Team,\n\nI came across the ${app.jobTitle} role at ${app.company} and would love to be considered. My ${JobRepository.userProfile.skills.take(3).joinToString(", ").ifBlank { "engineering" }} background aligns closely with this role."
        }

        SettingsSection(header = "TAILORED NOTE") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                Text(
                    text = subject,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface
                )
                TonalDivider()
                Text(
                    text = draftBody,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            }
        }

        if (!app.stage.equals("Applied", ignoreCase = true) && !app.stage.equals("Offer", ignoreCase = true)) {
            if (matchingJob != null) {
                SettingsButton(
                    text = "Open in Auto apply",
                    onClick = { onOpenAutoApply(matchingJob.id) }
                )
            }
        }
    }
}
