package com.rabitar.app.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material3.ExperimentalMaterial3Api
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
import com.rabitar.app.ui.components.PaginationFooter
import com.rabitar.app.ui.components.PrimaryButton
import com.rabitar.app.ui.components.SegmentedPillBar
import com.rabitar.app.ui.components.SkeletonStyle
import com.rabitar.app.ui.components.StateMessageBox
import com.rabitar.app.ui.components.UiLoadState
import com.rabitar.app.ui.theme.CardShape
import com.rabitar.app.ui.theme.PillShape
import com.rabitar.app.ui.theme.RabitarDark
import com.rabitar.app.ui.theme.RabitarLime
import com.rabitar.app.ui.theme.Spacing
import com.rabitar.app.ui.viewmodel.FeedPaginationState
import kotlinx.coroutines.flow.distinctUntilChanged

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackerScreen(
    onOpenAutoApplyFirst: () -> Unit = {},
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
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 18.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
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

        // Hero "Needs you" card (CardShape 28dp + PillShape tags)
        item {
            Surface(
                shape = CardShape,
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline)
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(72.dp)
                            .background(colors.surfaceVariant)
                            .padding(Spacing.md)
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .clip(PillShape)
                                .background(colors.surface)
                                .border(1.dp, colors.outline, PillShape)
                                .padding(horizontal = Spacing.md, vertical = Spacing.xs)
                        ) {
                            Text("Needs you", style = MaterialTheme.typography.labelMedium, color = colors.onSurface)
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(Spacing.md)
                    ) {
                        Text(
                            text = "1 question",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Celer Commerce · Mobile number",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.weight(1f).padding(end = Spacing.sm)
                            )
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(PillShape)
                                    .background(colors.primary)
                                    .clickable { showQuickQuestion = true }
                                    .padding(horizontal = Spacing.xl, vertical = Spacing.sm),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Answer",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.onPrimary
                                )
                            }
                        }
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
                StateMessageBox(message = stringResource(R.string.state_empty))
            }
        } else {
            items(pagedApps, key = { it.id }) { app ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CardShape)
                        .background(colors.surface)
                        .border(1.dp, colors.outline, CardShape)
                        .padding(Spacing.lg),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        Text(app.jobTitle, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                        Text("${app.company} · ${app.date} · ${app.cvVersionTag}", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                    }
                    Box(
                        modifier = Modifier
                            .clip(PillShape)
                            .background(if (app.stage == "Filling") RabitarLime else colors.surfaceVariant)
                            .padding(horizontal = Spacing.md, vertical = Spacing.xs)
                    ) {
                        Text(
                            text = if (app.stage == "Filling") "${app.filledCount}/${app.totalQuestions}" else app.stage,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (app.stage == "Filling") RabitarDark else colors.onSurface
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

    // 1-of-1 Quick Question form sheet (from video 00:20)
    if (showQuickQuestion) {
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
                            text = "Celer Commerce's form",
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
