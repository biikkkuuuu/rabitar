package com.rabitar.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rabitar.app.R
import com.rabitar.app.data.repository.JobRepository
import com.rabitar.app.ui.components.BackNavButton
import com.rabitar.app.ui.components.DataStateView
import com.rabitar.app.ui.components.EditorialBanner
import com.rabitar.app.ui.components.InlineActionButton
import com.rabitar.app.ui.components.PaginationFooter
import com.rabitar.app.ui.components.PrimaryButton
import com.rabitar.app.ui.components.SegmentedPillBar
import com.rabitar.app.ui.components.SkeletonStyle
import com.rabitar.app.ui.components.TonalGroupedCard
import com.rabitar.app.ui.components.TwoLineEmptyState
import com.rabitar.app.ui.components.UiLoadState
import com.rabitar.app.ui.theme.ButtonShape
import com.rabitar.app.ui.theme.CardShape
import com.rabitar.app.ui.theme.PillShape
import com.rabitar.app.ui.theme.Spacing
import com.rabitar.app.ui.viewmodel.FeedPaginationState
import kotlinx.coroutines.flow.distinctUntilChanged

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackerScreen(
    onOpenAutoApplyFirst: () -> Unit = {},
    onOpenApplication: (String) -> Unit = {},
    uiLoadState: UiLoadState = UiLoadState.Content,
    onRetry: () -> Unit = {},
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    pageSize: Int = FeedPaginationState.DEFAULT_PAGE_SIZE
) {
    val colors = MaterialTheme.colorScheme
    var selectedSegment by remember { mutableIntStateOf(1) } // 0=Ready, 1=In progress, 2=Sent
    var showQuickQuestion by remember { mutableStateOf(false) }
    var mobileInput by remember { mutableStateOf(JobRepository.userProfile.phone) }

    val apps = JobRepository.applications
    val readyApps = apps.filter { it.stage == "Ready" }
    val inProgressApps = apps.filter { it.stage == "Filling" || it.stage == "Interview" || it.stage == "Task" }
    val sentApps = apps.filter { it.stage == "Applied" || it.stage == "Offer" }
    val pendingNeedsAction = apps.filter { it.stage == "Filling" || it.stage == "Ready" }
    val primaryPending = pendingNeedsAction.firstOrNull()
    val needsPhoneConfirm = primaryPending != null && JobRepository.userProfile.phone.isBlank()

    val visibleApps = when (selectedSegment) {
        0 -> readyApps
        1 -> inProgressApps
        else -> sentApps
    }
    val safePageSize = pageSize.coerceAtLeast(1)
    var visibleCount by remember(selectedSegment, safePageSize) { mutableIntStateOf(safePageSize) }
    val pagedApps = visibleApps.take(visibleCount)
    val hasMore = visibleCount < visibleApps.size
    val listState = rememberLazyListState()

    LaunchedEffect(listState, selectedSegment, visibleApps.size, visibleCount, safePageSize) {
        snapshotFlow {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val totalItems = listState.layoutInfo.totalItemsCount
            totalItems > 0 && lastVisible >= (totalItems - 2).coerceAtLeast(0)
        }
            .distinctUntilChanged()
            .collect { nearBottom ->
                if (nearBottom && visibleCount < visibleApps.size) {
                    visibleCount = (visibleCount + safePageSize).coerceAtMost(visibleApps.size)
                }
            }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize()
    ) {
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = Spacing.lg),
        contentPadding = PaddingValues(top = 18.dp, bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Header: Applications  Inbox
        item {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Applications",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.onBackground
                )
                Text(
                    text = "Inbox",
                    color = colors.onSurfaceVariant,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
        }

        // Compact editorial status hero card (wired to real pending applications)
        item {
            TonalGroupedCard {
                EditorialBanner(height = 92.dp) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .clip(PillShape)
                            .background(colors.surfaceVariant)
                            .padding(horizontal = Spacing.md, vertical = Spacing.xs)
                    ) {
                        Text(
                            text = if (primaryPending != null) "Needs you" else "All caught up",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurface
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    if (primaryPending != null) {
                        Text(
                            text = "${pendingNeedsAction.size} pending review",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (needsPhoneConfirm) {
                                    "${primaryPending.company} · Confirm mobile number to complete submission."
                                } else {
                                    "${primaryPending.company} · ${primaryPending.jobTitle}"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(end = Spacing.md)
                            )
                            InlineActionButton(
                                text = if (needsPhoneConfirm) "Answer" else "Review",
                                onClick = {
                                    if (needsPhoneConfirm) {
                                        showQuickQuestion = true
                                    } else {
                                        onOpenApplication(primaryPending.id)
                                    }
                                }
                            )
                        }
                    } else {
                        Text(
                            text = "0 applications waiting",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface
                        )
                        Text(
                            text = "Swipe right on roles in Home to queue tailored applications for review.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Segmented tabs (Design System SegmentedPillBar)
        item {
            val segments = listOf(
                "Ready ${readyApps.size}",
                "In progress ${inProgressApps.size}",
                "Sent ${sentApps.size}"
            )
            SegmentedPillBar(
                labels = segments,
                selectedIndex = selectedSegment,
                onSelect = { selectedSegment = it }
            )
        }

        if (uiLoadState != UiLoadState.Content) {
            item {
                DataStateView(
                    state = uiLoadState,
                    onRetry = onRetry,
                    loadingStyle = SkeletonStyle.ListRow
                )
            }
        } else if (visibleApps.isEmpty()) {
            item {
                AnimatedContent(
                    targetState = selectedSegment,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                    label = "tracker_empty"
                ) { seg ->
                    val (emptyTitle, emptySub) = when (seg) {
                        0 -> "No applications queued" to "Swipe right on roles in Home to queue tailored applications."
                        1 -> "Nothing in progress" to "Active interviews, tasks, and auto-fill forms show up here."
                        else -> "No sent applications yet" to "Approve a draft in Auto apply to send your first application."
                    }
                    TwoLineEmptyState(
                        title = emptyTitle,
                        subtitle = emptySub,
                        actionLabel = if (JobRepository.jobs.isNotEmpty()) "Open Auto apply" else null,
                        onAction = if (JobRepository.jobs.isNotEmpty()) onOpenAutoApplyFirst else null
                    )
                }
            }
        } else {
            items(pagedApps, key = { it.id }) { app ->
                val isInterview = app.stage.equals("Interview", ignoreCase = true)
                val isFilling = app.stage.equals("Filling", ignoreCase = true)
                val isTask = app.stage.equals("Task", ignoreCase = true)
                val badgeBg = when {
                    isInterview || isFilling -> colors.primary
                    else -> colors.surfaceVariant
                }
                val badgeFg = when {
                    isInterview || isFilling -> colors.onPrimary
                    isTask -> colors.onSurfaceVariant
                    else -> colors.onSurface
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CardShape)
                        .background(colors.surface)
                        .clickable { onOpenApplication(app.id) }
                        .padding(Spacing.lg),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        Text(
                            text = app.jobTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${app.company} · ${app.date} · ${app.cvVersionTag}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(PillShape)
                                .background(badgeBg)
                                .padding(horizontal = Spacing.md, vertical = Spacing.xs)
                        ) {
                            Text(
                                text = if (isFilling) "${app.filledCount}/${app.totalQuestions}" else app.stage,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isInterview || isFilling) FontWeight.Medium else FontWeight.Normal,
                                color = badgeFg
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            item(key = "tracker_pagination_footer") {
                PaginationFooter(
                    hasMore = hasMore,
                    onLoadMore = {
                        visibleCount = (visibleCount + safePageSize).coerceAtMost(visibleApps.size)
                    }
                )
            }
        }
    }
    }

    BackHandler(enabled = showQuickQuestion) {
        showQuickQuestion = false
    }

    // Quick-question sheet for missing mobile number on real pending application
    if (showQuickQuestion && primaryPending != null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .padding(vertical = 18.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = Spacing.sm, end = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
                    ) {
                        BackNavButton(onClick = { showQuickQuestion = false })
                        Text(
                            text = "${primaryPending.company}'s form",
                            color = colors.onSurface,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("1 of 1", color = colors.onSurfaceVariant, fontSize = 12.sp)
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .clip(PillShape)
                                .clickable { showQuickQuestion = false }
                                .padding(horizontal = Spacing.sm),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Close",
                                color = colors.onSurface,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { 1f },
                        modifier = Modifier.fillMaxWidth(),
                        color = colors.primary,
                        trackColor = colors.surfaceVariant
                    )
                    Text(
                        text = "Your mobile number",
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.onBackground
                    )
                    OutlinedTextField(
                        value = mobileInput,
                        onValueChange = { mobileInput = it },
                        singleLine = true,
                        placeholder = { Text("For example 98765 43210") },
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(RoundedCornerShape(25.dp))
                            .background(if (mobileInput.isNotBlank()) colors.primary else colors.surfaceVariant)
                            .clickable(enabled = mobileInput.isNotBlank()) {
                                JobRepository.userProfile = JobRepository.userProfile.copy(phone = mobileInput.trim())
                                JobRepository.syncProfileInBackground()
                                showQuickQuestion = false
                                onOpenAutoApplyFirst()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Done",
                            color = if (mobileInput.isNotBlank()) colors.onPrimary else colors.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "Saved for your next applications.",
                        color = colors.onSurfaceVariant,
                        fontSize = 12.sp,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            }
        }
    }
}
