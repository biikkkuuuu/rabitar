package com.rabitar.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.rabitar.app.data.model.Job
import com.rabitar.app.ui.components.AppIconTile
import com.rabitar.app.ui.components.AppTextField
import com.rabitar.app.ui.components.PrimaryButton
import com.rabitar.app.ui.components.RabitarFilterChip
import com.rabitar.app.ui.theme.RabitarTheme
import com.rabitar.app.ui.theme.Spacing

data class JobFilters(
    val region: String = "All",
    val jobType: String = "All",
    val perk: String = "All",
    val cvFormat: String = "All",
    val search: String = ""
) {
    val activeCount: Int
        get() = listOf(region, jobType, perk, cvFormat).count { it != "All" } +
            if (search.isNotBlank()) 1 else 0

    fun matches(job: Job): Boolean {
        val regionMatch = region == "All" || job.regionTag.equals(region, ignoreCase = true)
        val typeMatch = jobType == "All" || job.type.equals(jobType, ignoreCase = true)
        val perkMatch = perk == "All" || job.globalPerk.equals(perk, ignoreCase = true)
        val formatMatch = cvFormat == "All" || job.countryFormat.equals(cvFormat, ignoreCase = true)
        val q = search.trim()
        val searchMatch = q.isEmpty() ||
            job.title.contains(q, ignoreCase = true) ||
            job.company.contains(q, ignoreCase = true) ||
            job.location.contains(q, ignoreCase = true) ||
            job.matchReason.contains(q, ignoreCase = true)
        return regionMatch && typeMatch && perkMatch && formatMatch && searchMatch
    }
}

private val RegionOptions = listOf("All", "India", "Global")
private val TypeOptions = listOf("All", "Internship", "Full-time", "Fellowship")
private val PerkOptions = listOf("All", "Visa Sponsored", "Relocation", "Fellowship", "Remote")
private val CvFormatOptions = listOf("All", "India", "US", "UK", "EU")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FiltersScreen(
    initialFilters: JobFilters,
    countMatching: (JobFilters) -> Int,
    onApply: (JobFilters) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var draft by remember(initialFilters) { mutableStateOf(initialFilters) }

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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                AppIconTile(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close filters",
                    onClick = onDismiss
                )
                Text(
                    text = "Filters",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.onBackground
                )
            }
            TextButton(
                onClick = { draft = JobFilters() },
                enabled = draft.activeCount > 0,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text(
                    text = "Reset",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (draft.activeCount > 0) colors.primary else colors.onSurfaceVariant
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.xl, vertical = Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.xl)
        ) {
            AppTextField(
                value = draft.search,
                onValueChange = { draft = draft.copy(search = it) },
                label = "Search",
                placeholder = "Role, skill, company, or city"
            )
            FilterSection(
                title = "Region",
                options = RegionOptions,
                selected = draft.region,
                onSelect = { draft = draft.copy(region = it) }
            )
            FilterSection(
                title = "Type",
                options = TypeOptions,
                selected = draft.jobType,
                onSelect = { draft = draft.copy(jobType = it) }
            )
            FilterSection(
                title = "Perk",
                options = PerkOptions,
                selected = draft.perk,
                onSelect = { draft = draft.copy(perk = it) }
            )
            FilterSection(
                title = "CV Format",
                options = CvFormatOptions,
                selected = draft.cvFormat,
                onSelect = { draft = draft.copy(cvFormat = it) }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.background)
                .padding(horizontal = Spacing.xl, vertical = Spacing.lg)
        ) {
            PrimaryButton(
                text = "Show ${countMatching(draft)} jobs",
                onClick = { onApply(draft) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterSection(
    title: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = colors.onBackground
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            options.forEach { option ->
                RabitarFilterChip(
                    label = option,
                    selected = selected == option,
                    onClick = { onSelect(option) }
                )
            }
        }
    }
}

@Preview(name = "Small Phone", widthDp = 360, heightDp = 640, showBackground = true)
@Composable
private fun FiltersSmallPreview() {
    RabitarTheme {
        FiltersScreen(
            initialFilters = JobFilters(region = "Global", perk = "Visa Sponsored"),
            countMatching = { 4 },
            onApply = {},
            onDismiss = {}
        )
    }
}

@Preview(name = "Large Phone", widthDp = 412, heightDp = 915, showBackground = true)
@Composable
private fun FiltersLargePreview() {
    RabitarTheme {
        FiltersScreen(
            initialFilters = JobFilters(),
            countMatching = { 12 },
            onApply = {},
            onDismiss = {}
        )
    }
}

@Preview(name = "1.5x Font Scale", widthDp = 360, heightDp = 640, fontScale = 1.5f, showBackground = true)
@Composable
private fun FiltersLargeFontPreview() {
    RabitarTheme {
        FiltersScreen(
            initialFilters = JobFilters(jobType = "Internship"),
            countMatching = { 2 },
            onApply = {},
            onDismiss = {}
        )
    }
}
