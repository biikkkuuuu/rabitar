package com.rabitar.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.rabitar.app.R
import com.rabitar.app.data.model.Job
import com.rabitar.app.ui.components.AppIconTile
import com.rabitar.app.ui.components.PrimaryButton
import com.rabitar.app.ui.components.SecondaryButton
import com.rabitar.app.ui.theme.CardShape
import com.rabitar.app.ui.theme.PillShape
import com.rabitar.app.ui.theme.RabitarTheme
import com.rabitar.app.ui.theme.Spacing

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JobDetailScreen(
    job: Job,
    onBack: () -> Unit,
    onAutoApply: (Job) -> Unit,
    onToggleSave: (String) -> Unit,
    onReferral: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val tags = listOf(
        job.type,
        job.regionTag,
        job.globalPerk,
        job.countryFormat,
        job.salary,
        job.source
    ).filter { it.isNotBlank() }.distinct()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg, vertical = Spacing.md),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIconTile(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                onClick = onBack
            )
            AppIconTile(
                icon = if (job.isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                contentDescription = stringResource(R.string.action_save),
                onClick = { onToggleSave(job.id) }
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.xl, vertical = Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = CardShape,
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.xl),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(colors.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = job.company.firstOrNull()?.uppercase() ?: "R",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(PillShape)
                                .background(colors.secondary)
                                .padding(horizontal = Spacing.md, vertical = Spacing.xs)
                        ) {
                            Text(
                                text = if (job.isHiddenJob) "Hidden job" else "${job.matchScore}% match",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        Text(
                            text = job.title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.onSurface
                        )
                        Text(
                            text = "${job.company} · ${job.location}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                    ) {
                        tags.forEach { tag ->
                            Box(
                                modifier = Modifier
                                    .clip(PillShape)
                                    .background(colors.surfaceVariant)
                                    .padding(horizontal = Spacing.md, vertical = Spacing.xs)
                            ) {
                                Text(
                                    text = tag,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = CardShape,
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.xl),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    Text(
                        text = "Why it fits",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface
                    )
                    Text(
                        text = job.matchReason.ifBlank { "Aligned with your profile and skills." },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = CardShape,
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.xl),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    Text(
                        text = "Application",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface
                    )
                    Text(
                        text = "${job.totalQuestions} quick questions · ${job.countryFormat} CV format",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.background)
                .padding(horizontal = Spacing.xl, vertical = Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            PrimaryButton(
                text = "Auto apply",
                onClick = { onAutoApply(job) }
            )
            SecondaryButton(
                text = "Get referral",
                onClick = onReferral
            )
        }
    }
}

private val SampleDetailJob = Job(
    id = "preview-1",
    title = "Junior Android Engineer",
    company = "NordStack GmbH",
    level = "Junior",
    type = "Full-time",
    location = "Berlin, Germany",
    regionTag = "Global",
    globalPerk = "Visa Sponsored",
    countryFormat = "EU",
    salary = "€48K - €58K / Yr",
    source = "Direct post",
    matchReason = "Matches your Kotlin skills with full EU Blue Card visa sponsorship.",
    matchScore = 89,
    isHiddenJob = false,
    isSaved = true,
    totalQuestions = 6
)

@Preview(name = "Small Phone", widthDp = 360, heightDp = 640, showBackground = true)
@Composable
private fun JobDetailSmallPreview() {
    RabitarTheme {
        JobDetailScreen(
            job = SampleDetailJob,
            onBack = {},
            onAutoApply = {},
            onToggleSave = {},
            onReferral = {}
        )
    }
}

@Preview(name = "Large Phone", widthDp = 412, heightDp = 915, showBackground = true)
@Composable
private fun JobDetailLargePreview() {
    RabitarTheme {
        JobDetailScreen(
            job = SampleDetailJob.copy(isHiddenJob = true, isSaved = false),
            onBack = {},
            onAutoApply = {},
            onToggleSave = {},
            onReferral = {}
        )
    }
}

@Preview(name = "1.5x Font Scale", widthDp = 360, heightDp = 640, fontScale = 1.5f, showBackground = true)
@Composable
private fun JobDetailLargeFontPreview() {
    RabitarTheme {
        JobDetailScreen(
            job = SampleDetailJob,
            onBack = {},
            onAutoApply = {},
            onToggleSave = {},
            onReferral = {}
        )
    }
}
