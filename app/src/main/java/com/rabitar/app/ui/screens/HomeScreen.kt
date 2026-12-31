package com.rabitar.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rabitar.app.R
import com.rabitar.app.data.model.Job
import com.rabitar.app.data.repository.JobRepository
import com.rabitar.app.ui.components.BackNavButton
import com.rabitar.app.ui.components.ChatBubble
import com.rabitar.app.ui.components.DataStateView
import com.rabitar.app.ui.components.PaginationFooter
import com.rabitar.app.ui.components.RabitarToggle
import com.rabitar.app.ui.components.StateMessageBox
import com.rabitar.app.ui.components.SwipeableJobDeck
import com.rabitar.app.ui.components.TypingDotsBubble
import com.rabitar.app.ui.components.UiLoadState
import com.rabitar.app.ui.viewmodel.FeedPaginationState
import com.rabitar.app.ui.theme.CardShape
import com.rabitar.app.ui.theme.PillShape
import com.rabitar.app.ui.theme.RabitarGreen
import com.rabitar.app.ui.theme.RabitarSectionHeader
import com.rabitar.app.ui.theme.Spacing
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenAutoApply: (Job) -> Unit,
    onOpenReferrals: () -> Unit,
    onOpenBatchJobs: () -> Unit,
    onOpenJobDetail: (Job) -> Unit = {},
    onOpenConnectGmail: () -> Unit,
    filters: JobFilters = JobFilters(),
    onFiltersChange: (JobFilters) -> Unit = {},
    onOpenFilters: () -> Unit = {},
    uiLoadState: UiLoadState = UiLoadState.Content,
    onRetry: () -> Unit = {},
    isOnline: Boolean = true,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    pageSize: Int = FeedPaginationState.DEFAULT_PAGE_SIZE
) {
    val colors = MaterialTheme.colorScheme
    val allDeckJobs = JobRepository.activeDeckJobs
    val jobs = allDeckJobs.filter { filters.matches(it) }
    val safePageSize = pageSize.coerceAtLeast(1)
    var visibleDeckCount by remember(safePageSize) { mutableIntStateOf(safePageSize) }
    val visibleDeckJobs = jobs.take(visibleDeckCount)
    val hasMoreDeckJobs = visibleDeckCount < jobs.size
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
    var showApiKey by remember { mutableStateOf(false) }
    val pullState = rememberPullToRefreshState()
    val listState = rememberLazyListState()
    val showScrollDown by remember {
        derivedStateOf {
            listState.canScrollForward && chatMessages.isNotEmpty()
        }
    }

    LaunchedEffect(showSavedToast) {
        if (showSavedToast) {
            kotlinx.coroutines.delay(1600)
            showSavedToast = false
        }
    }

    LaunchedEffect(jobs.size, visibleDeckJobs.size, safePageSize) {
        if (visibleDeckJobs.size <= 2 && jobs.size > visibleDeckCount) {
            visibleDeckCount = (visibleDeckCount + safePageSize).coerceAtMost(jobs.size)
        }
    }

    LaunchedEffect(chatMessages.size, isAiTyping) {
        if (chatMessages.isNotEmpty() || isAiTyping) {
            val last = listState.layoutInfo.totalItemsCount - 1
            if (last >= 0) listState.animateScrollToItem(last)
        }
    }

    BackHandler(enabled = showNotificationsScreen || showChatSettings || isSearchingChat) {
        when {
            showNotificationsScreen -> showNotificationsScreen = false
            showChatSettings -> showChatSettings = false
            isSearchingChat -> {
                isSearchingChat = false
                chatSearchQuery = ""
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Header (Search | Sliders OR inline Search this chat)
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
                // Minimal Hopin-style top bar: Left Search, Center Logo + Wordmark, Right Tune/Filter
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.sm, vertical = Spacing.xs),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { isSearchingChat = true },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "Search this chat",
                            tint = colors.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(PillShape)
                            .clickable { showChatSettings = true }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(colors.surfaceVariant)
                                .border(1.dp, colors.outline, RoundedCornerShape(6.dp)),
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

                    IconButton(
                        onClick = onOpenFilters,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = "Open filters",
                                tint = colors.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                            if (filters.activeCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 4.dp, y = (-3).dp)
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(colors.primary)
                                )
                            }
                        }
                    }
                }
            }

            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = onRefresh,
                state = pullState,
                indicator = {
                    if (isRefreshing || pullState.distanceFraction > 0.02f) {
                        PullToRefreshDefaults.Indicator(
                            state = pullState,
                            isRefreshing = isRefreshing,
                            modifier = Modifier.align(Alignment.TopCenter),
                            containerColor = colors.surface,
                            color = colors.onSurface
                        )
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .clipToBounds()
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = Spacing.lg),
                        contentPadding = PaddingValues(top = 8.dp, bottom = 56.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        // Hide swipe hint when deck is empty
                        if (jobs.isNotEmpty()) {
                            item {
                                ChatBubble("Swipe right to apply, left to skip.")
                            }
                        }

                        // Tinder-style Swipeable Job Deck (or Loading/Empty/Error/Offline state)
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                when {
                                    uiLoadState != UiLoadState.Content -> {
                                        DataStateView(
                                            state = uiLoadState,
                                            onRetry = onRetry
                                        )
                                    }
                                    jobs.isEmpty() && allDeckJobs.isNotEmpty() -> {
                                        StateMessageBox(
                                            message = stringResource(R.string.state_empty),
                                            actionLabel = "Reset filters",
                                            onAction = { onFiltersChange(JobFilters()) }
                                        )
                                    }
                                    else -> {
                                        SwipeableJobDeck(
                                            jobs = visibleDeckJobs,
                                            activeFillingJobId = activeFilling?.jobId,
                                            onSwipeMatch = { job -> onOpenAutoApply(job) },
                                            onSwipeSkip = { job -> JobRepository.skipJob(job.id) },
                                            onShowLink = { visibleDeckJobs.firstOrNull()?.let(onOpenJobDetail) },
                                            onReferral = onOpenReferrals,
                                            onResetDeck = { JobRepository.resetDeck() }
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val footerLeft = if (jobs.isEmpty()) {
                                        "0 of ${JobRepository.jobs.size} in this batch"
                                    } else {
                                        val remaining = (jobs.size - 1).coerceAtLeast(0)
                                        "1 of ${jobs.size} · $remaining more in this batch"
                                    }
                                    Text(
                                        text = footerLeft,
                                        color = colors.onSurfaceVariant,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        text = "See all ${JobRepository.jobs.size} >",
                                        color = colors.onSurface,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clickable { onOpenBatchJobs() }
                                            .wrapContentHeight(Alignment.CenterVertically)
                                    )
                                }

                                PaginationFooter(
                                    hasMore = hasMoreDeckJobs,
                                    onLoadMore = {
                                        visibleDeckCount = (visibleDeckCount + safePageSize).coerceAtMost(jobs.size)
                                    }
                                )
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
                            androidx.compose.animation.AnimatedVisibility(
                                visible = true,
                                enter = fadeIn(tween(180)) + expandVertically()
                            ) {
                                ChatBubble(text = msg.text, isUser = msg.isUser)
                            }
                        }

                        if (isAiTyping) {
                            item {
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = true,
                                    enter = fadeIn(tween(180)) + expandVertically()
                                ) {
                                    TypingDotsBubble()
                                }
                            }
                        }
                    }

                    // Soft bottom gradient scrim so scrolled content never clips harshly above chat bar
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(36.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, colors.background)
                                )
                            )
                    )

                    // Scroll-to-bottom floating chevron inside list viewport (never overlaps Message Rabitar)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showScrollDown && !showChatSettings && !showNotificationsScreen,
                        enter = fadeIn(tween(150)),
                        exit = fadeOut(tween(150)),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 16.dp, bottom = 12.dp)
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
                }
            }

            // Bottom "Message Rabitar" AI Chat Composer sitting above floating bottom bar
            val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(
                        start = Spacing.lg,
                        end = Spacing.lg,
                        top = 4.dp,
                        bottom = if (isImeVisible) 8.dp else 90.dp
                    ),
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
                    Icon(Icons.Outlined.Add, contentDescription = "More", tint = colors.onSurface, modifier = Modifier.size(20.dp))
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
                                        JobRepository.sendUserChat(inputText, scope, isOnline)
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
                                .background(colors.primary)
                                .clickable {
                                    JobRepository.sendUserChat(inputText, scope, isOnline)
                                    inputText = ""
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.Send,
                                contentDescription = "Send",
                                tint = colors.onPrimary,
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
                    .background(colors.background.copy(alpha = 0.72f))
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
                            visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(
                                    onClick = { showApiKey = !showApiKey },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = if (showApiKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = if (showApiKey) "Hide API key" else "Show API key",
                                        tint = colors.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            },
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

        // Top "✓ Saved" pill toast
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
                    .padding(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = Spacing.sm, end = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
                ) {
                    BackNavButton(onClick = { showNotificationsScreen = false })
                    Text("Notifications", style = MaterialTheme.typography.headlineSmall, color = colors.onBackground)
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.outline, RoundedCornerShape(20.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Notifications are on", color = colors.onSurface, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text("Rabitar can reach you on this phone.", color = colors.onSurfaceVariant, fontSize = 12.sp)
                }

                Text(
                    "NOTIFY ME ABOUT",
                    style = MaterialTheme.typography.labelSmall,
                    color = RabitarSectionHeader,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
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
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        }
        RabitarToggle(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
