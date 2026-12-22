package com.rabitar.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rabitar.app.data.repository.JobRepository
import com.rabitar.app.ui.components.ChatBubble
import com.rabitar.app.ui.components.DashedCard
import com.rabitar.app.ui.components.RabitarLogoHeader
import com.rabitar.app.ui.theme.RabitarGreen
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingFlowScreen(
    onFinished: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var step by remember { mutableIntStateOf(0) }
    var workType by remember { mutableStateOf("") }
    var field by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var stage by remember { mutableStateOf("") }

    var isParsing by remember { mutableStateOf(false) }
    var isParsed by remember { mutableStateOf(false) }
    var parseStatus by remember { mutableStateOf("Reading it...") }

    val listState = rememberLazyListState()

    LaunchedEffect(step, isParsing, isParsed) {
        val last = listState.layoutInfo.totalItemsCount - 1
        if (last >= 0) {
            listState.animateScrollToItem(last)
        }
    }

    LaunchedEffect(isParsing) {
        if (isParsing) {
            val statuses = listOf(
                "Reading it...",
                "Reading your experience...",
                "Spotting your strongest skills...",
                "Matching you to roles...",
                "Picking jobs that fit you..."
            )
            statuses.forEach { msg ->
                parseStatus = msg
                delay(700)
            }
            isParsing = false
            isParsed = true
            JobRepository.resumeUploaded = true
            JobRepository.userProfile = JobRepository.userProfile.copy(
                workType = workType,
                field = field,
                preferredLocation = location,
                stage = stage
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        RabitarLogoHeader("Rabitar")

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Q1: Work Type
            item {
                ChatBubble("Hey! Let's personalize Rabitar in 30 seconds.\nWhat kind of role are you looking for?")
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
                    ChatBubble("Which field fits you best?")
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
                    ChatBubble("Where would you prefer to work?")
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
                    ChatBubble("And what's your current stage?")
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
                    ChatBubble("Welcome! Now let's add your resume.")
                }

                item {
                    when {
                        !isParsing && !isParsed -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                DashedCard(onClick = { isParsing = true }) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.UploadFile,
                                            contentDescription = "Upload",
                                            tint = colors.onSurface,
                                            modifier = Modifier.size(26.dp)
                                        )
                                        Column {
                                            Text(
                                                text = "Add your resume",
                                                color = colors.onSurface,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 15.sp
                                            )
                                            Text(
                                                text = "PDF, DOCX or a photo of it",
                                                color = colors.onSurfaceVariant,
                                                fontSize = 13.sp
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "Not on this phone? Remind me on WhatsApp",
                                    color = colors.onSurfaceVariant,
                                    fontSize = 13.sp
                                )
                            }
                        }

                        isParsing -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(colors.surface)
                                    .border(1.dp, colors.outline, RoundedCornerShape(20.dp))
                                    .padding(18.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(24.dp),
                                        strokeWidth = 2.5.dp,
                                        color = colors.primary
                                    )
                                    Column {
                                        Text(
                                            text = JobRepository.userProfile.resumeName,
                                            color = colors.onSurface,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = parseStatus,
                                            color = colors.onSurfaceVariant,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            }
                        }

                        else -> {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(colors.surface)
                                        .border(1.dp, colors.outline, RoundedCornerShape(20.dp))
                                        .padding(16.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(RoundedCornerShape(8.dp))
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
                                        Column {
                                            Text(
                                                text = JobRepository.userProfile.resumeName,
                                                color = colors.onSurface,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp
                                            )
                                            Text(
                                                text = "Read it. Here's what stood out:",
                                                color = colors.onSurfaceVariant,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                }

                                DashedCard {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text(
                                            text = "What stood out on your resume",
                                            color = colors.onSurfaceVariant,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            JobRepository.userProfile.skills.forEach { skill ->
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(colors.surfaceVariant)
                                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                                ) {
                                                    Text(
                                                        text = skill,
                                                        color = colors.onSurface,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                ChatBubble("Now let me show you how I apply.")

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .clip(RoundedCornerShape(26.dp))
                                        .background(colors.primary)
                                        .clickable { onFinished() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "See matching jobs",
                                        color = colors.onPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OptionChipGrid(
    options: List<String>,
    onSelect: (String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { option ->
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.outline, RoundedCornerShape(20.dp))
                    .clickable { onSelect(option) }
                    .padding(horizontal = 16.dp, vertical = 11.dp)
            ) {
                Text(
                    text = option,
                    color = colors.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
