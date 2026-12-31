package com.rabitar.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rabitar.app.data.repository.JobRepository
import com.rabitar.app.domain.usecase.CvGenerator
import com.rabitar.app.ui.components.AppTextField
import com.rabitar.app.ui.components.PrimaryButton
import com.rabitar.app.ui.components.RabitarFilterChip
import com.rabitar.app.ui.components.RabitarToggle
import com.rabitar.app.ui.components.SettingsIconBox
import com.rabitar.app.ui.theme.CardShape
import com.rabitar.app.ui.theme.PillShape
import com.rabitar.app.ui.theme.RabitarGreen
import com.rabitar.app.ui.theme.RabitarSectionHeader
import com.rabitar.app.ui.theme.Spacing
import kotlinx.coroutines.CancellationException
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
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                HorizontalDivider(color = colors.outline, thickness = 1.dp)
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
private fun SettingsGroupedCard(
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = CardShape,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            content = content
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = Spacing.lg, vertical = Spacing.md),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
        }
        RabitarToggle(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
fun ProfilePreferencesScreen(onBack: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    val profile = JobRepository.userProfile
    val cvFormats = listOf("India", "US", "UK", "EU")
    val context = LocalContext.current
    val cvScope = rememberCoroutineScope()

    var draftFullName by rememberSaveable(profile.name) { mutableStateOf(profile.name) }
    var fullNameError by rememberSaveable { mutableStateOf<String?>(null) }
    var nameSavedFeedback by remember { mutableStateOf(false) }
    var generatingVersionId by remember { mutableStateOf<String?>(null) }
    var cvFeedback by remember { mutableStateOf<String?>(null) }

    fun saveProfileName() {
        val trimmed = draftFullName.trim()
        if (trimmed.length < 2) {
            fullNameError = "Enter your full name"
            return
        }
        focusManager.clearFocus()
        fullNameError = null
        JobRepository.userProfile = JobRepository.userProfile.copy(name = trimmed)
        nameSavedFeedback = true
    }

    SettingsPageScaffold(
        title = "Profile & Preferences",
        onBack = {
            focusManager.clearFocus()
            onBack()
        }
    ) {
        SettingsGroupedCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                AppTextField(
                    value = draftFullName,
                    onValueChange = {
                        draftFullName = it
                        if (fullNameError != null) fullNameError = null
                        if (nameSavedFeedback) nameSavedFeedback = false
                    },
                    label = "Full name",
                    placeholder = "Enter your full name",
                    errorMessage = fullNameError,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { saveProfileName() })
                )
                PrimaryButton(
                    text = if (nameSavedFeedback) "Saved" else "Save",
                    onClick = { saveProfileName() }
                )
            }
        }

        SettingsGroupedCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                Text(
                    text = "Country CV & Version History",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    items(cvFormats) { fmt ->
                        RabitarFilterChip(
                            label = fmt,
                            selected = profile.preferredCvFormat == fmt,
                            onClick = { JobRepository.setPreferredCvFormat(fmt) }
                        )
                    }
                }
            }

            HorizontalDivider(color = colors.outline, thickness = 1.dp)

            JobRepository.resumeVersions.forEachIndexed { index, version ->
                val isGenerating = generatingVersionId == version.id
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable(enabled = generatingVersionId == null) {
                            cvFeedback = null
                            generatingVersionId = version.id
                            cvScope.launch {
                                try {
                                    val file = withContext(Dispatchers.IO) {
                                        CvGenerator.generateForVersion(context, profile, version)
                                    }
                                    CvGenerator.openOrShareCv(context, file, share = false).onFailure {
                                        cvFeedback = "Couldn't open PDF on this device."
                                    }
                                } catch (ce: CancellationException) {
                                    throw ce
                                } catch (_: Exception) {
                                    cvFeedback = "Couldn't generate CV PDF right now."
                                } finally {
                                    generatingVersionId = null
                                }
                            }
                        }
                        .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = colors.primary
                        )
                    } else {
                        SettingsIconBox(
                            icon = Icons.Outlined.Description,
                            contentDescription = "Open CV PDF"
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = version.targetRole,
                            color = colors.onSurface,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${version.company} · ${version.createdAt}",
                            color = colors.onSurfaceVariant,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.surfaceVariant)
                            .border(1.dp, colors.outline, RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = version.versionTag,
                            color = colors.onSurface,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                if (index < JobRepository.resumeVersions.lastIndex) {
                    HorizontalDivider(color = colors.outline, thickness = 1.dp)
                }
            }

            val feedback = cvFeedback
            if (!feedback.isNullOrBlank()) {
                HorizontalDivider(color = colors.outline, thickness = 1.dp)
                Text(
                    text = feedback,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.error,
                    modifier = Modifier.padding(Spacing.lg)
                )
            }
        }
    }
}

@Composable
fun RecruiterVisibilityScreen(onBack: () -> Unit) {
    val isRecruiterVisible = JobRepository.isRecruiterVisible
    SettingsPageScaffold(
        title = "Recruiter Visibility",
        onBack = onBack
    ) {
        SettingsGroupedCard {
            SettingsSwitchRow(
                title = "Public profile",
                subtitle = if (isRecruiterVisible) {
                    "Recruiters can find your profile."
                } else {
                    "Only roles you apply to see you."
                },
                checked = isRecruiterVisible,
                onCheckedChange = { JobRepository.isRecruiterVisible = it }
            )
        }

        PrimaryButton(
            text = "Done",
            onClick = onBack
        )
    }
}

@Composable
fun AutoApplySettingsScreen(onBack: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    SettingsPageScaffold(
        title = "Auto apply",
        onBack = onBack
    ) {
        SettingsGroupedCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.surfaceVariant)
                            .border(1.dp, colors.outline, RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "R",
                            color = colors.onSurface,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp
                        )
                    }
                    Text("•••", color = colors.onSurfaceVariant, fontSize = 18.sp)
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.surfaceVariant)
                            .border(1.dp, colors.outline, RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MailOutline,
                            contentDescription = "Gmail",
                            tint = colors.onSurface,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Text(
                    text = "Connect your Gmail",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "I send your applications from your own Gmail, so recruiters hear from you directly.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            HorizontalDivider(color = colors.outline, thickness = 1.dp)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.lg),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = RabitarGreen,
                    modifier = Modifier.size(22.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Send emails as applications",
                        color = colors.onSurface,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "Only the ones you see and approve",
                        color = colors.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }
            }

            HorizontalDivider(color = colors.outline, thickness = 1.dp)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.lg),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceVariant)
                        .border(1.dp, colors.outline, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Read your emails or drafts",
                        color = colors.onSurface,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "I can't open your inbox, ever",
                        color = colors.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            PrimaryButton(
                text = if (JobRepository.isGmailConnected) "Gmail Connected" else "Connect Gmail",
                onClick = {
                    JobRepository.isGmailConnected = true
                    onBack()
                }
            )
            Text(
                text = "You only do this once, or connect it later.",
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .clickable { onBack() }
                    .wrapContentHeight(Alignment.CenterVertically)
            )
        }
    }
}

@Composable
fun WhatsAppSettingsScreen(onBack: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val isConnected = JobRepository.isWhatsAppConnected
    SettingsPageScaffold(
        title = "WhatsApp",
        onBack = onBack
    ) {
        SettingsGroupedCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = null,
                        tint = colors.onSurface,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Text(
                    text = "Get urgent matches on WhatsApp",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "When a job that closely matches your resume goes live, I'll message you on WhatsApp so you can apply before others do.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            HorizontalDivider(color = colors.outline, thickness = 1.dp)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.lg),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Status",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface
                )
                Text(
                    text = if (isConnected) "Connected" else "Not connected",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            PrimaryButton(
                text = if (isConnected) "Disconnect WhatsApp" else "Connect WhatsApp",
                onClick = {
                    JobRepository.isWhatsAppConnected = !isConnected
                    if (!isConnected) onBack()
                }
            )
            Text(
                text = "Maybe later",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .clickable { onBack() }
                    .wrapContentHeight(Alignment.CenterVertically)
            )
        }
    }
}

@Composable
fun NotificationsSettingsScreen(onBack: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    SettingsPageScaffold(
        title = "Notifications",
        onBack = onBack
    ) {
        SettingsGroupedCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.lg),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SettingsIconBox(
                    icon = Icons.Outlined.Notifications,
                    contentDescription = null
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Notifications are on",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface
                    )
                    Text(
                        text = "Rabitar can reach you on this phone.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Text(
                text = "NOTIFY ME ABOUT",
                style = MaterialTheme.typography.labelSmall,
                color = RabitarSectionHeader
            )
            SettingsGroupedCard {
                SettingsSwitchRow(
                    title = "New jobs",
                    subtitle = "When new roles match you, in the app and on WhatsApp",
                    checked = JobRepository.notifyNewJobs,
                    onCheckedChange = { JobRepository.notifyNewJobs = it }
                )
                HorizontalDivider(color = colors.outline, thickness = 1.dp)
                SettingsSwitchRow(
                    title = "Application updates",
                    subtitle = "When a referral email is ready, or an application is sent",
                    checked = JobRepository.notifyUpdates,
                    onCheckedChange = { JobRepository.notifyUpdates = it }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SupportSettingsScreen(onBack: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    val categories = listOf("Bug", "Feedback", "Other")
    var category by rememberSaveable { mutableStateOf("Bug") }
    var message by rememberSaveable { mutableStateOf("") }
    var messageError by rememberSaveable { mutableStateOf<String?>(null) }
    var submitted by rememberSaveable { mutableStateOf(false) }

    SettingsPageScaffold(
        title = "Support",
        onBack = {
            focusManager.clearFocus()
            onBack()
        }
    ) {
        if (!submitted) {
            SettingsGroupedCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    Text(
                        text = "Category",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                    ) {
                        categories.forEach { option ->
                            val isSelected = category == option
                            RabitarFilterChip(
                                label = option,
                                selected = isSelected,
                                onClick = { category = option },
                                modifier = Modifier.semantics {
                                    role = Role.RadioButton
                                    selected = isSelected
                                }
                            )
                        }
                    }
                }

                HorizontalDivider(color = colors.outline, thickness = 1.dp)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    AppTextField(
                        value = message,
                        onValueChange = {
                            message = it
                            if (messageError != null) messageError = null
                        },
                        label = "Message",
                        placeholder = when (category) {
                            "Bug" -> "Describe what went wrong..."
                            "Feedback" -> "Share what could be better..."
                            else -> "How can we help?"
                        },
                        errorMessage = messageError,
                        singleLine = false,
                        minLines = 3,
                        maxLines = 6,
                        shape = CardShape,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Default
                        )
                    )

                    PrimaryButton(
                        text = "Submit",
                        onClick = {
                            val trimmed = message.trim()
                            when {
                                trimmed.isEmpty() -> messageError = "Please enter a message"
                                trimmed.length < 10 -> messageError = "Please share at least 10 characters"
                                else -> {
                                    focusManager.clearFocus()
                                    messageError = null
                                    submitted = true
                                }
                            }
                        }
                    )
                }
            }
        } else {
            SettingsGroupedCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.xl),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(PillShape)
                            .background(colors.surfaceVariant)
                            .border(1.dp, colors.outline, PillShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = RabitarGreen,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Text(
                        text = "Thanks for the note",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface
                    )
                    Text(
                        text = "Got your $category note. Saved locally on this device.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    PrimaryButton(
                        text = "Done",
                        onClick = onBack
                    )
                }
            }
        }
    }
}

@Composable
fun AccountSettingsScreen(onBack: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val profile = JobRepository.userProfile
    val legalItems = listOf(
        "Privacy Policy" to "Your profile and CV stay on this device until cloud sync is enabled.",
        "Terms of Service" to "Applications and outreach are drafted for review and sent only after your approval.",
        "Data & CV Storage" to "Master and tailored CV versions are currently stored locally on this phone."
    )
    var selectedLegalItem by remember { mutableStateOf<String?>(null) }

    SettingsPageScaffold(
        title = "Account",
        onBack = onBack
    ) {
        SettingsGroupedCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.lg),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SettingsIconBox(
                    icon = Icons.Outlined.PersonOutline,
                    contentDescription = null
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = profile.name.ifBlank { "Rabitar member" },
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface
                    )
                    Text(
                        text = profile.email.ifBlank { "No email added yet" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }

        SettingsGroupedCard {
            legalItems.forEachIndexed { index, (title, summary) ->
                val expanded = selectedLegalItem == title
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable {
                                selectedLegalItem = if (expanded) null else title
                            }
                            .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = Spacing.sm)
                        )
                        Icon(
                            imageVector = if (expanded) {
                                Icons.Rounded.KeyboardArrowUp
                            } else {
                                Icons.Rounded.KeyboardArrowDown
                            },
                            contentDescription = if (expanded) "Collapse" else "Expand",
                            tint = colors.onSurfaceVariant
                        )
                    }
                    if (expanded) {
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(
                                start = Spacing.lg,
                                end = Spacing.lg,
                                bottom = Spacing.md
                            )
                        )
                    }
                }
                if (index < legalItems.lastIndex) {
                    HorizontalDivider(color = colors.outline, thickness = 1.dp)
                }
            }
        }

        PrimaryButton(
            text = "Done",
            onClick = onBack
        )
    }
}
