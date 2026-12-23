package com.rabitar.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rabitar.app.data.model.Job
import com.rabitar.app.data.repository.JobRepository
import com.rabitar.app.ui.components.ChatBubble
import com.rabitar.app.ui.components.DashedCard
import com.rabitar.app.ui.components.SwipeableJobDeck
import com.rabitar.app.ui.theme.RabitarDark
import com.rabitar.app.ui.theme.RabitarGreen
import com.rabitar.app.ui.theme.RabitarLime
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    onOpenAutoApply: (Job) -> Unit,
    onOpenReferrals: () -> Unit,
    onOpenBatchJobs: () -> Unit,
    onOpenConnectGmail: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val allDeckJobs = JobRepository.activeDeckJobs
    val regionFilters = listOf("All", "India", "Global", "Visa Sponsored", "Fellowship")
    var selectedRegion by remember { mutableStateOf("All") }
    val jobs = allDeckJobs.filter { job ->
        when (selectedRegion) {
            "All" -> true
            "India" -> job.regionTag == "India"
            "Global" -> job.regionTag == "Global"
            else -> job.globalPerk.equals(selectedRegion, ignoreCase = true)
        }
    }
    val activeFilling = JobRepository.activeFillingApp
    val chatMessages = JobRepository.chatMessages
    val isAiTyping = JobRepository.isAiTyping
    val scope = rememberCoroutineScope()
    var inputText by remember { mutableStateOf("") }
    var isSearchingChat by remember { mutableStateOf(false) }
    var chatSearchQuery by remember { mutableStateOf("") }
    var showChatSettings by remember { mutableStateOf(false) }
    var showNotificationsScreen by remember { mutableStateOf(false) }
    var showSavedToast by remember { mutableStateOf(false) }
    var apiKeyDraft by remember(JobRepository.geminiApiKey) { mutableStateOf(JobRepository.geminiApiKey) }
    val listState = rememberLazyListState()
    val showScrollDown by remember {
        derivedStateOf {
            listState.canScrollForward
        }
    }

    LaunchedEffect(showSavedToast) {
        if (showSavedToast) {
            kotlinx.coroutines.delay(1600)
            showSavedToast = false
        }
    }

    LaunchedEffect(chatMessages.size, isAiTyping) {
        if (chatMessages.isNotEmpty() || isAiTyping) {
            val last = listState.layoutInfo.totalItemsCount - 1
            if (last >= 0) listState.animateScrollToItem(last)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Header (Search | Logo | Sliders OR inline Search this chat)
            if (isSearchingChat) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(colors.surface)
                            .border(1.dp, colors.outline, RoundedCornerShape(24.dp))
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (chatSearchQuery.isEmpty()) {
                                Text("Search this chat", color = colors.onSurfaceVariant, fontSize = 14.sp)
                            }
                            BasicTextField(
                                value = chatSearchQuery,
                                onValueChange = { chatSearchQuery = it },
                                singleLine = true,
                                textStyle = TextStyle(color = colors.onSurface, fontSize = 14.sp),
                                cursorBrush = SolidColor(colors.primary),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceVariant)
                            .clickable {
                                isSearchingChat = false
                                chatSearchQuery = ""
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close search", tint = colors.onSurface)
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceVariant)
                            .border(1.dp, colors.outline, CircleShape)
                            .clickable { isSearchingChat = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = "Search this chat", tint = colors.onSurface, modifier = Modifier.size(20.dp))
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(colors.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("R", color = colors.onSurface, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.surfaceVariant)
                                .padding(horizontal = 10.dp, vertical = 2.dp)
                        ) {
                            Text("Rabitar ›", color = colors.onSurface, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceVariant)
                            .border(1.dp, colors.outline, CircleShape)
                            .clickable { showChatSettings = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Tune, contentDescription = "Chat notification settings", tint = colors.onSurface, modifier = Modifier.size(20.dp))
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 20.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Resume summary card
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(colors.surface)
                            .border(1.dp, colors.outline, RoundedCornerShape(18.dp))
                            .padding(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(RabitarLime),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Parsed",
                                    tint = RabitarDark,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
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
                }

                // Skills dashed box
                item {
                    DashedCard {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(colors.surfaceVariant)
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = skill,
                                            color = colors.onSurface,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    ChatBubble("Swipe right on any you'd take. I'll tailor your CV, apply after preview, and find someone there to refer you.")
                }

                // India + Global / Visa / Fellowship filter pills
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(regionFilters) { filter ->
                            val selected = selectedRegion == filter
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(if (selected) colors.primary else colors.surface)
                                    .border(1.dp, colors.outline, RoundedCornerShape(18.dp))
                                    .clickable { selectedRegion = filter }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = filter,
                                    color = if (selected) colors.onPrimary else colors.onSurface,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                // Tinder-style Swipeable Job Deck
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SwipeableJobDeck(
                            jobs = jobs,
                            activeFillingJobId = activeFilling?.jobId,
                            onSwipeMatch = { job -> onOpenAutoApply(job) },
                            onSwipeSkip = { job -> JobRepository.skipJob(job.id) },
                            onShowLink = { onOpenBatchJobs() },
                            onReferral = onOpenReferrals,
                            onResetDeck = { JobRepository.resetDeck() }
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${jobs.size} left in deck · ${JobRepository.jobs.size} total",
                                color = colors.onSurfaceVariant,
                                fontSize = 12.sp
                            )
                            Text(
                                text = "See all ${JobRepository.jobs.size} >",
                                color = colors.onSurface,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable { onOpenBatchJobs() }
                            )
                        }
                    }
                }

                // Quick batch CTA (>=48dp touch targets)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(colors.primary)
                                .clickable { onOpenBatchJobs() },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "See all ${jobs.size} jobs for you",
                                color = colors.onPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                        }
                        if (!JobRepository.isGmailConnected) {
                            Box(
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(colors.surfaceVariant)
                                    .border(1.dp, colors.outline, RoundedCornerShape(24.dp))
                                    .clickable { onOpenConnectGmail() }
                                    .padding(horizontal = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Connect Gmail",
                                    color = colors.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }

                // Live AI Chat Messages with "Today" divider
                if (chatMessages.isNotEmpty() || isAiTyping) {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Today",
                                color = colors.onSurfaceVariant,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                val filteredMessages = if (chatSearchQuery.isBlank()) {
                    chatMessages
                } else {
                    chatMessages.filter { it.text.contains(chatSearchQuery, ignoreCase = true) }
                }

                items(filteredMessages, key = { it.id }) { msg ->
                    ChatBubble(text = msg.text, isUser = msg.isUser)
                }

                if (isAiTyping) {
                    item {
                        ChatBubble(text = "• • •", isUser = false)
                    }
                }
            }

            // Bottom "Message Rabitar" AI Chat Composer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceVariant)
                        .border(1.dp, colors.outline, CircleShape)
                        .clickable { onOpenBatchJobs() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "More", tint = colors.onSurface, modifier = Modifier.size(22.dp))
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(colors.surfaceVariant.copy(alpha = 0.72f))
                        .border(1.dp, colors.outline, RoundedCornerShape(24.dp))
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        if (inputText.isEmpty()) {
                            Text(
                                text = "Message Rabitar",
                                color = colors.onSurfaceVariant,
                                fontSize = 15.sp
                            )
                        }
                        BasicTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = colors.onSurface,
                                fontSize = 14.sp
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    if (inputText.isNotBlank() && !isAiTyping) {
                                        JobRepository.sendUserChat(inputText, scope)
                                        inputText = ""
                                    }
                                }
                            ),
                            cursorBrush = SolidColor(colors.primary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (inputText.isNotBlank() && !isAiTyping) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(RabitarLime)
                                .clickable {
                                    JobRepository.sendUserChat(inputText, scope)
                                    inputText = ""
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Send",
                                tint = RabitarDark,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // Rabitar chat settings modal
        if (showChatSettings) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(RabitarDark.copy(alpha = 0.55f))
                    .clickable { showChatSettings = false },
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
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Rabitar chat",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface
                    )
                    Text(
                        text = "Choose what Rabitar notifies you about. Everything still shows in this chat.",
                        color = colors.onSurfaceVariant,
                        fontSize = 13.sp
                    )
                    ChatSettingToggleRow(
                        title = "New jobs",
                        subtitle = "When new roles match you, also on WhatsApp",
                        checked = JobRepository.notifyNewJobs,
                        onCheckedChange = {
                            JobRepository.notifyNewJobs = it
                            showSavedToast = true
                        }
                    )
                    ChatSettingToggleRow(
                        title = "Application updates",
                        subtitle = "Referral email ready, application sent",
                        checked = JobRepository.notifyUpdates,
                        onCheckedChange = {
                            JobRepository.notifyUpdates = it
                            showSavedToast = true
                        }
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.surfaceVariant)
                            .clickable {
                                showChatSettings = false
                                showNotificationsScreen = true
                            }
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("More settings", color = colors.onSurface, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = colors.onSurfaceVariant)
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(colors.surfaceVariant)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Free AI Model (Gemini Key)",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = colors.onSurface
                        )
                        OutlinedTextField(
                            value = apiKeyDraft,
                            onValueChange = { apiKeyDraft = it },
                            singleLine = true,
                            placeholder = { Text("Paste free Gemini API key", fontSize = 12.sp) },
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .clip(RoundedCornerShape(21.dp))
                                .background(colors.primary)
                                .clickable {
                                    JobRepository.saveGeminiApiKey(apiKeyDraft)
                                    showSavedToast = true
                                    showChatSettings = false
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Save AI Key",
                                color = colors.onPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }

        // Scroll-to-bottom floating chevron button (from video 00:01, 00:35)
        AnimatedVisibility(
            visible = showScrollDown && !showChatSettings && !showNotificationsScreen,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(150)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 68.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.surface)
                    .border(1.dp, colors.outline, CircleShape)
                    .clickable {
                        val last = listState.layoutInfo.totalItemsCount - 1
                        if (last >= 0) {
                            scope.launch { listState.animateScrollToItem(last) }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Scroll to bottom", tint = colors.onSurface)
            }
        }

        // Top "✓ Saved" pill toast (from video 00:28)
        AnimatedVisibility(
            visible = showSavedToast,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(180)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 10.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.outline, RoundedCornerShape(20.dp))
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = RabitarGreen, modifier = Modifier.size(16.dp))
                Text("Saved", color = colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
        }

        // Dedicated Notifications screen (from video 00:32)
        if (showNotificationsScreen) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceVariant)
                            .clickable { showNotificationsScreen = false },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "Back", tint = colors.onSurface)
                    }
                    Text("Notifications", style = MaterialTheme.typography.headlineSmall, color = colors.onBackground)
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.outline, RoundedCornerShape(20.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Notifications are on", color = colors.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text("Rabitar can reach you on this phone.", color = colors.onSurfaceVariant, fontSize = 12.sp)
                }

                Text("NOTIFY ME ABOUT", color = colors.onSurfaceVariant, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.outline, RoundedCornerShape(22.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ChatSettingToggleRow(
                        title = "New jobs",
                        subtitle = "When new roles match you, in the app and on WhatsApp",
                        checked = JobRepository.notifyNewJobs,
                        onCheckedChange = { JobRepository.notifyNewJobs = it }
                    )
                    ChatSettingToggleRow(
                        title = "Application updates",
                        subtitle = "When a referral email is ready, or an application is sent",
                        checked = JobRepository.notifyUpdates,
                        onCheckedChange = { JobRepository.notifyUpdates = it }
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatSettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.surfaceVariant)
            .padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = colors.onSurface)
            Text(subtitle, fontSize = 12.sp, color = colors.onSurfaceVariant)
        }
        SleekToggle(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun SleekToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val trackColor by animateColorAsState(
        targetValue = if (checked) RabitarGreen else colors.outline,
        animationSpec = tween(180),
        label = "track"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 2.dp,
        animationSpec = tween(180),
        label = "thumb"
    )
    Box(
        modifier = Modifier
            .width(46.dp)
            .height(26.dp)
            .clip(CircleShape)
            .background(trackColor)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(22.dp)
                .clip(CircleShape)
                .background(androidx.compose.ui.graphics.Color.White)
        )
    }
}
