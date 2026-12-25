package com.rabitar.app.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rabitar.app.data.repository.JobRepository
import com.rabitar.app.domain.usecase.ParsedResume
import com.rabitar.app.domain.usecase.ResumeParser
import com.rabitar.app.ui.components.AppIconTile
import com.rabitar.app.ui.components.ChatBubble
import com.rabitar.app.ui.components.DashedCard
import com.rabitar.app.ui.components.PrimaryButton
import com.rabitar.app.ui.components.RabitarFilterChip
import com.rabitar.app.ui.components.RabitarLogoHeader
import com.rabitar.app.ui.theme.CardShape
import com.rabitar.app.ui.theme.PillShape
import com.rabitar.app.ui.theme.RabitarGreen
import com.rabitar.app.ui.theme.Spacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private val ResumeMimeTypes = arrayOf(
    "application/pdf",
    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
    "application/msword"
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingFlowScreen(
    onFinished: () -> Unit,
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    var step by remember { mutableIntStateOf(0) }
    var workType by remember { mutableStateOf("") }
    var field by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var stage by remember { mutableStateOf("") }

    var isParsing by remember { mutableStateOf(false) }
    var isParsed by remember { mutableStateOf(false) }
    var parseStatus by remember { mutableStateOf("Reading it...") }
    var pickerMessage by remember { mutableStateOf<String?>(null) }
    var selectedResumeUri by remember { mutableStateOf<Uri?>(null) }
    var usedFallbackSkills by remember { mutableStateOf(false) }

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

    val listState = rememberLazyListState()

    fun handleBack() {
        when {
            step >= 4 -> {
                isParsing = false
                isParsed = false
                selectedResumeUri = null
                pickerMessage = null
                usedFallbackSkills = false
                stage = ""
                step = 3
            }
            step == 3 -> {
                location = ""
                step = 2
            }
            step == 2 -> {
                field = ""
                step = 1
            }
            step == 1 -> {
                workType = ""
                step = 0
            }
            else -> onBack()
        }
    }

    BackHandler(enabled = true) {
        handleBack()
    }

    LaunchedEffect(step, isParsing, isParsed, pickerMessage) {
        val last = listState.layoutInfo.totalItemsCount - 1
        if (last >= 0) {
            listState.animateScrollToItem(last)
        }
    }

    LaunchedEffect(isParsing, selectedResumeUri) {
        if (!isParsing) return@LaunchedEffect
        parseStatus = "Reading it..."
        val uri = selectedResumeUri
        val fileName = JobRepository.userProfile.resumeName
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
        delay(250)
        usedFallbackSkills = parsed.usedFallback
        JobRepository.userProfile = JobRepository.userProfile.copy(
            workType = workType,
            field = field,
            preferredLocation = location,
            stage = stage,
            skills = parsed.skills
        )
        JobRepository.resumeUploaded = true
        isParsed = true
        isParsing = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg, vertical = Spacing.xs)
        ) {
            RabitarLogoHeader("Rabitar")
            AppIconTile(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                modifier = Modifier.align(Alignment.CenterStart),
                onClick = ::handleBack
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = Spacing.xl),
            contentPadding = PaddingValues(top = Spacing.md, bottom = Spacing.xxl),
            verticalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            // Q1: Work Type
            item {
                ChatBubble("What role?")
            }
            item {
                if (workType.isEmpty()) {
                    OptionChipGrid(
                        options = listOf("Internship", "Full-time", "Remote", "Both"),
                        onSelect = {
                            workType = it
                            step = 1
                        }
                    )
                } else {
                    ChatBubble(workType, isUser = true)
                }
            }

            // Q2: Field
            if (step >= 1) {
                item {
                    ChatBubble("Which field?")
                }
                item {
                    if (field.isEmpty()) {
                        OptionChipGrid(
                            options = listOf(
                                "Android / Kotlin",
                                "Web Developer",
                                "Software Engineer",
                                "UI / UX",
                                "AI / ML",
                                "Product"
                            ),
                            onSelect = {
                                field = it
                                step = 2
                            }
                        )
                    } else {
                        ChatBubble(field, isUser = true)
                    }
                }
            }

            // Q3: Location
            if (step >= 2) {
                item {
                    ChatBubble("Preferred location?")
                }
                item {
                    if (location.isEmpty()) {
                        OptionChipGrid(
                            options = listOf(
                                "Remote",
                                "Bengaluru",
                                "Noida / Delhi NCR",
                                "Bhopal",
                                "Hyderabad",
                                "Anywhere in India"
                            ),
                            onSelect = {
                                location = it
                                step = 3
                            }
                        )
                    } else {
                        ChatBubble(location, isUser = true)
                    }
                }
            }

            // Q4: Current Stage
            if (step >= 3) {
                item {
                    ChatBubble("Current stage?")
                }
                item {
                    if (stage.isEmpty()) {
                        OptionChipGrid(
                            options = listOf("Student", "Fresher", "0–1 yr exp", "1–3 yrs exp"),
                            onSelect = {
                                stage = it
                                step = 4
                            }
                        )
                    } else {
                        ChatBubble(stage, isUser = true)
                    }
                }
            }

            // Step 4: Resume Upload
            if (step >= 4) {
                item {
                    ChatBubble("Add your resume.")
                }

                item {
                    when {
                        !isParsing && !isParsed -> {
                            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                DashedCard(
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                    cornerRadius = 28.dp,
                                    onClick = {
                                        pickerMessage = null
                                        try {
                                            resumePickerLauncher.launch(ResumeMimeTypes)
                                        } catch (_: ActivityNotFoundException) {
                                            pickerMessage = "No file picker available on this device."
                                        }
                                    }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.UploadFile,
                                            contentDescription = null,
                                            tint = colors.onSurface,
                                            modifier = Modifier.size(26.dp)
                                        )
                                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                            Text(
                                                text = "Add your resume",
                                                color = colors.onSurface,
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                            Text(
                                                text = "PDF or DOCX",
                                                color = colors.onSurfaceVariant,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                    }
                                }
                                val message = pickerMessage
                                if (!message.isNullOrBlank()) {
                                    Text(
                                        text = message,
                                        color = colors.onSurfaceVariant,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }

                        isParsing -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(CardShape)
                                    .background(colors.surface)
                                    .border(1.dp, colors.outline, CardShape)
                                    .padding(Spacing.lg)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(24.dp),
                                        strokeWidth = 2.5.dp,
                                        color = colors.primary
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                        Text(
                                            text = JobRepository.userProfile.resumeName,
                                            color = colors.onSurface,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = parseStatus,
                                            color = colors.onSurfaceVariant,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                }
                            }
                        }

                        else -> {
                            Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(CardShape)
                                        .background(colors.surface)
                                        .border(1.dp, colors.outline, CardShape)
                                        .padding(Spacing.lg)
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
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Done",
                                                tint = RabitarGreen,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                            Text(
                                                text = JobRepository.userProfile.resumeName,
                                                color = colors.onSurface,
                                                style = MaterialTheme.typography.titleMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (!usedFallbackSkills) {
                                                    "Read it. Here's what stood out:"
                                                } else {
                                                    "Couldn't read text — starter skills added:"
                                                },
                                                color = colors.onSurfaceVariant,
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        }
                                    }
                                }

                                DashedCard(cornerRadius = 28.dp) {
                                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                        Text(
                                            text = "What stood out on your resume",
                                            color = colors.onSurfaceVariant,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                                            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                                        ) {
                                            JobRepository.userProfile.skills.forEach { skill ->
                                                Box(
                                                    modifier = Modifier
                                                        .clip(PillShape)
                                                        .background(colors.surfaceVariant)
                                                        .padding(horizontal = Spacing.md, vertical = Spacing.xs)
                                                ) {
                                                    Text(
                                                        text = skill,
                                                        color = colors.onSurface,
                                                        style = MaterialTheme.typography.labelMedium
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                PrimaryButton(
                                    text = "Continue",
                                    onClick = onFinished
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OptionChipGrid(
    options: List<String>,
    onSelect: (String) -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        options.forEach { option ->
            RabitarFilterChip(
                label = option,
                selected = false,
                onClick = { onSelect(option) }
            )
        }
    }
}
