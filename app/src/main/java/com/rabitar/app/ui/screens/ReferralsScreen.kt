package com.rabitar.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rabitar.app.R
import com.rabitar.app.data.model.OutreachPersona
import com.rabitar.app.data.repository.JobRepository
import com.rabitar.app.ui.components.DataStateView
import com.rabitar.app.ui.components.PrimaryButton
import com.rabitar.app.ui.components.RabitarFilterChip
import com.rabitar.app.ui.components.SegmentedPillBar
import com.rabitar.app.ui.components.SkeletonStyle
import com.rabitar.app.ui.components.StateMessageBox
import com.rabitar.app.ui.components.UiLoadState
import com.rabitar.app.ui.theme.CardShape
import com.rabitar.app.ui.theme.PillShape
import com.rabitar.app.ui.theme.RabitarDark
import com.rabitar.app.ui.theme.RabitarLimeSoft
import com.rabitar.app.ui.theme.Spacing

@Composable
fun ReferralsScreen(
    uiLoadState: UiLoadState = UiLoadState.Content,
    onRetry: () -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    var selectedSegment by remember { mutableIntStateOf(0) } // 0=Ready, 1=In progress, 2=Sent

    val ready = JobRepository.referrals.filter { !it.isSent }
    val sent = JobRepository.referrals.filter { it.isSent }
    val visible = when (selectedSegment) {
        0 -> ready
        1 -> emptyList()
        else -> sent
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 18.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Referrals",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.onBackground
            )
        }

        // Hero "All caught up" card (CardShape 28dp + PillShape)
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
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .clip(PillShape)
                                .background(colors.surface)
                                .border(1.dp, colors.outline, PillShape)
                                .padding(horizontal = Spacing.md, vertical = Spacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = Color(0xFF22A048), modifier = Modifier.size(14.dp))
                            Text("All caught up", style = MaterialTheme.typography.labelMedium, color = colors.onSurface)
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                    ) {
                        Text(
                            text = if (ready.isEmpty()) "0 pending" else "${ready.size} drafts ready",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface
                        )
                    }
                }
            }
        }

        // Segmented tabs (Design System SegmentedPillBar)
        item {
            val segments = listOf(
                "Ready ${ready.size}",
                "In progress 0",
                "Sent ${sent.size}"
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
        } else if (visible.isEmpty()) {
            item {
                StateMessageBox(message = stringResource(R.string.state_empty))
            }
        } else {
            items(visible, key = { it.id }) { draft ->
                var selectedPersona by remember(draft.id) { mutableStateOf(OutreachPersona.Recruiter) }
                val activeMessage = draft.messagesByPersona[selectedPersona]
                    ?: draft.messagesByPersona.values.firstOrNull().orEmpty()

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CardShape)
                        .background(colors.surface)
                        .border(1.dp, colors.outline, CardShape)
                        .padding(Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(draft.company, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                            Text(draft.role, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                        }
                        Box(
                            modifier = Modifier
                                .clip(PillShape)
                                .background(if (draft.isSent) RabitarLimeSoft else colors.surfaceVariant)
                                .padding(horizontal = Spacing.md, vertical = Spacing.xs)
                        ) {
                            Text(
                                text = if (draft.isSent) "Sent" else "Draft",
                                style = MaterialTheme.typography.labelMedium,
                                color = RabitarDark
                            )
                        }
                    }

                    // Outreach Persona Tabs (Design System RabitarFilterChip)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        items(OutreachPersona.entries) { persona ->
                            RabitarFilterChip(
                                label = persona.label,
                                selected = selectedPersona == persona,
                                onClick = { selectedPersona = persona }
                            )
                        }
                    }

                    Text(
                        text = activeMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )

                    PrimaryButton(
                        text = if (draft.isSent) "Outreach sent" else "Send to ${selectedPersona.label}",
                        enabled = !draft.isSent,
                        onClick = { JobRepository.markReferralSent(draft.id) }
                    )
                }
            }
        }
    }
}
