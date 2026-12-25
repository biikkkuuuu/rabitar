package com.rabitar.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowOutward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rabitar.app.data.model.Job
import com.rabitar.app.data.repository.JobRepository
import com.rabitar.app.ui.components.AppIconTile
import com.rabitar.app.ui.components.DataStateView
import com.rabitar.app.ui.components.PaginationFooter
import com.rabitar.app.ui.components.PrimaryButton
import com.rabitar.app.ui.components.SecondaryButton
import com.rabitar.app.ui.components.SkeletonStyle
import com.rabitar.app.ui.components.UiLoadState
import com.rabitar.app.ui.theme.CardShape
import com.rabitar.app.ui.theme.PillShape
import com.rabitar.app.ui.theme.Spacing
import com.rabitar.app.ui.viewmodel.FeedPaginationState
import kotlinx.coroutines.flow.distinctUntilChanged

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatchJobsSheet(
    onAutoApplyJob: (Job) -> Unit,
    onAutoApplyAll: () -> Unit,
    onGetReferrals: () -> Unit,
    onDismiss: () -> Unit,
    onOpenJobDetail: (Job) -> Unit = {},
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    uiLoadState: UiLoadState = UiLoadState.Content,
    onRetry: () -> Unit = {},
    pageSize: Int = FeedPaginationState.DEFAULT_PAGE_SIZE
) {
    val colors = MaterialTheme.colorScheme
    val jobs = JobRepository.jobs
    val safePageSize = pageSize.coerceAtLeast(1)
    var visibleCount by remember(safePageSize) { mutableIntStateOf(safePageSize) }
    val visibleJobs = jobs.take(visibleCount)
    val hasMore = visibleCount < jobs.size
    val listState = rememberLazyListState()

    LaunchedEffect(listState, jobs.size, visibleCount, safePageSize) {
        snapshotFlow {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val totalItems = listState.layoutInfo.totalItemsCount
            totalItems > 0 && lastVisible >= (totalItems - 2).coerceAtLeast(0)
        }
            .distinctUntilChanged()
            .collect { nearBottom ->
                if (nearBottom && visibleCount < jobs.size) {
                    visibleCount = (visibleCount + safePageSize).coerceAtMost(jobs.size)
                }
            }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "${jobs.size} jobs for you",
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.onBackground
                    )
                    Text(
                        text = "Picked from your resume",
                        color = colors.onSurfaceVariant,
                        fontSize = 13.sp
                    )
                }
                AppIconTile(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close",
                    onClick = onDismiss
                )
            }

            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = onRefresh,
                modifier = Modifier.weight(1f)
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
                    contentPadding = PaddingValues(bottom = 140.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (uiLoadState != UiLoadState.Content) {
                        item(key = "batch_data_state") {
                            DataStateView(
                                state = uiLoadState,
                                onRetry = onRetry,
                                loadingStyle = SkeletonStyle.ListRow
                            )
                        }
                    } else {
                        items(visibleJobs, key = { it.id }) { job ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenJobDetail(job) },
                        shape = CardShape,
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(Spacing.lg),
                            verticalArrangement = Arrangement.spacedBy(Spacing.md)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(colors.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = job.company.first().toString(),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.onSurface
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = job.title,
                                        color = colors.onSurface,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${job.company} · ${job.location}",
                                        color = colors.onSurfaceVariant,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(PillShape)
                                        .background(colors.surfaceVariant)
                                        .clickable { onAutoApplyJob(job) },
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = colors.onSurface,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(Spacing.xs))
                                    Text("Auto apply", style = MaterialTheme.typography.labelMedium, color = colors.onSurface)
                                }
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(PillShape)
                                        .background(colors.surfaceVariant),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.ArrowOutward,
                                        contentDescription = null,
                                        tint = colors.onSurface,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(Spacing.xs))
                                    Text("Show link", style = MaterialTheme.typography.labelMedium, color = colors.onSurface)
                                }
                            }
                        }
                    }
                }
                        item(key = "batch_pagination_footer") {
                            PaginationFooter(
                                hasMore = hasMore,
                                onLoadMore = {
                                    visibleCount = (visibleCount + safePageSize).coerceAtMost(jobs.size)
                                }
                            )
                        }
                    }
                }
            }
        }

        // Bottom sticky dual CTA bar (Design System PrimaryButton + SecondaryButton)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(colors.background.copy(alpha = 0.96f))
                .padding(horizontal = Spacing.lg, vertical = Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            PrimaryButton(
                text = "Auto apply to all ${jobs.size}",
                onClick = onAutoApplyAll
            )
            SecondaryButton(
                text = "Get referrals at all ${JobRepository.referrals.size}",
                onClick = onGetReferrals
            )
        }
    }
}
