package com.rabitar.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.rabitar.app.ui.components.AppIconTile
import com.rabitar.app.ui.components.AppTextField
import com.rabitar.app.ui.components.PrimaryButton
import com.rabitar.app.ui.components.RabitarFilterChip
import com.rabitar.app.ui.components.SegmentedPillBar
import com.rabitar.app.ui.theme.CardShape
import com.rabitar.app.ui.theme.PillShape
import com.rabitar.app.ui.theme.RabitarDark
import com.rabitar.app.ui.theme.RabitarGreen
import com.rabitar.app.ui.theme.RabitarLime
import com.rabitar.app.ui.theme.Spacing

@Composable
fun ProfileScreen(onOpenConnectGmail: () -> Unit = {}) {
    val colors = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    val profile = JobRepository.userProfile
    val sentCount = JobRepository.applications.count { it.stage == "Applied" || it.stage == "Offer" }
    val fillingCount = JobRepository.applications.count { it.stage == "Filling" }
    var showWhatsAppModal by remember { mutableStateOf(false) }
    var showResumeVersionsSheet by remember { mutableStateOf(false) }
    var draftFullName by rememberSaveable { mutableStateOf(profile.name) }
    var fullNameError by rememberSaveable { mutableStateOf<String?>(null) }
    var isRecruiterVisible by rememberSaveable { mutableStateOf(true) }
    var showRecruiterVisibilityModal by remember { mutableStateOf(false) }
    var showAccountModal by remember { mutableStateOf(false) }
    var selectedLegalItem by remember { mutableStateOf<String?>(null) }
    var showSupportModal by rememberSaveable { mutableStateOf(false) }
    var supportCategory by rememberSaveable { mutableStateOf("Bug") }
    var supportMessage by rememberSaveable { mutableStateOf("") }
    var supportMessageError by rememberSaveable { mutableStateOf<String?>(null) }
    var supportSubmitted by rememberSaveable { mutableStateOf(false) }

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

        // Membership ID Card Banner (Unified CardShape 28dp)
        item {
            Surface(
                shape = CardShape,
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
                        .clip(CardShape)
                        .background(colors.surface)
                        .border(1.dp, colors.outline, CardShape)
                ) {
                    PreferenceRow(
                        Icons.Rounded.PersonOutline,
                        "Profile & Preferences",
                        "${profile.preferredCvFormat} CV · ${JobRepository.resumeVersions.size} versions"
                    ) {
                        draftFullName = profile.name
                        fullNameError = null
                        showResumeVersionsSheet = true
                    }
                    HorizontalDivider(color = colors.outline)
                    PreferenceRow(
                        Icons.Rounded.Visibility,
                        "Recruiter Visibility",
                        if (isRecruiterVisible) "Public" else "Hidden"
                    ) { showRecruiterVisibilityModal = true }
                    HorizontalDivider(color = colors.outline)
                    PreferenceRow(
                        Icons.Rounded.MailOutline,
                        "Auto apply",
                        if (JobRepository.isGmailConnected) "Gmail connected" else "Gmail not connected",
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
                        .clip(CardShape)
                        .background(colors.surface)
                        .border(1.dp, colors.outline, CardShape)
                ) {
                    PreferenceRow(Icons.Rounded.SupportAgent, "Support", "Help & feedback") {
                        supportCategory = "Bug"
                        supportMessage = ""
                        supportMessageError = null
                        supportSubmitted = false
                        showSupportModal = true
                    }
                    HorizontalDivider(color = colors.outline)
                    PreferenceRow(Icons.Rounded.Security, "Account", "Privacy & legal") {
                        selectedLegalItem = null
                        showAccountModal = true
                    }
                }
            }
        }
    }

    // "Get urgent matches on WhatsApp" modal (from video 00:06)
    if (showWhatsAppModal) {
        BackHandler { showWhatsAppModal = false }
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
                Box(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = null, tint = colors.onSurface, modifier = Modifier.size(26.dp))
                    }
                    AppIconTile(
                        icon = Icons.Rounded.Close,
                        contentDescription = "Close",
                        modifier = Modifier.align(Alignment.TopEnd),
                        onClick = { showWhatsAppModal = false }
                    )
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

    // Profile & Preferences (editable Full name + Country CV & Version History) modal
    if (showResumeVersionsSheet) {
        val cvFormats = listOf("India", "US", "UK", "EU")
        val context = LocalContext.current
        val cvScope = rememberCoroutineScope()
        var generatingVersionId by remember { mutableStateOf<String?>(null) }
        var cvFeedback by remember { mutableStateOf<String?>(null) }
        val dismiss = {
            focusManager.clearFocus()
            cvFeedback = null
            showResumeVersionsSheet = false
        }
        fun saveProfileName() {
            val trimmed = draftFullName.trim()
            if (trimmed.length < 2) {
                fullNameError = "Enter your full name"
                return
            }
            focusManager.clearFocus()
            fullNameError = null
            JobRepository.userProfile = JobRepository.userProfile.copy(name = trimmed)
            showResumeVersionsSheet = false
        }

        BackHandler { dismiss() }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(RabitarDark.copy(alpha = 0.55f))
                .imePadding()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { dismiss() },
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .padding(horizontal = Spacing.xl, vertical = Spacing.lg)
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {},
                shape = CardShape,
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(Spacing.xl),
                    verticalArrangement = Arrangement.spacedBy(Spacing.lg)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Profile & Preferences",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = Spacing.sm)
                        )
                        AppIconTile(
                            icon = Icons.Rounded.Close,
                            contentDescription = "Close",
                            onClick = dismiss
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        AppTextField(
                            value = draftFullName,
                            onValueChange = {
                                draftFullName = it
                                if (fullNameError != null) fullNameError = null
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
                            text = "Save",
                            onClick = { saveProfileName() }
                        )
                    }

                    HorizontalDivider(color = colors.outline)

                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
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

                    HorizontalDivider(color = colors.outline)

                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        JobRepository.resumeVersions.forEach { version ->
                            val isGenerating = generatingVersionId == version.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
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
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isGenerating) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = colors.primary
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Description,
                                        contentDescription = "Open CV PDF",
                                        tint = colors.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = version.targetRole,
                                        color = colors.onSurface,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${version.company} · ${version.createdAt}",
                                        color = colors.onSurfaceVariant,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(colors.surfaceVariant)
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
                        }
                        val feedback = cvFeedback
                        if (!feedback.isNullOrBlank()) {
                            Text(
                                text = feedback,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.error
                            )
                        }
                    }
                }
            }
        }
    }

    // Recruiter Visibility toggle modal
    if (showRecruiterVisibilityModal) {
        BackHandler { showRecruiterVisibilityModal = false }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(RabitarDark.copy(alpha = 0.55f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { showRecruiterVisibilityModal = false },
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .padding(horizontal = Spacing.xl)
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {},
                shape = CardShape,
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(Spacing.xl),
                    verticalArrangement = Arrangement.spacedBy(Spacing.lg)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Recruiter visibility",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = Spacing.sm)
                        )
                        AppIconTile(
                            icon = Icons.Rounded.Close,
                            contentDescription = "Close",
                            onClick = { showRecruiterVisibilityModal = false }
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(CardShape)
                            .background(colors.surfaceVariant)
                            .clickable { isRecruiterVisible = !isRecruiterVisible }
                            .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                        ) {
                            Text(
                                text = "Public profile",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface
                            )
                            Text(
                                text = if (isRecruiterVisible) {
                                    "Recruiters can find your profile."
                                } else {
                                    "Only roles you apply to see you."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = isRecruiterVisible,
                            onCheckedChange = { isRecruiterVisible = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.onPrimary,
                                checkedTrackColor = colors.primary,
                                uncheckedThumbColor = colors.onSurfaceVariant,
                                uncheckedTrackColor = colors.surface,
                                uncheckedBorderColor = colors.outline
                            )
                        )
                    }

                    PrimaryButton(
                        text = "Done",
                        onClick = { showRecruiterVisibilityModal = false }
                    )
                }
            }
        }
    }

    // Account (Privacy & legal) modal
    if (showAccountModal) {
        val legalItems = listOf(
            "Privacy Policy" to "Your profile and CV stay on this device until cloud sync is enabled.",
            "Terms of Service" to "Applications and outreach are drafted for review and sent only after your approval.",
            "Data & CV Storage" to "Master and tailored CV versions are currently stored locally on this phone."
        )
        BackHandler { showAccountModal = false }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(RabitarDark.copy(alpha = 0.55f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { showAccountModal = false },
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .padding(horizontal = Spacing.xl)
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {},
                shape = CardShape,
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(Spacing.xl),
                    verticalArrangement = Arrangement.spacedBy(Spacing.lg)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Account",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = Spacing.sm)
                        )
                        AppIconTile(
                            icon = Icons.Rounded.Close,
                            contentDescription = "Close",
                            onClick = { showAccountModal = false }
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CardShape)
                            .background(colors.surfaceVariant)
                            .padding(Spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                    ) {
                        Text(
                            text = profile.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface
                        )
                        Text(
                            text = profile.email,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                    }

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = CardShape,
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.outline)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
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
                                    HorizontalDivider(color = colors.outline)
                                }
                            }
                        }
                    }

                    PrimaryButton(
                        text = "Done",
                        onClick = { showAccountModal = false }
                    )
                }
            }
        }
    }

    if (showSupportModal) {
        SupportModal(
            category = supportCategory,
            onCategorySelected = { supportCategory = it },
            message = supportMessage,
            onMessageChange = {
                supportMessage = it
                if (supportMessageError != null) supportMessageError = null
            },
            messageError = supportMessageError,
            submitted = supportSubmitted,
            onSubmit = {
                val trimmed = supportMessage.trim()
                when {
                    trimmed.isEmpty() -> supportMessageError = "Please enter a message"
                    trimmed.length < 10 -> supportMessageError = "Please share at least 10 characters"
                    else -> {
                        supportMessageError = null
                        supportSubmitted = true
                    }
                }
            },
            onDismiss = { showSupportModal = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SupportModal(
    category: String,
    onCategorySelected: (String) -> Unit,
    message: String,
    onMessageChange: (String) -> Unit,
    messageError: String?,
    submitted: Boolean,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    val dismiss = {
        focusManager.clearFocus()
        onDismiss()
    }
    val categories = listOf("Bug", "Feedback", "Other")

    BackHandler { dismiss() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RabitarDark.copy(alpha = 0.55f))
            .imePadding()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { dismiss() },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .padding(horizontal = Spacing.xl, vertical = Spacing.lg)
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {},
            shape = CardShape,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(Spacing.xl),
                verticalArrangement = Arrangement.spacedBy(Spacing.lg)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Support",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = Spacing.sm)
                    )
                    AppIconTile(
                        icon = Icons.Rounded.Close,
                        contentDescription = "Close",
                        onClick = dismiss
                    )
                }

                if (!submitted) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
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
                                    onClick = { onCategorySelected(option) },
                                    modifier = Modifier.semantics {
                                        role = Role.RadioButton
                                        selected = isSelected
                                    }
                                )
                            }
                        }
                    }

                    AppTextField(
                        value = message,
                        onValueChange = onMessageChange,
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
                            if (trimmed.length >= 10) {
                                focusManager.clearFocus()
                            }
                            onSubmit()
                        }
                    )
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.md)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(PillShape)
                                .background(RabitarGreen.copy(alpha = 0.2f)),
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
                            onClick = dismiss
                        )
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
            .defaultMinSize(minHeight = 48.dp)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        AppIconTile(icon = icon, contentDescription = title)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
            Text(subtitle, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
        }
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.onSurfaceVariant
        )
    }
}
