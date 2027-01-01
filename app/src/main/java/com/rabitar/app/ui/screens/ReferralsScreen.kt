package com.rabitar.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rabitar.app.data.model.OutreachPersona
import com.rabitar.app.data.repository.JobRepository
import com.rabitar.app.ui.components.AppTextField
import com.rabitar.app.ui.components.DataStateView
import com.rabitar.app.ui.components.EditorialBanner
import com.rabitar.app.ui.components.InlineActionButton
import com.rabitar.app.ui.components.PrimaryButton
import com.rabitar.app.ui.components.RabitarFilterChip
import com.rabitar.app.ui.components.SegmentedPillBar
import com.rabitar.app.ui.components.SkeletonStyle
import com.rabitar.app.ui.components.TonalGroupedCard
import com.rabitar.app.ui.components.TwoLineEmptyState
import com.rabitar.app.ui.components.UiLoadState
import com.rabitar.app.ui.theme.CardShape
import com.rabitar.app.ui.theme.PillShape
import com.rabitar.app.ui.theme.RabitarGreen
import com.rabitar.app.ui.theme.Spacing

@Composable
fun ReferralsScreen(
    onBrowseJobs: () -> Unit = {},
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
            .padding(horizontal = Spacing.lg),
        contentPadding = PaddingValues(top = 18.dp, bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Text(
                text = "Referrals",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.onBackground
            )
        }

        // Compact editorial "All caught up" hero card (borderless tonal)
        item {
            TonalGroupedCard {
                EditorialBanner(height = 92.dp) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .clip(PillShape)
                            .background(colors.surfaceVariant)
                            .padding(horizontal = Spacing.md, vertical = Spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = RabitarGreen, modifier = Modifier.size(14.dp))
                        Text("All caught up", style = MaterialTheme.typography.labelMedium, color = colors.onSurface)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                ) {
                    Text(
                        text = if (ready.isEmpty()) "0 pending drafts" else "${ready.size} outreach drafts ready",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface
                    )
                    Text(
                        text = if (ready.isEmpty()) {
                            "Swipe right on roles in Home to draft tailored notes for recruiters and referrals."
                        } else {
                            "Tailored messages for Recruiter, HR, Hiring Manager, and Referral personas."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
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
                AnimatedContent(
                    targetState = selectedSegment,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                    label = "referrals_empty"
                ) { seg ->
                    val (emptyTitle, emptySub, ctaLabel, ctaAction) = when (seg) {
                        0 -> Quad("No referral drafts ready", "Pick a role from Home to generate personalized outreach notes.", "Browse roles", onBrowseJobs)
                        1 -> Quad("No outreach in progress", "Messages waiting for a reply or follow-up will appear here.", if (ready.isNotEmpty()) "View ready drafts" else null) { selectedSegment = 0 }
                        else -> Quad("No sent referrals yet", "Review and approve a draft from Ready to send your first note.", if (ready.isNotEmpty()) "Review drafts" else null) { selectedSegment = 0 }
                    }
                    TwoLineEmptyState(
                        title = emptyTitle,
                        subtitle = emptySub,
                        actionLabel = ctaLabel,
                        onAction = ctaAction
                    )
                }
            }
        } else {
            items(visible, key = { it.id }) { draft ->
                val context = LocalContext.current
                val clipboard = LocalClipboardManager.current
                var selectedPersona by remember(draft.id) { mutableStateOf(OutreachPersona.Recruiter) }
                val activeMessage = draft.messagesByPersona[selectedPersona]
                    ?: draft.messagesByPersona.values.firstOrNull().orEmpty()
                var isEditing by remember(draft.id) { mutableStateOf(false) }
                var editedText by remember(draft.id, selectedPersona, activeMessage) {
                    mutableStateOf(activeMessage)
                }
                var copiedLinkedIn by remember(draft.id) { mutableStateOf(false) }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CardShape)
                        .background(colors.surface)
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
                            val sourceBadge = when (draft.contactSource.lowercase()) {
                                "apollo" -> "Verified · Apollo (${draft.contactConfidence.ifBlank { "High" }})"
                                "hunter" -> "Verified · Hunter (${draft.contactConfidence.ifBlank { "Medium" }})"
                                "pattern_fallback" -> "Unverified template (${draft.contactConfidence.ifBlank { "Low" }})"
                                "none" -> "No verified contact yet"
                                else -> ""
                            }
                            if (sourceBadge.isNotEmpty()) {
                                Text(
                                    text = sourceBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(PillShape)
                                .background(colors.surfaceVariant)
                                .padding(horizontal = Spacing.md, vertical = Spacing.xs)
                        ) {
                            Text(
                                text = if (draft.isSent) "Sent" else "Draft",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurface
                            )
                        }
                    }

                    // Outreach Persona Tabs (Design System RabitarFilterChip)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        items(OutreachPersona.entries) { persona ->
                            RabitarFilterChip(
                                label = persona.label,
                                selected = selectedPersona == persona,
                                onClick = {
                                    if (isEditing) {
                                        JobRepository.updateReferralDraftMessage(draft.id, selectedPersona, editedText)
                                        isEditing = false
                                    }
                                    selectedPersona = persona
                                }
                            )
                        }
                    }

                    if (isEditing && !draft.isSent) {
                        AppTextField(
                            value = editedText,
                            onValueChange = { editedText = it },
                            label = "Edit ${selectedPersona.label} note",
                            placeholder = "Customize your outreach note...",
                            singleLine = false,
                            minLines = 3,
                            maxLines = 8,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                        )
                    } else {
                        AnimatedContent(
                            targetState = editedText,
                            transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
                            label = "persona_message"
                        ) { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }

                    if (!draft.isSent || draft.linkedinUrl.isNotBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!draft.isSent) {
                                InlineActionButton(
                                    text = if (isEditing) "Save draft" else "Edit",
                                    filled = false,
                                    onClick = {
                                        if (isEditing) {
                                            JobRepository.updateReferralDraftMessage(draft.id, selectedPersona, editedText)
                                        }
                                        isEditing = !isEditing
                                    }
                                )
                            }
                            if (draft.linkedinUrl.isNotBlank()) {
                                InlineActionButton(
                                    text = "Open LinkedIn",
                                    filled = false,
                                    onClick = {
                                        runCatching {
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(draft.linkedinUrl))
                                            context.startActivity(intent)
                                        }
                                    }
                                )
                                InlineActionButton(
                                    text = if (copiedLinkedIn) "Copied" else "Copy URL",
                                    filled = false,
                                    onClick = {
                                        clipboard.setText(AnnotatedString(draft.linkedinUrl))
                                        copiedLinkedIn = true
                                    }
                                )
                            }
                        }
                    }

                    if (draft.warning.isNotBlank()) {
                        Text(
                            text = draft.warning,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }

                    PrimaryButton(
                        text = if (draft.isSent) "Outreach sent" else "Send to ${selectedPersona.label}",
                        enabled = !draft.isSent,
                        onClick = {
                            if (isEditing) {
                                isEditing = false
                            }
                            JobRepository.markReferralSent(
                                referralId = draft.id,
                                persona = selectedPersona,
                                editedMessage = editedText.trim()
                            )
                        }
                    )
                }
            }
        }
    }
}

private data class Quad(
    val title: String,
    val subtitle: String,
    val actionLabel: String?,
    val action: () -> Unit
)
