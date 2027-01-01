package com.rabitar.app.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rabitar.app.data.repository.JobRepository
import com.rabitar.app.domain.usecase.ParsedResume
import com.rabitar.app.domain.usecase.ResumeParser
import com.rabitar.app.ui.components.BackNavButton
import com.rabitar.app.ui.components.ChatBubble
import com.rabitar.app.ui.components.DashedCard
import com.rabitar.app.ui.components.EditorialBanner
import com.rabitar.app.ui.components.InlineActionButton
import com.rabitar.app.ui.components.PrimaryButton
import com.rabitar.app.ui.components.RabitarFilterChip
import com.rabitar.app.ui.components.SegmentedPillBar
import com.rabitar.app.ui.components.TonalGroupedCard
import com.rabitar.app.ui.components.TypingDotsBubble
import com.rabitar.app.ui.theme.CardShape
import com.rabitar.app.ui.theme.PillShape
import com.rabitar.app.ui.theme.RabitarGreen
import com.rabitar.app.ui.theme.RabitarTheme
import com.rabitar.app.ui.theme.Spacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val ResumeMimeTypes = arrayOf(
    "application/pdf",
    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
    "application/msword"
)

private data class OnboardingChatMessage(
    val id: String,
    val text: String,
    val isUser: Boolean
)

private fun queryDisplayName(context: Context, uri: Uri): String? {
    return try {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIndex >= 0 && cursor.moveToFirst()) {
                cursor.getString(nameIndex)?.trim()?.takeIf { it.isNotEmpty() }
            } else {
                null
            }
        }
    } catch (_: Exception) {
        null
    }
}

private fun resolveResumeFileName(context: Context, uri: Uri): String {
    return queryDisplayName(context, uri)
        ?: uri.lastPathSegment
            ?.substringAfterLast('/')
            ?.substringAfterLast(':')
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
        ?: "resume_document"
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun OnboardingFlowScreen(
    onFinished: () -> Unit,
    onBack: () -> Unit = {},
    onSkip: () -> Unit = onFinished
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val messages = remember { mutableStateListOf<OnboardingChatMessage>() }
    var isBotTyping by remember { mutableStateOf(true) }
    var showSourceChips by remember { mutableStateOf(false) }
    var showHiddenPreviewCard by remember { mutableStateOf(false) }
    var showPreferencesSheet by remember { mutableStateOf(false) }
    var preferencesSaved by remember { mutableStateOf(false) }
    var showResumeStep by remember { mutableStateOf(false) }

    var isParsing by remember { mutableStateOf(false) }
    var isParsed by remember { mutableStateOf(false) }
    var parseStatus by remember { mutableStateOf("Reading your experience...") }
    var pickerMessage by remember { mutableStateOf<String?>(null) }
    var selectedResumeUri by remember { mutableStateOf<Uri?>(null) }

    val resumePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) {
            pickerMessage = "No file selected. Tap to choose a PDF or DOCX."
            return@rememberLauncherForActivityResult
        }
        val resolvedName = resolveResumeFileName(context, uri)
        pickerMessage = null
        selectedResumeUri = uri
        JobRepository.userProfile = JobRepository.userProfile.copy(resumeName = resolvedName)
        isParsing = true
    }

    // Initial Conversational Onboarding Greeting + "Where do you look for jobs?"
    LaunchedEffect(Unit) {
        if (messages.isEmpty()) {
            delay(420)
            messages.add(
                OnboardingChatMessage(
                    id = "bot_greet",
                    text = "Hey! I'm Rabitar — I find roles matched to your skills and draft applications for you.",
                    isUser = false
                )
            )
            delay(360)
            messages.add(
                OnboardingChatMessage(
                    id = "bot_source",
                    text = "Where do you look for jobs?",
                    isUser = false
                )
            )
            isBotTyping = false
            showSourceChips = true
        }
    }

    LaunchedEffect(messages.size, isBotTyping, showHiddenPreviewCard, showResumeStep, isParsing, isParsed) {
        val last = listState.layoutInfo.totalItemsCount - 1
        if (last >= 0) {
            listState.animateScrollToItem(last)
        }
    }

    LaunchedEffect(isParsing, selectedResumeUri) {
        if (!isParsing) return@LaunchedEffect
        parseStatus = "Reading your experience..."
        val uri = selectedResumeUri
        val fileName = JobRepository.userProfile.resumeName
        var uploadedRemotely = false
        if (uri != null) {
            val bytes = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                }.getOrNull()
            }
            if (bytes != null && bytes.isNotEmpty()) {
                val mimeType = context.contentResolver.getType(uri) ?: "application/pdf"
                parseStatus = "Spotting your strongest skills..."
                uploadedRemotely = JobRepository.uploadResumeToBackend(
                    fileName = fileName,
                    mimeType = mimeType,
                    bytes = bytes
                )
            }
        }
        if (!uploadedRemotely) {
            val parsed = withContext(Dispatchers.IO) {
                if (uri != null) {
                    ResumeParser.parse(context, uri, fileName)
                } else {
                    ParsedResume(
                        skills = ResumeParser.DEFAULT_FALLBACK_SKILLS,
                        usedFallback = true,
                        detectedFormat = "fallback"
                    )
                }
            }
            parseStatus = "Spotting your strongest skills..."
            delay(280)
            JobRepository.userProfile = JobRepository.userProfile.copy(skills = parsed.skills)
            JobRepository.resumeUploaded = true
            JobRepository.syncProfileInBackground()
        }
        isParsed = true
        isParsing = false
    }

    fun selectJobSource(source: String) {
        if (!showSourceChips) return
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        showSourceChips = false
        JobRepository.userProfile = JobRepository.userProfile.copy(preferredJobSource = source)
        messages.add(OnboardingChatMessage("user_source_${messages.size}", source, isUser = true))
        scope.launch {
            isBotTyping = true
            delay(460)
            isBotTyping = false
            messages.add(
                OnboardingChatMessage(
                    id = "bot_hidden_intro",
                    text = "Nice — most great roles never even hit public boards. Here's how I find hidden openings for you:",
                    isUser = false
                )
            )
            showHiddenPreviewCard = true
            delay(750)
            if (!preferencesSaved) {
                showPreferencesSheet = true
            }
        }
    }

    BackHandler(enabled = true) {
        when {
            showPreferencesSheet -> showPreferencesSheet = false
            else -> onBack()
        }
    }

    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Clean minimal top bar with centered Rabitar icon + wordmark and Skip action
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = Spacing.sm, vertical = Spacing.xs)
            ) {
                BackNavButton(
                    onClick = onBack,
                    modifier = Modifier.align(Alignment.CenterStart)
                )
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "R",
                            color = colors.onSurface,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = "Rabitar",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onBackground
                    )
                }
                TextButton(
                    onClick = onSkip,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(
                        text = "Skip",
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onSurfaceVariant
                    )
                }
            }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.lg),
                    contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        androidx.compose.animation.AnimatedVisibility(
                            visible = true,
                            enter = fadeIn(tween(180)) + expandVertically()
                        ) {
                            ChatBubble(text = msg.text, isUser = msg.isUser)
                        }
                    }

                    if (showHiddenPreviewCard) {
                        item(key = "hidden_jobs_preview") {
                            androidx.compose.animation.AnimatedVisibility(
                                visible = true,
                                enter = fadeIn(tween(220)) + expandVertically()
                            ) {
                                TonalGroupedCard {
                                    EditorialBanner(height = 84.dp) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .clip(PillShape)
                                                .background(colors.surfaceVariant)
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = "Hidden job",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = colors.onSurface
                                            )
                                        }
                                    }
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(Spacing.lg),
                                        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                                    ) {
                                        Text(
                                            text = "Early startup & ATS openings",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.onSurface
                                        )
                                        Text(
                                            text = "Found directly from founder posts, Greenhouse/Lever boards, and referrals — tailored to your preferences.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.onSurfaceVariant
                                        )
                                        if (!preferencesSaved) {
                                            Spacer(modifier = Modifier.height(2.dp))
                                            InlineActionButton(
                                                text = "Set what I'm looking for",
                                                onClick = { showPreferencesSheet = true }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (isBotTyping) {
                        item(key = "bot_typing") {
                            androidx.compose.animation.AnimatedVisibility(
                                visible = true,
                                enter = fadeIn(tween(160)) + expandVertically()
                            ) {
                                TypingDotsBubble()
                            }
                        }
                    }

                    // Resume upload + Start exploring after preferences saved
                    if (showResumeStep) {
                        item(key = "resume_upload_card") {
                            when {
                                !isParsing && !isParsed -> {
                                    DashedCard(
                                        onClick = {
                                            try {
                                                resumePickerLauncher.launch(ResumeMimeTypes)
                                            } catch (_: ActivityNotFoundException) {
                                                pickerMessage = "No document picker found on this device."
                                            }
                                        }
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.UploadFile,
                                                contentDescription = "Upload resume",
                                                tint = colors.onSurface,
                                                modifier = Modifier.size(28.dp)
                                            )
                                            Text(
                                                text = "Add your resume (optional)",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = colors.onSurface
                                            )
                                            Text(
                                                text = "PDF or DOCX · Extracts skills & generates country CVs",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = colors.onSurfaceVariant
                                            )
                                            if (pickerMessage != null) {
                                                Text(
                                                    text = pickerMessage!!,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = colors.error
                                                )
                                            }
                                        }
                                    }
                                }

                                isParsing -> {
                                    TonalGroupedCard {
                                        Row(
                                            modifier = Modifier.padding(Spacing.lg),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(22.dp),
                                                strokeWidth = 2.dp,
                                                color = colors.primary
                                            )
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = JobRepository.userProfile.resumeName,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = colors.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = parseStatus,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = colors.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }

                                else -> {
                                    TonalGroupedCard {
                                        Column(
                                            modifier = Modifier.padding(Spacing.lg),
                                            verticalArrangement = Arrangement.spacedBy(Spacing.md)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .clip(PillShape)
                                                        .background(RabitarGreen.copy(alpha = 0.2f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Check,
                                                        contentDescription = "Done",
                                                        tint = RabitarGreen,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text(
                                                        text = JobRepository.userProfile.resumeName,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = colors.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = "Skills ready",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = colors.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(colors.surfaceVariant)
                                                    .padding(Spacing.md)
                                            ) {
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                                                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                                                ) {
                                                    JobRepository.userProfile.skills.forEach { skill ->
                                                        Box(
                                                            modifier = Modifier
                                                                .clip(PillShape)
                                                                .background(colors.surface)
                                                                .padding(horizontal = Spacing.md, vertical = Spacing.xs)
                                                        ) {
                                                            Text(
                                                                text = skill,
                                                                style = MaterialTheme.typography.labelMedium,
                                                                color = colors.onSurface
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Quick-reply chips OR Continue to Home bar at bottom
                AnimatedVisibility(
                    visible = showSourceChips || (showResumeStep && !isParsing),
                    enter = fadeIn(tween(180)) + slideInVertically { it / 3 },
                    exit = fadeOut(tween(140))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, colors.background, colors.background)
                                )
                            )
                            .navigationBarsPadding()
                            .padding(horizontal = Spacing.lg, vertical = Spacing.md)
                    ) {
                        if (showSourceChips) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                            ) {
                                listOf("LinkedIn", "Naukri", "Internshala", "Everywhere").forEach { source ->
                                    RabitarFilterChip(
                                        label = source,
                                        selected = false,
                                        onClick = { selectJobSource(source) }
                                    )
                                }
                            }
                        } else if (showResumeStep && !isParsing) {
                            PrimaryButton(
                                text = "Start exploring",
                                onClick = onFinished
                            )
                        }
                    }
                }
            }

            // Full-screen "What are you looking for?" Preference Sheet
            AnimatedVisibility(
                visible = showPreferencesSheet,
                enter = slideInVertically(tween(280, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(220)),
                exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(180))
            ) {
                WhatAreYouLookingForSheet(
                    onDismiss = { showPreferencesSheet = false },
                    onSkip = onSkip,
                    onContinue = { workType, openCities, currentCity, roles, gender, dob, pay, stipend, relocate ->
                        JobRepository.userProfile = JobRepository.userProfile.copy(
                            workType = workType,
                            targetLocations = openCities,
                            preferredLocation = openCities.joinToString(", "),
                            location = currentCity,
                            targetRoles = roles,
                            field = roles.firstOrNull().orEmpty(),
                            gender = gender,
                            dateOfBirth = dob,
                            expectedAnnualPay = pay,
                            expectedMonthlyStipend = stipend,
                            openToRelocate = relocate
                        )
                        JobRepository.syncProfileInBackground()
                        preferencesSaved = true
                        showPreferencesSheet = false

                        val summaryText = listOfNotNull(
                            workType,
                            openCities.firstOrNull(),
                            currentCity,
                            roles.firstOrNull()
                        ).joinToString(", ")

                        messages.add(
                            OnboardingChatMessage(
                                id = "user_prefs_summary",
                                text = summaryText,
                                isUser = true
                            )
                        )
                        scope.launch {
                            isBotTyping = true
                            delay(460)
                            isBotTyping = false
                            messages.add(
                                OnboardingChatMessage(
                                    id = "bot_awesome",
                                    text = "That's awesome.",
                                    isUser = false
                                )
                            )
                            delay(240)
                            showResumeStep = true
                        }
                    }
                )
            }
        }
    }

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun WhatAreYouLookingForSheet(
    onDismiss: () -> Unit,
    onSkip: () -> Unit,
    onContinue: (
        workType: String,
        openCities: List<String>,
        currentCity: String,
        roles: List<String>,
        gender: String,
        dob: String,
        expectedPay: String,
        expectedStipend: String,
        relocate: String
    ) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current

    val workTypeOptions = listOf("Internships", "Full time", "Both")
    val openCitiesOptions = listOf(
        "Bangalore", "Mumbai", "Delhi NCR", "Hyderabad", "Pune",
        "Chennai", "Kolkata", "Remote", "Any", "Other"
    )
    val basedCitiesOptions = listOf(
        "Bangalore", "Mumbai", "Delhi NCR", "Hyderabad", "Pune",
        "Chennai", "Kolkata", "Remote", "Somewhere else"
    )
    val roleOptions = listOf(
        "Software Engineering", "Data Science & Analytics", "Product Management",
        "Consulting", "Finance", "Accounting", "Investment Banking",
        "Sales & Business Development", "Marketing & Growth", "Design",
        "Human Resources", "Operations", "Research", "Legal", "Other"
    )
    val genderOptions = listOf("Male", "Female", "Other")
    val payOptions = listOf(
        "Up to 3 LPA", "3 to 5 LPA", "5 to 8 LPA", "8 LPA or more", "No expectation"
    )
    val stipendOptions = listOf(
        "Up to ₹5,000", "₹5,000 to ₹10,000", "₹10,000 to ₹20,000", "₹20,000 or more", "No expectation"
    )
    val relocateOptions = listOf("Yes", "No")

    var workTypeIndex by remember { mutableIntStateOf(-1) }
    var openCities by remember { mutableStateOf(emptyList<String>()) }
    var currentCity by remember { mutableStateOf("") }
    var selectedRoles by remember { mutableStateOf(emptyList<String>()) }
    var genderIndex by remember { mutableIntStateOf(-1) }
    var dobText by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var expectedPay by remember { mutableStateOf("") }
    var expectedStipend by remember { mutableStateOf("") }
    var relocateIndex by remember { mutableIntStateOf(-1) }

    val canContinue = workTypeIndex >= 0 &&
        openCities.isNotEmpty() &&
        currentCity.isNotEmpty() &&
        selectedRoles.isNotEmpty() &&
        genderIndex >= 0 &&
        dobText.isNotEmpty() &&
        expectedPay.isNotEmpty() &&
        expectedStipend.isNotEmpty() &&
        relocateIndex >= 0

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val millis = datePickerState.selectedDateMillis
                        if (millis != null) {
                            dobText = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(millis))
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets.systemBars,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.background)
                    .statusBarsPadding()
                    .padding(horizontal = Spacing.xs, vertical = Spacing.xs)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BackNavButton(onClick = onDismiss)
                    TextButton(
                        onClick = onSkip,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(
                            text = "Skip",
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
                Column(
                    modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "What are you looking for?",
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.onBackground
                    )
                    Text(
                        text = "Change it any time in Settings.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, colors.background, colors.background)
                        )
                    )
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = Spacing.lg, vertical = Spacing.md)
            ) {
                PrimaryButton(
                    text = "Continue",
                    enabled = canContinue,
                    onClick = {
                        onContinue(
                            workTypeOptions[workTypeIndex],
                            openCities,
                            currentCity,
                            selectedRoles,
                            genderOptions[genderIndex],
                            dobText,
                            expectedPay,
                            expectedStipend,
                            relocateOptions[relocateIndex]
                        )
                    }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.lg, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. Internships or full time?
            PreferenceSectionBlock(title = "Internships or full time?") {
                SelectableSegmentedBar(
                    labels = workTypeOptions,
                    selectedIndex = workTypeIndex,
                    onSelect = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        workTypeIndex = it
                    }
                )
            }

            // 2. Which cities are you open to? (multi-select)
            PreferenceSectionBlock(title = "Which cities are you open to?") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    openCitiesOptions.forEach { city ->
                        val isSelected = openCities.contains(city)
                        RabitarFilterChip(
                            label = city,
                            selected = isSelected,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                openCities = if (isSelected) openCities - city else openCities + city
                            }
                        )
                    }
                }
            }

            // 3. Where are you based right now? (single-select)
            PreferenceSectionBlock(title = "Where are you based right now?") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    basedCitiesOptions.forEach { city ->
                        val isSelected = currentCity == city
                        RabitarFilterChip(
                            label = city,
                            selected = isSelected,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                currentCity = city
                            }
                        )
                    }
                }
            }

            // 4. Which roles are you going for? (multi-select)
            PreferenceSectionBlock(title = "Which roles are you going for?") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    roleOptions.forEach { roleName ->
                        val isSelected = selectedRoles.contains(roleName)
                        RabitarFilterChip(
                            label = roleName,
                            selected = isSelected,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedRoles = if (isSelected) selectedRoles - roleName else selectedRoles + roleName
                            }
                        )
                    }
                }
            }

            // 5. Gender
            PreferenceSectionBlock(title = "Gender") {
                SelectableSegmentedBar(
                    labels = genderOptions,
                    selectedIndex = genderIndex,
                    onSelect = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        genderIndex = it
                    }
                )
            }

            // 6. Your date of birth (DatePickerDialog trigger row)
            PreferenceSectionBlock(title = "Your date of birth") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surfaceVariant)
                        .clickable { showDatePicker = true }
                        .padding(horizontal = Spacing.lg),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = dobText.ifBlank { "Select date of birth" },
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (dobText.isBlank()) colors.onSurfaceVariant else colors.onSurface
                    )
                    Icon(
                        imageVector = Icons.Outlined.CalendarToday,
                        contentDescription = "Pick date",
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // 7. Pay you expect per year
            PreferenceSectionBlock(title = "Pay you expect per year") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    payOptions.forEach { opt ->
                        RabitarFilterChip(
                            label = opt,
                            selected = expectedPay == opt,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                expectedPay = opt
                            }
                        )
                    }
                }
            }

            // 8. Stipend you expect per month
            PreferenceSectionBlock(title = "Stipend you expect per month") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    stipendOptions.forEach { opt ->
                        RabitarFilterChip(
                            label = opt,
                            selected = expectedStipend == opt,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                expectedStipend = opt
                            }
                        )
                    }
                }
            }

            // 9. Open to moving cities for a job?
            PreferenceSectionBlock(title = "Open to moving cities for a job?") {
                SelectableSegmentedBar(
                    labels = relocateOptions,
                    selectedIndex = relocateIndex,
                    onSelect = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        relocateIndex = it
                    }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun PreferenceSectionBlock(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = colors.onBackground
        )
        content()
    }
}

@Composable
private fun SelectableSegmentedBar(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    if (selectedIndex >= 0) {
        SegmentedPillBar(
            labels = labels,
            selectedIndex = selectedIndex,
            onSelect = onSelect
        )
    } else {
        // Unselected initial state (#262626 track, no pill selected yet)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surfaceVariant)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            labels.forEachIndexed { idx, label ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelect(idx) }
                        .padding(horizontal = Spacing.sm),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
